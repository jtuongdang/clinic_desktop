package vn.clinicmanagement.application.prescription.get;

import vn.clinicmanagement.application.prescription.DonThuocDTO;
import vn.clinicmanagement.application.prescription.DonThuocMatHangDTO;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.QueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.prescription.ChiTietDonThuoc;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.domain.repositories.IDonThuocRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class GetDonThuocTheoLuotKhamHandler
        implements QueryHandler<GetDonThuocTheoLuotKhamQuery, List<DonThuocDTO>> {
    private static final Set<String> DUOC_PHEP_CAC_VAI_TRO = Set.of("DOCTOR", "RECEPTIONIST", "ADMIN");

    private final IDonThuocRepository donThuocKhoLuuTruThanhVien;
    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final KiemToanWriteConnection kiemToanThanhVien;

    public GetDonThuocTheoLuotKhamHandler(
            IDonThuocRepository prescriptionRepository,
            ILuotKhamRepository visitRepository,
            KiemToanWriteConnection audit) {
        this.donThuocKhoLuuTruThanhVien = Objects.requireNonNull(prescriptionRepository, "prescriptionRepository");
        this.luotKhamKhoLuuTruThanhVien2 = Objects.requireNonNull(visitRepository, "visitRepository");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<List<DonThuocDTO>> handle(GetDonThuocTheoLuotKhamQuery query) {
        if (query == null || query.idLuotKham() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Mã lượt khám không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = query.nguCanhPhanQuyen();
        if (!isAuthorized(nguCanh)) {
            emitDeniedAudit(nguCanh, query.nguCanhTacNhanKiemToan());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Không có quyền xem đơn thuốc trong phiên hiện tại.");
        }

        Optional<LuotKham> ketQuaLuotKham = luotKhamKhoLuuTruThanhVien2.getById(query.idLuotKham());
        if (ketQuaLuotKham.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
        }

        List<DonThuocDTO> cacDonThuoc = donThuocKhoLuuTruThanhVien.getByLuotKhamId(query.idLuotKham()).stream()
                .map(this::toDto)
                .toList();
        emitSuccessAudit(nguCanh, query.nguCanhTacNhanKiemToan(), query.idLuotKham());
        return KetQua.success(cacDonThuoc);
    }

    private boolean isAuthorized(PhanQuyenNguCanh context) {
        return HandlerQuyenHoTro.hasAnyRole(context, DUOC_PHEP_CAC_VAI_TRO);
    }

    private void emitDeniedAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        HandlerKiemToanHoTro.appendDenied(kiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
    }

    private void emitSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int visitId) {
        HandlerKiemToanHoTro.appendIndependent(kiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.EMR_VIEW, KiemToanTaiNguyenLoai.PRESCRIPTION, visitId,
                KiemToanKetQua.SUCCESS, null);
    }

    private DonThuocDTO toDto(DonThuoc prescription) {
        List<DonThuocMatHangDTO> cacPhanTu = new ArrayList<>();
        BigDecimal tong = BigDecimal.ZERO;
        if (prescription.getChiTietDonThuocs() != null) {
            for (ChiTietDonThuoc chiTiet : prescription.getChiTietDonThuocs()) {
                BigDecimal soLuong = chiTiet.getSoLuongKe() == null ? BigDecimal.ZERO : chiTiet.getSoLuongKe();
                BigDecimal donGia = chiTiet.getDonGiaKe() == null ? BigDecimal.ZERO : chiTiet.getDonGiaKe();
                BigDecimal thanhTien = soLuong.multiply(donGia);
                tong = tong.add(thanhTien);
                cacPhanTu.add(toItemDto(chiTiet, thanhTien));
            }
        }

        return new DonThuocDTO(
                prescription.getId(),
                prescription.getMaLuotKham(),
                prescription.getMaBacSi(),
                prescription.getBacSi() == null ? null : prescription.getBacSi().getHoTen(),
                prescription.getMaCoSo(),
                prescription.getMaKhoXuat(),
                prescription.getTrangThai(),
                prescription.getNgayKe(),
                prescription.getGhiChu(),
                prescription.getLoiDanDonThuoc(),
                tong,
                List.copyOf(cacPhanTu));
    }

    private DonThuocMatHangDTO toItemDto(ChiTietDonThuoc detail, BigDecimal lineTotal) {
        MatHang matHang = detail.getItem();
        return new DonThuocMatHangDTO(
                detail.getId(),
                detail.getMaItem(),
                matHang == null ? null : matHang.getMaItem(),
                matHang == null ? null : matHang.getTenItem(),
                matHang == null ? null : matHang.getDonViCoBan(),
                detail.getSoLuongKe(),
                detail.getSoLuongDaXuat(),
                detail.getDonGiaKe(),
                lineTotal,
                detail.getDuongDung(),
                detail.getLieuDung(),
                detail.getTanSuat(),
                detail.getSoNgay(),
                detail.getSang(),
                detail.getTrua(),
                detail.getChieu(),
                detail.getToi(),
                detail.getHuongDan(),
                matHang == null || matHang.getLoaiItem() == null ? LoaiMatHang.THUOC : matHang.getLoaiItem());
    }
}

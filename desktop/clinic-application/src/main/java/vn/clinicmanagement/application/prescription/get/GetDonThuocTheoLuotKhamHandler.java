package vn.clinicmanagement.application.prescription.get;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.prescription.DonThuocDTO;
import vn.clinicmanagement.application.prescription.DonThuocMatHangDTO;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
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

public final class GetDonThuocTheoLuotKhamHandler extends BoXuLyCoPhanQuyen
        implements IQueryHandler<GetDonThuocTheoLuotKhamQuery, List<DonThuocDTO>> {

    private final IDonThuocRepository donThuocKhoLuuTruThanhVien;
    private final vn.clinicmanagement.domain.repositories.IKhoRepository kho;
    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public GetDonThuocTheoLuotKhamHandler(
            IDonThuocRepository prescriptionRepository,
            ILuotKhamRepository visitRepository,
            IKiemToanWriteRepository audit) {
        this(prescriptionRepository, visitRepository, audit, null);
    }

    public GetDonThuocTheoLuotKhamHandler(IDonThuocRepository prescriptionRepository,
            ILuotKhamRepository visitRepository, IKiemToanWriteRepository audit,
            vn.clinicmanagement.domain.repositories.IKhoRepository inventoryRepository) {
        this.kho = inventoryRepository;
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

        Optional<LuotKham> ketQuaLuotKham = luotKhamKhoLuuTruThanhVien2.findTheoId(query.idLuotKham());
        if (ketQuaLuotKham.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
        }

        boolean xemTheoKho = phamViDuLieu(nguCanh, "DON_THUOC", HanhDongQuyen.XEM)
                .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG::equals).isPresent()
                && "PHARMACIST".equals(nguCanh.maVaiTro());
        if (!(xemTheoKho ? KiemTraQuyen.isVisitInScope(nguCanh, ketQuaLuotKham.get(), true)
                : isVisitInScope(nguCanh, ketQuaLuotKham.get(), "DON_THUOC", HanhDongQuyen.XEM))) {
            emitDeniedAudit(nguCanh, query.nguCanhTacNhanKiemToan());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Lượt khám ngoài phạm vi xem đơn thuốc.");
        }
        List<DonThuocDTO> cacDonThuoc = donThuocKhoLuuTruThanhVien.getDanhSachDonThuocTheoLuotKham(query.idLuotKham()).stream()
                .filter(rx -> !rx.isDeleted() && rx.getMaCoSo() == nguCanh.idCoSo())
                .filter(rx -> !xemTheoKho || (kho != null && rx.getMaKhoXuat() != null
                        && kho.isKhoDuocGiao(rx.getMaKhoXuat(), nguCanh.idCoSo(), nguCanh.idKhoa(), nguCanh.idNhanVien())))
                .map(this::toDto)
                .toList();
        emitSuccessAudit(nguCanh, query.nguCanhTacNhanKiemToan(), query.idLuotKham());
        return KetQua.success(cacDonThuoc);
    }

    private boolean isAuthorized(PhanQuyenNguCanh context) { return phamViDuLieu(context, "DON_THUOC", HanhDongQuyen.XEM).isPresent(); }

    private void emitDeniedAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        GhiNhatKyKiemToan.appendDenied(kiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
    }

    private void emitSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int visitId) {
        GhiNhatKyKiemToan.appendIndependent(kiemToanThanhVien, context, actor,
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

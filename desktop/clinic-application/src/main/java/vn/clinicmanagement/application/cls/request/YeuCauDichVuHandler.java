package vn.clinicmanagement.application.cls.request;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang;
import vn.clinicmanagement.application.cls.sync.ClsLuotKhamTrangThaiDongBo;
import vn.clinicmanagement.application.billing.sync.ClsVienPhiDongBo;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.domain.service.DanhMucDichVu;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class YeuCauDichVuHandler extends BoXuLyCoPhanQuyen implements ICommandHandler<YeuCauDichVuCommand, YeuCauDichVuBienNhan> {


    private final IChiDinhDichVuRepository dichVuKhoLuuTruThanhVien;
    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final ClsVienPhiDongBo vienPhiThanhVien;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;
    private final IKiemTraPhamViGhiCanLamSang phamViGhi;

    public YeuCauDichVuHandler(
            IChiDinhDichVuRepository serviceRepository,
            IKiemToanWriteRepository auditWritePort) {
        this(serviceRepository, ClsLuotKhamTrangThaiDongBo.RONG_LUOT_KHAM_KHO_LUU_TRU,
                ClsLuotKhamTrangThaiDongBo.TRUC_TIEP_QUAN_LY_GIAO_DICH, auditWritePort);
    }

    public YeuCauDichVuHandler(
            IChiDinhDichVuRepository serviceRepository,
            ILuotKhamRepository visitRepository,
            IKiemToanWriteRepository auditWritePort) {
        this(serviceRepository, visitRepository, ClsLuotKhamTrangThaiDongBo.TRUC_TIEP_QUAN_LY_GIAO_DICH, auditWritePort);
    }

    public YeuCauDichVuHandler(
            IChiDinhDichVuRepository serviceRepository,
            ILuotKhamRepository visitRepository,
            ITransactionBoundary transactions,
            IKiemToanWriteRepository auditWritePort) {
        this(serviceRepository, visitRepository, transactions, auditWritePort, null);
    }

    public YeuCauDichVuHandler(IChiDinhDichVuRepository serviceRepository,
            ILuotKhamRepository visitRepository, ITransactionBoundary transactions,
            IKiemToanWriteRepository auditWritePort, ClsVienPhiDongBo billing) {
        this(serviceRepository, visitRepository, transactions, auditWritePort, billing, null);
    }

    public YeuCauDichVuHandler(IChiDinhDichVuRepository serviceRepository,
            ILuotKhamRepository visitRepository, ITransactionBoundary transactions,
            IKiemToanWriteRepository auditWritePort, ClsVienPhiDongBo billing, IKiemTraPhamViGhiCanLamSang phamViGhi) {
        this.vienPhiThanhVien = billing;
        this.dichVuKhoLuuTruThanhVien = Objects.requireNonNull(serviceRepository, "serviceRepository");
        this.luotKhamKhoLuuTruThanhVien2 = visitRepository != null ? visitRepository : ClsLuotKhamTrangThaiDongBo.RONG_LUOT_KHAM_KHO_LUU_TRU;
        this.quanLyGiaoDichThanhVien = transactions != null ? transactions : ClsLuotKhamTrangThaiDongBo.TRUC_TIEP_QUAN_LY_GIAO_DICH;
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
        this.phamViGhi = phamViGhi;
    }

    @Override
    public KetQua<YeuCauDichVuBienNhan> handle(YeuCauDichVuCommand command) {
        if (command == null) {
            return KetQua.failure("VALIDATION_ERROR", "Lệnh chỉ định dịch vụ không được để trống.");
        }
        if (command.idLuotKham() <= 0) {
            return KetQua.failure("INVALID_VISIT", "Mã lượt khám không hợp lệ.");
        }
        if (command.idDichVu() <= 0) {
            return KetQua.failure("INVALID_SERVICE", "Mã dịch vụ không hợp lệ.");
        }
        if (command.soLuong() == null || command.soLuong().compareTo(BigDecimal.ZERO) <= 0) {
            return KetQua.failure("INVALID_QUANTITY", "Số lượng chỉ định phải lớn hơn 0.");
        }

        if (command.soLuong().stripTrailingZeros().scale() > 2) {
            return KetQua.failure("INVALID_QUANTITY", "Số lượng chỉ định chỉ được có tối đa 2 chữ số thập phân.");
        }
        PhanQuyenNguCanh nguCanh = command.nguCanhPhien();
        if (!isAuthorized(nguCanh)) {
            emitDeniedAudit(nguCanh, command.nguCanhTacNhanKiemToan(), "Quyền không được phép chỉ định dịch vụ.");
            return KetQua.failure("AUTH_ACCESS_DENIED", "Không có quyền chỉ định dịch vụ kỹ thuật trong phiên hiện tại.");
        }

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            if (phamViGhi != null && !phamViGhi.hasQuyenChiDinhDichVu(nguCanh, command.idLuotKham(), command.idPhong())) {
                emitDeniedAudit(nguCanh, command.nguCanhTacNhanKiemToan(), "Quyền không được phép chỉ định dịch vụ.");
                return KetQua.failure("AUTH_ACCESS_DENIED", "Không có quyền chỉ định dịch vụ cho lượt khám hoặc phòng đã chọn.");
            }

            Optional<LuotKham> luotKhamTuyChon = luotKhamKhoLuuTruThanhVien2.findTheoId(command.idLuotKham());
            if (luotKhamTuyChon.isEmpty()) {
                return KetQua.failure("VISIT_NOT_FOUND", "Không tìm thấy lượt khám.");
            }
            LuotKham luotKham = luotKhamTuyChon.get();
            if (luotKham.getTrangThai() == TrangThaiLuotKham.DA_HUY) {
                return KetQua.failure("VISIT_CANCELLED", "Lượt khám đã bị hủy, không thể chỉ định dịch vụ.");
            }
            if (luotKham.isEmrLocked()) {
                return KetQua.failure("EMR_LOCKED", "Bệnh án đã khóa, không thể chỉ định thêm dịch vụ.");
            }

            Optional<DanhMucDichVu> dichVuTuyChon = dichVuKhoLuuTruThanhVien.findDichVuTheoId(command.idDichVu());
            if (dichVuTuyChon.isEmpty()) {
                return KetQua.failure("SERVICE_NOT_FOUND", "Không tìm thấy dịch vụ kỹ thuật trong danh mục.");
            }
            DanhMucDichVu dichVu = dichVuTuyChon.get();
            if (!dichVu.isHoatDong()) {
                return KetQua.failure("SERVICE_INACTIVE", "Dịch vụ đã ngừng hoạt động.");
            }

            ChiDinhDichVu chiDinh = new ChiDinhDichVu();
            chiDinh.setMaLuotKham(command.idLuotKham());
            chiDinh.setMaDichVu(command.idDichVu());
            chiDinh.setMaBacSiChiDinh(nguCanh.idNhanVien());
            chiDinh.setSoLuong(command.soLuong());
            chiDinh.setDonGia(dichVu.getDonGia() != null ? dichVu.getDonGia() : BigDecimal.ZERO);
            chiDinh.setMaPhongThucHien(command.idPhong());
            chiDinh.setTrangThai(TrangThaiChiDinhDichVu.DA_CHI_DINH);
            chiDinh.setThoiGianChiDinh(LocalDateTime.now());
            chiDinh.setCreatedBy(nguCanh.idNhanVien());

            dichVuKhoLuuTruThanhVien.saveChiDinh(chiDinh);
            if (vienPhiThanhVien != null) {
                boolean luotKhamCoBhyt = luotKham.getDoiTuongKham() == vn.clinicmanagement.domain.common.enums.DoiTuongKham.BHYT;
                var charged = vienPhiThanhVien.addKhoanThuDichVu(chiDinh, dichVu.getTenDichVu(), dichVu.getGiaBHYT(),
                        luotKhamCoBhyt, 0, nguCanh.idNhanVien(), nguCanh.idCoSo());
                if (charged.isFailure()) {
                    var loi = charged.getError().orElseThrow();
                    return KetQua.failure(loi.ma(), loi.thongDiep());
                }
            }
            ClsLuotKhamTrangThaiDongBo.chuyenLuotKhamSangChoCanLamSangNeuCan(
                    luotKham, dichVu, nguCanh.idNhanVien(), luotKhamKhoLuuTruThanhVien2);

            int maChiDinh = chiDinh.getId() != null ? chiDinh.getId() : 0;

            emitSuccessAudit(nguCanh, command.nguCanhTacNhanKiemToan(), maChiDinh);

            YeuCauDichVuBienNhan phieuThu = new YeuCauDichVuBienNhan(
                    maChiDinh,
                    command.idLuotKham(),
                    command.idDichVu(),
                    dichVu.getTenDichVu(),
                    chiDinh.getSoLuong(),
                    chiDinh.getDonGia(),
                    chiDinh.getTrangThai().name(),
                    chiDinh.getThoiGianChiDinh());

            return KetQua.success(phieuThu);
        });
    }

    private boolean isAuthorized(PhanQuyenNguCanh context) { return phamViDuLieu(context, "CAN_LAM_SANG", HanhDongQuyen.TAO).filter(scope -> scope != vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG || phamViGhi != null).isPresent(); }

    private void emitDeniedAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, String reason) {
        GhiNhatKyKiemToan.appendDenied(congGhiKiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
    }

    private void emitSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int orderId) {
        GhiNhatKyKiemToan.appendSuccess(congGhiKiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.SERVICE_ORDERED, KiemToanTaiNguyenLoai.SERVICE_ORDER, orderId);
    }
}

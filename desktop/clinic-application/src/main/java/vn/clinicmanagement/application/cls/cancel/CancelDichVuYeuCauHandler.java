package vn.clinicmanagement.application.cls.cancel;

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
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class CancelDichVuYeuCauHandler extends BoXuLyCoPhanQuyen implements ICommandHandler<CancelDichVuYeuCauCommand, CancelDichVuYeuCauBienNhan> {


    private final IChiDinhDichVuRepository dichVuKhoLuuTruThanhVien;
    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final ClsVienPhiDongBo vienPhiThanhVien;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;
    private final IKiemTraPhamViGhiCanLamSang phamViGhi;

    public CancelDichVuYeuCauHandler(
            IChiDinhDichVuRepository serviceRepository,
            IKiemToanWriteRepository auditWritePort) {
        this(serviceRepository, ClsLuotKhamTrangThaiDongBo.RONG_LUOT_KHAM_KHO_LUU_TRU,
                ClsLuotKhamTrangThaiDongBo.TRUC_TIEP_QUAN_LY_GIAO_DICH, auditWritePort);
    }

    public CancelDichVuYeuCauHandler(
            IChiDinhDichVuRepository serviceRepository,
            ILuotKhamRepository visitRepository,
            ITransactionBoundary transactions,
            IKiemToanWriteRepository auditWritePort) {
        this(serviceRepository, visitRepository, transactions, auditWritePort, null);
    }

    public CancelDichVuYeuCauHandler(IChiDinhDichVuRepository serviceRepository,
            ILuotKhamRepository visitRepository, ITransactionBoundary transactions,
            IKiemToanWriteRepository auditWritePort, ClsVienPhiDongBo billing) {
        this(serviceRepository, visitRepository, transactions, auditWritePort, billing, null);
    }

    public CancelDichVuYeuCauHandler(IChiDinhDichVuRepository serviceRepository,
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
    public KetQua<CancelDichVuYeuCauBienNhan> handle(CancelDichVuYeuCauCommand command) {
        if (command == null) {
            return KetQua.failure("VALIDATION_ERROR", "Lệnh hủy chỉ định dịch vụ không được để trống.");
        }
        if (command.idChiDinh() <= 0) {
            return KetQua.failure("INVALID_ORDER", "Mã chỉ định dịch vụ không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = command.nguCanhPhien();
        if (!isAuthorized(nguCanh)) {
            emitDeniedAudit(nguCanh, command.nguCanhTacNhanKiemToan(), "Quyền không được phép hủy chỉ định dịch vụ.");
            return KetQua.failure("AUTH_ACCESS_DENIED", "Không có quyền hủy chỉ định dịch vụ kỹ thuật trong phiên hiện tại.");
        }

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            if (phamViGhi != null && !phamViGhi.hasQuyenHuyChiDinhDichVu(nguCanh, command.idChiDinh())) {
                emitDeniedAudit(nguCanh, command.nguCanhTacNhanKiemToan(), "Quyền không được phép hủy chỉ định dịch vụ.");
                return KetQua.failure("AUTH_ACCESS_DENIED", "Không được ghi chỉ định hoặc kết quả ngoài cơ sở/khoa của phiên.");
            }

            Optional<ChiDinhDichVu> chiDinhTuyChon = dichVuKhoLuuTruThanhVien.findTheoId(command.idChiDinh());
            if (chiDinhTuyChon.isEmpty()) {
                return KetQua.failure("ORDER_NOT_FOUND", "Không tìm thấy chỉ định dịch vụ.");
            }
            ChiDinhDichVu chiDinh = chiDinhTuyChon.get();
            TrangThaiChiDinhDichVu st = chiDinh.getTrangThai();
            if (st == TrangThaiChiDinhDichVu.DA_CO_KET_QUA) {
                return KetQua.failure("ORDER_ALREADY_COMPLETED", "Chỉ định dịch vụ đã có kết quả, không thể hủy.");
            }
            if (st == TrangThaiChiDinhDichVu.DA_HUY) {
                return KetQua.failure("ORDER_ALREADY_CANCELLED", "Chỉ định dịch vụ đã bị hủy trước đó.");
            }
            if (st == TrangThaiChiDinhDichVu.DA_LAY_MAU
                    || st == TrangThaiChiDinhDichVu.DANG_THUC_HIEN
                    || st == TrangThaiChiDinhDichVu.DA_DUYET_KET_QUA) {
                return KetQua.failure("ORDER_IN_PROGRESS",
                        "Chỉ định dịch vụ đang ở trạng thái \"" + st.getDescription() + "\", không thể hủy.");
            }
            if (dichVuKhoLuuTruThanhVien.getCauHinhThucHienDichVu(chiDinh.getId()).chanHuyChiDinh()) {
                return KetQua.failure("SERVICE_CANCELLATION_BLOCKED",
                        "Dịch vụ này đã được cấu hình không cho hủy sau khi chỉ định.");
            }

            if (vienPhiThanhVien != null) {
                var cancelled = vienPhiThanhVien.cancelPhiChiDinhDichVu(chiDinh, nguCanh.idNhanVien(), nguCanh.idCoSo());
                if (cancelled.isFailure()) {
                    var loi = cancelled.getError().orElseThrow();
                    return KetQua.failure(loi.ma(), loi.thongDiep());
                }
            }
            LocalDateTime hienTai = LocalDateTime.now();
            chiDinh.setTrangThai(TrangThaiChiDinhDichVu.DA_HUY);
            chiDinh.markAsUpdated(nguCanh.idNhanVien());
            dichVuKhoLuuTruThanhVien.saveChiDinh(chiDinh);
            ClsLuotKhamTrangThaiDongBo.duaLuotKhamVeDangKhamNeuKhongConChiDinhCho(
                    chiDinh.getMaLuotKham(), nguCanh.idNhanVien(), dichVuKhoLuuTruThanhVien, luotKhamKhoLuuTruThanhVien2);

            emitSuccessAudit(nguCanh, command.nguCanhTacNhanKiemToan(), chiDinh.getId());

            CancelDichVuYeuCauBienNhan phieuThu = new CancelDichVuYeuCauBienNhan(
                    chiDinh.getId(),
                    chiDinh.getMaLuotKham(),
                    chiDinh.getTrangThai().name(),
                    nguCanh.idNhanVien(),
                    command.lyDo() != null ? command.lyDo() : "",
                    hienTai);

            return KetQua.success(phieuThu);
        });
    }

    private boolean isAuthorized(PhanQuyenNguCanh context) { return phamViDuLieu(context, "CAN_LAM_SANG", HanhDongQuyen.HUY_CHI_DINH).filter(scope -> scope != vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG || phamViGhi != null).isPresent(); }

    private void emitDeniedAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, String reason) {
        GhiNhatKyKiemToan.appendDenied(congGhiKiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
    }

    private void emitSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int orderId) {
        GhiNhatKyKiemToan.appendSuccess(congGhiKiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.SERVICE_CANCELLED, KiemToanTaiNguyenLoai.SERVICE_ORDER, orderId);
    }
}

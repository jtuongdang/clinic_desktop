package vn.clinicmanagement.application.prescription.approve;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.billing.sync.DonThuocVienPhiDongBo;
import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.domain.repositories.IDonThuocRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class ApproveDonThuocHandler
        implements CommandHandler<ApproveDonThuocCommand, ApproveDonThuocBienNhan> {
    private final IDonThuocRepository donThuocKhoLuuTruThanhVien;
    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final TransactionBoundary quanLyGiaoDichThanhVien;
    private final KiemToanWriteConnection kiemToanThanhVien;
    private final DonThuocVienPhiDongBo vienPhiDongBo;

    public ApproveDonThuocHandler(
            IDonThuocRepository prescriptionRepository,
            ILuotKhamRepository visitRepository,
            TransactionBoundary transactions,
            KiemToanWriteConnection audit) {
        this(prescriptionRepository, visitRepository, transactions, audit, null);
    }

    public ApproveDonThuocHandler(
            IDonThuocRepository prescriptionRepository,
            ILuotKhamRepository visitRepository,
            TransactionBoundary transactions,
            KiemToanWriteConnection audit,
            DonThuocVienPhiDongBo billingSync) {
        this.donThuocKhoLuuTruThanhVien = Objects.requireNonNull(prescriptionRepository, "prescriptionRepository");
        this.luotKhamKhoLuuTruThanhVien2 = Objects.requireNonNull(visitRepository, "visitRepository");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
        this.vienPhiDongBo = billingSync;
    }

    @Override
    public KetQua<ApproveDonThuocBienNhan> handle(ApproveDonThuocCommand command) {
        if (command == null || command.idDonThuoc() <= 0 || command.idBacSi() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin duyệt đơn thuốc không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = command.nguCanhPhanQuyen();
        if (nguCanh == null || !nguCanh.isValid()
                || !("DOCTOR".equals(nguCanh.maVaiTro()) || "ADMIN".equals(nguCanh.maVaiTro()))) {
            return deny(nguCanh, command.nguCanhTacNhanKiemToan());
        }

        Optional<DonThuoc> ketQuaDonThuoc = donThuocKhoLuuTruThanhVien.getById(command.idDonThuoc());
        if (ketQuaDonThuoc.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy đơn thuốc.");
        }

        DonThuoc donThuoc = ketQuaDonThuoc.get();
        if ("DOCTOR".equals(nguCanh.maVaiTro())
                && donThuoc.getMaBacSi() > 0
                && donThuoc.getMaBacSi() != command.idBacSi()) {
            return KetQua.failure("DOCTOR_MISMATCH", "Chỉ bác sĩ kê đơn hoặc quản trị viên mới có quyền duyệt đơn.");
        }
        if (donThuoc.getTrangThai() != TrangThaiDonThuoc.TAM) {
            return KetQua.failure("INVALID_STATE", "Chỉ có thể duyệt đơn thuốc đang ở trạng thái lưu tạm.");
        }

        Optional<LuotKham> ketQuaLuotKham = luotKhamKhoLuuTruThanhVien2.getById(donThuoc.getMaLuotKham());
        if (ketQuaLuotKham.isPresent() && ketQuaLuotKham.get().isEmrLocked()) {
            return KetQua.failure("EMR_LOCKED", "Hồ sơ bệnh án đã bị khóa không thể duyệt đơn thuốc.");
        }

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            donThuoc.approve();
            donThuocKhoLuuTruThanhVien.update(donThuoc);
            if (vienPhiDongBo != null) {
                var synced = vienPhiDongBo.syncPrescriptionCharges(donThuoc, nguCanh.idNhanVien(), nguCanh.idCoSo());
                if (synced.isFailure()) {
                    var err = synced.getError().orElseThrow();
                    return KetQua.failure(err.ma(), err.thongDiep());
                }
            }
            HandlerKiemToanHoTro.appendSuccess(kiemToanThanhVien, nguCanh, command.nguCanhTacNhanKiemToan(),
                    KiemToanHanhDongMa.RX_APPROVED, KiemToanTaiNguyenLoai.PRESCRIPTION, donThuoc.getId());
            return KetQua.success(new ApproveDonThuocBienNhan(
                    donThuoc.getId(),
                    donThuoc.getMaLuotKham(),
                    donThuoc.getTrangThai(),
                    LocalDateTime.now()));
        });
    }

    private KetQua<ApproveDonThuocBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return HandlerQuyenHoTro.deny(kiemToanThanhVien, context, actor,
                "AUTH_ACCESS_DENIED", "Không được phép duyệt đơn thuốc trong phiên hiện tại.");
    }
}

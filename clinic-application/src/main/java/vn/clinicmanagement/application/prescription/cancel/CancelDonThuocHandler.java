package vn.clinicmanagement.application.prescription.cancel;
import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.billing.sync.DonThuocVienPhiDongBo;
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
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

public final class CancelDonThuocHandler extends BoXuLyCoPhanQuyen
        implements ICommandHandler<CancelDonThuocCommand, CancelDonThuocBienNhan> {
    private final IDonThuocRepository donThuocKhoLuuTruThanhVien;
    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;
    private final DonThuocVienPhiDongBo vienPhiDongBo;

    public CancelDonThuocHandler(
            IDonThuocRepository prescriptionRepository,
            ILuotKhamRepository visitRepository,
            ITransactionBoundary transactions,
            IKiemToanWriteRepository audit) {
        this(prescriptionRepository, visitRepository, transactions, audit, null);
    }

    public CancelDonThuocHandler(
            IDonThuocRepository prescriptionRepository,
            ILuotKhamRepository visitRepository,
            ITransactionBoundary transactions,
            IKiemToanWriteRepository audit,
            DonThuocVienPhiDongBo billingSync) {
        this.donThuocKhoLuuTruThanhVien = Objects.requireNonNull(prescriptionRepository, "prescriptionRepository");
        this.luotKhamKhoLuuTruThanhVien2 = Objects.requireNonNull(visitRepository, "visitRepository");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
        this.vienPhiDongBo = billingSync;
    }

    @Override
    public KetQua<CancelDonThuocBienNhan> handle(CancelDonThuocCommand command) {
        if (command == null || command.idDonThuoc() <= 0 || command.idBacSi() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin hủy đơn thuốc không hợp lệ.");
        }
        if (command.lyDoHuy() == null || command.lyDoHuy().trim().length() < 5) {
            return KetQua.failure("VALIDATION_ERROR", "Lý do hủy đơn thuốc phải có ít nhất 5 ký tự.");
        }

        PhanQuyenNguCanh nguCanh = command.nguCanhPhanQuyen();
        if (phamViDuLieu(nguCanh, "DON_THUOC", HanhDongQuyen.SUA).isEmpty()) {
            return deny(nguCanh, command.nguCanhTacNhanKiemToan());
        }

        Optional<DonThuoc> ketQuaDonThuoc = donThuocKhoLuuTruThanhVien.findTheoId(command.idDonThuoc());
        if (ketQuaDonThuoc.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy đơn thuốc.");
        }

        DonThuoc donThuoc = ketQuaDonThuoc.get();
        if (!duocPhep(nguCanh, "BENH_AN_DIEN_TU", HanhDongQuyen.THAO_TAC_LUOT_TOAN_KHOA)
                && donThuoc.getMaBacSi() > 0
                && donThuoc.getMaBacSi() != command.idBacSi()) {
            return KetQua.failure("DOCTOR_MISMATCH", "Chỉ bác sĩ kê đơn hoặc quản trị viên mới có quyền hủy đơn.");
        }
        if (donThuoc.getTrangThai() == TrangThaiDonThuoc.DA_XUAT_HET) {
            return KetQua.failure("ALREADY_DISPENSED", "Không thể hủy đơn thuốc đã xuất hết.");
        }
        if (donThuoc.getTrangThai() == TrangThaiDonThuoc.HUY) {
            return KetQua.failure("ALREADY_CANCELLED", "Đơn thuốc đã bị hủy trước đó.");
        }

        Optional<LuotKham> ketQuaLuotKham = luotKhamKhoLuuTruThanhVien2.findTheoId(donThuoc.getMaLuotKham());
        if (ketQuaLuotKham.isEmpty() || !isVisitInScope(nguCanh, ketQuaLuotKham.get(), "DON_THUOC", HanhDongQuyen.SUA)) {
            return deny(nguCanh, command.nguCanhTacNhanKiemToan());
        }
        if (ketQuaLuotKham.get().isEmrLocked()) {
            return KetQua.failure("EMR_LOCKED", "Hồ sơ bệnh án đã bị khóa không thể hủy đơn thuốc.");
        }

        String lyDoHuy2 = command.lyDoHuy().trim();
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            if (vienPhiDongBo != null) {
                var cancelled = vienPhiDongBo.cancelCacKhoanPhiDonThuoc(donThuoc, nguCanh.idNhanVien(), nguCanh.idCoSo());
                if (cancelled.isFailure()) {
                    var err = cancelled.getError().orElseThrow();
                    return KetQua.failure(err.ma(), err.thongDiep());
                }
            }
            donThuoc.cancel(lyDoHuy2);
            donThuocKhoLuuTruThanhVien.capNhat(donThuoc);
            GhiNhatKyKiemToan.appendSuccess(kiemToanThanhVien, nguCanh, command.nguCanhTacNhanKiemToan(),
                    KiemToanHanhDongMa.RX_CANCELLED, KiemToanTaiNguyenLoai.PRESCRIPTION, donThuoc.getId());
            return KetQua.success(new CancelDonThuocBienNhan(
                    donThuoc.getId(),
                    donThuoc.getMaLuotKham(),
                    lyDoHuy2,
                    donThuoc.getTrangThai(),
                    LocalDateTime.now()));
        });
    }

    private KetQua<CancelDonThuocBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return KiemTraQuyen.deny(kiemToanThanhVien, context, actor,
                "AUTH_ACCESS_DENIED", "Không được phép hủy đơn thuốc trong phiên hiện tại.");
    }
}

package vn.clinicmanagement.application.examination.start;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class StartKhamHandler implements CommandHandler<StartKhamCommand, StartKhamBienNhan> {
    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final TransactionBoundary quanLyGiaoDichThanhVien;
    private final KiemToanWriteConnection kiemToanThanhVien;

    public StartKhamHandler(ILuotKhamRepository visitRepository,
                            TransactionBoundary transactions,
                            KiemToanWriteConnection audit) {
        this.luotKhamKhoLuuTruThanhVien2 = Objects.requireNonNull(visitRepository, "visitRepository");
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions, "transactions");
        this.kiemToanThanhVien = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<StartKhamBienNhan> handle(StartKhamCommand command) {
        if (command == null || command.idLuotKham() <= 0 || command.idBacSi() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin bắt đầu khám không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = command.nguCanhPhanQuyen();
        if (nguCanh == null || !nguCanh.isValid()
                || !("DOCTOR".equals(nguCanh.maVaiTro()) || "ADMIN".equals(nguCanh.maVaiTro()))) {
            return deny(nguCanh, command.nguCanhTacNhanKiemToan());
        }

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            Optional<LuotKham> ketQuaLuotKham = luotKhamKhoLuuTruThanhVien2.getById(command.idLuotKham());
            if (ketQuaLuotKham.isEmpty()) {
                return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
            }

            LuotKham luotKham = ketQuaLuotKham.get();
            if (!HandlerQuyenHoTro.isVisitInScope(nguCanh, luotKham)) {
                return deny(nguCanh, command.nguCanhTacNhanKiemToan());
            }
            Integer truocMaBacSi = luotKham.getMaBacSi();
            luotKham.setMaBacSi(command.idBacSi());
            try {
                luotKham.startExam();
            } catch (IllegalStateException ex) {
                luotKham.setMaBacSi(truocMaBacSi);
                return KetQua.failure("INVALID_STATE", ex.getMessage());
            }

            luotKhamKhoLuuTruThanhVien2.update(luotKham);
            appendSuccessAudit(command.nguCanhTacNhanKiemToan(), nguCanh, command.idLuotKham());
            return KetQua.success(new StartKhamBienNhan(
                    luotKham.getId(), luotKham.getTrangThai(), luotKham.getThoiGianBatDauKham()));
        });
    }

    private KetQua<StartKhamBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        if (context != null && context.isValid()) {
            HandlerKiemToanHoTro.appendDenied(kiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
        }
        return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép bắt đầu khám trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, int visitId) {
        HandlerKiemToanHoTro.appendSuccess(kiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.EMR_STARTED, KiemToanTaiNguyenLoai.VISIT, visitId);
    }
}

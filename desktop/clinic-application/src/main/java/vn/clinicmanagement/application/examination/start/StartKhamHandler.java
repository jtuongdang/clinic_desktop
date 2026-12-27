package vn.clinicmanagement.application.examination.start;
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
import vn.clinicmanagement.application.common.interfaces.ICommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class StartKhamHandler extends BoXuLyCoPhanQuyen implements ICommandHandler<StartKhamCommand, StartKhamBienNhan> {
    private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public StartKhamHandler(ILuotKhamRepository visitRepository,
                            ITransactionBoundary transactions,
                            IKiemToanWriteRepository audit) {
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
        if (!phamViDuLieu(nguCanh, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA).isPresent()) {
            return deny(nguCanh, command.nguCanhTacNhanKiemToan());
        }

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            Optional<LuotKham> ketQuaLuotKham = luotKhamKhoLuuTruThanhVien2.findTheoId(command.idLuotKham());
            if (ketQuaLuotKham.isEmpty()) {
                return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
            }

            LuotKham luotKham = ketQuaLuotKham.get();
            if (!isVisitInScope(nguCanh, luotKham, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA)) {
                return deny(nguCanh, command.nguCanhTacNhanKiemToan());
            }
            if (phamViDuLieu(nguCanh, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA)
                    .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG::equals).isPresent()
                    && command.idBacSi() != nguCanh.idNhanVien()) {
                return deny(nguCanh, command.nguCanhTacNhanKiemToan());
            }
            Integer truocMaBacSi = luotKham.getMaBacSi();
            var truocTrangThai = luotKham.getTrangThai();
            var truocBatDau = luotKham.getThoiGianBatDauKham();
            var truocSuKien = luotKham.getDomainEvents();
            luotKham.setMaBacSi(command.idBacSi());
            try {
                luotKham.startExam();
            } catch (IllegalStateException ex) {
                luotKham.setMaBacSi(truocMaBacSi);
                return KetQua.failure("INVALID_STATE", ex.getMessage());
            }

            try {
                luotKhamKhoLuuTruThanhVien2.capNhat(luotKham);
            } catch (IllegalStateException ex) {
                luotKham.setMaBacSi(truocMaBacSi);
                luotKham.setTrangThai(truocTrangThai);
                luotKham.setThoiGianBatDauKham(truocBatDau);
                luotKham.clearDomainEvents();
                truocSuKien.forEach(luotKham::registerDomainEvent);
                return KetQua.failure("EXAM_START_CONFLICT", ex.getMessage());
            }
            appendSuccessAudit(command.nguCanhTacNhanKiemToan(), nguCanh, command.idLuotKham());
            return KetQua.success(new StartKhamBienNhan(
                    luotKham.getId(), luotKham.getTrangThai(), luotKham.getThoiGianBatDauKham()));
        });
    }

    private KetQua<StartKhamBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        if (context != null && context.isValid()) {
            GhiNhatKyKiemToan.appendDenied(kiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
        }
        return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép bắt đầu khám trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, int visitId) {
        GhiNhatKyKiemToan.appendSuccess(kiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.EMR_STARTED, KiemToanTaiNguyenLoai.VISIT, visitId);
    }
}

package vn.clinicmanagement.application.examination.cancel;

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
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.time.Instant;

public final class CancelLuotKhamHandler implements CommandHandler<CancelLuotKhamCommand, CancelLuotKhamBienNhan> {
    private final ILuotKhamRepository cacLuotKhamThanhVien;
    private final TransactionBoundary quanLyGiaoDichThanhVien;
    private final KiemToanWriteConnection kiemToanThanhVien;

    public CancelLuotKhamHandler(ILuotKhamRepository visits, TransactionBoundary transactions, KiemToanWriteConnection audit) {
        this.cacLuotKhamThanhVien = visits;
        this.quanLyGiaoDichThanhVien = transactions;
        this.kiemToanThanhVien = audit;
    }

    @Override
    public KetQua<CancelLuotKhamBienNhan> handle(CancelLuotKhamCommand command) {
        if (command == null) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin hủy lượt khám không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = command.nguCanhPhanQuyen();
        if (nguCanh == null || !("RECEPTIONIST".equals(nguCanh.maVaiTro())
                || "DOCTOR".equals(nguCanh.maVaiTro())
                || "ADMIN".equals(nguCanh.maVaiTro()))) {
            return deny(nguCanh, command.nguCanhTacNhanKiemToan());
        }
        if (command.lyDoHuy() == null || command.lyDoHuy().isBlank()) {
            return KetQua.failure("VALIDATION_ERROR", "Lý do hủy không được để trống.");
        }
        if (command.idLuotKham() <= 0) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
        }

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            var ketQuaLuotKham = cacLuotKhamThanhVien.getById(command.idLuotKham());
            if (ketQuaLuotKham.isEmpty()) {
                return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
            }

            LuotKham luotKham = ketQuaLuotKham.get();
            if (!HandlerQuyenHoTro.isVisitInScope(nguCanh, luotKham)) {
                return deny(nguCanh, command.nguCanhTacNhanKiemToan());
            }
            TrangThaiLuotKham trangThaiHienTai = luotKham.getTrangThai();
            if (trangThaiHienTai == TrangThaiLuotKham.DA_HUY) {
                return KetQua.failure("INVALID_STATE", "Lượt khám này đã được hủy trước đó.");
            }
            if (trangThaiHienTai == TrangThaiLuotKham.HOAN_THANH) {
                return KetQua.failure("INVALID_STATE", "Không thể hủy lượt khám đã hoàn thành.");
            }

            luotKham.setTrangThai(TrangThaiLuotKham.DA_HUY);
            luotKham.markAsUpdated(nguCanh.idNhanVien());
            cacLuotKhamThanhVien.update(luotKham);
            appendSuccessAudit(command.nguCanhTacNhanKiemToan(), nguCanh, command.idLuotKham());
            return KetQua.success(new CancelLuotKhamBienNhan(command.idLuotKham()));
        });
    }

    private KetQua<CancelLuotKhamBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        if (context != null && actor != null) {
            HandlerKiemToanHoTro.appendDenied(kiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
        }
        return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép hủy lượt khám trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, int visitId) {
        HandlerKiemToanHoTro.appendSuccess(kiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.VISIT_TRANSFERRED, KiemToanTaiNguyenLoai.VISIT, visitId);
    }
}

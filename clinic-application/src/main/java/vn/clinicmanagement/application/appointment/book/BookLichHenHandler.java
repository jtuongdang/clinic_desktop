package vn.clinicmanagement.application.appointment.book;

import vn.clinicmanagement.application.appointment.LichHenBienNhan;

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
import vn.clinicmanagement.domain.appointment.LichHen;
import vn.clinicmanagement.domain.common.enums.TrangThaiLichHen;
import vn.clinicmanagement.domain.repositories.ILichHenRepository;

import java.time.Instant;

public final class BookLichHenHandler implements CommandHandler<BookLichHenCommand, LichHenBienNhan> {
    private final ILichHenRepository cacLichHenThanhVien;
    private final TransactionBoundary quanLyGiaoDichThanhVien;
    private final KiemToanWriteConnection kiemToanThanhVien;

    public BookLichHenHandler(ILichHenRepository appointments, TransactionBoundary transactions,
                                  KiemToanWriteConnection audit) {
        this.cacLichHenThanhVien = appointments;
        this.quanLyGiaoDichThanhVien = transactions;
        this.kiemToanThanhVien = audit;
    }

    @Override
    public KetQua<LichHenBienNhan> handle(BookLichHenCommand command) {
        if (command == null || command.idBenhNhan() <= 0 || command.idBacSi() <= 0 || command.idCoSo() <= 0
                || command.gioBatDau() == null || command.gioKetThuc() == null) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin đặt lịch không hợp lệ.");
        }
        if (!command.gioBatDau().isBefore(command.gioKetThuc())) {
            return KetQua.failure("VALIDATION_ERROR", "Khung giờ hẹn không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = command.nguCanhPhanQuyen();
        KiemToanTacNhanNguCanh nguoiThucHien = command.nguCanhTacNhanKiemToan();
        if (!isAuthorized(nguCanh, nguoiThucHien, command.idCoSo())) {
            return deny(nguCanh, nguoiThucHien);
        }

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            if (cacLichHenThanhVien.countAppointmentsInSlot(command.idBacSi(), command.gioBatDau(), command.gioKetThuc()) > 0) {
                return KetQua.failure("SLOT_UNAVAILABLE",
                        "Bác sĩ đã có lịch hẹn trong khung giờ này. Không được phép đặt trùng.");
            }

            LichHen lichHen = new LichHen(command.idBenhNhan(), command.idBacSi(), command.idCoSo(),
                    command.idKhoa(), command.gioBatDau(), command.gioKetThuc(), command.lyDo(),
                    command.nguonDatLich(), nguCanh.idNhanVien());
            lichHen.setTrangThai(TrangThaiLichHen.CHO_XAC_NHAN);
            cacLichHenThanhVien.add(lichHen);
            appendSuccessAudit(nguoiThucHien, nguCanh, command.idBenhNhan());
            return KetQua.success(new LichHenBienNhan(lichHen.getId(), lichHen.getTrangThai()));
        });
    }

    private static boolean isAuthorized(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int facilityId) {
        return HandlerQuyenHoTro.isSameActor(context, actor)
                && (context.maVaiTro().equals("RECEPTIONIST") || context.maVaiTro().equals("ADMIN"))
                && context.idCoSo() == facilityId;
    }

    private KetQua<LichHenBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        if (context != null && context.isValid() && actor != null) {
            HandlerKiemToanHoTro.appendDenied(kiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
        }
        return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép đặt lịch trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, int patientId) {
        HandlerKiemToanHoTro.appendSuccess(kiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.VISIT_REGISTERED, KiemToanTaiNguyenLoai.PATIENT, patientId);
    }
}

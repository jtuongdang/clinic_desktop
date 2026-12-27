package vn.clinicmanagement.application.appointment.book;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.appointment.LichHenBienNhan;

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
import vn.clinicmanagement.domain.appointment.LichHen;
import vn.clinicmanagement.domain.common.enums.TrangThaiLichHen;
import vn.clinicmanagement.domain.repositories.ILichHenRepository;

import java.time.Instant;

public final class BookLichHenHandler extends BoXuLyCoPhanQuyen implements ICommandHandler<BookLichHenCommand, LichHenBienNhan> {
    private final ILichHenRepository cacLichHenThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public BookLichHenHandler(ILichHenRepository appointments, ITransactionBoundary transactions,
                                  IKiemToanWriteRepository audit) {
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
        if (!isAuthorized(nguCanh, nguoiThucHien, command.idCoSo(), command.idKhoa())) {
            return deny(nguCanh, nguoiThucHien);
        }

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            if (cacLichHenThanhVien.countLichHenTrongKhungGio(command.idBacSi(), command.gioBatDau(), command.gioKetThuc()) > 0) {
                return KetQua.failure("SLOT_UNAVAILABLE",
                        "Bác sĩ đã có lịch hẹn trong khung giờ này. Không được phép đặt trùng.");
            }

            LichHen lichHen = new LichHen(command.idBenhNhan(), command.idBacSi(), command.idCoSo(),
                    command.idKhoa(), command.gioBatDau(), command.gioKetThuc(), command.lyDo(),
                    command.nguonDatLich(), nguCanh.idNhanVien());
            lichHen.setTrangThai(TrangThaiLichHen.CHO_XAC_NHAN);
            cacLichHenThanhVien.them(lichHen);
            appendSuccessAudit(nguoiThucHien, nguCanh, command.idBenhNhan());
            return KetQua.success(new LichHenBienNhan(lichHen.getId(), lichHen.getTrangThai()));
        });
    }

    private boolean isAuthorized(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int facilityId, int khoaId) {
        return KiemTraQuyen.isSameActor(context, actor)
                && context.idCoSo() == facilityId && khoaId > 0
                && (context.idKhoa() == khoaId || coQuyenToanCoSo(context, "LICH_HEN", HanhDongQuyen.TAO))
                && phamViDuLieu(context, "LICH_HEN", HanhDongQuyen.TAO)
                        .filter(scope -> scope != vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG)
                        .isPresent();
    }

    private KetQua<LichHenBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        if (context != null && context.isValid() && actor != null) {
            GhiNhatKyKiemToan.appendDenied(kiemToanThanhVien, context, actor, null, null, KiemToanLyDoMa.AUTH_FORBIDDEN);
        }
        return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép đặt lịch trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, int patientId) {
        GhiNhatKyKiemToan.appendSuccess(kiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.VISIT_REGISTERED, KiemToanTaiNguyenLoai.PATIENT, patientId);
    }
}

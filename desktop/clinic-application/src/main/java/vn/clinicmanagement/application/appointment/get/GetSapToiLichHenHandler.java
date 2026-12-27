package vn.clinicmanagement.application.appointment.get;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.appointment.LichHenTongHopDTO;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.appointment.LichHen;
import vn.clinicmanagement.domain.repositories.ILichHenRepository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Xử lý `GetUpcomingAppointmentsQuery`: kiểm tra quyền và dữ liệu bệnh nhân, ánh xạ sang `AppointmentSummaryDto`, sau đó ghi nhật ký kiểm toán.
 */
public final class GetSapToiLichHenHandler extends BoXuLyCoPhanQuyen
        implements IQueryHandler<GetSapToiLichHenQuery, List<LichHenTongHopDTO>> {


    private final ILichHenRepository lichHenKhoLuuTru;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;

    public GetSapToiLichHenHandler(
            ILichHenRepository appointmentRepository,
            IKiemToanWriteRepository auditWritePort) {
        this.lichHenKhoLuuTru = Objects.requireNonNull(appointmentRepository, "appointmentRepository");
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
    }

    @Override
    public KetQua<List<LichHenTongHopDTO>> handle(GetSapToiLichHenQuery query) {
        if (query == null || query.idBenhNhan() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Mã bệnh nhân không hợp lệ.");
        }

        PhanQuyenNguCanh nguCanh = query.nguCanhPhien() != null
                ? query.nguCanhPhien()
                : query.authorizationContext();

        var phamVi = phamViDuLieu(nguCanh, "LICH_HEN", HanhDongQuyen.XEM);
        if (phamVi.isEmpty() || !isAuthorized(nguCanh, query.nguCanhTacNhanKiemToan())) {
            emitDeniedAudit(nguCanh, query.nguCanhTacNhanKiemToan());
            return KetQua.failure("AUTH_ACCESS_DENIED", "Không có quyền xem danh sách lịch hẹn.");
        }

        try {
            List<LichHen> cacLichHen = lichHenKhoLuuTru.getLichHenSapToi(query.idBenhNhan());
            List<LichHenTongHopDTO> cacDto = (cacLichHen != null ? cacLichHen : List.<LichHen>of())
                    .stream()
                    .filter(Objects::nonNull)
                    .filter(lichHen -> lichHen.getMaCoSo() == nguCanh.idCoSo())
                    .filter(lichHen -> switch (phamVi.get()) {
                        case CO_SO -> true;
                        case KHOA_PHONG -> Objects.equals(lichHen.getMaKhoa(), nguCanh.idKhoa());
                        case PHAN_CONG -> lichHen.getMaBacSi() == nguCanh.idNhanVien();
                        default -> false;
                    })
                    .map(this::toSummaryDto)
                    .toList();

            emitSuccessAudit(nguCanh, query.nguCanhTacNhanKiemToan(), query.idBenhNhan());
            return KetQua.success(cacDto);
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure(
                    "GET_UPCOMING_APPOINTMENTS",
                    "REPOSITORY_FAILURE",
                    correlationId(query),
                    ex);
            return KetQua.failure("GET_UPCOMING_APPOINTMENTS_FAILED", "Không thể tải danh sách lịch hẹn.");
        }
    }

    private boolean isAuthorized(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        if (context == null || !context.isValid()) {
            return false;
        }
        String vaiTroDaChuanHoa = normalizeRoleCode(context.maVaiTro());
        if (actor != null) {
            if (actor.idNhanVien() != context.idNhanVien()
                    || actor.idVaiTro() != context.idVaiTro()
                    || !Objects.equals(normalizeRoleCode(actor.maVaiTro()), vaiTroDaChuanHoa)
                    || actor.idCoSo() != context.idCoSo()
                    || actor.idKhoa() != context.idKhoa()) {
                return false;
            }
        }
        return true;
    }

    private void emitDeniedAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        if (congGhiKiemToanThanhVien == null) return;
        try {
            Integer maNguoiThucHien = null;
            if (context != null && context.idNhanVien() > 0) {
                maNguoiThucHien = context.idNhanVien();
            } else if (actor != null && actor.idNhanVien() > 0) {
                maNguoiThucHien = actor.idNhanVien();
            }

            Integer maVaiTro = null;
            if (context != null && context.idVaiTro() > 0) {
                maVaiTro = context.idVaiTro();
            } else if (actor != null && actor.idVaiTro() > 0) {
                maVaiTro = actor.idVaiTro();
            }

            String maVaiTro2 = (context != null) ? normalizeRoleCode(context.maVaiTro())
                    : (actor != null ? normalizeRoleCode(actor.maVaiTro()) : null);
            if (maVaiTro == null || maVaiTro2 == null) {
                maVaiTro = null;
                maVaiTro2 = null;
            }

            Integer maCoSo = null;
            if (context != null && context.idCoSo() > 0) {
                maCoSo = context.idCoSo();
            } else if (actor != null && actor.idCoSo() > 0) {
                maCoSo = actor.idCoSo();
            }

            Integer maKhoa = null;
            if (context != null && context.idKhoa() > 0) {
                maKhoa = context.idKhoa();
            } else if (actor != null && actor.idKhoa() > 0) {
                maKhoa = actor.idKhoa();
            }
            String maMayTram = (actor != null) ? actor.idMayTram() : null;
            UUID maLienKet = (actor != null && actor.maTuongQuan() != null) ? actor.maTuongQuan()
                    : (context != null && context.idPhien() != null ? context.idPhien() : UUID.randomUUID());

            HeThongKiemToanNhapLieu banGhi = new HeThongKiemToanNhapLieu(
                    maNguoiThucHien,
                    maVaiTro,
                    maVaiTro2,
                    maCoSo,
                    maKhoa,
                    KiemToanHanhDongMa.AUTH_ACCESS_DENIED,
                    null,
                    null,
                    KiemToanKetQua.DENIED,
                    KiemToanLyDoMa.AUTH_FORBIDDEN,
                    Instant.now(),
                    maMayTram,
                    maLienKet
            );
            congGhiKiemToanThanhVien.recordDocLap(banGhi);
        } catch (RuntimeException ignored) { 
            // Nếu ghi kiểm toán thất bại, trả về kết quả an toàn.
        }
    }

    private void emitSuccessAudit(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor, int patientId) {
        if (congGhiKiemToanThanhVien == null || context == null) return;
        GhiNhatKyKiemToan.appendIndependent(congGhiKiemToanThanhVien, context, actor,
                KiemToanHanhDongMa.PATIENT_VIEW, KiemToanTaiNguyenLoai.PATIENT, patientId,
                KiemToanKetQua.SUCCESS, null);
    }

    private LichHenTongHopDTO toSummaryDto(LichHen entity) {
        int maLichHen = (entity.getId() != null) ? entity.getId() : 0;
        int maBacSi = entity.getMaBacSi();
        int maCoSo = entity.getMaCoSo();
        Integer maKhoa = entity.getMaKhoa();
        LocalDateTime gioBatDau = entity.getThoiGianBatDau();
        LocalDateTime gioKetThuc = entity.getThoiGianKetThuc();
        String trangThai = (entity.getTrangThai() != null) ? entity.getTrangThai().name() : null;
        String lyDo = entity.getLyDo();
        String nguonDatLich = entity.getNguonDat();

        return new LichHenTongHopDTO(
                maLichHen,
                maBacSi,
                maCoSo,
                maKhoa,
                gioBatDau,
                gioKetThuc,
                trangThai,
                lyDo,
                nguonDatLich
        );
    }

    private static String normalizeRoleCode(String roleCode) {
        if (roleCode == null || roleCode.isBlank()) return null;
        return roleCode.trim().toUpperCase(Locale.ROOT);
    }

    private static String correlationId(GetSapToiLichHenQuery query) {
        if (query == null) return null;
        if (query.nguCanhTacNhanKiemToan() != null && query.nguCanhTacNhanKiemToan().maTuongQuan() != null) {
            return query.nguCanhTacNhanKiemToan().maTuongQuan().toString();
        }
        if (query.nguCanhPhien() != null && query.nguCanhPhien().idPhien() != null) {
            return query.nguCanhPhien().idPhien().toString();
        }
        return null;
    }
}

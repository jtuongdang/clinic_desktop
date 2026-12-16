package vn.clinicmanagement.application.examination.transfer;

import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.common.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.examination.TransferLyDoMa;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class TransferLuotKhamHandler implements CommandHandler<TransferLuotKhamCommand, TransferLuotKhamBienNhan> {
    private final ILuotKhamRepository visitRepository;
    private final IPhongKhamRepository roomRepository;
    private final TransactionBoundary transactions;
    private final KiemToanWriteConnection audit;

    public TransferLuotKhamHandler(ILuotKhamRepository visitRepository,
                                IPhongKhamRepository roomRepository,
                                TransactionBoundary transactions,
                                KiemToanWriteConnection audit) {
        this.visitRepository = Objects.requireNonNull(visitRepository, "visitRepository");
        this.roomRepository = Objects.requireNonNull(roomRepository, "roomRepository");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.audit = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<TransferLuotKhamBienNhan> handle(TransferLuotKhamCommand command) {
        if (command == null || command.visitId() <= 0 || command.destinationRoomId() <= 0) {
            return KetQua.failure("COMMAND_INVALID", "Yêu cầu chuyển phòng không hợp lệ.");
        }

        PhanQuyenNguCanh context = command.context() != null ? command.context() : command.authorizationContext();
        TransferLyDoMa reasonCode = command.reasonCode();

        if (context == null || !context.isValid() || reasonCode == null || !reasonCode.isEligibleRole(context.roleCode())) {
            return deny(context, command.auditActorContext(), KiemToanLyDoMa.AUTH_FORBIDDEN);
        }

        Optional<LuotKham> visitOpt = visitRepository.getById(command.visitId());
        if (visitOpt.isEmpty()) {
            return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
        }
        LuotKham visit = visitOpt.get();

        if (!HandlerQuyenHoTro.isVisitInScope(context, visit)) {
            return deny(context, command.auditActorContext(), KiemToanLyDoMa.SCOPE_MISMATCH);
        }
        if (visit.isEmrLocked()) return KetQua.failure("EMR_LOCKED", "Bệnh án đã khóa, không thể chuyển phòng.");
        if ("DOCTOR".equals(context.roleCode()) && visit.getMaBacSi() != null
                && visit.getMaBacSi() != context.employeeId()) {
            return KetQua.failure("DOCTOR_MISMATCH", "Chỉ bác sĩ phụ trách mới có quyền chuyển phòng khám.");
        }
        if (visit.getTrangThai() == TrangThaiLuotKham.CHO_CLS) {
            return KetQua.failure("WAITING_CLS", "Lượt khám đang chờ cận lâm sàng. Vui lòng xử lý các chỉ định trước khi chuyển phòng.");
        }
        if (visit.isDeleted() || (visit.getTrangThai() != TrangThaiLuotKham.CHO_KHAM && !visit.isActiveExamination())) {
            return KetQua.failure("INVALID_STATE", "Lượt khám không ở trạng thái có thể chuyển phòng.");
        }

        Optional<PhongKham> roomOpt = roomRepository.getById(command.destinationRoomId());
        if (roomOpt.isEmpty()) {
            return KetQua.failure("ROOM_UNAVAILABLE", "Phòng khám đích không hợp lệ hoặc không hoạt động.");
        }
        PhongKham destinationRoom = roomOpt.get();
        if (!destinationRoom.isHoatDong() || destinationRoom.isDeleted()
                || destinationRoom.getKhoa() == null
                || destinationRoom.getKhoa().getId() == null
                || destinationRoom.getKhoa().getId() <= 0
                || destinationRoom.getMaKhoa() != destinationRoom.getKhoa().getId()
                || !destinationRoom.getKhoa().isHoatDong() || destinationRoom.getKhoa().isDeleted()
                || destinationRoom.getKhoa().getCoSo() == null
                || destinationRoom.getKhoa().getCoSo().getId() == null
                || destinationRoom.getKhoa().getCoSo().getId() != context.facilityId()) {
            return KetQua.failure("ROOM_UNAVAILABLE", "Phòng khám đích không hợp lệ hoặc không hoạt động.");
        }

        if (visit.getMaPhongKham() != null && visit.getMaPhongKham().intValue() == command.destinationRoomId()) {
            return KetQua.failure("SAME_ROOM", "Phòng khám đích trùng với phòng khám hiện tại.");
        }

        int previousRoomId = visit.getMaPhongKham() != null ? visit.getMaPhongKham() : 0;
        int destinationDepartmentId = destinationRoom.getKhoa().getId();
        int previousDepartmentId = visit.getMaKhoa();
        Integer previousRoom = visit.getMaPhongKham();
        var previousDepartment = visit.getKhoa();
        var previousRoomEntity = visit.getPhongKham();
        String previousReason = visit.getLyDoChuyenTuyen();
        var previousDoctor = visit.getMaBacSi();
        var previousDoctorEntity = visit.getBacSi();
        var previousStatus = visit.getTrangThai();
        var previousDirection = visit.getHuongXuTri();
        var previousStart = visit.getThoiGianBatDauKham();
        var previousEnd = visit.getThoiGianKetThucKham();
        var previousFollowUp = visit.getNgayHenTaiKham();
        KetQua<TransferLuotKhamBienNhan> result;
        try {
            result = transactions.inTransaction(() -> {
                try {
                    visit.setMaKhoa(destinationDepartmentId);
                    visit.setMaPhongKham(command.destinationRoomId());
                    visit.setKhoa(destinationRoom.getKhoa());
                    visit.setPhongKham(destinationRoom);
                    visit.setMaBacSi(null);
                    visit.setBacSi(null);
                    visit.setTrangThai(TrangThaiLuotKham.CHO_KHAM);
                    visit.setHuongXuTri(vn.clinicmanagement.domain.common.enums.HuongXuTri.CHUYEN_CHUYEN_KHOA);
                    visit.setThoiGianBatDauKham(null);
                    visit.setThoiGianKetThucKham(null);
                    visit.setNgayHenTaiKham(null);
                    applyTransferReason(visit, reasonCode, command.transferNote());
                    visitRepository.update(visit);

                    audit.appendInCurrentTransaction(new HeThongKiemToanNhapLieu(
                            context.employeeId(),
                            context.roleId(),
                            context.roleCode(),
                            context.facilityId(),
                            destinationDepartmentId,
                            KiemToanHanhDongMa.VISIT_TRANSFERRED,
                            KiemToanTaiNguyenLoai.VISIT,
                            command.destinationRoomId(),
                            KiemToanKetQua.SUCCESS,
                            null,
                            Instant.now(),
                            command.auditActorContext() != null ? command.auditActorContext().workstationId() : null,
                            command.auditActorContext() != null ? command.auditActorContext().correlationId() : UUID.randomUUID()));

                    return KetQua.success(new TransferLuotKhamBienNhan(
                            visit.getId() != null ? visit.getId() : command.visitId(),
                            previousRoomId,
                            command.destinationRoomId(),
                            reasonCode,
                            command.transferNote()));
                } catch (RuntimeException ex) {
                    return KetQua.failure("TRANSFER_FAILED", "Không thể hoàn tất chuyển phòng khám: " + ex.getMessage());
                }
            });
        } catch (RuntimeException ex) {
            result = KetQua.failure("TRANSFER_FAILED", "Không thể hoàn tất chuyển phòng khám. Vui lòng tải lại và thử lại.");
        }
        if (result == null || result.isFailure()) {
            // JDBC rolls back storage; restore the loaded entity too (including in-memory repositories).
            visit.setMaKhoa(previousDepartmentId);
            visit.setMaPhongKham(previousRoom);
            visit.setKhoa(previousDepartment);
            visit.setPhongKham(previousRoomEntity);
            visit.setLyDoChuyenTuyen(previousReason);
            visit.setMaBacSi(previousDoctor);
            visit.setBacSi(previousDoctorEntity);
            visit.setTrangThai(previousStatus);
            visit.setHuongXuTri(previousDirection);
            visit.setThoiGianBatDauKham(previousStart);
            visit.setThoiGianKetThucKham(previousEnd);
            visit.setNgayHenTaiKham(previousFollowUp);
        }
        return result != null ? result : KetQua.failure("TRANSFER_FAILED", "Không nhận được kết quả chuyển phòng khám.");
    }

    private static void applyTransferReason(LuotKham visit, TransferLyDoMa reasonCode, String transferNote) {
        String formattedReason = reasonCode.name();
        if (transferNote != null && !transferNote.isBlank()) {
            formattedReason += ": " + transferNote.trim();
        }
        String currentReason = visit.getLyDoChuyenTuyen();
        if (currentReason == null || currentReason.isBlank()) {
            visit.setLyDoChuyenTuyen(formattedReason);
        } else {
            visit.setLyDoChuyenTuyen(currentReason + "; " + formattedReason);
        }
    }

    private KetQua<TransferLuotKhamBienNhan> deny(PhanQuyenNguCanh context,
                                              KiemToanTacNhanNguCanh auditActor,
                                              KiemToanLyDoMa reasonCode) {
        if (context != null && context.isValid()) {
            HandlerKiemToanHoTro.appendDenied(audit, context, auditActor, null, null, reasonCode);
        }
        return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép thực hiện chuyển phòng khám.");
    }
}

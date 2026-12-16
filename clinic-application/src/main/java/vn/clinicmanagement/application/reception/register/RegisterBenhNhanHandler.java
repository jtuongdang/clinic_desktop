package vn.clinicmanagement.application.reception.register;

import vn.clinicmanagement.application.common.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.PhanQuyenYeuCau;
import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.reception.DangKyBienNhan;
import vn.clinicmanagement.application.reception.TiepDonHangDoiConnection;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.patient.BenhNhanDinhDanhXungDotNgoaiLe;
import vn.clinicmanagement.domain.repositories.IBaoHiemRepository;
import vn.clinicmanagement.domain.repositories.IBenhNhanCoSoRepository;
import vn.clinicmanagement.domain.repositories.IBenhNhanRepository;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;
import vn.clinicmanagement.domain.service.DanhMucDichVu;

import java.time.Instant;

public final class RegisterBenhNhanHandler implements CommandHandler<RegisterBenhNhanCommand, DangKyBienNhan> {
    private final IBenhNhanRepository patients;
    private final IBenhNhanCoSoRepository patientFacilities;
    private final IBaoHiemRepository insuranceCards;
    private final IPhongKhamRepository rooms;
    private final TiepDonHangDoiConnection receptionQueue;
    private final TransactionBoundary transactions;
    private final KiemToanWriteConnection audit;
    private final PhanQuyenDichVu authorization;
    private final IChiDinhDichVuRepository serviceRepository;
    /** Kho hóa đơn được dùng để lập khoản phí đăng ký trong cùng giao dịch tiếp đón. */
    private final IHoaDonRepository invoiceRepository;

    public RegisterBenhNhanHandler(IBenhNhanRepository patients, IBenhNhanCoSoRepository patientFacilities,
                                   IBaoHiemRepository insuranceCards,
                                   IPhongKhamRepository rooms, TiepDonHangDoiConnection receptionQueue,
                                   TransactionBoundary transactions, KiemToanWriteConnection audit,
                                   PhanQuyenDichVu authorization) {
        this(patients, patientFacilities, insuranceCards, rooms, receptionQueue,
                transactions, audit, authorization, null, null);
    }

    public RegisterBenhNhanHandler(IBenhNhanRepository patients, IBenhNhanCoSoRepository patientFacilities,
                                   IBaoHiemRepository insuranceCards,
                                   IPhongKhamRepository rooms, TiepDonHangDoiConnection receptionQueue,
                                   TransactionBoundary transactions, KiemToanWriteConnection audit,
                                   PhanQuyenDichVu authorization, IChiDinhDichVuRepository serviceRepository) {
        this(patients, patientFacilities, insuranceCards, rooms, receptionQueue, transactions,
                audit, authorization, serviceRepository, null);
    }

    public RegisterBenhNhanHandler(IBenhNhanRepository patients, IBenhNhanCoSoRepository patientFacilities,
                                   IBaoHiemRepository insuranceCards, IPhongKhamRepository rooms,
                                   TiepDonHangDoiConnection receptionQueue, TransactionBoundary transactions,
                                   KiemToanWriteConnection audit, PhanQuyenDichVu authorization,
                                   IChiDinhDichVuRepository serviceRepository, IHoaDonRepository invoiceRepository) {
        this.patients = patients;
        this.patientFacilities = patientFacilities;
        this.insuranceCards = insuranceCards;
        this.rooms = rooms;
        this.receptionQueue = receptionQueue;
        this.transactions = transactions;
        this.audit = audit;
        this.authorization = authorization;
        this.serviceRepository = serviceRepository;
        this.invoiceRepository = invoiceRepository;
    }

    @Override
    public KetQua<DangKyBienNhan> handle(RegisterBenhNhanCommand command) {
        String validationError = RegisterBenhNhanValidator.validate(command);
        if (validationError != null) return KetQua.failure("PATIENT_VALIDATION", validationError);

        PhanQuyenNguCanh context = command.authorizationContext();
        boolean existing = RegisterBenhNhanValidator.isExistingPatient(command.patient());
        HanhDongQuyen patientAction = existing ? HanhDongQuyen.SUA : HanhDongQuyen.TAO;
        if (!isAuthorized(context, "PATIENT", patientAction)
                || !isAuthorized(context, "RECEPTION", HanhDongQuyen.TAO)) {
            return deny(context, command.auditActorContext(), KiemToanLyDoMa.AUTH_FORBIDDEN);
        }

        return transactions.inTransaction(() -> {
            try {
                BenhNhan patient = command.patient();
                PhongKham room = rooms.getById(command.roomId()).orElse(null);
                if (room == null || !room.isHoatDong() || room.getKhoa() == null || room.getKhoa().getId() == null
                        || room.getKhoa().getCoSo() == null || room.getKhoa().getCoSo().getId() == null) {
                    return KetQua.failure("ROOM_UNAVAILABLE", "Phòng khám không hoạt động hoặc chưa gắn với cơ sở/khoa.");
                }
                boolean facilityWideReception = "RECEPTIONIST".equals(context.roleCode())
                        || "ADMIN".equals(context.roleCode());
                if (room.getKhoa().getCoSo().getId() != context.facilityId()
                        || (!facilityWideReception && (room.getKhoa().getId() != context.departmentId()
                        || room.getMaKhoa() != context.departmentId()))) {
                    return deny(context, command.auditActorContext(), KiemToanLyDoMa.SCOPE_MISMATCH);
                }
                int targetDepartmentId = facilityWideReception ? room.getKhoa().getId() : context.departmentId();

                Integer serviceId = command.serviceId();
                if (serviceRepository == null) return KetQua.failure("SERVICE_UNAVAILABLE", "Chưa kết nối được danh mục dịch vụ khám. Vui lòng thử tải lại.");
                DanhMucDichVu resolvedService = null;
                if (serviceId != null) {
                    try { resolvedService = serviceRepository.getDichVuById(serviceId).orElse(null); }
                    catch (RuntimeException error) {
                        UngDungThatBaiChanDoanLoi.logUnexpectedFailure("RECEPTION_VALIDATE_SERVICE", "SERVICE_CATALOG_FAILED",
                                command.auditActorContext().correlationId().toString(), error);
                        return KetQua.failure("SERVICE_CATALOG_FAILED", "Không thể kiểm tra danh mục dịch vụ khám. Vui lòng bấm Làm Mới và thử lại.");
                    }
                    if (resolvedService == null || !resolvedService.isHoatDong() || resolvedService.getLoaiDichVu() != LoaiDichVu.KHAM) {
                        return KetQua.failure("SERVICE_UNAVAILABLE",
                                "Dịch vụ khám không tồn tại, không đúng loại khám hoặc đã ngừng hoạt động.");
                    }
                }

                if (existing) {
                    var scopedPatient = patients.getByIdInScope(patient.getId(), context.facilityId(), context.departmentId());
                    if (scopedPatient.isEmpty()) {
                        return deny(context, command.auditActorContext(), KiemToanLyDoMa.SCOPE_MISMATCH);
                    }
                    patient = scopedPatient.get();
                    RegisterBenhNhanValidator.applyPatientForm(patient, command.patient());
                    patient.setUpdatedBy(command.createdBy());
                    patients.update(patient);
                } else {
                    patient.setDienThoai(RegisterBenhNhanValidator.normalizeOptionalPhone(patient.getDienThoai()));
                    patient.setNguoiLienHeDienThoai(RegisterBenhNhanValidator.normalizeOptionalPhone(patient.getNguoiLienHeDienThoai()));
                    patient.setCreatedBy(command.createdBy());
                    patients.add(patient);
                }

                if (!hasPositiveId(patient.getId())) return invalidStoredId("hồ sơ người bệnh");
                appendAudit(command.auditActorContext(), context,
                        existing ? KiemToanHanhDongMa.PATIENT_UPDATED : KiemToanHanhDongMa.PATIENT_CREATED,
                        KiemToanTaiNguyenLoai.PATIENT, patient.getId());

                BaoHiem submittedCard = command.insurance();
                if (RegisterBenhNhanValidator.hasInsuranceNumber(submittedCard)) {
                    var currentCard = insuranceCards.getLatestByPatientId(patient.getId());
                    if (currentCard.isPresent()) {
                        BaoHiem card = currentCard.get();
                        if (!hasPositiveId(card.getId())) return invalidStoredId("thẻ BHYT");
                        RegisterBenhNhanValidator.applyInsuranceForm(card, submittedCard);
                        card.setUpdatedBy(command.createdBy());
                        insuranceCards.update(card);
                        appendAudit(command.auditActorContext(), context, KiemToanHanhDongMa.INSURANCE_UPDATED,
                                KiemToanTaiNguyenLoai.INSURANCE, card.getId());
                    } else {
                        submittedCard.setMaBenhNhan(patient.getId());
                        submittedCard.setCreatedBy(command.createdBy());
                        insuranceCards.add(submittedCard);
                        if (!hasPositiveId(submittedCard.getId())) return invalidStoredId("thẻ BHYT");
                        appendAudit(command.auditActorContext(), context, KiemToanHanhDongMa.INSURANCE_CREATED,
                                KiemToanTaiNguyenLoai.INSURANCE, submittedCard.getId());
                    }
                }

                var visit = receptionQueue.registerVisit(patient.getId(), context.facilityId(), targetDepartmentId,
                        command.roomId(), serviceId, command.registrationType(), command.reason(), command.payerType(),
                        command.priority(), command.createdBy());
                if (!hasPositiveId(visit.getId())) return invalidStoredId("lượt khám");
                appendAudit(command.auditActorContext(), context, KiemToanHanhDongMa.VISIT_REGISTERED,
                        KiemToanTaiNguyenLoai.VISIT, visit.getId());

                patientFacilities.ensureActiveLink(patient.getId(), context.facilityId(), context.employeeId());

                if (invoiceRepository != null) {
                    var snapshot = receptionQueue.getRegistrationPrice(visit.getId(), serviceId)
                            .orElseThrow(() -> new IllegalStateException("Không tìm thấy giá dịch vụ đã chốt."));
                    if (snapshot.unitPrice() == null || snapshot.unitPrice().signum() < 0
                            || snapshot.serviceName() == null || snapshot.serviceName().isBlank()) {
                        throw new IllegalStateException("Giá hoặc tên dịch vụ đã chốt không hợp lệ.");
                    }
                    boolean visitIsBhyt = command.payerType() == vn.clinicmanagement.domain.common.enums.DoiTuongKham.BHYT;
                    int bhytRate = 0;
                    if (visitIsBhyt) {
                        if (submittedCard != null && submittedCard.getMucHuong() > 0) {
                            bhytRate = submittedCard.getMucHuong();
                        } else {
                            bhytRate = insuranceCards.getLatestByPatientId(patient.getId())
                                    .map(BaoHiem::getMucHuong)
                                    .filter(r -> r > 0)
                                    .orElse(0);
                        }
                    }
                    java.math.BigDecimal catalogBhytPrice = (resolvedService != null && resolvedService.getGiaBHYT() != null)
                            ? resolvedService.getGiaBHYT() : java.math.BigDecimal.ZERO;
                    RegisterBenhNhanVienPhiHelper.createRegistrationInvoice(
                            invoiceRepository, audit, visit.getId(), patient.getId(), context.facilityId(),
                            snapshot.serviceId(), snapshot.serviceName(), snapshot.unitPrice(),
                            catalogBhytPrice, visitIsBhyt, bhytRate, command.createdBy(),
                            command.auditActorContext(), context);
                }

                return KetQua.success(new DangKyBienNhan(patient.getId(), patient.getMaBenhNhanFormat(),
                        visit.getId(), visit.getSoThuTu() == null ? 0 : visit.getSoThuTu(), visit.getSoThuTuDisplay()));
            } catch (BenhNhanDinhDanhXungDotNgoaiLe ex) {
                return registrationFailure();
            } catch (RuntimeException ex) {
                UngDungThatBaiChanDoanLoi.logUnexpectedFailure("RECEPTION_REGISTER_PATIENT",
                        "PATIENT_REGISTRATION_FAILED", command.auditActorContext().correlationId().toString(), ex);
                return KetQua.failure("PATIENT_REGISTRATION_FAILED", "Không thể lưu đăng ký. Dữ liệu chưa được ghi; hãy thử lại.");
            }
        });
    }

    /** Lỗi định danh của dữ liệu lưu trữ không phải lỗi thiếu trường trên form. */
    private static KetQua<DangKyBienNhan> invalidStoredId(String entity) {
        return KetQua.failure("REGISTRATION_DATA_INVALID", "Dữ liệu " + entity
                + " đang lưu có mã định danh không hợp lệ. Cần sửa dữ liệu hệ thống trước khi đăng ký lại.");
    }

    private static boolean hasPositiveId(Integer id) { return id != null && id > 0; }

    private boolean isAuthorized(PhanQuyenNguCanh context, String module, HanhDongQuyen action) {
        return HandlerQuyenHoTro.isAuthorized(authorization, context, module, action);
    }

    private KetQua<DangKyBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh auditActor,
                                        KiemToanLyDoMa reasonCode) {
        String code = reasonCode == KiemToanLyDoMa.SCOPE_MISMATCH
                ? "AUTH_SCOPE_MISMATCH" : "AUTHORIZATION_DENIED";
        return HandlerQuyenHoTro.deny(audit, context, auditActor, null, null, reasonCode,
                code, "Không được phép thực hiện đăng ký trong phiên hiện tại.");
    }

    private static KetQua<DangKyBienNhan> registrationFailure() {
        return KetQua.failure("PATIENT_REGISTRATION_FAILED",
                "Không thể hoàn tất đăng ký người bệnh. Vui lòng kiểm tra thông tin và thử lại.");
    }

    private void appendAudit(KiemToanTacNhanNguCanh auditActor, PhanQuyenNguCanh actor,
                             KiemToanHanhDongMa actionCode, KiemToanTaiNguyenLoai resourceType, Integer resourceId) {
        HandlerKiemToanHoTro.appendSuccess(audit, actor, auditActor, actionCode, resourceType, resourceId);
    }
}

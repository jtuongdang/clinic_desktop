package vn.clinicmanagement.application.examination.complete;

import vn.clinicmanagement.application.audit.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.common.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.application.common.support.HandlerQuyenHoTro;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.CommandHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.common.exceptions.EMRDaKhoaNgoaiLe;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import vn.clinicmanagement.application.examination.TiepNhanDieuTriConnection;
import vn.clinicmanagement.domain.common.enums.HinhThucDieuTri;
import vn.clinicmanagement.domain.common.enums.HuongXuTri;
import vn.clinicmanagement.domain.common.enums.KetQuaDieuTri;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.facility.Khoa;
import java.util.List;
import java.util.function.Function;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class CompleteKhamHandler implements CommandHandler<CompleteKhamCommand, CompleteKhamBienNhan> {
    private final ILuotKhamRepository visitRepository;
    private final TransactionBoundary transactions;
    private final KiemToanWriteConnection audit;

    private final Function<PhanQuyenNguCanh, List<Khoa>> departments;
    private final TiepNhanDieuTriConnection intakes;

    public CompleteKhamHandler(ILuotKhamRepository visitRepository,
                               TransactionBoundary transactions,
                               KiemToanWriteConnection audit) {
        this(visitRepository, transactions, audit, context -> List.of());
    }

    public CompleteKhamHandler(ILuotKhamRepository visitRepository, TransactionBoundary transactions,
            KiemToanWriteConnection audit, Function<PhanQuyenNguCanh, List<Khoa>> departments) {
        this(visitRepository, transactions, audit, departments, null);
    }

    public CompleteKhamHandler(ILuotKhamRepository visitRepository, TransactionBoundary transactions,
            KiemToanWriteConnection audit, Function<PhanQuyenNguCanh, List<Khoa>> departments,
            TiepNhanDieuTriConnection intakes) {
        this.intakes = intakes;
        this.departments = Objects.requireNonNull(departments);
        this.visitRepository = Objects.requireNonNull(visitRepository, "visitRepository");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.audit = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public KetQua<CompleteKhamBienNhan> handle(CompleteKhamCommand command) {
        if (command == null || command.visitId() <= 0 || command.doctorId() <= 0) {
            return KetQua.failure("VALIDATION_ERROR", "Thông tin kết thúc khám không hợp lệ.");
        }

        PhanQuyenNguCanh context = command.authorizationContext();
        if (context == null || !context.isValid()
                || (!"DOCTOR".equals(context.roleCode()) && !"ADMIN".equals(context.roleCode()))) {
            return deny(context, command.auditActorContext());
        }

        return transactions.inTransaction(() -> {
            Optional<LuotKham> visitResult = visitRepository.getById(command.visitId());
            if (visitResult.isEmpty()) {
                return KetQua.failure("NOT_FOUND", "Không tìm thấy lượt khám.");
            }

            LuotKham visit = visitResult.get();
            if (!HandlerQuyenHoTro.isVisitInScope(context, visit)) {
                return deny(context, command.auditActorContext());
            }
            if ("DOCTOR".equals(context.roleCode())
                    && visit.getMaBacSi() != null
                    && visit.getMaBacSi() != command.doctorId()) {
                return KetQua.failure("DOCTOR_MISMATCH", "Chỉ bác sĩ phụ trách mới có quyền kết thúc lượt khám.");
            }

            if (visit.isEmrLocked()) {
                return KetQua.failure("INVALID_STATE", new EMRDaKhoaNgoaiLe(command.visitId()).getMessage());
            }
            if (visit.getTrangThai() == TrangThaiLuotKham.CHO_CLS && command.huongXuTri() != HuongXuTri.BO_KHAM) {
                return KetQua.failure("WAITING_CLS", "Lượt khám đang chờ cận lâm sàng. Vui lòng xử lý các chỉ định trước khi kết thúc khám.");
            }
            HuongXuTri direction = command.huongXuTri() != null ? command.huongXuTri() : visit.getHuongXuTri();
            if (direction == HuongXuTri.CAP_GIAY_TO) {
                return KetQua.failure("UNSUPPORTED_DISPOSITION", "Chức năng cấp giấy tờ chưa được triển khai.");
            }
            if (command.ketQuaDieuTri() == KetQuaDieuTri.TU_VONG && direction != HuongXuTri.TU_VONG) {
                return KetQua.failure("INCONSISTENT_DISPOSITION", "Kết quả tử vong phải đi cùng hình thức xử trí Tử vong.");
            }
            String treatment = null;
            Khoa targetDepartment = null;
            boolean admission = direction == HuongXuTri.NHAP_VIEN_NOI_TRU;
            boolean outpatient = command.huongDieuTri() != null && command.huongDieuTri().startsWith("Điều trị ngoại trú");
            if (admission || outpatient) {
                if (intakes != null && (visit.getMaCoSo() != context.facilityId()
                        || ("DOCTOR".equals(context.roleCode()) && visit.getMaKhoa() != context.departmentId()))) {
                    return KetQua.failure("SCOPE_MISMATCH", "Lượt khám nguồn không thuộc phạm vi làm việc hiện tại.");
                }
                targetDepartment = departments.apply(context).stream()
                        .filter(k -> k != null && Objects.equals(k.getId(), command.targetDepartmentId())
                                && k.getMaCoSo() == context.facilityId() && k.isHoatDong() && !k.isDeleted())
                        .findFirst().orElse(null);
                if (targetDepartment == null) return KetQua.failure("DEPARTMENT_REQUIRED", "Vui lòng chọn khoa điều trị đang hoạt động trong cơ sở.");
                treatment = (admission ? "Nhập viện - " : "Điều trị ngoại trú - ") + targetDepartment.getTenKhoa();
            }
            if (direction == HuongXuTri.CHUYEN_TUYEN_TREN) {
                if (command.referralDestination() == null || command.referralDestination().isBlank()
                        || command.referralReason() == null || command.referralReason().isBlank()) {
                    return KetQua.failure("REFERRAL_REQUIRED", "Vui lòng nhập cơ sở tiếp nhận và lý do chuyển tuyến.");
                }
                treatment = "Chuyển tuyến - " + command.referralDestination().trim();
            }

            // Check transitions before touching fields so a rejected save cannot mutate cached entities.
            try {
                if (direction == HuongXuTri.BO_KHAM) visit.cancelByDropOut(command.thoiGianXuTri());
                else visit.completeExam(command.thoiGianXuTri());
            } catch (IllegalStateException | EMRDaKhoaNgoaiLe ex) {
                return KetQua.failure("INVALID_STATE", ex.getMessage());
            }
            visit.setKetQuaDieuTri(direction == HuongXuTri.TU_VONG ? KetQuaDieuTri.TU_VONG : command.ketQuaDieuTri());
            visit.setHuongXuTri(direction);
            visit.setLoiDanBacSi(command.loiDanBacSi());
            visit.setNgayHenTaiKham(direction == HuongXuTri.TU_VONG || direction == HuongXuTri.BO_KHAM
                    ? null : command.ngayHenTaiKham());
            if (intakes == null && command.hinhThucDieuTri() != null) {
                visit.setHinhThucDieuTri(command.hinhThucDieuTri());
            }
            visit.setHuongDieuTri(treatment);
            visit.setSoNgayNghiHuongBHXH(null);
            if (direction == HuongXuTri.CHUYEN_TUYEN_TREN) visit.setLyDoChuyenTuyen(command.referralReason().trim());

            visitRepository.update(visit);
            if (intakes != null && targetDepartment != null && !intakes.send(command.visitId(), targetDepartment.getId(),
                    admission ? HinhThucDieuTri.NOI_TRU : HinhThucDieuTri.NGOAI_TRU, context.employeeId())) {
                return KetQua.failure("INTAKE_ALREADY_ACCEPTED", "Khoa đích đã tiếp nhận lượt điều trị này.");
            }
            appendSuccessAudit(command.auditActorContext(), context, command.visitId());
            return KetQua.success(new CompleteKhamBienNhan(
                    visit.getId(), visit.getTrangThai(), visit.getThoiGianKetThucKham()));
        });
    }

    private KetQua<CompleteKhamBienNhan> deny(PhanQuyenNguCanh context, KiemToanTacNhanNguCanh actor) {
        return HandlerQuyenHoTro.deny(audit, context, actor,
                "AUTHORIZATION_DENIED", "Không được phép kết thúc khám trong phiên hiện tại.");
    }

    private void appendSuccessAudit(KiemToanTacNhanNguCanh actor, PhanQuyenNguCanh context, int visitId) {
        HandlerKiemToanHoTro.appendSuccess(audit, context, actor,
                KiemToanHanhDongMa.EMR_COMPLETED, KiemToanTaiNguyenLoai.VISIT, visitId);
    }
}

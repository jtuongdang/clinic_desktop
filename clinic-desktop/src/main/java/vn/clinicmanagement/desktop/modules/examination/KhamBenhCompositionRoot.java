package vn.clinicmanagement.desktop.modules.examination;

import vn.clinicmanagement.application.authorization.HoatDongPhienConnection;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.cls.PhamViGhiCls;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.service.PhamViGhiClsRepository;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository;

import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauHandler;
import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamHandler;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.application.examination.add.AddChanDoanCommand;
import vn.clinicmanagement.application.examination.add.AddChanDoanHandler;
import vn.clinicmanagement.application.examination.complete.CompleteKhamCommand;
import vn.clinicmanagement.application.examination.complete.CompleteKhamHandler;
import vn.clinicmanagement.application.examination.lock.KhoaEMRCommand;
import vn.clinicmanagement.application.examination.lock.KhoaEMRHandler;
import vn.clinicmanagement.application.examination.record.RecordSinhHieuDauHieuHandler;
import vn.clinicmanagement.application.examination.KhamBenhHangDoiConnection;
import vn.clinicmanagement.application.examination.TiepNhanDieuTriDichVu;
import vn.clinicmanagement.infrastructure.persistence.examination.TiepNhanDieuTriRepository;
import vn.clinicmanagement.application.examination.KhamBenhHangDoiMatHang;
import vn.clinicmanagement.application.examination.KhamBenhLichSuMatHang;
import vn.clinicmanagement.application.examination.start.StartKhamCommand;
import vn.clinicmanagement.application.examination.start.StartKhamHandler;
import vn.clinicmanagement.application.examination.transfer.TransferLuotKhamCommand;
import vn.clinicmanagement.application.examination.cancel.CancelLuotKhamHandler;
import vn.clinicmanagement.application.examination.transfer.TransferLuotKhamHandler;
import vn.clinicmanagement.application.examination.update.UpdateEMRLamSangRecordCommand;
import vn.clinicmanagement.application.examination.update.UpdateEMRLamSangRecordHandler;
import vn.clinicmanagement.application.prescription.cancel.CancelDonThuocHandler;
import vn.clinicmanagement.application.prescription.get.GetDonThuocTheoLuotKhamHandler;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocBienNhan;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocCommand;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocHandler;
import vn.clinicmanagement.desktop.modules.billing.VienPhiCompositionRoot;
import vn.clinicmanagement.domain.common.enums.HuongXuTri;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.examination.ICD;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.inventory.DonDatHang;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.Kho;
import vn.clinicmanagement.domain.inventory.PhieuNhapKho;
import vn.clinicmanagement.domain.inventory.PhieuXuatKho;
import vn.clinicmanagement.domain.inventory.KiemKe;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.prescription.LamSangThuocAnToanDichVu;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.domain.repositories.IBenhNhanRepository;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.repositories.IDonThuocRepository;
import vn.clinicmanagement.domain.repositories.IKhoRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;
import vn.clinicmanagement.domain.repositories.ITieuChuan;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiTietKetQuaXetNghiem;
import vn.clinicmanagement.domain.service.DanhMucDichVu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Composition root cho phân hệ Khám Chữa Bệnh Ngoại Trú & Bác Sĩ (Examination).
 * Khởi tạo và lắp ráp 11 Clean Architecture Handlers:
 * - StartExamHandler, CompleteExamHandler, AddDiagnosisHandler, UpdateEmrClinicalRecordHandler, TransferVisitHandler
 * - PrescribeMedicationHandler, GetPrescriptionByVisitHandler, CancelPrescriptionHandler
 * - OrderServiceHandler, GetServicesByVisitHandler, CancelServiceOrderHandler
 */
public final class KhamBenhCompositionRoot {

    private static final KiemToanWriteConnection FALLBACK_AUDIT = new KiemToanWriteConnection() {
        @Override public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) {}
        @Override public void appendIndependently(HeThongKiemToanNhapLieu entry) {}
        @Override public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) {}
    };

    private static final TransactionBoundary DIRECT_TRANSACTIONS = new TransactionBoundary() {
        // Xử lý trong transaction
        @Override
        public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
            try {
                return operation.get();
            } catch (Exception ex) {
                return KetQua.failure("TX_ERROR", ex.getMessage());
            }
        }
    };

    // Tạo hàng chờ khám các thao tác
    public static vn.clinicmanagement.application.examination.KhamBenhQueueActionsPort createQueueActions() {
        return new vn.clinicmanagement.infrastructure.persistence.examination.KhamBenhQueueActionsRepository(
                new vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider(
                        new vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy()));
    }

    public record Services(
            StartKhamHandler startExam,
            CompleteKhamHandler completeExam,
            AddChanDoanHandler addDiagnosis,
            PrescribeThuocHandler prescribeMedication,
            GetDonThuocTheoLuotKhamHandler getPrescriptionByVisit,
            CancelDonThuocHandler cancelPrescription,
            YeuCauDichVuHandler orderService,
            GetDichVuTheoLuotKhamHandler getServicesByVisit,
            CancelDichVuYeuCauHandler cancelServiceOrder,
            UpdateEMRLamSangRecordHandler updateEmrClinicalRecord,
            TransferLuotKhamHandler transferVisit,
            KhamBenhHangDoiConnection examQueue,
            IKhoRepository inventoryRepository,
            KhoaEMRHandler lockEmr,
            RecordSinhHieuDauHieuHandler recordVitalSigns,
            CancelLuotKhamHandler cancelVisit,
            TransactionBoundary dispositionTransactions,
            TiepNhanDieuTriDichVu treatmentIntake) {

        public Services(StartKhamHandler startExam, CompleteKhamHandler completeExam, AddChanDoanHandler addDiagnosis,
                PrescribeThuocHandler prescribeMedication, GetDonThuocTheoLuotKhamHandler getPrescriptionByVisit,
                CancelDonThuocHandler cancelPrescription, YeuCauDichVuHandler orderService,
                GetDichVuTheoLuotKhamHandler getServicesByVisit, CancelDichVuYeuCauHandler cancelServiceOrder,
                UpdateEMRLamSangRecordHandler updateEmrClinicalRecord, TransferLuotKhamHandler transferVisit,
                KhamBenhHangDoiConnection examQueue, IKhoRepository inventoryRepository, KhoaEMRHandler lockEmr,
                RecordSinhHieuDauHieuHandler recordVitalSigns, CancelLuotKhamHandler cancelVisit) {
            this(startExam, completeExam, addDiagnosis, prescribeMedication, getPrescriptionByVisit,
                    cancelPrescription, orderService, getServicesByVisit, cancelServiceOrder, updateEmrClinicalRecord,
                    transferVisit, examQueue, inventoryRepository, lockEmr, recordVitalSigns, cancelVisit, DIRECT_TRANSACTIONS, null);
        }

        public Services(
                StartKhamHandler startExam,
                CompleteKhamHandler completeExam,
                AddChanDoanHandler addDiagnosis,
                PrescribeThuocHandler prescribeMedication,
                GetDonThuocTheoLuotKhamHandler getPrescriptionByVisit,
                CancelDonThuocHandler cancelPrescription,
                YeuCauDichVuHandler orderService,
                GetDichVuTheoLuotKhamHandler getServicesByVisit,
                CancelDichVuYeuCauHandler cancelServiceOrder,
                UpdateEMRLamSangRecordHandler updateEmrClinicalRecord,
                TransferLuotKhamHandler transferVisit) {
            this(startExam, completeExam, addDiagnosis, prescribeMedication, getPrescriptionByVisit,
                    cancelPrescription, orderService, getServicesByVisit, cancelServiceOrder,
                    updateEmrClinicalRecord, transferVisit, new InMemoryExamQueuePort(), new InMemoryInventoryRepository(), null, null, null);
        }

        public Services(
                StartKhamHandler startExam,
                CompleteKhamHandler completeExam,
                AddChanDoanHandler addDiagnosis,
                PrescribeThuocHandler prescribeMedication,
                GetDonThuocTheoLuotKhamHandler getPrescriptionByVisit,
                CancelDonThuocHandler cancelPrescription,
                YeuCauDichVuHandler orderService,
                GetDichVuTheoLuotKhamHandler getServicesByVisit,
                CancelDichVuYeuCauHandler cancelServiceOrder,
                UpdateEMRLamSangRecordHandler updateEmrClinicalRecord,
                TransferLuotKhamHandler transferVisit,
                KhamBenhHangDoiConnection examQueue) {
        this(startExam, completeExam, addDiagnosis, prescribeMedication, getPrescriptionByVisit,
                    cancelPrescription, orderService, getServicesByVisit, cancelServiceOrder,
                    updateEmrClinicalRecord, transferVisit, examQueue, new InMemoryInventoryRepository(), null, null, null);
        }

        public Services(
                StartKhamHandler startExam,
                CompleteKhamHandler completeExam,
                AddChanDoanHandler addDiagnosis,
                PrescribeThuocHandler prescribeMedication,
                GetDonThuocTheoLuotKhamHandler getPrescriptionByVisit,
                CancelDonThuocHandler cancelPrescription,
                YeuCauDichVuHandler orderService,
                GetDichVuTheoLuotKhamHandler getServicesByVisit,
                CancelDichVuYeuCauHandler cancelServiceOrder,
                UpdateEMRLamSangRecordHandler updateEmrClinicalRecord,
                TransferLuotKhamHandler transferVisit,
                KhamBenhHangDoiConnection examQueue,
                IKhoRepository inventoryRepository) {
            this(startExam, completeExam, addDiagnosis, prescribeMedication, getPrescriptionByVisit,
                    cancelPrescription, orderService, getServicesByVisit, cancelServiceOrder,
                    updateEmrClinicalRecord, transferVisit, examQueue, inventoryRepository, null, null, null);
        }

        public Services(
                StartKhamHandler startExam,
                CompleteKhamHandler completeExam,
                AddChanDoanHandler addDiagnosis,
                PrescribeThuocHandler prescribeMedication,
                GetDonThuocTheoLuotKhamHandler getPrescriptionByVisit,
                CancelDonThuocHandler cancelPrescription,
                YeuCauDichVuHandler orderService,
                GetDichVuTheoLuotKhamHandler getServicesByVisit,
                CancelDichVuYeuCauHandler cancelServiceOrder,
                UpdateEMRLamSangRecordHandler updateEmrClinicalRecord,
                TransferLuotKhamHandler transferVisit,
                KhamBenhHangDoiConnection examQueue,
                IKhoRepository inventoryRepository,
                KhoaEMRHandler lockEmr) {
            this(startExam, completeExam, addDiagnosis, prescribeMedication, getPrescriptionByVisit,
                    cancelPrescription, orderService, getServicesByVisit, cancelServiceOrder,
                    updateEmrClinicalRecord, transferVisit, examQueue, inventoryRepository, lockEmr, null, null);
        }

        public Services(
                StartKhamHandler startExam,
                CompleteKhamHandler completeExam,
                AddChanDoanHandler addDiagnosis,
                PrescribeThuocHandler prescribeMedication,
                GetDonThuocTheoLuotKhamHandler getPrescriptionByVisit,
                CancelDonThuocHandler cancelPrescription,
                YeuCauDichVuHandler orderService,
                GetDichVuTheoLuotKhamHandler getServicesByVisit,
                CancelDichVuYeuCauHandler cancelServiceOrder,
                UpdateEMRLamSangRecordHandler updateEmrClinicalRecord,
                TransferLuotKhamHandler transferVisit,
                KhamBenhHangDoiConnection examQueue,
                IKhoRepository inventoryRepository,
                KhoaEMRHandler lockEmr,
                RecordSinhHieuDauHieuHandler recordVitalSigns) {
            this(startExam, completeExam, addDiagnosis, prescribeMedication, getPrescriptionByVisit,
                    cancelPrescription, orderService, getServicesByVisit, cancelServiceOrder,
                    updateEmrClinicalRecord, transferVisit, examQueue, inventoryRepository, lockEmr, recordVitalSigns, null);
        }

        public Services {
            Objects.requireNonNull(startExam, "startExam");
            Objects.requireNonNull(completeExam, "completeExam");
            Objects.requireNonNull(addDiagnosis, "addDiagnosis");
            Objects.requireNonNull(prescribeMedication, "prescribeMedication");
            Objects.requireNonNull(getPrescriptionByVisit, "getPrescriptionByVisit");
            Objects.requireNonNull(cancelPrescription, "cancelPrescription");
            Objects.requireNonNull(orderService, "orderService");
            Objects.requireNonNull(getServicesByVisit, "getServicesByVisit");
            Objects.requireNonNull(cancelServiceOrder, "cancelServiceOrder");
            Objects.requireNonNull(updateEmrClinicalRecord, "updateEmrClinicalRecord");
            Objects.requireNonNull(transferVisit, "transferVisit");
            Objects.requireNonNull(examQueue, "examQueue");
            inventoryRepository = inventoryRepository != null ? inventoryRepository : new InMemoryInventoryRepository();
        }
    }

    /**
     * Kê đơn thuốc / phiếu vật tư từ màn hình khám bệnh.
     * Nếu lượt khám đang ở trạng thái `CHO_KHAM` (chưa bấm Bắt đầu khám), tự động kích hoạt `startExam`
     * rồi thực hiện kê đơn trong một luồng thống nhất.
     */
    public static KetQua<PrescribeThuocBienNhan> prescribeWithAutoStart(
            Services services,
            PrescribeThuocCommand cmd) {
        return prescribeWithAutoStart(services, cmd, null, null, null, null);
    }

    /**
     * Kê đơn thuốc / phiếu vật tư từ màn hình khám bệnh; tự kích hoạt lượt khám `CHO_KHAM`
     * và lưu chẩn đoán ICD mới vào `ChanDoan` (nếu bác sĩ vừa chọn/cập nhật chẩn đoán).
     */
    public static KetQua<PrescribeThuocBienNhan> prescribeWithAutoStart(
            Services services,
            PrescribeThuocCommand cmd,
            Integer icdId,
            String diagnosisText,
            String diagnosisDisplay,
            String previousDiagnosis) {
        KetQua<PrescribeThuocBienNhan> res = services.prescribeMedication().handle(cmd);
        if (res != null && !res.isSuccess()
                && "INVALID_STATE".equals(res.getErrorCode().orElse(null))
                && services.startExam() != null
                && cmd.authorizationContext() != null) {
            var started = services.startExam().handle(
                    new StartKhamCommand(cmd.visitId(), cmd.doctorId(), cmd.authorizationContext()));
            if (started != null && started.isSuccess()) {
                res = services.prescribeMedication().handle(cmd);
            }
        }
        if (res != null && res.isSuccess()
                && services.addDiagnosis() != null
                && cmd.authorizationContext() != null
                && diagnosisText != null && !diagnosisText.isBlank()) {
            String prev = previousDiagnosis == null ? "" : previousDiagnosis.trim();
            String curr = diagnosisDisplay == null ? diagnosisText.trim() : diagnosisDisplay.trim();
            if (!curr.equalsIgnoreCase(prev)) {
                services.addDiagnosis().handle(new AddChanDoanCommand(
                        cmd.visitId(),
                        cmd.doctorId(),
                        icdId,
                        diagnosisText.trim(),
                        true,
                        "XAC_DINH",
                        cmd.authorizationContext()));
            }
        }
        return res;
    }

    /**
     * Lưu xử trí tại tab Xử Trí: tự kích hoạt lượt khám `CHO_KHAM`, lưu chẩn đoán xác định
     * vào `ChanDoan` và cập nhật kết quả/hướng xử trí/lời dặn/ngày hẹn tái khám qua `CompleteKhamHandler`.
     */
    public static String completeDispositionWithAutoStart(
            Services services,
            AddChanDoanCommand diagCmd,
            CompleteKhamCommand completeCmd,
            boolean isCompleteExam) {
        return completeDispositionWithAutoStart(services, diagCmd, List.of(), null, completeCmd, null, isCompleteExam);
    }

    /**
     * Lưu toàn bộ dữ liệu tab Xử Trí:
     * 1) Tự kích hoạt `CHO_KHAM` nếu cần,
     * 2) Lưu chẩn đoán chính + danh sách bệnh kèm theo (`KEM_THEO`),
     * 3) Lưu triệu chứng & khám lâm sàng qua `UpdateEMRLamSangRecordHandler`,
     * 4) Chuyển phòng khám (`TransferLuotKhamCommand`) hoặc hoàn tất / hủy bỏ khám (`CompleteKhamCommand`).
     */
    public static String completeDispositionWithAutoStart(
            Services services,
            AddChanDoanCommand diagCmd,
            List<AddChanDoanCommand> secondaryDiagCmds,
            UpdateEMRLamSangRecordCommand clinicalCmd,
            CompleteKhamCommand completeCmd,
            TransferLuotKhamCommand transferCmd,
            boolean isCompleteExam) {
        if (services == null || diagCmd == null) return "Chưa kết nối dịch vụ xử trí.";
        var result = services.dispositionTransactions().inTransaction(() -> {
            String error = saveDispositionInTransaction(services, diagCmd, secondaryDiagCmds, clinicalCmd,
                    completeCmd, transferCmd, isCompleteExam);
            return error == null ? KetQua.success(Boolean.TRUE) : KetQua.<Boolean>failure("DISPOSITION_FAILED", error);
        });
        return result.isSuccess() ? null : result.getError().map(e -> e.message()).orElse("Không thể lưu xử trí.");
    }

    private static String saveDispositionInTransaction(Services services, AddChanDoanCommand diagCmd,
            List<AddChanDoanCommand> secondaryDiagCmds, UpdateEMRLamSangRecordCommand clinicalCmd,
            CompleteKhamCommand completeCmd, TransferLuotKhamCommand transferCmd, boolean isCompleteExam) {
        var visit = services.examQueue().getVisitDetail(diagCmd.visitId()).orElse(null);
        if (visit != null && visit.getTrangThai() == TrangThaiLuotKham.CHO_KHAM) {
            var started = services.startExam().handle(new StartKhamCommand(
                    diagCmd.visitId(), diagCmd.doctorId(), diagCmd.authorizationContext()));
            if (started == null || started.isFailure()) return "Không thể bắt đầu lượt khám để lưu xử trí.";
        }
        var diagnosis = services.addDiagnosis().handle(diagCmd);
        if (diagnosis == null || !diagnosis.isSuccess()) {
            return diagnosis == null ? "Không nhận được kết quả lưu chẩn đoán."
                    : diagnosis.getError().map(error -> error.message()).orElse("Không thể lưu chẩn đoán.");
        }
        if (secondaryDiagCmds != null) {
            for (AddChanDoanCommand secCmd : secondaryDiagCmds) {
                if (secCmd == null) continue;
                var secRes = services.addDiagnosis().handle(secCmd);
                if (secRes == null || !secRes.isSuccess()) {
                    return secRes == null ? "Không nhận được kết quả lưu bệnh kèm theo."
                            : secRes.getError().map(error -> error.message()).orElse("Không thể lưu bệnh kèm theo.");
                }
            }
        }
        if (clinicalCmd != null && services.updateEmrClinicalRecord() != null) {
            var emrRes = services.updateEmrClinicalRecord().handle(clinicalCmd);
            if (emrRes == null || !emrRes.isSuccess()) {
                return emrRes == null ? "Không nhận được kết quả lưu thông tin lâm sàng."
                        : emrRes.getError().map(error -> error.message()).orElse("Không thể lưu triệu chứng / khám lâm sàng.");
            }
        }
        if (transferCmd != null) {
            if (services.transferVisit() == null) return "Chưa kết nối chuyển phòng khám.";
            var trRes = services.transferVisit().handle(transferCmd);
            if (trRes == null || !trRes.isSuccess()) {
                return trRes == null ? "Không nhận được kết quả chuyển phòng khám."
                        : trRes.getError().map(error -> error.message()).orElse("Không thể chuyển phòng khám.");
            }
            return null;
        }
        if (isCompleteExam && completeCmd != null) {
            if (services.completeExam() == null) return "Chưa kết nối kết thúc khám.";
            var completed = services.completeExam().handle(completeCmd);
            if (completed == null || !completed.isSuccess()) {
                return completed == null ? "Không nhận được kết quả kết thúc khám."
                        : completed.getError().map(error -> error.message()).orElse("Không thể kết thúc khám.");
            }
            if (completeCmd.huongXuTri() != HuongXuTri.BO_KHAM
                    && services.lockEmr() != null
                    && completeCmd.authorizationContext() != null) {
                PhanQuyenNguCanh auth = completeCmd.authorizationContext();
                KiemToanTacNhanNguCanh actor = new KiemToanTacNhanNguCanh(
                        auth.employeeId(),
                        auth.roleId(),
                        auth.roleCode(),
                        auth.facilityId(),
                        auth.departmentId(),
                        "DESKTOP-HIS",
                        UUID.randomUUID());
                String signature = "BS#" + completeCmd.doctorId();
                var locked = services.lockEmr().handle(new KhoaEMRCommand(
                        completeCmd.visitId(),
                        completeCmd.doctorId(),
                        signature,
                        auth,
                        actor));
                if (locked == null || (!locked.isSuccess()
                        && !"EMR_ALREADY_LOCKED".equals(locked.getErrorCode().orElse(null)))) {
                    return locked == null ? "Không nhận được kết quả khóa bệnh án."
                            : locked.getError().map(error -> error.message()).orElse("Đã lưu xử trí nhưng không thể khóa bệnh án.");
                }
            }
        }
        return null;
    }

    /** Lắp ráp các repository JDBC cho màn hình khám bệnh trong phiên sử dụng thật. */
    public static Services createProduction() {
        return createProduction(KhamBenhPhienNguCanh::findActiveSession);
    }

    // Tạo production
    public static Services createProduction(HoatDongPhienConnection activeSessions) {
        var transactions = new vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy();
        var connections = new vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider(transactions);
        var audit = new vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository(
                connections,
                vn.clinicmanagement.infrastructure.persistence.SqlConnection::getConnection);
        var invoices = new vn.clinicmanagement.infrastructure.persistence.billing.HoaDonRepository(connections);
        var orders = new vn.clinicmanagement.infrastructure.persistence.service.ChiDinhDichVuRepository(connections);
        var authorization = new PhanQuyenDichVu(activeSessions, new NhanVienRepository(connections),
                new HeThongRepository(connections));
        var clsScope = new PhamViGhiClsRepository(connections, authorization);
        var intakeRepository = new TiepNhanDieuTriRepository(connections, transactions, audit);
        var intake = new TiepNhanDieuTriDichVu(intakeRepository, scope -> authorization.evaluateActiveAssignment(scope).allowed());
        return create(
                new vn.clinicmanagement.infrastructure.persistence.examination.LuotKhamRepository(connections),
                new vn.clinicmanagement.infrastructure.persistence.facility.PhongKhamRepository(connections),
                new vn.clinicmanagement.infrastructure.persistence.patient.BenhNhanRepository(connections),
                new vn.clinicmanagement.infrastructure.persistence.prescription.DonThuocRepository(connections),
                orders,
                new vn.clinicmanagement.infrastructure.persistence.inventory.KhoRepository(connections),
                new LamSangThuocAnToanDichVu(), transactions, audit,
                new vn.clinicmanagement.infrastructure.persistence.examination.KhamBenhHangDoiRepository(connections),
                new vn.clinicmanagement.application.billing.ClsVienPhiDongBo(invoices),
                new vn.clinicmanagement.application.billing.DonThuocVienPhiDongBo(invoices),
                new GetDichVuTheoLuotKhamHandler(orders, audit, orders::getByAuthorizedExamVisit), clsScope, intakeRepository, intake);
    }

    // Khởi tạo cấu hình mặc định cho màn hình
    public static Services createDefault() {
        ILuotKhamRepository visitRepo = new VienPhiCompositionRoot.InMemoryVisitRepository();
        IPhongKhamRepository roomRepo = new InMemoryRoomRepository();
        IBenhNhanRepository patientRepo = new InMemoryPatientRepository();
        IDonThuocRepository prescriptionRepo = new InMemoryPrescriptionRepository();
        IChiDinhDichVuRepository serviceRepo = new InMemoryServiceOrderRepository();
        IKhoRepository inventoryRepo = new InMemoryInventoryRepository();
        LamSangThuocAnToanDichVu drugSafety = new LamSangThuocAnToanDichVu();

        return create(
                visitRepo,
                roomRepo,
                patientRepo,
                prescriptionRepo,
                serviceRepo,
                inventoryRepo,
                drugSafety,
                DIRECT_TRANSACTIONS,
                FALLBACK_AUDIT,
                new InMemoryExamQueuePort(visitRepo, roomRepo)
        );
    }

    // Tạo mới thành phần
    public static Services create(
            ILuotKhamRepository visitRepository,
            IPhongKhamRepository roomRepository,
            IBenhNhanRepository patientRepository,
            IDonThuocRepository prescriptionRepository,
            IChiDinhDichVuRepository serviceRepository,
            IKhoRepository inventoryRepository,
            LamSangThuocAnToanDichVu drugSafetyService,
            TransactionBoundary transactions,
            KiemToanWriteConnection audit) {
        return create(visitRepository, roomRepository, patientRepository, prescriptionRepository,
                serviceRepository, inventoryRepository, drugSafetyService, transactions, audit,
                new InMemoryExamQueuePort(visitRepository, roomRepository));
    }

    // Tạo mới thành phần
    public static Services create(
            ILuotKhamRepository visitRepository,
            IPhongKhamRepository roomRepository,
            IBenhNhanRepository patientRepository,
            IDonThuocRepository prescriptionRepository,
            IChiDinhDichVuRepository serviceRepository,
            IKhoRepository inventoryRepository,
            LamSangThuocAnToanDichVu drugSafetyService,
            TransactionBoundary transactions,
            KiemToanWriteConnection audit,
            KhamBenhHangDoiConnection examQueue) {
        return create(visitRepository, roomRepository, patientRepository, prescriptionRepository,
                serviceRepository, inventoryRepository, drugSafetyService, transactions, audit, examQueue, null);
    }

    // Tạo mới thành phần
    public static Services create(
            ILuotKhamRepository visitRepository, IPhongKhamRepository roomRepository,
            IBenhNhanRepository patientRepository, IDonThuocRepository prescriptionRepository,
            IChiDinhDichVuRepository serviceRepository, IKhoRepository inventoryRepository,
            LamSangThuocAnToanDichVu drugSafetyService, TransactionBoundary transactions,
            KiemToanWriteConnection audit, KhamBenhHangDoiConnection examQueue,
            vn.clinicmanagement.application.billing.ClsVienPhiDongBo billing) {
        return create(visitRepository, roomRepository, patientRepository, prescriptionRepository,
                serviceRepository, inventoryRepository, drugSafetyService, transactions, audit, examQueue, billing, null);
    }

    // Tạo mới thành phần
    public static Services create(
            ILuotKhamRepository visitRepository, IPhongKhamRepository roomRepository,
            IBenhNhanRepository patientRepository, IDonThuocRepository prescriptionRepository,
            IChiDinhDichVuRepository serviceRepository, IKhoRepository inventoryRepository,
            LamSangThuocAnToanDichVu drugSafetyService, TransactionBoundary transactions,
            KiemToanWriteConnection audit, KhamBenhHangDoiConnection examQueue,
            vn.clinicmanagement.application.billing.ClsVienPhiDongBo billing,
            vn.clinicmanagement.application.billing.DonThuocVienPhiDongBo rxBilling) {
        return create(visitRepository, roomRepository, patientRepository, prescriptionRepository,
                serviceRepository, inventoryRepository, drugSafetyService, transactions, audit, examQueue,
                billing, rxBilling, new GetDichVuTheoLuotKhamHandler(serviceRepository, audit), null, null, null);
    }

    // Tạo mới thành phần
    private static Services create(
            ILuotKhamRepository visitRepository, IPhongKhamRepository roomRepository,
            IBenhNhanRepository patientRepository, IDonThuocRepository prescriptionRepository,
            IChiDinhDichVuRepository serviceRepository, IKhoRepository inventoryRepository,
            LamSangThuocAnToanDichVu drugSafetyService, TransactionBoundary transactions,
            KiemToanWriteConnection audit, KhamBenhHangDoiConnection examQueue,
            vn.clinicmanagement.application.billing.ClsVienPhiDongBo billing,
            vn.clinicmanagement.application.billing.DonThuocVienPhiDongBo rxBilling,
            GetDichVuTheoLuotKhamHandler getServicesByVisit, PhamViGhiCls clsScope,
            TiepNhanDieuTriRepository intakeRepository, TiepNhanDieuTriDichVu intake) {
        Objects.requireNonNull(visitRepository, "visitRepository");
        Objects.requireNonNull(roomRepository, "roomRepository");
        Objects.requireNonNull(patientRepository, "patientRepository");
        Objects.requireNonNull(prescriptionRepository, "prescriptionRepository");
        Objects.requireNonNull(serviceRepository, "serviceRepository");
        Objects.requireNonNull(inventoryRepository, "inventoryRepository");
        Objects.requireNonNull(drugSafetyService, "drugSafetyService");
        Objects.requireNonNull(transactions, "transactions");
        Objects.requireNonNull(audit, "audit");
        Objects.requireNonNull(examQueue, "examQueue");

        StartKhamHandler startExam = new StartKhamHandler(visitRepository, transactions, audit);
        CompleteKhamHandler completeExam = new CompleteKhamHandler(visitRepository, transactions, audit,
                context -> examQueue.getTreatmentDepartments(context.facilityId()), intakeRepository);
        AddChanDoanHandler addDiagnosis = new AddChanDoanHandler(visitRepository, transactions, audit);
        PrescribeThuocHandler prescribeMedication = new PrescribeThuocHandler(
                prescriptionRepository, visitRepository, patientRepository, inventoryRepository,
                drugSafetyService, transactions, audit, rxBilling);
        GetDonThuocTheoLuotKhamHandler getPrescriptionByVisit = new GetDonThuocTheoLuotKhamHandler(
                prescriptionRepository, visitRepository, audit);
        CancelDonThuocHandler cancelPrescription = new CancelDonThuocHandler(
                prescriptionRepository, visitRepository, transactions, audit, rxBilling);
        YeuCauDichVuHandler orderService = new YeuCauDichVuHandler(
                serviceRepository, visitRepository, transactions, audit, billing, clsScope);
        CancelDichVuYeuCauHandler cancelServiceOrder = new CancelDichVuYeuCauHandler(
                serviceRepository, visitRepository, transactions, audit, billing, clsScope);
        UpdateEMRLamSangRecordHandler updateEmr = new UpdateEMRLamSangRecordHandler(visitRepository, transactions, audit);
        TransferLuotKhamHandler transferVisit = new TransferLuotKhamHandler(visitRepository, roomRepository, transactions, audit);
        KhoaEMRHandler lockEmr = new KhoaEMRHandler(visitRepository, transactions, audit);
        RecordSinhHieuDauHieuHandler recordVitalSigns = new RecordSinhHieuDauHieuHandler(visitRepository, transactions, audit);
        CancelLuotKhamHandler cancelVisit = new CancelLuotKhamHandler(visitRepository, transactions, audit);

        return new Services(
                startExam,
                completeExam,
                addDiagnosis,
                prescribeMedication,
                getPrescriptionByVisit,
                cancelPrescription,
                orderService,
                getServicesByVisit,
                cancelServiceOrder,
                updateEmr,
                transferVisit,
                examQueue,
                inventoryRepository,
                lockEmr,
                recordVitalSigns,
                cancelVisit,
                transactions,
                intake
        );
    }

    public static final class InMemoryExamQueuePort implements KhamBenhHangDoiConnection {
        private final List<KhamBenhHangDoiMatHang> queueItems = new ArrayList<>();
        private final Map<Integer, List<KhamBenhLichSuMatHang>> historyByPatient = new ConcurrentHashMap<>();
        private final List<ICD> icdCatalog = new ArrayList<>();
        private final ILuotKhamRepository visitRepository;
        private final IPhongKhamRepository roomRepository;

        public InMemoryExamQueuePort() {
            this(null, null);
        }

        public InMemoryExamQueuePort(ILuotKhamRepository visitRepository, IPhongKhamRepository roomRepository) {
            this.visitRepository = visitRepository;
            this.roomRepository = roomRepository;
            seedDefaultIcds();
        }

        // Xử lý seed mặc định icds
        private void seedDefaultIcds() {
            String[][] defaults = {
                    {"1", "I10", "Bệnh tăng huyết áp vô căn (nguyên phát)"},
                    {"2", "E11", "Bệnh đái tháo đường không phụ thuộc insulin (typ 2)"},
                    {"3", "J00", "Viêm mũi họng cấp [cảm thường]"},
                    {"4", "J02", "Viêm họng cấp"},
                    {"5", "J20", "Viêm phế quản cấp"},
                    {"6", "K29", "Viêm dạ dày và tá tràng"},
                    {"7", "A09", "Tiêu chảy và viêm dạ dày - ruột do nhiễm khuẩn"}
            };
            for (String[] row : defaults) {
                ICD icd = new ICD();
                icd.setId(Integer.parseInt(row[0]));
                icd.setMaICD(row[1]);
                icd.setTenBenh(row[2]);
                icdCatalog.add(icd);
            }
        }

        // Lấy hôm nay hàng chờ khám
        @Override
        public List<KhamBenhHangDoiMatHang> getTodayQueue(int facilityId, int doctorId) {
            return List.copyOf(queueItems);
        }

        // Lấy bệnh nhân lượt khám lịch sử
        @Override
        public List<KhamBenhLichSuMatHang> getPatientVisitHistory(int patientId) {
            return historyByPatient.getOrDefault(patientId, List.of());
        }

        // Tìm kiếm mã bệnh ICD danh mục
        @Override
        public List<ICD> searchIcdCatalog(String keyword) {
            if (keyword == null || keyword.isBlank()) return List.copyOf(icdCatalog);
            String q = keyword.trim().toLowerCase(java.util.Locale.ROOT);
            return icdCatalog.stream()
                    .filter(i -> (i.getMaICD() != null && i.getMaICD().toLowerCase(java.util.Locale.ROOT).contains(q))
                            || (i.getTenBenh() != null && i.getTenBenh().toLowerCase(java.util.Locale.ROOT).contains(q)))
                    .toList();
        }

        @Override
        public Optional<KhamBenhHangDoiMatHang> getHistoricalVisit(int patientId, int visitId, PhanQuyenNguCanh context) {
            return queueItems.stream().filter(row -> row.patientId() == patientId && row.visitId() == visitId).findFirst();
        }

        // Lấy lượt khám chi tiết
        @Override
        public Optional<LuotKham> getVisitDetail(int visitId) {
            return visitRepository != null ? visitRepository.getById(visitId) : Optional.empty();
        }

        // Lấy đang hoạt động phòng khám các phòng khám
        @Override
        public List<PhongKham> getActiveClinicRooms() {
            return roomRepository != null ? roomRepository.getActiveRooms() : List.of();
        }

        // Gán mã bệnh ICD danh mục
        public void setIcdCatalog(List<ICD> items) {
            icdCatalog.clear();
            if (items != null) icdCatalog.addAll(items);
        }

        // Gán hàng chờ khám các mục
        public void setQueueItems(List<KhamBenhHangDoiMatHang> items) {
            queueItems.clear();
            if (items != null) queueItems.addAll(items);
        }

        // Gán lịch sử
        public void setHistory(int patientId, List<KhamBenhLichSuMatHang> items) {
            historyByPatient.put(patientId, items == null ? List.of() : List.copyOf(items));
        }
    }

    public static final class InMemoryRoomRepository implements IPhongKhamRepository {
        private final Map<Integer, PhongKham> rooms = new ConcurrentHashMap<>();

        // Lấy theo mã định danh
        @Override
        public Optional<PhongKham> getById(int id) {
            return Optional.ofNullable(rooms.get(id));
        }

        @Override
        public List<PhongKham> getActiveRooms() {
            return rooms.values().stream().filter(room -> room.isHoatDong() && !room.isDeleted()).toList();
        }

        // Thêm dữ liệu giao diện
        @Override
        public void add(PhongKham phongKham) {
            if (phongKham != null && phongKham.getId() != null) {
                rooms.put(phongKham.getId(), phongKham);
            }
        }
    }

    public static final class InMemoryPatientRepository implements IBenhNhanRepository {
        private final Map<Integer, BenhNhan> patients = new ConcurrentHashMap<>();

        // Lấy theo mã định danh
        @Override
        public Optional<BenhNhan> getById(int id) {
            return Optional.ofNullable(patients.get(id));
        }

        // Lấy theo căn cước công dân
        @Override
        public Optional<BenhNhan> getByCCCD(String cccd) {
            return patients.values().stream().filter(p -> Objects.equals(p.getSoCCCD(), cccd)).findFirst();
        }

        // Lấy theo số điện thoại
        @Override
        public Optional<BenhNhan> getByPhone(String phone) {
            return patients.values().stream().filter(p -> Objects.equals(p.getDienThoai(), phone)).findFirst();
        }

        // Tìm kiếm
        @Override
        public List<BenhNhan> search(String keyword) {
            return new ArrayList<>(patients.values());
        }

        // Tìm kiếm trong phạm vi khoa phòng
        @Override
        public List<BenhNhan> searchInScope(String keyword, int facilityId, int departmentId, int limit) {
            return new ArrayList<>(patients.values());
        }

        // Lấy tất cả
        @Override
        public List<BenhNhan> getAll() {
            return new ArrayList<>(patients.values());
        }

        // Lấy paged
        @Override
        public PhanTrangKetQua<BenhNhan> getPaged(int pageIndex, int pageSize, ITieuChuan<BenhNhan> specification) {
            return new PhanTrangKetQua<>(List.of(), 0, pageIndex, pageSize);
        }

        // Tìm
        @Override
        public List<BenhNhan> find(ITieuChuan<BenhNhan> specification) {
            return List.of();
        }

        // Xử lý exists
        @Override
        public boolean exists(ITieuChuan<BenhNhan> specification) {
            return false;
        }

        // Đếm số lượng
        @Override
        public int count(ITieuChuan<BenhNhan> specification) {
            return patients.size();
        }

        // Thêm dữ liệu giao diện
        @Override
        public void add(BenhNhan entity) {
            if (entity != null && entity.getId() != null) {
                patients.put(entity.getId(), entity);
            }
        }

        // Cập nhật
        @Override
        public void update(BenhNhan entity) {
            if (entity != null && entity.getId() != null) {
                patients.put(entity.getId(), entity);
            }
        }

        // Xóa
        @Override
        public void delete(BenhNhan entity) {
            if (entity != null && entity.getId() != null) {
                patients.remove(entity.getId());
            }
        }
    }

    public static final class InMemoryPrescriptionRepository implements IDonThuocRepository {
        private final Map<Integer, DonThuoc> prescriptions = new ConcurrentHashMap<>();
        private int idSeq = 1;

        // Lấy theo luot kham mã định danh
        @Override
        public synchronized List<DonThuoc> getByLuotKhamId(int maLuotKham) {
            return prescriptions.values().stream()
                    .filter(d -> d.getMaLuotKham() == maLuotKham)
                    .toList();
        }

        // Lấy theo mã định danh
        @Override
        public synchronized Optional<DonThuoc> getById(int id) {
            return Optional.ofNullable(prescriptions.get(id));
        }

        // Lấy tất cả
        @Override
        public synchronized List<DonThuoc> getAll() {
            return new ArrayList<>(prescriptions.values());
        }

        // Lấy paged
        @Override
        public PhanTrangKetQua<DonThuoc> getPaged(int pageIndex, int pageSize, ITieuChuan<DonThuoc> specification) {
            return new PhanTrangKetQua<>(List.of(), 0, pageIndex, pageSize);
        }

        // Tìm
        @Override
        public List<DonThuoc> find(ITieuChuan<DonThuoc> specification) {
            return List.of();
        }

        // Xử lý exists
        @Override
        public boolean exists(ITieuChuan<DonThuoc> specification) {
            return false;
        }

        // Đếm số lượng
        @Override
        public int count(ITieuChuan<DonThuoc> specification) {
            return prescriptions.size();
        }

        // Thêm dữ liệu giao diện
        @Override
        public synchronized void add(DonThuoc entity) {
            if (entity.getId() == null || entity.getId() == 0) {
                entity.setId(idSeq++);
            }
            prescriptions.put(entity.getId(), entity);
        }

        // Cập nhật
        @Override
        public synchronized void update(DonThuoc entity) {
            if (entity.getId() != null) {
                prescriptions.put(entity.getId(), entity);
            }
        }

        // Xóa
        @Override
        public synchronized void delete(DonThuoc entity) {
            if (entity != null && entity.getId() != null) {
                prescriptions.remove(entity.getId());
            }
        }
    }

    public static final class InMemoryServiceOrderRepository implements IChiDinhDichVuRepository {
        private final Map<Integer, ChiDinhDichVu> orders = new ConcurrentHashMap<>();
        private final List<ChiTietKetQuaXetNghiem> results = Collections.synchronizedList(new ArrayList<>());
        private int idSeq = 1;

        // Lưu dữ liệu giao diện
        @Override
        public synchronized void save(ChiDinhDichVu chiDinh) {
            if (chiDinh.getId() == null || chiDinh.getId() == 0) {
                chiDinh.setId(idSeq++);
            }
            orders.put(chiDinh.getId(), chiDinh);
        }

        // Lấy theo luot kham
        @Override
        public synchronized List<ChiDinhDichVu> getByLuotKham(int maLuotKham) {
            return orders.values().stream()
                    .filter(c -> c.getMaLuotKham() == maLuotKham)
                    .toList();
        }

        // Lấy ket qua theo chi dinh
        @Override
        public synchronized List<ChiTietKetQuaXetNghiem> getKetQuaByChiDinh(int maChiDinh) {
            return results.stream().filter(r -> r.getMaChiDinhDichVu() == maChiDinh).toList();
        }

        // Lưu ket qua
        @Override
        public synchronized void saveKetQua(ChiTietKetQuaXetNghiem ketQua) {
            results.add(ketQua);
        }

        // Lấy dich vu theo mã định danh
        @Override
        public Optional<DanhMucDichVu> getDichVuById(int maDichVu) {
            return Optional.empty();
        }

        // Tìm kiếm dich vu
        @Override
        public List<DanhMucDichVu> searchDichVu(String keyword, LoaiDichVu loaiDichVu) {
            return List.of();
        }

        // Lấy theo mã định danh
        @Override
        public Optional<ChiDinhDichVu> getById(int id) {
            return Optional.ofNullable(orders.get(id));
        }

        // Lấy tất cả
        @Override
        public List<ChiDinhDichVu> getAll() {
            return new ArrayList<>(orders.values());
        }

        // Lấy paged
        @Override
        public PhanTrangKetQua<ChiDinhDichVu> getPaged(int pageIndex, int pageSize, ITieuChuan<ChiDinhDichVu> specification) {
            return new PhanTrangKetQua<>(List.of(), 0, pageIndex, pageSize);
        }

        // Tìm
        @Override
        public List<ChiDinhDichVu> find(ITieuChuan<ChiDinhDichVu> specification) {
            return List.of();
        }

        // Xử lý exists
        @Override
        public boolean exists(ITieuChuan<ChiDinhDichVu> specification) {
            return false;
        }

        // Đếm số lượng
        @Override
        public int count(ITieuChuan<ChiDinhDichVu> specification) {
            return orders.size();
        }

        // Thêm dữ liệu giao diện
        @Override
        public void add(ChiDinhDichVu entity) {
            save(entity);
        }

        // Cập nhật
        @Override
        public void update(ChiDinhDichVu entity) {
            save(entity);
        }

        // Xóa
        @Override
        public void delete(ChiDinhDichVu entity) {
            if (entity != null && entity.getId() != null) {
                orders.remove(entity.getId());
            }
        }
    }

    public static final class InMemoryInventoryRepository implements IKhoRepository {
        private final Map<Integer, MatHang> items = new ConcurrentHashMap<>();
        private final Map<Integer, TonKho> batches = new ConcurrentHashMap<>();

        // Lấy mục theo mã định danh
        @Override
        public Optional<MatHang> getItemById(int id) {
            return Optional.ofNullable(items.get(id));
        }

        // Lấy mục theo mã
        @Override
        public Optional<MatHang> getItemByCode(String code) {
            return items.values().stream().filter(i -> Objects.equals(i.getMaItem(), code)).findFirst();
        }

        // Lưu mục
        @Override
        public MatHang saveItem(MatHang item) {
            if (item.getId() != null) items.put(item.getId(), item);
            return item;
        }

        // Tìm kiếm các mục
        @Override
        public List<MatHang> searchItems(String keyword, Boolean hoatDong) {
            return new ArrayList<>(items.values());
        }

        // Lấy kho theo mã định danh
        @Override
        public Optional<Kho> getKhoById(int id) {
            return Optional.empty();
        }

        // Lấy available batches
        @Override
        public List<TonKho> getAvailableBatches(int maKho, int maItem) {
            return batches.values().stream().filter(b -> b.getMaKho() == maKho && b.getMaItem() == maItem).toList();
        }

        // Lấy batches theo kho
        @Override
        public List<TonKho> getBatchesByKho(int maKho) {
            return batches.values().stream().filter(b -> b.getMaKho() == maKho).toList();
        }

        // Lấy hàng loạt theo mã định danh
        @Override
        public Optional<TonKho> getBatchById(int id) {
            return Optional.ofNullable(batches.get(id));
        }

        // Lưu ton kho
        @Override
        public TonKho saveTonKho(TonKho tonKho) {
            if (tonKho.getId() != null) batches.put(tonKho.getId(), tonKho);
            return tonKho;
        }

        @Override public PhieuNhapKho savePhieuNhapKho(PhieuNhapKho phieu) { return phieu; }
        @Override public Optional<PhieuNhapKho> getPhieuNhapKhoById(int id) { return Optional.empty(); }
        @Override public PhieuXuatKho savePhieuXuatKho(PhieuXuatKho phieu) { return phieu; }
        @Override public Optional<PhieuXuatKho> getPhieuXuatKhoById(int id) { return Optional.empty(); }
        @Override public DonDatHang savePurchaseOrder(DonDatHang don) { return don; }
        @Override public Optional<DonDatHang> getPurchaseOrderById(int id) { return Optional.empty(); }
        @Override public KiemKe saveStocktake(KiemKe stocktake) { return stocktake; }
        @Override public Optional<KiemKe> getStocktakeById(int id) { return Optional.empty(); }
    }
}

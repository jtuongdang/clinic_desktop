package vn.clinicmanagement.desktop.modules.examination;

import vn.clinicmanagement.application.authorization.ports.HoatDongPhienConnection;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.cls.ports.PhamViGhiCls;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.service.PhamViGhiClsRepository;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository;

import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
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
import vn.clinicmanagement.application.examination.queue.KhamBenhHangDoiConnection;
import vn.clinicmanagement.application.examination.treatment.TiepNhanDieuTriDichVu;
import vn.clinicmanagement.infrastructure.persistence.examination.TiepNhanDieuTriRepository;
import vn.clinicmanagement.application.examination.queue.KhamBenhHangDoiMatHang;
import vn.clinicmanagement.application.examination.queue.KhamBenhLichSuMatHang;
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

    private static final KiemToanWriteConnection DU_PHONG_KIEM_TOAN = new KiemToanWriteConnection() {
        @Override public void ghiTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
        @Override public void ghiDocLap(HeThongKiemToanNhapLieu entry) {}
        @Override public void ghiBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void ghiBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
    };

    private static final TransactionBoundary TRUC_TIEP_QUAN_LY_GIAO_DICH = new TransactionBoundary() {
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
    public static vn.clinicmanagement.application.examination.queue.KhamBenhQueueActionsPort createQueueActions() {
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
                    transferVisit, examQueue, inventoryRepository, lockEmr, recordVitalSigns, cancelVisit, TRUC_TIEP_QUAN_LY_GIAO_DICH, null);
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
                && cmd.nguCanhPhanQuyen() != null) {
            var started = services.startExam().handle(
                    new StartKhamCommand(cmd.idLuotKham(), cmd.idBacSi(), cmd.nguCanhPhanQuyen()));
            if (started != null && started.isSuccess()) {
                res = services.prescribeMedication().handle(cmd);
            }
        }
        if (res != null && res.isSuccess()
                && services.addDiagnosis() != null
                && cmd.nguCanhPhanQuyen() != null
                && diagnosisText != null && !diagnosisText.isBlank()) {
            String prev = previousDiagnosis == null ? "" : previousDiagnosis.trim();
            String curr = diagnosisDisplay == null ? diagnosisText.trim() : diagnosisDisplay.trim();
            if (!curr.equalsIgnoreCase(prev)) {
                services.addDiagnosis().handle(new AddChanDoanCommand(
                        cmd.idLuotKham(),
                        cmd.idBacSi(),
                        icdId,
                        diagnosisText.trim(),
                        true,
                        "XAC_DINH",
                        cmd.nguCanhPhanQuyen()));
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
        var ketQua2 = services.dispositionTransactions().inTransaction(() -> {
            String loi = saveDispositionInTransaction(services, diagCmd, secondaryDiagCmds, clinicalCmd,
                    completeCmd, transferCmd, isCompleteExam);
            return loi == null ? KetQua.success(Boolean.TRUE) : KetQua.<Boolean>failure("DISPOSITION_FAILED", loi);
        });
        return ketQua2.isSuccess() ? null : ketQua2.getError().map(e -> e.thongDiep()).orElse("Không thể lưu xử trí.");
    }

    private static String saveDispositionInTransaction(Services services, AddChanDoanCommand diagCmd,
            List<AddChanDoanCommand> secondaryDiagCmds, UpdateEMRLamSangRecordCommand clinicalCmd,
            CompleteKhamCommand completeCmd, TransferLuotKhamCommand transferCmd, boolean isCompleteExam) {
        var luotKham = services.examQueue().layChiTietLuotKham(diagCmd.idLuotKham()).orElse(null);
        if (luotKham != null && luotKham.getTrangThai() == TrangThaiLuotKham.CHO_KHAM) {
            var started = services.startExam().handle(new StartKhamCommand(
                    diagCmd.idLuotKham(), diagCmd.idBacSi(), diagCmd.nguCanhPhanQuyen()));
            if (started == null || started.isFailure()) return "Không thể bắt đầu lượt khám để lưu xử trí.";
        }
        var chanDoan = services.addDiagnosis().handle(diagCmd);
        if (chanDoan == null || !chanDoan.isSuccess()) {
            return chanDoan == null ? "Không nhận được kết quả lưu chẩn đoán."
                    : chanDoan.getError().map(error -> error.thongDiep()).orElse("Không thể lưu chẩn đoán.");
        }
        if (secondaryDiagCmds != null) {
            for (AddChanDoanCommand secCmd : secondaryDiagCmds) {
                if (secCmd == null) continue;
                var secRes = services.addDiagnosis().handle(secCmd);
                if (secRes == null || !secRes.isSuccess()) {
                    return secRes == null ? "Không nhận được kết quả lưu bệnh kèm theo."
                            : secRes.getError().map(error -> error.thongDiep()).orElse("Không thể lưu bệnh kèm theo.");
                }
            }
        }
        if (clinicalCmd != null && services.updateEmrClinicalRecord() != null) {
            var emrRes = services.updateEmrClinicalRecord().handle(clinicalCmd);
            if (emrRes == null || !emrRes.isSuccess()) {
                return emrRes == null ? "Không nhận được kết quả lưu thông tin lâm sàng."
                        : emrRes.getError().map(error -> error.thongDiep()).orElse("Không thể lưu triệu chứng / khám lâm sàng.");
            }
        }
        if (transferCmd != null) {
            if (services.transferVisit() == null) return "Chưa kết nối chuyển phòng khám.";
            var trRes = services.transferVisit().handle(transferCmd);
            if (trRes == null || !trRes.isSuccess()) {
                return trRes == null ? "Không nhận được kết quả chuyển phòng khám."
                        : trRes.getError().map(error -> error.thongDiep()).orElse("Không thể chuyển phòng khám.");
            }
            return null;
        }
        if (isCompleteExam && completeCmd != null) {
            if (services.completeExam() == null) return "Chưa kết nối kết thúc khám.";
            var completed = services.completeExam().handle(completeCmd);
            if (completed == null || !completed.isSuccess()) {
                return completed == null ? "Không nhận được kết quả kết thúc khám."
                        : completed.getError().map(error -> error.thongDiep()).orElse("Không thể kết thúc khám.");
            }
            if (completeCmd.huongXuTri() != HuongXuTri.BO_KHAM
                    && services.lockEmr() != null
                    && completeCmd.nguCanhPhanQuyen() != null) {
                PhanQuyenNguCanh auth = completeCmd.nguCanhPhanQuyen();
                KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(
                        auth.idNhanVien(),
                        auth.idVaiTro(),
                        auth.maVaiTro(),
                        auth.idCoSo(),
                        auth.idKhoa(),
                        "DESKTOP-HIS",
                        UUID.randomUUID());
                String chuKy = "BS#" + completeCmd.idBacSi();
                var daKhoa = services.lockEmr().handle(new KhoaEMRCommand(
                        completeCmd.idLuotKham(),
                        completeCmd.idBacSi(),
                        chuKy,
                        auth,
                        nguoiThucHien));
                if (daKhoa == null || (!daKhoa.isSuccess()
                        && !"EMR_ALREADY_LOCKED".equals(daKhoa.getErrorCode().orElse(null)))) {
                    return daKhoa == null ? "Không nhận được kết quả khóa bệnh án."
                            : daKhoa.getError().map(error -> error.thongDiep()).orElse("Đã lưu xử trí nhưng không thể khóa bệnh án.");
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
        var quanLyGiaoDich = new vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy();
        var nguonKetNoi = new vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider(quanLyGiaoDich);
        var kiemToan = new vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository(
                nguonKetNoi,
                vn.clinicmanagement.infrastructure.persistence.SqlConnection::getConnection);
        var cacHoaDon = new vn.clinicmanagement.infrastructure.persistence.billing.HoaDonRepository(nguonKetNoi);
        var cacChiDinh = new vn.clinicmanagement.infrastructure.persistence.service.ChiDinhDichVuRepository(nguonKetNoi);
        var phanQuyen = new PhanQuyenDichVu(activeSessions, new NhanVienRepository(nguonKetNoi),
                new HeThongRepository(nguonKetNoi));
        var phamViCls = new PhamViGhiClsRepository(nguonKetNoi, phanQuyen);
        var tiepNhanKhoLuuTru = new TiepNhanDieuTriRepository(nguonKetNoi, quanLyGiaoDich, kiemToan);
        var tiepNhan = new TiepNhanDieuTriDichVu(tiepNhanKhoLuuTru, scope -> phanQuyen.evaluateActiveAssignment(scope).duocPhep());
        return create(
                new vn.clinicmanagement.infrastructure.persistence.examination.LuotKhamRepository(nguonKetNoi),
                new vn.clinicmanagement.infrastructure.persistence.facility.PhongKhamRepository(nguonKetNoi),
                new vn.clinicmanagement.infrastructure.persistence.patient.BenhNhanRepository(nguonKetNoi),
                new vn.clinicmanagement.infrastructure.persistence.prescription.DonThuocRepository(nguonKetNoi),
                cacChiDinh,
                new vn.clinicmanagement.infrastructure.persistence.inventory.KhoRepository(nguonKetNoi),
                new LamSangThuocAnToanDichVu(), quanLyGiaoDich, kiemToan,
                new vn.clinicmanagement.infrastructure.persistence.examination.KhamBenhHangDoiRepository(nguonKetNoi),
                new vn.clinicmanagement.application.billing.sync.ClsVienPhiDongBo(cacHoaDon),
                new vn.clinicmanagement.application.billing.sync.DonThuocVienPhiDongBo(cacHoaDon),
                new GetDichVuTheoLuotKhamHandler(cacChiDinh, kiemToan, cacChiDinh::getByAuthorizedExamVisit), phamViCls, tiepNhanKhoLuuTru, tiepNhan);
    }

    // Khởi tạo cấu hình mặc định cho màn hình
    public static Services createDefault() {
        ILuotKhamRepository luotKhamKhoLuuTru = new VienPhiCompositionRoot.InMemoryVisitRepository();
        IPhongKhamRepository phongKhoLuuTru = new InMemoryRoomRepository();
        IBenhNhanRepository benhNhanKhoLuuTru = new InMemoryPatientRepository();
        IDonThuocRepository donThuocKhoLuuTru = new InMemoryPrescriptionRepository();
        IChiDinhDichVuRepository dichVuKhoLuuTru = new InMemoryServiceOrderRepository();
        IKhoRepository tonKhoKhoLuuTru = new InMemoryInventoryRepository();
        LamSangThuocAnToanDichVu anToanThuoc = new LamSangThuocAnToanDichVu();

        return create(
                luotKhamKhoLuuTru,
                phongKhoLuuTru,
                benhNhanKhoLuuTru,
                donThuocKhoLuuTru,
                dichVuKhoLuuTru,
                tonKhoKhoLuuTru,
                anToanThuoc,
                TRUC_TIEP_QUAN_LY_GIAO_DICH,
                DU_PHONG_KIEM_TOAN,
                new InMemoryExamQueuePort(luotKhamKhoLuuTru, phongKhoLuuTru)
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
            vn.clinicmanagement.application.billing.sync.ClsVienPhiDongBo billing) {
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
            vn.clinicmanagement.application.billing.sync.ClsVienPhiDongBo billing,
            vn.clinicmanagement.application.billing.sync.DonThuocVienPhiDongBo rxBilling) {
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
            vn.clinicmanagement.application.billing.sync.ClsVienPhiDongBo billing,
            vn.clinicmanagement.application.billing.sync.DonThuocVienPhiDongBo rxBilling,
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

        StartKhamHandler batDauKham = new StartKhamHandler(visitRepository, transactions, audit);
        CompleteKhamHandler hoanTatKham = new CompleteKhamHandler(visitRepository, transactions, audit,
                context -> examQueue.layDanhSachKhoaDieuTri(context.idCoSo()), intakeRepository);
        AddChanDoanHandler themChanDoan = new AddChanDoanHandler(visitRepository, transactions, audit);
        PrescribeThuocHandler keDonThuoc = new PrescribeThuocHandler(
                prescriptionRepository, visitRepository, patientRepository, inventoryRepository,
                drugSafetyService, transactions, audit, rxBilling);
        GetDonThuocTheoLuotKhamHandler layDonThuocTheoLuotKham = new GetDonThuocTheoLuotKhamHandler(
                prescriptionRepository, visitRepository, audit);
        CancelDonThuocHandler huyDonThuoc = new CancelDonThuocHandler(
                prescriptionRepository, visitRepository, transactions, audit, rxBilling);
        YeuCauDichVuHandler chiDinhDichVu = new YeuCauDichVuHandler(
                serviceRepository, visitRepository, transactions, audit, billing, clsScope);
        CancelDichVuYeuCauHandler huyDichVuChiDinh = new CancelDichVuYeuCauHandler(
                serviceRepository, visitRepository, transactions, audit, billing, clsScope);
        UpdateEMRLamSangRecordHandler capNhatEmr = new UpdateEMRLamSangRecordHandler(visitRepository, transactions, audit);
        TransferLuotKhamHandler chuyenLuotKham = new TransferLuotKhamHandler(visitRepository, roomRepository, transactions, audit);
        KhoaEMRHandler khoaEmr = new KhoaEMRHandler(visitRepository, transactions, audit);
        RecordSinhHieuDauHieuHandler banGhiSinhHieuCacDauHieu = new RecordSinhHieuDauHieuHandler(visitRepository, transactions, audit);
        CancelLuotKhamHandler huyLuotKham = new CancelLuotKhamHandler(visitRepository, transactions, audit);

        return new Services(
                batDauKham,
                hoanTatKham,
                themChanDoan,
                keDonThuoc,
                layDonThuocTheoLuotKham,
                huyDonThuoc,
                chiDinhDichVu,
                getServicesByVisit,
                huyDichVuChiDinh,
                capNhatEmr,
                chuyenLuotKham,
                examQueue,
                inventoryRepository,
                khoaEmr,
                banGhiSinhHieuCacDauHieu,
                huyLuotKham,
                transactions,
                intake
        );
    }

    public static final class InMemoryExamQueuePort implements KhamBenhHangDoiConnection {
        private final List<KhamBenhHangDoiMatHang> cacPhanTuHangDoiThanhVien = new ArrayList<>();
        private final Map<Integer, List<KhamBenhLichSuMatHang>> lichSuTheoBenhNhan = new ConcurrentHashMap<>();
        private final List<ICD> danhMucIcd = new ArrayList<>();
        private final ILuotKhamRepository luotKhamKhoLuuTruThanhVien2;
        private final IPhongKhamRepository phongKhoLuuTruThanhVien;

        public InMemoryExamQueuePort() {
            this(null, null);
        }

        public InMemoryExamQueuePort(ILuotKhamRepository visitRepository, IPhongKhamRepository roomRepository) {
            this.luotKhamKhoLuuTruThanhVien2 = visitRepository;
            this.phongKhoLuuTruThanhVien = roomRepository;
            seedDefaultIcds();
        }

        // Xử lý seed mặc định icds
        private void seedDefaultIcds() {
            String[][] cacMacDinh = {
                    {"1", "I10", "Bệnh tăng huyết áp vô căn (nguyên phát)"},
                    {"2", "E11", "Bệnh đái tháo đường không phụ thuộc insulin (typ 2)"},
                    {"3", "J00", "Viêm mũi họng cấp [cảm thường]"},
                    {"4", "J02", "Viêm họng cấp"},
                    {"5", "J20", "Viêm phế quản cấp"},
                    {"6", "K29", "Viêm dạ dày và tá tràng"},
                    {"7", "A09", "Tiêu chảy và viêm dạ dày - ruột do nhiễm khuẩn"}
            };
            for (String[] dong : cacMacDinh) {
                ICD icd = new ICD();
                icd.setId(Integer.parseInt(dong[0]));
                icd.setMaICD(dong[1]);
                icd.setTenBenh(dong[2]);
                danhMucIcd.add(icd);
            }
        }

        // Lấy hôm nay hàng chờ khám
        @Override
        public List<KhamBenhHangDoiMatHang> layHangDoiKhamBenhHomNay(int facilityId, int doctorId) {
            return List.copyOf(cacPhanTuHangDoiThanhVien);
        }

        // Lấy bệnh nhân lượt khám lịch sử
        @Override
        public List<KhamBenhLichSuMatHang> layLichSuLuotKhamBenhNhan(int patientId) {
            return lichSuTheoBenhNhan.getOrDefault(patientId, List.of());
        }

        // Tìm kiếm mã bệnh ICD danh mục
        @Override
        public List<ICD> timDanhMucChanDoanIcd(String keyword) {
            if (keyword == null || keyword.isBlank()) return List.copyOf(danhMucIcd);
            String q = keyword.trim().toLowerCase(java.util.Locale.ROOT);
            return danhMucIcd.stream()
                    .filter(i -> (i.getMaICD() != null && i.getMaICD().toLowerCase(java.util.Locale.ROOT).contains(q))
                            || (i.getTenBenh() != null && i.getTenBenh().toLowerCase(java.util.Locale.ROOT).contains(q)))
                    .toList();
        }

        @Override
        public Optional<KhamBenhHangDoiMatHang> layLuotKhamLichSu(int patientId, int visitId, PhanQuyenNguCanh context) {
            return cacPhanTuHangDoiThanhVien.stream().filter(row -> row.idBenhNhan() == patientId && row.idLuotKham() == visitId).findFirst();
        }

        // Lấy lượt khám chi tiết
        @Override
        public Optional<LuotKham> layChiTietLuotKham(int visitId) {
            return luotKhamKhoLuuTruThanhVien2 != null ? luotKhamKhoLuuTruThanhVien2.getById(visitId) : Optional.empty();
        }

        // Lấy đang hoạt động phòng khám các phòng khám
        @Override
        public List<PhongKham> layDanhSachPhongKhamDangHoatDong() {
            return phongKhoLuuTruThanhVien != null ? phongKhoLuuTruThanhVien.getActiveRooms() : List.of();
        }

        // Gán mã bệnh ICD danh mục
        public void setIcdCatalog(List<ICD> items) {
            danhMucIcd.clear();
            if (items != null) danhMucIcd.addAll(items);
        }

        // Gán hàng chờ khám các mục
        public void setQueueItems(List<KhamBenhHangDoiMatHang> items) {
            cacPhanTuHangDoiThanhVien.clear();
            if (items != null) cacPhanTuHangDoiThanhVien.addAll(items);
        }

        // Gán lịch sử
        public void setHistory(int patientId, List<KhamBenhLichSuMatHang> items) {
            lichSuTheoBenhNhan.put(patientId, items == null ? List.of() : List.copyOf(items));
        }
    }

    public static final class InMemoryRoomRepository implements IPhongKhamRepository {
        private final Map<Integer, PhongKham> cacPhongThanhVien = new ConcurrentHashMap<>();

        // Lấy theo mã định danh
        @Override
        public Optional<PhongKham> getById(int id) {
            return Optional.ofNullable(cacPhongThanhVien.get(id));
        }

        @Override
        public List<PhongKham> getActiveRooms() {
            return cacPhongThanhVien.values().stream().filter(room -> room.isHoatDong() && !room.isDeleted()).toList();
        }

        // Thêm dữ liệu giao diện
        @Override
        public void add(PhongKham phongKham) {
            if (phongKham != null && phongKham.getId() != null) {
                cacPhongThanhVien.put(phongKham.getId(), phongKham);
            }
        }
    }

    public static final class InMemoryPatientRepository implements IBenhNhanRepository {
        private final Map<Integer, BenhNhan> cacBenhNhanThanhVien = new ConcurrentHashMap<>();

        // Lấy theo mã định danh
        @Override
        public Optional<BenhNhan> getById(int id) {
            return Optional.ofNullable(cacBenhNhanThanhVien.get(id));
        }

        // Lấy theo căn cước công dân
        @Override
        public Optional<BenhNhan> getByCCCD(String cccd) {
            return cacBenhNhanThanhVien.values().stream().filter(p -> Objects.equals(p.getSoCCCD(), cccd)).findFirst();
        }

        // Lấy theo số điện thoại
        @Override
        public Optional<BenhNhan> getByPhone(String phone) {
            return cacBenhNhanThanhVien.values().stream().filter(p -> Objects.equals(p.getDienThoai(), phone)).findFirst();
        }

        // Tìm kiếm
        @Override
        public List<BenhNhan> search(String keyword) {
            return new ArrayList<>(cacBenhNhanThanhVien.values());
        }

        // Tìm kiếm trong phạm vi khoa phòng
        @Override
        public List<BenhNhan> searchInScope(String keyword, int facilityId, int departmentId, int limit) {
            return new ArrayList<>(cacBenhNhanThanhVien.values());
        }

        // Lấy tất cả
        @Override
        public List<BenhNhan> getAll() {
            return new ArrayList<>(cacBenhNhanThanhVien.values());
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
            return cacBenhNhanThanhVien.size();
        }

        // Thêm dữ liệu giao diện
        @Override
        public void add(BenhNhan entity) {
            if (entity != null && entity.getId() != null) {
                cacBenhNhanThanhVien.put(entity.getId(), entity);
            }
        }

        // Cập nhật
        @Override
        public void update(BenhNhan entity) {
            if (entity != null && entity.getId() != null) {
                cacBenhNhanThanhVien.put(entity.getId(), entity);
            }
        }

        // Xóa
        @Override
        public void delete(BenhNhan entity) {
            if (entity != null && entity.getId() != null) {
                cacBenhNhanThanhVien.remove(entity.getId());
            }
        }
    }

    public static final class InMemoryPrescriptionRepository implements IDonThuocRepository {
        private final Map<Integer, DonThuoc> cacDonThuocThanhVien = new ConcurrentHashMap<>();
        private int boDemMa = 1;

        // Lấy theo luot kham mã định danh
        @Override
        public synchronized List<DonThuoc> getByLuotKhamId(int maLuotKham) {
            return cacDonThuocThanhVien.values().stream()
                    .filter(d -> d.getMaLuotKham() == maLuotKham)
                    .toList();
        }

        // Lấy theo mã định danh
        @Override
        public synchronized Optional<DonThuoc> getById(int id) {
            return Optional.ofNullable(cacDonThuocThanhVien.get(id));
        }

        // Lấy tất cả
        @Override
        public synchronized List<DonThuoc> getAll() {
            return new ArrayList<>(cacDonThuocThanhVien.values());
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
            return cacDonThuocThanhVien.size();
        }

        // Thêm dữ liệu giao diện
        @Override
        public synchronized void add(DonThuoc entity) {
            if (entity.getId() == null || entity.getId() == 0) {
                entity.setId(boDemMa++);
            }
            cacDonThuocThanhVien.put(entity.getId(), entity);
        }

        // Cập nhật
        @Override
        public synchronized void update(DonThuoc entity) {
            if (entity.getId() != null) {
                cacDonThuocThanhVien.put(entity.getId(), entity);
            }
        }

        // Xóa
        @Override
        public synchronized void delete(DonThuoc entity) {
            if (entity != null && entity.getId() != null) {
                cacDonThuocThanhVien.remove(entity.getId());
            }
        }
    }

    public static final class InMemoryServiceOrderRepository implements IChiDinhDichVuRepository {
        private final Map<Integer, ChiDinhDichVu> cacChiDinhThanhVien = new ConcurrentHashMap<>();
        private final List<ChiTietKetQuaXetNghiem> cacKetQuaThanhVien = Collections.synchronizedList(new ArrayList<>());
        private int boDemMa = 1;

        // Lưu dữ liệu giao diện
        @Override
        public synchronized void save(ChiDinhDichVu chiDinh) {
            if (chiDinh.getId() == null || chiDinh.getId() == 0) {
                chiDinh.setId(boDemMa++);
            }
            cacChiDinhThanhVien.put(chiDinh.getId(), chiDinh);
        }

        // Lấy theo luot kham
        @Override
        public synchronized List<ChiDinhDichVu> getByLuotKham(int maLuotKham) {
            return cacChiDinhThanhVien.values().stream()
                    .filter(c -> c.getMaLuotKham() == maLuotKham)
                    .toList();
        }

        // Lấy ket qua theo chi dinh
        @Override
        public synchronized List<ChiTietKetQuaXetNghiem> getKetQuaByChiDinh(int maChiDinh) {
            return cacKetQuaThanhVien.stream().filter(r -> r.getMaChiDinhDichVu() == maChiDinh).toList();
        }

        // Lưu ket qua
        @Override
        public synchronized void saveKetQua(ChiTietKetQuaXetNghiem ketQua) {
            cacKetQuaThanhVien.add(ketQua);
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
            return Optional.ofNullable(cacChiDinhThanhVien.get(id));
        }

        // Lấy tất cả
        @Override
        public List<ChiDinhDichVu> getAll() {
            return new ArrayList<>(cacChiDinhThanhVien.values());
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
            return cacChiDinhThanhVien.size();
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
                cacChiDinhThanhVien.remove(entity.getId());
            }
        }
    }

    public static final class InMemoryInventoryRepository implements IKhoRepository {
        private final Map<Integer, MatHang> cacPhanTuThanhVien = new ConcurrentHashMap<>();
        private final Map<Integer, TonKho> cacLoThanhVien = new ConcurrentHashMap<>();

        // Lấy mục theo mã định danh
        @Override
        public Optional<MatHang> getItemById(int id) {
            return Optional.ofNullable(cacPhanTuThanhVien.get(id));
        }

        // Lấy mục theo mã
        @Override
        public Optional<MatHang> getItemByCode(String code) {
            return cacPhanTuThanhVien.values().stream().filter(i -> Objects.equals(i.getMaItem(), code)).findFirst();
        }

        // Lưu mục
        @Override
        public MatHang saveItem(MatHang item) {
            if (item.getId() != null) cacPhanTuThanhVien.put(item.getId(), item);
            return item;
        }

        // Tìm kiếm các mục
        @Override
        public List<MatHang> searchItems(String keyword, Boolean hoatDong) {
            return new ArrayList<>(cacPhanTuThanhVien.values());
        }

        // Lấy kho theo mã định danh
        @Override
        public Optional<Kho> getKhoById(int id) {
            return Optional.empty();
        }

        // Lấy available batches
        @Override
        public List<TonKho> getAvailableBatches(int maKho, int maItem) {
            return cacLoThanhVien.values().stream().filter(b -> b.getMaKho() == maKho && b.getMaItem() == maItem).toList();
        }

        // Lấy batches theo kho
        @Override
        public List<TonKho> getBatchesByKho(int maKho) {
            return cacLoThanhVien.values().stream().filter(b -> b.getMaKho() == maKho).toList();
        }

        // Lấy hàng loạt theo mã định danh
        @Override
        public Optional<TonKho> getBatchById(int id) {
            return Optional.ofNullable(cacLoThanhVien.get(id));
        }

        // Lưu ton kho
        @Override
        public TonKho saveTonKho(TonKho tonKho) {
            if (tonKho.getId() != null) cacLoThanhVien.put(tonKho.getId(), tonKho);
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

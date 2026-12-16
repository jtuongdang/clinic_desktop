package vn.clinicmanagement.desktop.modules.doctor;

import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.patienthistory.get.GetBenhNhanTienSuHandler;
import vn.clinicmanagement.application.reception.get.GetBacSiHangDoiHandler;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.application.reports.DocBenhAnDienTuHandler;
import vn.clinicmanagement.infrastructure.persistence.reports.PhieuInLamSangRepository;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.patient.TienSuBenhRepository;
import vn.clinicmanagement.infrastructure.persistence.reception.TiepDonHangDoiRepository;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;

/**
 * Lắp ráp các thao tác đọc JDBC có kiểm tra quyền và ghi kiểm toán cho khu vực bác sĩ.
 */
public final class BacSiCompositionRoot {
    private BacSiCompositionRoot() {}

    private static final KiemToanWriteConnection FALLBACK_AUDIT = new KiemToanWriteConnection() {
        @Override public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) {}
        @Override public void appendIndependently(HeThongKiemToanNhapLieu entry) {}
        @Override public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) {}
    };

    // Khởi tạo cấu hình mặc định cho màn hình
    public static Services createDefault() {
        PhienVongDoiDichVu lifecycle = new PhienVongDoiDichVu(
                NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)),
                Clock.systemUTC(),
                FALLBACK_AUDIT);
        return create(lifecycle);
    }

    // Tạo mới thành phần
    public static Services create(PhienVongDoiDichVu sessionLifecycle) {
        Objects.requireNonNull(sessionLifecycle, "sessionLifecycle");
        JdbcGiaoDichQuanLy transactions = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider connections = new JdbcConnectionProvider(transactions);
        JdbcKiemToanRepository audit = new JdbcKiemToanRepository(
                connections, SqlConnection::getConnection);
        PhanQuyenDichVu authorization = new PhanQuyenDichVu(
                sessionLifecycle,
                new NhanVienRepository(connections),
                new HeThongRepository(connections));
        return new Services(
                new GetBacSiHangDoiHandler(
                        new TiepDonHangDoiRepository(connections), authorization, audit),
                new GetBenhNhanTienSuHandler(
                        new TienSuBenhRepository(connections), authorization, audit),
                new DocBenhAnDienTuHandler(PhieuInLamSangRepository::loadScopedMedicalRecord, authorization, audit));
    }

    public record Services(
            GetBacSiHangDoiHandler doctorQueue,
            GetBenhNhanTienSuHandler patientHistory,
            DocBenhAnDienTuHandler medicalRecord) {
        public Services(GetBacSiHangDoiHandler doctorQueue, GetBenhNhanTienSuHandler patientHistory) {
            this(doctorQueue, patientHistory, null);
        }

        public Services {
            Objects.requireNonNull(doctorQueue, "doctorQueue");
            Objects.requireNonNull(patientHistory, "patientHistory");
        }
    }
}

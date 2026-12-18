package vn.clinicmanagement.desktop.modules.doctor;

import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.patienthistory.get.GetBenhNhanTienSuHandler;
import vn.clinicmanagement.application.reception.get.GetBacSiHangDoiHandler;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.application.reports.emr.DocBenhAnDienTuHandler;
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

    private static final KiemToanWriteConnection DU_PHONG_KIEM_TOAN = new KiemToanWriteConnection() {
        @Override public void ghiTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
        @Override public void ghiDocLap(HeThongKiemToanNhapLieu entry) {}
        @Override public void ghiBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void ghiBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
    };

    // Khởi tạo cấu hình mặc định cho màn hình
    public static Services createDefault() {
        PhienVongDoiDichVu vongDoi = new PhienVongDoiDichVu(
                NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)),
                Clock.systemUTC(),
                DU_PHONG_KIEM_TOAN);
        return create(vongDoi);
    }

    // Tạo mới thành phần
    public static Services create(PhienVongDoiDichVu sessionLifecycle) {
        Objects.requireNonNull(sessionLifecycle, "sessionLifecycle");
        JdbcGiaoDichQuanLy quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        JdbcKiemToanRepository kiemToan = new JdbcKiemToanRepository(
                nguonKetNoi, SqlConnection::getConnection);
        PhanQuyenDichVu phanQuyen = new PhanQuyenDichVu(
                sessionLifecycle,
                new NhanVienRepository(nguonKetNoi),
                new HeThongRepository(nguonKetNoi));
        return new Services(
                new GetBacSiHangDoiHandler(
                        new TiepDonHangDoiRepository(nguonKetNoi), phanQuyen, kiemToan),
                new GetBenhNhanTienSuHandler(
                        new TienSuBenhRepository(nguonKetNoi), phanQuyen, kiemToan),
                new DocBenhAnDienTuHandler(PhieuInLamSangRepository::loadScopedMedicalRecord, phanQuyen, kiemToan));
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

package vn.clinicmanagement.desktop.modules.doctor;

import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.patienthistory.get.GetBenhNhanTienSuHandler;
import vn.clinicmanagement.application.reception.get.GetBacSiHangDoiHandler;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.application.reports.emr.DocBenhAnDienTuHandler;
import vn.clinicmanagement.infrastructure.persistence.baocao.PhieuInLamSangRepository;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.benhnhan.TienSuBenhRepository;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonHangDoiRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;

/**
 * Lắp ráp các thao tác đọc JDBC có kiểm tra quyền và ghi kiểm toán cho khu vực bác sĩ.
 */
public final class BacSiCompositionRoot {
    private BacSiCompositionRoot() {}

    private static final IKiemToanWriteRepository DU_PHONG_KIEM_TOAN = new IKiemToanWriteRepository() {
        @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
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
        KiemToanWriteRepository kiemToan = new KiemToanWriteRepository(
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
                new DocBenhAnDienTuHandler(PhieuInLamSangRepository::getBenhAnTrongPhamVi, phanQuyen, kiemToan));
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

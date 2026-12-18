package vn.clinicmanagement.desktop.modules.doctor;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.WorkScopeChoice;
import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BacSiCompositionRootTest {
    private static final KiemToanWriteConnection RONG_KIEM_TOAN = new KiemToanWriteConnection() {
        @Override public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) {}
        @Override public void appendIndependently(HeThongKiemToanNhapLieu entry) {}
        @Override public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) {}
    };

    private PhienVongDoiDichVu vongDoiThanhVien;

    @AfterEach
    void cleanUp() {
        NguoiDungPhien.getInstance().clearSession();
    }

    @Test
    void composesGuardedQueueAndHistoryHandlersWithoutOpeningDatabaseConnections() {
        vongDoiThanhVien = new PhienVongDoiDichVu(
                NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)),
                Clock.systemUTC(),
                RONG_KIEM_TOAN);
        vongDoiThanhVien.startSession(new DaHoanTatDangNhapPhien(
                701, "synthetic-doctor", "Synthetic Doctor",
                new RoleChoice(42, "DOCTOR", "Synthetic Doctor"),
                new WorkScopeChoice(11, "Synthetic Facility", 21, "Synthetic Department"),
                UUID.randomUUID(),
                Instant.now()));

        BacSiCompositionRoot.Services cacDichVu = BacSiCompositionRoot.create(vongDoiThanhVien);

        assertNotNull(cacDichVu.doctorQueue());
        assertNotNull(cacDichVu.patientHistory());
    }

    @Test
    void rejectsNullDependencies() {
        vongDoiThanhVien = new PhienVongDoiDichVu(
                NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)),
                Clock.systemUTC(),
                RONG_KIEM_TOAN);
        BacSiCompositionRoot.Services cacDichVu = BacSiCompositionRoot.create(vongDoiThanhVien);

        assertThrows(NullPointerException.class, () -> BacSiCompositionRoot.create(null));
        assertThrows(NullPointerException.class,
                () -> new BacSiCompositionRoot.Services(null, cacDichVu.patientHistory()));
        assertThrows(NullPointerException.class,
                () -> new BacSiCompositionRoot.Services(cacDichVu.doctorQueue(), null));
    }
}

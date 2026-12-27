package vn.clinicmanagement.application.examination;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.examination.handler.ThaoTacHangDoiKhamBenhHandler;
import vn.clinicmanagement.application.examination.interfaces.IKhamBenhThaoTacHangDoiRepository;
import vn.clinicmanagement.application.examination.interfaces.IKhamBenhThaoTacHangDoiRepository.InpatientAdmissionRow;
import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PhanGiuongNoiTruHandlerTest {
    private final AtomicInteger assignCalls = new AtomicInteger();
    private final AtomicInteger releaseCalls = new AtomicInteger();

    private final List<InpatientAdmissionRow> sampleRows = List.of(
            new InpatientAdmissionRow(101, "101", "BN001", "Nguyễn Văn A", "M", "Khoa Nội", "Nhập viện", "Buồng: B101 | Giường: G01", LocalDateTime.of(2026, 12, 27, 8, 0)),
            new InpatientAdmissionRow(102, "102", "BN002", "Trần Thị B", "F", "Khoa Ngoại", "Nhập viện", "", LocalDateTime.of(2026, 12, 27, 9, 0))
    );

    private final IKhamBenhThaoTacHangDoiRepository port = (IKhamBenhThaoTacHangDoiRepository) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{IKhamBenhThaoTacHangDoiRepository.class},
            (p, m, args) -> switch (m.getName()) {
                case "getDanhSachLuotNhapVien" -> sampleRows;
                case "isLuotKhamTrongPhamVi" -> {
                    int visitId = (Integer) args[0];
                    int facilityId = (Integer) args[1];
                    int deptId = (Integer) args[2];
                    yield facilityId == 1 && (deptId == 0 || (deptId == 10 && visitId == 101));
                }
                case "isLuotKhamCuaBacSi" -> {
                    int visitId = (Integer) args[0];
                    int facilityId = (Integer) args[1];
                    int doctorId = (Integer) args[2];
                    yield facilityId == 1 && doctorId == 2 && visitId == 101;
                }
                case "setGiuongNoiTru" -> {
                    assignCalls.incrementAndGet();
                    yield null;
                }
                case "releaseGiuongNoiTru" -> {
                    releaseCalls.incrementAndGet();
                    yield null;
                }
                default -> throw new UnsupportedOperationException(m.getName());
            });

    @Test
    void adminCanListAssignAndReleaseAcrossFacility() {
        PhanQuyenTestFixture.nguCanh(1, 1, "ADMIN", 1, 1, UUID.randomUUID());
        var handler = PhanQuyenTestFixture.gan(new ThaoTacHangDoiKhamBenhHandler(port));

        var list = handler.getDanhSachLuotNhapVien(1);
        assertEquals(2, list.size());

        handler.setGiuongNoiTru(102, 1, "Buồng 202", "G05", "Theo dõi", 1);
        handler.releaseGiuongNoiTru(101, 1, 1);
        assertEquals(1, assignCalls.get());
        assertEquals(1, releaseCalls.get());
    }

    @Test
    void doctorSeesOnlyOwnDepartmentAndCanAssignOwnVisit() {
        PhanQuyenTestFixture.nguCanh(2, 4, "DOCTOR", 1, 10, UUID.randomUUID());
        var handler = PhanQuyenTestFixture.gan(new ThaoTacHangDoiKhamBenhHandler(port));

        var list = handler.getDanhSachLuotNhapVien(1);
        assertEquals(1, list.size());
        assertEquals(101, list.get(0).idLuotKham());

        handler.setGiuongNoiTru(101, 1, "Buồng 101", "G02", "", 2);
        handler.releaseGiuongNoiTru(101, 1, 2);
        assertEquals(1, assignCalls.get());
        assertEquals(1, releaseCalls.get());

        // Visit 102 is in another department -> must be rejected
        assertThrows(SecurityException.class, () -> handler.setGiuongNoiTru(102, 1, "Buồng 202", "G01", "", 2));
        assertThrows(SecurityException.class, () -> handler.getDanhSachLuotNhapVien(999));
    }

    @Test
    void receptionistCannotModifyInpatientBeds() {
        PhanQuyenTestFixture.nguCanh(5, 3, "RECEPTIONIST", 1, 10, UUID.randomUUID());
        var handler = PhanQuyenTestFixture.gan(new ThaoTacHangDoiKhamBenhHandler(port));

        assertThrows(SecurityException.class, () -> handler.setGiuongNoiTru(101, 1, "Buồng 101", "G01", "", 5));
        assertThrows(SecurityException.class, () -> handler.releaseGiuongNoiTru(101, 1, 5));
        assertEquals(0, assignCalls.get());
        assertEquals(0, releaseCalls.get());
    }
}

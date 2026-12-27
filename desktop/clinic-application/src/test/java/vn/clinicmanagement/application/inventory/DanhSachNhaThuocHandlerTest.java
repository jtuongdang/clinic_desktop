package vn.clinicmanagement.application.inventory;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.inventory.handler.DanhSachNhaThuocHandler;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository;
import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DanhSachNhaThuocHandlerTest {
    private static final LocalDateTime FROM = LocalDateTime.of(2026, 12, 1, 0, 0);
    private static final LocalDateTime TO = LocalDateTime.of(2026, 12, 20, 0, 0);

    @Test
    void adminAndPharmacistCanReadAllFacilityTicketsWithoutWarehouseAssignment() {
        var repository = new StubRepository();
        var expected = repository.getDanhSachPhieu(1, FROM, TO);

        for (String role : List.of("ADMIN", "PHARMACIST")) {
            PhanQuyenTestFixture.nguCanh(10, role.equals("ADMIN") ? 1 : 2, role, 1, 100, UUID.randomUUID());
            var handler = PhanQuyenTestFixture.gan(new DanhSachNhaThuocHandler(repository));

            assertEquals(expected, handler.getDanhSachPhieu(1, FROM, TO, INhaThuocDanhSachRepository.NgayLoc.TONG_HOP));
        }
    }

    @Test
    void adminCanReadAllFacilityPrescriptionQueueRows() {
        var repository = new StubRepository();
        var expected = repository.getDanhSachDonThuoc(1, FROM, TO);
        PhanQuyenTestFixture.nguCanh(10, 1, "ADMIN", 1, 100, UUID.randomUUID());
        var handler = PhanQuyenTestFixture.gan(new DanhSachNhaThuocHandler(repository));

        assertEquals(expected, handler.getDanhSachDonThuoc(1, FROM, TO, INhaThuocDanhSachRepository.NgayLoc.TONG_HOP));
    }

    @Test
    void rejectsFacilityOutsideActiveSession() {
        PhanQuyenTestFixture.nguCanh(10, 1, "ADMIN", 1, 100, UUID.randomUUID());
        var handler = PhanQuyenTestFixture.gan(new DanhSachNhaThuocHandler(new StubRepository()));

        assertThrows(SecurityException.class,
                () -> handler.getDanhSachPhieu(2, FROM, TO, INhaThuocDanhSachRepository.NgayLoc.TONG_HOP));
        assertThrows(SecurityException.class,
                () -> handler.getDanhSachDonThuoc(2, FROM, TO, INhaThuocDanhSachRepository.NgayLoc.TONG_HOP));
    }

    private static final class StubRepository implements INhaThuocDanhSachRepository {
        private final List<Phieu> tickets = List.of(
                new Phieu(1, "NHAP_KHO", "IN-1", "DA_NHAP", FROM, FROM, null, "", 10, "Kho tổng", "", "NHAP_NCC", BigDecimal.TEN),
                new Phieu(2, "XUAT_KHO", "OUT-1", "DA_XUAT", FROM, FROM, null, "", 20, "Kho trực", "", "XUAT_LE", BigDecimal.ONE));
        private final List<DonThuocChoCap> prescriptions = List.of(
                new DonThuocChoCap(3, "RX-1", "DA_DUYET", FROM, FROM, 20, "Kho trực", "Bệnh nhân", "Bác sĩ",
                        "VISIT-1", BigDecimal.TEN));

        @Override public List<Phieu> getDanhSachPhieu(int facilityId, LocalDateTime from, LocalDateTime to) { return tickets; }
        @Override public List<Phieu> getDanhSachPhieu(int facilityId, LocalDateTime from, LocalDateTime to, NgayLoc dateField) {
            return tickets;
        }
        @Override public List<DonThuocChoCap> getDanhSachDonThuoc(int facilityId, LocalDateTime from, LocalDateTime to) { return prescriptions; }
        @Override public List<DonThuocChoCap> getDanhSachDonThuoc(int facilityId, LocalDateTime from, LocalDateTime to, NgayLoc dateField) {
            return prescriptions;
        }
        @Override public OptionalInt getKhoCuaPhieu(String type, int documentId, int facilityId) { return OptionalInt.empty(); }
        @Override public Optional<PhieuChiTietDayDu> getChiTietDayDuPhieu(String type, int id, int facilityId) { return Optional.empty(); }
        @Override public List<Thuoc> getDanhMucThuoc(int facilityId, Integer warehouseId) { return List.of(); }
        @Override public Map<String, String> getDuLieuThuocDayDu(int itemId, int facilityId) { return Map.of(); }
        @Override public List<TheKhoDong> getTheKho(int itemId, int facilityId, Integer warehouseId) { return List.of(); }
        @Override public List<PhieuChiTietDong> getChiTietPhieu(String type, int id, int facilityId) { return List.of(); }
        @Override public Bang getDanhSachGiaoDichThuocVatTu(DanhSach type, int facilityId, Integer warehouseId,
                                                            LocalDateTime from, LocalDateTime to) {
            return new Bang(List.of(), List.of());
        }
    }
}

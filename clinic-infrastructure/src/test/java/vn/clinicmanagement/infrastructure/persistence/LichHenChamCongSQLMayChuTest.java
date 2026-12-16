package vn.clinicmanagement.infrastructure.persistence;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDuLieu.TiepDon;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanSuQueryRepository;
import vn.clinicmanagement.infrastructure.persistence.reception.LichHenTiepDonRepository;
import vn.clinicmanagement.infrastructure.persistence.reception.TiepDonHangDoiRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "clinic.qa.sql.enabled", matches = "true")
class LichHenChamCongSQLMayChuTest {
    private static final int FACILITY = 1;
    private static final int DEPARTMENT = 1;
    private static final int ADMIN = 1;
    private static final int DOCTOR = 2;
    private static int roomId;
    private static int serviceId;

    @BeforeAll
    static void requireDisposableDatabase() throws SQLException {
        String url = System.getenv().getOrDefault("DB_URL", "");
        if (!url.matches("jdbc:sqlserver://127\\.0\\.0\\.1:[0-9]+;databaseName=clinic_qa_[a-z0-9_]+;.*")
                || System.getenv().containsKey("DB_CONNECTION_STRING")) {
            throw new IllegalStateException("Use a dedicated loopback clinic_qa_ database.");
        }
        try (Connection c = SqlConnection.getConnection();
             PreparedStatement sql = c.prepareStatement("SELECT DB_NAME()");
             ResultSet rs = sql.executeQuery()) {
            assertTrue(rs.next());
            assertTrue(rs.getString(1).matches("clinic_qa_[a-z0-9_]+"));
        }
        pickCatalogFixtures();
    }

    private static void pickCatalogFixtures() throws SQLException {
        try (Connection c = SqlConnection.getConnection()) {
            roomId = queryInt(c, """
                    SELECT MIN(id) FROM dbo.PhongKham WHERE maKhoa = ? AND hoatDong = 1 AND isDeleted = 0
                    """, DEPARTMENT);
            serviceId = queryInt(c, """
                    SELECT MIN(id) FROM dbo.DanhMucDichVu
                    WHERE hoatDong = ? AND isDeleted = 0 AND loaiDichVu IN ('KHAM','KHAM_BENH')
                    """, 1);
            assertTrue(roomId > 0 && serviceId > 0);
        }
    }

    @Test
    void guardsAppointmentTransitionsAndPreventsDuplicateVisitsUnderConcurrentCheckIn() throws Exception {
        try (Connection c = SqlConnection.getConnection()) {
            int patient = createPatient(c);
            LocalDate today = LocalDate.now();
            int appointment = createAppointment(c, patient, today);
            var visible = LichHenTiepDonRepository.load(today, today, null, FACILITY);
            assertTrue(visible.stream().anyMatch(row -> row.id() == appointment));

            assertFalse(LichHenTiepDonRepository.load(today, today, null, FACILITY + 100)
                    .stream().anyMatch(row -> row.id() == appointment));
            assertThrows(IllegalStateException.class,
                    () -> LichHenTiepDonRepository.confirm(appointment, FACILITY + 100, ADMIN));
            LichHenTiepDonRepository.confirm(appointment, FACILITY, ADMIN);
            assertThrows(IllegalStateException.class,
                    () -> LichHenTiepDonRepository.confirm(appointment, FACILITY, ADMIN));

            var workers = Executors.newFixedThreadPool(2);
            try {
                var start = new CountDownLatch(1);
                var first = workers.submit(() -> checkInAfter(start, appointment, patient, today));
                var second = workers.submit(() -> checkInAfter(start, appointment, patient, today));
                start.countDown();
                assertNotEquals(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS),
                        "Exactly one concurrent request should create a visit");
            } finally {
                workers.shutdownNow();
            }

            assertEquals(1, queryInt(c, "SELECT COUNT(*) FROM dbo.LuotKham WHERE maLichHen = ?", appointment));
            assertEquals(roomId, queryInt(c,
                    "SELECT maPhongKham FROM dbo.LuotKham WHERE maLichHen = ?", appointment));
            assertEquals(serviceId, queryInt(c, """
                    SELECT gia.maDichVu FROM dbo.DangKyKhamGia gia
                    JOIN dbo.LuotKham lk ON lk.id = gia.maLuotKham WHERE lk.maLichHen = ?
                    """, appointment));
            assertThrows(IllegalStateException.class,
                    () -> LichHenTiepDonRepository.cancel(appointment, FACILITY, ADMIN, "QA"));

            int cancelled = createAppointment(c, patient, today);
            assertThrows(IllegalArgumentException.class,
                    () -> LichHenTiepDonRepository.cancel(cancelled, FACILITY, ADMIN, " "));
            LichHenTiepDonRepository.cancel(cancelled, FACILITY, ADMIN, "QA");
            assertThrows(IllegalStateException.class, () -> checkIn(cancelled, patient, today));
            assertEquals(0, queryInt(c, "SELECT COUNT(*) FROM dbo.LuotKham WHERE maLichHen = ?", cancelled));
        }
    }

    @Test
    void checkInStoresTheSelectedRoomAndServiceAndFreezesTheCatalogPrice() throws SQLException {
        try (Connection c = SqlConnection.getConnection()) {
            int room = createRoom(c, DEPARTMENT, true);
            String serviceName = "QA Giá khám " + UUID.randomUUID();
            BigDecimal originalPrice = new BigDecimal("321456.78");
            int service = createService(c, serviceName, "KHAM_BENH", originalPrice, true);
            LocalDate date = LocalDate.of(2031, 5, 4);
            int patient = createPatient(c);
            int appointment = createAppointment(c, patient, date);

            var receipt = checkIn(appointment, patient, room, service, date);
            assertEquals(1, receipt.queueNumber());
            assertAppointmentState(c, appointment, "HOAN_THANH");
            assertPersistedVisit(c, receipt, appointment, patient, room, service, serviceName, originalPrice, date);

            String updatedName = serviceName + " mới";
            BigDecimal newPrice = new BigDecimal("432567.89");
            try (PreparedStatement sql = c.prepareStatement(
                    "UPDATE dbo.DanhMucDichVu SET tenDichVu = ?, donGia = ? WHERE id = ?")) {
                sql.setString(1, updatedName);
                sql.setBigDecimal(2, newPrice);
                sql.setInt(3, service);
                assertEquals(1, sql.executeUpdate());
            }
            int nextAppointment = createAppointment(c, patient, date);
            var nextReceipt = checkIn(nextAppointment, patient, room, service, date);
            assertEquals(2, nextReceipt.queueNumber());
            assertPersistedVisit(c, nextReceipt, nextAppointment, patient, room, service, updatedName, newPrice, date);
            assertPersistedVisit(c, receipt, appointment, patient, room, service, serviceName, originalPrice, date);
        }
    }

    @Test
    void rejectsUnavailableRoomsOrServicesWithoutCompletingTheAppointmentOrConsumingAQueueNumber() throws SQLException {
        try (Connection c = SqlConnection.getConnection()) {
            int patient = createPatient(c);
            LocalDate date = LocalDate.of(2031, 5, 4);
            int appointment = createAppointment(c, patient, date);
            int room = createRoom(c, DEPARTMENT, true);
            int inactiveRoom = createRoom(c, DEPARTMENT, false);
            int otherDepartment = queryInt(c, "SELECT MIN(id) FROM dbo.Khoa WHERE maCoSo = 1 AND id <> ?", DEPARTMENT);
            assertTrue(otherDepartment > 0);
            int wrongRoom = createRoom(c, otherDepartment, true);
            BigDecimal price = new BigDecimal("62500.00");
            String serviceName = "QA Dịch vụ hợp lệ";
            int service = createService(c, serviceName, "KHAM", price, true);
            int inactiveService = createService(c, "QA Dịch vụ ngừng", "KHAM", price, false);
            int nonConsultationService = createService(c, "QA Xét nghiệm", "XET_NGHIEM", price, true);

            assertThrows(IllegalStateException.class, () -> checkIn(appointment, patient, inactiveRoom, service, date));
            assertThrows(IllegalStateException.class, () -> checkIn(appointment, patient, wrongRoom, service, date));
            assertThrows(IllegalStateException.class, () -> LichHenTiepDonRepository.checkIn(
                    appointment, patient, DOCTOR, FACILITY + 100, DEPARTMENT, room, service, "QA", ADMIN, date));
            assertThrows(IllegalStateException.class, () -> checkIn(appointment, patient, room, inactiveService, date));
            assertAppointmentState(c, appointment, "CHO_XAC_NHAN");
            assertThrows(IllegalStateException.class, () -> checkIn(appointment, patient, room, nonConsultationService, date));
            assertAppointmentState(c, appointment, "CHO_XAC_NHAN");
            assertEquals(0, queryInt(c, "SELECT COUNT(*) FROM dbo.LuotKham WHERE maLichHen = ?", appointment));

            var receipt = checkIn(appointment, patient, room, service, date);
            assertEquals(1, receipt.queueNumber());
            assertPersistedVisit(c, receipt, appointment, patient, room, service, serviceName, price, date);
        }
    }

    @Test
    void assignsConsecutiveNumbersToConcurrentAppointmentsAndSeparatesRoomAndDateQueues() throws Exception {
        try (Connection c = SqlConnection.getConnection()) {
            int room = createRoom(c, DEPARTMENT, true);
            int otherRoom = createRoom(c, DEPARTMENT, true);
            BigDecimal price = new BigDecimal("78500.50");
            String serviceName = "QA Tiếp đón đồng thời";
            int service = createService(c, serviceName, "KHAM", price, true);
            LocalDate date = LocalDate.of(2031, 5, 4);
            int patient = createPatient(c);
            assertEquals(1, checkIn(createAppointment(c, patient, date), patient, room, service, date).queueNumber());
            assertEquals(1, checkIn(createAppointment(c, patient, date), patient, otherRoom, service, date).queueNumber());
            assertEquals(1, checkIn(createAppointment(c, patient, date.plusDays(1)), patient, room, service, date.plusDays(1)).queueNumber());

            int concurrentCalls = 10;
            var appointments = new ArrayList<Integer>();
            for (int index = 0; index < concurrentCalls; index++) {
                appointments.add(createAppointment(c, patient, date));
            }
            var workers = Executors.newFixedThreadPool(concurrentCalls);
            var ready = new CountDownLatch(concurrentCalls);
            var start = new CountDownLatch(1);
            var results = new ArrayList<Future<TiepDon>>();
            var queueNumbers = new HashSet<Integer>();
            try {
                for (int appointment : appointments) {
                    results.add(workers.submit(() -> {
                        ready.countDown();
                        if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("QA race did not start");
                        return checkIn(appointment, patient, room, service, date);
                    }));
                }
                assertTrue(ready.await(10, TimeUnit.SECONDS), "All workers must be ready before check-in starts");
                start.countDown();
                for (int index = 0; index < results.size(); index++) {
                    var receipt = results.get(index).get(25, TimeUnit.SECONDS);
                    assertTrue(queueNumbers.add(receipt.queueNumber()), "Duplicate queue number");
                    assertPersistedVisit(c, receipt, appointments.get(index), patient, room, service, serviceName, price, date);
                }
            } finally {
                start.countDown();
                workers.shutdownNow();
            }

            assertEquals(IntStream.rangeClosed(2, concurrentCalls + 1).boxed().collect(Collectors.toSet()),
                    queueNumbers);
            try (PreparedStatement sql = c.prepareStatement("""
                    SELECT COUNT(*) AS total, COUNT(DISTINCT soThuTu) AS uniqueNumbers
                    FROM dbo.LuotKham WHERE maPhongKham = ? AND ngayKham = ?
                    """)) {
                sql.setInt(1, room);
                sql.setDate(2, Date.valueOf(date));
                try (ResultSet rs = sql.executeQuery()) {
                    assertTrue(rs.next());
                    assertEquals(concurrentCalls + 1, rs.getInt("total"));
                    assertEquals(concurrentCalls + 1, rs.getInt("uniqueNumbers"));
                }
            }
        }
    }

    @Test
    void usesTheSameActiveQueueAsWalkInReception() throws Exception {
        try (Connection c = SqlConnection.getConnection()) {
            LocalDate date = LocalDate.of(2031, 5, 4);
            int room = createRoom(c, DEPARTMENT, true);
            int service = createService(c, "QA Hàng đợi chung", "KHAM", new BigDecimal("70000.00"), true);
            int patient = createPatient(c);
            var first = checkIn(createAppointment(c, patient, date), patient, room, service, date);
            assertEquals(1, first.queueNumber());
            var removed = checkIn(createAppointment(c, patient, date), patient, room, service, date);
            try (PreparedStatement sql = c.prepareStatement(
                    "UPDATE dbo.LuotKham SET isDeleted = 1 WHERE id = ?")) {
                sql.setInt(1, removed.visitId());
                assertEquals(1, sql.executeUpdate());
            }

            int appointment = createAppointment(c, patient, date);
            var fromAppointment = checkIn(appointment, patient, room, service, date);
            assertEquals(2, fromAppointment.queueNumber(),
                    "A soft-deleted visit must be ignored just as it is in walk-in reception");
            var transactions = new JdbcGiaoDichQuanLy();
            var zone = TiepDonHangDoiRepository.CLINIC_ZONE;
            var walkIn = new TiepDonHangDoiRepository(new JdbcConnectionProvider(transactions),
                    Clock.fixed(date.atTime(9, 0).atZone(zone).toInstant(), zone));
            int nextAppointment = createAppointment(c, patient, date);
            var workers = Executors.newFixedThreadPool(2);
            var ready = new CountDownLatch(2);
            var start = new CountDownLatch(1);
            try {
                Future<Integer> scheduled = workers.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("QA race did not start");
                    return checkIn(nextAppointment, patient, room, service, date).queueNumber();
                });
                Future<Integer> unscheduled = workers.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("QA race did not start");
                    var result = transactions.inTransaction(() -> KetQua.success(walkIn.registerVisit(
                            patient, FACILITY, DEPARTMENT, room, service, "Khám thường", "QA",
                            DoiTuongKham.THU_PHI, false, ADMIN)));
                    assertTrue(result.isSuccess(), () -> "Walk-in reception transaction failed: " + result.getError());
                    return result.valueOrThrow().getSoThuTu();
                });
                assertTrue(ready.await(10, TimeUnit.SECONDS));
                start.countDown();
                var numbers = List.of(scheduled.get(25, TimeUnit.SECONDS), unscheduled.get(25, TimeUnit.SECONDS))
                        .stream().sorted().toList();
                assertEquals(List.of(3, 4), numbers);
            } finally {
                start.countDown();
                workers.shutdownNow();
            }
        }
    }

    @Test
    void checkoutRequiresRealCheckInAndPreservesFirstCheckout() throws SQLException {
        var repository = new NhanSuQueryRepository(new JdbcConnectionProvider(new JdbcGiaoDichQuanLy()));
        try (Connection c = SqlConnection.getConnection()) {
            try (var statement = c.createStatement()) {
                statement.executeUpdate("""
                        IF NOT EXISTS (SELECT 1 FROM dbo.CaTruc WHERE hoatDong=1 AND isDeleted=0)
                        BEGIN
                            INSERT dbo.LoaiCa (tenLoaiCa) VALUES (N'Loại ca tổng hợp QA');
                            INSERT dbo.CaTruc (maLoaiCa, tenCa, gioBatDau, gioKetThuc)
                            VALUES (SCOPE_IDENTITY(), N'Ca tổng hợp QA', '08:00', '16:00');
                        END
                        """);
            }
            int employee;
            String code = "QA-" + UUID.randomUUID();
            try (PreparedStatement sql = c.prepareStatement("""
                    INSERT INTO dbo.NhanVien (maNhanVien, ho, ten, username)
                    OUTPUT inserted.id VALUES (?, N'QA', N'Employee', ?)
                    """)) {
                sql.setString(1, code);
                sql.setString(2, code);
                employee = insertId(sql);
            }

            assertThrows(IllegalStateException.class, () -> repository.recordCheckInOrOut(employee, FACILITY, true, ADMIN));
            assertEquals(0, queryInt(c, "SELECT COUNT(*) FROM dbo.LichLamViec WHERE maNhanVien = ?", employee));

            repository.recordCheckInOrOut(employee, FACILITY, false, ADMIN);
            repository.recordCheckInOrOut(employee, FACILITY, true, ADMIN);
            assertThrows(IllegalStateException.class, () -> repository.recordCheckInOrOut(employee, FACILITY, true, ADMIN));
            assertEquals(1, queryInt(c, """
                    SELECT COUNT(*) FROM dbo.ChamCong cc
                    JOIN dbo.LichLamViec llv ON llv.id = cc.maLichLamViec
                    WHERE llv.maNhanVien = ? AND cc.thoiGianCheckOut >= cc.thoiGianCheckIn
                    """, employee));
        }
    }

    private static boolean checkInAfter(CountDownLatch start, int appointment, int patient, LocalDate date)
            throws InterruptedException, SQLException {
        start.await();
        try {
            checkIn(appointment, patient, date);
            return true;
        } catch (IllegalStateException conflict) {
            return false;
        }
    }

    private static void checkIn(int appointment, int patient, LocalDate date) throws SQLException {
        LichHenTiepDonRepository.checkIn(appointment, patient, DOCTOR, FACILITY, DEPARTMENT, roomId, serviceId, "QA", ADMIN, date);
    }

    private static TiepDon checkIn(int appointment, int patient, int room, int service, LocalDate date)
            throws SQLException {
        return LichHenTiepDonRepository.checkIn(appointment, patient, DOCTOR, FACILITY, DEPARTMENT,
                room, service, "QA", ADMIN, date);
    }

    private static int createRoom(Connection c, int department, boolean active) throws SQLException {
        try (PreparedStatement sql = c.prepareStatement("""
                INSERT INTO dbo.PhongKham (maKhoa, tenPhong, hoatDong) OUTPUT inserted.id VALUES (?, ?, ?)
                """)) {
            sql.setInt(1, department);
            sql.setString(2, "QA Phòng " + UUID.randomUUID());
            sql.setBoolean(3, active);
            return insertId(sql);
        }
    }

    private static int createService(Connection c, String name, String type, BigDecimal price, boolean active)
            throws SQLException {
        try (PreparedStatement sql = c.prepareStatement("""
                INSERT INTO dbo.DanhMucDichVu (maDichVu, tenDichVu, loaiDichVu, donGia, hoatDong)
                OUTPUT inserted.id VALUES (?, ?, ?, ?, ?)
                """)) {
            sql.setString(1, "QA-" + UUID.randomUUID());
            sql.setString(2, name);
            sql.setString(3, type);
            sql.setBigDecimal(4, price);
            sql.setBoolean(5, active);
            return insertId(sql);
        }
    }

    private static void assertAppointmentState(Connection c, int appointment, String expected) throws SQLException {
        try (PreparedStatement sql = c.prepareStatement("SELECT trangThai FROM dbo.LichHen WHERE id = ?")) {
            sql.setInt(1, appointment);
            try (ResultSet rs = sql.executeQuery()) {
                assertTrue(rs.next());
                assertEquals(expected, rs.getString(1));
            }
        }
    }

    private static void assertPersistedVisit(Connection c, TiepDon receipt, int appointment, int patient, int room,
                                             int service, String serviceName, BigDecimal price, LocalDate date)
            throws SQLException {
        try (PreparedStatement sql = c.prepareStatement("""
                SELECT lk.id, lk.maBenhNhan, lk.maCoSo, lk.maKhoa, lk.maPhongKham, lk.maDichVuKham,
                       lk.ngayKham, lk.soThuTu, lk.soThuTuDisplay, lk.trangThai, lk.doiTuongKham,
                       gia.maDichVu, gia.tenDichVu, gia.soLuong, gia.donGia
                FROM dbo.LuotKham lk
                JOIN dbo.DangKyKhamGia gia ON gia.maLuotKham = lk.id
                WHERE lk.maLichHen = ?
                """)) {
            sql.setInt(1, appointment);
            try (ResultSet rs = sql.executeQuery()) {
                assertTrue(rs.next(), "Visit and its price snapshot must exist");
                assertEquals(receipt.visitId(), rs.getInt("id"));
                assertEquals(patient, rs.getInt("maBenhNhan"));
                assertEquals(FACILITY, rs.getInt("maCoSo"));
                assertEquals(DEPARTMENT, rs.getInt("maKhoa"));
                assertEquals(room, rs.getInt("maPhongKham"));
                assertEquals(service, rs.getInt("maDichVuKham"));
                assertEquals(date, rs.getDate("ngayKham").toLocalDate());
                assertEquals(receipt.queueNumber(), rs.getInt("soThuTu"));
                assertEquals(String.format(Locale.ROOT, "%02d", receipt.queueNumber()), rs.getString("soThuTuDisplay"));
                assertEquals("CHO_KHAM", rs.getString("trangThai"));
                assertEquals("THU_PHI", rs.getString("doiTuongKham"));
                assertEquals(service, rs.getInt("maDichVu"));
                assertEquals(serviceName, rs.getString("tenDichVu"));
                assertEquals(0, BigDecimal.ONE.compareTo(rs.getBigDecimal("soLuong")));
                assertEquals(price, rs.getBigDecimal("donGia"));
                assertFalse(rs.next(), "Each appointment must produce one visit with one price snapshot");
            }
        }
    }

    private static int createPatient(Connection c) throws SQLException {
        try (PreparedStatement sql = c.prepareStatement("""
                INSERT INTO dbo.BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh, gioiTinh)
                OUTPUT inserted.id VALUES (?, N'QA', N'Patient', ?, 'O')
                """)) {
            sql.setString(1, "QA-" + UUID.randomUUID());
            sql.setDate(2, Date.valueOf(LocalDate.of(1990, 1, 1)));
            return insertId(sql);
        }
    }

    private static int createAppointment(Connection c, int patient, LocalDate date) throws SQLException {
        try (PreparedStatement sql = c.prepareStatement("""
                INSERT INTO dbo.LichHen (maBenhNhan, maBacSi, maCoSo, maKhoa, thoiGianBatDau, thoiGianKetThuc)
                OUTPUT inserted.id VALUES (?, ?, ?, ?, ?, ?)
                """)) {
            sql.setInt(1, patient);
            sql.setInt(2, DOCTOR);
            sql.setInt(3, FACILITY);
            sql.setInt(4, DEPARTMENT);
            sql.setTimestamp(5, Timestamp.valueOf(date.atTime(8, 0)));
            sql.setTimestamp(6, Timestamp.valueOf(date.atTime(8, 30)));
            return insertId(sql);
        }
    }

    private static int insertId(PreparedStatement statement) throws SQLException {
        try (ResultSet rs = statement.executeQuery()) {
            assertTrue(rs.next());
            return rs.getInt(1);
        }
    }

    private static int queryInt(Connection c, String query, int parameter) throws SQLException {
        try (PreparedStatement sql = c.prepareStatement(query)) {
            sql.setInt(1, parameter);
            return insertId(sql);
        }
    }
}

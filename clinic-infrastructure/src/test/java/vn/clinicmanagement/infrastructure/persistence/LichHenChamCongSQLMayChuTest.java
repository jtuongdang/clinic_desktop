package vn.clinicmanagement.infrastructure.persistence;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.TiepDon;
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
    private static final int CO_SO_THANH_VIEN = 1;
    private static final int KHOA_THANH_VIEN = 1;
    private static final int QUAN_TRI = 1;
    private static final int BAC_SI_THANH_VIEN = 2;
    private static int maPhongThanhVien;
    private static int maDichVuThanhVien;

    @BeforeAll
    static void requireDisposableDatabase() throws SQLException {
        String url = System.getenv().getOrDefault("DB_URL", "");
        if (!url.matches("jdbc:sqlserver://127\\.0\\.0\\.1:[0-9]+;databaseName=clinic_qa_[a-z0-9_]+;.*")
                || System.getenv().containsKey("DB_CONNECTION_STRING")) {
            throw new IllegalStateException("Use a dedicated loopback clinic_qa_ database.");
        }
        try (Connection c = SqlConnection.getConnection();
             PreparedStatement sql = c.prepareStatement("SELECT DB_NAME()");
             ResultSet ketQuaTruyVan = sql.executeQuery()) {
            assertTrue(ketQuaTruyVan.next());
            assertTrue(ketQuaTruyVan.getString(1).matches("clinic_qa_[a-z0-9_]+"));
        }
        pickCatalogFixtures();
    }

    private static void pickCatalogFixtures() throws SQLException {
        try (Connection c = SqlConnection.getConnection()) {
            maPhongThanhVien = queryInt(c, """
                    SELECT MIN(id) FROM dbo.PhongKham WHERE maKhoa = ? AND hoatDong = 1 AND isDeleted = 0
                    """, KHOA_THANH_VIEN);
            maDichVuThanhVien = queryInt(c, """
                    SELECT MIN(id) FROM dbo.DanhMucDichVu
                    WHERE hoatDong = ? AND isDeleted = 0 AND loaiDichVu IN ('KHAM','KHAM_BENH')
                    """, 1);
            assertTrue(maPhongThanhVien > 0 && maDichVuThanhVien > 0);
        }
    }

    @Test
    void guardsAppointmentTransitionsAndPreventsDuplicateVisitsUnderConcurrentCheckIn() throws Exception {
        try (Connection c = SqlConnection.getConnection()) {
            int benhNhan = createPatient(c);
            LocalDate homNay = LocalDate.now();
            int lichHen = createAppointment(c, benhNhan, homNay);
            var hienThi = LichHenTiepDonRepository.load(homNay, homNay, null, CO_SO_THANH_VIEN);
            assertTrue(hienThi.stream().anyMatch(row -> row.id() == lichHen));

            assertFalse(LichHenTiepDonRepository.load(homNay, homNay, null, CO_SO_THANH_VIEN + 100)
                    .stream().anyMatch(row -> row.id() == lichHen));
            assertThrows(IllegalStateException.class,
                    () -> LichHenTiepDonRepository.confirm(lichHen, CO_SO_THANH_VIEN + 100, QUAN_TRI));
            LichHenTiepDonRepository.confirm(lichHen, CO_SO_THANH_VIEN, QUAN_TRI);
            assertThrows(IllegalStateException.class,
                    () -> LichHenTiepDonRepository.confirm(lichHen, CO_SO_THANH_VIEN, QUAN_TRI));

            var cacTacVuNen = Executors.newFixedThreadPool(2);
            try {
                var batDau = new CountDownLatch(1);
                var dauTien = cacTacVuNen.submit(() -> checkInAfter(batDau, lichHen, benhNhan, homNay));
                var thuHai = cacTacVuNen.submit(() -> checkInAfter(batDau, lichHen, benhNhan, homNay));
                batDau.countDown();
                assertNotEquals(dauTien.get(10, TimeUnit.SECONDS), thuHai.get(10, TimeUnit.SECONDS),
                        "Exactly one concurrent request should create a visit");
            } finally {
                cacTacVuNen.shutdownNow();
            }

            assertEquals(1, queryInt(c, "SELECT COUNT(*) FROM dbo.LuotKham WHERE maLichHen = ?", lichHen));
            assertEquals(maPhongThanhVien, queryInt(c,
                    "SELECT maPhongKham FROM dbo.LuotKham WHERE maLichHen = ?", lichHen));
            assertEquals(maDichVuThanhVien, queryInt(c, """
                    SELECT gia.maDichVu FROM dbo.DangKyKhamGia gia
                    JOIN dbo.LuotKham lk ON lk.id = gia.maLuotKham WHERE lk.maLichHen = ?
                    """, lichHen));
            assertThrows(IllegalStateException.class,
                    () -> LichHenTiepDonRepository.cancel(lichHen, CO_SO_THANH_VIEN, QUAN_TRI, "QA"));

            int cancelled = createAppointment(c, benhNhan, homNay);
            assertThrows(IllegalArgumentException.class,
                    () -> LichHenTiepDonRepository.cancel(cancelled, CO_SO_THANH_VIEN, QUAN_TRI, " "));
            LichHenTiepDonRepository.cancel(cancelled, CO_SO_THANH_VIEN, QUAN_TRI, "QA");
            assertThrows(IllegalStateException.class, () -> checkIn(cancelled, benhNhan, homNay));
            assertEquals(0, queryInt(c, "SELECT COUNT(*) FROM dbo.LuotKham WHERE maLichHen = ?", cancelled));
        }
    }

    @Test
    void checkInStoresTheSelectedRoomAndServiceAndFreezesTheCatalogPrice() throws SQLException {
        try (Connection c = SqlConnection.getConnection()) {
            int phong = createRoom(c, KHOA_THANH_VIEN, true);
            String tenDichVu2 = "QA Giá khám " + UUID.randomUUID();
            BigDecimal giaBanGoc = new BigDecimal("321456.78");
            int dichVu = createService(c, tenDichVu2, "KHAM_BENH", giaBanGoc, true);
            LocalDate ngay = LocalDate.of(2031, 5, 4);
            int benhNhan = createPatient(c);
            int lichHen = createAppointment(c, benhNhan, ngay);

            var phieuThu = checkIn(lichHen, benhNhan, phong, dichVu, ngay);
            assertEquals(1, phieuThu.soThuTu());
            assertAppointmentState(c, lichHen, "HOAN_THANH");
            assertPersistedVisit(c, phieuThu, lichHen, benhNhan, phong, dichVu, tenDichVu2, giaBanGoc, ngay);

            String tenDaCapNhat = tenDichVu2 + " mới";
            BigDecimal giaMoi = new BigDecimal("432567.89");
            try (PreparedStatement sql = c.prepareStatement(
                    "UPDATE dbo.DanhMucDichVu SET tenDichVu = ?, donGia = ? WHERE id = ?")) {
                sql.setString(1, tenDaCapNhat);
                sql.setBigDecimal(2, giaMoi);
                sql.setInt(3, dichVu);
                assertEquals(1, sql.executeUpdate());
            }
            int keTiepLichHen = createAppointment(c, benhNhan, ngay);
            var keTiepPhieuThu = checkIn(keTiepLichHen, benhNhan, phong, dichVu, ngay);
            assertEquals(2, keTiepPhieuThu.soThuTu());
            assertPersistedVisit(c, keTiepPhieuThu, keTiepLichHen, benhNhan, phong, dichVu, tenDaCapNhat, giaMoi, ngay);
            assertPersistedVisit(c, phieuThu, lichHen, benhNhan, phong, dichVu, tenDichVu2, giaBanGoc, ngay);
        }
    }

    @Test
    void rejectsUnavailableRoomsOrServicesWithoutCompletingTheAppointmentOrConsumingAQueueNumber() throws SQLException {
        try (Connection c = SqlConnection.getConnection()) {
            int benhNhan = createPatient(c);
            LocalDate ngay = LocalDate.of(2031, 5, 4);
            int lichHen = createAppointment(c, benhNhan, ngay);
            int phong = createRoom(c, KHOA_THANH_VIEN, true);
            int ngungHoatDongPhong = createRoom(c, KHOA_THANH_VIEN, false);
            int khacKhoa = queryInt(c, "SELECT MIN(id) FROM dbo.Khoa WHERE maCoSo = 1 AND id <> ?", KHOA_THANH_VIEN);
            assertTrue(khacKhoa > 0);
            int saiPhong = createRoom(c, khacKhoa, true);
            BigDecimal gia2 = new BigDecimal("62500.00");
            String tenDichVu2 = "QA Dịch vụ hợp lệ";
            int dichVu = createService(c, tenDichVu2, "KHAM", gia2, true);
            int ngungHoatDongDichVu = createService(c, "QA Dịch vụ ngừng", "KHAM", gia2, false);
            int khongTuVanDichVu = createService(c, "QA Xét nghiệm", "XET_NGHIEM", gia2, true);

            assertThrows(IllegalStateException.class, () -> checkIn(lichHen, benhNhan, ngungHoatDongPhong, dichVu, ngay));
            assertThrows(IllegalStateException.class, () -> checkIn(lichHen, benhNhan, saiPhong, dichVu, ngay));
            assertThrows(IllegalStateException.class, () -> LichHenTiepDonRepository.checkIn(
                    lichHen, benhNhan, BAC_SI_THANH_VIEN, CO_SO_THANH_VIEN + 100, KHOA_THANH_VIEN, phong, dichVu, "QA", QUAN_TRI, ngay));
            assertThrows(IllegalStateException.class, () -> checkIn(lichHen, benhNhan, phong, ngungHoatDongDichVu, ngay));
            assertAppointmentState(c, lichHen, "CHO_XAC_NHAN");
            assertThrows(IllegalStateException.class, () -> checkIn(lichHen, benhNhan, phong, khongTuVanDichVu, ngay));
            assertAppointmentState(c, lichHen, "CHO_XAC_NHAN");
            assertEquals(0, queryInt(c, "SELECT COUNT(*) FROM dbo.LuotKham WHERE maLichHen = ?", lichHen));

            var phieuThu = checkIn(lichHen, benhNhan, phong, dichVu, ngay);
            assertEquals(1, phieuThu.soThuTu());
            assertPersistedVisit(c, phieuThu, lichHen, benhNhan, phong, dichVu, tenDichVu2, gia2, ngay);
        }
    }

    @Test
    void assignsConsecutiveNumbersToConcurrentAppointmentsAndSeparatesRoomAndDateQueues() throws Exception {
        try (Connection c = SqlConnection.getConnection()) {
            int phong = createRoom(c, KHOA_THANH_VIEN, true);
            int khacPhong = createRoom(c, KHOA_THANH_VIEN, true);
            BigDecimal gia2 = new BigDecimal("78500.50");
            String tenDichVu2 = "QA Tiếp đón đồng thời";
            int dichVu = createService(c, tenDichVu2, "KHAM", gia2, true);
            LocalDate ngay = LocalDate.of(2031, 5, 4);
            int benhNhan = createPatient(c);
            assertEquals(1, checkIn(createAppointment(c, benhNhan, ngay), benhNhan, phong, dichVu, ngay).soThuTu());
            assertEquals(1, checkIn(createAppointment(c, benhNhan, ngay), benhNhan, khacPhong, dichVu, ngay).soThuTu());
            assertEquals(1, checkIn(createAppointment(c, benhNhan, ngay.plusDays(1)), benhNhan, phong, dichVu, ngay.plusDays(1)).soThuTu());

            int dongThoiCacLanGoi = 10;
            var cacLichHen = new ArrayList<Integer>();
            for (int chiSo = 0; chiSo < dongThoiCacLanGoi; chiSo++) {
                cacLichHen.add(createAppointment(c, benhNhan, ngay));
            }
            var cacTacVuNen = Executors.newFixedThreadPool(dongThoiCacLanGoi);
            var sanSang = new CountDownLatch(dongThoiCacLanGoi);
            var batDau = new CountDownLatch(1);
            var cacKetQua = new ArrayList<Future<TiepDon>>();
            var hangDoiCacSo = new HashSet<Integer>();
            try {
                for (int lichHen : cacLichHen) {
                    cacKetQua.add(cacTacVuNen.submit(() -> {
                        sanSang.countDown();
                        if (!batDau.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("QA race did not start");
                        return checkIn(lichHen, benhNhan, phong, dichVu, ngay);
                    }));
                }
                assertTrue(sanSang.await(10, TimeUnit.SECONDS), "All workers must be ready before check-in starts");
                batDau.countDown();
                for (int chiSo = 0; chiSo < cacKetQua.size(); chiSo++) {
                    var phieuThu = cacKetQua.get(chiSo).get(25, TimeUnit.SECONDS);
                    assertTrue(hangDoiCacSo.add(phieuThu.soThuTu()), "Duplicate queue number");
                    assertPersistedVisit(c, phieuThu, cacLichHen.get(chiSo), benhNhan, phong, dichVu, tenDichVu2, gia2, ngay);
                }
            } finally {
                batDau.countDown();
                cacTacVuNen.shutdownNow();
            }

            assertEquals(IntStream.rangeClosed(2, dongThoiCacLanGoi + 1).boxed().collect(Collectors.toSet()),
                    hangDoiCacSo);
            try (PreparedStatement sql = c.prepareStatement("""
                    SELECT COUNT(*) AS total, COUNT(DISTINCT soThuTu) AS uniqueNumbers
                    FROM dbo.LuotKham WHERE maPhongKham = ? AND ngayKham = ?
                    """)) {
                sql.setInt(1, phong);
                sql.setDate(2, Date.valueOf(ngay));
                try (ResultSet ketQuaTruyVan = sql.executeQuery()) {
                    assertTrue(ketQuaTruyVan.next());
                    assertEquals(dongThoiCacLanGoi + 1, ketQuaTruyVan.getInt("total"));
                    assertEquals(dongThoiCacLanGoi + 1, ketQuaTruyVan.getInt("uniqueNumbers"));
                }
            }
        }
    }

    @Test
    void usesTheSameActiveQueueAsWalkInReception() throws Exception {
        try (Connection c = SqlConnection.getConnection()) {
            LocalDate ngay = LocalDate.of(2031, 5, 4);
            int phong = createRoom(c, KHOA_THANH_VIEN, true);
            int dichVu = createService(c, "QA Hàng đợi chung", "KHAM", new BigDecimal("70000.00"), true);
            int benhNhan = createPatient(c);
            var dauTien = checkIn(createAppointment(c, benhNhan, ngay), benhNhan, phong, dichVu, ngay);
            assertEquals(1, dauTien.soThuTu());
            var daXoa = checkIn(createAppointment(c, benhNhan, ngay), benhNhan, phong, dichVu, ngay);
            try (PreparedStatement sql = c.prepareStatement(
                    "UPDATE dbo.LuotKham SET isDeleted = 1 WHERE id = ?")) {
                sql.setInt(1, daXoa.idLuotKham());
                assertEquals(1, sql.executeUpdate());
            }

            int lichHen = createAppointment(c, benhNhan, ngay);
            var tuLichHen = checkIn(lichHen, benhNhan, phong, dichVu, ngay);
            assertEquals(2, tuLichHen.soThuTu(),
                    "A soft-deleted visit must be ignored just as it is in walk-in reception");
            var quanLyGiaoDich = new JdbcGiaoDichQuanLy();
            var muiGio = TiepDonHangDoiRepository.PHONG_KHAM_MUI_GIO;
            var denTrucTiep = new TiepDonHangDoiRepository(new JdbcConnectionProvider(quanLyGiaoDich),
                    Clock.fixed(ngay.atTime(9, 0).atZone(muiGio).toInstant(), muiGio));
            int keTiepLichHen = createAppointment(c, benhNhan, ngay);
            var cacTacVuNen = Executors.newFixedThreadPool(2);
            var sanSang = new CountDownLatch(2);
            var batDau = new CountDownLatch(1);
            try {
                Future<Integer> scheduled = cacTacVuNen.submit(() -> {
                    sanSang.countDown();
                    if (!batDau.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("QA race did not start");
                    return checkIn(keTiepLichHen, benhNhan, phong, dichVu, ngay).soThuTu();
                });
                Future<Integer> chuaXepLich = cacTacVuNen.submit(() -> {
                    sanSang.countDown();
                    if (!batDau.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("QA race did not start");
                    var ketQua = quanLyGiaoDich.inTransaction(() -> KetQua.success(denTrucTiep.registerVisit(
                            benhNhan, CO_SO_THANH_VIEN, KHOA_THANH_VIEN, phong, dichVu, "Khám thường", "QA",
                            DoiTuongKham.THU_PHI, false, QUAN_TRI)));
                    assertTrue(ketQua.isSuccess(), () -> "Walk-in reception transaction failed: " + ketQua.getError());
                    return ketQua.valueOrThrow().getSoThuTu();
                });
                assertTrue(sanSang.await(10, TimeUnit.SECONDS));
                batDau.countDown();
                var cacSo = List.of(scheduled.get(25, TimeUnit.SECONDS), chuaXepLich.get(25, TimeUnit.SECONDS))
                        .stream().sorted().toList();
                assertEquals(List.of(3, 4), cacSo);
            } finally {
                batDau.countDown();
                cacTacVuNen.shutdownNow();
            }
        }
    }

    @Test
    void checkoutRequiresRealCheckInAndPreservesFirstCheckout() throws SQLException {
        var khoLuuTru = new NhanSuQueryRepository(new JdbcConnectionProvider(new JdbcGiaoDichQuanLy()));
        try (Connection c = SqlConnection.getConnection()) {
            try (var cauLenh = c.createStatement()) {
                cauLenh.executeUpdate("""
                        IF NOT EXISTS (SELECT 1 FROM dbo.CaTruc WHERE hoatDong=1 AND isDeleted=0)
                        BEGIN
                            INSERT dbo.LoaiCa (tenLoaiCa) VALUES (N'Loại ca tổng hợp QA');
                            INSERT dbo.CaTruc (maLoaiCa, tenCa, gioBatDau, gioKetThuc)
                            VALUES (SCOPE_IDENTITY(), N'Ca tổng hợp QA', '08:00', '16:00');
                        END
                        """);
            }
            int nhanVien;
            String ma = "QA-" + UUID.randomUUID();
            try (PreparedStatement sql = c.prepareStatement("""
                    INSERT INTO dbo.NhanVien (maNhanVien, ho, ten, username)
                    OUTPUT inserted.id VALUES (?, N'QA', N'Employee', ?)
                    """)) {
                sql.setString(1, ma);
                sql.setString(2, ma);
                nhanVien = insertId(sql);
            }

            assertThrows(IllegalStateException.class, () -> khoLuuTru.recordCheckInOrOut(nhanVien, CO_SO_THANH_VIEN, true, QUAN_TRI));
            assertEquals(0, queryInt(c, "SELECT COUNT(*) FROM dbo.LichLamViec WHERE maNhanVien = ?", nhanVien));

            khoLuuTru.recordCheckInOrOut(nhanVien, CO_SO_THANH_VIEN, false, QUAN_TRI);
            khoLuuTru.recordCheckInOrOut(nhanVien, CO_SO_THANH_VIEN, true, QUAN_TRI);
            assertThrows(IllegalStateException.class, () -> khoLuuTru.recordCheckInOrOut(nhanVien, CO_SO_THANH_VIEN, true, QUAN_TRI));
            assertEquals(1, queryInt(c, """
                    SELECT COUNT(*) FROM dbo.ChamCong cc
                    JOIN dbo.LichLamViec llv ON llv.id = cc.maLichLamViec
                    WHERE llv.maNhanVien = ? AND cc.thoiGianCheckOut >= cc.thoiGianCheckIn
                    """, nhanVien));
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
        LichHenTiepDonRepository.checkIn(appointment, patient, BAC_SI_THANH_VIEN, CO_SO_THANH_VIEN, KHOA_THANH_VIEN, maPhongThanhVien, maDichVuThanhVien, "QA", QUAN_TRI, date);
    }

    private static TiepDon checkIn(int appointment, int patient, int room, int service, LocalDate date)
            throws SQLException {
        return LichHenTiepDonRepository.checkIn(appointment, patient, BAC_SI_THANH_VIEN, CO_SO_THANH_VIEN, KHOA_THANH_VIEN,
                room, service, "QA", QUAN_TRI, date);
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
            try (ResultSet ketQuaTruyVan = sql.executeQuery()) {
                assertTrue(ketQuaTruyVan.next());
                assertEquals(expected, ketQuaTruyVan.getString(1));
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
            try (ResultSet ketQuaTruyVan = sql.executeQuery()) {
                assertTrue(ketQuaTruyVan.next(), "Visit and its price snapshot must exist");
                assertEquals(receipt.idLuotKham(), ketQuaTruyVan.getInt("id"));
                assertEquals(patient, ketQuaTruyVan.getInt("maBenhNhan"));
                assertEquals(CO_SO_THANH_VIEN, ketQuaTruyVan.getInt("maCoSo"));
                assertEquals(KHOA_THANH_VIEN, ketQuaTruyVan.getInt("maKhoa"));
                assertEquals(room, ketQuaTruyVan.getInt("maPhongKham"));
                assertEquals(service, ketQuaTruyVan.getInt("maDichVuKham"));
                assertEquals(date, ketQuaTruyVan.getDate("ngayKham").toLocalDate());
                assertEquals(receipt.soThuTu(), ketQuaTruyVan.getInt("soThuTu"));
                assertEquals(String.format(Locale.ROOT, "%02d", receipt.soThuTu()), ketQuaTruyVan.getString("soThuTuDisplay"));
                assertEquals("CHO_KHAM", ketQuaTruyVan.getString("trangThai"));
                assertEquals("THU_PHI", ketQuaTruyVan.getString("doiTuongKham"));
                assertEquals(service, ketQuaTruyVan.getInt("maDichVu"));
                assertEquals(serviceName, ketQuaTruyVan.getString("tenDichVu"));
                assertEquals(0, BigDecimal.ONE.compareTo(ketQuaTruyVan.getBigDecimal("soLuong")));
                assertEquals(price, ketQuaTruyVan.getBigDecimal("donGia"));
                assertFalse(ketQuaTruyVan.next(), "Each appointment must produce one visit with one price snapshot");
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
            sql.setInt(2, BAC_SI_THANH_VIEN);
            sql.setInt(3, CO_SO_THANH_VIEN);
            sql.setInt(4, KHOA_THANH_VIEN);
            sql.setTimestamp(5, Timestamp.valueOf(date.atTime(8, 0)));
            sql.setTimestamp(6, Timestamp.valueOf(date.atTime(8, 30)));
            return insertId(sql);
        }
    }

    private static int insertId(PreparedStatement statement) throws SQLException {
        try (ResultSet ketQuaTruyVan = statement.executeQuery()) {
            assertTrue(ketQuaTruyVan.next());
            return ketQuaTruyVan.getInt(1);
        }
    }

    private static int queryInt(Connection c, String query, int parameter) throws SQLException {
        try (PreparedStatement sql = c.prepareStatement(query)) {
            sql.setInt(1, parameter);
            return insertId(sql);
        }
    }
}

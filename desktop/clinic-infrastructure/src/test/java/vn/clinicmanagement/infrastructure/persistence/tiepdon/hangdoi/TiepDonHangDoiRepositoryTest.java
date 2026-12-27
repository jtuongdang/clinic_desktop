package vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TimeZone;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TiepDonHangDoiRepositoryTest {
    @Test
    void queueSqlFiltersExactFacilityAndDepartment() {
        String sql = TiepDonHangDoiRepository.scopedQueueSql();

        assertTrue(sql.contains("l.maCoSo=?"));
        assertTrue(sql.contains("l.maKhoa=?"));
        assertTrue(sql.contains("l.isDeleted=0"));
        assertTrue(sql.contains("p.isDeleted=0"));
        assertTrue(sql.contains("l.trangThai<>'DA_HUY'"));
    }

    @Test
    void doctorQueueSqlFiltersDateExactScopeActiveRowsAndOnlyApprovedStatuses() {
        String sql = TiepDonHangDoiRepository.activeDoctorQueueSql();

        assertTrue(sql.contains("l.ngayKham=?"));
        assertTrue(sql.contains("l.maCoSo=?"));
        assertTrue(sql.contains("l.maKhoa=?"));
        assertTrue(sql.contains("l.isDeleted=0"));
        assertTrue(sql.contains("p.isDeleted=0"));
        assertTrue(sql.contains("l.trangThai IN ('CHO_KHAM','DANG_KHAM','CHO_CLS')"));
        assertFalse(sql.contains("DA_HUY"));
        assertFalse(sql.contains("DA_KHAM"));
        assertFalse(sql.contains("KET_LUAN"));
        assertFalse(sql.contains("HOAN_THANH"));
        assertFalse(sql.contains("maBacSi"));
    }

    @Test
    void doctorQueueBindsRequestedDateAndExactTeamScopeAndMapsSyntheticRow() throws Exception {
        SyntheticDoctorQueueJdbc jdbc = new SyntheticDoctorQueueJdbc();
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(jdbc.ketNoiThanhVien);
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        TiepDonHangDoiRepository khoLuuTru = new TiepDonHangDoiRepository(nguonKetNoi);
        LocalDate ngay = LocalDate.of(2026, 11, 6);

        List<TiepDonHangDoiMatHang> cacPhanTu = withSyntheticStandaloneConnection(
                jdbc.ketNoiThanhVien, () -> khoLuuTru.getHangDoiBacSiDangHoatDong(ngay, 3, 8));

        assertEquals(1, cacPhanTu.size());
        var phanTu = cacPhanTu.get(0);
        assertEquals(51, phanTu.idLuotKham());
        assertEquals(72, phanTu.idBenhNhan());
        assertEquals("BN-SYN-72", phanTu.maBenhNhan());
        assertEquals("Người bệnh tổng hợp", phanTu.tenBenhNhan());
        assertEquals(91, phanTu.idPhong());
        assertEquals("Phòng tổng hợp", phanTu.tenPhong());
        assertEquals(5, phanTu.soThuTu());
        assertEquals("05", phanTu.soThuTuHienThi());
        assertEquals("CHO_CLS", phanTu.trangThai());
        assertEquals(LocalDateTime.of(2026, 11, 5, 8, 30), phanTu.thoiDiemDangKy());
        assertEquals(ngay, phanTu.ngayKham());
        assertEquals(TiepDonHangDoiRepository.activeDoctorQueueSql(), jdbc.cauLenhThanhVien.sql);
        assertEquals(ngay, jdbc.cauLenhThanhVien.cacLienKetThanhVien.get(1));
        assertEquals(3, jdbc.cauLenhThanhVien.cacLienKetThanhVien.get(2));
        assertEquals(8, jdbc.cauLenhThanhVien.cacLienKetThanhVien.get(3));
    }

    @Test
    void roomSummarySqlFiltersRoomsAndJoinedVisitsByBothScopeKeys() {
        String sql = TiepDonHangDoiRepository.scopedRoomSummariesSql();

        assertTrue(sql.contains("l.maCoSo=?"));
        assertTrue(sql.contains("l.maKhoa=?"));
        assertTrue(sql.contains("k.maCoSo=?"));
        assertTrue(sql.contains("k.id=?"));
        assertTrue(sql.contains("l.isDeleted=0"));
        assertTrue(sql.contains("k.isDeleted=0"));
        assertTrue(sql.contains("p.isDeleted=0"));
    }

    @Test
    void transactionalRegisterVisitRecordsOneUnitOfWorkChangeAndMapsSyntheticVisit() {
        SyntheticReceptionJdbc jdbc = new SyntheticReceptionJdbc(4, 208);
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(jdbc.ketNoiThanhVien);
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        TiepDonHangDoiRepository khoLuuTru = new TiepDonHangDoiRepository(nguonKetNoi);

        KetQua<LuotKham> ketQua = quanLyGiaoDich.inTransaction(() -> {
            assertTrue(nguonKetNoi.isTransactionActive());
            LuotKham daDangKy = khoLuuTru.dangKyLuotKham(
                    37, 2, 12, 104, " TAI_KHAM ", " Kiem tra dinh ky ", DoiTuongKham.THU_PHI, false, 15);
            assertEquals(0, jdbc.soLanDong);
            return KetQua.success(daDangKy);
        });

        assertTrue(ketQua.isSuccess());
        LuotKham luotKham = ketQua.getValue().orElseThrow();
        assertSyntheticVisit(luotKham, 208, 37, 2, 12, 104, 4, "04",
                "TAI_KHAM", "Kiem tra dinh ky", DoiTuongKham.THU_PHI, false);
        assertRecordedVisitSql(jdbc, 37, 2, 12, 104, 4, "04",
                "TAI_KHAM", "Kiem tra dinh ky", DoiTuongKham.THU_PHI, false, 15);
        assertEquals(List.of(false), jdbc.tuDongXacNhanGiaoDichCaiDat);
        assertEquals(1, jdbc.soLanXacNhan);
        assertEquals(0, jdbc.soLanHoanTac);
        assertEquals(1, jdbc.soLanDong);
        assertFalse(nguonKetNoi.isTransactionActive());
    }

    @Test
    void standaloneRegisterVisitRecordsZeroUnitOfWorkChangesPreservesAutocommitLeaseAndMapsSyntheticVisit()
            throws Exception {
        SyntheticReceptionJdbc standaloneJdbc = new SyntheticReceptionJdbc(7, 302);
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(
                new SyntheticReceptionJdbc(99, 999).ketNoiThanhVien);
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        TiepDonHangDoiRepository khoLuuTru = new TiepDonHangDoiRepository(nguonKetNoi);

        LuotKham luotKham = withSyntheticStandaloneConnection(standaloneJdbc.ketNoiThanhVien, () -> {
            assertFalse(nguonKetNoi.isTransactionActive());
            return khoLuuTru.dangKyLuotKham(
                    41, 3, 18, 205, " KHAM_MOI ", " Kham tong quat ", DoiTuongKham.BHYT, true, 19);
        });
        assertSyntheticVisit(luotKham, 302, 41, 3, 18, 205, 7, "07",
                "KHAM_MOI", "Kham tong quat", DoiTuongKham.BHYT, true);
        assertRecordedVisitSql(standaloneJdbc, 41, 3, 18, 205, 7, "07",
                "KHAM_MOI", "Kham tong quat", DoiTuongKham.BHYT, true, 19);
        assertTrue(standaloneJdbc.tuDongXacNhanGiaoDichCaiDat.isEmpty());
        assertEquals(0, standaloneJdbc.soLanXacNhan);
        assertEquals(0, standaloneJdbc.soLanHoanTac);
        assertEquals(1, standaloneJdbc.soLanDong);
    }

    @Test
    void defaultConstructorUsesExplicitClinicZoneClock() {
        SyntheticReceptionJdbc jdbc = new SyntheticReceptionJdbc(1, 100);
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(jdbc.ketNoiThanhVien);
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        TiepDonHangDoiRepository khoLuuTru = new TiepDonHangDoiRepository(nguonKetNoi);

        assertEquals(TiepDonHangDoiRepository.PHONG_KHAM_MUI_GIO, khoLuuTru.clock().getZone());
    }

    @Test
    void registerVisitUsesCapturedVietnamBusinessTimeDespiteNonVietnamDefaultZone() throws Exception {
        TimeZone banGocMuiGio = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
            Instant coDinhThoiDiem = Instant.parse("2026-11-06T18:30:00Z");
            LocalDate ngayMongDoiVietNam = LocalDate.of(2026, 11, 7);
            LocalDateTime mongDoiVietNamNgayGio = LocalDateTime.of(2026, 11, 7, 1, 30, 0);
            LocalDate ngayUtc = LocalDate.of(2026, 11, 6);

            assertFalse(ngayMongDoiVietNam.equals(ngayUtc));

            SyntheticReceptionJdbc jdbc = new SyntheticReceptionJdbc(3, 501);
            JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(jdbc.ketNoiThanhVien);
            JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
            Clock utcCoMuiGioDongHo = Clock.fixed(coDinhThoiDiem, ZoneId.of("UTC"));
            TiepDonHangDoiRepository khoLuuTru =
                    new TiepDonHangDoiRepository(nguonKetNoi, utcCoMuiGioDongHo);

            assertEquals(TiepDonHangDoiRepository.PHONG_KHAM_MUI_GIO, khoLuuTru.clock().getZone());

            LuotKham luotKham = withSyntheticStandaloneConnection(
                    jdbc.ketNoiThanhVien,
                    () -> khoLuuTru.dangKyLuotKham(
                            88, 1, 5, 20, "KHAM_MOI", "Kham tong quat", DoiTuongKham.THU_PHI, false, 9));

            assertEquals(ngayMongDoiVietNam, luotKham.getNgayKham());
            assertEquals(mongDoiVietNamNgayGio, luotKham.getThoiGianTiepNhan());
            assertEquals(luotKham.getNgayKham(), luotKham.getThoiGianTiepNhan().toLocalDate());

            assertEquals(2, jdbc.cacCauLenh.size());
            RecordedStatement hangDoiChon = jdbc.cacCauLenh.get(0);
            assertTrue(hangDoiChon.sql.startsWith("SELECT ISNULL(MAX(soThuTu), 0) + 1 FROM LuotKham"));
            assertEquals(20, hangDoiChon.cacLienKetThanhVien.get(1));
            assertEquals(ngayMongDoiVietNam, hangDoiChon.cacLienKetThanhVien.get(2));

            RecordedStatement luotKhamChen = jdbc.cacCauLenh.get(1);
            assertTrue(luotKhamChen.sql.startsWith("INSERT INTO LuotKham"));
            assertEquals(88, luotKhamChen.cacLienKetThanhVien.get(1));
            assertEquals(1, luotKhamChen.cacLienKetThanhVien.get(2));
            assertEquals(5, luotKhamChen.cacLienKetThanhVien.get(3));
            assertEquals(20, luotKhamChen.cacLienKetThanhVien.get(4));
            assertNull(luotKhamChen.cacLienKetThanhVien.get(5));
            assertEquals(TrangThaiLuotKham.CHO_KHAM.name(), luotKhamChen.cacLienKetThanhVien.get(6));
            assertEquals(3, luotKhamChen.cacLienKetThanhVien.get(7));
            assertEquals("03", luotKhamChen.cacLienKetThanhVien.get(8));
            assertEquals(ngayMongDoiVietNam, luotKhamChen.cacLienKetThanhVien.get(9));
            assertTrue(luotKhamChen.cacLienKetThanhVien.get(10) instanceof Timestamp);
            Timestamp gioiHanDauThoiGian = (Timestamp) luotKhamChen.cacLienKetThanhVien.get(10);
            assertEquals(Timestamp.valueOf(mongDoiVietNamNgayGio), gioiHanDauThoiGian);
            assertEquals(mongDoiVietNamNgayGio, gioiHanDauThoiGian.toLocalDateTime());
            assertEquals(ngayMongDoiVietNam, gioiHanDauThoiGian.toLocalDateTime().toLocalDate());

            assertEquals(luotKham.getNgayKham(), hangDoiChon.cacLienKetThanhVien.get(2));
            assertEquals(luotKham.getNgayKham(), luotKhamChen.cacLienKetThanhVien.get(9));
        } finally {
            TimeZone.setDefault(banGocMuiGio);
        }
    }

    @Test
    void registerVisitInTransactionUsesCapturedVietnamBusinessTimeDespiteNonVietnamDefaultZone() {
        TimeZone banGocMuiGio = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
            Instant coDinhThoiDiem = Instant.parse("2026-11-06T18:30:00Z");
            LocalDate ngayMongDoiVietNam = LocalDate.of(2026, 11, 7);
            LocalDateTime mongDoiVietNamNgayGio = LocalDateTime.of(2026, 11, 7, 1, 30, 0);

            SyntheticReceptionJdbc jdbc = new SyntheticReceptionJdbc(4, 502);
            JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(jdbc.ketNoiThanhVien);
            JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
            Clock utcCoMuiGioDongHo = Clock.fixed(coDinhThoiDiem, ZoneId.of("UTC"));
            TiepDonHangDoiRepository khoLuuTru =
                    new TiepDonHangDoiRepository(nguonKetNoi, utcCoMuiGioDongHo);

            KetQua<LuotKham> ketQua = quanLyGiaoDich.inTransaction(() ->
                    KetQua.success(khoLuuTru.dangKyLuotKham(
                            88, 1, 5, 20, "KHAM_MOI", "Kham tong quat", DoiTuongKham.THU_PHI, false, 9)));

            assertTrue(ketQua.isSuccess());
            LuotKham luotKham = ketQua.getValue().orElseThrow();
            assertEquals(ngayMongDoiVietNam, luotKham.getNgayKham());
            assertEquals(mongDoiVietNamNgayGio, luotKham.getThoiGianTiepNhan());
            assertEquals(2, jdbc.cacCauLenh.size());
            RecordedStatement hangDoiChon = jdbc.cacCauLenh.get(0);
            assertEquals(ngayMongDoiVietNam, hangDoiChon.cacLienKetThanhVien.get(2));

            RecordedStatement luotKhamChen = jdbc.cacCauLenh.get(1);
            assertEquals(ngayMongDoiVietNam, luotKhamChen.cacLienKetThanhVien.get(9));
            Timestamp gioiHanDauThoiGian = (Timestamp) luotKhamChen.cacLienKetThanhVien.get(10);
            assertEquals(Timestamp.valueOf(mongDoiVietNamNgayGio), gioiHanDauThoiGian);
        } finally {
            TimeZone.setDefault(banGocMuiGio);
        }
    }

    @Test
    void registerVisitWithServiceIdPersistsMaDichVuKham() {
        SyntheticReceptionJdbc jdbc = new SyntheticReceptionJdbc(5, 601);
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(jdbc.ketNoiThanhVien);
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        TiepDonHangDoiRepository khoLuuTru = new TiepDonHangDoiRepository(nguonKetNoi);

        KetQua<LuotKham> ketQua = quanLyGiaoDich.inTransaction(() -> KetQua.success(
                khoLuuTru.dangKyLuotKham(
                        55, 1, 1, 12, 11, "Khám bệnh", "Đau họng", DoiTuongKham.THU_PHI, false, 7)));

        assertTrue(ketQua.isSuccess());
        LuotKham luotKham = ketQua.getValue().orElseThrow();
        assertEquals(Integer.valueOf(11), luotKham.getMaDichVuKham());
        RecordedStatement luotKhamChen = jdbc.cacCauLenh.get(1);
        assertTrue(luotKhamChen.sql.contains("maDichVuKham"));
        assertEquals(11, luotKhamChen.cacLienKetThanhVien.get(5));
        assertEquals(Types.INTEGER, luotKhamChen.sqlCacLoai.get(5));
        RecordedStatement gia = jdbc.cacCauLenh.get(2);
        assertTrue(gia.sql.startsWith("INSERT INTO DangKyKhamGia"));
        assertEquals(601, gia.cacLienKetThanhVien.get(1));
        assertEquals(7, gia.cacLienKetThanhVien.get(2));
        assertEquals(11, gia.cacLienKetThanhVien.get(3));
    }

    @Test
    void loiChotGiaRollbackCaLuotDangKy() {
        SyntheticReceptionJdbc jdbc = new SyntheticReceptionJdbc(5, 602);
        jdbc.cacDongAnhChup = 0;
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(jdbc.ketNoiThanhVien);
        var khoLuuTru = new TiepDonHangDoiRepository(new JdbcConnectionProvider(quanLyGiaoDich));
        var ketQua = quanLyGiaoDich.inTransaction(() -> KetQua.success(khoLuuTru.dangKyLuotKham(
                55, 1, 1, 12, 11, "Khám bệnh", "", DoiTuongKham.THU_PHI, false, 7)));
        assertTrue(ketQua.isFailure());
        assertEquals(0, jdbc.soLanXacNhan);
        assertEquals(1, jdbc.soLanHoanTac);
    }

    private static void assertSyntheticVisit(
            LuotKham visit,
            int expectedId,
            int expectedPatientId,
            int expectedFacilityId,
            int expectedDepartmentId,
            int expectedRoomId,
            int expectedQueueNumber,
            String expectedQueueDisplay,
            String expectedRegistrationType,
            String expectedReason,
            DoiTuongKham expectedPayerType,
            boolean expectedPriority) {
        assertNotNull(visit);
        assertEquals(expectedId, visit.getId());
        assertEquals(expectedPatientId, visit.getMaBenhNhan());
        assertEquals(expectedFacilityId, visit.getMaCoSo());
        assertEquals(expectedDepartmentId, visit.getMaKhoa());
        assertEquals(expectedRoomId, visit.getMaPhongKham());
        assertEquals(TrangThaiLuotKham.CHO_KHAM, visit.getTrangThai());
        assertEquals(expectedQueueNumber, visit.getSoThuTu());
        assertEquals(expectedQueueDisplay, visit.getSoThuTuDisplay());
        assertNotNull(visit.getNgayKham());
        assertNotNull(visit.getThoiGianTiepNhan());
        assertEquals(expectedReason, visit.getLyDoKham());
        assertEquals(expectedPayerType, visit.getDoiTuongKham());
        assertEquals(expectedRegistrationType, visit.getLoaiDangKyKham());
        assertEquals(expectedPriority, visit.isDnVnTien());
    }

    private static void assertRecordedVisitSql(
            SyntheticReceptionJdbc jdbc,
            int expectedPatientId,
            int expectedFacilityId,
            int expectedDepartmentId,
            int expectedRoomId,
            int expectedQueueNumber,
            String expectedQueueDisplay,
            String expectedRegistrationType,
            String expectedReason,
            DoiTuongKham expectedPayerType,
            boolean expectedPriority,
            int expectedCreatedBy) {
        assertEquals(2, jdbc.cacCauLenh.size());

        RecordedStatement hangDoiChon = jdbc.cacCauLenh.get(0);
        assertTrue(hangDoiChon.sql.startsWith("SELECT ISNULL(MAX(soThuTu), 0) + 1 FROM LuotKham"));
        assertEquals(expectedRoomId, hangDoiChon.cacLienKetThanhVien.get(1));
        assertNotNull(hangDoiChon.cacLienKetThanhVien.get(2));
        assertTrue(hangDoiChon.daDongThanhVien);
        assertTrue(hangDoiChon.ketQuaTruyVanDaDong);

        RecordedStatement luotKhamChen = jdbc.cacCauLenh.get(1);
        assertTrue(luotKhamChen.sql.startsWith("INSERT INTO LuotKham"));
        assertTrue(luotKhamChen.sql.contains("OUTPUT INSERTED.id"));
        assertEquals(expectedPatientId, luotKhamChen.cacLienKetThanhVien.get(1));
        assertEquals(expectedFacilityId, luotKhamChen.cacLienKetThanhVien.get(2));
        assertEquals(expectedDepartmentId, luotKhamChen.cacLienKetThanhVien.get(3));
        assertEquals(expectedRoomId, luotKhamChen.cacLienKetThanhVien.get(4));
        assertNull(luotKhamChen.cacLienKetThanhVien.get(5));
        assertEquals(Types.INTEGER, luotKhamChen.sqlCacLoai.get(5));
        assertEquals(TrangThaiLuotKham.CHO_KHAM.name(), luotKhamChen.cacLienKetThanhVien.get(6));
        assertEquals(expectedQueueNumber, luotKhamChen.cacLienKetThanhVien.get(7));
        assertEquals(expectedQueueDisplay, luotKhamChen.cacLienKetThanhVien.get(8));
        assertNotNull(luotKhamChen.cacLienKetThanhVien.get(9));
        assertTrue(luotKhamChen.cacLienKetThanhVien.get(10) instanceof Timestamp);
        assertEquals(expectedReason, luotKhamChen.cacLienKetThanhVien.get(11));
        assertEquals(expectedPayerType.name(), luotKhamChen.cacLienKetThanhVien.get(12));
        assertEquals(expectedRegistrationType, luotKhamChen.cacLienKetThanhVien.get(13));
        assertEquals(expectedPriority, luotKhamChen.cacLienKetThanhVien.get(14));
        assertEquals(expectedCreatedBy, luotKhamChen.cacLienKetThanhVien.get(15));
        assertEquals(Types.INTEGER, luotKhamChen.sqlCacLoai.get(15));
        assertTrue(luotKhamChen.daDongThanhVien);
        assertTrue(luotKhamChen.ketQuaTruyVanDaDong);
    }

    @FunctionalInterface
    private interface ThrowingSupplier<T> {
        T get() throws Exception;
    }

    private static <T> T withSyntheticStandaloneConnection(
            Connection connection, ThrowingSupplier<T> action) throws Exception {
        String urlTongHop = "jdbc:synthetic:reception-queue-test";
        Driver trinhDieuKhien = new SyntheticDriver(urlTongHop, connection);
        Field truongTuyChinhKetNoi = SqlConnection.class.getDeclaredField("TUY_CHINH_KET_NOI_CHUOI");
        truongTuyChinhKetNoi.setAccessible(true);
        String truocKetNoiChuoi = (String) truongTuyChinhKetNoi.get(null);
        DriverManager.registerDriver(trinhDieuKhien);
        try {
            SqlConnection.setConnectionString(urlTongHop);
            return action.get();
        } finally {
            SqlConnection.setConnectionString(truocKetNoiChuoi);
            DriverManager.deregisterDriver(trinhDieuKhien);
        }
    }

    private static JdbcGiaoDichQuanLy transactionManager(
            Connection connection) {
        try {
            Class<?> loaiNhaCungCap = Class.forName(
                    "vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy$ConnectionSupplier");
            Object nhaCungCap = Proxy.newProxyInstance(
                    loaiNhaCungCap.getClassLoader(),
                    new Class<?>[]{loaiNhaCungCap},
                    (proxy, method, args) -> {
                        if ("get".equals(method.getName())) return connection;
                        throw new UnsupportedOperationException(method.getName());
                    });
            Constructor<JdbcGiaoDichQuanLy> hamKhoiTao = JdbcGiaoDichQuanLy.class
                    .getDeclaredConstructor(loaiNhaCungCap);
            hamKhoiTao.setAccessible(true);
            return hamKhoiTao.newInstance(nhaCungCap);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError("Could not configure synthetic JDBC transaction.", ex);
        }
    }

    private static final class SyntheticDriver implements Driver {
        private final String urlDuocHoTro;
        private final Connection ketNoiThanhVien;

        private SyntheticDriver(String supportedUrl, Connection connection) {
            this.urlDuocHoTro = supportedUrl;
            this.ketNoiThanhVien = connection;
        }

        @Override
        public Connection connect(String url, Properties info) {
            return acceptsURL(url) ? ketNoiThanhVien : null;
        }

        @Override
        public boolean acceptsURL(String url) {
            return urlDuocHoTro.equals(url);
        }

        @Override
        public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) {
            return new DriverPropertyInfo[0];
        }

        @Override
        public int getMajorVersion() {
            return 1;
        }

        @Override
        public int getMinorVersion() {
            return 0;
        }

        @Override
        public boolean jdbcCompliant() {
            return false;
        }

        @Override
        public Logger getParentLogger() {
            return Logger.getGlobal();
        }
    }

    private static final class SyntheticReceptionJdbc {
        private final int soKeTiepHangDoi;
        private final int daChenMaLuotKham;
        private final Connection ketNoiThanhVien;
        private final List<RecordedStatement> cacCauLenh = new ArrayList<>();
        private final List<Boolean> tuDongXacNhanGiaoDichCaiDat = new ArrayList<>();
        private int cacDongAnhChup = 1;
        private int soLanXacNhan;
        private int soLanHoanTac;
        private int soLanDong;

        private SyntheticReceptionJdbc(int nextQueueNumber, int insertedVisitId) {
            this.soKeTiepHangDoi = nextQueueNumber;
            this.daChenMaLuotKham = insertedVisitId;
            ketNoiThanhVien = (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "prepareStatement" -> {
                            String sql = (String) args[0];
                            int ketQuaDon = sql.startsWith("SELECT ") ? this.soKeTiepHangDoi : this.daChenMaLuotKham;
                            RecordedStatement cauLenh = new RecordedStatement(sql, ketQuaDon);
                            cauLenh.ketQuaCapNhatThanhVien = cacDongAnhChup;
                            cacCauLenh.add(cauLenh);
                            yield cauLenh.lenhTruyVanThanhVien;
                        }
                        case "setAutoCommit" -> {
                            tuDongXacNhanGiaoDichCaiDat.add((Boolean) args[0]);
                            yield null;
                        }
                        case "commit" -> {
                            soLanXacNhan++;
                            yield null;
                        }
                        case "rollback" -> {
                            soLanHoanTac++;
                            yield null;
                        }
                        case "close" -> {
                            soLanDong++;
                            yield null;
                        }
                        case "isClosed" -> soLanDong > 0;
                        case "toString" -> "SyntheticReceptionConnection";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }

    private static final class SyntheticDoctorQueueJdbc {
        private final RecordedDoctorQueueStatement cauLenhThanhVien =
                new RecordedDoctorQueueStatement(TiepDonHangDoiRepository.activeDoctorQueueSql());
        private final Connection ketNoiThanhVien = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(), new Class<?>[]{Connection.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "prepareStatement" -> {
                        assertEquals(TiepDonHangDoiRepository.activeDoctorQueueSql(), args[0]);
                        yield cauLenhThanhVien.lenhTruyVanThanhVien;
                    }
                    case "close" -> null;
                    case "isClosed" -> false;
                    case "toString" -> "SyntheticDoctorQueueConnection";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static final class RecordedDoctorQueueStatement {
        private final String sql;
        private final Map<Integer, Object> cacLienKetThanhVien = new LinkedHashMap<>();
        private final PreparedStatement lenhTruyVanThanhVien;

        private RecordedDoctorQueueStatement(String sql) {
            this.sql = sql;
            lenhTruyVanThanhVien = (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(), new Class<?>[]{PreparedStatement.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setInt", "setObject" -> {
                            cacLienKetThanhVien.put((Integer) args[0], args[1]);
                            yield null;
                        }
                        case "executeQuery" -> doctorQueueResultSet();
                        case "close" -> null;
                        case "toString" -> "SyntheticDoctorQueuePreparedStatement";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private ResultSet doctorQueueResultSet() {
            boolean[] daTra = {false};
            return (ResultSet) Proxy.newProxyInstance(
                    ResultSet.class.getClassLoader(), new Class<?>[]{ResultSet.class}, (proxy, method, args) -> switch (method.getName()) {
                        case "next" -> {
                            if (daTra[0]) yield false;
                            daTra[0] = true;
                            yield true;
                        }
                        case "getInt" -> switch ((String) args[0]) {
                            case "visitId" -> 51;
                            case "patientId" -> 72;
                            case "roomId" -> 91;
                            case "queueNumber" -> 5;
                            default -> throw new SQLException("Unexpected synthetic integer column.");
                        };
                        case "getString" -> switch ((String) args[0]) {
                            case "patientCode" -> "BN-SYN-72";
                            case "patientName" -> "Người bệnh tổng hợp";
                            case "roomName" -> "Phòng tổng hợp";
                            case "queueDisplay" -> "05";
                            case "trangThai" -> "CHO_CLS";
                            default -> throw new SQLException("Unexpected synthetic string column.");
                        };
                        case "getTimestamp" -> "thoiGianTiepNhan".equals(args[0])
                                ? Timestamp.valueOf(LocalDateTime.of(2026, 11, 5, 8, 30))
                                : throwUnexpectedColumn();
                        case "getDate" -> {
                            assertEquals("ngayKham", args[0]);
                            yield java.sql.Date.valueOf(LocalDate.of(2026, 11, 6));
                        }
                        case "close" -> null;
                        case "toString" -> "SyntheticDoctorQueueResultSet";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private static Timestamp throwUnexpectedColumn() throws SQLException {
            throw new SQLException("Unexpected synthetic timestamp column.");
        }
    }

    private static final class RecordedStatement {
        private final String sql;
        private final int ketQuaDonThanhVien;
        private final Map<Integer, Object> cacLienKetThanhVien = new LinkedHashMap<>();
        private final Map<Integer, Integer> sqlCacLoai = new LinkedHashMap<>();
        private final PreparedStatement lenhTruyVanThanhVien;
        private int ketQuaCapNhatThanhVien = 1;
        private boolean daDongThanhVien;
        private boolean ketQuaTruyVanDaDong;

        private RecordedStatement(String sql, int scalarResult) {
            this.sql = sql;
            this.ketQuaDonThanhVien = scalarResult;
            lenhTruyVanThanhVien = (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(),
                    new Class<?>[]{PreparedStatement.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setInt", "setString", "setBoolean", "setTimestamp" -> {
                            cacLienKetThanhVien.put((Integer) args[0], args[1]);
                            yield null;
                        }
                        case "setObject" -> {
                            int chiSo = (Integer) args[0];
                            cacLienKetThanhVien.put(chiSo, args[1]);
                            if (args.length >= 3 && args[2] instanceof Integer loaiSql) {
                                sqlCacLoai.put(chiSo, loaiSql);
                            }
                            yield null;
                        }
                        case "executeUpdate" -> ketQuaCapNhatThanhVien;
                        case "executeQuery" -> singleIntResultSet();
                        case "close" -> {
                            daDongThanhVien = true;
                            yield null;
                        }
                        case "toString" -> "SyntheticReceptionPreparedStatement";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private ResultSet singleIntResultSet() {
            int[] conTro = {-1};
            return (ResultSet) Proxy.newProxyInstance(
                    ResultSet.class.getClassLoader(),
                    new Class<?>[]{ResultSet.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "next" -> ++conTro[0] == 0;
                        case "getInt" -> {
                            if (conTro[0] != 0 || ((Integer) args[0]) != 1) {
                                throw new SQLException("Unexpected ResultSet access.");
                            }
                            yield ketQuaDonThanhVien;
                        }
                        case "close" -> {
                            ketQuaTruyVanDaDong = true;
                            yield null;
                        }
                        case "toString" -> "SyntheticReceptionResultSet";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }
}

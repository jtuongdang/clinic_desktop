package vn.clinicmanagement.infrastructure.persistence.hethong;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;

import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcKiemToanRepositoryTest {
    private static final Instant THOI_DIEM_XAY_RA = Instant.parse("2026-02-03T04:05:06.123456Z");
    private static final UUID MA_LIEN_KET = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

    @Test
    void invoiceListAuditKeepsEveryEntryAndCommitsOnOneIndependentConnection() {
        var outer = new RecordingConnection();
        var independent = new RecordingConnection();
        var transactions = transactionManager(outer.ketNoiThanhVien);
        var repository = repository(transactions, independent);
        repository.recordNhieuDocLap(List.of(systemEntry(), systemEntry(), systemEntry()));
        assertEquals(3, independent.cacCauLenh.size());
        assertEquals(1, independent.soLanXacNhan);
        assertEquals(1, independent.soLanDong);
        assertEquals(0, outer.cacCauLenh.size());
    }

    @Test
    void invoiceListAuditFailureRollsBackTheIndependentTransaction() {
        var outer = new RecordingConnection();
        var independent = new RecordingConnection(new SQLException("synthetic failure"));
        var repository = repository(transactionManager(outer.ketNoiThanhVien), independent);
        assertThrows(IllegalStateException.class, () -> repository.recordNhieuDocLap(List.of(systemEntry(), systemEntry())));
        assertEquals(0, independent.soLanXacNhan);
        assertEquals(1, independent.soLanHoanTac);
    }

    @Test
    void currentTransactionWritesUseAndRecordChangesOnTheBorrowedConnection() {
        RecordingConnection database = new RecordingConnection();
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(database.ketNoiThanhVien);
        KiemToanWriteRepository khoLuuTru = repository(quanLyGiaoDich, new RecordingConnection());

        KetQua<Void> ketQua2 = quanLyGiaoDich.inTransaction(() -> {
            khoLuuTru.recordTrongGiaoDichHienTai(systemEntry());
            khoLuuTru.recordBenhAnTrongGiaoDichHienTai(medicalEntry());
            return KetQua.success(null);
        });

        assertTrue(ketQua2.isSuccess());
        assertEquals(2, database.cacCauLenh.size());
        assertTrue(database.cacCauLenh.stream().allMatch(s -> s.ketNoiThanhVien == database.ketNoiThanhVien));
        assertTrue(database.cacCauLenh.get(0).sql.startsWith("INSERT INTO NhatKyHeThong"));
        assertTrue(database.cacCauLenh.get(1).sql.startsWith("INSERT INTO NhatKyHoSoBenhAn"));
        assertEquals(1, database.soLanXacNhan);
        assertEquals(0, database.soLanHoanTac);
    }

    @Test
    void currentTransactionAppendsRequireAnActiveTransaction() {
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(new RecordingConnection().ketNoiThanhVien);
        KiemToanWriteRepository khoLuuTru = repository(quanLyGiaoDich, new RecordingConnection());

        assertThrows(IllegalStateException.class, () -> khoLuuTru.recordTrongGiaoDichHienTai(systemEntry()));
        assertThrows(IllegalStateException.class,
                () -> khoLuuTru.recordBenhAnTrongGiaoDichHienTai(medicalEntry()));
    }

    @Test
    void systemInsertMapsOnlyTypedMetadataAndSerializesUtcWithoutLegacyPayload() {
        RecordingConnection database = new RecordingConnection();
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(database.ketNoiThanhVien);
        KiemToanWriteRepository khoLuuTru = repository(quanLyGiaoDich, new RecordingConnection());

        assertTrue(quanLyGiaoDich.inTransaction(() -> {
            khoLuuTru.recordTrongGiaoDichHienTai(systemEntry());
            return KetQua.success(null);
        }).isSuccess());

        RecordedStatement cauLenh = database.cacCauLenh.get(0);
        assertTrue(cauLenh.sql.startsWith("INSERT INTO NhatKyHeThong"));
        assertFalse(containsMutationStatement(cauLenh.sql));
        assertTrue(cauLenh.sql.contains("chiTiet, ipAddress"));
        assertEquals("PATIENT_CREATED", cauLenh.cacLienKetThanhVien.get(2));
        assertEquals(7, cauLenh.cacLienKetThanhVien.get(3));
        assertEquals("DOCTOR", cauLenh.cacLienKetThanhVien.get(4));
        assertEquals(3, cauLenh.cacLienKetThanhVien.get(5));
        assertEquals(5, cauLenh.cacLienKetThanhVien.get(6));
        assertEquals("PATIENT", cauLenh.cacLienKetThanhVien.get(7));
        assertEquals("91", cauLenh.cacLienKetThanhVien.get(8));
        assertEquals("SUCCESS", cauLenh.cacLienKetThanhVien.get(9));
        assertEquals("AUTH_INVALID", cauLenh.cacLienKetThanhVien.get(10));
        assertEquals("station-01", cauLenh.cacLienKetThanhVien.get(11));
        assertEquals(MA_LIEN_KET.toString(), cauLenh.cacLienKetThanhVien.get(12));
        assertEquals(LocalDateTime.of(2026, 2, 3, 4, 5, 6, 123456000), cauLenh.cacLienKetThanhVien.get(13));
        assertEquals(Types.INTEGER, cauLenh.rongCacLoai.get(1));
    }

    @Test
    void medicalRecordInsertMapsAuthenticatedActorAndVisitWithoutFreeTextReason() {
        RecordingConnection database = new RecordingConnection();
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(database.ketNoiThanhVien);
        KiemToanWriteRepository khoLuuTru = repository(quanLyGiaoDich, new RecordingConnection());

        assertTrue(quanLyGiaoDich.inTransaction(() -> {
            khoLuuTru.recordBenhAnTrongGiaoDichHienTai(medicalEntry());
            return KetQua.success(null);
        }).isSuccess());

        RecordedStatement cauLenh = database.cacCauLenh.get(0);
        assertTrue(cauLenh.sql.startsWith("INSERT INTO NhatKyHoSoBenhAn"));
        assertFalse(containsMutationStatement(cauLenh.sql));
        assertEquals(17, cauLenh.cacLienKetThanhVien.get(1));
        assertEquals(7, cauLenh.cacLienKetThanhVien.get(2));
        assertEquals("EMR_VIEW", cauLenh.cacLienKetThanhVien.get(3));
        assertEquals(2, cauLenh.cacLienKetThanhVien.get(4));
        assertEquals("DOCTOR", cauLenh.cacLienKetThanhVien.get(5));
        assertEquals("VISIT", cauLenh.cacLienKetThanhVien.get(8));
        assertEquals("17", cauLenh.cacLienKetThanhVien.get(9));
        assertEquals("SUCCESS", cauLenh.cacLienKetThanhVien.get(10));
        assertEquals(null, cauLenh.cacLienKetThanhVien.get(11));
    }

    @Test
    void independentAppendCommitsSeparatelyAndDoesNotCommitOrRollbackTheOuterTransaction() {
        RecordingConnection benNgoai = new RecordingConnection();
        RecordingConnection docLap = new RecordingConnection();
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(benNgoai.ketNoiThanhVien);
        KiemToanWriteRepository khoLuuTru = repository(quanLyGiaoDich, docLap);

        KetQua<Void> ketQua2 = quanLyGiaoDich.inTransaction(() -> {
            khoLuuTru.recordDocLap(systemEntry());
            return KetQua.failure("SYNTHETIC_FAILURE", "synthetic rollback");
        });

        assertFalse(ketQua2.isSuccess());
        assertNotSame(benNgoai.ketNoiThanhVien, docLap.ketNoiThanhVien);
        assertEquals(0, benNgoai.cacCauLenh.size());
        assertEquals(0, benNgoai.soLanXacNhan);
        assertEquals(1, benNgoai.soLanHoanTac);
        assertEquals(1, docLap.cacCauLenh.size());
        assertEquals(1, docLap.soLanXacNhan);
        assertEquals(0, docLap.soLanHoanTac);
        assertEquals(1, docLap.soLanDong);
    }

    @Test
    void independentAppendRejectsAnInjectedConnectionThatIsTheActiveTransactionConnection() {
        RecordingConnection benNgoai = new RecordingConnection();
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(benNgoai.ketNoiThanhVien);
        KiemToanWriteRepository khoLuuTru = repositoryWithSupplier(quanLyGiaoDich, () -> benNgoai.ketNoiThanhVien);

        KetQua<Void> ketQua2 = quanLyGiaoDich.inTransaction(() -> {
            assertThrows(IllegalStateException.class, () -> khoLuuTru.recordDocLap(systemEntry()));
            return KetQua.success(null);
        });

        assertTrue(ketQua2.isSuccess());
        assertEquals(0, benNgoai.cacCauLenh.size());
        assertEquals(1, benNgoai.soLanXacNhan);
    }

    @Test
    void failedAuditInsertSignalsTheEnclosingTransactionToRollBack() {
        RecordingConnection database = new RecordingConnection(new SQLException("synthetic JDBC failure"));
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(database.ketNoiThanhVien);
        KiemToanWriteRepository khoLuuTru = repository(quanLyGiaoDich, new RecordingConnection());

        KetQua<String> ketQua2 = quanLyGiaoDich.inTransaction(() -> {
            KetQua<Void> nested = quanLyGiaoDich.inTransaction(() -> {
                khoLuuTru.recordTrongGiaoDichHienTai(systemEntry());
                return KetQua.success(null);
            });
            assertFalse(nested.isSuccess());
            return KetQua.success("synthetic outer operation");
        });

        assertFalse(ketQua2.isSuccess());
        assertEquals(0, database.soLanXacNhan);
        assertEquals(1, database.soLanHoanTac);
        assertEquals(1, database.soLanDong);
    }

    @Test
    void v6SqlHasIdempotentLegacyNullableColumnsAndUnconditionalAppendOnlyTriggers() throws Exception {
        String diCu;
        try (var luong = getClass().getResourceAsStream(
                "/migrations/V6__Enhance_Audit_Tables_Append_Only.sql")) {
            if (luong == null) throw new AssertionError("V6 migration resource is missing.");
            diCu = new String(luong.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }

        assertEquals(22, occurrences(diCu, "COL_LENGTH("));
        assertTrue(diCu.contains("occurredAtUtc DATETIME2(7) NULL"));
        assertTrue(diCu.contains("WITH NOCHECK"));
        assertTrue(diCu.contains("ketQua IS NULL OR ketQua IN ('SUCCESS', 'FAILURE', 'DENIED')"));
        assertEquals(2, occurrences(diCu, "AFTER UPDATE, DELETE"));
        assertEquals(2, occurrences(diCu, "THROW 51000"));
        assertFalse(diCu.toUpperCase().contains("UPDATE NHATKY"));
        assertFalse(diCu.toUpperCase().contains("DELETE FROM NHATKY"));
    }

    private static int occurrences(String text, String value) {
        int soLuong = 0;
        int doLech = 0;
        while ((doLech = text.indexOf(value, doLech)) >= 0) {
            soLuong++;
            doLech += value.length();
        }
        return soLuong;
    }

    private static boolean containsMutationStatement(String sql) {
        return java.util.regex.Pattern.compile("\\b(?:UPDATE|DELETE)\\b", java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(sql)
                .find();
    }

    private static HeThongKiemToanNhapLieu systemEntry() {
        return new HeThongKiemToanNhapLieu(
                null, 7, "DOCTOR", 3, 5, KiemToanHanhDongMa.PATIENT_CREATED,
                KiemToanTaiNguyenLoai.PATIENT, 91, KiemToanKetQua.SUCCESS, KiemToanLyDoMa.AUTH_INVALID,
                THOI_DIEM_XAY_RA, "station-01", MA_LIEN_KET);
    }

    private static YTeRecordKiemToanNhapLieu medicalEntry() {
        return new YTeRecordKiemToanNhapLieu(
                17, 7, 2, "DOCTOR", 3, 5, KiemToanHanhDongMa.EMR_VIEW,
                KiemToanKetQua.SUCCESS, null, THOI_DIEM_XAY_RA, "room-02", MA_LIEN_KET);
    }

    private static KiemToanWriteRepository repository(
            JdbcGiaoDichQuanLy transactions,
            RecordingConnection independent) {
        return repositoryWithSupplier(transactions, () -> independent.ketNoiThanhVien);
    }

    private static KiemToanWriteRepository repositoryWithSupplier(
            JdbcGiaoDichQuanLy transactions,
            KiemToanWriteRepository.IndependentConnectionSupplier independentConnections) {
        return new KiemToanWriteRepository(
                new JdbcConnectionProvider(transactions), independentConnections);
    }

    private static JdbcGiaoDichQuanLy transactionManager(
            Connection... connections) {
        try {
            Class<?> loaiNhaCungCap = Class.forName(
                    "vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy$ConnectionSupplier");
            AtomicInteger keTiepKetNoi = new AtomicInteger();
            Object nhaCungCap = Proxy.newProxyInstance(
                    loaiNhaCungCap.getClassLoader(),
                    new Class<?>[]{loaiNhaCungCap},
                    (proxy, method, args) -> {
                        if ("get".equals(method.getName())) {
                            return connections[keTiepKetNoi.getAndIncrement()];
                        }
                        throw new UnsupportedOperationException(method.getName());
                    });
            Constructor<JdbcGiaoDichQuanLy> hamKhoiTao = JdbcGiaoDichQuanLy.class
                    .getDeclaredConstructor(loaiNhaCungCap);
            hamKhoiTao.setAccessible(true);
            return hamKhoiTao.newInstance(nhaCungCap);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not configure synthetic JDBC transaction.", exception);
        }
    }

    private static final class RecordingConnection {
        private final List<RecordedStatement> cacCauLenh = new ArrayList<>();
        private final SQLException chenThatBai;
        private final Connection ketNoiThanhVien;
        private int soLanXacNhan;
        private int soLanHoanTac;
        private int soLanDong;

        private RecordingConnection() {
            this(null);
        }

        private RecordingConnection(SQLException insertFailure) {
            this.chenThatBai = insertFailure;
            ketNoiThanhVien = (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "prepareStatement" -> {
                            RecordedStatement cauLenh = new RecordedStatement((String) args[0], this);
                            cacCauLenh.add(cauLenh);
                            yield cauLenh.lenhTruyVanThanhVien;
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
                        case "setAutoCommit" -> null;
                        case "isClosed" -> soLanDong > 0;
                        case "toString" -> "SyntheticAuditConnection";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }

    private static final class RecordedStatement {
        private final String sql;
        private final RecordingConnection chuSoHuuThanhVien;
        private final Map<Integer, Object> cacLienKetThanhVien = new HashMap<>();
        private final Map<Integer, Integer> rongCacLoai = new HashMap<>();
        private final PreparedStatement lenhTruyVanThanhVien;
        private final Connection ketNoiThanhVien;

        private RecordedStatement(String sql, RecordingConnection owner) {
            this.sql = sql;
            this.chuSoHuuThanhVien = owner;
            this.ketNoiThanhVien = owner.ketNoiThanhVien;
            lenhTruyVanThanhVien = (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(),
                    new Class<?>[]{PreparedStatement.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setInt", "setString", "setObject" -> {
                            cacLienKetThanhVien.put((Integer) args[0], args[1]);
                            yield null;
                        }
                        case "setNull" -> {
                            int chiSo = (Integer) args[0];
                            cacLienKetThanhVien.put(chiSo, null);
                            rongCacLoai.put(chiSo, (Integer) args[1]);
                            yield null;
                        }
                        case "executeUpdate" -> {
                            if (owner.chenThatBai != null) throw owner.chenThatBai;
                            yield 1;
                        }
                        case "close" -> null;
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }
}

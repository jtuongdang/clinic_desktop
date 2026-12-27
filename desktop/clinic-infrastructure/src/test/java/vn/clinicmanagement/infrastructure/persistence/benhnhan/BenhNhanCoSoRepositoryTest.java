package vn.clinicmanagement.infrastructure.persistence.benhnhan;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;

import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BenhNhanCoSoRepositoryTest {
    @Test
    void requiresAnExistingTransactionBeforeReadingOrWriting() {
        SyntheticJdbc jdbc = new SyntheticJdbc(false);
        Persistence luuTru = persistence(jdbc);

        assertThrows(IllegalStateException.class,
                () -> luuTru.repository.ensureLienKetConHieuLuc(41, 11, 5));

        assertTrue(jdbc.cacCauLenh.isEmpty());
    }

    @Test
    void insertsWithPatientFacilityAndAuthenticatedActorAndRecordsOneChange() {
        SyntheticJdbc jdbc = new SyntheticJdbc(false);
        Persistence luuTru = persistence(jdbc);

        KetQua<Integer> ketQua = luuTru.transactions.inTransaction(() -> {
            assertTrue(luuTru.connections.isTransactionActive());
            assertTrue(luuTru.repository.ensureLienKetConHieuLuc(41, 11, 5));
            return KetQua.success(jdbc.soLuongChen);
        });

        assertTrue(ketQua.isSuccess());
        assertEquals(1, ketQua.valueOrThrow());
        assertEquals(2, jdbc.cacCauLenh.size());
        RecordedStatement chon = jdbc.cacCauLenh.get(0);
        assertTrue(chon.sql.contains("UPDLOCK, HOLDLOCK"));
        assertTrue(chon.sql.contains("INDEX(UX_BenhNhanCoSo_Active_Patient_Facility)"));
        assertTrue(chon.sql.contains("maBenhNhan=? AND maCoSo=? AND isDeleted=0"));
        assertEquals(Map.of(1, 41, 2, 11), chon.cacLienKetThanhVien);
        RecordedStatement chen = jdbc.cacCauLenh.get(1);
        assertTrue(chen.sql.startsWith("INSERT INTO BenhNhanCoSo (maBenhNhan, maCoSo, createdBy)"));
        assertEquals(Map.of(1, 41, 2, 11, 3, 5), chen.cacLienKetThanhVien);
        assertEquals(1, jdbc.soLanXacNhan);
        assertEquals(0, jdbc.soLanHoanTac);
    }

    @Test
    void activeLinkIsIdempotentAndDoesNotRecordAChange() {
        SyntheticJdbc jdbc = new SyntheticJdbc(true);
        Persistence luuTru = persistence(jdbc);

        KetQua<Integer> ketQua = luuTru.transactions.inTransaction(() -> {
            assertFalse(luuTru.repository.ensureLienKetConHieuLuc(41, 11, 5));
            assertFalse(luuTru.repository.ensureLienKetConHieuLuc(41, 11, 5));
            return KetQua.success(jdbc.soLuongChen);
        });

        assertTrue(ketQua.isSuccess());
        assertEquals(0, ketQua.valueOrThrow());
        assertEquals(2, jdbc.cacCauLenh.size());
        assertEquals(0, jdbc.soLuongChen);
    }

    @Test
    void softDeletedOnlyLinkIsNotReusedAndAReplacementIsInserted() {
        SyntheticJdbc jdbc = new SyntheticJdbc(false);
        jdbc.coMemDaXoaLienKet = true;
        Persistence luuTru = persistence(jdbc);

        KetQua<Integer> ketQua = luuTru.transactions.inTransaction(() -> {
            assertTrue(luuTru.repository.ensureLienKetConHieuLuc(41, 11, 5));
            return KetQua.success(1);
        });

        assertTrue(ketQua.isSuccess());
        assertEquals(1, ketQua.valueOrThrow());
        assertTrue(jdbc.coMemDaXoaLienKet);
        assertTrue(jdbc.coHoatDongLienKet);
        assertEquals(1, jdbc.soLuongChen);
    }

    private static Persistence persistence(SyntheticJdbc jdbc) {
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(jdbc.ketNoiThanhVien);
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        return new Persistence(quanLyGiaoDich, nguonKetNoi,
                new BenhNhanCoSoRepository(nguonKetNoi));
    }

    private static JdbcGiaoDichQuanLy transactionManager(
            Connection connection) {
        try {
            Class<?> loaiNhaCungCap = Class.forName(
                    "vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy$ConnectionSupplier");
            Object nhaCungCap = Proxy.newProxyInstance(
                    loaiNhaCungCap.getClassLoader(), new Class<?>[]{loaiNhaCungCap},
                    (proxy, method, args) -> connection);
            Constructor<JdbcGiaoDichQuanLy> hamKhoiTao = JdbcGiaoDichQuanLy.class
                    .getDeclaredConstructor(loaiNhaCungCap);
            hamKhoiTao.setAccessible(true);
            return hamKhoiTao.newInstance(nhaCungCap);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError("Could not configure synthetic JDBC transaction.", ex);
        }
    }

    private record Persistence(JdbcGiaoDichQuanLy transactions, JdbcConnectionProvider connections,
                               BenhNhanCoSoRepository repository) {}

    private static final class SyntheticJdbc {
        private final Connection ketNoiThanhVien;
        private final List<RecordedStatement> cacCauLenh = new ArrayList<>();
        private boolean coHoatDongLienKet;
        private boolean coMemDaXoaLienKet;
        private int soLuongChen;
        private int soLanXacNhan;
        private int soLanHoanTac;

        private SyntheticJdbc(boolean hasActiveLink) {
            this.coHoatDongLienKet = hasActiveLink;
            ketNoiThanhVien = (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(), new Class<?>[]{Connection.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setAutoCommit", "close" -> null;
                        case "prepareStatement" -> prepareStatement((String) args[0]);
                        case "commit" -> {
                            soLanXacNhan++;
                            yield null;
                        }
                        case "rollback" -> {
                            soLanHoanTac++;
                            yield null;
                        }
                        case "isClosed" -> false;
                        case "toString" -> "SyntheticPatientFacilityConnection";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private PreparedStatement prepareStatement(String sql) {
            RecordedStatement cauLenh = new RecordedStatement(this, sql);
            cacCauLenh.add(cauLenh);
            return cauLenh.lenhTruyVanThanhVien;
        }

        private ResultSet resultSet(boolean hasRow) {
            int[] conTro = {-1};
            return (ResultSet) Proxy.newProxyInstance(
                    ResultSet.class.getClassLoader(), new Class<?>[]{ResultSet.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "next" -> hasRow && ++conTro[0] == 0;
                        case "getInt" -> 1;
                        case "close" -> null;
                        case "toString" -> "SyntheticPatientFacilityResultSet";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }

    private static final class RecordedStatement {
        private final SyntheticJdbc jdbc;
        private final String sql;
        private final Map<Integer, Object> cacLienKetThanhVien = new LinkedHashMap<>();
        private final PreparedStatement lenhTruyVanThanhVien;

        private RecordedStatement(SyntheticJdbc jdbc, String sql) {
            this.jdbc = jdbc;
            this.sql = sql;
            lenhTruyVanThanhVien = (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(), new Class<?>[]{PreparedStatement.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setInt" -> {
                            cacLienKetThanhVien.put((Integer) args[0], args[1]);
                            yield null;
                        }
                        case "executeQuery" -> jdbc.resultSet(jdbc.coHoatDongLienKet);
                        case "executeUpdate" -> {
                            jdbc.soLuongChen++;
                            jdbc.coHoatDongLienKet = true;
                            yield 1;
                        }
                        case "close" -> null;
                        case "toString" -> "SyntheticPatientFacilityPreparedStatement";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }
}

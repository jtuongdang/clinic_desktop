package vn.clinicmanagement.infrastructure.persistence.nhansu;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;

import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NhanVienRepositoryTest {
    @Test
    void successfulDeleteAdvancesDatabaseAndEntityVersionsOnce() {
        SyntheticJdbc jdbc = new SyntheticJdbc(4, true);
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(jdbc.ketNoiThanhVien);
        NhanVienRepository khoLuuTru = new NhanVienRepository(
                new JdbcConnectionProvider(quanLyGiaoDich));
        NhanVien nhanVien = employee(42, 4L);

        KetQua<Integer> ketQua = quanLyGiaoDich.inTransaction(() -> {
            khoLuuTru.xoa(nhanVien);
            return KetQua.success(1);
        });

        assertTrue(ketQua.isSuccess());
        assertEquals(1, ketQua.getValue().orElseThrow());
        assertEquals(5L, jdbc.phienBanCsdl);
        assertEquals(5L, nhanVien.getVersion());
        assertTrue(jdbc.daXoaKhoiCsdl);
        assertTrue(nhanVien.isDeleted());
    }

    @Test
    void staleDeleteLeavesDatabaseAndEntityStateUnchanged() {
        SyntheticJdbc jdbc = new SyntheticJdbc(5, true);
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(jdbc.ketNoiThanhVien);
        NhanVienRepository khoLuuTru = new NhanVienRepository(
                new JdbcConnectionProvider(quanLyGiaoDich));
        NhanVien nhanVien = employee(42, 4L);

        KetQua<Integer> ketQua = quanLyGiaoDich.inTransaction(() -> {
            try {
                khoLuuTru.xoa(nhanVien);
                throw new AssertionError("Expected stale-version conflict.");
            } catch (IllegalStateException conflict) {
                assertEquals("Nhân viên không tồn tại hoặc dữ liệu đã được cập nhật bởi người khác.",
                        conflict.getMessage());
                return KetQua.success(0);
            }
        });

        assertTrue(ketQua.isSuccess());
        assertEquals(0, ketQua.getValue().orElseThrow());
        assertEquals(5L, jdbc.phienBanCsdl);
        assertFalse(jdbc.daXoaKhoiCsdl);
        assertEquals(4L, nhanVien.getVersion());
        assertFalse(nhanVien.isDeleted());
    }

    @Test
    void missingOutputIdFailsBeforeRecordingUnitOfWorkChange() {
        SyntheticJdbc jdbc = new SyntheticJdbc(0, false);
        JdbcGiaoDichQuanLy quanLyGiaoDich = transactionManager(jdbc.ketNoiThanhVien);
        NhanVienRepository khoLuuTru = new NhanVienRepository(
                new JdbcConnectionProvider(quanLyGiaoDich));
        NhanVien nhanVien = new NhanVien();

        KetQua<Integer> ketQua = quanLyGiaoDich.inTransaction(() -> {
            try {
                khoLuuTru.them(nhanVien);
                throw new AssertionError("Expected missing OUTPUT INSERTED.id failure.");
            } catch (IllegalStateException failure) {
                assertEquals("Không nhận được ID nhân viên sau khi lưu.", failure.getMessage());
                return KetQua.success(0);
            }
        });

        assertTrue(ketQua.isSuccess());
        assertEquals(0, ketQua.getValue().orElseThrow());
        assertNull(nhanVien.getId());
    }

    private static NhanVien employee(int id, long version) {
        NhanVien nhanVien = new NhanVien();
        nhanVien.setId(id);
        nhanVien.setVersion(version);
        return nhanVien;
    }

    private static JdbcGiaoDichQuanLy transactionManager(
            Connection connection) {
        try {
            Class<?> loaiNhaCungCap = Class.forName(
                    "vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy$ConnectionSupplier");
            Object nhaCungCap = Proxy.newProxyInstance(
                    loaiNhaCungCap.getClassLoader(),
                    new Class<?>[]{loaiNhaCungCap},
                    (proxy, method, args) -> connection);
            Constructor<JdbcGiaoDichQuanLy> hamKhoiTao = JdbcGiaoDichQuanLy.class
                    .getDeclaredConstructor(loaiNhaCungCap);
            hamKhoiTao.setAccessible(true);
            return hamKhoiTao.newInstance(nhaCungCap);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError("Could not configure synthetic JDBC transaction.", ex);
        }
    }

    private static final class SyntheticJdbc {
        private final Connection ketNoiThanhVien;
        private long phienBanCsdl;
        private final boolean maDauRa;
        private boolean daXoaKhoiCsdl;
        private final Map<Integer, Object> cacThamSoThanhVien = new LinkedHashMap<>();

        private SyntheticJdbc(long version, boolean outputId) {
            phienBanCsdl = version;
            this.maDauRa = outputId;
            ketNoiThanhVien = (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[]{Connection.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "prepareStatement" -> preparedStatement();
                        case "setAutoCommit", "commit", "rollback", "close" -> null;
                        case "isClosed" -> false;
                        case "toString" -> "SyntheticConnection";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private PreparedStatement preparedStatement() {
            return (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(),
                    new Class<?>[]{PreparedStatement.class},
                    (proxy, method, args) -> {
                        String ten = method.getName();
                        if (ten.startsWith("set")) {
                            cacThamSoThanhVien.put((int) args[0], args.length > 1 ? args[1] : null);
                            return null;
                        }
                        return switch (ten) {
                            case "executeUpdate" -> {
                                long phienBanMongDoi = ((Number) cacThamSoThanhVien.get(3)).longValue();
                                if (phienBanMongDoi == phienBanCsdl && !daXoaKhoiCsdl) {
                                    phienBanCsdl++;
                                    daXoaKhoiCsdl = true;
                                    yield 1;
                                }
                                yield 0;
                            }
                            case "executeQuery" -> resultSet();
                            case "close" -> null;
                            case "toString" -> "SyntheticPreparedStatement";
                            case "hashCode" -> System.identityHashCode(proxy);
                            case "equals" -> proxy == args[0];
                            default -> throw new UnsupportedOperationException(ten);
                        };
                    });
        }

        private ResultSet resultSet() {
            int[] conTro = {-1};
            return (ResultSet) Proxy.newProxyInstance(
                    ResultSet.class.getClassLoader(),
                    new Class<?>[]{ResultSet.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "next" -> maDauRa && ++conTro[0] == 0;
                        case "getInt" -> 66;
                        case "close" -> null;
                        case "toString" -> "SyntheticResultSet";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }
}

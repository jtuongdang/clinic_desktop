package vn.clinicmanagement.infrastructure.persistence.support;

import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Tiện ích thực thi JDBC dùng chung cho các repository (quản lý ConnectionLease, PreparedStatement,
 * ResultSet và giao dịch).
 */
public final class JdbcTemplateHoTro {
    private JdbcTemplateHoTro() {}

    @FunctionalInterface
    public interface SqlBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    @FunctionalInterface
    public interface ConnectionWork<T> {
        T execute(Connection connection) throws SQLException;
    }

    public static <T> T withConnection(
            JdbcConnectionProvider connections, ConnectionWork<T> work, String errorMessage) {
        try (var phienMuonKetNoi = connections.acquire()) {
            return work.execute(phienMuonKetNoi.connection());
        } catch (SQLException ex) {
            throw new IllegalStateException(errorMessage, ex);
        }
    }

    public static <T> List<T> queryList(
            JdbcConnectionProvider connections, String sql, SqlBinder binder,
            RowMapper<T> mapper, String errorMessage) {
        return withConnection(connections, conn -> queryList(conn, sql, binder, mapper), errorMessage);
    }

    public static <T> List<T> queryList(
            Connection connection, String sql, SqlBinder binder, RowMapper<T> mapper) throws SQLException {
        List<T> cacPhanTu = new ArrayList<>();
        try (PreparedStatement lenhTruyVan = connection.prepareStatement(sql)) {
            if (binder != null) binder.bind(lenhTruyVan);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    cacPhanTu.add(mapper.map(ketQuaTruyVan));
                }
            }
        }
        return cacPhanTu;
    }

    public static <T> Optional<T> queryOne(
            JdbcConnectionProvider connections, String sql, SqlBinder binder,
            RowMapper<T> mapper, String errorMessage) {
        return withConnection(connections, conn -> queryOne(conn, sql, binder, mapper), errorMessage);
    }

    public static <T> Optional<T> queryOne(
            Connection connection, String sql, SqlBinder binder, RowMapper<T> mapper) throws SQLException {
        try (PreparedStatement lenhTruyVan = connection.prepareStatement(sql)) {
            if (binder != null) binder.bind(lenhTruyVan);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                return ketQuaTruyVan.next() ? Optional.ofNullable(mapper.map(ketQuaTruyVan)) : Optional.empty();
            }
        }
    }

    public static int executeUpdate(
            JdbcConnectionProvider connections, String sql, SqlBinder binder, String errorMessage) {
        return withConnection(connections, conn -> executeUpdate(conn, sql, binder), errorMessage);
    }

    public static int executeUpdate(
            Connection connection, String sql, SqlBinder binder) throws SQLException {
        try (PreparedStatement lenhTruyVan = connection.prepareStatement(sql)) {
            if (binder != null) binder.bind(lenhTruyVan);
            return lenhTruyVan.executeUpdate();
        }
    }

    public static void requireActiveTransaction(JdbcConnectionProvider connections, String operation) {
        if (!connections.isTransactionActive()) {
            throw new IllegalStateException(operation + " phải chạy trong một giao dịch đang hoạt động.");
        }
    }
}

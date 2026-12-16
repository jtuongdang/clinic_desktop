package vn.clinicmanagement.infrastructure.persistence;

import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Supplier;

/** Ranh giới giao dịch JDBC dùng chung cho các lệnh gọi repository trên luồng hiện tại. */
public final class JdbcGiaoDichQuanLy implements TransactionBoundary {
    private final ConnectionSupplier connectionSupplier;
    private final ThreadLocal<Connection> currentConnection = new ThreadLocal<>();
    private final ThreadLocal<Boolean> rollbackOnly = ThreadLocal.withInitial(() -> false);

    public JdbcGiaoDichQuanLy() {
        this(SqlConnection::getConnection);
    }

    JdbcGiaoDichQuanLy(ConnectionSupplier connectionSupplier) {
        this.connectionSupplier = connectionSupplier;
    }

    @Override
    public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
        if (currentConnection.get() != null) {
            try {
                KetQua<T> nested = operation.get();
                if (nested == null || nested.isFailure()) rollbackOnly.set(true);
                return nested;
            } catch (RuntimeException ex) {
                rollbackOnly.set(true);
                return KetQua.failure("TRANSACTION_FAILED", "Giao dịch nghiệp vụ không thành công.");
            }
        }

        try (Connection connection = connectionSupplier.get()) {
            connection.setAutoCommit(false);
            currentConnection.set(connection);
            rollbackOnly.set(false);
            KetQua<T> result;
            try {
                result = operation.get();
            } catch (RuntimeException ex) {
                rollbackOnly.set(true);
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    // Giữ thông báo lỗi thao tác ở dạng chung kể cả khi rollback cũng thất bại.
                }
                return KetQua.failure("TRANSACTION_FAILED", "Không thể hoàn tất giao dịch cơ sở dữ liệu.");
            }
            if (result == null || result.isFailure() || rollbackOnly.get()) {
                connection.rollback();
                if (result == null) return KetQua.failure("TRANSACTION_FAILED", "Giao dịch không trả về kết quả.");
                if (rollbackOnly.get() && result.isSuccess()) {
                    return KetQua.failure("TRANSACTION_ROLLBACK_ONLY", "Giao dịch đã bị đánh dấu rollback.");
                }
                return result;
            }
            connection.commit();
            return result;
        } catch (SQLException | RuntimeException ex) {
            return KetQua.failure("TRANSACTION_FAILED", "Không thể hoàn tất giao dịch cơ sở dữ liệu.");
        } finally {
            currentConnection.remove();
            rollbackOnly.remove();
        }
    }

    Connection currentConnection() { return currentConnection.get(); }

    @FunctionalInterface
    interface ConnectionSupplier {
        Connection get() throws SQLException;
    }
}

package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Supplier;

/** Ranh giới giao dịch JDBC dùng chung cho các lệnh gọi repository trên luồng hiện tại. */
public final class JdbcGiaoDichQuanLy implements ITransactionBoundary {
    private final ConnectionSupplier ketNoiNhaCungCapThanhVien;
    private final ThreadLocal<Connection> hienTaiKetNoi = new ThreadLocal<>();
    private final ThreadLocal<Boolean> hoanTacDuyNhat = ThreadLocal.withInitial(() -> false);

    public JdbcGiaoDichQuanLy() {
        this(SqlConnection::getConnection);
    }

    JdbcGiaoDichQuanLy(ConnectionSupplier connectionSupplier) {
        this.ketNoiNhaCungCapThanhVien = connectionSupplier;
    }

    @Override
    public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
        if (hienTaiKetNoi.get() != null) {
            try {
                KetQua<T> nested = operation.get();
                if (nested == null || nested.isFailure()) hoanTacDuyNhat.set(true);
                return nested;
            } catch (RuntimeException ex) {
                logFailure(ex);
                hoanTacDuyNhat.set(true);
                return KetQua.failure("TRANSACTION_FAILED", "Giao dịch nghiệp vụ không thành công.");
            }
        }

        try (Connection ketNoi = ketNoiNhaCungCapThanhVien.get()) {
            ketNoi.setAutoCommit(false);
            hienTaiKetNoi.set(ketNoi);
            hoanTacDuyNhat.set(false);
            KetQua<T> ketQua;
            try {
                ketQua = operation.get();
            } catch (RuntimeException ex) {
                logFailure(ex);
                hoanTacDuyNhat.set(true);
                try {
                    ketNoi.rollback();
                } catch (SQLException rollbackFailure) {
                    // Giữ thông báo lỗi thao tác ở dạng chung kể cả khi rollback cũng thất bại.
                }
                return KetQua.failure("TRANSACTION_FAILED", "Không thể hoàn tất giao dịch cơ sở dữ liệu.");
            }
            if (ketQua == null || ketQua.isFailure() || hoanTacDuyNhat.get()) {
                ketNoi.rollback();
                if (ketQua == null) return KetQua.failure("TRANSACTION_FAILED", "Giao dịch không trả về kết quả.");
                if (hoanTacDuyNhat.get() && ketQua.isSuccess()) {
                    return KetQua.failure("TRANSACTION_ROLLBACK_ONLY", "Giao dịch đã bị đánh dấu rollback.");
                }
                return ketQua;
            }
            ketNoi.commit();
            return ketQua;
        } catch (SQLException | RuntimeException ex) {
            logFailure(ex);
            return KetQua.failure("TRANSACTION_FAILED", "Không thể hoàn tất giao dịch cơ sở dữ liệu.");
        } finally {
            hienTaiKetNoi.remove();
            hoanTacDuyNhat.remove();
        }
    }

    private static void logFailure(Throwable failure) {
        UngDungThatBaiChanDoanLoi.logUnexpectedFailure("JDBC_TRANSACTION", "TRANSACTION_FAILED", null, failure);
    }

    Connection currentConnection() { return hienTaiKetNoi.get(); }

    @FunctionalInterface
    interface ConnectionSupplier {
        Connection get() throws SQLException;
    }
}

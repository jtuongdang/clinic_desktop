package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import java.sql.Connection;
import java.sql.SQLException;

/** Cho repository mượn connection của transaction hiện tại hoặc một connection độc lập. */
public final class JdbcConnectionProvider {
    private final JdbcGiaoDichQuanLy quanLyGiaoDichThanhVien;

    public JdbcConnectionProvider(JdbcGiaoDichQuanLy transactions) {
        this.quanLyGiaoDichThanhVien = transactions;
    }

    public Lease acquire() throws SQLException {
        Connection giaoDichKetNoi = quanLyGiaoDichThanhVien.currentConnection();
        if (giaoDichKetNoi != null) return new Lease(giaoDichKetNoi, false);
        return new Lease(SqlConnection.getConnection(), true);
    }

    public boolean isTransactionActive() { return quanLyGiaoDichThanhVien.currentConnection() != null; }

    public static final class Lease implements AutoCloseable {
        private final Connection ketNoiThanhVien;
        private final boolean thuocSoHuu;

        private Lease(Connection connection, boolean owned) {
            this.ketNoiThanhVien = connection;
            this.thuocSoHuu = owned;
        }

        public Connection connection() { return ketNoiThanhVien; }

        @Override
        public void close() throws SQLException {
            if (thuocSoHuu) ketNoiThanhVien.close();
        }
    }
}

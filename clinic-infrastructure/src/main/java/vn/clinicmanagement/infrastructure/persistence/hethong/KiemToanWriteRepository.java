package vn.clinicmanagement.infrastructure.persistence.hethong;

import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.PreparedStatementParameters;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

public final class KiemToanWriteRepository implements IKiemToanWriteRepository {
    private static final String CHEN_HE_THONG_SU_KIEN = "INSERT INTO NhatKyHeThong "
            + "(maNhanVien, hanhDong, chiTiet, ipAddress, version, createdBy, updatedAt, updatedBy, "
            + "isDeleted, deletedAt, deletedBy, maVaiTro, maVaiTroCode, maCoSo, maKhoa, loaiDoiTuong, "
            + "maDoiTuong, ketQua, maLyDo, workstationId, correlationId, occurredAtUtc) "
            + "VALUES (?, ?, NULL, NULL, 0, NULL, NULL, NULL, 0, NULL, NULL, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String CHEN_BENH_AN_BAN_GHI_SU_KIEN = "INSERT INTO NhatKyHoSoBenhAn "
            + "(maLuotKham, maNhanVien, hanhDong, lyDo, version, createdBy, updatedAt, updatedBy, "
            + "isDeleted, deletedAt, deletedBy, maVaiTro, maVaiTroCode, maCoSo, maKhoa, loaiDoiTuong, "
            + "maDoiTuong, ketQua, maLyDo, workstationId, correlationId, occurredAtUtc) "
            + "VALUES (?, ?, ?, NULL, 0, NULL, NULL, NULL, 0, NULL, NULL, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final IndependentConnectionSupplier docLapNguonKetNoi;

    public KiemToanWriteRepository(
            JdbcConnectionProvider connections,
            IndependentConnectionSupplier independentConnections) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections, "connections");
        this.docLapNguonKetNoi = Objects.requireNonNull(independentConnections, "independentConnections");
    }

    @Override
    public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {
        Objects.requireNonNull(entry, "entry");
        requireActiveTransaction();
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            addSuKienHeThong(phienMuonKetNoi.connection(), entry);
        } catch (SQLException exception) {
            throw persistenceFailure(exception);
        }
    }

    @Override
    public void recordDocLap(HeThongKiemToanNhapLieu entry) {
        Objects.requireNonNull(entry, "entry");
        recordKiemToanBangKetNoiRieng(connection -> addSuKienHeThong(connection, entry));
    }

    @Override
    public void recordNhieuDocLap(java.util.List<HeThongKiemToanNhapLieu> entries) {
        var cacBanGhi = java.util.List.copyOf(entries);
        if (cacBanGhi.isEmpty()) return;
        recordKiemToanBangKetNoiRieng(connection -> {
            for (var entry : cacBanGhi) addSuKienHeThong(connection, entry);
        });
    }

    @Override
    public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {
        Objects.requireNonNull(entry, "entry");
        requireActiveTransaction();
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            addSuKienBenhAn(phienMuonKetNoi.connection(), entry);
        } catch (SQLException exception) {
            throw persistenceFailure(exception);
        }
    }

    @Override
    public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {
        Objects.requireNonNull(entry, "entry");
        recordKiemToanBangKetNoiRieng(connection -> addSuKienBenhAn(connection, entry));
    }

    // Ghi nhat ky he thong hoac benh an trong giao dich doc lap
    private void recordKiemToanBangKetNoiRieng(SqlInsert insert) {
        try (Connection ketNoi = docLapNguonKetNoi.get()) {
            if (ketNoi == null) {
                throw new IllegalStateException("Independent audit connection supplier returned no connection.");
            }
            requireIndependentConnection(ketNoi);
            ketNoi.setAutoCommit(false);
            try {
                insert.execute(ketNoi);
                ketNoi.commit();
            } catch (SQLException | RuntimeException failure) {
                rollback(ketNoi, failure);
                throw failure;
            }
        } catch (SQLException exception) {
            throw persistenceFailure(exception);
        }
    }

    private void requireActiveTransaction() {
        if (!nguonKetNoiThanhVien.isTransactionActive()) {
            throw new IllegalStateException("An active transaction is required for this audit append.");
        }
    }

    private void requireIndependentConnection(Connection independentConnection) throws SQLException {
        if (!nguonKetNoiThanhVien.isTransactionActive()) return;
        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            if (independentConnection == phienMuonKetNoi.connection()) {
                throw new IllegalStateException(
                        "Independent audit append cannot reuse the active transaction connection.");
            }
        }
    }

    /** Dùng kết nối hiện tại cho thao tác JDBC sở hữu transaction, không mở thêm connection. */
    public static void recordTrongKetNoi(Connection connection, HeThongKiemToanNhapLieu entry) throws SQLException {
        if (connection.getAutoCommit()) throw new IllegalStateException("Ghi kiểm toán phải nằm trong giao dịch.");
        addSuKienHeThong(connection, Objects.requireNonNull(entry));
    }

    private static void addSuKienHeThong(Connection connection, HeThongKiemToanNhapLieu entry) throws SQLException {
        try (PreparedStatement cauLenh = connection.prepareStatement(CHEN_HE_THONG_SU_KIEN)) {
            setNullableInteger(cauLenh, 1, entry.idNhanVienTacDong());
            cauLenh.setString(2, entry.maHanhDong().name());
            bindSharedMetadata(cauLenh, 3, entry.idVaiTro(), entry.maVaiTro(), entry.idCoSo(),
                    entry.idKhoa(), entry.loaiTaiNguyen() == null ? null : entry.loaiTaiNguyen().name(),
                    entry.idTaiNguyen(), entry.ketQua().name(), entry.maLyDo() == null ? null
                            : entry.maLyDo().name(), entry.idMayTram(), entry.maTuongQuan().toString(),
                    entry.thoiDiemPhatSinhUTC());
            requireSingleInsert(cauLenh.executeUpdate());
        }
    }

    private static void addSuKienBenhAn(
            Connection connection, YTeRecordKiemToanNhapLieu entry) throws SQLException {
        try (PreparedStatement cauLenh = connection.prepareStatement(CHEN_BENH_AN_BAN_GHI_SU_KIEN)) {
            cauLenh.setInt(1, entry.idLuotKham());
            cauLenh.setInt(2, entry.idNhanVienTacDong());
            cauLenh.setString(3, entry.maHanhDong().name());
            bindSharedMetadata(cauLenh, 4, entry.idVaiTro(), entry.maVaiTro(), entry.idCoSo(),
                    entry.idKhoa(), entry.resourceType().name(), entry.resourceId(),
                    entry.ketQua().name(), entry.maLyDo() == null ? null : entry.maLyDo().name(),
                    entry.idMayTram(), entry.maTuongQuan().toString(), entry.thoiDiemPhatSinhUTC());
            requireSingleInsert(cauLenh.executeUpdate());
        }
    }

    private static void bindSharedMetadata(
            PreparedStatement statement,
            int firstIndex,
            Integer roleId,
            String roleCode,
            Integer facilityId,
            Integer departmentId,
            String resourceType,
            Integer resourceId,
            String outcome,
            String reasonCode,
            String workstationId,
            String correlationId,
            java.time.Instant occurredAtUtc) throws SQLException {
        setNullableInteger(statement, firstIndex, roleId);
        setNullableString(statement, firstIndex + 1, roleCode);
        setNullableInteger(statement, firstIndex + 2, facilityId);
        setNullableInteger(statement, firstIndex + 3, departmentId);
        setNullableString(statement, firstIndex + 4, resourceType);
        setNullableString(statement, firstIndex + 5, resourceId == null ? null : resourceId.toString());
        statement.setString(firstIndex + 6, outcome);
        setNullableString(statement, firstIndex + 7, reasonCode);
        setNullableString(statement, firstIndex + 8, workstationId);
        statement.setString(firstIndex + 9, correlationId);
        statement.setObject(firstIndex + 10, LocalDateTime.ofInstant(occurredAtUtc, ZoneOffset.UTC));
    }

    private static void setNullableInteger(PreparedStatement statement, int index, Integer value)
            throws SQLException {
        PreparedStatementParameters.setNullableInt(statement, index, value);
    }

    private static void setNullableString(PreparedStatement statement, int index, String value)
            throws SQLException {
        if (value == null) statement.setNull(index, Types.VARCHAR);
        else statement.setString(index, value);
    }

    private static void requireSingleInsert(int affectedRows) throws SQLException {
        if (affectedRows != 1) throw new SQLException("Audit insert did not affect exactly one row.");
    }

    private static void rollback(Connection connection, Throwable failure) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }
    }

    private static IllegalStateException persistenceFailure(SQLException exception) {
        return new IllegalStateException("Audit persistence failed.", exception);
    }

    @FunctionalInterface
    public interface IndependentConnectionSupplier {
        Connection get() throws SQLException;
    }

    @FunctionalInterface
    private interface SqlInsert {
        void execute(Connection connection) throws SQLException;
    }
}

package vn.clinicmanagement.infrastructure.persistence.patient;

import vn.clinicmanagement.domain.repositories.IBenhNhanCoSoRepository;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Lưu liên kết bệnh nhân-cơ sở đang hoạt động trên SQL Server. */
public final class BenhNhanCoSoRepository implements IBenhNhanCoSoRepository {
    private static final String SQL_HOAT_DONG_LIEN_KET = "SELECT id FROM BenhNhanCoSo "
            + "WITH (UPDLOCK, HOLDLOCK, INDEX(UX_BenhNhanCoSo_Active_Patient_Facility)) "
            + "WHERE maBenhNhan=? AND maCoSo=? AND isDeleted=0";
    private static final String SQL_CHEN_LIEN_KET = "INSERT INTO BenhNhanCoSo (maBenhNhan, maCoSo, createdBy) "
            + "VALUES (?, ?, ?)";

    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    public BenhNhanCoSoRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = connections;
    }

    @Override
    public boolean ensureActiveLink(int patientId, int facilityId, int createdBy) {
        if (!nguonKetNoiThanhVien.isTransactionActive()) {
            throw new IllegalStateException("Patient-facility links must be ensured in the registration transaction.");
        }
        if (patientId <= 0 || facilityId <= 0 || createdBy <= 0) {
            throw new IllegalArgumentException("Patient, facility, and actor identifiers must be positive.");
        }

        try (JdbcConnectionProvider.Lease phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
            Connection ketNoi = phienMuonKetNoi.connection();
            if (hasActiveLink(ketNoi, patientId, facilityId)) return false;
            insertLink(ketNoi, patientId, facilityId, createdBy);
            return true;
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu liên kết người bệnh với cơ sở.", ex);
        }
    }

    private static boolean hasActiveLink(Connection connection, int patientId, int facilityId)
            throws SQLException {
        try (PreparedStatement cauLenh = connection.prepareStatement(SQL_HOAT_DONG_LIEN_KET)) {
            cauLenh.setInt(1, patientId);
            cauLenh.setInt(2, facilityId);
            try (ResultSet ketQua = cauLenh.executeQuery()) {
                return ketQua.next();
            }
        }
    }

    private static void insertLink(Connection connection, int patientId, int facilityId, int createdBy)
            throws SQLException {
        try (PreparedStatement cauLenh = connection.prepareStatement(SQL_CHEN_LIEN_KET)) {
            cauLenh.setInt(1, patientId);
            cauLenh.setInt(2, facilityId);
            cauLenh.setInt(3, createdBy);
            if (cauLenh.executeUpdate() != 1) {
                throw new SQLException("Patient-facility link insert affected an unexpected number of rows.");
            }
        }
    }
}

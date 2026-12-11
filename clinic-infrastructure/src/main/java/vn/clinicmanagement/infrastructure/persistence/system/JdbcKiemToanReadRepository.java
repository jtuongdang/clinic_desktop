package vn.clinicmanagement.infrastructure.persistence.system;

import vn.clinicmanagement.application.audit.KiemToanNhatKyDuLieu;
import vn.clinicmanagement.application.audit.KiemToanReadCongKetNoi;
import vn.clinicmanagement.infrastructure.persistence.CoSoDuLieuKetNoi;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC implementation of {@link KiemToanReadCongKetNoi} querying {@code dbo.NhatKyHeThong}.
 */
public final class JdbcKiemToanReadRepository implements KiemToanReadCongKetNoi {

    @FunctionalInterface
    public interface ConnectionSupplier {
        Connection get() throws SQLException;
    }

    private final ConnectionSupplier connectionSupplier;

    public JdbcKiemToanReadRepository() {
        this(CoSoDuLieuKetNoi::getConnection);
    }

    public JdbcKiemToanReadRepository(ConnectionSupplier connectionSupplier) {
        this.connectionSupplier = connectionSupplier != null ? connectionSupplier : CoSoDuLieuKetNoi::getConnection;
    }

    @Override
    public List<KiemToanNhatKyDuLieu> findAuditLogs(
            String actor,
            String resourceType,
            String actionCode,
            LocalDateTime fromTime,
            LocalDateTime toTime,
            int page,
            int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(500, size));

        StringBuilder sql = new StringBuilder(
                "SELECT nk.id, "
                + "COALESCE(NULLIF(LTRIM(RTRIM(CONCAT(nv.ho, ' ', nv.ten))), ''), nv.username, CAST(nk.maNhanVien AS VARCHAR(20)), 'SYSTEM') AS actorName, "
                + "nk.maVaiTroCode, nk.loaiDoiTuong, nk.hanhDong, nk.maDoiTuong, "
                + "COALESCE(nk.chiTiet, nk.ketQua, '') AS detailsText, "
                + "COALESCE(nk.ipAddress, nk.workstationId, '') AS ipOrWorkstation, "
                + "nk.thoiGian, nk.correlationId "
                + "FROM dbo.NhatKyHeThong nk "
                + "LEFT JOIN dbo.NhanVien nv ON nv.id = nk.maNhanVien "
                + "WHERE nk.isDeleted = 0 ");

        List<Object> params = new ArrayList<>();
        if (actor != null && !actor.isBlank()) {
            String like = "%" + actor.trim() + "%";
            sql.append("AND (nv.username LIKE ? OR nv.maNhanVien LIKE ? OR CONCAT(nv.ho, ' ', nv.ten) LIKE ? OR CAST(nk.maNhanVien AS VARCHAR(20)) = ?) ");
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(actor.trim());
        }
        if (resourceType != null && !resourceType.isBlank()) {
            sql.append("AND nk.loaiDoiTuong = ? ");
            params.add(resourceType.trim());
        }
        if (actionCode != null && !actionCode.isBlank()) {
            String code = actionCode.trim();
            if (code.contains("%")) {
                sql.append("AND nk.hanhDong LIKE ? ");
            } else {
                sql.append("AND nk.hanhDong = ? ");
            }
            params.add(code);
        }
        if (fromTime != null) {
            sql.append("AND nk.thoiGian >= ? ");
            params.add(Timestamp.valueOf(fromTime));
        }
        if (toTime != null) {
            sql.append("AND nk.thoiGian <= ? ");
            params.add(Timestamp.valueOf(toTime));
        }
        sql.append("ORDER BY nk.id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY");
        params.add(safePage * safeSize);
        params.add(safeSize);

        List<KiemToanNhatKyDuLieu> results = new ArrayList<>();
        try (Connection conn = connectionSupplier.get();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("thoiGian");
                    results.add(new KiemToanNhatKyDuLieu(
                            rs.getLong("id"),
                            rs.getString("actorName"),
                            rs.getString("maVaiTroCode"),
                            rs.getString("loaiDoiTuong"),
                            rs.getString("hanhDong"),
                            rs.getString("maDoiTuong"),
                            rs.getString("detailsText"),
                            rs.getString("ipOrWorkstation"),
                            ts != null ? ts.toLocalDateTime() : LocalDateTime.now(),
                            rs.getString("correlationId")
                    ).withMaskedSecrets());
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đọc nhật ký giám sát hệ thống.", ex);
        }
        return results;
    }
}

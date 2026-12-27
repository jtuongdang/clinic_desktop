package vn.clinicmanagement.infrastructure.persistence.hethong;

import vn.clinicmanagement.application.audit.get.KiemToanNhatKyDTO;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanReadRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC implementation of {@link IKiemToanReadRepository} querying {@code dbo.NhatKyHeThong}.
 */
public final class KiemToanReadRepository implements IKiemToanReadRepository {

    @FunctionalInterface
    public interface ConnectionSupplier {
        Connection get() throws SQLException;
    }

    private final ConnectionSupplier ketNoiNhaCungCapThanhVien;

    public KiemToanReadRepository() {
        this(SqlConnection::getConnection);
    }

    public KiemToanReadRepository(ConnectionSupplier connectionSupplier) {
        this.ketNoiNhaCungCapThanhVien = connectionSupplier != null ? connectionSupplier : SqlConnection::getConnection;
    }

    @Override
    public List<KiemToanNhatKyDTO> findNhatKyKiemToan(String actor, String resourceType,
            String actionCode, LocalDateTime fromTime, LocalDateTime toTime, int page, int size) {
        throw new SecurityException("Cần phạm vi phiên để đọc kiểm toán.");
    }

    @Override
    public List<KiemToanNhatKyDTO> findTrongPhamVi(PhanQuyenNguCanh context, String actor,
            String resourceType, String actionCode, LocalDateTime fromTime, LocalDateTime toTime, int page, int size) {
        return find(context, actor, resourceType, actionCode, fromTime, toTime, page, size, false);
    }

    @Override
    public List<KiemToanNhatKyDTO> findTrongCoSo(PhanQuyenNguCanh context, String actor,
            String resourceType, String actionCode, LocalDateTime fromTime, LocalDateTime toTime, int page, int size) {
        return find(context, actor, resourceType, actionCode, fromTime, toTime, page, size, true);
    }

    private List<KiemToanNhatKyDTO> find(PhanQuyenNguCanh context, String actor, String resourceType,
            String actionCode, LocalDateTime fromTime, LocalDateTime toTime, int page, int size, boolean toanCoSo) {
        if (context == null || !context.isValid()) throw new SecurityException("Phạm vi kiểm toán không hợp lệ.");
        int hopLeTuoiBenhNhan = Math.max(0, page);
        int kichThuocHopLe = Math.max(1, Math.min(500, size));

        StringBuilder sql = new StringBuilder(
                "SELECT nk.id, "
                + "COALESCE(NULLIF(LTRIM(RTRIM(CONCAT(nv.ho, ' ', nv.ten))), ''), nv.username, CAST(nk.maNhanVien AS VARCHAR(20)), 'SYSTEM') AS actorName, "
                + "nk.maVaiTroCode, nk.loaiDoiTuong, nk.hanhDong, nk.maDoiTuong, "
                + "COALESCE(nk.chiTiet, nk.ketQua, '') AS detailsText, "
                + "COALESCE(nk.ipAddress, nk.workstationId, '') AS ipOrWorkstation, "
                + "nk.thoiGian, nk.correlationId "
                + "FROM dbo.NhatKyHeThong nk "
                + "LEFT JOIN dbo.NhanVien nv ON nv.id = nk.maNhanVien "
                + "WHERE nk.isDeleted = 0 AND nk.maCoSo = ? "
                + (toanCoSo ? "" : "AND nk.maKhoa = ? "));

        List<Object> params = new ArrayList<>();
        params.add(context.idCoSo());
        if (!toanCoSo) params.add(context.idKhoa());
        if (actor != null && !actor.isBlank()) {
            String giong = "%" + actor.trim() + "%";
            sql.append("AND (nv.username LIKE ? OR nv.maNhanVien LIKE ? OR CONCAT(nv.ho, ' ', nv.ten) LIKE ? OR CAST(nk.maNhanVien AS VARCHAR(20)) = ?) ");
            params.add(giong);
            params.add(giong);
            params.add(giong);
            params.add(actor.trim());
        }
        if (resourceType != null && !resourceType.isBlank()) {
            sql.append("AND nk.loaiDoiTuong = ? ");
            params.add(resourceType.trim());
        }
        if (actionCode != null && !actionCode.isBlank()) {
            String ma = actionCode.trim();
            if (ma.contains("%")) {
                sql.append("AND nk.hanhDong LIKE ? ");
            } else {
                sql.append("AND nk.hanhDong = ? ");
            }
            params.add(ma);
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
        params.add(hopLeTuoiBenhNhan * kichThuocHopLe);
        params.add(kichThuocHopLe);

        List<KiemToanNhatKyDTO> cacKetQua = new ArrayList<>();
        try (Connection ketNoi = ketNoiNhaCungCapThanhVien.get();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                lenhTruyVan.setObject(i + 1, params.get(i));
            }
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    Timestamp ts = ketQuaTruyVan.getTimestamp("thoiGian");
                    cacKetQua.add(new KiemToanNhatKyDTO(
                            ketQuaTruyVan.getLong("id"),
                            ketQuaTruyVan.getString("actorName"),
                            ketQuaTruyVan.getString("maVaiTroCode"),
                            ketQuaTruyVan.getString("loaiDoiTuong"),
                            ketQuaTruyVan.getString("hanhDong"),
                            ketQuaTruyVan.getString("maDoiTuong"),
                            ketQuaTruyVan.getString("detailsText"),
                            ketQuaTruyVan.getString("ipOrWorkstation"),
                            ts != null ? ts.toLocalDateTime() : LocalDateTime.now(),
                            ketQuaTruyVan.getString("correlationId")
                    ).withMaskedSecrets());
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đọc nhật ký giám sát hệ thống.", ex);
        }
        return cacKetQua;
    }
}

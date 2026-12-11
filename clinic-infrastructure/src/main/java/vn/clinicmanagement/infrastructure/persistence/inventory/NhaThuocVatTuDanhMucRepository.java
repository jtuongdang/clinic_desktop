package vn.clinicmanagement.infrastructure.persistence.inventory;

import vn.clinicmanagement.infrastructure.persistence.JdbcKetNoiNhaCungCap;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class NhaThuocVatTuDanhMucRepository {
    private NhaThuocVatTuDanhMucRepository() {}

    public record VatTuRow(
            int id, String code, String equivalentCode, String name,
            String unit, String packing, String manufacturer, String origin,
            String group, boolean insured
    ) {}

    public static List<VatTuRow> load(JdbcKetNoiNhaCungCap connections) {
        String sql = "SELECT i.id, i.maItem, ISNULL(i.maTuongDuong, N''), i.tenItem, "
                + "ISNULL(i.donViCoBan, N''), ISNULL(i.quyCachDongGoi, N''), "
                + "ISNULL(i.hangSanXuat, N''), ISNULL(i.nuocSanXuat, N''), "
                + "COALESCE(NULLIF(i.nhomThuoc, N''), N'Vật tư y tế'), ISNULL(i.thuocBHYT, 0) "
                + "FROM dbo.Item i "
                + "WHERE i.isDeleted = 0 AND i.hoatDong = 1 AND i.loaiItem IN ('VAT_TU', 'HOA_CHAT') "
                + "ORDER BY i.tenItem, i.id";
        List<VatTuRow> rows = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql);
             var rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new VatTuRow(
                        rs.getInt(1),
                        rs.getString(2),
                        rs.getString(3),
                        rs.getString(4),
                        rs.getString(5),
                        rs.getString(6),
                        rs.getString(7),
                        rs.getString(8),
                        rs.getString(9),
                        rs.getBoolean(10)));
            }
            return List.copyOf(rows);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh mục vật tư.", ex);
        }
    }
}

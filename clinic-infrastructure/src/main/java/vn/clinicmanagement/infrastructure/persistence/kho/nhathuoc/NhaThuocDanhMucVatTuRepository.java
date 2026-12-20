package vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class NhaThuocDanhMucVatTuRepository {
    private NhaThuocDanhMucVatTuRepository() {}

    public record VatTuRow(
            int id, String code, String equivalentCode, String name,
            String unit, String packing, String manufacturer, String origin,
            String group, Boolean insured, String itemType
    ) {}

    public static List<VatTuRow> getDanhMucVatTuNhaThuoc(JdbcConnectionProvider connections) {
        String sql = "SELECT i.id, i.maItem, ISNULL(i.maTuongDuong, N''), i.tenItem, "
                + "ISNULL(i.donViCoBan, N''), ISNULL(i.quyCachDongGoi, N''), "
                + "ISNULL(i.hangSanXuat, N''), ISNULL(i.nuocSanXuat, N''), "
                + "COALESCE(NULLIF(i.nhomThuoc, N''), CASE WHEN i.loaiItem='HOA_CHAT' OR i.maItem LIKE 'HC%' THEN N'Hóa chất' ELSE N'Vật tư y tế' END), i.thuocBHYT, i.loaiItem "
                + "FROM dbo.Item i "
                + "WHERE i.isDeleted = 0 AND i.loaiItem IN ('VAT_TU', 'HOA_CHAT') "
                + "ORDER BY i.tenItem, i.id";
        List<VatTuRow> cacDong = new ArrayList<>();
        try (var phienMuonKetNoi = connections.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql);
             var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            while (ketQuaTruyVan.next()) {
                cacDong.add(new VatTuRow(
                        ketQuaTruyVan.getInt(1),
                        ketQuaTruyVan.getString(2),
                        ketQuaTruyVan.getString(3),
                        ketQuaTruyVan.getString(4),
                        ketQuaTruyVan.getString(5),
                        ketQuaTruyVan.getString(6),
                        ketQuaTruyVan.getString(7),
                        ketQuaTruyVan.getString(8),
                        ketQuaTruyVan.getString(9),
                        (Boolean)ketQuaTruyVan.getObject(10),vn.clinicmanagement.application.catalog.dto.VatTuHaoPhi.inferItemType(ketQuaTruyVan.getString(11),ketQuaTruyVan.getString(2),ketQuaTruyVan.getString(9),"")));
            }
            return List.copyOf(cacDong);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh mục vật tư.", ex);
        }
    }
}

package vn.clinicmanagement.infrastructure.persistence.inventory;

import vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.XuatNhapTonOptions;
import vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.XuatNhapTonPrintRow;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Dùng cùng khóa kho và lô cho nhập, xuất và tồn tại biên kỳ. */
final class XuatNhapTonBaoCaoJdbc {
    private static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    XuatNhapTonBaoCaoJdbc(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = connections;
    }

    record Line(String batch, XuatNhapTonPrintRow data) {}

    static List<Integer> warehouses(Integer warehouseId, XuatNhapTonOptions options) {
        return !options.dsIdKho().isEmpty() ? options.dsIdKho()
                : warehouseId == null ? List.of() : List.of(warehouseId);
    }

    static boolean byBatch(XuatNhapTonOptions options) {
        return options.gopCungLoGiaHan() || !options.gopCungMa();
    }

    List<Line> load(int facility, List<Integer> warehouseIds, LocalDateTime start, LocalDateTime end,
                    XuatNhapTonOptions options, boolean drugsOnly) {
        String khoBoLoc = warehouseIds.isEmpty() ? ""
                : " AND id IN (" + String.join(",", Collections.nCopies(warehouseIds.size(), "?")) + ")";
        String sql = """
                DECLARE @facility INT=?, @from DATETIME2=?, @to DATETIME2=?, @byWarehouse BIT=?, @byBatch BIT=?,
                        @actor INT=?, @actorName NVARCHAR(255)=?, @supplier NVARCHAR(255)=?, @source NVARCHAR(255)=?;
                WITH Warehouses AS (
                    SELECT id, tenKho FROM dbo.Kho WHERE maCoSo=@facility AND isDeleted=0 %s
                ), Lots AS (
                    SELECT t.*, w.tenKho FROM dbo.TonKho t JOIN Warehouses w ON w.id=t.maKho
                    WHERE t.isDeleted=0
                ), Lines AS (
                    SELECT c.maItem, w.id warehouse, w.tenKho, c.soLo, c.hanSuDung, c.giaNhap,
                           c.soLuong imports, c.soLuong*c.giaNhap importValue,
                           0 exports, 0 exportValue, 0 opening, 0 openingValue, 0 closing, 0 closingValue,
                           COALESCE(s.tenNhaCungCap,N'') supplier, COALESCE(n.ho+N' '+n.ten,N'') importer, N'' exporter
                    FROM dbo.PhieuNhapKho p JOIN Warehouses w ON w.id=p.maKho
                    JOIN dbo.ChiTietNhapKho c ON c.maPhieuNhap=p.id AND c.isDeleted=0
                    LEFT JOIN dbo.NhaCungCap s ON s.id=p.maNhaCungCap
                    LEFT JOIN dbo.NhanVien n ON n.id=p.createdBy
                    WHERE p.isDeleted=0 AND p.trangThai IN ('DA_NHAP','HOAN_THANH')
                      AND p.ngayNhap>=@from AND p.ngayNhap<@to
                      AND (@actor IS NULL OR p.createdBy=@actor)
                      AND (@actorName=N'' OR CONCAT(n.ho,N' ',n.ten) LIKE N'%%'+@actorName+N'%%')
                      AND (@supplier=N'' OR s.tenNhaCungCap LIKE N'%%'+@supplier+N'%%')
                      AND (@source=N'' OR p.trangThai LIKE N'%%'+@source+N'%%')
                    UNION ALL
                    SELECT x.maItem, t.maKho, t.tenKho, t.soLo, t.hanSuDung, t.giaNhap,
                           x.soLuongThayDoi, x.soLuongThayDoi*t.giaNhap,
                           0, 0, 0, 0, 0, 0,
                           N'', COALESCE(n.ho+N' '+n.ten,N''), N''
                    FROM dbo.InventoryTransaction x
                    JOIN Lots t ON t.id=x.maTonKho AND t.maKho=x.maKho AND t.maItem=x.maItem
                    JOIN dbo.PhieuXuatKho p ON p.soPhieuXuat=x.maChungTu AND p.maKhoNhan=x.maKho
                    LEFT JOIN dbo.NhanVien n ON n.id=x.createdBy
                    WHERE x.isDeleted=0 AND x.loaiGiaoDich='NHAP_CHUYEN_KHO' AND x.soLuongThayDoi>0
                      AND p.isDeleted=0 AND p.loaiXuat='CHUYEN_KHO' AND p.trangThaiNoiBo='DA_NHAN'
                      AND x.thoiGian>=@from AND x.thoiGian<@to AND @supplier=N''
                      AND (@actor IS NULL OR x.createdBy=@actor)
                      AND (@actorName=N'' OR CONCAT(n.ho,N' ',n.ten) LIKE N'%%'+@actorName+N'%%')
                      AND (@source=N'' OR p.trangThaiNoiBo LIKE N'%%'+@source+N'%%')
                    UNION ALL
                    SELECT c.maItem, t.maKho, t.tenKho, t.soLo, t.hanSuDung, t.giaNhap, 0, 0,
                           c.soLuong, ISNULL(c.thanhTienBanLe,c.soLuong*c.donGia), 0, 0, 0, 0,
                           N'', N'', COALESCE(n.ho+N' '+n.ten,N'')
                    FROM dbo.PhieuXuatKho p
                    JOIN dbo.ChiTietXuatKho c ON c.maPhieuXuat=p.id AND c.isDeleted=0
                    JOIN Lots t ON t.id=c.maTonKho AND t.maKho=p.maKhoXuat AND t.maItem=c.maItem
                    LEFT JOIN dbo.NhanVien n ON n.id=p.createdBy
                    WHERE p.isDeleted=0 AND p.trangThaiNoiBo IN ('DA_XUAT','DA_NHAN')
                      AND p.ngayXuat>=@from AND p.ngayXuat<@to
                      AND (@actor IS NULL OR p.createdBy=@actor)
                      AND (@actorName=N'' OR CONCAT(n.ho,N' ',n.ten) LIKE N'%%'+@actorName+N'%%')
                    UNION ALL
                    SELECT t.maItem, t.maKho, t.tenKho, t.soLo, t.hanSuDung, t.giaNhap,
                           0, 0, 0, 0, balances.opening, balances.opening*t.giaNhap,
                           balances.closing, balances.closing*t.giaNhap, N'', N'', N''
                    FROM Lots t
                    OUTER APPLY (
                        SELECT TOP(1) x.tonTruocKhiThayDoi AS qty FROM dbo.InventoryTransaction x
                        WHERE x.maTonKho=t.id AND x.maKho=t.maKho AND x.maItem=t.maItem
                          AND x.isDeleted=0 AND x.thoiGian>=@from ORDER BY x.thoiGian,x.id
                    ) futureOpening
                    OUTER APPLY (
                        SELECT TOP(1) x.tonTruocKhiThayDoi AS qty FROM dbo.InventoryTransaction x
                        WHERE x.maTonKho=t.id AND x.maKho=t.maKho AND x.maItem=t.maItem
                          AND x.isDeleted=0 AND x.thoiGian>=@to ORDER BY x.thoiGian,x.id
                    ) futureClosing
                    CROSS APPLY (VALUES (
                        COALESCE(futureOpening.qty, CASE WHEN t.createdAt<@from THEN t.soLuongTon ELSE 0 END),
                        COALESCE(futureClosing.qty, CASE WHEN t.createdAt<@to THEN t.soLuongTon ELSE 0 END)
                    )) balances(opening,closing)
                ), Totals AS (
                    SELECT l.maItem, CASE WHEN @byWarehouse=1 THEN l.warehouse ELSE 0 END warehouse,
                           MAX(l.tenKho) warehouseName,
                           CASE WHEN @byBatch=1 THEN l.soLo ELSE N'' END batch,
                           CASE WHEN @byBatch=1 THEN l.hanSuDung END expiry,
                           CASE WHEN @byBatch=1 THEN l.giaNhap ELSE 0 END batchPrice,
                           MAX(l.supplier) supplier, MAX(l.importer) importer, MAX(l.exporter) exporter,
                           SUM(l.imports) imports, SUM(l.importValue) importValue,
                           SUM(l.exports) exports, SUM(l.exportValue) exportValue,
                           SUM(l.opening) opening, SUM(l.openingValue) openingValue,
                           SUM(l.closing) closing, SUM(l.closingValue) closingValue
                    FROM Lines l
                    GROUP BY l.maItem, CASE WHEN @byWarehouse=1 THEN l.warehouse ELSE 0 END,
                             CASE WHEN @byBatch=1 THEN l.soLo ELSE N'' END,
                             CASE WHEN @byBatch=1 THEN l.hanSuDung END,
                             CASE WHEN @byBatch=1 THEN l.giaNhap ELSE 0 END
                )
                SELECT t.*, i.maItem itemCode, i.tenItem, i.loaiItem, i.nhomThuoc, i.hamLuong, i.hoatChat, i.donViCoBan
                FROM Totals t JOIN dbo.Item i ON i.id=t.maItem
                WHERE i.isDeleted=0 AND i.loaiItem IN ('THUOC','VAT_TU','HOA_CHAT') %s %s
                ORDER BY i.maItem,t.warehouse,t.batch,t.expiry,t.batchPrice
                """.formatted(khoBoLoc, drugsOnly ? " AND i.loaiItem='THUOC'" : "",
                options.baoGomMatHangDaKhoa() ? "" : " AND i.hoatDong=1");
        List<Line> cacDongChiTiet = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facility);
            lenhTruyVan.setTimestamp(2, Timestamp.valueOf(start));
            lenhTruyVan.setTimestamp(3, Timestamp.valueOf(end));
            lenhTruyVan.setBoolean(4, "WAREHOUSE".equals(options.nhomTheo()));
            lenhTruyVan.setBoolean(5, byBatch(options));
            lenhTruyVan.setObject(6, options.chiNguoiDungHienTai() ? options.idNguoiDungHienTai() : null, java.sql.Types.INTEGER);
            lenhTruyVan.setString(7, options.chiNguoiDungHienTai() ? "" : options.boLocTacNhan());
            lenhTruyVan.setString(8, options.boLocNhaCungCap());
            lenhTruyVan.setString(9, options.boLocNguon());
            int thamSo = 10;
            for (int kho2 : warehouseIds) lenhTruyVan.setInt(thamSo++, kho2);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    var dong = map(ketQuaTruyVan, options);
                    if (visible(dong, options.boLocIn())) cacDongChiTiet.add(new Line(text(ketQuaTruyVan, "batch"), dong));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được số liệu xuất nhập tồn.", ex);
        }
        cacDongChiTiet.sort(switch (options.sapXepTheo()) {
            case "CODE" -> Comparator.comparing(line -> line.data().maMatHang());
            case "STOCK_VALUE_DESC" -> Comparator.comparing((Line line) -> line.data().giaTriTonCuoiKy()).reversed();
            case "STOCK_QTY_DESC" -> Comparator.comparing((Line line) -> line.data().soLuongTonCuoiKy()).reversed();
            default -> Comparator.comparing((Line line) -> line.data().tenNhom()).thenComparing(line -> line.data().tenMatHang());
        });
        return List.copyOf(cacDongChiTiet);
    }

    private static boolean visible(XuatNhapTonPrintRow row, String filter) {
        boolean coLuanChuyen = row.soLuongNhap().signum() != 0 || row.soLuongXuat().signum() != 0;
        return switch (filter) {
            case "WITH_MOVEMENT" -> coLuanChuyen;
            case "STOCK_GT_ZERO" -> row.soLuongTonCuoiKy().signum() > 0;
            case "STOCK_ZERO" -> row.soLuongTonCuoiKy().signum() == 0;
            default -> coLuanChuyen || row.soLuongTonDauKy().signum() != 0 || row.soLuongTonCuoiKy().signum() != 0;
        };
    }

    private static XuatNhapTonPrintRow map(ResultSet rs, XuatNhapTonOptions options) throws SQLException {
        BigDecimal imported = number(rs, "imports"), giaTriNhap = number(rs, "importValue");
        BigDecimal exported = number(rs, "exports"), giaTriXuat = number(rs, "exportValue");
        BigDecimal closing = number(rs, "closing"), giaTriChot = number(rs, "closingValue");
        var hanDung = rs.getDate("expiry");
        String nhomCot = switch (options.nhomTheo()) {
            case "ITEM_TYPE" -> "loaiItem";
            case "PHARMACY_GROUP" -> "nhomThuoc";
            case "WAREHOUSE" -> "warehouseName";
            case "SUPPLIER" -> "supplier";
            case "IMPORTER" -> "importer";
            case "EXPORTER" -> "exporter";
            default -> "";
        };
        return new XuatNhapTonPrintRow(nhomCot.isEmpty() ? "" : text(rs, nhomCot),
                text(rs, "itemCode"), text(rs, "tenItem"), text(rs, "hamLuong"), text(rs, "hoatChat"), text(rs, "donViCoBan"),
                hanDung == null ? "" : hanDung.toLocalDate().format(DINH_DANG_NGAY),
                byBatch(options) ? number(rs, "batchPrice") : unitPrice(giaTriNhap, imported),
                unitPrice(giaTriXuat, exported), number(rs, "opening"), number(rs, "openingValue"),
                imported, giaTriNhap, exported, giaTriXuat, closing, giaTriChot);
    }

    private static BigDecimal unitPrice(BigDecimal value, BigDecimal quantity) {
        return quantity.signum() == 0 ? BigDecimal.ZERO : value.divide(quantity, 2, java.math.RoundingMode.HALF_UP);
    }

    private static BigDecimal number(ResultSet row, String column) throws SQLException {
        return java.util.Objects.requireNonNullElse(row.getBigDecimal(column), BigDecimal.ZERO);
    }

    private static String text(ResultSet row, String column) throws SQLException {
        return java.util.Objects.requireNonNullElse(row.getString(column), "");
    }
}

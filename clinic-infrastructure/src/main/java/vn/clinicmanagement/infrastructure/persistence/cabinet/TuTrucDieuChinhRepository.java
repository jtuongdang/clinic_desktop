package vn.clinicmanagement.infrastructure.persistence.cabinet;

import vn.clinicmanagement.application.cabinet.TuTrucConnection.DieuChinhTon;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/** Các câu ghi phiếu điều chỉnh sử dụng cùng kết nối và giao dịch của tủ trực. */
final class TuTrucDieuChinhRepository {
    private static final DateTimeFormatter DOCUMENT_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private TuTrucDieuChinhRepository() {}

    record Posted(int id, String code) {}

    private record StockChange(int id, BigDecimal before, BigDecimal after) {}

    private record SourceLot(int itemId, String batch, Date expiry, BigDecimal price, StockChange stock) {}

    static Posted post(Connection connection, DieuChinhTon command, String reason) throws SQLException {
        int actor = command.context().employeeId();
        SourceLot source = takeStock(connection, command.cabinetId(), command.lotId(), command.quantity(), actor);
        if (source == null) return null;

        Integer destination = command.destinationWarehouseId();
        String code = (destination != null ? "TK-" : "XH-") + LocalDateTime.now().format(DOCUMENT_TIME)
                + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        int document = insertDocument(connection, command, source.price(), code, reason);
        insertDocumentLine(connection, document, source, command.quantity(), actor);
        insertStockEntry(connection, command.cabinetId(), source, source.stock(),
                destination != null ? "XUAT_CHUYEN_KHO" : "XUAT_HUY", command.quantity().negate(), code, actor);
        if (destination != null) {
            StockChange landed = addStock(connection, destination, source, command.quantity(), actor);
            insertStockEntry(connection, destination, source, landed, "NHAP_CHUYEN_KHO", command.quantity(), code, actor);
        }
        return new Posted(document, code);
    }

    private static SourceLot takeStock(Connection connection, int warehouse, int stockId,
                                       BigDecimal quantity, int actor) throws SQLException {
        String sql = """
                UPDATE dbo.TonKho
                SET soLuongTon=soLuongTon-?,version=version+1,updatedAt=SYSUTCDATETIME(),updatedBy=?
                OUTPUT inserted.maItem,inserted.soLo,inserted.hanSuDung,inserted.giaNhap,
                       deleted.soLuongTon,inserted.soLuongTon
                WHERE id=? AND maKho=? AND soLuongTon>=? AND isDeleted=0
                """;
        try (var statement = connection.prepareStatement(sql)) {
            statement.setBigDecimal(1, quantity);
            statement.setInt(2, actor);
            statement.setInt(3, stockId);
            statement.setInt(4, warehouse);
            statement.setBigDecimal(5, quantity);
            try (var row = statement.executeQuery()) {
                if (!row.next()) return null;
                return new SourceLot(row.getInt(1), row.getString(2), row.getDate(3), row.getBigDecimal(4),
                        new StockChange(stockId, row.getBigDecimal(5), row.getBigDecimal(6)));
            }
        }
    }

    private static int insertDocument(Connection connection, DieuChinhTon command,
                                      BigDecimal price, String code, String reason) throws SQLException {
        String sql = """
                INSERT dbo.PhieuXuatKho
                    (soPhieuXuat,maKhoXuat,loaiXuat,maKhoNhan,ngayXuat,tongTien,trangThaiNoiBo,ghiChu,createdBy)
                OUTPUT inserted.id
                VALUES (?,?,?,?,SYSDATETIME(),?,'DA_XUAT',?,?)
                """;
        try (var statement = connection.prepareStatement(sql)) {
            statement.setString(1, code);
            statement.setInt(2, command.cabinetId());
            Integer destination = command.destinationWarehouseId();
            statement.setString(3, destination != null ? "CHUYEN_KHO" : "XUAT_HUY");
            if (destination == null) statement.setNull(4, Types.INTEGER);
            else statement.setInt(4, destination);
            statement.setBigDecimal(5, command.quantity().multiply(price));
            statement.setString(6, reason);
            statement.setInt(7, command.context().employeeId());
            try (var row = statement.executeQuery()) {
                if (!row.next()) throw new SQLException("Không nhận được mã phiếu vừa lưu.");
                return row.getInt(1);
            }
        }
    }

    private static void insertDocumentLine(Connection connection, int document, SourceLot source,
                                           BigDecimal quantity, int actor) throws SQLException {
        String sql = """
                INSERT dbo.ChiTietXuatKho (maPhieuXuat,maItem,maTonKho,soLuong,donGia,createdBy)
                VALUES (?,?,?,?,?,?)
                """;
        try (var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, document);
            statement.setInt(2, source.itemId());
            statement.setInt(3, source.stock().id());
            statement.setBigDecimal(4, quantity);
            statement.setBigDecimal(5, source.price());
            statement.setInt(6, actor);
            statement.executeUpdate();
        }
    }

    private static StockChange addStock(Connection connection, int warehouse, SourceLot source,
                                        BigDecimal quantity, int actor) throws SQLException {
        // Giữ khóa tìm lô đến cuối giao dịch, kể cả khi kho nhận chưa có lô tương ứng.
        String lookup = """
                SELECT TOP 1 id FROM dbo.TonKho WITH (UPDLOCK,HOLDLOCK)
                WHERE maKho=? AND maItem=? AND soLo=? AND hanSuDung=? AND giaNhap=? AND isDeleted=0
                ORDER BY id
                """;
        int lotId = 0;
        try (var statement = connection.prepareStatement(lookup)) {
            bindLot(statement, warehouse, source);
            try (var row = statement.executeQuery()) {
                if (row.next()) lotId = row.getInt(1);
            }
        }
        if (lotId > 0) return increaseExistingLot(connection, lotId, quantity, actor);

        String insert = """
                INSERT dbo.TonKho (maKho,maItem,soLo,hanSuDung,giaNhap,giaBan,soLuongTon,createdBy)
                OUTPUT inserted.id,inserted.soLuongTon
                VALUES (?,?,?,?,?,?,?,?)
                """;
        try (var statement = connection.prepareStatement(insert)) {
            bindLot(statement, warehouse, source);
            statement.setBigDecimal(6, source.price());
            statement.setBigDecimal(7, quantity);
            statement.setInt(8, actor);
            try (var row = statement.executeQuery()) {
                if (!row.next()) throw new SQLException("Không nhận được mã lô kho nhận.");
                return new StockChange(row.getInt(1), BigDecimal.ZERO, row.getBigDecimal(2));
            }
        }
    }

    private static void bindLot(PreparedStatement statement, int warehouse, SourceLot source)
            throws SQLException {
        statement.setInt(1, warehouse);
        statement.setInt(2, source.itemId());
        statement.setString(3, source.batch());
        statement.setDate(4, source.expiry());
        statement.setBigDecimal(5, source.price());
    }

    private static StockChange increaseExistingLot(Connection connection, int lotId, BigDecimal quantity, int actor)
            throws SQLException {
        String update = """
                UPDATE dbo.TonKho
                SET soLuongTon=soLuongTon+?,version=version+1,updatedAt=SYSUTCDATETIME(),updatedBy=?
                OUTPUT deleted.soLuongTon,inserted.soLuongTon
                WHERE id=? AND isDeleted=0
                """;
        try (var statement = connection.prepareStatement(update)) {
            statement.setBigDecimal(1, quantity);
            statement.setInt(2, actor);
            statement.setInt(3, lotId);
            try (var row = statement.executeQuery()) {
                if (!row.next()) throw new SQLException("Lô kho nhận đã thay đổi.");
                return new StockChange(lotId, row.getBigDecimal(1), row.getBigDecimal(2));
            }
        }
    }

    private static void insertStockEntry(Connection connection, int warehouse, SourceLot source, StockChange stock,
                                         String transaction, BigDecimal delta, String document, int actor)
            throws SQLException {
        String sql = """
                INSERT dbo.InventoryTransaction
                    (maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,
                     thoiGian,maChungTu,createdBy)
                VALUES (?,?,?,?,?,?,?,SYSDATETIME(),?,?)
                """;
        try (var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, warehouse);
            statement.setInt(2, source.itemId());
            statement.setInt(3, stock.id());
            statement.setString(4, transaction);
            statement.setBigDecimal(5, delta);
            statement.setBigDecimal(6, stock.before());
            statement.setBigDecimal(7, stock.after());
            statement.setString(8, document);
            statement.setInt(9, actor);
            statement.executeUpdate();
        }
    }
}

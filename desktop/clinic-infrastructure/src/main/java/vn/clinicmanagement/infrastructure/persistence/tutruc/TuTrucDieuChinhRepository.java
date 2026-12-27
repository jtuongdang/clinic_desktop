package vn.clinicmanagement.infrastructure.persistence.tutruc;

import vn.clinicmanagement.infrastructure.persistence.tutruc.record.TuTrucDieuChinhDaGhiRecord;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.DieuChinhTon;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/** Ghi phieu dieu chinh ton kho tu truc. */
final class TuTrucDieuChinhRepository {
    private static final DateTimeFormatter THOI_GIAN_TAI_LIEU = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private TuTrucDieuChinhRepository() {}

    private record StockChange(int id, BigDecimal before, BigDecimal after) {}

    private record SourceLot(int itemId, String batch, Date expiry, BigDecimal price, StockChange stock) {}

    // Ghi phieu dieu chinh va cap nhat ton kho
    static TuTrucDieuChinhDaGhiRecord recordSo(Connection connection, DieuChinhTon command, String reason) throws SQLException {
        int nguoiThucHien = command.nguCanh().idNhanVien();
        SourceLot nguon = truTonKho(connection, command.idTuTruc(), command.idLo(), command.soLuong(), nguoiThucHien);
        if (nguon == null) return null;

        Integer dich = command.idKhoDichDen();
        String ma = (dich != null ? "TK-" : "XH-") + LocalDateTime.now().format(THOI_GIAN_TAI_LIEU)
                + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        int taiLieu = addChungTu(connection, command, nguon.price(), ma, reason);
        addDongChungTu(connection, taiLieu, nguon, command.soLuong(), nguoiThucHien);
        addButToanTonKho(connection, command.idTuTruc(), nguon, nguon.stock(),
                dich != null ? "XUAT_CHUYEN_KHO" : "XUAT_HUY", command.soLuong().negate(), ma, nguoiThucHien);
        if (dich != null) {
            StockChange daNhan = increaseTonKho(connection, dich, nguon, command.soLuong(), nguoiThucHien);
            addButToanTonKho(connection, dich, nguon, daNhan, "NHAP_CHUYEN_KHO", command.soLuong(), ma, nguoiThucHien);
        }
        return new TuTrucDieuChinhDaGhiRecord(taiLieu, ma);
    }

    // Tru so luong ton cua lo tai tu truc
    private static SourceLot truTonKho(Connection connection, int warehouse, int stockId,
                                       BigDecimal quantity, int actor) throws SQLException {
        String sql = """
                UPDATE dbo.TonKho
                SET soLuongTon=soLuongTon-?,version=version+1,updatedAt=SYSUTCDATETIME(),updatedBy=?
                OUTPUT inserted.maItem,inserted.soLo,inserted.hanSuDung,inserted.giaNhap,
                       deleted.soLuongTon,inserted.soLuongTon
                WHERE id=? AND maKho=? AND soLuongTon>=? AND isDeleted=0
                """;
        try (var cauLenh = connection.prepareStatement(sql)) {
            cauLenh.setBigDecimal(1, quantity);
            cauLenh.setInt(2, actor);
            cauLenh.setInt(3, stockId);
            cauLenh.setInt(4, warehouse);
            cauLenh.setBigDecimal(5, quantity);
            try (var dong = cauLenh.executeQuery()) {
                if (!dong.next()) return null;
                return new SourceLot(dong.getInt(1), dong.getString(2), dong.getDate(3), dong.getBigDecimal(4),
                        new StockChange(stockId, dong.getBigDecimal(5), dong.getBigDecimal(6)));
            }
        }
    }

    // Tao phieu xuat hoac chuyen kho
    private static int addChungTu(Connection connection, DieuChinhTon command,
                                      BigDecimal price, String code, String reason) throws SQLException {
        String sql = """
                INSERT dbo.PhieuXuatKho
                    (soPhieuXuat,maKhoXuat,loaiXuat,maKhoNhan,ngayXuat,tongTien,trangThaiNoiBo,ghiChu,createdBy)
                OUTPUT inserted.id
                VALUES (?,?,?,?,SYSDATETIME(),?,'DA_XUAT',?,?)
                """;
        try (var cauLenh = connection.prepareStatement(sql)) {
            cauLenh.setString(1, code);
            cauLenh.setInt(2, command.idTuTruc());
            Integer dich = command.idKhoDichDen();
            cauLenh.setString(3, dich != null ? "CHUYEN_KHO" : "XUAT_HUY");
            if (dich == null) cauLenh.setNull(4, Types.INTEGER);
            else cauLenh.setInt(4, dich);
            cauLenh.setBigDecimal(5, command.soLuong().multiply(price));
            cauLenh.setString(6, reason);
            cauLenh.setInt(7, command.nguCanh().idNhanVien());
            try (var dong = cauLenh.executeQuery()) {
                if (!dong.next()) throw new SQLException("Không nhận được mã phiếu vừa lưu.");
                return dong.getInt(1);
            }
        }
    }

    // Luu chi tiet vat tu tren phieu
    private static void addDongChungTu(Connection connection, int document, SourceLot source,
                                           BigDecimal quantity, int actor) throws SQLException {
        String sql = """
                INSERT dbo.ChiTietXuatKho (maPhieuXuat,maItem,maTonKho,soLuong,donGia,createdBy)
                VALUES (?,?,?,?,?,?)
                """;
        try (var cauLenh = connection.prepareStatement(sql)) {
            cauLenh.setInt(1, document);
            cauLenh.setInt(2, source.itemId());
            cauLenh.setInt(3, source.stock().id());
            cauLenh.setBigDecimal(4, quantity);
            cauLenh.setBigDecimal(5, source.price());
            cauLenh.setInt(6, actor);
            cauLenh.executeUpdate();
        }
    }

    // Cong ton vao lo tuong ung tai kho nhan
    private static StockChange increaseTonKho(Connection connection, int warehouse, SourceLot source,
                                        BigDecimal quantity, int actor) throws SQLException {
        // Giu khoa khi tim lo den het giao dich
        String traCuu = """
                SELECT TOP 1 id FROM dbo.TonKho WITH (UPDLOCK,HOLDLOCK)
                WHERE maKho=? AND maItem=? AND soLo=? AND hanSuDung=? AND giaNhap=? AND isDeleted=0
                ORDER BY id
                """;
        int maLo = 0;
        try (var cauLenh = connection.prepareStatement(traCuu)) {
            bindLot(cauLenh, warehouse, source);
            try (var dong = cauLenh.executeQuery()) {
                if (dong.next()) maLo = dong.getInt(1);
            }
        }
        if (maLo > 0) return increaseSoLuongLoHienCo(connection, maLo, quantity, actor);

        String chen = """
                INSERT dbo.TonKho (maKho,maItem,soLo,hanSuDung,giaNhap,giaBan,soLuongTon,createdBy)
                OUTPUT inserted.id,inserted.soLuongTon
                VALUES (?,?,?,?,?,?,?,?)
                """;
        try (var cauLenh = connection.prepareStatement(chen)) {
            bindLot(cauLenh, warehouse, source);
            cauLenh.setBigDecimal(6, source.price());
            cauLenh.setBigDecimal(7, quantity);
            cauLenh.setInt(8, actor);
            try (var dong = cauLenh.executeQuery()) {
                if (!dong.next()) throw new SQLException("Không nhận được mã lô kho nhận.");
                return new StockChange(dong.getInt(1), BigDecimal.ZERO, dong.getBigDecimal(2));
            }
        }
    }

    // Gan thong tin lo vao cau lenh SQL
    private static void bindLot(PreparedStatement statement, int warehouse, SourceLot source)
            throws SQLException {
        statement.setInt(1, warehouse);
        statement.setInt(2, source.itemId());
        statement.setString(3, source.batch());
        statement.setDate(4, source.expiry());
        statement.setBigDecimal(5, source.price());
    }

    // Tang so luong cua lo da co
    private static StockChange increaseSoLuongLoHienCo(Connection connection, int lotId, BigDecimal quantity, int actor)
            throws SQLException {
        String capNhat = """
                UPDATE dbo.TonKho
                SET soLuongTon=soLuongTon+?,version=version+1,updatedAt=SYSUTCDATETIME(),updatedBy=?
                OUTPUT deleted.soLuongTon,inserted.soLuongTon
                WHERE id=? AND isDeleted=0
                """;
        try (var cauLenh = connection.prepareStatement(capNhat)) {
            cauLenh.setBigDecimal(1, quantity);
            cauLenh.setInt(2, actor);
            cauLenh.setInt(3, lotId);
            try (var dong = cauLenh.executeQuery()) {
                if (!dong.next()) throw new SQLException("Lô kho nhận đã thay đổi.");
                return new StockChange(lotId, dong.getBigDecimal(1), dong.getBigDecimal(2));
            }
        }
    }

    // Ghi lich su thay doi ton kho
    private static void addButToanTonKho(Connection connection, int warehouse, SourceLot source, StockChange stock,
                                         String transaction, BigDecimal delta, String document, int actor)
            throws SQLException {
        String sql = """
                INSERT dbo.InventoryTransaction
                    (maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,
                     thoiGian,maChungTu,createdBy)
                VALUES (?,?,?,?,?,?,?,SYSDATETIME(),?,?)
                """;
        try (var cauLenh = connection.prepareStatement(sql)) {
            cauLenh.setInt(1, warehouse);
            cauLenh.setInt(2, source.itemId());
            cauLenh.setInt(3, stock.id());
            cauLenh.setString(4, transaction);
            cauLenh.setBigDecimal(5, delta);
            cauLenh.setBigDecimal(6, stock.before());
            cauLenh.setBigDecimal(7, stock.after());
            cauLenh.setString(8, document);
            cauLenh.setInt(9, actor);
            cauLenh.executeUpdate();
        }
    }
}

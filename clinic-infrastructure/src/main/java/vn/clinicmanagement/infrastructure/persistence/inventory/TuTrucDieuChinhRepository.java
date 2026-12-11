package vn.clinicmanagement.infrastructure.persistence.inventory;

import vn.clinicmanagement.infrastructure.persistence.CoSoDuLieuKetNoi;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class TuTrucDieuChinhRepository {
    private TuTrucDieuChinhRepository() {}

    public record StockLot(int tonKhoId, int itemId, String label, BigDecimal available, BigDecimal price,
                           String lotNo, LocalDate expiry) {
        @Override public String toString() { return label; }
    }

    public static List<StockLot> loadLots(int cabinetId) throws SQLException {
        List<StockLot> lots=new ArrayList<>();
        String sql="SELECT t.id, t.maItem, i.maItem, i.tenItem, t.soLo, t.hanSuDung, t.soLuongTon, ISNULL(t.giaNhap,0) "
                +"FROM dbo.TonKho t JOIN dbo.Item i ON i.id = t.maItem "
                +"WHERE t.maKho = ? AND t.isDeleted = 0 AND t.soLuongTon > 0 ORDER BY i.tenItem, t.hanSuDung";
        try(var conn=CoSoDuLieuKetNoi.getConnection();
            var ps=conn.prepareStatement(sql)){
            ps.setInt(1,cabinetId);
            try(var rs=ps.executeQuery()){
                while(rs.next()){
                    lots.add(new StockLot(rs.getInt(1),rs.getInt(2),
                            rs.getString(3)+" - "+rs.getString(4)+" | Lô "+rs.getString(5)+" (Tồn: "+rs.getBigDecimal(7).stripTrailingZeros().toPlainString()+")",
                            rs.getBigDecimal(7),rs.getBigDecimal(8),rs.getString(5),rs.getDate(6) == null ? null : rs.getDate(6).toLocalDate()));
                }
            }
        }
        return lots;
    }

    public static String adjust(int cabinetId, boolean isReturn, StockLot sel, BigDecimal qty,
                                String reason, int employeeId) throws SQLException {
        if(qty.signum()<=0||qty.compareTo(sel.available())>0)throw new IllegalArgumentException("Số lượng phải > 0 và không vượt quá tồn hiện có.");
        String code=(isReturn?"TK-":"XH-")+java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int destWarehouse=4; // Kho Vật Tư Y Tế
        try(var conn=CoSoDuLieuKetNoi.getConnection()){
            conn.setAutoCommit(false);
            int pxId;
            try(var ps=conn.prepareStatement("INSERT INTO dbo.PhieuXuatKho (soPhieuXuat, maKhoXuat, loaiXuat, maKhoNhan, ngayXuat, tongTien, trangThaiNoiBo, ghiChu, createdAt, createdBy) VALUES (?, ?, ?, ?, SYSDATETIME(), ?, 'DA_XUAT', ?, SYSDATETIME(), ?)",java.sql.Statement.RETURN_GENERATED_KEYS)){
                ps.setString(1,code);ps.setInt(2,cabinetId);ps.setString(3,isReturn?"CHUYEN_KHO":"XUAT_HUY");
                if(isReturn)ps.setInt(4,destWarehouse);else ps.setNull(4,java.sql.Types.INTEGER);
                ps.setBigDecimal(5,qty.multiply(sel.price()));ps.setString(6,reason);ps.setInt(7,employeeId);
                ps.executeUpdate();
                try(var keys=ps.getGeneratedKeys()){keys.next();pxId=keys.getInt(1);}
            }
            try(var ps=conn.prepareStatement("INSERT INTO dbo.ChiTietXuatKho (maPhieuXuat, maItem, maTonKho, soLuong, donGia, createdAt, createdBy) VALUES (?, ?, ?, ?, ?, SYSDATETIME(), ?)")){
                ps.setInt(1,pxId);ps.setInt(2,sel.itemId());ps.setInt(3,sel.tonKhoId());ps.setBigDecimal(4,qty);ps.setBigDecimal(5,sel.price());ps.setInt(6,employeeId);
                ps.executeUpdate();
            }
            try(var ps=conn.prepareStatement("UPDATE dbo.TonKho SET soLuongTon = soLuongTon - ?, updatedAt = SYSDATETIME(), updatedBy = ? WHERE id = ?")){
                ps.setBigDecimal(1,qty);ps.setInt(2,employeeId);ps.setInt(3,sel.tonKhoId());
                ps.executeUpdate();
            }
            try(var ps=conn.prepareStatement("INSERT INTO dbo.InventoryTransaction (maKho, maItem, maTonKho, loaiGiaoDich, soLuongThayDoi, tonTruocKhiThayDoi, tonSauKhiThayDoi, thoiGian, maChungTu, createdAt, createdBy) VALUES (?, ?, ?, ?, ?, ?, ?, SYSDATETIME(), ?, SYSDATETIME(), ?)")){
                ps.setInt(1,cabinetId);ps.setInt(2,sel.itemId());ps.setInt(3,sel.tonKhoId());
                ps.setString(4,isReturn?"XUAT_CHUYEN_KHO":"XUAT_HUY");ps.setBigDecimal(5,qty.negate());
                ps.setBigDecimal(6,sel.available());ps.setBigDecimal(7,sel.available().subtract(qty));
                ps.setString(8,code);ps.setInt(9,employeeId);
                ps.executeUpdate();
            }
            if(isReturn){
                int destLotId=-1;java.math.BigDecimal destBefore=java.math.BigDecimal.ZERO;
                try(var ps=conn.prepareStatement("SELECT TOP 1 id, soLuongTon FROM dbo.TonKho WHERE maKho = ? AND maItem = ? AND soLo = ? AND isDeleted = 0")){
                    ps.setInt(1,destWarehouse);ps.setInt(2,sel.itemId());ps.setString(3,sel.lotNo());
                    try(var rs=ps.executeQuery()){if(rs.next()){destLotId=rs.getInt(1);destBefore=rs.getBigDecimal(2);}}
                }
                if(destLotId>0){
                    try(var ps=conn.prepareStatement("UPDATE dbo.TonKho SET soLuongTon = soLuongTon + ?, updatedAt = SYSDATETIME(), updatedBy = ? WHERE id = ?")){
                        ps.setBigDecimal(1,qty);ps.setInt(2,employeeId);ps.setInt(3,destLotId);ps.executeUpdate();
                    }
                }else{
                    try(var ps=conn.prepareStatement("INSERT INTO dbo.TonKho (maKho, maItem, soLo, hanSuDung, soLuongTon, giaNhap, giaBan, createdAt, createdBy, isDeleted) VALUES (?, ?, ?, ?, ?, ?, ?, SYSDATETIME(), ?, 0)",java.sql.Statement.RETURN_GENERATED_KEYS)){
                        ps.setInt(1,destWarehouse);ps.setInt(2,sel.itemId());ps.setString(3,sel.lotNo());ps.setDate(4,sel.expiry() == null ? null : java.sql.Date.valueOf(sel.expiry()));
                        ps.setBigDecimal(5,qty);ps.setBigDecimal(6,sel.price());ps.setBigDecimal(7,sel.price());ps.setInt(8,employeeId);
                        ps.executeUpdate();
                        try(var keys=ps.getGeneratedKeys()){if(keys.next())destLotId=keys.getInt(1);}
                    }
                }
                if(destLotId>0){
                    try(var ps=conn.prepareStatement("INSERT INTO dbo.InventoryTransaction (maKho, maItem, maTonKho, loaiGiaoDich, soLuongThayDoi, tonTruocKhiThayDoi, tonSauKhiThayDoi, thoiGian, maChungTu, createdAt, createdBy) VALUES (?, ?, ?, 'NHAP_CHUYEN_KHO', ?, ?, ?, SYSDATETIME(), ?, SYSDATETIME(), ?)")){
                        ps.setInt(1,destWarehouse);ps.setInt(2,sel.itemId());ps.setInt(3,destLotId);
                        ps.setBigDecimal(4,qty);ps.setBigDecimal(5,destBefore);ps.setBigDecimal(6,destBefore.add(qty));
                        ps.setString(7,code);ps.setInt(8,employeeId);ps.executeUpdate();
                    }
                }
            }
            conn.commit();
        }

        return code;
    }
}

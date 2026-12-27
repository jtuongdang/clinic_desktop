package vn.clinicmanagement.infrastructure.persistence.kho;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

/** Kiểm tra quyền kho và phân công trên chính kho đích, không suy quyền từ tên vai trò. */
public final class KiemTraQuyenKho {
    private final PhanQuyenDichVu phanQuyen;
    private final JdbcConnectionProvider connections;
    public KiemTraQuyenKho(PhanQuyenDichVu authorization) { this(authorization, null); }
    public KiemTraQuyenKho(PhanQuyenDichVu authorization, JdbcConnectionProvider connections) {
        this.phanQuyen = authorization; this.connections = connections;
    }
    public boolean duocPhep(PhanQuyenNguCanh context, HanhDongQuyen action) {
        return phanQuyen != null && phanQuyen.getPhamViDuLieu(context, "KHO", action).isPresent();
    }
    public boolean danhMuc(PhanQuyenNguCanh context, HanhDongQuyen action) {
        return phanQuyen != null && phanQuyen.getPhamViDuLieu(context, "DANH_MUC", action).isPresent();
    }
    public boolean trongKho(PhanQuyenNguCanh context, int warehouseId, HanhDongQuyen action) {
        var scope = phanQuyen == null ? java.util.Optional.<PhamViDuLieu>empty() : phanQuyen.getPhamViDuLieu(context, "KHO", action);
        if (scope.isEmpty() || connections == null || warehouseId <= 0) return false;
        String sql = """
                SELECT 1 FROM dbo.Kho k WITH(HOLDLOCK)
                WHERE k.id=? AND k.maCoSo=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG'
                  AND (?=1 OR k.maNguoiPhuTrach=? OR EXISTS
                    (SELECT 1 FROM dbo.TuTrucKhoKhoa a WITH(HOLDLOCK)
                     WHERE a.maKho=k.id AND a.maCoSo=k.maCoSo AND a.maKhoa=?))
                """;
        try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, warehouseId); ps.setInt(2, context.idCoSo());
            ps.setInt(3, scope.get() == PhamViDuLieu.CO_SO ? 1 : 0);
            ps.setInt(4, context.idNhanVien()); ps.setInt(5, context.idKhoa());
            try(var rows=ps.executeQuery()) { return rows.next(); }
        } catch (java.sql.SQLException ex) { throw new IllegalStateException("Không kiểm tra được quyền kho đích.", ex); }
    }
}

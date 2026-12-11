package vn.clinicmanagement.infrastructure.persistence.examination;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.infrastructure.persistence.CoSoDuLieuKetNoi;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public final class MoLaiBenhAnRepository {
    private MoLaiBenhAnRepository() {}

    public enum CheDo { HUY_XU_TRI, XU_TRI_LAI, MO_TAM }
    public enum KetQuaMoLai { DA_MO, KHONG_HOP_LE, KHONG_CAP_NHAT }

    public static KetQuaMoLai reopen(int visitId, PhanQuyenNguCanh context, CheDo mode) throws SQLException {
        if (visitId <= 0 || context == null || !("DOCTOR".equals(context.roleCode()) || "ADMIN".equals(context.roleCode()))) {
            return KetQuaMoLai.KHONG_HOP_LE;
        }
        boolean cancelDisposition = mode == CheDo.HUY_XU_TRI;
        boolean allowReDisposition = mode == CheDo.XU_TRI_LAI;
        String sql = cancelDisposition
                ? "UPDATE LuotKham SET emrLocked=0, " +
                  "trangThai = CASE WHEN trangThai='HOAN_THANH' THEN 'DANG_KHAM' ELSE trangThai END, " +
                  "huongXuTri=NULL, ketQuaDieuTri=NULL, thoiGianKetThucKham=NULL, " +
                  "updatedAt=GETDATE(), updatedBy=?, version=version+1 " +
                  "WHERE id=? AND maCoSo=? AND maKhoa=? AND (emrLocked=1 OR trangThai='HOAN_THANH') AND isDeleted=0"
                : (allowReDisposition
                        ? "UPDATE LuotKham SET emrLocked=0, " +
                          "trangThai = CASE WHEN trangThai='HOAN_THANH' THEN 'DANG_KHAM' ELSE trangThai END, " +
                          "updatedAt=GETDATE(), updatedBy=?, version=version+1 " +
                          "WHERE id=? AND maCoSo=? AND maKhoa=? AND (emrLocked=1 OR trangThai='HOAN_THANH') AND isDeleted=0"
                        : "UPDATE LuotKham SET emrLocked=0, updatedAt=GETDATE(), updatedBy=?, version=version+1 " +
                          "WHERE id=? AND maCoSo=? AND maKhoa=? AND (emrLocked=1 OR trangThai='HOAN_THANH') AND isDeleted=0");
        try (Connection conn = CoSoDuLieuKetNoi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, context.employeeId());
            ps.setInt(2, visitId);
            ps.setInt(3, context.facilityId());
            ps.setInt(4, context.departmentId());
            return ps.executeUpdate() == 1 ? KetQuaMoLai.DA_MO : KetQuaMoLai.KHONG_CAP_NHAT;
        }
    }
}

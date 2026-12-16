package vn.clinicmanagement.infrastructure.persistence.examination;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public final class MoLaiBenhAnRepository {
    private MoLaiBenhAnRepository() {}

    public enum CheDo { HUY_XU_TRI, XU_TRI_LAI, MO_TAM }
    public enum KetQuaMoLai { DA_MO, KHONG_HOP_LE, KHONG_CAP_NHAT, DA_TIEP_NHAN_DIEU_TRI }

    public static KetQuaMoLai reopen(int visitId, PhanQuyenNguCanh context, CheDo mode) throws SQLException {
        if (visitId <= 0 || context == null || !context.isValid() || !("DOCTOR".equals(context.roleCode()) || "ADMIN".equals(context.roleCode()))) {
            return KetQuaMoLai.KHONG_HOP_LE;
        }
        boolean cancelDisposition = mode == CheDo.HUY_XU_TRI;
        boolean allowReDisposition = mode == CheDo.XU_TRI_LAI;
        String sql = cancelDisposition
                ? "UPDATE LuotKham SET emrLocked=0, emrSignature=NULL, emrLockedAt=NULL, emrLockedBy=NULL, " +
                  "trangThai = CASE WHEN trangThai='HOAN_THANH' THEN 'DANG_KHAM' ELSE trangThai END, " +
                  "huongXuTri=NULL, ketQuaDieuTri=NULL, thoiGianKetThucKham=NULL, " +
                  "huongDieuTri=NULL, ngayHenTaiKham=NULL, soNgayNghiHuongBHXH=NULL, " +
                  "updatedAt=GETDATE(), updatedBy=?, version=version+1 " +
                  "WHERE id=? AND maCoSo=? AND maKhoa=? AND (emrLocked=1 OR trangThai='HOAN_THANH') AND isDeleted=0"
                : (allowReDisposition
                        ? "UPDATE LuotKham SET emrLocked=0, emrSignature=NULL, emrLockedAt=NULL, emrLockedBy=NULL, " +
                          "trangThai = CASE WHEN trangThai='HOAN_THANH' THEN 'DANG_KHAM' ELSE trangThai END, " +
                          "updatedAt=GETDATE(), updatedBy=?, version=version+1 " +
                          "WHERE id=? AND maCoSo=? AND maKhoa=? AND (emrLocked=1 OR trangThai='HOAN_THANH') AND isDeleted=0"
                        : "UPDATE LuotKham SET emrLocked=0, emrSignature=NULL, emrLockedAt=NULL, emrLockedBy=NULL, updatedAt=GETDATE(), updatedBy=?, version=version+1 " +
                          "WHERE id=? AND maCoSo=? AND maKhoa=? AND (emrLocked=1 OR trangThai='HOAN_THANH') AND isDeleted=0");
        try (Connection conn = SqlConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (!lockSource(conn, visitId, context)) {
                    conn.rollback();
                    return KetQuaMoLai.KHONG_CAP_NHAT;
                }
                if (cancelDisposition || allowReDisposition) {
                    boolean accepted;
                    try (var intake = conn.prepareStatement(
                            "SELECT trangThai FROM dbo.TiepNhanDieuTri WITH (UPDLOCK,HOLDLOCK) WHERE maLuotKhamNguon=?")) {
                        intake.setInt(1, visitId);
                        try (var rows = intake.executeQuery()) {
                            accepted = rows.next() && "DA_TIEP_NHAN".equals(rows.getString(1));
                        }
                    }
                    if (accepted) {
                        conn.rollback();
                        return KetQuaMoLai.DA_TIEP_NHAN_DIEU_TRI;
                    }
                    try (var pending = conn.prepareStatement("""
                            UPDATE dbo.TiepNhanDieuTri SET trangThai='DA_HUY'
                            WHERE maLuotKhamNguon=? AND trangThai='CHO_TIEP_NHAN'
                            """)) {
                        pending.setInt(1, visitId);
                        pending.executeUpdate();
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, context.employeeId());
                    ps.setInt(2, visitId);
                    ps.setInt(3, context.facilityId());
                    ps.setInt(4, context.departmentId());
                    if (ps.executeUpdate() != 1) {
                        conn.rollback();
                        return KetQuaMoLai.KHONG_CAP_NHAT;
                    }
                }
                conn.commit();
                return KetQuaMoLai.DA_MO;
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    private static boolean lockSource(Connection connection, int visitId, PhanQuyenNguCanh context) throws SQLException {
        try (var query = connection.prepareStatement("""
                SELECT 1 FROM dbo.LuotKham WITH (UPDLOCK,HOLDLOCK)
                WHERE id=? AND maCoSo=? AND maKhoa=? AND (emrLocked=1 OR trangThai='HOAN_THANH') AND isDeleted=0
                """)) {
            query.setInt(1, visitId);
            query.setInt(2, context.facilityId());
            query.setInt(3, context.departmentId());
            try (var rows = query.executeQuery()) { return rows.next(); }
        }
    }
}

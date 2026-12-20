package vn.clinicmanagement.infrastructure.persistence.khambenh;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public final class MoLaiBenhAnRepository {
    private MoLaiBenhAnRepository() {}

    public enum CheDo { HUY_XU_TRI, XU_TRI_LAI, MO_TAM }
    public enum KetQuaMoLai { DA_MO, KHONG_HOP_LE, KHONG_CAP_NHAT, DA_TIEP_NHAN_DIEU_TRI }

    public static KetQuaMoLai reopenBenhAn(int visitId, PhanQuyenNguCanh context, CheDo mode) throws SQLException {
        if (visitId <= 0 || context == null || !context.isValid()) {
            return KetQuaMoLai.KHONG_HOP_LE;
        }
        boolean huyXuTri = mode == CheDo.HUY_XU_TRI;
        boolean choPhepXuTriLai = mode == CheDo.XU_TRI_LAI;
        String sql = huyXuTri
                ? "UPDATE LuotKham SET emrLocked=0, emrSignature=NULL, emrLockedAt=NULL, emrLockedBy=NULL, " +
                  "trangThai = CASE WHEN trangThai='HOAN_THANH' THEN 'DANG_KHAM' ELSE trangThai END, " +
                  "huongXuTri=NULL, ketQuaDieuTri=NULL, thoiGianKetThucKham=NULL, " +
                  "huongDieuTri=NULL, ngayHenTaiKham=NULL, soNgayNghiHuongBHXH=NULL, " +
                  "updatedAt=GETDATE(), updatedBy=?, version=version+1 " +
                  "WHERE id=? AND maCoSo=? AND (?=0 OR maKhoa=?) AND (emrLocked=1 OR trangThai='HOAN_THANH') AND isDeleted=0"
                : (choPhepXuTriLai
                        ? "UPDATE LuotKham SET emrLocked=0, emrSignature=NULL, emrLockedAt=NULL, emrLockedBy=NULL, " +
                          "trangThai = CASE WHEN trangThai='HOAN_THANH' THEN 'DANG_KHAM' ELSE trangThai END, " +
                          "updatedAt=GETDATE(), updatedBy=?, version=version+1 " +
                          "WHERE id=? AND maCoSo=? AND (?=0 OR maKhoa=?) AND (emrLocked=1 OR trangThai='HOAN_THANH') AND isDeleted=0"
                        : "UPDATE LuotKham SET emrLocked=0, emrSignature=NULL, emrLockedAt=NULL, emrLockedBy=NULL, updatedAt=GETDATE(), updatedBy=?, version=version+1 " +
                          "WHERE id=? AND maCoSo=? AND (?=0 OR maKhoa=?) AND (emrLocked=1 OR trangThai='HOAN_THANH') AND isDeleted=0");
        try (Connection ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            try {
                if (!lockBenhAnNguon(ketNoi, visitId, context)) {
                    ketNoi.rollback();
                    return KetQuaMoLai.KHONG_CAP_NHAT;
                }
                if (huyXuTri || choPhepXuTriLai) {
                    boolean daTiepNhan;
                    try (var tiepNhan = ketNoi.prepareStatement(
                            "SELECT trangThai FROM dbo.TiepNhanDieuTri WITH (UPDLOCK,HOLDLOCK) WHERE maLuotKhamNguon=?")) {
                        tiepNhan.setInt(1, visitId);
                        try (var cacDong = tiepNhan.executeQuery()) {
                            daTiepNhan = cacDong.next() && "DA_TIEP_NHAN".equals(cacDong.getString(1));
                        }
                    }
                    if (daTiepNhan) {
                        ketNoi.rollback();
                        return KetQuaMoLai.DA_TIEP_NHAN_DIEU_TRI;
                    }
                    try (var dangCho = ketNoi.prepareStatement("""
                            UPDATE dbo.TiepNhanDieuTri SET trangThai='DA_HUY'
                            WHERE maLuotKhamNguon=? AND trangThai='CHO_TIEP_NHAN'
                            """)) {
                        dangCho.setInt(1, visitId);
                        dangCho.executeUpdate();
                    }
                }
                try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(sql)) {
                    lenhTruyVan.setInt(1, context.idNhanVien());
                    lenhTruyVan.setInt(2, visitId);
                    lenhTruyVan.setInt(3, context.idCoSo());
                    lenhTruyVan.setInt(4, "ADMIN".equals(context.maVaiTro()) ? 0 : context.idKhoa());
                    lenhTruyVan.setInt(5, context.idKhoa());
                    if (lenhTruyVan.executeUpdate() != 1) {
                        ketNoi.rollback();
                        return KetQuaMoLai.KHONG_CAP_NHAT;
                    }
                }
                ketNoi.commit();
                return KetQuaMoLai.DA_MO;
            } catch (SQLException | RuntimeException ex) {
                ketNoi.rollback();
                throw ex;
            }
        }
    }

    private static boolean lockBenhAnNguon(Connection connection, int visitId, PhanQuyenNguCanh context) throws SQLException {
        try (var truyVan = connection.prepareStatement("""
                SELECT 1 FROM dbo.LuotKham WITH (UPDLOCK,HOLDLOCK)
                WHERE id=? AND maCoSo=? AND (?=0 OR maKhoa=?) AND (emrLocked=1 OR trangThai='HOAN_THANH') AND isDeleted=0
                """)) {
            truyVan.setInt(1, visitId);
            truyVan.setInt(2, context.idCoSo());
            truyVan.setInt(3, "ADMIN".equals(context.maVaiTro()) ? 0 : context.idKhoa());
            truyVan.setInt(4, context.idKhoa());
            try (var cacDong = truyVan.executeQuery()) { return cacDong.next(); }
        }
    }
}

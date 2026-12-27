package vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.map.DichVuDanhMucDongMap;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.record.DichVuDanhMucDongRecord;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class DanhMucDichVuRepository {
    private DanhMucDichVuRepository() {
    }


    public static List<DichVuDanhMucDongRecord> getDanhMuc() throws SQLException {
        List<DichVuDanhMucDongRecord> catalog = new ArrayList<>();
        try (var ketNoi = SqlConnection.getConnection();
             var cauLenh = ketNoi.prepareStatement(
                     "SELECT id, maDichVu, tenDichVu, loaiDichVu, " +
                     "COALESCE(NULLIF(LTRIM(RTRIM(nhomDichVu)), ''), N'Khác') AS nhomDichVu, " +
                     "donGia, giaBHYT, COALESCE(moTa, N'') AS moTa " +
                     "FROM DanhMucDichVu WHERE hoatDong=1 AND isDeleted=0 " +
                     "AND loaiDichVu IN ('XET_NGHIEM','CDHA','CHAN_DOAN_HINH_ANH','DVKHAC','DICH_VU_KY_THUAT') " +
                     "ORDER BY loaiDichVu DESC, nhomDichVu, tenDichVu");
             var cacDong = cauLenh.executeQuery()) {
            while (cacDong.next()) {
                catalog.add(DichVuDanhMucDongMap.tu(cacDong));
            }
        }
        return catalog;
    }


    public static int findIdDichVuTheoMa(String serviceCode) {
        if (serviceCode == null || serviceCode.isBlank()) {
            return 0;
        }
        try (var ketNoi = SqlConnection.getConnection();
             var lenhTruyVan = ketNoi.prepareStatement(
                     "SELECT id FROM DanhMucDichVu WHERE maDichVu=? AND hoatDong=1 AND isDeleted=0")) {
            lenhTruyVan.setString(1, serviceCode);
            try (var ketQua2 = lenhTruyVan.executeQuery()) {
                if (ketQua2.next()) {
                    return ketQua2.getInt(1);
                }
            }
        } catch (Exception ignored) {
        }
        return 0;
    }
}

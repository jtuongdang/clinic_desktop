package vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.map.ChiDinhChanDoanHinhAnhDongMap;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.record.ChiDinhChanDoanHinhAnhDongRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class ChiDinhChanDoanHinhAnhRepository {
    private ChiDinhChanDoanHinhAnhRepository() {
    }


    public static List<ChiDinhChanDoanHinhAnhDongRecord> getDanhSachChiDinh(int facilityId) throws SQLException {
        List<ChiDinhChanDoanHinhAnhDongRecord> cacChiDinh = new ArrayList<>();
        try (Connection ketNoi2 = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi2.prepareStatement(
                     "SELECT cd.id, bn.ho + ' ' + bn.ten AS tenBenhNhan, dv.tenDichVu, " +
                     "       ISNULL(nv.ho + ' ' + nv.ten, N'Bác sĩ điều trị') AS bacSiChiDinh, cd.trangThai, " +
                     "       inv.invoiceId, inv.invoiceStatus, inv.remaining " +
                     "FROM ChiDinhDichVu cd " +
                     "JOIN DanhMucDichVu dv ON cd.maDichVu = dv.id " +
                     "JOIN LuotKham lk ON cd.maLuotKham = lk.id " +
                     "JOIN BenhNhan bn ON lk.maBenhNhan = bn.id " +
                     "LEFT JOIN NhanVien nv ON cd.maBacSiChiDinh = nv.id " +
                     "OUTER APPLY (" +
                     "    SELECT MAX(h.id) AS invoiceId, " +
                     "           MAX(h.trangThai) AS invoiceStatus, " +
                     "           SUM(CASE WHEN h.trangThai <> 'DA_HUY' THEN (h.soTienBenhNhanChiTra - h.daThanhToan) ELSE 0 END) AS remaining " +
                     "    FROM HoaDon h " +
                     "    WHERE h.maLuotKham = lk.id AND h.isDeleted = 0 AND h.trangThai <> 'DA_HUY'" +
                     ") inv " +
                     "WHERE cd.isDeleted=0 AND lk.isDeleted=0 AND lk.maCoSo=? " +
                     "AND dv.loaiDichVu IN ('CDHA', 'CHAN_DOAN_HINH_ANH', 'DICH_VU_KY_THUAT') " +
                     "ORDER BY cd.id DESC")) {
            lenhTruyVan.setInt(1, facilityId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    cacChiDinh.add(ChiDinhChanDoanHinhAnhDongMap.tu(ketQuaTruyVan));
                }
            }
        }
        return cacChiDinh;
    }
}

package vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.map.ThongTinChanDoanHinhAnhMap;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.record.ThongTinChanDoanHinhAnhRecord;

import java.sql.SQLException;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.Map;

public final class ThongTinChanDoanHinhAnhRepository {
    private ThongTinChanDoanHinhAnhRepository() {
    }
 
    public static Map<Integer, ThongTinChanDoanHinhAnhRecord> getThongTinChanDoanHinhAnh(int facilityId)
            throws SQLException {
        String sql = """
                SELECT cd.id, bn.maBenhNhanFormat, bn.gioiTinh, bn.ngaySinh, bn.diaChi,
                       lk.doiTuongKham, COALESCE(diag.chanDoanText, lk.lyDoKham) AS diagnosis,
                       cd.maPhieuChiDinh, cd.soBarcode, cd.thoiGianChiDinh,
                       cd.thoiGianThucHien, cd.thoiGianTraKetQua, k.tenKhoa,
                       p.tenPhong, CONCAT(nv.ho, N' ', nv.ten) AS performer,
                       cd.soLuong, cd.ketQua, cd.ketLuan
                FROM dbo.ChiDinhDichVu cd
                JOIN dbo.DanhMucDichVu dv ON dv.id=cd.maDichVu
                JOIN dbo.LuotKham lk ON lk.id=cd.maLuotKham
                JOIN dbo.BenhNhan bn ON bn.id=lk.maBenhNhan AND bn.isDeleted=0
                LEFT JOIN dbo.Khoa k ON k.id=lk.maKhoa
                LEFT JOIN dbo.PhongKham p ON p.id=cd.maPhongThucHien
                LEFT JOIN dbo.NhanVien nv ON nv.id=cd.bacSiThucHien
                OUTER APPLY (SELECT TOP 1 d.chanDoanText FROM dbo.ChanDoan d
                             WHERE d.maLuotKham=lk.id AND d.isDeleted=0
                             ORDER BY d.laChinh DESC, d.id DESC) diag
                WHERE cd.isDeleted=0 AND lk.isDeleted=0 AND lk.maCoSo=?
                  AND dv.loaiDichVu IN ('CDHA','CHAN_DOAN_HINH_ANH','DICH_VU_KY_THUAT')
                """;
        var ketQua2 = new HashMap<Integer, ThongTinChanDoanHinhAnhRecord>();
        try (var c = SqlConnection.getConnection(); var lenhTruyVan = c.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    ThongTinChanDoanHinhAnhMap.vao(ketQua2, ketQuaTruyVan);
                }
            }
        }
        return ketQua2;
    }
}

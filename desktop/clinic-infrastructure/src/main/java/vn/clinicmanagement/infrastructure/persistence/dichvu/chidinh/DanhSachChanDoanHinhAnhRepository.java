package vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import vn.clinicmanagement.application.cls.interfaces.IDanhSachChanDoanHinhAnhRepository;
import vn.clinicmanagement.application.cls.interfaces.IChiDinhChanDoanHinhAnhRepository.ChiDinhChanDoanHinhAnhDongRecord;
import vn.clinicmanagement.application.cls.interfaces.IThongTinChanDoanHinhAnhRepository.ThongTinChanDoanHinhAnhRecord;
import vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang.PhamViXemDanhSach;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.map.ChiDinhChanDoanHinhAnhDongMap;

/** Doc danh sach va thong tin tren cung mot ket noi. */
public final class DanhSachChanDoanHinhAnhRepository implements IDanhSachChanDoanHinhAnhRepository {
    private final JdbcConnectionProvider nguon;

    public DanhSachChanDoanHinhAnhRepository(JdbcConnectionProvider nguon) {
        this.nguon = Objects.requireNonNull(nguon);
    }

    @Override
    public List<Dong> docDanhSach(int maCoSo, PhamViXemDanhSach phamVi, LocalDate tuNgay,
                                  LocalDate denNgay, boolean ngayTraKetQua, String maBenhNhan) throws SQLException {
        if (phamVi != null && phamVi.maCoSo() != maCoSo) throw new SecurityException("Sai cơ sở.");
        String phanQuyen = phamVi == null ? "" : phamVi.toanCoSo()
                ? " AND (cd.maPhongThucHien IS NULL OR (kq.maCoSo=lk.maCoSo AND p.isDeleted=0 AND kq.isDeleted=0)) " : phamVi.maBacSi() != null
                ? " AND lk.maBacSi=? "
                : " AND COALESCE(p.maKhoa,lk.maKhoa)=? AND (cd.maPhongThucHien IS NULL OR (kq.maCoSo=lk.maCoSo AND p.isDeleted=0 AND kq.isDeleted=0)) ";
        String ngay = ngayTraKetQua ? "cd.thoiGianTraKetQua" : "cd.thoiGianChiDinh";
        String loc = maBenhNhan != null ? " AND bn.maBenhNhanFormat=? "
                : " AND (COALESCE(bn.isDeleted,1)<>0 OR " + (ngayTraKetQua ? "" : ngay + " IS NULL OR ")
                  + "(" + ngay + ">=? AND " + ngay + "<?)) ";
        String sql = """
                SELECT cd.id, bn.ho + ' ' + bn.ten AS tenBenhNhan, dv.tenDichVu,
                       ISNULL(bs.ho + ' ' + bs.ten, N'Bác sĩ điều trị') AS bacSiChiDinh, cd.trangThai,
                       inv.invoiceId, inv.invoiceStatus, inv.remaining,
                       CASE WHEN bn.isDeleted=0 THEN 0 ELSE 1 END AS benhNhanDaXoa, bn.maBenhNhanFormat, bn.gioiTinh, bn.ngaySinh, bn.diaChi,
                       lk.doiTuongKham, COALESCE(diag.chanDoanText,lk.lyDoKham) AS diagnosis,
                       cd.maPhieuChiDinh, cd.soBarcode, cd.thoiGianChiDinh, cd.thoiGianThucHien,
                       cd.thoiGianTraKetQua, k.tenKhoa, pk.tenPhong,
                       CONCAT(nv.ho,N' ',nv.ten) AS performer, cd.soLuong, cd.ketQua, cd.ketLuan
                FROM dbo.ChiDinhDichVu cd
                JOIN dbo.DanhMucDichVu dv ON dv.id=cd.maDichVu
                JOIN dbo.LuotKham lk ON lk.id=cd.maLuotKham
                JOIN dbo.BenhNhan bn ON bn.id=lk.maBenhNhan
                LEFT JOIN dbo.Khoa k ON k.id=lk.maKhoa
                LEFT JOIN dbo.PhongKham p ON p.id=cd.maPhongThucHien
                LEFT JOIN dbo.Khoa kq ON kq.id=p.maKhoa
                LEFT JOIN dbo.PhongKham pk ON pk.id=cd.maPhongThucHien
                LEFT JOIN dbo.NhanVien bs ON bs.id=cd.maBacSiChiDinh
                LEFT JOIN dbo.NhanVien nv ON nv.id=cd.bacSiThucHien
                OUTER APPLY (SELECT TOP 1 d.chanDoanText FROM dbo.ChanDoan d
                             WHERE d.maLuotKham=lk.id AND d.isDeleted=0
                             ORDER BY d.laChinh DESC,d.id DESC) diag
                OUTER APPLY (SELECT MAX(h.id) AS invoiceId, MAX(h.trangThai) AS invoiceStatus,
                             SUM(CASE WHEN h.trangThai<>'DA_HUY' THEN h.soTienBenhNhanChiTra-h.daThanhToan ELSE 0 END) AS remaining
                             FROM dbo.HoaDon h WHERE h.maLuotKham=lk.id AND h.isDeleted=0 AND h.trangThai<>'DA_HUY') inv
                WHERE cd.isDeleted=0 AND lk.isDeleted=0 AND lk.maCoSo=?
                  AND dv.loaiDichVu IN ('CDHA','CHAN_DOAN_HINH_ANH','DICH_VU_KY_THUAT')
                """ + phanQuyen + loc + " ORDER BY cd.id DESC";
        var ketQua = new ArrayList<Dong>();
        try (var lease = nguon.acquire(); var stmt = lease.connection().prepareStatement(sql)) {
            int i = 1;
            stmt.setInt(i++, maCoSo);
            if (phamVi != null && !phamVi.toanCoSo()) stmt.setInt(i++, phamVi.maBacSi() != null ? phamVi.maBacSi() : phamVi.maKhoa());
            if (maBenhNhan != null) stmt.setString(i, maBenhNhan);
            else {
                stmt.setTimestamp(i++, Timestamp.valueOf(tuNgay.atStartOfDay()));
                stmt.setTimestamp(i, Timestamp.valueOf(denNgay.plusDays(1).atStartOfDay()));
            }
            try (var rs = stmt.executeQuery()) {
                while (rs.next()) {
                    var dong = ChiDinhChanDoanHinhAnhDongMap.tu(rs);
                    ThongTinChanDoanHinhAnhRecord info = null;
                    if (!rs.getBoolean("benhNhanDaXoa")) {
                        var sinh = rs.getDate("ngaySinh");
                        var chiDinh = rs.getTimestamp("thoiGianChiDinh");
                        var thucHien = rs.getTimestamp("thoiGianThucHien");
                        var traKetQua = rs.getTimestamp("thoiGianTraKetQua");
                        info = new ThongTinChanDoanHinhAnhRecord(rs.getString("maBenhNhanFormat"),
                                rs.getString("gioiTinh"), sinh == null ? null : sinh.toLocalDate(),
                                rs.getString("diaChi"), rs.getString("doiTuongKham"), rs.getString("diagnosis"),
                                rs.getString("maPhieuChiDinh"), rs.getString("soBarcode"),
                                chiDinh == null ? null : chiDinh.toLocalDateTime(),
                                thucHien == null ? null : thucHien.toLocalDateTime(),
                                traKetQua == null ? null : traKetQua.toLocalDateTime(),
                                rs.getString("tenKhoa"), rs.getString("tenPhong"), rs.getString("performer"),
                                rs.getBigDecimal("soLuong"), rs.getString("ketQua"), rs.getString("ketLuan"));
                    }
                    ketQua.add(new Dong(new ChiDinhChanDoanHinhAnhDongRecord(dong.id(), dong.patient(),
                            dong.service(), dong.doctor(), dong.status(), dong.hasInvoice(),
                            dong.invoiceStatus(), dong.remaining()), info));
                }
            }
        }
        return ketQua;
    }
}

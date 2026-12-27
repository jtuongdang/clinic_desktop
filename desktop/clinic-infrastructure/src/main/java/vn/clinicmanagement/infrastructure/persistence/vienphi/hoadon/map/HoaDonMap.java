package vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.map;

import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;

import java.sql.ResultSet;
import java.sql.SQLException;

public final class HoaDonMap {
    private HoaDonMap() {
    }

    public static HoaDon readDongHoaDon(ResultSet rs) throws SQLException {
        HoaDon hoaDon = new HoaDon();
        hoaDon.setId(rs.getInt("id"));
        hoaDon.setSoHoaDon(rs.getString("soHoaDon"));
        hoaDon.setMaLuotKham(rs.getInt("maLuotKham"));
        hoaDon.setMaBenhNhan(rs.getInt("maBenhNhan"));
        hoaDon.setMaCoSo(rs.getInt("maCoSo"));
        hoaDon.setNgayLap(ResultSetReader.localDateTime(rs, "ngayLap"));
        hoaDon.setTongTien(rs.getBigDecimal("tongTien"));
        hoaDon.setSoTienBaoHiemChiTra(rs.getBigDecimal("soTienBaoHiemChiTra"));
        hoaDon.setSoTienBenhNhanChiTra(rs.getBigDecimal("soTienBenhNhanChiTra"));
        hoaDon.setDaThanhToan(rs.getBigDecimal("daThanhToan"));
        hoaDon.setSoTienTamUng(rs.getBigDecimal("soTienTamUng"));
        hoaDon.setSoTienGiamGia(rs.getBigDecimal("soTienGiamGia"));
        hoaDon.setChietKhauPhanTram(rs.getBigDecimal("chietKhauPhanTram"));
        hoaDon.setLyDoGiamGia(rs.getString("lyDoGiamGia"));
        hoaDon.setSoTienHoanTra(rs.getBigDecimal("soTienHoanTra"));
        hoaDon.setSoHoaDonDienTu(rs.getString("soHoaDonDienTu"));
        hoaDon.setMaTraCuuHddt(rs.getString("maTraCuuHddt"));
        hoaDon.setTrangThai(ResultSetReader.enumValue(rs, "trangThai", TrangThaiHoaDon.class, null));
        hoaDon.setGhiChu(rs.getString("ghiChu"));
        ResultSetReader.mapBaseAudit(rs, hoaDon);
        return hoaDon;
    }

    public static ChiTietHoaDon readDongChiTietHoaDon(ResultSet rs) throws SQLException {
        ChiTietHoaDon dongChiTiet = new ChiTietHoaDon();
        dongChiTiet.setId(rs.getInt("id"));
        dongChiTiet.setMaHoaDon(rs.getInt("maHoaDon"));
        dongChiTiet.setLoaiDoiTuong(rs.getString("loaiDoiTuong"));
        dongChiTiet.setMaDoiTuong(rs.getInt("maDoiTuong"));
        dongChiTiet.setMoTa(rs.getString("moTa"));
        dongChiTiet.setSoLuong(rs.getBigDecimal("soLuong"));
        dongChiTiet.setDonGia(rs.getBigDecimal("donGia"));
        dongChiTiet.setDoiTuongThanhToan(rs.getString("doiTuongThanhToan"));
        dongChiTiet.setGiaBHYT(rs.getBigDecimal("giaBHYT"));
        dongChiTiet.setTyLeHuong(rs.getInt("tyLeHuong"));
        dongChiTiet.setSoTienBHYT(rs.getBigDecimal("soTienBHYT"));
        dongChiTiet.setSoTienMienGiam(rs.getBigDecimal("soTienMienGiam"));
        dongChiTiet.setSoTienBenhNhan(rs.getBigDecimal("soTienBenhNhan"));
        ResultSetReader.mapBaseAudit(rs, dongChiTiet);
        return dongChiTiet;
    }
}

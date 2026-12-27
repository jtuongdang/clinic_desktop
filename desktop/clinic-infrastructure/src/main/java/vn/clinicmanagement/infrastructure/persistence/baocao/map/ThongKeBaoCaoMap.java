package vn.clinicmanagement.infrastructure.persistence.baocao.map;

import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.inventory.TonKho;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Locale;

public final class ThongKeBaoCaoMap {
    private ThongKeBaoCaoMap() {
    }

    public static LuotKham readDongLuotKham(ResultSet row) throws SQLException {
        LuotKham visit = new LuotKham();
        visit.setId(row.getInt("id"));
        visit.setMaBenhNhan(row.getInt("maBenhNhan"));
        int doctorId = row.getInt("maBacSi");
        if (!row.wasNull()) visit.setMaBacSi(doctorId);
        visit.setMaCoSo(row.getInt("maCoSo"));
        visit.setMaKhoa(row.getInt("maKhoa"));
        int roomId = row.getInt("maPhongKham");
        if (!row.wasNull()) visit.setMaPhongKham(roomId);
        visit.setTrangThai(readTrangThaiLuotKham(row.getString("trangThai")));
        Date visitDate = row.getDate("ngayKham");
        if (visitDate != null) visit.setNgayKham(visitDate.toLocalDate());
        Timestamp receivedAt = row.getTimestamp("thoiGianTiepNhan");
        if (receivedAt != null) visit.setThoiGianTiepNhan(receivedAt.toLocalDateTime());
        Timestamp startedAt = row.getTimestamp("thoiGianBatDauKham");
        if (startedAt != null) visit.setThoiGianBatDauKham(startedAt.toLocalDateTime());
        Timestamp completedAt = row.getTimestamp("thoiGianKetThucKham");
        if (completedAt != null) visit.setThoiGianKetThucKham(completedAt.toLocalDateTime());
        visit.setDoiTuongKham(readDoiTuongThanhToan(row.getString("doiTuongKham")));
        return visit;
    }

    public static HoaDon readDongHoaDon(ResultSet row) throws SQLException {
        HoaDon invoice = new HoaDon();
        invoice.setId(row.getInt("id"));
        invoice.setSoHoaDon(row.getString("soHoaDon"));
        invoice.setMaLuotKham(row.getInt("maLuotKham"));
        invoice.setMaBenhNhan(row.getInt("maBenhNhan"));
        invoice.setMaCoSo(row.getInt("maCoSo"));
        invoice.setNgayLap(row.getTimestamp("ngayLap").toLocalDateTime());
        invoice.setTongTien(nonNull(row.getBigDecimal("tongTien")));
        invoice.setSoTienBaoHiemChiTra(nonNull(row.getBigDecimal("soTienBaoHiemChiTra")));
        invoice.setSoTienBenhNhanChiTra(nonNull(row.getBigDecimal("soTienBenhNhanChiTra")));
        invoice.setDaThanhToan(nonNull(row.getBigDecimal("daThanhToan")));
        invoice.setSoTienGiamGia(nonNull(row.getBigDecimal("soTienGiamGia")));
        invoice.setSoTienTamUng(nonNull(row.getBigDecimal("soTienTamUng")));
        invoice.setTrangThai(readTrangThaiHoaDon(row.getString("trangThai")));
        return invoice;
    }

    public static ChiTietHoaDon readDongChiTietHoaDon(ResultSet row) throws SQLException {
        ChiTietHoaDon line = new ChiTietHoaDon();
        line.setLoaiDoiTuong(row.getString("loaiDoiTuong"));
        line.setMoTa(row.getString("moTa"));
        line.setSoLuong(row.getBigDecimal("soLuong"));
        line.setDonGia(row.getBigDecimal("donGia"));
        return line;
    }

    public static PhieuThu readDongPhieuThu(ResultSet row) throws SQLException {
        PhieuThu receipt = new PhieuThu();
        receipt.setSoTien(row.getBigDecimal("soTien"));
        String paymentMethod = row.getString("phuongThuc");
        if (paymentMethod != null) {
            try {
                receipt.setPhuongThuc(PhuongThucThanhToan.valueOf(paymentMethod.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
                receipt.setPhuongThuc(null);
            }
        } else {
            receipt.setPhuongThuc(null);
        }
        return receipt;
    }

    public static TonKho readDongTonKho(ResultSet row) throws SQLException {
        TonKho stock = new TonKho();
        stock.setId(row.getInt("id"));
        stock.setMaKho(row.getInt("maKho"));
        stock.setMaItem(row.getInt("maItem"));
        stock.setSoLo(row.getString("soLo"));
        Date expiry = row.getDate("hanSuDung");
        if (expiry != null) stock.setHanSuDung(expiry.toLocalDate());
        stock.setSoLuongTon(nonNull(row.getBigDecimal("soLuongTon")));
        stock.setGiaNhap(nonNull(row.getBigDecimal("giaNhap")));
        stock.setGiaBan(nonNull(row.getBigDecimal("giaBan")));
        return stock;
    }

    private static BigDecimal nonNull(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private static TrangThaiLuotKham readTrangThaiLuotKham(String status) {
        if (status == null || status.isBlank()) return TrangThaiLuotKham.CHO_KHAM;
        if ("HOAN_TAT".equalsIgnoreCase(status)) return TrangThaiLuotKham.HOAN_THANH;
        try {
            return TrangThaiLuotKham.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return TrangThaiLuotKham.HOAN_THANH;
        }
    }

    private static DoiTuongKham readDoiTuongThanhToan(String raw) {
        if (raw == null || raw.isBlank()) return DoiTuongKham.THU_PHI;
        try {
            return DoiTuongKham.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return DoiTuongKham.THU_PHI;
        }
    }

    private static TrangThaiHoaDon readTrangThaiHoaDon(String status) {
        if (status == null || status.isBlank()) return TrangThaiHoaDon.CHO_THANH_TOAN;
        try {
            return TrangThaiHoaDon.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return TrangThaiHoaDon.DA_THANH_TOAN;
        }
    }
}

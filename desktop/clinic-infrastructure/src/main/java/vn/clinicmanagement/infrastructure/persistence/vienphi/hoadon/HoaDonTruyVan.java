package vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon;

import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.map.HoaDonMap;
import vn.clinicmanagement.infrastructure.persistence.jdbc.JdbcExecutor;
import vn.clinicmanagement.infrastructure.persistence.jdbc.JdbcExecutor.RowMapper;
import vn.clinicmanagement.infrastructure.persistence.jdbc.JdbcExecutor.SqlBinder;

import java.util.List;
import java.util.Optional;

final class HoaDonTruyVan {
    private static final String CAC_COT_HOA_DON = "SELECT id, soHoaDon, maLuotKham, maBenhNhan, maCoSo, ngayLap, "
            + "tongTien, soTienBaoHiemChiTra, soTienBenhNhanChiTra, daThanhToan, soTienTamUng, soTienGiamGia, "
            + "chietKhauPhanTram, lyDoGiamGia, soTienHoanTra, soHoaDonDienTu, maTraCuuHddt, trangThai, ghiChu, "
            + "version, createdAt, createdBy, updatedAt, updatedBy, isDeleted, deletedAt, deletedBy FROM HoaDon";
    private static final String CAC_COT_DONG_CHI_TIET = "SELECT id, maHoaDon, loaiDoiTuong, maDoiTuong, moTa, soLuong, donGia, "
            + "doiTuongThanhToan, giaBHYT, tyLeHuong, soTienBHYT, soTienMienGiam, soTienBenhNhan, "
            + "version, createdAt, createdBy, updatedAt, updatedBy, isDeleted, deletedAt, deletedBy "
            + "FROM ChiTietHoaDon";

    private final JdbcConnectionProvider connections;

    HoaDonTruyVan(JdbcConnectionProvider connections) {
        this.connections = connections;
    }

    Optional<HoaDon> findTheoId(int id) {
        return queryOne(CAC_COT_HOA_DON + " WHERE id=? AND isDeleted=0", ps -> ps.setInt(1, id));
    }

    Optional<HoaDon> findTheoSoHoaDon(String soHoaDon) {
        if (soHoaDon == null || soHoaDon.isBlank()) return Optional.empty();
        return queryOne(CAC_COT_HOA_DON + " WHERE soHoaDon=? AND isDeleted=0",
                ps -> ps.setString(1, soHoaDon.trim()));
    }

    Optional<HoaDon> getHoaDonTheoLuotKham(int maLuotKham) {
        if (maLuotKham <= 0) return Optional.empty();
        return queryOne(CAC_COT_HOA_DON + " WHERE maLuotKham=? AND isDeleted=0 ORDER BY id DESC",
                ps -> ps.setInt(1, maLuotKham));
    }

    List<HoaDon> getHoaDonTheoBenhNhan(int maBenhNhan) {
        if (maBenhNhan <= 0) return List.of();
        return queryMany(CAC_COT_HOA_DON + " WHERE maBenhNhan=? AND isDeleted=0 ORDER BY ngayLap DESC, id DESC",
                ps -> ps.setInt(1, maBenhNhan));
    }

    List<HoaDon> getTatCa() {
        return queryMany(CAC_COT_HOA_DON + " WHERE isDeleted=0 ORDER BY id DESC", ps -> {});
    }

    int countActive() {
        List<Integer> counts = query("SELECT COUNT(*) FROM HoaDon WHERE isDeleted=0", ps -> {}, rs -> rs.getInt(1));
        return counts.isEmpty() ? 0 : counts.get(0);
    }

    List<HoaDon> getPage(int offset, int limit) {
        return queryMany(
                CAC_COT_HOA_DON + " WHERE isDeleted=0 ORDER BY id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY",
                ps -> {
                    ps.setInt(1, Math.max(0, offset));
                    ps.setInt(2, Math.max(1, limit));
                });
    }

    private Optional<HoaDon> queryOne(String sql, SqlBinder binder) {
        return queryMany(sql, binder).stream().findFirst();
    }

    private List<HoaDon> queryMany(String sql, SqlBinder binder) {
        List<HoaDon> cacHoaDon = query(sql, binder, HoaDonMap::readDongHoaDon);
        for (HoaDon hoaDon : cacHoaDon) {
            List<ChiTietHoaDon> cacDongChiTiet = findDongHoaDon(CAC_COT_DONG_CHI_TIET + " WHERE maHoaDon=? AND isDeleted=0 ORDER BY id",
                    ps -> ps.setInt(1, hoaDon.getId()));
            hoaDon.setChiTietHoaDons(cacDongChiTiet);
            cacDongChiTiet.forEach(line -> line.setHoaDon(hoaDon));
        }
        return cacHoaDon;
    }

    private List<ChiTietHoaDon> findDongHoaDon(String sql, SqlBinder binder) {
        return query(sql, binder, HoaDonMap::readDongChiTietHoaDon);
    }

    private <T> List<T> query(String sql, SqlBinder binder, RowMapper<T> mapper) {
        return JdbcExecutor.queryList(connections, sql, binder, mapper,
                "Không thể lưu hoặc truy vấn dữ liệu hóa đơn.");
    }

    int getMucHuongTheoThe(int patientId, java.time.LocalDate date) {
        String sql = "SELECT MAX(CASE WHEN mienCungChiTra=1 AND (ngayMienCungChiTra IS NULL OR ngayMienCungChiTra<=?) THEN 100 ELSE mucHuong END) "
                + "FROM dbo.BaoHiem WHERE maBenhNhan=? AND isDeleted=0 AND ISNULL(loaiBaoHiem,'BHYT')='BHYT' AND mucHuong>0 AND (ngayBatDau IS NULL OR ngayBatDau<=?) AND ngayHetHan>=?";
        java.sql.Date ngay = java.sql.Date.valueOf(date == null ? java.time.LocalDate.now() : date);
        try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setDate(1, ngay); ps.setInt(2, patientId); ps.setDate(3, ngay); ps.setDate(4, ngay);
            try (var rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : 0; }
        } catch (java.sql.SQLException ex) {
            throw new IllegalStateException("Không đọc được mức hưởng BHYT.", ex);
        }
    }
}

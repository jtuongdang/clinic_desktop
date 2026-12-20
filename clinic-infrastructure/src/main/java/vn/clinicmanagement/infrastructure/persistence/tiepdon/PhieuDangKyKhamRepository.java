package vn.clinicmanagement.infrastructure.persistence.tiepdon;

import vn.clinicmanagement.application.reception.interfaces.IPhieuDangKyKhamRepository;
import vn.clinicmanagement.application.reception.print.PhieuDangKyKhamDTO;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import java.sql.*;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Đọc phiếu trực tiếp bằng JDBC, giới hạn cơ sở/khoa trong chính câu truy vấn. */
public final class PhieuDangKyKhamRepository implements IPhieuDangKyKhamRepository {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    public PhieuDangKyKhamRepository(JdbcConnectionProvider connections) { this.nguonKetNoiThanhVien = connections; }
    static final String SQL = "SELECT l.id, p.maBenhNhanFormat, c.tenCoSo, c.diaChi facilityAddress, c.dienThoai, "
            + "p.ho + N' ' + p.ten patientName, p.ngaySinh, p.gioiTinh, "
            + "CONCAT(NULLIF(p.soNhaThonPho,''), CASE WHEN NULLIF(p.soNhaThonPho,'') IS NOT NULL AND NULLIF(p.diaChi,'') IS NOT NULL THEN N', ' ELSE N'' END, p.diaChi) patientAddress, "
            + "r.tenPhong, l.thoiGianTiepNhan, g.tenDichVu snapshotName, d.tenDichVu catalogName, g.soLuong, g.donGia, "
            + "paid.ngayThu, paid.collectorName FROM LuotKham l "
            + "INNER JOIN BenhNhan p ON p.id=l.maBenhNhan AND p.isDeleted=0 "
            + "INNER JOIN CoSo c ON c.id=l.maCoSo AND c.isDeleted=0 "
            + "LEFT JOIN PhongKham r ON r.id=l.maPhongKham "
            + "LEFT JOIN DangKyKhamGia g ON g.maLuotKham=l.id "
            + "LEFT JOIN DanhMucDichVu d ON d.id=l.maDichVuKham "
            + "OUTER APPLY (SELECT TOP 1 pt.ngayThu, nv.ho + N' ' + nv.ten collectorName "
            + "FROM HoaDon h INNER JOIN PhieuThu pt ON pt.maHoaDon=h.id AND pt.isDeleted=0 "
            + "LEFT JOIN NhanVien nv ON nv.id=pt.nguoiThu "
            + "WHERE h.maLuotKham=l.id AND h.maBenhNhan=l.maBenhNhan AND h.maCoSo=l.maCoSo AND h.isDeleted=0 AND pt.soTien>0 "
            + "ORDER BY pt.ngayThu DESC, pt.id DESC) paid "
            + "WHERE l.id=? AND l.maCoSo=? AND l.maKhoa=? AND l.isDeleted=0";
    @Override public Optional<PhieuDangKyKhamDTO> getPhieuDangKyKhamTheoLuotKham(int visitId, int facilityId, int departmentId) {
        return findPhieuDangKyKham(SQL, ps -> {
            ps.setInt(1, visitId); ps.setInt(2, facilityId); ps.setInt(3, departmentId);
        });
    }

    @Override public Optional<PhieuDangKyKhamDTO> getPhieuDangKyKhamTheoLuotKhamTaiCoSo(int visitId, int facilityId) {
        String sqlCoSo = SQL.replace("WHERE l.id=? AND l.maCoSo=? AND l.maKhoa=? AND l.isDeleted=0",
                "WHERE l.id=? AND l.maCoSo=? AND l.isDeleted=0");
        return findPhieuDangKyKham(sqlCoSo, ps -> {
            ps.setInt(1, visitId); ps.setInt(2, facilityId);
        });
    }

    @FunctionalInterface private interface SlipBinder { void bind(PreparedStatement ps) throws SQLException; }

    private Optional<PhieuDangKyKhamDTO> findPhieuDangKyKham(String sql, SlipBinder binder) {
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            binder.bind(lenhTruyVan);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) return Optional.empty();
                List<PhieuDangKyKhamDTO.DongDichVu> cacDongChiTiet = new ArrayList<>();
                String ten2 = ketQuaTruyVan.getString("snapshotName");
                if (ten2 == null) ten2 = ketQuaTruyVan.getString("catalogName");
                if (ten2 != null) cacDongChiTiet.add(new PhieuDangKyKhamDTO.DongDichVu(ten2,
                        ketQuaTruyVan.getBigDecimal("soLuong") == null ? BigDecimal.ONE : ketQuaTruyVan.getBigDecimal("soLuong"), ketQuaTruyVan.getBigDecimal("donGia")));
                java.sql.Date sinh = ketQuaTruyVan.getDate("ngaySinh");
                return Optional.of(new PhieuDangKyKhamDTO(ketQuaTruyVan.getInt("id"), ketQuaTruyVan.getString("maBenhNhanFormat"),
                        ketQuaTruyVan.getString("tenCoSo"), ketQuaTruyVan.getString("facilityAddress"), ketQuaTruyVan.getString("dienThoai"),
                        ketQuaTruyVan.getString("patientName"), sinh == null ? null : sinh.toLocalDate(),
                        switch (Objects.toString(ketQuaTruyVan.getString("gioiTinh"), "")) { case "M" -> "Nam"; case "F" -> "Nữ"; case "O" -> "Khác"; default -> ""; },
                        ketQuaTruyVan.getString("patientAddress"), ketQuaTruyVan.getString("tenPhong"), dateTime(ketQuaTruyVan, "thoiGianTiepNhan"),
                        dateTime(ketQuaTruyVan, "ngayThu"), ketQuaTruyVan.getString("collectorName"), cacDongChiTiet));
            }
        } catch (SQLException error) { throw new IllegalStateException("Không thể đọc phiếu đăng ký khám.", error); }
    }
    private static LocalDateTime dateTime(ResultSet rs, String field) throws SQLException {
        Timestamp giaTri = rs.getTimestamp(field); return giaTri == null ? null : giaTri.toLocalDateTime();
    }
}

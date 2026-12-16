package vn.clinicmanagement.infrastructure.persistence.inventory;

import vn.clinicmanagement.domain.common.enums.LoaiXuatKho;
import vn.clinicmanagement.domain.common.enums.TrangThaiPhieuNhap;
import vn.clinicmanagement.domain.common.enums.TrangThaiXuatNoiBo;
import vn.clinicmanagement.domain.inventory.ChiTietNhapKho;
import vn.clinicmanagement.domain.inventory.ChiTietXuatKho;
import vn.clinicmanagement.domain.inventory.PhieuNhapKho;
import vn.clinicmanagement.domain.inventory.PhieuXuatKho;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Lưu và tải chứng từ Phiếu nhập kho và Phiếu xuất kho. */
final class PhieuKhoChungTuJdbc {
    private final JdbcConnectionProvider connections;
    private final Runnable onChange;

    PhieuKhoChungTuJdbc(JdbcConnectionProvider connections, Runnable onChange) {
        this.connections = connections;
        this.onChange = onChange;
    }

    PhieuNhapKho savePhieuNhapKho(PhieuNhapKho p) {
        if (p == null) return null;
        try (var lease = connections.acquire()) {
            LocalDateTime ngayNhap = p.getNgayNhap() != null ? p.getNgayNhap() : LocalDateTime.now();
            String trangThai = p.getTrangThai() != null ? p.getTrangThai().name() : TrangThaiPhieuNhap.TAM.name();
            BigDecimal tongTien = p.getTongTien() != null ? p.getTongTien() : BigDecimal.ZERO;
            if (p.getId() == null || p.getId() <= 0) {
                String sql = "INSERT INTO PhieuNhapKho (soPhieuNhap, maKho, maNhaCungCap, ngayNhap, tongTien, trangThai, ghiChu, createdBy) "
                        + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = lease.connection().prepareStatement(sql)) {
                    ps.setString(1, p.getSoPhieuNhap());
                    ps.setInt(2, p.getMaKho());
                    ps.setInt(3, p.getMaNhaCungCap());
                    ps.setTimestamp(4, Timestamp.valueOf(ngayNhap));
                    ps.setBigDecimal(5, tongTien);
                    ps.setString(6, trangThai);
                    ps.setString(7, p.getGhiChu());
                    ps.setObject(8, p.getCreatedBy(), Types.INTEGER);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) p.setId(rs.getInt(1));
                    }
                }
            } else {
                String sql = "UPDATE PhieuNhapKho SET maKho=?, maNhaCungCap=?, ngayNhap=?, tongTien=?, trangThai=?, ghiChu=?, "
                        + "updatedAt=SYSDATETIME(), updatedBy=?, version=version+1 WHERE id=? AND isDeleted=0";
                try (PreparedStatement ps = lease.connection().prepareStatement(sql)) {
                    ps.setInt(1, p.getMaKho());
                    ps.setInt(2, p.getMaNhaCungCap());
                    ps.setTimestamp(3, Timestamp.valueOf(ngayNhap));
                    ps.setBigDecimal(4, tongTien);
                    ps.setString(5, trangThai);
                    ps.setString(6, p.getGhiChu());
                    ps.setObject(7, p.getUpdatedBy(), Types.INTEGER);
                    ps.setInt(8, p.getId());
                    ps.executeUpdate();
                }
                try (PreparedStatement del = lease.connection().prepareStatement("DELETE FROM ChiTietNhapKho WHERE maPhieuNhap = ?")) {
                    del.setInt(1, p.getId());
                    del.executeUpdate();
                }
            }
            if (p.getId() != null && p.getChiTiets() != null && !p.getChiTiets().isEmpty()) {
                String lineSql = "INSERT INTO ChiTietNhapKho (maPhieuNhap, maItem, soLo, hanSuDung, soLuong, giaNhap, giaBan, createdBy) "
                        + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement lps = lease.connection().prepareStatement(lineSql)) {
                    for (ChiTietNhapKho ct : p.getChiTiets()) {
                        if (ct == null) continue;
                        ct.setMaPhieuNhap(p.getId());
                        lps.setInt(1, p.getId());
                        lps.setInt(2, ct.getMaItem());
                        lps.setString(3, ct.getSoLo());
                        lps.setDate(4, ct.getHanSuDung() != null ? Date.valueOf(ct.getHanSuDung()) : null);
                        lps.setBigDecimal(5, ct.getSoLuong() != null ? ct.getSoLuong() : BigDecimal.ZERO);
                        lps.setBigDecimal(6, ct.getGiaNhap() != null ? ct.getGiaNhap() : BigDecimal.ZERO);
                        lps.setBigDecimal(7, ct.getGiaBan() != null ? ct.getGiaBan() : BigDecimal.ZERO);
                        lps.setObject(8, ct.getCreatedBy() != null ? ct.getCreatedBy() : p.getCreatedBy(), Types.INTEGER);
                        try (ResultSet lrs = lps.executeQuery()) {
                            if (lrs.next()) ct.setId(lrs.getInt(1));
                        }
                    }
                }
            }
            onChange.run();
            return p;
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu phiếu nhập kho.", ex);
        }
    }

    Optional<PhieuNhapKho> getPhieuNhapKhoById(int id) {
        if (id <= 0) return Optional.empty();
        String sql = "SELECT id, soPhieuNhap, maKho, maNhaCungCap, ngayNhap, tongTien, trangThai, ghiChu, createdBy "
                + "FROM PhieuNhapKho WHERE id = ? AND isDeleted = 0";
        try (var lease = connections.acquire();
             PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                PhieuNhapKho p = new PhieuNhapKho();
                p.setId(rs.getInt("id"));
                p.setSoPhieuNhap(rs.getString("soPhieuNhap"));
                p.setMaKho(rs.getInt("maKho"));
                p.setMaNhaCungCap(rs.getInt("maNhaCungCap"));
                Timestamp ngay = rs.getTimestamp("ngayNhap");
                if (ngay != null) p.setNgayNhap(ngay.toLocalDateTime());
                p.setTongTien(rs.getBigDecimal("tongTien"));
                p.setTrangThai(mapTrangThaiPhieuNhap(rs.getString("trangThai")));
                p.setGhiChu(rs.getString("ghiChu"));
                p.setCreatedBy((Integer) rs.getObject("createdBy"));
                String lineSql = "SELECT id, maPhieuNhap, maItem, soLo, hanSuDung, soLuong, giaNhap, giaBan "
                        + "FROM ChiTietNhapKho WHERE maPhieuNhap = ? AND isDeleted = 0 ORDER BY id";
                try (PreparedStatement lps = lease.connection().prepareStatement(lineSql)) {
                    lps.setInt(1, id);
                    try (ResultSet lrs = lps.executeQuery()) {
                        List<ChiTietNhapKho> lines = new ArrayList<>();
                        while (lrs.next()) {
                            ChiTietNhapKho ct = new ChiTietNhapKho();
                            ct.setId(lrs.getInt("id"));
                            ct.setMaPhieuNhap(lrs.getInt("maPhieuNhap"));
                            ct.setMaItem(lrs.getInt("maItem"));
                            ct.setSoLo(lrs.getString("soLo"));
                            Date hsd = lrs.getDate("hanSuDung");
                            if (hsd != null) ct.setHanSuDung(hsd.toLocalDate());
                            ct.setSoLuong(lrs.getBigDecimal("soLuong"));
                            ct.setGiaNhap(lrs.getBigDecimal("giaNhap"));
                            ct.setGiaBan(lrs.getBigDecimal("giaBan"));
                            lines.add(ct);
                        }
                        p.setChiTiets(lines);
                    }
                }
                return Optional.of(p);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải phiếu nhập kho #" + id, ex);
        }
    }

    PhieuXuatKho savePhieuXuatKho(PhieuXuatKho p) {
        if (p == null) return null;
        try (var lease = connections.acquire()) {
            LocalDateTime ngayXuat = p.getNgayXuat() != null ? p.getNgayXuat() : LocalDateTime.now();
            String loaiXuat = p.getLoaiXuat() != null ? p.getLoaiXuat().name() : LoaiXuatKho.BAN_THUOC.name();
            String trangThaiNoiBo = p.getMaDonThuoc() != null
                    ? "DA_XUAT"
                    : (p.getTrangThaiNoiBo() != null ? p.getTrangThaiNoiBo().name() : "DA_XUAT");
            BigDecimal tongTien = p.getTongTien() != null ? p.getTongTien() : BigDecimal.ZERO;
            String sql = "INSERT INTO PhieuXuatKho (soPhieuXuat, maKhoXuat, loaiXuat, maDonThuoc, maKhoNhan, ngayXuat, tongTien, trangThaiNoiBo, ghiChu, createdBy) "
                    + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = lease.connection().prepareStatement(sql)) {
                ps.setString(1, p.getSoPhieuXuat());
                ps.setInt(2, p.getMaKhoXuat());
                ps.setString(3, loaiXuat);
                ps.setObject(4, p.getMaDonThuoc(), Types.INTEGER);
                ps.setObject(5, p.getMaKhoNhan(), Types.INTEGER);
                ps.setTimestamp(6, Timestamp.valueOf(ngayXuat));
                ps.setBigDecimal(7, tongTien);
                ps.setString(8, trangThaiNoiBo);
                ps.setString(9, p.getGhiChu());
                ps.setObject(10, p.getCreatedBy(), Types.INTEGER);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) p.setId(rs.getInt(1));
                }
            }
            if (p.getId() != null && p.getChiTiets() != null && !p.getChiTiets().isEmpty()) {
                String lineSql = "INSERT INTO ChiTietXuatKho (maPhieuXuat, maItem, maTonKho, soLuong, donGia, createdBy) "
                        + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?)";
                String txSql = "INSERT INTO InventoryTransaction (maKho, maItem, maTonKho, loaiGiaoDich, soLuongThayDoi, "
                        + "tonTruocKhiThayDoi, tonSauKhiThayDoi, maChungTu, createdBy) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                String balSql = "SELECT soLuongTon FROM TonKho WHERE id = ?";
                try (PreparedStatement lps = lease.connection().prepareStatement(lineSql);
                     PreparedStatement tps = lease.connection().prepareStatement(txSql);
                     PreparedStatement bps = lease.connection().prepareStatement(balSql)) {
                    for (ChiTietXuatKho ct : p.getChiTiets()) {
                        if (ct == null) continue;
                        ct.setMaPhieuXuat(p.getId());
                        BigDecimal qty = ct.getSoLuong() != null ? ct.getSoLuong() : BigDecimal.ZERO;
                        lps.setInt(1, p.getId());
                        lps.setInt(2, ct.getMaItem());
                        lps.setInt(3, ct.getMaTonKho());
                        lps.setBigDecimal(4, qty);
                        lps.setBigDecimal(5, ct.getDonGia() != null ? ct.getDonGia() : BigDecimal.ZERO);
                        lps.setObject(6, ct.getCreatedBy() != null ? ct.getCreatedBy() : p.getCreatedBy(), Types.INTEGER);
                        try (ResultSet lrs = lps.executeQuery()) {
                            if (lrs.next()) ct.setId(lrs.getInt(1));
                        }
                        if (ct.getMaTonKho() > 0 && qty.signum() > 0) {
                            BigDecimal after = BigDecimal.ZERO;
                            bps.setInt(1, ct.getMaTonKho());
                            try (ResultSet brs = bps.executeQuery()) {
                                if (brs.next() && brs.getBigDecimal(1) != null) after = brs.getBigDecimal(1);
                            }
                            tps.setInt(1, p.getMaKhoXuat());
                            tps.setInt(2, ct.getMaItem());
                            tps.setInt(3, ct.getMaTonKho());
                            tps.setString(4, p.getMaDonThuoc() != null ? "XUAT_DON_THUOC" : loaiXuat);
                            tps.setBigDecimal(5, qty.negate());
                            tps.setBigDecimal(6, after.add(qty));
                            tps.setBigDecimal(7, after);
                            tps.setString(8, p.getSoPhieuXuat());
                            tps.setObject(9, p.getCreatedBy(), Types.INTEGER);
                            tps.executeUpdate();
                        }
                    }
                }
            }
            onChange.run();
            return p;
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể lưu phiếu xuất kho.", ex);
        }
    }

    Optional<PhieuXuatKho> getPhieuXuatKhoById(int id) {
        if (id <= 0) return Optional.empty();
        String sql = "SELECT id, soPhieuXuat, maKhoXuat, loaiXuat, maDonThuoc, maKhoNhan, ngayXuat, tongTien, trangThaiNoiBo, ghiChu "
                + "FROM PhieuXuatKho WHERE id = ? AND isDeleted = 0";
        try (var lease = connections.acquire();
             PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                PhieuXuatKho p = new PhieuXuatKho();
                p.setId(rs.getInt("id"));
                p.setSoPhieuXuat(rs.getString("soPhieuXuat"));
                p.setMaKhoXuat(rs.getInt("maKhoXuat"));
                p.setLoaiXuat(mapLoaiXuat(rs.getString("loaiXuat")));
                p.setMaDonThuoc((Integer) rs.getObject("maDonThuoc"));
                p.setMaKhoNhan((Integer) rs.getObject("maKhoNhan"));
                Timestamp ngay = rs.getTimestamp("ngayXuat");
                if (ngay != null) p.setNgayXuat(ngay.toLocalDateTime());
                p.setTongTien(rs.getBigDecimal("tongTien"));
                p.setTrangThaiNoiBo(mapTrangThaiXuat(rs.getString("trangThaiNoiBo")));
                p.setGhiChu(rs.getString("ghiChu"));
                String lineSql = "SELECT id, maPhieuXuat, maItem, maTonKho, soLuong, donGia "
                        + "FROM ChiTietXuatKho WHERE maPhieuXuat = ? AND isDeleted = 0 ORDER BY id";
                try (PreparedStatement lps = lease.connection().prepareStatement(lineSql)) {
                    lps.setInt(1, id);
                    try (ResultSet lrs = lps.executeQuery()) {
                        List<ChiTietXuatKho> lines = new ArrayList<>();
                        while (lrs.next()) {
                            ChiTietXuatKho ct = new ChiTietXuatKho();
                            ct.setId(lrs.getInt("id"));
                            ct.setMaPhieuXuat(lrs.getInt("maPhieuXuat"));
                            ct.setMaItem(lrs.getInt("maItem"));
                            ct.setMaTonKho(lrs.getInt("maTonKho"));
                            ct.setSoLuong(lrs.getBigDecimal("soLuong"));
                            ct.setDonGia(lrs.getBigDecimal("donGia"));
                            lines.add(ct);
                        }
                        p.setChiTiets(lines);
                    }
                }
                return Optional.of(p);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải phiếu xuất kho #" + id, ex);
        }
    }

    private static TrangThaiPhieuNhap mapTrangThaiPhieuNhap(String raw) {
        if (raw == null) return TrangThaiPhieuNhap.TAM;
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "CHO_DUYET" -> TrangThaiPhieuNhap.CHO_DUYET;
            case "DA_NHAP", "HOAN_THANH" -> TrangThaiPhieuNhap.DA_NHAP;
            case "DA_HUY" -> TrangThaiPhieuNhap.DA_HUY;
            default -> TrangThaiPhieuNhap.TAM;
        };
    }

    private static LoaiXuatKho mapLoaiXuat(String raw) {
        if (raw == null) return LoaiXuatKho.BAN_THUOC;
        try { return LoaiXuatKho.valueOf(raw.trim().toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException ex) { return LoaiXuatKho.BAN_THUOC; }
    }

    private static TrangThaiXuatNoiBo mapTrangThaiXuat(String raw) {
        if (raw == null) return TrangThaiXuatNoiBo.CHO_DUYET;
        try { return TrangThaiXuatNoiBo.valueOf(raw.trim().toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException ex) { return TrangThaiXuatNoiBo.DA_DUYET; }
    }
}

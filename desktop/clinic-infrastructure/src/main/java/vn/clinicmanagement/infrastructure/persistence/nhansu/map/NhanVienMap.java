package vn.clinicmanagement.infrastructure.persistence.nhansu.map;

import vn.clinicmanagement.application.auth.interfaces.INhanVienGioiHanDangNhapRepository;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.common.enums.GioiTinh;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.ITieuChiLoc;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.JdbcExecutor;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Locale;

import vn.clinicmanagement.infrastructure.persistence.nhansu.*;

public final class NhanVienMap {
    private NhanVienMap() {}

    public static NhanVien readDongNhanVien(ResultSet rs) throws SQLException {
            NhanVien nhanVien = new NhanVien();
            nhanVien.setId(rs.getInt("id"));
            nhanVien.setMaNhanVien(rs.getString("maNhanVien"));
            nhanVien.setHo(rs.getString("ho"));
            nhanVien.setTen(rs.getString("ten"));
            nhanVien.setSoDienThoai(rs.getString("soDienThoai"));
            nhanVien.setEmail(rs.getString("email"));
            nhanVien.setDiaChi(rs.getString("diaChi"));
            String gioiTinh2 = rs.getString("gioiTinh");
            if (gioiTinh2 != null) {
                try { nhanVien.setGioiTinh(GioiTinh.valueOf(gioiTinh2.trim().toUpperCase(Locale.ROOT))); }
                catch (IllegalArgumentException ignored) { nhanVien.setGioiTinh(GioiTinh.O); }
            }
            nhanVien.setNgaySinh(localDate(rs, "ngaySinh"));
            nhanVien.setMaChucVu((Integer) rs.getObject("maChucVu"));
            nhanVien.setUsername(rs.getString("username"));
            nhanVien.setPasswordHash(rs.getString("passwordHash"));
            nhanVien.setHoatDong(rs.getBoolean("hoatDong"));
            nhanVien.setDangNhapCuoi(localDateTime(rs, "dangNhapCuoi"));
            nhanVien.setChungChiHanhNghe(rs.getString("chungChiHanhNghe"));
            nhanVien.setNgayVaoLam(localDate(rs, "ngayVaoLam"));
            nhanVien.setNgayNghiViec(localDate(rs, "ngayNghiViec"));
            nhanVien.setLyDoNghiViec(rs.getString("lyDoNghiViec"));
            nhanVien.setLuongCoBan(zeroIfNull(rs.getBigDecimal("luongCoBan")));
            nhanVien.setHeSoLuong(zeroIfNull(rs.getBigDecimal("heSoLuong")));
            nhanVien.setPhuCap(zeroIfNull(rs.getBigDecimal("phuCap")));
            nhanVien.setVersion(rs.getLong("version"));
            nhanVien.setCreatedAt(localDateTime(rs, "createdAt"));
            nhanVien.setCreatedBy((Integer) rs.getObject("createdBy"));
            nhanVien.setUpdatedAt(localDateTime(rs, "updatedAt"));
            nhanVien.setUpdatedBy((Integer) rs.getObject("updatedBy"));
            nhanVien.setDeleted(rs.getBoolean("isDeleted"));
            nhanVien.setDeletedAt(localDateTime(rs, "deletedAt"));
            nhanVien.setDeletedBy((Integer) rs.getObject("deletedBy"));
            return nhanVien;
        }

    public static LocalDate localDate(ResultSet rs, String column) throws SQLException {
            java.sql.Date giaTri = rs.getDate(column);
            return giaTri == null ? null : giaTri.toLocalDate();
        }

    public static LocalDateTime localDateTime(ResultSet rs, String column) throws SQLException {
            Timestamp giaTri = rs.getTimestamp(column);
            return giaTri == null ? null : giaTri.toLocalDateTime();
        }

    public static BigDecimal zeroIfNull(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }
}

package vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.map;

import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.PhieuHoanTra;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.TrangThaiCongNo;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.JdbcExecutor;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.*;

public final class SoThuHoanCongNoMap {
    private SoThuHoanCongNoMap() {}

    public static PhieuThu readDongPhieuThu(ResultSet rs) throws SQLException {
            PhieuThu r = new PhieuThu();
            r.setId(rs.getInt("id"));
            r.setMaHoaDon(rs.getInt("maHoaDon"));
            r.setSoTien(rs.getBigDecimal("soTien"));
            r.setNgayThu(ResultSetReader.localDateTime(rs, "ngayThu"));
            r.setPhuongThuc(ResultSetReader.enumValue(rs, "phuongThuc", PhuongThucThanhToan.class, null));
            r.setNguoiThu(rs.getInt("nguoiThu"));
            r.setGhiChu(rs.getString("ghiChu"));
            String req = rs.getString("requestId");
            if (req != null) r.setRequestId(UUID.fromString(req));
            ResultSetReader.mapBaseAudit(rs, r);
            return r;
        }

    public static PhieuHoanTra readDongPhieuHoanTra(ResultSet rs) throws SQLException {
            PhieuHoanTra r = new PhieuHoanTra();
            r.setId(rs.getInt("id"));
            r.setMaHoaDon(rs.getInt("maHoaDon"));
            r.setSoTien(rs.getBigDecimal("soTien"));
            r.setNgayHoan(ResultSetReader.localDateTime(rs, "ngayHoan"));
            r.setPhuongThuc(ResultSetReader.enumValue(rs, "phuongThuc", PhuongThucThanhToan.class, null));
            r.setNguoiHoan(rs.getInt("nguoiHoan"));
            r.setLyDo(rs.getString("lyDo"));
            String req = rs.getString("requestId");
            if (req != null) r.setRequestId(UUID.fromString(req));
            ResultSetReader.mapBaseAudit(rs, r);
            return r;
        }

    public static CongNoBenhNhan readDongCongNo(ResultSet rs) throws SQLException {
            CongNoBenhNhan d = new CongNoBenhNhan();
            d.setId(rs.getInt("id"));
            d.setMaHoaDon(rs.getInt("maHoaDon"));
            d.setMaBenhNhan(rs.getInt("maBenhNhan"));
            d.setSoTienNo(rs.getBigDecimal("soTienNo"));
            d.setSoTienDaTra(rs.getBigDecimal("soTienDaTra"));
            d.setHanThanhToan(ResultSetReader.localDate(rs, "hanThanhToan"));
            d.setTrangThai(ResultSetReader.enumValue(rs, "trangThai", TrangThaiCongNo.class, null));
            ResultSetReader.mapBaseAudit(rs, d);
            return d;
        }
}

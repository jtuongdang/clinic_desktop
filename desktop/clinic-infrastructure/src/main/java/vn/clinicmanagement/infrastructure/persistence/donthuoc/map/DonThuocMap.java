package vn.clinicmanagement.infrastructure.persistence.donthuoc.map;

import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.prescription.ChiTietDonThuoc;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.domain.repositories.IDonThuocRepository;
import vn.clinicmanagement.domain.repositories.ITieuChiLoc;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.JdbcExecutor;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import vn.clinicmanagement.infrastructure.persistence.donthuoc.*;

public final class DonThuocMap {
    private DonThuocMap() {}

    public static DonThuoc readThongTinChungDonThuoc(ResultSet rs) throws SQLException {
            DonThuoc rx = new DonThuoc();
            rx.setId(rs.getInt("id"));
            rx.setMaLuotKham(rs.getInt("maLuotKham"));
            rx.setMaBacSi(rs.getInt("maBacSi"));
            rx.setMaCoSo(rs.getInt("maCoSo"));
            rx.setMaKhoXuat((Integer) rs.getObject("maKhoXuat"));
            Timestamp ngayKe = rs.getTimestamp("ngayKe");
            if (ngayKe != null) rx.setNgayKe(ngayKe.toLocalDateTime());
            String trangThaiChuoi = rs.getString("trangThai");
            if (trangThaiChuoi != null && !trangThaiChuoi.isBlank()) {
                try {
                    rx.setTrangThai(TrangThaiDonThuoc.valueOf(trangThaiChuoi.trim().toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException ignored) {
                    rx.setTrangThai(TrangThaiDonThuoc.TAM);
                }
            }
            rx.setGhiChu(rs.getString("ghiChu"));
            rx.setLoiDanDonThuoc(rs.getString("loiDanDonThuoc"));
            rx.setNgayCapThuoc(ResultSetReader.localDateTime(rs, "ngayCapThuoc"));
            rx.setMaNguoiCapThuoc((Integer) rs.getObject("maNguoiCapThuoc"));
            rx.setVersion(rs.getLong("version"));
            rx.setCreatedAt(ResultSetReader.localDateTime(rs, "createdAt"));
            rx.setCreatedBy((Integer) rs.getObject("createdBy"));
            rx.setUpdatedAt(ResultSetReader.localDateTime(rs, "updatedAt"));
            rx.setUpdatedBy((Integer) rs.getObject("updatedBy"));
            return rx;
        }
}

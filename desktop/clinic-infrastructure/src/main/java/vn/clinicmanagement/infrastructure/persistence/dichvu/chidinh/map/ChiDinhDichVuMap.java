package vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.map;

import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.map.DanhMucDichVuMap;
import vn.clinicmanagement.infrastructure.persistence.dichvu.DichVuCauHinhRepository;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.repositories.ITieuChiLoc;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiTietKetQuaXetNghiem;
import vn.clinicmanagement.domain.service.DanhMucDichVu;
import vn.clinicmanagement.domain.service.ThietLapThucHienDichVu;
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

import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.*;

public final class ChiDinhDichVuMap {
    private ChiDinhDichVuMap() {}

    public static ChiDinhDichVu readDongChiDinhDichVu(ResultSet rs) throws SQLException {
            ChiDinhDichVu chiDinh2 = new ChiDinhDichVu();
            chiDinh2.setId(rs.getInt("id"));
            chiDinh2.setMaLuotKham(rs.getInt("maLuotKham"));
            chiDinh2.setMaDichVu(rs.getInt("maDichVu"));
            chiDinh2.setMaBacSiChiDinh(rs.getInt("maBacSiChiDinh"));
            chiDinh2.setMaPhongThucHien((Integer) rs.getObject("maPhongThucHien"));
            chiDinh2.setBacSiThucHien((Integer) rs.getObject("bacSiThucHien"));
            chiDinh2.setSoLuong(rs.getBigDecimal("soLuong") != null ? rs.getBigDecimal("soLuong") : BigDecimal.ONE);
            chiDinh2.setDonGia(rs.getBigDecimal("donGia") != null ? rs.getBigDecimal("donGia") : BigDecimal.ZERO);
            String trangThaiChuoi = rs.getString("trangThai");
            if (trangThaiChuoi != null && !trangThaiChuoi.isBlank()) {
                try {
                    chiDinh2.setTrangThai(TrangThaiChiDinhDichVu.valueOf(trangThaiChuoi.trim().toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException ignored) {
                    chiDinh2.setTrangThai(TrangThaiChiDinhDichVu.DA_CHI_DINH);
                }
            }
            chiDinh2.setKetQua(rs.getString("ketQua"));
            chiDinh2.setKetLuan(rs.getString("ketLuan"));
            chiDinh2.setDanhSachHinhAnhUrl(rs.getString("danhSachHinhAnhUrl"));
            chiDinh2.setThoiGianChiDinh(localDateTime(rs, "thoiGianChiDinh"));
            chiDinh2.setThoiGianThucHien(localDateTime(rs, "thoiGianThucHien"));
            chiDinh2.setThoiGianTraKetQua(localDateTime(rs, "thoiGianTraKetQua"));
            chiDinh2.setVersion(rs.getLong("version"));
            chiDinh2.setCreatedAt(localDateTime(rs, "createdAt"));
            Integer createdBy = (Integer) rs.getObject("createdBy");
            if (createdBy != null && createdBy > 0) chiDinh2.setCreatedBy(createdBy);
            chiDinh2.setUpdatedAt(localDateTime(rs, "updatedAt"));
            chiDinh2.setUpdatedBy((Integer) rs.getObject("updatedBy"));
            return chiDinh2;
        }

    public static LocalDateTime localDateTime(ResultSet rs, String column) throws SQLException {
            return ResultSetReader.localDateTime(rs, column);
        }
}

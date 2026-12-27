package vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.map;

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

public final class DanhMucDichVuMap {
    private DanhMucDichVuMap() {}

    public static DanhMucDichVu readDongDanhMucDichVu(ResultSet rs) throws SQLException {
            DanhMucDichVu d = new DanhMucDichVu();
            d.setId(rs.getInt("id"));
            d.setMaDichVu(rs.getString("maDichVu"));
            d.setTenDichVu(rs.getString("tenDichVu"));
            String loaiStr = rs.getString("loaiDichVu");
            if (loaiStr != null) {
                switch (loaiStr.trim().toUpperCase()) {
                    case "KHAM_BENH", "KHAM" -> d.setLoaiDichVu(LoaiDichVu.KHAM);
                    case "XET_NGHIEM" -> d.setLoaiDichVu(LoaiDichVu.XET_NGHIEM);
                    case "CDHA", "CHAN_DOAN_HINH_ANH" -> d.setLoaiDichVu(LoaiDichVu.CHAN_DOAN_HINH_ANH);
                    default -> d.setLoaiDichVu(LoaiDichVu.DICH_VU_KY_THUAT);
                }
            }
            d.setDonGia(rs.getBigDecimal("donGia") != null ? rs.getBigDecimal("donGia") : BigDecimal.ZERO);
            d.setGiaBHYT(rs.getBigDecimal("giaBHYT") != null ? rs.getBigDecimal("giaBHYT") : BigDecimal.ZERO);
            d.setHoatDong(rs.getBoolean("hoatDong"));
            d.setMoTa(rs.getString("moTa"));
            d.setNhomDichVu(rs.getString("nhomDichVu"));
            return d;
        }
}

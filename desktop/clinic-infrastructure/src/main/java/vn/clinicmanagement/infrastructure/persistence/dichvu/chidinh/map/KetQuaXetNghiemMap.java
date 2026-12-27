package vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.map;

import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.map.ChiDinhDichVuMap;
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

public final class KetQuaXetNghiemMap {
    private KetQuaXetNghiemMap() {}

    public static ChiTietKetQuaXetNghiem readDongKetQuaXetNghiem(ResultSet rs) throws SQLException {
            ChiTietKetQuaXetNghiem dongChiTiet = new ChiTietKetQuaXetNghiem();
            dongChiTiet.setId(rs.getInt("id"));
            dongChiTiet.setMaChiDinhDichVu(rs.getInt("maChiDinhDichVu"));
            dongChiTiet.setTenChiSo(rs.getString("tenChiSo"));
            dongChiTiet.setGiaTri(rs.getString("giaTri"));
            dongChiTiet.setDonViDo(rs.getString("donViDo"));
            dongChiTiet.setKhoangThamChieu(rs.getString("khoangThamChieu"));
            dongChiTiet.setDanhGia(rs.getString("danhGia"));
            dongChiTiet.setVersion(rs.getLong("version"));
            dongChiTiet.setCreatedAt(localDateTime(rs, "createdAt"));
            Integer createdBy = (Integer) rs.getObject("createdBy");
            if (createdBy != null && createdBy > 0) dongChiTiet.setCreatedBy(createdBy);
            dongChiTiet.setUpdatedAt(localDateTime(rs, "updatedAt"));
            dongChiTiet.setUpdatedBy((Integer) rs.getObject("updatedBy"));
            return dongChiTiet;
        }

    public static LocalDateTime localDateTime(ResultSet rs, String column) throws SQLException {
            return ResultSetReader.localDateTime(rs, column);
        }
}

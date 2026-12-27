package vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong.map;

import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.payroll.dto.CauHinhThamSoLuongDTO;
import vn.clinicmanagement.application.payroll.interfaces.ICauHinhThamSoLuongRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong.*;

public final class CauHinhThamSoLuongMap {
    private CauHinhThamSoLuongMap() {}

    public static CauHinhThamSoLuongDTO map(ResultSet rs) throws SQLException {
            return new CauHinhThamSoLuongDTO(
                    rs.getInt("id"),
                    (Integer) rs.getObject("maVaiTro"),
                    rs.getString("tenVaiTro"),
                    (Integer) rs.getObject("maKhoa"),
                    rs.getString("tenKhoa"),
                    nz(rs.getBigDecimal("donGiaLuotKham")),
                    nz(rs.getBigDecimal("soNgayCongChuan")),
                    nz(rs.getBigDecimal("soGioCongChuan")),
                    nz(rs.getBigDecimal("heSoTangCa")),
                    nz(rs.getBigDecimal("phuCapCaTruc")),
                    nz(rs.getBigDecimal("thuongChuyenCan")),
                    nz(rs.getBigDecimal("tyLeBhxh")),
                    rs.getBoolean("hoatDong")
            );
        }

    public static BigDecimal nz(BigDecimal v) {
            return v == null ? BigDecimal.ZERO : v;
        }
}

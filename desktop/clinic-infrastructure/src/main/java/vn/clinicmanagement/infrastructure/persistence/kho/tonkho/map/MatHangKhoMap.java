package vn.clinicmanagement.infrastructure.persistence.kho.tonkho.map;

import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.*;

import vn.clinicmanagement.infrastructure.persistence.kho.tonkho.*;

public final class MatHangKhoMap {
    private MatHangKhoMap() {}

    public static MatHang readDongMatHang(ResultSet rs) throws SQLException {
            MatHang m = new MatHang();
            m.setId(rs.getInt("id"));
            m.setMaItem(rs.getString("maItem"));
            m.setTenItem(rs.getString("tenItem"));
            try{m.setLoaiItem(LoaiMatHang.valueOf(rs.getString("loaiItem").trim().toUpperCase(java.util.Locale.ROOT)));}
            catch(IllegalArgumentException ex){throw new SQLException("Unknown item catalog type",ex);}
            m.setHoatChat(rs.getString("hoatChat"));
            m.setHamLuong(rs.getString("hamLuong"));
            m.setDonViCoBan(rs.getString("donViCoBan"));
            m.setQuyCachDongGoi(rs.getString("quyCachDongGoi"));
            m.setGiaNhapMacDinh(ResultSetReader.money(rs, "giaNhapMacDinh"));
            m.setGiaBanMacDinh(ResultSetReader.money(rs, "giaBanMacDinh"));
            m.setTonToiThieu(ResultSetReader.money(rs, "tonToiThieu"));
            m.setTonToiDa(rs.getBigDecimal("tonToiDa") != null ? rs.getBigDecimal("tonToiDa") : new BigDecimal("1000000"));
            m.setDangBaoChe(rs.getString("dangBaoChe"));
            m.setNuocSanXuat(rs.getString("nuocSanXuat"));
            m.setHangSanXuat(rs.getString("hangSanXuat"));
            m.setSoDangKy(rs.getString("soDangKy"));
            m.setHoatDong(rs.getBoolean("hoatDong"));
            try {
                Object bhytObj = rs.getObject("thuocBHYT");
                if (bhytObj instanceof Boolean b) m.setThuocBHYT(b);
                else if (bhytObj instanceof Number n) m.setThuocBHYT(n.intValue() != 0);
            } catch (SQLException ignored) {
            }
            m.setNhomThuoc(optionalString(rs, "nhomThuoc"));
            m.setMaThuocBHYT(optionalString(rs, "maThuocBHYT"));
            m.setBietDuoc(optionalString(rs, "bietDuoc"));
            m.setDuongDung(optionalString(rs, "duongDung"));
            m.setMaATC(optionalString(rs, "maATC"));
            m.setMaVach(optionalString(rs, "maVach"));
            String xml = optionalString(rs, "thongTinThuoc");
            if (!xml.isBlank()) {
                try {
                    var meta = vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.NhaThuocDanhSachRepository.giaiMaBieuMauThuoc(xml);
                    m.setHuongDan(meta.getOrDefault("huongDan", ""));
                } catch (Exception ignored) {
                }
            }
            return m;
        }

    private static String optionalString(ResultSet rs, String col) {
        try {
            String v = rs.getString(col);
            return v != null ? v : "";
        } catch (SQLException ignored) {
            return "";
        }
    }
}

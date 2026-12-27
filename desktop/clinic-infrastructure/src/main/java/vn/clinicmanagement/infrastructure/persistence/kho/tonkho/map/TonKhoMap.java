package vn.clinicmanagement.infrastructure.persistence.kho.tonkho.map;

import vn.clinicmanagement.domain.common.enums.LoaiKho;
import vn.clinicmanagement.domain.common.enums.TrangThaiKho;
import vn.clinicmanagement.domain.inventory.Kho;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.jdbc.ResultSetReader;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import vn.clinicmanagement.infrastructure.persistence.kho.tonkho.*;

public final class TonKhoMap {
    private TonKhoMap() {}

    public static TonKho readDongTonKho(ResultSet rs) throws SQLException {
            TonKho tk = new TonKho();
            tk.setId(rs.getInt("id"));
            tk.setMaKho(rs.getInt("maKho"));
            tk.setMaItem(rs.getInt("maItem"));
            tk.setSoLo(rs.getString("soLo"));
            tk.setHanSuDung(ResultSetReader.localDate(rs, "hanSuDung"));
            tk.setSoLuongTon(ResultSetReader.money(rs, "soLuongTon"));
            tk.setGiaNhap(ResultSetReader.money(rs, "giaNhap"));
            tk.setGiaBan(ResultSetReader.money(rs, "giaBan"));
            return tk;
        }

    public static LoaiKho readLoaiKho(String raw) {
            if (raw == null) return LoaiKho.THUOC;
            return switch (raw.trim().toUpperCase(Locale.ROOT)) {
                case "VAT_TU" -> LoaiKho.VAT_TU;
                case "KHO_TONG", "TONG_HOP" -> LoaiKho.TONG_HOP;
                default -> LoaiKho.THUOC;
            };
        }

    public static TrangThaiKho readTrangThaiKho(String raw) {
            if (raw == null) return TrangThaiKho.HOAT_DONG;
            return switch (raw.trim().toUpperCase(Locale.ROOT)) {
                case "TAM_NGUNG", "NGUNG_HOAT_DONG" -> TrangThaiKho.TAM_NGUNG;
                case "DONG_CUA" -> TrangThaiKho.DONG_CUA;
                default -> TrangThaiKho.HOAT_DONG;
            };
        }
}

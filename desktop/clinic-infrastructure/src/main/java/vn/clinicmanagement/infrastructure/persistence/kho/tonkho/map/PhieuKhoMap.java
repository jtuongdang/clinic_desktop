package vn.clinicmanagement.infrastructure.persistence.kho.tonkho.map;

import vn.clinicmanagement.domain.common.enums.LoaiXuatKho;
import vn.clinicmanagement.domain.common.enums.TrangThaiPhieuNhap;
import vn.clinicmanagement.domain.common.enums.TrangThaiXuatNoiBo;
import vn.clinicmanagement.domain.inventory.ChiTietNhapKho;
import vn.clinicmanagement.domain.inventory.ChiTietXuatKho;
import vn.clinicmanagement.domain.inventory.PhieuNhapKho;
import vn.clinicmanagement.domain.inventory.PhieuXuatKho;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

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

import vn.clinicmanagement.infrastructure.persistence.kho.tonkho.*;

public final class PhieuKhoMap {
    private PhieuKhoMap() {}

    public static TrangThaiPhieuNhap readTrangThaiPhieuNhap(String raw) {
            if (raw == null) return TrangThaiPhieuNhap.TAM;
            return switch (raw.trim().toUpperCase(Locale.ROOT)) {
                case "CHO_DUYET" -> TrangThaiPhieuNhap.CHO_DUYET;
                case "DA_NHAP", "HOAN_THANH" -> TrangThaiPhieuNhap.DA_NHAP;
                case "DA_HUY" -> TrangThaiPhieuNhap.DA_HUY;
                default -> TrangThaiPhieuNhap.TAM;
            };
        }

    public static LoaiXuatKho readLoaiXuat(String raw) {
            if (raw == null) return LoaiXuatKho.BAN_THUOC;
            try { return LoaiXuatKho.valueOf(raw.trim().toUpperCase(Locale.ROOT)); }
            catch (IllegalArgumentException ex) { return LoaiXuatKho.BAN_THUOC; }
        }

    public static TrangThaiXuatNoiBo readTrangThaiXuat(String raw) {
            if (raw == null) return TrangThaiXuatNoiBo.CHO_DUYET;
            try { return TrangThaiXuatNoiBo.valueOf(raw.trim().toUpperCase(Locale.ROOT)); }
            catch (IllegalArgumentException ex) { return TrangThaiXuatNoiBo.DA_DUYET; }
        }
}

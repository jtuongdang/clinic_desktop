package vn.clinicmanagement.infrastructure.persistence.kho.baocao.map;

import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.XuatNhapTonOptions;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.XuatNhapTonPrintRow;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import vn.clinicmanagement.infrastructure.persistence.kho.baocao.*;

public final class XuatNhapTonMap {
    private XuatNhapTonMap() {}

    private static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    public static XuatNhapTonPrintRow map(ResultSet rs, XuatNhapTonOptions options) throws SQLException {
            BigDecimal imported = number(rs, "imports"), giaTriNhap = number(rs, "importValue");
            BigDecimal exported = number(rs, "exports"), giaTriXuat = number(rs, "exportValue");
            BigDecimal closing = number(rs, "closing"), giaTriChot = number(rs, "closingValue");
            var hanDung = rs.getDate("expiry");
            String nhomCot = switch (options.nhomTheo()) {
                case "ITEM_TYPE" -> "loaiItem";
                case "PHARMACY_GROUP" -> "nhomThuoc";
                case "WAREHOUSE" -> "warehouseName";
                case "SUPPLIER" -> "supplier";
                case "IMPORTER" -> "importer";
                case "EXPORTER" -> "exporter";
                default -> "";
            };
            return new XuatNhapTonPrintRow(nhomCot.isEmpty() ? "" : text(rs, nhomCot),
                    text(rs, "itemCode"), text(rs, "tenItem"), text(rs, "hamLuong"), text(rs, "hoatChat"), text(rs, "donViCoBan"),
                    hanDung == null ? "" : hanDung.toLocalDate().format(DINH_DANG_NGAY),
                    theoLo(options) ? number(rs, "batchPrice") : readDonGia(giaTriNhap, imported),
                    readDonGia(giaTriXuat, exported), number(rs, "opening"), number(rs, "openingValue"),
                    imported, giaTriNhap, exported, giaTriXuat, closing, giaTriChot);
        }

    public static boolean theoLo(XuatNhapTonOptions options) {
            return options.gopCungLoGiaHan() || !options.gopCungMa();
        }

    public static String text(ResultSet row, String column) throws SQLException {
            return java.util.Objects.requireNonNullElse(row.getString(column), "");
        }

    public static BigDecimal number(ResultSet row, String column) throws SQLException {
            return java.util.Objects.requireNonNullElse(row.getBigDecimal(column), BigDecimal.ZERO);
        }

    public static BigDecimal readDonGia(BigDecimal value, BigDecimal quantity) {
            return quantity.signum() == 0 ? BigDecimal.ZERO : value.divide(quantity, 2, java.math.RoundingMode.HALF_UP);
        }
}

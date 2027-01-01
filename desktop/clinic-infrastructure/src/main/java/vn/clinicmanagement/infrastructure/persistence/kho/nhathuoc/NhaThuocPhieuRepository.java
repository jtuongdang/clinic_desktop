package vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.sql.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class NhaThuocPhieuRepository {
    private NhaThuocPhieuRepository() {}

    public record Phieu(int id, String type, String status, String created, String orderDate, String code,
                        String visitCode, String description, String patientOrSource, String department, String warehouse,
                        int warehouseId, Integer prescriptionId, boolean dispensable) {}

    public static List<Phieu> getDanhSachPhieuKhoNhaThuoc() {
        List<Phieu> danhSach = new ArrayList<>();
        try (Connection ketNoi = SqlConnection.getConnection()) {
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

            // 1. PhieuNhapKho
            try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                    "SELECT pnk.id, pnk.soPhieuNhap, pnk.ngayNhap, pnk.trangThai, k.id AS khoId, k.tenKho " +
                    "FROM PhieuNhapKho pnk " +
                    "JOIN Kho k ON pnk.maKho = k.id " +
                    "WHERE pnk.isDeleted = 0 ORDER BY pnk.id DESC");
                 ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    String trangThaiTho = ketQuaTruyVan.getString("trangThai");
                    String trangThaiHienThi = "Đã nhập kho";
                    if (trangThaiTho != null && !trangThaiTho.isBlank()) {
                        if ("DA_NHAP".equalsIgnoreCase(trangThaiTho)) trangThaiHienThi = "Đã nhập kho";
                        else trangThaiHienThi = trangThaiTho;
                    }
                    String created = ketQuaTruyVan.getTimestamp("ngayNhap") != null
                            ? ketQuaTruyVan.getTimestamp("ngayNhap").toLocalDateTime().format(dtf) : "";
                    String ngayChiDinh = ketQuaTruyVan.getTimestamp("ngayNhap") != null
                            ? ketQuaTruyVan.getTimestamp("ngayNhap").toLocalDateTime().toLocalDate().toString() : "";

                    danhSach.add(new Phieu(
                            ketQuaTruyVan.getInt("id"),
                            "NHAP_KHO",
                            trangThaiHienThi,
                            created,
                            ngayChiDinh,
                            ketQuaTruyVan.getString("soPhieuNhap"),
                            "",
                            "Nhập bù",
                            "Nội bộ",
                            "Khoa Dược",
                            ketQuaTruyVan.getString("tenKho"),
                            ketQuaTruyVan.getInt("khoId"),
                            null,
                            false
                    ));
                }
            } catch (Exception ignored) {}

            // 2. PhieuXuatKho
            try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                    "SELECT pxk.id, pxk.soPhieuXuat, pxk.ngayXuat, pxk.trangThaiNoiBo AS trangThai, pxk.loaiXuat, k.id AS khoId, k.tenKho " +
                    "FROM PhieuXuatKho pxk " +
                    "JOIN Kho k ON pxk.maKhoXuat = k.id " +
                    "WHERE pxk.isDeleted = 0 ORDER BY pxk.id DESC");
                 ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    String trangThaiTho = ketQuaTruyVan.getString("trangThai");
                    String trangThaiHienThi = "Đã xuất kho";
                    if (trangThaiTho != null && !trangThaiTho.isBlank()) {
                        if ("DA_XUAT".equalsIgnoreCase(trangThaiTho)) trangThaiHienThi = "Đã xuất kho";
                        else trangThaiHienThi = trangThaiTho;
                    }
                    String created = ketQuaTruyVan.getTimestamp("ngayXuat") != null
                            ? ketQuaTruyVan.getTimestamp("ngayXuat").toLocalDateTime().format(dtf) : "";
                    String ngayChiDinh = ketQuaTruyVan.getTimestamp("ngayXuat") != null
                            ? ketQuaTruyVan.getTimestamp("ngayXuat").toLocalDateTime().toLocalDate().toString() : "";

                    danhSach.add(new Phieu(
                            ketQuaTruyVan.getInt("id"),
                            "XUAT_KHO",
                            trangThaiHienThi,
                            created,
                            ngayChiDinh,
                            ketQuaTruyVan.getString("soPhieuXuat"),
                            "",
                            "Xuất kho",
                            "Nội bộ",
                            "Khoa Dược",
                            ketQuaTruyVan.getString("tenKho"),
                            ketQuaTruyVan.getInt("khoId"),
                            null,
                            false
                    ));
                }
            } catch (Exception ignored) {}

            // 3. DonThuoc
            try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                    "SELECT dt.id, CONCAT('DT-', dt.id) AS maDonThuoc, dt.ngayKe, dt.trangThai, dt.maLuotKham, " +
                    "LTRIM(RTRIM(CONCAT(bn.ho, N' ', bn.ten))) AS hoTen, k.id AS khoId, ISNULL(k.tenKho, N'Chưa chọn kho') AS tenKho " +
                    "FROM DonThuoc dt " +
                    "JOIN LuotKham lk ON dt.maLuotKham = lk.id " +
                    "JOIN BenhNhan bn ON lk.maBenhNhan = bn.id " +
                    "LEFT JOIN Kho k ON k.id = dt.maKhoXuat " +
                    "WHERE dt.isDeleted = 0 ORDER BY dt.id DESC");
                 ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    String trangThaiTho = ketQuaTruyVan.getString("trangThai");
                    String trangThaiHienThi = "Chờ cấp phát";
                    if ("DA_XUAT_HET".equalsIgnoreCase(trangThaiTho) || "DA_CAP_PHAT".equalsIgnoreCase(trangThaiTho)) {
                        trangThaiHienThi = "Đã cấp phát";
                    }
                    String created = ketQuaTruyVan.getTimestamp("ngayKe") != null
                            ? ketQuaTruyVan.getTimestamp("ngayKe").toLocalDateTime().format(dtf) : "";
                    String ngayChiDinh = ketQuaTruyVan.getTimestamp("ngayKe") != null
                            ? ketQuaTruyVan.getTimestamp("ngayKe").toLocalDateTime().toLocalDate().toString() : "";

                    danhSach.add(new Phieu(
                            ketQuaTruyVan.getInt("id"),
                            "DON_THUOC",
                            trangThaiHienThi,
                            created,
                            ngayChiDinh,
                            ketQuaTruyVan.getString("maDonThuoc"),
                            "LK-" + ketQuaTruyVan.getInt("maLuotKham"),
                            "Đơn ngoại trú",
                            ketQuaTruyVan.getString("hoTen"),
                            "Khoa Khám Bệnh",
                            ketQuaTruyVan.getString("tenKho"),
                            ketQuaTruyVan.getInt("khoId"),
                            ketQuaTruyVan.getInt("id"),
                            true
                    ));
                }
            } catch (Exception ignored) {}

        } catch (Exception ignored) {}
        return danhSach;
    }
}

package vn.clinicmanagement.infrastructure.persistence.inventory;

import vn.clinicmanagement.infrastructure.persistence.CoSoDuLieuKetNoi;

import java.sql.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class NhaThuocPhieuDocRepository {
    private NhaThuocPhieuDocRepository() {}

    public record Phieu(int id, String type, String status, String created, String orderDate, String code,
                        String visitCode, String description, String patientOrSource, String department, String warehouse,
                        int warehouseId, Integer prescriptionId, boolean dispensable) {}

    public static List<Phieu> load() {
        List<Phieu> list = new ArrayList<>();
        try (Connection conn = CoSoDuLieuKetNoi.getConnection()) {
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

            // 1. PhieuNhapKho
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT pnk.id, pnk.soPhieu, pnk.ngayNhap, pnk.trangThai, k.id AS khoId, k.tenKho " +
                    "FROM PhieuNhapKho pnk " +
                    "JOIN Kho k ON pnk.maKho = k.id " +
                    "WHERE pnk.isDeleted = 0 ORDER BY pnk.id DESC");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String rawStatus = rs.getString("trangThai");
                    String displayStatus = "Đã nhập kho";
                    if (rawStatus != null && !rawStatus.isBlank()) {
                        if ("DA_NHAP".equalsIgnoreCase(rawStatus)) displayStatus = "Đã nhập kho";
                        else displayStatus = rawStatus;
                    }
                    String created = rs.getTimestamp("ngayNhap") != null
                            ? rs.getTimestamp("ngayNhap").toLocalDateTime().format(dtf) : "";
                    String orderDate = rs.getTimestamp("ngayNhap") != null
                            ? rs.getTimestamp("ngayNhap").toLocalDateTime().toLocalDate().toString() : "";

                    list.add(new Phieu(
                            rs.getInt("id"),
                            "NHAP_KHO",
                            displayStatus,
                            created,
                            orderDate,
                            rs.getString("soPhieu"),
                            "",
                            "Nhập bù",
                            "Nội bộ",
                            "Khoa Dược",
                            rs.getString("tenKho"),
                            rs.getInt("khoId"),
                            null,
                            false
                    ));
                }
            } catch (Exception ignored) {}

            // 2. PhieuXuatKho
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT pxk.id, pxk.soPhieuXuat, pxk.ngayXuat, pxk.trangThai, pxk.loaiXuat, k.id AS khoId, k.tenKho " +
                    "FROM PhieuXuatKho pxk " +
                    "JOIN Kho k ON pxk.maKho = k.id " +
                    "WHERE pxk.isDeleted = 0 ORDER BY pxk.id DESC");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String rawStatus = rs.getString("trangThai");
                    String displayStatus = "Đã xuất kho";
                    if (rawStatus != null && !rawStatus.isBlank()) {
                        if ("DA_XUAT".equalsIgnoreCase(rawStatus)) displayStatus = "Đã xuất kho";
                        else displayStatus = rawStatus;
                    }
                    String created = rs.getTimestamp("ngayXuat") != null
                            ? rs.getTimestamp("ngayXuat").toLocalDateTime().format(dtf) : "";
                    String orderDate = rs.getTimestamp("ngayXuat") != null
                            ? rs.getTimestamp("ngayXuat").toLocalDateTime().toLocalDate().toString() : "";

                    list.add(new Phieu(
                            rs.getInt("id"),
                            "XUAT_KHO",
                            displayStatus,
                            created,
                            orderDate,
                            rs.getString("soPhieuXuat"),
                            "",
                            "Xuất kho",
                            "Nội bộ",
                            "Khoa Dược",
                            rs.getString("tenKho"),
                            rs.getInt("khoId"),
                            null,
                            false
                    ));
                }
            } catch (Exception ignored) {}

            // 3. DonThuoc
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT dt.id, dt.maDonThuoc, dt.ngayKe, dt.trangThai, dt.maLuotKham, bn.hoTen " +
                    "FROM DonThuoc dt " +
                    "JOIN LuotKham lk ON dt.maLuotKham = lk.id " +
                    "JOIN BenhNhan bn ON lk.maBenhNhan = bn.id " +
                    "WHERE dt.isDeleted = 0 ORDER BY dt.id DESC");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String rawStatus = rs.getString("trangThai");
                    String displayStatus = "Chờ cấp phát";
                    if ("DA_XUAT_HET".equalsIgnoreCase(rawStatus) || "DA_CAP_PHAT".equalsIgnoreCase(rawStatus)) {
                        displayStatus = "Đã cấp phát";
                    }
                    String created = rs.getTimestamp("ngayKe") != null
                            ? rs.getTimestamp("ngayKe").toLocalDateTime().format(dtf) : "";
                    String orderDate = rs.getTimestamp("ngayKe") != null
                            ? rs.getTimestamp("ngayKe").toLocalDateTime().toLocalDate().toString() : "";

                    list.add(new Phieu(
                            rs.getInt("id"),
                            "DON_THUOC",
                            displayStatus,
                            created,
                            orderDate,
                            rs.getString("maDonThuoc"),
                            "LK-" + rs.getInt("maLuotKham"),
                            "Đơn ngoại trú",
                            rs.getString("hoTen"),
                            "Khoa Khám Bệnh",
                            "Nhà Thuốc Bệnh Viện",
                            1,
                            rs.getInt("id"),
                            true
                    ));
                }
            } catch (Exception ignored) {}

        } catch (Exception ignored) {}
        return list;
    }
}

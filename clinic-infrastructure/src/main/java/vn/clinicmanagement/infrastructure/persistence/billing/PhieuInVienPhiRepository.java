package vn.clinicmanagement.infrastructure.persistence.billing;

import vn.clinicmanagement.infrastructure.persistence.SqlConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static vn.clinicmanagement.application.reports.PhieuInVienPhiDuLieu.*;

public final class PhieuInVienPhiRepository {
    private PhieuInVienPhiRepository() {}

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FULL_FMT = DateTimeFormatter.ofPattern("HH 'giờ' mm 'phút, ngày' dd / MM / yyyy");

    public static BillingSlipData load(int visitId) {
        return load(visitId, null, null);
    }

    public static BillingSlipData load(int visitId, Integer facilityId, Integer departmentId) {
        try (Connection c = SqlConnection.getConnection()) {
            String visitSql = "SELECT lk.id, lk.maBenhNhan, lk.thoiGianTiepNhan, lk.thoiGianKetThucKham, lk.doiTuongKham, "
                    + "bn.maBenhNhanFormat, bn.ho + ' ' + bn.ten AS hoTen, bn.ngaySinh, bn.gioiTinh, bn.diaChi, "
                    + "ISNULL(k.tenKhoa, N'Khoa khám bệnh') AS tenKhoa, "
                    + "CASE WHEN k.id IS NOT NULL THEN CONCAT('K', RIGHT('00' + CAST(k.id AS VARCHAR(10)), 2)) ELSE 'K01' END AS maKhoa, "
                    + "pk.tenPhong "
                    + "FROM dbo.LuotKham lk "
                    + "JOIN dbo.BenhNhan bn ON lk.maBenhNhan = bn.id "
                    + "LEFT JOIN dbo.Khoa k ON lk.maKhoa = k.id "
                    + "LEFT JOIN dbo.PhongKham pk ON lk.maPhongKham = pk.id "
                    + "WHERE lk.id = ? AND lk.isDeleted = 0 AND bn.isDeleted = 0"
                    + (facilityId == null ? "" : " AND lk.maCoSo = ?")
                    + (departmentId == null ? "" : " AND lk.maKhoa = ?");
            int patientId = 0;
            String pName = "", pCode = "", pBirth = "", pAge = "", pGender = "", pAddr = "", subject = "VIEN_PHI";
            String dept = "Khoa khám bệnh", deptCode = "K01", arrText = "", endText = "";
            try (PreparedStatement ps = c.prepareStatement(visitSql)) {
                ps.setInt(1, visitId);
                int parameter = 2;
                if (facilityId != null) ps.setInt(parameter++, facilityId);
                if (departmentId != null) ps.setInt(parameter, departmentId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return null;
                    patientId = rs.getInt("maBenhNhan");
                    pCode = safe(rs.getString("maBenhNhanFormat"));
                    pName = safe(rs.getString("hoTen")).toUpperCase(Locale.ROOT);
                    Date dobSql = rs.getDate("ngaySinh");
                    if (dobSql != null) {
                        LocalDate dob = dobSql.toLocalDate();
                        pBirth = dob.format(DATE_FMT);
                        pAge = String.valueOf(Math.max(0, LocalDate.now().getYear() - dob.getYear()));
                    }
                    String g = safe(rs.getString("gioiTinh"));
                    pGender = ("NAM".equalsIgnoreCase(g) || "M".equalsIgnoreCase(g)) ? "Nam" : (g.isEmpty() ? "" : "Nữ");
                    pAddr = safe(rs.getString("diaChi"));
                    dept = safe(rs.getString("tenKhoa"));
                    String room = safe(rs.getString("tenPhong"));
                    if (!room.isEmpty()) dept = dept + " - " + room;
                    deptCode = safe(rs.getString("maKhoa"));
                    subject = safe(rs.getString("doiTuongKham"));
                    Timestamp arr = rs.getTimestamp("thoiGianTiepNhan");
                    if (arr != null) arrText = arr.toLocalDateTime().format(TIME_FULL_FMT);
                    Timestamp end = rs.getTimestamp("thoiGianKetThucKham");
                    if (end != null) endText = end.toLocalDateTime().format(TIME_FULL_FMT);
                }
            }

            // Bảo hiểm
            String bhytNo = "", bhytPct = "0%", bhytValid = "", bhytFac = "", bhytFacCode = "", daysLeftText = "";
            boolean isInRoute = true;
            int mucHuong = 0;
            String insSql = "SELECT TOP 1 soBaoHiem, ngayBatDau, ngayHetHan, mucHuong, maNoiDangKyKCB, noiDangKyKCB, dungTuyen "
                    + "FROM dbo.BaoHiem WHERE maBenhNhan = ? AND isDeleted = 0 ORDER BY id DESC";
            try (PreparedStatement ps = c.prepareStatement(insSql)) {
                ps.setInt(1, patientId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        bhytNo = safe(rs.getString("soBaoHiem"));
                        mucHuong = rs.getInt("mucHuong");
                        if (mucHuong > 0) bhytPct = mucHuong + "%";
                        Date dFrom = rs.getDate("ngayBatDau");
                        Date dTo = rs.getDate("ngayHetHan");
                        if (dFrom != null && dTo != null) {
                            bhytValid = "Giá trị từ " + dFrom.toLocalDate().format(DATE_FMT) + " đến " + dTo.toLocalDate().format(DATE_FMT);
                        }
                        if (dTo != null) {
                            long days = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), dTo.toLocalDate());
                            daysLeftText = days >= 0 ? ("Còn " + days + " ngày") : "Hết hạn";
                        }
                        bhytFac = safe(rs.getString("noiDangKyKCB"));
                        bhytFacCode = safe(rs.getString("maNoiDangKyKCB"));
                        isInRoute = rs.getObject("dungTuyen") == null || rs.getBoolean("dungTuyen");
                    }
                }
            } catch (SQLException ignored) {}

            // Chẩn đoán
            String diagCode = "", diagText = "";
            String diagSql = "SELECT cd.chanDoanText, icd.maICD, cd.laChinh "
                    + "FROM dbo.ChanDoan cd LEFT JOIN dbo.ICD icd ON cd.maICD = icd.id "
                    + "WHERE cd.maLuotKham = ? AND cd.isDeleted = 0 ORDER BY cd.laChinh DESC, cd.id DESC";
            try (PreparedStatement ps = c.prepareStatement(diagSql)) {
                ps.setInt(1, visitId);
                try (ResultSet rs = ps.executeQuery()) {
                    List<String> secondary = new ArrayList<>();
                    while (rs.next()) {
                        String code = safe(rs.getString("maICD"));
                        String txt = safe(rs.getString("chanDoanText"));
                        if (rs.getBoolean("laChinh") && diagText.isEmpty()) {
                            diagCode = code;
                            diagText = txt;
                        } else if (!txt.isEmpty()) {
                            secondary.add(code.isEmpty() ? txt : (code + " - " + txt));
                        }
                    }
                    if (diagText.isEmpty() && !secondary.isEmpty()) {
                        diagText = String.join("; ", secondary);
                    }
                }
            } catch (SQLException ignored) {}

            // Chi tiết chi phí từ HoaDon mới nhất (hoặc tổng hợp từ ChiDinhDichVu + DonThuoc nếu chưa lập HoaDon)
            BigDecimal totalAmt = BigDecimal.ZERO;
            BigDecimal bhytAmt = BigDecimal.ZERO;
            BigDecimal patientAmt = BigDecimal.ZERO;
            List<RawLine> rawLines = new ArrayList<>();

            String invSql = "SELECT TOP 1 h.id, h.tongTien, h.soTienBaoHiemChiTra, h.soTienBenhNhanChiTra "
                    + "FROM dbo.HoaDon h JOIN dbo.LuotKham l ON l.id=h.maLuotKham AND l.maCoSo=h.maCoSo "
                    + "AND l.maBenhNhan=h.maBenhNhan AND l.isDeleted=0 "
                    + "WHERE h.maLuotKham = ? AND h.isDeleted = 0 AND h.trangThai <> 'DA_HUY' ORDER BY h.id DESC";
            int invoiceId = 0;
            try (PreparedStatement ps = c.prepareStatement(invSql)) {
                ps.setInt(1, visitId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        invoiceId = rs.getInt("id");
                        totalAmt = nz(rs.getBigDecimal("tongTien"));
                        bhytAmt = nz(rs.getBigDecimal("soTienBaoHiemChiTra"));
                        patientAmt = nz(rs.getBigDecimal("soTienBenhNhanChiTra"));
                    }
                }
            }

            if (invoiceId > 0) {
                String invLineSql = "SELECT ct.loaiDoiTuong, ct.moTa, ct.soLuong, ct.donGia, dv.loaiDichVu, "
                        + "ct.doiTuongThanhToan, ct.giaBHYT, ct.tyLeHuong, ct.soTienBHYT, ct.soTienMienGiam, ct.soTienBenhNhan "
                        + "FROM dbo.ChiTietHoaDon ct "
                        + "LEFT JOIN dbo.ChiDinhDichVu cd ON ct.loaiDoiTuong IN ('DICH_VU','DICH_VU_CLS','CLS','KHAM','DICH_VU_KHAM') AND ct.maDoiTuong = cd.id "
                        + "LEFT JOIN dbo.DanhMucDichVu dv ON cd.maDichVu = dv.id "
                        + "WHERE ct.maHoaDon = ? AND ct.isDeleted = 0 ORDER BY ct.id ASC";
                try (PreparedStatement ps = c.prepareStatement(invLineSql)) {
                    ps.setInt(1, invoiceId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            String itemType = safe(rs.getString("loaiDoiTuong"));
                            String svcType = safe(rs.getString("loaiDichVu"));
                            String unit = itemType.contains("THUOC") ? "Viên" : "Lần";
                            BigDecimal qty = nz(rs.getBigDecimal("soLuong"));
                            if (qty.signum() <= 0) qty = BigDecimal.ONE;
                            BigDecimal price = nz(rs.getBigDecimal("donGia"));
                            rawLines.add(new RawLine(classifyGroup(itemType, svcType), safe(rs.getString("moTa")), unit, qty, price,
                                    new Funding(rs.getString("doiTuongThanhToan"), rs.getBigDecimal("giaBHYT"),
                                            rs.getInt("tyLeHuong"), rs.getBigDecimal("soTienBHYT"),
                                            rs.getBigDecimal("soTienMienGiam"), rs.getBigDecimal("soTienBenhNhan"))));
                        }
                    }
                }
            }

            if (invoiceId == 0) {
                // Chưa lập hóa đơn → tổng hợp từ chỉ định dịch vụ và đơn thuốc hiện tại
                String svcSql = "SELECT dv.loaiDichVu, dv.tenDichVu, N'Lần' AS dvt, cd.soLuong, cd.donGia "
                        + "FROM dbo.ChiDinhDichVu cd JOIN dbo.DanhMucDichVu dv ON cd.maDichVu = dv.id "
                        + "WHERE cd.maLuotKham = ? AND cd.isDeleted = 0 AND cd.trangThai <> 'DA_HUY'";
                try (PreparedStatement ps = c.prepareStatement(svcSql)) {
                    ps.setInt(1, visitId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            BigDecimal q = nz(rs.getBigDecimal("soLuong"));
                            if (q.signum() <= 0) q = BigDecimal.ONE;
                            BigDecimal p = nz(rs.getBigDecimal("donGia"));
                            rawLines.add(new RawLine(classifyGroup("DICH_VU", safe(rs.getString("loaiDichVu"))),
                                    safe(rs.getString("tenDichVu")), safe(rs.getString("dvt")), q, p));
                        }
                    }
                }
                String rxSql = "SELECT mh.tenItem, ISNULL(mh.donViCoBan, N'Viên') AS dvt, ct.soLuongKe, ct.donGiaKe "
                        + "FROM dbo.DonThuoc dt JOIN dbo.ChiTietDonThuoc ct ON dt.id = ct.maDonThuoc AND ct.isDeleted = 0 "
                        + "JOIN dbo.Item mh ON ct.maItem = mh.id "
                        + "WHERE dt.maLuotKham = ? AND dt.isDeleted = 0 AND dt.trangThai <> 'DA_HUY'";
                try (PreparedStatement ps = c.prepareStatement(rxSql)) {
                    ps.setInt(1, visitId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            BigDecimal q = nz(rs.getBigDecimal("soLuongKe"));
                            if (q.signum() <= 0) q = BigDecimal.ONE;
                            BigDecimal p = nz(rs.getBigDecimal("donGiaKe"));
                            rawLines.add(new RawLine("6. Thuốc, dịch truyền:", safe(rs.getString("tenItem")),
                                    safe(rs.getString("dvt")), q, p));
                        }
                    }
                }
                for (RawLine rl : rawLines) {
                    totalAmt = totalAmt.add(rl.qty().multiply(rl.price()));
                }
                patientAmt = totalAmt;
            }

            List<CostRow> rows = buildGroupedCostRows(dept, rawLines, totalAmt, bhytAmt, patientAmt,
                    !bhytNo.isEmpty() && "BHYT".equalsIgnoreCase(subject) ? mucHuong : 0);

            return new BillingSlipData(
                    pName,
                    pCode,
                    pBirth,
                    pAge,
                    pGender,
                    String.valueOf(visitId),
                    bhytNo.isEmpty() ? subject : bhytNo,
                    daysLeftText,
                    pAddr,
                    bhytPct,
                    totalAmt,
                    bhytAmt,
                    patientAmt,
                    dept,
                    deptCode,
                    bhytValid,
                    bhytFac,
                    bhytFacCode,
                    arrText,
                    endText,
                    diagCode,
                    diagText,
                    isInRoute,
                    rows
            );
        } catch (SQLException ex) {
            return null;
        }
    }

}

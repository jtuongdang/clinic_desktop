package vn.clinicmanagement.infrastructure.persistence.reports;

import vn.clinicmanagement.application.reports.DocBenhAnDienTuHandler.RecordData;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.Phieu;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.TruyVan;
import vn.clinicmanagement.application.reports.PhieuInLamSangDuLieu.*;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PhieuInLamSangRepository {
    private PhieuInLamSangRepository() {}

    private static final DateTimeFormatter DATE_VN = DateTimeFormatter.ofPattern("'Ngày' dd 'tháng' MM 'năm' yyyy");
    private static final DateTimeFormatter TIME_VN = DateTimeFormatter.ofPattern("HH 'giờ' mm 'ngày' dd 'tháng' MM 'năm' yyyy");
    private static final DateTimeFormatter ORDER_TIME = DateTimeFormatter.ofPattern("HH:mm, 'ngày' dd 'tháng' MM 'năm' yyyy");

    public static MedicalRecordData loadMedicalRecord(int visitId) {
        return loadMedicalRecord(visitId, null, null);
    }

    public static MedicalRecordData loadMedicalRecord(int visitId, Integer facilityId, Integer departmentId) {
        try {
            var record = readMedicalRecord(visitId, facilityId, departmentId, false);
            return record == null ? null : record.document();
        } catch (SQLException ignored) {
            return null;
        }
    }

    public static RecordData loadScopedMedicalRecord(int visitId, int facilityId, int departmentId) {
        if (visitId <= 0 || facilityId <= 0 || departmentId <= 0) return null;
        try {
            return readMedicalRecord(visitId, facilityId, departmentId, true);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đọc dữ liệu bệnh án.", ex);
        }
    }

    private static RecordData readMedicalRecord(int visitId, Integer facilityId, Integer departmentId,
                                                 boolean matchInsuranceToVisit) throws SQLException {
        if (visitId <= 0) return null;
        String insuranceCondition = matchInsuranceToVisit ? """
                AND lk.doiTuongKham = 'BHYT' AND bh.loaiBaoHiem = 'BHYT'
                AND (bh.ngayBatDau IS NULL OR bh.ngayBatDau <= lk.ngayKham)
                AND bh.ngayHetHan >= lk.ngayKham
                """ : "";
        String sql = """
                SELECT bn.maBenhNhanFormat, bn.ho + N' ' + bn.ten AS hoTen, bn.ngaySinh, bn.gioiTinh, bn.diaChi,
                       lk.lyDoKham, lk.quaTrinhBenhLy, lk.tienSuBanThan, lk.tienSuGiaDinh, lk.khamToanThan,
                       lk.khamBoPhan, lk.huongDieuTri, lk.loiDanBacSi, lk.tomTatBenhAn, lk.trangThai,
                       lk.emrLocked, lk.hinhThucDieuTri, cs.tenCoSo, insurance.soBaoHiem, diagnosis.summary
                FROM dbo.LuotKham lk
                JOIN dbo.BenhNhan bn ON bn.id = lk.maBenhNhan
                JOIN dbo.CoSo cs ON cs.id = lk.maCoSo
                OUTER APPLY (
                    SELECT TOP (1) bh.soBaoHiem FROM dbo.BaoHiem bh
                    WHERE bh.maBenhNhan = bn.id AND bh.isDeleted = 0
                """ + insuranceCondition + """
                    ORDER BY bh.id DESC
                ) insurance
                OUTER APPLY (
                    SELECT STRING_AGG(CAST(CASE WHEN NULLIF(LTRIM(RTRIM(icd.maICD)), '') IS NULL
                             THEN cd.chanDoanText ELSE CONCAT(icd.maICD, N' - ', cd.chanDoanText) END AS NVARCHAR(MAX)), N'; ')
                             WITHIN GROUP (ORDER BY cd.laChinh DESC, cd.id DESC) AS summary
                    FROM dbo.ChanDoan cd
                    LEFT JOIN dbo.ICD icd ON cd.maICD = icd.id
                    WHERE cd.maLuotKham = lk.id AND cd.isDeleted = 0 AND NULLIF(LTRIM(RTRIM(cd.chanDoanText)), N'') IS NOT NULL
                ) diagnosis
                WHERE lk.id = ? AND lk.isDeleted = 0 AND bn.isDeleted = 0
                """ + (facilityId == null ? "" : " AND lk.maCoSo = ?")
                    + (departmentId == null ? "" : " AND lk.maKhoa = ?");
        try (Connection c = SqlConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, visitId);
            int parameter = 2;
            if (facilityId != null) ps.setInt(parameter++, facilityId);
            if (departmentId != null) ps.setInt(parameter, departmentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Date dob = rs.getDate("ngaySinh");
                String gender = switch (safe(rs.getString("gioiTinh")).toUpperCase(Locale.ROOT)) {
                    case "M", "NAM" -> "Nam";
                    case "F", "NU", "NỮ" -> "Nữ";
                    default -> "";
                };
                var document = new MedicalRecordData(
                        safe(rs.getString("hoTen")).toUpperCase(Locale.ROOT), safe(rs.getString("maBenhNhanFormat")),
                        dob == null ? "" : String.valueOf(dob.toLocalDate().getYear()), gender,
                        safe(rs.getString("soBaoHiem")), safe(rs.getString("diaChi")), "BA-" + visitId,
                        safe(rs.getString("lyDoKham")), safe(rs.getString("quaTrinhBenhLy")),
                        safe(rs.getString("tienSuBanThan")), safe(rs.getString("tienSuGiaDinh")),
                        joinNonBlank("\n", rs.getString("khamToanThan"), rs.getString("khamBoPhan")),
                        safe(rs.getString("summary")), joinNonBlank("\n", rs.getString("huongDieuTri"), rs.getString("loiDanBacSi")),
                        safe(rs.getString("tomTatBenhAn")));
                return new RecordData(document, safe(rs.getString("trangThai")), rs.getBoolean("emrLocked"),
                        "NGOAI_TRU".equalsIgnoreCase(rs.getString("hinhThucDieuTri")), safe(rs.getString("tenCoSo")));
            }
        }
    }

    private static String loadDiagnosis(Connection c, int visitId) {
        String sql = "SELECT cd.chanDoanText, icd.maICD FROM dbo.ChanDoan cd "
                + "LEFT JOIN dbo.ICD icd ON cd.maICD = icd.id "
                + "WHERE cd.maLuotKham = ? AND cd.isDeleted = 0 ORDER BY cd.laChinh DESC, cd.id DESC";
        List<String> parts = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, visitId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String code = safe(rs.getString("maICD"));
                    String text = safe(rs.getString("chanDoanText"));
                    if (!text.isBlank()) parts.add(code.isBlank() ? text : (code + " - " + text));
                }
            }
        } catch (SQLException ignored) {}
        return String.join("; ", parts);
    }

    private static String joinNonBlank(String sep, String... items) {
        List<String> out = new ArrayList<>();
        for (String item : items) {
            if (item != null && !item.isBlank()) out.add(item.trim());
        }
        return String.join(sep, out);
    }

    public static PrescriptionData loadPrescriptionData(Phieu ticket, TruyVan scope) {
        String pName = safe(ticket.patientName()).toUpperCase(Locale.ROOT);
        String pCode = safe(ticket.patientCode());
        String birthYear = "", gender = "", bhyt = "", diagnosis = "";
        String doctor = safe(ticket.author());
        List<PrescriptionItem> meds = new ArrayList<>();

        try (Connection c = SqlConnection.getConnection()) {
            String headerSql = "SELECT bn.maBenhNhanFormat, bn.ho + N' ' + bn.ten AS hoTen, bn.ngaySinh, bn.gioiTinh, "
                    + "ISNULL(bs.ho + N' ' + bs.ten, N'') AS bacSi, "
                    + "(SELECT TOP 1 bh.soBaoHiem FROM dbo.BaoHiem bh WHERE bh.maBenhNhan = bn.id AND bh.isDeleted = 0 "
                    + "AND lk.doiTuongKham = 'BHYT' AND bh.loaiBaoHiem = 'BHYT' "
                    + "AND (bh.ngayBatDau IS NULL OR bh.ngayBatDau <= lk.ngayKham) AND bh.ngayHetHan >= lk.ngayKham "
                    + "ORDER BY bh.id DESC) AS soBaoHiem "
                    + "FROM dbo.DonThuoc dt "
                    + "JOIN dbo.LuotKham lk ON lk.id = dt.maLuotKham "
                    + "JOIN dbo.BenhNhan bn ON bn.id = lk.maBenhNhan "
                    + "LEFT JOIN dbo.NhanVien bs ON bs.id = dt.maBacSi "
                    + "WHERE dt.id = ? AND lk.id = ? AND dt.isDeleted = 0 AND lk.isDeleted = 0 AND bn.isDeleted = 0 AND dt.maCoSo = lk.maCoSo"
                    + scopeFilter("lk", scope);
            try (PreparedStatement ps = c.prepareStatement(headerSql)) {
                ps.setInt(1, ticket.id());
                ps.setInt(2, ticket.visitId());
                bindScope(ps, 3, scope);
                try (ResultSet rs = ps.executeQuery()) {
                    requireTicket(rs);
                    pCode = safe(rs.getString("maBenhNhanFormat"));
                    pName = safe(rs.getString("hoTen")).toUpperCase(Locale.ROOT);
                    Date dob = rs.getDate("ngaySinh");
                    if (dob != null) birthYear = String.valueOf(dob.toLocalDate().getYear());
                    gender = formatGender(rs.getString("gioiTinh"));
                    bhyt = safe(rs.getString("soBaoHiem"));
                    String bs = safe(rs.getString("bacSi"));
                    if (!bs.isBlank()) doctor = bs;
                }
            }
            diagnosis = ticket.visitId() > 0 ? loadDiagnosis(c, ticket.visitId()) : "";
            String medSql = "SELECT it.tenItem, ISNULL(it.donViCoBan, N'Viên') AS dvt, ct.soLuongKe, "
                    + "ISNULL(ct.lieuDung, N'') AS lieuDung, ISNULL(ct.huongDan, N'') AS huongDan, ISNULL(ct.duongDung, N'') AS duongDung "
                    + "FROM dbo.ChiTietDonThuoc ct JOIN dbo.Item it ON it.id = ct.maItem "
                    + "WHERE ct.maDonThuoc = ? AND ct.isDeleted = 0 ORDER BY ct.id";
            try (PreparedStatement ps = c.prepareStatement(medSql)) {
                ps.setInt(1, ticket.id());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        var qty = rs.getBigDecimal("soLuongKe");
                        String qtyStr = qty == null ? "1" : qty.stripTrailingZeros().toPlainString();
                        String instr = joinNonBlank(" - ", rs.getString("duongDung"), rs.getString("lieuDung"), rs.getString("huongDan"));
                        meds.add(new PrescriptionItem(
                                safe(rs.getString("tenItem")), qtyStr, safe(rs.getString("dvt")), instr));
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu chi tiết phiếu in.", ex);
        }

        return new PrescriptionData(
                pName, pCode, birthYear, gender, bhyt, diagnosis, meds, doctor);
    }

    public static ClinicalOrderData loadClinicalOrderData(Phieu ticket, TruyVan scope) {
        String pCode = safe(ticket.patientCode());
        String pName = safe(ticket.patientName()).toUpperCase(Locale.ROOT);
        String birthYear = "", age = "", gender = "", bhyt = "", expiry = "", address = "", dept = safe(ticket.department());
        String diagnosis = "", invoiceCode = "", daysLeft = "";
        String orderTime = ticket.date() != null ? ticket.date().format(ORDER_TIME) : LocalDateTime.now().format(ORDER_TIME);
        List<OrderItem> items = new ArrayList<>();

        try (Connection c = SqlConnection.getConnection()) {
            String visitSql = "SELECT bn.maBenhNhanFormat, bn.ho + N' ' + bn.ten AS hoTen, bn.ngaySinh, bn.gioiTinh, bn.diaChi, "
                    + "ISNULL(k.tenKhoa, N'Khoa Khám Bệnh') AS tenKhoa, "
                    + "(SELECT TOP 1 h.soHoaDon FROM dbo.HoaDon h WHERE h.maLuotKham = lk.id AND h.isDeleted = 0 "
                    + "AND h.trangThai <> 'DA_HUY' AND h.maCoSo = lk.maCoSo AND h.maBenhNhan = lk.maBenhNhan ORDER BY h.id DESC) AS soHoaDon, "
                    + "insurance.soBaoHiem, insurance.ngayHetHan "
                    + "FROM dbo.LuotKham lk JOIN dbo.BenhNhan bn ON bn.id = lk.maBenhNhan LEFT JOIN dbo.Khoa k ON k.id = lk.maKhoa "
                    + "OUTER APPLY (SELECT TOP 1 bh.soBaoHiem, bh.ngayHetHan FROM dbo.BaoHiem bh WHERE bh.maBenhNhan = bn.id AND bh.isDeleted = 0 "
                    + "AND lk.doiTuongKham = 'BHYT' AND bh.loaiBaoHiem = 'BHYT' "
                    + "AND (bh.ngayBatDau IS NULL OR bh.ngayBatDau <= lk.ngayKham) AND bh.ngayHetHan >= lk.ngayKham ORDER BY bh.id DESC) insurance "
                    + "WHERE lk.id = ? AND lk.isDeleted = 0 AND bn.isDeleted = 0" + scopeFilter("lk", scope);
            try (PreparedStatement ps = c.prepareStatement(visitSql)) {
                ps.setInt(1, ticket.visitId());
                bindScope(ps, 2, scope);
                try (ResultSet rs = ps.executeQuery()) {
                    requireTicket(rs);
                    pCode = safe(rs.getString("maBenhNhanFormat"));
                    pName = safe(rs.getString("hoTen")).toUpperCase(Locale.ROOT);
                    Date dob = rs.getDate("ngaySinh");
                    if (dob != null) {
                        birthYear = String.valueOf(dob.toLocalDate().getYear());
                        age = String.valueOf(Math.max(0, LocalDate.now().getYear() - dob.toLocalDate().getYear()));
                    }
                    gender = formatGender(rs.getString("gioiTinh"));
                    address = safe(rs.getString("diaChi"));
                    dept = safe(rs.getString("tenKhoa"));
                    invoiceCode = safe(rs.getString("soHoaDon"));
                    bhyt = safe(rs.getString("soBaoHiem"));
                    Date exp = rs.getDate("ngayHetHan");
                    if (exp != null) {
                        expiry = exp.toLocalDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                        long days = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), exp.toLocalDate());
                        daysLeft = days >= 0 ? ("Còn " + days + " ngày") : "Hết hạn";
                    }
                }
            }
            diagnosis = ticket.visitId() > 0 ? loadDiagnosis(c, ticket.visitId()) : "";
            String ordSql = "SELECT dv.tenDichVu, ISNULL(dv.nhomDichVu, dv.loaiDichVu) AS nhom, cd.soLuong, ISNULL(cd.ketLuan, N'') AS ghiChu "
                    + "FROM dbo.ChiDinhDichVu cd JOIN dbo.DanhMucDichVu dv ON dv.id = cd.maDichVu "
                    + "WHERE cd.maLuotKham = ? AND cd.id = ? AND cd.isDeleted = 0 AND ISNULL(cd.trangThai, N'') <> N'DA_HUY'";
            try (PreparedStatement ps = c.prepareStatement(ordSql)) {
                ps.setInt(1, ticket.visitId());
                ps.setInt(2, ticket.id());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        var qty = rs.getBigDecimal("soLuong");
                        String qtyStr = qty == null ? "1" : qty.stripTrailingZeros().toPlainString();
                        items.add(new OrderItem(
                                safe(rs.getString("nhom")), safe(rs.getString("tenDichVu")), qtyStr, "Lần", safe(rs.getString("ghiChu"))));
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu chi tiết phiếu in.", ex);
        }

        if (items.isEmpty()) throw new IllegalStateException("Phiếu chỉ định đã thay đổi hoặc không còn dữ liệu.");

        return new ClinicalOrderData(
                pCode, pName, birthYear, age, gender, bhyt, expiry, address, dept, diagnosis,
                "BA-" + ticket.visitId(), pCode, invoiceCode, daysLeft, orderTime, items);
    }

    public static MedicalRecordData loadMedicalRecordData(Phieu ticket, TruyVan scope) {
        try {
            var record = readMedicalRecord(ticket.visitId(), scope.facilityId(), scope.departmentId(), true);
            if (record == null) throw new IllegalStateException("Phiếu đã thay đổi hoặc nằm ngoài phạm vi làm việc.");
            return record.document();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu chi tiết phiếu in.", ex);
        }
    }

    public record LichHenIn(String code, String name, String age, String gender, String address,
                            String appointmentTime, String instructions, String date, String doctor) {}

    public static LichHenIn loadAppointment(Phieu ticket, TruyVan scope) {
        String code = safe(ticket.patientCode());
        String name = safe(ticket.patientName()).toUpperCase(Locale.ROOT);
        String age = "", gender = "", address = "";
        String appointTime = ticket.date() != null ? ticket.date().format(TIME_VN) : "";
        String instructions = safe(ticket.details().get("Lý do hẹn"));
        String date = LocalDate.now().format(DATE_VN);
        String doctor = safe(ticket.author());

        try (Connection c = SqlConnection.getConnection()) {
            String sql = "SELECT bn.maBenhNhanFormat, bn.ho + N' ' + bn.ten AS hoTen, bn.ngaySinh, bn.gioiTinh, bn.diaChi, "
                    + "lh.thoiGianBatDau, lh.lyDo, ISNULL(bs.ho + N' ' + bs.ten, N'') AS bacSi "
                    + "FROM dbo.LichHen lh JOIN dbo.BenhNhan bn ON bn.id = lh.maBenhNhan "
                    + "LEFT JOIN dbo.NhanVien bs ON bs.id = lh.maBacSi "
                    + "WHERE lh.id = ? AND lh.isDeleted = 0 AND bn.isDeleted = 0" + scopeFilter("lh", scope);
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, ticket.id());
                bindScope(ps, 2, scope);
                try (ResultSet rs = ps.executeQuery()) {
                    requireTicket(rs);
                    code = safe(rs.getString("maBenhNhanFormat"));
                    name = safe(rs.getString("hoTen")).toUpperCase(Locale.ROOT);
                    Date dob = rs.getDate("ngaySinh");
                    if (dob != null) age = String.valueOf(Math.max(0, LocalDate.now().getYear() - dob.toLocalDate().getYear()));
                    gender = formatGender(rs.getString("gioiTinh"));
                    address = safe(rs.getString("diaChi"));
                    Timestamp at = rs.getTimestamp("thoiGianBatDau");
                    if (at != null) appointTime = at.toLocalDateTime().format(TIME_VN);
                    String lyDo = safe(rs.getString("lyDo"));
                    if (!lyDo.isBlank()) instructions = lyDo;
                    String bs = safe(rs.getString("bacSi"));
                    if (!bs.isBlank()) doctor = bs;
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu chi tiết phiếu in.", ex);
        }

        return new LichHenIn(code, name, age, gender, address, appointTime, instructions, date, doctor);
    }

    private static String scopeFilter(String alias, TruyVan scope) {
        return " AND " + alias + ".maCoSo = ?" + (scope.departmentId() == null ? "" : " AND " + alias + ".maKhoa = ?");
    }

    private static void bindScope(PreparedStatement statement, int first, TruyVan scope) throws SQLException {
        statement.setInt(first, scope.facilityId());
        if (scope.departmentId() != null) statement.setInt(first + 1, scope.departmentId());
    }

    private static void requireTicket(ResultSet rows) throws SQLException {
        if (!rows.next()) throw new IllegalStateException("Phiếu đã thay đổi hoặc nằm ngoài phạm vi làm việc.");
    }

    private static String formatGender(String g) {
        return switch (safe(g).toUpperCase(Locale.ROOT)) {
            case "M", "NAM" -> "Nam";
            case "F", "NU", "NỮ" -> "Nữ";
            default -> "";
        };
    }

    private static String safe(String s) { return s == null ? "" : s.trim(); }
}

package vn.clinicmanagement.infrastructure.persistence.baocao;

import vn.clinicmanagement.application.reports.interfaces.IDocBenhAnDienTu.RecordData;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Phieu;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.TruyVan;
import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.*;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PhieuInLamSangRepository {
    private PhieuInLamSangRepository() {}

    private static final DateTimeFormatter NGAY_VIET_NAM = DateTimeFormatter.ofPattern("'Ngày' dd 'tháng' MM 'năm' yyyy");
    private static final DateTimeFormatter THOI_GIAN_VIET_NAM = DateTimeFormatter.ofPattern("HH 'giờ' mm 'ngày' dd 'tháng' MM 'năm' yyyy");
    private static final DateTimeFormatter THOI_GIAN_CHI_DINH = DateTimeFormatter.ofPattern("HH:mm, 'ngày' dd 'tháng' MM 'năm' yyyy");

    public static MedicalRecordData getBenhAn(int visitId) {
        return getBenhAn(visitId, null, null);
    }

    public static MedicalRecordData getBenhAn(int visitId, Integer facilityId, Integer departmentId) {
        try {
            var banGhi = readBenhAn(visitId, facilityId, departmentId != null && departmentId == 0 ? null : departmentId, false);
            return banGhi == null ? null : banGhi.chungTu();
        } catch (SQLException ignored) {
            return null;
        }
    }

    public static RecordData getBenhAnTrongPhamVi(int visitId, int facilityId, int departmentId) {
        if (visitId <= 0 || facilityId <= 0 || departmentId < 0) return null;
        try {
            return readBenhAn(visitId, facilityId, departmentId == 0 ? null : departmentId, true);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đọc dữ liệu bệnh án.", ex);
        }
    }

    public static MedicalRecordData getBenhAnTheoBacSi(int visitId, int facilityId, int departmentId, int doctorId) {
        if (visitId <= 0 || facilityId <= 0 || departmentId <= 0 || doctorId <= 0) return null;
        try {
            var record = readBenhAn(visitId, facilityId, departmentId, true, doctorId);
            return record == null ? null : record.chungTu();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể đọc dữ liệu bệnh án.", ex);
        }
    }

    private static RecordData readBenhAn(int visitId, Integer facilityId, Integer departmentId,
                                                 boolean matchInsuranceToVisit) throws SQLException {
        return readBenhAn(visitId, facilityId, departmentId, matchInsuranceToVisit, null);
    }

    private static RecordData readBenhAn(int visitId, Integer facilityId, Integer departmentId,
                                         boolean matchInsuranceToVisit, Integer doctorId) throws SQLException {
        if (visitId <= 0) return null;
        String baoHiemDieuKien = matchInsuranceToVisit ? """
                AND lk.doiTuongKham = 'BHYT' AND bh.loaiBaoHiem = 'BHYT'
                AND (bh.ngayBatDau IS NULL OR bh.ngayBatDau <= lk.ngayKham)
                AND bh.ngayHetHan >= lk.ngayKham
                """ : "";
        String sql = """
                SELECT bn.maBenhNhanFormat, bn.ho + N' ' + bn.ten AS hoTen, bn.ngaySinh, bn.gioiTinh, bn.diaChi,
                       lk.lyDoKham, lk.quaTrinhBenhLy, lk.tienSuBanThan, lk.tienSuGiaDinh, lk.khamToanThan,
                       lk.khamBoPhan, lk.huongDieuTri, lk.loiDanBacSi, lk.tomTatBenhAn, lk.trangThai,
                       lk.maBacSi, lk.emrLocked, lk.hinhThucDieuTri, cs.tenCoSo, insurance.soBaoHiem, diagnosis.summary
                FROM dbo.LuotKham lk
                JOIN dbo.BenhNhan bn ON bn.id = lk.maBenhNhan
                JOIN dbo.CoSo cs ON cs.id = lk.maCoSo
                OUTER APPLY (
                    SELECT TOP (1) bh.soBaoHiem FROM dbo.BaoHiem bh
                    WHERE bh.maBenhNhan = bn.id AND bh.isDeleted = 0
                """ + baoHiemDieuKien + """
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
                    + (departmentId == null ? "" : " AND lk.maKhoa = ?")
                    + (doctorId == null ? "" : " AND lk.maBacSi = ?");
        try (Connection c = SqlConnection.getConnection(); PreparedStatement lenhTruyVan = c.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, visitId);
            int thamSo = 2;
            if (facilityId != null) lenhTruyVan.setInt(thamSo++, facilityId);
            if (departmentId != null) lenhTruyVan.setInt(thamSo++, departmentId);
            if (doctorId != null) lenhTruyVan.setInt(thamSo, doctorId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) return null;
                Date ngaySinh2 = ketQuaTruyVan.getDate("ngaySinh");
                String gioiTinh2 = switch (safe(ketQuaTruyVan.getString("gioiTinh")).toUpperCase(Locale.ROOT)) {
                    case "M", "NAM" -> "Nam";
                    case "F", "NU", "NỮ" -> "Nữ";
                    default -> "";
                };
                var taiLieu = new MedicalRecordData(
                        safe(ketQuaTruyVan.getString("hoTen")).toUpperCase(Locale.ROOT), safe(ketQuaTruyVan.getString("maBenhNhanFormat")),
                        ngaySinh2 == null ? "" : String.valueOf(ngaySinh2.toLocalDate().getYear()), gioiTinh2,
                        safe(ketQuaTruyVan.getString("soBaoHiem")), safe(ketQuaTruyVan.getString("diaChi")), "BA-" + visitId,
                        safe(ketQuaTruyVan.getString("lyDoKham")), safe(ketQuaTruyVan.getString("quaTrinhBenhLy")),
                        safe(ketQuaTruyVan.getString("tienSuBanThan")), safe(ketQuaTruyVan.getString("tienSuGiaDinh")),
                        joinNonBlank("\n", ketQuaTruyVan.getString("khamToanThan"), ketQuaTruyVan.getString("khamBoPhan")),
                        safe(ketQuaTruyVan.getString("summary")), joinNonBlank("\n", ketQuaTruyVan.getString("huongDieuTri"), ketQuaTruyVan.getString("loiDanBacSi")),
                        safe(ketQuaTruyVan.getString("tomTatBenhAn")));
                return new RecordData(taiLieu, safe(ketQuaTruyVan.getString("trangThai")), ketQuaTruyVan.getBoolean("emrLocked"),
                        "NGOAI_TRU".equalsIgnoreCase(ketQuaTruyVan.getString("hinhThucDieuTri")), safe(ketQuaTruyVan.getString("tenCoSo")),
                        ketQuaTruyVan.getObject("maBacSi", Integer.class));
            }
        }
    }

    private static String getChanDoan(Connection c, int visitId) {
        String sql = "SELECT cd.chanDoanText, icd.maICD FROM dbo.ChanDoan cd "
                + "LEFT JOIN dbo.ICD icd ON cd.maICD = icd.id "
                + "WHERE cd.maLuotKham = ? AND cd.isDeleted = 0 ORDER BY cd.laChinh DESC, cd.id DESC";
        List<String> cacPhan = new ArrayList<>();
        try (PreparedStatement lenhTruyVan = c.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, visitId);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    String ma = safe(ketQuaTruyVan.getString("maICD"));
                    String vanBan = safe(ketQuaTruyVan.getString("chanDoanText"));
                    if (!vanBan.isBlank()) cacPhan.add(ma.isBlank() ? vanBan : (ma + " - " + vanBan));
                }
            }
        } catch (SQLException ignored) {}
        return String.join("; ", cacPhan);
    }

    private static String joinNonBlank(String sep, String... items) {
        List<String> dauRa = new ArrayList<>();
        for (String phanTu : items) {
            if (phanTu != null && !phanTu.isBlank()) dauRa.add(phanTu.trim());
        }
        return String.join(sep, dauRa);
    }

    public static PrescriptionData getDuLieuInDonThuoc(Phieu ticket, TruyVan scope) {
        String tenBenhNhan = safe(ticket.tenBenhNhan()).toUpperCase(Locale.ROOT);
        String maBenhNhan2 = safe(ticket.maBenhNhan());
        String namSinh = "", gioiTinh2 = "", bhyt = "", chanDoan = "";
        String bacSi2 = safe(ticket.nguoiTao());
        List<PrescriptionItem> meds = new ArrayList<>();

        try (Connection c = SqlConnection.getConnection()) {
            String sqlTieuDe = "SELECT bn.maBenhNhanFormat, bn.ho + N' ' + bn.ten AS hoTen, bn.ngaySinh, bn.gioiTinh, "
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
            try (PreparedStatement lenhTruyVan = c.prepareStatement(sqlTieuDe)) {
                lenhTruyVan.setInt(1, ticket.id());
                lenhTruyVan.setInt(2, ticket.idLuotKham());
                bindScope(lenhTruyVan, 3, scope);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    checkPhieuIn(ketQuaTruyVan);
                    maBenhNhan2 = safe(ketQuaTruyVan.getString("maBenhNhanFormat"));
                    tenBenhNhan = safe(ketQuaTruyVan.getString("hoTen")).toUpperCase(Locale.ROOT);
                    Date ngaySinh2 = ketQuaTruyVan.getDate("ngaySinh");
                    if (ngaySinh2 != null) namSinh = String.valueOf(ngaySinh2.toLocalDate().getYear());
                    gioiTinh2 = formatGioiTinh(ketQuaTruyVan.getString("gioiTinh"));
                    bhyt = safe(ketQuaTruyVan.getString("soBaoHiem"));
                    String bs = safe(ketQuaTruyVan.getString("bacSi"));
                    if (!bs.isBlank()) bacSi2 = bs;
                }
            }
            chanDoan = ticket.idLuotKham() > 0 ? getChanDoan(c, ticket.idLuotKham()) : "";
            String medSql = "SELECT it.tenItem, ISNULL(it.donViCoBan, N'Viên') AS dvt, ct.soLuongKe, "
                    + "ISNULL(ct.lieuDung, N'') AS lieuDung, ISNULL(ct.huongDan, N'') AS huongDan, ISNULL(ct.duongDung, N'') AS duongDung "
                    + "FROM dbo.ChiTietDonThuoc ct JOIN dbo.Item it ON it.id = ct.maItem "
                    + "WHERE ct.maDonThuoc = ? AND ct.isDeleted = 0 ORDER BY ct.id";
            try (PreparedStatement lenhTruyVan = c.prepareStatement(medSql)) {
                lenhTruyVan.setInt(1, ticket.id());
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    while (ketQuaTruyVan.next()) {
                        var qty = ketQuaTruyVan.getBigDecimal("soLuongKe");
                        String qtyStr = qty == null ? "1" : qty.stripTrailingZeros().toPlainString();
                        String instr = joinNonBlank(" - ", ketQuaTruyVan.getString("duongDung"), ketQuaTruyVan.getString("lieuDung"), ketQuaTruyVan.getString("huongDan"));
                        meds.add(new PrescriptionItem(
                                safe(ketQuaTruyVan.getString("tenItem")), qtyStr, safe(ketQuaTruyVan.getString("dvt")), instr));
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu chi tiết phiếu in.", ex);
        }

        return new PrescriptionData(
                tenBenhNhan, maBenhNhan2, namSinh, gioiTinh2, bhyt, chanDoan, meds, bacSi2);
    }

    public static ClinicalOrderData getDuLieuPhieuChiDinh(Phieu ticket, TruyVan scope) {
        String maBenhNhan2 = safe(ticket.maBenhNhan());
        String tenBenhNhan = safe(ticket.tenBenhNhan()).toUpperCase(Locale.ROOT);
        String namSinh = "", tuoi = "", gioiTinh2 = "", bhyt = "", hanDung = "", diaChi2 = "", dept = safe(ticket.khoa());
        String chanDoan = "", maHoaDon = "", soNgayTrai = "";
        String thoiGianChiDinh = ticket.ngay() != null ? ticket.ngay().format(THOI_GIAN_CHI_DINH) : LocalDateTime.now().format(THOI_GIAN_CHI_DINH);
        List<OrderItem> cacPhanTu = new ArrayList<>();

        try (Connection c = SqlConnection.getConnection()) {
            String sqlLuotKham = "SELECT bn.maBenhNhanFormat, bn.ho + N' ' + bn.ten AS hoTen, bn.ngaySinh, bn.gioiTinh, bn.diaChi, "
                    + "ISNULL(k.tenKhoa, N'Khoa Khám Bệnh') AS tenKhoa, "
                    + "(SELECT TOP 1 h.soHoaDon FROM dbo.HoaDon h WHERE h.maLuotKham = lk.id AND h.isDeleted = 0 "
                    + "AND h.trangThai <> 'DA_HUY' AND h.maCoSo = lk.maCoSo AND h.maBenhNhan = lk.maBenhNhan ORDER BY h.id DESC) AS soHoaDon, "
                    + "insurance.soBaoHiem, insurance.ngayHetHan "
                    + "FROM dbo.LuotKham lk JOIN dbo.BenhNhan bn ON bn.id = lk.maBenhNhan LEFT JOIN dbo.Khoa k ON k.id = lk.maKhoa "
                    + "OUTER APPLY (SELECT TOP 1 bh.soBaoHiem, bh.ngayHetHan FROM dbo.BaoHiem bh WHERE bh.maBenhNhan = bn.id AND bh.isDeleted = 0 "
                    + "AND lk.doiTuongKham = 'BHYT' AND bh.loaiBaoHiem = 'BHYT' "
                    + "AND (bh.ngayBatDau IS NULL OR bh.ngayBatDau <= lk.ngayKham) AND bh.ngayHetHan >= lk.ngayKham ORDER BY bh.id DESC) insurance "
                    + "WHERE lk.id = ? AND lk.isDeleted = 0 AND bn.isDeleted = 0" + scopeFilter("lk", scope);
            try (PreparedStatement lenhTruyVan = c.prepareStatement(sqlLuotKham)) {
                lenhTruyVan.setInt(1, ticket.idLuotKham());
                bindScope(lenhTruyVan, 2, scope);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    checkPhieuIn(ketQuaTruyVan);
                    maBenhNhan2 = safe(ketQuaTruyVan.getString("maBenhNhanFormat"));
                    tenBenhNhan = safe(ketQuaTruyVan.getString("hoTen")).toUpperCase(Locale.ROOT);
                    Date ngaySinh2 = ketQuaTruyVan.getDate("ngaySinh");
                    if (ngaySinh2 != null) {
                        namSinh = String.valueOf(ngaySinh2.toLocalDate().getYear());
                        tuoi = String.valueOf(Math.max(0, LocalDate.now().getYear() - ngaySinh2.toLocalDate().getYear()));
                    }
                    gioiTinh2 = formatGioiTinh(ketQuaTruyVan.getString("gioiTinh"));
                    diaChi2 = safe(ketQuaTruyVan.getString("diaChi"));
                    dept = safe(ketQuaTruyVan.getString("tenKhoa"));
                    maHoaDon = safe(ketQuaTruyVan.getString("soHoaDon"));
                    bhyt = safe(ketQuaTruyVan.getString("soBaoHiem"));
                    Date exp = ketQuaTruyVan.getDate("ngayHetHan");
                    if (exp != null) {
                        hanDung = exp.toLocalDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                        long soNgay = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), exp.toLocalDate());
                        soNgayTrai = soNgay >= 0 ? ("Còn " + soNgay + " ngày") : "Hết hạn";
                    }
                }
            }
            chanDoan = ticket.idLuotKham() > 0 ? getChanDoan(c, ticket.idLuotKham()) : "";
            String ordSql = "SELECT dv.tenDichVu, ISNULL(dv.nhomDichVu, dv.loaiDichVu) AS nhom, cd.soLuong, ISNULL(cd.ketLuan, N'') AS ghiChu "
                    + "FROM dbo.ChiDinhDichVu cd JOIN dbo.DanhMucDichVu dv ON dv.id = cd.maDichVu "
                    + "WHERE cd.maLuotKham = ? AND cd.id = ? AND cd.isDeleted = 0 AND ISNULL(cd.trangThai, N'') <> N'DA_HUY'";
            try (PreparedStatement lenhTruyVan = c.prepareStatement(ordSql)) {
                lenhTruyVan.setInt(1, ticket.idLuotKham());
                lenhTruyVan.setInt(2, ticket.id());
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    while (ketQuaTruyVan.next()) {
                        var qty = ketQuaTruyVan.getBigDecimal("soLuong");
                        String qtyStr = qty == null ? "1" : qty.stripTrailingZeros().toPlainString();
                        cacPhanTu.add(new OrderItem(
                                safe(ketQuaTruyVan.getString("nhom")), safe(ketQuaTruyVan.getString("tenDichVu")), qtyStr, "Lần", safe(ketQuaTruyVan.getString("ghiChu"))));
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu chi tiết phiếu in.", ex);
        }

        if (cacPhanTu.isEmpty()) throw new IllegalStateException("Phiếu chỉ định đã thay đổi hoặc không còn dữ liệu.");

        return new ClinicalOrderData(
                maBenhNhan2, tenBenhNhan, namSinh, tuoi, gioiTinh2, bhyt, hanDung, diaChi2, dept, chanDoan,
                "BA-" + ticket.idLuotKham(), maBenhNhan2, maHoaDon, soNgayTrai, thoiGianChiDinh, cacPhanTu);
    }

    public static MedicalRecordData getDuLieuInBenhAn(Phieu ticket, TruyVan scope) {
        try {
            var banGhi = readBenhAn(ticket.idLuotKham(), scope.idCoSo(), scope.idKhoa(), true);
            if (banGhi == null) throw new IllegalStateException("Phiếu đã thay đổi hoặc nằm ngoài phạm vi làm việc.");
            return banGhi.chungTu();
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu chi tiết phiếu in.", ex);
        }
    }

    public record LichHenIn(String code, String name, String age, String gender, String address,
                            String appointmentTime, String instructions, String date, String doctor) {}

    public static LichHenIn getLichHenInPhieu(Phieu ticket, TruyVan scope) {
        String ma = safe(ticket.maBenhNhan());
        String ten2 = safe(ticket.tenBenhNhan()).toUpperCase(Locale.ROOT);
        String tuoi = "", gioiTinh2 = "", diaChi2 = "";
        String thoiGianBoNhiem = ticket.ngay() != null ? ticket.ngay().format(THOI_GIAN_VIET_NAM) : "";
        String huongDan2 = safe(ticket.chiTiet().get("Lý do hẹn"));
        String ngay = LocalDate.now().format(NGAY_VIET_NAM);
        String bacSi2 = safe(ticket.nguoiTao());

        try (Connection c = SqlConnection.getConnection()) {
            String sql = "SELECT bn.maBenhNhanFormat, bn.ho + N' ' + bn.ten AS hoTen, bn.ngaySinh, bn.gioiTinh, bn.diaChi, "
                    + "lh.thoiGianBatDau, lh.lyDo, ISNULL(bs.ho + N' ' + bs.ten, N'') AS bacSi "
                    + "FROM dbo.LichHen lh JOIN dbo.BenhNhan bn ON bn.id = lh.maBenhNhan "
                    + "LEFT JOIN dbo.NhanVien bs ON bs.id = lh.maBacSi "
                    + "WHERE lh.id = ? AND lh.isDeleted = 0 AND bn.isDeleted = 0" + scopeFilter("lh", scope);
            try (PreparedStatement lenhTruyVan = c.prepareStatement(sql)) {
                lenhTruyVan.setInt(1, ticket.id());
                bindScope(lenhTruyVan, 2, scope);
                try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    checkPhieuIn(ketQuaTruyVan);
                    ma = safe(ketQuaTruyVan.getString("maBenhNhanFormat"));
                    ten2 = safe(ketQuaTruyVan.getString("hoTen")).toUpperCase(Locale.ROOT);
                    Date ngaySinh2 = ketQuaTruyVan.getDate("ngaySinh");
                    if (ngaySinh2 != null) tuoi = String.valueOf(Math.max(0, LocalDate.now().getYear() - ngaySinh2.toLocalDate().getYear()));
                    gioiTinh2 = formatGioiTinh(ketQuaTruyVan.getString("gioiTinh"));
                    diaChi2 = safe(ketQuaTruyVan.getString("diaChi"));
                    Timestamp at = ketQuaTruyVan.getTimestamp("thoiGianBatDau");
                    if (at != null) thoiGianBoNhiem = at.toLocalDateTime().format(THOI_GIAN_VIET_NAM);
                    String lyDo = safe(ketQuaTruyVan.getString("lyDo"));
                    if (!lyDo.isBlank()) huongDan2 = lyDo;
                    String bs = safe(ketQuaTruyVan.getString("bacSi"));
                    if (!bs.isBlank()) bacSi2 = bs;
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được dữ liệu chi tiết phiếu in.", ex);
        }

        return new LichHenIn(ma, ten2, tuoi, gioiTinh2, diaChi2, thoiGianBoNhiem, huongDan2, ngay, bacSi2);
    }

    // Tao dieu kien loc phieu in theo co so va khoa
    private static String scopeFilter(String alias, TruyVan scope) {
        return " AND " + alias + ".maCoSo = ?" + (scope.idKhoa() == null ? "" : " AND " + alias + ".maKhoa = ?");
    }

    private static void bindScope(PreparedStatement statement, int first, TruyVan scope) throws SQLException {
        statement.setInt(first, scope.idCoSo());
        if (scope.idKhoa() != null) statement.setInt(first + 1, scope.idKhoa());
    }

    private static void checkPhieuIn(ResultSet rows) throws SQLException {
        if (!rows.next()) throw new IllegalStateException("Phiếu đã thay đổi hoặc nằm ngoài phạm vi làm việc.");
    }

    private static String formatGioiTinh(String g) {
        return switch (safe(g).toUpperCase(Locale.ROOT)) {
            case "M", "NAM" -> "Nam";
            case "F", "NU", "NỮ" -> "Nữ";
            default -> "";
        };
    }

    private static String safe(String s) { return s == null ? "" : s.trim(); }
}

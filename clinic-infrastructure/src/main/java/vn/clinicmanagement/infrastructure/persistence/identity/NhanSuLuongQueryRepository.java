package vn.clinicmanagement.infrastructure.persistence.identity;

import vn.clinicmanagement.application.hr.ports.NhanSuLuongPort.PayrollPeriodOption;
import vn.clinicmanagement.application.hr.ports.NhanSuLuongPort.PayrollPeriodSummary;
import vn.clinicmanagement.application.hr.ports.NhanSuLuongPort.PayrollRow;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.JdbcTemplateHoTro;
import vn.clinicmanagement.infrastructure.persistence.support.ResultSetDocHoTro;

import java.time.LocalDate;
import java.util.List;

/** Truy vấn danh sách kỳ lương và bảng lương cho phân hệ Nhân sự. */
final class NhanSuLuongQueryRepository {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    NhanSuLuongQueryRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = connections;
    }

    List<PayrollPeriodOption> listPayrollPeriods() {
        String sql = "SELECT id, tenKy, thang, nam, daChot FROM dbo.KyLuong WHERE isDeleted = 0 ORDER BY nam DESC, thang DESC, id DESC";
        return List.copyOf(JdbcTemplateHoTro.queryList(nguonKetNoiThanhVien, sql, null,
                rs -> new PayrollPeriodOption(
                        rs.getInt("id"), ResultSetDocHoTro.text(rs, "tenKy"),
                        rs.getInt("thang"), rs.getInt("nam"), rs.getBoolean("daChot")),
                "Không thể tải danh sách kỳ lương."));
    }

    List<PayrollPeriodSummary> listPayrollPeriodSummaries() {
        String sql = """
                SELECT k.id, k.tenKy, k.thang, k.nam, k.tuNgay, k.denNgay, k.daChot,
                       COUNT(bl.id) empCount,
                       ISNULL(SUM(bl.thucLinh), 0) totalNet
                FROM dbo.KyLuong k
                LEFT JOIN dbo.BangLuong bl ON bl.maKyLuong = k.id AND bl.isDeleted = 0
                WHERE k.isDeleted = 0
                GROUP BY k.id, k.tenKy, k.thang, k.nam, k.tuNgay, k.denNgay, k.daChot
                ORDER BY k.nam DESC, k.thang DESC, k.id DESC
                """;
        return List.copyOf(JdbcTemplateHoTro.queryList(nguonKetNoiThanhVien, sql, null, rs -> {
            LocalDate tuD = ResultSetDocHoTro.localDate(rs, "tuNgay");
            LocalDate toD = ResultSetDocHoTro.localDate(rs, "denNgay");
            LocalDate duPhong = LocalDate.of(rs.getInt("nam"), rs.getInt("thang"), 1);
            return new PayrollPeriodSummary(
                    rs.getInt("id"), ResultSetDocHoTro.text(rs, "tenKy"),
                    rs.getInt("thang"), rs.getInt("nam"),
                    tuD != null ? tuD : duPhong,
                    toD != null ? toD : duPhong,
                    rs.getBoolean("daChot"), rs.getInt("empCount"),
                    ResultSetDocHoTro.money(rs, "totalNet"));
        }, "Không thể tải tổng hợp kỳ lương."));
    }

    List<PayrollRow> listPayroll(int periodId) {
        String sql = """
                SELECT bl.id, ISNULL(nv.maNhanVien, N'') maNhanVien,
                       LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) fullName,
                       ISNULL(cv.tenChucVu, N'') tenChucVu,
                       ISNULL(bl.luongCoBan, 0) luongCoBan,
                       ISNULL(bl.heSoLuong, 1) heSoLuong,
                       ISNULL(bl.tongPhuCap, 0) tongPhuCap,
                       ISNULL(bl.tongThuLaoKham, 0) tongThuLaoKham,
                       ISNULL(bl.tongKhauTru, 0) tongKhauTru,
                       ISNULL(bl.thucLinh, 0) thucLinh,
                       ISNULL(bl.phuCapThuCong, 1) phuCapThuCong,
                       ISNULL(bl.thuLaoKhamThuCong, 1) thuLaoKhamThuCong
                FROM dbo.BangLuong bl
                JOIN dbo.NhanVien nv ON nv.id = bl.maNhanVien
                LEFT JOIN dbo.ChucVu cv ON cv.id = nv.maChucVu AND cv.isDeleted = 0
                WHERE bl.maKyLuong = ? AND bl.isDeleted = 0
                ORDER BY nv.ten, nv.ho
                """;
        return List.copyOf(JdbcTemplateHoTro.queryList(nguonKetNoiThanhVien, sql, ps -> ps.setInt(1, periodId),
                rs -> new PayrollRow(
                        rs.getInt("id"), ResultSetDocHoTro.text(rs, "maNhanVien"), ResultSetDocHoTro.text(rs, "fullName"),
                        ResultSetDocHoTro.text(rs, "tenChucVu"), ResultSetDocHoTro.money(rs, "luongCoBan"),
                        ResultSetDocHoTro.money(rs, "heSoLuong"), ResultSetDocHoTro.money(rs, "tongPhuCap"),
                        ResultSetDocHoTro.money(rs, "tongThuLaoKham"), ResultSetDocHoTro.money(rs, "tongKhauTru"),
                        ResultSetDocHoTro.money(rs, "thucLinh"),
                        rs.getBoolean("phuCapThuCong"), rs.getBoolean("thuLaoKhamThuCong")),
                "Không thể tải bảng lương."));
    }
}

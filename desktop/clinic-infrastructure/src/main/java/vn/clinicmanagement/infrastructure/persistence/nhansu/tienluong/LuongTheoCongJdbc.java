package vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong;

import vn.clinicmanagement.domain.payroll.TinhLuongTheoCong;
import vn.clinicmanagement.domain.payroll.TinhLuongTheoCong.*;
import java.math.BigDecimal;
import java.sql.*;
import java.time.*;
import java.util.*;

/** Loads factual attendance and applies the shared work-based calculator for both calculate and adjust. */
final class LuongTheoCongJdbc {
    private LuongTheoCongJdbc() {}
    private record Employee(int lineId,int employeeId,LocalDate hire,LocalDate exit,BigDecimal base,BigDecimal factor,
                            BigDecimal allowance,ChinhSach policy,GhiTay existing) {}

    static int update(Connection connection,YearMonth month,int periodId,Integer lineId,int actor,
                      LocalDateTime asOf,GhiTay explicitManual) throws SQLException {
        List<Employee> employees=load(connection,periodId,lineId);
        for(var employee:employees) {
            var attendance=attendance(connection,employee.employeeId(),month);
            long visits=visits(connection,employee,month,asOf);
            GhiTay manual=explicitManual==null?employee.existing():explicitManual;
            var result=TinhLuongTheoCong.tinh(month,asOf,employee.hire(),employee.exit(),employee.base(),employee.factor(),
                    employee.allowance(),visits,employee.policy(),attendance,manual);
            try(var statement=connection.prepareStatement("""
                    UPDATE dbo.BangLuong SET luongCoBan=?,heSoLuong=?,tongPhuCap=?,tongThuLaoKham=?,tongKhauTru=?,thucLinh=?,
                        phuCapThuCong=?,thuLaoKhamThuCong=?,khauTruThuCong=?,
                        updatedAt=SYSUTCDATETIME(),updatedBy=?,version=version+1
                    OUTPUT INSERTED.id
                    WHERE id=? AND maKyLuong=? AND isDeleted=0
                    """)) {
                statement.setBigDecimal(1,employee.base());statement.setBigDecimal(2,employee.factor());
                statement.setBigDecimal(3,result.phuCap());statement.setBigDecimal(4,result.thuLao());
                statement.setBigDecimal(5,result.khauTru());statement.setBigDecimal(6,result.thucLinh());
                statement.setBoolean(7,manual.phuCap()!=null);statement.setBoolean(8,manual.thuLao()!=null);statement.setBoolean(9,manual.khauTru()!=null);
                statement.setInt(10,actor);statement.setInt(11,employee.lineId());statement.setInt(12,periodId);
                try (var saved = statement.executeQuery()) {
                    if (!saved.next() || saved.getInt(1) != employee.lineId() || saved.next())
                        throw new SQLException("Dòng lương đã thay đổi trong khi tính.");
                }
            }
        }
        return employees.size();
    }

    private static List<Employee> load(Connection connection,int periodId,Integer lineId) throws SQLException {
        String sql="""
                SELECT b.id,n.id employeeId,n.ngayVaoLam,n.ngayNghiViec,
                    COALESCE(n.luongCoBan,0) base,COALESCE(n.heSoLuong,1) factor,COALESCE(n.phuCap,0) allowance,
                    COALESCE(p.soNgayCongChuan,26) days,COALESCE(p.soGioCongChuan,208) hours,
                    COALESCE(p.heSoTangCa,1.5) overtime,COALESCE(p.donGiaLuotKham,30000) visitRate,
                    COALESCE(p.phuCapCaTruc,0) night,COALESCE(p.thuongChuyenCan,0) bonus,COALESCE(p.tyLeBhxh,0) insurance,
                    b.phuCapThuCong,b.thuLaoKhamThuCong,b.khauTruThuCong,b.tongPhuCap,b.tongThuLaoKham,b.tongKhauTru
                FROM dbo.BangLuong b WITH (UPDLOCK,HOLDLOCK)
                JOIN dbo.NhanVien n WITH (HOLDLOCK) ON n.id=b.maNhanVien
                OUTER APPLY(SELECT TOP 1 cfg.* FROM dbo.CauHinhThamSoLuong cfg WITH (HOLDLOCK)
                    WHERE cfg.isDeleted=0 AND cfg.hoatDong=1
                      AND (cfg.maVaiTro IS NULL OR EXISTS(SELECT 1 FROM dbo.NhanVienVaiTro r WHERE r.maNhanVien=n.id AND r.maVaiTro=cfg.maVaiTro AND r.isDeleted=0))
                      AND (cfg.maKhoa IS NULL OR EXISTS(SELECT 1 FROM dbo.NhanVienKhoa k WHERE k.maNhanVien=n.id AND k.maKhoa=cfg.maKhoa AND k.isDeleted=0))
                    ORDER BY CASE WHEN cfg.maVaiTro IS NOT NULL AND cfg.maKhoa IS NOT NULL THEN 0
                        WHEN cfg.maVaiTro IS NOT NULL THEN 1 WHEN cfg.maKhoa IS NOT NULL THEN 2 ELSE 3 END,cfg.id) p
                WHERE b.maKyLuong=? AND b.isDeleted=0
                """+(lineId==null?"":" AND b.id=?")+" ORDER BY b.id";
        List<Employee> result=new ArrayList<>();
        try(var statement=connection.prepareStatement(sql)) {
            statement.setInt(1,periodId);if(lineId!=null)statement.setInt(2,lineId);
            try(var row=statement.executeQuery()) {
                while(row.next()) {
                    var policy=new ChinhSach(row.getBigDecimal("days"),row.getBigDecimal("hours"),row.getBigDecimal("overtime"),
                            row.getBigDecimal("visitRate"),row.getBigDecimal("night"),row.getBigDecimal("bonus"),row.getBigDecimal("insurance"));
                    var manual=new GhiTay(row.getBoolean("phuCapThuCong")?row.getBigDecimal("tongPhuCap"):null,
                            row.getBoolean("thuLaoKhamThuCong")?row.getBigDecimal("tongThuLaoKham"):null,
                            row.getBoolean("khauTruThuCong")?row.getBigDecimal("tongKhauTru"):null);
                    result.add(new Employee(row.getInt("id"),row.getInt("employeeId"),date(row,"ngayVaoLam"),date(row,"ngayNghiViec"),
                            row.getBigDecimal("base"),row.getBigDecimal("factor"),row.getBigDecimal("allowance"),policy,manual));
                }
            }
        }
        return result;
    }
    private static List<CaCong> attendance(Connection connection,int employee,YearMonth month) throws SQLException {
        List<CaCong> result=new ArrayList<>();
        try(var statement=connection.prepareStatement("""
                SELECT l.id,l.ngayLamViec,s.tenCa,s.gioBatDau,s.gioKetThuc,c.trangThai,c.thoiGianCheckIn,c.thoiGianCheckOut
                FROM dbo.ChamCong c WITH (HOLDLOCK)
                JOIN dbo.LichLamViec l WITH (HOLDLOCK) ON l.id=c.maLichLamViec
                JOIN dbo.CaTruc s WITH (HOLDLOCK) ON s.id=l.maCaTruc
                WHERE l.maNhanVien=? AND l.isDeleted=0 AND c.isDeleted=0 AND s.isDeleted=0
                    AND l.ngayLamViec>=? AND l.ngayLamViec<?
                ORDER BY l.ngayLamViec,l.id,c.id
                """)) {
            statement.setInt(1,employee);statement.setDate(2,java.sql.Date.valueOf(month.atDay(1).minusDays(1)));
            statement.setDate(3,java.sql.Date.valueOf(month.plusMonths(1).atDay(1)));
            try(var row=statement.executeQuery()) {
                while(row.next())result.add(new CaCong(row.getInt("id"),date(row,"ngayLamViec"),row.getString("tenCa"),
                        row.getTime("gioBatDau").toLocalTime(),row.getTime("gioKetThuc").toLocalTime(),row.getString("trangThai"),
                        timestamp(row,"thoiGianCheckIn"),timestamp(row,"thoiGianCheckOut")));
            }
        }
        return result;
    }
    private static long visits(Connection connection,Employee employee,YearMonth month,LocalDateTime asOf) throws SQLException {
        LocalDateTime from=month.atDay(1).atStartOfDay(),to=month.plusMonths(1).atDay(1).atStartOfDay();
        if(employee.hire()!=null && employee.hire().atStartOfDay().isAfter(from))from=employee.hire().atStartOfDay();
        if(employee.exit()!=null && employee.exit().atStartOfDay().isBefore(to))to=employee.exit().atStartOfDay();
        if(asOf.isBefore(to))to=asOf;
        if(!from.isBefore(to))return 0;
        try(var statement=connection.prepareStatement("""
                SELECT COUNT_BIG(*) FROM dbo.LuotKham WITH (HOLDLOCK)
                WHERE maBacSi=? AND isDeleted=0 AND trangThai IN('HOAN_THANH','DA_KHAM','KET_LUAN')
                    AND thoiGianKetThucKham>=? AND thoiGianKetThucKham<?
                """)) {
            statement.setInt(1,employee.employeeId());statement.setTimestamp(2,Timestamp.valueOf(from));statement.setTimestamp(3,Timestamp.valueOf(to));
            try(var row=statement.executeQuery()){row.next();return row.getLong(1);}
        }
    }
    private static LocalDate date(ResultSet row,String column) throws SQLException {
        var date=row.getDate(column);return date==null?null:date.toLocalDate();
    }
    private static LocalDateTime timestamp(ResultSet row,String column) throws SQLException {
        var value=row.getTimestamp(column);return value==null?null:value.toLocalDateTime();
    }
}

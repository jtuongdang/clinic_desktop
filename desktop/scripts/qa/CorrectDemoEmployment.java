package vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong;

import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.*;

/** A guarded, atomic correction of the user-confirmed mailt fixture. Never an application migration. */
public class CorrectDemoEmployment {
    static String json(Connection c,String select) throws SQLException {
        StringBuilder result=new StringBuilder();
        try(var q=c.createStatement();var rows=q.executeQuery(select+" FOR JSON PATH,INCLUDE_NULL_VALUES")) {
            while(rows.next())result.append(rows.getString(1));
        }
        return result.length()==0?"[]":result.toString();
    }
    static void execute(Connection c,String sql) throws SQLException {
        try(var q=c.createStatement()) {
            boolean results=q.execute(sql);
            while(true) {
                if(results) {try(var rows=q.getResultSet()) {while(rows.next()) { /* Drain any diagnostics. */ }}}
                else if(q.getUpdateCount()==-1)break;
                results=q.getMoreResults();
            }
        }
    }
    static void exportInputs(Connection c,Path output,LocalDateTime now) throws Exception {
        var data=new LinkedHashMap<String,String>();
        data.put("asOf","\""+now+"\"");
        data.put("lines",json(c,"""
          SELECT b.*,k.thang,k.nam,n.username,n.ngayVaoLam,n.ngayNghiViec,n.luongCoBan masterBase,n.heSoLuong masterFactor,n.phuCap masterAllowance
          FROM BangLuong b JOIN KyLuong k ON k.id=b.maKyLuong JOIN NhanVien n ON n.id=b.maNhanVien
          WHERE b.isDeleted=0 AND k.nam=2026 AND k.thang BETWEEN 8 AND 12 ORDER BY k.thang,n.id
          """));
        data.put("policies",json(c,"SELECT * FROM CauHinhThamSoLuong WHERE isDeleted=0 AND hoatDong=1"));
        data.put("roles",json(c,"SELECT maNhanVien,maVaiTro FROM NhanVienVaiTro WHERE isDeleted=0"));
        data.put("depts",json(c,"SELECT maNhanVien,maKhoa FROM NhanVienKhoa WHERE isDeleted=0"));
        data.put("attendance",json(c,"""
          SELECT l.id,l.maNhanVien,l.ngayLamViec,s.tenCa,s.gioBatDau,s.gioKetThuc,c.trangThai,c.thoiGianCheckIn,c.thoiGianCheckOut
          FROM ChamCong c JOIN LichLamViec l ON l.id=c.maLichLamViec JOIN CaTruc s ON s.id=l.maCaTruc
          WHERE c.isDeleted=0 AND l.isDeleted=0 AND s.isDeleted=0
          """));
        data.put("visits",json(c,"SELECT maBacSi,trangThai,thoiGianKetThucKham FROM LuotKham WHERE isDeleted=0"));
        var members=new ArrayList<String>();
        data.forEach((key,value)->members.add("\""+key+"\":"+value));
        Files.writeString(output,"{"+String.join(",",members)+"}");
    }
    public static void main(String[] args) throws Exception {
        if(args.length<4 || args.length>5)throw new IllegalArgumentException("config plan.sql validation.sql report-directory [--apply]");
        boolean apply=args.length==5 && args[4].equals("--apply");
        if(args.length==5 && !apply)throw new IllegalArgumentException("Unknown option");
        Properties props=new Properties();try(var in=Files.newInputStream(Path.of(args[0]))) {props.load(in);}
        SqlConnection.configure(props.getProperty("db.url"),props.getProperty("db.username"),props.getProperty("db.password"));
        String plan=Files.readString(Path.of(args[1])),validation=Files.readString(Path.of(args[2]));
        Path report=Path.of(args[3]);String mode=apply?"applied":"preview";
        var transactions=new JdbcGiaoDichQuanLy();var provider=new JdbcConnectionProvider(transactions);
        var result=transactions.inTransaction(()->{
            try(var lease=provider.acquire()) {
                Connection c=lease.connection();
                if(!"clinicDb_Demo".equals(c.getCatalog()))throw new IllegalStateException("Demo database required");
                execute(c,plan);
                LocalDateTime asOf;int actor;
                try(var q=c.createStatement();var r=q.executeQuery("SELECT asOfVietnam,actor FROM #Context")) {
                    if(!r.next())throw new IllegalStateException("Missing correction context");
                    asOf=r.getTimestamp(1).toLocalDateTime();actor=r.getInt(2);
                }
                var lines=new ArrayList<int[]>();
                try(var q=c.createStatement();var r=q.executeQuery("SELECT b.id,b.maKyLuong,k.nam,k.thang FROM BangLuong b JOIN #AffectedPeriods k ON k.id=b.maKyLuong WHERE b.maNhanVien=3 AND b.isDeleted=0 ORDER BY k.nam,k.thang")) {
                    while(r.next())lines.add(new int[]{r.getInt(1),r.getInt(2),r.getInt(3),r.getInt(4)});
                }
                for(int[] row:lines) {
                    int count=LuongTheoCongJdbc.update(c,YearMonth.of(row[2],row[3]),row[1],row[0],actor,asOf,null);
                    if(count!=1)throw new IllegalStateException("Expected exactly one target salary row");
                }
                execute(c,"INSERT #Changes VALUES('employee_payroll_lines_recalculated',"+lines.size()+")");
                execute(c,validation);
                exportInputs(c,report.resolve(mode+"-inputs.json"),asOf);
                String summary="{\"applied\":"+apply+",\"asOfVietnam\":\""+asOf+"\",\"changes\":"+json(c,"SELECT action,quantity FROM #Changes")
                    +",\"validation\":"+json(c,"SELECT checkName,failures FROM #Checks")
                    +",\"periods\":"+json(c,"SELECT k.id,k.nam,k.thang,k.daChot,COUNT(b.id) employees,SUM(b.thucLinh) total FROM KyLuong k LEFT JOIN BangLuong b ON b.maKyLuong=k.id AND b.isDeleted=0 WHERE k.isDeleted=0 GROUP BY k.id,k.nam,k.thang,k.daChot ORDER BY k.nam,k.thang")
                    +",\"mailtPayroll\":"+json(c,"SELECT k.nam,k.thang,b.luongCoBan,b.heSoLuong,b.tongPhuCap,b.tongThuLaoKham,b.tongKhauTru,b.thucLinh FROM BangLuong b JOIN KyLuong k ON k.id=b.maKyLuong WHERE b.maNhanVien=3 AND b.isDeleted=0 ORDER BY k.nam,k.thang")+"}";
                Files.writeString(report.resolve(mode+".json"),summary);
                System.out.println((apply?"APPLY":"PREVIEW")+" passed: employee corrected, target payroll lines="+lines.size()+", all business checks passed.");
                return apply?KetQua.success(1):KetQua.<Integer>failure("PREVIEW_ROLLBACK","Validated preview");
            } catch(Exception error) {
                error.printStackTrace(System.err);return KetQua.<Integer>failure("CORRECTION_FAILED",error.getMessage());
            }
        });
        if(apply && result.isSuccess())System.out.println("COMMITTED atomic employment correction");
        else if(!apply && "PREVIEW_ROLLBACK".equals(result.getErrorCode().orElse("")))System.out.println("ROLLED BACK verified preview");
        else throw new IllegalStateException("Correction rolled back: "+result.getErrorCode().orElse("unknown"));
    }
}

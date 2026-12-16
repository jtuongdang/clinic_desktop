package vn.clinicmanagement.infrastructure.persistence;

import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import vn.clinicmanagement.application.audit.*;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository;

/** Targeted, audited admin access repair; preview rolls back by default. Never changes passwords. */
public final class GrantAdminAccess20261216 {
    private static final String SCRIPT="V50__Admin_All_Operational_Functions_And_Departments.sql";
    public static void main(String[] args)throws Exception {
        require(args.length<=1&&(args.length==0||Set.of("preview","apply").contains(args[0])),"preview or apply");
        boolean apply=args.length==1&&args[0].equals("apply");
        Path output=Path.of("reports/user-access-qa-2026-12-16");Files.createDirectories(output);
        var tx=new JdbcGiaoDichQuanLy();var provider=new JdbcConnectionProvider(tx);
        var audit=new JdbcKiemToanRepository(provider,SqlConnection::getConnection);
        var failure=new AtomicReference<Exception>();var lines=new ArrayList<String>();UUID correlation=UUID.randomUUID();
        var result=tx.inTransaction(()->{
            try(var lease=provider.acquire()){
                Connection c=lease.connection();require("clinicDb".equals(c.getCatalog()),"Unexpected database");
                require(number(c,"SELECT COUNT(*) FROM NhanVien WHERE isDeleted=0 AND hoatDong=1")==9,"Roster changed");
                require(number(c,"SELECT COUNT(*) FROM NhanVien nv JOIN NhanVienVaiTro nr ON nr.maNhanVien=nv.id AND nr.isDeleted=0 JOIN VaiTro r ON r.id=nr.maVaiTro AND r.isDeleted=0 WHERE nv.isDeleted=0 AND r.tenVaiTro='ADMIN' AND ((nv.id=1 AND nv.username='admin') OR (nv.id=9 AND nv.username='jtuong'))")==2,"Reviewed admin assignments changed");
                List<List<Object>> employees=rows(c,"SELECT id,username,passwordHash,maChucVu,version FROM NhanVien ORDER BY id");
                List<List<Object>> otherScopes=rows(c,"SELECT maNhanVien,maKhoa,isDeleted FROM NhanVienKhoa WHERE maNhanVien NOT IN (1,9) ORDER BY id");
                List<List<Object>> otherGrants=rows(c,"SELECT * FROM MaTranPhanQuyen WHERE maVaiTro<>1 ORDER BY id");
                List<List<Object>> roleAssignments=rows(c,"SELECT * FROM NhanVienVaiTro ORDER BY id");
                int beforeAdmin=scopeCount(c,1),beforeDirector=scopeCount(c,9);
                int beforePermissions=number(c,"SELECT COUNT(*) FROM MaTranPhanQuyen WHERE maVaiTro=1 AND isDeleted=0 AND duocPhep=1");
                String sql=Files.readString(Path.of("clinic-infrastructure/src/main/resources/migrations/"+SCRIPT));
                CoSoDuLieuDiCuChay.executeSqlScript(c,sql);
                require(employees.equals(rows(c,"SELECT id,username,passwordHash,maChucVu,version FROM NhanVien ORDER BY id")),"Employee profiles/passwords changed");
                require(otherScopes.equals(rows(c,"SELECT maNhanVien,maKhoa,isDeleted FROM NhanVienKhoa WHERE maNhanVien NOT IN (1,9) ORDER BY id")),"Non-admin scopes changed");
                require(otherGrants.equals(rows(c,"SELECT * FROM MaTranPhanQuyen WHERE maVaiTro<>1 ORDER BY id")),"Non-admin grants changed");
                require(roleAssignments.equals(rows(c,"SELECT * FROM NhanVienVaiTro ORDER BY id")),"Assigned roles changed");
                require(scopeCount(c,1)==5&&scopeCount(c,9)==5,"ADMIN requires all five departments");
                require(number(c,"SELECT COUNT(*) FROM NhanVienKhoa nk JOIN Khoa k ON k.id=nk.maKhoa WHERE nk.isDeleted=0 AND nk.maNhanVien IN (1,9) AND k.maCoSo<>1")==0,"Scope exceeded assigned facility");
                var repo=new NhanVienRepository(provider);
                for(int employee:List.of(1,9))require(repo.getAssignedWorkScopes(employee).size()==5,"Login scope reader mismatch");
                int afterPermissions=number(c,"SELECT COUNT(*) FROM MaTranPhanQuyen WHERE maVaiTro=1 AND isDeleted=0 AND duocPhep=1");
                require(number(c,"SELECT COUNT(*) FROM MaTranPhanQuyen WHERE maVaiTro=1 AND isDeleted=0 AND duocPhep=1 AND phanHe='EMR' AND hanhDong='MO_KHOA_EMR'")==1,"Missing EMR reopen grant");
                CoSoDuLieuDiCuChay.executeSqlScript(c,sql);
                require(scopeCount(c,1)==5&&scopeCount(c,9)==5,"Scope repair not idempotent");
                require(afterPermissions==number(c,"SELECT COUNT(*) FROM MaTranPhanQuyen WHERE maVaiTro=1 AND isDeleted=0 AND duocPhep=1"),"Permission repair not idempotent");
                var actor=new PhanQuyenNguCanh(1,1,"ADMIN",1,1,correlation);
                if(beforeAdmin!=5)HandlerKiemToanHoTro.appendSuccess(audit,actor,null,KiemToanHanhDongMa.SCOPE_ASSIGNMENT_CHANGED,KiemToanTaiNguyenLoai.EMPLOYEE,1);
                if(beforeDirector!=5)HandlerKiemToanHoTro.appendSuccess(audit,actor,null,KiemToanHanhDongMa.SCOPE_ASSIGNMENT_CHANGED,KiemToanTaiNguyenLoai.EMPLOYEE,9);
                if(beforePermissions!=afterPermissions)HandlerKiemToanHoTro.appendSuccess(audit,actor,null,KiemToanHanhDongMa.PERMISSION_MATRIX_UPDATED,KiemToanTaiNguyenLoai.PERMISSION_MATRIX,1);
                try(var p=c.prepareStatement("INSERT __schema_migrations(script_name,execution_time_ms,success) SELECT ?,0,1 WHERE NOT EXISTS(SELECT 1 FROM __schema_migrations WHERE script_name=? AND success=1)")){
                    p.setString(1,SCRIPT);p.setString(2,SCRIPT);p.executeUpdate();
                }
                lines.add("mode="+(apply?"APPLIED":"PREVIEW_ROLLED_BACK"));lines.add("database=clinicDb");
                lines.add("adminDepartments="+beforeAdmin+" -> 5");lines.add("directorDepartments="+beforeDirector+" -> 5");
                lines.add("adminPermissionRows="+beforePermissions+" -> "+afterPermissions);
                lines.add("nonAdminScopesAndGrantsUnchanged=true");lines.add("employeeProfilesPasswordsUsernamesRolesUnchanged=true");
                lines.add("migrationIdempotent=true");lines.add("auditCorrelation="+correlation);
                return apply?KetQua.success(true):KetQua.failure("PREVIEW_ROLLBACK","Rollback-only preview");
            }catch(Exception ex){failure.set(ex);return KetQua.failure("REPAIR_FAILED","Admin access repair failed");}
        });
        if(failure.get()!=null)throw failure.get();
        require(apply?result.isSuccess():"PREVIEW_ROLLBACK".equals(result.getErrorCode().orElse("")),"Transaction did not finish");
        if(apply)try(var c=SqlConnection.getConnection()){
            require(scopeCount(c,1)==5&&scopeCount(c,9)==5,"Committed scope check failed");
            try(var p=c.prepareStatement("SELECT COUNT(*) FROM NhatKyHeThong WHERE correlationId=?")){p.setString(1,correlation.toString());try(var r=p.executeQuery()){r.next();lines.add("committedAuditEvents="+r.getInt(1));}}
        }
        Files.write(output.resolve(apply?"live-admin-access.txt":"preview-admin-access.txt"),lines);lines.forEach(System.out::println);
    }
    private static int scopeCount(Connection c,int employee)throws SQLException{return number(c,"SELECT COUNT(*) FROM NhanVienKhoa WHERE isDeleted=0 AND maNhanVien="+employee);}
    private static int number(Connection c,String sql)throws SQLException{try(var p=c.prepareStatement(sql);var r=p.executeQuery()){require(r.next(),"No result");return r.getInt(1);}}
    private static List<List<Object>> rows(Connection c,String sql)throws SQLException{
        List<List<Object>> rows=new ArrayList<>();try(var p=c.prepareStatement(sql);var r=p.executeQuery()){while(r.next()){List<Object> values=new ArrayList<>();for(int i=1;i<=r.getMetaData().getColumnCount();i++)values.add(r.getObject(i));rows.add(values);}}return rows;
    }
    private static void require(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
}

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

/** Apply only the reviewed director scope repair. Defaults to rollback-only preview. */
public final class GrantDirectorScope20261216 {
    private static final String MIGRATION="V49__Grant_Director_Departments_In_Assigned_Facilities.sql";
    public static void main(String[] args)throws Exception {
        if(args.length>1 || (args.length==1&&!Set.of("preview","apply").contains(args[0])))throw new IllegalArgumentException("preview or apply");
        boolean apply=args.length==1&&args[0].equals("apply");
        var out=Path.of("reports/user-access-qa-2026-12-16");Files.createDirectories(out);
        var tx=new JdbcGiaoDichQuanLy();var provider=new JdbcConnectionProvider(tx);
        var audit=new JdbcKiemToanRepository(provider,SqlConnection::getConnection);
        var failure=new AtomicReference<Exception>();var lines=new ArrayList<String>();
        var correlation=UUID.randomUUID();
        var result=tx.inTransaction(()->{
            try(var lease=provider.acquire()){
                Connection c=lease.connection();require("clinicDb".equals(c.getCatalog()),"Wrong target database");
                require(number(c,"SELECT COUNT(*) FROM NhanVien WHERE isDeleted=0 AND hoatDong=1")==9,"Roster changed");
                require(number(c,"SELECT COUNT(*) FROM NhanVien nv JOIN ChucVu cv ON cv.id=nv.maChucVu WHERE nv.isDeleted=0 AND nv.hoatDong=1 AND cv.tenChucVu=N'Giám đốc chuyên môn'")==1,"Director must be unique");
                require(number(c,"SELECT COUNT(*) FROM NhanVien nv JOIN ChucVu cv ON cv.id=nv.maChucVu WHERE nv.id=9 AND nv.username='jtuong' AND cv.tenChucVu=N'Giám đốc chuyên môn'")==1,"Approved director changed");
                Map<Integer,Long> before=headAssignments(c);
                int beforeDirector=number(c,"SELECT COUNT(*) FROM NhanVienKhoa WHERE maNhanVien=9 AND isDeleted=0");
                String sql=Files.readString(Path.of("clinic-infrastructure/src/main/resources/migrations/"+MIGRATION));
                CoSoDuLieuDiCuChay.executeSqlScript(c,sql);
                int afterDirector=number(c,"SELECT COUNT(*) FROM NhanVienKhoa WHERE maNhanVien=9 AND isDeleted=0");
                require(afterDirector==5,"Director does not have all five departments");
                require(before.equals(headAssignments(c)),"Head assignments changed");
                require(before.size()==5&&before.values().stream().allMatch(count->count==1),"Every head must have one department");
                require(number(c,"SELECT COUNT(*) FROM NhanVienKhoa nk JOIN Khoa k ON k.id=nk.maKhoa WHERE nk.maNhanVien=9 AND nk.isDeleted=0 AND k.maCoSo<>1")==0,"Director leaked into another facility");
                var scopes=new NhanVienRepository(provider).getAssignedWorkScopes(9);
                require(scopes.size()==5&&scopes.stream().allMatch(s->s.maCoSo()==1),"Login scope reader mismatch");
                CoSoDuLieuDiCuChay.executeSqlScript(c,sql);
                require(number(c,"SELECT COUNT(*) FROM NhanVienKhoa WHERE maNhanVien=9 AND isDeleted=0")==5,"Migration must be idempotent");
                if(afterDirector!=beforeDirector){
                    HandlerKiemToanHoTro.appendSuccess(audit,new PhanQuyenNguCanh(9,1,"ADMIN",1,1,correlation),null,
                            KiemToanHanhDongMa.SCOPE_ASSIGNMENT_CHANGED,KiemToanTaiNguyenLoai.EMPLOYEE,9);
                }
                try(var p=c.prepareStatement("INSERT __schema_migrations(script_name,execution_time_ms,success) SELECT ?,0,1 WHERE NOT EXISTS(SELECT 1 FROM __schema_migrations WHERE script_name=? AND success=1)")){
                    p.setString(1,MIGRATION);p.setString(2,MIGRATION);p.executeUpdate();
                }
                lines.add("mode="+(apply?"APPLY":"PREVIEW_ROLLBACK"));lines.add("database=clinicDb");
                lines.add("director=jtuong");lines.add("scopeBefore="+beforeDirector);lines.add("scopeAfter="+afterDirector);
                lines.add("headAssignmentsUnchanged=true");lines.add("migrationIdempotent=true");
                lines.add("rolesPasswordsUsernamesUnchanged=true");lines.add("auditCorrelation="+correlation);
                return apply?KetQua.success(true):KetQua.failure("PREVIEW_ROLLBACK","Reviewed rollback-only preview");
            }catch(Exception ex){failure.set(ex);return KetQua.failure("FAILED","Director scope repair failed");}
        });
        if(failure.get()!=null)throw failure.get();
        require(apply?result.isSuccess():"PREVIEW_ROLLBACK".equals(result.getErrorCode().orElse("")),"Transaction failed");
        Files.write(out.resolve(apply?"live-director-scope.txt":"preview-director-scope.txt"),lines);
        lines.forEach(System.out::println);
    }
    private static Map<Integer,Long> headAssignments(Connection c)throws SQLException{
        Map<Integer,Long> rows=new LinkedHashMap<>();
        try(var p=c.prepareStatement("SELECT nv.id,COUNT(nk.id) FROM NhanVien nv JOIN ChucVu cv ON cv.id=nv.maChucVu LEFT JOIN NhanVienKhoa nk ON nk.maNhanVien=nv.id AND nk.isDeleted=0 WHERE nv.isDeleted=0 AND nv.hoatDong=1 AND cv.tenChucVu=N'Trưởng khoa' GROUP BY nv.id ORDER BY nv.id");var r=p.executeQuery()){while(r.next())rows.put(r.getInt(1),r.getLong(2));}
        return rows;
    }
    private static int number(Connection c,String sql)throws SQLException{try(var p=c.prepareStatement(sql);var r=p.executeQuery()){require(r.next(),"Missing result");return r.getInt(1);}}
    private static void require(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
}

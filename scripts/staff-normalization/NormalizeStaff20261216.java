package vn.clinicmanagement.infrastructure.persistence;

import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import vn.clinicmanagement.application.audit.*;
import vn.clinicmanagement.application.authorization.*;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.support.HandlerKiemToanHoTro;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.system.*;

/** One-off, reviewed data normalization. Defaults to a rollback-only preview. */
public class NormalizeStaff20261216 {
    record Target(int id,String username,String oldFamily,String oldName,long oldVersion,String family,String name,String position,String role,int department){}
    record Grant(String role,String module,String action){}
    static final List<Target> TARGETS=List.of(
        new Target(1,"admin","Nguyễn Quản","Trị",0,"Nguyễn Văn","Quản Trị Kỹ Thuật","Quản trị kỹ thuật","ADMIN",1),
        new Target(2,"tiennv","Nguyễn Văn","Tiến",0,"Nguyễn Văn","Trưởng Khoa Khám Bệnh","Trưởng khoa","DOCTOR",1),
        new Target(3,"mailt","Lê Thị","Mai",1,"Lê Thị","Trưởng Khoa Phụ Sản","Trưởng khoa","DOCTOR",3),
        new Target(4,"ductm","Trần Minh","Đức",0,"Trần Minh","Trưởng Khoa Nhi","Trưởng khoa","DOCTOR",2),
        new Target(5,"hapt","Phạm Thu","Hà",0,"Phạm Thu","Tiếp Đón","Nhân viên tiếp đón","RECEPTIONIST",1),
        new Target(6,"baonq","Ngô Quốc","Bảo",0,"Ngô Quốc","Trưởng Khoa Dược","Trưởng khoa","PHARMACIST",5),
        new Target(7,"lanvn","Vũ Ngọc","Lan",0,"Vũ Ngọc","Thu Ngân","Thu ngân","CASHIER",1),
        new Target(8,"huyhg","Hoàng Gia","Huy",0,"Hoàng Gia","Trưởng Khoa Cận Lâm Sàng & CĐHA","Trưởng khoa","LAB_TECH",4),
        new Target(9,"jtuong","Đặng J","Tường",0,"Đặng J","Giám Đốc","Giám đốc chuyên môn","ADMIN",1));
    static final List<Grant> GRANTS=List.of(
        new Grant("CASHIER","REPORT","XEM"),new Grant("CASHIER","REPORT","IN"),new Grant("CASHIER","REPORT","XUAT_FILE"),
        new Grant("PHARMACIST","INVENTORY","DUYET"),new Grant("PHARMACIST","INVENTORY","NHAN_KHO"),
        new Grant("LAB_TECH","INVENTORY","NHAN_KHO"));
    static final Path OUTPUT=Path.of("reports/staff-normalization-2026-12-16");
    static void require(boolean valid,String message){if(!valid)throw new IllegalStateException(message);}
    public static void main(String[] args)throws Exception{
        boolean apply=args.length==1&&args[0].equals("apply");
        require(args.length==0||(args.length==1&&Set.of("preview","apply").contains(args[0])),"Use preview or apply");
        require(Files.exists(OUTPUT.resolve("before.json")),"Before snapshot is required");
        DriverManager.setLoginTimeout(8);Files.createDirectories(OUTPUT);
        var tx=new JdbcGiaoDichQuanLy(SqlConnection::getConnection);var provider=new JdbcConnectionProvider(tx);
        var audit=new JdbcKiemToanRepository(provider,SqlConnection::getConnection);
        UUID correlation=UUID.randomUUID();var actor=new PhanQuyenNguCanh(9,1,"ADMIN",1,1,correlation);
        var report=new ArrayList<Map<String,Object>>();var failure=new AtomicReference<Throwable>();var changedRoles=new LinkedHashSet<Integer>();
        AtomicInteger updatedEmployees=new AtomicInteger(),changedPermissions=new AtomicInteger();
        var result=tx.inTransaction(()->{
            try(var lease=provider.acquire()){
                Connection c=lease.connection();
                try(var p=c.prepareStatement("SELECT DB_NAME()");var r=p.executeQuery()){r.next();require("clinicDb".equals(r.getString(1)),"Unexpected database");}
                try(var p=c.prepareStatement("SELECT COUNT(*) FROM dbo.NhanVien WHERE isDeleted=0");var r=p.executeQuery()){r.next();require(r.getInt(1)==9,"Staff roster changed; inspect before proceeding");}
                for(Target target:TARGETS){
                    assertRoleAndDepartment(c,target);
                    int position=ensurePosition(c,target.position());
                    try(var p=c.prepareStatement("SELECT ho,ten,maChucVu,version,hoatDong FROM dbo.NhanVien WITH(UPDLOCK,HOLDLOCK) WHERE id=? AND username=? AND isDeleted=0")){
                        p.setInt(1,target.id());p.setString(2,target.username());
                        try(var r=p.executeQuery()){
                            require(r.next(),"Missing user: "+target.username());require(r.getBoolean(5),"Inactive user: "+target.username());
                            boolean already=target.family().equals(r.getString(1))&&target.name().equals(r.getString(2))&&position==r.getInt(3);
                            if(already)continue;
                            require(target.oldFamily().equals(r.getString(1))&&target.oldName().equals(r.getString(2))&&target.oldVersion()==r.getLong(4),"User changed since review: "+target.username());
                        }
                    }
                    try(var p=c.prepareStatement("UPDATE dbo.NhanVien SET ho=?,ten=?,maChucVu=?,updatedBy=9,updatedAt=SYSUTCDATETIME(),version=version+1 WHERE id=? AND username=? AND version=? AND isDeleted=0")){
                        p.setString(1,target.family());p.setString(2,target.name());p.setInt(3,position);p.setInt(4,target.id());p.setString(5,target.username());p.setLong(6,target.oldVersion());
                        require(p.executeUpdate()==1,"Concurrent update: "+target.username());
                    }
                    HandlerKiemToanHoTro.appendSuccess(audit,actor,null,KiemToanHanhDongMa.USER_UPDATED,KiemToanTaiNguyenLoai.EMPLOYEE,target.id());updatedEmployees.incrementAndGet();
                }
                for(Grant grant:GRANTS){
                    int role=roleId(c,grant.role());Integer existing=null;boolean valid=false;
                    try(var p=c.prepareStatement("SELECT id,duocPhep,phamViDuLieu FROM dbo.MaTranPhanQuyen WITH(UPDLOCK,HOLDLOCK) WHERE maVaiTro=? AND phanHe=? AND hanhDong=? AND isDeleted=0")){
                        p.setInt(1,role);p.setString(2,grant.module());p.setString(3,grant.action());try(var r=p.executeQuery()){
                            if(r.next()){existing=r.getInt(1);valid=r.getBoolean(2)&&"KHOA_PHONG".equals(r.getString(3));require(!r.next(),"Ambiguous permission");}
                        }
                    }
                    if(valid)continue;
                    if(existing==null){
                        try(var p=c.prepareStatement("INSERT INTO dbo.MaTranPhanQuyen(maVaiTro,phanHe,hanhDong,phamViDuLieu,duocPhep,createdBy) VALUES(?,?,?,'KHOA_PHONG',1,9)")){
                            p.setInt(1,role);p.setString(2,grant.module());p.setString(3,grant.action());require(p.executeUpdate()==1,"Missing permission insert");
                        }
                    }else{
                        try(var p=c.prepareStatement("UPDATE dbo.MaTranPhanQuyen SET duocPhep=1,phamViDuLieu='KHOA_PHONG',updatedBy=9,updatedAt=SYSUTCDATETIME(),version=version+1 WHERE id=? AND isDeleted=0")){
                            p.setInt(1,existing);require(p.executeUpdate()==1,"Missing permission update");
                        }
                    }
                    changedPermissions.incrementAndGet();changedRoles.add(role);
                }
                for(int role:changedRoles)HandlerKiemToanHoTro.appendSuccess(audit,actor,null,KiemToanHanhDongMa.PERMISSION_MATRIX_UPDATED,KiemToanTaiNguyenLoai.PERMISSION_MATRIX,role);
                verify(c,report);
                // Exercise the same role/scope readers and navigation loader used by a fresh sign-in.
                var employees=new NhanVienRepository(provider);var navigation=new DieuHuongQuyenHandler(new HeThongRepository(provider));
                for(Target target:TARGETS){
                    var roles=employees.getAssignedRoles(target.id());require(roles.size()==1,"Role assignment not unique");
                    require(employees.getAssignedWorkScopes(target.id()).size()==1,"Work scope changed unexpectedly");
                    require(navigation.handle(roles.get(0).getId(),target.role()).isSuccess(),"Navigation denied: "+target.username());
                }
                verifyAccess(provider);
                if(!apply)return KetQua.failure("PREVIEW_ROLLBACK","All checks passed; rollback preview");
                return KetQua.success("COMMITTED");
            }catch(Exception ex){failure.set(ex);throw new IllegalStateException("Staff normalization failed",ex);}
        });
        if(failure.get()!=null)throw new IllegalStateException("No normalization committed",failure.get());
        if(apply)require(result.isSuccess(),"Commit failed: "+result.getError());
        else require(result.getErrorCode().orElse("").equals("PREVIEW_ROLLBACK"),"Preview failed: "+result.getError());
        if(apply){var committed=new ArrayList<Map<String,Object>>();try(var c=SqlConnection.getConnection()){verify(c,committed);}verifyAccess(provider);report.clear();report.addAll(committed);}
        var summary=new LinkedHashMap<String,Object>();summary.put("mode",apply?"COMMITTED":"PREVIEW_ROLLED_BACK");summary.put("correlationId",correlation.toString());summary.put("updatedEmployees",updatedEmployees.get());summary.put("changedPermissions",changedPermissions.get());summary.put("expectedAuditEvents",updatedEmployees.get()+changedRoles.size());summary.put("staff",report);
        String data=json(summary);Files.writeString(OUTPUT.resolve(apply?"after.json":"preview.json"),data);System.out.println(data);
    }
    static void verifyAccess(JdbcConnectionProvider provider)throws Exception{
        var employees=new NhanVienRepository(provider);var system=new HeThongRepository(provider);
        Map<UUID,PhanQuyenNguCanh> sessions=new HashMap<>();Map<String,PhanQuyenNguCanh> byRole=new HashMap<>();
        for(Target target:TARGETS){
            var role=employees.getAssignedRoles(target.id()).get(0);var scope=employees.getAssignedWorkScopes(target.id()).get(0);
            var context=new PhanQuyenNguCanh(target.id(),role.getId(),target.role(),scope.maCoSo(),scope.maKhoa(),UUID.randomUUID());
            sessions.put(context.sessionId(),context);byRole.putIfAbsent(target.role(),context);
        }
        var gate=new PhanQuyenDichVu(id->{var a=sessions.get(id);return a==null?Optional.empty():Optional.of(new HoatDongPhienConnection.ActiveSession(id,a.employeeId(),a.roleId(),a.roleCode(),a.facilityId(),a.departmentId(),true,true,true));},employees,system);
        for(Grant grant:GRANTS){
            var actor=byRole.get(grant.role());var action=vn.clinicmanagement.domain.common.enums.HanhDongQuyen.valueOf(grant.action());
            require(gate.evaluate(new PhanQuyenYeuCau(actor,grant.module(),action,actor.facilityId(),actor.departmentId())).allowed(),"Runtime permission denied: "+grant);
        }
        for(var entry:Map.of("DOCTOR","REPORT","RECEPTIONIST","INVENTORY","CASHIER","SYSTEM").entrySet()){
            var actor=byRole.get(entry.getKey());
            var action=entry.getKey().equals("DOCTOR")?vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM:vn.clinicmanagement.domain.common.enums.HanhDongQuyen.DUYET;
            require(!gate.evaluate(new PhanQuyenYeuCau(actor,entry.getValue(),action,actor.facilityId(),actor.departmentId())).allowed(),"Unrequested permission escalation: "+entry.getKey());
        }
    }
    static void assertRoleAndDepartment(Connection c,Target target)throws Exception{
        try(var p=c.prepareStatement("SELECT r.tenVaiTro FROM dbo.NhanVienVaiTro nr JOIN dbo.VaiTro r ON r.id=nr.maVaiTro AND r.isDeleted=0 WHERE nr.maNhanVien=? AND nr.isDeleted=0")){
            p.setInt(1,target.id());try(var r=p.executeQuery()){require(r.next()&&target.role().equals(r.getString(1))&&!r.next(),"Unexpected roles: "+target.username());}
        }
        try(var p=c.prepareStatement("SELECT maKhoa FROM dbo.NhanVienKhoa WHERE maNhanVien=? AND isDeleted=0")){
            p.setInt(1,target.id());try(var r=p.executeQuery()){require(r.next()&&target.department()==r.getInt(1)&&!r.next(),"Unexpected department: "+target.username());}
        }
    }
    static int ensurePosition(Connection c,String title)throws Exception{
        try(var p=c.prepareStatement("SELECT id FROM dbo.ChucVu WITH(UPDLOCK,HOLDLOCK) WHERE tenChucVu=? AND isDeleted=0")){
            p.setString(1,title);try(var r=p.executeQuery()){if(r.next()){int id=r.getInt(1);require(!r.next(),"Duplicate position: "+title);return id;}}
        }
        try(var p=c.prepareStatement("INSERT INTO dbo.ChucVu(tenChucVu,moTa,createdBy) OUTPUT INSERTED.id VALUES(?,?,9)")){
            p.setString(1,title);p.setString(2,"Chức vụ theo chuẩn hóa nhân sự ngày 16/12/2026");try(var r=p.executeQuery()){require(r.next(),"Missing position ID");return r.getInt(1);}
        }
    }
    static int roleId(Connection c,String role)throws Exception{
        try(var p=c.prepareStatement("SELECT id FROM dbo.VaiTro WHERE tenVaiTro=? AND isDeleted=0")){
            p.setString(1,role);try(var r=p.executeQuery()){require(r.next(),"Missing role: "+role);int id=r.getInt(1);require(!r.next(),"Duplicate role");return id;}
        }
    }
    static void verify(Connection c,List<Map<String,Object>> rows)throws Exception{
        Set<Integer> chiefs=new HashSet<>();int directors=0;
        for(Target target:TARGETS){
            assertRoleAndDepartment(c,target);
            try(var p=c.prepareStatement("SELECT nv.ho,nv.ten,cv.tenChucVu,nv.hoatDong,nv.username FROM dbo.NhanVien nv JOIN dbo.ChucVu cv ON cv.id=nv.maChucVu AND cv.isDeleted=0 WHERE nv.id=? AND nv.isDeleted=0")){
                p.setInt(1,target.id());try(var r=p.executeQuery()){
                    require(r.next()&&target.family().equals(r.getString(1))&&target.name().equals(r.getString(2))&&target.position().equals(r.getString(3))&&r.getBoolean(4)&&target.username().equals(r.getString(5)),"Post-write mismatch: "+target.username());
                    if(target.position().equals("Trưởng khoa"))require(chiefs.add(target.department()),"Duplicate department head");
                    if(target.position().equals("Giám đốc chuyên môn")){directors++;require(target.username().equals("jtuong"),"Unexpected director");}
                    rows.add(Map.of("username",target.username(),"fullName",r.getString(1)+" "+r.getString(2),"position",r.getString(3),"role",target.role(),"departmentId",target.department()));
                }
            }
        }
        require(directors==1&&chiefs.equals(Set.of(1,2,3,4,5)),"Leadership assignments incomplete");
        try(var p=c.prepareStatement("SELECT COUNT(*) FROM dbo.NhanVien nv JOIN dbo.ChucVu cv ON cv.id=nv.maChucVu AND cv.isDeleted=0 WHERE nv.isDeleted=0 AND nv.hoatDong=1 AND cv.tenChucVu=N'Giám đốc chuyên môn'");var r=p.executeQuery()){r.next();require(r.getInt(1)==1,"More than one director");}
        try(var p=c.prepareStatement("SELECT k.id,COUNT(DISTINCT nv.id) FROM dbo.Khoa k LEFT JOIN dbo.NhanVienKhoa nk ON nk.maKhoa=k.id AND nk.isDeleted=0 LEFT JOIN dbo.NhanVien nv ON nv.id=nk.maNhanVien AND nv.isDeleted=0 AND nv.hoatDong=1 LEFT JOIN dbo.ChucVu cv ON cv.id=nv.maChucVu AND cv.isDeleted=0 WHERE k.isDeleted=0 AND k.hoatDong=1 AND cv.tenChucVu=N'Trưởng khoa' GROUP BY k.id");var r=p.executeQuery()){
            int count=0;while(r.next()){require(r.getInt(2)==1,"Department has multiple heads");count++;}require(count==5,"Some department has no head");
        }
        for(Grant grant:GRANTS)try(var p=c.prepareStatement("SELECT COUNT(*) FROM dbo.MaTranPhanQuyen m JOIN dbo.VaiTro r ON r.id=m.maVaiTro WHERE r.tenVaiTro=? AND r.isDeleted=0 AND m.isDeleted=0 AND m.phanHe=? AND m.hanhDong=? AND m.duocPhep=1 AND m.phamViDuLieu='KHOA_PHONG'")){
            p.setString(1,grant.role());p.setString(2,grant.module());p.setString(3,grant.action());try(var r=p.executeQuery()){r.next();require(r.getInt(1)==1,"Missing normalized permission");}
        }
    }
    static String json(Object value){
        if(value==null)return "null";if(value instanceof Number||value instanceof Boolean)return value.toString();
        if(value instanceof Map<?,?> map)return "{"+String.join(",",map.entrySet().stream().map(e->json(e.getKey().toString())+":"+json(e.getValue())).toList())+"}";
        if(value instanceof List<?> list)return "["+String.join(",",list.stream().map(NormalizeStaff20261216::json).toList())+"]";
        return "\""+value.toString().replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t")+"\"";
    }
}

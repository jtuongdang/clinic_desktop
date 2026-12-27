package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import vn.clinicmanagement.infrastructure.persistence.dicu.CoSoDuLieuDiCuChay;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;

import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanRepository;

/** Targeted, audited admin access repair; preview rolls back by default. Never changes passwords. */
public final class GrantAdminAccess20261216 {
    private static final String KICH_BAN="V50__Admin_All_Operational_Functions_And_Departments.sql";
    public static void main(String[] args)throws Exception {
        require(args.length<=1&&(args.length==0||Set.of("preview","apply").contains(args[0])),"preview or apply");
        boolean apDung=args.length==1&&args[0].equals("apply");
        Path dauRa=Path.of("reports/user-access-qa-2026-12-16");Files.createDirectories(dauRa);
        var giaoDich=new JdbcGiaoDichQuanLy();var nhaCungCap=new JdbcConnectionProvider(giaoDich);
        var kiemToan=new KiemToanRepository(nhaCungCap,SqlConnection::getConnection);
        var thatBai=new AtomicReference<Exception>();var cacDongChiTiet=new ArrayList<String>();UUID lienKet=UUID.randomUUID();
        var ketQua=giaoDich.inTransaction(()->{
            try(var phienMuonKetNoi=nhaCungCap.acquire()){
                Connection c=phienMuonKetNoi.connection();require("clinicDb".equals(c.getCatalog()),"Unexpected database");
                require(number(c,"SELECT COUNT(*) FROM dbo.__schema_migrations WHERE script_name LIKE 'V52[_][_]%' AND success=1")==0,
                        "V52 da chuan hoa ma quyen. Hay cap nhat quyen trong ma tran hien tai.");
                require(number(c,"SELECT COUNT(*) FROM NhanVien WHERE isDeleted=0 AND hoatDong=1")==9,"Roster changed");
                require(number(c,"SELECT COUNT(*) FROM NhanVien nv JOIN NhanVienVaiTro nr ON nr.maNhanVien=nv.id AND nr.isDeleted=0 JOIN VaiTro r ON r.id=nr.maVaiTro AND r.isDeleted=0 WHERE nv.isDeleted=0 AND r.tenVaiTro='ADMIN' AND ((nv.id=1 AND nv.username='admin') OR (nv.id=9 AND nv.username='jtuong'))")==2,"Reviewed admin assignments changed");
                List<List<Object>> cacNhanVien=rows(c,"SELECT id,username,passwordHash,maChucVu,version FROM NhanVien ORDER BY id");
                List<List<Object>> khacCacPhamVi=rows(c,"SELECT maNhanVien,maKhoa,isDeleted FROM NhanVienKhoa WHERE maNhanVien NOT IN (1,9) ORDER BY id");
                List<List<Object>> khacCacQuyenCap=rows(c,"SELECT * FROM MaTranPhanQuyen WHERE maVaiTro<>1 ORDER BY id");
                List<List<Object>> vaiTroCacPhanCong=rows(c,"SELECT * FROM NhanVienVaiTro ORDER BY id");
                int truocQuanTri=scopeCount(c,1),truocGiamDoc=scopeCount(c,9);
                int truocCacQuyen=number(c,"SELECT COUNT(*) FROM MaTranPhanQuyen WHERE maVaiTro=1 AND isDeleted=0 AND duocPhep=1");
                String sql=Files.readString(Path.of("clinic-infrastructure/src/main/resources/migrations/"+KICH_BAN));
                CoSoDuLieuDiCuChay.executeSqlScript(c,sql);
                require(cacNhanVien.equals(rows(c,"SELECT id,username,passwordHash,maChucVu,version FROM NhanVien ORDER BY id")),"Employee profiles/passwords changed");
                require(khacCacPhamVi.equals(rows(c,"SELECT maNhanVien,maKhoa,isDeleted FROM NhanVienKhoa WHERE maNhanVien NOT IN (1,9) ORDER BY id")),"Non-admin scopes changed");
                require(khacCacQuyenCap.equals(rows(c,"SELECT * FROM MaTranPhanQuyen WHERE maVaiTro<>1 ORDER BY id")),"Non-admin grants changed");
                require(vaiTroCacPhanCong.equals(rows(c,"SELECT * FROM NhanVienVaiTro ORDER BY id")),"Assigned roles changed");
                require(scopeCount(c,1)==5&&scopeCount(c,9)==5,"ADMIN requires all five departments");
                require(number(c,"SELECT COUNT(*) FROM NhanVienKhoa nk JOIN Khoa k ON k.id=nk.maKhoa WHERE nk.isDeleted=0 AND nk.maNhanVien IN (1,9) AND k.maCoSo<>1")==0,"Scope exceeded assigned facility");
                var khoLuuTru=new NhanVienRepository(nhaCungCap);
                for(int nhanVien:List.of(1,9))require(khoLuuTru.getPhamViLamViecDaPhanCong(nhanVien).size()==5,"Login scope reader mismatch");
                int sauCacQuyen=number(c,"SELECT COUNT(*) FROM MaTranPhanQuyen WHERE maVaiTro=1 AND isDeleted=0 AND duocPhep=1");
                require(number(c,"SELECT COUNT(*) FROM MaTranPhanQuyen WHERE maVaiTro=1 AND isDeleted=0 AND duocPhep=1 AND phanHe='EMR' AND hanhDong='MO_KHOA_EMR'")==1,"Missing EMR reopen grant");
                CoSoDuLieuDiCuChay.executeSqlScript(c,sql);
                require(scopeCount(c,1)==5&&scopeCount(c,9)==5,"Scope repair not idempotent");
                require(sauCacQuyen==number(c,"SELECT COUNT(*) FROM MaTranPhanQuyen WHERE maVaiTro=1 AND isDeleted=0 AND duocPhep=1"),"Permission repair not idempotent");
                var nguoiThucHien=new PhanQuyenNguCanh(1,1,"ADMIN",1,1,lienKet);
                if(truocQuanTri!=5)GhiNhatKyKiemToan.appendSuccess(kiemToan,nguoiThucHien,null,KiemToanHanhDongMa.SCOPE_ASSIGNMENT_CHANGED,KiemToanTaiNguyenLoai.EMPLOYEE,1);
                if(truocGiamDoc!=5)GhiNhatKyKiemToan.appendSuccess(kiemToan,nguoiThucHien,null,KiemToanHanhDongMa.SCOPE_ASSIGNMENT_CHANGED,KiemToanTaiNguyenLoai.EMPLOYEE,9);
                if(truocCacQuyen!=sauCacQuyen)GhiNhatKyKiemToan.appendSuccess(kiemToan,nguoiThucHien,null,KiemToanHanhDongMa.PERMISSION_MATRIX_UPDATED,KiemToanTaiNguyenLoai.PERMISSION_MATRIX,1);
                try(var p=c.prepareStatement("INSERT __schema_migrations(script_name,execution_time_ms,success) SELECT ?,0,1 WHERE NOT EXISTS(SELECT 1 FROM __schema_migrations WHERE script_name=? AND success=1)")){
                    p.setString(1,KICH_BAN);p.setString(2,KICH_BAN);p.executeUpdate();
                }
                cacDongChiTiet.add("mode="+(apDung?"APPLIED":"PREVIEW_ROLLED_BACK"));cacDongChiTiet.add("database=clinicDb");
                cacDongChiTiet.add("adminDepartments="+truocQuanTri+" -> 5");cacDongChiTiet.add("directorDepartments="+truocGiamDoc+" -> 5");
                cacDongChiTiet.add("adminPermissionRows="+truocCacQuyen+" -> "+sauCacQuyen);
                cacDongChiTiet.add("nonAdminScopesAndGrantsUnchanged=true");cacDongChiTiet.add("employeeProfilesPasswordsUsernamesRolesUnchanged=true");
                cacDongChiTiet.add("migrationIdempotent=true");cacDongChiTiet.add("auditCorrelation="+lienKet);
                return apDung?KetQua.success(true):KetQua.failure("PREVIEW_ROLLBACK","Rollback-only preview");
            }catch(Exception ex){thatBai.set(ex);return KetQua.failure("REPAIR_FAILED","Admin access repair failed");}
        });
        if(thatBai.get()!=null)throw thatBai.get();
        require(apDung?ketQua.isSuccess():"PREVIEW_ROLLBACK".equals(ketQua.getErrorCode().orElse("")),"Transaction did not finish");
        if(apDung)try(var c=SqlConnection.getConnection()){
            require(scopeCount(c,1)==5&&scopeCount(c,9)==5,"Committed scope check failed");
            try(var p=c.prepareStatement("SELECT COUNT(*) FROM NhatKyHeThong WHERE correlationId=?")){p.setString(1,lienKet.toString());try(var r=p.executeQuery()){r.next();cacDongChiTiet.add("committedAuditEvents="+r.getInt(1));}}
        }
        Files.write(dauRa.resolve(apDung?"live-admin-access.txt":"preview-admin-access.txt"),cacDongChiTiet);cacDongChiTiet.forEach(System.out::println);
    }
    private static int scopeCount(Connection c,int employee)throws SQLException{return number(c,"SELECT COUNT(*) FROM NhanVienKhoa WHERE isDeleted=0 AND maNhanVien="+employee);}
    private static int number(Connection c,String sql)throws SQLException{try(var p=c.prepareStatement(sql);var r=p.executeQuery()){require(r.next(),"No result");return r.getInt(1);}}
    private static List<List<Object>> rows(Connection c,String sql)throws SQLException{
        List<List<Object>> cacDong=new ArrayList<>();try(var p=c.prepareStatement(sql);var r=p.executeQuery()){while(r.next()){List<Object> cacGiaTri=new ArrayList<>();for(int i=1;i<=r.getMetaData().getColumnCount();i++)cacGiaTri.add(r.getObject(i));cacDong.add(cacGiaTri);}}return cacDong;
    }
    private static void require(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
}

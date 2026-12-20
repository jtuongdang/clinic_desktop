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

/** Apply only the reviewed director scope repair. Defaults to rollback-only preview. */
public final class GrantDirectorScope20261216 {
    private static final String DI_CU="V49__Grant_Director_Departments_In_Assigned_Facilities.sql";
    public static void main(String[] args)throws Exception {
        if(args.length>1 || (args.length==1&&!Set.of("preview","apply").contains(args[0])))throw new IllegalArgumentException("preview or apply");
        boolean apDung=args.length==1&&args[0].equals("apply");
        var dauRa=Path.of("reports/user-access-qa-2026-12-16");Files.createDirectories(dauRa);
        var giaoDich=new JdbcGiaoDichQuanLy();var nhaCungCap=new JdbcConnectionProvider(giaoDich);
        var kiemToan=new KiemToanRepository(nhaCungCap,SqlConnection::getConnection);
        var thatBai=new AtomicReference<Exception>();var cacDongChiTiet=new ArrayList<String>();
        var lienKet=UUID.randomUUID();
        var ketQua=giaoDich.inTransaction(()->{
            try(var phienMuonKetNoi=nhaCungCap.acquire()){
                Connection c=phienMuonKetNoi.connection();require("clinicDb".equals(c.getCatalog()),"Wrong target database");
                require(number(c,"SELECT COUNT(*) FROM NhanVien WHERE isDeleted=0 AND hoatDong=1")==9,"Roster changed");
                require(number(c,"SELECT COUNT(*) FROM NhanVien nv JOIN ChucVu cv ON cv.id=nv.maChucVu WHERE nv.isDeleted=0 AND nv.hoatDong=1 AND cv.tenChucVu=N'Giám đốc chuyên môn'")==1,"Director must be unique");
                require(number(c,"SELECT COUNT(*) FROM NhanVien nv JOIN ChucVu cv ON cv.id=nv.maChucVu WHERE nv.id=9 AND nv.username='jtuong' AND cv.tenChucVu=N'Giám đốc chuyên môn'")==1,"Approved director changed");
                Map<Integer,Long> truoc=headAssignments(c);
                int truocGiamDoc=number(c,"SELECT COUNT(*) FROM NhanVienKhoa WHERE maNhanVien=9 AND isDeleted=0");
                String sql=Files.readString(Path.of("clinic-infrastructure/src/main/resources/migrations/"+DI_CU));
                CoSoDuLieuDiCuChay.executeSqlScript(c,sql);
                int sauGiamDoc=number(c,"SELECT COUNT(*) FROM NhanVienKhoa WHERE maNhanVien=9 AND isDeleted=0");
                require(sauGiamDoc==5,"Director does not have all five departments");
                require(truoc.equals(headAssignments(c)),"Head assignments changed");
                require(truoc.size()==5&&truoc.values().stream().allMatch(count->count==1),"Every head must have one department");
                require(number(c,"SELECT COUNT(*) FROM NhanVienKhoa nk JOIN Khoa k ON k.id=nk.maKhoa WHERE nk.maNhanVien=9 AND nk.isDeleted=0 AND k.maCoSo<>1")==0,"Director leaked into another facility");
                var cacPhamVi=new NhanVienRepository(nhaCungCap).getPhamViLamViecDaPhanCong(9);
                require(cacPhamVi.size()==5&&cacPhamVi.stream().allMatch(s->s.maCoSo()==1),"Login scope reader mismatch");
                CoSoDuLieuDiCuChay.executeSqlScript(c,sql);
                require(number(c,"SELECT COUNT(*) FROM NhanVienKhoa WHERE maNhanVien=9 AND isDeleted=0")==5,"Migration must be idempotent");
                if(sauGiamDoc!=truocGiamDoc){
                    GhiNhatKyKiemToan.appendSuccess(kiemToan,new PhanQuyenNguCanh(9,1,"ADMIN",1,1,lienKet),null,
                            KiemToanHanhDongMa.SCOPE_ASSIGNMENT_CHANGED,KiemToanTaiNguyenLoai.EMPLOYEE,9);
                }
                try(var p=c.prepareStatement("INSERT __schema_migrations(script_name,execution_time_ms,success) SELECT ?,0,1 WHERE NOT EXISTS(SELECT 1 FROM __schema_migrations WHERE script_name=? AND success=1)")){
                    p.setString(1,DI_CU);p.setString(2,DI_CU);p.executeUpdate();
                }
                cacDongChiTiet.add("mode="+(apDung?"APPLY":"PREVIEW_ROLLBACK"));cacDongChiTiet.add("database=clinicDb");
                cacDongChiTiet.add("director=jtuong");cacDongChiTiet.add("scopeBefore="+truocGiamDoc);cacDongChiTiet.add("scopeAfter="+sauGiamDoc);
                cacDongChiTiet.add("headAssignmentsUnchanged=true");cacDongChiTiet.add("migrationIdempotent=true");
                cacDongChiTiet.add("rolesPasswordsUsernamesUnchanged=true");cacDongChiTiet.add("auditCorrelation="+lienKet);
                return apDung?KetQua.success(true):KetQua.failure("PREVIEW_ROLLBACK","Reviewed rollback-only preview");
            }catch(Exception ex){thatBai.set(ex);return KetQua.failure("FAILED","Director scope repair failed");}
        });
        if(thatBai.get()!=null)throw thatBai.get();
        require(apDung?ketQua.isSuccess():"PREVIEW_ROLLBACK".equals(ketQua.getErrorCode().orElse("")),"Transaction failed");
        Files.write(dauRa.resolve(apDung?"live-director-scope.txt":"preview-director-scope.txt"),cacDongChiTiet);
        cacDongChiTiet.forEach(System.out::println);
    }
    private static Map<Integer,Long> headAssignments(Connection c)throws SQLException{
        Map<Integer,Long> cacDong=new LinkedHashMap<>();
        try(var p=c.prepareStatement("SELECT nv.id,COUNT(nk.id) FROM NhanVien nv JOIN ChucVu cv ON cv.id=nv.maChucVu LEFT JOIN NhanVienKhoa nk ON nk.maNhanVien=nv.id AND nk.isDeleted=0 WHERE nv.isDeleted=0 AND nv.hoatDong=1 AND cv.tenChucVu=N'Trưởng khoa' GROUP BY nv.id ORDER BY nv.id");var r=p.executeQuery()){while(r.next())cacDong.put(r.getInt(1),r.getLong(2));}
        return cacDong;
    }
    private static int number(Connection c,String sql)throws SQLException{try(var p=c.prepareStatement(sql);var r=p.executeQuery()){require(r.next(),"Missing result");return r.getInt(1);}}
    private static void require(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
}

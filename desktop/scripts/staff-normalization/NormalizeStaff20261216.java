package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanRepository;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.application.authorization.navigation.DieuHuongQuyenHandler;
import vn.clinicmanagement.application.authorization.interfaces.IHoatDongPhien;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;

import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.MaPhanHeQuyen;

/** One-off, reviewed data normalization. Defaults to a rollback-only preview. */
public class NormalizeStaff20261216 {
    record Target(int id,String username,String oldFamily,String oldName,long oldVersion,String family,String name,String position,String role,int department){}
    record Grant(String role,String module,String action){}
    static final List<Target> CAC_DICH=List.of(
        new Target(1,"admin","Nguyễn Quản","Trị",0,"Nguyễn Văn","Quản Trị Kỹ Thuật","Quản trị kỹ thuật","ADMIN",1),
        new Target(2,"tiennv","Nguyễn Văn","Tiến",0,"Nguyễn Văn","Trưởng Khoa Khám Bệnh","Trưởng khoa","DOCTOR",1),
        new Target(3,"mailt","Lê Thị","Mai",1,"Lê Thị","Trưởng Khoa Phụ Sản","Trưởng khoa","DOCTOR",3),
        new Target(4,"ductm","Trần Minh","Đức",0,"Trần Minh","Trưởng Khoa Nhi","Trưởng khoa","DOCTOR",2),
        new Target(5,"hapt","Phạm Thu","Hà",0,"Phạm Thu","Tiếp Đón","Nhân viên tiếp đón","RECEPTIONIST",1),
        new Target(6,"baonq","Ngô Quốc","Bảo",0,"Ngô Quốc","Trưởng Khoa Dược","Trưởng khoa","PHARMACIST",5),
        new Target(7,"lanvn","Vũ Ngọc","Lan",0,"Vũ Ngọc","Thu Ngân","Thu ngân","CASHIER",1),
        new Target(8,"huyhg","Hoàng Gia","Huy",0,"Hoàng Gia","Trưởng Khoa Cận Lâm Sàng & CĐHA","Trưởng khoa","LAB_TECH",4),
        new Target(9,"jtuong","Đặng J","Tường",0,"Đặng J","Giám Đốc","Giám đốc chuyên môn","ADMIN",1));
    static final List<Grant> CAC_QUYEN_CAP=List.of(
        new Grant("CASHIER","REPORT","XEM"),new Grant("CASHIER","REPORT","IN"),new Grant("CASHIER","REPORT","XUAT_FILE"),
        new Grant("PHARMACIST","INVENTORY","DUYET"),new Grant("PHARMACIST","INVENTORY","NHAN_KHO"),
        new Grant("LAB_TECH","INVENTORY","NHAN_KHO"));
    static final Path DAU_RA=Path.of("reports/staff-normalization-2026-12-16");
    static void require(boolean valid,String message){if(!valid)throw new IllegalStateException(message);}
    public static void main(String[] args)throws Exception{
        boolean apDung=args.length==1&&args[0].equals("apply");
        require(args.length==0||(args.length==1&&Set.of("preview","apply").contains(args[0])),"Use preview or apply");
        require(Files.exists(DAU_RA.resolve("before.json")),"Before snapshot is required");
        DriverManager.setLoginTimeout(8);Files.createDirectories(DAU_RA);
        var giaoDich=new JdbcGiaoDichQuanLy(SqlConnection::getConnection);var nhaCungCap=new JdbcConnectionProvider(giaoDich);
        var kiemToan=new KiemToanRepository(nhaCungCap,SqlConnection::getConnection);
        UUID lienKet=UUID.randomUUID();var nguoiThucHien=new PhanQuyenNguCanh(9,1,"ADMIN",1,1,lienKet);
        var baoCao=new ArrayList<Map<String,Object>>();var thatBai=new AtomicReference<Throwable>();var daDoiCacVaiTro=new LinkedHashSet<Integer>();
        AtomicInteger daCapNhatCacNhanVien=new AtomicInteger(),daDoiCacQuyen=new AtomicInteger();
        var ketQua=giaoDich.inTransaction(()->{
            try(var phienMuonKetNoi=nhaCungCap.acquire()){
                Connection c=phienMuonKetNoi.connection();
                try(var p=c.prepareStatement("SELECT DB_NAME()");var r=p.executeQuery()){r.next();require("clinicDb".equals(r.getString(1)),"Unexpected database");}
                try(var p=c.prepareStatement("SELECT COUNT(*) FROM dbo.NhanVien WHERE isDeleted=0");var r=p.executeQuery()){r.next();require(r.getInt(1)==9,"Staff roster changed; inspect before proceeding");}
                for(Target dich:CAC_DICH){
                    assertRoleAndDepartment(c,dich);
                    int viTri=ensurePosition(c,dich.position());
                    try(var p=c.prepareStatement("SELECT ho,ten,maChucVu,version,hoatDong FROM dbo.NhanVien WITH(UPDLOCK,HOLDLOCK) WHERE id=? AND username=? AND isDeleted=0")){
                        p.setInt(1,dich.id());p.setString(2,dich.username());
                        try(var r=p.executeQuery()){
                            require(r.next(),"Missing user: "+dich.username());require(r.getBoolean(5),"Inactive user: "+dich.username());
                            boolean da=dich.family().equals(r.getString(1))&&dich.name().equals(r.getString(2))&&viTri==r.getInt(3);
                            if(da)continue;
                            require(dich.oldFamily().equals(r.getString(1))&&dich.oldName().equals(r.getString(2))&&dich.oldVersion()==r.getLong(4),"User changed since review: "+dich.username());
                        }
                    }
                    try(var p=c.prepareStatement("UPDATE dbo.NhanVien SET ho=?,ten=?,maChucVu=?,updatedBy=9,updatedAt=SYSUTCDATETIME(),version=version+1 WHERE id=? AND username=? AND version=? AND isDeleted=0")){
                        p.setString(1,dich.family());p.setString(2,dich.name());p.setInt(3,viTri);p.setInt(4,dich.id());p.setString(5,dich.username());p.setLong(6,dich.oldVersion());
                        require(p.executeUpdate()==1,"Concurrent update: "+dich.username());
                    }
                    GhiNhatKyKiemToan.appendSuccess(kiemToan,nguoiThucHien,null,KiemToanHanhDongMa.USER_UPDATED,KiemToanTaiNguyenLoai.EMPLOYEE,dich.id());daCapNhatCacNhanVien.incrementAndGet();
                }
                for(Grant capQuyen:quyenTheoPhienBan(c)){
                    int vaiTro=roleId(c,capQuyen.role());Integer existing=null;boolean hopLe=false;
                    try(var p=c.prepareStatement("SELECT id,duocPhep,phamViDuLieu FROM dbo.MaTranPhanQuyen WITH(UPDLOCK,HOLDLOCK) WHERE maVaiTro=? AND phanHe=? AND hanhDong=? AND isDeleted=0")){
                        p.setInt(1,vaiTro);p.setString(2,capQuyen.module());p.setString(3,capQuyen.action());try(var r=p.executeQuery()){
                            if(r.next()){existing=r.getInt(1);hopLe=r.getBoolean(2)&&"KHOA_PHONG".equals(r.getString(3));require(!r.next(),"Ambiguous permission");}
                        }
                    }
                    if(hopLe)continue;
                    if(existing==null){
                        try(var p=c.prepareStatement("INSERT INTO dbo.MaTranPhanQuyen(maVaiTro,phanHe,hanhDong,phamViDuLieu,duocPhep,createdBy) VALUES(?,?,?,'KHOA_PHONG',1,9)")){
                            p.setInt(1,vaiTro);p.setString(2,capQuyen.module());p.setString(3,capQuyen.action());require(p.executeUpdate()==1,"Missing permission insert");
                        }
                    }else{
                        try(var p=c.prepareStatement("UPDATE dbo.MaTranPhanQuyen SET duocPhep=1,phamViDuLieu='KHOA_PHONG',updatedBy=9,updatedAt=SYSUTCDATETIME(),version=version+1 WHERE id=? AND isDeleted=0")){
                            p.setInt(1,existing);require(p.executeUpdate()==1,"Missing permission update");
                        }
                    }
                    daDoiCacQuyen.incrementAndGet();daDoiCacVaiTro.add(vaiTro);
                }
                for(int vaiTro:daDoiCacVaiTro)GhiNhatKyKiemToan.appendSuccess(kiemToan,nguoiThucHien,null,KiemToanHanhDongMa.PERMISSION_MATRIX_UPDATED,KiemToanTaiNguyenLoai.PERMISSION_MATRIX,vaiTro);
                verify(c,baoCao);
                // Exercise the same role/scope readers and navigation loader used by a fresh sign-in.
                var cacNhanVien=new NhanVienRepository(nhaCungCap);var dieuHuong=new DieuHuongQuyenHandler(new HeThongRepository(nhaCungCap));
                for(Target dich:CAC_DICH){
                    var cacVaiTro=cacNhanVien.getVaiTroDaPhanCong(dich.id());require(cacVaiTro.size()==1,"Role assignment not unique");
                    require(cacNhanVien.getPhamViLamViecDaPhanCong(dich.id()).size()==1,"Work scope changed unexpectedly");
                    require(dieuHuong.handle(cacVaiTro.get(0).getId(),dich.role()).isSuccess(),"Navigation denied: "+dich.username());
                }
                verifyAccess(nhaCungCap);
                if(!apDung)return KetQua.failure("PREVIEW_ROLLBACK","All checks passed; rollback preview");
                return KetQua.success("COMMITTED");
            }catch(Exception ex){thatBai.set(ex);throw new IllegalStateException("Staff normalization failed",ex);}
        });
        if(thatBai.get()!=null)throw new IllegalStateException("No normalization committed",thatBai.get());
        if(apDung)require(ketQua.isSuccess(),"Commit failed: "+ketQua.getError());
        else require(ketQua.getErrorCode().orElse("").equals("PREVIEW_ROLLBACK"),"Preview failed: "+ketQua.getError());
        if(apDung){var committed=new ArrayList<Map<String,Object>>();try(var c=SqlConnection.getConnection()){verify(c,committed);}verifyAccess(nhaCungCap);baoCao.clear();baoCao.addAll(committed);}
        var tongHop=new LinkedHashMap<String,Object>();tongHop.put("mode",apDung?"COMMITTED":"PREVIEW_ROLLED_BACK");tongHop.put("correlationId",lienKet.toString());tongHop.put("updatedEmployees",daCapNhatCacNhanVien.get());tongHop.put("changedPermissions",daDoiCacQuyen.get());tongHop.put("expectedAuditEvents",daCapNhatCacNhanVien.get()+daDoiCacVaiTro.size());tongHop.put("staff",baoCao);
        String duLieu=json(tongHop);Files.writeString(DAU_RA.resolve(apDung?"after.json":"preview.json"),duLieu);System.out.println(duLieu);
    }
    static void verifyAccess(JdbcConnectionProvider provider)throws Exception{
        var cacNhanVien=new NhanVienRepository(provider);var heThong=new HeThongRepository(provider);
        Map<UUID,PhanQuyenNguCanh> cacPhien=new HashMap<>();Map<String,PhanQuyenNguCanh> vaiTroTheo=new HashMap<>();
        for(Target dich:CAC_DICH){
            var vaiTro=cacNhanVien.getVaiTroDaPhanCong(dich.id()).get(0);var phamVi=cacNhanVien.getPhamViLamViecDaPhanCong(dich.id()).get(0);
            var nguCanh=new PhanQuyenNguCanh(dich.id(),vaiTro.getId(),dich.role(),phamVi.maCoSo(),phamVi.maKhoa(),UUID.randomUUID());
            cacPhien.put(nguCanh.idPhien(),nguCanh);vaiTroTheo.putIfAbsent(dich.role(),nguCanh);
        }
        var congKiemTra=new PhanQuyenDichVu(id->{var a=cacPhien.get(id);return a==null?Optional.empty():Optional.of(new IHoatDongPhien.ActiveSession(id,a.idNhanVien(),a.idVaiTro(),a.maVaiTro(),a.idCoSo(),a.idKhoa(),true,true,true));},cacNhanVien,heThong);
        for(Grant capQuyen:CAC_QUYEN_CAP){
            var nguoiThucHien=vaiTroTheo.get(capQuyen.role());var hanhDong2=HanhDongQuyen.tuMa(capQuyen.action());
            require(congKiemTra.evaluate(new PhanQuyenYeuCau(nguoiThucHien,MaPhanHeQuyen.chuanHoa(capQuyen.module()),hanhDong2,nguoiThucHien.idCoSo(),nguoiThucHien.idKhoa())).duocPhep(),"Runtime permission denied: "+capQuyen);
        }
        for(var banGhi:Map.of("DOCTOR","BAO_CAO","RECEPTIONIST","KHO","CASHIER","HE_THONG").entrySet()){
            var nguoiThucHien=vaiTroTheo.get(banGhi.getKey());
            var hanhDong2=banGhi.getKey().equals("DOCTOR")?vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM:vn.clinicmanagement.domain.common.enums.HanhDongQuyen.DUYET;
            require(!congKiemTra.evaluate(new PhanQuyenYeuCau(nguoiThucHien,banGhi.getValue(),hanhDong2,nguoiThucHien.idCoSo(),nguoiThucHien.idKhoa())).duocPhep(),"Unrequested permission escalation: "+banGhi.getKey());
        }
    }
    private static List<Grant> quyenTheoPhienBan(Connection c) throws SQLException {
        try (var lenh = c.createStatement();
             var ketQua = lenh.executeQuery("SELECT 1 FROM dbo.__schema_migrations WHERE script_name LIKE 'V52[_][_]%' AND success=1")) {
            if (!ketQua.next()) return CAC_QUYEN_CAP;
        }
        return CAC_QUYEN_CAP.stream()
                .map(quyen -> new Grant(quyen.role(), MaPhanHeQuyen.chuanHoa(quyen.module()),
                        HanhDongQuyen.tuMa(quyen.action()).ma()))
                .toList();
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
        Set<Integer> cacTruongKhoa=new HashSet<>();int cacGiamDoc=0;
        for(Target dich:CAC_DICH){
            assertRoleAndDepartment(c,dich);
            try(var p=c.prepareStatement("SELECT nv.ho,nv.ten,cv.tenChucVu,nv.hoatDong,nv.username FROM dbo.NhanVien nv JOIN dbo.ChucVu cv ON cv.id=nv.maChucVu AND cv.isDeleted=0 WHERE nv.id=? AND nv.isDeleted=0")){
                p.setInt(1,dich.id());try(var r=p.executeQuery()){
                    require(r.next()&&dich.family().equals(r.getString(1))&&dich.name().equals(r.getString(2))&&dich.position().equals(r.getString(3))&&r.getBoolean(4)&&dich.username().equals(r.getString(5)),"Post-write mismatch: "+dich.username());
                    if(dich.position().equals("Trưởng khoa"))require(cacTruongKhoa.add(dich.department()),"Duplicate department head");
                    if(dich.position().equals("Giám đốc chuyên môn")){cacGiamDoc++;require(dich.username().equals("jtuong"),"Unexpected director");}
                    rows.add(Map.of("username",dich.username(),"fullName",r.getString(1)+" "+r.getString(2),"position",r.getString(3),"role",dich.role(),"departmentId",dich.department()));
                }
            }
        }
        require(cacGiamDoc==1&&cacTruongKhoa.equals(Set.of(1,2,3,4,5)),"Leadership assignments incomplete");
        try(var p=c.prepareStatement("SELECT COUNT(*) FROM dbo.NhanVien nv JOIN dbo.ChucVu cv ON cv.id=nv.maChucVu AND cv.isDeleted=0 WHERE nv.isDeleted=0 AND nv.hoatDong=1 AND cv.tenChucVu=N'Giám đốc chuyên môn'");var r=p.executeQuery()){r.next();require(r.getInt(1)==1,"More than one director");}
        try(var p=c.prepareStatement("SELECT k.id,COUNT(DISTINCT nv.id) FROM dbo.Khoa k LEFT JOIN dbo.NhanVienKhoa nk ON nk.maKhoa=k.id AND nk.isDeleted=0 LEFT JOIN dbo.NhanVien nv ON nv.id=nk.maNhanVien AND nv.isDeleted=0 AND nv.hoatDong=1 LEFT JOIN dbo.ChucVu cv ON cv.id=nv.maChucVu AND cv.isDeleted=0 WHERE k.isDeleted=0 AND k.hoatDong=1 AND cv.tenChucVu=N'Trưởng khoa' GROUP BY k.id");var r=p.executeQuery()){
            int soLuong=0;while(r.next()){require(r.getInt(2)==1,"Department has multiple heads");soLuong++;}require(soLuong==5,"Some department has no head");
        }
        for(Grant capQuyen:quyenTheoPhienBan(c))try(var p=c.prepareStatement("SELECT COUNT(*) FROM dbo.MaTranPhanQuyen m JOIN dbo.VaiTro r ON r.id=m.maVaiTro WHERE r.tenVaiTro=? AND r.isDeleted=0 AND m.isDeleted=0 AND m.phanHe=? AND m.hanhDong=? AND m.duocPhep=1 AND m.phamViDuLieu='KHOA_PHONG'")){
            p.setString(1,capQuyen.role());p.setString(2,capQuyen.module());p.setString(3,capQuyen.action());try(var r=p.executeQuery()){r.next();require(r.getInt(1)==1,"Missing normalized permission");}
        }
    }
    static String json(Object value){
        if(value==null)return "null";if(value instanceof Number||value instanceof Boolean)return value.toString();
        if(value instanceof Map<?,?> anhXa)return "{"+String.join(",",anhXa.entrySet().stream().map(e->json(e.getKey().toString())+":"+json(e.getValue())).toList())+"}";
        if(value instanceof List<?> danhSach)return "["+String.join(",",danhSach.stream().map(NormalizeStaff20261216::json).toList())+"]";
        return "\""+value.toString().replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t")+"\"";
    }
}

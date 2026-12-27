package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.identity.*;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;
import vn.clinicmanagement.domain.repositories.*;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.*;
import vn.clinicmanagement.infrastructure.persistence.tutruc.TuTrucRepository;
import java.lang.reflect.*;
import java.math.BigDecimal;
import java.sql.*;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Exercises JDBC bindings and commit/rollback without a live hospital database. */
class TuTrucJdbcTest {
    static final Map<UUID,PhanQuyenNguCanh> CAC_NGU_CANH=new java.util.concurrent.ConcurrentHashMap<>();
    static PhanQuyenNguCanh auth(String role){int maVaiTro=switch(role){case "ADMIN"->1;case "PHARMACIST"->2;case "DOCTOR"->3;default->4;};var nguCanh=new PhanQuyenNguCanh(8,maVaiTro,role,10,20,UUID.randomUUID());CAC_NGU_CANH.put(nguCanh.idPhien(),nguCanh);return nguCanh;}
    static PhanQuyenDichVu authorization(){
        NhanVien nhanVien=new NhanVien();nhanVien.setId(8);
        List<VaiTro> cacVaiTro=new ArrayList<>();for(var banGhi:Map.of(1,"ADMIN",2,"PHARMACIST",3,"DOCTOR",4,"RECEPTIONIST").entrySet()){VaiTro vaiTro=new VaiTro();vaiTro.setId(banGhi.getKey());vaiTro.setTenVaiTro(banGhi.getValue());cacVaiTro.add(vaiTro);}
        INhanVienRepository cacNhanVien=proxy(INhanVienRepository.class,(p,m,a)->switch(m.getName()){
            case "findTheoId"->Optional.of(nhanVien);case "getVaiTroDaPhanCong"->cacVaiTro;
            case "getPhamViLamViecDaPhanCong"->List.of(new NhanVienWorkPhamVi(10,"Cơ sở thử",20,"Khoa thử"));
            case "getTatCa","getDanhSachBacSiDangHoatDong","getTenVaiTro"->List.of();case "findTheoTenDangNhap"->Optional.empty();default->null;});
        IHeThongRepository heThong=proxy(IHeThongRepository.class,(p,m,a)->{
            if(!m.getName().equals("getMaTranQuyenTheoVaiTro"))return Optional.empty();int maVaiTro=(Integer)a[0];String vaiTro=switch(maVaiTro){case 1->"ADMIN";case 2->"PHARMACIST";case 3->"DOCTOR";default->"RECEPTIONIST";};
            Set<HanhDongQuyen> cacHanhDong=switch(vaiTro){case "ADMIN"->EnumSet.allOf(HanhDongQuyen.class);case "PHARMACIST"->EnumSet.of(HanhDongQuyen.XEM,HanhDongQuyen.YEU_CAU_NHAP_BU,HanhDongQuyen.SUA,HanhDongQuyen.XUAT_KHO);case "DOCTOR"->EnumSet.of(HanhDongQuyen.XEM,HanhDongQuyen.NHAN_KHO);default->EnumSet.of(HanhDongQuyen.XEM);};
            return cacHanhDong.stream().map(action->{MaTranPhanQuyen capQuyen=new MaTranPhanQuyen();capQuyen.setId(maVaiTro*100+action.getValue());capQuyen.setMaVaiTro(maVaiTro);capQuyen.setPhanHe("INVENTORY");capQuyen.setHanhDong(action);capQuyen.setPhamViDuLieu(vaiTro.equals("ADMIN") && action.hoTroPhamVi("KHO",PhamViDuLieu.CO_SO) ? PhamViDuLieu.CO_SO : PhamViDuLieu.KHOA_PHONG);capQuyen.setDuocPhep(true);return capQuyen;}).toList();});
        ITraCuuPhienHoatDong cacPhien=id->{var c=CAC_NGU_CANH.get(id);return c==null?Optional.empty():Optional.of(new ITraCuuPhienHoatDong.ActiveSession(id,c.idNhanVien(),c.idVaiTro(),c.maVaiTro(),c.idCoSo(),c.idKhoa(),true,true,true));};
        return new PhanQuyenDichVu(cacPhien,cacNhanVien,heThong);
    }
    static YeuCau request(String role,int cabinet,int source,BigDecimal quantity){return new YeuCau(cabinet,source,"Bù vật tư",List.of(new DongYeuCau(23,quantity)),auth(role));}
    @Test void createsPendingTransferWithBatchLinesAndAuditWithoutMovingStock(){
        Db db=new Db();var phanHoi=db.khoLuuTruThanhVien.createYeuCauNhapBuTuTruc(request("PHARMACIST",3,1,BigDecimal.valueOf(2)));
        assertTrue(phanHoi.isSuccess(),()->phanHoi.getError().map(e->e.ma()+": "+e.thongDiep()).orElse("missing success value")+" SQL="+db.sql);assertTrue(phanHoi.valueOrThrow().startsWith("NB-"));assertEquals(1,db.soLanXacNhan);assertEquals(0,db.soLanHoanTac);
        assertEquals(4,db.cacLanGhiDaXacNhan);assertEquals(1,db.cacKiemToan);assertEquals(1,db.tieuDeThanhVien3.get(2));
        assertEquals(3,db.tieuDeThanhVien3.get(3));assertEquals(101,db.dongChiTietThanhVien.get(1));assertEquals(23,db.dongChiTietThanhVien.get(2));assertEquals(new BigDecimal("2"),db.dongChiTietThanhVien.get(3));
        assertTrue(db.sql.stream().noneMatch(s->s.startsWith("UPDATE")||s.contains("INSERT INTO TonKho")||s.contains("INSERT INTO InventoryTransaction")));
    }
    @Test void rejectsSessionWithoutInventoryRoleBeforeAnyDatabaseCall(){
        Db db=new Db();assertTrue(db.khoLuuTruThanhVien.createYeuCauNhapBuTuTruc(request("DOCTOR",3,1,BigDecimal.ONE)).isFailure());
        assertTrue(db.khoLuuTruThanhVien.createYeuCauNhapBuTuTruc(null).isFailure());assertTrue(db.sql.isEmpty());assertEquals(0,db.soLanXacNhan);
    }
    @Test void adminLoadsAndClaimsDemandForTheSelectedDepartmentOfASharedCabinet() {
        Db db = new Db();
        var nguCanh = auth("ADMIN");
        var cacNhuCau = db.giaoDichThanhVien.inTransaction(() -> KetQua.success(db.khoLuuTruThanhVien.getDanhSachNhuCauNhapBuKhaDung(nguCanh, 3, 35)))
                .valueOrThrow();
        assertEquals(List.of(350L), cacNhuCau.stream().map(NhuCauBu::id).toList());

        var dongChiTiet = new DongYeuCau(23, BigDecimal.ONE, List.of(new ClaimNhuCau(350L, BigDecimal.ONE)));
        var ketQua = db.khoLuuTruThanhVien.createYeuCauNhapBuTuTruc(new YeuCau(3, 1, null, List.of(dongChiTiet),
                nguCanh, UUID.randomUUID(), 35));
        assertTrue(ketQua.isSuccess(), () -> ketQua.getError().toString());
        assertEquals(35, db.chuyenKhoaThanhVien);
        assertEquals(35, db.kiemToanKhoa);
        assertEquals(6, db.cacLanGhiDaXacNhan);
    }

    @Test void staffCannotReadOrCreateReplenishmentInAnotherDepartment() {
        Db db = new Db();
        var nguCanh = auth("PHARMACIST");
        assertTrue(db.khoLuuTruThanhVien.getDanhSachNhuCauNhapBuKhaDung(nguCanh, 3, 35).isEmpty());
        var ketQua = db.khoLuuTruThanhVien.createYeuCauNhapBuTuTruc(new YeuCau(3, 1, null,
                List.of(new DongYeuCau(23, BigDecimal.ONE)), nguCanh, UUID.randomUUID(), 35));
        assertEquals("SCOPE", ketQua.getError().orElseThrow().ma());
        assertEquals(0, db.cacLanGhiDaXacNhan);
    }

    @Test void demandFromAnotherDepartmentRollsBackEvenForAdmin() {
        Db db = new Db();
        var dongChiTiet = new DongYeuCau(23, BigDecimal.ONE, List.of(new ClaimNhuCau(200L, BigDecimal.ONE)));
        var ketQua = db.khoLuuTruThanhVien.createYeuCauNhapBuTuTruc(new YeuCau(3, 1, null, List.of(dongChiTiet),
                auth("ADMIN"), UUID.randomUUID(), 35));
        assertEquals("DEMAND_CONFLICT", ketQua.getError().orElseThrow().ma());
        assertEquals(1, db.soLanHoanTac);
        assertEquals(0, db.cacLanGhiDaXacNhan);
    }
    @Test void rejectsDuplicateOrNonpositiveQuantitiesBeforeStartingTransaction(){
        Db db=new Db();var lenh=new YeuCau(3,1,"",List.of(new DongYeuCau(23,BigDecimal.ONE),new DongYeuCau(23,BigDecimal.ONE)),auth("ADMIN"));
        assertTrue(db.khoLuuTruThanhVien.createYeuCauNhapBuTuTruc(lenh).isFailure());assertTrue(db.khoLuuTruThanhVien.createYeuCauNhapBuTuTruc(request("ADMIN",3,1,BigDecimal.ZERO)).isFailure());assertTrue(db.sql.isEmpty());
    }
    @Test void sourceOutsideCurrentFacilityIsRejected(){Db db=new Db();assertTrue(db.khoLuuTruThanhVien.createYeuCauNhapBuTuTruc(request("ADMIN",3,99,BigDecimal.ONE)).isFailure());assertEquals(1,db.soLanHoanTac);assertEquals(0,db.cacLanGhiDaXacNhan);}
    @Test void replenishmentRejectsMedicineBeforeWritingTheTicket() {
        Db db = new Db();
        db.loaiPhanTuThanhVien = "THUOC";
        var ketQua = db.khoLuuTruThanhVien.createYeuCauNhapBuTuTruc(request("ADMIN", 3, 1, BigDecimal.ONE));
        assertTrue(ketQua.isFailure());
        assertEquals("ITEM", ketQua.getError().orElseThrow().ma());
        assertEquals(0, db.cacLanGhiDaXacNhan);
        assertEquals(1, db.soLanHoanTac);
    }
    @Test void requestDoesNotCheckOrMoveSourceLotsBeforeIssue(){
        Db db=new Db();var phanHoi=db.khoLuuTruThanhVien.createYeuCauNhapBuTuTruc(request("ADMIN",3,1,new BigDecimal("11")));assertTrue(phanHoi.isSuccess(),()->phanHoi.getError().map(e->e.ma()+": "+e.thongDiep()).orElse("missing success value"));
        assertTrue(db.tieuDeThanhVien3.size()>0);assertTrue(db.sql.stream().noneMatch(s->s.contains("FROM dbo.TonKho")||s.contains("INSERT INTO dbo.InventoryTransaction")));
    }
    @Test void detailFailureRollsBackHeader(){Db db=new Db();db.thatBaiDongChiTiet=true;assertTrue(db.khoLuuTruThanhVien.createYeuCauNhapBuTuTruc(request("ADMIN",3,1,BigDecimal.ONE)).isFailure());assertEquals(0,db.cacLanGhiDaXacNhan);assertEquals(1,db.soLanHoanTac);assertEquals(0,db.cacKiemToan);}
    @Test void auditFailureRollsBackHeaderAndDetails(){Db db=new Db();db.thatBaiKiemToan=true;assertTrue(db.khoLuuTruThanhVien.createYeuCauNhapBuTuTruc(request("ADMIN",3,1,BigDecimal.ONE)).isFailure());assertEquals(0,db.cacLanGhiDaXacNhan);assertEquals(1,db.soLanHoanTac);}
    @Test void ticketQueryBindsCabinetFacilityAndExclusiveRangeToBothDirections(){
        Db db=new Db();var tu=LocalDateTime.of(2026,11,1,0,0);var den=tu.plusMonths(1);
        var ketQua=db.giaoDichThanhVien.inTransaction(()->vn.clinicmanagement.application.common.KetQua.success(db.khoLuuTruThanhVien.getDanhSachPhieuTuTruc(10,3,tu,den)));
        assertTrue(ketQua.isSuccess());assertEquals(1,ketQua.valueOrThrow().size());assertEquals("Nhập bù",ketQua.valueOrThrow().get(0).loai());
        assertEquals("",ketQua.valueOrThrow().get(0).maThucHien());
        assertEquals(10,db.truyVanThanhVien.get(1));assertEquals(3,db.truyVanThanhVien.get(2));assertEquals(Timestamp.valueOf(tu),db.truyVanThanhVien.get(3));assertEquals(Timestamp.valueOf(den),db.truyVanThanhVien.get(4));
        assertEquals(10,db.truyVanThanhVien.get(7));assertEquals(3,db.truyVanThanhVien.get(8));assertEquals(Timestamp.valueOf(tu),db.truyVanThanhVien.get(9));assertEquals(Timestamp.valueOf(den),db.truyVanThanhVien.get(10));
    }
    static final class Db {
        int cacLanGhi,cacLanGhiDaXacNhan,soLanXacNhan,soLanHoanTac,cacKiemToan,chuyenKhoaThanhVien,kiemToanKhoa;boolean thatBaiDongChiTiet,thatBaiKiemToan,daHetHanThanhVien2;
        String loaiPhanTuThanhVien = "VAT_TU";
        final List<String> sql=new ArrayList<>();Map<Integer,Object> tieuDeThanhVien3=new HashMap<>(),dongChiTietThanhVien=new HashMap<>(),truyVanThanhVien=new HashMap<>();
        final Connection ketNoiThanhVien=proxy(Connection.class,(p,m,a)->switch(m.getName()){
            case "setAutoCommit","close"->null;case "prepareStatement"->statement((String)a[0]);
            case "commit"->{cacLanGhiDaXacNhan=cacLanGhi;soLanXacNhan++;yield null;}case "rollback"->{cacLanGhi=0;soLanHoanTac++;yield null;}
            default->throw new UnsupportedOperationException(m.getName());
        });
        final JdbcGiaoDichQuanLy giaoDichThanhVien=new JdbcGiaoDichQuanLy(()->ketNoiThanhVien);
        final TuTrucRepository khoLuuTruThanhVien=new TuTrucRepository(new JdbcConnectionProvider(giaoDichThanhVien),giaoDichThanhVien,new IKiemToanWriteRepository(){
            public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu e){assertEquals(10,e.idCoSo());assertEquals(chuyenKhoaThanhVien,e.idKhoa());assertEquals(KiemToanTaiNguyenLoai.INVENTORY_ISSUE,e.loaiTaiNguyen());if(thatBaiKiemToan)throw new IllegalStateException("audit unavailable");kiemToanKhoa=e.idKhoa();cacKiemToan++;}
            public void recordDocLap(HeThongKiemToanNhapLieu e){fail("Audit must share the stock request transaction");}
            public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu e){fail();}public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu e){fail();}
        },authorization());
        PreparedStatement statement(String text){sql.add(text);Map<Integer,Object> args=new HashMap<>();return proxy(PreparedStatement.class,(p,m,a)->{
            if(m.getName().startsWith("set")){args.put((Integer)a[0],a[1]);return null;}
            return switch(m.getName()){
                case "close"->null;
                case "executeQuery"->{
                    if(text.startsWith("SELECT k.id,k.tenKho")){assertEquals(10,args.get(1));assertTrue(text.contains("k.maCoSo=?"));assertTrue(text.contains("TU[_]TRUC%"));
                        yield rs(List.of(Map.of(1,text.contains("NOT (")?1:3,2,"Kho thử")));}
                    if(text.startsWith("SELECT 1 FROM dbo.Kho k JOIN dbo.TuTrucKhoKhoa")){
                        assertTrue(text.contains("m.maKhoa=?"));
                        assertEquals(3,args.get(1));assertEquals(10,args.get(2));
                        yield rs(Set.of(20,35).contains(args.get(3))?List.of(Map.of(1,1)):List.of());
                    }
                    if(text.startsWith("SELECT n.id,n.maItem")){
                        assertTrue(text.contains("n.maKhoa=?"));
                        assertEquals(10,args.get(1));assertEquals(3,args.get(3));
                        int khoa=(Integer)args.get(2);
                        yield rs(List.of(Map.of(1,khoa*10L,2,23,3,"VT001",4,"Vật tư",6,BigDecimal.ONE)));
                    }
                    if(text.startsWith("SELECT p.maPhieuXuat,p.payloadHash"))yield rs(List.of());
                    if(text.startsWith("SELECT i.id FROM Item i")){
                        assertTrue(text.contains("i.loaiItem IN ('VAT_TU','HOA_CHAT')"));
                        yield rs("THUOC".equals(loaiPhanTuThanhVien) ? List.of() : List.of(Map.of(1,23)));
                    }
                    if(text.startsWith("INSERT INTO PhieuXuatKho")){assertTrue(text.contains("'CHUYEN_KHO','CHO_DUYET'"));tieuDeThanhVien3=new HashMap<>(args);cacLanGhi++;yield rs(List.of(Map.of(1,101)));}
                    if(text.startsWith("INSERT INTO TuTrucChuyenKhoDong")){if(thatBaiDongChiTiet)throw new SQLException("line failure");dongChiTietThanhVien=new HashMap<>(args);cacLanGhi++;yield rs(List.of(Map.of(1,301)));}
                    if(text.startsWith("INSERT INTO TuTrucChuyenKhoThaoTac")){cacLanGhi++;yield rs(List.of(Map.of(1,401)));}
                    if(text.startsWith("SELECT p.id,'XUAT_KHO'")){truyVanThanhVien=new HashMap<>(args);assertTrue(text.contains("k.id=?"));
                        yield rs(List.of(Map.of("id",587,"sourceType","XUAT_KHO","status","DA_NHAN_HANG","code","NB-587","ticketType","Nhập bù","location","Tủ trực thử")));}
                    throw new UnsupportedOperationException(text);
                }
                case "executeUpdate"->{
                    if(text.startsWith("INSERT INTO TuTrucChuyenKho(")){chuyenKhoaThanhVien=(Integer)args.get(3);cacLanGhi++;yield 1;}
                    if(text.startsWith("UPDATE dbo.TuTrucNhuCauBu SET")){
                        assertTrue(text.contains("maKhoa=?"));
                        assertEquals(10,args.get(4));assertEquals(3,args.get(6));assertEquals(23,args.get(7));
                        if(!Objects.equals(args.get(3),((Integer)args.get(5))*10L))yield 0;
                        cacLanGhi++;yield 1;
                    }
                    if(text.startsWith("INSERT INTO dbo.TuTrucNhuCauBuClaim")){cacLanGhi++;yield 1;}
                    throw new UnsupportedOperationException(text);
                }
                default->throw new UnsupportedOperationException(m.getName());
            };
        });}
        ResultSet rs(List<? extends Map<?,?>> rows){int[] conTro={-1};return proxy(ResultSet.class,(p,m,a)->{
            if(m.getName().equals("next"))return ++conTro[0]<rows.size();if(m.getName().equals("close"))return null;
            Object giaTri=rows.get(conTro[0]).get(a[0]);return switch(m.getName()){
                case "getInt"->giaTri==null?0:((Number)giaTri).intValue();case "getLong"->giaTri==null?0L:((Number)giaTri).longValue();case "getString"->giaTri==null?null:giaTri.toString();case "getBigDecimal","getTimestamp","getDate"->giaTri;
                default->throw new UnsupportedOperationException(m.getName());};
        });}
    }
    @SuppressWarnings("unchecked") static <T>T proxy(Class<T> type,InvocationHandler handler){return (T)Proxy.newProxyInstance(type.getClassLoader(),new Class[]{type},handler);}
}

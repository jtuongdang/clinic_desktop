package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.examination.transfer.*;
import vn.clinicmanagement.domain.examination.TransferLyDoMa;
import vn.clinicmanagement.domain.facility.*;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.khambenh.LuotKhamRepository;
import java.lang.reflect.*;
import java.sql.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Executes the actual JDBC binder, mapper and transaction boundary without touching a live patient. */
class TransferKhoaPhongJdbcTest {
    static PhanQuyenNguCanh auth(){return new PhanQuyenNguCanh(2,2,"DOCTOR",10,20,UUID.randomUUID());}
    static PhongKham destination(){var coSo=new CoSo();coSo.setId(10);var khoa2=new Khoa();khoa2.setId(30);khoa2.setMaCoSo(10);khoa2.setCoSo(coSo);var phong=new PhongKham();phong.setId(102);phong.setMaKhoa(30);phong.setKhoa(khoa2);return phong;}
    @Test void departmentRoomAndReasonRoundTripTogetherInOneVersionedUpdate(){
        FakeDb db=new FakeDb();run(db,false,true);
        assertEquals(30,db.dongThanhVien.get("maKhoa"));assertEquals(102,db.dongThanhVien.get("maPhongKham"));assertEquals(8L,db.dongThanhVien.get("version"));assertTrue(db.dongThanhVien.get("lyDoChuyenTuyen").toString().startsWith("Ghi chú cũ; CLINICAL_SPECIALTY_REFERRAL"));assertEquals(1,db.cacCapNhatThanhVien);assertEquals(1,db.soLanXacNhan);assertEquals(0,db.soLanHoanTac);
    }
    @Test void auditFailureRollsBackBothIdsAndPreservesOriginalReason(){FakeDb db=new FakeDb();run(db,true,false);assertOriginal(db);assertEquals(1,db.cacCapNhatThanhVien);assertEquals(0,db.soLanXacNhan);assertEquals(1,db.soLanHoanTac);}
    @Test void versionConflictDoesNotCommitEitherDestinationId(){FakeDb db=new FakeDb();db.xungDot=true;run(db,false,false);assertOriginal(db);assertEquals(0,db.soLanXacNhan);assertEquals(1,db.soLanHoanTac);}
    static void assertOriginal(FakeDb db){assertEquals(20,db.dongThanhVien.get("maKhoa"));assertEquals(101,db.dongThanhVien.get("maPhongKham"));assertEquals(7L,db.dongThanhVien.get("version"));assertEquals("Ghi chú cũ",db.dongThanhVien.get("lyDoChuyenTuyen"));}
    static void run(FakeDb db,boolean failAudit,boolean success){
        var giaoDich=new JdbcGiaoDichQuanLy(()->db.ketNoiThanhVien);var khoLuuTru=new LuotKhamRepository(new JdbcConnectionProvider(giaoDich));
        IPhongKhamRepository cacPhong=proxy(IPhongKhamRepository.class,(p,m,a)->m.getName().equals("findTheoId")?Optional.of(destination()):null);
        IKiemToanWriteRepository kiemToan=new IKiemToanWriteRepository(){public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry){assertEquals(30,entry.idKhoa());if(failAudit)throw new IllegalStateException("Audit failure");}public void recordDocLap(HeThongKiemToanNhapLieu entry){}public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry){}public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry){}};
        var boXuLy=new TransferLuotKhamHandler(khoLuuTru,cacPhong,giaoDich,kiemToan);
        var nguCanh = auth();
        boXuLy.ganPhanQuyen(authorization(nguCanh));
        var ketQua=giaoDich.inTransaction(()->{
            var phanHoi=boXuLy.handle(new TransferLuotKhamCommand(501,102,TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL,"Chuyển khoa",nguCanh));
            if(phanHoi.isSuccess()){var reloaded=khoLuuTru.findTheoId(501).orElseThrow();assertEquals(30,reloaded.getMaKhoa());assertEquals(102,reloaded.getMaPhongKham());assertTrue(reloaded.getLyDoChuyenTuyen().contains("Chuyển khoa"));}
            return phanHoi;
        });assertEquals(success,ketQua.isSuccess());
    }
    static vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu authorization(PhanQuyenNguCanh c) {
        var employee=new vn.clinicmanagement.domain.identity.NhanVien();employee.setId(c.idNhanVien());employee.setHoatDong(true);
        var role=new vn.clinicmanagement.domain.identity.VaiTro();role.setId(c.idVaiTro());role.setTenVaiTro(c.maVaiTro());
        var employees=proxy(vn.clinicmanagement.domain.repositories.INhanVienRepository.class,(p,m,a)->switch(m.getName()) {
            case "findTheoId" -> Optional.of(employee);
            case "getVaiTroDaPhanCong" -> List.of(role);
            case "getPhamViLamViecDaPhanCong" -> List.of(new vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi(10,"Test",20,"Test"));
            default -> null;
        });
        var grant=new vn.clinicmanagement.domain.system.MaTranPhanQuyen();grant.setMaVaiTro(c.idVaiTro());grant.setPhanHe("BENH_AN_DIEN_TU");
        grant.setHanhDong(vn.clinicmanagement.domain.common.enums.HanhDongQuyen.SUA);grant.setDuocPhep(true);
        grant.setPhamViDuLieu(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.KHOA_PHONG);
        var system=proxy(vn.clinicmanagement.domain.repositories.IHeThongRepository.class,(p,m,a)->m.getName().equals("getMaTranQuyenTheoVaiTro")?List.of(grant):Optional.empty());
        return new vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu(id -> id.equals(c.idPhien())?Optional.of(
            new vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong.ActiveSession(id,c.idNhanVien(),c.idVaiTro(),c.maVaiTro(),10,20,true,true,true)):Optional.empty(),employees,system);
    }
    static final class FakeDb {
        final Map<String,Object> dongThanhVien=new HashMap<>();Map<String,Object> truocThanhVien;
        int cacCapNhatThanhVien,soLanXacNhan,soLanHoanTac;boolean xungDot;
        final Connection ketNoiThanhVien=proxy(Connection.class,(p,m,a)->switch(m.getName()){
            case "setAutoCommit"->{truocThanhVien=new HashMap<>(dongThanhVien);yield null;}
            case "prepareStatement"->statement((String)a[0]);
            case "commit"->{soLanXacNhan++;yield null;}
            case "rollback"->{soLanHoanTac++;dongThanhVien.clear();dongThanhVien.putAll(truocThanhVien);yield null;}
            case "close"->null;
            default->throw new UnsupportedOperationException(m.getName());
        });
        FakeDb(){dongThanhVien.put("id",501);dongThanhVien.put("version",7L);dongThanhVien.put("maBenhNhan",11);dongThanhVien.put("maCoSo",10);dongThanhVien.put("maKhoa",20);dongThanhVien.put("maPhongKham",101);dongThanhVien.put("maBacSi",2);dongThanhVien.put("trangThai","CHO_KHAM");dongThanhVien.put("lyDoChuyenTuyen","Ghi chú cũ");}
        PreparedStatement statement(String sql){Map<Integer,Object> args=new HashMap<>();return proxy(PreparedStatement.class,(p,m,a)->{if(m.getName().startsWith("set")){args.put((Integer)a[0],a[1]);return null;}return switch(m.getName()){
            case "close"->null;
            case "executeQuery"->resultSet(sql.startsWith("SELECT * FROM LuotKham"));
            case "executeUpdate"->{assertTrue(sql.startsWith("UPDATE LuotKham SET"));assertTrue(sql.contains("maKhoa=?"));assertTrue(sql.contains("maPhongKham=?"));assertTrue(sql.contains("WHERE id=? AND version=? AND isDeleted=0"));cacCapNhatThanhVien++;if(xungDot||!Objects.equals(args.get(args.size()-1),dongThanhVien.get("id"))||!Objects.equals(args.get(args.size()),dongThanhVien.get("version")))yield 0;String tapHop=sql.substring(sql.indexOf(" SET ")+5,sql.indexOf(" WHERE "));int ganThamSo=1;for(String phanCong:tapHop.split(",")){String[] truong=phanCong.split("=",2);if(truong[1].equals("?"))dongThanhVien.put(truong[0],args.get(ganThamSo++));}dongThanhVien.put("version",((Number)dongThanhVien.get("version")).longValue()+1);yield 1;}
            default->throw new UnsupportedOperationException(m.getName());};});}
        ResultSet resultSet(boolean hasRow){int[] conTro={0};return proxy(ResultSet.class,(p,m,a)->{if(m.getName().equals("next"))return hasRow&&conTro[0]++==0;if(m.getName().equals("close"))return null;Object giaTri=a==null?null:dongThanhVien.get(a[0].toString());return switch(m.getName()){
            case "getInt"->giaTri==null?0:((Number)giaTri).intValue();case "getLong"->giaTri==null?0L:((Number)giaTri).longValue();case "getBoolean"->Boolean.TRUE.equals(giaTri);case "getString"->giaTri==null?null:giaTri.toString();case "getObject","getTimestamp","getDate"->giaTri;default->throw new UnsupportedOperationException(m.getName());};});}
    }
    @SuppressWarnings("unchecked") static <T>T proxy(Class<T> type,InvocationHandler handler){return (T)Proxy.newProxyInstance(type.getClassLoader(),new Class[]{type},handler);}
}

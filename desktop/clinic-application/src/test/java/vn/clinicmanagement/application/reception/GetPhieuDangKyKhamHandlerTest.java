package vn.clinicmanagement.application.reception;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;

import vn.clinicmanagement.application.reception.print.PhieuDangKyKhamDTO;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

import vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamHandler;
import vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamQuery;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.identity.*;
import vn.clinicmanagement.domain.repositories.*;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;
import vn.clinicmanagement.domain.common.enums.*;
import java.util.*;
import java.lang.reflect.Proxy;
import static org.junit.jupiter.api.Assertions.*;

class GetPhieuDangKyKhamHandlerTest {
    @Test void thieuQuyenInKhongDocDuLieuVaKhongTuDungQuyenXem() {
        Fixture f=new Fixture(); f.cacQuyenCapThanhVien=List.of(f.grant(HanhDongQuyen.XEM));
        assertTrue(f.handler().handle(f.query(HanhDongQuyen.IN)).isFailure()); assertEquals(0,f.cacLanDocThanhVien);
        assertTrue(f.handler().handle(f.query(HanhDongQuyen.XUAT_FILE)).isFailure());assertEquals(0,f.cacLanDocThanhVien);
    }
    @Test void actorSaiHoacPhienHetHanKhongTruyVan() {
        Fixture f=new Fixture();f.hoatDongThanhVien=false;assertTrue(f.handler().handle(f.query(HanhDongQuyen.XEM)).isFailure());assertEquals(0,f.cacLanDocThanhVien);
        f.hoatDongThanhVien=true;
        var sai=new KiemToanTacNhanNguCanh(99,2,"RECEPTIONIST",3,4,"TEST",UUID.randomUUID());
        assertTrue(f.handler().handle(new GetPhieuDangKyKhamQuery(15,f.nguCanhThanhVien,sai)).isFailure());assertEquals(0,f.cacLanDocThanhVien);
    }
    @Test void truyenDungMaLuotKhamVaPhamViVaKhongTraDuLieuNeuGhiAuditThatBai() {
        Fixture f=new Fixture();assertTrue(f.handler().handle(f.query(HanhDongQuyen.XEM)).isSuccess());
        assertEquals(List.of(15,3,4),f.yeuCauThanhVien);assertEquals(1,f.cacLanDocThanhVien);
        f.kiemToanCacThatBai=true;assertTrue(f.handler().handle(f.query(HanhDongQuyen.IN)).isFailure());
    }
    @Test void khongCoLuotKhamTrongPhamViThiKhongTraDuLieu() {
        Fixture f=new Fixture();f.coDuLieu=false;assertTrue(f.handler().handle(f.query(HanhDongQuyen.XEM)).isFailure());
        assertTrue(f.handler().handle(new GetPhieuDangKyKhamQuery(0,f.nguCanhThanhVien,f.nguoiThucHienThanhVien)).isFailure());
    }
    static class Fixture {
        UUID phienThanhVien=UUID.randomUUID();
        PhanQuyenNguCanh nguCanhThanhVien=new PhanQuyenNguCanh(1,2,"RECEPTIONIST",3,4,phienThanhVien);
        KiemToanTacNhanNguCanh nguoiThucHienThanhVien=new KiemToanTacNhanNguCanh(1,2,"RECEPTIONIST",3,4,"TEST",UUID.randomUUID());
        List<MaTranPhanQuyen> cacQuyenCapThanhVien=List.of(grant(HanhDongQuyen.XEM),grant(HanhDongQuyen.IN),grant(HanhDongQuyen.XUAT_FILE));
        int cacLanDocThanhVien;List<Integer> yeuCauThanhVien;boolean hoatDongThanhVien=true,kiemToanCacThatBai,coDuLieu=true;
        MaTranPhanQuyen grant(HanhDongQuyen action) {var capQuyen=new MaTranPhanQuyen();capQuyen.setMaVaiTro(2);capQuyen.setPhanHe("RECEPTION");capQuyen.setHanhDong(action);capQuyen.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);capQuyen.setDuocPhep(true);return capQuyen;}
        GetPhieuDangKyKhamQuery query(HanhDongQuyen action){return new GetPhieuDangKyKhamQuery(15,nguCanhThanhVien,nguoiThucHienThanhVien,action);}
        GetPhieuDangKyKhamHandler handler() {
            var nhanVien=new NhanVien();nhanVien.setId(1);var vaiTro=new VaiTro();vaiTro.setId(2);vaiTro.setTenVaiTro("RECEPTIONIST");
            var cacNhanVien=(INhanVienRepository)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{INhanVienRepository.class},(p,m,a)->switch(m.getName()){
                case "findTheoId"->Optional.of(nhanVien);case "getVaiTroDaPhanCong"->List.of(vaiTro);case "getPhamViLamViecDaPhanCong"->List.of(new NhanVienWorkPhamVi(3,"TEST",4,"TEST"));default->throw new UnsupportedOperationException();});
            IHeThongRepository heThong=new IHeThongRepository(){public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int id){return cacQuyenCapThanhVien;}public Optional<String> getGiaTriThamSoHeThong(String key){return Optional.empty();}};
            var auth=new PhanQuyenDichVu(id->Optional.of(new ITraCuuPhienHoatDong.ActiveSession(phienThanhVien,1,2,"RECEPTIONIST",3,4,hoatDongThanhVien,true,true)),cacNhanVien,heThong);
            var kiemToan=(IKiemToanWriteRepository)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{IKiemToanWriteRepository.class},(p,m,a)->{if(kiemToanCacThatBai)throw new IllegalStateException("synthetic audit failure");return null;});
            return new GetPhieuDangKyKhamHandler((visit,facility,dept)->{cacLanDocThanhVien++;yeuCauThanhVien=List.of(visit,facility,dept);return coDuLieu?Optional.of(new PhieuDangKyKhamDTO(visit,"TEST","","","","",null,"","","",null,null,null,List.of())):Optional.empty();},auth,kiemToan);
        }
    }
}

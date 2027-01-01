package vn.clinicmanagement.web;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static vn.clinicmanagement.web.ApiTam.*;

/** Mỗi API đọc dữ liệu nhạy cảm chỉ mở cho đúng vai trò được cấp trong ma trận phân quyền. */
@EnabledIfSystemProperty(named="clinic.qa.schema.enabled",matches="true")
class PhanQuyenApiSqlServerTest {
    private static final List<String> VAI_TRO=List.of("ADMIN","DOCTOR","RECEPTIONIST","PHARMACIST","CASHIER","LAB_TECH");
    private static ApiTam api;private static final Map<String,Integer> NGUOI=new HashMap<>();
    @BeforeAll static void mo() { api=ApiTam.dung();VAI_TRO.forEach(v->NGUOI.put(v,nhanVien(v))); }

    private static void chiCho(String duong,String... duocPhep) {
        for (String vai:VAI_TRO) {
            int ma=api.goi(NGUOI.get(vai),"GET",duong,null).ma();
            if (List.of(duocPhep).contains(vai)) assertNotEquals(403,ma,vai+" phải xem được "+duong); else assertEquals(403,ma,vai+" không được xem "+duong);
        }
    }

    @Test void moiApiDocDungVaiTro() {
        for (String d:List.of("/system/employees","/system/roles","/system/roles/1/permissions","/system/audit","/system/settings")) chiCho(d,"ADMIN");
        for (String d:List.of("/reports/overview","/reports/revenue-by-department","/reports/print-data?type=PHIEU_THU")) chiCho(d,"ADMIN");
        chiCho("/reports/inventory-summary","ADMIN","PHARMACIST");
        chiCho("/billing/invoices","ADMIN","CASHIER","DOCTOR");
        chiCho("/reception/patients","ADMIN","RECEPTIONIST","CASHIER");
        chiCho("/reception/queue","ADMIN","RECEPTIONIST","DOCTOR");
        for (String d:List.of("/paraclinical/specimens","/paraclinical/lab/queue","/paraclinical/imaging","/paraclinical/images/khong-co.png")) chiCho(d,"ADMIN","DOCTOR","LAB_TECH");
        for (String d:List.of("/inventory/pharmacy/catalog","/inventory/cabinet/init")) chiCho(d,"ADMIN","DOCTOR","PHARMACIST","LAB_TECH");
    }

    @Test void bacSiChiThayHoaDonCuaLuotMinhKham() {
        int toi=NGUOI.get("DOCTOR"),khac=nhanVien("DOCTOR");int[] hoaDon=new int[2];int i=0;
        for (int bs:new int[]{toi,khac}) {
            int bn=benhNhan(),luot=luotKham(bn,"maBacSi,trangThai",bs+",'HOAN_THANH'");
            hoaDon[i++]=chay("INSERT dbo.HoaDon(soHoaDon,maLuotKham,maBenhNhan,maCoSo,ngayLap) VALUES(LEFT(NEWID(),20),"+luot+","+bn+",1,GETDATE())");
        }
        assertEquals(1,api.goi(toi,"GET","/billing/invoices?pageSize=200",null).noiDung().path("total").asInt());
        assertEquals(200,api.goi(toi,"GET","/billing/invoices/"+hoaDon[0],null).ma());
        assertEquals(403,api.goi(toi,"GET","/billing/invoices/"+hoaDon[1],null).ma());
        assertEquals(403,api.goi(toi,"GET","/billing/invoices/"+hoaDon[1]+"/slip-01kccb",null).ma());
        assertEquals(200,api.goi(NGUOI.get("CASHIER"),"GET","/billing/invoices/"+hoaDon[1],null).ma());
    }

    @Test void chiTiepDonSuaLienHeVaChiBenhNhanCungCoSo() {
        int bn=benhNhan();String duong="/reception/patients/"+bn+"/contact";var moi=Map.of("phone","0911222333","address","Cần Thơ");
        for (String vai:List.of("DOCTOR","PHARMACIST","CASHIER","LAB_TECH")) assertEquals(403,api.goi(NGUOI.get(vai),"PATCH",duong,moi).ma(),vai);
        assertEquals(200,api.goi(NGUOI.get("RECEPTIONIST"),"PATCH",duong,moi).ma());assertEquals("0911222333",doc("SELECT dienThoai FROM dbo.BenhNhan WHERE id="+bn));
        int ngoai=chay("INSERT dbo.BenhNhan(maBenhNhanFormat,ho,ten,ngaySinh) VALUES(LEFT(NEWID(),20),N'Ngoài',N'Cơ sở','1990-01-01')");
        assertEquals(404,api.goi(NGUOI.get("RECEPTIONIST"),"PATCH","/reception/patients/"+ngoai+"/contact",moi).ma());
        assertEquals(0,api.goi(NGUOI.get("RECEPTIONIST"),"GET","/reception/patients?keyword=Ngo%C3%A0i",null).noiDung().path("total").asInt());
    }

    @Test void chiKyThuatVienLayMauVaChayXetNghiem() {
        int dv=chay("INSERT dbo.DanhMucDichVu(maDichVu,tenDichVu,loaiDichVu,donGia,hoatDong) VALUES(LEFT(NEWID(),18),N'QA công thức máu','XET_NGHIEM',50000,1)");
        int luot=luotKham(benhNhan(),"maBacSi,trangThai",NGUOI.get("DOCTOR")+",'CHO_CLS'");
        int cd=chay("INSERT dbo.ChiDinhDichVu(maLuotKham,maDichVu,maBacSiChiDinh,soLuong,donGia,trangThai) VALUES("+luot+","+dv+","+NGUOI.get("DOCTOR")+",1,50000,'DA_CHI_DINH')");
        var than=Map.of("visitId",luot,"orderId",cd,"barcode","");
        for (String vai:List.of("DOCTOR","RECEPTIONIST","PHARMACIST","CASHIER"))
            for (String buoc:List.of("specimens/collect","lab/start","lab/release","lab/reopen")) assertNotEquals(200,api.goi(NGUOI.get(vai),"POST","/paraclinical/"+buoc,than).ma(),vai+" "+buoc);
        assertEquals("DA_CHI_DINH",doc("SELECT trangThai FROM dbo.ChiDinhDichVu WHERE id="+cd));
        var kq=api.goi(NGUOI.get("ADMIN"),"POST","/paraclinical/specimens/collect",than);assertEquals(200,kq.ma(),kq.toString());
    }

    @Test void loiQuyenTraVe403() {
        assertEquals(403,api.goi(NGUOI.get("DOCTOR"),"POST","/billing/invoices/99999/pay",Map.of("amount",1000,"paymentMethod","TIEN_MAT")).ma());
    }
}

package vn.clinicmanagement.web;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static vn.clinicmanagement.web.ApiTam.*;

@EnabledIfSystemProperty(named="clinic.qa.schema.enabled",matches="true")
class NghiepVuKhamSqlServerTest {
    private static ApiTam api;private static int bacSi,bacSiKhac,thuNgan,tiepDon,admin;
    @BeforeAll static void mo() { api=ApiTam.dung();bacSi=nhanVien("DOCTOR");bacSiKhac=nhanVien("DOCTOR");thuNgan=nhanVien("CASHIER");tiepDon=nhanVien("RECEPTIONIST");admin=nhanVien("ADMIN"); }
    private static Map<String,Object> benhAn(String tienSu,String chanDoan) {
        var m=new HashMap<String,Object>();m.put("tienSuBanThan",tienSu);m.put("primaryDiagnosisText",chanDoan);m.put("huongXuTri","CHO_VE_TOA");return m;
    }
    private static int thuoc(String hoatChat) {
        int id=chay("INSERT dbo.Item(maItem,tenItem,loaiItem,donViCoBan,hoatChat,giaBanMacDinh) VALUES(LEFT(NEWID(),20),N'QA "+hoatChat+"','THUOC',N'Viên',N'"+hoatChat+"',1000)");
        chay("INSERT dbo.TonKho(maKho,maItem,soLo,hanSuDung,soLuongTon,giaNhap,giaBan) VALUES(1,"+id+",'QA',DATEADD(year,1,GETDATE()),100,500,1000)");return id;
    }
    private static int dangKham(int benhNhan,int ai,String doiTuong) {
        int luot=luotKham(benhNhan,"trangThai,maBacSi,doiTuongKham","'DANG_KHAM',"+ai+",'"+doiTuong+"'");
        chay("INSERT dbo.HoaDon(soHoaDon,maLuotKham,maBenhNhan,maCoSo) VALUES(LEFT(NEWID(),20),"+luot+","+benhNhan+",1)");return luot;
    }
    private static ApiTam.KetQua keDon(int ai,int luot,boolean xacNhan,int... thuoc) {
        var dong=Arrays.stream(thuoc).mapToObj(id->Map.of("itemId",id,"soLuongKe",10,"duongDung","Uống","sang",1,"trua",0,"chieu",1,"toi",0,"soNgay",5,"huongDan","","donGiaKe",1000)).toList();
        return api.goi(ai,"POST","/examination/visits/"+luot+"/prescriptions",Map.of("ghiChu","","loiDan","","lines",dong,"confirmWarnings",xacNhan));
    }

    @BeforeEach void batDau() {
        bacSi=nhanVien("DOCTOR");
        // Mỗi bác sĩ và mỗi phòng chỉ có một lượt đang khám.
        try (var c=vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection.getConnection();var q=c.createStatement()) { q.executeUpdate("UPDATE dbo.LuotKham SET trangThai='HOAN_THANH' WHERE trangThai='DANG_KHAM'"); }
        catch (java.sql.SQLException ex) { throw new IllegalStateException(ex); }
    }
    @Test void chiBacSiPhuTrachDuocSuaBenhAn() {
        int luot=luotKham(benhNhan(),"trangThai,maBacSi","'CHO_KHAM',"+bacSi);String goc="/examination/visits/"+luot;
        for (int ai:new int[]{thuNgan,tiepDon,bacSiKhac}) {
            assertEquals(403,api.goi(ai,"PUT",goc+"/clinical",benhAn("","J06")).ma());
            assertEquals(403,api.goi(ai,"POST",goc+"/start",null).ma());
            assertEquals(403,api.goi(ai,"PUT",goc+"/note",Map.of("note","x")).ma());
            assertEquals(403,api.goi(ai,"POST",goc+"/transfer-room",Map.of("roomId",2)).ma());
        }
        assertEquals("CHO_KHAM",doc("SELECT trangThai FROM dbo.LuotKham WHERE id="+luot));
        assertEquals(200,api.goi(bacSi,"PUT",goc+"/clinical",benhAn("Khỏe","Viêm họng")).ma());
        assertEquals("DANG_KHAM",doc("SELECT trangThai FROM dbo.LuotKham WHERE id="+luot));
        assertEquals("1",doc("SELECT COUNT(*) FROM dbo.NhatKyHeThong WHERE hanhDong='EMR_UPDATED' AND loaiDoiTuong='VISIT' AND maDoiTuong='"+luot+"' AND maNhanVien="+bacSi));
    }
    private static boolean thayTrongHangDoi(int ai,int luot) {
        return api.goi(ai,"GET","/examination/queue?pageSize=200",null).noiDung().path("items").findValuesAsText("idLuotKham").contains(""+luot);
    }
    @Test void bacSiNhanLuotChuaCoNguoiPhuTrach() {
        int luot=luotKham(benhNhan(),"trangThai,ngayKham","'CHO_KHAM','"+java.time.LocalDate.now()+"'");
        assertTrue(thayTrongHangDoi(bacSi,luot),"bác sĩ cùng khoa phải thấy lượt chưa gán");
        assertEquals(403,api.goi(thuNgan,"GET","/examination/visits/"+luot,null).ma(),"thu ngân không đọc bệnh án");
        for (String phan:java.util.List.of("history","guardian","note","card")) assertEquals(403,api.goi(thuNgan,"GET","/examination/visits/"+luot+"/"+phan,null).ma(),phan);
        assertEquals(200,api.goi(bacSi,"POST","/examination/visits/"+luot+"/start",null).ma());
        assertEquals(""+bacSi,doc("SELECT maBacSi FROM dbo.LuotKham WHERE id="+luot));
        assertEquals(403,api.goi(bacSiKhac,"PUT","/examination/visits/"+luot+"/clinical",benhAn("","x")).ma());
        assertFalse(thayTrongHangDoi(bacSiKhac,luot),"đã có người nhận thì không hiện cho bác sĩ khác");
    }
    @Test void batDauLoiThiTraLuotVeChoCaKhoa() {
        dangKham(benhNhan(),bacSi,"THU_PHI");
        int luot=luotKham(benhNhan(),"trangThai,ngayKham","'CHO_KHAM','"+java.time.LocalDate.now()+"'");
        var batDau=api.goi(bacSi,"POST","/examination/visits/"+luot+"/start",null);
        assertEquals("EXAM_START_CONFLICT",batDau.loi(),batDau.toString());
        assertNull(doc("SELECT maBacSi FROM dbo.LuotKham WHERE id="+luot),"bác sĩ đang bận thì không giữ lượt");
        assertEquals(403,api.goi(thuNgan,"POST","/examination/visits/"+luot+"/start",null).ma());
        assertTrue(thayTrongHangDoi(bacSiKhac,luot));
    }
    @Test void canChanDoanMoiKetThucVaCanQuyenMoiMoLai() {
        int luot=luotKham(benhNhan(),"trangThai,maBacSi","'CHO_KHAM',"+bacSi);String goc="/examination/visits/"+luot;
        assertEquals("DIAGNOSIS_REQUIRED",api.goi(bacSi,"POST",goc+"/complete",benhAn("","")).loi());
        assertEquals("INVALID_STATE",api.goi(bacSi,"POST",goc+"/lock-emr",null).loi());
        var xong=api.goi(bacSi,"POST",goc+"/complete",benhAn("","Viêm họng cấp"));assertEquals(200,xong.ma(),xong.toString());
        assertEquals(403,api.goi(thuNgan,"POST",goc+"/lock-emr",null).ma());
        var khoa=api.goi(bacSi,"POST",goc+"/lock-emr",null);assertEquals(200,khoa.ma(),khoa.toString());
        assertEquals(403,api.goi(bacSi,"POST",goc+"/reopen",Map.of("reason","sửa")).ma());
        assertEquals("REASON_REQUIRED",api.goi(admin,"POST",goc+"/reopen",Map.of()).loi());
        var mo=api.goi(admin,"POST",goc+"/reopen",Map.of("reason","Ghi nhầm chẩn đoán"));assertEquals(200,mo.ma(),mo.toString());
        assertEquals("DANG_KHAM",doc("SELECT trangThai FROM dbo.LuotKham WHERE emrLocked=0 AND emrSignature IS NULL AND id="+luot));
        assertEquals("1",doc("SELECT COUNT(*) FROM dbo.NhatKyHeThong WHERE hanhDong='EMR_REOPENED' AND maDoiTuong='"+luot+"'"));
        assertTrue(doc("SELECT ghiChuTiepDon FROM dbo.LuotKham WHERE id="+luot).contains("Ghi nhầm chẩn đoán"));
    }
    @Test void huyTiepDonChiKhiChuaPhatSinh() {
        int cho=luotKham(benhNhan(),"trangThai,ghiChuTiepDon","'CHO_KHAM',N'Đi xe lăn'"),dangKham=luotKham(benhNhan(),"trangThai,maBacSi","'DANG_KHAM',"+bacSi);
        assertEquals(403,api.goi(thuNgan,"POST","/examination/visits/"+cho+"/cancel-reception",Map.of("reason","x")).ma());
        assertEquals("INVALID_STATE",api.goi(tiepDon,"POST","/examination/visits/"+dangKham+"/cancel-reception",Map.of("reason","x")).loi());
        var huy=api.goi(tiepDon,"POST","/examination/visits/"+cho+"/cancel-reception",Map.of("reason","Đổi lịch"));assertEquals(200,huy.ma(),huy.toString());
        assertEquals("Đi xe lăn | [Hủy tiếp đón: Đổi lịch]",doc("SELECT ghiChuTiepDon FROM dbo.LuotKham WHERE trangThai='DA_HUY' AND id="+cho));
    }
    @Test void chuyenPhongTraLuotVeHangCho() {
        int luot=luotKham(benhNhan(),"trangThai,maBacSi","'DANG_KHAM',"+bacSi);
        var chuyen=api.goi(bacSi,"POST","/examination/visits/"+luot+"/transfer-room",Map.of("roomId",2,"note","gần thang máy"));assertEquals(200,chuyen.ma(),chuyen.toString());
        assertEquals("[Chuyển phòng → PK Nhi 2: gần thang máy]",doc("SELECT ghiChuTiepDon FROM dbo.LuotKham WHERE trangThai='CHO_KHAM' AND maPhongKham=2 AND maBacSi IS NULL AND id="+luot));
        int luot2=luotKham(benhNhan(),"trangThai","'CHO_KHAM'");assertEquals(200,api.goi(admin,"POST","/examination/visits/"+luot2+"/transfer-room",Map.of("roomId",2)).ma());
    }
    @Test void canhBaoDiUngTuMoiNguonVaLuuXacNhanCuaBacSi() {
        int amox=thuoc("Amoxicillin"),cefixim=thuoc("Cefixim"),para=thuoc("Paracetamol"),para2=thuoc("Paracetamol");
        int bn=benhNhan();
        // Lượt cũ ở khoa khác ghi dị ứng lẫn trong tiền sử bản thân.
        chay("INSERT dbo.LuotKham(maBenhNhan,maCoSo,maKhoa,trangThai,tienSuBanThan) VALUES("+bn+",1,2,'HOAN_THANH',N'Hen phế quản [Dị ứng: Penicilin]')");
        int luot=dangKham(bn,bacSi,"THU_PHI");
        assertEquals("Penicilin",api.goi(bacSi,"GET","/examination/visits/"+luot,null).noiDung().path("allergies").path(0).asText());
        for (int t:new int[]{amox,cefixim}) { var kq=keDon(bacSi,luot,false,t);assertEquals(409,kq.ma(),kq.toString());assertEquals("ALLERGY_WARNING",kq.loi()); }
        assertEquals("DUPLICATE_DRUG_WARNING",keDon(bacSi,luot,false,para,para2).loi());
        assertEquals("0",doc("SELECT COUNT(*) FROM dbo.DonThuoc WHERE maLuotKham="+luot));
        var anToan=keDon(bacSi,luot,false,para);assertEquals(200,anToan.ma(),anToan.toString());
        int luot2=dangKham(bn,bacSi,"THU_PHI");
        var ep=keDon(bacSi,luot2,true,amox);assertEquals(200,ep.ma(),ep.toString());
        assertTrue(doc("SELECT ghiChu FROM dbo.DonThuoc WHERE maLuotKham="+luot2).startsWith("Bác sĩ vẫn kê sau cảnh báo:"));
        var donCho=new java.util.HashMap<String,String>();
        api.goi(nhanVien("PHARMACIST"),"GET","/inventory/pharmacy/prescriptions",null).noiDung().path("items").forEach(d->donCho.put(d.path("maLuotKham").asText(),d.path("ghiChu").asText()));
        assertTrue(donCho.get("LK-"+luot2).startsWith("Bác sĩ vẫn kê sau cảnh báo:"),"dược sĩ phải thấy cảnh báo");
        assertEquals("",donCho.get("LK-"+luot));
        int nguoiKhac=dangKham(benhNhan(),bacSi,"THU_PHI");assertEquals(200,keDon(bacSi,nguoiKhac,false,amox).ma());
        int phanLoai=benhNhan();chay("INSERT dbo.TienSuBenh(maBenhNhan,loaiTienSu,moTa,maCoSo,maKhoa,createdBy) VALUES("+phanLoai+",'DI_UNG',N'Paracetamol',1,2,1)");
        assertEquals("ALLERGY_WARNING",keDon(bacSi,dangKham(phanLoai,bacSi,"THU_PHI"),false,para).loi());
    }
    @Test void dangKyBangTheHetHanThiTienKhamTuTra() {
        int leTan=nhanVien("RECEPTIONIST"),dv=chay("INSERT dbo.DanhMucDichVu(maDichVu,tenDichVu,loaiDichVu,donGia,giaBHYT,hoatDong) VALUES(LEFT(NEWID(),18),N'QA khám','KHAM',150000,40000,1)");
        for (String han:new String[]{"2021-01-01",java.time.LocalDate.now().plusYears(1).toString()}) {
            var than=new java.util.HashMap<String,Object>(Map.of("hoTen","Lê Thị Thẻ","ngaySinh","1990-01-01","gioiTinh","F","roomId",1,"serviceId",dv,"reason","Khám","doiTuong","BHYT"));
            than.put("soBaoHiem","DN480"+String.format("%010d",Math.abs(java.util.UUID.randomUUID().getMostSignificantBits())%10000000000L));than.put("bhytTuNgay","2020-01-01");than.put("bhytDenNgay",han);than.put("mucHuong",80);
            var kq=api.goi(leTan,"POST","/reception/register",than);assertEquals(200,kq.ma(),kq.toString());
            assertEquals(han.startsWith("2021")?"THU_PHI/0":"BHYT/80",doc("SELECT CONCAT(c.doiTuongThanhToan,'/',c.tyLeHuong) FROM dbo.ChiTietHoaDon c JOIN dbo.HoaDon h ON h.id=c.maHoaDon WHERE h.maLuotKham="+kq.noiDung().path("idLuotKham").asInt()));
        }
    }
    /** Phí khám giữ mã dịch vụ; mã đó từng bị hiểu là mã chỉ định nên bảng kê xếp nhầm sang chẩn đoán hình ảnh. */
    @Test void bangKe01XepPhiKhamDungNhom() {
        int luot=dangKham(benhNhan(),bacSi,"THU_PHI");
        int chup=chay("INSERT dbo.DanhMucDichVu(maDichVu,tenDichVu,loaiDichVu,donGia,giaBHYT,hoatDong) VALUES(LEFT(NEWID(),18),N'QA chụp','CDHA',120000,0,1)");
        int phieu=chay("INSERT dbo.ChiDinhDichVu(maLuotKham,maDichVu,maBacSiChiDinh,donGia,trangThai) VALUES("+luot+","+chup+","+bacSi+",120000,'DA_CHI_DINH')");
        int hd=Integer.parseInt(doc("SELECT id FROM dbo.HoaDon WHERE maLuotKham="+luot));
        chay("INSERT dbo.ChiTietHoaDon(maHoaDon,loaiDoiTuong,maDoiTuong,moTa,soLuong,donGia,soTienBenhNhan) VALUES("+hd+",'DICH_VU_KHAM',"+phieu+",N'QA phí khám',1,100000,100000)");
        chay("INSERT dbo.ChiTietHoaDon(maHoaDon,loaiDoiTuong,maDoiTuong,moTa,soLuong,donGia,soTienBenhNhan) VALUES("+hd+",'DICH_VU_CLS',"+phieu+",N'QA chụp',1,120000,120000)");
        var ke=api.goi(thuNgan,"GET","/billing/invoices/"+hd+"/slip-01kccb",null);assertEquals(200,ke.ma(),ke.toString());
        String chu=ke.noiDung().toString();
        int kham=chu.indexOf("1. Khám bệnh:"),phi=chu.indexOf("QA phí khám"),hinh=chu.indexOf("4. Chẩn đoán hình ảnh:"),anh=chu.indexOf("QA chụp");
        assertTrue(kham>=0&&kham<phi&&phi<hinh&&hinh<anh,chu);
    }
    /** Web từng không gửi phòng thực hiện nên kỹ thuật viên khoa cận lâm sàng không thấy phiếu của khoa khác. */
    @Test void kyThuatVienKhoaKhacThayPhieuTheoPhongThucHien() {
        int ktv=nhanVien("LAB_TECH");chay("UPDATE dbo.NhanVienKhoa SET maKhoa=4 WHERE maNhanVien="+ktv);
        int phong=Integer.parseInt(doc("SELECT TOP 1 id FROM dbo.PhongKham WHERE maKhoa=4 AND hoatDong=1 AND isDeleted=0"));
        int dv=chay("INSERT dbo.DanhMucDichVu(maDichVu,tenDichVu,loaiDichVu,donGia,giaBHYT,hoatDong) VALUES(LEFT(NEWID(),18),N'QA máu','XET_NGHIEM',50000,0,1)");
        Object[] phongGui={null,phong,null,0};int[] layMau={409,200,200,409};
        for (int i=0;i<4;i++) {
            int luot=dangKham(benhNhan(),bacSi,"THU_PHI");
            var than=new java.util.HashMap<String,Object>(Map.of("serviceId",dv,"note",""));than.put("roomId",phongGui[i]);
            var chiDinh=api.goi(bacSi,"POST","/examination/visits/"+luot+"/orders",than);assertEquals(200,chiDinh.ma(),chiDinh.toString());
            int phieu=Integer.parseInt(doc("SELECT id FROM dbo.ChiDinhDichVu WHERE maLuotKham="+luot));
            assertEquals(layMau[i]==200?""+phong:null,doc("SELECT maPhongThucHien FROM dbo.ChiDinhDichVu WHERE id="+phieu),"lần "+i);
            boolean thay=false;for (var x:api.goi(ktv,"GET","/paraclinical/specimens?pageSize=200",null).noiDung().path("items")) thay|=x.path("idChiDinh").asInt()==phieu;
            assertEquals(layMau[i]==200,thay,"lần "+i);
            String vach=doc("SELECT ISNULL(soBarcode,'') FROM dbo.ChiDinhDichVu WHERE id="+phieu);
            assertEquals(layMau[i],api.goi(ktv,"POST","/paraclinical/specimens/collect",Map.of("visitId",luot,"barcode",vach,"orderId",phieu)).ma(),"lần "+i);
        }
    }
    @Test void mucHuongBhytLayTheoTheVaDoiDoiTuongCanTheConHan() {
        int coThe=benhNhan(),hetHan=benhNhan();
        chay("INSERT dbo.BaoHiem(maBenhNhan,soBaoHiem,ngayBatDau,ngayHetHan,mucHuong) VALUES("+coThe+",LEFT(NEWID(),15),'2020-01-01',DATEADD(year,1,GETDATE()),95)");
        chay("INSERT dbo.BaoHiem(maBenhNhan,soBaoHiem,ngayBatDau,ngayHetHan,mucHuong) VALUES("+hetHan+",LEFT(NEWID(),15),'2020-01-01','2021-01-01',95)");
        int dv=chay("INSERT dbo.DanhMucDichVu(maDichVu,tenDichVu,loaiDichVu,donGia,giaBHYT,hoatDong) VALUES(LEFT(NEWID(),18),N'QA siêu âm','CDHA',200000,100000,1)");
        chay("INSERT dbo.BaoHiem(maBenhNhan,loaiBaoHiem,soBaoHiem,ngayBatDau,ngayHetHan,mucHuong) VALUES("+hetHan+",'BAO_HIEM_TAI_NAN',LEFT(NEWID(),15),'2020-01-01',DATEADD(year,1,GETDATE()),100)");
        for (int bn:new int[]{coThe,hetHan}) {
            int luot=dangKham(bn,bacSi,"BHYT");
            var chiDinh=api.goi(bacSi,"POST","/examination/visits/"+luot+"/orders",Map.of("serviceId",dv,"note",""));assertEquals(200,chiDinh.ma(),chiDinh.toString());
            assertEquals(bn==coThe?"BHYT/95/95000.00":"THU_PHI/0/0.00",doc("SELECT CONCAT(ct.doiTuongThanhToan,'/',ct.tyLeHuong,'/',ct.soTienBHYT) FROM dbo.ChiTietHoaDon ct JOIN dbo.HoaDon h ON h.id=ct.maHoaDon WHERE h.maLuotKham="+luot));
        }
        int luot=dangKham(coThe,bacSi,"THU_PHI");
        api.goi(bacSi,"POST","/examination/visits/"+luot+"/orders",Map.of("serviceId",dv,"note",""));
        assertEquals(403,api.goi(bacSi,"POST","/examination/visits/"+luot+"/change-subject",Map.of("subjectType","BHYT")).ma());
        var doi=api.goi(thuNgan,"POST","/examination/visits/"+luot+"/change-subject",Map.of("subjectType","BHYT"));assertEquals(200,doi.ma(),doi.toString());
        assertEquals("5000.00",doc("SELECT soTienBenhNhanChiTra FROM dbo.HoaDon WHERE maLuotKham="+luot));
        int luotHetHan=dangKham(hetHan,bacSi,"THU_PHI");
        assertEquals("CHANGE_SUBJECT_FAILED",api.goi(thuNgan,"POST","/examination/visits/"+luotHetHan+"/change-subject",Map.of("subjectType","BHYT")).loi());
        assertEquals("THU_PHI",doc("SELECT doiTuongKham FROM dbo.LuotKham WHERE id="+luotHetHan));
    }
}

package vn.clinicmanagement.web;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static vn.clinicmanagement.web.ApiTam.*;

/** Lịch hẹn không đến, đơn nghỉ phép và chốt ca thu ngân, gọi qua API thật trên database tạm. */
@EnabledIfSystemProperty(named="clinic.qa.schema.enabled",matches="true")
class NghiepVuQuayVaNhanSuSqlServerTest {
    private static ApiTam api;
    @BeforeAll static void mo() { api=ApiTam.dung(); }

    private static int lichHen(int bacSi,String luc,String trangThai) {
        return chay("INSERT dbo.LichHen(maBenhNhan,maBacSi,maCoSo,maKhoa,thoiGianBatDau,thoiGianKetThuc,trangThai) VALUES("+benhNhan()+","+bacSi+",1,1,"+luc+",DATEADD(MINUTE,30,"+luc+"),'"+trangThai+"')");
    }
    /** Máy chủ SQL có thể chạy giờ UTC nên mốc giờ hẹn lấy theo phòng khám. */
    private static String gioPhongKham(int phut) { return "CAST('"+LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusMinutes(phut).withNano(0).toString().substring(0,16)+":00' AS DATETIME2)"; }
    private static String trangThai(int lich) { return doc("SELECT trangThai FROM dbo.LichHen WHERE id="+lich); }

    @Test void lichQuaGioMoiDuocGhiKhongDen() {
        int bacSi=nhanVien("DOCTOR"),leTan=nhanVien("RECEPTIONIST"),thuNgan=nhanVien("CASHIER");
        int quaGio=lichHen(bacSi,gioPhongKham(-2),"DA_XAC_NHAN"),sapToi=lichHen(bacSi,gioPhongKham(2),"DA_XAC_NHAN");
        assertEquals(403,api.goi(thuNgan,"POST","/reception/appointments/"+quaGio+"/no-show",null).ma());
        assertNotEquals(200,api.goi(leTan,"POST","/reception/appointments/"+sapToi+"/no-show",null).ma());
        assertEquals("DA_XAC_NHAN",trangThai(sapToi));
        assertEquals(200,api.goi(leTan,"POST","/reception/appointments/"+quaGio+"/no-show",null).ma());
        assertEquals("KHONG_DEN",trangThai(quaGio));
        String benhNhan=doc("SELECT maBenhNhan FROM dbo.LichHen WHERE id="+quaGio),dichVu=doc("SELECT TOP 1 id FROM dbo.DanhMucDichVu WHERE loaiDichVu IN('KHAM','KHAM_BENH') AND hoatDong=1 AND isDeleted=0");
        var denTre=api.goi(leTan,"POST","/reception/appointments/"+quaGio+"/check-in",Map.of("patientId",Integer.parseInt(benhNhan),"doctorId",bacSi,"departmentId",1,"roomId",1,"serviceId",Integer.parseInt(dichVu),"reason","Đến trễ"));
        assertEquals(200,denTre.ma(),denTre.noiDung().toString());assertEquals("HOAN_THANH",trangThai(quaGio));
        int homQua=lichHen(bacSi,gioPhongKham(-1440),"CHO_XAC_NHAN"),daHuy=lichHen(bacSi,gioPhongKham(-1440),"DA_HUY");
        assertTrue(api.goi(leTan,"POST","/reception/appointments/no-show-overdue",null).noiDung().path("updated").asInt()>=1);
        assertEquals("KHONG_DEN",trangThai(homQua));
        assertEquals("DA_HUY",trangThai(daHuy));
        assertEquals("DA_XAC_NHAN",trangThai(sapToi));
    }

    /** Màn tiếp đón đọc thẳng các trường này; thiếu id thì lưu lại sẽ tạo bệnh nhân trùng. */
    @Test void traCuuBenhNhanCuTraDungTruongManHinhCan() {
        int leTan=nhanVien("RECEPTIONIST"),bn=benhNhan();String dienThoai="09"+String.format("%08d",bn);
        chay("UPDATE dbo.BenhNhan SET dienThoai='"+dienThoai+"',gioiTinh='F',passwordHash='bi-mat' WHERE id="+bn);
        chay("INSERT dbo.BaoHiem(maBenhNhan,loaiBaoHiem,soBaoHiem,ngayBatDau,ngayHetHan,mucHuong) VALUES("+bn+",'BHYT','GD4000000000099','2020-01-01','2021-12-31',80)");
        var tra=api.goi(leTan,"GET","/reception/patients/lookup?keyword="+dienThoai,null);
        assertEquals(200,tra.ma(),tra.noiDung().toString());var p=tra.noiDung().path(0);
        assertEquals(bn,p.path("id").asInt());assertEquals("Lê An",p.path("hoTen").asText());assertEquals("1990-01-01",p.path("ngaySinh").asText());
        assertEquals("F",p.path("gioiTinh").asText());assertEquals(dienThoai,p.path("dienThoai").asText());assertFalse(p.path("maBenhNhan").asText().isBlank());
        assertEquals("GD4000000000099",p.path("soTheBHYT").asText());assertEquals("2021-12-31",p.path("bhytDenNgay").asText());
        assertFalse(tra.noiDung().toString().contains("bi-mat"));
    }

    /** Trước đây tiếp nhận từ lịch hẹn không lập hóa đơn nên bác sĩ không chỉ định hay kê đơn được. */
    @Test void tiepNhanTuLichHenCoHoaDonVaChiDinhDuoc() {
        int bacSi=nhanVien("DOCTOR"),leTan=nhanVien("RECEPTIONIST"),lich=lichHen(bacSi,gioPhongKham(5),"DA_XAC_NHAN");
        int benhNhan=Integer.parseInt(doc("SELECT maBenhNhan FROM dbo.LichHen WHERE id="+lich));
        int dichVu=Integer.parseInt(doc("SELECT TOP 1 id FROM dbo.DanhMucDichVu WHERE loaiDichVu='KHAM_BENH' AND donGia>0 AND hoatDong=1 AND isDeleted=0"));
        var than=Map.of("patientId",benhNhan,"doctorId",bacSi,"departmentId",1,"roomId",1,"serviceId",dichVu,"reason","Ho");
        var vao=api.goi(leTan,"POST","/reception/appointments/"+lich+"/check-in",than);
        assertEquals(200,vao.ma(),vao.noiDung().toString());int luot=vao.noiDung().path("idLuotKham").asInt();
        String hoaDon=" FROM dbo.HoaDon h JOIN dbo.DangKyKhamGia g ON g.maLuotKham=h.maLuotKham WHERE h.isDeleted=0 AND h.maLuotKham="+luot;
        assertEquals("1",doc("SELECT COUNT(*)"+hoaDon+" AND h.trangThai='CHO_THANH_TOAN' AND h.tongTien=g.donGia AND h.soTienBenhNhanChiTra=g.donGia AND h.daThanhToan=0"));
        assertEquals("1",doc("SELECT COUNT(*) FROM dbo.ChiTietHoaDon c JOIN dbo.HoaDon h ON h.id=c.maHoaDon WHERE h.maLuotKham="+luot+" AND c.loaiDoiTuong='DICH_VU_KHAM' AND c.maDoiTuong="+dichVu));
        assertEquals("1",doc("SELECT COUNT(*) FROM dbo.CongNoBenhNhan n JOIN dbo.HoaDon h ON h.id=n.maHoaDon WHERE h.maLuotKham="+luot+" AND n.soTienNo=h.soTienBenhNhanChiTra"));
        assertNotEquals(200,api.goi(leTan,"POST","/reception/appointments/"+lich+"/check-in",than).ma(),"bấm hai lần");
        assertEquals("1",doc("SELECT COUNT(*) FROM dbo.LuotKham WHERE maLichHen="+lich));
        assertEquals(200,api.goi(bacSi,"POST","/examination/visits/"+luot+"/start",null).ma());
        int xetNghiem=Integer.parseInt(doc("SELECT id FROM dbo.DanhMucDichVu WHERE maDichVu='XN_CTM'"));
        var chiDinh=api.goi(bacSi,"POST","/examination/visits/"+luot+"/orders",Map.of("serviceId",xetNghiem,"note",""));
        assertEquals(200,chiDinh.ma(),chiDinh.noiDung().toString());
        assertEquals("2",doc("SELECT COUNT(*) FROM dbo.ChiTietHoaDon c JOIN dbo.HoaDon h ON h.id=c.maHoaDon WHERE c.isDeleted=0 AND h.maLuotKham="+luot));
    }

    @Test void nghiPhepDuyetXongThiKhoaLichVaChamPhep() {
        int bacSi=nhanVien("DOCTOR"),nguoiKhac=nhanVien("DOCTOR"),quanLy=nhanVien("ADMIN");
        LocalDate ngay=LocalDate.now().plusDays(10);
        int loaiCa=chay("INSERT dbo.LoaiCa(tenLoaiCa) VALUES(N'QA')"),ca=chay("INSERT dbo.CaTruc(maLoaiCa,tenCa,gioBatDau,gioKetThuc) VALUES("+loaiCa+",N'Sáng','07:30','11:30')");
        int lichTruc=chay("INSERT dbo.LichLamViec(maNhanVien,maCaTruc,maCoSo,maKhoa,ngayLamViec,trangThai) VALUES("+bacSi+","+ca+",1,1,'"+ngay+"','LAM_VIEC')");
        lichHen(bacSi,"CAST('"+ngay+"T08:00:00' AS DATETIME2)","DA_XAC_NHAN");
        var don=Map.of("type","PHEP_NAM","from",ngay.toString(),"to",ngay.toString(),"reason","Việc gia đình");
        var tao=api.goi(bacSi,"POST","/hr/leaves",don);assertEquals(200,tao.ma(),tao.noiDung().toString());int id=tao.noiDung().path("id").asInt();
        assertEquals(400,api.goi(bacSi,"POST","/hr/leaves",don).ma(),"đơn trùng ngày");
        assertEquals(0,api.goi(nguoiKhac,"GET","/hr/leaves",null).noiDung().path("total").asInt(),"không thấy đơn người khác");
        assertEquals(403,api.goi(nguoiKhac,"POST","/hr/leaves/"+id+"/cancel",null).ma());
        assertEquals(404,api.goi(nguoiKhac,"GET","/hr/leaves/"+id,null).ma(),"không in được đơn người khác");
        var banIn=api.goi(bacSi,"GET","/hr/leaves/"+id,null);assertEquals(200,banIn.ma(),banIn.toString());
        assertEquals("QA DOCTOR",banIn.noiDung().path("hoTen").asText());assertFalse(banIn.noiDung().path("khoa").asText().isBlank());
        assertEquals(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).toString(),banIn.noiDung().path("lapLuc").asText().substring(0,10));
        assertTrue(banIn.noiDung().path("duyetLuc").isNull());
        assertEquals(403,api.goi(bacSi,"POST","/hr/leaves/"+id+"/decision",Map.of("approve",true)).ma());
        String khungGio="/reception/doctors/"+bacSi+"/slots?date="+ngay;
        assertFalse(api.goi(quanLy,"GET",khungGio,null).noiDung().path("slots").isEmpty(),"đơn chờ duyệt chưa khóa lịch");
        var duyet=api.goi(quanLy,"POST","/hr/leaves/"+id+"/decision",Map.of("approve",true));
        assertEquals(200,duyet.ma(),duyet.noiDung().toString());
        assertEquals(1,duyet.noiDung().path("leaveShifts").asInt());assertEquals(1,duyet.noiDung().path("appointmentsToMove").asInt());
        assertTrue(api.goi(quanLy,"GET",khungGio,null).noiDung().path("slots").isEmpty());
        var daDuyet=api.goi(quanLy,"GET","/hr/leaves/"+id,null).noiDung();
        assertEquals("QA ADMIN",daDuyet.path("nguoiDuyet").asText());assertFalse(daDuyet.path("duyetLuc").isNull());
        String phep="SELECT COUNT(*) FROM dbo.ChamCong WHERE isDeleted=0 AND trangThai='NGHI_PHEP' AND maLichLamViec="+lichTruc;
        assertEquals("1",doc(phep));
        assertEquals("ON_LEAVE",api.goi(quanLy,"POST","/hr/schedules",Map.of("employeeId",bacSi,"shiftId",ca,"date",ngay.toString())).loi());
        assertEquals(400,api.goi(quanLy,"POST","/hr/leaves/"+id+"/decision",Map.of("approve",false,"note","x")).ma(),"không xử lý lại đơn đã duyệt");
        assertEquals(200,api.goi(bacSi,"POST","/hr/leaves/"+id+"/cancel",null).ma());
        assertEquals("0",doc(phep));
        assertFalse(api.goi(quanLy,"GET",khungGio,null).noiDung().path("slots").isEmpty());
    }

    /** Bản desktop xếp lịch thẳng qua repository này. */
    @Test void desktopKhongXepLichVaoNgayNghi() {
        int bacSi=nhanVien("DOCTOR"),quanLy=nhanVien("ADMIN");
        int loaiCa=chay("INSERT dbo.LoaiCa(tenLoaiCa) VALUES(N'QA')"),ca=chay("INSERT dbo.CaTruc(maLoaiCa,tenCa,gioBatDau,gioKetThuc) VALUES("+loaiCa+",N'Sáng','07:30','11:30')");
        LocalDate tu=LocalDate.now().plusDays(20),den=tu.plusDays(6);
        chay("INSERT dbo.NghiPhep(maNhanVien,maCoSo,loaiNghiPhep,tuNgay,denNgay,lyDo,trangThai,createdBy) VALUES("+bacSi+",1,'PHEP_NAM','"+tu.plusDays(2)+"','"+tu.plusDays(3)+"',N'QA','DA_DUYET',"+bacSi+")");
        chay("INSERT dbo.NghiPhep(maNhanVien,maCoSo,loaiNghiPhep,tuNgay,denNgay,lyDo,trangThai,createdBy) VALUES("+bacSi+",1,'PHEP_NAM','"+tu.plusDays(5)+"','"+tu.plusDays(5)+"',N'QA','CHO_DUYET',"+bacSi+")");
        var lich=new vn.clinicmanagement.infrastructure.persistence.nhansu.NhanSuRepository(new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider(new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy()));
        assertEquals(List.of(tu.plusDays(2),tu.plusDays(3)),lich.getNgayNghiPhep(bacSi,tu,den));
        assertEquals(List.of(tu.plusDays(3)),lich.getNgayNghiPhep(bacSi,tu.plusDays(3),den),"chỉ lấy phần nằm trong khoảng");
        assertEquals(5,lich.createLichLamViecHangLoat(bacSi,ca,1,1,1,tu,den,false,"",quanLy));
        assertEquals("0",doc("SELECT COUNT(*) FROM dbo.LichLamViec WHERE maNhanVien="+bacSi+" AND ngayLamViec BETWEEN '"+tu.plusDays(2)+"' AND '"+tu.plusDays(3)+"'"));
        assertThrows(IllegalStateException.class,()->lich.createLichLamViec(bacSi,ca,1,1,1,tu.plusDays(2),"",quanLy));
        assertEquals(7,lich.createLichLamViecHangLoat(quanLy,ca,1,1,1,tu,den,false,"",quanLy),"người không nghỉ vẫn xếp đủ");
    }

    @Test void chiNguoiCoQuyenKhoMoiXemNhaThuoc() {
        int duocSi=nhanVien("PHARMACIST"),leTan=nhanVien("RECEPTIONIST"),bacSi=nhanVien("DOCTOR");
        for (String duong:List.of("init","catalog","tickets","prescriptions","tickets/DON_THUOC/1")) {
            assertEquals(403,api.goi(leTan,"GET","/inventory/pharmacy/"+duong,null).ma(),duong);
            assertEquals(200,api.goi(duocSi,"GET","/inventory/pharmacy/"+duong,null).ma(),duong);
        }
        assertEquals(403,api.goi(bacSi,"GET","/inventory/pharmacy/prescriptions",null).ma(),"danh sách đơn chỉ cho người cấp phát");
        var thieuHan=Map.of("warehouseId",1,"supplierId",1,"lines",List.of(Map.of("itemId",1,"soLo","L1","soLuong",1)));
        assertEquals("EXPIRY_REQUIRED",api.goi(duocSi,"POST","/inventory/pharmacy/supplier-import",thieuHan).loi());
    }

    private static int hoaDon() {
        int bn=benhNhan(),luot=luotKham(bn,"","");
        return chay("INSERT dbo.HoaDon(soHoaDon,maLuotKham,maBenhNhan,maCoSo) VALUES(LEFT(NEWID(),20),"+luot+","+bn+",1)");
    }
    private static void thu(int hoaDon,int ai,String tien,String cach) { chay("INSERT dbo.PhieuThu(maHoaDon,soTien,ngayThu,phuongThuc,nguoiThu) VALUES("+hoaDon+","+tien+",SYSDATETIME(),'"+cach+"',"+ai+")"); }

    @Test void chotCaMotLanVaLechTienPhaiGhiLyDo() throws Exception {
        int thuNgan=nhanVien("CASHIER"),nguoiKhac=nhanVien("CASHIER"),bacSi=nhanVien("DOCTOR"),hd=hoaDon();
        thu(hd,thuNgan,"300000","TIEN_MAT");thu(hd,thuNgan,"500000","CHUYEN_KHOAN");thu(hd,nguoiKhac,"70000","TIEN_MAT");
        chay("INSERT dbo.PhieuHoanTra(maHoaDon,soTien,ngayHoan,phuongThuc,nguoiHoan,lyDo) VALUES("+hd+",50000,SYSDATETIME(),'TIEN_MAT',"+thuNgan+",N'QA')");
        assertEquals(403,api.goi(bacSi,"GET","/billing/shift-closings/open",null).ma());
        var mo=api.goi(thuNgan,"GET","/billing/shift-closings/open",null).noiDung().path("items").get(0);
        assertEquals(2,mo.path("soPhieuThu").asInt());assertEquals(1,mo.path("soPhieuHoan").asInt());
        String ngay=mo.path("ngay").asText();
        assertEquals("SHIFT_CHANGED",api.goi(thuNgan,"POST","/billing/shift-closings",Map.of("date",ngay,"receiptCount",2,"countedCash",250000)).loi());
        assertEquals(400,api.goi(thuNgan,"POST","/billing/shift-closings",Map.of("date",ngay,"receiptCount",3,"countedCash",240000)).ma(),"lệch tiền mà không ghi lý do");
        var chot=api.goi(thuNgan,"POST","/billing/shift-closings",Map.of("date",ngay,"receiptCount",3,"countedCash",240000,"note","Thiếu tiền lẻ"));
        assertEquals(200,chot.ma(),chot.noiDung().toString());
        assertEquals(-10000,chot.noiDung().path("chenhLech").asInt());assertEquals(500000,chot.noiDung().path("khongTienMatThu").asInt());
        assertEquals("SHIFT_CHANGED",api.goi(thuNgan,"POST","/billing/shift-closings",Map.of("date",ngay,"receiptCount",3,"countedCash",0)).loi());
        assertTrue(api.goi(thuNgan,"GET","/billing/shift-closings/open",null).noiDung().path("items").isEmpty());
        assertEquals(1,api.goi(nguoiKhac,"GET","/billing/shift-closings/open",null).noiDung().path("items").get(0).path("soPhieuThu").asInt(),"không chốt nhầm phiếu người khác");
        assertTrue(api.goi(nguoiKhac,"GET","/billing/shift-closings",null).noiDung().path("items").isEmpty());
        try (var c=SqlConnection.getConnection();var q=c.createStatement()) {
            assertThrows(java.sql.SQLException.class,()->q.executeUpdate("UPDATE dbo.ChotCaThuNgan SET ghiChu=N'sửa' WHERE maNhanVien="+thuNgan));
        }
    }

    @Test void haiMayChotCungLucChiMotBenDuoc() throws Exception {
        int thuNgan=nhanVien("CASHIER"),hd=hoaDon();thu(hd,thuNgan,"100000","TIEN_MAT");
        String ngay=doc("SELECT CONVERT(VARCHAR(10),SYSDATETIME(),23)");
        var than=Map.of("date",ngay,"receiptCount",1,"countedCash",100000);
        var nhom=java.util.concurrent.Executors.newFixedThreadPool(4);
        try {
            var viec=new ArrayList<java.util.concurrent.Future<Integer>>();
            for (int i=0;i<4;i++) viec.add(nhom.submit(()->api.goi(thuNgan,"POST","/billing/shift-closings",than).ma()));
            var ma=new ArrayList<Integer>();for (var v:viec) ma.add(v.get());Collections.sort(ma);
            assertEquals(List.of(200,409,409,409),ma);
        } finally { nhom.shutdownNow(); }
        assertEquals("1",doc("SELECT COUNT(*) FROM dbo.ChotCaThuNgan WHERE maNhanVien="+thuNgan));
    }
}

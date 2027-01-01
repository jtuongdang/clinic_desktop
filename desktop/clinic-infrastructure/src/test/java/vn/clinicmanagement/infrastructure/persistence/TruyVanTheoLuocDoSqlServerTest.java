package vn.clinicmanagement.infrastructure.persistence;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.reports.print.BaoCaoMau;
import vn.clinicmanagement.infrastructure.persistence.baocao.BaoCaoXemTruocRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongGiamSatChiTietRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.*;
import vn.clinicmanagement.infrastructure.persistence.khambenh.LuotKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.baocao.NhaThuocBaoCaoRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.NhaThuocPhieuRepository;
import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonDieuChinhRepository;
import java.sql.SQLException;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Chạy các truy vấn từng dùng sai tên cột trên lược đồ đầy đủ. Chỉ dùng database tạm clinic_qa_schema_*
 * đã nạp scripts/clinic_database_full.sql, không dùng database đang sử dụng.
 */
@EnabledIfSystemProperty(named="clinic.qa.schema.enabled",matches="true")
class TruyVanTheoLuocDoSqlServerTest {
    private static int benhNhan, luotKham, donThuoc, hoaDon;
    private static JdbcConnectionProvider ketNoi() { return new JdbcConnectionProvider(new JdbcGiaoDichQuanLy()); }
    private static int them(String sql) throws SQLException {
        try (var c=SqlConnection.getConnection();var q=c.createStatement();var rs=q.executeQuery("SET NOCOUNT ON; "+sql+"; SELECT CAST(SCOPE_IDENTITY() AS int)")) { rs.next();return rs.getInt(1); }
    }
    private static String doc(String sql) throws SQLException {
        try (var c=SqlConnection.getConnection();var q=c.createStatement();var rs=q.executeQuery(sql)) { assertTrue(rs.next());return rs.getString(1); }
    }
    @BeforeAll static void duLieu() throws SQLException {
        if (!System.getenv().getOrDefault("DB_URL","").matches("jdbc:sqlserver://127\\.0\\.0\\.1:[0-9]+;databaseName=clinic_qa_schema_[a-z0-9_]+;.*")
                || System.getenv().containsKey("DB_CONNECTION_STRING")) throw new IllegalStateException("Cần database QA riêng.");
        assertTrue(doc("SELECT DB_NAME()").startsWith("clinic_qa_schema_"));
        benhNhan=them("INSERT dbo.BenhNhan(maBenhNhanFormat,ho,ten,ngaySinh) VALUES(LEFT(NEWID(),20),N'Trần',N'Bình','1990-01-01')");
        luotKham=them("INSERT dbo.LuotKham(maBenhNhan,maCoSo,maKhoa,maBacSi) VALUES("+benhNhan+",1,1,2)");
        int item=them("INSERT dbo.Item(maItem,tenItem,loaiItem,donViCoBan,nhomThuoc) VALUES(LEFT(NEWID(),20),N'Vitamin QA','THUOC',N'Viên',N'Thực phẩm chức năng')");
        donThuoc=them("INSERT dbo.DonThuoc(maLuotKham,maBacSi,maCoSo,maKhoXuat) VALUES("+luotKham+",2,1,1)");
        them("INSERT dbo.ChiTietDonThuoc(maDonThuoc,maItem,soLuongKe) VALUES("+donThuoc+","+item+",2)");
        them("INSERT dbo.PhieuNhapKho(soPhieuNhap,maKho,maNhaCungCap) SELECT LEFT(NEWID(),20),1,MIN(id) FROM dbo.NhaCungCap");
        them("INSERT dbo.PhieuXuatKho(soPhieuXuat,maKhoXuat) VALUES(LEFT(NEWID(),20),1)");
        hoaDon=them("INSERT dbo.HoaDon(soHoaDon,maLuotKham,maBenhNhan,maCoSo) VALUES(LEFT(NEWID(),20),"+luotKham+","+benhNhan+",1)");
        for (String hanhDong:new String[]{"BILL_PAYMENT_COLLECTED","CATALOG_VIEW"})
            them("INSERT dbo.NhatKyHeThong(hanhDong,loaiDoiTuong,maDoiTuong,ketQua) VALUES('"+hanhDong+"','INVOICE','"+hoaDon+"','SUCCESS')");
        them("INSERT dbo.NhatKyHeThong(hanhDong,loaiDoiTuong,maDoiTuong,ketQua) VALUES('BILL_REFUND_ISSUED','INVOICE','"+hoaDon+"9','SUCCESS')");
    }
    @Test void huyTiepDonGhiLyDoVaGiuGhiChuCu() throws SQLException {
        for (String cu:new String[]{"NULL","N'Dị ứng penicillin'","REPLICATE(N'x',500)"}) {
            int id=them("INSERT dbo.LuotKham(maBenhNhan,maCoSo,maKhoa,ghiChuTiepDon) VALUES("+benhNhan+",1,1,"+cu+")");
            var kho=new LuotKhamRepository(ketNoi());
            assertFalse(kho.huyLuotChuaPhatSinh(id,1,99,2,"Sai phiên bản"));
            assertTrue(kho.huyLuotChuaPhatSinh(id,1,0,2," Bệnh nhân đổi lịch "));
            assertEquals("DA_HUY",doc("SELECT trangThai FROM dbo.LuotKham WHERE id="+id));
            String ghiChu=doc("SELECT ghiChuTiepDon FROM dbo.LuotKham WHERE id="+id);
            assertTrue(ghiChu.endsWith("[Hủy tiếp đón: Bệnh nhân đổi lịch]"),ghiChu);
            if (cu.contains("penicillin")) assertTrue(ghiChu.startsWith("Dị ứng penicillin | "),ghiChu);
            assertTrue(ghiChu.length()<=500);
        }
        int id=them("INSERT dbo.LuotKham(maBenhNhan,maCoSo,maKhoa) VALUES("+benhNhan+",1,1)");
        assertTrue(new LuotKhamRepository(ketNoi()).huyLuotChuaPhatSinh(id,1,0,2,"d".repeat(500)));
        assertTrue(doc("SELECT ghiChuTiepDon FROM dbo.LuotKham WHERE id="+id).startsWith("[Hủy tiếp đón: d"));
    }
    @Test void lichSuHoaDonChiGomThayDoiCuaDungHoaDon() {
        var lichSu=HoaDonDieuChinhRepository.getLichSuHoaDon(hoaDon);
        assertEquals(1,lichSu.size());assertEquals("BILL_PAYMENT_COLLECTED",lichSu.get(0)[1]);assertEquals("SUCCESS",lichSu.get(0)[3]);
    }
    @Test void danhSachPhieuCoDuBaLoai() {
        var ds=NhaThuocPhieuRepository.getDanhSachPhieuKhoNhaThuoc();
        for (String loai:new String[]{"NHAP_KHO","XUAT_KHO","DON_THUOC"}) assertTrue(ds.stream().anyMatch(p->p.type().equals(loai)),loai);
        var don=ds.stream().filter(p->p.type().equals("DON_THUOC")&&p.id()==donThuoc).findFirst().orElseThrow();
        assertEquals("DT-"+donThuoc,don.code());assertEquals("LK-"+luotKham,don.visitCode());assertEquals("Trần Bình",don.patientOrSource());assertEquals(1,don.warehouseId());
    }
    @Test void phieuVaBaoCaoThucPhamChucNang() {
        var kho=new NhaThuocBaoCaoRepository(ketNoi());
        var phieu=kho.getThongTinTuVanTrongPhamVi(luotKham,1,1);
        assertEquals("LK-"+luotKham,phieu.maLuotKham());assertFalse(phieu.maBenhNhan().isBlank());assertEquals("Trần Bình",phieu.tenBenhNhan());
        var baoCao=kho.getBaoCaoTuVanThucPhamChucNang(1,LocalDateTime.now().minusDays(1),LocalDateTime.now().plusDays(1));
        assertTrue(baoCao.toString().contains("LK-"+luotKham));
    }
    @Test void giamSatVaXemTruocDonThuoc() throws SQLException {
        assertTrue(HeThongGiamSatChiTietRepository.getTomTatBanGhiGiamSat("VISIT",""+luotKham).startsWith("Lượt khám: LK-"+luotKham));
        var bang=BaoCaoXemTruocRepository.getDuLieuXemTruoc(new BaoCaoMau("x","QA","QA","Đơn thuốc","","",""),LocalDate.now().minusDays(1),LocalDate.now().plusDays(1),1,0);
        assertTrue(bang.rows().stream().anyMatch(d->"Vitamin QA".equals(d[3])));
    }
}

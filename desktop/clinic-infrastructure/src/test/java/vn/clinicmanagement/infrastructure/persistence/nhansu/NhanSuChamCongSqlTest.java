package vn.clinicmanagement.infrastructure.persistence.nhansu;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.sql.*;
import java.time.*;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Chỉ chạy trên bản sao SQL Server có tên clinic_qa_ được tạo riêng cho kiểm thử. */
@EnabledIfSystemProperty(named = "clinic.qa.shift.enabled", matches = "true")
class NhanSuChamCongSqlTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final LocalDate NGAY = LocalDate.of(2031, 5, 19);

    @Test void chonCaDanhDauDieuChinhVaDongBoLuong() throws Exception {
        String url = System.getenv().getOrDefault("DB_URL", "");
        assertTrue(url.matches("jdbc:sqlserver://127\\.0\\.0\\.1:[0-9]+;databaseName=clinic_qa_[a-z0-9_]+;.*"));
        assertNull(System.getenv("DB_CONNECTION_STRING"));
        try (var c = SqlConnection.getConnection()) {
            assertTrue(value(c, "SELECT DB_NAME()").toString().matches("clinic_qa_[a-z0-9_]+"));
            int facility = ((Number)value(c,"SELECT MIN(id) FROM dbo.CoSo WHERE isDeleted=0")).intValue();
            int type = insert(c, "INSERT dbo.LoaiCa(tenLoaiCa) OUTPUT inserted.id VALUES (?)", "Ca thử chấm công");
            int morning = shift(c, type, "Ca sáng thử", "07:30", "11:30");
            int afternoon = shift(c, type, "Ca chiều thử", "13:30", "17:30");
            int night = shift(c, type, "Ca đêm thử", "22:00", "06:00");
            String code = "QA" + UUID.randomUUID().toString().replace("-","");
            int employee = insert(c, """
                    INSERT dbo.NhanVien(maNhanVien,ho,ten,username,ngayVaoLam,luongCoBan,heSoLuong)
                    OUTPUT inserted.id VALUES (?,N'Kiểm',N'Thử',?,?,20000000,1)
                    """, code, code, Date.valueOf(NGAY));
            int sang = schedule(c,employee,morning,facility,NGAY);
            int chieu = schedule(c,employee,afternoon,facility,NGAY);
            int dem = schedule(c,employee,night,facility,NGAY);
            int period = insert(c, """
                    INSERT dbo.KyLuong(tenKy,thang,nam,tuNgay,denNgay,daChot)
                    OUTPUT inserted.id VALUES (N'Kỳ thử',5,2031,'20310501','20310531',0)
                    """);
            int line = insert(c,"INSERT dbo.BangLuong(maKyLuong,maNhanVien) OUTPUT inserted.id VALUES (?,?)",period,employee);
            var source = new JdbcConnectionProvider(new JdbcGiaoDichQuanLy());
            var vaoSang = repo(source, NGAY.atTime(7,30));
            vaoSang.recordVaoHoacRaCa(employee,facility,false,employee,sang);
            var vaoChieu = repo(source, NGAY.atTime(13,30));
            assertTrue(vaoChieu.getCaCoTheChamCong(employee,facility,true).isEmpty());
            assertTrue(vaoChieu.getDanhSachChamCong(facility,5,2031).stream()
                    .anyMatch(r -> code.equals(r.maNhanVien()) && "THIEU_CHECK_OUT".equals(r.trangThai())));
            vaoChieu.recordVaoHoacRaCa(employee,facility,false,employee,chieu);
            int cc = ((Number)value(c,"SELECT id FROM dbo.ChamCong WHERE maLichLamViec="+sang)).intValue();
            assertEquals("THIEU_CHECK_OUT", value(c,"SELECT trangThai FROM dbo.ChamCong WHERE id="+cc));
            assertNull(value(c,"SELECT thoiGianCheckOut FROM dbo.ChamCong WHERE id="+cc));
            repo(source,NGAY.atTime(17,30)).recordVaoHoacRaCa(employee,facility,true,employee,chieu);
            assertThrows(IllegalStateException.class, () -> repo(source,NGAY.atTime(17,30))
                    .recordVaoHoacRaCa(employee,facility,true,employee,chieu));
            repo(source,NGAY.atTime(18,0)).adjustChamCong(cc,NGAY.atTime(7,30),NGAY.atTime(11,30),"DUNG_GIO",employee);
            assertEquals("DUNG_GIO",value(c,"SELECT trangThai FROM dbo.ChamCong WHERE id="+cc));
            assertTrue(((java.math.BigDecimal)value(c,"SELECT thucLinh FROM dbo.BangLuong WHERE id="+line)).signum()>0);
            assertFalse((Boolean)value(c,"SELECT daChot FROM dbo.KyLuong WHERE id="+period));
            repo(source,NGAY.atTime(22,0)).recordVaoHoacRaCa(employee,facility,false,employee,dem);
            repo(source,NGAY.plusDays(1).atTime(6,0)).recordVaoHoacRaCa(employee,facility,true,employee,dem);
            assertNotNull(value(c,"SELECT thoiGianCheckOut FROM dbo.ChamCong WHERE maLichLamViec="+dem));
        }
    }

    private static NhanSuLichChamCongQueryRepository repo(JdbcConnectionProvider source, LocalDateTime now) {
        return new NhanSuLichChamCongQueryRepository(source, Clock.fixed(now.atZone(ZONE).toInstant(),ZONE));
    }
    private static int shift(Connection c,int type,String name,String start,String end) throws SQLException {
        return insert(c,"INSERT dbo.CaTruc(maLoaiCa,tenCa,gioBatDau,gioKetThuc) OUTPUT inserted.id VALUES (?,?,?,?)",
                type,name,Time.valueOf(start+":00"),Time.valueOf(end+":00"));
    }
    private static int schedule(Connection c,int employee,int shift,int facility,LocalDate day) throws SQLException {
        return insert(c,"INSERT dbo.LichLamViec(maNhanVien,maCaTruc,maCoSo,ngayLamViec) OUTPUT inserted.id VALUES (?,?,?,?)",
                employee,shift,facility,Date.valueOf(day));
    }
    private static int insert(Connection c,String sql,Object... args) throws SQLException {
        try(var q=c.prepareStatement(sql)) {
            for(int i=0;i<args.length;i++) q.setObject(i+1,args[i]);
            try(var r=q.executeQuery()){assertTrue(r.next());return r.getInt(1);}
        }
    }
    private static Object value(Connection c,String sql) throws SQLException {
        try(var q=c.createStatement(); var r=q.executeQuery(sql)){assertTrue(r.next());return r.getObject(1);}
    }
}

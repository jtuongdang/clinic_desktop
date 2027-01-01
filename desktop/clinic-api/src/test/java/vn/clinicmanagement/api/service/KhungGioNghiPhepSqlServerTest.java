package vn.clinicmanagement.api.service;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import java.sql.Connection;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Chỉ chạy trên database tạm clinic_qa_schema_* đã nạp scripts/clinic_database_full.sql. */
@EnabledIfSystemProperty(named="clinic.qa.schema.enabled",matches="true")
class KhungGioNghiPhepSqlServerTest {
    private static int chay(Connection c,String sql) throws Exception {
        try (var q=c.createStatement();var rs=q.executeQuery("SET NOCOUNT ON; "+sql+"; SELECT CAST(SCOPE_IDENTITY() AS int)")) { rs.next();return rs.getInt(1); }
    }
    @Test void chiBoCaDaChamNghiPhep() throws Exception {
        if (!System.getenv().getOrDefault("DB_URL","").matches("jdbc:sqlserver://127\\.0\\.0\\.1:[0-9]+;databaseName=clinic_qa_schema_[a-z0-9_]+;.*")
                || System.getenv().containsKey("DB_CONNECTION_STRING")) throw new IllegalStateException("Cần database QA riêng.");
        try (var c=SqlConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                var ngay=LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(3);
                int loai=chay(c,"INSERT dbo.LoaiCa(tenLoaiCa) VALUES(N'QA')");
                int sang=chay(c,"INSERT dbo.CaTruc(maLoaiCa,tenCa,gioBatDau,gioKetThuc) VALUES("+loai+",N'Sáng','07:30','11:30')");
                int chieu=chay(c,"INSERT dbo.CaTruc(maLoaiCa,tenCa,gioBatDau,gioKetThuc) VALUES("+loai+",N'Chiều','13:30','17:00')");
                int lichSang=chay(c,"INSERT dbo.LichLamViec(maNhanVien,maCaTruc,maCoSo,ngayLamViec,trangThai) VALUES(2,"+sang+",1,'"+ngay+"','LAM_VIEC')");
                int lichChieu=chay(c,"INSERT dbo.LichLamViec(maNhanVien,maCaTruc,maCoSo,ngayLamViec,trangThai) VALUES(2,"+chieu+",1,'"+ngay+"','LAM_VIEC')");
                assertEquals(List.of("07:30","13:30"),gioBatDau(c,ngay));
                chay(c,"INSERT dbo.ChamCong(maLichLamViec,trangThai) VALUES("+lichSang+",'NGHI_PHEP')");
                assertEquals(List.of("13:30"),gioBatDau(c,ngay));
                chay(c,"INSERT dbo.ChamCong(maLichLamViec,trangThai) VALUES("+lichChieu+",'NGHI_PHEP')");
                assertEquals(List.of(),gioBatDau(c,ngay),"nghỉ cả ngày thì không rơi về giờ hành chính");
            } finally { c.rollback(); }
        }
    }
    @SuppressWarnings("unchecked") private static List<String> gioBatDau(Connection c,LocalDate ngay) throws Exception {
        var m=ClinicPortalService.class.getDeclaredMethod("loadEffectiveShiftWindows",Connection.class,List.class,LocalDate.class);m.setAccessible(true);
        var kq=(Map<Integer,List<LocalTime[]>>)m.invoke(new ClinicPortalService(1,null,null),c,List.of(2),ngay);
        return kq.getOrDefault(2,List.of()).stream().map(w->w[0].toString()).toList();
    }
}

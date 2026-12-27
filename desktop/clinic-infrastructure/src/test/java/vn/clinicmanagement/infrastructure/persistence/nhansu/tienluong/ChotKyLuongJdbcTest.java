package vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import org.junit.jupiter.api.*;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ChotKyLuongJdbcTest {
    private final List<Map<String,Object>> nhanSuThanhVien=new ArrayList<>(),cacDongChiTietThanhVien=new ArrayList<>();
    private int cacLanGhi;
    private boolean daDongThanhVien;
    private long phienBanKy=1;
    private QuanLyKyLuongRepository khoLuuTruThanhVien;
    private ThreadLocal<Connection> oKetNoi;

    @BeforeEach @SuppressWarnings("unchecked") void setup()throws Exception{
        nhanSuThanhVien.add(row("id",1,"code","NV1","name","Một","version",1L));
        nhanSuThanhVien.add(row("id",2,"code","NV2","name","Hai","version",1L));
        cacDongChiTietThanhVien.add(row("id",101,"employee",1,"net",new BigDecimal("12000000.00"),"version",1L));
        Connection ketNoi=proxy(Connection.class,(name,args)->{
            if(name.equals("prepareStatement"))return statement((String)args[0]);
            throw new AssertionError(name);
        });
        var giaoDich=new JdbcGiaoDichQuanLy();var truong=JdbcGiaoDichQuanLy.class.getDeclaredField("hienTaiKetNoi");truong.setAccessible(true);
        oKetNoi=(ThreadLocal<Connection>)truong.get(giaoDich);oKetNoi.set(ketNoi);
        khoLuuTruThanhVien=new QuanLyKyLuongRepository(new JdbcConnectionProvider(giaoDich));
    }
    @AfterEach void cleanup(){oKetNoi.remove();}
    private void complete(){cacDongChiTietThanhVien.add(row("id",102,"employee",2,"net",new BigDecimal("8000000.00"),"version",1L));}
    private String token(){return khoLuuTruThanhVien.checkDieuKienChotLuong(1).valueOrThrow().maXacNhan();}

    @Test void previewShowsActualTotalAndNamesOfMissingActiveEmployees(){
        var anhChup=khoLuuTruThanhVien.checkDieuKienChotLuong(1).valueOrThrow();
        assertEquals(1,anhChup.soNhanVien());assertEquals(2,anhChup.soNhanVienDangHoatDong());
        assertEquals("NV2",anhChup.nhanVienConThieu().get(0).ma());
        assertEquals(new BigDecimal("12000000.00"),anhChup.tongLuongThucLanh());assertFalse(anhChup.canClose());assertEquals(0,cacLanGhi);
    }
    @Test void incompletePayrollCannotCloseEvenWithValidPreview(){
        var ketQua=khoLuuTruThanhVien.closeKyLuongDaXacNhan(1,token(),9);
        assertEquals("PAYROLL_EMPLOYEES_MISSING",ketQua.getErrorCode().orElseThrow());assertEquals(0,cacLanGhi);
    }
    @Test void completePayrollClosesOnlyWithUnchangedConfirmation(){
        complete();var daKiemTra=khoLuuTruThanhVien.checkDieuKienChotLuong(1).valueOrThrow();
        assertTrue(daKiemTra.canClose());assertEquals(new BigDecimal("20000000.00"),daKiemTra.tongLuongThucLanh());
        assertTrue(khoLuuTruThanhVien.closeKyLuongDaXacNhan(1,daKiemTra.maXacNhan(),9).isSuccess());assertEquals(1,cacLanGhi);assertTrue(daDongThanhVien);
    }
    @Test void wageChangesAfterPreviewRequireFreshConfirmation(){
        complete();String maXacThuc=token();cacDongChiTietThanhVien.get(0).put("net",new BigDecimal("12000001.00"));
        assertEquals("PAYROLL_CLOSE_CHANGED",khoLuuTruThanhVien.closeKyLuongDaXacNhan(1,maXacThuc,9).getErrorCode().orElseThrow());assertEquals(0,cacLanGhi);
    }
    @Test void employeeAddedAfterPreviewIsDetectedAtFinalCheck(){
        complete();String maXacThuc=token();nhanSuThanhVien.add(row("id",3,"code","NV3","name","Ba","version",1L));
        assertEquals("PAYROLL_EMPLOYEES_MISSING",khoLuuTruThanhVien.closeKyLuongDaXacNhan(1,maXacThuc,9).getErrorCode().orElseThrow());assertEquals(0,cacLanGhi);
    }
    @Test void changedPeriodOrEmployeeVersionsInvalidateConfirmation(){
        complete();String maXacThuc=token();phienBanKy++;
        assertEquals("PAYROLL_CLOSE_CHANGED",khoLuuTruThanhVien.closeKyLuongDaXacNhan(1,maXacThuc,9).getErrorCode().orElseThrow());
        maXacThuc=token();nhanSuThanhVien.get(0).put("version",2L);
        assertEquals("PAYROLL_CLOSE_CHANGED",khoLuuTruThanhVien.closeKyLuongDaXacNhan(1,maXacThuc,9).getErrorCode().orElseThrow());assertEquals(0,cacLanGhi);
    }
    @Test void oldClosePathAndMissingTokenCannotBypassConfirmation(){
        complete();assertEquals("PAYROLL_CLOSE_CONFIRMATION_REQUIRED",khoLuuTruThanhVien.updateTrangThaiKhoaKyLuong(1,true,9).getErrorCode().orElseThrow());
        assertEquals("PAYROLL_CLOSE_CONFIRMATION_REQUIRED",khoLuuTruThanhVien.closeKyLuongDaXacNhan(1,null,9).getErrorCode().orElseThrow());assertEquals(0,cacLanGhi);
    }
    @Test void emptyOrDuplicatePayrollCannotClose(){
        nhanSuThanhVien.clear();cacDongChiTietThanhVien.clear();assertEquals("PAYROLL_EMPTY",khoLuuTruThanhVien.closeKyLuongDaXacNhan(1,token(),9).getErrorCode().orElseThrow());
        cacDongChiTietThanhVien.add(row("id",101,"employee",1,"net",BigDecimal.TEN,"version",1L));
        cacDongChiTietThanhVien.add(row("id",102,"employee",1,"net",BigDecimal.TEN,"version",1L));
        assertEquals("PAYROLL_DUPLICATE_EMPLOYEE",khoLuuTruThanhVien.checkDieuKienChotLuong(1).getErrorCode().orElseThrow());assertEquals(0,cacLanGhi);
    }
    @Test void alreadyClosedPeriodCannotBeConfirmedAgain(){
        complete();String maXacThuc=token();daDongThanhVien=true;
        assertEquals("PAYROLL_PERIOD_STATE_UNCHANGED",khoLuuTruThanhVien.closeKyLuongDaXacNhan(1,maXacThuc,9).getErrorCode().orElseThrow());assertEquals(0,cacLanGhi);
    }

    private PreparedStatement statement(String sql){
        return proxy(PreparedStatement.class,(name,args)->{
            if(name.startsWith("set")||name.equals("close"))return null;
            if(name.equals("executeQuery")){
                if(sql.contains("SELECT id, daChot")){assertTrue(sql.contains("UPDLOCK, HOLDLOCK"));return results(List.of(row("id",1,"daChot",daDongThanhVien,"nam",2026,"thang",12)));}
                if(sql.contains("SELECT tenKy"))return results(List.of(row("name","Kỳ 12/2026","from",java.sql.Date.valueOf("2026-12-01"),"to",java.sql.Date.valueOf("2026-12-31"),"version",phienBanKy)));
                if(sql.contains("FROM dbo.NhanVien")){assertTrue(sql.contains("HOLDLOCK"));assertTrue(sql.contains("isDeleted=0 AND hoatDong=1"));return results(nhanSuThanhVien);}
                if(sql.contains("FROM dbo.BangLuong")){assertTrue(sql.contains("HOLDLOCK"));assertTrue(sql.contains("isDeleted=0"));return results(cacDongChiTietThanhVien);}
            }
            if(name.equals("executeUpdate")){assertTrue(sql.contains("UPDATE dbo.KyLuong"));cacLanGhi++;daDongThanhVien=true;return 1;}
            throw new AssertionError("Unexpected SQL: "+sql+" / "+name);
        });
    }
    private ResultSet results(List<Map<String,Object>> rows){
        int[] chiSo={-1};
        return proxy(ResultSet.class,(name,args)->{
            if(name.equals("next"))return ++chiSo[0]<rows.size();
            if(name.equals("close"))return null;
            Object giaTri=args[0] instanceof Integer ? new ArrayList<>(rows.get(chiSo[0]).values()).get((Integer)args[0]-1):rows.get(chiSo[0]).get(args[0]);
            return switch(name){case "getInt"->((Number)giaTri).intValue();case "getLong"->((Number)giaTri).longValue();default->giaTri;};
        });
    }
    private static Map<String,Object> row(Object...pairs){var anhXa=new LinkedHashMap<String,Object>();for(int i=0;i<pairs.length;i+=2)anhXa.put((String)pairs[i],pairs[i+1]);return anhXa;}
    private interface Call{Object invoke(String name,Object[] args)throws Throwable;}
    private static <T>T proxy(Class<T> type,Call call){return type.cast(Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(p,m,a)->call.invoke(m.getName(),a)));}
}

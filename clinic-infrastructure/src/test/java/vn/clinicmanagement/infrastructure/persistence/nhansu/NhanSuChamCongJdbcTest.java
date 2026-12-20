package vn.clinicmanagement.infrastructure.persistence.nhansu;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.*;
import java.time.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class NhanSuChamCongJdbcTest {
    private static final LocalDate NGAY = LocalDate.of(2026, 12, 19);
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Test void checkoutCaDemDungLichHomTruoc() throws Exception {
        var db = new DuLieuGia(List.of(lich(7, NGAY, "22:00", "06:00", 17, NGAY.atTime(22,15), null, "DI_MUON")));
        var repo = repo(db, NGAY.plusDays(1).atTime(5,30));
        assertEquals(7, repo.getCaCoTheChamCong(2,1,true).get(0).idLich());
        repo.recordVaoHoacRaCa(2,1,true,2,7);
        var p = db.capNhat.get(db.capNhat.size()-1);
        assertEquals(new BigDecimal("7.25"), p.get(2));
        assertEquals(new BigDecimal("0.50"), p.get(3));
        assertEquals("DI_MUON_VE_SOM", p.get(5));
        assertEquals(17, p.get(7));
    }

    @Test void quenCaSangVanCheckInDuocCaChieu() throws Exception {
        var db = new DuLieuGia(List.of(
                lich(1,NGAY,"07:30","11:30",11,NGAY.atTime(7,30),null,"DUNG_GIO"),
                lich(2,NGAY,"13:30","17:30",null,null,null,null)));
        var repo = repo(db, NGAY.atTime(13,30));
        assertTrue(repo.getCaCoTheChamCong(2,1,true).isEmpty());
        assertEquals(List.of(2), repo.getCaCoTheChamCong(2,1,false).stream().map(c -> c.idLich()).toList());
        repo.recordVaoHoacRaCa(2,1,false,2,2);
        assertTrue(db.loaiCapNhat.stream().anyMatch(s -> s.contains("THIEU_CHECK_OUT")));
        assertTrue(db.capNhat.stream().anyMatch(p -> Objects.equals(p.get(1),2)));
        assertThrows(IllegalStateException.class, () -> repo.recordVaoHoacRaCa(2,1,false,2,1));
    }

    @Test void nhieuCaPhaiChonVaKhongTuGhiDe() throws Exception {
        var db = new DuLieuGia(List.of(lich(1,NGAY,"07:30","17:00",null,null,null,null),
                lich(2,NGAY,"13:30","17:30",null,null,null,null)));
        var repo = repo(db, NGAY.atTime(13,30));
        assertThrows(IllegalStateException.class, () -> repo.recordVaoHoacRaCa(2,1,false,2,null));
        assertTrue(db.capNhat.isEmpty());
        repo.recordVaoHoacRaCa(2,1,false,2,2);
        assertEquals(2, db.capNhat.get(0).get(1));
    }

    @Test void dieuChinhTinhLaiTheoGioVaChiKhoaKyMo() throws Exception {
        var db = new DuLieuGia(List.of(lich(7,NGAY,"07:30","17:00",17,NGAY.atTime(7,30),null,"THIEU_CHECK_OUT")));
        var repo = repo(db, NGAY.atTime(18,0));
        repo.adjustChamCong(17,NGAY.atTime(7,30),NGAY.atTime(17,0),"DUNG_GIO",1);
        var p = db.capNhat.get(0);
        assertEquals(new BigDecimal("9.50"),p.get(3));
        assertEquals("DUNG_GIO",p.get(4));
        assertEquals(BigDecimal.ZERO,p.get(5));
        assertEquals(BigDecimal.ZERO,p.get(6));
        assertTrue(db.loaiTruyVan.stream().anyMatch(s -> s.contains("daChot = 0")));
    }

    private static Map<String,Object> lich(int id, LocalDate ngay, String start, String end, Integer cc,
                                            LocalDateTime vao, LocalDateTime ra, String status) {
        Map<String,Object> m = new HashMap<>();
        m.put("id",id); m.put("ngayLamViec",java.sql.Date.valueOf(ngay)); m.put("maNhanVien",2);
        m.put("tenCa","Ca " + id); m.put("gioBatDau",Time.valueOf(start+":00")); m.put("gioKetThuc",Time.valueOf(end+":00"));
        m.put("idChamCong",cc); m.put("thoiGianCheckIn",vao==null?null:Timestamp.valueOf(vao));
        m.put("thoiGianCheckOut",ra==null?null:Timestamp.valueOf(ra)); m.put("trangThai",status);
        return m;
    }

    @SuppressWarnings("unchecked")
    private static NhanSuLichChamCongQueryRepository repo(DuLieuGia db, LocalDateTime now) throws Exception {
        var tx = new JdbcGiaoDichQuanLy();
        var field = JdbcGiaoDichQuanLy.class.getDeclaredField("hienTaiKetNoi");
        field.setAccessible(true);
        ((ThreadLocal<Connection>)field.get(tx)).set(db.connection());
        return new NhanSuLichChamCongQueryRepository(new JdbcConnectionProvider(tx),Clock.fixed(now.atZone(ZONE).toInstant(),ZONE));
    }

    private static final class DuLieuGia {
        final List<Map<String,Object>> lich;
        final List<Map<Integer,Object>> capNhat = new ArrayList<>();
        final List<String> loaiTruyVan = new ArrayList<>(), loaiCapNhat = new ArrayList<>();
        DuLieuGia(List<Map<String,Object>> lich) { this.lich=lich; }

        Connection connection() {
            return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{Connection.class},(p,m,a)->{
                if (m.getName().equals("prepareStatement")) return statement((String)a[0]);
                if (m.getName().equals("close")) return null;
                throw new UnsupportedOperationException(m.getName());
            });
        }

        PreparedStatement statement(String raw) {
            String sql=raw.replaceAll("\\s+"," ").trim();
            Map<Integer,Object> params=new HashMap<>();
            return (PreparedStatement) Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{PreparedStatement.class},(p,m,a)->{
                String name=m.getName();
                if (name.startsWith("set")) { params.put((Integer)a[0],a[1]); return null; }
                if (name.equals("close")) return null;
                if (name.equals("executeQuery")) {
                    loaiTruyVan.add(sql);
                    if (sql.startsWith("SELECT id FROM dbo.NhanVien")) return rows(List.of(Map.of("id",2)));
                    if (sql.startsWith("SELECT llv.id, llv.ngayLamViec") || sql.startsWith("SELECT cc.id, llv.ngayLamViec")) return rows(lich);
                    if (sql.startsWith("SELECT llv.ngayLamViec, llv.maNhanVien")) return rows(lich.subList(0,1));
                    if (sql.startsWith("SELECT id, thang, nam FROM dbo.KyLuong")) return rows(List.of());
                    throw new AssertionError(sql);
                }
                if (name.equals("addBatch")) return null;
                if (name.equals("executeBatch")) { loaiCapNhat.add(sql); return new int[0]; }
                if (name.equals("executeUpdate")) { capNhat.add(new HashMap<>(params)); loaiCapNhat.add(sql); return 1; }
                throw new UnsupportedOperationException(name);
            });
        }

        ResultSet rows(List<Map<String,Object>> data) {
            int[] index={-1}; boolean[] nullValue={false};
            return (ResultSet) Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{ResultSet.class},(p,m,a)->{
                String name=m.getName();
                if (name.equals("next")) return ++index[0]<data.size();
                if (name.equals("close")) return null;
                if (name.equals("wasNull")) return nullValue[0];
                if (name.startsWith("get")) {
                    Object value=data.get(index[0]).get(String.valueOf(a[0])); nullValue[0]=value==null;
                    if (name.equals("getInt")) return value==null?0:((Number)value).intValue();
                    if (name.equals("getString")) return value==null?null:value.toString();
                    return value;
                }
                throw new UnsupportedOperationException(name);
            });
        }
    }
}

package vn.clinicmanagement.infrastructure.persistence.dicu;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.navigation.DieuHuongQuyenHandler;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.PermissionRow;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.MaPhanHeQuyen;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanSuRepository;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class MaTranPhanQuyenV52SQLMayChuTest {
    private static final String PHAM_VI = "KHOA_PHONG";
    private static final String V52 = "migrations/V52__Chuan_Hoa_Ma_Phan_Quyen_Tieng_Viet.sql";

    @Test
    void chuyenMaGiuQuyenVaChiLuuDongThayDoi() throws Exception {
        assumeTrue(Boolean.getBoolean("clinic.sqlserver.v52.enabled"), "Bật chế độ kiểm thử V52");
        String cong = System.getenv("CLINIC_V52_SQL_PORT");
        String matKhau = System.getenv("CLINIC_V52_SQL_PASSWORD");
        assertNotNull(cong);
        assertTrue(cong.matches("[0-9]{1,5}"));
        assertNotNull(matKhau);

        String tenCsdl = "clinic_test_v52_" + UUID.randomUUID().toString().replace("-", "");
        String url = "jdbc:sqlserver://127.0.0.1:" + cong + ";encrypt=true;trustServerCertificate=true;databaseName=";
        try (var quanTri = DriverManager.getConnection(url + "master", "sa", matKhau);
             var lenh = quanTri.createStatement()) {
            lenh.execute("CREATE DATABASE [" + tenCsdl + "]");
            try {
                SqlConnection.configure(url + tenCsdl, "sa", matKhau);
                kiemTraV52();
            } finally {
                SqlConnection.configure(null, null, null);
                lenh.execute("DROP DATABASE [" + tenCsdl + "]");
            }
        }
    }

    private static void kiemTraV52() throws Exception {
        int tiepDon;
        int bacSi;
        Map<KhoaQuyen, Boolean> truoc;
        var truong = CoSoDuLieuDiCuChay.class.getDeclaredField("DI_CU_CAC_TEP");
        truong.setAccessible(true);
        try (var ketNoi = SqlConnection.getConnection(); var lenh = ketNoi.createStatement()) {
            ketNoi.setAutoCommit(false);
            lenh.execute("""
                    CREATE TABLE dbo.__schema_migrations (
                        id INT IDENTITY PRIMARY KEY, script_name NVARCHAR(255) UNIQUE,
                        installed_on DATETIME2 DEFAULT GETDATE(), execution_time_ms BIGINT, success BIT
                    )
                    """);
            ketNoi.commit();
            for (String kichBan : (String[]) truong.get(null)) {
                if (V52.equals(kichBan)) break;
                try (var tep = MaTranPhanQuyenV52SQLMayChuTest.class.getClassLoader().getResourceAsStream(kichBan)) {
                    assertNotNull(tep, kichBan);
                    CoSoDuLieuDiCuChay.executeMigration(ketNoi, kichBan.substring("migrations/".length()),
                            new String(tep.readAllBytes(), StandardCharsets.UTF_8), 0);
                }
            }
            tiepDon = idVaiTro(ketNoi, "RECEPTIONIST");
            bacSi = idVaiTro(ketNoi, "DOCTOR");
            lenh.executeUpdate("""
                    INSERT dbo.MaTranPhanQuyen (maVaiTro,phanHe,hanhDong,phamViDuLieu,duocPhep)
                    VALUES (%d,'XET_NGHIEM','XEM','KHOA_PHONG',0),
                           (%d,'NHAN_SU','THEM','KHOA_PHONG',1),
                           (%d,'NHAN_SU','IN_XUAT','KHOA_PHONG',1)
                    """.formatted(bacSi, tiepDon, tiepDon));
            ketNoi.commit();
            truoc = anhChupQuyen(ketNoi);
        }

        assertTrue(CoSoDuLieuDiCuChay.runMigrations());
        Map<KhoaQuyen, Boolean> sau;
        try (var ketNoi = SqlConnection.getConnection()) {
            sau = anhChupQuyen(ketNoi);
            try (var lenh = ketNoi.createStatement();
                 var dem = lenh.executeQuery("SELECT COUNT(*) FROM dbo.__schema_migrations WHERE script_name LIKE 'V52__%' AND success=1")) {
                assertTrue(dem.next());
                assertEquals(1, dem.getInt(1));
            }
        }

        for (var muc : truoc.entrySet()) {
            KhoaQuyen cu = muc.getKey();
            if (cu.phanHe().equals("XET_NGHIEM")) continue; // Quyền CLS hợp lệ được ưu tiên.
            String phanHe = MaPhanHeQuyen.chuanHoa(cu.phanHe());
            List<String> hanhDong = switch (cu.hanhDong()) {
                case "THEM" -> List.of("TAO");
                case "IN_XUAT" -> List.of("IN", "XUAT_TEP");
                default -> List.of(HanhDongQuyen.tuMa(cu.hanhDong()).ma());
            };
            for (String ma : hanhDong) {
                KhoaQuyen moi = new KhoaQuyen(cu.vaiTro(), phanHe, ma);
                assertEquals(muc.getValue(), sau.get(moi), moi.toString());
            }
        }
        assertTrue(sau.keySet().stream().allMatch(q -> MaPhanHeQuyen.isMaChuan(q.phanHe())
                && HanhDongQuyen.tuMa(q.hanhDong()).ma().equals(q.hanhDong())));
        assertTrue(sau.get(new KhoaQuyen(bacSi, "TIEN_SU_BENH", "TAO")));

        var nguon = new JdbcConnectionProvider(new JdbcGiaoDichQuanLy());
        var cong = new NhanSuRepository(nguon);
        var dieuHuong = new DieuHuongQuyenHandler(new HeThongRepository(nguon));
        var cacDong = cong.getDanhSachQuyenVaiTro(tiepDon);
        var quyenXem = cacDong.stream()
                .filter(q -> q.phanHe().equals("TIEP_DON") && q.hanhDong().equals("XEM")).findFirst().orElseThrow();
        assertTrue(quyenXem.duocPhep());
        assertTrue(dieuHuong.handle(tiepDon, "RECEPTIONIST").valueOrThrow().contains("TIEP_DON"));
        assertTrue(cong.hasQuyenTrenChucNang("RECEPTIONIST", "NHAN_SU", "XUAT_TEP"));

        var tatQuyenXem = new PermissionRow(quyenXem.id(), tiepDon, "TIEP_DON", "XEM", PHAM_VI, false);
        var dongLoi = new PermissionRow(Integer.MAX_VALUE, tiepDon, "TIEP_DON", "IN", PHAM_VI, true);
        assertThrows(IllegalStateException.class, () -> cong.saveDanhSachQuyenVaiTro(tiepDon, List.of(tatQuyenXem, dongLoi), 1));
        assertEquals(cacDong, cong.getDanhSachQuyenVaiTro(tiepDon), "Lỗi giữa chừng phải hoàn tác cả lần lưu");

        cong.saveDanhSachQuyenVaiTro(tiepDon, List.of(tatQuyenXem), 1);
        assertFalse(dieuHuong.handle(tiepDon, "RECEPTIONIST").valueOrThrow().contains("TIEP_DON"));
        assertEquals(cacDong.stream().map(q -> q.id() == quyenXem.id() ? tatQuyenXem : q).toList(),
                cong.getDanhSachQuyenVaiTro(tiepDon), "Chỉ dòng quyền được sửa mới thay đổi");

        var themQuyen = new PermissionRow(0, tiepDon, "NHAN_SU", "XOA", PHAM_VI, true);
        cong.saveDanhSachQuyenVaiTro(tiepDon, List.of(themQuyen), 1);
        try (var ketNoi = SqlConnection.getConnection()) {
            var mongDoi = new HashMap<>(sau);
            mongDoi.put(new KhoaQuyen(tiepDon, "TIEP_DON", "XEM"), false);
            assertNull(mongDoi.put(new KhoaQuyen(tiepDon, "NHAN_SU", "XOA"), true));
            assertEquals(mongDoi, anhChupQuyen(ketNoi), "Các quyền khác và vai trò khác phải giữ nguyên");
        }
    }

    private static Map<KhoaQuyen, Boolean> anhChupQuyen(Connection ketNoi) throws SQLException {
        Map<KhoaQuyen, Boolean> cacQuyen = new HashMap<>();
        try (var lenh = ketNoi.createStatement();
             var dong = lenh.executeQuery("""
                     SELECT maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep
                     FROM dbo.MaTranPhanQuyen WHERE isDeleted = 0
                     """)) {
            while (dong.next()) {
                assertEquals(PHAM_VI, dong.getString("phamViDuLieu"));
                var khoa = new KhoaQuyen(dong.getInt("maVaiTro"), dong.getString("phanHe"), dong.getString("hanhDong"));
                assertNull(cacQuyen.put(khoa, dong.getBoolean("duocPhep")), "Khóa quyền bị trùng");
            }
        }
        return cacQuyen;
    }

    private static int idVaiTro(Connection ketNoi, String ma) throws SQLException {
        try (var lenh = ketNoi.prepareStatement("SELECT id FROM dbo.VaiTro WHERE tenVaiTro=? AND isDeleted=0")) {
            lenh.setString(1, ma);
            try (var dong = lenh.executeQuery()) {
                assertTrue(dong.next(), ma);
                return dong.getInt(1);
            }
        }
    }

    private record KhoaQuyen(int vaiTro, String phanHe, String hanhDong) {}
}

package vn.clinicmanagement.application.audit.get;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.audit.interfaces.IKiemToanReadRepository;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("GetAuditLogsHandler Tests (AUD-01)")
class GetKiemToanNhatKyHandlerTest {

    private InMemoryAuditReadPort congDocKiemToan;
    private GetKiemToanNhatKyHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        congDocKiemToan = new InMemoryAuditReadPort();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new GetKiemToanNhatKyHandler(congDocKiemToan));
    }

    @Test
    @DisplayName("Cho phép người dùng có vai trò ADMIN tra cứu nhật ký kiểm toán")
    void shouldAllowAdminToQueryAuditLogs() {
        congDocKiemToan.cacNhatKyThanhVien.add(new KiemToanNhatKyDTO(
                1L, "admin", "ADMIN", "FACILITY", "ROOM_CREATED",
                "PK-01", "Created room PK-01", "127.0.0.1", LocalDateTime.now(), "corr-1"
        ));

        GetKiemToanNhatKyQuery truyVan = PhanQuyenTestFixture.coPhien(new GetKiemToanNhatKyQuery("ADMIN"));

        KetQua<List<KiemToanNhatKyDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isSuccess(), "ADMIN phải được phép tra cứu nhật ký");
        List<KiemToanNhatKyDTO> cacNhatKy = ketQua.valueOrThrow();
        assertEquals(1, cacNhatKy.size());
        assertEquals("ROOM_CREATED", cacNhatKy.get(0).getActionCode());
    }

    @Test
    @DisplayName("Cho phép người dùng có vai trò AUDITOR tra cứu nhật ký kiểm toán")
    void shouldAllowAuditorToQueryAuditLogs() {
        congDocKiemToan.cacNhatKyThanhVien.add(new KiemToanNhatKyDTO(
                2L, "auditor1", "AUDITOR", "SYSTEM", "AUDIT_VIEWED",
                "LOG-01", "Auditor viewed system config", "192.168.1.50", LocalDateTime.now(), "corr-2"
        ));

        GetKiemToanNhatKyQuery truyVan = PhanQuyenTestFixture.coPhien(new GetKiemToanNhatKyQuery("AUDITOR"));

        KetQua<List<KiemToanNhatKyDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isSuccess(), "AUDITOR phải được phép tra cứu nhật ký");
        assertEquals(1, ketQua.valueOrThrow().size());
    }

    @Test
    @DisplayName("Từ chối vai trò DOCTOR tra cứu nhật ký kiểm toán")
    void shouldDenyDoctorRoleFromQueryingAuditLogs() {
        GetKiemToanNhatKyQuery truyVan = PhanQuyenTestFixture.coPhien(new GetKiemToanNhatKyQuery("DOCTOR"));

        KetQua<List<KiemToanNhatKyDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure(), "DOCTOR không được phép tra cứu nhật ký kiểm toán");
        assertEquals("AUTHZ_DENIED", ketQua.getError().orElseThrow().ma());
    }

    @Test
    @DisplayName("Từ chối vai trò RECEPTIONIST, PHARMACIST, CASHIER, LAB_TECH hoặc null")
    void shouldDenyOtherRolesAndNullRole() {
        String[] khongCoQuyenCacVaiTro = {"RECEPTIONIST", "PHARMACIST", "CASHIER", "LAB_TECH", "GUEST", "", null};

        for (String vaiTro : khongCoQuyenCacVaiTro) {
            GetKiemToanNhatKyQuery truyVan = PhanQuyenTestFixture.coPhien(new GetKiemToanNhatKyQuery(vaiTro));
            KetQua<List<KiemToanNhatKyDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

            assertTrue(ketQua.isFailure(), "Vai trò " + vaiTro + " phải bị từ chối");
            assertEquals("AUTHZ_DENIED", ketQua.getError().orElseThrow().ma());
        }
    }

    @Test
    @DisplayName("Tự động che giấu tuyệt đối mật khẩu, token, bí mật trong chi tiết nhật ký (Secret Masking)")
    void shouldMaskSecretsInReturnedAuditLogDetails() {
        // Dữ liệu thô từ cổng đọc chứa mật khẩu và token nhạy cảm
        KiemToanNhatKyDTO thoNhatKy1 = new KiemToanNhatKyDTO(
                10L, "admin", "ADMIN", "AUTH", "USER_LOGIN",
                "USR-1", "{\"username\": \"admin\", \"password\": \"SuperSecretP@ss123\"}",
                "10.0.0.1", LocalDateTime.now(), "corr-10"
        );
        KiemToanNhatKyDTO thoNhatKy2 = new KiemToanNhatKyDTO(
                11L, "system", "SYSTEM", "INTEGRATION", "API_CALL",
                "EXT-BHYT", "Request header Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.secretToken and apiKey=BHYT_SECRET_KEY_999",
                "10.0.0.2", LocalDateTime.now(), "corr-11"
        );
        KiemToanNhatKyDTO thoNhatKy3 = new KiemToanNhatKyDTO(
                12L, "tiennv", "ADMIN", "USER_MANAGEMENT", "CHANGE_PASSWORD",
                "USR-2", "Cap nhat matKhau: NewPassword456! va token=my_access_token",
                "10.0.0.3", LocalDateTime.now(), "corr-12"
        );

        congDocKiemToan.cacNhatKyThanhVien.add(thoNhatKy1);
        congDocKiemToan.cacNhatKyThanhVien.add(thoNhatKy2);
        congDocKiemToan.cacNhatKyThanhVien.add(thoNhatKy3);

        GetKiemToanNhatKyQuery truyVan = PhanQuyenTestFixture.coPhien(new GetKiemToanNhatKyQuery("ADMIN"));

        KetQua<List<KiemToanNhatKyDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isSuccess());
        List<KiemToanNhatKyDTO> daCheCacNhatKy = ketQua.valueOrThrow();
        assertEquals(3, daCheCacNhatKy.size());

        // Kiểm tra Log 1: mật khẩu được che giấu
        String cacChiTiet1 = daCheCacNhatKy.get(0).getDetails();
        assertFalse(cacChiTiet1.contains("SuperSecretP@ss123"), "Mật khẩu không được xuất hiện trong kết quả");
        assertTrue(cacChiTiet1.contains("\"password\": \"******\""));

        // Kiểm tra Log 2: Bearer token và apiKey được che giấu
        String cacChiTiet2 = daCheCacNhatKy.get(1).getDetails();
        assertFalse(cacChiTiet2.contains("eyJhbGciOiJIUzI1NiJ9.secretToken"), "Token không được xuất hiện");
        assertFalse(cacChiTiet2.contains("BHYT_SECRET_KEY_999"), "apiKey không được xuất hiện");
        assertTrue(cacChiTiet2.contains("Bearer ******"));
        assertTrue(cacChiTiet2.contains("apiKey=******"));

        // Kiểm tra Log 3: matKhau và token dạng text được che giấu
        String cacChiTiet3 = daCheCacNhatKy.get(2).getDetails();
        assertFalse(cacChiTiet3.contains("NewPassword456!"));
        assertFalse(cacChiTiet3.contains("my_access_token"));
        assertTrue(cacChiTiet3.contains("matKhau: ******"));
        assertTrue(cacChiTiet3.contains("token=******"));
    }

    @Test
    @DisplayName("Truyền đúng các tham số lọc và phân trang vào AuditReadPort")
    void shouldPassFilteringParametersToAuditReadPort() {
        LocalDateTime tu = LocalDateTime.of(2026, 11, 1, 0, 0);
        LocalDateTime to = LocalDateTime.of(2026, 11, 7, 23, 59);

        GetKiemToanNhatKyQuery truyVan = PhanQuyenTestFixture.coPhien(new GetKiemToanNhatKyQuery(
                "ADMIN",
                "tiennv",
                "ROOM",
                "ROOM_CREATED",
                tu,
                to,
                2,
                25
        ));

        boXuLyThanhVien.handle(truyVan);

        assertEquals("tiennv", congDocKiemToan.cuoiNguoiThucHien);
        assertEquals("ROOM", congDocKiemToan.loaiCuoiTaiNguyen);
        assertEquals("ROOM_CREATED", congDocKiemToan.maCuoiHanhDong);
        assertEquals(tu, congDocKiemToan.thoiGianCuoiTu);
        assertEquals(to, congDocKiemToan.thoiGianCuoiTo);
        assertEquals(2, congDocKiemToan.cuoiTuoiBenhNhan);
        assertEquals(25, congDocKiemToan.kichThuocCuoi);
    }

    @Test
    @DisplayName("Xử lý ngoại lệ từ AuditReadPort an toàn, không làm đổ vỡ ứng dụng")
    void shouldHandleAuditPortExceptionGracefully() {
        IKiemToanReadRepository congBiLoi = new InMemoryAuditReadPort() {
            @Override public List<KiemToanNhatKyDTO> findTrongCoSo(PhanQuyenNguCanh c, String actor,
                    String res, String act, LocalDateTime from, LocalDateTime to, int page, int size) {
                throw new RuntimeException("Cơ sở dữ liệu tạm thời gián đoạn");
            }
        };

        GetKiemToanNhatKyHandler boXuLyBiLoi = PhanQuyenTestFixture.gan(new GetKiemToanNhatKyHandler(congBiLoi));
        GetKiemToanNhatKyQuery truyVan = PhanQuyenTestFixture.coPhien(new GetKiemToanNhatKyQuery("ADMIN"));

        KetQua<List<KiemToanNhatKyDTO>> ketQua = boXuLyBiLoi.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertEquals("AUDIT_QUERY_FAILED", ketQua.getError().orElseThrow().ma());
        assertEquals("Không thể đọc dữ liệu nhật ký kiểm toán.", ketQua.getError().orElseThrow().thongDiep());
    }

    @Test
    @DisplayName("Từ chối khi truy vấn null")
    void shouldFailWhenQueryIsNull() {
        KetQua<List<KiemToanNhatKyDTO>> ketQua = boXuLyThanhVien.handle(null);

        assertTrue(ketQua.isFailure());
        assertEquals("AUDIT_QUERY_INVALID", ketQua.getError().orElseThrow().ma());
    }

    // In-memory Mock Port cho kiểm thử độc lập 100% không chạm DB
    private static class InMemoryAuditReadPort implements IKiemToanReadRepository {
        final List<KiemToanNhatKyDTO> cacNhatKyThanhVien = new ArrayList<>();

        String cuoiNguoiThucHien;
        String loaiCuoiTaiNguyen;
        String maCuoiHanhDong;
        LocalDateTime thoiGianCuoiTu;
        LocalDateTime thoiGianCuoiTo;
        int cuoiTuoiBenhNhan;
        int kichThuocCuoi;

        @Override
        public List<KiemToanNhatKyDTO> findTrongCoSo(PhanQuyenNguCanh context, String actor, String type,
                String action, LocalDateTime from, LocalDateTime to, int page, int size) {
            assertEquals(1, context.idCoSo());
            return findNhatKyKiemToan(actor,type,action,from,to,page,size);
        }

        @Override
        public List<KiemToanNhatKyDTO> findTrongPhamVi(PhanQuyenNguCanh context, String actor, String type,
                String action, LocalDateTime from, LocalDateTime to, int page, int size) {
            assertEquals(1, context.idCoSo()); assertEquals(1, context.idKhoa());
            return findNhatKyKiemToan(actor,type,action,from,to,page,size);
        }

        @Override
        public List<KiemToanNhatKyDTO> findNhatKyKiemToan(String actor, String resourceType, String actionCode,
                                              LocalDateTime fromTime, LocalDateTime toTime,
                                              int page, int size) {
            this.cuoiNguoiThucHien = actor;
            this.loaiCuoiTaiNguyen = resourceType;
            this.maCuoiHanhDong = actionCode;
            this.thoiGianCuoiTu = fromTime;
            this.thoiGianCuoiTo = toTime;
            this.cuoiTuoiBenhNhan = page;
            this.kichThuocCuoi = size;
            return new ArrayList<>(cacNhatKyThanhVien);
        }
    }
}

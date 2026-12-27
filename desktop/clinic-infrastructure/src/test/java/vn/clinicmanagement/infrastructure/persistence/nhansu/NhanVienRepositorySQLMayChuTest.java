package vn.clinicmanagement.infrastructure.persistence.nhansu;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.dicu.CoSoDuLieuDiCuChay;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;

import java.io.OutputStream;
import java.io.PrintStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Các kiểm thử lưu trữ SQL Server tập trung, chỉ chạy khi được cho phép rõ ràng,
 * dành cho {@link NhanVienRepository}.
 *
 * <p>Kiểm tra hành vi SQL Server thực tế của {@code getByUsername},
 * {@code getRoleNames} và {@code recordSuccessfulLogin}. Chỉ chạy khi bật
 * {@code -Dclinic.test.sqlserver=true} và dùng tên cơ sở dữ liệu kiểm thử riêng
 * khớp {@code clinic_test_*} hoặc {@code clinic_orchestrator_review_*}.
 * Không chạy trên {@code clinicDb} mặc định; từ chối an toàn nếu đích không an
 * toàn hoặc không phải cơ sở dữ liệu kiểm thử.
 *
 * <p>Chỉ sử dụng {@code CLINIC_TEST_SQLSERVER_URL},
 * {@code CLINIC_TEST_SQLSERVER_USERNAME} và
 * {@code CLINIC_TEST_SQLSERVER_PASSWORD}; không lấy cấu hình ứng dụng làm nguồn.
 * URL phải chỉ rõ đúng cơ sở dữ liệu, bắt buộc mã hóa và xác thực chứng thư qua
 * {@code encrypt=true;trustServerCertificate=false}, đồng thời không chứa thông
 * tin đăng nhập.
 */
class NhanVienRepositorySQLMayChuTest {

    private static final String TUY_CHON_IN_THUOC_TINH = "clinic.test.sqlserver";
    private static final String CSDL_THUOC_TINH = "clinic.test.sqlserver.databaseName";
    private static final Pattern HOP_LE_TEN_CSDL =
            Pattern.compile("(?:clinic_orchestrator_review_|clinic_test_)[A-Za-z0-9_]+");
    private static final Pattern URL_THAM_SO =
            Pattern.compile(";\\s*([^=;{}\\s]+)\\s*=\\s*(\\{(?:[^}]|}})*\\}|[^;{}]*)\\s*(?=;|$)");

    private final List<Integer> daTaoNhanVienCacMa = new ArrayList<>();
    private final List<Integer> daTaoVaiTroCacMa = new ArrayList<>();
    private JdbcGiaoDichQuanLy quanLyGiaoDichThanhVien;
    private JdbcConnectionProvider nguonKetNoiThanhVien;
    private NhanVienRepository khoLuuTruThanhVien;

    @BeforeAll
    static void setUpDatabaseFixture() throws Exception {
        Assumptions.assumeTrue(Boolean.parseBoolean(System.getProperty(TUY_CHON_IN_THUOC_TINH)),
                "SQL Server employee repository persistence test requires explicit opt-in via -D"
                        + TUY_CHON_IN_THUOC_TINH + "=true");

        String tenCsdl = System.getProperty(CSDL_THUOC_TINH);
        assertSyntheticDatabaseName(tenCsdl);

        // Giá trị ghi đè được chỉ định và không rỗng sẽ bỏ qua bộ tải cấu hình trì hoãn của ứng dụng.
        SqlConnection.setConnectionString(testConnectionString(tenCsdl, System::getenv));
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement lenhTruyVan = ketNoi.prepareStatement("SELECT DB_NAME()");
             ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
            assertTrue(ketQuaTruyVan.next(), "SQL Server did not return its current database name");
            assertDatabaseIdentity(tenCsdl, ketQuaTruyVan.getString(1));
        } catch (SQLException exception) {
            // Thông tin chẩn đoán của driver có thể chứa URL, tên người dùng hoặc bí mật. Không giữ ngoại lệ gốc.
            throw new IllegalStateException("Dedicated SQL Server test connection or catalog check failed");
        }
        assertTrue(runMigrationsWithoutLogging(), "Database migrations did not complete");
    }

    @AfterAll
    static void clearTestConnectionOverride() {
        SqlConnection.setConnectionString("");
    }

    private static void assertSyntheticDatabaseName(String databaseName) {
        assertNotNull(databaseName, "An explicit synthetic SQL Server database name is required via -D"
                + CSDL_THUOC_TINH);
        assertFalse("clinicDb".equalsIgnoreCase(databaseName.trim()),
                "Must never connect to default clinicDb");
        assertTrue(HOP_LE_TEN_CSDL.matcher(databaseName).matches(),
                "SQL Server target must use an approved synthetic database name starting with clinic_test_ or clinic_orchestrator_review_");
    }

    static void assertDatabaseIdentity(String expectedDatabaseName, String actualDatabaseName) {
        assertSyntheticDatabaseName(actualDatabaseName);
        assertTrue(expectedDatabaseName.equals(actualDatabaseName),
                "Connected SQL Server catalog must exactly match -D" + CSDL_THUOC_TINH);
    }

    @BeforeEach
    void setUpRepository() {
        Assumptions.assumeTrue(Boolean.parseBoolean(System.getProperty(TUY_CHON_IN_THUOC_TINH)),
                "SQL Server employee repository persistence test requires explicit opt-in");
        quanLyGiaoDichThanhVien = new JdbcGiaoDichQuanLy();
        nguonKetNoiThanhVien = new JdbcConnectionProvider(quanLyGiaoDichThanhVien);
        khoLuuTruThanhVien = new NhanVienRepository(nguonKetNoiThanhVien);
    }

    @AfterEach
    void tearDownSyntheticData() {
        if (!Boolean.parseBoolean(System.getProperty(TUY_CHON_IN_THUOC_TINH))) {
            return;
        }
        cleanupGeneratedRecords();
    }

    @Test
    void getByUsername_returnsActiveEmployee_andExcludesMissingOrSoftDeleted() throws SQLException {
        String hauTo = uniqueSuffix();
        String hoatDongTenNguoiDung = "synth_act_" + hauTo;
        String daXoaTenNguoiDung = "synth_del_" + hauTo;
        String ngungHoatDongTenNguoiDung = "synth_inact_" + hauTo;
        String conThieuTenNguoiDung = "synth_missing_" + hauTo;

        int maHoatDong;
        int deletedId;
        int maNgungHoatDong;

        try (Connection ketNoi = SqlConnection.getConnection()) {
            maHoatDong = insertSyntheticEmployee(ketNoi, "EMP_ACT_" + hauTo, hoatDongTenNguoiDung, true, false);
            deletedId = insertSyntheticEmployee(ketNoi, "EMP_DEL_" + hauTo, daXoaTenNguoiDung, true, true);
            maNgungHoatDong = insertSyntheticEmployee(ketNoi, "EMP_INACT_" + hauTo, ngungHoatDongTenNguoiDung, false, false);
        }

        // 1. Tìm thấy tài khoản đang hoạt động khớp chính xác tên người dùng.
        Optional<NhanVien> hoatDongTuyChon = khoLuuTruThanhVien.findTheoTenDangNhap(hoatDongTenNguoiDung);
        assertTrue(hoatDongTuyChon.isPresent(), "Expected active synthetic employee to be returned by exact username");
        NhanVien hoatDong2 = hoatDongTuyChon.get();
        assertEquals(maHoatDong, hoatDong2.getId(), "Employee identifier mismatch");
        assertEquals(hoatDongTenNguoiDung, hoatDong2.getUsername(), "Username mismatch");
        assertEquals("Synthetic", hoatDong2.getHo(), "Family name mismatch");
        assertEquals("TestUser", hoatDong2.getTen(), "Given name mismatch");
        assertTrue(hoatDong2.isHoatDong(), "Active employee must have hoatDong=true");
        assertFalse(hoatDong2.isDeleted(), "Active employee must have isDeleted=false");

        // 2. Tên người dùng không tồn tại thì trả về `Optional` rỗng.
        Optional<NhanVien> conThieuTuyChon = khoLuuTruThanhVien.findTheoTenDangNhap(conThieuTenNguoiDung);
        assertTrue(conThieuTuyChon.isEmpty(), "Missing username must return Optional.empty()");

        // 3. Tài khoản đã xóa mềm bị loại bởi điều kiện truy vấn `isDeleted=0`.
        Optional<NhanVien> deletedOpt = khoLuuTruThanhVien.findTheoTenDangNhap(daXoaTenNguoiDung);
        assertTrue(deletedOpt.isEmpty(), "Soft-deleted employee must not be returned by getByUsername");

        // 4. Tài khoản không hoạt động (`hoatDong=0`, `isDeleted=0`) được trả về với `hoatDong=false`.
        Optional<NhanVien> ngungHoatDongTuyChon = khoLuuTruThanhVien.findTheoTenDangNhap(ngungHoatDongTenNguoiDung);
        assertTrue(ngungHoatDongTuyChon.isPresent(), "Inactive but not-deleted employee should be queryable by repository");
        assertEquals(maNgungHoatDong, ngungHoatDongTuyChon.get().getId());
        assertFalse(ngungHoatDongTuyChon.get().isHoatDong(), "Inactive employee must reflect hoatDong=false");

        // 5. Xử lý tên người dùng rỗng hoặc `null`.
        assertTrue(khoLuuTruThanhVien.findTheoTenDangNhap(null).isEmpty(), "Null username must return Optional.empty()");
        assertTrue(khoLuuTruThanhVien.findTheoTenDangNhap("   ").isEmpty(), "Blank username must return Optional.empty()");
    }

    @Test
    void getRoleNames_returnsActiveRolesAsSet_andExcludesSoftDeletedAssignmentsAndRoles() throws SQLException {
        String hauTo = uniqueSuffix();
        String vaiTroA = "SYNTH_ROLE_A_" + hauTo;
        String vaiTroB = "SYNTH_ROLE_B_" + hauTo;
        String vaiTroCCoLienKetXoaMem = "SYNTH_ROLE_C_" + hauTo;
        String vaiTroDDaXoaMem = "SYNTH_ROLE_D_" + hauTo;

        int maNhanVien2;
        try (Connection ketNoi = SqlConnection.getConnection()) {
            maNhanVien2 = insertSyntheticEmployee(ketNoi, "EMP_ROLES_" + hauTo, "synth_roles_" + hauTo, true, false);

            int maVaiTroA = insertSyntheticRole(ketNoi, vaiTroA, false);
            int maVaiTroB = insertSyntheticRole(ketNoi, vaiTroB, false);
            int maVaiTroC = insertSyntheticRole(ketNoi, vaiTroCCoLienKetXoaMem, false);
            int maVaiTroD = insertSyntheticRole(ketNoi, vaiTroDDaXoaMem, true); // Vai trò đã xóa mềm.

            // Liên kết các vai trò đang hoạt động.
            insertSyntheticEmployeeRole(ketNoi, maNhanVien2, maVaiTroA, false);
            insertSyntheticEmployeeRole(ketNoi, maNhanVien2, maVaiTroB, false);

            // Liên kết bằng bản ghi nối đã xóa mềm (`NhanVienVaiTro.isDeleted = 1`).
            insertSyntheticEmployeeRole(ketNoi, maNhanVien2, maVaiTroC, true);

            // Liên kết bằng bản ghi nối đang hoạt động tới vai trò đã xóa mềm (`VaiTro.isDeleted = 1`).
            insertSyntheticEmployeeRole(ketNoi, maNhanVien2, maVaiTroD, false);
        }

        List<String> thucTeVaiTroCacTen = khoLuuTruThanhVien.getTenVaiTro(maNhanVien2);
        Set<String> tapHopThucTeVaiTro = new HashSet<>(thucTeVaiTroCacTen);

        // Kiểm tra thành viên vai trò dưới dạng tập hợp, không áp đặt thứ tự tùy ý.
        assertEquals(Set.of(vaiTroA, vaiTroB), tapHopThucTeVaiTro,
                "getRoleNames must return exactly active roles with active assignments as a set");

        // Kiểm tra phân công đã xóa mềm bị loại.
        assertFalse(tapHopThucTeVaiTro.contains(vaiTroCCoLienKetXoaMem),
                "Soft-deleted role membership assignment must be excluded");

        // Kiểm tra bản thân vai trò đã xóa mềm bị loại.
        assertFalse(tapHopThucTeVaiTro.contains(vaiTroDDaXoaMem),
                "Soft-deleted role entity must be excluded from role names");

        // Nhân viên không tồn tại thì trả về danh sách rỗng.
        List<String> chuaPhanCongCacVaiTro = khoLuuTruThanhVien.getTenVaiTro(999_999_999);
        assertTrue(chuaPhanCongCacVaiTro.isEmpty(), "Non-existent employee must return empty role list");
    }

    @Test
    void recordSuccessfulLogin_persistsTimestamp_andEnforcesActiveAccountSemantics() throws SQLException {
        String hauTo = uniqueSuffix();
        int hoatDongMaNhanVien;
        int ngungHoatDongMaNhanVien;
        int daXoaMaNhanVien;

        try (Connection ketNoi = SqlConnection.getConnection()) {
            hoatDongMaNhanVien = insertSyntheticEmployee(ketNoi, "EMP_LOG1_" + hauTo, "synth_log1_" + hauTo, true, false);
            ngungHoatDongMaNhanVien = insertSyntheticEmployee(ketNoi, "EMP_LOG2_" + hauTo, "synth_log2_" + hauTo, false, false);
            daXoaMaNhanVien = insertSyntheticEmployee(ketNoi, "EMP_LOG3_" + hauTo, "synth_log3_" + hauTo, true, true);
        }

        LocalDateTime thoiGianDangNhap = LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);

        // 1. Gọi `recordSuccessfulLogin` ngoài ranh giới giao dịch đang hoạt động sẽ ném `IllegalStateException`.
        assertThrows(IllegalStateException.class,
                () -> khoLuuTruThanhVien.recordDangNhapThanhCong(hoatDongMaNhanVien, thoiGianDangNhap),
                "recordSuccessfulLogin must require an active transaction boundary");

        // 2. Trong giao dịch, `recordSuccessfulLogin` commit và lưu thời điểm đăng nhập.
        KetQua<Boolean> ketQuaXacNhanGiaoDich = quanLyGiaoDichThanhVien.inTransaction(() -> {
            khoLuuTruThanhVien.recordDangNhapThanhCong(hoatDongMaNhanVien, thoiGianDangNhap);
            return KetQua.success(true);
        });
        assertTrue(ketQuaXacNhanGiaoDich.isSuccess(), "Login timestamp update transaction failed");

        // Đọc lại sau commit để xác minh dữ liệu đã được lưu.
        NhanVien reloaded = khoLuuTruThanhVien.findTheoId(hoatDongMaNhanVien)
                .orElseThrow(() -> new AssertionError("Synthetic employee not found after login update"));
        assertNotNull(reloaded.getDangNhapCuoi(), "dangNhapCuoi timestamp was not persisted");
        assertEquals(Timestamp.valueOf(thoiGianDangNhap).toLocalDateTime(), reloaded.getDangNhapCuoi(),
                "Persisted login timestamp did not match expected value");

        // 3. Inactive account throws IllegalStateException ("Tài khoản không còn hoạt động.")
        KetQua<Boolean> ketQuaNgungHoatDong = quanLyGiaoDichThanhVien.inTransaction(() -> {
            assertThrows(IllegalStateException.class,
                    () -> khoLuuTruThanhVien.recordDangNhapThanhCong(ngungHoatDongMaNhanVien, thoiGianDangNhap),
                    "Inactive account must be rejected on recordSuccessfulLogin");
            return KetQua.success(true);
        });
        assertTrue(ketQuaNgungHoatDong.isSuccess());

        // 4. Tài khoản đã xóa mềm làm phát sinh `IllegalStateException`.
        KetQua<Boolean> ketQuaDaXoa = quanLyGiaoDichThanhVien.inTransaction(() -> {
            assertThrows(IllegalStateException.class,
                    () -> khoLuuTruThanhVien.recordDangNhapThanhCong(daXoaMaNhanVien, thoiGianDangNhap),
                    "Soft-deleted account must be rejected on recordSuccessfulLogin");
            return KetQua.success(true);
        });
        assertTrue(ketQuaDaXoa.isSuccess());

        // 5. Nhân viên không tồn tại làm phát sinh `IllegalStateException`.
        KetQua<Boolean> ketQuaConThieu = quanLyGiaoDichThanhVien.inTransaction(() -> {
            assertThrows(IllegalStateException.class,
                    () -> khoLuuTruThanhVien.recordDangNhapThanhCong(999_999_999, thoiGianDangNhap),
                    "Non-existent employee must be rejected on recordSuccessfulLogin");
            return KetQua.success(true);
        });
        assertTrue(ketQuaConThieu.isSuccess());

        // 6. Invalid parameters
        assertThrows(IllegalArgumentException.class, () -> khoLuuTruThanhVien.recordDangNhapThanhCong(0, thoiGianDangNhap));
        assertThrows(IllegalArgumentException.class, () -> khoLuuTruThanhVien.recordDangNhapThanhCong(-1, thoiGianDangNhap));
        assertThrows(IllegalArgumentException.class, () -> khoLuuTruThanhVien.recordDangNhapThanhCong(hoatDongMaNhanVien, null));
    }

    @Test
    void recordSuccessfulLogin_sharesTransactionConnection_andRollsBackOnFailure() throws SQLException {
        String hauTo = uniqueSuffix();
        int maNhanVien2;

        try (Connection ketNoi = SqlConnection.getConnection()) {
            maNhanVien2 = insertSyntheticEmployee(ketNoi, "EMP_TX_" + hauTo, "synth_tx_" + hauTo, true, false);
        }

        LocalDateTime banDauDauThoiGian = LocalDateTime.now().minusHours(2).truncatedTo(ChronoUnit.MILLIS);

        // Baseline commit
        KetQua<Boolean> banDauXacNhanGiaoDich = quanLyGiaoDichThanhVien.inTransaction(() -> {
            khoLuuTruThanhVien.recordDangNhapThanhCong(maNhanVien2, banDauDauThoiGian);
            return KetQua.success(true);
        });
        assertTrue(banDauXacNhanGiaoDich.isSuccess());
        assertEquals(Timestamp.valueOf(banDauDauThoiGian).toLocalDateTime(),
                khoLuuTruThanhVien.findTheoId(maNhanVien2).orElseThrow().getDangNhapCuoi());

        // 1. Dùng chung kết nối giao dịch: xác minh dữ liệu chưa commit có thể đọc trên cùng kết nối.
        LocalDateTime updatedTimestamp = LocalDateTime.now().minusMinutes(10).truncatedTo(ChronoUnit.MILLIS);
        KetQua<Boolean> ketQuaDungChungKetNoi = quanLyGiaoDichThanhVien.inTransaction(() -> {
            khoLuuTruThanhVien.recordDangNhapThanhCong(maNhanVien2, updatedTimestamp);
            // Đọc lại thông qua repository trong giao dịch chưa commit.
            NhanVien nhanVienDocDuocTrongGiaoDich = khoLuuTruThanhVien.findTheoId(maNhanVien2).orElseThrow();
            assertEquals(Timestamp.valueOf(updatedTimestamp).toLocalDateTime(), nhanVienDocDuocTrongGiaoDich.getDangNhapCuoi(),
                    "Repository call within transaction must observe uncommitted write on shared connection");
            return KetQua.success(true);
        });
        assertTrue(ketQuaDungChungKetNoi.isSuccess());
        assertEquals(Timestamp.valueOf(updatedTimestamp).toLocalDateTime(),
                khoLuuTruThanhVien.findTheoId(maNhanVien2).orElseThrow().getDangNhapCuoi());

        // 2. Rollback giao dịch: xác minh lỗi giao dịch hoàn tác thời điểm đăng nhập.
        LocalDateTime hoanTacDauThoiGian = LocalDateTime.now().plusHours(1).truncatedTo(ChronoUnit.MILLIS);
        KetQua<Boolean> ketQuaThatBai = quanLyGiaoDichThanhVien.inTransaction(() -> {
            khoLuuTruThanhVien.recordDangNhapThanhCong(maNhanVien2, hoanTacDauThoiGian);
            return KetQua.failure("SIMULATED_FAILURE", "Simulated business transaction failure");
        });
        assertTrue(ketQuaThatBai.isFailure(), "Transaction should report failure");

        // Đọc lại sau rollback: phải giữ `updatedTimestamp`, không phải `rollbackTimestamp`.
        NhanVien sauHoanTac = khoLuuTruThanhVien.findTheoId(maNhanVien2).orElseThrow();
        assertEquals(Timestamp.valueOf(updatedTimestamp).toLocalDateTime(), sauHoanTac.getDangNhapCuoi(),
                "Rolled-back transaction must not persist login timestamp update");
    }

    private static String uniqueSuffix() {
        return Long.toString(ThreadLocalRandom.current().nextLong(10_000_000L, 100_000_000L));
    }

    private int insertSyntheticEmployee(Connection conn, String code, String username,
                                        boolean active, boolean isDeleted) throws SQLException {
        String sql = "INSERT INTO NhanVien (maNhanVien, ho, ten, username, hoatDong, isDeleted, ngayVaoLam, createdAt) "
                + "OUTPUT INSERTED.id VALUES (?, N'Synthetic', N'TestUser', ?, ?, ?, CAST(GETDATE() AS DATE), SYSDATETIME())";
        try (PreparedStatement lenhTruyVan = conn.prepareStatement(sql)) {
            lenhTruyVan.setString(1, code);
            lenhTruyVan.setString(2, username);
            lenhTruyVan.setBoolean(3, active);
            lenhTruyVan.setBoolean(4, isDeleted);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) throw new SQLException("Failed to insert synthetic employee fixture");
                int id = ketQuaTruyVan.getInt(1);
                daTaoNhanVienCacMa.add(id);
                return id;
            }
        }
    }

    private int insertSyntheticRole(Connection conn, String roleName, boolean isDeleted) throws SQLException {
        String sql = "INSERT INTO VaiTro (tenVaiTro, moTa, isDeleted, createdAt) "
                + "OUTPUT INSERTED.id VALUES (?, N'Synthetic test role', ?, SYSDATETIME())";
        try (PreparedStatement lenhTruyVan = conn.prepareStatement(sql)) {
            lenhTruyVan.setString(1, roleName);
            lenhTruyVan.setBoolean(2, isDeleted);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) throw new SQLException("Failed to insert synthetic role fixture");
                int id = ketQuaTruyVan.getInt(1);
                daTaoVaiTroCacMa.add(id);
                return id;
            }
        }
    }

    private int insertSyntheticEmployeeRole(Connection conn, int employeeId, int roleId,
                                            boolean isDeleted) throws SQLException {
        String sql = "INSERT INTO NhanVienVaiTro (maNhanVien, maVaiTro, isDeleted, createdAt) "
                + "OUTPUT INSERTED.id VALUES (?, ?, ?, SYSDATETIME())";
        try (PreparedStatement lenhTruyVan = conn.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, employeeId);
            lenhTruyVan.setInt(2, roleId);
            lenhTruyVan.setBoolean(3, isDeleted);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) throw new SQLException("Failed to link synthetic employee role fixture");
                return ketQuaTruyVan.getInt(1);
            }
        }
    }

    private void cleanupGeneratedRecords() {
        try (Connection ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            try {
                if (!daTaoVaiTroCacMa.isEmpty()) {
                    for (int maVaiTro2 : daTaoVaiTroCacMa) {
                        try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                                "DELETE FROM NhanVienVaiTro WHERE maVaiTro=?")) {
                            lenhTruyVan.setInt(1, maVaiTro2);
                            lenhTruyVan.executeUpdate();
                        }
                        try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                                "DELETE FROM VaiTro WHERE id=?")) {
                            lenhTruyVan.setInt(1, maVaiTro2);
                            lenhTruyVan.executeUpdate();
                        }
                    }
                }
                if (!daTaoNhanVienCacMa.isEmpty()) {
                    for (int empId : daTaoNhanVienCacMa) {
                        try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                                "DELETE FROM NhanVienVaiTro WHERE maNhanVien=?")) {
                            lenhTruyVan.setInt(1, empId);
                            lenhTruyVan.executeUpdate();
                        }
                        try (PreparedStatement lenhTruyVan = ketNoi.prepareStatement(
                                "DELETE FROM NhanVien WHERE id=?")) {
                            lenhTruyVan.setInt(1, empId);
                            lenhTruyVan.executeUpdate();
                        }
                    }
                }
                ketNoi.commit();
            } catch (SQLException ex) {
                ketNoi.rollback();
            }
        } catch (Exception ignored) {
            // Bước dọn dẹp không được che khuất lỗi kiểm thử.
        } finally {
            daTaoNhanVienCacMa.clear();
            daTaoVaiTroCacMa.clear();
        }
    }

    static String testConnectionString(String databaseName, Function<String, String> environment) {
        assertSyntheticDatabaseName(databaseName);
        String configuredUrl = requiredTestInput(environment, "CLINIC_TEST_SQLSERVER_URL");
        String tenNguoiDung = requiredTestInput(environment, "CLINIC_TEST_SQLSERVER_USERNAME");
        String giaTriThongTinXacThuc = requiredTestInput(environment, "CLINIC_TEST_SQLSERVER_PASSWORD");
        String urlDich = syntheticDatabaseUrl(configuredUrl, databaseName);
        // Giá trị JDBC đặt trong ngoặc nhọn giữ nguyên khoảng trắng và xử lý dấu chấm phẩy/dấu ngoặc nhọn đóng như dữ liệu.
        return urlDich + ";user={" + tenNguoiDung.replace("}", "}}")
                + "};password={" + giaTriThongTinXacThuc.replace("}", "}}") + "}";
    }

    private static String requiredTestInput(Function<String, String> environment, String key) {
        String giaTri = environment.apply(key);
        if (giaTri == null || giaTri.isBlank()) {
            throw new IllegalStateException("Missing dedicated SQL Server test input: " + key);
        }
        return giaTri;
    }

    static String syntheticDatabaseUrl(String configuredUrl, String databaseName) {
        assertSyntheticDatabaseName(databaseName);
        if (configuredUrl == null || !configuredUrl.startsWith("jdbc:sqlserver://")) {
            throw new IllegalStateException("Dedicated test URL must be a SQL Server JDBC URL");
        }
        int thamSoBatDau = configuredUrl.indexOf(';');
        if (thamSoBatDau <= "jdbc:sqlserver://".length()) {
            throw new IllegalStateException("SQL Server URL must explicitly select the synthetic database");
        }
        String mayChu = configuredUrl.substring("jdbc:sqlserver://".length(), thamSoBatDau);
        if (mayChu.chars().anyMatch(c -> Character.isWhitespace(c) || "{}=@/?#".indexOf(c) >= 0)) {
            throw new IllegalStateException("SQL Server URL has an ambiguous server selector");
        }

        StringBuilder urlDich = new StringBuilder(configuredUrl.substring(0, thamSoBatDau));
        Matcher cacThamSo = URL_THAM_SO.matcher(configuredUrl);
        Set<String> thuocTinhCacTen = new HashSet<>();
        int csdlCacBoChon = 0;
        int viTri = thamSoBatDau;
        while (viTri < configuredUrl.length()) {
            if (viTri == configuredUrl.length() - 1 && configuredUrl.charAt(viTri) == ';') {
                break;
            }
            cacThamSo.region(viTri, configuredUrl.length());
            if (!cacThamSo.lookingAt()) {
                throw new IllegalStateException("SQL Server URL has ambiguous or malformed properties");
            }
            String ten2 = cacThamSo.group(1);
            String tenDaChuanHoa = ten2.toLowerCase(Locale.ROOT);
            if (!thuocTinhCacTen.add(tenDaChuanHoa)
                    || Set.of("user", "username", "password", "integratedsecurity", "authentication",
                            "authenticationscheme", "accesstoken", "accesstokencallbackclass").contains(tenDaChuanHoa)) {
                throw new IllegalStateException("SQL Server test URL must not contain duplicate properties, "
                        + "credentials or alternate authentication");
            }
            String giaTri = cacThamSo.group(2).trim();
            if ((tenDaChuanHoa.equals("encrypt") && !giaTri.equalsIgnoreCase("true"))
                    || (tenDaChuanHoa.equals("trustservercertificate") && !giaTri.equalsIgnoreCase("false"))) {
                throw new IllegalStateException("SQL Server test URL requires encrypt=true and trustServerCertificate=false");
            }
            if (ten2.equalsIgnoreCase("databaseName") || ten2.equalsIgnoreCase("database")) {
                csdlCacBoChon++;
                if (giaTri.startsWith("{")) {
                    giaTri = giaTri.substring(1, giaTri.length() - 1).replace("}}", "}");
                }
                if (csdlCacBoChon > 1 || !databaseName.equals(giaTri)) {
                    throw new IllegalStateException("SQL Server URL must contain exactly one database selector "
                            + "matching -D" + CSDL_THUOC_TINH);
                }
            }
            urlDich.append(cacThamSo.group());
            viTri = cacThamSo.end();
        }
        if (csdlCacBoChon != 1) {
            throw new IllegalStateException("SQL Server URL must explicitly select the synthetic database");
        }
        if (!thuocTinhCacTen.containsAll(Set.of("encrypt", "trustservercertificate"))) {
            throw new IllegalStateException("SQL Server test URL requires encrypt=true and trustServerCertificate=false");
        }
        return urlDich.toString();
    }

    private static boolean runMigrationsWithoutLogging() {
        PrintStream dauRaGoc = System.out;
        PrintStream banGocLoi = System.err;
        try (PrintStream dich = new PrintStream(OutputStream.nullOutputStream())) {
            System.setOut(dich);
            System.setErr(dich);
            return CoSoDuLieuDiCuChay.runMigrations();
        } finally {
            System.setOut(dauRaGoc);
            System.setErr(banGocLoi);
        }
    }
}

/** Chạy không cần bật chế độ SQL Server; cơ sở dữ liệu thực tế được xác minh bằng truy vấn `DB_NAME()` của fixture. */
class NhanVienSqlServerTargetGuardTest {

    private static final String TEN_CSDL = "clinic_test_employee_guard";
    private static final String URL = "jdbc:sqlserver://synthetic-host:1433";
    private static final String TLS = ";encrypt=true;trustServerCertificate=false";

    @Test
    void acceptsOneMatchingSelector_andPreservesTlsAndBracedValues() {
        String tls = TLS + ";hostNameInCertificate=synthetic-host";
        String chuoiCauHinhCoNgoacNhon = ";applicationName={synthetic;database=clinicDb;escaped}}value}";
        assertEquals(URL + ";databaseName=" + TEN_CSDL + chuoiCauHinhCoNgoacNhon + tls,
                NhanVienRepositorySQLMayChuTest.syntheticDatabaseUrl(URL + ";databaseName=" + TEN_CSDL
                        + chuoiCauHinhCoNgoacNhon + tls, TEN_CSDL));
        assertEquals(URL + "; DaTaBaSe ={" + TEN_CSDL + "}" + tls,
                NhanVienRepositorySQLMayChuTest.syntheticDatabaseUrl(
                        URL + "; DaTaBaSe ={" + TEN_CSDL + "}" + tls, TEN_CSDL));
    }

    @Test
    void acceptsExplicitTlsWithoutHostnameOverride_andPreservesSettings() {
        // Nếu không có `hostNameInCertificate`, JDBC xác thực tên máy chủ lấy từ URL.
        for (String tls : List.of(TLS, "; TrUsTsErVeRcErTiFiCaTe = FALSE ; EnCrYpT = TRUE ")) {
            String configuredUrl = URL + ";databaseName=" + TEN_CSDL + tls;
            assertEquals(configuredUrl,
                    NhanVienRepositorySQLMayChuTest.syntheticDatabaseUrl(configuredUrl, TEN_CSDL));
        }
    }

    @Test
    void rejectsMissingDisabledMalformedOrBypassTls_withoutExposingInputs() {
        for (String tls : List.of("", ";encrypt=true", ";trustServerCertificate=false",
                ";encrypt=false;trustServerCertificate=false",
                ";encrypt=true;trustServerCertificate=true",
                ";encrypt=false;trustServerCertificate=true",
                ";encrypt=;trustServerCertificate=false",
                ";encrypt=invalid_encryption_marker;trustServerCertificate=false",
                ";encrypt=optional;trustServerCertificate=false",
                ";encrypt=true;trustServerCertificate=",
                ";encrypt=true;trustServerCertificate=invalid_certificate_marker",
                ";encrypt={true;trustServerCertificate=false}",
                TLS + ";ENCRYPT=false", TLS + ";TRUSTSERVERCERTIFICATE=true")) {
            Map<String, String> cacDauVao = Map.of(
                    "CLINIC_TEST_SQLSERVER_URL", URL + ";databaseName=" + TEN_CSDL
                            + ";applicationName=synthetic_input_marker" + tls,
                    "CLINIC_TEST_SQLSERVER_USERNAME", "synthetic_user_marker",
                    "CLINIC_TEST_SQLSERVER_PASSWORD", "synthetic_secret_marker");
            IllegalStateException thatBai = assertThrows(IllegalStateException.class,
                    () -> NhanVienRepositorySQLMayChuTest.testConnectionString(TEN_CSDL, cacDauVao::get));
            for (String giaTri : cacDauVao.values()) {
                assertFalse(thatBai.toString().contains(giaTri), "Validation must not render test inputs");
            }
            for (String dauDanhDau : List.of("synthetic-host", TEN_CSDL, "synthetic_input_marker",
                    "invalid_encryption_marker", "invalid_certificate_marker")) {
                assertFalse(thatBai.toString().contains(dauDanhDau), "Validation must not render URL values");
            }
            assertNull(thatBai.getCause());
        }
    }

    @Test
    void usesOnlyDedicatedInputs_andEscapesCredentialsWithoutTrimmingSecrets() {
        List<String> daYeuCauCacKhoa = new ArrayList<>();
        Map<String, String> cacDauVao = Map.of(
                "CLINIC_TEST_SQLSERVER_URL", URL + ";databaseName=" + TEN_CSDL + TLS,
                "CLINIC_TEST_SQLSERVER_USERNAME", "synthetic};user=other",
                "CLINIC_TEST_SQLSERVER_PASSWORD", " synthetic};database=clinicDb;secret ");
        String ketNoiChuoi = NhanVienRepositorySQLMayChuTest.testConnectionString(TEN_CSDL, key -> {
            daYeuCauCacKhoa.add(key);
            return cacDauVao.get(key);
        });
        assertEquals(Set.of("CLINIC_TEST_SQLSERVER_URL", "CLINIC_TEST_SQLSERVER_USERNAME",
                "CLINIC_TEST_SQLSERVER_PASSWORD"), new HashSet<>(daYeuCauCacKhoa));
        assertEquals(3, daYeuCauCacKhoa.size());
        // Dùng phép khẳng định boolean để khi thất bại không in ra chuỗi chứa thông tin xác thực.
        assertTrue((URL + ";databaseName=" + TEN_CSDL + TLS
                + ";user={synthetic}};user=other};password={ synthetic}};database=clinicDb;secret }")
                .equals(ketNoiChuoi), "Dedicated credentials must be escaped and preserved");
    }

    @Test
    void rejectsMissingOrBlankDedicatedInputs_evenWhenApplicationEnvironmentIsComplete() {
        Map<String, String> hoanTat = Map.of(
                "CLINIC_TEST_SQLSERVER_URL", URL + ";databaseName=" + TEN_CSDL + TLS,
                "CLINIC_TEST_SQLSERVER_USERNAME", "synthetic_user_marker",
                "CLINIC_TEST_SQLSERVER_PASSWORD", "synthetic_secret_marker");
        for (String khoaConThieu : hoanTat.keySet()) {
            for (String giaTriConThieu : new String[]{null, "", "   "}) {
                IllegalStateException thatBai = assertThrows(IllegalStateException.class,
                        () -> NhanVienRepositorySQLMayChuTest.testConnectionString(TEN_CSDL, key -> {
                            if (hoanTat.containsKey(key)) {
                                return key.equals(khoaConThieu) ? giaTriConThieu : hoanTat.get(key);
                            }
                            // Mọi lần thử dùng khóa cấu hình ứng dụng làm giá trị dự phòng đều khiến kiểm thử thất bại.
                            throw new AssertionError("Application environment must not be read");
                        }));
                assertEquals("Missing dedicated SQL Server test input: " + khoaConThieu, thatBai.getMessage());
                assertNull(thatBai.getCause());
            }
        }
        Map<String, String> cauHinhChiCoBienUngDung = Map.of(
                "DB_URL", URL + ";databaseName=" + TEN_CSDL,
                "DB_USERNAME", "synthetic_user_marker", "DB_PASSWORD", "synthetic_secret_marker",
                "DB_CONNECTION_STRING", URL + ";databaseName=" + TEN_CSDL);
        assertThrows(IllegalStateException.class,
                () -> NhanVienRepositorySQLMayChuTest.testConnectionString(TEN_CSDL, cauHinhChiCoBienUngDung::get));
    }

    @Test
    void rejectsMismatchedOrAmbiguousDedicatedUrl_withoutExposingInputs() {
        for (String url : List.of(URL + ";databaseName=clinicDb",
                URL + ";databaseName=clinic_test_other",
                URL + ";databaseName=" + TEN_CSDL + ";database=" + TEN_CSDL,
                "jdbc:postgresql://synthetic-host/" + TEN_CSDL,
                "jdbc:sqlserver://;databaseName=" + TEN_CSDL)) {
            Map<String, String> cacDauVao = Map.of("CLINIC_TEST_SQLSERVER_URL", url + TLS,
                    "CLINIC_TEST_SQLSERVER_USERNAME", "synthetic_user_marker",
                    "CLINIC_TEST_SQLSERVER_PASSWORD", "synthetic_secret_marker");
            IllegalStateException thatBai = assertThrows(IllegalStateException.class,
                    () -> NhanVienRepositorySQLMayChuTest.testConnectionString(TEN_CSDL, cacDauVao::get));
            for (String giaTri : cacDauVao.values()) {
                assertFalse(thatBai.toString().contains(giaTri), "Validation must not render test inputs");
            }
            assertNull(thatBai.getCause());
        }
    }

    @Test
    void rejectsEmbeddedCredentialsAlternateAuthenticationAndDuplicateProperties() {
        for (String cacThuocTinh : List.of(";user=synthetic", "; USERname ={synthetic}",
                ";password={synthetic;database=clinicDb;escaped}}value}",
                ";integratedSecurity=true", ";authentication=ActiveDirectoryIntegrated",
                ";authenticationScheme=JavaKerberos", ";accessToken=synthetic",
                ";accessTokenCallbackClass=synthetic", ";encrypt=true;ENCRYPT=false")) {
            assertThrows(IllegalStateException.class,
                    () -> NhanVienRepositorySQLMayChuTest.syntheticDatabaseUrl(
                            URL + ";databaseName=" + TEN_CSDL + TLS + cacThuocTinh, TEN_CSDL));
        }
    }

    @Test
    void rejectsMissingConflictingDuplicateOrMalformedDatabaseSelectors() {
        for (String cacThuocTinh : List.of("", ";encrypt=true", ";databaseName=clinicDb", ";database=clinicDb",
                ";databaseName=clinic_test_other", ";databaseName=" + TEN_CSDL + ";database=clinicDb",
                ";database=clinicDb;databaseName=" + TEN_CSDL,
                ";databaseName=" + TEN_CSDL + "; DATABASEname =" + TEN_CSDL,
                ";database=" + TEN_CSDL + ";databaseName=" + TEN_CSDL,
                ";password={synthetic;databaseName=" + TEN_CSDL + "}",
                ";databaseName=" + TEN_CSDL + ";password={unterminated")) {
            assertThrows(IllegalStateException.class,
                    () -> NhanVienRepositorySQLMayChuTest.syntheticDatabaseUrl(URL + cacThuocTinh + TLS, TEN_CSDL));
        }
        assertThrows(AssertionError.class,
                () -> NhanVienRepositorySQLMayChuTest.syntheticDatabaseUrl(URL + ";databaseName=clinicDb", "clinicDb"));
    }

    @Test
    void requiresExactActualCatalogMatch_andTestOnlyPrefix() {
        NhanVienRepositorySQLMayChuTest.assertDatabaseIdentity(TEN_CSDL, TEN_CSDL);
        for (String thucTe : List.of("clinicDb", "master", "clinic_test_other", "CLINIC_TEST_EMPLOYEE_GUARD", "")) {
            assertThrows(AssertionError.class,
                    () -> NhanVienRepositorySQLMayChuTest.assertDatabaseIdentity(TEN_CSDL, thucTe));
        }
        assertThrows(AssertionError.class,
                () -> NhanVienRepositorySQLMayChuTest.assertDatabaseIdentity(TEN_CSDL, null));
    }
}

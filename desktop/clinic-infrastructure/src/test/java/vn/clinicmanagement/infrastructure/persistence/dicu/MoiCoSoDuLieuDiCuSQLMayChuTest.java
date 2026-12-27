package vn.clinicmanagement.infrastructure.persistence.dicu;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import org.junit.jupiter.api.Assumptions;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.MaPhanHeQuyen;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoiCoSoDuLieuDiCuSQLMayChuTest {

    private static final Pattern TEN_CSDL_MAU = Pattern.compile("clinic_test_[A-Za-z0-9_]+");
    private static final Pattern CSDL_TUY_CHON_MAU =
            Pattern.compile("(?i);\\s*(?:databaseName|database)\\s*=[^;]*");
    private static final Pattern NHUNG_THONG_TIN_XAC_THUC_MAU =
            Pattern.compile("(?i);\\s*(?:user|password)\\s*=");

    @Test
    void migratesAnExplicitlySelectedFreshSqlServerDatabase() throws Exception {
        Assumptions.assumeTrue(
                "true".equals(System.getProperty("clinic.sqlserver.migration.enabled")),
                "Set clinic.sqlserver.migration.enabled=true to opt in"
        );

        String tenCsdl = System.getProperty("clinic.sqlserver.test.database");
        if (tenCsdl == null || !TEN_CSDL_MAU.matcher(tenCsdl).matches()) {
            throw new IllegalArgumentException(
                    "clinic.sqlserver.test.database must match clinic_test_[A-Za-z0-9_]+"
            );
        }

        Properties cacThuocTinh = loadLocalProperties();
        String urlCoSo = requiredProperty(cacThuocTinh, "db.url").trim();
        String tenNguoiDung = requiredProperty(cacThuocTinh, "db.username").trim();
        String giaTriThongTinXacThuc = requiredProperty(cacThuocTinh, "db." + "password");
        String urlDaChon = selectDatabase(urlCoSo, tenCsdl);

        SqlConnection.setConnectionString("");
        SqlConnection.configure(urlDaChon, tenNguoiDung, giaTriThongTinXacThuc);

        try (Connection ketNoi = SqlConnection.getConnection()) {
            assertEquals(
                    tenCsdl,
                    queryString(ketNoi, "SELECT DB_NAME()"),
                    "The SQL Server connection must select only the explicitly named test database"
            );
            assertEquals(
                    0,
                    queryInt(ketNoi, "SELECT COUNT(*) FROM sys.objects WHERE is_ms_shipped = 0"),
                    "Refusing to run migrations because the selected database already has user objects"
            );
        } catch (SQLException exception) {
            throw new AssertionError(
                    "Could not inspect the selected SQL Server test database; connection details were suppressed"
            );
        }

        runMigrationsThroughV8();
        assertV8SeedSnapshot();
        assertLegacyDuplicatePreflightAndRetry();

        try (Connection ketNoi = SqlConnection.getConnection()) {
            List<String> mongDoiTienTo = List.of(
                            "V1__Initial_Clinic_Schema.sql",
                            "V2__Seed_Initial_Data.sql",
                            "V3__Repair_Demo_Account_Passwords.sql",
                            "V4__Enforce_Active_Patient_CCCD_Uniqueness.sql",
                            "V5__Seed_Session_Timeout_Parameters.sql",
                            "V6__Enhance_Audit_Tables_Append_Only.sql",
                            "V7__Harden_Permission_Matrix_Defaults.sql",
                            "V8__Seed_Approved_Permission_Grants.sql",
                            "V9__Enforce_Active_Patient_Facility_Uniqueness.sql",
                            "V10__Add_TienSuBenh_Facility_Department_Scope.sql",
                            "V11__Add_Account_Login_Throttle.sql",
                            "V12__Add_Reception_Price_Snapshot.sql",
                            "V13__Repair_Nonpositive_Reception_Ids.sql"
                    );
            List<String> installed = queryMigrationRecords(ketNoi);
            assertTrue(installed.size() >= mongDoiTienTo.size(), "Missing historical migrations");
            assertEquals(mongDoiTienTo, installed.subList(0, mongDoiTienTo.size()),
                    "All V1-V13 migrations must be recorded in version order");
            assertTrue(installed.contains("V39__Grant_Scoped_Doctor_EMR_Print.sql"),
                    "Retry must continue through the current migrations");

            assertEquals(1, queryInt(
                    ketNoi,
                    "SELECT COUNT(*) FROM sys.tables WHERE name = 'CoSo'"
            ), "V1 must create the representative CoSo table");
            assertEquals(1, queryInt(
                    ketNoi,
                    "SELECT COUNT(*) FROM sys.indexes WHERE object_id = OBJECT_ID('BenhNhanCoSo') " +
                            "AND name = 'UX_BenhNhanCoSo_Active_Patient_Facility' AND is_unique = 1 AND has_filter = 1"
            ), "V9 must enforce unique active patient-facility links");
            assertV9ActivePatientFacilityUniqueness(ketNoi);
            assertV10ScopeSchema(ketNoi);
            assertV11LoginThrottleSchema(ketNoi);
            assertEquals(1, queryInt(
                    ketNoi,
                    "SELECT COUNT(*) FROM sys.tables t "
                            + "JOIN sys.columns c ON c.object_id = t.object_id "
                            + "JOIN sys.indexes i ON i.object_id = t.object_id "
                            + "JOIN sys.index_columns ic ON ic.object_id = i.object_id "
                            + "AND ic.index_id = i.index_id AND ic.column_id = c.column_id "
                            + "WHERE t.name = 'BenhNhan' AND c.name = 'activeCccdUniqueKey' "
                            + "AND c.is_computed = 1 AND i.name = 'UX_BenhNhan_Active_CCCD' "
                            + "AND i.is_unique = 1"
            ), "V4 must create the unique index on the computed active CCCD key");

            assertEquals(
                    2,
                    queryInt(ketNoi,
                            "SELECT COUNT(*) FROM sys.default_constraints dc "
                                    + "JOIN sys.columns c ON c.object_id = dc.parent_object_id "
                                    + "AND c.column_id = dc.parent_column_id "
                                    + "WHERE dc.parent_object_id = OBJECT_ID('dbo.MaTranPhanQuyen') "
                                    + "AND ((c.name = 'phamViDuLieu' AND dc.definition LIKE '%KHOA_PHONG%') "
                                    + "OR (c.name = 'duocPhep' AND dc.definition LIKE '%0%'))"),
                    "V7 must persist KHOA_PHONG and false defaults"
            );
            assertEquals(
                    1,
                    queryInt(ketNoi,
                            "SELECT COUNT(*) FROM sys.check_constraints "
                                    + "WHERE parent_object_id = OBJECT_ID('dbo.MaTranPhanQuyen') "
                                    + "AND name = 'CK_MaTranPhanQuyen_ActiveAllowScope' "
                                    + "AND is_disabled = 0 AND is_not_trusted = 0"),
                    "V7 must enable and trust the active ALLOW scope constraint"
            );
            assertEquals(
                    1,
                    queryInt(ketNoi,
                            "SELECT COUNT(*) FROM sys.indexes "
                                    + "WHERE object_id = OBJECT_ID('dbo.MaTranPhanQuyen') "
                                    + "AND name = 'UX_MaTranPhanQuyen_Active_Role_Module_Action' "
                                    + "AND is_unique = 1 AND has_filter = 1 "
                                    + "AND filter_definition LIKE '%isDeleted%0%'"),
                    "V7 must create the filtered unique active assignment index"
            );
            assertEquals(
                    1,
                    queryInt(
                            ketNoi,
                            "SELECT COUNT(*) FROM ThamSoHeThong "
                                    + "WHERE maThamSo = 'SESSION_IDLE_TIMEOUT_MINUTES'"
                    ),
                    "The idle timeout parameter must exist exactly once"
            );
            assertEquals(
                    "15",
                    queryString(
                            ketNoi,
                            "SELECT giaTri FROM ThamSoHeThong "
                                    + "WHERE maThamSo = 'SESSION_IDLE_TIMEOUT_MINUTES'"
                    ),
                    "The idle timeout parameter must retain its approved default"
            );
            assertEquals(
                    1,
                    queryInt(
                            ketNoi,
                            "SELECT COUNT(*) FROM ThamSoHeThong "
                                    + "WHERE maThamSo = 'SESSION_ABSOLUTE_TIMEOUT_HOURS'"
                    ),
                    "The absolute timeout parameter must exist exactly once"
            );
            assertEquals(
                    "12",
                    queryString(
                            ketNoi,
                            "SELECT giaTri FROM ThamSoHeThong "
                                    + "WHERE maThamSo = 'SESSION_ABSOLUTE_TIMEOUT_HOURS'"
                    ),
                    "The absolute timeout parameter must retain its approved default"
            );
            assertEquals(
                    22,
                    queryInt(
                            ketNoi,
                            "SELECT COUNT(*) FROM sys.columns c "
                                    + "JOIN sys.tables t ON t.object_id = c.object_id "
                                    + "WHERE t.name IN ('NhatKyHeThong', 'NhatKyHoSoBenhAn') "
                                    + "AND c.name IN ('maVaiTro', 'maVaiTroCode', 'maCoSo', 'maKhoa', "
                                    + "'loaiDoiTuong', 'maDoiTuong', 'ketQua', 'maLyDo', 'workstationId', "
                                    + "'correlationId', 'occurredAtUtc')"
                    ),
                    "V6 must add nullable metadata columns to both audit tables"
            );
            assertEquals(
                    2,
                    queryInt(
                            ketNoi,
                            "SELECT COUNT(*) FROM sys.triggers tr "
                                    + "JOIN sys.tables t ON t.object_id = tr.parent_id "
                                    + "WHERE t.name IN ('NhatKyHeThong', 'NhatKyHoSoBenhAn') "
                                    + "AND tr.name IN ('TR_NhatKyHeThong_AppendOnly', "
                                    + "'TR_NhatKyHoSoBenhAn_AppendOnly') AND tr.is_disabled = 0"
                    ),
                    "V6 must enable append-only triggers on both audit tables"
            );
            assertEquals(
                    4,
                    queryInt(
                            ketNoi,
                            "SELECT COUNT(*) FROM sys.trigger_events e "
                                    + "JOIN sys.triggers tr ON tr.object_id = e.object_id "
                                    + "WHERE tr.name IN ('TR_NhatKyHeThong_AppendOnly', "
                                    + "'TR_NhatKyHoSoBenhAn_AppendOnly') "
                                    + "AND e.type_desc IN ('UPDATE', 'DELETE')"
                    ),
                    "Each append-only trigger must reject both UPDATE and DELETE"
            );

            var quyenChuanHoa = DaDuyetQuyenCapQuyenDiCuTest.approvedGrants().stream()
                    .map(grant -> new DaDuyetQuyenCapQuyenDiCuTest.GrantKey(grant.role(),
                            MaPhanHeQuyen.chuanHoa(grant.module()), HanhDongQuyen.tuMa(grant.action()).ma()))
                    .toList();
            assertTrue(queryActiveGrants(ketNoi).containsAll(quyenChuanHoa),
                    "V52 must retain the grants seeded by V8 under their canonical codes");
            assertAppendOnlyTriggersRejectPayloadChangesAndDeletion(ketNoi);
        } catch (SQLException exception) {
            throw new AssertionError(
                    "Could not verify the SQL Server migration results; connection details were suppressed"
            );
        }
    }

    private static void assertV8SeedSnapshot() throws Exception {
        try (Connection ketNoi = SqlConnection.getConnection()) {
            assertMinimumSeedCount(ketNoi, "CoSo", 1);
            assertMinimumSeedCount(ketNoi, "Khoa", 5);
            assertMinimumSeedCount(ketNoi, "PhongKham", 8);
            assertMinimumSeedCount(ketNoi, "VaiTro", 6);
            assertMinimumSeedCount(ketNoi, "ChucVu", 5);
            assertMinimumSeedCount(ketNoi, "ICD", 7);
            assertMinimumSeedCount(ketNoi, "DanhMucDichVu", 6);
            assertMinimumSeedCount(ketNoi, "Kho", 3);
            assertMinimumSeedCount(ketNoi, "Item", 3);
            assertMinimumSeedCount(ketNoi, "TonKho", 3);
            assertSeedCount(ketNoi, "MaTranPhanQuyen", 57);
            assertMinimumSeedCount(ketNoi, "ThamSoHeThong", 6);
            Set<DaDuyetQuyenCapQuyenDiCuTest.GrantKey> cacQuyenCapTruocPhatLai =
                    queryActiveGrants(ketNoi);
            assertEquals(DaDuyetQuyenCapQuyenDiCuTest.approvedGrants(), cacQuyenCapTruocPhatLai,
                    "V8 must persist exactly the approved grant allowlist");
            assertEquals(0, queryInt(ketNoi,
                    "SELECT COUNT(*) FROM MaTranPhanQuyen WHERE isDeleted = 0 AND duocPhep = 1 "
                            + "AND (phamViDuLieu IS NULL OR phamViDuLieu <> 'KHOA_PHONG')"),
                    "Every seeded ALLOW must be scoped to KHOA_PHONG");
            assertEquals(0, queryInt(ketNoi,
                    "SELECT COUNT(*) FROM MaTranPhanQuyen WHERE isDeleted = 0 "
                            + "AND ((phanHe = 'AUDIT' AND hanhDong = 'AUDIT_READ') "
                            + "OR (phanHe = 'CLS' AND hanhDong = 'DUYET') "
                            + "OR (phanHe = 'PRESCRIPTION' AND hanhDong = 'DUYET'))"),
                    "AUDIT_READ and unresolved approval actions must remain default-deny");
            assertEquals(0, queryInt(ketNoi,
                    "SELECT COUNT(*) FROM MaTranPhanQuyen WHERE isDeleted = 0 "
                            + "AND hanhDong IN ('CHO_KHAM', 'TAM', 'DA_DUYET')"),
                    "Workflow statuses must not be seeded as authorization actions");

            CoSoDuLieuDiCuChay.executeSqlScript(ketNoi,
                    readMigrationScript("migrations/V8__Seed_Approved_Permission_Grants.sql"));
            assertEquals(cacQuyenCapTruocPhatLai, queryActiveGrants(ketNoi),
                    "Replaying V8 must leave existing permission rows unchanged");
        }
    }

    private static void runMigrationsThroughV8() {
        List<String> diCuCacTen = List.of(
                "V1__Initial_Clinic_Schema.sql",
                "V2__Seed_Initial_Data.sql",
                "V3__Repair_Demo_Account_Passwords.sql",
                "V4__Enforce_Active_Patient_CCCD_Uniqueness.sql",
                "V5__Seed_Session_Timeout_Parameters.sql",
                "V6__Enhance_Audit_Tables_Append_Only.sql",
                "V7__Harden_Permission_Matrix_Defaults.sql",
                "V8__Seed_Approved_Permission_Grants.sql"
        );

        try (Connection ketNoi = SqlConnection.getConnection();
             Statement cauLenh = ketNoi.createStatement()) {
            ketNoi.setAutoCommit(false);
            cauLenh.execute("CREATE TABLE __schema_migrations ("
                    + "id INT IDENTITY(1,1) PRIMARY KEY, "
                    + "script_name NVARCHAR(255) NOT NULL UNIQUE, "
                    + "installed_on DATETIME2 NOT NULL DEFAULT GETDATE(), "
                    + "execution_time_ms BIGINT NOT NULL, "
                    + "success BIT NOT NULL DEFAULT 1)");
            ketNoi.commit();

            for (String tenDiCu : diCuCacTen) {
                CoSoDuLieuDiCuChay.executeMigration(
                        ketNoi,
                        tenDiCu,
                        readMigrationScript("migrations/" + tenDiCu),
                        0L
                );
            }
        } catch (SQLException | IOException exception) {
            throw new AssertionError("Could not apply V1-V8 to the selected SQL Server test database");
        }
    }

    private static void assertLegacyDuplicatePreflightAndRetry() throws SQLException {
        String tongHopHauTo = UUID.randomUUID().toString();
        int maCoSo2 = -1;
        int maBenhNhan2 = -1;
        int maDauTienLienKet = -1;
        int maThuHaiLienKet = -1;
        int maCuLichSu = -1;
        try {
            try (Connection ketNoi = SqlConnection.getConnection()) {
                try (PreparedStatement cauLenh = ketNoi.prepareStatement(
                        "INSERT INTO CoSo (tenCoSo) OUTPUT INSERTED.id VALUES (?)")) {
                    cauLenh.setString(1, "Synthetic PAT-V9 preflight " + tongHopHauTo);
                    try (ResultSet ketQuaTruyVan = cauLenh.executeQuery()) {
                        if (!ketQuaTruyVan.next()) {
                            throw new SQLException("Synthetic facility insert returned no identity.");
                        }
                        maCoSo2 = ketQuaTruyVan.getInt(1);
                    }
                }
                try (PreparedStatement cauLenh = ketNoi.prepareStatement(
                        "INSERT INTO BenhNhan (ho, ten, ngaySinh) OUTPUT INSERTED.id "
                                + "VALUES (?, ?, '2000-01-01')")) {
                    cauLenh.setString(1, "Synthetic");
                    cauLenh.setString(2, "PATV9" + tongHopHauTo.replace("-", ""));
                    try (ResultSet ketQuaTruyVan = cauLenh.executeQuery()) {
                        if (!ketQuaTruyVan.next()) {
                            throw new SQLException("Synthetic patient insert returned no identity.");
                        }
                        maBenhNhan2 = ketQuaTruyVan.getInt(1);
                    }
                }

                maDauTienLienKet = insertPatientFacilityLink(ketNoi, maBenhNhan2, maCoSo2);
                maThuHaiLienKet = insertPatientFacilityLink(ketNoi, maBenhNhan2, maCoSo2);
                assertEquals(2, countSyntheticActiveLinks(ketNoi, maDauTienLienKet, maThuHaiLienKet),
                        "The generated legacy fixture must contain two active duplicate links before V9");
                assertEquals(List.of(
                                "V1__Initial_Clinic_Schema.sql",
                                "V2__Seed_Initial_Data.sql",
                                "V3__Repair_Demo_Account_Passwords.sql",
                                "V4__Enforce_Active_Patient_CCCD_Uniqueness.sql",
                                "V5__Seed_Session_Timeout_Parameters.sql",
                                "V6__Enhance_Audit_Tables_Append_Only.sql",
                                "V7__Harden_Permission_Matrix_Defaults.sql",
                                "V8__Seed_Approved_Permission_Grants.sql"),
                        queryMigrationRecords(ketNoi), "Only V1-V8 must be successful before the V9 attempt");
            }

            assertFalse(runMigrationsWithoutConsoleOutput(),
                    "The real migration runner must fail V9 when active legacy duplicates exist");
            try (Connection ketNoi = SqlConnection.getConnection()) {
                assertEquals(0, queryInt(ketNoi,
                                "SELECT COUNT(*) FROM __schema_migrations "
                                        + "WHERE script_name = 'V9__Enforce_Active_Patient_Facility_Uniqueness.sql' "
                                        + "AND success = 1"),
                        "A failed V9 attempt must not create a successful tracking record");
                assertEquals(0, queryInt(ketNoi,
                                "SELECT COUNT(*) FROM sys.indexes WHERE object_id = OBJECT_ID('BenhNhanCoSo') "
                                        + "AND name = 'UX_BenhNhanCoSo_Active_Patient_Facility'"),
                        "A failed V9 attempt must leave no filtered unique index behind");
                assertEquals(2, countSyntheticActiveLinks(ketNoi, maDauTienLienKet, maThuHaiLienKet),
                        "A failed V9 preflight must preserve both generated duplicate rows");
            }

            try (Connection ketNoi = SqlConnection.getConnection();
                 PreparedStatement cauLenh = ketNoi.prepareStatement(
                         "UPDATE BenhNhanCoSo SET isDeleted = 1 WHERE id = ? AND isDeleted = 0")) {
                cauLenh.setInt(1, maThuHaiLienKet);
                assertEquals(1, cauLenh.executeUpdate(),
                        "Only the second generated duplicate link should be soft-deleted for retry");
            }
            try (Connection ketNoi = SqlConnection.getConnection();
                 PreparedStatement cauLenh = ketNoi.prepareStatement(
                         "INSERT INTO TienSuBenh (maBenhNhan, loaiTienSu, moTa) "
                                 + "OUTPUT INSERTED.id VALUES (?, 'BENH_NEN', 'Synthetic legacy history')")) {
                cauLenh.setInt(1, maBenhNhan2);
                try (ResultSet ketQuaTruyVan = cauLenh.executeQuery()) {
                    if (!ketQuaTruyVan.next()) throw new SQLException("Synthetic legacy history insert returned no identity.");
                    maCuLichSu = ketQuaTruyVan.getInt(1);
                }
            }
            assertTrue(runMigrationsWithoutConsoleOutput(),
                    "The real migration runner must apply V9-V11 after the synthetic duplicate is resolved");
            try (Connection ketNoi = SqlConnection.getConnection()) {
                assertEquals(0, queryInt(ketNoi,
                                "SELECT COUNT(*) FROM TienSuBenh WHERE id = " + maCuLichSu
                                        + " AND (maCoSo IS NOT NULL OR maKhoa IS NOT NULL)"),
                        "V10 must leave legacy history ownership NULL rather than infer a scope");
                assertV10RejectsMismatchedFacilityDepartment(ketNoi, maBenhNhan2, maCoSo2);
                assertV11PreservesPopulatedEmployeeRows(ketNoi);
            }
        } finally {
            if (maCuLichSu > 0) {
                try (Connection ketNoi = SqlConnection.getConnection();
                     PreparedStatement cauLenh = ketNoi.prepareStatement(
                             "DELETE FROM TienSuBenh WHERE id = ?")) {
                    cauLenh.setInt(1, maCuLichSu);
                    cauLenh.executeUpdate();
                }
            }
            cleanupSyntheticPatientFacilityFixture(maBenhNhan2, maCoSo2, maDauTienLienKet, maThuHaiLienKet);
        }
    }

    private static void assertV10ScopeSchema(Connection connection) throws SQLException {
        assertEquals(2, queryInt(connection,
                "SELECT COUNT(*) FROM sys.columns WHERE object_id = OBJECT_ID('dbo.TienSuBenh') "
                        + "AND name IN ('maCoSo', 'maKhoa') AND is_nullable = 1"),
                "V10 must add both nullable ownership columns");
        assertEquals(1, queryInt(connection,
                "SELECT COUNT(*) FROM sys.check_constraints WHERE parent_object_id = OBJECT_ID('dbo.TienSuBenh') "
                        + "AND name = 'CK_TienSuBenh_Facility_Department_Pair' AND is_disabled = 0 AND is_not_trusted = 0"),
                "V10 must enforce the all-null or both-present pair");
        assertEquals(1, queryInt(connection,
                "SELECT COUNT(*) FROM sys.foreign_keys WHERE parent_object_id = OBJECT_ID('dbo.TienSuBenh') "
                        + "AND name = 'FK_TienSuBenh_Khoa_Facility' AND is_disabled = 0 AND is_not_trusted = 0"),
                "V10 must enforce that the department belongs to the stored facility");
        assertEquals(1, queryInt(connection,
                "SELECT COUNT(*) FROM sys.indexes WHERE object_id = OBJECT_ID('dbo.TienSuBenh') "
                        + "AND name = 'IX_TienSuBenh_Facility_Department_Patient'"),
                "V10 must add a history scope lookup index");
        assertEquals(1, queryInt(connection,
                "SELECT COUNT(*) FROM sys.triggers WHERE parent_id = OBJECT_ID('dbo.TienSuBenh') "
                        + "AND name = 'TR_TienSuBenh_Require_Scope_On_Insert' AND is_disabled = 0"),
                "V10 must require an ownership pair on newly inserted history rows");
    }

    private static void assertV11LoginThrottleSchema(Connection connection) throws SQLException {
        assertEquals(5, queryInt(connection,
                "SELECT COUNT(*) FROM sys.columns WHERE object_id = OBJECT_ID('dbo.NhanVien') "
                        + "AND name IN ('loginFailureWindowStartedAt', 'loginFailureCount', "
                        + "'loginLastFailureAt', 'loginDelaySeconds', 'loginNextAllowedAt')"),
                "V11 must add all five account throttle columns");
        assertEquals(1, queryInt(connection,
                "SELECT COUNT(*) FROM sys.check_constraints WHERE parent_object_id = OBJECT_ID('dbo.NhanVien') "
                        + "AND name = 'CK_NhanVien_LoginThrottle_State' "
                        + "AND is_disabled = 0 AND is_not_trusted = 0"),
                "V11 must constrain persisted escalation values");
    }

    private static void assertV11PreservesPopulatedEmployeeRows(Connection connection) throws SQLException {
        assertEquals(2, queryInt(connection, "SELECT COUNT(*) FROM dbo.NhanVien "
                        + "WHERE id IN (1, 2) AND loginFailureCount = 0 AND loginDelaySeconds = 0"),
                "V11 must preserve the existing seeded synthetic employees and initialize throttle defaults");
        assertEquals(2, queryInt(connection, "SELECT COUNT(*) FROM dbo.NhanVien "
                        + "WHERE id IN (1, 2) AND username IS NOT NULL AND passwordHash IS NOT NULL "
                        + "AND hoatDong = 1 AND isDeleted = 0"),
                "V11 must preserve username, password hash and employee status");
    }

    private static void assertV10RejectsMismatchedFacilityDepartment(
            Connection connection, int patientId, int firstFacilityId) throws SQLException {
        int thuHaiMaCoSo = -1;
        int thuHaiMaKhoa = -1;
        int maTheoPhamViLichSu = -1;
        try {
            try (PreparedStatement cauLenh = connection.prepareStatement(
                    "INSERT INTO CoSo (tenCoSo) OUTPUT INSERTED.id VALUES ('Synthetic PAT-V10 pair fixture')")) {
                try (ResultSet ketQuaTruyVan = cauLenh.executeQuery()) {
                    if (!ketQuaTruyVan.next()) throw new SQLException("Synthetic facility insert returned no identity.");
                    thuHaiMaCoSo = ketQuaTruyVan.getInt(1);
                }
            }
            try (PreparedStatement cauLenh = connection.prepareStatement(
                    "INSERT INTO Khoa (maCoSo, tenKhoa) OUTPUT INSERTED.id VALUES (?, 'Synthetic PAT-V10 department')")) {
                cauLenh.setInt(1, thuHaiMaCoSo);
                try (ResultSet ketQuaTruyVan = cauLenh.executeQuery()) {
                    if (!ketQuaTruyVan.next()) throw new SQLException("Synthetic department insert returned no identity.");
                    thuHaiMaKhoa = ketQuaTruyVan.getInt(1);
                }
            }
            SQLException phamViConThieu = assertThrows(SQLException.class, () -> {
                try (PreparedStatement cauLenh = connection.prepareStatement(
                        "INSERT INTO TienSuBenh (maBenhNhan, loaiTienSu, moTa) "
                                + "VALUES (?, 'BENH_NEN', 'Synthetic new history without scope')")) {
                    cauLenh.setInt(1, patientId);
                    cauLenh.executeUpdate();
                }
            }, "V10 must reject new history rows without an ownership pair");
            assertEquals(51010, phamViConThieu.getErrorCode(),
                    "Missing scope must fail specifically at the V10 insert guard");

            try (PreparedStatement cauLenh = connection.prepareStatement(
                    "DECLARE @newHistory TABLE (id INT); "
                            + "INSERT INTO TienSuBenh (maBenhNhan, loaiTienSu, moTa, maCoSo, maKhoa) "
                            + "OUTPUT INSERTED.id INTO @newHistory(id) "
                            + "VALUES (?, 'BENH_NEN', 'Synthetic scoped history', ?, ?); "
                            + "SELECT id FROM @newHistory")) {
                cauLenh.setInt(1, patientId);
                cauLenh.setInt(2, thuHaiMaCoSo);
                cauLenh.setInt(3, thuHaiMaKhoa);
                try (ResultSet ketQuaTruyVan = cauLenh.executeQuery()) {
                    if (!ketQuaTruyVan.next()) throw new SQLException("Synthetic scoped history insert returned no identity.");
                    maTheoPhamViLichSu = ketQuaTruyVan.getInt(1);
                }
            }

            int maKhoaKhongKhop = thuHaiMaKhoa;
            SQLException loiKhongKhopKhoa = assertThrows(SQLException.class, () -> {
                try (PreparedStatement cauLenh = connection.prepareStatement(
                        "INSERT INTO TienSuBenh (maBenhNhan, loaiTienSu, moTa, maCoSo, maKhoa) "
                                + "VALUES (?, 'BENH_NEN', 'Synthetic mismatched scope', ?, ?)")) {
                    cauLenh.setInt(1, patientId);
                    cauLenh.setInt(2, firstFacilityId);
                    cauLenh.setInt(3, maKhoaKhongKhop);
                    cauLenh.executeUpdate();
                }
            }, "V10 must reject a department owned by a different facility");
            assertTrue(loiKhongKhopKhoa.getErrorCode() == 547 || loiKhongKhopKhoa.getErrorCode() == 23000,
                    "The mismatch must fail as a SQL Server integrity violation");
        } finally {
            if (maTheoPhamViLichSu > 0) {
                try (PreparedStatement cauLenh = connection.prepareStatement("DELETE FROM TienSuBenh WHERE id = ?")) {
                    cauLenh.setInt(1, maTheoPhamViLichSu);
                    cauLenh.executeUpdate();
                }
            }
            if (thuHaiMaKhoa > 0) {
                try (PreparedStatement cauLenh = connection.prepareStatement("DELETE FROM Khoa WHERE id = ?")) {
                    cauLenh.setInt(1, thuHaiMaKhoa);
                    cauLenh.executeUpdate();
                }
            }
            if (thuHaiMaCoSo > 0) {
                try (PreparedStatement cauLenh = connection.prepareStatement("DELETE FROM CoSo WHERE id = ?")) {
                    cauLenh.setInt(1, thuHaiMaCoSo);
                    cauLenh.executeUpdate();
                }
            }
        }
    }

    private static int countSyntheticActiveLinks(Connection connection, int firstLinkId, int secondLinkId)
            throws SQLException {
        try (PreparedStatement cauLenh = connection.prepareStatement(
                "SELECT COUNT(*) FROM BenhNhanCoSo WHERE id IN (?, ?) AND isDeleted = 0")) {
            cauLenh.setInt(1, firstLinkId);
            cauLenh.setInt(2, secondLinkId);
            try (ResultSet ketQuaTruyVan = cauLenh.executeQuery()) {
                if (!ketQuaTruyVan.next()) throw new SQLException("Synthetic duplicate count returned no result.");
                return ketQuaTruyVan.getInt(1);
            }
        }
    }

    private static void cleanupSyntheticPatientFacilityFixture(
            int patientId, int facilityId, int firstLinkId, int secondLinkId) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection()) {
            try (PreparedStatement cauLenh = ketNoi.prepareStatement(
                    "DELETE FROM BenhNhanCoSo WHERE id IN (?, ?)")) {
                if (firstLinkId > 0) cauLenh.setInt(1, firstLinkId);
                else cauLenh.setNull(1, java.sql.Types.INTEGER);
                if (secondLinkId > 0) cauLenh.setInt(2, secondLinkId);
                else cauLenh.setNull(2, java.sql.Types.INTEGER);
                cauLenh.executeUpdate();
            }
            if (patientId > 0) {
                try (PreparedStatement cauLenh = ketNoi.prepareStatement(
                        "DELETE FROM BenhNhan WHERE id = ?")) {
                    cauLenh.setInt(1, patientId);
                    cauLenh.executeUpdate();
                }
            }
            if (facilityId > 0) {
                try (PreparedStatement cauLenh = ketNoi.prepareStatement(
                        "DELETE FROM CoSo WHERE id = ?")) {
                    cauLenh.setInt(1, facilityId);
                    cauLenh.executeUpdate();
                }
            }
        }
    }

    private static void assertV9ActivePatientFacilityUniqueness(Connection connection) throws SQLException {
        String tongHopHauTo = UUID.randomUUID().toString();
        int maCoSo2 = -1;
        int maBenhNhan2 = -1;
        try {
            try (PreparedStatement cauLenh = connection.prepareStatement(
                    "INSERT INTO CoSo (tenCoSo) OUTPUT INSERTED.id VALUES (?)")) {
                cauLenh.setString(1, "Synthetic PAT-02 " + tongHopHauTo);
                try (ResultSet ketQuaTruyVan = cauLenh.executeQuery()) {
                    if (!ketQuaTruyVan.next()) throw new SQLException("Synthetic facility insert returned no identity.");
                    maCoSo2 = ketQuaTruyVan.getInt(1);
                }
            }

            try (PreparedStatement cauLenh = connection.prepareStatement(
                    "INSERT INTO BenhNhan (ho, ten, ngaySinh) OUTPUT INSERTED.id VALUES (?, ?, '2000-01-01')")) {
                cauLenh.setString(1, "Synthetic");
                cauLenh.setString(2, "PAT02" + tongHopHauTo.replace("-", ""));
                try (ResultSet ketQuaTruyVan = cauLenh.executeQuery()) {
                    if (!ketQuaTruyVan.next()) throw new SQLException("Synthetic patient insert returned no identity.");
                    maBenhNhan2 = ketQuaTruyVan.getInt(1);
                }
            }

            int tongHopMaBenhNhan = maBenhNhan2;
            int tongHopMaCoSo = maCoSo2;
            int maDauTienLienKet = insertPatientFacilityLink(connection, tongHopMaBenhNhan, tongHopMaCoSo);
            SQLException trungThatBai = assertThrows(SQLException.class,
                    () -> insertPatientFacilityLink(connection, tongHopMaBenhNhan, tongHopMaCoSo),
                    "V9 must reject a second active link for the same patient-facility pair");
            assertEquals(2601, trungThatBai.getErrorCode(),
                    "The duplicate must fail with SQL Server's unique-index violation code");
            assertEquals(1, queryInt(connection,
                    "SELECT COUNT(*) FROM BenhNhanCoSo WHERE maBenhNhan = " + maBenhNhan2
                            + " AND maCoSo = " + maCoSo2 + " AND isDeleted = 0"),
                    "The rejected duplicate must not create another active link");

            try (PreparedStatement cauLenh = connection.prepareStatement(
                    "UPDATE BenhNhanCoSo SET isDeleted = 1 WHERE id = ? AND isDeleted = 0")) {
                cauLenh.setInt(1, maDauTienLienKet);
                assertEquals(1, cauLenh.executeUpdate(), "The synthetic link must be soft-deleted");
            }

            int maGiaTriThayTheLienKet = insertPatientFacilityLink(connection, tongHopMaBenhNhan, tongHopMaCoSo);
            assertTrue(maGiaTriThayTheLienKet != maDauTienLienKet,
                    "A new active link must be inserted after the prior link is soft-deleted");
            assertEquals(1, queryInt(connection,
                    "SELECT COUNT(*) FROM BenhNhanCoSo WHERE maBenhNhan = " + maBenhNhan2
                            + " AND maCoSo = " + maCoSo2 + " AND isDeleted = 0"),
                    "A soft-deleted link must not block one replacement active link");
            assertEquals(2, queryInt(connection,
                    "SELECT COUNT(*) FROM BenhNhanCoSo WHERE maBenhNhan = " + maBenhNhan2
                            + " AND maCoSo = " + maCoSo2),
                    "The soft-deleted link and its active replacement must both remain recorded");
        } finally {
            if (maBenhNhan2 > 0 && maCoSo2 > 0) {
                try (PreparedStatement cauLenh = connection.prepareStatement(
                        "DELETE FROM BenhNhanCoSo WHERE maBenhNhan = ? AND maCoSo = ?")) {
                    cauLenh.setInt(1, maBenhNhan2);
                    cauLenh.setInt(2, maCoSo2);
                    cauLenh.executeUpdate();
                }
            }
            if (maBenhNhan2 > 0) {
                try (PreparedStatement cauLenh = connection.prepareStatement(
                        "DELETE FROM BenhNhan WHERE id = ?")) {
                    cauLenh.setInt(1, maBenhNhan2);
                    cauLenh.executeUpdate();
                }
            }
            if (maCoSo2 > 0) {
                try (PreparedStatement cauLenh = connection.prepareStatement(
                        "DELETE FROM CoSo WHERE id = ?")) {
                    cauLenh.setInt(1, maCoSo2);
                    cauLenh.executeUpdate();
                }
            }
        }
    }

    private static int insertPatientFacilityLink(Connection connection, int patientId, int facilityId)
            throws SQLException {
        try (PreparedStatement cauLenh = connection.prepareStatement(
                "INSERT INTO BenhNhanCoSo (maBenhNhan, maCoSo) OUTPUT INSERTED.id VALUES (?, ?)")) {
            cauLenh.setInt(1, patientId);
            cauLenh.setInt(2, facilityId);
            try (ResultSet ketQuaTruyVan = cauLenh.executeQuery()) {
                if (!ketQuaTruyVan.next()) throw new SQLException("Synthetic patient-facility insert returned no identity.");
                return ketQuaTruyVan.getInt(1);
            }
        }
    }

    private static void assertAppendOnlyTriggersRejectPayloadChangesAndDeletion(Connection connection)
            throws SQLException {
        int maKiemToan;
        try (Statement cauLenh = connection.createStatement()) {
            try (ResultSet ketQuaTruyVan = cauLenh.executeQuery(
                    "INSERT INTO NhatKyHeThong (maNhanVien, hanhDong, chiTiet) "
                            + "OUTPUT INSERTED.id VALUES (NULL, 'SYNTHETIC_APPEND_ONLY_TEST', 'synthetic payload')")) {
                if (!ketQuaTruyVan.next()) throw new SQLException("Synthetic audit insert returned no identity.");
                maKiemToan = ketQuaTruyVan.getInt(1);
            }
        }

        try (Statement cauLenh = connection.createStatement()) {
            assertThrows(SQLException.class, () -> cauLenh.executeUpdate(
                    "UPDATE NhatKyHeThong SET chiTiet = 'tampered synthetic payload' WHERE id = " + maKiemToan));
            assertThrows(SQLException.class, () -> cauLenh.executeUpdate(
                    "DELETE FROM NhatKyHeThong WHERE id = " + maKiemToan));
        }

        assertEquals(1, queryInt(connection,
                "SELECT COUNT(*) FROM NhatKyHeThong WHERE id = " + maKiemToan
                        + " AND chiTiet = 'synthetic payload'"),
                "Append-only trigger must preserve synthetic payload and row after rejected mutations");
    }

    private static Properties loadLocalProperties() {
        Properties cacThuocTinh = new Properties();
        String url = System.getenv("DB_URL");
        if (url != null && !url.isBlank()) {
            cacThuocTinh.setProperty("db.url", url);
            cacThuocTinh.setProperty("db.username", System.getenv().getOrDefault("DB_USERNAME", ""));
            cacThuocTinh.setProperty("db.password", System.getenv().getOrDefault("DB_PASSWORD", ""));
            return cacThuocTinh;
        }
        Path duongDanCauHinh = Path.of("src", "main", "resources", "db.properties");
        try (var dauVao = Files.newInputStream(duongDanCauHinh)) {
            cacThuocTinh.load(dauVao);
            return cacThuocTinh;
        } catch (IOException exception) {
            throw new AssertionError(
                    "Could not load the ignored local SQL Server configuration after opt-in"
            );
        }
    }

    private static String requiredProperty(Properties properties, String name) {
        String giaTri2 = properties.getProperty(name);
        if (giaTri2 == null || giaTri2.isBlank()) {
            throw new IllegalStateException("The ignored local SQL Server configuration is incomplete");
        }
        return giaTri2;
    }

    private static String selectDatabase(String baseUrl, String databaseName) {
        if (!baseUrl.startsWith("jdbc:sqlserver:")
                || NHUNG_THONG_TIN_XAC_THUC_MAU.matcher(baseUrl).find()) {
            throw new IllegalArgumentException(
                    "db.url must be a SQL Server URL without embedded credentials"
            );
        }
        String urlMayChu = CSDL_TUY_CHON_MAU.matcher(baseUrl).replaceAll("")
                .replaceFirst(";+$", "");
        return urlMayChu + ";databaseName=" + databaseName;
    }

    private static boolean runMigrationsWithoutConsoleOutput() {
        PrintStream dauRaGoc = System.out;
        PrintStream banGocLoi = System.err;
        try (PrintStream biBoQua = new PrintStream(OutputStream.nullOutputStream(), true, StandardCharsets.UTF_8)) {
            System.setOut(biBoQua);
            System.setErr(biBoQua);
            try {
                return CoSoDuLieuDiCuChay.runMigrations();
            } finally {
                System.setOut(dauRaGoc);
                System.setErr(banGocLoi);
            }
        }
    }

    private static List<String> queryMigrationRecords(Connection connection) throws SQLException {
        List<String> kichBanCacTen = new ArrayList<>();
        try (Statement cauLenh = connection.createStatement();
             ResultSet ketQuaTruyVan = cauLenh.executeQuery(
                     "SELECT script_name FROM __schema_migrations WHERE success = 1 "
                             + "ORDER BY TRY_CONVERT(int, SUBSTRING(script_name, 2, CHARINDEX('__', script_name) - 2))"
             )) {
            while (ketQuaTruyVan.next()) {
                kichBanCacTen.add(ketQuaTruyVan.getString(1));
            }
        }
        return kichBanCacTen;
    }

    private static Set<DaDuyetQuyenCapQuyenDiCuTest.GrantKey> queryActiveGrants(Connection connection)
            throws SQLException {
        Set<DaDuyetQuyenCapQuyenDiCuTest.GrantKey> cacQuyenCap = new HashSet<>();
        try (Statement cauLenh = connection.createStatement();
             ResultSet ketQuaTruyVan = cauLenh.executeQuery(
                     "SELECT role.tenVaiTro, permission.phanHe, permission.hanhDong, "
                             + "permission.phamViDuLieu, permission.duocPhep "
                             + "FROM MaTranPhanQuyen permission "
                             + "JOIN VaiTro role ON role.id = permission.maVaiTro "
                             + "WHERE permission.isDeleted = 0")) {
            while (ketQuaTruyVan.next()) {
                assertEquals(PhamViDuLieu.KHOA_PHONG,
                        PhamViDuLieu.valueOf(ketQuaTruyVan.getString("phamViDuLieu")));
                assertTrue(ketQuaTruyVan.getBoolean("duocPhep"),
                        "Fresh database allowlist should contain only approved ALLOW rows");
                cacQuyenCap.add(new DaDuyetQuyenCapQuyenDiCuTest.GrantKey(
                        ketQuaTruyVan.getString("tenVaiTro"),
                        ketQuaTruyVan.getString("phanHe"),
                        ketQuaTruyVan.getString("hanhDong")));
            }
        }
        return cacQuyenCap;
    }

    private static String readMigrationScript(String resourcePath) throws IOException {
        try (var dauVao = MoiCoSoDuLieuDiCuSQLMayChuTest.class.getClassLoader()
                .getResourceAsStream(resourcePath)) {
            if (dauVao == null) throw new AssertionError("Missing migration script: " + resourcePath);
            return new String(dauVao.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void assertMinimumSeedCount(Connection connection, String tableName, int minimum)
            throws SQLException {
        assertTrue(queryInt(connection, "SELECT COUNT(*) FROM " + tableName) >= minimum,
                "Missing baseline seed rows in " + tableName);
    }

    private static void assertSeedCount(Connection connection, String tableName, int expectedCount)
            throws SQLException {
        assertEquals(
                expectedCount,
                queryInt(connection, "SELECT COUNT(*) FROM " + tableName),
                "Unexpected deterministic seed count in " + tableName
        );
    }

    private static int queryInt(Connection connection, String sql) throws SQLException {
        try (Statement cauLenh = connection.createStatement();
             ResultSet ketQuaTruyVan = cauLenh.executeQuery(sql)) {
            if (!ketQuaTruyVan.next()) {
                throw new SQLException("Count query returned no result");
            }
            return ketQuaTruyVan.getInt(1);
        }
    }

    private static String queryString(Connection connection, String sql) throws SQLException {
        try (Statement cauLenh = connection.createStatement();
             ResultSet ketQuaTruyVan = cauLenh.executeQuery(sql)) {
            if (!ketQuaTruyVan.next()) {
                throw new SQLException("Database selection query returned no result");
            }
            return ketQuaTruyVan.getString(1);
        }
    }
}

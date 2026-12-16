package vn.clinicmanagement.infrastructure.persistence;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * ============================================================================
 * TRÌNH THỰC THI MIGRATION TỰ ĐỘNG CHO SQL SERVER (DATABASE MIGRATION RUNNER)
 * ============================================================================
 * 
 * Chức năng:
 * 1. Tự động khởi tạo bảng theo dõi phiên bản: `__schema_migrations`.
 * 2. Thực thi tuần tự các file đã đăng ký trong `migrations/`:
 *    - V1__Initial_Clinic_Schema.sql (Khởi tạo toàn bộ cấu trúc bảng, PK, FK, Index)
 *    - V2__Seed_Initial_Data.sql (Nạp dữ liệu danh mục ban đầu)
 *    - V3__Repair_Demo_Account_Passwords.sql (Sửa hash tài khoản demo)
 *    - V4__Enforce_Active_Patient_CCCD_Uniqueness.sql (Định danh CCCD duy nhất cho hồ sơ hoạt động)
 *    - V5__Seed_Session_Timeout_Parameters.sql (Nạp tham số thời hạn phiên mặc định nếu chưa tồn tại)
 *    - V6__Enhance_Audit_Tables_Append_Only.sql (Bổ sung metadata và bảo vệ audit append-only)
 *    - V7__Harden_Permission_Matrix_Defaults.sql (Default-deny và scope khoa cho ma trận phân quyền)
 *    - V8__Seed_Approved_Permission_Grants.sql (Nạp allowlist quyền đã được duyệt)
 *    - V9__Enforce_Active_Patient_Facility_Uniqueness.sql (Mỗi cặp bệnh nhân-cơ sở chỉ có một liên kết đang hoạt động)
 *    - V10__Add_TienSuBenh_Facility_Department_Scope.sql (Lưu cặp cơ sở-khoa cho tiền sử bệnh)
 *    - V11__Add_Account_Login_Throttle.sql (Lưu trạng thái trì hoãn đăng nhập theo tài khoản)
 * 3. Đảm bảo tính Idempotent: Chỉ chạy những script chưa được áp dụng.
 */
public class CoSoDuLieuDiCuChay {

    private static final String MIGRATION_TABLE = "__schema_migrations";

    private static final String[] MIGRATION_FILES = {
            "migrations/V1__Initial_Clinic_Schema.sql",
            "migrations/V2__Seed_Initial_Data.sql",
            "migrations/V3__Repair_Demo_Account_Passwords.sql",
            "migrations/V4__Enforce_Active_Patient_CCCD_Uniqueness.sql",
            "migrations/V5__Seed_Session_Timeout_Parameters.sql",
            "migrations/V6__Enhance_Audit_Tables_Append_Only.sql",
            "migrations/V7__Harden_Permission_Matrix_Defaults.sql",
            "migrations/V8__Seed_Approved_Permission_Grants.sql",
            "migrations/V9__Enforce_Active_Patient_Facility_Uniqueness.sql",
            "migrations/V10__Add_TienSuBenh_Facility_Department_Scope.sql",
            "migrations/V11__Add_Account_Login_Throttle.sql",
            "migrations/V12__Add_Reception_Price_Snapshot.sql",
            "migrations/V13__Repair_Nonpositive_Reception_Ids.sql",
            "migrations/V14__Enforce_Visit_Billing_Ledger.sql",
            "migrations/V15__Add_Drug_Directory_Metadata.sql",
            "migrations/V16__Add_Drug_Full_Form.sql",
            "migrations/V17__Retail_Stock_Issue.sql",
            "migrations/V18__Seed_Drug_Classification_And_Catalog.sql",
            "migrations/V19__Supplier_Receipt_Payments.sql",
            "migrations/V20__Lab_Specimen_Workflow_And_Seed.sql",
            "migrations/V21__Lab_Results_Detail_Seed.sql",
            "migrations/V22__Add_ChiTietHoaDon_Payer_Split_And_PhieuHoanTra.sql",
            "migrations/V23__Service_Configuration.sql",
            "migrations/V24__Cabinet_Transfer_Lifecycle.sql",
            "migrations/V25__Cabinet_Par_Configuration.sql",
            "migrations/V26__Cabinet_Department_Scope.sql",
            "migrations/V27__Inventory_Operation_Payload_Fingerprint.sql",
            "migrations/V28__Service_Consumption_And_Demand_Model.sql",
            "migrations/V29__Service_Consumption_Permissions.sql",
            "migrations/V30__Add_Service_Hospital_And_Foreign_Prices.sql",
            "migrations/V31__Add_PhieuThu_Report_Metadata.sql",
            // V32–V34 chứa dữ liệu mẫu và chỉ dùng khi kiểm thử.
            "migrations/V35__Add_Reception_Extra_Fields.sql",
            "migrations/V36__Add_Service_Display_Order_And_Doc_Signatures.sql",
            "migrations/V37__Grant_Admin_Full_Cross_Department_Access.sql",
            "migrations/V38__Track_Manual_Payroll_Amounts.sql",
            "migrations/V39__Grant_Scoped_Doctor_EMR_Print.sql",
            "migrations/V40__Track_Manual_Payroll_Deduction.sql",
            "migrations/V41__Create_Payroll_Policy_Config.sql",
            "migrations/V42__Add_Unit_Conversion_Columns.sql",
            "migrations/V43__Grant_Admin_Full_Operational_Permissions.sql",
            "migrations/V44__Extend_Employee_Profile_Fields.sql",
            "migrations/V45__Consolidate_Pharmacy_Warehouses.sql",
            "migrations/V46__Grant_Employee_Facilities_From_Departments.sql",
            "migrations/V47__Separate_Inpatient_Bed_Assignments.sql",
            "migrations/V48__Add_Department_Treatment_Intake.sql",
            "migrations/V49__Grant_Director_Departments_In_Assigned_Facilities.sql",
            "migrations/V50__Admin_All_Operational_Functions_And_Departments.sql"
    };

    /**
     * Chạy toàn bộ migration đang chờ vào CSDL
     */
    public static boolean runMigrations() {
        System.out.println("=================================================================");
        System.out.println(" BẮT ĐẦU QUÁ TRÌNH MIGRATION CƠ SỞ DỮ LIỆU SQL SERVER");
        System.out.println("=================================================================");

        try (Connection conn = SqlConnection.getConnection()) {
            conn.setAutoCommit(false);

            // 1. Khởi tạo bảng tracking nếu chưa tồn tại
            initMigrationTable(conn);

            // 2. Chạy từng script migration
            for (String scriptPath : MIGRATION_FILES) {
                String scriptName = extractFileName(scriptPath);
                if (isMigrationApplied(conn, scriptName)) {
                    System.out.println(" [BỎ QUA] " + scriptName + " (Đã được áp dụng trước đó)");
                    continue;
                }

                System.out.println(" [THỰC THI] Đang chạy " + scriptName + "...");
                long startTime = System.currentTimeMillis();

                String sqlContent = loadScriptContent(scriptPath);
                if (sqlContent == null || sqlContent.trim().isEmpty()) {
                    System.err.println(" Không tìm thấy nội dung script: " + scriptPath);
                    conn.rollback();
                    return false;
                }

                long duration = System.currentTimeMillis() - startTime;
                executeMigration(conn, scriptName, sqlContent, duration);
                System.out.println("  HOÀN THÀNH: " + scriptName + " (" + duration + " ms)");
            }

            conn.setAutoCommit(true);
            System.out.println("=================================================================");
            System.out.println(" Hoàn tất migration cơ sở dữ liệu.");
            System.out.println("=================================================================");
            return true;

        } catch (Exception ex) {
            printSafeMigrationFailure(System.err);
            return false;
        }
    }

    private static void initMigrationTable(Connection conn) throws SQLException {
        DatabaseMetaData meta = conn.getMetaData();
        try (ResultSet rs = meta.getTables(null, null, MIGRATION_TABLE, new String[]{"TABLE"})) {
            if (!rs.next()) {
                String createTableSql = "CREATE TABLE " + MIGRATION_TABLE + " ("
                        + "id INT IDENTITY(1,1) PRIMARY KEY, "
                        + "script_name NVARCHAR(255) NOT NULL UNIQUE, "
                        + "installed_on DATETIME2 NOT NULL DEFAULT GETDATE(), "
                        + "execution_time_ms BIGINT NOT NULL, "
                        + "success BIT NOT NULL DEFAULT 1"
                        + ");";
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute(createTableSql);
                }
                conn.commit();
                System.out.println(" [KHỞI TẠO] Đã tạo bảng quản lý migration: " + MIGRATION_TABLE);
            }
        }
    }

    private static boolean isMigrationApplied(Connection conn, String scriptName) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + MIGRATION_TABLE + " WHERE script_name = ? AND success = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, scriptName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }
        return false;
    }

    private static void recordMigration(Connection conn, String scriptName, long duration) throws SQLException {
        String sql = "INSERT INTO " + MIGRATION_TABLE + " (script_name, execution_time_ms, success) VALUES (?, ?, 1)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, scriptName);
            ps.setLong(2, duration);
            ps.executeUpdate();
        }
    }

    private static String loadScriptContent(String path) {
        InputStream is = CoSoDuLieuDiCuChay.class.getClassLoader().getResourceAsStream(path);
        if (is == null) {
            // Thử đọc từ classpath gốc
            if (path.startsWith("/")) {
                is = CoSoDuLieuDiCuChay.class.getResourceAsStream(path);
            } else {
                is = CoSoDuLieuDiCuChay.class.getResourceAsStream("/" + path);
            }
        }

        if (is == null) {
            return null;
        }

        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
        } catch (Exception ex) {
            return null;
        }
        return sb.toString();
    }

    static void executeSqlScript(Connection conn, String sqlContent) throws SQLException {
        // GO là dấu phân tách batch của sqlcmd, không phải cú pháp T-SQL gửi qua JDBC.
        // Chỉ tách khi GO đứng riêng trên một dòng; hỗ trợ cả LF và CRLF.
        List<String> batches = SQLMayChuLoTach.split(sqlContent);
        try (Statement stmt = conn.createStatement()) {
            for (String batch : batches) {
                stmt.execute(batch);
            }
        }
    }

    static void executeMigration(Connection conn, String scriptName, String sqlContent, long duration)
            throws SQLException {
        try {
            executeSqlScript(conn, sqlContent);
            recordMigration(conn, scriptName, duration);
            conn.commit();
        } catch (SQLException migrationFailure) {
            try {
                conn.rollback();
            } catch (SQLException rollbackFailure) {
                migrationFailure.addSuppressed(rollbackFailure);
            }
            throw migrationFailure;
        }
    }

    private static String extractFileName(String path) {
        int idx = path.lastIndexOf('/');
        if (idx >= 0) return path.substring(idx + 1);
        return path;
    }

    public static void main(String[] args) {
        System.exit(runMigrationsForCli(CoSoDuLieuDiCuChay::runMigrations, System.err));
    }

    static int runMigrationsForCli(Supplier<Boolean> migration, PrintStream errorOutput) {
        try {
            return Boolean.TRUE.equals(migration.get()) ? 0 : 1;
        } catch (Exception ex) {
            printSafeMigrationFailure(errorOutput);
            return 1;
        }
    }

    private static void printSafeMigrationFailure(PrintStream errorOutput) {
        errorOutput.println(" LỖI MIGRATION: Không thể hoàn tất quá trình migration.");
    }
}

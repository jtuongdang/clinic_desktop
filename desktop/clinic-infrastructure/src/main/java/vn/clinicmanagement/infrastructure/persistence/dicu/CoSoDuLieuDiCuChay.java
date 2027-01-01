package vn.clinicmanagement.infrastructure.persistence.dicu;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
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

    private static final String BANG_DI_CU = "__schema_migrations";

    private static final String[] DI_CU_CAC_TEP = {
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
            "migrations/V50__Admin_All_Operational_Functions_And_Departments.sql",
            "migrations/V51__Retire_Unused_Auto_Logout_Parameter.sql",
            "migrations/V52__Chuan_Hoa_Ma_Phan_Quyen_Tieng_Viet.sql",
            "migrations/V53__Add_Purchase_Order_And_Stocktake.sql",
            "migrations/V54__Separate_Operational_Permissions.sql",
            "migrations/V55__Dong_Bo_Phan_Quyen_Theo_Ma_Tran.sql",
            "migrations/V56__Grant_Admin_HR_Profile_View.sql",
            "migrations/V57__Phan_Quyen_Lich_Hen_Va_Doc_Vien_Phi.sql",
            "migrations/V58__Dong_Bo_Ma_Tran_52_Dong.sql",
            "migrations/V59__Lich_Su_Quan_Ly_Phan_Quyen.sql",
            "migrations/V60__Open_All_Admin_Permissions.sql",
            "migrations/V61__Grant_Admin_Print_All_Modules.sql",
            "migrations/V62__Admin_Facility_Wide_Permissions.sql",
            "migrations/V63__Appointment_Queue_Priority_Indexes.sql",
            "migrations/V64__Paraclinical_Queue_Indexes.sql",
            "migrations/V65__Consolidate_Report_Catalog.sql",
            "migrations/V66__Patient_App_Query_Indexes.sql",
            "migrations/V67__Nghi_Phep_Va_Chot_Ca_Thu_Ngan.sql"
    };

    /**
     * Chạy toàn bộ migration đang chờ vào CSDL
     */
    public static boolean runMigrations() {
        System.out.println("=================================================================");
        System.out.println(" BẮT ĐẦU QUÁ TRÌNH MIGRATION CƠ SỞ DỮ LIỆU SQL SERVER");
        System.out.println("=================================================================");

        try (Connection ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);

            // 1. Khởi tạo bảng tracking nếu chưa tồn tại
            initMigrationTable(ketNoi);

            // 2. Chạy từng script migration
            for (String duongDanKichBan : DI_CU_CAC_TEP) {
                String tenKichBan = extractFileName(duongDanKichBan);
                if (isMigrationApplied(ketNoi, tenKichBan)) {
                    System.out.println(" [BỎ QUA] " + tenKichBan + " (Đã được áp dụng trước đó)");
                    continue;
                }

                System.out.println(" [THỰC THI] Đang chạy " + tenKichBan + "...");
                long gioBatDau = System.currentTimeMillis();

                String noiDungSql = loadScriptContent(duongDanKichBan);
                if (noiDungSql == null || noiDungSql.trim().isEmpty()) {
                    System.err.println(" Không tìm thấy nội dung script: " + duongDanKichBan);
                    ketNoi.rollback();
                    return false;
                }

                long thoiLuong = System.currentTimeMillis() - gioBatDau;
                executeMigration(ketNoi, tenKichBan, noiDungSql, thoiLuong);
                System.out.println("  HOÀN THÀNH: " + tenKichBan + " (" + thoiLuong + " ms)");
            }

            ketNoi.setAutoCommit(true);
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
        DatabaseMetaData sieuDuLieu = conn.getMetaData();
        try (ResultSet ketQuaTruyVan = sieuDuLieu.getTables(null, null, BANG_DI_CU, new String[]{"TABLE"})) {
            if (!ketQuaTruyVan.next()) {
                String sqlTaoBang = "CREATE TABLE " + BANG_DI_CU + " ("
                        + "id INT IDENTITY(1,1) PRIMARY KEY, "
                        + "script_name NVARCHAR(255) NOT NULL UNIQUE, "
                        + "installed_on DATETIME2 NOT NULL DEFAULT GETDATE(), "
                        + "execution_time_ms BIGINT NOT NULL, "
                        + "success BIT NOT NULL DEFAULT 1"
                        + ");";
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute(sqlTaoBang);
                }
                conn.commit();
                System.out.println(" [KHỞI TẠO] Đã tạo bảng quản lý migration: " + BANG_DI_CU);
            }
        }
    }

    private static boolean isMigrationApplied(Connection conn, String scriptName) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + BANG_DI_CU + " WHERE script_name = ? AND success = 1";
        try (PreparedStatement lenhTruyVan = conn.prepareStatement(sql)) {
            lenhTruyVan.setString(1, scriptName);
            try (ResultSet ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (ketQuaTruyVan.next()) {
                    return ketQuaTruyVan.getInt(1) > 0;
                }
            }
        }
        return false;
    }

    private static void recordMigration(Connection conn, String scriptName, long duration) throws SQLException {
        String sql = "INSERT INTO " + BANG_DI_CU + " (script_name, execution_time_ms, success) VALUES (?, ?, 1)";
        try (PreparedStatement lenhTruyVan = conn.prepareStatement(sql)) {
            lenhTruyVan.setString(1, scriptName);
            lenhTruyVan.setLong(2, duration);
            lenhTruyVan.executeUpdate();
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
        try (BufferedReader boDoc = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String dongChiTiet;
            while ((dongChiTiet = boDoc.readLine()) != null) {
                sb.append(dongChiTiet).append("\n");
            }
        } catch (Exception ex) {
            return null;
        }
        return sb.toString();
    }

    /** Chay kich ban tren ket noi va giao dich cua ben goi. */
    public static void executeSqlScript(Connection conn, String sqlContent) throws SQLException {
        // GO là dấu phân tách batch của sqlcmd, không phải cú pháp T-SQL gửi qua JDBC.
        // Chỉ tách khi GO đứng riêng trên một dòng; hỗ trợ cả LF và CRLF.
        List<String> batches = SQLMayChuLoTach.split(sqlContent);
        try (Statement stmt = conn.createStatement()) {
            for (String lo : batches) {
                stmt.execute(lo);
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

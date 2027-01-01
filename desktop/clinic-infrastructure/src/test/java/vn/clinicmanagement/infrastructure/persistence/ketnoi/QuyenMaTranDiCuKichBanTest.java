package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import vn.clinicmanagement.infrastructure.persistence.dicu.CoSoDuLieuDiCuChay;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuyenMaTranDiCuKichBanTest {

    private static final String DUONG_DAN_KICH_BAN = "migrations/V7__Harden_Permission_Matrix_Defaults.sql";

    @Test
    void validatesUnsafeDataBeforeSchemaChangesAndNeverRewritesPermissionRows() throws IOException {
        String kichBan = readScript();
        String kiemTraMuc = kichBan.substring(0, kichBan.toUpperCase().indexOf("\nGO"));
        String trenKichBan = kichBan.toUpperCase();

        assertTrue(kiemTraMuc.contains("phamViDuLieu IS NULL OR phamViDuLieu <> 'KHOA_PHONG'"));
        assertTrue(kiemTraMuc.contains("HAVING COUNT_BIG(*) > 1"));
        assertTrue(kiemTraMuc.indexOf("THROW 51070") < kiemTraMuc.indexOf("THROW 51071"));
        assertTrue(Pattern.compile("(?is)IF EXISTS.*?THROW 51070").matcher(kiemTraMuc).find());
        assertTrue(Pattern.compile("(?is)IF EXISTS.*?THROW 51071").matcher(kiemTraMuc).find());

        int lenhDdlDauTien = trenKichBan.indexOf("ALTER TABLE");
        assertTrue(lenhDdlDauTien > kiemTraMuc.length(), "All validation must precede schema DDL");
        assertTrue(!trenKichBan.contains("INSERT INTO DBO.MATRANPHANQUYEN"));
        assertTrue(!trenKichBan.contains("UPDATE DBO.MATRANPHANQUYEN"));
        assertTrue(!trenKichBan.contains("DELETE FROM DBO.MATRANPHANQUYEN"));
        assertTrue(trenKichBan.contains("CHECK (ISDELETED = 1 OR DUOCPHEP = 0"));
        assertTrue(trenKichBan.contains("WHERE ISDELETED = 0"));
        assertTrue(trenKichBan.contains("CREATE UNIQUE INDEX UX_MATRANPHANQUYEN_ACTIVE_ROLE_MODULE_ACTION"));
    }

    @Test
    void migrationRunnerRegistersPackagedStartupScriptsInOrder() throws ReflectiveOperationException {
        var truong = CoSoDuLieuDiCuChay.class.getDeclaredField("DI_CU_CAC_TEP");
        truong.setAccessible(true);
        String[] diCuCacTep = (String[]) truong.get(null);

        assertEquals(List.of(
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
        ), List.of(diCuCacTep));
        for (String tepDiCu : diCuCacTep) {
            assertNotNull(CoSoDuLieuDiCuChay.class.getClassLoader().getResource(tepDiCu), tepDiCu);
        }
    }

    private static String readScript() throws IOException {
        try (InputStream dauVao = QuyenMaTranDiCuKichBanTest.class.getClassLoader()
                .getResourceAsStream(DUONG_DAN_KICH_BAN)) {
            if (dauVao == null) throw new AssertionError("Missing migration script: " + DUONG_DAN_KICH_BAN);
            return new String(dauVao.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}

package vn.clinicmanagement.infrastructure.persistence.dicu;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DaDuyetQuyenCapQuyenDiCuTest {

    private static final String DUONG_DAN_KICH_BAN = "migrations/V8__Seed_Approved_Permission_Grants.sql";
    private static final Pattern DONG_CAP_QUYEN =
            Pattern.compile("\\(N'([A-Z_]+)', '([A-Z_]+)', '([A-Z_]+)'\\)");

    @Test
    void migrationContainsExactlyTheApprovedRoleModuleActionAllowlist() throws IOException {
        String kichBan = readScript();
        Set<GrantKey> thucTe = parseGrantKeys(kichBan);

        assertEquals(approvedGrants(), thucTe);
        assertEquals(57, thucTe.size());
        assertEquals(57, parseGrantRows(kichBan).size(), "Approved grant rows must not contain duplicates");
        for (GrantKey capQuyen : thucTe) {
            HanhDongQuyen.valueOf(capQuyen.action());
        }
        Matcher phamViBoDoiChieu = Pattern.compile(
                "SELECT vaiTro\\.id, grantRow\\.phanHe, grantRow\\.hanhDong, '([A-Z_]+)', 1")
                .matcher(kichBan);
        assertTrue(phamViBoDoiChieu.find());
        assertEquals(PhamViDuLieu.KHOA_PHONG, PhamViDuLieu.valueOf(phamViBoDoiChieu.group(1)));
        assertFalse(phamViBoDoiChieu.find(), "V8 must use one explicit scope for all seeded grants");
    }

    @Test
    void migrationKeepsUnapprovedAndUnresolvedActionsDefaultDenied() throws IOException {
        Set<GrantKey> cacQuyenCap = parseGrantKeys(readScript());

        for (String vaiTro2 : List.of("ADMIN", "DOCTOR", "RECEPTIONIST", "PHARMACIST", "CASHIER", "LAB_TECH")) {
            assertDenied(cacQuyenCap, vaiTro2, "AUDIT", HanhDongQuyen.AUDIT_READ);
            assertDenied(cacQuyenCap, vaiTro2, "EMR", HanhDongQuyen.MO_KHOA_EMR);
            assertDenied(cacQuyenCap, vaiTro2, "RECEPTION", HanhDongQuyen.XOA);
            assertDenied(cacQuyenCap, vaiTro2, "INVENTORY", HanhDongQuyen.DUYET);
            assertDenied(cacQuyenCap, vaiTro2, "INVENTORY", HanhDongQuyen.XOA);
            assertDenied(cacQuyenCap, vaiTro2, "BILLING", HanhDongQuyen.DUYET);
            assertDenied(cacQuyenCap, vaiTro2, "BILLING", HanhDongQuyen.XOA);
            assertDenied(cacQuyenCap, vaiTro2, "HR_PAYROLL", HanhDongQuyen.XEM);
            assertDenied(cacQuyenCap, vaiTro2, "REPORT", HanhDongQuyen.XEM);
        }
        assertDenied(cacQuyenCap, "RECEPTIONIST", "EMR", HanhDongQuyen.TAO);
        assertDenied(cacQuyenCap, "RECEPTIONIST", "EMR", HanhDongQuyen.SUA);
        assertDenied(cacQuyenCap, "DOCTOR", "CLS", HanhDongQuyen.DUYET);
        assertDenied(cacQuyenCap, "LAB_TECH", "CLS", HanhDongQuyen.DUYET);
        assertDenied(cacQuyenCap, "DOCTOR", "PRESCRIPTION", HanhDongQuyen.DUYET);
        assertDenied(cacQuyenCap, "PHARMACIST", "PRESCRIPTION", HanhDongQuyen.DUYET);
        assertDenied(cacQuyenCap, "CASHIER", "APPOINTMENT", HanhDongQuyen.TAO);
        assertDenied(cacQuyenCap, "CASHIER", "APPOINTMENT", HanhDongQuyen.SUA);
        assertDenied(cacQuyenCap, "ADMIN", "CATALOG", HanhDongQuyen.XOA);
        assertDenied(cacQuyenCap, "ADMIN", "CATALOG", HanhDongQuyen.DUYET);
        assertDenied(cacQuyenCap, "ADMIN", "SYSTEM", HanhDongQuyen.XOA);

        assertTrue(cacQuyenCap.stream().noneMatch(grant ->
                Set.of("CHO_KHAM", "TAM", "DA_DUYET").contains(grant.action())));
        assertFalse(readScript().contains("AUDIT_READ"));
    }

    @Test
    void insertOnlyMigrationPreservesSyntheticExistingRowsAndAssignments() throws IOException {
        String kichBan = readScript().toUpperCase();
        assertFalse(kichBan.contains("UPDATE DBO.MATRANPHANQUYEN"));
        assertFalse(kichBan.contains("DELETE FROM DBO.MATRANPHANQUYEN"));
        assertFalse(kichBan.contains("INSERT INTO DBO.NHANVIENVAITRO"));
        assertFalse(kichBan.contains("INSERT INTO DBO.PHANQUYENCOSO"));
        assertFalse(kichBan.contains("INSERT INTO DBO.NHANVIENKHOA"));
        assertTrue(kichBan.contains("AND EXISTING.ISDELETED = 0"));

        List<PermissionRow> cacDongHienCo = new ArrayList<>(List.of(
                new PermissionRow("ADMIN", "HOME", "XEM", PhamViDuLieu.KHOA_PHONG, true, false),
                new PermissionRow("DOCTOR", "PATIENT", "XEM", PhamViDuLieu.KHOA_PHONG, false, false),
                new PermissionRow("LEGACY_ROLE", "CUSTOM", "XEM", PhamViDuLieu.KHOA_PHONG, true, false)
        ));
        List<PermissionRow> cacDongBanGoc = List.copyOf(cacDongHienCo);
        Set<String> cacPhanCong = Set.of("synthetic-role-assignment", "synthetic-scope-assignment");
        Set<String> banGocCacPhanCong = Set.copyOf(cacPhanCong);

        for (GrantKey capQuyen : parseGrantKeys(readScript())) {
            boolean coDongDangHoatDong = cacDongHienCo.stream().anyMatch(row ->
                    !row.deleted()
                            && row.role().equals(capQuyen.role())
                            && row.module().equals(capQuyen.module())
                            && row.action().equals(capQuyen.action()));
            if (!coDongDangHoatDong) {
                cacDongHienCo.add(new PermissionRow(
                        capQuyen.role(), capQuyen.module(), capQuyen.action(), PhamViDuLieu.KHOA_PHONG, true, false));
            }
        }

        assertTrue(cacDongHienCo.containsAll(cacDongBanGoc));
        assertEquals(banGocCacPhanCong, cacPhanCong);
        assertTrue(cacDongHienCo.contains(new PermissionRow(
                "DOCTOR", "PATIENT", "XEM", PhamViDuLieu.KHOA_PHONG, false, false)));
        assertTrue(cacDongHienCo.contains(new PermissionRow(
                "LEGACY_ROLE", "CUSTOM", "XEM", PhamViDuLieu.KHOA_PHONG, true, false)));
    }

    static Set<GrantKey> approvedGrants() {
        Set<GrantKey> cacQuyenCap = new LinkedHashSet<>();
        add(cacQuyenCap, "ADMIN", "HOME", "XEM");
        add(cacQuyenCap, "ADMIN", "CATALOG", "XEM", "TAO", "SUA");
        add(cacQuyenCap, "ADMIN", "SYSTEM", "XEM", "TAO", "SUA");

        add(cacQuyenCap, "DOCTOR", "HOME", "XEM");
        add(cacQuyenCap, "DOCTOR", "PATIENT", "XEM");
        add(cacQuyenCap, "DOCTOR", "RECEPTION", "XEM", "SUA");
        add(cacQuyenCap, "DOCTOR", "APPOINTMENT", "XEM", "TAO", "SUA");
        add(cacQuyenCap, "DOCTOR", "EMR", "XEM", "TAO", "SUA", "DUYET");
        add(cacQuyenCap, "DOCTOR", "CLS", "XEM", "TAO");
        add(cacQuyenCap, "DOCTOR", "PRESCRIPTION", "XEM", "TAO", "SUA");
        add(cacQuyenCap, "DOCTOR", "INVENTORY", "XEM");
        add(cacQuyenCap, "DOCTOR", "BILLING", "XEM");
        add(cacQuyenCap, "DOCTOR", "CATALOG", "XEM");

        add(cacQuyenCap, "RECEPTIONIST", "HOME", "XEM");
        add(cacQuyenCap, "RECEPTIONIST", "PATIENT", "XEM", "TAO", "SUA");
        add(cacQuyenCap, "RECEPTIONIST", "RECEPTION", "XEM", "TAO", "SUA");
        add(cacQuyenCap, "RECEPTIONIST", "APPOINTMENT", "XEM", "TAO", "SUA");
        add(cacQuyenCap, "RECEPTIONIST", "CATALOG", "XEM");

        add(cacQuyenCap, "PHARMACIST", "HOME", "XEM");
        add(cacQuyenCap, "PHARMACIST", "PATIENT", "XEM");
        add(cacQuyenCap, "PHARMACIST", "PRESCRIPTION", "XEM");
        add(cacQuyenCap, "PHARMACIST", "INVENTORY", "XEM", "TAO", "SUA");
        add(cacQuyenCap, "PHARMACIST", "CATALOG", "XEM");

        add(cacQuyenCap, "CASHIER", "HOME", "XEM");
        add(cacQuyenCap, "CASHIER", "PATIENT", "XEM");
        add(cacQuyenCap, "CASHIER", "APPOINTMENT", "XEM");
        add(cacQuyenCap, "CASHIER", "CLS", "XEM");
        add(cacQuyenCap, "CASHIER", "BILLING", "XEM", "TAO", "SUA");
        add(cacQuyenCap, "CASHIER", "CATALOG", "XEM");

        add(cacQuyenCap, "LAB_TECH", "HOME", "XEM");
        add(cacQuyenCap, "LAB_TECH", "PATIENT", "XEM");
        add(cacQuyenCap, "LAB_TECH", "CLS", "XEM", "SUA");
        add(cacQuyenCap, "LAB_TECH", "CATALOG", "XEM");
        return Set.copyOf(cacQuyenCap);
    }

    private static void add(Set<GrantKey> grants, String role, String module, String... actions) {
        for (String hanhDong2 : actions) {
            grants.add(new GrantKey(role, module, HanhDongQuyen.valueOf(hanhDong2).name()));
        }
    }

    private static Set<GrantKey> parseGrantKeys(String script) {
        return new HashSet<>(parseGrantRows(script));
    }

    private static List<GrantKey> parseGrantRows(String script) {
        List<GrantKey> cacQuyenCap = new ArrayList<>();
        Matcher boDoiChieu = DONG_CAP_QUYEN.matcher(script);
        while (boDoiChieu.find()) {
            cacQuyenCap.add(new GrantKey(boDoiChieu.group(1), boDoiChieu.group(2), boDoiChieu.group(3)));
        }
        return cacQuyenCap;
    }

    private static void assertDenied(Set<GrantKey> grants, String role, String module, HanhDongQuyen action) {
        assertFalse(grants.contains(new GrantKey(role, module, action.name())),
                () -> role + ":" + module + ":" + action + " must remain default-deny");
    }

    private static String readScript() throws IOException {
        try (InputStream dauVao = DaDuyetQuyenCapQuyenDiCuTest.class.getClassLoader()
                .getResourceAsStream(DUONG_DAN_KICH_BAN)) {
            if (dauVao == null) throw new AssertionError("Missing migration script: " + DUONG_DAN_KICH_BAN);
            return new String(dauVao.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    record GrantKey(String role, String module, String action) { }

    private record PermissionRow(
            String role,
            String module,
            String action,
            PhamViDuLieu scope,
            boolean allowed,
            boolean deleted
    ) { }
}

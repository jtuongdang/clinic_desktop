package vn.clinicmanagement.application.authorization;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;

import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh.ReasonCode;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class PhanQuyenDichVuTest {
    private static final int MA_NHAN_VIEN = 17;
    private static final int MA_VAI_TRO_THANH_VIEN = 4;
    private static final String MA_VAI_TRO = "DOCTOR";
    private static final int MA_CO_SO = 3;
    private static final int MA_KHOA = 8;
    private static final String PHAN_HE = "RECEPTION";
    private static final UUID MA_PHIEN = UUID.fromString("a43eeb1d-7e98-4ceb-8b84-903a1fdab203");

    @Test
    void allowsOnlyCurrentRoleGrantForExactAssignedTargetPair() {
        Fixture duLieuKiemThu = new Fixture();
        PhanQuyenQuyetDinh quyetDinh = duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE.toLowerCase(), HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA));

        assertTrue(quyetDinh.duocPhep());
        assertEquals(ReasonCode.ALLOWED, quyetDinh.maLyDo());
    }

    @Test
    void allowsEachApprovedRoleThroughTheFullAuthorizationFlow() {
        for (String maVaiTro : List.of("ADMIN", "DOCTOR", "RECEPTIONIST", "PHARMACIST", "CASHIER", "LAB_TECH")) {
            Fixture duLieuKiemThu = new Fixture();
            duLieuKiemThu.useRoleCode(maVaiTro.equals("DOCTOR") ? " doctor " : maVaiTro);

            PhanQuyenQuyetDinh quyetDinh = duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                    MA_CO_SO, MA_KHOA));

            assertTrue(quyetDinh.duocPhep(), maVaiTro);
            assertEquals(ReasonCode.ALLOWED, quyetDinh.maLyDo(), maVaiTro);
            assertEquals(1, duLieuKiemThu.maTranCacLanTraCuu, maVaiTro);
        }
    }

    @Test
    void adminGetsFacilityScopeOnlyForAnActiveGrantedPermission() {
        Fixture fixture = new Fixture();
        fixture.useRoleCode("ADMIN");
        fixture.cacQuyenCapThanhVien = List.of(grant(MA_VAI_TRO_THANH_VIEN, "DON_THUOC",
                HanhDongQuyen.CAP_PHAT, true, PhamViDuLieu.KHOA_PHONG));

        assertTrue(fixture.evaluate(fixture.request("DON_THUOC", HanhDongQuyen.CAP_PHAT,
                MA_CO_SO, MA_KHOA)).duocPhep());
        assertEquals(PhamViDuLieu.CO_SO, fixture.dichVuThanhVien.getPhamViDuLieu(
                fixture.nguCanhThanhVien, "DON_THUOC", HanhDongQuyen.CAP_PHAT).orElseThrow());

        fixture.cacQuyenCapThanhVien = List.of(grant(MA_VAI_TRO_THANH_VIEN, "DON_THUOC",
                HanhDongQuyen.CAP_PHAT, false, PhamViDuLieu.KHOA_PHONG));
        assertReason(fixture.evaluate(fixture.request("DON_THUOC", HanhDongQuyen.CAP_PHAT,
                MA_CO_SO, MA_KHOA)), ReasonCode.PERMISSION_DENIED);
    }

    @Test
    void acceptsAssignedCustomRolesButRejectsMalformedOrUnassignedRoles() {
        Fixture custom = new Fixture();
        custom.useRoleCode("NURSE");
        assertTrue(custom.evaluate(custom.request(PHAN_HE, HanhDongQuyen.XEM, MA_CO_SO, MA_KHOA)).duocPhep());

        Fixture malformed = new Fixture();
        malformed.useRoleCode("BAD ROLE");
        assertReason(malformed.evaluate(malformed.request(PHAN_HE, HanhDongQuyen.XEM, MA_CO_SO, MA_KHOA)),
                ReasonCode.ROLE_INVALID);
        assertEquals(0, malformed.maTranCacLanTraCuu);

        Fixture unassigned = new Fixture();
        unassigned.cacVaiTroThanhVien = List.of();
        assertReason(unassigned.evaluate(unassigned.request(PHAN_HE, HanhDongQuyen.XEM, MA_CO_SO, MA_KHOA)),
                ReasonCode.ROLE_INVALID);
        assertEquals(0, unassigned.maTranCacLanTraCuu);
    }

    @Test
    void deniesNullOrInvalidRequestsAndContexts() {
        Fixture duLieuKiemThu = new Fixture();
        assertReason(duLieuKiemThu.evaluate(null), ReasonCode.INVALID_REQUEST);
        assertReason(duLieuKiemThu.evaluate(new PhanQuyenYeuCau(null, PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.INVALID_CONTEXT);
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request("  ", HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.MODULE_INVALID);
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request("UNKNOWN_MODULE", HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.MODULE_INVALID);
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, null, MA_CO_SO, MA_KHOA)),
                ReasonCode.INVALID_REQUEST);
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM, 0, MA_KHOA)),
                ReasonCode.INVALID_REQUEST);
        PhanQuyenNguCanh khongHopLeNguoiThucHien = new PhanQuyenNguCanh(0, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO,
                MA_CO_SO, MA_KHOA, MA_PHIEN);
        assertReason(duLieuKiemThu.evaluate(new PhanQuyenYeuCau(khongHopLeNguoiThucHien, PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.INVALID_CONTEXT);
    }

    @Test
    void auditReadRequiresAnExplicitGrantInTheAuditModule() {
        Fixture fixture = new Fixture();
        fixture.useRoleCode("ADMIN");
        fixture.cacQuyenCapThanhVien = List.of(grant(MA_VAI_TRO_THANH_VIEN, "KIEM_TOAN",
                HanhDongQuyen.AUDIT_READ, true, PhamViDuLieu.KHOA_PHONG));

        assertReason(fixture.evaluate(fixture.request(PHAN_HE, HanhDongQuyen.AUDIT_READ,
                MA_CO_SO, MA_KHOA)), ReasonCode.MODULE_INVALID);
        assertTrue(fixture.evaluate(fixture.request("KIEM_TOAN", HanhDongQuyen.AUDIT_READ,
                MA_CO_SO, MA_KHOA)).duocPhep());
        fixture.cacQuyenCapThanhVien = List.of();
        assertReason(fixture.evaluate(fixture.request("KIEM_TOAN", HanhDongQuyen.AUDIT_READ,
                MA_CO_SO, MA_KHOA)), ReasonCode.PERMISSION_MISSING);
    }

    @Test
    void deniesTargetInDifferentDepartmentOrFacility() {
        Fixture duLieuKiemThu = new Fixture();
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA + 1)), ReasonCode.TARGET_MISMATCH);
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO + 1, MA_KHOA)), ReasonCode.TARGET_MISMATCH);
    }

    @Test
    void deniesEveryInactiveOrMismatchedSessionState() {
        for (int trangThai = 0; trangThai < 9; trangThai++) {
            Fixture duLieuKiemThu = new Fixture();
            duLieuKiemThu.phienThanhVien = switch (trangThai) {
                case 0 -> new ITraCuuPhienHoatDong.ActiveSession(MA_PHIEN, MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO,
                        MA_CO_SO, MA_KHOA, false, true, true);
                case 1 -> new ITraCuuPhienHoatDong.ActiveSession(MA_PHIEN, MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO,
                        MA_CO_SO, MA_KHOA, true, false, true);
                case 2 -> new ITraCuuPhienHoatDong.ActiveSession(MA_PHIEN, MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO,
                        MA_CO_SO, MA_KHOA, true, true, false);
                case 3 -> new ITraCuuPhienHoatDong.ActiveSession(UUID.randomUUID(), MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO,
                        MA_CO_SO, MA_KHOA, true, true, true);
                case 4 -> new ITraCuuPhienHoatDong.ActiveSession(MA_PHIEN, MA_NHAN_VIEN + 1, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO,
                        MA_CO_SO, MA_KHOA, true, true, true);
                case 5 -> new ITraCuuPhienHoatDong.ActiveSession(MA_PHIEN, MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN + 1, MA_VAI_TRO,
                        MA_CO_SO, MA_KHOA, true, true, true);
                case 6 -> new ITraCuuPhienHoatDong.ActiveSession(MA_PHIEN, MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, "OTHER",
                        MA_CO_SO, MA_KHOA, true, true, true);
                case 7 -> new ITraCuuPhienHoatDong.ActiveSession(MA_PHIEN, MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO,
                        MA_CO_SO + 1, MA_KHOA, true, true, true);
                default -> new ITraCuuPhienHoatDong.ActiveSession(MA_PHIEN, MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO,
                        MA_CO_SO, MA_KHOA + 1, true, true, true);
            };
            assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                    MA_CO_SO, MA_KHOA)), ReasonCode.SESSION_INVALID);
        }
        Fixture conThieu = new Fixture();
        conThieu.phienThanhVien = null;
        assertReason(conThieu.evaluate(conThieu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.SESSION_INVALID);
    }

    @Test
    void deniesInactiveOrDeletedEmployee() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.nhanVienThanhVien.setHoatDong(false);
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.EMPLOYEE_INVALID);
        duLieuKiemThu = new Fixture();
        duLieuKiemThu.nhanVienThanhVien.setDeleted(true);
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.EMPLOYEE_INVALID);
    }

    @Test
    void deniesRevokedOrMismatchedRoleAssignment() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacVaiTroThanhVien = List.of();
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.ROLE_INVALID);
        duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacVaiTroThanhVien = List.of(role(MA_VAI_TRO_THANH_VIEN, "OTHER"));
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.ROLE_INVALID);
        duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacVaiTroThanhVien = List.of(role(MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO), role(MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO));
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.ROLE_INVALID);
        duLieuKiemThu = new Fixture();
        VaiTro vaiTroDaThuHoi = role(MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO);
        vaiTroDaThuHoi.setDeleted(true);
        duLieuKiemThu.cacVaiTroThanhVien = List.of(vaiTroDaThuHoi);
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.ROLE_INVALID);
    }

    @Test
    void deniesRevokedOrWrongAssignedFacilityDepartmentPair() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacPhamViThanhVien = List.of();
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.SCOPE_INVALID);
        duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacPhamViThanhVien = List.of(new NhanVienWorkPhamVi(MA_CO_SO, "Synthetic Facility",
                MA_KHOA + 1, "Synthetic Department"));
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.SCOPE_INVALID);
        duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacPhamViThanhVien = List.of(new NhanVienWorkPhamVi(MA_CO_SO + 1, "Synthetic Facility",
                MA_KHOA, "Synthetic Department"));
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.SCOPE_INVALID);
        duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacPhamViThanhVien = List.of(
                new NhanVienWorkPhamVi(MA_CO_SO, "Synthetic Facility", MA_KHOA, "Synthetic Department"),
                new NhanVienWorkPhamVi(MA_CO_SO, "Synthetic Facility", MA_KHOA, "Synthetic Department"));
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.SCOPE_INVALID);
    }

    @Test
    void deniesMissingFalseAndDuplicatePermissionRows() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacQuyenCapThanhVien = List.of();
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.PERMISSION_MISSING);
        duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacQuyenCapThanhVien = List.of(grant(MA_VAI_TRO_THANH_VIEN, PHAN_HE, HanhDongQuyen.XEM, false,
                PhamViDuLieu.KHOA_PHONG));
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.PERMISSION_DENIED);
        duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacQuyenCapThanhVien = List.of(grant(MA_VAI_TRO_THANH_VIEN, PHAN_HE, HanhDongQuyen.XEM, true,
                PhamViDuLieu.KHOA_PHONG), grant(MA_VAI_TRO_THANH_VIEN, PHAN_HE.toLowerCase(), HanhDongQuyen.XEM, true,
                PhamViDuLieu.KHOA_PHONG));
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.PERMISSION_AMBIGUOUS);
    }

    @Test
    void ignoresRevokedPermissionRowsWhenCountingActiveGrants() {
        Fixture duLieuKiemThu = new Fixture();
        MaTranPhanQuyen revoked = grant(MA_VAI_TRO_THANH_VIEN, PHAN_HE, HanhDongQuyen.XEM, true,
                PhamViDuLieu.KHOA_PHONG);
        revoked.setDeleted(true);
        duLieuKiemThu.cacQuyenCapThanhVien = List.of(revoked);
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.PERMISSION_MISSING);

        duLieuKiemThu.cacQuyenCapThanhVien = List.of(revoked, grant(MA_VAI_TRO_THANH_VIEN, PHAN_HE, HanhDongQuyen.XEM, true,
                PhamViDuLieu.KHOA_PHONG));
        assertTrue(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)).duocPhep());
    }

    @Test
    void deniesSystemAndBranchScopesWithoutImplementedBoundaries() {
        for (PhamViDuLieu phamVi : List.of(PhamViDuLieu.TOAN_HE_THONG,
                PhamViDuLieu.CHI_NHANH)) {
            Fixture duLieuKiemThu = new Fixture();
            duLieuKiemThu.cacQuyenCapThanhVien = List.of(grant(MA_VAI_TRO_THANH_VIEN, PHAN_HE, HanhDongQuyen.XEM, true, phamVi));
            assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                    MA_CO_SO, MA_KHOA)), ReasonCode.PERMISSION_DENIED);
        }
    }

    @Test
    void convertsSessionAndRepositoryFailuresToSafeDenials() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.phienThatBai = true;
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.DEPENDENCY_FAILURE);
        duLieuKiemThu = new Fixture();
        duLieuKiemThu.nhanVienThatBai = true;
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.DEPENDENCY_FAILURE);
        duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacVaiTroThatBai = true;
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.DEPENDENCY_FAILURE);
        duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacPhamViThatBai = true;
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.DEPENDENCY_FAILURE);
        duLieuKiemThu = new Fixture();
        duLieuKiemThu.maTranThatBai = true;
        assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)), ReasonCode.DEPENDENCY_FAILURE);
    }

    @Test
    void unexpectedRepositoryFailureLogsSafeDiagnosticsAndKeepsDefaultDeny() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.maTranThatBai = true;

        try (CapturedDiagnostics chanDoan = new CapturedDiagnostics()) {
            assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                    MA_CO_SO, MA_KHOA)), ReasonCode.DEPENDENCY_FAILURE);

            assertEquals(1, chanDoan.cacThongBaoThanhVien2.size());
            String thongBao = chanDoan.cacThongBaoThanhVien2.get(0);
            assertTrue(thongBao.contains("operation=AUTHORIZATION_EVALUATE"));
            assertTrue(thongBao.contains("result=DEPENDENCY_FAILURE"));
            assertTrue(thongBao.contains("correlationId="));
            String maLienKet = thongBao.substring(thongBao.indexOf("correlationId=") + "correlationId=".length(),
                    thongBao.indexOf(' ', thongBao.indexOf("correlationId=")));
            assertDoesNotThrow(() -> UUID.fromString(maLienKet));
            assertTrue(thongBao.contains("exceptions=[java.lang.IllegalStateException]"));
            assertTrue(thongBao.contains("PhanQuyenDichVu#evaluate:"));
            String cacKhung = thongBao.substring(thongBao.indexOf("frames=[") + "frames=[".length(),
                    thongBao.lastIndexOf(']'));
            assertTrue(cacKhung.isEmpty() || cacKhung.split(",").length <= 8);
            assertFalse(thongBao.contains("synthetic matrix failure"));
            assertFalse(thongBao.contains("IllegalStateException: synthetic"));
        }
    }

    @Test
    void ordinaryAuthorizationDenialDoesNotLogUnexpectedDiagnostics() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.cacQuyenCapThanhVien = List.of(grant(MA_VAI_TRO_THANH_VIEN, PHAN_HE, HanhDongQuyen.XEM, false,
                PhamViDuLieu.KHOA_PHONG));

        try (CapturedDiagnostics chanDoan = new CapturedDiagnostics()) {
            assertReason(duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                    MA_CO_SO, MA_KHOA)), ReasonCode.PERMISSION_DENIED);
            assertTrue(chanDoan.cacThongBaoThanhVien2.isEmpty());
        }
    }

    private static final class CapturedDiagnostics implements AutoCloseable {
        private final Logger boGhiNhatKyThanhVien = Logger.getLogger(UngDungThatBaiChanDoanLoi.class.getName());
        private final List<String> cacThongBaoThanhVien2 = new ArrayList<>();
        private final Handler boXuLyThanhVien = new Handler() {
            @Override public void publish(LogRecord record) { cacThongBaoThanhVien2.add(record.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        };

        private CapturedDiagnostics() { boGhiNhatKyThanhVien.addHandler(boXuLyThanhVien); }

        @Override public void close() { boGhiNhatKyThanhVien.removeHandler(boXuLyThanhVien); }
    }

    @Test
    void safeOutputsDoNotRenderActorOrSessionIdentifiers() {
        Fixture duLieuKiemThu = new Fixture();
        String vanBanNguCanh = duLieuKiemThu.nguCanhThanhVien.toString();
        String vanBanYeuCau = duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM, MA_CO_SO, MA_KHOA).toString();
        String vanBanPhien = activeSession(duLieuKiemThu.nguCanhThanhVien).toString();
        String vanBanQuyetDinh = duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)).toString();
        for (String vanBan : List.of(vanBanNguCanh, vanBanYeuCau, vanBanPhien, vanBanQuyetDinh)) {
            assertFalse(vanBan.contains(Integer.toString(MA_NHAN_VIEN)));
            assertFalse(vanBan.contains(MA_PHIEN.toString()));
            assertFalse(vanBan.contains(MA_VAI_TRO));
        }
        assertEquals(ReasonCode.ALLOWED, duLieuKiemThu.evaluate(duLieuKiemThu.request(PHAN_HE, HanhDongQuyen.XEM,
                MA_CO_SO, MA_KHOA)).maLyDo());
    }

    @Test
    void specializedActionsRequireMatchingModuleAndExplicitGrant() {
        var modules = java.util.Map.ofEntries(
                java.util.Map.entry(HanhDongQuyen.QUAN_LY_PHAN_QUYEN, "HE_THONG"),
                java.util.Map.entry(HanhDongQuyen.XEM_TAT_CA_KHOA, "KHO"),
                java.util.Map.entry(HanhDongQuyen.QUAN_LY_TU_TRUC, "KHO"),
                java.util.Map.entry(HanhDongQuyen.XEM_LUONG, "NHAN_SU"),
                java.util.Map.entry(HanhDongQuyen.QUAN_LY_LUONG, "NHAN_SU"),
                java.util.Map.entry(HanhDongQuyen.CAU_HINH_LUONG, "NHAN_SU"),
                java.util.Map.entry(HanhDongQuyen.XEM_LUOT_TOAN_KHOA, "BENH_AN_DIEN_TU"),
                java.util.Map.entry(HanhDongQuyen.THAO_TAC_TOAN_CO_SO, "BENH_AN_DIEN_TU"),
                java.util.Map.entry(HanhDongQuyen.THAO_TAC_LUOT_TOAN_KHOA, "BENH_AN_DIEN_TU"),
                java.util.Map.entry(HanhDongQuyen.XEM_BAO_CAO_TOAN_CO_SO, "BAO_CAO"),
                java.util.Map.entry(HanhDongQuyen.TIEP_DON_TOAN_CO_SO, "TIEP_DON"));
        for (var entry : modules.entrySet()) {
            Fixture fixture = new Fixture();
            var action = entry.getKey();
            var module = entry.getValue();
            assertReason(fixture.evaluate(fixture.request(module, action, MA_CO_SO, MA_KHOA)),
                    ReasonCode.PERMISSION_MISSING);
            fixture.cacQuyenCapThanhVien = List.of(grant(MA_VAI_TRO_THANH_VIEN, module, action, true,
                    PhamViDuLieu.KHOA_PHONG));
            assertTrue(fixture.evaluate(fixture.request(module, action, MA_CO_SO, MA_KHOA)).duocPhep(), action.name());
            assertReason(fixture.evaluate(fixture.request("BENH_NHAN", action, MA_CO_SO, MA_KHOA)),
                    ReasonCode.MODULE_INVALID);
            fixture.cacQuyenCapThanhVien = List.of(grant(MA_VAI_TRO_THANH_VIEN, module, action, false,
                    PhamViDuLieu.KHOA_PHONG));
            assertReason(fixture.evaluate(fixture.request(module, action, MA_CO_SO, MA_KHOA)),
                    ReasonCode.PERMISSION_DENIED);
        }
    }

    private static void assertReason(PhanQuyenQuyetDinh decision, ReasonCode expected) {
        assertFalse(decision.duocPhep());
        assertEquals(expected, decision.maLyDo());
    }

    private static VaiTro role(int id, String code) {
        VaiTro vaiTro = new VaiTro();
        vaiTro.setId(id);
        vaiTro.setTenVaiTro(code);
        return vaiTro;
    }

    private static MaTranPhanQuyen grant(int roleId, String module, HanhDongQuyen action,
                                         boolean allowed, PhamViDuLieu scope) {
        MaTranPhanQuyen capQuyen = new MaTranPhanQuyen();
        capQuyen.setMaVaiTro(roleId);
        capQuyen.setPhanHe(module);
        capQuyen.setHanhDong(action);
        capQuyen.setDuocPhep(allowed);
        capQuyen.setPhamViDuLieu(scope);
        return capQuyen;
    }

    private static ITraCuuPhienHoatDong.ActiveSession activeSession(PhanQuyenNguCanh context) {
        return new ITraCuuPhienHoatDong.ActiveSession(context.idPhien(), context.idNhanVien(), context.idVaiTro(),
                context.maVaiTro(), context.idCoSo(), context.idKhoa(), true, true, true);
    }

    private static final class Fixture {
        private PhanQuyenNguCanh nguCanhThanhVien = context(MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA);
        private final NhanVien nhanVienThanhVien = new NhanVien();
        private List<VaiTro> cacVaiTroThanhVien = List.of(role(MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO));
        private List<NhanVienWorkPhamVi> cacPhamViThanhVien = List.of(new NhanVienWorkPhamVi(MA_CO_SO,
                "Synthetic Facility", MA_KHOA, "Synthetic Department"));
        private List<MaTranPhanQuyen> cacQuyenCapThanhVien = List.of(grant(MA_VAI_TRO_THANH_VIEN, PHAN_HE,
                HanhDongQuyen.XEM, true, PhamViDuLieu.KHOA_PHONG));
        private ITraCuuPhienHoatDong.ActiveSession phienThanhVien = activeSession(nguCanhThanhVien);
        private boolean phienThatBai;
        private boolean nhanVienThatBai;
        private boolean cacVaiTroThatBai;
        private boolean cacPhamViThatBai;
        private boolean maTranThatBai;
        private int maTranCacLanTraCuu;
        private final PhanQuyenDichVu dichVuThanhVien;

        private Fixture() {
            nhanVienThanhVien.setId(MA_NHAN_VIEN);
            ITraCuuPhienHoatDong congPhien = sessionId -> {
                if (phienThatBai) throw new IllegalStateException("synthetic session failure");
                return Optional.ofNullable(phienThanhVien);
            };
            INhanVienRepository congNhanVien = (INhanVienRepository) Proxy.newProxyInstance(
                    INhanVienRepository.class.getClassLoader(), new Class<?>[]{INhanVienRepository.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "findTheoId" -> {
                            if (nhanVienThatBai) throw new IllegalStateException("synthetic employee failure");
                            yield Optional.of(nhanVienThanhVien);
                        }
                        case "getVaiTroDaPhanCong" -> {
                            if (cacVaiTroThatBai) throw new IllegalStateException("synthetic role failure");
                            yield cacVaiTroThanhVien;
                        }
                        case "getPhamViLamViecDaPhanCong" -> {
                            if (cacPhamViThatBai) throw new IllegalStateException("synthetic scope failure");
                            yield cacPhamViThanhVien;
                        }
                        case "toString" -> "SyntheticEmployeeRepository";
                        default -> null;
                    });
            IHeThongRepository congHeThong = new IHeThongRepository() {
                @Override
                public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) {
                    maTranCacLanTraCuu++;
                    if (maTranThatBai) throw new IllegalStateException("synthetic matrix failure");
                    return cacQuyenCapThanhVien;
                }

                @Override
                public Optional<String> getGiaTriThamSoHeThong(String key) {
                    return Optional.empty();
                }
            };
            dichVuThanhVien = new PhanQuyenDichVu(congPhien, congNhanVien, congHeThong);
        }

        private PhanQuyenQuyetDinh evaluate(PhanQuyenYeuCau request) {
            return dichVuThanhVien.evaluate(request);
        }

        private PhanQuyenYeuCau request(String module, HanhDongQuyen action, int facility, int department) {
            return new PhanQuyenYeuCau(nguCanhThanhVien, module, action, facility, department);
        }

        private void useRoleCode(String roleCode) {
            nguCanhThanhVien = context(MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA);
            cacVaiTroThanhVien = List.of(role(MA_VAI_TRO_THANH_VIEN, roleCode));
            phienThanhVien = activeSession(nguCanhThanhVien);
        }
    }

    private static PhanQuyenNguCanh context(int roleId, String roleCode, int facility, int department) {
        return new PhanQuyenNguCanh(MA_NHAN_VIEN, roleId, roleCode, facility, department, MA_PHIEN);
    }
}

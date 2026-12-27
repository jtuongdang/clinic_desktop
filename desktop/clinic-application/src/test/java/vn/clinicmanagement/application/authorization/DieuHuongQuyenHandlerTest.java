package vn.clinicmanagement.application.authorization;

import vn.clinicmanagement.application.authorization.navigation.DieuHuongQuyenHandler;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.MaPhanHeQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class DieuHuongQuyenHandlerTest {
    private static final int MA_VAI_TRO_THANH_VIEN = 17;

    @Test
    void returnsApprovedXemModulesForEveryRole() {
        assertAdminModules("TRANG_CHU", "BENH_NHAN", "TIEP_DON", "LICH_HEN", "BENH_AN_DIEN_TU",
                "CAN_LAM_SANG", "DON_THUOC", "KHO", "VIEN_PHI", "DANH_MUC", "HE_THONG",
                "BAO_CAO", "NHAN_SU", "TIEN_SU_BENH", "KIEM_TOAN");
        assertModules(" doctor ", "HOME", "PATIENT", "RECEPTION", "APPOINTMENT", "EMR",
                "CLS", "PRESCRIPTION", "INVENTORY", "BILLING", "CATALOG");
        assertModules("RECEPTIONIST", "HOME", "PATIENT", "RECEPTION", "APPOINTMENT", "CATALOG");
        assertModules("PHARMACIST", "HOME", "PATIENT", "PRESCRIPTION", "INVENTORY", "CATALOG");
        assertModules("CASHIER", "HOME", "PATIENT", "APPOINTMENT", "CLS", "BILLING", "CATALOG");
        assertModules("LAB_TECH", "HOME", "PATIENT", "CLS", "CATALOG");
    }

    @Test
    void rejectsMissingOrUnknownRoleWithoutLoadingPermissions() {
        int[] cacLanTraCuu = {0};
        IHeThongRepository khoLuuTru = new IHeThongRepository() {
            @Override public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) {
                cacLanTraCuu[0]++;
                return null;
            }
            @Override public java.util.Optional<String> getGiaTriThamSoHeThong(String key) {
                return java.util.Optional.empty();
            }
        };
        DieuHuongQuyenHandler boXuLy = new DieuHuongQuyenHandler(khoLuuTru);

        assertTrue(boXuLy.handle(0, "ADMIN").isFailure());
        assertTrue(boXuLy.handle(MA_VAI_TRO_THANH_VIEN, null).isFailure());
        assertTrue(boXuLy.handle(MA_VAI_TRO_THANH_VIEN, "Quản trị viên toàn hệ thống").isFailure());
        assertTrue(boXuLy.handle(MA_VAI_TRO_THANH_VIEN, "UNKNOWN").isFailure());
        assertTrue(boXuLy.handle(MA_VAI_TRO_THANH_VIEN, "RECEPTION").isFailure());
        assertTrue(boXuLy.handle(MA_VAI_TRO_THANH_VIEN, "NURSE").isFailure());
        assertTrue(boXuLy.handle(MA_VAI_TRO_THANH_VIEN, "HEAD_DOCTOR").isFailure());
        assertTrue(boXuLy.handle(MA_VAI_TRO_THANH_VIEN, "CLINICIAN").isFailure());
        assertEquals(5, cacLanTraCuu[0]); // Valid custom codes must still query the matrix and default to deny.
    }

    @Test
    void failsClosedForMissingUnknownInactiveDeniedOrOutOfScopeGrants() {
        assertTrue(new DieuHuongQuyenHandler(repository(List.of()))
                .handle(MA_VAI_TRO_THANH_VIEN, "DOCTOR").isFailure());
        assertTrue(new DieuHuongQuyenHandler(repository(List.of(
                permission(MA_VAI_TRO_THANH_VIEN, "LEGACY_MODULE", HanhDongQuyen.XEM, true, PhamViDuLieu.KHOA_PHONG, false))))
                .handle(MA_VAI_TRO_THANH_VIEN, "DOCTOR").isFailure());

        List<MaTranPhanQuyen> cacDong = new ArrayList<>(List.of(
                permission(MA_VAI_TRO_THANH_VIEN, "HOME", HanhDongQuyen.XEM, true, PhamViDuLieu.KHOA_PHONG, false),
                permission(MA_VAI_TRO_THANH_VIEN, "CATALOG", HanhDongQuyen.XEM, false, PhamViDuLieu.KHOA_PHONG, false),
                permission(MA_VAI_TRO_THANH_VIEN, "SYSTEM", HanhDongQuyen.XEM, true, PhamViDuLieu.TOAN_HE_THONG, false),
                permission(MA_VAI_TRO_THANH_VIEN, "RECEPTION", HanhDongQuyen.XEM, true, PhamViDuLieu.KHOA_PHONG, true),
                permission(MA_VAI_TRO_THANH_VIEN, "BILLING", HanhDongQuyen.TAO, true, PhamViDuLieu.KHOA_PHONG, false)));

        KetQua<Set<String>> ketQua = new DieuHuongQuyenHandler(repository(cacDong)).handle(MA_VAI_TRO_THANH_VIEN, "DOCTOR");
        assertTrue(ketQua.isSuccess());
        assertEquals(Set.of("TRANG_CHU"), ketQua.valueOrThrow());
    }

    @Test
    void failsClosedForRepositoryErrorsNullDataAndAmbiguousRows() {
        IHeThongRepository dangLoiKhoLuuTru = new IHeThongRepository() {
            @Override public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) {
                throw new IllegalStateException("synthetic repository failure");
            }
            @Override public java.util.Optional<String> getGiaTriThamSoHeThong(String key) {
                return java.util.Optional.empty();
            }
        };
        assertTrue(new DieuHuongQuyenHandler(dangLoiKhoLuuTru).handle(MA_VAI_TRO_THANH_VIEN, "DOCTOR").isFailure());
        assertTrue(new DieuHuongQuyenHandler(repository(null)).handle(MA_VAI_TRO_THANH_VIEN, "DOCTOR").isFailure());

        List<MaTranPhanQuyen> cacDongTrung = List.of(
                permission(MA_VAI_TRO_THANH_VIEN, "HOME", HanhDongQuyen.XEM, true, PhamViDuLieu.KHOA_PHONG, false),
                permission(MA_VAI_TRO_THANH_VIEN, "HOME", HanhDongQuyen.XEM, false, PhamViDuLieu.KHOA_PHONG, false));
        KetQua<Set<String>> ketQua = new DieuHuongQuyenHandler(repository(cacDongTrung))
                .handle(MA_VAI_TRO_THANH_VIEN, "DOCTOR");
        assertTrue(ketQua.isFailure());
    }

    @Test
    void unexpectedRepositoryFailureLogsSafeDiagnosticsAndPreservesFailureResult() {
        IHeThongRepository dangLoiKhoLuuTru = new IHeThongRepository() {
            @Override public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) {
                throw new IllegalStateException("synthetic navigation repository failure");
            }
            @Override public java.util.Optional<String> getGiaTriThamSoHeThong(String key) {
                return java.util.Optional.empty();
            }
        };

        try (CapturedDiagnostics chanDoan = new CapturedDiagnostics()) {
            KetQua<Set<String>> ketQua = new DieuHuongQuyenHandler(dangLoiKhoLuuTru)
                    .handle(MA_VAI_TRO_THANH_VIEN, "DOCTOR");

            assertTrue(ketQua.isFailure());
            assertEquals("NAVIGATION_PERMISSIONS_UNAVAILABLE", ketQua.getError().orElseThrow().ma());
            assertEquals("Không thể tải quyền điều hướng.", ketQua.getError().orElseThrow().thongDiep());
            assertEquals(1, chanDoan.cacThongBaoThanhVien2.size());
            String thongBao = chanDoan.cacThongBaoThanhVien2.get(0);
            assertTrue(thongBao.contains("operation=NAVIGATION_LOAD_PERMISSIONS"));
            assertTrue(thongBao.contains("result=NAVIGATION_PERMISSIONS_UNAVAILABLE"));
            assertTrue(thongBao.contains("correlationId="));
            String maLienKet = thongBao.substring(thongBao.indexOf("correlationId=") + "correlationId=".length(),
                    thongBao.indexOf(' ', thongBao.indexOf("correlationId=")));
            assertDoesNotThrow(() -> UUID.fromString(maLienKet));
            assertTrue(thongBao.contains("exceptions=[java.lang.IllegalStateException]"));
            assertTrue(thongBao.contains("DieuHuongQuyenHandler#handle:"));
            String cacKhung = thongBao.substring(thongBao.indexOf("frames=[") + "frames=[".length(),
                    thongBao.lastIndexOf(']'));
            assertTrue(cacKhung.isEmpty() || cacKhung.split(",").length <= 8);
            assertFalse(thongBao.contains("synthetic navigation repository failure"));
            assertFalse(thongBao.contains("IllegalStateException: synthetic"));
        }
    }

    @Test
    void ordinaryNavigationDenialDoesNotLogUnexpectedDiagnostics() {
        try (CapturedDiagnostics chanDoan = new CapturedDiagnostics()) {
            KetQua<Set<String>> ketQua = new DieuHuongQuyenHandler(repository(List.of()))
                    .handle(MA_VAI_TRO_THANH_VIEN, "DOCTOR");
            assertTrue(ketQua.isFailure());
            assertEquals("NAVIGATION_GRANTS_MISSING", ketQua.getError().orElseThrow().ma());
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

    private static void assertModules(String roleCode, String... modules) {
        List<MaTranPhanQuyen> cacDong = new ArrayList<>();
        for (String phanHe : modules) {
            cacDong.add(permission(MA_VAI_TRO_THANH_VIEN, phanHe, HanhDongQuyen.XEM, true, PhamViDuLieu.KHOA_PHONG, false));
        }
        KetQua<Set<String>> ketQua = new DieuHuongQuyenHandler(repository(cacDong)).handle(MA_VAI_TRO_THANH_VIEN, roleCode);
        assertTrue(ketQua.isSuccess(), roleCode);
        assertEquals(java.util.Arrays.stream(modules).map(MaPhanHeQuyen::chuanHoa)
                .collect(java.util.stream.Collectors.toSet()), ketQua.valueOrThrow(), roleCode);
    }

    private static void assertAdminModules(String... modules) {
        KetQua<Set<String>> ketQua = new DieuHuongQuyenHandler(repository(List.of()))
                .handle(MA_VAI_TRO_THANH_VIEN, "ADMIN");
        assertTrue(ketQua.isSuccess(), "ADMIN must not depend on navigation grant rows");
        assertEquals(Set.of(modules), ketQua.valueOrThrow());
    }

    private static IHeThongRepository repository(List<MaTranPhanQuyen> rows) {
        return new IHeThongRepository() {
            @Override public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) { return rows; }
            @Override public java.util.Optional<String> getGiaTriThamSoHeThong(String key) {
                return java.util.Optional.empty();
            }
        };
    }

    private static MaTranPhanQuyen permission(
            int roleId, String module, HanhDongQuyen action, boolean allowed,
            PhamViDuLieu scope, boolean deleted) {
        MaTranPhanQuyen quyen = new MaTranPhanQuyen();
        quyen.setMaVaiTro(roleId);
        quyen.setPhanHe(module);
        quyen.setHanhDong(action);
        quyen.setDuocPhep(allowed);
        quyen.setPhamViDuLieu(scope);
        quyen.setDeleted(deleted);
        return quyen;
    }
}

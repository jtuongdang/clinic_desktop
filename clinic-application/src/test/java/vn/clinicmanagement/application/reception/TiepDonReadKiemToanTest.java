package vn.clinicmanagement.application.reception;

import vn.clinicmanagement.application.reception.audit.TiepDonReadKiemToan;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.ports.HoatDongPhienConnection;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh.ReasonCode;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TiepDonReadKiemToanTest {

    private static final int MA_NHAN_VIEN = 42;
    private static final int MA_VAI_TRO_THANH_VIEN = 5;
    private static final String MA_VAI_TRO = "RECEPTIONIST";
    private static final int MA_CO_SO = 2;
    private static final int MA_KHOA = 7;
    private static final String MA_MAY_TRAM = "DESK_01";
    private static final String PHAN_HE = "RECEPTION";
    private static final UUID MA_PHIEN = UUID.fromString("11111111-2222-3333-4444-555555555555");
    private static final UUID MA_LIEN_KET = UUID.fromString("66666666-7777-8888-9999-000000000000");

    private TestAuditWritePort congKiemToanThanhVien;
    private KiemToanTacNhanNguCanh hopLeNguoiThucHien;
    private PhanQuyenNguCanh hopLeNguCanhThanhVien;

    @BeforeEach
    void setUp() {
        congKiemToanThanhVien = new TestAuditWritePort();
        hopLeNguoiThucHien = new KiemToanTacNhanNguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_MAY_TRAM, MA_LIEN_KET
        );
        hopLeNguCanhThanhVien = new PhanQuyenNguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_PHIEN
        );
    }

    @Test
    @DisplayName("Private constructor can be invoked via reflection for class structure completeness")
    void privateConstructorCoverage() throws Exception {
        Constructor<TiepDonReadKiemToan> hamKhoiTao = TiepDonReadKiemToan.class.getDeclaredConstructor();
        hamKhoiTao.setAccessible(true);
        TiepDonReadKiemToan theHien = hamKhoiTao.newInstance();
        assertNotNull(theHien);
    }

    @Nested
    @DisplayName("sameActor tests across valid, null, invalid, and mismatched contexts")
    class SameActorTests {

        @Test
        @DisplayName("Returns true when AuthorizationContext and AuditActorContext share identical valid identity and scope")
        void returnsTrueForMatchingValidActorAndContext() {
            assertTrue(TiepDonReadKiemToan.sameActor(hopLeNguCanhThanhVien, hopLeNguoiThucHien));
        }

        @Test
        @DisplayName("Returns false when context is null")
        void returnsFalseWhenContextIsNull() {
            assertFalse(TiepDonReadKiemToan.sameActor(null, hopLeNguoiThucHien));
        }

        @Test
        @DisplayName("Returns false when actor is null")
        void returnsFalseWhenActorIsNull() {
            assertFalse(TiepDonReadKiemToan.sameActor(hopLeNguCanhThanhVien, null));
        }

        @Test
        @DisplayName("Returns false when both context and actor are null")
        void returnsFalseWhenBothAreNull() {
            assertFalse(TiepDonReadKiemToan.sameActor(null, null));
        }

        @Test
        @DisplayName("Returns false when context is invalid due to non-positive employeeId")
        void returnsFalseWhenContextHasInvalidEmployeeId() {
            PhanQuyenNguCanh khongHopLe = new PhanQuyenNguCanh(
                    0, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_PHIEN
            );
            assertFalse(TiepDonReadKiemToan.sameActor(khongHopLe, hopLeNguoiThucHien));
        }

        @Test
        @DisplayName("Returns false when context is invalid due to non-positive roleId")
        void returnsFalseWhenContextHasInvalidRoleId() {
            PhanQuyenNguCanh khongHopLe = new PhanQuyenNguCanh(
                    MA_NHAN_VIEN, -1, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_PHIEN
            );
            assertFalse(TiepDonReadKiemToan.sameActor(khongHopLe, hopLeNguoiThucHien));
        }

        @Test
        @DisplayName("Returns false when context is invalid due to null roleCode")
        void returnsFalseWhenContextHasNullRoleCode() {
            PhanQuyenNguCanh khongHopLe = new PhanQuyenNguCanh(
                    MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, null, MA_CO_SO, MA_KHOA, MA_PHIEN
            );
            assertFalse(TiepDonReadKiemToan.sameActor(khongHopLe, hopLeNguoiThucHien));
        }

        @Test
        @DisplayName("Returns false when context is invalid due to blank roleCode")
        void returnsFalseWhenContextHasBlankRoleCode() {
            PhanQuyenNguCanh khongHopLe = new PhanQuyenNguCanh(
                    MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, "   ", MA_CO_SO, MA_KHOA, MA_PHIEN
            );
            assertFalse(TiepDonReadKiemToan.sameActor(khongHopLe, hopLeNguoiThucHien));
        }

        @Test
        @DisplayName("Returns false when context is invalid due to non-positive facilityId")
        void returnsFalseWhenContextHasInvalidFacilityId() {
            PhanQuyenNguCanh khongHopLe = new PhanQuyenNguCanh(
                    MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, 0, MA_KHOA, MA_PHIEN
            );
            assertFalse(TiepDonReadKiemToan.sameActor(khongHopLe, hopLeNguoiThucHien));
        }

        @Test
        @DisplayName("Returns false when context is invalid due to non-positive departmentId")
        void returnsFalseWhenContextHasInvalidDepartmentId() {
            PhanQuyenNguCanh khongHopLe = new PhanQuyenNguCanh(
                    MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, -5, MA_PHIEN
            );
            assertFalse(TiepDonReadKiemToan.sameActor(khongHopLe, hopLeNguoiThucHien));
        }

        @Test
        @DisplayName("Returns false when context is invalid due to null sessionId")
        void returnsFalseWhenContextHasNullSessionId() {
            PhanQuyenNguCanh khongHopLe = new PhanQuyenNguCanh(
                    MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, null
            );
            assertFalse(TiepDonReadKiemToan.sameActor(khongHopLe, hopLeNguoiThucHien));
        }

        @Test
        @DisplayName("Returns false when employeeId mismatches")
        void returnsFalseWhenEmployeeIdMismatches() {
            PhanQuyenNguCanh mismatched = new PhanQuyenNguCanh(
                    MA_NHAN_VIEN + 100, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_PHIEN
            );
            assertFalse(TiepDonReadKiemToan.sameActor(mismatched, hopLeNguoiThucHien));
        }

        @Test
        @DisplayName("Returns false when roleId mismatches")
        void returnsFalseWhenRoleIdMismatches() {
            PhanQuyenNguCanh mismatched = new PhanQuyenNguCanh(
                    MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN + 10, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_PHIEN
            );
            assertFalse(TiepDonReadKiemToan.sameActor(mismatched, hopLeNguoiThucHien));
        }

        @Test
        @DisplayName("Returns false when roleCode mismatches")
        void returnsFalseWhenRoleCodeMismatches() {
            PhanQuyenNguCanh mismatched = new PhanQuyenNguCanh(
                    MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, "DOCTOR", MA_CO_SO, MA_KHOA, MA_PHIEN
            );
            assertFalse(TiepDonReadKiemToan.sameActor(mismatched, hopLeNguoiThucHien));
        }

        @Test
        @DisplayName("Returns false when facilityId mismatches")
        void returnsFalseWhenFacilityIdMismatches() {
            PhanQuyenNguCanh mismatched = new PhanQuyenNguCanh(
                    MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO + 1, MA_KHOA, MA_PHIEN
            );
            assertFalse(TiepDonReadKiemToan.sameActor(mismatched, hopLeNguoiThucHien));
        }

        @Test
        @DisplayName("Returns false when departmentId mismatches")
        void returnsFalseWhenDepartmentIdMismatches() {
            PhanQuyenNguCanh mismatched = new PhanQuyenNguCanh(
                    MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA + 1, MA_PHIEN
            );
            assertFalse(TiepDonReadKiemToan.sameActor(mismatched, hopLeNguoiThucHien));
        }
    }

    @Nested
    @DisplayName("evaluate tests across null, mismatched, and valid authorization scenarios")
    class EvaluateTests {

        @Test
        @DisplayName("Denies with INVALID_CONTEXT when authorization service is null")
        void deniesWhenAuthorizationServiceIsNull() {
            PhanQuyenQuyetDinh quyetDinh = TiepDonReadKiemToan.evaluate(
                    hopLeNguCanhThanhVien, hopLeNguoiThucHien, null, PHAN_HE
            );
            assertFalse(quyetDinh.duocPhep());
            assertEquals(ReasonCode.INVALID_CONTEXT, quyetDinh.maLyDo());
        }

        @Test
        @DisplayName("Denies with INVALID_CONTEXT when context is null")
        void deniesWhenContextIsNull() {
            PhanQuyenDichVu xacThucDichVu = createAuthorizationService(true, true);
            PhanQuyenQuyetDinh quyetDinh = TiepDonReadKiemToan.evaluate(
                    null, hopLeNguoiThucHien, xacThucDichVu, PHAN_HE
            );
            assertFalse(quyetDinh.duocPhep());
            assertEquals(ReasonCode.INVALID_CONTEXT, quyetDinh.maLyDo());
        }

        @Test
        @DisplayName("Denies with INVALID_CONTEXT when actor is null")
        void deniesWhenActorIsNull() {
            PhanQuyenDichVu xacThucDichVu = createAuthorizationService(true, true);
            PhanQuyenQuyetDinh quyetDinh = TiepDonReadKiemToan.evaluate(
                    hopLeNguCanhThanhVien, null, xacThucDichVu, PHAN_HE
            );
            assertFalse(quyetDinh.duocPhep());
            assertEquals(ReasonCode.INVALID_CONTEXT, quyetDinh.maLyDo());
        }

        @Test
        @DisplayName("Denies with INVALID_CONTEXT when context is invalid")
        void deniesWhenContextIsInvalid() {
            PhanQuyenDichVu xacThucDichVu = createAuthorizationService(true, true);
            PhanQuyenNguCanh khongHopLe = new PhanQuyenNguCanh(
                    -1, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, MA_PHIEN
            );
            PhanQuyenQuyetDinh quyetDinh = TiepDonReadKiemToan.evaluate(
                    khongHopLe, hopLeNguoiThucHien, xacThucDichVu, PHAN_HE
            );
            assertFalse(quyetDinh.duocPhep());
            assertEquals(ReasonCode.INVALID_CONTEXT, quyetDinh.maLyDo());
        }

        @Test
        @DisplayName("Denies with INVALID_CONTEXT when context and actor fields mismatch")
        void deniesWhenContextAndActorMismatch() {
            PhanQuyenDichVu xacThucDichVu = createAuthorizationService(true, true);
            PhanQuyenNguCanh mismatched = new PhanQuyenNguCanh(
                    MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO + 99, MA_KHOA, MA_PHIEN
            );
            PhanQuyenQuyetDinh quyetDinh = TiepDonReadKiemToan.evaluate(
                    mismatched, hopLeNguoiThucHien, xacThucDichVu, PHAN_HE
            );
            assertFalse(quyetDinh.duocPhep());
            assertEquals(ReasonCode.INVALID_CONTEXT, quyetDinh.maLyDo());
        }

        @Test
        @DisplayName("Delegates to AuthorizationService and returns allow decision when authorized")
        void returnsAllowWhenAuthorized() {
            PhanQuyenDichVu xacThucDichVu = createAuthorizationService(true, true);
            PhanQuyenQuyetDinh quyetDinh = TiepDonReadKiemToan.evaluate(
                    hopLeNguCanhThanhVien, hopLeNguoiThucHien, xacThucDichVu, PHAN_HE
            );
            assertTrue(quyetDinh.duocPhep());
            assertEquals(ReasonCode.ALLOWED, quyetDinh.maLyDo());
        }

        @Test
        @DisplayName("Returns denied decision when permission matrix denies the request")
        void returnsDeniedWhenPermissionDeniedInMatrix() {
            PhanQuyenDichVu xacThucDichVu = createAuthorizationService(false, true);
            PhanQuyenQuyetDinh quyetDinh = TiepDonReadKiemToan.evaluate(
                    hopLeNguCanhThanhVien, hopLeNguoiThucHien, xacThucDichVu, PHAN_HE
            );
            assertFalse(quyetDinh.duocPhep());
            assertEquals(ReasonCode.PERMISSION_DENIED, quyetDinh.maLyDo());
        }

        @Test
        @DisplayName("Returns denied decision when permission grant is missing")
        void returnsDeniedWhenPermissionMissing() {
            PhanQuyenDichVu xacThucDichVu = createAuthorizationService(true, false);
            PhanQuyenQuyetDinh quyetDinh = TiepDonReadKiemToan.evaluate(
                    hopLeNguCanhThanhVien, hopLeNguoiThucHien, xacThucDichVu, PHAN_HE
            );
            assertFalse(quyetDinh.duocPhep());
            assertEquals(ReasonCode.PERMISSION_MISSING, quyetDinh.maLyDo());
        }
    }

    @Nested
    @DisplayName("success audit logging tests")
    class SuccessTests {

        @Test
        @DisplayName("Appends independent SystemAuditEntry with SUCCESS outcome and null reason code")
        void successAppendsIndependentAuditEntry() {
            TiepDonReadKiemToan.success(congKiemToanThanhVien, hopLeNguoiThucHien, KiemToanHanhDongMa.PATIENT_SEARCH);

            assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
            assertTrue(congKiemToanThanhVien.hienTaiGiaoDichCacBanGhiThanhVien.isEmpty());

            HeThongKiemToanNhapLieu banGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
            assertEquals(MA_NHAN_VIEN, banGhi.idNhanVienTacDong());
            assertEquals(MA_VAI_TRO_THANH_VIEN, banGhi.idVaiTro());
            assertEquals(MA_VAI_TRO, banGhi.maVaiTro());
            assertEquals(MA_CO_SO, banGhi.idCoSo());
            assertEquals(MA_KHOA, banGhi.idKhoa());
            assertEquals(KiemToanHanhDongMa.PATIENT_SEARCH, banGhi.maHanhDong());
            assertNull(banGhi.loaiTaiNguyen());
            assertNull(banGhi.idTaiNguyen());
            assertEquals(KiemToanKetQua.SUCCESS, banGhi.ketQua());
            assertNull(banGhi.maLyDo());
            assertNotNull(banGhi.thoiDiemPhatSinhUTC());
            assertEquals(MA_MAY_TRAM, banGhi.idMayTram());
            assertEquals(MA_LIEN_KET, banGhi.maTuongQuan());
        }

        @Test
        @DisplayName("Supports various read audit action codes such as PATIENT_VIEW")
        void successSupportsPatientView() {
            TiepDonReadKiemToan.success(congKiemToanThanhVien, hopLeNguoiThucHien, KiemToanHanhDongMa.PATIENT_VIEW);

            assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
            HeThongKiemToanNhapLieu banGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
            assertEquals(KiemToanHanhDongMa.PATIENT_VIEW, banGhi.maHanhDong());
            assertEquals(KiemToanKetQua.SUCCESS, banGhi.ketQua());
            assertNull(banGhi.maLyDo());
        }
    }

    @Nested
    @DisplayName("denied audit logging tests across decision reasons and safe failure modes")
    class DeniedTests {

        @Test
        @DisplayName("Safely ignores denial when audit port is null")
        void safelyIgnoresWhenAuditPortIsNull() {
            assertDoesNotThrow(() -> TiepDonReadKiemToan.denied(
                    null, hopLeNguoiThucHien, PhanQuyenQuyetDinh.deny(ReasonCode.PERMISSION_DENIED)
            ));
        }

        @Test
        @DisplayName("Safely ignores denial when actor is null")
        void safelyIgnoresWhenActorIsNull() {
            assertDoesNotThrow(() -> TiepDonReadKiemToan.denied(
                    congKiemToanThanhVien, null, PhanQuyenQuyetDinh.deny(ReasonCode.PERMISSION_DENIED)
            ));
            assertTrue(congKiemToanThanhVien.docLapCacBanGhi.isEmpty());
        }

        @Test
        @DisplayName("Maps SCOPE_INVALID decision reason to AuditReasonCode.SCOPE_MISMATCH")
        void mapsScopeInvalidToScopeMismatch() {
            TiepDonReadKiemToan.denied(
                    congKiemToanThanhVien, hopLeNguoiThucHien, PhanQuyenQuyetDinh.deny(ReasonCode.SCOPE_INVALID)
            );

            assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
            HeThongKiemToanNhapLieu banGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
            assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, banGhi.maHanhDong());
            assertEquals(KiemToanKetQua.DENIED, banGhi.ketQua());
            assertEquals(KiemToanLyDoMa.SCOPE_MISMATCH, banGhi.maLyDo());
            assertEquals(MA_NHAN_VIEN, banGhi.idNhanVienTacDong());
            assertEquals(MA_VAI_TRO_THANH_VIEN, banGhi.idVaiTro());
            assertEquals(MA_VAI_TRO, banGhi.maVaiTro());
            assertEquals(MA_CO_SO, banGhi.idCoSo());
            assertEquals(MA_KHOA, banGhi.idKhoa());
            assertEquals(MA_MAY_TRAM, banGhi.idMayTram());
            assertEquals(MA_LIEN_KET, banGhi.maTuongQuan());
            assertNull(banGhi.loaiTaiNguyen());
            assertNull(banGhi.idTaiNguyen());
            assertNotNull(banGhi.thoiDiemPhatSinhUTC());
        }

        @Test
        @DisplayName("Maps TARGET_MISMATCH decision reason to AuditReasonCode.SCOPE_MISMATCH")
        void mapsTargetMismatchToScopeMismatch() {
            TiepDonReadKiemToan.denied(
                    congKiemToanThanhVien, hopLeNguoiThucHien, PhanQuyenQuyetDinh.deny(ReasonCode.TARGET_MISMATCH)
            );

            assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
            HeThongKiemToanNhapLieu banGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
            assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, banGhi.maHanhDong());
            assertEquals(KiemToanKetQua.DENIED, banGhi.ketQua());
            assertEquals(KiemToanLyDoMa.SCOPE_MISMATCH, banGhi.maLyDo());
        }

        @Test
        @DisplayName("Maps INVALID_CONTEXT decision reason to AuditReasonCode.AUTH_FORBIDDEN")
        void mapsInvalidContextToAuthForbidden() {
            TiepDonReadKiemToan.denied(
                    congKiemToanThanhVien, hopLeNguoiThucHien, PhanQuyenQuyetDinh.deny(ReasonCode.INVALID_CONTEXT)
            );

            assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
            HeThongKiemToanNhapLieu banGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
            assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, banGhi.maHanhDong());
            assertEquals(KiemToanKetQua.DENIED, banGhi.ketQua());
            assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, banGhi.maLyDo());
        }

        @Test
        @DisplayName("Maps PERMISSION_DENIED decision reason to AuditReasonCode.AUTH_FORBIDDEN")
        void mapsPermissionDeniedToAuthForbidden() {
            TiepDonReadKiemToan.denied(
                    congKiemToanThanhVien, hopLeNguoiThucHien, PhanQuyenQuyetDinh.deny(ReasonCode.PERMISSION_DENIED)
            );

            assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
            HeThongKiemToanNhapLieu banGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
            assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, banGhi.maHanhDong());
            assertEquals(KiemToanKetQua.DENIED, banGhi.ketQua());
            assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, banGhi.maLyDo());
        }

        @Test
        @DisplayName("Maps null decision to AuditReasonCode.AUTH_FORBIDDEN")
        void mapsNullDecisionToAuthForbidden() {
            TiepDonReadKiemToan.denied(congKiemToanThanhVien, hopLeNguoiThucHien, null);

            assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
            HeThongKiemToanNhapLieu banGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
            assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, banGhi.maHanhDong());
            assertEquals(KiemToanKetQua.DENIED, banGhi.ketQua());
            assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, banGhi.maLyDo());
        }

        @Test
        @DisplayName("Catches and suppresses RuntimeException thrown by independent audit store")
        void suppressesAuditStoreRuntimeException() {
            congKiemToanThanhVien.nemLoiKhiGhiDocLap = true;

            assertDoesNotThrow(() -> TiepDonReadKiemToan.denied(
                    congKiemToanThanhVien, hopLeNguoiThucHien, PhanQuyenQuyetDinh.deny(ReasonCode.PERMISSION_DENIED)
            ));
        }
    }

    private PhanQuyenDichVu createAuthorizationService(boolean grantAllowed, boolean grantPresent) {
        HoatDongPhienConnection congPhien = sessionId -> Optional.of(
                new HoatDongPhienConnection.ActiveSession(
                        sessionId, MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, MA_VAI_TRO, MA_CO_SO, MA_KHOA, true, true, true
                )
        );

        INhanVienRepository nhanVienKhoLuuTru = (INhanVienRepository) Proxy.newProxyInstance(
                INhanVienRepository.class.getClassLoader(),
                new Class<?>[]{INhanVienRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getById" -> {
                        NhanVien nhanVien = new NhanVien();
                        nhanVien.setId(MA_NHAN_VIEN);
                        nhanVien.setHoatDong(true);
                        nhanVien.setDeleted(false);
                        yield Optional.of(nhanVien);
                    }
                    case "getAssignedRoles" -> {
                        VaiTro vaiTro = new VaiTro();
                        vaiTro.setId(MA_VAI_TRO_THANH_VIEN);
                        vaiTro.setTenVaiTro(MA_VAI_TRO);
                        vaiTro.setDeleted(false);
                        yield List.of(vaiTro);
                    }
                    case "getAssignedWorkScopes" -> List.of(
                            new NhanVienWorkPhamVi(MA_CO_SO, "Cơ sở 1", MA_KHOA, "Khoa Tiếp đón")
                    );
                    case "toString" -> "TestEmployeeRepository";
                    default -> null;
                }
        );

        IHeThongRepository heThongKhoLuuTru = new IHeThongRepository() {
            @Override
            public List<MaTranPhanQuyen> getMatrixByRoleId(int roleId) {
                if (!grantPresent) {
                    return List.of();
                }
                MaTranPhanQuyen capQuyen = new MaTranPhanQuyen();
                capQuyen.setMaVaiTro(roleId);
                capQuyen.setPhanHe(PHAN_HE);
                capQuyen.setHanhDong(HanhDongQuyen.XEM);
                capQuyen.setDuocPhep(grantAllowed);
                capQuyen.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
                capQuyen.setDeleted(false);
                return List.of(capQuyen);
            }

            @Override
            public Optional<String> getSystemParameterValue(String key) {
                return Optional.empty();
            }
        };

        return new PhanQuyenDichVu(congPhien, nhanVienKhoLuuTru, heThongKhoLuuTru);
    }

    private static class TestAuditWritePort implements KiemToanWriteConnection {
        private final List<HeThongKiemToanNhapLieu> hienTaiGiaoDichCacBanGhiThanhVien = new ArrayList<>();
        private final List<HeThongKiemToanNhapLieu> docLapCacBanGhi = new ArrayList<>();
        private final List<YTeRecordKiemToanNhapLieu> benhAnBanGhiGiaoDichCacBanGhi = new ArrayList<>();
        private final List<YTeRecordKiemToanNhapLieu> benhAnBanGhiDocLapCacBanGhi = new ArrayList<>();
        private boolean nemLoiKhiGhiDocLap = false;

        @Override
        public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) {
            hienTaiGiaoDichCacBanGhiThanhVien.add(entry);
        }

        @Override
        public void appendIndependently(HeThongKiemToanNhapLieu entry) {
            if (nemLoiKhiGhiDocLap) {
                throw new RuntimeException("Simulated independent audit write failure");
            }
            docLapCacBanGhi.add(entry);
        }

        @Override
        public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) {
            benhAnBanGhiGiaoDichCacBanGhi.add(entry);
        }

        @Override
        public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) {
            benhAnBanGhiDocLapCacBanGhi.add(entry);
        }
    }
}

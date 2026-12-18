package vn.clinicmanagement.desktop.core.session;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.ports.HoatDongPhienConnection;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.WorkScopeChoice;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;

import javax.swing.SwingUtilities;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class PhienVongDoiDichVuTest {
    static {
        System.setProperty("java.awt.headless", "true");
    }

    private final NguoiDungPhien phienThanhVien = NguoiDungPhien.getInstance();
    private final MutableClock dongHoThanhVien = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
    private final AuditRecorder kiemToanThanhVien = new AuditRecorder();
    private final List<String> chanDoanThanhVien2 = new ArrayList<>();
    private final PhienVongDoiDichVu vongDoiThanhVien = new PhienVongDoiDichVu(
            phienThanhVien,
            new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)),
            dongHoThanhVien,
            kiemToanThanhVien,
            Runnable::run,
            chanDoanThanhVien2::add);
    private final RoleChoice vaiTroThanhVien = new RoleChoice(42, "DOCTOR", "Bác sĩ");
    private final WorkScopeChoice phamViThanhVien = new WorkScopeChoice(11, "Cơ sở mẫu", 21, "Khoa mẫu");

    @AfterEach void clear() { phienThanhVien.clearSession(); }

    @Test void idleAtFourteenFiftyNineRemainsActiveThenLocksAtFifteenMinutes() {
        start();
        dongHoThanhVien.advance(Duration.ofSeconds(899));
        assertEquals(PhienVongDoiDichVu.State.ACTIVE, vongDoiThanhVien.evaluate());
        assertTrue(kiemToanThanhVien.docLapCacBanGhi.isEmpty());
        dongHoThanhVien.advance(Duration.ofSeconds(1));
        assertEquals(PhienVongDoiDichVu.State.LOCKED_IDLE, vongDoiThanhVien.evaluate());
        assertTrue(phienThanhVien.isLocked());
        assertEquals(1, kiemToanThanhVien.docLapCacBanGhi.size());
        HeThongKiemToanNhapLieu banGhi = kiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_SESSION_LOCKED_IDLE, banGhi.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.EMPLOYEE, banGhi.loaiTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, banGhi.ketQua());
        assertNull(banGhi.maLyDo());
        assertEquals(701, banGhi.idNhanVienTacDong());
        assertEquals("DOCTOR", banGhi.maVaiTro());
        assertEquals(11, banGhi.idCoSo());
        assertEquals(21, banGhi.idKhoa());
    }

    @Test void activityBeforeIdleBoundaryResetsItAndActivityWhileLockedDoesNotUnlock() {
        start();
        dongHoThanhVien.advance(Duration.ofMinutes(14));
        vongDoiThanhVien.recordActivity();
        dongHoThanhVien.advance(Duration.ofMinutes(14));
        assertEquals(PhienVongDoiDichVu.State.ACTIVE, vongDoiThanhVien.evaluate());
        dongHoThanhVien.advance(Duration.ofMinutes(1));
        assertEquals(PhienVongDoiDichVu.State.LOCKED_IDLE, vongDoiThanhVien.evaluate());
        dongHoThanhVien.advance(Duration.ofMinutes(1));
        assertEquals(PhienVongDoiDichVu.State.LOCKED_IDLE, vongDoiThanhVien.recordActivity());
        assertEquals(PhienVongDoiDichVu.State.LOCKED_IDLE, vongDoiThanhVien.evaluate());
        assertTrue(phienThanhVien.isLocked());
        assertEquals(1, kiemToanThanhVien.docLapCacBanGhi.size());
        assertEquals(KiemToanHanhDongMa.AUTH_SESSION_LOCKED_IDLE, kiemToanThanhVien.docLapCacBanGhi.get(0).maHanhDong());
    }

    @Test void idleReauthenticationRequiresSameUserRoleAndCurrentlyAssignedScopeAndAuditsEachOutcome() {
        start();
        dongHoThanhVien.advance(Duration.ofMinutes(15));
        assertFalse(vongDoiThanhVien.reauthenticate(null));
        assertFalse(vongDoiThanhVien.reauthenticate(authenticated(702, List.of(vaiTroThanhVien), List.of(phamViThanhVien))));
        assertFalse(vongDoiThanhVien.reauthenticate(authenticated(701, List.of(new RoleChoice(43, "OTHER", "Khác")), List.of(phamViThanhVien))));
        assertFalse(vongDoiThanhVien.reauthenticate(authenticated(701, List.of(vaiTroThanhVien), List.of(new WorkScopeChoice(12, "Khác", 22, "Khác")))));
        assertTrue(phienThanhVien.isLocked());
        assertTrue(vongDoiThanhVien.reauthenticate(authenticated(701, List.of(vaiTroThanhVien), List.of(phamViThanhVien))));
        assertFalse(phienThanhVien.isLocked());
        assertEquals(dongHoThanhVien.instant(), phienThanhVien.getLastActivityAt());

        assertEquals(6, kiemToanThanhVien.docLapCacBanGhi.size());
        assertEquals(KiemToanHanhDongMa.AUTH_SESSION_LOCKED_IDLE, kiemToanThanhVien.docLapCacBanGhi.get(0).maHanhDong());

        assertEquals(KiemToanHanhDongMa.AUTH_REAUTH_FAILED, kiemToanThanhVien.docLapCacBanGhi.get(1).maHanhDong());
        assertEquals(KiemToanKetQua.FAILURE, kiemToanThanhVien.docLapCacBanGhi.get(1).ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_INVALID, kiemToanThanhVien.docLapCacBanGhi.get(1).maLyDo());

        assertEquals(KiemToanHanhDongMa.AUTH_REAUTH_FAILED, kiemToanThanhVien.docLapCacBanGhi.get(2).maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, kiemToanThanhVien.docLapCacBanGhi.get(2).ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, kiemToanThanhVien.docLapCacBanGhi.get(2).maLyDo());

        assertEquals(KiemToanHanhDongMa.AUTH_REAUTH_FAILED, kiemToanThanhVien.docLapCacBanGhi.get(3).maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, kiemToanThanhVien.docLapCacBanGhi.get(3).ketQua());
        assertEquals(KiemToanLyDoMa.ACCOUNT_REVOKED, kiemToanThanhVien.docLapCacBanGhi.get(3).maLyDo());

        assertEquals(KiemToanHanhDongMa.AUTH_REAUTH_FAILED, kiemToanThanhVien.docLapCacBanGhi.get(4).maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, kiemToanThanhVien.docLapCacBanGhi.get(4).ketQua());
        assertEquals(KiemToanLyDoMa.SCOPE_MISMATCH, kiemToanThanhVien.docLapCacBanGhi.get(4).maLyDo());

        assertEquals(KiemToanHanhDongMa.AUTH_REAUTH_SUCCESS, kiemToanThanhVien.docLapCacBanGhi.get(5).maHanhDong());
        assertEquals(KiemToanKetQua.SUCCESS, kiemToanThanhVien.docLapCacBanGhi.get(5).ketQua());
        assertNull(kiemToanThanhVien.docLapCacBanGhi.get(5).maLyDo());
    }

    @Test void absoluteExpiryRequiresFreshAuthenticationAndStartsNewBoundedSessionWithSingleTransitionAudit() {
        start();
        String maCu = phienThanhVien.getSessionId();
        dongHoThanhVien.advance(Duration.ofHours(11).plusMinutes(59).plusSeconds(59));
        assertEquals(PhienVongDoiDichVu.State.LOCKED_IDLE, vongDoiThanhVien.evaluate());
        assertEquals(PhienVongDoiDichVu.State.LOCKED_IDLE, vongDoiThanhVien.evaluate());
        dongHoThanhVien.advance(Duration.ofSeconds(1));
        assertEquals(PhienVongDoiDichVu.State.LOCKED_ABSOLUTE, vongDoiThanhVien.evaluate());
        assertEquals(PhienVongDoiDichVu.State.LOCKED_ABSOLUTE, vongDoiThanhVien.evaluate());
        assertEquals(PhienVongDoiDichVu.State.LOCKED_ABSOLUTE, vongDoiThanhVien.recordActivity());

        assertEquals(2, kiemToanThanhVien.docLapCacBanGhi.size());
        assertEquals(KiemToanHanhDongMa.AUTH_SESSION_LOCKED_IDLE, kiemToanThanhVien.docLapCacBanGhi.get(0).maHanhDong());
        assertEquals(KiemToanHanhDongMa.AUTH_SESSION_EXPIRED_ABSOLUTE, kiemToanThanhVien.docLapCacBanGhi.get(1).maHanhDong());
        assertNull(kiemToanThanhVien.docLapCacBanGhi.get(1).maLyDo());

        assertFalse(vongDoiThanhVien.reauthenticate(authenticated(701, List.of(vaiTroThanhVien),
                List.of(new WorkScopeChoice(12, "Cơ sở thu hồi", 22, "Khoa thu hồi")))));
        assertTrue(phienThanhVien.isLocked());
        assertTrue(phienThanhVien.isAbsoluteExpiryPending());
        assertTrue(vongDoiThanhVien.reauthenticate(authenticated(701, List.of(vaiTroThanhVien), List.of(phamViThanhVien))));
        assertNotEquals(maCu, phienThanhVien.getSessionId());
        assertEquals(dongHoThanhVien.instant(), phienThanhVien.getIssuedAt());
        assertEquals(dongHoThanhVien.instant().plus(Duration.ofHours(12)), phienThanhVien.getAbsoluteExpiresAt());
        assertFalse(phienThanhVien.isLocked());

        assertEquals(4, kiemToanThanhVien.docLapCacBanGhi.size());
        assertEquals(KiemToanHanhDongMa.AUTH_REAUTH_FAILED, kiemToanThanhVien.docLapCacBanGhi.get(2).maHanhDong());
        assertEquals(KiemToanHanhDongMa.AUTH_REAUTH_SUCCESS, kiemToanThanhVien.docLapCacBanGhi.get(3).maHanhDong());
        assertEquals(java.util.UUID.fromString(maCu), kiemToanThanhVien.docLapCacBanGhi.get(3).maTuongQuan());
    }

    @Test void logoutClearsIdentifiersAndAllLifecycleTimestampsAndAuditsExactlyOnce() {
        start();
        String hoatDongMaPhien = phienThanhVien.getSessionId();
        vongDoiThanhVien.clear();
        vongDoiThanhVien.clear();
        assertFalse(phienThanhVien.isLoggedOn());
        assertNull(phienThanhVien.getSessionId());
        assertNull(phienThanhVien.getIssuedAt());
        assertNull(phienThanhVien.getLastActivityAt());
        assertNull(phienThanhVien.getAbsoluteExpiresAt());
        assertFalse(phienThanhVien.isLocked());

        assertEquals(1, kiemToanThanhVien.docLapCacBanGhi.size());
        HeThongKiemToanNhapLieu dangXuatBanGhi = kiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_LOGOUT, dangXuatBanGhi.maHanhDong());
        assertEquals(KiemToanKetQua.SUCCESS, dangXuatBanGhi.ketQua());
        assertEquals(701, dangXuatBanGhi.idNhanVienTacDong());
        assertEquals("DOCTOR", dangXuatBanGhi.maVaiTro());
        assertEquals(11, dangXuatBanGhi.idCoSo());
        assertEquals(21, dangXuatBanGhi.idKhoa());
        assertEquals(java.util.UUID.fromString(hoatDongMaPhien), dangXuatBanGhi.maTuongQuan());
    }

    @Test void sessionWithoutBoundedLifecycleMetadataFailsClosed() {
        phienThanhVien.setSession(701, "synthetic.701", "Nhân viên mẫu", vaiTroThanhVien, phamViThanhVien);
        assertEquals(PhienVongDoiDichVu.State.LOGGED_OUT, vongDoiThanhVien.evaluate());
        assertTrue(vongDoiThanhVien.currentAuthorizationContext().isEmpty());
    }

    @Test void activeSessionPortReturnsAnAtomicMatchingActorScopeSnapshot() {
        start();
        java.util.UUID maHoatDong = java.util.UUID.fromString(phienThanhVien.getSessionId());

        var anhChup = vongDoiThanhVien.findActiveSession(maHoatDong).orElseThrow();

        assertEquals(maHoatDong, anhChup.sessionId());
        assertEquals(701, anhChup.employeeId());
        assertEquals(42, anhChup.roleId());
        assertEquals("DOCTOR", anhChup.roleCode());
        assertEquals(11, anhChup.facilityId());
        assertEquals(21, anhChup.departmentId());
        assertTrue(anhChup.active());
        assertTrue(anhChup.unlocked());
        assertTrue(anhChup.notExpired());
        assertTrue(vongDoiThanhVien.findActiveSession(java.util.UUID.randomUUID()).isEmpty());
    }

    @Test void activeSessionPortReportsLockedAndExpiredSessionsAsInactive() {
        start();
        java.util.UUID maHoatDong = java.util.UUID.fromString(phienThanhVien.getSessionId());
        dongHoThanhVien.advance(Duration.ofMinutes(15));

        HoatDongPhienConnection.ActiveSession daKhoa = vongDoiThanhVien.findActiveSession(maHoatDong).orElseThrow();
        assertFalse(daKhoa.dangHoatDong());
        assertFalse(daKhoa.daMoKhoa());
        assertTrue(daKhoa.chuaHetHan());

        dongHoThanhVien.advance(Duration.ofHours(12).minusMinutes(15));
        HoatDongPhienConnection.ActiveSession expired = vongDoiThanhVien.findActiveSession(maHoatDong).orElseThrow();
        assertFalse(expired.dangHoatDong());
        assertFalse(expired.daMoKhoa());
        assertFalse(expired.chuaHetHan());
    }

    @Test void lockingAndLogoutStillApplyWhenIndependentAuditWriteFailsAndDiagnosticsRemainSafe() {
        kiemToanThanhVien.thatBaiThanhVien = new IllegalStateException("Simulated SQL exception with secret-value-999 for synthetic.701");
        start();
        dongHoThanhVien.advance(Duration.ofMinutes(15));

        assertEquals(PhienVongDoiDichVu.State.LOCKED_IDLE, vongDoiThanhVien.evaluate());
        assertTrue(phienThanhVien.isLocked());

        vongDoiThanhVien.clear();
        assertFalse(phienThanhVien.isLoggedOn());
        assertEquals(2, chanDoanThanhVien2.size());
        for (String chanDoan : chanDoanThanhVien2) {
            assertFalse(chanDoan.contains("secret-value-999"));
            assertFalse(chanDoan.contains("synthetic.701"));
            assertFalse(chanDoan.contains("Simulated SQL exception"));
        }
        assertEquals(chanDoanThanhVien2.get(1), vongDoiThanhVien.lastAuditDiagnostic());
    }

    @Test void reauthenticationRemainsLockedWhenSuccessAuditCannotBeWritten() {
        start();
        dongHoThanhVien.advance(Duration.ofMinutes(15));
        assertEquals(PhienVongDoiDichVu.State.LOCKED_IDLE, vongDoiThanhVien.evaluate());
        kiemToanThanhVien.thatBaiThanhVien = new IllegalStateException("synthetic audit store unavailable");

        assertFalse(vongDoiThanhVien.reauthenticate(authenticated(701, List.of(vaiTroThanhVien), List.of(phamViThanhVien))));
        assertTrue(phienThanhVien.isLocked());
        assertTrue(vongDoiThanhVien.lastAuditDiagnostic().contains("AUTH_REAUTH_SUCCESS"));
        assertEquals(1, kiemToanThanhVien.docLapCacBanGhi.size());
    }

    @Test void sessionTransitionAuditRunsAsynchronouslyOffSwingEdtWithoutBlockingUiThread() throws Exception {
        CountDownLatch choPhepKiemToanToTiepTuc = new CountDownLatch(1);
        CountDownLatch kiemToanDaHoanTat = new CountDownLatch(1);
        AtomicBoolean kiemToanChayTrenEdt = new AtomicBoolean(true);
        AtomicReference<HeThongKiemToanNhapLieu> daGiuBanGhi = new AtomicReference<>();

        KiemToanWriteConnection congKiemToanChan = new KiemToanWriteConnection() {
            @Override
            public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) {
                throw new AssertionError("Session transitions must use appendIndependently");
            }

            @Override
            public void appendIndependently(HeThongKiemToanNhapLieu entry) {
                kiemToanChayTrenEdt.set(SwingUtilities.isEventDispatchThread());
                try {
                    choPhepKiemToanToTiepTuc.await(2, TimeUnit.SECONDS);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
                daGiuBanGhi.set(entry);
                kiemToanDaHoanTat.countDown();
            }

            @Override public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) {
                throw new AssertionError("Session transitions must not write medical-record audit events");
            }

            @Override public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) {
                throw new AssertionError("Session transitions must not write medical-record audit events");
            }
        };

        PhienVongDoiDichVu vongDoiBatDongBo = new PhienVongDoiDichVu(
                phienThanhVien,
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)),
                dongHoThanhVien,
                congKiemToanChan);

        vongDoiBatDongBo.startSession(completed(701, "synthetic.701", "Nhân viên mẫu"));
        dongHoThanhVien.advance(Duration.ofMinutes(15));

        SwingUtilities.invokeAndWait(() -> {
            assertEquals(PhienVongDoiDichVu.State.LOCKED_IDLE, vongDoiBatDongBo.evaluate());
            assertTrue(phienThanhVien.isLocked());
        });

        choPhepKiemToanToTiepTuc.countDown();
        assertTrue(kiemToanDaHoanTat.await(2, TimeUnit.SECONDS));
        assertFalse(kiemToanChayTrenEdt.get(), "Audit I/O must not execute on the Swing EDT");
        assertNotNull(daGiuBanGhi.get());
        assertEquals(KiemToanHanhDongMa.AUTH_SESSION_LOCKED_IDLE, daGiuBanGhi.get().maHanhDong());
    }

    @Test void listenerNotifiedImmediatelyOnSessionReplacementAndUnsubscribeSafely() {
        java.util.concurrent.atomic.AtomicInteger cacThongBao = new java.util.concurrent.atomic.AtomicInteger();
        PhienVongDoiDichVu.SessionListener boLangNghe = cacThongBao::incrementAndGet;
        vongDoiThanhVien.addSessionListener(boLangNghe);
        assertEquals(0, cacThongBao.get());

        start();
        assertEquals(1, cacThongBao.get(), "Immediate notification on initial session start");

        // Identity/session replacement
        vongDoiThanhVien.startSession(completed(702, "synthetic.702", "Bác sĩ khác"));
        assertEquals(2, cacThongBao.get(), "Immediate notification on session replacement");

        vongDoiThanhVien.removeSessionListener(boLangNghe);
        vongDoiThanhVien.startSession(completed(703, "synthetic.703", "Bác sĩ thứ ba"));
        assertEquals(2, cacThongBao.get(), "Unsubscribed listener receives no further notifications");
    }

    @Test void listenerNotifiedImmediatelyOnIdleLockAndAbsoluteExpiryTransitions() {
        start();
        java.util.concurrent.atomic.AtomicInteger cacThongBao = new java.util.concurrent.atomic.AtomicInteger();
        vongDoiThanhVien.addSessionListener(cacThongBao::incrementAndGet);

        dongHoThanhVien.advance(Duration.ofMinutes(15));
        assertEquals(0, cacThongBao.get(), "No notification before evaluation");
        assertEquals(PhienVongDoiDichVu.State.LOCKED_IDLE, vongDoiThanhVien.evaluate());
        assertEquals(1, cacThongBao.get(), "Immediate notification on idle lock transition");

        // Gọi đánh giá lặp lại không gửi thông báo lần nữa.
        assertEquals(PhienVongDoiDichVu.State.LOCKED_IDLE, vongDoiThanhVien.evaluate());
        assertEquals(1, cacThongBao.get());

        dongHoThanhVien.advance(Duration.ofHours(12));
        assertEquals(PhienVongDoiDichVu.State.LOCKED_ABSOLUTE, vongDoiThanhVien.evaluate());
        assertEquals(2, cacThongBao.get(), "Immediate notification on absolute expiry transition");

        assertEquals(PhienVongDoiDichVu.State.LOCKED_ABSOLUTE, vongDoiThanhVien.evaluate());
        assertEquals(2, cacThongBao.get());
    }

    @Test void listenerNotifiedImmediatelyOnLogoutAndClearTransitions() {
        start();
        java.util.concurrent.atomic.AtomicInteger cacThongBao = new java.util.concurrent.atomic.AtomicInteger();
        vongDoiThanhVien.addSessionListener(cacThongBao::incrementAndGet);

        vongDoiThanhVien.clear();
        assertEquals(1, cacThongBao.get(), "Immediate notification on session clear/logout");

        // Xóa tiếp khi đã đăng xuất không gửi thông báo lần nữa.
        vongDoiThanhVien.clear();
        assertEquals(1, cacThongBao.get());
    }

    @Test void listenerNotifiedImmediatelyOnSuccessfulReauthentication() {
        start();
        dongHoThanhVien.advance(Duration.ofMinutes(15));
        assertEquals(PhienVongDoiDichVu.State.LOCKED_IDLE, vongDoiThanhVien.evaluate());

        java.util.concurrent.atomic.AtomicInteger cacThongBao = new java.util.concurrent.atomic.AtomicInteger();
        vongDoiThanhVien.addSessionListener(cacThongBao::incrementAndGet);

        // Đăng nhập lại bị từ chối thì không được kích hoạt chuyển trạng thái.
        assertFalse(vongDoiThanhVien.reauthenticate(authenticated(702, List.of(vaiTroThanhVien), List.of(phamViThanhVien))));
        assertEquals(0, cacThongBao.get());

        // Đăng nhập lại thành công sẽ mở khóa phiên và gửi thông báo.
        assertTrue(vongDoiThanhVien.reauthenticate(authenticated(701, List.of(vaiTroThanhVien), List.of(phamViThanhVien))));
        assertEquals(1, cacThongBao.get(), "Immediate notification on unlocking reauthentication");
        assertEquals(PhienVongDoiDichVu.State.ACTIVE, vongDoiThanhVien.evaluate());
    }

    @Test void delayedStartupUsesCompletionIssuanceAndDoesNotExtendAbsoluteDeadline() {
        var completed = completed(701, "synthetic.701", "Synthetic employee");
        dongHoThanhVien.advance(Duration.ofMinutes(10));
        vongDoiThanhVien.startSession(completed);
        assertEquals(completed.thoiDiemDangNhapUTC(), phienThanhVien.getIssuedAt());
        assertEquals(completed.thoiDiemDangNhapUTC(), phienThanhVien.getLastActivityAt());
        assertEquals(completed.thoiDiemDangNhapUTC().plus(Duration.ofHours(12)), phienThanhVien.getAbsoluteExpiresAt());
        dongHoThanhVien.advance(Duration.ofMinutes(5));
        assertEquals(PhienVongDoiDichVu.State.LOCKED_IDLE, vongDoiThanhVien.evaluate());
    }

    @Test void expiredOrFutureCompletionCannotPublish() {
        var completed = completed(701, "synthetic.701", "Synthetic employee");
        dongHoThanhVien.advance(Duration.ofHours(12));
        assertThrows(IllegalArgumentException.class, () -> vongDoiThanhVien.startSession(completed));
        assertFalse(phienThanhVien.isLoggedOn());
        var tacVuNen = new vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien(701,
                "synthetic.701", "Synthetic employee", vaiTroThanhVien, phamViThanhVien, java.util.UUID.randomUUID(), dongHoThanhVien.instant().plusSeconds(1));
        assertThrows(IllegalArgumentException.class, () -> vongDoiThanhVien.startSession(tacVuNen));
        assertFalse(phienThanhVien.isLoggedOn());
    }

    @Test void idleUnlockRetainsOriginalDeadlineAndSameIdsWithChangedRoleCodeOrPairAreDenied() {
        start();
        Instant hanDung = phienThanhVien.getAbsoluteExpiresAt();
        dongHoThanhVien.advance(Duration.ofMinutes(15));
        assertFalse(vongDoiThanhVien.reauthenticate(authenticated(701, List.of(new RoleChoice(42, "ADMIN", "Same display")), List.of(phamViThanhVien))));
        assertFalse(vongDoiThanhVien.reauthenticate(authenticated(701, List.of(vaiTroThanhVien), List.of(new WorkScopeChoice(11, "Same facility", 22, "Other department")))));
        assertFalse(vongDoiThanhVien.reauthenticate(authenticated(701, List.of(vaiTroThanhVien), List.of(new WorkScopeChoice(12, "Other facility", 21, "Same department")))));
        assertTrue(vongDoiThanhVien.reauthenticate(authenticated(701, List.of(vaiTroThanhVien), List.of(phamViThanhVien))));
        assertEquals(hanDung, phienThanhVien.getAbsoluteExpiresAt());
        assertEquals(PhienVongDoiDichVu.State.ACTIVE, vongDoiThanhVien.evaluate());
    }

    @Test void logoutDuringReauthenticationAuditPreventsLateUnlock() throws Exception {
        CountDownLatch kiemToanDaBatDau = new CountDownLatch(1);
        CountDownLatch hoanTatKiemToan = new CountDownLatch(1);
        AuditRecorder biChan = new AuditRecorder() {
            @Override public void appendIndependently(HeThongKiemToanNhapLieu entry) {
                if (entry.maHanhDong() != KiemToanHanhDongMa.AUTH_REAUTH_SUCCESS) return;
                kiemToanDaBatDau.countDown();
                try { assertTrue(hoanTatKiemToan.await(2, TimeUnit.SECONDS)); }
                catch (InterruptedException ex) { throw new AssertionError(ex); }
            }
        };
        var daBaoVe = new PhienVongDoiDichVu(phienThanhVien,
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)), dongHoThanhVien, biChan);
        daBaoVe.startSession(completed(701, "synthetic.701", "Synthetic employee"));
        dongHoThanhVien.advance(Duration.ofMinutes(15));
        AtomicBoolean daMoKhoa = new AtomicBoolean(true);
        Thread tacVuNen2 = new Thread(() -> daMoKhoa.set(daBaoVe.reauthenticate(authenticated(701, List.of(vaiTroThanhVien), List.of(phamViThanhVien)))));
        tacVuNen2.start();
        try {
            assertTrue(kiemToanDaBatDau.await(2, TimeUnit.SECONDS));
            daBaoVe.clear();
        } finally { hoanTatKiemToan.countDown(); }
        tacVuNen2.join(2000);
        assertFalse(tacVuNen2.isAlive());
        assertFalse(daMoKhoa.get());
        assertFalse(phienThanhVien.isLoggedOn());
    }

    @Test void staleLifecycleCannotAuthorizeOrClearReplacementSession() {
        start();
        var giaTriThayThe = new PhienVongDoiDichVu(phienThanhVien,
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)), dongHoThanhVien, kiemToanThanhVien, Runnable::run);
        giaTriThayThe.startSession(completed(702, "synthetic.702", "Synthetic replacement"));
        assertEquals(PhienVongDoiDichVu.State.LOGGED_OUT, vongDoiThanhVien.evaluate());
        assertTrue(vongDoiThanhVien.currentAuthorizationContext().isEmpty());
        vongDoiThanhVien.clear();
        assertEquals(702, phienThanhVien.getUserId());
        assertEquals(PhienVongDoiDichVu.State.ACTIVE, giaTriThayThe.evaluate());
    }

    @Test void reauthenticationAuditCannotCarryIdleUnlockAcrossAbsoluteBoundary() {
        var vuotQua = new PhienVongDoiDichVu(phienThanhVien,
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)), dongHoThanhVien, new AuditRecorder() {
            @Override public void appendIndependently(HeThongKiemToanNhapLieu entry) {
                if (entry.maHanhDong() == KiemToanHanhDongMa.AUTH_REAUTH_SUCCESS) dongHoThanhVien.advance(Duration.ofSeconds(1));
            }
        }, Runnable::run);
        vuotQua.startSession(completed(701, "synthetic.701", "Synthetic employee"));
        dongHoThanhVien.advance(Duration.ofHours(12).minusSeconds(1));
        assertFalse(vuotQua.reauthenticate(authenticated(701, List.of(vaiTroThanhVien), List.of(phamViThanhVien))));
        assertEquals(PhienVongDoiDichVu.State.LOCKED_ABSOLUTE, vuotQua.evaluate());
        assertTrue(phienThanhVien.isLocked());
    }

    @Test void reauthenticationAndAuditDrainRefuseIoOnEdt() throws Exception {
        start();
        SwingUtilities.invokeAndWait(() -> {
            assertThrows(IllegalStateException.class, () -> vongDoiThanhVien.reauthenticate(authenticated(701, List.of(vaiTroThanhVien), List.of(phamViThanhVien))));
            assertThrows(IllegalStateException.class, () -> vongDoiThanhVien.awaitPendingAudits(Duration.ofSeconds(1)));
        });
    }

    private void start() { vongDoiThanhVien.startSession(completed(701, "synthetic.701", "Nhân viên mẫu")); }
    private vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien completed(int id, String username, String name) {
        return new vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien(id, username, name, vaiTroThanhVien, phamViThanhVien,
                java.util.UUID.randomUUID(), dongHoThanhVien.instant());
    }
    private DaXacThucNguoiDung authenticated(int id, List<RoleChoice> roles, List<WorkScopeChoice> scopes) {
        return new DaXacThucNguoiDung(id, "synthetic." + id, "Nhân viên mẫu", roles, scopes);
    }

    private static class AuditRecorder implements KiemToanWriteConnection {
        private final List<HeThongKiemToanNhapLieu> docLapCacBanGhi = new ArrayList<>();
        private RuntimeException thatBaiThanhVien;

        @Override
        public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) {
            throw new AssertionError("Session transitions must use appendIndependently");
        }

        @Override
        public void appendIndependently(HeThongKiemToanNhapLieu entry) {
            if (thatBaiThanhVien != null) throw thatBaiThanhVien;
            docLapCacBanGhi.add(entry);
        }

        @Override public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) {
            throw new AssertionError("Session transitions must not write medical-record audit events");
        }

        @Override public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) {
            throw new AssertionError("Session transitions must not write medical-record audit events");
        }
    }

    private static final class MutableClock extends Clock {
        private Instant thoiDiemThanhVien;
        private MutableClock(Instant instant) { this.thoiDiemThanhVien = instant; }
        void advance(Duration duration) { thoiDiemThanhVien = thoiDiemThanhVien.plus(duration); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return thoiDiemThanhVien; }
    }
}

package vn.clinicmanagement.application.auth;

import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;
import vn.clinicmanagement.application.auth.interfaces.INhanVienGioiHanDangNhapRepository;
import vn.clinicmanagement.application.auth.interfaces.IXacMinhMatKhau;

import vn.clinicmanagement.application.auth.authenticate.AuthenticateNguoiDungCommand;
import vn.clinicmanagement.application.auth.authenticate.AuthenticateNguoiDungHandler;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthenticateNguoiDungHandlerTest {
    private static final int MA_NHAN_VIEN = 701;
    private static final String TEN_NGUOI_DUNG = "synthetic.user.701";
    private static final String MA_BAM = "synthetic-hash-only";
    private static final String THONG_BAO_KHONG_HOP_LE = "Tên đăng nhập hoặc mật khẩu không đúng.";
    private static final LocalDateTime BAT_DAU = LocalDateTime.of(2026, 1, 15, 8, 0);

    @Test
    void fifthFailureStartsThirtySecondDelayAndFirstFiveFailuresHaveNoDelay() {
        Fixture duLieuKiemThu = new Fixture();

        for (int thatBai = 1; thatBai <= 5; thatBai++) {
            KetQua<DaXacThucNguoiDung> ketQua = duLieuKiemThu.handle("wrong");
            assertInvalid(ketQua);
            assertEquals(thatBai, duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien.soLanThatBai());
            assertEquals(thatBai == 5 ? 30 : 0, duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien.soGiayTre());
            assertEquals(BAT_DAU, duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien.thoiDiemMoCuaSo());
        }

        assertEquals(5, duLieuKiemThu.boXacMinhCacLanGoi.get());
        assertEquals(5, duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien.size());
        for (HeThongKiemToanNhapLieu banGhi : duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien) {
            assertEquals(KiemToanHanhDongMa.AUTH_LOGIN_FAILED, banGhi.maHanhDong());
            assertEquals(KiemToanLyDoMa.AUTH_INVALID, banGhi.maLyDo());
            assertEquals(KiemToanKetQua.FAILURE, banGhi.ketQua());
            assertEquals(MA_NHAN_VIEN, banGhi.idTaiNguyen());
            assertEquals(KiemToanTaiNguyenLoai.EMPLOYEE, banGhi.loaiTaiNguyen());
            assertNull(banGhi.maVaiTro());
            assertNull(banGhi.idMayTram());
        }
    }

    @Test
    void fixedWindowIsHalfOpenAtExactlyFifteenMinutes() {
        Fixture truocRanhGioi = new Fixture();
        truocRanhGioi.gioiHanTanSuat.trangThaiThanhVien = state(BAT_DAU.plusMinutes(14).plusSeconds(59), BAT_DAU, 4,
                BAT_DAU.plusMinutes(14).plusSeconds(59), 0, null);
        assertInvalid(truocRanhGioi.handle("wrong"));
        assertEquals(5, truocRanhGioi.gioiHanTanSuat.trangThaiThanhVien.soLanThatBai());
        assertEquals(30, truocRanhGioi.gioiHanTanSuat.trangThaiThanhVien.soGiayTre());

        Fixture taiRanhGioi = new Fixture();
        taiRanhGioi.gioiHanTanSuat.hienTaiThanhVien = BAT_DAU.plusMinutes(15);
        taiRanhGioi.gioiHanTanSuat.trangThaiThanhVien = state(taiRanhGioi.gioiHanTanSuat.hienTaiThanhVien, BAT_DAU, 4,
                taiRanhGioi.gioiHanTanSuat.hienTaiThanhVien.minusSeconds(1), 0, null);
        assertInvalid(taiRanhGioi.handle("wrong"));
        assertEquals(1, taiRanhGioi.gioiHanTanSuat.trangThaiThanhVien.soLanThatBai());
        assertEquals(taiRanhGioi.gioiHanTanSuat.hienTaiThanhVien, taiRanhGioi.gioiHanTanSuat.trangThaiThanhVien.thoiDiemMoCuaSo());
        assertEquals(0, taiRanhGioi.gioiHanTanSuat.trangThaiThanhVien.soGiayTre());
    }

    @Test
    void activeDelayIsGenericAuditedAndDoesNotVerifyOrMutateState() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien = state(BAT_DAU, BAT_DAU, 5, BAT_DAU, 30, BAT_DAU.plusSeconds(30));
        duLieuKiemThu.gioiHanTanSuat.hienTaiThanhVien = BAT_DAU.plusSeconds(29);
        INhanVienGioiHanDangNhapRepository.Snapshot truoc = duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien;

        KetQua<DaXacThucNguoiDung> ketQua = duLieuKiemThu.handle("correct");

        assertInvalid(ketQua);
        assertEquals(0, duLieuKiemThu.boXacMinhCacLanGoi.get());
        assertEquals(truoc, duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien);
        HeThongKiemToanNhapLieu banGhi = duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_LOGIN_FAILED, banGhi.maHanhDong());
        assertEquals(KiemToanLyDoMa.AUTH_THROTTLED, banGhi.maLyDo());
        assertEquals(KiemToanKetQua.FAILURE, banGhi.ketQua());
        assertNoCredentialMetadata(banGhi);
    }

    @Test
    void expiredDelaysEscalateToCapAndRemainThere() {
        Fixture duLieuKiemThu = new Fixture();
        for (int i = 0; i < 5; i++) assertInvalid(duLieuKiemThu.handle("wrong"));
        assertEquals(30, duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien.soGiayTre());

        for (int doTre : List.of(60, 120, 240, 480, 900, 900)) {
            LocalDateTime thoiDiemDuDieuKien = duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien.thoiDiemDuocPhepTiepTheo();
            duLieuKiemThu.gioiHanTanSuat.hienTaiThanhVien = thoiDiemDuDieuKien.minusSeconds(1);
            INhanVienGioiHanDangNhapRepository.Snapshot truoc = duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien;
            int boXacMinhCacLanGoiTruocCho = duLieuKiemThu.boXacMinhCacLanGoi.get();
            assertInvalid(duLieuKiemThu.handle("correct"));
            assertEquals(truoc, duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien);
            assertEquals(boXacMinhCacLanGoiTruocCho, duLieuKiemThu.boXacMinhCacLanGoi.get());

            duLieuKiemThu.gioiHanTanSuat.hienTaiThanhVien = thoiDiemDuDieuKien;
            assertInvalid(duLieuKiemThu.handle("wrong"));
            assertEquals(doTre, duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien.soGiayTre());
            assertEquals(thoiDiemDuDieuKien, duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien.thoiDiemThatBaiGanNhat());
            assertEquals(thoiDiemDuDieuKien.plusSeconds(doTre), duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien.thoiDiemDuocPhepTiepTheo());
        }
    }

    @Test
    void sequenceExpiresAtTwentyFourHoursAndStartsANewWindow() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.gioiHanTanSuat.hienTaiThanhVien = BAT_DAU.plusHours(24);
        duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien = state(duLieuKiemThu.gioiHanTanSuat.hienTaiThanhVien, BAT_DAU, 5, BAT_DAU, 900,
                duLieuKiemThu.gioiHanTanSuat.hienTaiThanhVien.minusSeconds(1));

        assertInvalid(duLieuKiemThu.handle("wrong"));

        assertEquals(1, duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien.soLanThatBai());
        assertEquals(duLieuKiemThu.gioiHanTanSuat.hienTaiThanhVien, duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien.thoiDiemMoCuaSo());
        assertEquals(0, duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien.soGiayTre());
        assertNull(duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien.thoiDiemDuocPhepTiepTheo());
        assertEquals(1, duLieuKiemThu.boXacMinhCacLanGoi.get());
    }

    @Test
    void successfulVerificationResetsThrottleBeforeRoleAndScopeChecks() {
        Fixture vaiTroNo = new Fixture();
        vaiTroNo.gioiHanTanSuat.trangThaiThanhVien = state(BAT_DAU, BAT_DAU, 5, BAT_DAU, 30, BAT_DAU);
        vaiTroNo.vaiTroNhanVienCo = false;
        vaiTroNo.kiemTraDatLaiTruocPhanCong = true;

        KetQua<DaXacThucNguoiDung> ketQuaNoVaiTro = vaiTroNo.handle("correct");

        assertEquals("AUTH_NO_ROLE", ketQuaNoVaiTro.getError().orElseThrow().ma());
        assertEquals(1, vaiTroNo.gioiHanTanSuat.datLaiCacLanGoi);
        assertEquals(0, vaiTroNo.gioiHanTanSuat.trangThaiThanhVien.soLanThatBai());
        assertEquals(KiemToanHanhDongMa.AUTH_LOGIN_DENIED_NO_ROLE, vaiTroNo.kiemToanThanhVien.cacBanGhiThanhVien.get(0).maHanhDong());

        Fixture phamViNo = new Fixture();
        phamViNo.gioiHanTanSuat.trangThaiThanhVien = state(BAT_DAU, BAT_DAU, 5, BAT_DAU, 30, BAT_DAU);
        phamViNo.phamViNhanVienCo = false;
        phamViNo.kiemTraDatLaiTruocPhanCong = true;
        KetQua<DaXacThucNguoiDung> ketQuaNoPhamVi = phamViNo.handle("correct");
        assertEquals("AUTH_NO_SCOPE", ketQuaNoPhamVi.getError().orElseThrow().ma());
        assertEquals(1, phamViNo.gioiHanTanSuat.datLaiCacLanGoi);
        assertEquals(KiemToanHanhDongMa.AUTH_LOGIN_DENIED_NO_SCOPE, phamViNo.kiemToanThanhVien.cacBanGhiThanhVien.get(0).maHanhDong());
    }

    @Test
    void inactiveOrDeletedAccountNeverVerifiesOrResetsThrottle() {
        for (boolean deleted : List.of(false, true)) {
            Fixture duLieuKiemThu = new Fixture();
            duLieuKiemThu.nhanVienThanhVien.setHoatDong(false);
            if (deleted) duLieuKiemThu.nhanVienThanhVien.softDelete(77);
            duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien = state(BAT_DAU, BAT_DAU, 5, BAT_DAU, 30, BAT_DAU);

            assertInvalid(duLieuKiemThu.handle("correct"));

            assertEquals(0, duLieuKiemThu.boXacMinhCacLanGoi.get());
            assertEquals(0, duLieuKiemThu.gioiHanTanSuat.datLaiCacLanGoi);
            assertEquals(5, duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien.soLanThatBai());
        }
    }

    @Test
    void auditOrThrottlePersistenceFailureFailsClosedAndRollsBackState() {
        Fixture kiemToanThatBai = new Fixture();
        INhanVienGioiHanDangNhapRepository.Snapshot banDau = kiemToanThatBai.gioiHanTanSuat.trangThaiThanhVien;
        kiemToanThatBai.kiemToanThanhVien.thatBaiThanhVien = new IllegalStateException("synthetic audit failure");

        KetQua<DaXacThucNguoiDung> ketQuaKiemToan = kiemToanThatBai.handle("wrong");

        assertUnavailable(ketQuaKiemToan);
        assertEquals(banDau, kiemToanThatBai.gioiHanTanSuat.trangThaiThanhVien);
        assertTrue(kiemToanThatBai.kiemToanThanhVien.cacBanGhiThanhVien.isEmpty());

        Fixture trangThaiThatBai = new Fixture();
        INhanVienGioiHanDangNhapRepository.Snapshot banDauTrangThai = trangThaiThatBai.gioiHanTanSuat.trangThaiThanhVien;
        trangThaiThatBai.gioiHanTanSuat.thatBaiThanhVien = new IllegalStateException("synthetic persistence failure");

        KetQua<DaXacThucNguoiDung> ketQuaTrangThai = trangThaiThatBai.handle("wrong");

        assertUnavailable(ketQuaTrangThai);
        assertEquals(banDauTrangThai, trangThaiThatBai.gioiHanTanSuat.trangThaiThanhVien);
        assertTrue(trangThaiThatBai.kiemToanThanhVien.cacBanGhiThanhVien.isEmpty());
    }

    @Test
    void unknownAndThrottledAccountsShareGenericPublicFailure() {
        Fixture chuaRo = new Fixture();
        chuaRo.nhanVienThanhVien = null;
        Fixture throttled = new Fixture();
        throttled.gioiHanTanSuat.trangThaiThanhVien = state(BAT_DAU, BAT_DAU, 5, BAT_DAU, 30, BAT_DAU.plusSeconds(30));
        throttled.gioiHanTanSuat.hienTaiThanhVien = BAT_DAU;

        KetQua<DaXacThucNguoiDung> ketQuaChuaRo = chuaRo.handle("synthetic-missing");
        KetQua<DaXacThucNguoiDung> ketQuaGioiHan = throttled.handle("correct");

        assertEquals(ketQuaChuaRo.getError().orElseThrow(), ketQuaGioiHan.getError().orElseThrow());
        assertEquals(THONG_BAO_KHONG_HOP_LE, ketQuaGioiHan.getError().orElseThrow().thongDiep());
        assertEquals(0, throttled.boXacMinhCacLanGoi.get());
        assertEquals(KiemToanHanhDongMa.AUTH_LOGIN_FAILED, chuaRo.kiemToanThanhVien.cacBanGhiThanhVien.get(0).maHanhDong());
        assertEquals(KiemToanHanhDongMa.AUTH_LOGIN_FAILED, throttled.kiemToanThanhVien.cacBanGhiThanhVien.get(0).maHanhDong());
        assertEquals(KiemToanLyDoMa.AUTH_THROTTLED, throttled.kiemToanThanhVien.cacBanGhiThanhVien.get(0).maLyDo());
    }

    @Test
    void blankUsernameUsesAnonymousAuditAndClosesOnlyCommandOwnedPasswordBuffer() {
        Fixture duLieuKiemThu = new Fixture();
        char[] benGoiMatKhau = "synthetic-secret".toCharArray();
        AuthenticateNguoiDungCommand trong = new AuthenticateNguoiDungCommand("  \t ", benGoiMatKhau);

        KetQua<DaXacThucNguoiDung> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(trong);

        assertInvalid(ketQua);
        assertEquals(0, duLieuKiemThu.boXacMinhCacLanGoi.get());
        assertEquals(0, duLieuKiemThu.gioiHanTanSuat.trangThaiThanhVien.soLanThatBai());
        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien.size());
        assertNull(duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien.get(0).idNhanVienTacDong());
        assertEquals(KiemToanLyDoMa.AUTH_INVALID, duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien.get(0).maLyDo());
        assertArrayEquals(new char["synthetic-secret".length()], trong.passwordCopy());
        assertArrayEquals("synthetic-secret".toCharArray(), benGoiMatKhau,
                "The command owns and clears a copy without mutating caller memory");

        KetQua<DaXacThucNguoiDung> rongLenh = duLieuKiemThu.boXuLyThanhVien.handle(null);
        assertInvalid(rongLenh);
        assertEquals(2, duLieuKiemThu.kiemToanThanhVien.cacBanGhiThanhVien.size());
    }

    @Test
    void wrongPasswordClearsVerifierCopyAndCommandOwnedPassword() {
        Fixture duLieuKiemThu = new Fixture();
        char[] benGoiMatKhau = "synthetic-secret".toCharArray();
        AuthenticateNguoiDungCommand lenh = new AuthenticateNguoiDungCommand(TEN_NGUOI_DUNG, benGoiMatKhau);

        assertInvalid(duLieuKiemThu.boXuLyThanhVien.handle(lenh));

        assertArrayEquals(new char["synthetic-secret".length()], duLieuKiemThu.matKhauCuoiTruyenBoXacMinh);
        assertArrayEquals(new char["synthetic-secret".length()], lenh.passwordCopy());
        assertArrayEquals("synthetic-secret".toCharArray(), benGoiMatKhau);
    }

    private static INhanVienGioiHanDangNhapRepository.Snapshot state(
            LocalDateTime now, LocalDateTime windowStart, int count,
            LocalDateTime lastFailure, int delay, LocalDateTime nextAllowed) {
        return new INhanVienGioiHanDangNhapRepository.Snapshot(now, windowStart, count, lastFailure, delay, nextAllowed);
    }

    private static void assertInvalid(KetQua<DaXacThucNguoiDung> result) {
        assertTrue(result.isFailure());
        assertEquals("AUTH_INVALID", result.getError().orElseThrow().ma());
        assertEquals(THONG_BAO_KHONG_HOP_LE, result.getError().orElseThrow().thongDiep());
    }

    private static void assertUnavailable(KetQua<DaXacThucNguoiDung> result) {
        assertTrue(result.isFailure());
        assertEquals("AUTH_UNAVAILABLE", result.getError().orElseThrow().ma());
        assertFalse(result.getError().orElseThrow().thongDiep().contains("synthetic"));
    }

    private static void assertNoCredentialMetadata(HeThongKiemToanNhapLieu entry) {
        assertNull(entry.maVaiTro());
        assertNull(entry.idCoSo());
        assertNull(entry.idKhoa());
        assertNull(entry.idMayTram());
    }

    private static NhanVien syntheticEmployee() {
        NhanVien nhanVien = new NhanVien();
        nhanVien.setId(MA_NHAN_VIEN);
        nhanVien.setUsername(TEN_NGUOI_DUNG);
        nhanVien.setHo("Sample");
        nhanVien.setTen("Employee");
        nhanVien.setPasswordHash(MA_BAM);
        nhanVien.setHoatDong(true);
        return nhanVien;
    }

    private static VaiTro role() {
        VaiTro vaiTro = new VaiTro();
        vaiTro.setId(31);
        vaiTro.setTenVaiTro("ADMIN");
        return vaiTro;
    }

    private static NhanVienWorkPhamVi scope() {
        return new NhanVienWorkPhamVi(11, "Synthetic facility", 21, "Synthetic department");
    }

    private static <T> T proxy(Class<T> type, Invocation invocation) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "toString" -> type.getSimpleName() + " synthetic proxy";
                    default -> null;
                };
            }
            return invocation.invoke(method.getName(), args);
        }));
    }

    @FunctionalInterface
    private interface Invocation {
        Object invoke(String method, Object[] args);
    }

    private final class Fixture {
        private NhanVien nhanVienThanhVien = syntheticEmployee();
        private final AtomicInteger boXacMinhCacLanGoi = new AtomicInteger();
        private char[] matKhauCuoiTruyenBoXacMinh;
        private final FakeThrottleStore gioiHanTanSuat = new FakeThrottleStore();
        private final FakeAudit kiemToanThanhVien = new FakeAudit();
        private final FakeTransaction giaoDichThanhVien2 = new FakeTransaction(gioiHanTanSuat, kiemToanThanhVien);
        private boolean matKhauDung;
        private boolean vaiTroNhanVienCo = true;
        private boolean phamViNhanVienCo = true;
        private boolean kiemTraDatLaiTruocPhanCong;
        private final AuthenticateNguoiDungHandler boXuLyThanhVien;

        private Fixture() {
            INhanVienRepository khoLuuTru = proxy(INhanVienRepository.class, (method, args) -> switch (method) {
                case "findTheoTenDangNhap" -> nhanVienThanhVien != null && !nhanVienThanhVien.isDeleted()
                        ? Optional.of(nhanVienThanhVien) : Optional.empty();
                case "findTheoId" -> nhanVienThanhVien != null && !nhanVienThanhVien.isDeleted()
                        ? Optional.of(nhanVienThanhVien) : Optional.empty();
                case "getVaiTroDaPhanCong" -> {
                    if (kiemTraDatLaiTruocPhanCong) {
                        assertEquals(0, gioiHanTanSuat.trangThaiThanhVien.soLanThatBai());
                        assertFalse(giaoDichThanhVien2.hoatDongThanhVien);
                    }
                    yield vaiTroNhanVienCo ? List.of(role()) : List.of();
                }
                case "getPhamViLamViecDaPhanCong" -> phamViNhanVienCo ? List.of(scope()) : List.of();
                case "getTatCa", "getDanhSachBacSiDangHoatDong", "findTheoTieuChi", "getTenVaiTro" -> List.of();
                case "demTheoTieuChi" -> 0;
                case "tonTaiTheoTieuChi" -> false;
                default -> null;
            });
            IXacMinhMatKhau boBam = (password, passwordHash) -> {
                boXacMinhCacLanGoi.incrementAndGet();
                matKhauCuoiTruyenBoXacMinh = password;
                return matKhauDung && MA_BAM.equals(passwordHash)
                        && Arrays.equals(password, "correct".toCharArray());
            };
            boXuLyThanhVien = new AuthenticateNguoiDungHandler(khoLuuTru, gioiHanTanSuat, boBam, giaoDichThanhVien2,
                    kiemToanThanhVien, ClockHolder.DONG_HO);
        }

        private KetQua<DaXacThucNguoiDung> handle(String secret) {
            matKhauDung = "correct".equals(secret);
            char[] cacKyTu = secret.toCharArray();
            return boXuLyThanhVien.handle(new AuthenticateNguoiDungCommand(TEN_NGUOI_DUNG, cacKyTu));
        }
    }

    private static final class FakeThrottleStore implements INhanVienGioiHanDangNhapRepository {
        private LocalDateTime hienTaiThanhVien = BAT_DAU;
        private Snapshot trangThaiThanhVien = new Snapshot(BAT_DAU, null, 0, null, 0, null);
        private int datLaiCacLanGoi;
        private RuntimeException thatBaiThanhVien;

        @Override
        public Optional<Snapshot> lockTaiKhoanDeCapNhat(int employeeId) {
            if (thatBaiThanhVien != null) throw thatBaiThanhVien;
            return Optional.of(new Snapshot(hienTaiThanhVien, trangThaiThanhVien.thoiDiemMoCuaSo(), trangThaiThanhVien.soLanThatBai(),
                    trangThaiThanhVien.thoiDiemThatBaiGanNhat(), trangThaiThanhVien.soGiayTre(), trangThaiThanhVien.thoiDiemDuocPhepTiepTheo()));
        }

        @Override
        public void recordDangNhapThatBai(int employeeId, LocalDateTime windowStartedAt, int failureCount, int delaySeconds) {
            if (thatBaiThanhVien != null) throw thatBaiThanhVien;
            trangThaiThanhVien = new Snapshot(hienTaiThanhVien, windowStartedAt, failureCount, hienTaiThanhVien, delaySeconds,
                    delaySeconds == 0 ? null : hienTaiThanhVien.plusSeconds(delaySeconds));
        }

        @Override
        public void resetTrangThaiDangNhap(int employeeId) {
            if (thatBaiThanhVien != null) throw thatBaiThanhVien;
            datLaiCacLanGoi++;
            trangThaiThanhVien = new Snapshot(hienTaiThanhVien, null, 0, null, 0, null);
        }
    }

    private static final class FakeAudit implements IKiemToanWriteRepository {
        private final List<HeThongKiemToanNhapLieu> cacBanGhiThanhVien = new ArrayList<>();
        private RuntimeException thatBaiThanhVien;

        @Override
        public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {
            if (thatBaiThanhVien != null) throw thatBaiThanhVien;
            cacBanGhiThanhVien.add(entry);
        }

        @Override
        public void recordDocLap(HeThongKiemToanNhapLieu entry) {
            if (thatBaiThanhVien != null) throw thatBaiThanhVien;
            cacBanGhiThanhVien.add(entry);
        }

        @Override
        public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {
            throw new UnsupportedOperationException();
        }
    }

    private static final class FakeTransaction implements ITransactionBoundary {
        private final FakeThrottleStore gioiHanTanSuat;
        private final FakeAudit kiemToanThanhVien;
        private boolean hoatDongThanhVien;

        private FakeTransaction(FakeThrottleStore throttle, FakeAudit audit) {
            this.gioiHanTanSuat = throttle;
            this.kiemToanThanhVien = audit;
        }

        @Override
        public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
            INhanVienGioiHanDangNhapRepository.Snapshot truoc = gioiHanTanSuat.trangThaiThanhVien;
            int datLaiTruoc = gioiHanTanSuat.datLaiCacLanGoi;
            List<HeThongKiemToanNhapLieu> cacKiemToanTruoc = new ArrayList<>(kiemToanThanhVien.cacBanGhiThanhVien);
            hoatDongThanhVien = true;
            try {
                return operation.get();
            } catch (RuntimeException ex) {
                gioiHanTanSuat.trangThaiThanhVien = truoc;
                gioiHanTanSuat.datLaiCacLanGoi = datLaiTruoc;
                kiemToanThanhVien.cacBanGhiThanhVien.clear();
                kiemToanThanhVien.cacBanGhiThanhVien.addAll(cacKiemToanTruoc);
                return KetQua.failure("TRANSACTION_FAILED", "synthetic transaction failure");
            } finally {
                hoatDongThanhVien = false;
            }
        }
    }

    private static final class ClockHolder {
        private static final java.time.Clock DONG_HO = java.time.Clock.fixed(
                Instant.parse("2026-01-15T08:00:00Z"), ZoneOffset.UTC);
    }
}

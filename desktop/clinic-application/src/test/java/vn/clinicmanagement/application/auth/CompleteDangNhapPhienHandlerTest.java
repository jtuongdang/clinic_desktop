package vn.clinicmanagement.application.auth;

import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;

import vn.clinicmanagement.application.auth.complete.CompleteDangNhapPhienCommand;
import vn.clinicmanagement.application.auth.complete.CompleteDangNhapPhienHandler;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.WorkScopeChoice;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompleteDangNhapPhienHandlerTest {
    private static final int TONG_HOP_MA_NHAN_VIEN = 701;
    private static final RoleChoice DA_PHAN_CONG_VAI_TRO_A = new RoleChoice(31, "ADMIN", "Quản trị viên (Admin)");
    private static final RoleChoice DA_PHAN_CONG_VAI_TRO_B = new RoleChoice(42, "DOCTOR", "Bác sĩ điều trị (Doctor Station)");
    private static final WorkScopeChoice DA_PHAN_CONG_PHAM_VI_A = new WorkScopeChoice(11, "Cơ sở mẫu A", 21, "Khoa mẫu A");
    private static final WorkScopeChoice DA_PHAN_CONG_PHAM_VI_B = new WorkScopeChoice(12, "Cơ sở mẫu B", 22, "Khoa mẫu B");
    private static final UUID MA_LIEN_KET = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

    @Test
    void recordsSuccessfulLoginAndAppendsAuthLoginSuccessInsideSameTransactionAfterRoleAndScopeSelection() {
        Fixture duLieuKiemThu = new Fixture();
        DaXacThucNguoiDung nguoiDung = authenticatedUser();

        KetQua<DaHoanTatDangNhapPhien> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(new CompleteDangNhapPhienCommand(
                nguoiDung, DA_PHAN_CONG_VAI_TRO_B, DA_PHAN_CONG_PHAM_VI_B, "synth-workstation-07", MA_LIEN_KET));

        assertTrue(ketQua.isSuccess());
        DaHoanTatDangNhapPhien completed = ketQua.valueOrThrow();
        assertEquals(TONG_HOP_MA_NHAN_VIEN, completed.idNguoiDung());
        assertEquals("synth.user.701", completed.tenTaiKhoan());
        assertEquals("Họ Mẫu Nhân Viên 701", completed.hoTen());
        assertEquals(DA_PHAN_CONG_VAI_TRO_B, completed.vaiTro());
        assertEquals(DA_PHAN_CONG_PHAM_VI_B, completed.phamViLamViec());
        assertEquals(MA_LIEN_KET, completed.maTuongQuan());
        assertEquals(Instant.parse("2026-01-15T08:30:00Z"), completed.thoiDiemDangNhapUTC());

        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien.get());
        assertTrue(duLieuKiemThu.quanLyGiaoDichThanhVien.daXacNhanGiaoDich.get());
        assertFalse(duLieuKiemThu.quanLyGiaoDichThanhVien.daHoanTac.get());
        assertEquals(1, duLieuKiemThu.banGhiDangNhapCacLanGoi.get());
        assertTrue(duLieuKiemThu.dangNhapDaGhiNhanInGiaoDich.get());
        assertEquals(TONG_HOP_MA_NHAN_VIEN, duLieuKiemThu.daGhiNhanMaNhanVien.get());
        assertNotNull(duLieuKiemThu.daGhiNhanDangNhapTai.get());

        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.thuocGiaoDichCacBanGhi.size());
        assertTrue(duLieuKiemThu.kiemToanThanhVien.daGhiTrongGiaoDich.get());
        assertTrue(duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.isEmpty());
        HeThongKiemToanNhapLieu banGhi = duLieuKiemThu.kiemToanThanhVien.thuocGiaoDichCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_LOGIN_SUCCESS, banGhi.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.EMPLOYEE, banGhi.loaiTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, banGhi.ketQua());
        assertNull(banGhi.maLyDo());
        assertEquals(TONG_HOP_MA_NHAN_VIEN, banGhi.idNhanVienTacDong());
        assertEquals("DOCTOR", banGhi.maVaiTro());
        assertEquals(12, banGhi.idCoSo());
        assertEquals(22, banGhi.idKhoa());
        assertEquals(TONG_HOP_MA_NHAN_VIEN, banGhi.idTaiNguyen());
        assertEquals("synth-workstation-07", banGhi.idMayTram());
        assertEquals(MA_LIEN_KET, banGhi.maTuongQuan());
        assertEquals(Instant.parse("2026-01-15T08:30:00Z"), banGhi.thoiDiemPhatSinhUTC());
    }

    @Test
    void rejectsNullOrUnassignedRoleAndScopeWithoutStartingTransactionOrRecordingLogin() {
        Fixture duLieuKiemThu = new Fixture();
        DaXacThucNguoiDung nguoiDung = authenticatedUser();
        RoleChoice vaiTroChuaPhanCong = new RoleChoice(99, "RECEPTION", "Tiếp đón");
        WorkScopeChoice phamViChuaPhanCong = new WorkScopeChoice(99, "Cơ sở khác", 88, "Khoa khác");

        List<CompleteDangNhapPhienCommand> khongHopLeCacLenh = List.of(
                new CompleteDangNhapPhienCommand(nguoiDung, vaiTroChuaPhanCong, DA_PHAN_CONG_PHAM_VI_A),
                new CompleteDangNhapPhienCommand(nguoiDung, DA_PHAN_CONG_VAI_TRO_A, phamViChuaPhanCong));

        assertTrue(duLieuKiemThu.boXuLyThanhVien.handle(null).isFailure());
        assertEquals("AUTH_SELECTION_REQUIRED", duLieuKiemThu.boXuLyThanhVien.handle(
                new CompleteDangNhapPhienCommand(null, DA_PHAN_CONG_VAI_TRO_A, DA_PHAN_CONG_PHAM_VI_A))
                .getError().orElseThrow().ma());
        assertEquals("AUTH_SELECTION_REQUIRED", duLieuKiemThu.boXuLyThanhVien.handle(
                new CompleteDangNhapPhienCommand(nguoiDung, null, DA_PHAN_CONG_PHAM_VI_A))
                .getError().orElseThrow().ma());
        assertEquals("AUTH_SELECTION_REQUIRED", duLieuKiemThu.boXuLyThanhVien.handle(
                new CompleteDangNhapPhienCommand(nguoiDung, DA_PHAN_CONG_VAI_TRO_A, null))
                .getError().orElseThrow().ma());
        KetQua<DaHoanTatDangNhapPhien> ketQuaKhongHopLeVaiTro = duLieuKiemThu.boXuLyThanhVien.handle(khongHopLeCacLenh.get(0));
        KetQua<DaHoanTatDangNhapPhien> ketQuaKhongHopLePhamVi = duLieuKiemThu.boXuLyThanhVien.handle(khongHopLeCacLenh.get(1));
        assertTrue(ketQuaKhongHopLeVaiTro.isFailure());
        assertEquals("AUTH_INVALID_ROLE_SELECTION", ketQuaKhongHopLeVaiTro.getError().orElseThrow().ma());
        assertTrue(ketQuaKhongHopLePhamVi.isFailure());
        assertEquals("AUTH_INVALID_SCOPE_SELECTION", ketQuaKhongHopLePhamVi.getError().orElseThrow().ma());
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien.get());
        assertEquals(0, duLieuKiemThu.banGhiDangNhapCacLanGoi.get());
        assertTrue(duLieuKiemThu.kiemToanThanhVien.thuocGiaoDichCacBanGhi.isEmpty());
        assertTrue(duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.isEmpty());
    }

    @Test
    void rejectsRoleOrScopeRevokedAfterPasswordAuthentication() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.daPhanCongCacPhamVi = List.of(new NhanVienWorkPhamVi(11, "Cơ sở mẫu A", 21, "Khoa mẫu A"));

        KetQua<DaHoanTatDangNhapPhien> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(new CompleteDangNhapPhienCommand(
                authenticatedUser(), DA_PHAN_CONG_VAI_TRO_A, DA_PHAN_CONG_PHAM_VI_B));

        assertTrue(ketQua.isFailure());
        assertEquals("AUTH_INVALID_SELECTION", ketQua.getError().orElseThrow().ma());
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien.get());
        assertEquals(0, duLieuKiemThu.banGhiDangNhapCacLanGoi.get());
        assertTrue(duLieuKiemThu.kiemToanThanhVien.thuocGiaoDichCacBanGhi.isEmpty());
    }

    @Test
    void auditFailureRollsBackLastLoginAndPreventsSessionCreation() {
        Fixture duLieuKiemThu = new Fixture();
        String thatBaiDauDanhDau = "synthetic audit exception marker synth.user.701 synthetic-password-marker";
        duLieuKiemThu.kiemToanThanhVien.thatBaiThanhVien = new IllegalStateException(thatBaiDauDanhDau);

        KetQua<DaHoanTatDangNhapPhien> ketQua;
        try (CapturedDiagnostics chanDoan = new CapturedDiagnostics()) {
            ketQua = duLieuKiemThu.boXuLyThanhVien.handle(new CompleteDangNhapPhienCommand(
                    authenticatedUser(), DA_PHAN_CONG_VAI_TRO_A, DA_PHAN_CONG_PHAM_VI_A, "synth-workstation-07", MA_LIEN_KET));
            assertEquals(1, chanDoan.cacThongBaoThanhVien2.size());
            String thongBao = chanDoan.cacThongBaoThanhVien2.get(0);
            assertTrue(thongBao.contains("operation=COMPLETE_LOGIN_SESSION result=AUTH_UNAVAILABLE"));
            assertTrue(thongBao.contains("correlationId=" + MA_LIEN_KET));
            assertFalse(thongBao.contains(thatBaiDauDanhDau));
            assertFalse(thongBao.contains("synth.user.701"));
            assertFalse(thongBao.contains("synthetic-password-marker"));
        }

        assertTrue(ketQua.isFailure());
        KetQua.ApplicationError loi = ketQua.getError().orElseThrow();
        assertEquals("AUTH_UNAVAILABLE", loi.ma());
        assertFalse(loi.thongDiep().contains("synth.user.701"));
        assertFalse(loi.thongDiep().contains("synthetic audit failure"));
        assertFalse(loi.thongDiep().contains("synthetic-password-marker"));
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien.get());
        assertTrue(duLieuKiemThu.quanLyGiaoDichThanhVien.daHoanTac.get());
        assertFalse(duLieuKiemThu.quanLyGiaoDichThanhVien.daXacNhanGiaoDich.get());
        assertNull(duLieuKiemThu.thoiDiemDangNhapDaXacNhan.get());
    }

    @Test
    void invalidRoleAndScopeSelectionsDoNotEmitUnexpectedDiagnostics() {
        Fixture duLieuKiemThu = new Fixture();
        try (CapturedDiagnostics chanDoan = new CapturedDiagnostics()) {
            duLieuKiemThu.boXuLyThanhVien.handle(new CompleteDangNhapPhienCommand(
                    authenticatedUser(), new RoleChoice(99, "OTHER", "Vai trò khác"), DA_PHAN_CONG_PHAM_VI_A));
            duLieuKiemThu.boXuLyThanhVien.handle(new CompleteDangNhapPhienCommand(
                    authenticatedUser(), DA_PHAN_CONG_VAI_TRO_A,
                    new WorkScopeChoice(99, "Cơ sở khác", 88, "Khoa khác")));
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

        private CapturedDiagnostics() {
            boGhiNhatKyThanhVien.addHandler(boXuLyThanhVien);
        }

        @Override public void close() {
            boGhiNhatKyThanhVien.removeHandler(boXuLyThanhVien);
        }
    }

    private static DaXacThucNguoiDung authenticatedUser() {
        return new DaXacThucNguoiDung(
                TONG_HOP_MA_NHAN_VIEN,
                "synth.user.701",
                "Họ Mẫu Nhân Viên 701",
                List.of(DA_PHAN_CONG_VAI_TRO_A, DA_PHAN_CONG_VAI_TRO_B),
                List.of(DA_PHAN_CONG_PHAM_VI_A, DA_PHAN_CONG_PHAM_VI_B));
    }

    private static final class Fixture {
        private final AtomicInteger banGhiDangNhapCacLanGoi = new AtomicInteger();
        private final AtomicBoolean dangNhapDaGhiNhanInGiaoDich = new AtomicBoolean(false);
        private final AtomicReference<Integer> daGhiNhanMaNhanVien = new AtomicReference<>();
        private final AtomicReference<LocalDateTime> daGhiNhanDangNhapTai = new AtomicReference<>();
        private final AtomicReference<LocalDateTime> thoiDiemDangNhapDaXacNhan = new AtomicReference<>();
        private List<NhanVienWorkPhamVi> daPhanCongCacPhamVi = List.of(
                new NhanVienWorkPhamVi(11, "Cơ sở mẫu A", 21, "Khoa mẫu A"),
                new NhanVienWorkPhamVi(12, "Cơ sở mẫu B", 22, "Khoa mẫu B"));
        private final RollbackAwareTransactionProbe quanLyGiaoDichThanhVien = new RollbackAwareTransactionProbe(
                () -> thoiDiemDangNhapDaXacNhan.set(daGhiNhanDangNhapTai.get()),
                () -> thoiDiemDangNhapDaXacNhan.set(null));
        private final TransactionalAuditProbe kiemToanThanhVien = new TransactionalAuditProbe(quanLyGiaoDichThanhVien.hoatDongThanhVien);
        private final CompleteDangNhapPhienHandler boXuLyThanhVien;

        private Fixture() {
            INhanVienRepository cacNhanVien = (INhanVienRepository) Proxy.newProxyInstance(
                    INhanVienRepository.class.getClassLoader(),
                    new Class<?>[]{INhanVienRepository.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "recordDangNhapThanhCong" -> {
                            banGhiDangNhapCacLanGoi.incrementAndGet();
                            dangNhapDaGhiNhanInGiaoDich.set(quanLyGiaoDichThanhVien.hoatDongThanhVien.get());
                            daGhiNhanMaNhanVien.set((Integer) args[0]);
                            daGhiNhanDangNhapTai.set((LocalDateTime) args[1]);
                            yield null;
                        }
                        case "findTheoId" -> {
                            NhanVien nhanVien = new NhanVien();
                            nhanVien.setId(TONG_HOP_MA_NHAN_VIEN);
                            nhanVien.setUsername("synth.user.701");
                            nhanVien.setHoatDong(true);
                            yield Optional.of(nhanVien);
                        }
                        case "findTheoTenDangNhap" -> Optional.empty();
                        case "getTatCa", "getDanhSachBacSiDangHoatDong", "findTheoTieuChi", "getTenVaiTro" -> List.of();
                        case "getVaiTroDaPhanCong" -> List.of(role(31, "ADMIN"), role(42, "DOCTOR"));
                        case "getPhamViLamViecDaPhanCong" -> daPhanCongCacPhamVi;
                        case "tonTaiTheoTieuChi" -> false;
                        case "demTheoTieuChi" -> 0;
                        default -> null;
                    });
            boXuLyThanhVien = new CompleteDangNhapPhienHandler(
                    cacNhanVien,
                    quanLyGiaoDichThanhVien,
                    kiemToanThanhVien,
                    Clock.fixed(Instant.parse("2026-01-15T08:30:00Z"), ZoneOffset.UTC));
        }

        private static VaiTro role(int id, String code) {
            VaiTro vaiTro = new VaiTro();
            vaiTro.setId(id);
            vaiTro.setTenVaiTro(code);
            return vaiTro;
        }
    }

    private static final class TransactionalAuditProbe implements IKiemToanWriteRepository {
        private final AtomicBoolean giaoDichHoatDong;
        private final AtomicBoolean daGhiTrongGiaoDich = new AtomicBoolean(false);
        private final List<HeThongKiemToanNhapLieu> thuocGiaoDichCacBanGhi = new ArrayList<>();
        private final List<HeThongKiemToanNhapLieu> docLapCacBanGhi = new ArrayList<>();
        private RuntimeException thatBaiThanhVien;

        private TransactionalAuditProbe(AtomicBoolean transactionActive) {
            this.giaoDichHoatDong = transactionActive;
        }

        @Override
        public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {
            daGhiTrongGiaoDich.set(giaoDichHoatDong.get());
            if (thatBaiThanhVien != null) throw thatBaiThanhVien;
            thuocGiaoDichCacBanGhi.add(entry);
        }

        @Override
        public void recordDocLap(HeThongKiemToanNhapLieu entry) {
            if (thatBaiThanhVien != null) throw thatBaiThanhVien;
            docLapCacBanGhi.add(entry);
        }

        @Override
        public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {
            throw new UnsupportedOperationException("Medical record audit is not used by login tests.");
        }

        @Override
        public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {
            throw new UnsupportedOperationException("Medical record audit is not used by login tests.");
        }
    }

    private static final class RollbackAwareTransactionProbe implements ITransactionBoundary {
        private final AtomicInteger cacLanGoiThanhVien = new AtomicInteger();
        private final AtomicBoolean hoatDongThanhVien = new AtomicBoolean(false);
        private final AtomicBoolean daXacNhanGiaoDich = new AtomicBoolean(false);
        private final AtomicBoolean daHoanTac = new AtomicBoolean(false);
        private final Runnable batXacNhanGiaoDich;
        private final Runnable batHoanTac;

        private RollbackAwareTransactionProbe(Runnable onCommit, Runnable onRollback) {
            this.batXacNhanGiaoDich = onCommit;
            this.batHoanTac = onRollback;
        }

        @Override
        public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
            cacLanGoiThanhVien.incrementAndGet();
            hoatDongThanhVien.set(true);
            try {
                KetQua<T> ketQua = operation.get();
                if (ketQua != null && ketQua.isSuccess()) {
                    daXacNhanGiaoDich.set(true);
                    batXacNhanGiaoDich.run();
                } else {
                    daHoanTac.set(true);
                    batHoanTac.run();
                }
                return ketQua;
            } catch (RuntimeException ex) {
                daHoanTac.set(true);
                batHoanTac.run();
                throw ex;
            } finally {
                hoatDongThanhVien.set(false);
            }
        }
    }
}

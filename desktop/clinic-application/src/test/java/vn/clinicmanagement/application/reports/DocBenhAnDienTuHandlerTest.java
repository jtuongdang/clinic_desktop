package vn.clinicmanagement.application.reports;

import vn.clinicmanagement.application.reports.emr.DocBenhAnDienTuHandler;
import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong.ActiveSession;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.examination.lock.KhoaEMRBienNhan;
import vn.clinicmanagement.application.examination.lock.KhoaEMRCommand;
import vn.clinicmanagement.application.reports.emr.DocBenhAnDienTuHandler.Action;
import vn.clinicmanagement.application.reports.interfaces.IDocBenhAnDienTu.RecordData;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

final class DocBenhAnDienTuHandlerTest {
    private static final UUID MA_PHIEN = UUID.randomUUID();
    private static final PhanQuyenNguCanh BAC_SI_THANH_VIEN = new PhanQuyenNguCanh(10, 2, "DOCTOR", 1, 5, MA_PHIEN);
    private static final PhanQuyenNguCanh THU_NGAN_THANH_VIEN = new PhanQuyenNguCanh(11, 3, "CASHIER", 1, 5, MA_PHIEN);

    @Test
    void viewExposesCanLockForCompletedUnlockedVisitAndLockDelegatesWithSignature() {
        var captured = new AtomicReference<KhoaEMRCommand>();
        var boXuLy = new DocBenhAnDienTuHandler(
                (v, f, d) -> v == 42 && f == 1 && d == 5 ? record("HOAN_THANH", false) : null,
                allowAllAuth(BAC_SI_THANH_VIEN), noopAudit(),
                cmd -> {
                    captured.set(cmd);
                    return KetQua.success(new KhoaEMRBienNhan(cmd.idLuotKham(), true, LocalDateTime.now(), cmd.idBacSi(), cmd.chuKy()));
                });

        var khungHienThi = boXuLy.handle(42, BAC_SI_THANH_VIEN, actor(BAC_SI_THANH_VIEN), Action.VIEW).valueOrThrow();
        assertTrue(khungHienThi.canKhoa());

        var daKhoa = boXuLy.lock(42, BAC_SI_THANH_VIEN, actor(BAC_SI_THANH_VIEN));
        assertTrue(daKhoa.isSuccess());
        assertNotNull(captured.get());
        assertEquals(42, captured.get().idLuotKham());
        assertEquals(10, captured.get().idBacSi());
        assertTrue(captured.get().chuKy().startsWith("SIGNED:DOCTOR#10@"));
    }

    @Test
    void lockRejectsNonCompletedAlreadyLockedOutOfScopeAndNonDoctorRole() {
        var boXuLy = new DocBenhAnDienTuHandler(
                (v, f, d) -> switch (v) {
                    case 1 -> record("DANG_KHAM", false);
                    case 2 -> record("HOAN_THANH", true);
                    case 3 -> f == 1 && d == 5 ? record("HOAN_THANH", false) : null;
                    default -> null;
                },
                allowAllAuth(BAC_SI_THANH_VIEN), noopAudit(),
                cmd -> KetQua.success(new KhoaEMRBienNhan(cmd.idLuotKham(), true, LocalDateTime.now(), cmd.idBacSi(), cmd.chuKy())));

        assertEquals("INVALID_STATE", boXuLy.lock(1, BAC_SI_THANH_VIEN, actor(BAC_SI_THANH_VIEN)).getErrorCode().orElseThrow());
        assertEquals("EMR_ALREADY_LOCKED", boXuLy.lock(2, BAC_SI_THANH_VIEN, actor(BAC_SI_THANH_VIEN)).getErrorCode().orElseThrow());
        assertEquals("EMR_NOT_FOUND", boXuLy.lock(99, BAC_SI_THANH_VIEN, actor(BAC_SI_THANH_VIEN)).getErrorCode().orElseThrow());
        assertEquals("AUTHORIZATION_DENIED", boXuLy.lock(3, THU_NGAN_THANH_VIEN, actor(THU_NGAN_THANH_VIEN)).getErrorCode().orElseThrow());
    }

    private static RecordData record(String status, boolean locked) {
        var doc = new PhieuInLamSangDTO.MedicalRecordData(
                "BN", "BN-1", "1990", "Nam", "", "", "BA-1", "", "", "", "", "", "", "", "Tóm tắt");
        return new RecordData(doc, status, locked, true, "Cơ sở A");
    }

    private static KiemToanTacNhanNguCanh actor(PhanQuyenNguCanh ctx) {
        return new KiemToanTacNhanNguCanh(ctx.idNhanVien(), ctx.idVaiTro(), ctx.maVaiTro(),
                ctx.idCoSo(), ctx.idKhoa(), "DESKTOP", UUID.randomUUID());
    }

    private static PhanQuyenDichVu allowAllAuth(PhanQuyenNguCanh ctx) {
        var phien = new ActiveSession(ctx.idPhien(), ctx.idNhanVien(), ctx.idVaiTro(), ctx.maVaiTro(),
                ctx.idCoSo(), ctx.idKhoa(), true, true, true);
        var nv = new NhanVien();
        nv.setId(ctx.idNhanVien());
        nv.setHoatDong(true);
        var vaiTro = new VaiTro();
        vaiTro.setId(ctx.idVaiTro());
        vaiTro.setTenVaiTro(ctx.maVaiTro());
        var empRepo = (INhanVienRepository) Proxy.newProxyInstance(
                INhanVienRepository.class.getClassLoader(), new Class<?>[]{INhanVienRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findTheoId" -> Optional.of(nv);
                    case "getVaiTroDaPhanCong" -> List.of(vaiTro);
                    case "getPhamViLamViecDaPhanCong" -> List.of(new NhanVienWorkPhamVi(ctx.idCoSo(), "A", ctx.idKhoa(), "K1"));
                    default -> null;
                });
        var sysRepo = new IHeThongRepository() {
            @Override
            public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int id) {
                MaTranPhanQuyen khungHienThi = new MaTranPhanQuyen();
                khungHienThi.setMaVaiTro(ctx.idVaiTro());
                khungHienThi.setPhanHe("EMR");
                khungHienThi.setHanhDong(HanhDongQuyen.XEM);
                khungHienThi.setDuocPhep(true);
                khungHienThi.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
                MaTranPhanQuyen in = new MaTranPhanQuyen();
                in.setMaVaiTro(ctx.idVaiTro());
                in.setPhanHe("EMR");
                in.setHanhDong(HanhDongQuyen.IN);
                in.setDuocPhep(true);
                in.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
                MaTranPhanQuyen ky = new MaTranPhanQuyen();
                ky.setMaVaiTro(ctx.idVaiTro()); ky.setPhanHe("BENH_AN_DIEN_TU");
                ky.setHanhDong(HanhDongQuyen.KY); ky.setDuocPhep(true); ky.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
                MaTranPhanQuyen khoa = new MaTranPhanQuyen();
                khoa.setMaVaiTro(ctx.idVaiTro()); khoa.setPhanHe("BENH_AN_DIEN_TU");
                khoa.setHanhDong(HanhDongQuyen.KHOA_BENH_AN); khoa.setDuocPhep(true);
                khoa.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
                return List.of(khungHienThi, in, ky, khoa);
            }

            @Override
            public Optional<String> getGiaTriThamSoHeThong(String key) {
                return Optional.empty();
            }
        };
        return new PhanQuyenDichVu(id -> Optional.of(phien), empRepo, sysRepo);
    }

    private static IKiemToanWriteRepository noopAudit() {
        return (IKiemToanWriteRepository) Proxy.newProxyInstance(
                IKiemToanWriteRepository.class.getClassLoader(), new Class<?>[]{IKiemToanWriteRepository.class},
                (proxy, method, args) -> null);
    }
}

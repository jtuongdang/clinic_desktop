package vn.clinicmanagement.application.patienthistory;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import vn.clinicmanagement.application.patienthistory.save.SaveBenhNhanTienSuCommand;
import vn.clinicmanagement.application.patienthistory.save.SaveBenhNhanTienSuHandler;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.common.enums.*;
import vn.clinicmanagement.domain.identity.*;
import vn.clinicmanagement.domain.patient.*;
import vn.clinicmanagement.domain.repositories.*;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.util.*;
import java.util.function.Supplier;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.*;

class SaveBenhNhanTienSuHandlerTest {
    private static final int BENH_NHAN = 52, LICH_SU = 1091, NHAN_VIEN = 17, VAI_TRO = 4, CO_SO_THANH_VIEN = 3, KHOA_THANH_VIEN = 8;
    private static final UUID PHIEN = UUID.fromString("a43eeb1d-7e98-4ceb-8b84-903a1fdab203");
    private static final UUID LIEN_KET = UUID.fromString("0b8a0d60-0cc7-4fc8-9534-754f5f0e0017");

    @Test
    void createsOnlyApprovedCategoriesUsingTrustedScopeAndAuditsWithinTransaction() {
        for (LoaiTienSu danhMuc : List.of(LoaiTienSu.BENH_NEN, LoaiTienSu.DI_UNG, LoaiTienSu.PHAU_THUAT)) {
            Fixture f = new Fixture();
            KetQua<BenhNhanTienSuBienNhan> ketQua = f.handler().handle(f.command(null, null, danhMuc, "synthetic narrative"));
            assertTrue(ketQua.isSuccess());
            assertEquals(CO_SO_THANH_VIEN, f.daChen.getMaCoSo());
            assertEquals(KHOA_THANH_VIEN, f.daChen.getMaKhoa());
            assertEquals(NHAN_VIEN, f.daChen.getCreatedBy());
            assertArrayEquals(new int[]{BENH_NHAN, CO_SO_THANH_VIEN, KHOA_THANH_VIEN}, f.phamViBenhNhan);
            assertTrue(f.kiemToanThanhVien.inGiaoDich);
            assertEquals(KiemToanHanhDongMa.PATIENT_UPDATED, f.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
            assertEquals(KiemToanTaiNguyenLoai.PATIENT, f.kiemToanThanhVien.banGhiThanhVien2.loaiTaiNguyen());
            assertEquals(BENH_NHAN, f.kiemToanThanhVien.banGhiThanhVien2.idTaiNguyen());
            assertEquals(LIEN_KET, f.kiemToanThanhVien.banGhiThanhVien2.maTuongQuan());
            assertTrue(f.quanLyGiaoDichThanhVien.kiemToanNamTrongGiaoDich);
            assertFalse(f.kiemToanThanhVien.banGhiThanhVien2.toString().contains("synthetic narrative"));
        }
    }

    @Test
    void updatesOnlyExactActiveRowAndPreservesCreationAndOwnershipMetadata() {
        Fixture f = new Fixture();
        TienSuBenh dong = history(CO_SO_THANH_VIEN, KHOA_THANH_VIEN, BENH_NHAN, false, 2L);
        dong.setCreatedBy(6);
        dong.setId(LICH_SU);
        f.hienCo = dong;
        KetQua<BenhNhanTienSuBienNhan> ketQua = f.handler().handle(f.command(LICH_SU, 2L, LoaiTienSu.DI_UNG, "updated synthetic"));
        assertTrue(ketQua.isSuccess());
        assertEquals(6, f.daCapNhat.getCreatedBy());
        assertEquals(NHAN_VIEN, f.daCapNhat.getUpdatedBy());
        assertEquals(CO_SO_THANH_VIEN, f.daCapNhat.getMaCoSo());
        assertEquals(KHOA_THANH_VIEN, f.daCapNhat.getMaKhoa());
        assertEquals(2L, f.phienBanCapNhatMongDoi);
    }

    @Test
    void rejectsInvalidPayloadBeforeAnyAuthorizationOrPatientAccess() {
        for (SaveBenhNhanTienSuCommand lenh : List.of(
                new SaveBenhNhanTienSuCommand(0, null, null, LoaiTienSu.DI_UNG, "x", context(), actor()),
                new SaveBenhNhanTienSuCommand(BENH_NHAN, -1, 1L, LoaiTienSu.DI_UNG, "x", context(), actor()),
                new SaveBenhNhanTienSuCommand(BENH_NHAN, null, null, LoaiTienSu.TIEN_SU_GIA_DINH, "x", context(), actor()),
                new SaveBenhNhanTienSuCommand(BENH_NHAN, null, null, null, "x", context(), actor()),
                new SaveBenhNhanTienSuCommand(BENH_NHAN, null, null, LoaiTienSu.DI_UNG, " ", context(), actor()),
                new SaveBenhNhanTienSuCommand(BENH_NHAN, null, null, LoaiTienSu.DI_UNG, null, context(), actor()),
                new SaveBenhNhanTienSuCommand(BENH_NHAN, null, null, LoaiTienSu.DI_UNG, "x".repeat(1001), context(), actor()))) {
            Fixture f = new Fixture();
            assertTrue(f.handler().handle(lenh).isFailure());
            assertEquals(0, f.xacThucThanhVien.cacLanTraCuuThanhVien);
            assertEquals(0, f.benhNhanCacLanDoc);
            assertNull(f.daChen);
        }
    }

    @Test
    void rejectsMissingOrInvalidContextsBeforePatientAccess() {
        Fixture f = new Fixture();
        SaveBenhNhanTienSuCommand conThieuCacNguCanh = new SaveBenhNhanTienSuCommand(
                BENH_NHAN, null, null, LoaiTienSu.DI_UNG, "synthetic", null, null);
        assertTrue(f.handler().handle(conThieuCacNguCanh).isFailure());
        assertEquals(0, f.xacThucThanhVien.cacLanTraCuuThanhVien);
        assertEquals(0, f.benhNhanCacLanDoc);
        assertNull(f.daChen);

        f = new Fixture();
        SaveBenhNhanTienSuCommand khongHopLePhien = new SaveBenhNhanTienSuCommand(
                BENH_NHAN, null, null, LoaiTienSu.DI_UNG, "synthetic",
                new PhanQuyenNguCanh(NHAN_VIEN, VAI_TRO, "DOCTOR", CO_SO_THANH_VIEN, KHOA_THANH_VIEN, null), actor());
        assertTrue(f.handler().handle(khongHopLePhien).isFailure());
        assertEquals(0, f.xacThucThanhVien.cacLanTraCuuThanhVien);
        assertEquals(0, f.benhNhanCacLanDoc);
        assertNull(f.daChen);
    }

    @Test
    void deniesNonDoctorMissingGrantMismatchedActorAndWrongPatientScopeBeforeMutation() {
        Fixture f = new Fixture();
        f.maVaiTroThanhVien2 = "RECEPTIONIST";
        assertDeniedWithoutMutation(f);
        f = new Fixture();
        f.capQuyenThanhVien = false;
        assertDeniedWithoutMutation(f);
        f = new Fixture();
        f.xacThucThanhVien.hoatDongThanhVien = false;
        assertDeniedWithoutMutation(f);
        f = new Fixture();
        f.xacThucThanhVien.phienKhoa = KHOA_THANH_VIEN + 1;
        assertDeniedWithoutMutation(f);
        f = new Fixture();
        assertTrue(f.handler().handle(new SaveBenhNhanTienSuCommand(BENH_NHAN, null, null, LoaiTienSu.DI_UNG,
                "synthetic", context(), new KiemToanTacNhanNguCanh(NHAN_VIEN, VAI_TRO, "DOCTOR", CO_SO_THANH_VIEN + 1,
                KHOA_THANH_VIEN, null, LIEN_KET))).isFailure());
        assertEquals(0, f.xacThucThanhVien.cacLanTraCuuThanhVien);
        f = new Fixture();
        f.phamViBenhNhanIn = false;
        assertDeniedWithoutMutation(f);
    }

    @Test
    void deniesMissingLegacyDeletedWrongPatientAndWrongScopeRowsOnUpdate() {
        for (TienSuBenh existing : Arrays.asList(null, history(null, null, BENH_NHAN, false, 2L),
                history(CO_SO_THANH_VIEN, KHOA_THANH_VIEN, BENH_NHAN, true, 2L), history(CO_SO_THANH_VIEN, KHOA_THANH_VIEN, BENH_NHAN + 1, false, 2L),
                history(CO_SO_THANH_VIEN + 1, KHOA_THANH_VIEN, BENH_NHAN, false, 2L))) {
            Fixture f = new Fixture();
            if (existing != null) existing.setId(LICH_SU);
            f.hienCo = existing;
            assertDeniedWithoutMutation(f, f.command(LICH_SU, 2L, LoaiTienSu.BENH_NEN, "synthetic"));
        }
    }

    @Test
    void auditFailureRollsBackAndReturnsNoSuccessReceipt() {
        Fixture f = new Fixture();
        f.kiemToanThanhVien.thatBaiThanhVien = true;
        KetQua<BenhNhanTienSuBienNhan> ketQua = f.handler().handle(f.command(null, null, LoaiTienSu.DI_UNG, "synthetic"));
        assertTrue(ketQua.isFailure());
        assertTrue(f.quanLyGiaoDichThanhVien.thayDoiDaDuocChuanBi);
        assertTrue(f.quanLyGiaoDichThanhVien.daHoanTac);
        assertFalse(f.quanLyGiaoDichThanhVien.daXacNhanThayDoi);
        assertNull(f.quanLyGiaoDichThanhVien.giaTriDaXacNhan);
    }

    private static void assertDeniedWithoutMutation(Fixture f) {
        assertDeniedWithoutMutation(f, f.command(null, null, LoaiTienSu.DI_UNG, "synthetic"));
    }

    private static void assertDeniedWithoutMutation(Fixture f, SaveBenhNhanTienSuCommand command) {
        assertTrue(f.handler().handle(command).isFailure());
        assertNull(f.daChen);
        assertNull(f.daCapNhat);
    }

    private static TienSuBenh history(Integer facility, Integer department, int patient, boolean deleted, long version) {
        TienSuBenh dong = new TienSuBenh();
        dong.setMaBenhNhan(patient);
        dong.setLoaiTienSu(LoaiTienSu.DI_UNG);
        dong.setMoTa("synthetic history");
        dong.setOwnershipScope(facility, department);
        dong.setDeleted(deleted);
        dong.setVersion(version);
        return dong;
    }

    private static PhanQuyenNguCanh context() { return new PhanQuyenNguCanh(NHAN_VIEN, VAI_TRO, "DOCTOR", CO_SO_THANH_VIEN, KHOA_THANH_VIEN, PHIEN); }
    private static KiemToanTacNhanNguCanh actor() { return new KiemToanTacNhanNguCanh(NHAN_VIEN, VAI_TRO, "DOCTOR", CO_SO_THANH_VIEN, KHOA_THANH_VIEN, null, LIEN_KET); }

    private static final class Fixture {
        String maVaiTroThanhVien2 = "DOCTOR";
        boolean capQuyenThanhVien = true, phamViBenhNhanIn = true;
        int xacThucCacLanTraCuu, benhNhanCacLanDoc;
        int[] phamViBenhNhan;
        TienSuBenh daChen, daCapNhat, hienCo;
        long phienBanCapNhatMongDoi;
        final AuthFixture xacThucThanhVien = new AuthFixture();
        final TransactionFixture quanLyGiaoDichThanhVien = new TransactionFixture();
        final AuditFixture kiemToanThanhVien = new AuditFixture(quanLyGiaoDichThanhVien);
        final ITienSuBenhRepository cacLichSuThanhVien = (ITienSuBenhRepository) Proxy.newProxyInstance(
                ITienSuBenhRepository.class.getClassLoader(), new Class<?>[]{ITienSuBenhRepository.class}, (p, m, a) -> switch (m.getName()) {
                    case "findTienSuHieuLucTheoIdTrongPhamVi" -> Optional.ofNullable(hienCo);
                    case "them" -> { daChen = (TienSuBenh) a[0]; daChen.setId(101); quanLyGiaoDichThanhVien.thayDoiDaDuocChuanBi = true; yield daChen; }
                    case "capNhat" -> { daCapNhat = (TienSuBenh) a[0]; phienBanCapNhatMongDoi = (long) a[1]; quanLyGiaoDichThanhVien.thayDoiDaDuocChuanBi = true; yield true; }
                    default -> null;
                });
        final IBenhNhanRepository cacBenhNhanThanhVien = (IBenhNhanRepository) Proxy.newProxyInstance(
                IBenhNhanRepository.class.getClassLoader(), new Class<?>[]{IBenhNhanRepository.class}, (p, m, a) -> {
                    if (m.getName().equals("findTheoIdTrongPhamVi")) { benhNhanCacLanDoc++; phamViBenhNhan = new int[]{(int) a[0], (int) a[1], (int) a[2]}; BenhNhan benhNhan = new BenhNhan(); benhNhan.setId(BENH_NHAN); return phamViBenhNhanIn ? Optional.of(benhNhan) : Optional.empty(); }
                    return null;
                });
        SaveBenhNhanTienSuHandler handler() { xacThucThanhVien.maVaiTroThanhVien2 = maVaiTroThanhVien2; xacThucThanhVien.capQuyenThanhVien = capQuyenThanhVien; return new SaveBenhNhanTienSuHandler(cacLichSuThanhVien, cacBenhNhanThanhVien, xacThucThanhVien.service(), quanLyGiaoDichThanhVien, kiemToanThanhVien); }
        SaveBenhNhanTienSuCommand command(Integer historyId, Long version, LoaiTienSu category, String narrative) {
            return new SaveBenhNhanTienSuCommand(BENH_NHAN, historyId, version, category, narrative, context(), actor());
        }
    }

    private static final class TransactionFixture implements ITransactionBoundary {
        boolean daHoanTac, hienTaiThanhVien2, kiemToanNamTrongGiaoDich, thayDoiDaDuocChuanBi, daXacNhanThayDoi;
        Object giaTriDaXacNhan;
        @Override public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> work) {
            hienTaiThanhVien2 = true;
            KetQua<T> ketQua;
            try { ketQua = work.get(); } finally { hienTaiThanhVien2 = false; }
            if (ketQua.isSuccess()) {
                giaTriDaXacNhan = ketQua.getValue().orElse(null);
                daXacNhanThayDoi = thayDoiDaDuocChuanBi;
            } else {
                daHoanTac = true;
                daXacNhanThayDoi = false;
            }
            return ketQua;
        }
    }

    private static final class AuditFixture implements IKiemToanWriteRepository {
        final TransactionFixture quanLyGiaoDichThanhVien;
        boolean thatBaiThanhVien, inGiaoDich;
        HeThongKiemToanNhapLieu banGhiThanhVien2;
        AuditFixture(TransactionFixture transactions) { this.quanLyGiaoDichThanhVien = transactions; }
        @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu event) { inGiaoDich = true; quanLyGiaoDichThanhVien.kiemToanNamTrongGiaoDich = quanLyGiaoDichThanhVien.hienTaiThanhVien2; if (thatBaiThanhVien) throw new IllegalStateException(); banGhiThanhVien2 = event; }
        @Override public void recordDocLap(HeThongKiemToanNhapLieu event) { throw new UnsupportedOperationException(); }
        @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu event) { throw new UnsupportedOperationException(); }
        @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu event) { throw new UnsupportedOperationException(); }
    }

    private static final class AuthFixture {
        int cacLanTraCuuThanhVien;
        String maVaiTroThanhVien2 = "DOCTOR";
        boolean capQuyenThanhVien = true, hoatDongThanhVien = true;
        int phienKhoa = KHOA_THANH_VIEN;
        PhanQuyenDichVu service() {
            var phien = new ITraCuuPhienHoatDong.ActiveSession(PHIEN, NHAN_VIEN, VAI_TRO, maVaiTroThanhVien2, CO_SO_THANH_VIEN, phienKhoa, hoatDongThanhVien, true, true);
            NhanVien nhanVien = new NhanVien(); nhanVien.setId(NHAN_VIEN);
            INhanVienRepository cacNhanVien = (INhanVienRepository) Proxy.newProxyInstance(INhanVienRepository.class.getClassLoader(), new Class<?>[]{INhanVienRepository.class}, (p,m,a) -> switch (m.getName()) {
                case "findTheoId" -> { cacLanTraCuuThanhVien++; yield Optional.of(nhanVien); }
                case "getVaiTroDaPhanCong" -> List.of(role(VAI_TRO, maVaiTroThanhVien2));
                case "getPhamViLamViecDaPhanCong" -> List.of(new NhanVienWorkPhamVi(CO_SO_THANH_VIEN, "Synthetic facility", KHOA_THANH_VIEN, "Synthetic department"));
                default -> null;
            });
            IHeThongRepository heThong = new IHeThongRepository() {
                @Override
                public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int id) {
                    if (!capQuyenThanhVien) return List.of();
                    return List.of(HanhDongQuyen.TAO, HanhDongQuyen.SUA).stream().map(hanhDong -> {
                        MaTranPhanQuyen quyen = new MaTranPhanQuyen();
                        quyen.setMaVaiTro(VAI_TRO);
                        quyen.setPhanHe("TIEN_SU_BENH");
                        quyen.setHanhDong(hanhDong);
                        quyen.setDuocPhep(true);
                        quyen.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
                        return quyen;
                    }).toList();
                }
                @Override public Optional<String> getGiaTriThamSoHeThong(String key) { return Optional.empty(); }
            };
            return new PhanQuyenDichVu(id -> Optional.of(phien), cacNhanVien, heThong);
        }
        private static VaiTro role(int id, String code) { VaiTro vaiTro = new VaiTro(); vaiTro.setId(id); vaiTro.setTenVaiTro(code); return vaiTro; }
    }
}

package vn.clinicmanagement.application.examination;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.examination.dto.LuotKhamChiTietDTO;

import vn.clinicmanagement.application.examination.get.GetLuotKhamChiTietHandler;
import vn.clinicmanagement.application.examination.get.GetLuotKhamChiTietQuery;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.HuongXuTri;
import vn.clinicmanagement.domain.common.enums.KetQuaDieuTri;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.lang.reflect.Proxy;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GetLuotKhamChiTietHandlerTest {
    private static final int MA_LUOT_KHAM = 73;
    private static final int MA_BENH_NHAN = 29;
    private static final int MA_NHAN_VIEN = 17;
    private static final int MA_VAI_TRO_THANH_VIEN = 4;
    private static final int MA_CO_SO = 3;
    private static final int MA_KHOA = 8;
    private static final UUID MA_PHIEN = UUID.fromString("a43eeb1d-7e98-4ceb-8b84-903a1fdab203");
    private static final UUID MA_LIEN_KET = UUID.fromString("0b8a0d60-0cc7-4fc8-9534-754f5f0e0017");
    private static final LocalDate TAI_KHAM_THANH_VIEN = LocalDate.of(2026, 12, 4);
    private static final LocalDateTime THOI_DIEM_BAT_DAU = LocalDateTime.of(2026, 11, 7, 9, 15);
    private static final LocalDateTime THOI_DIEM_HOAN_TAT = LocalDateTime.of(2026, 11, 7, 9, 45);

    @Test
    void retrievesAndMapsVisitDetailsAndWritesEmrViewAudit() {
        LuotKham thucThe = visit();
        Fixture duLieuKiemThu = new Fixture(thucThe);

        KetQua<LuotKhamChiTietDTO> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(query("DOCTOR"));

        assertTrue(ketQua.isSuccess());
        assertEquals(new LuotKhamChiTietDTO(
                MA_LUOT_KHAM, MA_BENH_NHAN, 51, MA_CO_SO, MA_KHOA, 12, "A-07", 7,
                TrangThaiLuotKham.HOAN_THANH, "Synthetic reason", "Synthetic clinical process",
                "Synthetic personal history", "Synthetic family history", "Synthetic general exam",
                "Synthetic organ exam", "Synthetic summary", "Synthetic treatment plan",
                "Synthetic doctor advice", KetQuaDieuTri.DO_GIAM, HuongXuTri.HEN_TAI_KHAM,
                TAI_KHAM_THANH_VIEN, true, thucThe.getEmrLockedAt(), 51, "synthetic-signature", THOI_DIEM_BAT_DAU, THOI_DIEM_HOAN_TAT),
                ketQua.valueOrThrow());
        assertEquals(1, duLieuKiemThu.khoLuuTruCacLanDoc);
        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
        HeThongKiemToanNhapLieu banGhi = duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2;
        assertEquals(KiemToanHanhDongMa.EMR_VIEW, banGhi.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.VISIT, banGhi.loaiTaiNguyen());
        assertEquals(MA_LUOT_KHAM, banGhi.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, banGhi.ketQua());
        assertEquals(MA_LIEN_KET, banGhi.maTuongQuan());
    }

    @Test
    void allowsDoctorReceptionistAndAdminRoles() {
        for (String maVaiTro : new String[]{"DOCTOR", "RECEPTIONIST", "ADMIN"}) {
            Fixture duLieuKiemThu = new Fixture(visit());

            KetQua<LuotKhamChiTietDTO> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(query(maVaiTro));

            assertTrue(ketQua.isSuccess(), maVaiTro);
            assertEquals(KiemToanHanhDongMa.EMR_VIEW, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
            assertEquals(KiemToanKetQua.SUCCESS, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.ketQua());
        }
    }

    @Test
    void rejectsNonPositiveVisitIdsBeforeRepositoryOrAuditAccess() {
        for (int maLuotKham : new int[]{0, -1}) {
            Fixture duLieuKiemThu = new Fixture(visit());

            KetQua<LuotKhamChiTietDTO> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(
                    new GetLuotKhamChiTietQuery(maLuotKham, context("DOCTOR"), actor("DOCTOR")));

            assertFailure(ketQua, "VALIDATION_ERROR", "Mã lượt khám không hợp lệ.");
            assertEquals(0, duLieuKiemThu.khoLuuTruCacLanDoc);
            assertEquals(0, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
        }
    }

    @Test
    void returnsNotFoundWhenVisitDoesNotExist() {
        Fixture duLieuKiemThu = new Fixture(null);

        KetQua<LuotKhamChiTietDTO> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(query("DOCTOR"));

        assertFailure(ketQua, "NOT_FOUND", "Không tìm thấy lượt khám.");
        assertEquals(1, duLieuKiemThu.khoLuuTruCacLanDoc);
        assertEquals(0, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
    }

    @Test
    void deniesUnauthorizedAndNullContextsWithForbiddenAudit() {
        Fixture khongCoQuyen = new Fixture(visit());
        KetQua<LuotKhamChiTietDTO> ketQuaKhongCoQuyen = khongCoQuyen.boXuLyThanhVien.handle(query("OTHER"));

        assertTrue(ketQuaKhongCoQuyen.isFailure());
        assertEquals("AUTH_ACCESS_DENIED", ketQuaKhongCoQuyen.getError().orElseThrow().ma());
        assertEquals(0, khongCoQuyen.khoLuuTruCacLanDoc);
        assertDeniedAudit(khongCoQuyen.kiemToanThanhVien.banGhiThanhVien2);

        Fixture conThieuNguCanh = new Fixture(visit());
        KetQua<LuotKhamChiTietDTO> ketQuaConThieuNguCanh = conThieuNguCanh.boXuLyThanhVien.handle(
                new GetLuotKhamChiTietQuery(MA_LUOT_KHAM, null, actor("DOCTOR")));

        assertTrue(ketQuaConThieuNguCanh.isFailure());
        assertEquals("AUTH_ACCESS_DENIED", ketQuaConThieuNguCanh.getError().orElseThrow().ma());
        assertEquals(0, conThieuNguCanh.khoLuuTruCacLanDoc);
        assertDeniedAudit(conThieuNguCanh.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void deniesInvalidSessionContextWithForbiddenAudit() {
        Fixture duLieuKiemThu = new Fixture(visit());
        PhanQuyenNguCanh khongHopLeNguCanh = PhanQuyenTestFixture.nguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, "DOCTOR", MA_CO_SO, MA_KHOA, null);

        KetQua<LuotKhamChiTietDTO> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(
                new GetLuotKhamChiTietQuery(MA_LUOT_KHAM, khongHopLeNguCanh, actor("DOCTOR")));

        assertTrue(ketQua.isFailure());
        assertEquals("AUTH_ACCESS_DENIED", ketQua.getError().orElseThrow().ma());
        assertEquals(0, duLieuKiemThu.khoLuuTruCacLanDoc);
        assertDeniedAudit(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    private static void assertDeniedAudit(HeThongKiemToanNhapLieu entry) {
        assertNotNull(entry);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, entry.maHanhDong());
        assertNull(entry.loaiTaiNguyen());
        assertNull(entry.idTaiNguyen());
        assertEquals(KiemToanKetQua.DENIED, entry.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, entry.maLyDo());
        assertEquals(MA_LIEN_KET, entry.maTuongQuan());
    }

    private static void assertFailure(KetQua<LuotKhamChiTietDTO> result, String code, String message) {
        assertTrue(result.isFailure());
        assertEquals(code, result.getError().orElseThrow().ma());
        assertEquals(message, result.getError().orElseThrow().thongDiep());
    }

    private static GetLuotKhamChiTietQuery query(String roleCode) {
        return new GetLuotKhamChiTietQuery(MA_LUOT_KHAM, context(roleCode), actor(roleCode));
    }

    private static PhanQuyenNguCanh context(String roleCode) {
        return PhanQuyenTestFixture.nguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA, MA_PHIEN);
    }

    private static KiemToanTacNhanNguCanh actor(String roleCode) {
        return new KiemToanTacNhanNguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA, "station-1", MA_LIEN_KET);
    }

    private static LuotKham visit() {
        LuotKham luotKham = new LuotKham();
        luotKham.setId(MA_LUOT_KHAM);
        luotKham.setMaBenhNhan(MA_BENH_NHAN);
        luotKham.setMaBacSi(51);
        luotKham.setMaCoSo(MA_CO_SO);
        luotKham.setMaKhoa(MA_KHOA);
        luotKham.setMaPhongKham(12);
        luotKham.setSoThuTuDisplay("A-07");
        luotKham.setSoThuTu(7);
        luotKham.setTrangThai(TrangThaiLuotKham.HOAN_THANH);
        luotKham.setLyDoKham("Synthetic reason");
        luotKham.setQuaTrinhBenhLy("Synthetic clinical process");
        luotKham.setTienSuBanThan("Synthetic personal history");
        luotKham.setTienSuGiaDinh("Synthetic family history");
        luotKham.setKhamToanThan("Synthetic general exam");
        luotKham.setKhamBoPhan("Synthetic organ exam");
        luotKham.setTomTatBenhAn("Synthetic summary");
        luotKham.setHuongDieuTri("Synthetic treatment plan");
        luotKham.setLoiDanBacSi("Synthetic doctor advice");
        luotKham.setKetQuaDieuTri(KetQuaDieuTri.DO_GIAM);
        luotKham.setHuongXuTri(HuongXuTri.HEN_TAI_KHAM);
        luotKham.setNgayHenTaiKham(TAI_KHAM_THANH_VIEN);
        luotKham.setThoiGianBatDauKham(THOI_DIEM_BAT_DAU);
        luotKham.setThoiGianKetThucKham(THOI_DIEM_HOAN_TAT);
        luotKham.lockEmr("synthetic-signature", 51);
        return luotKham;
    }

    private static final class Fixture {
        final GetLuotKhamChiTietHandler boXuLyThanhVien;
        final AuditFixture kiemToanThanhVien;
        int khoLuuTruCacLanDoc;

        Fixture(LuotKham visit) {
            ILuotKhamRepository khoLuuTru = (ILuotKhamRepository) Proxy.newProxyInstance(
                    ILuotKhamRepository.class.getClassLoader(),
                    new Class<?>[]{ILuotKhamRepository.class},
                    (proxy, method, args) -> {
                        if ("findTheoId".equals(method.getName())) {
                            khoLuuTruCacLanDoc++;
                            return Optional.ofNullable(visit);
                        }
                        return null;
                    });
            kiemToanThanhVien = new AuditFixture();
            boXuLyThanhVien = PhanQuyenTestFixture.gan(new GetLuotKhamChiTietHandler(khoLuuTru, kiemToanThanhVien));
        }
    }

    private static final class AuditFixture implements IKiemToanWriteRepository {
        int docLapCacLanGhi;
        HeThongKiemToanNhapLieu banGhiThanhVien2;

        @Override
        public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu auditEntry) {
            banGhiThanhVien2 = auditEntry;
        }

        @Override
        public void recordDocLap(HeThongKiemToanNhapLieu auditEntry) {
            docLapCacLanGhi++;
            banGhiThanhVien2 = auditEntry;
        }

        @Override
        public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu auditEntry) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu auditEntry) {
            throw new UnsupportedOperationException();
        }
    }
}

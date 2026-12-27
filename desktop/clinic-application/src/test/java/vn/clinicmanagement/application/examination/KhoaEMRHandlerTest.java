package vn.clinicmanagement.application.examination;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import vn.clinicmanagement.application.examination.lock.KhoaEMRBienNhan;
import vn.clinicmanagement.application.examination.lock.KhoaEMRCommand;
import vn.clinicmanagement.application.examination.lock.KhoaEMRHandler;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.*;

class KhoaEMRHandlerTest {
    private static final int MA_LUOT_KHAM = 73;
    private static final int MA_BAC_SI = 17;
    private static final int MA_NHAN_VIEN = 17;
    private static final int MA_VAI_TRO_THANH_VIEN = 4;
    private static final int MA_CO_SO = 3;
    private static final int MA_KHOA = 8;
    private static final UUID MA_PHIEN = UUID.fromString("a43eeb1d-7e98-4ceb-8b84-903a1fdab203");
    private static final UUID MA_LIEN_KET = UUID.fromString("0b8a0d60-0cc7-4fc8-9534-754f5f0e0017");
    private static final String CHU_KY = "synthetic-signature";

    @Test
    void locksCompletedVisitAsDoctorAndAuditsWithinTransaction() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.HOAN_THANH);

        KetQua<KhoaEMRBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("DOCTOR", CHU_KY));

        assertTrue(ketQua.isSuccess());
        KhoaEMRBienNhan phieuThu = ketQua.valueOrThrow();
        assertEquals(MA_LUOT_KHAM, phieuThu.idLuotKham());
        assertTrue(phieuThu.hoSoDienTuDaKhoa());
        assertNotNull(phieuThu.thoiDiemKhoa());
        assertEquals(MA_BAC_SI, phieuThu.nguoiKhoa());
        assertEquals(CHU_KY, phieuThu.chuKy());
        assertSame(duLieuKiemThu.luotKhamThanhVien, duLieuKiemThu.daCapNhat);
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(1, duLieuKiemThu.khoLuuTruCacLanDoc);
        assertTrue(duLieuKiemThu.kiemToanThanhVien.inGiaoDich);
        assertSuccessAudit(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void locksCompletedVisitAsAdmin() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.HOAN_THANH);

        KetQua<KhoaEMRBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("ADMIN", CHU_KY));

        assertTrue(ketQua.isSuccess());
        assertTrue(ketQua.valueOrThrow().hoSoDienTuDaKhoa());
        assertEquals(KiemToanHanhDongMa.EMR_LOCKED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
        assertEquals(KiemToanKetQua.SUCCESS, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.ketQua());
    }

    @Test
    void rejectsVisitThatDoesNotExist() {
        Fixture duLieuKiemThu = new Fixture(null);

        KetQua<KhoaEMRBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("DOCTOR", CHU_KY));

        assertFailure(ketQua, "NOT_FOUND", "Không tìm thấy lượt khám.");
        assertNull(duLieuKiemThu.daCapNhat);
        assertNull(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void rejectsVisitThatIsNotCompleted() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.DANG_KHAM);

        KetQua<KhoaEMRBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("DOCTOR", CHU_KY));

        assertFailure(ketQua, "INVALID_STATE", "Chỉ có thể khóa bệnh án khi lượt khám đã hoàn thành.");
        assertEquals(TrangThaiLuotKham.DANG_KHAM, duLieuKiemThu.luotKhamThanhVien.getTrangThai());
        assertNull(duLieuKiemThu.daCapNhat);
        assertNull(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void rejectsAlreadyLockedEmr() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.HOAN_THANH);
        duLieuKiemThu.luotKhamThanhVien.lockEmr("prior-synthetic-signature", MA_BAC_SI);

        KetQua<KhoaEMRBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("DOCTOR", CHU_KY));

        assertFailure(ketQua, "EMR_ALREADY_LOCKED", "Hồ sơ bệnh án đã bị khóa trước đó.");
        assertNull(duLieuKiemThu.daCapNhat);
        assertNull(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void rejectsEmptyOrBlankSignatures() {
        for (String chuKy : new String[]{"", "  \t"}) {
            Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.HOAN_THANH);

            KetQua<KhoaEMRBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("DOCTOR", chuKy));

            assertFailure(ketQua, "VALIDATION_ERROR", "Thông tin khóa bệnh án không hợp lệ.");
            assertEquals(0, duLieuKiemThu.khoLuuTruCacLanDoc);
            assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
            assertNull(duLieuKiemThu.daCapNhat);
        }
    }

    @Test
    void deniesReceptionistAndOtherRolesWithIndependentForbiddenAudit() {
        for (String maVaiTro : new String[]{"RECEPTIONIST", "OTHER"}) {
            Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.HOAN_THANH);

            KetQua<KhoaEMRBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command(maVaiTro, CHU_KY));

            assertTrue(ketQua.isFailure());
            assertEquals("AUTHORIZATION_DENIED", ketQua.getError().orElseThrow().ma());
            assertEquals(0, duLieuKiemThu.khoLuuTruCacLanDoc);
            assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
            assertNull(duLieuKiemThu.daCapNhat);
            assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
            assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
            assertEquals(KiemToanKetQua.DENIED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.ketQua());
            assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maLyDo());
        }
    }

    @Test
    void deniesDoctorWithoutValidSessionContext() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.HOAN_THANH);
        PhanQuyenNguCanh khongHopLeNguCanh = PhanQuyenTestFixture.nguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, "DOCTOR", MA_CO_SO, MA_KHOA, null);
        KhoaEMRCommand lenh = new KhoaEMRCommand(
                MA_LUOT_KHAM, MA_BAC_SI, CHU_KY, khongHopLeNguCanh, actor("DOCTOR"));

        KetQua<KhoaEMRBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);

        assertTrue(ketQua.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getError().orElseThrow().ma());
        assertEquals(0, duLieuKiemThu.khoLuuTruCacLanDoc);
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maLyDo());
    }

    private static void assertFailure(KetQua<KhoaEMRBienNhan> result, String code, String message) {
        assertTrue(result.isFailure());
        assertEquals(code, result.getError().orElseThrow().ma());
        assertEquals(message, result.getError().orElseThrow().thongDiep());
    }

    private static void assertSuccessAudit(HeThongKiemToanNhapLieu entry) {
        assertEquals(KiemToanHanhDongMa.EMR_LOCKED, entry.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.VISIT, entry.loaiTaiNguyen());
        assertEquals(MA_LUOT_KHAM, entry.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, entry.ketQua());
        assertEquals(MA_LIEN_KET, entry.maTuongQuan());
    }

    private static PhanQuyenNguCanh context(String roleCode) {
        return PhanQuyenTestFixture.nguCanh(MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA, MA_PHIEN);
    }

    private static KiemToanTacNhanNguCanh actor(String roleCode) {
        return new KiemToanTacNhanNguCanh(MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA, "station-1",
                MA_LIEN_KET);
    }

    private static final class Fixture {
        final LuotKham luotKhamThanhVien;
        int khoLuuTruCacLanDoc;
        LuotKham daCapNhat;
        final TransactionFixture quanLyGiaoDichThanhVien = new TransactionFixture();
        final AuditFixture kiemToanThanhVien = new AuditFixture(quanLyGiaoDichThanhVien);
        final ILuotKhamRepository cacLuotKhamThanhVien;

        Fixture(TrangThaiLuotKham state) {
            if (state == null) {
                luotKhamThanhVien = null;
            } else {
                luotKhamThanhVien = new LuotKham();
        luotKhamThanhVien.setMaCoSo(MA_CO_SO);
        luotKhamThanhVien.setMaKhoa(MA_KHOA);
                luotKhamThanhVien.setId(MA_LUOT_KHAM);
                luotKhamThanhVien.setTrangThai(state);
            }
            cacLuotKhamThanhVien = (ILuotKhamRepository) Proxy.newProxyInstance(
                    ILuotKhamRepository.class.getClassLoader(), new Class<?>[]{ILuotKhamRepository.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "findTheoId" -> {
                            khoLuuTruCacLanDoc++;
                            yield Optional.ofNullable(luotKhamThanhVien);
                        }
                        case "capNhat" -> {
                            daCapNhat = (LuotKham) args[0];
                            yield null;
                        }
                        default -> null;
                    });
        }

        KhoaEMRHandler handler() {
            return PhanQuyenTestFixture.gan(new KhoaEMRHandler(cacLuotKhamThanhVien, quanLyGiaoDichThanhVien, kiemToanThanhVien));
        }

        KhoaEMRCommand command(String roleCode, String signature) {
            PhanQuyenNguCanh nguCanh = context(roleCode);
            return new KhoaEMRCommand(MA_LUOT_KHAM, MA_BAC_SI, signature, nguCanh, actor(roleCode));
        }
    }

    private static final class TransactionFixture implements ITransactionBoundary {
        boolean hienTaiThanhVien2;
        int cacLanGoiThanhVien;

        @Override
        public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
            cacLanGoiThanhVien++;
            hienTaiThanhVien2 = true;
            try {
                return operation.get();
            } finally {
                hienTaiThanhVien2 = false;
            }
        }
    }

    private static final class AuditFixture implements IKiemToanWriteRepository {
        private final TransactionFixture quanLyGiaoDichThanhVien;
        boolean inGiaoDich;
        int docLapCacLanGhi;
        HeThongKiemToanNhapLieu banGhiThanhVien2;

        AuditFixture(TransactionFixture transactions) {
            this.quanLyGiaoDichThanhVien = transactions;
        }

        @Override
        public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu auditEntry) {
            inGiaoDich = quanLyGiaoDichThanhVien.hienTaiThanhVien2;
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

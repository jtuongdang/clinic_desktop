package vn.clinicmanagement.application.examination;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import vn.clinicmanagement.application.examination.cancel.CancelLuotKhamBienNhan;
import vn.clinicmanagement.application.examination.cancel.CancelLuotKhamCommand;
import vn.clinicmanagement.application.examination.cancel.CancelLuotKhamHandler;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.*;

class CancelLuotKhamHandlerTest {
    private static final int MA_LUOT_KHAM = 73;
    private static final int MA_NHAN_VIEN = 17;
    private static final int MA_VAI_TRO_THANH_VIEN = 4;
    private static final int MA_CO_SO = 3;
    private static final int MA_KHOA = 8;
    private static final UUID MA_PHIEN = UUID.fromString("a43eeb1d-7e98-4ceb-8b84-903a1fdab203");
    private static final UUID MA_LIEN_KET = UUID.fromString("0b8a0d60-0cc7-4fc8-9534-754f5f0e0017");

    @Test
    void cancelsWaitingVisitAndAuditsWithinTransaction() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.CHO_KHAM);

        KetQua<CancelLuotKhamBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("Patient request"));

        assertTrue(ketQua.isSuccess());
        assertEquals(MA_LUOT_KHAM, ketQua.valueOrThrow().idLuotKham());
        assertEquals(TrangThaiLuotKham.DA_HUY, duLieuKiemThu.luotKhamThanhVien.getTrangThai());
        assertSame(duLieuKiemThu.luotKhamThanhVien, duLieuKiemThu.daCapNhat);
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(1, duLieuKiemThu.khoLuuTruCacLanDoc);
        assertTrue(duLieuKiemThu.kiemToanThanhVien.inGiaoDich);
        assertEquals(KiemToanHanhDongMa.VISIT_TRANSFERRED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.VISIT, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.loaiTaiNguyen());
        assertEquals(MA_LUOT_KHAM, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.ketQua());
        assertEquals(MA_LIEN_KET, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maTuongQuan());
    }

    @Test
    void allowsDoctorAndAdminAndDeniesOtherRolesWithIndependentForbiddenAudit() {
        for (String maVaiTro : new String[]{"DOCTOR", "ADMIN"}) {
            Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.CHO_KHAM);
            KetQua<CancelLuotKhamBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("Synthetic reason", maVaiTro));
            assertTrue(ketQua.isSuccess(), maVaiTro);
            assertEquals(TrangThaiLuotKham.DA_HUY, duLieuKiemThu.luotKhamThanhVien.getTrangThai());
        }
        for (String maVaiTro : new String[]{"CASHIER", "LAB_TECH", "PHARMACIST"}) {
            Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.CHO_KHAM);

            KetQua<CancelLuotKhamBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("Synthetic reason", maVaiTro));

            assertTrue(ketQua.isFailure());
            assertEquals("AUTHORIZATION_DENIED", ketQua.getError().orElseThrow().ma());
            assertEquals(0, duLieuKiemThu.khoLuuTruCacLanDoc);
            assertNull(duLieuKiemThu.daCapNhat);
            assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
            assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
            assertEquals(KiemToanKetQua.DENIED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.ketQua());
            assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maLyDo());
        }
    }

    @Test
    void rejectsVisitThatDoesNotExist() {
        Fixture duLieuKiemThu = new Fixture(null);

        KetQua<CancelLuotKhamBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("Synthetic reason"));

        assertFailure(ketQua, "NOT_FOUND", "Không tìm thấy lượt khám.");
        assertNull(duLieuKiemThu.daCapNhat);
        assertNull(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void allowsCancellingInProgressAndWaitingClsVisitsWhenPatientLeaves() {
        for (TrangThaiLuotKham trangThai : new TrangThaiLuotKham[]{
                TrangThaiLuotKham.CHO_KHAM, TrangThaiLuotKham.DANG_KHAM, TrangThaiLuotKham.CHO_CLS}) {
            Fixture duLieuKiemThu = new Fixture(trangThai);

            KetQua<CancelLuotKhamBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("Bệnh nhân bỏ về"));

            assertTrue(ketQua.isSuccess(), trangThai.name());
            assertEquals(TrangThaiLuotKham.DA_HUY, duLieuKiemThu.luotKhamThanhVien.getTrangThai());
            assertSame(duLieuKiemThu.luotKhamThanhVien, duLieuKiemThu.daCapNhat);
        }
    }

    @Test
    void rejectsCompletedOrAlreadyCancelledVisits() {
        Fixture completed = new Fixture(TrangThaiLuotKham.HOAN_THANH);
        assertFailure(completed.handler().handle(completed.command("Synthetic reason")),
                "INVALID_STATE", "Không thể hủy lượt khám đã hoàn thành.");
        assertEquals(TrangThaiLuotKham.HOAN_THANH, completed.luotKhamThanhVien.getTrangThai());
        assertNull(completed.daCapNhat);

        Fixture cancelled = new Fixture(TrangThaiLuotKham.DA_HUY);
        assertFailure(cancelled.handler().handle(cancelled.command("Synthetic reason")),
                "INVALID_STATE", "Lượt khám này đã được hủy trước đó.");
        assertEquals(TrangThaiLuotKham.DA_HUY, cancelled.luotKhamThanhVien.getTrangThai());
        assertNull(cancelled.daCapNhat);
    }

    @Test
    void rejectsNullEmptyAndBlankCancellationReasons() {
        for (String lyDo : new String[]{null, "", "  \t"}) {
            Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.CHO_KHAM);

            KetQua<CancelLuotKhamBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command(lyDo));

            assertFailure(ketQua, "VALIDATION_ERROR", "Lý do hủy không được để trống.");
            assertEquals(0, duLieuKiemThu.khoLuuTruCacLanDoc);
            assertNull(duLieuKiemThu.daCapNhat);
        }
    }

    private static void assertFailure(KetQua<CancelLuotKhamBienNhan> result, String code, String message) {
        assertTrue(result.isFailure());
        assertEquals(code, result.getError().orElseThrow().ma());
        assertEquals(message, result.getError().orElseThrow().thongDiep());
    }

    private static PhanQuyenNguCanh context(String roleCode) {
        return new PhanQuyenNguCanh(MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA, MA_PHIEN);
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
                        case "getById" -> {
                            khoLuuTruCacLanDoc++;
                            yield Optional.ofNullable(luotKhamThanhVien);
                        }
                        case "update" -> {
                            daCapNhat = (LuotKham) args[0];
                            quanLyGiaoDichThanhVien.thayDoiDaDuocChuanBi = true;
                            yield null;
                        }
                        default -> null;
                    });
        }

        CancelLuotKhamHandler handler() {
            return new CancelLuotKhamHandler(cacLuotKhamThanhVien, quanLyGiaoDichThanhVien, kiemToanThanhVien);
        }

        CancelLuotKhamCommand command(String reason) {
            return command(reason, "RECEPTIONIST");
        }

        CancelLuotKhamCommand command(String reason, String roleCode) {
            return new CancelLuotKhamCommand(MA_LUOT_KHAM, reason, context(roleCode), actor(roleCode));
        }
    }

    private static final class TransactionFixture implements TransactionBoundary {
        boolean hienTaiThanhVien2;
        boolean thayDoiDaDuocChuanBi;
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

    private static final class AuditFixture implements KiemToanWriteConnection {
        private final TransactionFixture quanLyGiaoDichThanhVien;
        boolean inGiaoDich;
        int docLapCacLanGhi;
        HeThongKiemToanNhapLieu banGhiThanhVien2;

        AuditFixture(TransactionFixture transactions) {
            this.quanLyGiaoDichThanhVien = transactions;
        }

        @Override
        public void appendInCurrentTransaction(HeThongKiemToanNhapLieu auditEntry) {
            inGiaoDich = quanLyGiaoDichThanhVien.hienTaiThanhVien2;
            banGhiThanhVien2 = auditEntry;
        }

        @Override
        public void appendIndependently(HeThongKiemToanNhapLieu auditEntry) {
            docLapCacLanGhi++;
            banGhiThanhVien2 = auditEntry;
        }

        @Override
        public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu auditEntry) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu auditEntry) {
            throw new UnsupportedOperationException();
        }
    }
}

package vn.clinicmanagement.application.appointment;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import vn.clinicmanagement.application.appointment.cancel.CancelLichHenBienNhan;
import vn.clinicmanagement.application.appointment.cancel.CancelLichHenCommand;
import vn.clinicmanagement.application.appointment.cancel.CancelLichHenHandler;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.appointment.LichHen;
import vn.clinicmanagement.domain.common.enums.TrangThaiLichHen;
import vn.clinicmanagement.domain.repositories.ILichHenRepository;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.*;

class CancelLichHenHandlerTest {
    private static final int MA_LICH_HEN = 91;
    private static final int MA_BENH_NHAN = 24;
    private static final int MA_NHAN_VIEN = 17;
    private static final int MA_VAI_TRO_THANH_VIEN = 4;
    private static final int MA_CO_SO = 3;
    private static final int MA_KHOA = 8;
    private static final UUID MA_PHIEN = UUID.fromString("a43eeb1d-7e98-4ceb-8b84-903a1fdab203");
    private static final UUID MA_LIEN_KET = UUID.fromString("0b8a0d60-0cc7-4fc8-9534-754f5f0e0017");

    @Test
    void cancelsPendingConfirmationAppointmentAndAuditsWithinTransaction() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLichHen.CHO_XAC_NHAN);

        KetQua<CancelLichHenBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("Patient request"));

        assertTrue(ketQua.isSuccess());
        assertEquals(MA_LICH_HEN, ketQua.valueOrThrow().idLichHen());
        assertEquals(TrangThaiLichHen.DA_HUY, duLieuKiemThu.lichHenThanhVien.getTrangThai());
        assertEquals("Patient request", duLieuKiemThu.lichHenThanhVien.getGhiChuHuy());
        assertSame(duLieuKiemThu.lichHenThanhVien, duLieuKiemThu.daCapNhat);
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(1, duLieuKiemThu.khoLuuTruCacLanDoc);
        assertTrue(duLieuKiemThu.kiemToanThanhVien.inGiaoDich);
        assertEquals(0, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
        assertEquals(KiemToanTaiNguyenLoai.PATIENT, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.loaiTaiNguyen());
        assertEquals(MA_BENH_NHAN, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.ketQua());
        assertEquals(MA_LIEN_KET, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maTuongQuan());
    }

    @Test
    void rejectsNullEmptyAndBlankCancellationReasons() {
        for (String lyDo : new String[]{null, "", "  \t"}) {
            Fixture duLieuKiemThu = new Fixture(TrangThaiLichHen.CHO_XAC_NHAN);

            KetQua<CancelLichHenBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command(lyDo));

            assertFailure(ketQua, "VALIDATION_ERROR", "Lý do hủy không được để trống.");
            assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
            assertEquals(0, duLieuKiemThu.khoLuuTruCacLanDoc);
            assertNull(duLieuKiemThu.daCapNhat);
        }
    }

    @Test
    void rejectsInvalidAppointmentId() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLichHen.CHO_XAC_NHAN);

        KetQua<CancelLichHenBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command(0, "Synthetic reason"));

        assertFailure(ketQua, "VALIDATION_ERROR", "Thông tin hủy lịch hẹn không hợp lệ.");
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(0, duLieuKiemThu.khoLuuTruCacLanDoc);
    }

    @Test
    void rejectsAppointmentThatDoesNotExist() {
        Fixture duLieuKiemThu = new Fixture(null);

        KetQua<CancelLichHenBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("Synthetic reason"));

        assertFailure(ketQua, "NOT_FOUND", "Không tìm thấy lịch hẹn.");
        assertEquals(1, duLieuKiemThu.khoLuuTruCacLanDoc);
        assertNull(duLieuKiemThu.daCapNhat);
        assertNull(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void rejectsAppointmentsAlreadyReceivedOrCompleted() {
        for (TrangThaiLichHen trangThai : new TrangThaiLichHen[]{
                TrangThaiLichHen.DA_DEN, TrangThaiLichHen.HOAN_THANH}) {
            Fixture duLieuKiemThu = new Fixture(trangThai);

            KetQua<CancelLichHenBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("Synthetic reason"));

            assertFailure(ketQua, "INVALID_STATE", "Không thể hủy lịch hẹn đã tiếp nhận hoặc hoàn thành.");
            assertEquals(trangThai, duLieuKiemThu.lichHenThanhVien.getTrangThai());
            assertNull(duLieuKiemThu.daCapNhat);
            assertNull(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
        }
    }

    @Test
    void deniesUnauthorizedRoleWithIndependentForbiddenAudit() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLichHen.CHO_XAC_NHAN);

        KetQua<CancelLichHenBienNhan> ketQua = duLieuKiemThu.handler().handle(
                duLieuKiemThu.command("Synthetic reason", "DOCTOR"));

        assertFailure(ketQua, "AUTHORIZATION_DENIED", "Không được phép hủy lịch hẹn trong phiên hiện tại.");
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(0, duLieuKiemThu.khoLuuTruCacLanDoc);
        assertNull(duLieuKiemThu.daCapNhat);
        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maLyDo());
    }

    @Test
    void deniesInvalidSessionContextAndAuditsUsingActorContext() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLichHen.CHO_XAC_NHAN);
        PhanQuyenNguCanh khongHopLeNguCanh = PhanQuyenTestFixture.nguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, "RECEPTIONIST", MA_CO_SO, MA_KHOA, null);
        CancelLichHenCommand lenh = new CancelLichHenCommand(
                MA_LICH_HEN, "Synthetic reason", khongHopLeNguCanh, actor("RECEPTIONIST"));

        KetQua<CancelLichHenBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);

        assertFailure(ketQua, "AUTHORIZATION_DENIED", "Không được phép hủy lịch hẹn trong phiên hiện tại.");
        assertEquals(0, duLieuKiemThu.khoLuuTruCacLanDoc);
        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maLyDo());
    }

    @Test
    void permitsAdminRole() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLichHen.CHO_XAC_NHAN);

        KetQua<CancelLichHenBienNhan> ketQua = duLieuKiemThu.handler().handle(
                duLieuKiemThu.command("Synthetic reason", "ADMIN"));

        assertTrue(ketQua.isSuccess());
        assertNotNull(duLieuKiemThu.daCapNhat);
    }

    private static void assertFailure(KetQua<CancelLichHenBienNhan> result, String code, String message) {
        assertTrue(result.isFailure());
        assertEquals(code, result.getError().orElseThrow().ma());
        assertEquals(message, result.getError().orElseThrow().thongDiep());
    }

    private static PhanQuyenNguCanh context(String roleCode) {
        return PhanQuyenTestFixture.nguCanh(MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA, MA_PHIEN);
    }

    private static KiemToanTacNhanNguCanh actor(String roleCode) {
        return new KiemToanTacNhanNguCanh(MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA, "station-1",
                MA_LIEN_KET);
    }

    private static final class Fixture {
        final LichHen lichHenThanhVien;
        int khoLuuTruCacLanDoc;
        LichHen daCapNhat;
        final TransactionFixture quanLyGiaoDichThanhVien = new TransactionFixture();
        final AuditFixture kiemToanThanhVien = new AuditFixture(quanLyGiaoDichThanhVien);
        final ILichHenRepository cacLichHenThanhVien;

        Fixture(TrangThaiLichHen state) {
            if (state == null) {
                lichHenThanhVien = null;
            } else {
                lichHenThanhVien = new LichHen();
                lichHenThanhVien.setId(MA_LICH_HEN);
                lichHenThanhVien.setMaCoSo(MA_CO_SO);
                lichHenThanhVien.setMaBenhNhan(MA_BENH_NHAN);
                lichHenThanhVien.setTrangThai(state);
            }
            cacLichHenThanhVien = (ILichHenRepository) Proxy.newProxyInstance(
                    ILichHenRepository.class.getClassLoader(), new Class<?>[]{ILichHenRepository.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "findTheoId" -> {
                            khoLuuTruCacLanDoc++;
                            yield Optional.ofNullable(lichHenThanhVien);
                        }
                        case "capNhat" -> {
                            daCapNhat = (LichHen) args[0];
                            yield null;
                        }
                        default -> null;
                    });
        }

        CancelLichHenHandler handler() {
            return PhanQuyenTestFixture.gan(new CancelLichHenHandler(cacLichHenThanhVien, quanLyGiaoDichThanhVien, kiemToanThanhVien));
        }

        CancelLichHenCommand command(String reason) {
            return command(MA_LICH_HEN, reason, "RECEPTIONIST");
        }

        CancelLichHenCommand command(String reason, String roleCode) {
            return command(MA_LICH_HEN, reason, roleCode);
        }

        CancelLichHenCommand command(int appointmentId, String reason) {
            return command(appointmentId, reason, "RECEPTIONIST");
        }

        CancelLichHenCommand command(int appointmentId, String reason, String roleCode) {
            return new CancelLichHenCommand(appointmentId, reason, context(roleCode), actor(roleCode));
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

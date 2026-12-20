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

import vn.clinicmanagement.application.appointment.book.BookLichHenCommand;
import vn.clinicmanagement.application.appointment.book.BookLichHenHandler;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.appointment.LichHen;
import vn.clinicmanagement.domain.common.enums.TrangThaiLichHen;
import vn.clinicmanagement.domain.repositories.ILichHenRepository;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.function.Supplier;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.*;

class BookLichHenHandlerTest {
    private static final int MA_BENH_NHAN = 24;
    private static final int MA_BAC_SI = 31;
    private static final int MA_CO_SO = 3;
    private static final int MA_KHOA = 8;
    private static final int MA_NHAN_VIEN = 17;
    private static final int MA_VAI_TRO_THANH_VIEN = 4;
    private static final LocalDateTime BAT_DAU = LocalDateTime.of(2026, 11, 8, 9, 0);
    private static final LocalDateTime KET_THUC_THANH_VIEN = LocalDateTime.of(2026, 11, 8, 9, 30);
    private static final UUID MA_PHIEN = UUID.fromString("a43eeb1d-7e98-4ceb-8b84-903a1fdab203");
    private static final UUID MA_LIEN_KET = UUID.fromString("0b8a0d60-0cc7-4fc8-9534-754f5f0e0017");

    @Test
    void booksAppointmentInPendingConfirmationStateAndAuditsInTransaction() {
        Fixture duLieuKiemThu = new Fixture(0);

        KetQua<LichHenBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command());

        assertTrue(ketQua.isSuccess());
        assertEquals(91, ketQua.valueOrThrow().idLichHen());
        assertEquals(TrangThaiLichHen.CHO_XAC_NHAN, ketQua.valueOrThrow().trangThai());
        assertEquals(TrangThaiLichHen.CHO_XAC_NHAN, duLieuKiemThu.daLuuThanhVien.getTrangThai());
        assertEquals(MA_BENH_NHAN, duLieuKiemThu.daLuuThanhVien.getMaBenhNhan());
        assertEquals(MA_BAC_SI, duLieuKiemThu.daLuuThanhVien.getMaBacSi());
        assertEquals(MA_CO_SO, duLieuKiemThu.daLuuThanhVien.getMaCoSo());
        assertEquals(MA_KHOA, duLieuKiemThu.daLuuThanhVien.getMaKhoa());
        assertEquals(MA_NHAN_VIEN, duLieuKiemThu.daLuuThanhVien.getCreatedBy());
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(1, duLieuKiemThu.soLanKiemTraCho);
        assertEquals(0, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
        assertTrue(duLieuKiemThu.kiemToanThanhVien.inGiaoDich);
        assertEquals(KiemToanHanhDongMa.VISIT_REGISTERED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.PATIENT, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.loaiTaiNguyen());
        assertEquals(MA_BENH_NHAN, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.ketQua());
    }

    @Test
    void rejectsStartTimeAfterOrEqualToEndTime() {
        for (LocalDateTime batDau : new LocalDateTime[]{KET_THUC_THANH_VIEN, KET_THUC_THANH_VIEN.plusMinutes(1)}) {
            Fixture duLieuKiemThu = new Fixture(0);

            KetQua<LichHenBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command(
                    MA_BENH_NHAN, MA_BAC_SI, MA_CO_SO, batDau, KET_THUC_THANH_VIEN, "RECEPTIONIST"));

            assertFailure(ketQua, "VALIDATION_ERROR", "Khung giờ hẹn không hợp lệ.");
            assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
            assertEquals(0, duLieuKiemThu.soLanKiemTraCho);
            assertNull(duLieuKiemThu.daLuuThanhVien);
        }
    }

    @Test
    void rejectsAlreadyBookedDoctorSlotWithoutPersisting() {
        Fixture duLieuKiemThu = new Fixture(1);

        KetQua<LichHenBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command());

        assertFailure(ketQua, "SLOT_UNAVAILABLE",
                "Bác sĩ đã có lịch hẹn trong khung giờ này. Không được phép đặt trùng.");
        assertEquals(1, duLieuKiemThu.soLanKiemTraCho);
        assertNull(duLieuKiemThu.daLuuThanhVien);
        assertNull(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void rejectsInvalidIdsAndMissingTimestamps() {
        BookLichHenCommand[] khongHopLeCacLenh = {
                fixtureCommand(0, MA_BAC_SI, MA_CO_SO, BAT_DAU, KET_THUC_THANH_VIEN),
                fixtureCommand(MA_BENH_NHAN, 0, MA_CO_SO, BAT_DAU, KET_THUC_THANH_VIEN),
                fixtureCommand(MA_BENH_NHAN, MA_BAC_SI, 0, BAT_DAU, KET_THUC_THANH_VIEN),
                fixtureCommand(MA_BENH_NHAN, MA_BAC_SI, MA_CO_SO, null, KET_THUC_THANH_VIEN),
                fixtureCommand(MA_BENH_NHAN, MA_BAC_SI, MA_CO_SO, BAT_DAU, null)
        };
        for (BookLichHenCommand lenh : khongHopLeCacLenh) {
            Fixture duLieuKiemThu = new Fixture(0);

            KetQua<LichHenBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);

            assertFailure(ketQua, "VALIDATION_ERROR", "Thông tin đặt lịch không hợp lệ.");
            assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
            assertEquals(0, duLieuKiemThu.soLanKiemTraCho);
            assertNull(duLieuKiemThu.daLuuThanhVien);
        }
    }

    @Test
    void deniesUnauthorizedRoleAndMismatchedFacilityWithForbiddenAudit() {
        for (BookLichHenCommand lenh : new BookLichHenCommand[]{
                fixtureCommand(MA_BENH_NHAN, MA_BAC_SI, MA_CO_SO, BAT_DAU, KET_THUC_THANH_VIEN, "DOCTOR"),
                fixtureCommand(MA_BENH_NHAN, MA_BAC_SI, MA_CO_SO + 1, BAT_DAU, KET_THUC_THANH_VIEN, "RECEPTIONIST")
        }) {
            Fixture duLieuKiemThu = new Fixture(0);

            KetQua<LichHenBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);

            assertFailure(ketQua, "AUTHORIZATION_DENIED",
                    "Không được phép đặt lịch trong phiên hiện tại.");
            assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
            assertEquals(0, duLieuKiemThu.soLanKiemTraCho);
            assertNull(duLieuKiemThu.daLuuThanhVien);
            assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
            assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
            assertEquals(KiemToanKetQua.DENIED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.ketQua());
            assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maLyDo());
        }
    }

    @Test
    void permitsAdminRole() {
        Fixture duLieuKiemThu = new Fixture(0);

        KetQua<LichHenBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command(
                MA_BENH_NHAN, MA_BAC_SI, MA_CO_SO, BAT_DAU, KET_THUC_THANH_VIEN, "ADMIN"));

        assertTrue(ketQua.isSuccess());
        assertEquals(1, duLieuKiemThu.soLanKiemTraCho);
        assertNotNull(duLieuKiemThu.daLuuThanhVien);
    }

    private static void assertFailure(KetQua<LichHenBienNhan> result, String code, String message) {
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

    private static BookLichHenCommand fixtureCommand(int patientId, int doctorId, int facilityId,
                                                          LocalDateTime start, LocalDateTime end) {
        return fixtureCommand(patientId, doctorId, facilityId, start, end, "RECEPTIONIST");
    }

    private static BookLichHenCommand fixtureCommand(int patientId, int doctorId, int facilityId,
                                                          LocalDateTime start, LocalDateTime end, String roleCode) {
        return new BookLichHenCommand(patientId, doctorId, facilityId, MA_KHOA, start, end,
                "Synthetic appointment reason", "RECEPTION", context(roleCode), actor(roleCode));
    }

    private static final class Fixture {
        final TransactionFixture quanLyGiaoDichThanhVien = new TransactionFixture();
        final AuditFixture kiemToanThanhVien = new AuditFixture(quanLyGiaoDichThanhVien);
        final ILichHenRepository cacLichHenThanhVien;
        final int soChoDaDat;
        int soLanKiemTraCho;
        LichHen daLuuThanhVien;

        Fixture(int occupiedSlots) {
            this.soChoDaDat = occupiedSlots;
            cacLichHenThanhVien = (ILichHenRepository) Proxy.newProxyInstance(
                    ILichHenRepository.class.getClassLoader(), new Class<?>[]{ILichHenRepository.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "countLichHenTrongKhungGio" -> {
                            soLanKiemTraCho++;
                            yield this.soChoDaDat;
                        }
                        case "them" -> {
                            daLuuThanhVien = (LichHen) args[0];
                            daLuuThanhVien.setId(91);
                            yield null;
                        }
                        default -> null;
                    });
        }

        BookLichHenHandler handler() {
            return PhanQuyenTestFixture.gan(new BookLichHenHandler(cacLichHenThanhVien, quanLyGiaoDichThanhVien, kiemToanThanhVien));
        }

        BookLichHenCommand command() {
            return fixtureCommand(MA_BENH_NHAN, MA_BAC_SI, MA_CO_SO, BAT_DAU, KET_THUC_THANH_VIEN);
        }

        BookLichHenCommand command(int patientId, int doctorId, int facilityId,
                                       LocalDateTime start, LocalDateTime end, String roleCode) {
            return fixtureCommand(patientId, doctorId, facilityId, start, end, roleCode);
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

package vn.clinicmanagement.application.attendance;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.attendance.record.RecordChamCongBienNhan;
import vn.clinicmanagement.application.attendance.record.RecordChamCongCommand;
import vn.clinicmanagement.application.attendance.record.RecordChamCongHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.TrangThaiChamCong;
import vn.clinicmanagement.domain.attendance.CaTruc;
import vn.clinicmanagement.domain.attendance.LichLamViec;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecordChamCongHandlerTest {

    private InBoNhoChamCongRepository khoLuuTruThanhVien;
    private RecordChamCongHandler boXuLyThanhVien;

    private LichLamViec dayLichLamViec;
    private CaTruc dayCaTruc;

    @BeforeEach
    void setUp() {
        khoLuuTruThanhVien = new InBoNhoChamCongRepository();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new RecordChamCongHandler(khoLuuTruThanhVien));

        // Tạo ca ngày: 08:00 - 17:00
        dayCaTruc = new CaTruc();
        dayCaTruc.setId(1);
        dayCaTruc.setTenCa("Ca Hành Chính Sáng Chiều");
        dayCaTruc.setGioBatDau(LocalTime.of(8, 0));
        dayCaTruc.setGioKetThuc(LocalTime.of(17, 0));
        khoLuuTruThanhVien.saveCaTruc(dayCaTruc);

        // Tạo lịch làm việc cho nhân viên 101 ngày 2026-11-07
        dayLichLamViec = new LichLamViec();
        dayLichLamViec.setId(10);
        dayLichLamViec.setMaNhanVien(101);
        dayLichLamViec.setMaCaTruc(1);
        dayLichLamViec.setNgayLamViec(LocalDate.of(2026, 11, 7));
        khoLuuTruThanhVien.saveLichLamViec(dayLichLamViec);
    }

    @Test
    @DisplayName("Check-in đúng giờ: trạng thái DI_DUNG_GIO và số giờ đi muộn bằng 0")
    void checkInOnTime_setsDungGioAndZeroLateHours() {
        LocalDateTime thoiGianGioVao = LocalDateTime.of(2026, 11, 7, 7, 55);
        RecordChamCongCommand lenh = PhanQuyenTestFixture.coPhien(RecordChamCongCommand.vaoCa(10, thoiGianGioVao));

        KetQua<RecordChamCongBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isSuccess());

        RecordChamCongBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(10, phieuThu.maLichLamViec());
        assertEquals(thoiGianGioVao, phieuThu.gioVao());
        assertEquals(new BigDecimal("0.00"), phieuThu.soGioDiMuon());
        assertEquals(TrangThaiChamCong.DI_DUNG_GIO, phieuThu.trangThai());
    }

    @Test
    @DisplayName("Check-in muộn 30 phút: tự động tính số giờ đi muộn 0.50 và trạng thái DI_MUON")
    void checkInLate_calculatesLateHoursAndSetsDiMuon() {
        LocalDateTime thoiGianGioVao = LocalDateTime.of(2026, 11, 7, 8, 30);
        RecordChamCongCommand lenh = PhanQuyenTestFixture.coPhien(RecordChamCongCommand.vaoCa(10, thoiGianGioVao));

        KetQua<RecordChamCongBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isSuccess());

        RecordChamCongBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(new BigDecimal("0.50"), phieuThu.soGioDiMuon());
        assertEquals(TrangThaiChamCong.DI_MUON, phieuThu.trangThai());
    }

    @Test
    @DisplayName("Check-out đúng giờ: tính đủ số giờ làm việc và trạng thái DI_DUNG_GIO")
    void checkOutOnTime_calculatesWorkHoursAndSetsDungGio() {
        LocalDateTime thoiGianGioVao = LocalDateTime.of(2026, 11, 7, 8, 0);
        boXuLyThanhVien.handle(PhanQuyenTestFixture.coPhien(RecordChamCongCommand.vaoCa(10, thoiGianGioVao)));

        LocalDateTime thoiGianGioRa = LocalDateTime.of(2026, 11, 7, 17, 0);
        KetQua<RecordChamCongBienNhan> ketQua = boXuLyThanhVien.handle(PhanQuyenTestFixture.coPhien(RecordChamCongCommand.raCa(10, thoiGianGioRa)));
        assertTrue(ketQua.isSuccess());

        RecordChamCongBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(new BigDecimal("9.00"), phieuThu.soGioLam());
        assertEquals(new BigDecimal("0.00"), phieuThu.soGioVeSom());
        assertEquals(new BigDecimal("0.00"), phieuThu.soGioDiMuon());
        assertEquals(TrangThaiChamCong.DI_DUNG_GIO, phieuThu.trangThai());
    }

    @Test
    @DisplayName("Check-out về sớm 30 phút: tính số giờ về sớm 0.50 và trạng thái VE_SOM")
    void checkOutEarly_calculatesEarlyLeaveHoursAndSetsVeSom() {
        LocalDateTime thoiGianGioVao = LocalDateTime.of(2026, 11, 7, 8, 0);
        boXuLyThanhVien.handle(PhanQuyenTestFixture.coPhien(RecordChamCongCommand.vaoCa(10, thoiGianGioVao)));

        LocalDateTime thoiGianGioRa = LocalDateTime.of(2026, 11, 7, 16, 30);
        KetQua<RecordChamCongBienNhan> ketQua = boXuLyThanhVien.handle(PhanQuyenTestFixture.coPhien(RecordChamCongCommand.raCa(10, thoiGianGioRa)));
        assertTrue(ketQua.isSuccess());

        RecordChamCongBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(new BigDecimal("8.50"), phieuThu.soGioLam());
        assertEquals(new BigDecimal("0.50"), phieuThu.soGioVeSom());
        assertEquals(new BigDecimal("0.00"), phieuThu.soGioDiMuon());
        assertEquals(TrangThaiChamCong.VE_SOM, phieuThu.trangThai());
    }

    @Test
    @DisplayName("Vừa đi muộn 30 phút vừa về sớm 30 phút: trạng thái DI_MUON_VE_SOM")
    void checkInLateAndCheckOutEarly_setsDiMuonVeSom() {
        LocalDateTime thoiGianGioVao = LocalDateTime.of(2026, 11, 7, 8, 30);
        boXuLyThanhVien.handle(PhanQuyenTestFixture.coPhien(RecordChamCongCommand.vaoCa(10, thoiGianGioVao)));

        LocalDateTime thoiGianGioRa = LocalDateTime.of(2026, 11, 7, 16, 30);
        KetQua<RecordChamCongBienNhan> ketQua = boXuLyThanhVien.handle(PhanQuyenTestFixture.coPhien(RecordChamCongCommand.raCa(10, thoiGianGioRa)));
        assertTrue(ketQua.isSuccess());

        RecordChamCongBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(new BigDecimal("8.00"), phieuThu.soGioLam());
        assertEquals(new BigDecimal("0.50"), phieuThu.soGioDiMuon());
        assertEquals(new BigDecimal("0.50"), phieuThu.soGioVeSom());
        assertEquals(TrangThaiChamCong.DI_MUON_VE_SOM, phieuThu.trangThai());
    }

    @Test
    @DisplayName("Ghi nhận đồng thời check-in và check-out (recordBoth)")
    void recordBothAtOnce_calculatesAllFieldsCorrectly() {
        LocalDateTime thoiGianGioVao = LocalDateTime.of(2026, 11, 7, 8, 15); // Muộn 15p = 0.25h
        LocalDateTime thoiGianGioRa = LocalDateTime.of(2026, 11, 7, 16, 45); // Về sớm 15p = 0.25h

        RecordChamCongCommand lenh = PhanQuyenTestFixture.coPhien(RecordChamCongCommand.recordVaoCaRaCa(10, thoiGianGioVao, thoiGianGioRa));
        KetQua<RecordChamCongBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isSuccess());

        RecordChamCongBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(new BigDecimal("8.50"), phieuThu.soGioLam());
        assertEquals(new BigDecimal("0.25"), phieuThu.soGioDiMuon());
        assertEquals(new BigDecimal("0.25"), phieuThu.soGioVeSom());
        assertEquals(TrangThaiChamCong.DI_MUON_VE_SOM, phieuThu.trangThai());
    }

    @Test
    @DisplayName("Ca đêm qua ngày hôm sau: tính chính xác số giờ về sớm và giờ làm việc")
    void overnightShift_calculatesEarlyLeaveCorrectlyAcrossMidnight() {
        CaTruc demCaTruc = new CaTruc();
        demCaTruc.setId(2);
        demCaTruc.setTenCa("Ca Đêm Cấp Cứu");
        demCaTruc.setGioBatDau(LocalTime.of(22, 0));
        demCaTruc.setGioKetThuc(LocalTime.of(6, 0));
        khoLuuTruThanhVien.saveCaTruc(demCaTruc);

        LichLamViec demLichLamViec = new LichLamViec();
        demLichLamViec.setId(20);
        demLichLamViec.setMaNhanVien(101);
        demLichLamViec.setMaCaTruc(2);
        demLichLamViec.setNgayLamViec(LocalDate.of(2026, 11, 7));
        khoLuuTruThanhVien.saveLichLamViec(demLichLamViec);

        LocalDateTime thoiGianGioVao = LocalDateTime.of(2026, 11, 7, 22, 0);
        boXuLyThanhVien.handle(PhanQuyenTestFixture.coPhien(RecordChamCongCommand.vaoCa(20, thoiGianGioVao)));

        // Về sớm 30 phút: 05:30 sáng hôm sau thay vì 06:00
        LocalDateTime thoiGianGioRa = LocalDateTime.of(2026, 11, 8, 5, 30);
        KetQua<RecordChamCongBienNhan> ketQua = boXuLyThanhVien.handle(PhanQuyenTestFixture.coPhien(RecordChamCongCommand.raCa(20, thoiGianGioRa)));
        assertTrue(ketQua.isSuccess());

        RecordChamCongBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(new BigDecimal("7.50"), phieuThu.soGioLam());
        assertEquals(new BigDecimal("0.50"), phieuThu.soGioVeSom());
        assertEquals(TrangThaiChamCong.VE_SOM, phieuThu.trangThai());
    }

    @Test
    @DisplayName("Từ chối phân quyền khi tài khoản khác không có quyền quản lý chấm công hộ")
    void authorizationDenied_whenNonOwnerAndNonPrivilegedAttemptsCheckIn() {
        PhanQuyenNguCanh khongCoQuyenXacThuc = PhanQuyenTestFixture.nguCanh(
                999, 10, "DOCTOR", 1, 1, UUID.randomUUID()
        );

        RecordChamCongCommand lenh = PhanQuyenTestFixture.coPhien(RecordChamCongCommand.vaoCa(
                10,
                LocalDateTime.of(2026, 11, 7, 8, 0),
                khongCoQuyenXacThuc,
                null
        ));

        KetQua<RecordChamCongBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertFalse(ketQua.isSuccess());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getErrorCode().orElseThrow());
    }

    @Test
    @DisplayName("Cho phép người dùng tự chấm công cho chính lịch làm việc của mình")
    void authorizationAllowed_whenOwnerChecksIn() {
        PhanQuyenNguCanh chuSoHuuXacThuc = PhanQuyenTestFixture.nguCanh(
                101, 10, "DOCTOR", 1, 1, UUID.randomUUID()
        );

        RecordChamCongCommand lenh = PhanQuyenTestFixture.coPhien(RecordChamCongCommand.vaoCa(
                10,
                LocalDateTime.of(2026, 11, 7, 8, 0),
                chuSoHuuXacThuc,
                null
        ));

        KetQua<RecordChamCongBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isSuccess());
    }

    @Test
    @DisplayName("Báo lỗi khi mã lịch làm việc không tồn tại")
    void validationError_whenScheduleNotFound() {
        RecordChamCongCommand lenh = PhanQuyenTestFixture.coPhien(RecordChamCongCommand.vaoCa(
                999,
                LocalDateTime.of(2026, 11, 7, 8, 0)
        ));

        KetQua<RecordChamCongBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertFalse(ketQua.isSuccess());
        assertEquals("SCHEDULE_NOT_FOUND", ketQua.getErrorCode().orElseThrow());
    }

    @Test
    @DisplayName("Báo lỗi khi check-out trước check-in")
    void validationError_whenCheckOutBeforeCheckIn() {
        LocalDateTime thoiGianGioVao = LocalDateTime.of(2026, 11, 7, 8, 0);
        boXuLyThanhVien.handle(PhanQuyenTestFixture.coPhien(RecordChamCongCommand.vaoCa(10, thoiGianGioVao)));

        LocalDateTime khongHopLeGioRa = LocalDateTime.of(2026, 11, 7, 7, 30);
        KetQua<RecordChamCongBienNhan> ketQua = boXuLyThanhVien.handle(PhanQuyenTestFixture.coPhien(RecordChamCongCommand.raCa(10, khongHopLeGioRa)));
        assertFalse(ketQua.isSuccess());
        assertEquals("INVALID_TIME", ketQua.getErrorCode().orElseThrow());
    }

    @Test
    @DisplayName("Báo lỗi khi check-out nhưng chưa từng check-in")
    void validationError_whenCheckOutWithoutCheckIn() {
        KetQua<RecordChamCongBienNhan> ketQua = boXuLyThanhVien.handle(
                PhanQuyenTestFixture.coPhien(RecordChamCongCommand.raCa(10, LocalDateTime.of(2026, 11, 7, 17, 0)))
        );
        assertFalse(ketQua.isSuccess());
        assertEquals("CHECKIN_REQUIRED", ketQua.getErrorCode().orElseThrow());
    }
}

package vn.clinicmanagement.domain.attendance;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.time.LocalTime;
import static org.junit.jupiter.api.Assertions.*;

class QuyTacChamCongTheoCaTest {
    private final LocalDate ngay = LocalDate.of(2026, 12, 19);
    private final LocalTime sang = LocalTime.of(7, 30);
    private final LocalTime trua = LocalTime.of(11, 30);

    @Test void checkInTheoGioCaVaKhongVaoCaDaKetThuc() {
        assertFalse(QuyTacChamCongTheoCa.duocCheckIn(ngay, sang, trua, ngay.atTime(6, 29)));
        assertTrue(QuyTacChamCongTheoCa.duocCheckIn(ngay, sang, trua, ngay.atTime(6, 30)));
        assertFalse(QuyTacChamCongTheoCa.duocCheckIn(ngay, sang, trua, ngay.atTime(11, 30)));
        assertTrue(QuyTacChamCongTheoCa.duocCheckIn(ngay, LocalTime.of(13, 30), LocalTime.of(17, 30), ngay.atTime(13, 30)));
    }

    @Test void thieuGioRaKhongTuDienVaKhongChoCheckOutCaCu() {
        var vao = ngay.atTime(sang);
        assertTrue(QuyTacChamCongTheoCa.duocCheckOut(ngay, sang, trua, vao, null, ngay.atTime(12, 0)));
        assertFalse(QuyTacChamCongTheoCa.thieuCheckOut(ngay, sang, trua, vao, null, ngay.atTime(12, 0)));
        assertTrue(QuyTacChamCongTheoCa.thieuCheckOut(ngay, sang, trua, vao, null, ngay.atTime(12, 1)));
        assertFalse(QuyTacChamCongTheoCa.duocCheckOut(ngay, sang, trua, vao, null, ngay.atTime(13, 30)));
        assertFalse(QuyTacChamCongTheoCa.duocCheckOut(ngay, sang, trua, vao, ngay.atTime(trua), ngay.atTime(11, 31)));
    }

    @Test void caDemQuaNgayVanDuocChamDenHetThoiGianCho() {
        var batDau = LocalTime.of(22, 0);
        var ketThuc = LocalTime.of(6, 0);
        var vao = ngay.atTime(batDau);
        assertEquals(ngay.plusDays(1).atTime(ketThuc), QuyTacChamCongTheoCa.ketThuc(ngay, batDau, ketThuc));
        assertTrue(QuyTacChamCongTheoCa.duocCheckIn(ngay, batDau, ketThuc, ngay.plusDays(1).atTime(1, 0)));
        assertTrue(QuyTacChamCongTheoCa.duocCheckOut(ngay, batDau, ketThuc, vao, null, ngay.plusDays(1).atTime(6, 30)));
        assertTrue(QuyTacChamCongTheoCa.thieuCheckOut(ngay, batDau, ketThuc, vao, null, ngay.plusDays(1).atTime(6, 31)));
    }
}

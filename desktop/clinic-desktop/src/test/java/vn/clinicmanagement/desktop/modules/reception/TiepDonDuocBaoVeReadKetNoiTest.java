package vn.clinicmanagement.desktop.modules.reception;

import vn.clinicmanagement.desktop.modules.reception.manhinh.DangKyKhamBenhManHinh;

import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongQuery;
import vn.clinicmanagement.application.reception.get.GetTiepDonHangDoiQuery;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TiepDonDuocBaoVeReadKetNoiTest {
    @Test
    void receptionPanelRoutesProtectedReadsThroughApplicationHandlers() throws IOException {
        Path duongDanPhanHeNguon = Path.of("src/main/java/vn/clinicmanagement/desktop/modules/reception/manhinh/DangKyKhamBenhManHinh.java");
        Path duongDanNguon = Files.exists(duongDanPhanHeNguon)
                ? duongDanPhanHeNguon
                : Path.of("clinic-desktop/src/main/java/vn/clinicmanagement/desktop/modules/reception/manhinh/DangKyKhamBenhManHinh.java");
        String nguon = Files.readString(duongDanNguon);

        assertFalse(nguon.contains("services.rooms().getActiveRooms()"));
        assertFalse(nguon.contains("services.patients().search("));
        assertFalse(nguon.contains("services.queue().layHangDoiTiepDon("));
        assertFalse(nguon.contains("services.queue().layTongHopPhongKhamTheoNgay("));
        assertTrue(nguon.contains("boXuLyCacPhongThanhVien.handle("));
        assertTrue(nguon.contains("new GetHoatDongTiepDonPhongQuery("));
        assertTrue(nguon.contains("boXuLyHangDoiThanhVien.handle("));
        assertTrue(nguon.contains("new GetTiepDonHangDoiQuery("));
        assertTrue(nguon.contains("boXuLyTimKiemCacBenhNhan.handle("));
    }
}

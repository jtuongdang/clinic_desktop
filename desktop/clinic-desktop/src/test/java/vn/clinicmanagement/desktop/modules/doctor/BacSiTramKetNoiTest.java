package vn.clinicmanagement.desktop.modules.doctor;

import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;

import vn.clinicmanagement.desktop.modules.doctor.model.BenhNhanKhamDuLieu;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.MucLuotKham;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.patienthistory.get.GetBenhNhanTienSuHandler;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonHangDoiBacSiRepository;
import vn.clinicmanagement.application.reception.get.GetBacSiHangDoiHandler;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.domain.repositories.ITienSuBenhRepository;

import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.InvocationTargetException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class BacSiTramKetNoiTest {

    @AfterEach
    void tearDown() {
        NguoiDungPhien.getInstance().clearSession();
    }

    @Test
    @DisplayName("DoctorStationPanel initializes cleanly without hardcoded TEST BN 060 / TEST BN 033 sample data")
    void initializesWithoutHardcodedSampleData() {
        BacSiDieuTriManHinh bangDieuKhien = new BacSiDieuTriManHinh();
        assertNotNull(bangDieuKhien);

        List<JLabel> cacNhan = descendantsOfType(bangDieuKhien, JLabel.class);
        for (JLabel lbl : cacNhan) {
            String vanBan = lbl.getText();
            if (vanBan != null) {
                assertFalse(vanBan.contains("TEST BN 060"), "Must not contain TEST BN 060: " + vanBan);
                assertFalse(vanBan.contains("TEST BN 033"), "Must not contain TEST BN 033: " + vanBan);
            }
        }
    }

    @Test
    @DisplayName("Loads real doctor queue data and updates UI components dynamically")
    void loadsRealDoctorQueueAndUpdatesComponents() throws Exception {
        List<TiepDonHangDoiMatHang> tongHopHangDoi = List.of(
                new TiepDonHangDoiMatHang(10, 101, "BN-2026-001", "Nguyễn Văn Thực",
                        1, "Phòng Khám Nội 1", 1, "01", "Chờ khám", LocalDateTime.of(2026, 11, 7, 8, 30)),
                new TiepDonHangDoiMatHang(11, 102, "BN-2026-002", "Trần Thị Thật",
                        1, "Phòng Khám Nội 1", 2, "02", "Chờ khám", LocalDateTime.of(2026, 11, 7, 8, 45))
        );

        ITiepDonHangDoiBacSiRepository congGiaLap = (date, facilityId, departmentId) -> tongHopHangDoi;
        PhanQuyenDichVu giaLapXacThuc = createMockAuthzService();
        RecordingAuditPort congKiemToan = new RecordingAuditPort();

        GetBacSiHangDoiHandler boXuLyHangDoi = new GetBacSiHangDoiHandler(congGiaLap, giaLapXacThuc, congKiemToan);
        ITienSuBenhRepository lichSuKhoLuuTru = createMockHistoryRepo();
        GetBenhNhanTienSuHandler boXuLyLichSu = new GetBenhNhanTienSuHandler(lichSuKhoLuuTru, giaLapXacThuc, congKiemToan);

        BacSiCompositionRoot.Services cacDichVu = new BacSiCompositionRoot.Services(boXuLyHangDoi, boXuLyLichSu);
        BacSiDieuTriManHinh bangDieuKhien = new BacSiDieuTriManHinh(cacDichVu);

        runOnEdtAndWait(bangDieuKhien::refreshData);
        // Chờ ngắn để `SwingWorker` chạy nền và EDT cập nhật giao diện.
        Thread.sleep(200);

        List<BenhNhanKhamDuLieu> daTaiCacBenhNhan = bangDieuKhien.getQueueSidebar().getPatients();
        assertEquals(2, daTaiCacBenhNhan.size());
        assertEquals("Nguyễn Văn Thực", daTaiCacBenhNhan.get(0).getName());
        assertEquals("BN-2026-001", daTaiCacBenhNhan.get(0).getCode());
        assertEquals("Trần Thị Thật", daTaiCacBenhNhan.get(1).getName());
        assertEquals("BN-2026-002", daTaiCacBenhNhan.get(1).getCode());

        // Kiểm tra nhãn giao diện đã cập nhật theo bệnh nhân được chọn.
        List<JLabel> cacNhan = descendantsOfType(bangDieuKhien, JLabel.class);
        boolean timThayThucBenhNhan = false;
        for (JLabel lbl : cacNhan) {
            String vanBan = lbl.getText();
            if (vanBan != null && vanBan.contains("Nguyễn Văn Thực")) {
                timThayThucBenhNhan = true;
            }
            if (vanBan != null) {
                assertFalse(vanBan.contains("TEST BN 060"));
                assertFalse(vanBan.contains("TEST BN 033"));
            }
        }
        assertTrue(timThayThucBenhNhan, "Doctor station UI must display real patient name");
    }

    @Test
    @DisplayName("Handles empty queue gracefully without crashing or showing dummy data")
    void handlesEmptyQueueGracefully() throws Exception {
        ITiepDonHangDoiBacSiRepository congRong = (date, facilityId, departmentId) -> List.of();
        PhanQuyenDichVu giaLapXacThuc = createMockAuthzService();
        RecordingAuditPort congKiemToan = new RecordingAuditPort();

        GetBacSiHangDoiHandler boXuLyHangDoi = new GetBacSiHangDoiHandler(congRong, giaLapXacThuc, congKiemToan);
        ITienSuBenhRepository lichSuKhoLuuTru = createMockHistoryRepo();
        GetBenhNhanTienSuHandler boXuLyLichSu = new GetBenhNhanTienSuHandler(lichSuKhoLuuTru, giaLapXacThuc, congKiemToan);

        BacSiCompositionRoot.Services cacDichVu = new BacSiCompositionRoot.Services(boXuLyHangDoi, boXuLyLichSu);
        BacSiDieuTriManHinh bangDieuKhien = new BacSiDieuTriManHinh(cacDichVu);

        runOnEdtAndWait(bangDieuKhien::refreshData);
        Thread.sleep(150);

        assertEquals(0, bangDieuKhien.getQueueSidebar().getPatients().size());
        assertEquals(0, bangDieuKhien.getInFlightWorkersCount());
    }

    @Test
    void actionBarDoesNotOpenUnrelatedOrUnwiredTabs() throws Exception {
        runOnEdtAndWait(() -> {
            BacSiDieuTriManHinh bangDieuKhien = new BacSiDieuTriManHinh();
            var thanh = bangDieuKhien.getActionBar();
            JTabbedPane cacThe = bangDieuKhien.getClinicalTabs();

            for (JButton khongKhaDung : List.of(thanh.getBtnService(), thanh.getBtnMedicine(),
                    thanh.getBtnRegimen(), thanh.getBtnPayment())) {
                if (khongKhaDung != thanh.getBtnMedicine()) assertFalse(khongKhaDung.isEnabled());
                khongKhaDung.doClick(0);
                assertEquals(0, cacThe.getSelectedIndex());
            }
            thanh.getBtnMedicalRecord().doClick(0);
            thanh.getBtnPrint().doClick(0);
            thanh.getBtnMenu().doClick(0);
            assertEquals(0, cacThe.getSelectedIndex());
        });
    }

    @Test
    void opensExistingSectionsForSelectedVisitAndStopsRoutingWhenScopeChanges() throws Exception {
        var truocDoDangKy = LocalDateTime.of(2026, 12, 10, 8, 30);
        var ngayDaXepLich = LocalDate.of(2026, 12, 12);
        var hangDoi = List.of(
                new TiepDonHangDoiMatHang(41, 101, "QA-101", "Bệnh nhân QA",
                        1, "Phòng QA", 1, "01", "CHO_KHAM", truocDoDangKy, ngayDaXepLich),
                new TiepDonHangDoiMatHang(42, 101, "QA-101", "Bệnh nhân QA",
                        1, "Phòng QA", 2, "02", "DANG_KHAM", truocDoDangKy, ngayDaXepLich));
        var auth = createMockAuthzService();
        var kiemToan = new RecordingAuditPort();
        var cacDichVu = new BacSiCompositionRoot.Services(
                new GetBacSiHangDoiHandler((date, facility, department) -> {
                    assertEquals(1, facility);
                    assertEquals(1, department);
                    return hangDoi;
                }, auth, kiemToan),
                new GetBenhNhanTienSuHandler(createMockHistoryRepo(), auth, kiemToan));

        var dongHo = Clock.systemUTC();
        var vongDoi = new PhienVongDoiDichVu(NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)), dongHo, kiemToan, Runnable::run);
        vongDoi.startSession(new DaHoanTatDangNhapPhien(1, "qa", "Bác sĩ QA",
                new DaXacThucNguoiDung.RoleChoice(1, "DOCTOR", "Bác sĩ"),
                new DaXacThucNguoiDung.WorkScopeChoice(1, "Cơ sở QA", 1, "Khoa QA"),
                UUID.randomUUID(), dongHo.instant()));

        List<MucLuotKham> opened = new ArrayList<>();
        BacSiDieuTriManHinh[] boChua = new BacSiDieuTriManHinh[1];
        runOnEdtAndWait(() -> {
            boChua[0] = new BacSiDieuTriManHinh(cacDichVu, vongDoi, (patient, section) -> {
                assertEquals(42, patient.getVisitId());
                assertEquals(ngayDaXepLich, patient.getVisitDate());
                opened.add(section);
            });
            boChua[0].onShow();
            assertFalse(findVisitButton(boChua[0], MucLuotKham.CONG_KHAM).isEnabled());
        });

        BacSiDieuTriManHinh bangDieuKhien = boChua[0];
        long hanChot = System.nanoTime() + Duration.ofSeconds(3).toNanos();
        while (bangDieuKhien.getInFlightWorkersCount() != 0 && System.nanoTime() < hanChot) {
            Thread.sleep(15);
        }
        runOnEdtAndWait(() -> {
            assertEquals(2, bangDieuKhien.getQueueSidebar().getPatients().size());
            bangDieuKhien.getQueueSidebar().selectBacSiBenhNhanTrongHangDoi(1);
            bangDieuKhien.getActionBar().getBtnMedicine().doClick(0);
            assertEquals("Thuốc", bangDieuKhien.getClinicalTabs().getTitleAt(bangDieuKhien.getClinicalTabs().getSelectedIndex()));
            for (MucLuotKham muc : List.of(MucLuotKham.CONG_KHAM, MucLuotKham.THUOC, MucLuotKham.XU_TRI)) {
                JButton mo = findVisitButton(bangDieuKhien, muc);
                assertTrue(mo.isEnabled());
                mo.doClick(0);
            }
            assertEquals(List.of(MucLuotKham.CONG_KHAM, MucLuotKham.THUOC, MucLuotKham.XU_TRI), opened);
            vongDoi.clear();
            findVisitButton(bangDieuKhien, MucLuotKham.CONG_KHAM).doClick(0);
            assertEquals(3, opened.size());
            bangDieuKhien.onHide();
            assertFalse(findVisitButton(bangDieuKhien, MucLuotKham.CONG_KHAM).isEnabled());
            assertTrue(bangDieuKhien.getQueueSidebar().getPatients().isEmpty());
        });
    }

    private static JButton findVisitButton(BacSiDieuTriManHinh panel, MucLuotKham section) {
        return descendantsOfType(panel, JButton.class).stream()
                .filter(button -> ("doctor.open." + section.name()).equals(button.getName()))
                .findFirst().orElseThrow();
    }

    private static void runOnEdtAndWait(Runnable action) throws InterruptedException, InvocationTargetException {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeAndWait(action);
        }
    }

    private static PhanQuyenDichVu createMockAuthzService() {
        vn.clinicmanagement.domain.identity.NhanVien nhanVien = new vn.clinicmanagement.domain.identity.NhanVien();
        nhanVien.setId(1);
        vn.clinicmanagement.domain.identity.VaiTro vaiTro = new vn.clinicmanagement.domain.identity.VaiTro();
        vaiTro.setId(1);
        vaiTro.setTenVaiTro("DOCTOR");
        vn.clinicmanagement.domain.repositories.INhanVienRepository cacNhanVien = (vn.clinicmanagement.domain.repositories.INhanVienRepository) java.lang.reflect.Proxy.newProxyInstance(
                vn.clinicmanagement.domain.repositories.INhanVienRepository.class.getClassLoader(),
                new Class<?>[]{vn.clinicmanagement.domain.repositories.INhanVienRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findTheoId" -> Optional.of(nhanVien);
                    case "getVaiTroDaPhanCong" -> List.of(vaiTro);
                    case "getPhamViLamViecDaPhanCong" -> List.of(new vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi(
                            1, "Synthetic facility", 1, "Synthetic department"));
                    default -> null;
                });
        vn.clinicmanagement.domain.system.MaTranPhanQuyen quyen = new vn.clinicmanagement.domain.system.MaTranPhanQuyen();
        quyen.setMaVaiTro(1);
        quyen.setPhanHe("TIEP_DON");
        quyen.setHanhDong(vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM);
        quyen.setDuocPhep(true);
        quyen.setPhamViDuLieu(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.KHOA_PHONG);
        vn.clinicmanagement.domain.repositories.IHeThongRepository heThong = new vn.clinicmanagement.domain.repositories.IHeThongRepository() {
            @Override public List<vn.clinicmanagement.domain.system.MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) { return List.of(quyen); }
            @Override public Optional<String> getGiaTriThamSoHeThong(String key) { return Optional.empty(); }
        };
        return new PhanQuyenDichVu(
                sessionId -> Optional.of(new ITraCuuPhienHoatDong.ActiveSession(
                        sessionId, 1, 1, "DOCTOR", 1, 1, true, true, true)),
                cacNhanVien, heThong);
    }

    private static <T extends Component> List<T> descendantsOfType(Container root, Class<T> type) {
        List<T> matches = new ArrayList<>();
        for (Component thanhPhan : root.getComponents()) {
            if (type.isInstance(thanhPhan)) {
                matches.add(type.cast(thanhPhan));
            }
            if (thanhPhan instanceof Container) {
                matches.addAll(descendantsOfType((Container) thanhPhan, type));
            }
        }
        return matches;
    }

    private static ITienSuBenhRepository createMockHistoryRepo() {
        return (ITienSuBenhRepository) java.lang.reflect.Proxy.newProxyInstance(
                ITienSuBenhRepository.class.getClassLoader(),
                new Class<?>[]{ITienSuBenhRepository.class},
                (proxy, method, args) -> {
                    if ("getTienSuTheoBenhNhanTrongPhamVi".equals(method.getName())) return List.of();
                    return null;
                });
    }

    static class RecordingAuditPort implements IKiemToanWriteRepository {
        @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
    }
}

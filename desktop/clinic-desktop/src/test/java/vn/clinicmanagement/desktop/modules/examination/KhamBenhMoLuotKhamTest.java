package vn.clinicmanagement.desktop.modules.examination;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktopFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.examination.queue.KhamBenhHangDoiMatHang;
import vn.clinicmanagement.application.examination.queue.KhamBenhHangDoiMatHang.ThongTinXacThuc;
import vn.clinicmanagement.application.reception.print.PhieuDangKyKhamDTO;
import vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamQuery;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.MucLuotKham;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class KhamBenhMoLuotKhamTest {

    @AfterEach
    void clearSession() {
        NguoiDungPhien.getInstance().clearSession();
    }

    @Test
    void opensExactVisitAndShowsConfirmedFeeWithoutFallingBackToAnotherVisit() throws Exception {
        var ngay = LocalDate.of(2026, 12, 12);
        var dongHo = Clock.systemUTC();
        var vongDoi = new PhienVongDoiDichVu(NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)), dongHo,
                new IKiemToanWriteRepository() {
                    @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
                    @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {}
                    @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
                    @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
                }, Runnable::run);
        vongDoi.startSession(new DaHoanTatDangNhapPhien(51, "qa", "Bác sĩ QA",
                new DaXacThucNguoiDung.RoleChoice(3, "DOCTOR", "Bác sĩ"),
                new DaXacThucNguoiDung.WorkScopeChoice(9, "Cơ sở QA", 14, "Khoa QA"),
                UUID.randomUUID(), dongHo.instant()));
        var nguoiThucHien = KhamBenhPhienNguCanh.current();

        var cacDichVu = KhamBenhCompositionRoot.createDefault();
        ((KhamBenhCompositionRoot.InMemoryExamQueuePort) cacDichVu.examQueue()).setQueueItems(List.of(
                visit(41, ngay), visit(42, ngay)));
        AtomicReference<GetPhieuDangKyKhamQuery> daXem = new AtomicReference<>();
        var bangDieuKhien = onEdt(() -> new KhamBenhManHinh(PhanQuyenDesktopFixture.coPhamVi(cacDichVu), query -> {
            assertFalse(SwingUtilities.isEventDispatchThread());
            daXem.set(query);
            if (query.idLuotKham() != 42) return KetQua.failure("DENIED", "Ngoài phạm vi công khám.");
            return KetQua.success(new PhieuDangKyKhamDTO(42, "QA-101", "Cơ sở QA",
                    "", "", "Bệnh nhân QA", null, "", "", "Phòng QA", ngay.atTime(8, 30),
                    null, "", List.of(new PhieuDangKyKhamDTO.DongDichVu(
                            "Khám nội QA", BigDecimal.valueOf(2), BigDecimal.valueOf(124500)))));
        }));
        JTable cacMucGia = onEdt(() -> (JTable) find(bangDieuKhien, "examination.consultation.price"));
        JLabel trangThai = onEdt(() -> (JLabel) find(bangDieuKhien, "examination.consultation.status"));
        JTextField xacMinhTrangThai = onEdt(() -> (JTextField) find(bangDieuKhien, "examination.verification.status"));
        JTextField xacMinhCccd = onEdt(() -> (JTextField) find(bangDieuKhien, "examination.verification.cccd"));
        JTextArea ghiChuXacMinh = onEdt(() -> (JTextArea) find(bangDieuKhien, "examination.verification.note"));
        SwingUtilities.invokeAndWait(() -> bangDieuKhien.openKhamBenhLuotKham(42, ngay, MucLuotKham.CONG_KHAM));
        awaitEdt(() -> cacMucGia.getRowCount() == 1);
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(42, bangDieuKhien.getTreatmentResolutionTabPanel().getCurrentVisitId());
            assertEquals("Khám nội QA", cacMucGia.getValueAt(0, 0));
            assertEquals("2", cacMucGia.getValueAt(0, 1));
            assertEquals("124,500", cacMucGia.getValueAt(0, 2));
            assertEquals("249,000", cacMucGia.getValueAt(0, 3));
            assertFalse(cacMucGia.isCellEditable(0, 2));
            assertTrue(trangThai.getText().contains("249,000"));
            assertEquals(42, daXem.get().idLuotKham());
            assertEquals(nguoiThucHien, daXem.get().nguCanhPhanQuyen());
            assertEquals(HanhDongQuyen.XEM, daXem.get().hanhDong());
            assertEquals("Đã đối chiếu CCCD / VNeID", xacMinhTrangThai.getText());
            assertEquals("QA-CCCD", xacMinhCccd.getText());
            assertEquals("Đã đối chiếu lượt 42", ghiChuXacMinh.getText());
            assertFalse(xacMinhTrangThai.isEditable());
            assertFalse(ghiChuXacMinh.isEditable());
            bangDieuKhien.openKhamBenhLuotKham(41, ngay, MucLuotKham.CONG_KHAM);
            assertEquals(0, cacMucGia.getRowCount());
        });

        awaitEdt(() -> trangThai.getText().contains("Ngoài phạm vi"));
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(41, daXem.get().idLuotKham());
            assertEquals(0, cacMucGia.getRowCount());
            assertEquals("Chưa xác thực", xacMinhTrangThai.getText());
            assertTrue(ghiChuXacMinh.getText().isEmpty());
            daXem.set(null);
            bangDieuKhien.openKhamBenhLuotKham(42, ngay, MucLuotKham.XU_TRI);
        });
        awaitEdt(() -> bangDieuKhien.getClinicalTabs().getSelectedComponent() == bangDieuKhien.getTreatmentResolutionTabPanel());
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(42, bangDieuKhien.getTreatmentResolutionTabPanel().getCurrentVisitId());
            bangDieuKhien.openKhamBenhLuotKham(41, ngay, MucLuotKham.THUOC);
        });
        awaitEdt(() -> {
            var cacThe = bangDieuKhien.getClinicalTabs();
            return cacThe.getTitleAt(cacThe.getSelectedIndex()).startsWith("Thuốc(");
        });
        SwingUtilities.invokeAndWait(() -> bangDieuKhien.openKhamBenhLuotKham(41, ngay, MucLuotKham.KHAM_LAM_SANG));
        awaitEdt(() -> {
            var cacThe = bangDieuKhien.getClinicalTabs();
            return bangDieuKhien.getTreatmentResolutionTabPanel().getCurrentVisitId() == 41
                    && "Khám Bệnh".equals(cacThe.getTitleAt(cacThe.getSelectedIndex()));
        });
        ((KhamBenhCompositionRoot.InMemoryExamQueuePort) cacDichVu.examQueue()).setHistory(101, List.of(
                new vn.clinicmanagement.application.examination.queue.KhamBenhLichSuMatHang(41, "DANG_KHAM",
                        ngay.atTime(9, 0), null, "Khám bệnh", "THU_PHI", "Khoa QA", "Phòng QA", ""),
                new vn.clinicmanagement.application.examination.queue.KhamBenhLichSuMatHang(42, "HOAN_THANH",
                        ngay.minusDays(1).atTime(8, 0), ngay.minusDays(1).atTime(9, 0),
                        "Khám bệnh", "THU_PHI", "Khoa QA", "Phòng QA", "")));
        SwingUtilities.invokeAndWait(bangDieuKhien::refreshData);
        JTable lichSu = onEdt(() -> (JTable) find(bangDieuKhien, "examination.history"));
        awaitEdt(() -> lichSu.getRowCount() == 2);
        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhien.getClinicalTabs().setSelectedIndex(0);
            lichSu.setRowSelectionInterval(1, 1);
        });
        JLabel trangThaiLichSu = onEdt(() -> (JLabel) find(bangDieuKhien, "examination.history.status"));
        awaitEdt(() -> bangDieuKhien.getTreatmentResolutionTabPanel().getCurrentVisitId() == 42
                && trangThaiLichSu.getText().contains("Đang xem lượt cũ"));
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(42, getField(bangDieuKhien.getLabOrderTabPanel(), "hienTaiMaLuotKham"));
            assertEquals(42, getField(bangDieuKhien.getPrescriptionTabPanel(), "hienTaiMaLuotKham"));
            assertEquals(42, getField(bangDieuKhien.getSuppliesTabPanel(), "hienTaiMaLuotKham"));
            JButton quayLai = (JButton) find(bangDieuKhien, "examination.history.return");
            assertTrue(quayLai.isVisible());
            quayLai.doClick(0);
            assertEquals(41, bangDieuKhien.getTreatmentResolutionTabPanel().getCurrentVisitId());
            assertFalse(quayLai.isVisible());
        });
        JButton taoChanDoanHinhAnh = onEdt(() -> (JButton) find(bangDieuKhien, "examination.imaging.create"));
        awaitEdt(taoChanDoanHinhAnh::isEnabled);
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(41, bangDieuKhien.getTreatmentResolutionTabPanel().getCurrentVisitId());
            assertNull(daXem.get(), "Chỉ tải công khám khi thẻ được chọn");
            var cacThe = bangDieuKhien.getClinicalTabs();
            int chiSoChanDoanHinhAnh = cacThe.indexOfTab("CĐHA(0)");
            assertTrue(cacThe.isEnabledAt(chiSoChanDoanHinhAnh));
            cacThe.setSelectedIndex(chiSoChanDoanHinhAnh);
            taoChanDoanHinhAnh.doClick(0);
            assertTrue(bangDieuKhien.getServiceOrderPanel().isVisible());
            JButton quayLai = findButton(bangDieuKhien.getServiceOrderPanel(), "Quay lại");
            assertNotNull(quayLai);
            quayLai.doClick(0);
            assertFalse(bangDieuKhien.getServiceOrderPanel().isVisible());
            assertEquals(chiSoChanDoanHinhAnh, cacThe.getSelectedIndex());
            bangDieuKhien.openKhamBenhLuotKham(99, ngay, MucLuotKham.THUOC);
        });
        awaitEdt(() -> bangDieuKhien.getTabPatientsTextForTest().contains("(2)"));
        SwingUtilities.invokeAndWait(() -> {
            assertFalse(bangDieuKhien.getClinicalTabs().isVisible());
            assertEquals(0, bangDieuKhien.getTreatmentResolutionTabPanel().getCurrentVisitId());
            assertTrue(xacMinhCccd.getText().isEmpty());
            assertTrue(xacMinhTrangThai.getText().isEmpty());
            bangDieuKhien.onHide();
        });
    }

    private static Object getField(Object instance, String name) {
        try {
            var truong = instance.getClass().getDeclaredField(name);
            truong.setAccessible(true);
            return truong.get(instance);
        } catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }

    private static KhamBenhHangDoiMatHang visit(int id, LocalDate date) {
        return new KhamBenhHangDoiMatHang(101, "QA-101", "Bệnh nhân QA", "M", LocalDate.of(1990, 1, 1),
                "", "", "", "", "", "", id, Integer.toString(id), "CHO_KHAM", "Khám bệnh",
                "THU_PHI", "Khoa QA", "Phòng QA", "Bác sĩ QA", date.atTime(8, 0), null, "", "", 0,
                new ThongTinXacThuc("QA-CCCD", date.minusYears(1), "Nơi cấp QA", "QA-BHYT",
                        id == 42 ? "Đã đối chiếu CCCD / VNeID" : "", id == 42 ? "Đã đối chiếu lượt 42" : ""));
    }

    private static void awaitEdt(BooleanSupplier ready) throws Exception {
        long hanChot = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (System.nanoTime() < hanChot) {
            if (onEdt(ready::getAsBoolean)) return;
            Thread.sleep(15);
        }
        assertTrue(onEdt(ready::getAsBoolean), "Màn Khám Bệnh chưa cập nhật sau khi tải nền");
    }

    private static <T> T onEdt(Callable<T> operation) throws Exception {
        FutureTask<T> tacVu = new FutureTask<>(operation);
        SwingUtilities.invokeAndWait(tacVu);
        return tacVu.get();
    }

    private static JButton findButton(Container root, String text) {
        for (Component con : root.getComponents()) {
            if (con instanceof JButton nut && text.equals(nut.getText())) return nut;
            if (con instanceof Container khungChua) {
                JButton timThay = findButton(khungChua, text);
                if (timThay != null) return timThay;
            }
        }
        return null;
    }

    private static Component find(Container root, String name) {
        for (Component con : root.getComponents()) {
            if (name.equals(con.getName())) return con;
            if (con instanceof Container khungChua) {
                Component timThay = find(khungChua, name);
                if (timThay != null) return timThay;
            }
        }
        return null;
    }
}

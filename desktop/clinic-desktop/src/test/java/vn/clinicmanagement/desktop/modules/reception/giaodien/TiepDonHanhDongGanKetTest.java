package vn.clinicmanagement.desktop.modules.reception.giaodien;

import vn.clinicmanagement.desktop.modules.reception.dangky.TrangThaiPhongKhamKhung;

import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class TiepDonHanhDongGanKetTest {

    @Test
    void luaChonPhieuTheoIdLuotKhamKeCaKhiSapXepVaTaiLaiBang() throws Exception {
        onEdt(() -> {
            var bangDieuKhien = new TrangThaiPhongKhamKhung();
            var a = new vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang(101, 1, "A", "Cùng tên", 1, "PK 1", 2, "02", "CHO_KHAM", null);
            var b = new vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang(202, 2, "B", "Cùng tên", 1, "PK 1", 1, "01", "CHO_KHAM", null);
            bangDieuKhien.setQueue(java.util.List.of(a, b));
            JTable bang = bangDieuKhien.getQueueTable(); bang.setAutoCreateRowSorter(true);
            bang.getRowSorter().toggleSortOrder(1); bang.setRowSelectionInterval(0, 0);
            assertEquals(202, bangDieuKhien.getSelectedVisitId());
            bangDieuKhien.setQueue(java.util.List.of(a));
            assertNull(bangDieuKhien.getSelectedVisitId());
            bang.setRowSelectionInterval(0, 0); assertEquals(101, bangDieuKhien.getSelectedVisitId());
            return null;
        });
    }

    @Test
    void nutInVaF3CungGoiMotHanhDongVaBiChanKhiDangLuu() throws Exception {
        onEdt(() -> {
            AtomicInteger cacLanGoi = new AtomicInteger();
            TiepDonChanTrangThanh chanTrang = new TiepDonChanTrangThanh();
            chanTrang.setOnPrint(cacLanGoi::incrementAndGet);
            JButton nut = findButtonContaining(chanTrang, "In Phiếu Khám");
            Object khoa = chanTrang.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke("F3"));
            assertNotNull(khoa);
            Action hanhDong = chanTrang.getActionMap().get(khoa);
            nut.doClick(); hanhDong.actionPerformed(new ActionEvent(chanTrang, 0, "F3"));
            assertEquals(2, cacLanGoi.get());
            chanTrang.setSaving(true); nut.doClick(); hanhDong.actionPerformed(new ActionEvent(chanTrang, 0, "F3"));
            assertEquals(2, cacLanGoi.get());
            return null;
        });
    }

    @Test
    void toolbarAndFooterExposeReplaceableActionsAndSavingState() throws Exception {
        onEdt(() -> {
            AtomicInteger soLuongLamMoi = new AtomicInteger();
            AtomicInteger soLuongMoi = new AtomicInteger();
            AtomicInteger soLuongLuu = new AtomicInteger();

            TiepDonThanhCongCu thanhCongCu = new TiepDonThanhCongCu();
            thanhCongCu.setOnRefresh(soLuongLamMoi::incrementAndGet);
            thanhCongCu.setOnNew(soLuongMoi::incrementAndGet);
            findButton(thanhCongCu, "Làm Mới").doClick();
            findButton(thanhCongCu, "Bệnh Nhân Mới").doClick();

            TiepDonChanTrangThanh chanTrang = new TiepDonChanTrangThanh();
            chanTrang.setOnSave(soLuongLuu::incrementAndGet);
            chanTrang.setOnNew(soLuongMoi::incrementAndGet);
            JButton luu = findButtonContaining(chanTrang, "Lưu Lại");
            chanTrang.setSaving(true);
            assertFalse(luu.isEnabled());
            luu.doClick();
            assertEquals(0, soLuongLuu.get());
            chanTrang.setSaving(false);
            luu.doClick();
            findButtonContaining(chanTrang, "Bệnh Nhân Mới").doClick();

            assertEquals(1, soLuongLamMoi.get());
            assertEquals(2, soLuongMoi.get());
            assertEquals(1, soLuongLuu.get());
            return null;
        });
    }

    @Test
    void footerBarBindsF1AndF2ShortcutsRespectingSavingState() throws Exception {
        onEdt(() -> {
            AtomicInteger soLuongMoi = new AtomicInteger();
            AtomicInteger soLuongLuu = new AtomicInteger();

            TiepDonChanTrangThanh chanTrang = new TiepDonChanTrangThanh();
            chanTrang.setOnNew(soLuongMoi::incrementAndGet);
            chanTrang.setOnSave(soLuongLuu::incrementAndGet);

            InputMap anhXaDauVao = chanTrang.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
            ActionMap bangHanhDong = chanTrang.getActionMap();

            KeyStroke phimF1 = KeyStroke.getKeyStroke("F1");
            KeyStroke phimF2 = KeyStroke.getKeyStroke("F2");

            Object khoaHanhDongF1 = anhXaDauVao.get(phimF1);
            Object khoaHanhDongF2 = anhXaDauVao.get(phimF2);
            assertNotNull(khoaHanhDongF1, "F1 key must be bound in WHEN_IN_FOCUSED_WINDOW InputMap");
            assertNotNull(khoaHanhDongF2, "F2 key must be bound in WHEN_IN_FOCUSED_WINDOW InputMap");

            Action hanhDongF1 = bangHanhDong.get(khoaHanhDongF1);
            Action hanhDongF2 = bangHanhDong.get(khoaHanhDongF2);
            assertNotNull(hanhDongF1, "ActionMap must contain an action for F1");
            assertNotNull(hanhDongF2, "ActionMap must contain an action for F2");

            // F1 triggers onNew
            hanhDongF1.actionPerformed(new ActionEvent(chanTrang, ActionEvent.ACTION_PERFORMED, "F1"));
            assertEquals(1, soLuongMoi.get(), "F1 shortcut should trigger onNew");

            // F2 gọi `onSave` khi chức năng được bật.
            hanhDongF2.actionPerformed(new ActionEvent(chanTrang, ActionEvent.ACTION_PERFORMED, "F2"));
            assertEquals(1, soLuongLuu.get(), "F2 shortcut should trigger onSave when not saving");

            // F2 không gọi `onSave` khi trạng thái đang lưu là `true`.
            chanTrang.setSaving(true);
            hanhDongF2.actionPerformed(new ActionEvent(chanTrang, ActionEvent.ACTION_PERFORMED, "F2"));
            assertEquals(1, soLuongLuu.get(), "F2 shortcut should not trigger onSave when saving");

            // F2 gọi lại `onSave` sau khi đặt trạng thái đang lưu về `false`.
            chanTrang.setSaving(false);
            hanhDongF2.actionPerformed(new ActionEvent(chanTrang, ActionEvent.ACTION_PERFORMED, "F2"));
            assertEquals(2, soLuongLuu.get(), "F2 shortcut should trigger onSave once saving state is cleared");

            return null;
        });
    }

    private static JButton findButton(Container container, String text) {
        return findButtons(container).stream()
                .filter(button -> text.equals(button.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing button: " + text));
    }

    private static JButton findButtonContaining(Container container, String text) {
        return findButtons(container).stream()
                .filter(button -> button.getText() != null && button.getText().contains(text))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing button containing: " + text));
    }

    private static java.util.List<JButton> findButtons(Container container) {
        java.util.List<JButton> cacNut = new java.util.ArrayList<>();
        for (Component thanhPhan : container.getComponents()) {
            if (thanhPhan instanceof JButton nut) cacNut.add(nut);
            if (thanhPhan instanceof Container con) cacNut.addAll(findButtons(con));
        }
        return cacNut;
    }

    private static <T> T onEdt(Callable<T> callable) throws Exception {
        FutureTask<T> tacVu = new FutureTask<>(callable);
        SwingUtilities.invokeAndWait(tacVu);
        return tacVu.get();
    }
}

package vn.clinicmanagement.desktop.modules.reception.dangky;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.reception.queue.PhongKhamPhongHangDoiTongHop;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;

import javax.swing.*;
import javax.swing.table.TableModel;
import java.awt.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;

import static org.junit.jupiter.api.Assertions.*;

class PhongKhamPhongTrangThaiManHinhTest {

    @Test
    void setQueueReplacesTheQueueTableRows() throws Exception {
        onEdt(() -> {
            TrangThaiPhongKhamKhung bangDieuKhien = new TrangThaiPhongKhamKhung();
            bangDieuKhien.setQueue(List.of(
                    new TiepDonHangDoiMatHang(100, 200, "PAT-200", "Synthetic Patient",
                            7, "PK Nhi 1", 12, "012", "Chờ khám",
                            LocalDateTime.of(2026, 11, 6, 9, 15))
            ));

            TableModel moHinh = bangDieuKhien.getQueueTable().getModel();
            assertEquals(1, moHinh.getRowCount());
            assertEquals("09:15 06/11/2026", moHinh.getValueAt(0, 0));
            assertEquals("012", moHinh.getValueAt(0, 1));
            assertEquals("Chờ khám", moHinh.getValueAt(0, 2));

            bangDieuKhien.setQueue(List.of());
            assertEquals(0, moHinh.getRowCount());
            return null;
        });
    }

    @Test
    void roomSummariesPopulateBothColumnsAndHighlightTheSelectedRoom() throws Exception {
        onEdt(() -> {
            TrangThaiPhongKhamKhung bangDieuKhien = new TrangThaiPhongKhamKhung();
            bangDieuKhien.setRoomSummaries(List.of(
                    new PhongKhamPhongHangDoiTongHop(1, "PK Nhi 1", "Nhi", 8, 3, 2),
                    new PhongKhamPhongHangDoiTongHop(2, "PK Nhi 2", "Nhi", 5, 1, 3),
                    new PhongKhamPhongHangDoiTongHop(3, "PK Mắt", "Mắt", 4, 2, 1)
            ));

            TableModel dauTien = bangDieuKhien.getFirstRoomTable().getModel();
            TableModel thuHai = bangDieuKhien.getSecondRoomTable().getModel();
            assertEquals(2, dauTien.getRowCount());
            assertEquals("PK Nhi 1", dauTien.getValueAt(0, 0));
            assertEquals(8, dauTien.getValueAt(0, 1));
            assertEquals(3, dauTien.getValueAt(0, 2));
            assertEquals("PK Mắt", thuHai.getValueAt(0, 0));
            assertEquals(4, thuHai.getValueAt(0, 1));
            assertEquals(1, thuHai.getValueAt(0, 3));

            bangDieuKhien.setSelectedClinicRoom("PK Mắt");
            JTable bang = bangDieuKhien.getSecondRoomTable();
            Component boVe = bang.getCellRenderer(0, 0)
                    .getTableCellRendererComponent(bang, bang.getValueAt(0, 0), false, false, 0, 0);
            assertEquals(new Color(210, 35, 35), boVe.getForeground());

            bangDieuKhien.setRoomSummaries(List.of());
            assertEquals(0, dauTien.getRowCount());
            assertEquals(0, thuHai.getRowCount());
            return null;
        });
    }

    private static <T> T onEdt(Callable<T> callable) throws Exception {
        FutureTask<T> tacVu = new FutureTask<>(callable);
        SwingUtilities.invokeAndWait(tacVu);
        return tacVu.get();
    }
}

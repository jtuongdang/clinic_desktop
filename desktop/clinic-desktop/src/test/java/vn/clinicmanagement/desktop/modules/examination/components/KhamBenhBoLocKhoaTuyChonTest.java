package vn.clinicmanagement.desktop.modules.examination.components;

import java.util.ArrayList;
import java.util.List;
import javax.swing.JMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.facility.Khoa;

import static org.junit.jupiter.api.Assertions.*;

class KhamBenhBoLocKhoaTuyChonTest {
    @Test
    void departmentMenuShowsAllAndEachDepartmentAndSendsSelection() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Khoa noi = new Khoa();
            noi.setId(2);
            noi.setTenKhoa("Khoa Nội");
            Khoa nhi = new Khoa();
            nhi.setId(3);
            nhi.setTenKhoa("Khoa Nhi");
            var selected = new ArrayList<Integer>();
            var queue = new KhamBenhHangDoiThanhBen(patient -> {}, null);
            queue.setDepartmentOptions(true, 2, List.of(noi, nhi), () -> {}, selected::add);
            var menu = new JMenu("Khoa");
            queue.fillDepartmentOptions(menu);
            assertEquals(4, menu.getMenuComponentCount());
            assertTrue(((JRadioButtonMenuItem) menu.getItem(2)).isSelected());
            menu.getItem(3).doClick();
            menu.getItem(0).doClick();
            assertEquals(List.of(3, 0), selected);
        });
    }
}

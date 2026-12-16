package vn.clinicmanagement.desktop.core.components;

import javax.swing.JPanel;
import javax.swing.JTabbedPane;

/** Giữ tên mục trong bố cục và khóa mục chưa có chức năng. */
public final class TabChuaKetNoi {
    private TabChuaKetNoi() {}

    // Thêm đến
    public static void addTo(JTabbedPane tabs, String title) {
        int index = tabs.getTabCount();
        tabs.addTab(title, null, new JPanel(), "Chức năng này chưa được triển khai.");
        tabs.setEnabledAt(index, false);
    }
}

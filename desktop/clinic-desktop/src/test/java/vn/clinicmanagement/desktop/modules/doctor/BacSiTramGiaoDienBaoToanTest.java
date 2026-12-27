package vn.clinicmanagement.desktop.modules.doctor;

import vn.clinicmanagement.desktop.modules.doctor.components.BacSiTienSuKhung;

import vn.clinicmanagement.desktop.modules.doctor.components.BacSiHanhDongThanh;

import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTabbedPane;
import javax.swing.table.TableModel;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BacSiTramGiaoDienBaoToanTest {
    private static final List<String> CAC_COT_LICH_SU = List.of(
            "Ngày Vào", "Hình Thức Vào", "Khoa", "Phòng",
            "Ngày Ra", "Xử Trí", "Dịch", "Chẩn Đoán");
    private static final List<String> HANH_DONG_CAC_NUT = List.of(
            "Menu", "In", "Làm mới", "Tìm Kiếm", "Bệnh Án",
            "Dịch Vụ", "Thuốc/VT", "Phác Đồ ĐT", "Thanh Toán");
    private static final List<String> CAC_THE = List.of(
            "Bệnh Nhân", "Công Khám", "Thuốc", "Xử Trí", "BA Điện Tử");

    @Test
    void historyTableKeepsOriginalReadOnlyEightColumnSchema() {
        BacSiTienSuKhung bangDieuKhienLichSu = new BacSiTienSuKhung();
        List<JTable> cacBang = descendantsOfType(bangDieuKhienLichSu, JTable.class);

        assertEquals(1, cacBang.size());
        TableModel moHinh = cacBang.get(0).getModel();
        assertEquals(CAC_COT_LICH_SU.size(), moHinh.getColumnCount());
        for (int cot = 0; cot < CAC_COT_LICH_SU.size(); cot++) {
            assertEquals(CAC_COT_LICH_SU.get(cot), moHinh.getColumnName(cot));
            assertFalse(moHinh.isCellEditable(0, cot));
        }
    }

    @Test
    void actionBarKeepsAllOriginalButtonsInOrder() {
        BacSiHanhDongThanh hanhDongThanh = new BacSiHanhDongThanh();
        List<JButton> cacNut = descendantsOfType(hanhDongThanh, JButton.class);

        assertEquals(HANH_DONG_CAC_NUT.size(), cacNut.size());
        for (int chiSo = 0; chiSo < HANH_DONG_CAC_NUT.size(); chiSo++) {
            assertTrue(cacNut.get(chiSo).getText().contains(">" + HANH_DONG_CAC_NUT.get(chiSo) + "</span>"));
        }
    }

    @Test
    void stationKeepsHorizontalSplitAndDisablesUnconnectedTabs() {
        BacSiDieuTriManHinh bangDieuKhienTram = new BacSiDieuTriManHinh();
        List<JSplitPane> tachCacKhung = descendantsOfType(bangDieuKhienTram, JSplitPane.class);
        List<JTabbedPane> cacTheCacKhung = descendantsOfType(bangDieuKhienTram, JTabbedPane.class);

        assertEquals(1, tachCacKhung.size());
        JSplitPane khungChia = tachCacKhung.get(0);
        assertEquals(JSplitPane.HORIZONTAL_SPLIT, khungChia.getOrientation());
        assertEquals(250, khungChia.getDividerLocation());
        assertEquals(4, khungChia.getDividerSize());

        assertEquals(1, cacTheCacKhung.size());
        JTabbedPane cacThe = cacTheCacKhung.get(0);
        assertEquals(CAC_THE.size(), cacThe.getTabCount());
        for (int chiSo = 0; chiSo < CAC_THE.size(); chiSo++) {
            assertEquals(CAC_THE.get(chiSo), cacThe.getTitleAt(chiSo));
            assertEquals(chiSo == 0, cacThe.isEnabledAt(chiSo));
        }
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
}

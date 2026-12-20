package vn.clinicmanagement.desktop.modules.hr.dialogs;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.PermissionRow;
import vn.clinicmanagement.application.hr.interfaces.INhanSuPhanQuyenRepository.PendingPermission;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import static org.junit.jupiter.api.Assertions.*;

class MaTranPhanQuyenVaiTroBieuMauTest {
    @Test void pendingPermissionNeedsExplicitDecisionAndCanRemainDenied() {
        var model = new MaTranPhanQuyenVaiTroBieuMau.MatrixModel();
        var denied = new PermissionRow(13, 1, "BENH_AN_DIEN_TU", "XEM", "KHOA_PHONG", false);
        var pending = new PendingPermission(denied.phanHe(), denied.hanhDong(), "Chờ quyết định nghiệp vụ");
        model.replace(List.of(denied), Set.of(pending.key()), List.of(pending));
        assertEquals("Cần chốt", model.getValueAt(0, 4));
        assertFalse(model.isCellEditable(0, 2));
        model.setValueAt(true, 0, 5);
        assertTrue(model.isCellEditable(0, 2));
        assertEquals(List.of(pending.key()), model.pendingDecisions());
        assertFalse(model.changes(1).get(0).after().duocPhep());
        model.setValueAt(true, 0, 2);
        model.setValueAt(false, 0, 5);
        assertFalse(model.dirty());
        assertEquals("Cần chốt", model.getValueAt(0, 4));
    }
    @Test void showsOnlyCatalogAndTracksScopeAndGrantChanges() {
        var model = new MaTranPhanQuyenVaiTroBieuMau.MatrixModel();
        var original = new PermissionRow(12, 2, "TRANG_CHU", "XEM", "CO_SO", true);
        model.replace(List.of(original), Set.of("TRANG_CHU::XEM", "NHAN_SU::XEM_DU_LIEU_CA_NHAN"));
        assertEquals(2, model.getRowCount());
        assertFalse(model.dirty());
        assertEquals(PhamViDuLieu.CA_NHAN, model.getValueAt(1, 3));
        assertFalse(model.isCellEditable(1, 3));
        model.setValueAt(PhamViDuLieu.KHOA_PHONG, 0, 3);
        model.setValueAt(true, 1, 2);
        var changes = model.changes(2);
        assertEquals(2, changes.size());
        assertEquals(original, changes.get(0).before());
        assertEquals("KHOA_PHONG", changes.get(0).after().phamViDuLieu());
        assertNull(changes.get(1).before());
        assertTrue(changes.get(1).after().duocPhep());
    }
}

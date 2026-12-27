package vn.clinicmanagement.desktop.modules.paraclinical;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.desktop.modules.paraclinical.components.XetNghiemKetQuaBoCuc;
import vn.clinicmanagement.application.cls.dto.PhieuXetNghiem;
import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class XetNghiemKetQuaBoCucTest {
    @Test void preservesReferenceRegionsAtLaptopAndReferenceSizes() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var khungHienThi = new XetNghiemManHinh();
            var ui = (XetNghiemKetQuaBoCuc) read(khungHienThi, "giaoDien");
            for (int[] kichThuoc : new int[][]{{1586,888},{1366,680},{1440,760}}) {
                khungHienThi.setSize(kichThuoc[0],kichThuoc[1]); layout(khungHienThi);
                int mongDoiVachNgan = Math.max(265, Math.min(310, (int) Math.round(kichThuoc[0] * 0.215)));
                assertEquals(mongDoiVachNgan, ui.splCanLamSangXetNghiemKetQuaTach.getDividerLocation(), 2);
                assertEquals(58, ui.pnlCanLamSangXetNghiemKetQuaCongCu.getHeight(), 2);
                assertEquals(114, ui.pnlCanLamSangXetNghiemKetQuaSieuDuLieu.getHeight(), 2);
                assertEquals(8, ui.tblCanLamSangXetNghiemKetQuaKetQua.getColumnCount());
                assertTrue(ui.btnCanLamSangXetNghiemKetQuaThucHien.getWidth() >= 70);
                assertTrue(ui.btnCanLamSangXetNghiemKetQuaThucHien.getX()+ui.btnCanLamSangXetNghiemKetQuaThucHien.getWidth() <= ui.pnlCanLamSangXetNghiemKetQuaDieuKhien.getWidth());
                assertTrue(ui.pnlCanLamSangXetNghiemKetQuaSieuDuLieu.getY()+ui.pnlCanLamSangXetNghiemKetQuaSieuDuLieu.getHeight() < ui.pnlCanLamSangXetNghiemKetQuaDieuKhien.getY());
                assertEquals(JTable.AUTO_RESIZE_OFF,ui.tblCanLamSangXetNghiemKetQuaKetQua.getAutoResizeMode());
            }
            assertEquals("lab",khungHienThi.getViewKey());
            assertEquals("specimen",new LayMauBenhPhamManHinh().getViewKey());
            khungHienThi.onHide();
        });
    }
    @Test void searchClearAndCancelledSelectionKeepActionsBoundToCurrentOrder() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var khungHienThi = new XetNghiemManHinh();
            var ui = (XetNghiemKetQuaBoCuc)read(khungHienThi,"giaoDien");
            @SuppressWarnings("unchecked") List<PhieuXetNghiem> cacChiDinh = (List<PhieuXetNghiem>)read(khungHienThi,"cacChiDinhThanhVien");
            cacChiDinh.add(order(1,"BỆNH NHÂN TỔNG HỢP A","DA_LAY_MAU"));
            cacChiDinh.add(order(2,"BỆNH NHÂN TỔNG HỢP B","DA_HUY"));
            cacChiDinh.add(order(3,"BỆNH NHÂN TỔNG HỢP C","DANG_THUC_HIEN"));
            cacChiDinh.add(order(4,"BỆNH NHÂN TỔNG HỢP D","DA_DUYET_KET_QUA"));
            ui.txtCanLamSangXetNghiemKetQuaTuKhoa.setText("TỔNG HỢP A");
            assertEquals(1,ui.moHinhHangDoiThanhVien.getRowCount()); assertEquals("XN1",ui.lblCanLamSangXetNghiemKetQuaMaChiDinhVien2.getText());
            assertEquals(2,ui.moHinhKetQua.getRowCount()); assertTrue(ui.btnCanLamSangXetNghiemKetQuaThucHien.isEnabled()); assertFalse(ui.btnCanLamSangXetNghiemKetQuaLuu.isEnabled());
            ui.txtCanLamSangXetNghiemKetQuaTuKhoa.setText("TỔNG HỢP C");
            assertEquals("XN3",ui.lblCanLamSangXetNghiemKetQuaMaChiDinhVien2.getText()); assertFalse(ui.btnCanLamSangXetNghiemKetQuaThucHien.isEnabled());
            assertFalse(ui.btnCanLamSangXetNghiemKetQuaLuu.isEnabled(), "Wait for the selected order's results and settings before saving");
            ui.txtCanLamSangXetNghiemKetQuaTuKhoa.setText("TỔNG HỢP D");
            assertEquals("XN4",ui.lblCanLamSangXetNghiemKetQuaMaChiDinhVien2.getText()); assertFalse(ui.btnCanLamSangXetNghiemKetQuaThucHien.isEnabled()); assertFalse(ui.btnCanLamSangXetNghiemKetQuaLuu.isEnabled()); assertTrue(ui.btnCanLamSangXetNghiemKetQuaTraKetQua.isEnabled());
            ui.txtCanLamSangXetNghiemKetQuaTuKhoa.setText("KHÔNG KHỚP");
            assertEquals(0,ui.moHinhHangDoiThanhVien.getRowCount()); assertFalse(ui.btnCanLamSangXetNghiemKetQuaThucHien.isEnabled()); assertFalse(ui.btnCanLamSangXetNghiemKetQuaLuu.isEnabled());
            ui.btnCanLamSangXetNghiemKetQuaXoa.doClick(); assertEquals(4,ui.moHinhHangDoiThanhVien.getRowCount());
            ui.txtCanLamSangXetNghiemKetQuaTuKhoa.setText("TỔNG HỢP B");
            assertEquals("XN2",ui.lblCanLamSangXetNghiemKetQuaMaChiDinhVien2.getText()); assertFalse(ui.btnCanLamSangXetNghiemKetQuaThucHien.isEnabled()); assertFalse(ui.btnCanLamSangXetNghiemKetQuaLuu.isEnabled());
            khungHienThi.onHide();
        });
    }
    private static PhieuXetNghiem order(int id,String name,String status) {
        return new PhieuXetNghiem(id,1,"XN"+id,"H"+id,id,"SYNTHETIC"+id,name,LocalDate.of(2000,1,1),"M","","DICH_VU","",0,null,
                "NGOAI_TRU","Khoa tổng hợp","Phòng tổng hợp","","Xét nghiệm tổng hợp",BigDecimal.ONE,"Nhóm tổng hợp","",status,
                LocalDateTime.of(2026,11,19,8,0),null,null,"","","","");
    }
    private static Object read(Object object,String name) {
        try { var truong = object.getClass().getDeclaredField(name); truong.setAccessible(true); return truong.get(object); }
        catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }
    private static void layout(Container container) {
        container.doLayout(); for (Component con:container.getComponents()) if (con instanceof Container nested) layout(nested);
    }
}

package vn.clinicmanagement.desktop.modules.reception.dangky;

import org.junit.jupiter.api.Test;
import javax.swing.*;
import static org.junit.jupiter.api.Assertions.*;

class TiepDonNgayNhapManHinhTest {
    @Test void dongBoNhapNapVaXoaNgay() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JTextField moHinh = new JTextField();
            TiepDonNhapNgayKhung khungHienThi = new TiepDonNhapNgayKhung(moHinh);
            JTextField day = (JTextField) khungHienThi.getComponent(0);
            JTextField thang = (JTextField) khungHienThi.getComponent(1);
            JTextField nam = (JTextField) khungHienThi.getComponent(2);
            day.setText("16"); thang.setText("11"); nam.setText("2026");
            assertEquals("16/11/2026", moHinh.getText());
            moHinh.setText("01/02/2027");
            assertEquals("01", day.getText());
            assertEquals("02", thang.getText());
            assertEquals("2027", nam.getText());
            moHinh.setText("");
            assertEquals("", day.getText());
            assertEquals("", thang.getText());
            assertEquals("", nam.getText());
            day.setText("31");
            assertEquals("31//", moHinh.getText(), "Ngày thiếu thành phần phải được giữ để nghiệp vụ báo lỗi");
        });
    }
}

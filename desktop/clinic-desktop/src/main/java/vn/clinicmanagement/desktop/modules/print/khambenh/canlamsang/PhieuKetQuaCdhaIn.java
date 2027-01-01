package vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang;

import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;

import javax.swing.JEditorPane;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.time.LocalDate;

/** Phiếu kết quả chẩn đoán hình ảnh: có đầu phiếu, khung mô tả, kết luận và chỗ ký; kết quả dài thì tự sang trang. */
public record PhieuKetQuaCdhaIn(Printable trangIn, int soTrang) {

    public static PhieuKetQuaCdhaIn tao(String benhNhan, String maPhieu, String chanDoan, String dichVu, String moTa, String ketLuan, String traKetQua) {
        var coSo = ThongTinCoSoIn.current();
        LocalDate nay = LocalDate.now();
        var trang = new JEditorPane("text/html", "<html><body style='font-family:serif;font-size:12pt'>"
                + "<b>" + chu(coSo.upperFacilityName()) + "</b><br>Khoa Chẩn đoán hình ảnh và Thăm dò chức năng"
                + "<h2 align='center'>PHIẾU KẾT QUẢ CHẨN ĐOÁN HÌNH ẢNH</h2>"
                + "<p>Người bệnh: <b>" + chu(benhNhan) + "</b><br>Mã phiếu: <b>" + chu(maPhieu) + "</b><br>Chẩn đoán: " + chu(chanDoan)
                + "<br>Kỹ thuật: <b>" + chu(dichVu) + "</b></p>"
                + "<p><b>I. MÔ TẢ</b><br>" + chu(moTa) + "</p><p><b>II. KẾT LUẬN</b><br><b>" + chu(ketLuan) + "</b></p>"
                + "<table width='100%'><tr><td width='50%' valign='top'>Trả kết quả: " + chu(traKetQua) + "</td><td align='center'><i>Ngày " + nay.getDayOfMonth()
                + " tháng " + nay.getMonthValue() + " năm " + nay.getYear() + "</i><br><b>BÁC SĨ THỰC HIỆN</b><br><i>(Ký, ghi rõ họ tên)</i><br><br><br><br></td></tr></table></body></html>");
        trang.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        Printable in = trang.getPrintable(null, null);
        return new PhieuKetQuaCdhaIn(in, demTrang(in));
    }

    private static int demTrang(Printable in) {
        Paper giay = new Paper();
        giay.setSize(595.28, 841.89);
        giay.setImageableArea(24, 24, 547.28, 793.89);
        PageFormat kho = new PageFormat();
        kho.setPaper(giay);
        Graphics2D nhap = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics();
        try {
            int so = 0;
            while (so < 50 && in.print(nhap, kho, so) == Printable.PAGE_EXISTS) so++;
            return Math.max(1, so);
        } catch (PrinterException ex) {
            return 1;
        } finally {
            nhap.dispose();
        }
    }

    private static String chu(String s) {
        String sach = s == null ? "" : s.replaceAll("(?i)</?(html|b|br|font|span)[^>]*>", " ").trim();
        return sach.isEmpty() ? "-" : sach.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }
}

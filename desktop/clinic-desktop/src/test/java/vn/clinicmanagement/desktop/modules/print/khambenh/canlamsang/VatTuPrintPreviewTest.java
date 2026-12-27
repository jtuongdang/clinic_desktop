package vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhVatTuYTeXemTruocKhung.SupplyItem;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhVatTuYTeXemTruocKhung.SupplySlipData;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.print.Printable;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VatTuPrintPreviewTest {

    @Test
    void rendersSupplySlipAndRejectsNonexistentPage() {
        SupplySlipData duLieu = new SupplySlipData(
                "VT-1003",
                "BN-20261214-6B386577",
                "NGUYEN THI TEST1",
                "2005",
                "21",
                "Nữ",
                "Viện phí",
                "",
                "Cần Thơ",
                "Khoa Khám Bệnh",
                "PK Nội tổng quát",
                "BS. Lê Nội Khoa",
                "Ho đau đầu chóng mặt",
                "11:00 14/12/2026",
                List.of(new SupplyItem("VT006", "Gạc vô khuẩn 10x10cm (8 lớp)", "Gói", "1", ""))
        );

        PhieuChiDinhVatTuYTeXemTruocKhung xemTruoc = new PhieuChiDinhVatTuYTeXemTruocKhung(duLieu);
        assertTrue(xemTruoc.hasSupplyData());

        var trangTinh = xemTruoc.getSheetPanel();
        BufferedImage img = new BufferedImage(
                PhieuChiDinhVatTuYTeXemTruocKhung.SupplySheet.TUOI_BENH_NHAN_CHIEU_RONG,
                PhieuChiDinhVatTuYTeXemTruocKhung.SupplySheet.TUOI_BENH_NHAN_CHIEU_CAO,
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        assertEquals(Printable.PAGE_EXISTS, trangTinh.print(g2, trangTinh.pageFormat(), 0));
        assertEquals(Printable.NO_SUCH_PAGE, trangTinh.print(g2, trangTinh.pageFormat(), 1));
        g2.dispose();
    }
}

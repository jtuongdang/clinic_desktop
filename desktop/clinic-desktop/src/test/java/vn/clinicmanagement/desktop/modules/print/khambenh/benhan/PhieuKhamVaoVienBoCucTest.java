package vn.clinicmanagement.desktop.modules.print.khambenh.benhan;

import org.apache.pdfbox.Loader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.io.TempDir;
import vn.clinicmanagement.desktop.core.print.PhieuInUi;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.PhieuKhamVaoVienXemTruocKhung.AdmissionFormData;

import javax.swing.*;
import java.awt.*;
import java.awt.font.TextLayout;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PhieuKhamVaoVienBoCucTest {
    @TempDir Path thuMucThanhVien;

    @BeforeEach void facility() {
        ThongTinCoSoIn.setOverrideForTests(new ThongTinCoSoIn.FacilityInfo(
                "SỞ Y TẾ BẮC NINH", "BỆNH VIỆN SẢN NHI BẮC NINH", "", "", ""));
    }

    @AfterEach void clearFacility() { ThongTinCoSoIn.setOverrideForTests(null); }

    @Test void normalFormUsesFullPageWidthWithoutOverlappingText() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var xemTruoc = new PhieuKhamVaoVienXemTruocKhung(data("Đau họng, sốt nhẹ 2 ngày", ""));
            var cacTrang = xemTruoc.getPrintablePages();
            assertEquals(1, cacTrang.size());
            assertEquals(new Dimension(750, 1061), cacTrang.get(0).getPreferredSize());
            String vanBan = cacTrang.get(0).getAccessibleContext().getAccessibleDescription();
            assertTrue(vanBan.contains("PHIẾU KHÁM BỆNH VÀO VIỆN"));
            assertTrue(vanBan.contains("07/05/1988"));
            assertTrue(vanBan.contains("Thu phí [X]"));
            assertFalse(vanBan.contains("BHYT [X]"));
            assertTrue(vanBan.contains("DƯƠNG TUẤN NAM"));
            assertTrue(vanBan.contains("BỆNH VIỆN SẢN NHI BẮC NINH"));
            for (var tuoiBenhNhan : cacTrang) assertTextBounds(tuoiBenhNhan);
            var hinhAnh = new BufferedImage(750, 1061, BufferedImage.TYPE_INT_RGB);
            var doHoa = hinhAnh.createGraphics();
            cacTrang.get(0).printAll(doHoa);
            doHoa.dispose();
            int cacDiemAnhToi = 0;
            for (int y=0; y<hinhAnh.getHeight(); y++) {
                for (int x=0; x<hinhAnh.getWidth(); x++) if ((hinhAnh.getRGB(x,y)&0xffffff)<0x808080) cacDiemAnhToi++;
            }
            assertTrue(cacDiemAnhToi>5000, "Printed page must contain visible text");
            try { javax.imageio.ImageIO.write(hinhAnh, "png", thuMucThanhVien.resolve("phieu-vao-vien.png").toFile()); }
            catch (Exception ex) { throw new RuntimeException(ex); }
        });
    }

    @Test void longClinicalNarrativeContinuesOnA4PagesAndExportsEveryPage() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            String noiDungMoTa = "Diễn biến cần theo dõi và ghi nhận đầy đủ. ".repeat(250) + "KẾT_THÚC_BỆNH_SỬ";
            var cacTrang = new PhieuKhamVaoVienXemTruocKhung(data(noiDungMoTa, noiDungMoTa)).getPrintablePages();
            assertTrue(cacTrang.size()>1);
            String vanBan = String.join("", cacTrang.stream().map(p -> p.getAccessibleContext().getAccessibleDescription()).toList());
            assertEquals(2, vanBan.split("KẾT_THÚC_BỆNH_SỬ", -1).length-1);
            for (var tuoiBenhNhan : cacTrang) {
                assertEquals(new Dimension(750, 1061), tuoiBenhNhan.getPreferredSize());
                assertTextBounds(tuoiBenhNhan);
            }
            try {
                var dich = thuMucThanhVien.resolve("phieu-vao-vien.pdf");
                PhieuInUi.writePagesPdf(cacTrang, false, false, dich);
                try (var pdf = Loader.loadPDF(dich.toFile())) {
                    assertEquals(cacTrang.size(), pdf.getNumberOfPages());
                    assertEquals(595.28f, pdf.getPage(0).getMediaBox().getWidth(), 0.1f);
                    assertEquals(841.89f, pdf.getPage(0).getMediaBox().getHeight(), 0.1f);
                }
            } catch (Exception ex) { throw new RuntimeException(ex); }
        });
    }

    @Test void phieuBaoHiemKhongDanhDauThuPhi() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (String doiTuong : List.of("Bảo hiểm y tế", "BHYT")) {
                var trang = PhieuKhamVaoVienTrangIn.pages(data("", "", doiTuong)).get(0);
                String chu = trang.getAccessibleContext().getAccessibleDescription();
                assertTrue(chu.contains("BHYT [X]"));
                assertFalse(chu.contains("Thu phí [X]"));
            }
        });
    }

    static AdmissionFormData data(String progress, String examination) {
        return data(progress, examination, "Viện phí");
    }

    private static AdmissionFormData data(String progress, String examination, String doiTuong) {
        return new AdmissionFormData("BN26-0011", "DƯƠNG TUẤN NAM", "07051988", "38", "Nam",
                "Nhân viên", "Kinh", "Việt Nam", "Vĩnh Long", "", doiTuong, "", "", "",
                "91", "PK Tai Mũi Họng", "08 giờ 50 phút, Ngày 15 tháng 12 năm 2026", "",
                "Đau họng, sốt nhẹ 2 ngày", progress, "Chưa ghi nhận", "Chưa ghi nhận", examination,
                "Họng đỏ", "80", "37.5", "120/80", "18", "65", "22.5", "",
                "Viêm họng thanh quản cấp", "Theo dõi", "Khoa Khám Bệnh");
    }

    private static Object value(Object target, String name) throws Exception {
        var phuongThuc = target.getClass().getDeclaredMethod(name);
        phuongThuc.setAccessible(true);
        return phuongThuc.invoke(target);
    }

    // Assert the rendered text geometry, including column collisions from the original form.
    private static void assertTextBounds(JComponent page) {
        try {
            var truong = page.getClass().getDeclaredField("cacKhoiThanhVien");
            truong.setAccessible(true);
            List<Rectangle2D> cacHinhChuNhat = new ArrayList<>();
            for (Object viTri : (List<?>)truong.get(page)) {
                float y = (Float)value(viTri, "y");
                Object khoi = value(viTri, "block");
                for (Object vanBan : (List<?>)value(khoi, "text")) {
                    TextLayout boCuc = (TextLayout)value(vanBan, "layout");
                    Rectangle2D gioiHan = boCuc.getBounds();
                    if (gioiHan.isEmpty()) continue;
                    var translated = new Rectangle2D.Double(32+(Float)value(vanBan,"x")+gioiHan.getX(),
                            y+(Float)value(vanBan,"baseline")+gioiHan.getY(), gioiHan.getWidth(), gioiHan.getHeight());
                    assertTrue(translated.getMinX()>=30 && translated.getMaxX()<=720, translated.toString());
                    assertTrue(translated.getMinY()>=30 && translated.getMaxY()<=1022, translated.toString());
                    for (var truocDo : cacHinhChuNhat) assertFalse(truocDo.intersects(translated), "Overlapping text " + translated);
                    cacHinhChuNhat.add(translated);
                }
            }
        } catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
        catch (Exception ex) { throw new RuntimeException(ex); }
    }
}

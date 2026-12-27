package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.desktop.modules.examination.components.tabs.ChiDinhThuocBieuMau.MedicineSearchItem;

import javax.swing.*;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GoiYDonThuocTest {
    static { System.setProperty("java.awt.headless", "true"); }

    private static List<MedicineSearchItem> sampleItems() {
        return List.of(
                new MedicineSearchItem(
                        5, "THUOC", "THUOC005", "Amoxicillin + Acid Clavulanic (Augmentin 250/31.25)",
                        "Gói", "Hộp 12 gói", new BigDecimal("1000"), "1,000", new BigDecimal("11416"), "11,416",
                        "Uống", "Uống ngay đầu bữa ăn",
                        "Amoxicillin + Clavulanic", "Augmentin 250/31.25", "40.032", "J01CR02", "8935001000059"),
                new MedicineSearchItem(
                        25, "THUOC", "THUOC025", "Vitamin C 500mg",
                        "Viên", "Hộp 100 viên", new BigDecimal("500"), "500", new BigDecimal("1000"), "1,000",
                        "Uống", "Uống sau ăn sáng",
                        "Acid ascorbic", "Vitamin C 500mg DHG", "40.044", "A11GA01", "8935001000257")
        );
    }

    @Test
    void searchesByActiveIngredientBrandAtcBhytBarcodeAndMultiToken() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GoiYDonThuoc suggest = new GoiYDonThuoc(new JTextField(), null, sampleItems(), item -> {});
            // Hoạt chất (không nằm trong tên thuốc)
            assertEquals("THUOC025", suggest.filterMedicines("acid ascorbic").get(0).maThanhVien);
            // Biệt dược
            assertEquals("THUOC005", suggest.filterMedicines("augmentin").get(0).maThanhVien);
            // Mã ATC
            assertEquals("THUOC005", suggest.filterMedicines("J01CR02").get(0).maThanhVien);
            // Mã BHYT
            assertEquals("THUOC025", suggest.filterMedicines("40.044").get(0).maThanhVien);
            // Mã vạch
            assertEquals("THUOC005", suggest.filterMedicines("8935001000059").get(0).maThanhVien);
            // Nhiều từ khóa rời nhau không dấu
            assertEquals("THUOC005", suggest.filterMedicines("amox 250").get(0).maThanhVien);
            assertEquals("THUOC025", suggest.filterMedicines("ascorbic 500").get(0).maThanhVien);
            assertTrue(suggest.filterMedicines("khong ton tai").isEmpty());
        });
    }
}

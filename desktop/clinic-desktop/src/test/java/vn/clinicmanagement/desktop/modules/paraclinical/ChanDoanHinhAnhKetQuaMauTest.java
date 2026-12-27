package vn.clinicmanagement.desktop.modules.paraclinical;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.desktop.modules.paraclinical.support.ChanDoanHinhAnhKetQuaMau;
import vn.clinicmanagement.desktop.modules.paraclinical.support.XetNghiemChiSoMau;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChanDoanHinhAnhKetQuaMauTest {
    @Test
    void recognizesImagingAndLeavesLabTemplatesAlone() {
        assertTrue(ChanDoanHinhAnhKetQuaMau.hoTro("Chụp X-Quang ngực thẳng"));
        assertTrue(ChanDoanHinhAnhKetQuaMau.hoTro("Siêu âm ổ bụng tổng quát"));
        assertTrue(ChanDoanHinhAnhKetQuaMau.hoTro("Điện tâm đồ thường (ECG 12 chuyển đạo)"));
        assertFalse(ChanDoanHinhAnhKetQuaMau.hoTro("Tổng phân tích tế bào máu ngoại vi"));
        assertEquals("4.0 - 10.0", XetNghiemChiSoMau.defaultRowsFor("Tổng phân tích tế bào máu", "", "").get(0)[2]);
    }

    @Test
    void startsWithServiceSpecificReferenceRowsAndNoInventedMeasurements() {
        var xray = ChanDoanHinhAnhKetQuaMau.dongTrong("Chụp X-Quang ngực thẳng");
        var ultrasound = ChanDoanHinhAnhKetQuaMau.dongTrong("Siêu âm ổ bụng tổng quát");
        var ecg = ChanDoanHinhAnhKetQuaMau.dongTrong("Điện tâm đồ thường (ECG 12 chuyển đạo)");

        assertTrue(xray.stream().anyMatch(row -> row[0].equals("Nhu mô phổi")));
        assertTrue(xray.stream().allMatch(row -> !row[2].toString().isBlank()));
        assertTrue(ultrasound.stream().anyMatch(row -> row[0].equals("Gan")));
        assertTrue(ultrasound.stream().allMatch(row -> row[1].toString().isBlank()));
        assertTrue(ecg.stream().anyMatch(row -> row[0].equals("QTc")));
        assertTrue(reference(ecg, "Khoảng PR").toString().contains("trẻ em dùng chuẩn theo tuổi"));
        assertTrue(reference(ecg, "QTc").toString().contains("450 ms"));
    }

    @Test
    void providesThreeTemplatesAndRequiresRealFindingsForAbnormalOnes() {
        var binhThuong = ChanDoanHinhAnhKetQuaMau.mau("Chụp X-Quang ngực thẳng", 0);
        var nhe = ChanDoanHinhAnhKetQuaMau.mau("Chụp X-Quang ngực thẳng", 1);
        var nang = ChanDoanHinhAnhKetQuaMau.mau("Chụp X-Quang ngực thẳng", 2);

        assertTrue(binhThuong.stream().anyMatch(row -> !row[1].toString().isBlank()));
        assertTrue(nhe.stream().allMatch(row -> row[1].toString().isBlank() && row[4].toString().isBlank()));
        assertTrue(nang.stream().allMatch(row -> row[1].toString().isBlank() && row[4].toString().isBlank()));
        assertTrue(ChanDoanHinhAnhKetQuaMau.ketLuanMau(1).contains("Bất thường nhẹ"));
        assertTrue(ChanDoanHinhAnhKetQuaMau.ketLuanMau(2).contains("Bất thường nặng"));
        assertTrue(ChanDoanHinhAnhKetQuaMau.loiTruocKhiLuu(2,
                ChanDoanHinhAnhKetQuaMau.openTaMau("Chụp X-Quang ngực thẳng", 2),
                ChanDoanHinhAnhKetQuaMau.ketLuanMau(2), List.of()).isPresent());
        assertTrue(ChanDoanHinhAnhKetQuaMau.loiTruocKhiLuu(2, "Đã nhập mô tả", "Đã nhập kết luận", List.of("Phát hiện thực tế")).isEmpty());
        assertTrue(ChanDoanHinhAnhKetQuaMau.loiTruocKhiLuu(0,
                ChanDoanHinhAnhKetQuaMau.openTaMau("Chụp X-Quang ngực thẳng", 0),
                ChanDoanHinhAnhKetQuaMau.ketLuanMau(0), List.of()).isPresent());
    }

    @Test
    void doesNotUseUnqualifiedAdultEcgRangesAsPediatricThresholds() {
        List<Object[]> cacDong = ChanDoanHinhAnhKetQuaMau.dongTrong("ECG 12 chuyển đạo");
        assertTrue(reference(cacDong, "Khoảng PR").toString().contains("Người lớn thường 120–200 ms"));
        assertTrue(reference(cacDong, "Khoảng PR").toString().contains("trẻ em dùng chuẩn theo tuổi"));
        assertTrue(reference(cacDong, "Phức bộ QRS").toString().contains("trẻ em dùng chuẩn theo tuổi"));
    }
    private static Object reference(List<Object[]> rows, String name) {
        return rows.stream().filter(row -> row[0].equals(name)).findFirst().orElseThrow()[2];
    }
}

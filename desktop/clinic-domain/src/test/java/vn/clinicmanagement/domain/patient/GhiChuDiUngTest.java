package vn.clinicmanagement.domain.patient;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class GhiChuDiUngTest {
    @Test void tachDungPhanDiUng() {
        assertEquals(List.of("Penicilin"),GhiChuDiUng.tach("Hen phế quản [Dị ứng: Penicilin]"));
        assertEquals(List.of("hải sản, aspirin"),GhiChuDiUng.tach("Tăng huyết áp\nDị ứng: hải sản, aspirin\nMổ ruột thừa 2010"));
        assertEquals(List.of("Ibuprofen"),GhiChuDiUng.tach("tiền sử dị ứng với Ibuprofen."));
        for (String khong:new String[]{null,""," ","Chưa ghi nhận dị ứng thuốc.","Không có tiền sử dị ứng","Không dị ứng penicillin","Dị ứng: không","Khỏe mạnh"}) assertEquals(List.of(),GhiChuDiUng.tach(khong),""+khong);
    }
    @Test void phuDinhViecKhacKhongXoaMatDiUng() {
        assertEquals(List.of("penicillin"),GhiChuDiUng.tach("Không hút thuốc dị ứng penicillin"));
        assertEquals(List.of("aspirin"),GhiChuDiUng.tach("Quê Đắk Lắk dị ứng aspirin"));
        assertEquals(List.of("penicillin"),GhiChuDiUng.tach(java.text.Normalizer.normalize("Dị ứng: penicillin",java.text.Normalizer.Form.NFD)));
    }
    @Test void dongXepLoaiDiUngNhungNoiLaKhongCo() {
        for (String khong:new String[]{null," ","Không","Chưa ghi nhận","Không có dị ứng thuốc.","không rõ","Chưa phát hiện dị ứng"}) assertTrue(GhiChuDiUng.laKhongDiUng(khong),""+khong);
        for (String co:new String[]{"Penicillin","Không dung nạp aspirin","Kẽm","Dị ứng penicillin"}) assertFalse(GhiChuDiUng.laKhongDiUng(co),co);
    }
}

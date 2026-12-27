package vn.clinicmanagement.desktop.modules.hr.components;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.payroll.dto.KyLuongChotKiemTra;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class KyLuongChotXacNhanTest {
    private KyLuongChotKiemTra data(boolean missing) {
        return new KyLuongChotKiemTra(1,"Kỳ lương Tháng 12/2026",LocalDate.of(2026,12,1),LocalDate.of(2026,12,31),2,missing?3:2,
                missing?List.of(new KyLuongChotKiemTra.MissingEmployee(3,"NV3","Người còn thiếu")):List.of(),new BigDecimal("44400000"),"token");
    }
    @Test void confirmationDisplaysActualCountTotalAndEarlyClosingWarning() {
        String thongBao=KyLuongVaBangLuongKhung.closingConfirmationMessage(data(false),LocalDate.of(2026,12,17));
        assertTrue(thongBao.contains("Nhân viên có dòng lương: 2"));
        assertTrue(thongBao.contains("44,400,000"));
        assertTrue(thongBao.contains("CẢNH BÁO CHỐT SỚM"));
        assertTrue(thongBao.contains("31/12/2026"));
        assertTrue(thongBao.contains("Bạn xác nhận chốt kỳ này?"));
    }
    @Test void noEarlyWarningOnOrAfterLastDay() {
        assertFalse(data(false).closesEarly(LocalDate.of(2026,12,31)));
        String thongBao=KyLuongVaBangLuongKhung.closingConfirmationMessage(data(false),LocalDate.of(2027,1,1));
        assertFalse(thongBao.contains("CẢNH BÁO CHỐT SỚM"));
        assertTrue(thongBao.contains("44,400,000"));
    }
    @Test void missingEmployeesCannotCloseAndMessageDirectsRecalculation() {
        assertFalse(data(true).canClose());
        String thongBao=KyLuongVaBangLuongKhung.closingConfirmationMessage(data(true),LocalDate.of(2026,12,17));
        assertTrue(thongBao.contains("Còn 1 nhân viên"));
        assertTrue(thongBao.contains("Không thể chốt"));
        assertFalse(thongBao.contains("Bạn xác nhận chốt kỳ này?"));
    }
}

package vn.clinicmanagement.desktop.modules.print.examination;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.cls.DichVuYeuCauDuLieu;
import vn.clinicmanagement.application.cls.XetNghiemKetQuaDuLieu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhDesktop.AdminPatientItem;
import vn.clinicmanagement.desktop.modules.print.examination.KetQuaXetNghiemPhieuTrang.LabResultSlipData;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.print.Printable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class KetQuaXetNghiemPrintPreviewTest {

    @Test
    void fromVisitOrdersMapsPatientAndStructuredIndicatorsAndRendersA4Page() throws Exception {
        AdminPatientItem patient = new AdminPatientItem(
                "01", "NGUYEN THI TEST1", "BN-20261214-001", "21", "Nữ", false,
                "Viện phí", "2005", "Cần Thơ", "0852988444", "Ho đau đầu chóng mặt",
                "PK Nội tổng quát", "BS #27", "Khoa Khám bệnh", "VP-1002", "BA-1002",
                "14/12/2026", "Viện phí", "", "Cần Thơ");

        List<XetNghiemKetQuaDuLieu> results = List.of(
                new XetNghiemKetQuaDuLieu(1, 1002, "WBC (Bạch cầu)", "6.8", "10^9/L", "4.0 - 10.0", "Bình thường"),
                new XetNghiemKetQuaDuLieu(2, 1002, "HGB (Huyết sắc tố)", "165", "g/L", "120 - 160", "Cao")
        );
        DichVuYeuCauDuLieu order = new DichVuYeuCauDuLieu(
                1002, 50, 10, "XN_CTM", "Tổng phân tích tế bào máu ngoại vi", "XET_NGHIEM",
                27, BigDecimal.ONE, new BigDecimal("120000"), "DA_CO_KET_QUA",
                "Đủ chỉ số", "Theo dõi thêm", null, 3, 5,
                LocalDateTime.of(2026, 12, 14, 10, 26),
                LocalDateTime.of(2026, 12, 14, 10, 35),
                LocalDateTime.of(2026, 12, 14, 10, 40),
                results);

        LabResultSlipData data = KetQuaXetNghiemPrintPreviewDesktop.fromVisitOrders(
                patient, List.of(order), "XN-1002", "BS #27", "PK Nội tổng quát", "Ho đau đầu chóng mặt");

        assertEquals("XN-1002", data.orderCode());
        assertEquals("NGUYEN THI TEST1", data.patientName());
        assertEquals(2, data.rows().size());
        assertFalse(data.rows().get(0).abnormal());
        assertTrue(data.rows().get(1).abnormal());
        assertEquals("Theo dõi thêm", data.conclusion());

        KetQuaXetNghiemPrintPreviewDesktop preview = new KetQuaXetNghiemPrintPreviewDesktop(data);
        KetQuaXetNghiemPhieuTrang page = preview.getDocument();
        assertEquals(1, page.pageCount());

        BufferedImage img = new BufferedImage(KetQuaXetNghiemPhieuTrang.WIDTH, KetQuaXetNghiemPhieuTrang.HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        assertEquals(Printable.PAGE_EXISTS, page.print(g2, page.pageFormat(), 0));
        assertEquals(Printable.NO_SUCH_PAGE, page.print(g2, page.pageFormat(), 1));
        g2.dispose();
    }
}

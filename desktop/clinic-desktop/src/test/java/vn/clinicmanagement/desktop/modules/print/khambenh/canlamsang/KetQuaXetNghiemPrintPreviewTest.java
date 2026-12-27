package vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.cls.dto.DichVuYeuCauDTO;
import vn.clinicmanagement.application.cls.dto.XetNghiemKetQuaDTO;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.KetQuaXetNghiemTrangIn.LabResultSlipData;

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
        AdminPatientItem benhNhan = new AdminPatientItem(
                "01", "NGUYEN THI TEST1", "BN-20261214-001", "21", "Nữ", false,
                "Viện phí", "2005", "Cần Thơ", "0852988444", "Ho đau đầu chóng mặt",
                "PK Nội tổng quát", "BS #27", "Khoa Khám bệnh", "VP-1002", "BA-1002",
                "14/12/2026", "Viện phí", "", "Cần Thơ");

        List<XetNghiemKetQuaDTO> cacKetQua = List.of(
                new XetNghiemKetQuaDTO(1, 1002, "WBC (Bạch cầu)", "6.8", "10^9/L", "4.0 - 10.0", "Bình thường"),
                new XetNghiemKetQuaDTO(2, 1002, "HGB (Huyết sắc tố)", "165", "g/L", "120 - 160", "Cao")
        );
        DichVuYeuCauDTO chiDinh = new DichVuYeuCauDTO(
                1002, 50, 10, "XN_CTM", "Tổng phân tích tế bào máu ngoại vi", "XET_NGHIEM",
                27, BigDecimal.ONE, new BigDecimal("120000"), "DA_CO_KET_QUA",
                "Đủ chỉ số", "Theo dõi thêm", null, 3, 5,
                LocalDateTime.of(2026, 12, 14, 10, 26),
                LocalDateTime.of(2026, 12, 14, 10, 35),
                LocalDateTime.of(2026, 12, 14, 10, 40),
                cacKetQua);

        LabResultSlipData duLieu = KetQuaXetNghiemXemTruocKhung.fromVisitOrders(
                benhNhan, List.of(chiDinh), "XN-1002", "BS #27", "PK Nội tổng quát", "Ho đau đầu chóng mặt");

        assertEquals("XN-1002", duLieu.orderCode());
        assertEquals("NGUYEN THI TEST1", duLieu.patientName());
        assertEquals(2, duLieu.rows().size());
        assertFalse(duLieu.rows().get(0).abnormal());
        assertTrue(duLieu.rows().get(1).abnormal());
        assertEquals("Theo dõi thêm", duLieu.conclusion());

        KetQuaXetNghiemXemTruocKhung xemTruoc = new KetQuaXetNghiemXemTruocKhung(duLieu);
        KetQuaXetNghiemTrangIn tuoiBenhNhan = xemTruoc.getDocument();
        assertEquals(1, tuoiBenhNhan.pageCount());

        BufferedImage img = new BufferedImage(KetQuaXetNghiemTrangIn.CHIEU_RONG_THANH_VIEN, KetQuaXetNghiemTrangIn.CHIEU_CAO, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        assertEquals(Printable.PAGE_EXISTS, tuoiBenhNhan.print(g2, tuoiBenhNhan.pageFormat(), 0));
        assertEquals(Printable.NO_SUCH_PAGE, tuoiBenhNhan.print(g2, tuoiBenhNhan.pageFormat(), 1));
        g2.dispose();
    }
}

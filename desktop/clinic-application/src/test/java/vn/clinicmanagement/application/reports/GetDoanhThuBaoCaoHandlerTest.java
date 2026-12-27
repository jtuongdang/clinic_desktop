package vn.clinicmanagement.application.reports;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.reports.dto.DoanhThuBaoCaoDTO;
import vn.clinicmanagement.application.reports.dto.DoanhThuBaoCaoMatHangDTO;

import vn.clinicmanagement.application.reports.get.GetDoanhThuBaoCaoHandler;
import vn.clinicmanagement.application.reports.get.GetDoanhThuBaoCaoQuery;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("GetRevenueReportHandler Tests (RPT-01)")
class GetDoanhThuBaoCaoHandlerTest {

    private BaoCaoTestHoTro.InMemoryInvoiceRepository hoaDonKhoLuuTruThanhVien;
    private BaoCaoTestHoTro.RecordingAuditWritePort congKiemToanThanhVien;
    private GetDoanhThuBaoCaoHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        hoaDonKhoLuuTruThanhVien = new BaoCaoTestHoTro.InMemoryInvoiceRepository();
        congKiemToanThanhVien = new BaoCaoTestHoTro.RecordingAuditWritePort();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new GetDoanhThuBaoCaoHandler(hoaDonKhoLuuTruThanhVien, congKiemToanThanhVien));
    }

    @Test
    @DisplayName("ADMIN, DIRECTOR, ACCOUNTANT được phép truy vấn báo cáo doanh thu")
    void shouldAllowAuthorizedRolesToQueryRevenueReport() {
        String[] daCapQuyenCacVaiTro = {"ADMIN", "DIRECTOR", "ACCOUNTANT", "admin", "director", "accountant"};

        for (String vaiTro : daCapQuyenCacVaiTro) {
            GetDoanhThuBaoCaoQuery truyVan = PhanQuyenTestFixture.coPhien(new GetDoanhThuBaoCaoQuery(vaiTro, LocalDate.now().minusDays(7), LocalDate.now()));
            KetQua<DoanhThuBaoCaoDTO> ketQua = boXuLyThanhVien.handle(truyVan);

            assertTrue(ketQua.isSuccess(), "Vai trò " + vaiTro + " phải được phép truy vấn báo cáo doanh thu");
            assertNotNull(ketQua.valueOrThrow());
        }
    }

    @Test
    @DisplayName("Từ chối DOCTOR, PHARMACIST, RECEPTIONIST, CASHIER và null truy vấn báo cáo doanh thu")
    void shouldDenyUnauthorizedRolesFromQueryingRevenueReport() {
        String[] khongCoQuyenCacVaiTro = {"DOCTOR", "PHARMACIST", "RECEPTIONIST", "CASHIER", "LAB_TECH", "GUEST", "", null};

        for (String vaiTro : khongCoQuyenCacVaiTro) {
            GetDoanhThuBaoCaoQuery truyVan = PhanQuyenTestFixture.coPhien(new GetDoanhThuBaoCaoQuery(vaiTro, LocalDate.now().minusDays(7), LocalDate.now()));
            KetQua<DoanhThuBaoCaoDTO> ketQua = boXuLyThanhVien.handle(truyVan);

            assertTrue(ketQua.isFailure(), "Vai trò " + vaiTro + " phải bị từ chối");
            assertEquals("AUTHZ_DENIED", ketQua.getError().orElseThrow().ma());
        }
    }

    @Test
    @DisplayName("Tính toán chính xác tổng doanh thu và phân nhóm khám bệnh, cận lâm sàng, thuốc")
    void shouldCalculateRevenueAggregatesByCategoriesAccurately() {
        LocalDate homNay = LocalDate.now();

        // Hóa đơn 1: Khám bệnh (150,000) + Cận lâm sàng (250,000)
        HoaDon hd1 = new HoaDon();
        hd1.setMaCoSo(1);
        hd1.setSoHoaDon("HD-001");
        hd1.setNgayLap(homNay.atTime(9, 30));
        hd1.setTongTien(new BigDecimal("400000"));
        hd1.setSoTienBaoHiemChiTra(new BigDecimal("80000"));
        hd1.setSoTienBenhNhanChiTra(new BigDecimal("320000"));
        hd1.setTrangThai(TrangThaiHoaDon.DA_THANH_TOAN);

        ChiTietHoaDon ct1_1 = new ChiTietHoaDon();
        ct1_1.setLoaiDoiTuong("KHAM_BENH");
        ct1_1.setMoTa("Khám tổng quát");
        ct1_1.setSoLuong(BigDecimal.ONE);
        ct1_1.setDonGia(new BigDecimal("150000"));
        hd1.addChiTiet(ct1_1);

        ChiTietHoaDon ct1_2 = new ChiTietHoaDon();
        ct1_2.setLoaiDoiTuong("CAN_LAM_SANG");
        ct1_2.setMoTa("Siêu âm ổ bụng");
        ct1_2.setSoLuong(BigDecimal.ONE);
        ct1_2.setDonGia(new BigDecimal("250000"));
        hd1.addChiTiet(ct1_2);

        // Thanh toán tiền mặt 320,000
        PhieuThu pt1 = new PhieuThu();
        pt1.setSoTien(new BigDecimal("320000"));
        pt1.setPhuongThuc(PhuongThucThanhToan.TIEN_MAT);
        hd1.getPhieuThus().add(pt1);
        hoaDonKhoLuuTruThanhVien.luu(hd1);

        // Hóa đơn 2: Thuốc (500,000) thanh toán chuyển khoản
        HoaDon hd2 = new HoaDon();
        hd2.setMaCoSo(1);
        hd2.setSoHoaDon("HD-002");
        hd2.setNgayLap(homNay.atTime(11, 0));
        hd2.setTongTien(new BigDecimal("500000"));
        hd2.setSoTienBaoHiemChiTra(BigDecimal.ZERO);
        hd2.setSoTienBenhNhanChiTra(new BigDecimal("500000"));
        hd2.setTrangThai(TrangThaiHoaDon.DA_THANH_TOAN);

        ChiTietHoaDon ct2_1 = new ChiTietHoaDon();
        ct2_1.setLoaiDoiTuong("THUOC");
        ct2_1.setMoTa("Kháng sinh Cefuroxime");
        ct2_1.setSoLuong(new BigDecimal("10"));
        ct2_1.setDonGia(new BigDecimal("50000"));
        hd2.addChiTiet(ct2_1);

        PhieuThu pt2 = new PhieuThu();
        pt2.setSoTien(new BigDecimal("500000"));
        pt2.setPhuongThuc(PhuongThucThanhToan.CHUYEN_KHOAN);
        hd2.getPhieuThus().add(pt2);
        hoaDonKhoLuuTruThanhVien.luu(hd2);

        GetDoanhThuBaoCaoQuery truyVan = PhanQuyenTestFixture.coPhien(new GetDoanhThuBaoCaoQuery("ACCOUNTANT", homNay.minusDays(1), homNay));
        KetQua<DoanhThuBaoCaoDTO> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isSuccess());
        DoanhThuBaoCaoDTO dto = ketQua.valueOrThrow();

        // Tổng doanh thu: 400,000 + 500,000 = 900,000
        assertEquals(new BigDecimal("900000"), dto.getTotalRevenue());
        assertEquals(new BigDecimal("150000"), dto.getConsultationRevenue());
        assertEquals(new BigDecimal("250000"), dto.getParaclinicalRevenue());
        assertEquals(new BigDecimal("500000"), dto.getMedicationRevenue());
        assertEquals(BigDecimal.ZERO, dto.getOtherRevenue());

        // BHYT & Người bệnh cùng chi trả
        assertEquals(new BigDecimal("80000"), dto.getInsurancePaidAmount());
        assertEquals(new BigDecimal("820000"), dto.getPatientPaidAmount());

        // Tiền mặt & Chuyển khoản
        assertEquals(new BigDecimal("320000"), dto.getCashAmount());
        assertEquals(new BigDecimal("500000"), dto.getTransferAmount());

        // Số lượng hóa đơn
        assertEquals(2, dto.getTotalInvoices());
        assertEquals(2, dto.getPaidInvoices());

        // Tỷ trọng %
        assertTrue(dto.getMedicationPercentage() > dto.getParaclinicalPercentage());
        assertTrue(dto.getParaclinicalPercentage() > dto.getConsultationPercentage());
    }

    @Test
    @DisplayName("Loại trừ hóa đơn ngoài khoảng thời gian và hóa đơn đã hủy")
    void shouldExcludeOutOfRangeAndCancelledInvoices() {
        LocalDate homNay = LocalDate.now();

        // Hóa đơn hôm nay hợp lệ (100,000)
        HoaDon hd1 = new HoaDon();
        hd1.setMaCoSo(1);
        hd1.setNgayLap(homNay.atTime(10, 0));
        hd1.setTongTien(new BigDecimal("100000"));
        hd1.setTrangThai(TrangThaiHoaDon.DA_THANH_TOAN);
        hoaDonKhoLuuTruThanhVien.luu(hd1);

        // Hóa đơn 2 tháng trước (ngoài khoảng)
        HoaDon hoaDonCu = new HoaDon();
        hoaDonCu.setMaCoSo(1);
        hoaDonCu.setNgayLap(homNay.minusMonths(2).atTime(10, 0));
        hoaDonCu.setTongTien(new BigDecimal("200000"));
        hoaDonKhoLuuTruThanhVien.luu(hoaDonCu);

        // Hóa đơn hôm nay nhưng đã hủy (DA_HUY)
        HoaDon hdCancelled = new HoaDon();
        hdCancelled.setMaCoSo(1);
        hdCancelled.setNgayLap(homNay.atTime(12, 0));
        hdCancelled.setTongTien(new BigDecimal("300000"));
        hdCancelled.setTrangThai(TrangThaiHoaDon.DA_HUY);
        hoaDonKhoLuuTruThanhVien.luu(hdCancelled);

        GetDoanhThuBaoCaoQuery truyVan = PhanQuyenTestFixture.coPhien(new GetDoanhThuBaoCaoQuery("ADMIN", homNay.minusDays(1), homNay));
        KetQua<DoanhThuBaoCaoDTO> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isSuccess());
        DoanhThuBaoCaoDTO dto = ketQua.valueOrThrow();
        assertEquals(new BigDecimal("100000"), dto.getTotalRevenue());
        assertEquals(1, dto.getTotalInvoices());
    }

    @Test
    @DisplayName("Báo lỗi INVALID_DATE_RANGE khi từ ngày lớn hơn đến ngày")
    void shouldFailWhenFromDateIsAfterToDate() {
        LocalDate homNay = LocalDate.now();
        GetDoanhThuBaoCaoQuery truyVan = PhanQuyenTestFixture.coPhien(new GetDoanhThuBaoCaoQuery("ADMIN", homNay, homNay.minusDays(1)));

        KetQua<DoanhThuBaoCaoDTO> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertEquals("INVALID_DATE_RANGE", ketQua.getError().orElseThrow().ma());
    }

    @Test
    @DisplayName("Báo lỗi QUERY_INVALID khi query là null")
    void shouldFailWhenQueryIsNull() {
        KetQua<DoanhThuBaoCaoDTO> ketQua = boXuLyThanhVien.handle(null);

        assertTrue(ketQua.isFailure());
        assertEquals("QUERY_INVALID", ketQua.getError().orElseThrow().ma());
    }

    @Test
    @DisplayName("Hỗ trợ trích xuất vai trò từ AuthorizationContext và AuditActorContext")
    void shouldExtractRoleFromAuthorizationContext() {
        UUID maPhien = UUID.randomUUID();
        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(10, 1, "DIRECTOR", 1, 1, maPhien);
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(10, 1, "DIRECTOR", 1, 1, "WS-01", UUID.randomUUID());

        GetDoanhThuBaoCaoQuery truyVan = PhanQuyenTestFixture.coPhien(new GetDoanhThuBaoCaoQuery(auth, nguoiThucHien, LocalDate.now().minusDays(5), LocalDate.now()));
        KetQua<DoanhThuBaoCaoDTO> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isSuccess());
        assertEquals("DIRECTOR", truyVan.getEffectiveRole());

        // Kiểm tra đã ghi audit CATALOG_VIEW
        assertFalse(congKiemToanThanhVien.heThongCacKiemToan.isEmpty());
        assertEquals(KiemToanHanhDongMa.CATALOG_VIEW, congKiemToanThanhVien.heThongCacKiemToan.get(0).maHanhDong());
        assertEquals(KiemToanKetQua.SUCCESS, congKiemToanThanhVien.heThongCacKiemToan.get(0).ketQua());
    }

    @Test
    @DisplayName("Kiểm tra định dạng bảng 7 cột toTableRow trên RevenueReportItemDto")
    void shouldFormatTableRowAccurately() {
        DoanhThuBaoCaoMatHangDTO phanTu = new DoanhThuBaoCaoMatHangDTO(
                1, "Khám chuyên khoa", "VNĐ", 50,
                new BigDecimal("15000000"), new BigDecimal("12000000"), 25.0,
                BigDecimal.ZERO, new BigDecimal("15000000"), 100.0, "Tăng 25%"
        );

        Object[] dong = phanTu.toTableRow(1);
        assertEquals(7, dong.length);
        assertEquals("1", dong[0]);
        assertEquals("Khám chuyên khoa", dong[1]);
        assertEquals("VNĐ", dong[2]);
        assertTrue(dong[4].toString().contains("15"));
        assertTrue(dong[5].toString().contains("+25.0%"));
    }
}

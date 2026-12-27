package vn.clinicmanagement.application.reports;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.reports.dto.LuotKhamThongKeDTO;
import vn.clinicmanagement.application.reports.dto.LuotKhamThongKeMatHangDTO;

import vn.clinicmanagement.application.reports.get.GetLuotKhamThongKeHandler;
import vn.clinicmanagement.application.reports.get.GetLuotKhamThongKeQuery;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.facility.Khoa;
import vn.clinicmanagement.domain.facility.PhongKham;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("GetVisitStatisticsHandler Tests (RPT-01)")
class GetLuotKhamThongKeHandlerTest {

    private BaoCaoTestHoTro.InMemoryVisitRepository luotKhamKhoLuuTruThanhVien;
    private BaoCaoTestHoTro.RecordingAuditWritePort congKiemToanThanhVien;
    private GetLuotKhamThongKeHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        luotKhamKhoLuuTruThanhVien = new BaoCaoTestHoTro.InMemoryVisitRepository();
        congKiemToanThanhVien = new BaoCaoTestHoTro.RecordingAuditWritePort();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new GetLuotKhamThongKeHandler(luotKhamKhoLuuTruThanhVien, congKiemToanThanhVien));
    }

    @Test
    @DisplayName("ADMIN, DIRECTOR, DOCTOR được phép truy vấn thống kê lượt khám")
    void shouldAllowAuthorizedRolesToQueryVisitStatistics() {
        String[] daCapQuyenCacVaiTro = {"ADMIN", "DIRECTOR", "DOCTOR", "admin", "director", "doctor"};

        for (String vaiTro : daCapQuyenCacVaiTro) {
            GetLuotKhamThongKeQuery truyVan = PhanQuyenTestFixture.coPhien(new GetLuotKhamThongKeQuery(vaiTro, LocalDate.now().minusDays(7), LocalDate.now()));
            KetQua<LuotKhamThongKeDTO> ketQua = boXuLyThanhVien.handle(truyVan);

            assertTrue(ketQua.isSuccess(), "Vai trò " + vaiTro + " phải được phép truy vấn");
            assertNotNull(ketQua.valueOrThrow());
        }
    }

    @Test
    @DisplayName("Từ chối ACCOUNTANT, PHARMACIST, RECEPTIONIST, CASHIER và null truy vấn thống kê lượt khám")
    void shouldDenyUnauthorizedRolesFromQueryingVisitStatistics() {
        String[] khongCoQuyenCacVaiTro = {"ACCOUNTANT", "PHARMACIST", "RECEPTIONIST", "CASHIER", "LAB_TECH", "GUEST", "", null};

        for (String vaiTro : khongCoQuyenCacVaiTro) {
            GetLuotKhamThongKeQuery truyVan = PhanQuyenTestFixture.coPhien(new GetLuotKhamThongKeQuery(vaiTro, LocalDate.now().minusDays(7), LocalDate.now()));
            KetQua<LuotKhamThongKeDTO> ketQua = boXuLyThanhVien.handle(truyVan);

            assertTrue(ketQua.isFailure(), "Vai trò " + vaiTro + " phải bị từ chối");
            assertEquals("AUTHZ_DENIED", ketQua.getError().orElseThrow().ma());
        }
    }

    @Test
    @DisplayName("Tổng hợp chính xác số lượt khám theo khoa/phòng, trạng thái và tỷ lệ hoàn tất")
    void shouldAggregateVisitCountsAndCompletionRateAccurately() {
        LocalDate homNay = LocalDate.now();

        Khoa khoaNoi = new Khoa();
        khoaNoi.setTenKhoa("Khoa Nội");

        Khoa khoaNgoai = new Khoa();
        khoaNgoai.setTenKhoa("Khoa Ngoại");

        PhongKham phong101 = new PhongKham();
        phong101.setTenPhong("Phòng 101 - Nội tổng quát");

        // 1. Khoa Nội: 3 lượt (2 hoàn tất, 1 đang khám)
        LuotKham v1 = new LuotKham();
        v1.setMaCoSo(1);
        v1.setMaKhoa(1);
        v1.setKhoa(khoaNoi);
        v1.setMaPhongKham(101);
        v1.setPhongKham(phong101);
        v1.setNgayKham(homNay);
        v1.setTrangThai(TrangThaiLuotKham.HOAN_THANH);
        luotKhamKhoLuuTruThanhVien.save(v1);

        LuotKham v2 = new LuotKham();
        v2.setMaCoSo(1);
        v2.setMaKhoa(1);
        v2.setKhoa(khoaNoi);
        v2.setMaPhongKham(101);
        v2.setPhongKham(phong101);
        v2.setNgayKham(homNay);
        v2.setTrangThai(TrangThaiLuotKham.DA_KHAM);
        luotKhamKhoLuuTruThanhVien.save(v2);

        LuotKham v3 = new LuotKham();
        v3.setMaCoSo(1);
        v3.setMaKhoa(1);
        v3.setKhoa(khoaNoi);
        v3.setNgayKham(homNay);
        v3.setTrangThai(TrangThaiLuotKham.DANG_KHAM);
        luotKhamKhoLuuTruThanhVien.save(v3);

        // 2. Khoa Ngoại: 2 lượt (1 chờ khám, 1 đã hủy)
        LuotKham v4 = new LuotKham();
        v4.setMaCoSo(1);
        v4.setMaKhoa(2);
        v4.setKhoa(khoaNgoai);
        v4.setNgayKham(homNay);
        v4.setTrangThai(TrangThaiLuotKham.CHO_KHAM);
        luotKhamKhoLuuTruThanhVien.save(v4);

        LuotKham v5 = new LuotKham();
        v5.setMaCoSo(1);
        v5.setMaKhoa(2);
        v5.setKhoa(khoaNgoai);
        v5.setNgayKham(homNay);
        v5.setTrangThai(TrangThaiLuotKham.DA_HUY);
        luotKhamKhoLuuTruThanhVien.save(v5);

        GetLuotKhamThongKeQuery truyVan = PhanQuyenTestFixture.coPhien(new GetLuotKhamThongKeQuery("ADMIN", homNay.minusDays(1), homNay));
        KetQua<LuotKhamThongKeDTO> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isSuccess());
        LuotKhamThongKeDTO dto = ketQua.valueOrThrow();

        // Tổng: 5 lượt
        assertEquals(5, dto.getTotalVisits());
        // Hoàn tất: 2 (v1 + v2)
        assertEquals(2, dto.getCompletedVisits());
        // Chờ: 1 (v4)
        assertEquals(1, dto.getWaitingVisits());
        // Đang khám: 1 (v3)
        assertEquals(1, dto.getInProgressVisits());
        // Hủy: 1 (v5)
        assertEquals(1, dto.getCancelledVisits());

        // Tỷ lệ hoàn tất toàn viện: 2 / 5 = 40.0%
        assertEquals(40.0, dto.getCompletionRate());

        // Phân bố khoa: Khoa Nội 3, Khoa Ngoại 2
        assertEquals(3L, dto.getDepartmentBreakdown().get("Khoa Nội"));
        assertEquals(2L, dto.getDepartmentBreakdown().get("Khoa Ngoại"));

        // Phân bố trạng thái
        assertEquals(1L, dto.getStatusBreakdown().get("HOAN_THANH"));
        assertEquals(1L, dto.getStatusBreakdown().get("DA_KHAM"));
        assertEquals(1L, dto.getStatusBreakdown().get("DANG_KHAM"));
        assertEquals(1L, dto.getStatusBreakdown().get("CHO_KHAM"));
        assertEquals(1L, dto.getStatusBreakdown().get("DA_HUY"));

        // Items có ít nhất toàn viện + 2 khoa
        assertTrue(dto.getItems().size() >= 3);
    }

    @Test
    @DisplayName("Báo lỗi INVALID_DATE_RANGE khi từ ngày lớn hơn đến ngày")
    void shouldFailWhenFromDateIsAfterToDate() {
        LocalDate homNay = LocalDate.now();
        GetLuotKhamThongKeQuery truyVan = PhanQuyenTestFixture.coPhien(new GetLuotKhamThongKeQuery("ADMIN", homNay, homNay.minusDays(2)));

        KetQua<LuotKhamThongKeDTO> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isFailure());
        assertEquals("INVALID_DATE_RANGE", ketQua.getError().orElseThrow().ma());
    }

    @Test
    @DisplayName("Báo lỗi QUERY_INVALID khi query là null")
    void shouldFailWhenQueryIsNull() {
        KetQua<LuotKhamThongKeDTO> ketQua = boXuLyThanhVien.handle(null);

        assertTrue(ketQua.isFailure());
        assertEquals("QUERY_INVALID", ketQua.getError().orElseThrow().ma());
    }

    @Test
    @DisplayName("Xử lý an toàn khi danh sách lượt khám trống")
    void shouldHandleEmptyVisitsGracefully() {
        GetLuotKhamThongKeQuery truyVan = PhanQuyenTestFixture.coPhien(new GetLuotKhamThongKeQuery("ADMIN", LocalDate.now().minusDays(1), LocalDate.now()));
        KetQua<LuotKhamThongKeDTO> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isSuccess());
        LuotKhamThongKeDTO dto = ketQua.valueOrThrow();
        assertEquals(0, dto.getTotalVisits());
        assertEquals(0, dto.getCompletedVisits());
        assertEquals(0.0, dto.getCompletionRate());
        assertNotNull(dto.getItems());
    }

    @Test
    @DisplayName("Ghi nhật ký kiểm toán CATALOG_VIEW khi truy vấn thành công")
    void shouldRecordAuditLogOnSuccess() {
        UUID maPhien = UUID.randomUUID();
        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(20, 2, "DOCTOR", 1, 1, maPhien);
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(20, 2, "DOCTOR", 1, 1, "WS-DOC-01", UUID.randomUUID());

        GetLuotKhamThongKeQuery truyVan = PhanQuyenTestFixture.coPhien(new GetLuotKhamThongKeQuery(auth, nguoiThucHien, LocalDate.now().minusDays(1), LocalDate.now()));
        KetQua<LuotKhamThongKeDTO> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isSuccess());
        assertFalse(congKiemToanThanhVien.heThongCacKiemToan.isEmpty());
        assertEquals(KiemToanHanhDongMa.CATALOG_VIEW, congKiemToanThanhVien.heThongCacKiemToan.get(0).maHanhDong());
        assertEquals(KiemToanKetQua.SUCCESS, congKiemToanThanhVien.heThongCacKiemToan.get(0).ketQua());
    }

    @Test
    @DisplayName("Kiểm tra định dạng bảng 7 cột toTableRow trên VisitStatisticsItemDto")
    void shouldFormatTableRowAccurately() {
        LuotKhamThongKeMatHangDTO phanTu = new LuotKhamThongKeMatHangDTO(
                1, 1, "Khoa Cấp Cứu", 100, 95, 3, 2, 0, 95.0, "Đạt chỉ tiêu"
        );

        Object[] dong = phanTu.toTableRow(1);
        assertEquals(7, dong.length);
        assertEquals("1", dong[0]);
        assertEquals("Khoa Cấp Cứu", dong[1]);
        assertEquals("Lượt", dong[2]);
        assertEquals("100", dong[4]);
        assertTrue(dong[6].toString().contains("Hoàn tất: 95"));
    }
}

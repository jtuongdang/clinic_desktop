package vn.clinicmanagement.application.billing;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.billing.dto.BenhNhanCongNoDTO;

import vn.clinicmanagement.application.billing.get.GetBenhNhanCongNoHandler;
import vn.clinicmanagement.application.billing.get.GetBenhNhanCongNoQuery;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.common.enums.TrangThaiCongNo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GetBenhNhanCongNoHandlerTest {

    private CreateHoaDonHandlerTest.InMemoryInvoiceRepo hoaDonKhoLuuTruThanhVien;
    private CreateHoaDonHandlerTest.RecordingAuditPort congKiemToanThanhVien;
    private GetBenhNhanCongNoHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        hoaDonKhoLuuTruThanhVien = new CreateHoaDonHandlerTest.InMemoryInvoiceRepo();
        congKiemToanThanhVien = new CreateHoaDonHandlerTest.RecordingAuditPort();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new GetBenhNhanCongNoHandler(hoaDonKhoLuuTruThanhVien, congKiemToanThanhVien));
    }

    @Test
    @DisplayName("Returns patient debt records with remaining debt and invoice number")
    void returnsPatientDebts() {
        HoaDon hoaDon = new HoaDon();
        hoaDon.setId(20);
        hoaDon.setMaCoSo(1); hoaDon.setMaBenhNhan(501);
        hoaDon.setSoHoaDon("HD261107-1020");
        hoaDonKhoLuuTruThanhVien.luu(hoaDon);

        CongNoBenhNhan congNo = new CongNoBenhNhan();
        congNo.setId(1);
        congNo.setMaHoaDon(20);
        congNo.setMaBenhNhan(501);
        congNo.setSoTienNo(new BigDecimal("400000"));
        congNo.setSoTienDaTra(new BigDecimal("150000"));
        congNo.setHanThanhToan(LocalDate.now().plusDays(10));
        congNo.setTrangThai(TrangThaiCongNo.DANG_NO);
        hoaDonKhoLuuTruThanhVien.saveCongNo(congNo);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                40, 5, "CASHIER", 1, 1, UUID.randomUUID());
        GetBenhNhanCongNoQuery truyVan = new GetBenhNhanCongNoQuery(501, auth, null);

        KetQua<List<BenhNhanCongNoDTO>> ketQua = boXuLyThanhVien.handle(truyVan);
        assertTrue(ketQua.isSuccess());

        List<BenhNhanCongNoDTO> cacDto = ketQua.getValue().orElseThrow();
        assertEquals(1, cacDto.size());
        BenhNhanCongNoDTO d = cacDto.get(0);
        assertEquals(20, d.idHoaDon());
        assertEquals("HD261107-1020", d.soHoaDon());
        assertEquals(new BigDecimal("400000"), d.tongNo());
        assertEquals(new BigDecimal("150000"), d.soTienDaThanhToan());
        assertEquals(new BigDecimal("250000"), d.noConLai());
        assertEquals(TrangThaiCongNo.DANG_NO, d.trangThai());
    }

    @Test
    @DisplayName("Empty debts returns empty list")
    void emptyDebtsReturnsEmptyList() {
        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                40, 5, "CASHIER", 1, 1, UUID.randomUUID());
        GetBenhNhanCongNoQuery truyVan = new GetBenhNhanCongNoQuery(999, auth, null);

        KetQua<List<BenhNhanCongNoDTO>> ketQua = boXuLyThanhVien.handle(truyVan);
        assertTrue(ketQua.isSuccess());
        assertTrue(ketQua.getValue().orElseThrow().isEmpty());
    }

    @Test
    @DisplayName("Unauthorized role is denied")
    void unauthorizedRoleIsDenied() {
        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                50, 6, "PHARMACIST", 1, 1, UUID.randomUUID());
        GetBenhNhanCongNoQuery truyVan = new GetBenhNhanCongNoQuery(501, auth, null);

        KetQua<List<BenhNhanCongNoDTO>> ketQua = boXuLyThanhVien.handle(truyVan);
        assertTrue(ketQua.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getErrorCode().orElse(""));
    }
}

package vn.clinicmanagement.application.attendance;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.attendance.dto.ChamCongTongHopDTO;

import vn.clinicmanagement.application.attendance.get.GetChamCongTheoKyHandler;
import vn.clinicmanagement.application.attendance.get.GetChamCongTheoKyQuery;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.TrangThaiChamCong;
import vn.clinicmanagement.domain.attendance.CaTruc;
import vn.clinicmanagement.domain.attendance.ChamCong;
import vn.clinicmanagement.domain.attendance.LichLamViec;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GetChamCongTheoKyHandlerTest {

    private InBoNhoChamCongRepository khoLuuTruThanhVien;
    private GetChamCongTheoKyHandler boXuLyThanhVien;

    private final int maNhanVienThanhVien = 201;

    @BeforeEach
    void setUp() {
        khoLuuTruThanhVien = new InBoNhoChamCongRepository();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new GetChamCongTheoKyHandler(khoLuuTruThanhVien));

        // Tạo 2 ca trực
        CaTruc buoiSangCaTruc = new CaTruc();
        buoiSangCaTruc.setId(1);
        buoiSangCaTruc.setTenCa("Ca Sáng");
        buoiSangCaTruc.setGioBatDau(LocalTime.of(8, 0));
        buoiSangCaTruc.setGioKetThuc(LocalTime.of(12, 0));
        khoLuuTruThanhVien.saveCaTruc(buoiSangCaTruc);

        CaTruc buoiChieuCaTruc = new CaTruc();
        buoiChieuCaTruc.setId(2);
        buoiChieuCaTruc.setTenCa("Ca Chiều");
        buoiChieuCaTruc.setGioBatDau(LocalTime.of(13, 0));
        buoiChieuCaTruc.setGioKetThuc(LocalTime.of(17, 0));
        khoLuuTruThanhVien.saveCaTruc(buoiChieuCaTruc);

        // Ngày 1: 2026-11-01 - Ca sáng - Đúng giờ (4h)
        LichLamViec sch1 = new LichLamViec();
        sch1.setMaCoSo(1);
        sch1.setId(11);
        sch1.setMaNhanVien(maNhanVienThanhVien);
        sch1.setMaCaTruc(1);
        sch1.setNgayLamViec(LocalDate.of(2026, 11, 1));
        khoLuuTruThanhVien.saveLichLamViec(sch1);

        ChamCong cc1 = new ChamCong();
        cc1.setId(101);
        cc1.setMaLichLamViec(11);
        cc1.setThoiGianCheckIn(LocalDateTime.of(2026, 11, 1, 8, 0));
        cc1.setThoiGianCheckOut(LocalDateTime.of(2026, 11, 1, 12, 0));
        cc1.setSoGioLam(new BigDecimal("4.00"));
        cc1.setSoGioDiMuon(BigDecimal.ZERO);
        cc1.setSoGioVeSom(BigDecimal.ZERO);
        cc1.setTrangThai(TrangThaiChamCong.DI_DUNG_GIO);
        khoLuuTruThanhVien.saveBanGhiChamCong(cc1);

        // Ngày 2: 2026-11-02 - Ca chiều - Đi muộn 0.5h, về sớm 0.5h (3h làm)
        LichLamViec sch2 = new LichLamViec();
        sch2.setMaCoSo(1);
        sch2.setId(12);
        sch2.setMaNhanVien(maNhanVienThanhVien);
        sch2.setMaCaTruc(2);
        sch2.setNgayLamViec(LocalDate.of(2026, 11, 2));
        khoLuuTruThanhVien.saveLichLamViec(sch2);

        ChamCong cc2 = new ChamCong();
        cc2.setId(102);
        cc2.setMaLichLamViec(12);
        cc2.setThoiGianCheckIn(LocalDateTime.of(2026, 11, 2, 13, 30));
        cc2.setThoiGianCheckOut(LocalDateTime.of(2026, 11, 2, 16, 30));
        cc2.setSoGioLam(new BigDecimal("3.00"));
        cc2.setSoGioDiMuon(new BigDecimal("0.50"));
        cc2.setSoGioVeSom(new BigDecimal("0.50"));
        cc2.setTrangThai(TrangThaiChamCong.DI_MUON_VE_SOM);
        khoLuuTruThanhVien.saveBanGhiChamCong(cc2);

        // Ngày 3: 2026-11-03 - Ca sáng - Có lịch nhưng chưa chấm công (Vắng / Chưa check-in)
        LichLamViec sch3 = new LichLamViec();
        sch3.setMaCoSo(1);
        sch3.setId(13);
        sch3.setMaNhanVien(maNhanVienThanhVien);
        sch3.setMaCaTruc(1);
        sch3.setNgayLamViec(LocalDate.of(2026, 11, 3));
        khoLuuTruThanhVien.saveLichLamViec(sch3);
    }

    @Test
    @DisplayName("Tra cứu chấm công theo khoảng thời gian: tính đúng số ca, số giờ làm và chi tiết")
    void getAttendanceSummary_success() {
        GetChamCongTheoKyQuery truyVan = PhanQuyenTestFixture.coPhien(new GetChamCongTheoKyQuery(
                maNhanVienThanhVien,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 5)
        ));

        KetQua<ChamCongTongHopDTO> ketQua = boXuLyThanhVien.handle(truyVan);
        assertTrue(ketQua.isSuccess());

        ChamCongTongHopDTO tongHop = ketQua.getValue().orElseThrow();
        assertEquals(maNhanVienThanhVien, tongHop.idNhanVien());
        assertEquals(LocalDate.of(2026, 11, 1), tongHop.ngayBatDau());
        assertEquals(LocalDate.of(2026, 11, 5), tongHop.ngayKetThuc());

        // Tổng số ca phân công: 3 ca
        assertEquals(3, tongHop.tongSoCaTrucTheoLich());
        // Số ca đã chấm công: 2 ca
        assertEquals(2, tongHop.soCaTrucDaLam());
        // Tổng số giờ làm: 4.00 + 3.00 = 7.00
        assertEquals(new BigDecimal("7.00"), tongHop.tongSoGioLam());
        // Tổng số giờ đi muộn: 0.50
        assertEquals(new BigDecimal("0.50"), tongHop.tongSoGioDiMuon());
        assertEquals(1, tongHop.soLanDiMuon());
        // Tổng số giờ về sớm: 0.50
        assertEquals(new BigDecimal("0.50"), tongHop.tongSoGioVeSom());
        assertEquals(1, tongHop.soLanVeSom());

        // Kiểm tra danh sách chi tiết bản ghi
        assertEquals(2, tongHop.cacBanGhi().size());
        assertEquals("Ca Sáng", tongHop.cacBanGhi().get(0).tenCa());
        assertEquals(new BigDecimal("4.00"), tongHop.cacBanGhi().get(0).soGioLam());
        assertEquals("Ca Chiều", tongHop.cacBanGhi().get(1).tenCa());
        assertEquals(new BigDecimal("3.00"), tongHop.cacBanGhi().get(1).soGioLam());
    }

    @Test
    @DisplayName("Nhân viên được phép tự tra cứu chấm công của chính mình")
    void employeeCanQueryOwnAttendance() {
        PhanQuyenNguCanh banThanXacThuc = PhanQuyenTestFixture.nguCanh(
                maNhanVienThanhVien, 10, "NURSE", 1, 1, UUID.randomUUID()
        );

        GetChamCongTheoKyQuery truyVan = PhanQuyenTestFixture.coPhien(new GetChamCongTheoKyQuery(
                maNhanVienThanhVien,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 5),
                banThanXacThuc
        ));

        KetQua<ChamCongTongHopDTO> ketQua = boXuLyThanhVien.handle(truyVan);
        assertTrue(ketQua.isSuccess());
    }

    @Test
    @DisplayName("Quản lý (HR_ADMIN / MANAGER) được phép tra cứu chấm công của nhân viên")
    void managerCanQueryEmployeeAttendance() {
        PhanQuyenNguCanh hrAuth = PhanQuyenTestFixture.nguCanh(
                5, 2, "HR_ADMIN", 1, 1, UUID.randomUUID()
        );

        GetChamCongTheoKyQuery truyVan = PhanQuyenTestFixture.coPhien(new GetChamCongTheoKyQuery(
                maNhanVienThanhVien,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 5),
                hrAuth
        ));

        KetQua<ChamCongTongHopDTO> ketQua = boXuLyThanhVien.handle(truyVan);
        assertTrue(ketQua.isSuccess());
    }

    @Test
    @DisplayName("Từ chối khi nhân viên khác không có quyền quản lý tra cứu chấm công của đồng nghiệp")
    void unauthorizedEmployeeCannotQueryOtherAttendance() {
        PhanQuyenNguCanh khacXacThuc = PhanQuyenTestFixture.nguCanh(
                999, 10, "DOCTOR", 1, 1, UUID.randomUUID()
        );

        GetChamCongTheoKyQuery truyVan = PhanQuyenTestFixture.coPhien(new GetChamCongTheoKyQuery(
                maNhanVienThanhVien,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 5),
                khacXacThuc
        ));

        KetQua<ChamCongTongHopDTO> ketQua = boXuLyThanhVien.handle(truyVan);
        assertFalse(ketQua.isSuccess());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getErrorCode().orElseThrow());
    }

    @Test
    @DisplayName("Báo lỗi khi ngày kết thúc trước ngày bắt đầu")
    void invalidDateRange_fails() {
        GetChamCongTheoKyQuery truyVan = PhanQuyenTestFixture.coPhien(new GetChamCongTheoKyQuery(
                maNhanVienThanhVien,
                LocalDate.of(2026, 11, 10),
                LocalDate.of(2026, 11, 1)
        ));

        KetQua<ChamCongTongHopDTO> ketQua = boXuLyThanhVien.handle(truyVan);
        assertFalse(ketQua.isSuccess());
        assertEquals("INVALID_DATE_RANGE", ketQua.getErrorCode().orElseThrow());
    }

    @Test
    @DisplayName("Báo lỗi khi mã nhân viên không hợp lệ")
    void invalidEmployeeId_fails() {
        GetChamCongTheoKyQuery truyVan = PhanQuyenTestFixture.coPhien(new GetChamCongTheoKyQuery(
                0,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 5)
        ));

        KetQua<ChamCongTongHopDTO> ketQua = boXuLyThanhVien.handle(truyVan);
        assertFalse(ketQua.isSuccess());
        assertEquals("INVALID_EMPLOYEE", ketQua.getErrorCode().orElseThrow());
    }
}

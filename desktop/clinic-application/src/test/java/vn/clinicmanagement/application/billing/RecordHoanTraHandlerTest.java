package vn.clinicmanagement.application.billing;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.billing.payer.ChangeChiTietHoaDonDoiTuongCommand;
import vn.clinicmanagement.application.billing.payer.ChangeChiTietHoaDonDoiTuongHandler;
import vn.clinicmanagement.application.billing.refund.RecordHoanTraCommand;
import vn.clinicmanagement.application.billing.refund.RecordHoanTraHandler;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static vn.clinicmanagement.application.billing.ChangeChiTietHoaDonDoiTuongHandlerTest.*;

class RecordHoanTraHandlerTest {

    @Test
    void disbursesCashRefundWithoutMutatingOriginalReceiptsAndRebalancesWhenSwitchedBackToThuPhi() {
        var khoLuuTru = new TestInvoiceRepo(visit5015PaidInvoice());
        var boXuLyBenChiTra = PhanQuyenTestFixture.gan(new ChangeChiTietHoaDonDoiTuongHandler(khoLuuTru, catalogWithValidCard(80), new NoopAudit()));
        var boXuLyHoanTra = PhanQuyenTestFixture.gan(new RecordHoanTraHandler(khoLuuTru, new NoopAudit()));

        // Bước 1: Chuyển Khám Nội tổng quát từ Thu phí (100k) -> BHYT (39k, hưởng 80% = 31.2k, BN trả 7.8k)
        var buoc1 = boXuLyBenChiTra.handle(new ChangeChiTietHoaDonDoiTuongCommand(
                2001, 3001, "BHYT", auth("DOCTOR", 1), actor("DOCTOR", 1)));
        assertTrue(buoc1.isSuccess());
        assertEquals(0, bd("92200.00").compareTo(buoc1.valueOrThrow().soTienChoHoan()));

        // Bước 2: Thu ngân chi hoàn tiền mặt 92,200đ -> sinh PhieuHoanTra, PhieuThu gốc vẫn giữ 2 phiếu (185k + 110k)
        UUID reqId = UUID.randomUUID();
        var hoanTraLenh = new RecordHoanTraCommand(
                2001, bd("92200.00"), PhuongThucThanhToan.TIEN_MAT,
                "Hoàn tiền chuyển đối tượng BHYT", auth("CASHIER", 1), actor("CASHIER", 1), reqId);
        var buoc2 = boXuLyHoanTra.handle(hoanTraLenh);
        assertTrue(buoc2.isSuccess());
        var hoanTraPhieuThu = buoc2.valueOrThrow();
        assertEquals(1, hoanTraPhieuThu.idHoanTien());
        assertEquals(0, bd("92200.00").compareTo(hoanTraPhieuThu.soTienDaHoan()));
        assertEquals(0, bd("202800.00").compareTo(hoanTraPhieuThu.soTienThucThu()));
        assertEquals(0, bd("92200.00").compareTo(hoanTraPhieuThu.tongSoTienDaHoan()));
        assertEquals(0, BigDecimal.ZERO.compareTo(hoanTraPhieuThu.soTienChoHoan()));
        assertEquals(0, BigDecimal.ZERO.compareTo(hoanTraPhieuThu.soTienConLai()));
        assertEquals(2, khoLuuTru.getPhieuThuTheoHoaDon(2001).size());
        assertEquals(1, khoLuuTru.getPhieuHoanTraTheoHoaDon(2001).size());

        // Gửi trùng requestId (idempotent): không tạo phiếu hoàn thứ 2
        var trung = boXuLyHoanTra.handle(hoanTraLenh);
        assertTrue(trung.isSuccess());
        assertEquals(1, khoLuuTru.getPhieuHoanTraTheoHoaDon(2001).size());

        // Bước 3: Sau khi đã chi hoàn 92,200đ tiền mặt, nếu chuyển ngược BHYT -> Thu phí:
        // Bệnh nhân phải trả tăng lại 295,000 > Đã thu ròng (202,800) => Còn nợ = 92,200 (THANH_TOAN_MOT_PHAN)
        var buoc3 = boXuLyBenChiTra.handle(new ChangeChiTietHoaDonDoiTuongCommand(
                2001, 3001, "THU_PHI", auth("CASHIER", 1), actor("CASHIER", 1)));
        assertTrue(buoc3.isSuccess());
        var sauKhiHoanTac = buoc3.valueOrThrow();
        assertEquals(0, bd("295000.00").compareTo(sauKhiHoanTac.soTienBenhNhanDaTra()));
        assertEquals(0, bd("202800.00").compareTo(sauKhiHoanTac.soTienDaThanhToan()));
        assertEquals(0, bd("92200.00").compareTo(sauKhiHoanTac.soTienConLai()));
        assertEquals(0, BigDecimal.ZERO.compareTo(sauKhiHoanTac.soTienChoHoan()));
        assertEquals(TrangThaiHoaDon.THANH_TOAN_MOT_PHAN, sauKhiHoanTac.trangThaiHoaDon());
    }

    @Test
    void rejectsUnauthorizedRoleOrExcessRefundOrNoPendingRefund() {
        var khoLuuTru = new TestInvoiceRepo(visit5015PaidInvoice());
        var boXuLyBenChiTra = PhanQuyenTestFixture.gan(new ChangeChiTietHoaDonDoiTuongHandler(khoLuuTru, catalogWithValidCard(80), new NoopAudit()));
        var boXuLyHoanTra = PhanQuyenTestFixture.gan(new RecordHoanTraHandler(khoLuuTru, new NoopAudit()));

        // Khi chưa phát sinh tiền thừa (Cần hoàn = 0), không cho chi hoàn
        var noHoanTra = boXuLyHoanTra.handle(new RecordHoanTraCommand(
                2001, bd("10000.00"), PhuongThucThanhToan.TIEN_MAT, "Hoàn thử",
                auth("CASHIER", 1), actor("CASHIER", 1)));
        assertTrue(noHoanTra.isFailure());
        assertEquals("NO_REFUND_DUE", noHoanTra.getErrorCode().orElseThrow());

        // Tạo khoản cần hoàn 92,200
        boXuLyBenChiTra.handle(new ChangeChiTietHoaDonDoiTuongCommand(
                2001, 3001, "BHYT", auth("DOCTOR", 1), actor("DOCTOR", 1)));

        // Bác sĩ không có quyền chi tiền hoàn mặt tại quầy
        var bacSiTuChoi = boXuLyHoanTra.handle(new RecordHoanTraCommand(
                2001, bd("92200.00"), PhuongThucThanhToan.TIEN_MAT, "Bác sĩ hoàn",
                auth("DOCTOR", 1), actor("DOCTOR", 1)));
        assertTrue(bacSiTuChoi.isFailure());
        assertEquals("AUTHORIZATION_DENIED", bacSiTuChoi.getErrorCode().orElseThrow());

        // Hoàn vượt quá số tiền cần hoàn (100,000 > 92,200)
        var vuotMuc = boXuLyHoanTra.handle(new RecordHoanTraCommand(
                2001, bd("100000.00"), PhuongThucThanhToan.TIEN_MAT, "Hoàn lố",
                auth("CASHIER", 1), actor("CASHIER", 1)));
        assertTrue(vuotMuc.isFailure());
        assertEquals("EXCESS_REFUND", vuotMuc.getErrorCode().orElseThrow());
    }
}

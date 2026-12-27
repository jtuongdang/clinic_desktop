package vn.clinicmanagement.application.inventory;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.inventory.receive.TonKhoBienNhanMatHangDauVao;

import vn.clinicmanagement.application.inventory.receive.ReceiveKhoTonKhoBienNhan;
import vn.clinicmanagement.application.inventory.receive.ReceiveKhoTonKhoCommand;
import vn.clinicmanagement.application.inventory.receive.ReceiveKhoTonKhoHandler;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.inventory.Kho;
import vn.clinicmanagement.domain.inventory.PhieuNhapKho;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReceiveKhoTonKhoHandlerTest {

    private static final int MA_KHO = 10;
    private static final int MA_NHA_CUNG_CAP = 20;
    private static final String SO_PHIEU = "PN-20261107-001";
    private static final UUID MA_PHIEN = UUID.fromString("11111111-2222-3333-4444-555555555555");
    private static final UUID MA_LIEN_KET = UUID.fromString("66666666-7777-8888-9999-aaaaaaaaaaaa");

    private static final PhanQuyenNguCanh DUOC_SI_NGU_CANH =
            PhanQuyenTestFixture.nguCanh(5, 1, "PHARMACIST", 100, 200, MA_PHIEN);

    private static final PhanQuyenNguCanh QUAN_TRI_NGU_CANH =
            PhanQuyenTestFixture.nguCanh(1, 2, "ADMIN", 100, 200, MA_PHIEN);

    private static final PhanQuyenNguCanh BAC_SI_NGU_CANH =
            PhanQuyenTestFixture.nguCanh(9, 3, "DOCTOR", 100, 200, MA_PHIEN);

    @Test
    void testSuccessfulReceiptByPharmacist() {
        Fixture duLieuKiemThu = new Fixture();
        List<TonKhoBienNhanMatHangDauVao> cacPhanTu = List.of(
                new TonKhoBienNhanMatHangDauVao(1, "L001", LocalDate.now().plusMonths(6),
                        new BigDecimal("10"), new BigDecimal("5000"), new BigDecimal("6000")),
                new TonKhoBienNhanMatHangDauVao(2, "L002", LocalDate.now().plusYears(1),
                        new BigDecimal("20"), new BigDecimal("3000"), new BigDecimal("4000")));

        ReceiveKhoTonKhoCommand lenh = new ReceiveKhoTonKhoCommand(
                SO_PHIEU, MA_KHO, MA_NHA_CUNG_CAP, cacPhanTu, DUOC_SI_NGU_CANH);

        KetQua<ReceiveKhoTonKhoBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        ReceiveKhoTonKhoBienNhan phieuThu = ketQua.valueOrThrow();
        assertEquals(101, phieuThu.idPhieuThu());
        assertEquals(SO_PHIEU, phieuThu.soPhieuNhap());
        assertEquals(new BigDecimal("110000"), phieuThu.tongTien());
        assertEquals(2, phieuThu.tongSoLoDaNhap());

        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(1, duLieuKiemThu.danhSachDaLuuPhieu.size());
        assertEquals(2, duLieuKiemThu.danhSachDaLuuTonKho.size());

        PhieuNhapKho daLuuPhieu = duLieuKiemThu.danhSachDaLuuPhieu.get(0);
        assertEquals(SO_PHIEU, daLuuPhieu.getSoPhieuNhap());
        assertEquals(MA_KHO, daLuuPhieu.getMaKho());
        assertEquals(MA_NHA_CUNG_CAP, daLuuPhieu.getMaNhaCungCap());
        assertEquals(new BigDecimal("110000"), daLuuPhieu.getTongTien());
        assertEquals(2, daLuuPhieu.getChiTiets().size());

        TonKho lo1 = duLieuKiemThu.danhSachDaLuuTonKho.get(0);
        assertEquals(MA_KHO, lo1.getMaKho());
        assertEquals(1, lo1.getMaItem());
        assertEquals("L001", lo1.getSoLo());
        assertEquals(new BigDecimal("10"), lo1.getSoLuongTon());
        assertEquals(new BigDecimal("5000"), lo1.getGiaNhap());
        assertEquals(new BigDecimal("6000"), lo1.getGiaBan());

        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.size());
        HeThongKiemToanNhapLieu kiemToanBanGhi = duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.INV_RECEIPT_CREATED, kiemToanBanGhi.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.INVENTORY_RECEIPT, kiemToanBanGhi.loaiTaiNguyen());
        assertEquals(101, kiemToanBanGhi.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, kiemToanBanGhi.ketQua());
    }

    @Test
    void testSuccessfulReceiptByAdmin() {
        Fixture duLieuKiemThu = new Fixture();
        List<TonKhoBienNhanMatHangDauVao> cacPhanTu = List.of(
                new TonKhoBienNhanMatHangDauVao(1, "L001", LocalDate.now().plusMonths(3),
                        new BigDecimal("5"), new BigDecimal("10000"), new BigDecimal("12000")));

        ReceiveKhoTonKhoCommand lenh = new ReceiveKhoTonKhoCommand(
                SO_PHIEU, MA_KHO, MA_NHA_CUNG_CAP, cacPhanTu, QUAN_TRI_NGU_CANH);

        KetQua<ReceiveKhoTonKhoBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        ReceiveKhoTonKhoBienNhan phieuThu = ketQua.valueOrThrow();
        assertEquals(101, phieuThu.idPhieuThu());
        assertEquals(new BigDecimal("50000"), phieuThu.tongTien());
        assertEquals(1, phieuThu.tongSoLoDaNhap());

        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.size());
        assertEquals(KiemToanHanhDongMa.INV_RECEIPT_CREATED, duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.get(0).maHanhDong());
        assertEquals(KiemToanKetQua.SUCCESS, duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.get(0).ketQua());
    }

    @Test
    void testExpiredBatchRejection() {
        Fixture duLieuKiemThu = new Fixture();
        List<TonKhoBienNhanMatHangDauVao> cacPhanTu = List.of(
                new TonKhoBienNhanMatHangDauVao(1, "L-EXP", LocalDate.now().minusDays(1),
                        new BigDecimal("10"), new BigDecimal("5000"), new BigDecimal("6000")));

        ReceiveKhoTonKhoCommand lenh = new ReceiveKhoTonKhoCommand(
                SO_PHIEU, MA_KHO, MA_NHA_CUNG_CAP, cacPhanTu, DUOC_SI_NGU_CANH);

        KetQua<ReceiveKhoTonKhoBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isFailure());
        assertEquals("EXPIRED_BATCH", ketQua.getErrorCode().orElse(null));
        assertEquals("Không thể nhập lô hàng đã hết hạn sử dụng.", ketQua.getError().orElseThrow().thongDiep());

        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertTrue(duLieuKiemThu.danhSachDaLuuPhieu.isEmpty());
        assertTrue(duLieuKiemThu.danhSachDaLuuTonKho.isEmpty());
        assertTrue(duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.isEmpty());
    }

    @Test
    void testEmptyItemsValidation() {
        Fixture duLieuKiemThu = new Fixture();
        ReceiveKhoTonKhoCommand lenh = new ReceiveKhoTonKhoCommand(
                SO_PHIEU, MA_KHO, MA_NHA_CUNG_CAP, List.of(), DUOC_SI_NGU_CANH);

        KetQua<ReceiveKhoTonKhoBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isFailure());
        assertEquals("INVALID_INPUT", ketQua.getErrorCode().orElse(null));
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertTrue(duLieuKiemThu.danhSachDaLuuPhieu.isEmpty());
        assertTrue(duLieuKiemThu.danhSachDaLuuTonKho.isEmpty());
    }

    @Test
    void testWarehouseNotFound() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.khoTonTai = false;

        List<TonKhoBienNhanMatHangDauVao> cacPhanTu = List.of(
                new TonKhoBienNhanMatHangDauVao(1, "L001", LocalDate.now().plusMonths(6),
                        new BigDecimal("10"), new BigDecimal("5000"), new BigDecimal("6000")));

        ReceiveKhoTonKhoCommand lenh = new ReceiveKhoTonKhoCommand(
                SO_PHIEU, MA_KHO, MA_NHA_CUNG_CAP, cacPhanTu, DUOC_SI_NGU_CANH);

        KetQua<ReceiveKhoTonKhoBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isFailure());
        assertEquals("NOT_FOUND", ketQua.getErrorCode().orElse(null));
        assertEquals("Không tìm thấy kho hàng.", ketQua.getError().orElseThrow().thongDiep());

        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertTrue(duLieuKiemThu.danhSachDaLuuPhieu.isEmpty());
        assertTrue(duLieuKiemThu.danhSachDaLuuTonKho.isEmpty());
    }

    @Test
    void testUnauthorizedRoleDenial() {
        Fixture duLieuKiemThu = new Fixture();
        List<TonKhoBienNhanMatHangDauVao> cacPhanTu = List.of(
                new TonKhoBienNhanMatHangDauVao(1, "L001", LocalDate.now().plusMonths(6),
                        new BigDecimal("10"), new BigDecimal("5000"), new BigDecimal("6000")));

        ReceiveKhoTonKhoCommand lenh = new ReceiveKhoTonKhoCommand(
                SO_PHIEU, MA_KHO, MA_NHA_CUNG_CAP, cacPhanTu, BAC_SI_NGU_CANH);

        KetQua<ReceiveKhoTonKhoBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getErrorCode().orElse(null));
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertTrue(duLieuKiemThu.danhSachDaLuuPhieu.isEmpty());
        assertTrue(duLieuKiemThu.danhSachDaLuuTonKho.isEmpty());

        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.size());
        HeThongKiemToanNhapLieu banGhi = duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, banGhi.maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, banGhi.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, banGhi.maLyDo());
        assertNull(banGhi.loaiTaiNguyen());
        assertNull(banGhi.idTaiNguyen());
    }

    @Test
    void testAuditLoggingVerification() {
        Fixture duLieuKiemThu = new Fixture();
        List<TonKhoBienNhanMatHangDauVao> cacPhanTu = List.of(
                new TonKhoBienNhanMatHangDauVao(1, "L001", LocalDate.now().plusMonths(6),
                        new BigDecimal("10"), new BigDecimal("5000"), new BigDecimal("6000")));

        KiemToanTacNhanNguCanh nguoiThucHienNguCanh = new KiemToanTacNhanNguCanh(
                DUOC_SI_NGU_CANH.idNhanVien(),
                DUOC_SI_NGU_CANH.idVaiTro(),
                DUOC_SI_NGU_CANH.maVaiTro(),
                DUOC_SI_NGU_CANH.idCoSo(),
                DUOC_SI_NGU_CANH.idKhoa(),
                "WS-PHARM-01",
                MA_LIEN_KET);

        ReceiveKhoTonKhoCommand lenh = new ReceiveKhoTonKhoCommand(
                SO_PHIEU, MA_KHO, MA_NHA_CUNG_CAP, cacPhanTu, DUOC_SI_NGU_CANH, nguoiThucHienNguCanh);

        KetQua<ReceiveKhoTonKhoBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.size());
        HeThongKiemToanNhapLieu banGhi = duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(Integer.valueOf(5), banGhi.idNhanVienTacDong());
        assertEquals(Integer.valueOf(1), banGhi.idVaiTro());
        assertEquals("PHARMACIST", banGhi.maVaiTro());
        assertEquals(Integer.valueOf(100), banGhi.idCoSo());
        assertEquals(Integer.valueOf(200), banGhi.idKhoa());
        assertEquals(KiemToanHanhDongMa.INV_RECEIPT_CREATED, banGhi.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.INVENTORY_RECEIPT, banGhi.loaiTaiNguyen());
        assertEquals(Integer.valueOf(101), banGhi.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, banGhi.ketQua());
        assertNull(banGhi.maLyDo());
        assertNotNull(banGhi.thoiDiemPhatSinhUTC());
        assertEquals("WS-PHARM-01", banGhi.idMayTram());
        assertEquals(MA_LIEN_KET, banGhi.maTuongQuan());
    }

    @Test
    void testBatchExpiringTodayIsAccepted() {
        Fixture duLieuKiemThu = new Fixture();
        List<TonKhoBienNhanMatHangDauVao> cacPhanTu = List.of(
                new TonKhoBienNhanMatHangDauVao(1, "L-TODAY", LocalDate.now(),
                        new BigDecimal("5"), new BigDecimal("2000"), new BigDecimal("2500")));

        ReceiveKhoTonKhoCommand lenh = new ReceiveKhoTonKhoCommand(
                SO_PHIEU, MA_KHO, MA_NHA_CUNG_CAP, cacPhanTu, DUOC_SI_NGU_CANH);

        KetQua<ReceiveKhoTonKhoBienNhan> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
    }

    @Test
    void testInvalidInputsValidation() {
        Fixture duLieuKiemThu = new Fixture();
        List<TonKhoBienNhanMatHangDauVao> cacPhanTuHopLe = List.of(
                new TonKhoBienNhanMatHangDauVao(1, "L001", LocalDate.now().plusMonths(6),
                        new BigDecimal("10"), new BigDecimal("5000"), new BigDecimal("6000")));

        // Lệnh có giá trị `null`.
        KetQua<ReceiveKhoTonKhoBienNhan> r0 = duLieuKiemThu.boXuLyThanhVien.handle(null);
        assertTrue(r0.isFailure());
        assertEquals("INVALID_INPUT", r0.getErrorCode().orElse(null));

        // Warehouse ID <= 0
        ReceiveKhoTonKhoCommand lenhKho = new ReceiveKhoTonKhoCommand(
                SO_PHIEU, 0, MA_NHA_CUNG_CAP, cacPhanTuHopLe, DUOC_SI_NGU_CANH);
        KetQua<ReceiveKhoTonKhoBienNhan> r1 = duLieuKiemThu.boXuLyThanhVien.handle(lenhKho);
        assertTrue(r1.isFailure());
        assertEquals("INVALID_INPUT", r1.getErrorCode().orElse(null));

        // Supplier ID <= 0
        ReceiveKhoTonKhoCommand lenhNhaCungCap = new ReceiveKhoTonKhoCommand(
                SO_PHIEU, MA_KHO, -1, cacPhanTuHopLe, DUOC_SI_NGU_CANH);
        KetQua<ReceiveKhoTonKhoBienNhan> r2 = duLieuKiemThu.boXuLyThanhVien.handle(lenhNhaCungCap);
        assertTrue(r2.isFailure());
        assertEquals("INVALID_INPUT", r2.getErrorCode().orElse(null));

        // Blank soPhieuNhap
        ReceiveKhoTonKhoCommand cmdPhieu = new ReceiveKhoTonKhoCommand(
                "   ", MA_KHO, MA_NHA_CUNG_CAP, cacPhanTuHopLe, DUOC_SI_NGU_CANH);
        KetQua<ReceiveKhoTonKhoBienNhan> r3 = duLieuKiemThu.boXuLyThanhVien.handle(cmdPhieu);
        assertTrue(r3.isFailure());
        assertEquals("INVALID_INPUT", r3.getErrorCode().orElse(null));

        // Mặt hàng có `itemId <= 0`.
        ReceiveKhoTonKhoCommand lenhMaMatHang = new ReceiveKhoTonKhoCommand(
                SO_PHIEU, MA_KHO, MA_NHA_CUNG_CAP,
                List.of(new TonKhoBienNhanMatHangDauVao(0, "L001", LocalDate.now().plusMonths(6),
                        new BigDecimal("10"), new BigDecimal("5000"), new BigDecimal("6000"))),
                DUOC_SI_NGU_CANH);
        KetQua<ReceiveKhoTonKhoBienNhan> r4 = duLieuKiemThu.boXuLyThanhVien.handle(lenhMaMatHang);
        assertTrue(r4.isFailure());
        assertEquals("INVALID_INPUT", r4.getErrorCode().orElse(null));

        // Mặt hàng có `soLo` rỗng.
        ReceiveKhoTonKhoCommand cmdSoLo = new ReceiveKhoTonKhoCommand(
                SO_PHIEU, MA_KHO, MA_NHA_CUNG_CAP,
                List.of(new TonKhoBienNhanMatHangDauVao(1, "", LocalDate.now().plusMonths(6),
                        new BigDecimal("10"), new BigDecimal("5000"), new BigDecimal("6000"))),
                DUOC_SI_NGU_CANH);
        KetQua<ReceiveKhoTonKhoBienNhan> r5 = duLieuKiemThu.boXuLyThanhVien.handle(cmdSoLo);
        assertTrue(r5.isFailure());
        assertEquals("INVALID_INPUT", r5.getErrorCode().orElse(null));

        // Mặt hàng có `hanSuDung` bằng `null`.
        ReceiveKhoTonKhoCommand cmdHsd = new ReceiveKhoTonKhoCommand(
                SO_PHIEU, MA_KHO, MA_NHA_CUNG_CAP,
                List.of(new TonKhoBienNhanMatHangDauVao(1, "L001", null,
                        new BigDecimal("10"), new BigDecimal("5000"), new BigDecimal("6000"))),
                DUOC_SI_NGU_CANH);
        KetQua<ReceiveKhoTonKhoBienNhan> r6 = duLieuKiemThu.boXuLyThanhVien.handle(cmdHsd);
        assertTrue(r6.isFailure());
        assertEquals("INVALID_INPUT", r6.getErrorCode().orElse(null));

        // Mặt hàng có `soLuong <= 0`.
        ReceiveKhoTonKhoCommand cmdQty = new ReceiveKhoTonKhoCommand(
                SO_PHIEU, MA_KHO, MA_NHA_CUNG_CAP,
                List.of(new TonKhoBienNhanMatHangDauVao(1, "L001", LocalDate.now().plusMonths(6),
                        BigDecimal.ZERO, new BigDecimal("5000"), new BigDecimal("6000"))),
                DUOC_SI_NGU_CANH);
        KetQua<ReceiveKhoTonKhoBienNhan> r7 = duLieuKiemThu.boXuLyThanhVien.handle(cmdQty);
        assertTrue(r7.isFailure());
        assertEquals("INVALID_INPUT", r7.getErrorCode().orElse(null));
    }

    @Test
    void testConvenienceConstructorCreatesAuditActor() {
        List<TonKhoBienNhanMatHangDauVao> cacPhanTu = List.of(
                new TonKhoBienNhanMatHangDauVao(1, "L001", LocalDate.now().plusMonths(6),
                        new BigDecimal("10"), new BigDecimal("5000"), new BigDecimal("6000")));

        ReceiveKhoTonKhoCommand lenh = new ReceiveKhoTonKhoCommand(
                SO_PHIEU, MA_KHO, MA_NHA_CUNG_CAP, cacPhanTu, DUOC_SI_NGU_CANH);

        assertNotNull(lenh.nguCanhTacNhanKiemToan());
        assertEquals(DUOC_SI_NGU_CANH.idNhanVien(), lenh.nguCanhTacNhanKiemToan().idNhanVien());
        assertEquals(DUOC_SI_NGU_CANH.idVaiTro(), lenh.nguCanhTacNhanKiemToan().idVaiTro());
        assertEquals(DUOC_SI_NGU_CANH.maVaiTro(), lenh.nguCanhTacNhanKiemToan().maVaiTro());
        assertEquals(DUOC_SI_NGU_CANH.idCoSo(), lenh.nguCanhTacNhanKiemToan().idCoSo());
        assertEquals(DUOC_SI_NGU_CANH.idKhoa(), lenh.nguCanhTacNhanKiemToan().idKhoa());
        assertEquals(DUOC_SI_NGU_CANH.idPhien(), lenh.nguCanhTacNhanKiemToan().maTuongQuan());
    }

    private static final class Fixture {
        private boolean khoTonTai = true;
        private final List<PhieuNhapKho> danhSachDaLuuPhieu = new ArrayList<>();
        private final List<TonKho> danhSachDaLuuTonKho = new ArrayList<>();
        private final SyntheticTransactionBoundary quanLyGiaoDichThanhVien = new SyntheticTransactionBoundary();
        private final SyntheticAuditWritePort kiemToanThanhVien = new SyntheticAuditWritePort();
        private final ReceiveKhoTonKhoHandler boXuLyThanhVien;

        private Fixture() {
            IKhoRepository khoLuuTru = proxy(IKhoRepository.class, (method, args) -> switch (method) {
                case "findKhoTheoId" -> {
                    int id = (int) args[0];
                    if (khoTonTai && id == MA_KHO) {
                        Kho kho = new Kho();
                        kho.setId(MA_KHO);
                        kho.setTenKho("Kho Chinh");
                        kho.setMaCoSo(100);
                        kho.setTrangThai(vn.clinicmanagement.domain.common.enums.TrangThaiKho.HOAT_DONG);
                        yield Optional.of(kho);
                    }
                    yield Optional.empty();
                }
                case "savePhieuNhapKho" -> {
                    PhieuNhapKho phieu = (PhieuNhapKho) args[0];
                    phieu.setId(101);
                    danhSachDaLuuPhieu.add(phieu);
                    yield phieu;
                }
                case "saveTonKho" -> {
                    TonKho tonKho = (TonKho) args[0];
                    tonKho.setId(200 + danhSachDaLuuTonKho.size() + 1);
                    danhSachDaLuuTonKho.add(tonKho);
                    yield tonKho;
                }
                default -> defaultValue(method);
            });
            this.boXuLyThanhVien = PhanQuyenTestFixture.gan(new ReceiveKhoTonKhoHandler(khoLuuTru, quanLyGiaoDichThanhVien, kiemToanThanhVien));
        }
    }

    private static Object defaultValue(String method) {
        return switch (method) {
            case "findMatHangTheoId", "findMatHangTheoMa", "findKhoTheoId", "findLoTheoId",
                 "findPhieuNhapKhoTheoId", "findPhieuXuatKhoTheoId", "findYeuCauMuaHangTheoId",
                 "findPhieuKiemKeTheoId" -> Optional.empty();
            case "findMatHang", "getDanhSachLoConTon", "getDanhSachLoTheoKho" -> List.of();
            default -> null;
        };
    }

    @FunctionalInterface
    private interface Invocation {
        Object invoke(String method, Object[] args);
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, Invocation handler) {
        Object doiTuongDaiDien = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (p, method, args) -> {
            if (method.getName().equals("equals")) return p == args[0];
            if (method.getName().equals("hashCode")) return System.identityHashCode(p);
            if (method.getName().equals("toString")) return type.getSimpleName() + "Proxy";
            return handler.invoke(method.getName(), args == null ? new Object[0] : args);
        });
        return type.cast(doiTuongDaiDien);
    }

    private static final class SyntheticTransactionBoundary implements ITransactionBoundary {
        private int cacLanGoiThanhVien = 0;

        @Override
        public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
            cacLanGoiThanhVien++;
            return operation.get();
        }
    }

    private static final class SyntheticAuditWritePort implements IKiemToanWriteRepository {
        private final List<HeThongKiemToanNhapLieu> docLapCacBanGhi = new ArrayList<>();
        private final List<HeThongKiemToanNhapLieu> thuocGiaoDichCacBanGhi = new ArrayList<>();

        @Override
        public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {
            thuocGiaoDichCacBanGhi.add(entry);
        }

        @Override
        public void recordDocLap(HeThongKiemToanNhapLieu entry) {
            docLapCacBanGhi.add(entry);
        }

        @Override
        public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}

        @Override
        public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
    }
}

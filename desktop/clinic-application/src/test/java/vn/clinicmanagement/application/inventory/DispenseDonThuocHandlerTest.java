package vn.clinicmanagement.application.inventory;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.inventory.dto.DaCapPhatMatHangPhanBoDTO;

import vn.clinicmanagement.application.inventory.dispense.DispenseDonThuocBienNhan;
import vn.clinicmanagement.application.inventory.dispense.DispenseDonThuocCommand;
import vn.clinicmanagement.application.inventory.dispense.DispenseDonThuocHandler;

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
import vn.clinicmanagement.domain.common.enums.LoaiXuatKho;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.domain.inventory.FEFOPhanBoDichVu;
import vn.clinicmanagement.domain.inventory.Kho;
import vn.clinicmanagement.domain.inventory.PhieuXuatKho;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.domain.prescription.ChiTietDonThuoc;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.domain.repositories.IDonThuocRepository;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DispenseDonThuocHandlerTest {

    private static final int MA_DON_THUOC = 10;
    private static final int MA_DUOC_SI = 20;
    private static final int MA_KHO = 30;
    private static final int MA_NHAN_VIEN = 20;
    private static final int MA_VAI_TRO_THANH_VIEN = 5;
    private static final int MA_CO_SO = 1;
    private static final int MA_KHOA = 2;
    private static final UUID MA_PHIEN = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MA_LIEN_KET = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Test
    void successfulDispensingByPharmacist() {
        assertSuccessfulDispensing("PHARMACIST");
    }

    @Test
    void successfulDispensingByAdmin() {
        assertSuccessfulDispensing("ADMIN");
    }

    private void assertSuccessfulDispensing(String roleCode) {
        Fixture duLieuKiemThu = new Fixture();
        DonThuoc donThuoc = createApprovedPrescription(MA_DON_THUOC);

        ChiTietDonThuoc phanTu1 = createPrescriptionItem(101, new BigDecimal("5"), BigDecimal.ZERO, new BigDecimal("10000"));
        ChiTietDonThuoc phanTu2 = createPrescriptionItem(102, new BigDecimal("2"), BigDecimal.ZERO, new BigDecimal("25000"));
        donThuoc.getChiTietDonThuocs().add(phanTu1);
        donThuoc.getChiTietDonThuocs().add(phanTu2);
        duLieuKiemThu.donThuocThanhVien = donThuoc;

        LocalDate homNay = LocalDate.now();
        TonKho lo1 = createTonKho(1, 101, "LOT-01", homNay.plusDays(10), new BigDecimal("3"), new BigDecimal("10000"));
        TonKho lo2 = createTonKho(2, 101, "LOT-02", homNay.plusDays(20), new BigDecimal("10"), new BigDecimal("10000"));
        duLieuKiemThu.cacLoTheoPhanTu.put(101, List.of(lo1, lo2));

        TonKho lo3 = createTonKho(3, 102, "LOT-03", homNay.plusDays(15), new BigDecimal("5"), new BigDecimal("25000"));
        duLieuKiemThu.cacLoTheoPhanTu.put(102, List.of(lo3));

        DispenseDonThuocCommand lenh = new DispenseDonThuocCommand(
                MA_DON_THUOC, MA_DUOC_SI, MA_KHO, context(roleCode), actor(roleCode));

        KetQua<DispenseDonThuocBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);

        assertTrue(ketQua.isSuccess(), "Dispensing should succeed for " + roleCode);
        DispenseDonThuocBienNhan phieuThu = ketQua.valueOrThrow();

        assertEquals(MA_DON_THUOC, phieuThu.idDonThuoc());
        assertEquals(501, phieuThu.idPhieuXuat());
        assertEquals("PXK-" + MA_DON_THUOC, phieuThu.soPhieuXuat());
        // 3 * 10000 + 2 * 10000 + 2 * 25000 = 100000
        assertEquals(0, new BigDecimal("100000").compareTo(phieuThu.tongTien()));
        assertEquals(3, phieuThu.cacPhanBo().size());

        DaCapPhatMatHangPhanBoDTO alloc1 = phieuThu.cacPhanBo().get(0);
        assertEquals(101, alloc1.idMatHang());
        assertEquals(1, alloc1.idTonKho());
        assertEquals("LOT-01", alloc1.soLo());
        assertEquals(0, new BigDecimal("3").compareTo(alloc1.soLuongDaCapPhat()));

        DaCapPhatMatHangPhanBoDTO alloc2 = phieuThu.cacPhanBo().get(1);
        assertEquals(101, alloc2.idMatHang());
        assertEquals(2, alloc2.idTonKho());
        assertEquals("LOT-02", alloc2.soLo());
        assertEquals(0, new BigDecimal("2").compareTo(alloc2.soLuongDaCapPhat()));

        DaCapPhatMatHangPhanBoDTO alloc3 = phieuThu.cacPhanBo().get(2);
        assertEquals(102, alloc3.idMatHang());
        assertEquals(3, alloc3.idTonKho());
        assertEquals("LOT-03", alloc3.soLo());
        assertEquals(0, new BigDecimal("2").compareTo(alloc3.soLuongDaCapPhat()));

        // Stock deductions verified
        assertEquals(0, BigDecimal.ZERO.compareTo(lo1.getSoLuongTon()));
        assertEquals(0, new BigDecimal("8").compareTo(lo2.getSoLuongTon()));
        assertEquals(0, new BigDecimal("3").compareTo(lo3.getSoLuongTon()));
        assertEquals(3, duLieuKiemThu.cacTonKhoDaLuu.size());

        // ChiTietDonThuoc.soLuongDaXuat updated
        assertEquals(0, phanTu1.getSoLuongKe().compareTo(phanTu1.getSoLuongDaXuat()));
        assertEquals(0, phanTu2.getSoLuongKe().compareTo(phanTu2.getSoLuongDaXuat()));

        // Đã tạo và lưu `PhieuXuatKho`.
        assertNotNull(duLieuKiemThu.daLuuPhieuXuatKho);
        assertEquals(MA_KHO, duLieuKiemThu.daLuuPhieuXuatKho.getMaKhoXuat());
        assertEquals(LoaiXuatKho.BAN_THUOC, duLieuKiemThu.daLuuPhieuXuatKho.getLoaiXuat());
        assertEquals(Integer.valueOf(MA_DON_THUOC), duLieuKiemThu.daLuuPhieuXuatKho.getMaDonThuoc());
        assertEquals(3, duLieuKiemThu.daLuuPhieuXuatKho.getChiTiets().size());

        // Đơn thuốc đã hoàn tất và được cập nhật.
        assertEquals(TrangThaiDonThuoc.DA_XUAT_HET, donThuoc.getTrangThai());
        assertEquals(Integer.valueOf(MA_DUOC_SI), donThuoc.getMaNguoiCapThuoc());
        assertNotNull(donThuoc.getNgayCapThuoc());
        assertEquals(donThuoc, duLieuKiemThu.daCapNhatDonThuoc);

        // Đã ghi bản ghi kiểm toán.
        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.size());
        HeThongKiemToanNhapLieu kiemToanBanGhi = duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.RX_DISPENSED, kiemToanBanGhi.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.PRESCRIPTION, kiemToanBanGhi.loaiTaiNguyen());
        assertEquals(MA_DON_THUOC, kiemToanBanGhi.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, kiemToanBanGhi.ketQua());
        assertNull(kiemToanBanGhi.maLyDo());
        assertEquals(MA_LIEN_KET, kiemToanBanGhi.maTuongQuan());
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
    }

    @Test
    void insufficientStockFailsWithInsufficientStock() {
        Fixture duLieuKiemThu = new Fixture();
        DonThuoc donThuoc = createApprovedPrescription(MA_DON_THUOC);
        ChiTietDonThuoc phanTu = createPrescriptionItem(101, new BigDecimal("10"), BigDecimal.ZERO, new BigDecimal("10000"));
        donThuoc.getChiTietDonThuocs().add(phanTu);
        duLieuKiemThu.donThuocThanhVien = donThuoc;

        TonKho lo = createTonKho(1, 101, "LOT-01", LocalDate.now().plusDays(10), new BigDecimal("4"), new BigDecimal("10000"));
        duLieuKiemThu.cacLoTheoPhanTu.put(101, List.of(lo));

        DispenseDonThuocCommand lenh = new DispenseDonThuocCommand(
                MA_DON_THUOC, MA_DUOC_SI, MA_KHO, context("PHARMACIST"), actor("PHARMACIST"));

        KetQua<DispenseDonThuocBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);

        assertFalse(ketQua.isSuccess());
        assertEquals("INSUFFICIENT_STOCK", ketQua.getError().orElseThrow().ma());
        assertEquals("Không đủ tồn kho.", ketQua.getError().orElseThrow().thongDiep());

        // Bất biến: đơn thuốc chưa được chuyển sang `DA_XUAT_HET`.
        assertEquals(TrangThaiDonThuoc.DA_DUYET, donThuoc.getTrangThai());
        assertNull(duLieuKiemThu.daCapNhatDonThuoc);
        assertNull(duLieuKiemThu.daLuuPhieuXuatKho);
        assertTrue(duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.isEmpty());
    }

    @Test
    void prescriptionNotFoundReturnsNotFound() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.donThuocThanhVien = null;

        DispenseDonThuocCommand lenh = new DispenseDonThuocCommand(
                MA_DON_THUOC, MA_DUOC_SI, MA_KHO, context("PHARMACIST"), actor("PHARMACIST"));

        KetQua<DispenseDonThuocBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);

        assertFalse(ketQua.isSuccess());
        assertEquals("NOT_FOUND", ketQua.getError().orElseThrow().ma());
        assertEquals("Không tìm thấy đơn thuốc.", ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertTrue(duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.isEmpty());
    }

    @Test
    void prescriptionNotInDaDuyetStateReturnsInvalidState() {
        TrangThaiDonThuoc[] khongDaDuyetCacTrangThai = {
                TrangThaiDonThuoc.TAM,
                TrangThaiDonThuoc.HUY,
                TrangThaiDonThuoc.DA_XUAT_HET
        };

        for (TrangThaiDonThuoc trangThai : khongDaDuyetCacTrangThai) {
            Fixture duLieuKiemThu = new Fixture();
            DonThuoc donThuoc = new DonThuoc();
            donThuoc.setId(MA_DON_THUOC);
            donThuoc.setMaCoSo(MA_CO_SO);
            donThuoc.setTrangThai(trangThai);
            duLieuKiemThu.donThuocThanhVien = donThuoc;

            DispenseDonThuocCommand lenh = new DispenseDonThuocCommand(
                    MA_DON_THUOC, MA_DUOC_SI, MA_KHO, context("PHARMACIST"), actor("PHARMACIST"));

            KetQua<DispenseDonThuocBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);

            assertFalse(ketQua.isSuccess(), "State " + trangThai + " must fail");
            assertEquals("INVALID_STATE", ketQua.getError().orElseThrow().ma());
            assertEquals("Chỉ có thể cấp phát đơn thuốc đã được duyệt.", ketQua.getError().orElseThrow().thongDiep());
            assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
            assertTrue(duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.isEmpty());
        }
    }

    @Test
    void adminCannotDispensePrescriptionFromAnotherFacility() {
        Fixture fixture = new Fixture();
        DonThuoc donThuoc = createApprovedPrescription(MA_DON_THUOC);
        donThuoc.setMaCoSo(MA_CO_SO + 1);
        fixture.donThuocThanhVien = donThuoc;

        KetQua<DispenseDonThuocBienNhan> result = fixture.handler().handle(new DispenseDonThuocCommand(
                MA_DON_THUOC, MA_DUOC_SI, MA_KHO, context("ADMIN"), actor("ADMIN")));

        assertFalse(result.isSuccess());
        assertEquals("AUTH_ACCESS_DENIED", result.getError().orElseThrow().ma());
        assertEquals(0, fixture.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertTrue(fixture.kiemToanThanhVien.docLapCacBanGhi.size() > 0);
    }

    @Test
    void warehouseNotFoundReturnsNotFound() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.khoThanhVien2 = null;
        duLieuKiemThu.donThuocThanhVien = createApprovedPrescription(MA_DON_THUOC);

        DispenseDonThuocCommand lenh = new DispenseDonThuocCommand(
                MA_DON_THUOC, MA_DUOC_SI, MA_KHO, context("PHARMACIST"), actor("PHARMACIST"));

        KetQua<DispenseDonThuocBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);

        assertFalse(ketQua.isSuccess());
        assertEquals("NOT_FOUND", ketQua.getError().orElseThrow().ma());
        assertEquals("Không tìm thấy kho dược.", ketQua.getError().orElseThrow().thongDiep());
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertTrue(duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.isEmpty());
    }

    @Test
    void rejectsInvalidCommandInputsWithValidationError() {
        Fixture duLieuKiemThu = new Fixture();

        DispenseDonThuocCommand[] khongHopLeCacLenh = {
                null,
                new DispenseDonThuocCommand(0, MA_DUOC_SI, MA_KHO, context("PHARMACIST"), actor("PHARMACIST")),
                new DispenseDonThuocCommand(-1, MA_DUOC_SI, MA_KHO, context("PHARMACIST"), actor("PHARMACIST")),
                new DispenseDonThuocCommand(MA_DON_THUOC, 0, MA_KHO, context("PHARMACIST"), actor("PHARMACIST")),
                new DispenseDonThuocCommand(MA_DON_THUOC, -1, MA_KHO, context("PHARMACIST"), actor("PHARMACIST")),
                new DispenseDonThuocCommand(MA_DON_THUOC, MA_DUOC_SI, 0, context("PHARMACIST"), actor("PHARMACIST")),
                new DispenseDonThuocCommand(MA_DON_THUOC, MA_DUOC_SI, -1, context("PHARMACIST"), actor("PHARMACIST"))
        };

        for (DispenseDonThuocCommand cmd : khongHopLeCacLenh) {
            KetQua<DispenseDonThuocBienNhan> ketQua = duLieuKiemThu.handler().handle(cmd);
            assertFalse(ketQua.isSuccess());
            assertEquals("VALIDATION_ERROR", ketQua.getError().orElseThrow().ma());
            assertEquals("Thông tin cấp phát thuốc không hợp lệ.", ketQua.getError().orElseThrow().thongDiep());
        }
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertTrue(duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.isEmpty());
    }

    @Test
    void unauthorizedDenialForDoctorAndReceptionistLogsAudit() {
        String[] khongCoQuyenCacVaiTro = {"DOCTOR", "RECEPTIONIST"};

        for (String vaiTro : khongCoQuyenCacVaiTro) {
            Fixture duLieuKiemThu = new Fixture();
            duLieuKiemThu.donThuocThanhVien = createApprovedPrescription(MA_DON_THUOC);

            DispenseDonThuocCommand lenh = new DispenseDonThuocCommand(
                    MA_DON_THUOC, MA_DUOC_SI, MA_KHO, context(vaiTro), actor(vaiTro));

            KetQua<DispenseDonThuocBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);

            assertFalse(ketQua.isSuccess());
            assertEquals("AUTH_ACCESS_DENIED", ketQua.getError().orElseThrow().ma());
            assertEquals("Không có quyền cấp phát đơn thuốc trong phiên hiện tại.", ketQua.getError().orElseThrow().thongDiep());
            assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);

            assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.size());
            HeThongKiemToanNhapLieu kiemToanBanGhi = duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.get(0);
            assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, kiemToanBanGhi.maHanhDong());
            assertNull(kiemToanBanGhi.loaiTaiNguyen());
            assertNull(kiemToanBanGhi.idTaiNguyen());
            assertEquals(KiemToanKetQua.DENIED, kiemToanBanGhi.ketQua());
            assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, kiemToanBanGhi.maLyDo());
        }
    }

    @Test
    void unauthenticatedOrInvalidContextDeniesAccess() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.donThuocThanhVien = createApprovedPrescription(MA_DON_THUOC);

        DispenseDonThuocCommand lenh = new DispenseDonThuocCommand(
                MA_DON_THUOC, MA_DUOC_SI, MA_KHO, null, null);

        KetQua<DispenseDonThuocBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);

        assertFalse(ketQua.isSuccess());
        assertEquals("AUTH_ACCESS_DENIED", ketQua.getError().orElseThrow().ma());
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.size());
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.get(0).maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.get(0).ketQua());
    }

    @Test
    void skipsItemsWithZeroOrNegativeNeededQuantity() {
        Fixture duLieuKiemThu = new Fixture();
        DonThuoc donThuoc = createApprovedPrescription(MA_DON_THUOC);

        // Mặt hàng có `neededQty = 0` (đã cấp phát đủ).
        ChiTietDonThuoc daCapPhatDu = createPrescriptionItem(101, new BigDecimal("5"), new BigDecimal("5"), new BigDecimal("10000"));
        // Mặt hàng có `neededQty = 2`.
        ChiTietDonThuoc hoatDongPhanTu = createPrescriptionItem(102, new BigDecimal("2"), BigDecimal.ZERO, new BigDecimal("20000"));
        donThuoc.getChiTietDonThuocs().add(daCapPhatDu);
        donThuoc.getChiTietDonThuocs().add(hoatDongPhanTu);
        duLieuKiemThu.donThuocThanhVien = donThuoc;

        TonKho lo = createTonKho(1, 102, "LOT-02", LocalDate.now().plusDays(10), new BigDecimal("10"), new BigDecimal("20000"));
        duLieuKiemThu.cacLoTheoPhanTu.put(102, List.of(lo));

        DispenseDonThuocCommand lenh = new DispenseDonThuocCommand(
                MA_DON_THUOC, MA_DUOC_SI, MA_KHO, context("PHARMACIST"), actor("PHARMACIST"));

        KetQua<DispenseDonThuocBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);

        assertTrue(ketQua.isSuccess());
        DispenseDonThuocBienNhan phieuThu = ketQua.valueOrThrow();
        assertEquals(1, phieuThu.cacPhanBo().size());
        assertEquals(102, phieuThu.cacPhanBo().get(0).idMatHang());
        assertEquals(0, new BigDecimal("40000").compareTo(phieuThu.tongTien()));
    }

    @Test
    void convenienceConstructorCreatesAuditActorContext() {
        PhanQuyenNguCanh nguCanh = context("PHARMACIST");
        DispenseDonThuocCommand lenh = new DispenseDonThuocCommand(
                MA_DON_THUOC, MA_DUOC_SI, MA_KHO, nguCanh);

        assertNotNull(lenh.nguCanhTacNhanKiemToan());
        assertEquals(MA_NHAN_VIEN, lenh.nguCanhTacNhanKiemToan().idNhanVien());
        assertEquals(MA_VAI_TRO_THANH_VIEN, lenh.nguCanhTacNhanKiemToan().idVaiTro());
        assertEquals("PHARMACIST", lenh.nguCanhTacNhanKiemToan().maVaiTro());
        assertEquals(MA_CO_SO, lenh.nguCanhTacNhanKiemToan().idCoSo());
        assertEquals(MA_KHOA, lenh.nguCanhTacNhanKiemToan().idKhoa());
        assertNotNull(lenh.nguCanhTacNhanKiemToan().maTuongQuan());
    }

    private static PhanQuyenNguCanh context(String roleCode) {
        return PhanQuyenTestFixture.nguCanh(MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA, MA_PHIEN);
    }

    private static KiemToanTacNhanNguCanh actor(String roleCode) {
        return new KiemToanTacNhanNguCanh(MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA, "station-dispense", MA_LIEN_KET);
    }

    private static DonThuoc createApprovedPrescription(int id) {
        DonThuoc donThuoc = new DonThuoc();
        donThuoc.setId(id);
        donThuoc.setMaCoSo(MA_CO_SO);
        donThuoc.setTrangThai(TrangThaiDonThuoc.DA_DUYET);
        return donThuoc;
    }

    private static ChiTietDonThuoc createPrescriptionItem(int itemId, BigDecimal soLuongKe, BigDecimal soLuongDaXuat, BigDecimal donGia) {
        ChiTietDonThuoc phanTu = new ChiTietDonThuoc();
        phanTu.setMaItem(itemId);
        phanTu.setSoLuongKe(soLuongKe);
        phanTu.setSoLuongDaXuat(soLuongDaXuat);
        phanTu.setDonGiaKe(donGia);
        return phanTu;
    }

    private static TonKho createTonKho(int id, int itemId, String soLo, LocalDate hanSuDung, BigDecimal soLuongTon, BigDecimal giaBan) {
        TonKho tk = new TonKho();
        tk.setId(id);
        tk.setMaKho(MA_KHO);
        tk.setMaItem(itemId);
        tk.setSoLo(soLo);
        tk.setHanSuDung(hanSuDung);
        tk.setSoLuongTon(soLuongTon);
        tk.setGiaBan(giaBan);
        return tk;
    }

    private static final class Fixture {
        final TransactionFixture quanLyGiaoDichThanhVien = new TransactionFixture();
        final AuditFixture kiemToanThanhVien = new AuditFixture();
        final FEFOPhanBoDichVu fefoDichVuThanhVien = new FEFOPhanBoDichVu();

        DonThuoc donThuocThanhVien;
        DonThuoc daCapNhatDonThuoc;
        Kho khoThanhVien2 = new Kho();
        final Map<Integer, List<TonKho>> cacLoTheoPhanTu = new HashMap<>();
        final List<TonKho> cacTonKhoDaLuu = new ArrayList<>();
        PhieuXuatKho daLuuPhieuXuatKho;

        Fixture() {
            khoThanhVien2.setMaCoSo(MA_CO_SO);
        }

        final IDonThuocRepository donThuocKhoLuuTruThanhVien2 = (IDonThuocRepository) Proxy.newProxyInstance(
                IDonThuocRepository.class.getClassLoader(),
                new Class<?>[]{IDonThuocRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findTheoId" -> Optional.ofNullable(donThuocThanhVien);
                    case "capNhat" -> {
                        daCapNhatDonThuoc = (DonThuoc) args[0];
                        yield null;
                    }
                    default -> null;
                });

        final IKhoRepository tonKhoKhoLuuTruThanhVien2 = (IKhoRepository) Proxy.newProxyInstance(
                IKhoRepository.class.getClassLoader(),
                new Class<?>[]{IKhoRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findKhoTheoId" -> Optional.ofNullable(khoThanhVien2);
                    case "getDanhSachLoConTon" -> cacLoTheoPhanTu.getOrDefault((Integer) args[1], List.of());
                    case "saveTonKho" -> {
                        TonKho tk = (TonKho) args[0];
                        cacTonKhoDaLuu.add(tk);
                        yield tk;
                    }
                    case "savePhieuXuatKho" -> {
                        PhieuXuatKho pxk = (PhieuXuatKho) args[0];
                        if (pxk.getId() == null) {
                            pxk.setId(501);
                        }
                        daLuuPhieuXuatKho = pxk;
                        yield pxk;
                    }
                    default -> null;
                });

        DispenseDonThuocHandler handler() {
            return PhanQuyenTestFixture.gan(new DispenseDonThuocHandler(donThuocKhoLuuTruThanhVien2, tonKhoKhoLuuTruThanhVien2, fefoDichVuThanhVien, quanLyGiaoDichThanhVien, kiemToanThanhVien));
        }
    }

    private static final class TransactionFixture implements ITransactionBoundary {
        int cacLanGoiThanhVien;

        @Override
        public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
            cacLanGoiThanhVien++;
            return operation.get();
        }
    }

    private static final class AuditFixture implements IKiemToanWriteRepository {
        final List<HeThongKiemToanNhapLieu> docLapCacBanGhi = new ArrayList<>();

        @Override
        public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void recordDocLap(HeThongKiemToanNhapLieu entry) {
            docLapCacBanGhi.add(entry);
        }

        @Override
        public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {
            throw new UnsupportedOperationException();
        }
    }
}

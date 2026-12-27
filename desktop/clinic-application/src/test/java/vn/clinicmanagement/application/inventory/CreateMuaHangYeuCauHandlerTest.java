package vn.clinicmanagement.application.inventory;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.inventory.create.MuaHangYeuCauMatHangDauVao;

import vn.clinicmanagement.application.inventory.create.CreateMuaHangYeuCauBienNhan;
import vn.clinicmanagement.application.inventory.create.CreateMuaHangYeuCauCommand;
import vn.clinicmanagement.application.inventory.create.CreateMuaHangYeuCauHandler;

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
import vn.clinicmanagement.domain.common.enums.TrangThaiDonDatHang;
import vn.clinicmanagement.domain.inventory.ChiTietDonDatHang;
import vn.clinicmanagement.domain.inventory.DonDatHang;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.math.BigDecimal;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

class CreateMuaHangYeuCauHandlerTest {
    private static final UUID MA_PHIEN = UUID.fromString("a43eeb1d-7e98-4ceb-8b84-903a1fdab203");
    private static final UUID MA_LIEN_KET = UUID.fromString("0b8a0d60-0cc7-4fc8-9534-754f5f0e0017");

    @Test
    void createsPurchaseOrderForPharmacistAndAuditsIndependently() {
        assertPurchaseOrderCreated("PHARMACIST");
    }

    @Test
    void createsPurchaseOrderForAdmin() {
        assertPurchaseOrderCreated("ADMIN");
    }

    @Test
    void rejectsMissingSupplierEmptyItemsAndNegativeQuantityWithoutSaving() {
        Fixture duLieuKiemThu = new Fixture();
        List<CreateMuaHangYeuCauCommand> cacLenh = List.of(
                duLieuKiemThu.command("SYN-PO-001", 0, List.of(validItem()), "ADMIN"),
                duLieuKiemThu.command("SYN-PO-001", 5, List.of(), "ADMIN"),
                duLieuKiemThu.command("SYN-PO-001", 5,
                        List.of(new MuaHangYeuCauMatHangDauVao(12, new BigDecimal("-1"), new BigDecimal("2.50"))),
                        "ADMIN"));

        for (CreateMuaHangYeuCauCommand lenh : cacLenh) {
            KetQua<CreateMuaHangYeuCauBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);
            assertFailure(ketQua, "VALIDATION_ERROR", "Thông tin đơn đặt hàng không hợp lệ.");
        }

        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(0, duLieuKiemThu.luuCacLanGoi);
        assertNull(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void rejectsNullCommandAndInvalidItems() {
        Fixture duLieuKiemThu = new Fixture();
        assertFailure(duLieuKiemThu.handler().handle(null), "VALIDATION_ERROR",
                "Thông tin đơn đặt hàng không hợp lệ.");
        assertFailure(duLieuKiemThu.handler().handle(duLieuKiemThu.command(null, 5, List.of(validItem()), "ADMIN")),
                "VALIDATION_ERROR", "Thông tin đơn đặt hàng không hợp lệ.");
        assertFailure(duLieuKiemThu.handler().handle(duLieuKiemThu.command("SYN-PO-001", 5, null, "ADMIN")),
                "VALIDATION_ERROR", "Thông tin đơn đặt hàng không hợp lệ.");
        assertFailure(duLieuKiemThu.handler().handle(duLieuKiemThu.command(
                        "SYN-PO-001", 5, List.of(new MuaHangYeuCauMatHangDauVao(0, BigDecimal.ONE, BigDecimal.ONE)),
                        "ADMIN")),
                "VALIDATION_ERROR", "Thông tin đơn đặt hàng không hợp lệ.");
        assertFailure(duLieuKiemThu.handler().handle(duLieuKiemThu.command(
                        "SYN-PO-001", 5, List.of(new MuaHangYeuCauMatHangDauVao(12, BigDecimal.ONE, null)), "ADMIN")),
                "VALIDATION_ERROR", "Thông tin đơn đặt hàng không hợp lệ.");

        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(0, duLieuKiemThu.luuCacLanGoi);
        assertNull(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void deniesUnauthorizedRoleAndWritesForbiddenAuditIndependently() {
        Fixture duLieuKiemThu = new Fixture();

        KetQua<CreateMuaHangYeuCauBienNhan> ketQua =
                duLieuKiemThu.handler().handle(duLieuKiemThu.command("DOCTOR"));

        assertFailure(ketQua, "AUTH_ACCESS_DENIED",
                "Không được phép tạo đơn đặt hàng trong phiên hiện tại.");
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(0, duLieuKiemThu.luuCacLanGoi);
        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
        assertEquals(0, duLieuKiemThu.kiemToanThanhVien.inGiaoDichCacLanGhi);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maLyDo());
    }

    @Test
    void convenienceConstructorCreatesAuditActorFromAuthorizationContext() {
        CreateMuaHangYeuCauCommand lenh = new CreateMuaHangYeuCauCommand(
                "SYN-PO-001", 5, List.of(validItem()), context("ADMIN"));

        assertNotNull(lenh.nguCanhTacNhanKiemToan());
        assertEquals(17, lenh.nguCanhTacNhanKiemToan().idNhanVien());
        assertEquals("ADMIN", lenh.nguCanhTacNhanKiemToan().maVaiTro());
    }

    private static void assertPurchaseOrderCreated(String role) {
        Fixture duLieuKiemThu = new Fixture();

        KetQua<CreateMuaHangYeuCauBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command(role));

        assertTrue(ketQua.isSuccess());
        assertEquals(new CreateMuaHangYeuCauBienNhan(91, "SYN-PO-001", new BigDecimal("11.00")),
                ketQua.valueOrThrow());
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(1, duLieuKiemThu.luuCacLanGoi);
        assertEquals(5, duLieuKiemThu.daLuuThanhVien.getMaNhaCungCap());
        assertEquals("SYN-PO-001", duLieuKiemThu.daLuuThanhVien.getSoDonDatHang());
        assertEquals(TrangThaiDonDatHang.CHO_DUYET, duLieuKiemThu.daLuuThanhVien.getTrangThai());
        assertEquals(new BigDecimal("11.00"), duLieuKiemThu.daLuuThanhVien.getTongTien());
        assertEquals(2, duLieuKiemThu.daLuuThanhVien.getChiTiets().size());

        ChiTietDonDatHang dauTien = duLieuKiemThu.daLuuThanhVien.getChiTiets().get(0);
        assertEquals(12, dauTien.getMaItem());
        assertEquals(new BigDecimal("2"), dauTien.getSoLuongDat());
        assertEquals(new BigDecimal("2.50"), dauTien.getDonGia());
        ChiTietDonDatHang thuHai = duLieuKiemThu.daLuuThanhVien.getChiTiets().get(1);
        assertEquals(13, thuHai.getMaItem());
        assertEquals(new BigDecimal("3"), thuHai.getSoLuongDat());
        assertEquals(new BigDecimal("2"), thuHai.getDonGia());

        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
        assertEquals(0, duLieuKiemThu.kiemToanThanhVien.inGiaoDichCacLanGhi);
        assertEquals(KiemToanHanhDongMa.INV_RECEIPT_CREATED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.INVENTORY_RECEIPT, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.loaiTaiNguyen());
        assertEquals(91, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.ketQua());
    }

    private static MuaHangYeuCauMatHangDauVao validItem() {
        return new MuaHangYeuCauMatHangDauVao(12, new BigDecimal("2"), new BigDecimal("2.50"));
    }

    private static void assertFailure(KetQua<CreateMuaHangYeuCauBienNhan> result, String code, String message) {
        assertTrue(result.isFailure());
        assertEquals(code, result.getError().orElseThrow().ma());
        assertEquals(message, result.getError().orElseThrow().thongDiep());
    }

    private static PhanQuyenNguCanh context(String role) {
        return PhanQuyenTestFixture.nguCanh(17, 4, role, 3, 8, MA_PHIEN);
    }

    private static KiemToanTacNhanNguCanh actor(String role) {
        return new KiemToanTacNhanNguCanh(17, 4, role, 3, 8, "station-1", MA_LIEN_KET);
    }

    private static final class Fixture {
        final TransactionFixture quanLyGiaoDichThanhVien = new TransactionFixture();
        final AuditFixture kiemToanThanhVien = new AuditFixture();
        int luuCacLanGoi;
        DonDatHang daLuuThanhVien;
        final IKhoRepository tonKhoThanhVien = (IKhoRepository) Proxy.newProxyInstance(
                IKhoRepository.class.getClassLoader(),
                new Class<?>[]{IKhoRepository.class},
                (proxy, method, args) -> {
                    if ("saveYeuCauMuaHang".equals(method.getName())) {
                        luuCacLanGoi++;
                        daLuuThanhVien = (DonDatHang) args[0];
                        daLuuThanhVien.setId(91);
                        return daLuuThanhVien;
                    }
                    return null;
                });

        CreateMuaHangYeuCauHandler handler() {
            return PhanQuyenTestFixture.gan(new CreateMuaHangYeuCauHandler(tonKhoThanhVien, quanLyGiaoDichThanhVien, kiemToanThanhVien));
        }

        CreateMuaHangYeuCauCommand command(String role) {
            return command("SYN-PO-001", 5, List.of(
                    validItem(),
                    new MuaHangYeuCauMatHangDauVao(13, new BigDecimal("3"), new BigDecimal("2"))), role);
        }

        CreateMuaHangYeuCauCommand command(
                String orderNumber, int supplierId, List<MuaHangYeuCauMatHangDauVao> items, String role) {
            return new CreateMuaHangYeuCauCommand(
                    orderNumber, supplierId, items, context(role), actor(role));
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
        int docLapCacLanGhi;
        int inGiaoDichCacLanGhi;
        HeThongKiemToanNhapLieu banGhiThanhVien2;

        @Override
        public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu auditEntry) {
            inGiaoDichCacLanGhi++;
            banGhiThanhVien2 = auditEntry;
        }

        @Override
        public void recordDocLap(HeThongKiemToanNhapLieu auditEntry) {
            docLapCacLanGhi++;
            banGhiThanhVien2 = auditEntry;
        }

        @Override
        public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu auditEntry) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu auditEntry) {
            throw new UnsupportedOperationException();
        }
    }
}

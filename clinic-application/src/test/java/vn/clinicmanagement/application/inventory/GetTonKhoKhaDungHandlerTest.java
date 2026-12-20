package vn.clinicmanagement.application.inventory;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.inventory.dto.TonKhoKhaDungDTO;
import vn.clinicmanagement.application.inventory.dto.TonKhoLoDTO;

import vn.clinicmanagement.application.inventory.get.GetTonKhoKhaDungHandler;
import vn.clinicmanagement.application.inventory.get.GetTonKhoKhaDungQuery;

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
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.Kho;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GetTonKhoKhaDungHandlerTest {
    private static final int MA_KHO = 44;
    private static final int MA_MAT_HANG = 101;
    private static final int MA_NHAN_VIEN = 17;
    private static final int MA_VAI_TRO_THANH_VIEN = 4;
    private static final int MA_CO_SO = 3;
    private static final int MA_KHOA = 8;
    private static final UUID MA_PHIEN = UUID.fromString("a43eeb1d-7e98-4ceb-8b84-903a1fdab203");
    private static final UUID MA_LIEN_KET = UUID.fromString("0b8a0d60-0cc7-4fc8-9534-754f5f0e0017");

    @Test
    void allowsPharmacistDoctorAndAdminAndWritesCatalogAuditIndependently() {
        for (String maVaiTro : new String[]{"PHARMACIST", "DOCTOR", "ADMIN"}) {
            Fixture duLieuKiemThu = new Fixture(warehouse(), item(), List.of());

            KetQua<TonKhoKhaDungDTO> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(query(maVaiTro));

            assertTrue(ketQua.isSuccess(), maVaiTro);
            assertEquals(0, ketQua.valueOrThrow().cacLo().size());
            assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.size());
            assertSuccessAudit(duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.get(0));
        }
    }

    @Test
    void returnsSortedBatchesAndCountsOnlyPositiveUnexpiredStock() {
        LocalDate homNay = LocalDate.now();
        List<TonKho> batches = List.of(
                batch(1, "LOT-FUTURE", homNay.plusDays(5), "4"),
                batch(2, "LOT-EXPIRED", homNay.minusDays(1), "8"),
                batch(3, "LOT-TODAY", homNay, "2"),
                batch(4, "LOT-ZERO", homNay.plusDays(1), "0"),
                batch(5, "LOT-NO-EXPIRY", null, "3"));
        Fixture duLieuKiemThu = new Fixture(warehouse(), item(), batches);

        KetQua<TonKhoKhaDungDTO> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(query("PHARMACIST"));

        assertTrue(ketQua.isSuccess());
        TonKhoKhaDungDTO dto = ketQua.valueOrThrow();
        assertEquals(MA_KHO, dto.idKho());
        assertEquals(MA_MAT_HANG, dto.idMatHang());
        assertEquals("SYN-MED-101", dto.maMatHang());
        assertEquals("Synthetic medicine", dto.tenMatHang());
        assertEquals(new BigDecimal("9"), dto.tongTonKhaDung());
        assertEquals(List.of("LOT-EXPIRED", "LOT-TODAY", "LOT-ZERO", "LOT-FUTURE", "LOT-NO-EXPIRY"),
                dto.cacLo().stream().map(TonKhoLoDTO::soLo).toList());
        assertTrue(dto.cacLo().get(0).hetHan());
        assertFalse(dto.cacLo().get(1).hetHan());
        assertFalse(dto.cacLo().get(4).hetHan());
        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.size());
        assertSuccessAudit(duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.get(0));
    }

    @Test
    void returnsEmptyBatchesAndZeroAvailabilityWhenRepositoryHasNoStock() {
        Fixture duLieuKiemThu = new Fixture(warehouse(), item(), List.of());

        KetQua<TonKhoKhaDungDTO> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(query("DOCTOR"));

        assertTrue(ketQua.isSuccess());
        assertTrue(ketQua.valueOrThrow().cacLo().isEmpty());
        assertEquals(BigDecimal.ZERO, ketQua.valueOrThrow().tongTonKhaDung());
    }

    @Test
    void rejectsInvalidIdsBeforeAuthorizationOrRepositoryAccess() {
        for (int[] ids : new int[][]{{0, MA_MAT_HANG}, {-1, MA_MAT_HANG}, {MA_KHO, 0}, {MA_KHO, -1}}) {
            Fixture duLieuKiemThu = new Fixture(warehouse(), item(), List.of());

            KetQua<TonKhoKhaDungDTO> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(
                    new GetTonKhoKhaDungQuery(ids[0], ids[1], context("DOCTOR"), actor("DOCTOR")));

            assertFailure(ketQua, "VALIDATION_ERROR", "Thông tin tra cứu kho hoặc mặt hàng không hợp lệ.");
            assertEquals(0, duLieuKiemThu.khoCacLanDoc);
            assertEquals(0, duLieuKiemThu.phanTuCacLanDoc);
            assertTrue(duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.isEmpty());
        }
    }

    @Test
    void returnsNotFoundWhenWarehouseDoesNotExist() {
        Fixture duLieuKiemThu = new Fixture(null, item(), List.of());

        KetQua<TonKhoKhaDungDTO> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(query("PHARMACIST"));

        assertFailure(ketQua, "AUTH_ACCESS_DENIED", "Không có quyền tra cứu tồn kho trong phiên hiện tại.");
        assertEquals(1, duLieuKiemThu.khoCacLanDoc);
        assertEquals(0, duLieuKiemThu.phanTuCacLanDoc);
        assertEquals(1,duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.size());
    }

    @Test
    void returnsNotFoundWhenItemDoesNotExist() {
        Fixture duLieuKiemThu = new Fixture(warehouse(), null, List.of());

        KetQua<TonKhoKhaDungDTO> ketQua = duLieuKiemThu.boXuLyThanhVien.handle(query("PHARMACIST"));

        assertFailure(ketQua, "NOT_FOUND", "Không tìm thấy mặt hàng.");
        assertEquals(2, duLieuKiemThu.khoCacLanDoc);
        assertEquals(1, duLieuKiemThu.phanTuCacLanDoc);
        assertEquals(0, duLieuKiemThu.loCacLanDoc);
        assertTrue(duLieuKiemThu.kiemToanThanhVien.docLapCacBanGhi.isEmpty());
    }

    @Test
    void deniesUnauthorizedRoleAndUnauthenticatedCallerWithForbiddenAudit() {
        Fixture tiepDon = new Fixture(warehouse(), item(), List.of());
        KetQua<TonKhoKhaDungDTO> ketQuaTiepDon = tiepDon.boXuLyThanhVien.handle(query("RECEPTIONIST"));

        assertFailure(ketQuaTiepDon, "AUTH_ACCESS_DENIED",
                "Không có quyền tra cứu tồn kho trong phiên hiện tại.");
        assertEquals(0, tiepDon.khoCacLanDoc);
        assertDeniedAudit(tiepDon.kiemToanThanhVien.docLapCacBanGhi.get(0));

        Fixture chuaXacThuc = new Fixture(warehouse(), item(), List.of());
        KetQua<TonKhoKhaDungDTO> ketQuaChuaXacThuc = chuaXacThuc.boXuLyThanhVien.handle(
                new GetTonKhoKhaDungQuery(MA_KHO, MA_MAT_HANG, null, null));

        assertFailure(ketQuaChuaXacThuc, "AUTH_ACCESS_DENIED",
                "Không có quyền tra cứu tồn kho trong phiên hiện tại.");
        assertEquals(0, chuaXacThuc.khoCacLanDoc);
        assertDeniedAudit(chuaXacThuc.kiemToanThanhVien.docLapCacBanGhi.get(0));
    }

    @Test
    void convenienceConstructorCreatesAuditActorFromValidAuthorizationContext() {
        GetTonKhoKhaDungQuery truyVan =
                new GetTonKhoKhaDungQuery(MA_KHO, MA_MAT_HANG, context("PHARMACIST"));

        assertNotNull(truyVan.nguCanhTacNhanKiemToan());
        assertEquals(MA_NHAN_VIEN, truyVan.nguCanhTacNhanKiemToan().idNhanVien());
        assertEquals("PHARMACIST", truyVan.nguCanhTacNhanKiemToan().maVaiTro());
        assertNotNull(truyVan.nguCanhTacNhanKiemToan().maTuongQuan());
    }

    private static GetTonKhoKhaDungQuery query(String roleCode) {
        return new GetTonKhoKhaDungQuery(MA_KHO, MA_MAT_HANG, context(roleCode), actor(roleCode));
    }

    private static PhanQuyenNguCanh context(String roleCode) {
        return PhanQuyenTestFixture.nguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA, MA_PHIEN);
    }

    private static KiemToanTacNhanNguCanh actor(String roleCode) {
        return new KiemToanTacNhanNguCanh(
                MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA, "station-1", MA_LIEN_KET);
    }

    private static Kho warehouse() {
        Kho k=new Kho(); k.setId(MA_KHO); k.setMaCoSo(MA_CO_SO);
        k.setTrangThai(vn.clinicmanagement.domain.common.enums.TrangThaiKho.HOAT_DONG); return k;
    }

    private static MatHang item() {
        MatHang matHang = new MatHang();
        matHang.setMaItem("SYN-MED-101");
        matHang.setTenItem("Synthetic medicine");
        return matHang;
    }

    private static TonKho batch(int id, String lot, LocalDate expiryDate, String quantity) {
        TonKho lo = new TonKho();
        lo.setId(id);
        lo.setSoLo(lot);
        lo.setHanSuDung(expiryDate);
        lo.setSoLuongTon(new BigDecimal(quantity));
        lo.setGiaNhap(new BigDecimal("10.00"));
        lo.setGiaBan(new BigDecimal("12.00"));
        return lo;
    }

    private static void assertSuccessAudit(HeThongKiemToanNhapLieu entry) {
        assertNotNull(entry);
        assertEquals(KiemToanHanhDongMa.CATALOG_VIEW, entry.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.ITEM, entry.loaiTaiNguyen());
        assertEquals(MA_MAT_HANG, entry.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, entry.ketQua());
        assertNull(entry.maLyDo());
        assertEquals(MA_LIEN_KET, entry.maTuongQuan());
    }

    private static void assertDeniedAudit(HeThongKiemToanNhapLieu entry) {
        assertNotNull(entry);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, entry.maHanhDong());
        assertNull(entry.loaiTaiNguyen());
        assertNull(entry.idTaiNguyen());
        assertEquals(KiemToanKetQua.DENIED, entry.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, entry.maLyDo());
    }

    private static void assertFailure(KetQua<?> result, String code, String message) {
        assertFalse(result.isSuccess());
        assertEquals(code, result.getError().orElseThrow().ma());
        assertEquals(message, result.getError().orElseThrow().thongDiep());
    }

    @FunctionalInterface
    private interface Invocation {
        Object invoke(String method, Object[] args);
    }

    private static <T> T proxy(Class<T> type, Invocation invocation) {
        Object theHien = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "toString" -> type.getSimpleName() + " synthetic test proxy";
                    default -> null;
                };
            }
            return invocation.invoke(method.getName(), args);
        });
        return type.cast(theHien);
    }

    private static final class Fixture {
        final GetTonKhoKhaDungHandler boXuLyThanhVien;
        final AuditFixture kiemToanThanhVien = new AuditFixture();
        final Kho khoThanhVien2;
        final MatHang phanTuThanhVien;
        final List<TonKho> cacLoThanhVien;
        int khoCacLanDoc;
        int phanTuCacLanDoc;
        int loCacLanDoc;

        Fixture(Kho warehouse, MatHang item, List<TonKho> batches) {
            this.khoThanhVien2 = warehouse;
            this.phanTuThanhVien = item;
            this.cacLoThanhVien = batches;
            IKhoRepository khoLuuTru = proxy(IKhoRepository.class, (method, args) -> switch (method) {
                case "findKhoTheoId" -> {
                    khoCacLanDoc++;
                    yield Optional.ofNullable(this.khoThanhVien2);
                }
                case "findMatHangTheoId" -> {
                    phanTuCacLanDoc++;
                    yield Optional.ofNullable(this.phanTuThanhVien);
                }
                case "getDanhSachLoConTon" -> {
                    loCacLanDoc++;
                    yield this.cacLoThanhVien;
                }
                default -> null;
            });
            boXuLyThanhVien = PhanQuyenTestFixture.gan(new GetTonKhoKhaDungHandler(khoLuuTru, kiemToanThanhVien));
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

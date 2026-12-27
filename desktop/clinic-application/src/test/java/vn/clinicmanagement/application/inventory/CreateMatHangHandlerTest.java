package vn.clinicmanagement.application.inventory;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import vn.clinicmanagement.application.inventory.create.CreateMatHangBienNhan;
import vn.clinicmanagement.application.inventory.create.CreateMatHangCommand;
import vn.clinicmanagement.application.inventory.create.CreateMatHangHandler;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.*;

class CreateMatHangHandlerTest {
    private static final UUID MA_PHIEN = UUID.fromString("a43eeb1d-7e98-4ceb-8b84-903a1fdab203");
    private static final UUID MA_LIEN_KET = UUID.fromString("0b8a0d60-0cc7-4fc8-9534-754f5f0e0017");

    @Test
    void createsItemForAdminAndAuditsIndependently() {
        assertItemCreated("ADMIN");
    }

    @Test
    void createsItemForPharmacistAndMapsAllFields() {
        assertItemCreated("PHARMACIST");
    }

    @Test
    void rejectsNullOrBlankRequiredFieldsBeforeRepositoryOrTransaction() {
        Fixture duLieuKiemThu = new Fixture();
        CreateMatHangCommand[] cacLenh = {
                null,
                duLieuKiemThu.command(null, "Synthetic item", "EA", "ADMIN"),
                duLieuKiemThu.command("   ", "Synthetic item", "EA", "ADMIN"),
                duLieuKiemThu.command("SYN-ITEM", null, "EA", "ADMIN"),
                duLieuKiemThu.command("SYN-ITEM", "  ", "EA", "ADMIN"),
                duLieuKiemThu.command("SYN-ITEM", "Synthetic item", null, "ADMIN"),
                duLieuKiemThu.command("SYN-ITEM", "Synthetic item", " ", "ADMIN")
        };

        for (CreateMatHangCommand lenh : cacLenh) {
            KetQua<CreateMatHangBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);
            assertFailure(ketQua, "VALIDATION_ERROR", "Thông tin danh mục không hợp lệ.");
        }

        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(0, duLieuKiemThu.maCacLanTraCuu);
        assertNull(duLieuKiemThu.daLuuThanhVien);
        assertNull(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void rejectsDuplicateItemCodeWithoutSaving() {
        Fixture duLieuKiemThu = new Fixture();
        duLieuKiemThu.hienCoPhanTu = new MatHang();

        KetQua<CreateMatHangBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command());

        assertFailure(ketQua, "DUPLICATE_CODE", "Mã hàng đã tồn tại trên hệ thống.");
        assertEquals("SYN-ITEM", duLieuKiemThu.maDaTraCuu);
        assertEquals(1, duLieuKiemThu.maCacLanTraCuu);
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertNull(duLieuKiemThu.daLuuThanhVien);
        assertNull(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void deniesDoctorAndReceptionistAndWritesForbiddenAudit() {
        for (String vaiTro : new String[]{"DOCTOR", "RECEPTIONIST"}) {
            Fixture duLieuKiemThu = new Fixture();

            KetQua<CreateMatHangBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command(vaiTro));

            assertFailure(ketQua, "AUTHORIZATION_DENIED",
                    "Không được phép tạo danh mục hàng hóa trong phiên hiện tại.");
            assertEquals(0, duLieuKiemThu.maCacLanTraCuu);
            assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
            assertNull(duLieuKiemThu.daLuuThanhVien);
            assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
            assertEquals(KiemToanKetQua.DENIED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.ketQua());
            assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maLyDo());
        }
    }

    private static void assertItemCreated(String role) {
        Fixture duLieuKiemThu = new Fixture();

        KetQua<CreateMatHangBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command(role));

        assertTrue(ketQua.isSuccess());
        assertEquals(new CreateMatHangBienNhan(91, "SYN-ITEM", "Synthetic item"), ketQua.valueOrThrow());
        assertEquals("SYN-ITEM", duLieuKiemThu.daLuuThanhVien.getMaItem());
        assertEquals("Synthetic item", duLieuKiemThu.daLuuThanhVien.getTenItem());
        assertEquals(LoaiMatHang.THUOC, duLieuKiemThu.daLuuThanhVien.getLoaiItem());
        assertEquals("Synthetic ingredient", duLieuKiemThu.daLuuThanhVien.getHoatChat());
        assertEquals("10 mg", duLieuKiemThu.daLuuThanhVien.getHamLuong());
        assertEquals("EA", duLieuKiemThu.daLuuThanhVien.getDonViCoBan());
        assertEquals("Box of 10", duLieuKiemThu.daLuuThanhVien.getQuyCachDongGoi());
        assertEquals(new BigDecimal("2.50"), duLieuKiemThu.daLuuThanhVien.getGiaNhapMacDinh());
        assertEquals(new BigDecimal("3.75"), duLieuKiemThu.daLuuThanhVien.getGiaBanMacDinh());
        assertEquals(new BigDecimal("2"), duLieuKiemThu.daLuuThanhVien.getTonToiThieu());
        assertEquals(new BigDecimal("200"), duLieuKiemThu.daLuuThanhVien.getTonToiDa());
        assertEquals("Tablet", duLieuKiemThu.daLuuThanhVien.getDangBaoChe());
        assertEquals("Synthetic country", duLieuKiemThu.daLuuThanhVien.getNuocSanXuat());
        assertEquals("Synthetic manufacturer", duLieuKiemThu.daLuuThanhVien.getHangSanXuat());
        assertEquals("REG-SYN-01", duLieuKiemThu.daLuuThanhVien.getSoDangKy());
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(1, duLieuKiemThu.maCacLanTraCuu);
        assertEquals(KiemToanHanhDongMa.INV_ITEM_CREATED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.ITEM, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.loaiTaiNguyen());
        assertEquals(91, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.ketQua());
        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
        assertEquals(0, duLieuKiemThu.kiemToanThanhVien.inGiaoDichCacLanGhi);
    }

    private static void assertFailure(KetQua<CreateMatHangBienNhan> result, String code, String message) {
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
        final AuditFixture kiemToanThanhVien = new AuditFixture(quanLyGiaoDichThanhVien);
        int maCacLanTraCuu;
        String maDaTraCuu;
        MatHang hienCoPhanTu;
        MatHang daLuuThanhVien;
        final IKhoRepository tonKhoThanhVien = (IKhoRepository) Proxy.newProxyInstance(
                IKhoRepository.class.getClassLoader(), new Class<?>[]{IKhoRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findMatHangTheoMa" -> {
                        maCacLanTraCuu++;
                        maDaTraCuu = (String) args[0];
                        yield Optional.ofNullable(hienCoPhanTu);
                    }
                    case "saveMatHang" -> {
                        daLuuThanhVien = (MatHang) args[0];
                        daLuuThanhVien.setId(91);
                        yield daLuuThanhVien;
                    }
                    default -> null;
                });

        CreateMatHangHandler handler() {
            return PhanQuyenTestFixture.gan(new CreateMatHangHandler(tonKhoThanhVien, quanLyGiaoDichThanhVien, kiemToanThanhVien));
        }

        CreateMatHangCommand command() {
            return command("ADMIN");
        }

        CreateMatHangCommand command(String role) {
            return command("SYN-ITEM", "Synthetic item", "EA", role);
        }

        CreateMatHangCommand command(String code, String name, String unit, String role) {
            return new CreateMatHangCommand(code, name, LoaiMatHang.THUOC, "Synthetic ingredient", "10 mg", unit,
                    "Box of 10", new BigDecimal("2.50"), new BigDecimal("3.75"), new BigDecimal("2"),
                    new BigDecimal("200"), "Tablet", "Synthetic country", "Synthetic manufacturer",
                    "REG-SYN-01", context(role), actor(role));
        }
    }

    private static final class TransactionFixture implements ITransactionBoundary {
        boolean hienTaiThanhVien2;
        int cacLanGoiThanhVien;

        @Override
        public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
            cacLanGoiThanhVien++;
            hienTaiThanhVien2 = true;
            try {
                return operation.get();
            } finally {
                hienTaiThanhVien2 = false;
            }
        }
    }

    private static final class AuditFixture implements IKiemToanWriteRepository {
        private final TransactionFixture quanLyGiaoDichThanhVien;
        int docLapCacLanGhi;
        int inGiaoDichCacLanGhi;
        HeThongKiemToanNhapLieu banGhiThanhVien2;

        AuditFixture(TransactionFixture transactions) {
            this.quanLyGiaoDichThanhVien = transactions;
        }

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

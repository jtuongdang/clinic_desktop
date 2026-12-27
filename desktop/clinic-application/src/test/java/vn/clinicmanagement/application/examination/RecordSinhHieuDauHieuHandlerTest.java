package vn.clinicmanagement.application.examination;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.examination.record.RecordSinhHieuDauHieuBienNhan;
import vn.clinicmanagement.application.examination.record.RecordSinhHieuDauHieuCommand;
import vn.clinicmanagement.application.examination.record.RecordSinhHieuDauHieuHandler;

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
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.examination.SinhHieu;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.*;

class RecordSinhHieuDauHieuHandlerTest {
    private static final int MA_LUOT_KHAM = 73;
    private static final int MA_NHAN_VIEN = 17;
    private static final int MA_VAI_TRO_THANH_VIEN = 4;
    private static final int MA_CO_SO = 3;
    private static final int MA_KHOA = 8;
    private static final UUID MA_PHIEN = UUID.fromString("a43eeb1d-7e98-4ceb-8b84-903a1fdab203");
    private static final UUID MA_LIEN_KET = UUID.fromString("0b8a0d60-0cc7-4fc8-9534-754f5f0e0017");

    @Test
    void adminCanRecordVitalSigns() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.DANG_KHAM);
        assertTrue(duLieuKiemThu.handler().handle(duLieuKiemThu.command("ADMIN")).isSuccess());
        assertNotNull(duLieuKiemThu.daCapNhat);
    }

    @Test
    void recordsVitalSignsCalculatesBmiAndAuditsWithinTransaction() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.DANG_KHAM);
        duLieuKiemThu.luotKhamThanhVien.setSinhHieus(null);

        KetQua<RecordSinhHieuDauHieuBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("DOCTOR"));

        assertTrue(ketQua.isSuccess());
        RecordSinhHieuDauHieuBienNhan phieuThu = ketQua.valueOrThrow();
        assertEquals(MA_LUOT_KHAM, phieuThu.idLuotKham());
        assertEquals(new BigDecimal("22.86"), phieuThu.bmi());
        assertNotNull(phieuThu.thoiDiemGhiNhan());
        assertSame(duLieuKiemThu.luotKhamThanhVien, duLieuKiemThu.daCapNhat);
        assertEquals(1, duLieuKiemThu.luotKhamThanhVien.getSinhHieus().size());
        SinhHieu recorded = duLieuKiemThu.luotKhamThanhVien.getSinhHieus().get(0);
        assertEquals(MA_LUOT_KHAM, recorded.getMaLuotKham());
        assertEquals(72, recorded.getMach());
        assertEquals(new BigDecimal("37.0"), recorded.getNhietDo());
        assertEquals(120, recorded.getHuyetApTamThu());
        assertEquals(80, recorded.getHuyetApTamTruong());
        assertEquals(16, recorded.getNhipTho());
        assertEquals(new BigDecimal("70.00"), recorded.getCanNang());
        assertEquals(new BigDecimal("175.0"), recorded.getChieuCao());
        assertEquals(new BigDecimal("22.86"), recorded.getBmi());
        assertEquals(new BigDecimal("98.0"), recorded.getSpo2());
        assertSame(duLieuKiemThu.luotKhamThanhVien, recorded.getLuotKham());
        assertEquals(1, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
        assertEquals(1, duLieuKiemThu.khoLuuTruCacLanDoc);
        assertTrue(duLieuKiemThu.kiemToanThanhVien.inGiaoDich);
        assertSuccessAudit(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void recordsWithoutWeightOrHeightWithNullBmi() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.CHO_KHAM);
        RecordSinhHieuDauHieuCommand lenh = new RecordSinhHieuDauHieuCommand(
                MA_LUOT_KHAM, 72, null, null, null, null, null, null, null, context("RECEPTIONIST"));

        KetQua<RecordSinhHieuDauHieuBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);

        assertTrue(ketQua.isSuccess());
        assertNull(ketQua.valueOrThrow().bmi());
        assertNull(duLieuKiemThu.luotKhamThanhVien.getSinhHieus().get(0).getBmi());
        assertEquals(KiemToanHanhDongMa.EMR_UPDATED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
    }

    @Test
    void rejectsVisitThatDoesNotExist() {
        Fixture duLieuKiemThu = new Fixture(null);

        KetQua<RecordSinhHieuDauHieuBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("DOCTOR"));

        assertFailure(ketQua, "NOT_FOUND", "Không tìm thấy lượt khám.");
        assertNull(duLieuKiemThu.daCapNhat);
        assertNull(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void rejectsEachPhysiologicalValueOutsideItsInclusiveRange() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.DANG_KHAM);
        RecordSinhHieuDauHieuCommand[] khongHopLeCacLenh = {
                command(19, decimal("37.0"), 120, 80, 16, decimal("70"), decimal("175"), decimal("98")),
                command(72, decimal("29.9"), 120, 80, 16, decimal("70"), decimal("175"), decimal("98")),
                command(72, decimal("37.0"), 39, 80, 16, decimal("70"), decimal("175"), decimal("98")),
                command(72, decimal("37.0"), 120, 19, 16, decimal("70"), decimal("175"), decimal("98")),
                command(72, decimal("37.0"), 120, 80, 4, decimal("70"), decimal("175"), decimal("98")),
                command(72, decimal("37.0"), 120, 80, 16, decimal("0.4"), decimal("175"), decimal("98")),
                command(72, decimal("37.0"), 120, 80, 16, decimal("70"), decimal("19.9"), decimal("98")),
                command(72, decimal("37.0"), 120, 80, 16, decimal("70"), decimal("175"), decimal("49.9")),
                command(301, decimal("37.0"), 120, 80, 16, decimal("70"), decimal("175"), decimal("98")),
                command(72, decimal("45.1"), 120, 80, 16, decimal("70"), decimal("175"), decimal("98")),
                command(72, decimal("37.0"), 301, 80, 16, decimal("70"), decimal("175"), decimal("98")),
                command(72, decimal("37.0"), 120, 201, 16, decimal("70"), decimal("175"), decimal("98")),
                command(72, decimal("37.0"), 120, 80, 101, decimal("70"), decimal("175"), decimal("98")),
                command(72, decimal("37.0"), 120, 80, 16, decimal("500.1"), decimal("175"), decimal("98")),
                command(72, decimal("37.0"), 120, 80, 16, decimal("70"), decimal("300.1"), decimal("98")),
                command(72, decimal("37.0"), 120, 80, 16, decimal("70"), decimal("175"), decimal("100.1"))
        };

        for (RecordSinhHieuDauHieuCommand lenh : khongHopLeCacLenh) {
            KetQua<RecordSinhHieuDauHieuBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);

            assertFailure(ketQua, "VALIDATION_ERROR",
                    "Chỉ số sinh hiệu không nằm trong giới hạn sinh lý hợp lệ.");
        }

        assertEquals(0, duLieuKiemThu.khoLuuTruCacLanDoc);
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
    }

    @Test
    void rejectsInvalidVisitId() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.DANG_KHAM);
        RecordSinhHieuDauHieuCommand lenh = new RecordSinhHieuDauHieuCommand(0, context("DOCTOR"));

        KetQua<RecordSinhHieuDauHieuBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);

        assertFailure(ketQua, "VALIDATION_ERROR", "Mã lượt khám không hợp lệ.");
        assertEquals(0, duLieuKiemThu.khoLuuTruCacLanDoc);
        assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
    }

    @Test
    void rejectsWhenEmrIsLocked() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.DANG_KHAM);
        duLieuKiemThu.luotKhamThanhVien.lockEmr("synthetic-signature", MA_NHAN_VIEN);

        KetQua<RecordSinhHieuDauHieuBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("DOCTOR"));

        assertFailure(ketQua, "EMR_LOCKED", "Hồ sơ bệnh án đã bị khóa không thể ghi thêm sinh hiệu.");
        assertNull(duLieuKiemThu.daCapNhat);
        assertNull(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void rejectsWhenVisitIsCancelled() {
        Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.DA_HUY);

        KetQua<RecordSinhHieuDauHieuBienNhan> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.command("DOCTOR"));

        assertFailure(ketQua, "INVALID_STATE", "Lượt khám đã bị hủy.");
        assertNull(duLieuKiemThu.daCapNhat);
        assertNull(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2);
    }

    @Test
    void deniesUnauthorizedRoleAndInvalidSessionWithForbiddenAudit() {
        for (PhanQuyenNguCanh nguCanh : new PhanQuyenNguCanh[]{
                context("NURSE"),
                PhanQuyenTestFixture.nguCanh(MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, "DOCTOR", MA_CO_SO, MA_KHOA, null)
        }) {
            Fixture duLieuKiemThu = new Fixture(TrangThaiLuotKham.DANG_KHAM);
            RecordSinhHieuDauHieuCommand lenh = new RecordSinhHieuDauHieuCommand(
                    MA_LUOT_KHAM, 72, decimal("37.0"), 120, 80, 16, decimal("70"), decimal("175"),
                    decimal("98"), nguCanh, actor("DOCTOR"));

            KetQua<RecordSinhHieuDauHieuBienNhan> ketQua = duLieuKiemThu.handler().handle(lenh);

            assertTrue(ketQua.isFailure());
            assertEquals("AUTHORIZATION_DENIED", ketQua.getError().orElseThrow().ma());
            assertEquals(0, duLieuKiemThu.khoLuuTruCacLanDoc);
            assertEquals(0, duLieuKiemThu.quanLyGiaoDichThanhVien.cacLanGoiThanhVien);
            assertNull(duLieuKiemThu.daCapNhat);
            assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
            assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
            assertEquals(KiemToanKetQua.DENIED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.ketQua());
            assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maLyDo());
        }
    }

    private static RecordSinhHieuDauHieuCommand command(
            Integer pulse, BigDecimal temperature, Integer systolic, Integer diastolic, Integer respiration,
            BigDecimal weight, BigDecimal height, BigDecimal spo2) {
        return new RecordSinhHieuDauHieuCommand(MA_LUOT_KHAM, pulse, temperature, systolic, diastolic, respiration,
                weight, height, spo2, context("DOCTOR"));
    }

    private static BigDecimal decimal(String value) {
        return new BigDecimal(value);
    }

    private static void assertFailure(KetQua<RecordSinhHieuDauHieuBienNhan> result, String code, String message) {
        assertTrue(result.isFailure());
        assertEquals(code, result.getError().orElseThrow().ma());
        assertEquals(message, result.getError().orElseThrow().thongDiep());
    }

    private static void assertSuccessAudit(HeThongKiemToanNhapLieu entry) {
        assertEquals(KiemToanHanhDongMa.EMR_UPDATED, entry.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.VISIT, entry.loaiTaiNguyen());
        assertEquals(MA_LUOT_KHAM, entry.idTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, entry.ketQua());
        assertEquals(MA_LIEN_KET, entry.maTuongQuan());
    }

    private static PhanQuyenNguCanh context(String roleCode) {
        return PhanQuyenTestFixture.nguCanh(MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA, MA_PHIEN);
    }

    private static KiemToanTacNhanNguCanh actor(String roleCode) {
        return new KiemToanTacNhanNguCanh(MA_NHAN_VIEN, MA_VAI_TRO_THANH_VIEN, roleCode, MA_CO_SO, MA_KHOA, "station-1",
                MA_LIEN_KET);
    }

    private static final class Fixture {
        final LuotKham luotKhamThanhVien;
        int khoLuuTruCacLanDoc;
        LuotKham daCapNhat;
        final TransactionFixture quanLyGiaoDichThanhVien = new TransactionFixture();
        final AuditFixture kiemToanThanhVien = new AuditFixture(quanLyGiaoDichThanhVien);
        final ILuotKhamRepository cacLuotKhamThanhVien;

        Fixture(TrangThaiLuotKham state) {
            if (state == null) {
                luotKhamThanhVien = null;
            } else {
                luotKhamThanhVien = new LuotKham();
        luotKhamThanhVien.setMaCoSo(MA_CO_SO);
        luotKhamThanhVien.setMaKhoa(MA_KHOA);
                luotKhamThanhVien.setId(MA_LUOT_KHAM);
                luotKhamThanhVien.setTrangThai(state);
            }
            cacLuotKhamThanhVien = (ILuotKhamRepository) Proxy.newProxyInstance(
                    ILuotKhamRepository.class.getClassLoader(), new Class<?>[]{ILuotKhamRepository.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "findTheoId" -> {
                            khoLuuTruCacLanDoc++;
                            yield Optional.ofNullable(luotKhamThanhVien);
                        }
                        case "capNhat" -> {
                            daCapNhat = (LuotKham) args[0];
                            yield null;
                        }
                        default -> null;
                    });
        }

        RecordSinhHieuDauHieuHandler handler() {
            return PhanQuyenTestFixture.gan(new RecordSinhHieuDauHieuHandler(cacLuotKhamThanhVien, quanLyGiaoDichThanhVien, kiemToanThanhVien));
        }

        RecordSinhHieuDauHieuCommand command(String roleCode) {
            return new RecordSinhHieuDauHieuCommand(
                    MA_LUOT_KHAM, 72, decimal("37.0"), 120, 80, 16, decimal("70.00"),
                    decimal("175.0"), decimal("98.0"), context(roleCode), actor(roleCode));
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
        boolean inGiaoDich;
        int docLapCacLanGhi;
        HeThongKiemToanNhapLieu banGhiThanhVien2;

        AuditFixture(TransactionFixture transactions) {
            this.quanLyGiaoDichThanhVien = transactions;
        }

        @Override
        public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu auditEntry) {
            inGiaoDich = quanLyGiaoDichThanhVien.hienTaiThanhVien2;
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

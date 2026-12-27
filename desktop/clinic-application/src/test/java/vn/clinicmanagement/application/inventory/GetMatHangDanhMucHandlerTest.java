package vn.clinicmanagement.application.inventory;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.inventory.dto.MatHangTongHopDTO;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;

import vn.clinicmanagement.application.inventory.get.GetMatHangDanhMucHandler;
import vn.clinicmanagement.application.inventory.get.GetMatHangDanhMucQuery;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.*;

class GetMatHangDanhMucHandlerTest {
    private static final UUID MA_PHIEN = UUID.fromString("a43eeb1d-7e98-4ceb-8b84-903a1fdab203");
    private static final UUID MA_LIEN_KET = UUID.fromString("0b8a0d60-0cc7-4fc8-9534-754f5f0e0017");

    @Test
    void allowsCatalogSearchForEveryApprovedRoleAndAuditsIndependently() {
        for (String vaiTro : new String[]{"DOCTOR", "PHARMACIST", "ADMIN", "RECEPTIONIST"}) {
            Fixture duLieuKiemThu = new Fixture(List.of(item(12, "SYN-12", true)));

            KetQua<List<MatHangTongHopDTO>> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.query(vaiTro));

            assertTrue(ketQua.isSuccess());
            assertEquals(List.of(summary(12, "SYN-12", true)), ketQua.valueOrThrow());
            assertEquals("Synthetic query", duLieuKiemThu.tuKhoaThanhVien);
            assertEquals(Boolean.TRUE, duLieuKiemThu.hoatDongDuyNhat);
            assertEquals(1, duLieuKiemThu.timKiemCacLanGoi);
            assertEquals(KiemToanHanhDongMa.CATALOG_VIEW, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
            assertNull(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.loaiTaiNguyen());
            assertNull(duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.idTaiNguyen());
            assertEquals(KiemToanKetQua.SUCCESS, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.ketQua());
            assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
        }
    }

    @Test
    void returnsEmptyListAndPassesThroughNullSearchFilters() {
        Fixture duLieuKiemThu = new Fixture(List.of());

        KetQua<List<MatHangTongHopDTO>> ketQua = duLieuKiemThu.handler().handle(
                new GetMatHangDanhMucQuery(null, null, context("PHARMACIST"), actor("PHARMACIST")));

        assertTrue(ketQua.isSuccess());
        assertTrue(ketQua.valueOrThrow().isEmpty());
        assertNull(duLieuKiemThu.tuKhoaThanhVien);
        assertNull(duLieuKiemThu.hoatDongDuyNhat);
        assertEquals(1, duLieuKiemThu.timKiemCacLanGoi);
        assertEquals(KiemToanHanhDongMa.CATALOG_VIEW, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
    }

    @Test
    void deniesInvalidRoleWithoutSearchingAndWritesForbiddenAudit() {
        Fixture duLieuKiemThu = new Fixture(List.of(item(12, "SYN-12", true)));

        KetQua<List<MatHangTongHopDTO>> ketQua = duLieuKiemThu.handler().handle(duLieuKiemThu.query("BILLING"));

        assertTrue(ketQua.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getError().orElseThrow().ma());
        assertEquals(0, duLieuKiemThu.timKiemCacLanGoi);
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maHanhDong());
        assertEquals(KiemToanKetQua.DENIED, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.ketQua());
        assertEquals(KiemToanLyDoMa.AUTH_FORBIDDEN, duLieuKiemThu.kiemToanThanhVien.banGhiThanhVien2.maLyDo());
        assertEquals(1, duLieuKiemThu.kiemToanThanhVien.docLapCacLanGhi);
    }

    private static MatHang item(int id, String code, boolean active) {
        MatHang matHang = new MatHang();
        matHang.setId(id);
        matHang.setMaItem(code);
        matHang.setTenItem("Synthetic item " + id);
        matHang.setLoaiItem(LoaiMatHang.VAT_TU);
        matHang.setHoatChat("Synthetic substance");
        matHang.setHamLuong("20 mg");
        matHang.setDonViCoBan("EA");
        matHang.setGiaBanMacDinh(new BigDecimal("5.25"));
        matHang.setHoatDong(active);
        return matHang;
    }

    private static MatHangTongHopDTO summary(int id, String code, boolean active) {
        return new MatHangTongHopDTO(id, code, "Synthetic item " + id, LoaiMatHang.VAT_TU, "Synthetic substance",
                "20 mg", "EA", new BigDecimal("5.25"), active);
    }

    private static PhanQuyenNguCanh context(String role) {
        return PhanQuyenTestFixture.nguCanh(17, 4, role, 3, 8, MA_PHIEN);
    }

    private static KiemToanTacNhanNguCanh actor(String role) {
        return new KiemToanTacNhanNguCanh(17, 4, role, 3, 8, "station-1", MA_LIEN_KET);
    }

    private static final class Fixture {
        final AuditFixture kiemToanThanhVien = new AuditFixture();
        final List<MatHang> cacPhanTuThanhVien;
        final IKhoRepository tonKhoThanhVien;
        String tuKhoaThanhVien;
        Boolean hoatDongDuyNhat;
        int timKiemCacLanGoi;

        Fixture(List<MatHang> items) {
            this.cacPhanTuThanhVien = new ArrayList<>(items);
            tonKhoThanhVien = (IKhoRepository) Proxy.newProxyInstance(
                    IKhoRepository.class.getClassLoader(), new Class<?>[]{IKhoRepository.class},
                    (proxy, method, args) -> {
                        if ("findMatHang".equals(method.getName())) {
                            timKiemCacLanGoi++;
                            tuKhoaThanhVien = (String) args[0];
                            hoatDongDuyNhat = (Boolean) args[1];
                            return this.cacPhanTuThanhVien;
                        }
                        return null;
                    });
        }

        GetMatHangDanhMucHandler handler() {
            return PhanQuyenTestFixture.gan(new GetMatHangDanhMucHandler(tonKhoThanhVien, kiemToanThanhVien));
        }

        GetMatHangDanhMucQuery query(String role) {
            return new GetMatHangDanhMucQuery("Synthetic query", true, context(role), actor(role));
        }
    }

    private static final class AuditFixture implements IKiemToanWriteRepository {
        int docLapCacLanGhi;
        HeThongKiemToanNhapLieu banGhiThanhVien2;

        @Override
        public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu auditEntry) {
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

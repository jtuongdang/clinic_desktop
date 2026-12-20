package vn.clinicmanagement.application.cls;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauBienNhan;
import vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauCommand;
import vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauHandler;

import vn.clinicmanagement.application.cls.YeuCauDichVuHandlerTest.RecordingAuditPort;

import vn.clinicmanagement.application.cls.YeuCauDichVuHandlerTest.InMemoryServiceRepo;
import vn.clinicmanagement.application.cls.YeuCauDichVuHandlerTest.InMemoryVisitRepo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.domain.service.DanhMucDichVu;
import vn.clinicmanagement.domain.service.ThietLapThucHienDichVu;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CancelDichVuYeuCauHandlerTest {

    private InMemoryServiceRepo dichVuKhoLuuTruThanhVien2;
    private RecordingAuditPort congKiemToanThanhVien;
    private CancelDichVuYeuCauHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        dichVuKhoLuuTruThanhVien2 = new InMemoryServiceRepo();
        congKiemToanThanhVien = new RecordingAuditPort();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new CancelDichVuYeuCauHandler(dichVuKhoLuuTruThanhVien2, congKiemToanThanhVien));
    }

    @Test
    @DisplayName("Doctor successfully cancels pending service order")
    void doctorCancelsPendingOrderSuccessfully() {
        ChiDinhDichVu chiDinh = new ChiDinhDichVu();
        chiDinh.setId(300);
        chiDinh.setMaLuotKham(100);
        chiDinh.setTrangThai(TrangThaiChiDinhDichVu.DA_CHI_DINH);
        dichVuKhoLuuTruThanhVien2.saveChiDinh(chiDinh);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                10, 1, "DOCTOR", 1, 1, UUID.randomUUID());
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(
                10, 1, "DOCTOR", 1, 1, "WS-01", UUID.randomUUID());

        CancelDichVuYeuCauCommand lenh = new CancelDichVuYeuCauCommand(
                300, "Bệnh nhân từ chối thực hiện", auth, nguoiThucHien);

        KetQua<CancelDichVuYeuCauBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        CancelDichVuYeuCauBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(300, phieuThu.idChiDinh());
        assertEquals(TrangThaiChiDinhDichVu.DA_HUY.name(), phieuThu.trangThai());
        assertEquals("Bệnh nhân từ chối thực hiện", phieuThu.lyDo());

        ChiDinhDichVu updated = dichVuKhoLuuTruThanhVien2.findTheoId(300).orElseThrow();
        assertEquals(TrangThaiChiDinhDichVu.DA_HUY, updated.getTrangThai());

        assertEquals(1, congKiemToanThanhVien.giaoDichCacBanGhi.size());
        HeThongKiemToanNhapLieu banGhi = congKiemToanThanhVien.giaoDichCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.SERVICE_CANCELLED, banGhi.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.SERVICE_ORDER, banGhi.loaiTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, banGhi.ketQua());
    }

    @Test
    void rejectsCancellationWhenTheCatalogBlocksIt() {
        var configuredRepo = new InMemoryServiceRepo() {
            @Override public ThietLapThucHienDichVu getCauHinhThucHienDichVu(int orderId) {
                assertEquals(303, orderId);
                return new ThietLapThucHienDichVu(true, false, "", "", "", "", "");
            }
        };
        var chiDinh = new ChiDinhDichVu();
        chiDinh.setId(303);
        chiDinh.setTrangThai(TrangThaiChiDinhDichVu.DA_CHI_DINH);
        configuredRepo.saveChiDinh(chiDinh);
        var auth = PhanQuyenTestFixture.nguCanh(10, 1, "DOCTOR", 1, 1, UUID.randomUUID());

        var ketQua = PhanQuyenTestFixture.gan(new CancelDichVuYeuCauHandler(configuredRepo, congKiemToanThanhVien))
                .handle(new CancelDichVuYeuCauCommand(303, "Kiểm tra", auth, null));

        assertEquals("SERVICE_CANCELLATION_BLOCKED", ketQua.getErrorCode().orElseThrow());
        assertEquals(TrangThaiChiDinhDichVu.DA_CHI_DINH, configuredRepo.findTheoId(303).orElseThrow().getTrangThai());
        assertTrue(congKiemToanThanhVien.giaoDichCacBanGhi.isEmpty());
    }

    @Test
    @DisplayName("Cannot cancel order that already has results")
    void cannotCancelCompletedOrder() {
        ChiDinhDichVu chiDinh = new ChiDinhDichVu();
        chiDinh.setId(301);
        chiDinh.setTrangThai(TrangThaiChiDinhDichVu.DA_CO_KET_QUA);
        dichVuKhoLuuTruThanhVien2.saveChiDinh(chiDinh);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                10, 1, "DOCTOR", 1, 1, UUID.randomUUID());

        CancelDichVuYeuCauCommand lenh = new CancelDichVuYeuCauCommand(
                301, "Hủy", auth, null);

        KetQua<CancelDichVuYeuCauBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertFalse(ketQua.isSuccess());
        assertEquals("ORDER_ALREADY_COMPLETED", ketQua.getErrorCode().orElse(""));
    }

    @Test
    @DisplayName("Cannot cancel order that is already cancelled")
    void cannotCancelAlreadyCancelledOrder() {
        ChiDinhDichVu chiDinh = new ChiDinhDichVu();
        chiDinh.setId(302);
        chiDinh.setTrangThai(TrangThaiChiDinhDichVu.DA_HUY);
        dichVuKhoLuuTruThanhVien2.saveChiDinh(chiDinh);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                10, 1, "ADMIN", 1, 1, UUID.randomUUID());

        CancelDichVuYeuCauCommand lenh = new CancelDichVuYeuCauCommand(
                302, "Hủy tiếp", auth, null);

        KetQua<CancelDichVuYeuCauBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertFalse(ketQua.isSuccess());
        assertEquals("ORDER_ALREADY_CANCELLED", ketQua.getErrorCode().orElse(""));
    }

    @Test
    @DisplayName("Restores CHO_CLS visit back to DANG_KHAM only when all pending CLS orders are cancelled")
    void restoresVisitToExaminingWhenAllPendingClsCancelled() {
        InMemoryVisitRepo luotKhamKhoLuuTru = new InMemoryVisitRepo();
        CancelDichVuYeuCauHandler boXuLyDaDongBo = PhanQuyenTestFixture.gan(new CancelDichVuYeuCauHandler(
                dichVuKhoLuuTruThanhVien2, luotKhamKhoLuuTru, null, congKiemToanThanhVien));

        LuotKham luotKham = new LuotKham();
        luotKham.setId(500);
        luotKham.setTrangThai(TrangThaiLuotKham.CHO_CLS);
        luotKhamKhoLuuTru.save(luotKham);

        DanhMucDichVu clsCatalog = new DanhMucDichVu();
        clsCatalog.setId(10);
        clsCatalog.setLoaiDichVu(LoaiDichVu.XET_NGHIEM);
        clsCatalog.setHoatDong(true);
        dichVuKhoLuuTruThanhVien2.cacDanhMucThanhVien2.put(10, clsCatalog);

        ChiDinhDichVu chiDinh1 = new ChiDinhDichVu();
        chiDinh1.setId(401);
        chiDinh1.setMaLuotKham(500);
        chiDinh1.setMaDichVu(10);
        chiDinh1.setTrangThai(TrangThaiChiDinhDichVu.DA_CHI_DINH);
        dichVuKhoLuuTruThanhVien2.saveChiDinh(chiDinh1);

        ChiDinhDichVu chiDinh2 = new ChiDinhDichVu();
        chiDinh2.setId(402);
        chiDinh2.setMaLuotKham(500);
        chiDinh2.setMaDichVu(10);
        chiDinh2.setTrangThai(TrangThaiChiDinhDichVu.DA_CHI_DINH);
        dichVuKhoLuuTruThanhVien2.saveChiDinh(chiDinh2);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                10, 1, "DOCTOR", 1, 1, UUID.randomUUID());

        assertTrue(boXuLyDaDongBo.handle(new CancelDichVuYeuCauCommand(401, "Hủy 1", auth, null)).isSuccess());
        assertEquals(TrangThaiLuotKham.CHO_CLS, luotKhamKhoLuuTru.findTheoId(500).orElseThrow().getTrangThai());

        assertTrue(boXuLyDaDongBo.handle(new CancelDichVuYeuCauCommand(402, "Hủy 2", auth, null)).isSuccess());
        assertEquals(TrangThaiLuotKham.DANG_KHAM, luotKhamKhoLuuTru.findTheoId(500).orElseThrow().getTrangThai());
    }
}

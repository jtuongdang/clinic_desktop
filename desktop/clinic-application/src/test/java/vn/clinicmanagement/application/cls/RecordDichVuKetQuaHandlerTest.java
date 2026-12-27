package vn.clinicmanagement.application.cls;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.inventory.interfaces.ITieuHaoDichVuRepository;

import vn.clinicmanagement.application.cls.record.XetNghiemKetQuaMatHangDauVao;

import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaBienNhan;
import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaCommand;
import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.YeuCauDichVuHandlerTest.InMemoryServiceRepo;
import vn.clinicmanagement.application.cls.YeuCauDichVuHandlerTest.RecordingAuditPort;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiTietKetQuaXetNghiem;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecordDichVuKetQuaHandlerTest {

    private InMemoryServiceRepo dichVuKhoLuuTruThanhVien2;
    private RecordingAuditPort congKiemToanThanhVien;
    private RecordDichVuKetQuaHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        dichVuKhoLuuTruThanhVien2 = new InMemoryServiceRepo();
        congKiemToanThanhVien = new RecordingAuditPort();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new RecordDichVuKetQuaHandler(dichVuKhoLuuTruThanhVien2, congKiemToanThanhVien));
    }

    @Test
    @DisplayName("Lab tech successfully records lab test results")
    void labTechRecordsResultsSuccessfully() {
        ChiDinhDichVu chiDinh = new ChiDinhDichVu();
        chiDinh.setId(200);
        chiDinh.setMaLuotKham(100);
        chiDinh.setTrangThai(TrangThaiChiDinhDichVu.DA_CHI_DINH);
        dichVuKhoLuuTruThanhVien2.saveChiDinh(chiDinh);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                30, 6, "LAB_TECH", 1, 1, UUID.randomUUID());
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(
                30, 6, "LAB_TECH", 1, 1, "WS-LAB-01", UUID.randomUUID());

        List<XetNghiemKetQuaMatHangDauVao> cacPhanTu = List.of(
                new XetNghiemKetQuaMatHangDauVao("WBC", "7.5", "G/L", "4.0 - 10.0", "Bình thường"),
                new XetNghiemKetQuaMatHangDauVao("RBC", "4.8", "T/L", "4.2 - 5.4", "Bình thường")
        );

        RecordDichVuKetQuaCommand lenh = new RecordDichVuKetQuaCommand(
                200, "Mẫu máu đạt tiêu chuẩn", "Các chỉ số trong giới hạn bình thường",
                "https://pacs.clinic.local/img/lab-200.pdf", cacPhanTu, auth, nguoiThucHien);

        KetQua<RecordDichVuKetQuaBienNhan> ketQua = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua.isSuccess());
        RecordDichVuKetQuaBienNhan phieuThu = ketQua.getValue().orElseThrow();
        assertEquals(200, phieuThu.idChiDinh());
        assertEquals(100, phieuThu.idLuotKham());
        assertEquals(TrangThaiChiDinhDichVu.DA_CO_KET_QUA.name(), phieuThu.trangThai());
        assertEquals(30, phieuThu.nguoiThucHien());
        assertEquals(2, phieuThu.soKetQua());

        ChiDinhDichVu updated = dichVuKhoLuuTruThanhVien2.findTheoId(200).orElseThrow();
        assertEquals(TrangThaiChiDinhDichVu.DA_CO_KET_QUA, updated.getTrangThai());
        assertEquals("Mẫu máu đạt tiêu chuẩn", updated.getKetQua());
        assertEquals("Các chỉ số trong giới hạn bình thường", updated.getKetLuan());
        assertEquals(Integer.valueOf(30), updated.getBacSiThucHien());

        List<ChiTietKetQuaXetNghiem> cacKetQua = dichVuKhoLuuTruThanhVien2.getKetQuaTheoChiDinh(200);
        assertEquals(2, cacKetQua.size());
        assertEquals("WBC", cacKetQua.get(0).getTenChiSo());
        assertEquals("7.5", cacKetQua.get(0).getGiaTri());

        assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
        HeThongKiemToanNhapLieu banGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.SERVICE_RESULT_RECORDED, banGhi.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.SERVICE_ORDER, banGhi.loaiTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, banGhi.ketQua());
    }

    @Test
    @DisplayName("Doctor can also record service result")
    void doctorCanAlsoRecordResult() {
        ChiDinhDichVu chiDinh = new ChiDinhDichVu();
        chiDinh.setId(201);
        chiDinh.setMaLuotKham(100);
        chiDinh.setTrangThai(TrangThaiChiDinhDichVu.DA_CHI_DINH);
        dichVuKhoLuuTruThanhVien2.saveChiDinh(chiDinh);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                10, 1, "DOCTOR", 1, 1, UUID.randomUUID());

        RecordDichVuKetQuaCommand lenh = new RecordDichVuKetQuaCommand(
                201, "Nội soi dạ dày", "Viêm hang vị nhẹ", null, null, auth, null);

        KetQua<RecordDichVuKetQuaBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isSuccess());
    }

    @Test
    void rejectsBlankResultWithoutCompletingTheOrder() {
        var chiDinh = new ChiDinhDichVu();
        chiDinh.setId(203);
        chiDinh.setTrangThai(TrangThaiChiDinhDichVu.DA_CHI_DINH);
        dichVuKhoLuuTruThanhVien2.saveChiDinh(chiDinh);
        var auth = PhanQuyenTestFixture.nguCanh(10, 1, "DOCTOR", 1, 1, UUID.randomUUID());

        var ketQua = boXuLyThanhVien.handle(new RecordDichVuKetQuaCommand(203, " ", "", null, null, auth, null));

        assertEquals("RESULT_REQUIRED", ketQua.getErrorCode().orElseThrow());
        assertEquals(TrangThaiChiDinhDichVu.DA_CHI_DINH, dichVuKhoLuuTruThanhVien2.findTheoId(203).orElseThrow().getTrangThai());
    }

    @Test
    @DisplayName("Rejects unauthorized role such as RECEPTIONIST")
    void rejectsUnauthorizedRole() {
        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                20, 2, "RECEPTIONIST", 1, 1, UUID.randomUUID());

        RecordDichVuKetQuaCommand lenh = new RecordDichVuKetQuaCommand(
                200, "Ket qua", "Ket luan", null, null, auth, null);

        KetQua<RecordDichVuKetQuaBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertFalse(ketQua.isSuccess());
        assertEquals("AUTH_ACCESS_DENIED", ketQua.getErrorCode().orElse(""));
    }

    @Test
    @DisplayName("Rejects recording result for cancelled order")
    void rejectsCancelledOrder() {
        ChiDinhDichVu chiDinh = new ChiDinhDichVu();
        chiDinh.setId(202);
        chiDinh.setTrangThai(TrangThaiChiDinhDichVu.DA_HUY);
        dichVuKhoLuuTruThanhVien2.saveChiDinh(chiDinh);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                30, 6, "LAB_TECH", 1, 1, UUID.randomUUID());

        RecordDichVuKetQuaCommand lenh = new RecordDichVuKetQuaCommand(
                202, "Ket qua", "Ket luan", null, null, auth, null);

        KetQua<RecordDichVuKetQuaBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertFalse(ketQua.isSuccess());
        assertEquals("ORDER_CANCELLED", ketQua.getErrorCode().orElse(""));
    }

    @Test
    void repeatedDraftsDoNotConsumeAndApprovalConsumesOnce() {
        var tonKho = new RecordingConsumption();
        var doiTuong = PhanQuyenTestFixture.gan(new RecordDichVuKetQuaHandler(dichVuKhoLuuTruThanhVien2, null, null, congKiemToanThanhVien, tonKho));
        var chiDinh = new ChiDinhDichVu();
        chiDinh.setId(210);
        chiDinh.setTrangThai(TrangThaiChiDinhDichVu.DANG_THUC_HIEN);
        dichVuKhoLuuTruThanhVien2.saveChiDinh(chiDinh);
        var auth = PhanQuyenTestFixture.nguCanh(30, 6, "LAB_TECH", 1, 1, UUID.randomUUID());
        var thaoTac = UUID.randomUUID();
        var thucTe = List.of(new ITieuHaoDichVuRepository.SoLuongThucTe(
                1, 2, new java.math.BigDecimal("0.25")));

        for (int i = 0; i < 2; i++) {
            var banNhap = doiTuong.handle(new RecordDichVuKetQuaCommand(
                    210, "Kết quả nháp", "", null, null, auth, null, thucTe, thaoTac, false));
            assertTrue(banNhap.isSuccess());
            assertEquals(0, tonKho.cacLanGoiThanhVien);
            assertEquals(TrangThaiChiDinhDichVu.DANG_THUC_HIEN, chiDinh.getTrangThai());
            org.junit.jupiter.api.Assertions.assertNull(chiDinh.getThoiGianTraKetQua());
            org.junit.jupiter.api.Assertions.assertNull(banNhap.getValue().orElseThrow().thoiDiemTra());
        }

        var pheDuyet = new RecordDichVuKetQuaCommand(
                210, "Kết quả cuối", "", null, null, auth, null, thucTe, thaoTac, true);
        assertTrue(doiTuong.handle(pheDuyet).isSuccess());
        assertEquals(1, tonKho.cacLanGoiThanhVien);
        assertEquals(thucTe, tonKho.thucTeThanhVien);
        assertEquals(TrangThaiChiDinhDichVu.DA_CO_KET_QUA, chiDinh.getTrangThai());
        assertFalse(doiTuong.handle(pheDuyet).isSuccess());
        assertEquals(1, tonKho.cacLanGoiThanhVien);
    }

    @Test
    void shortageAllowsFinalResultButReturnsPendingConsumption() {
        var tonKho = new RecordingConsumption();
        tonKho.trangThaiThanhVien2 = "PENDING";
        var doiTuong = PhanQuyenTestFixture.gan(new RecordDichVuKetQuaHandler(dichVuKhoLuuTruThanhVien2, null, null, congKiemToanThanhVien, tonKho));
        var chiDinh = new ChiDinhDichVu();
        chiDinh.setId(211);
        chiDinh.setTrangThai(TrangThaiChiDinhDichVu.DANG_THUC_HIEN);
        dichVuKhoLuuTruThanhVien2.saveChiDinh(chiDinh);
        var auth = PhanQuyenTestFixture.nguCanh(30, 6, "LAB_TECH", 1, 1, UUID.randomUUID());
        var ketQua = doiTuong.handle(new RecordDichVuKetQuaCommand(
                211, "Kết quả", "", null, null, auth, null, List.of(), UUID.randomUUID(), true));
        assertTrue(ketQua.isSuccess());
        assertEquals("PENDING", ketQua.getValue().orElseThrow().trangThaiTieuHao());
        assertEquals(1, tonKho.cacLanGoiThanhVien);
    }

    @Test
    void roundingOnlyChangesSuggestedQuantityAndKeepsOriginalStandard() {
        var chuan = new java.math.BigDecimal("0.25");
        var dinhNghia = new ITieuHaoDichVuRepository.CauHinh(
                1, 2, "VT", "Vật tư", "Cái", chuan, true);
        assertEquals(java.math.BigDecimal.ONE, dinhNghia.suggestedQuantity());
        assertEquals(chuan, dinhNghia.soLuongChuan());
        assertEquals(chuan, new ITieuHaoDichVuRepository.CauHinh(
                1, 2, "VT", "Vật tư", "ml", chuan, false).suggestedQuantity());
    }

    private static final class RecordingConsumption implements ITieuHaoDichVuRepository {
        int cacLanGoiThanhVien;
        String trangThaiThanhVien2 = "POSTED";
        List<SoLuongThucTe> thucTeThanhVien;
        public List<CauHinh> getDinhMucVatTuDichVu(PhanQuyenNguCanh context, int order) { return List.of(); }
        public KetQua<BienNhan> recordTieuHaoDichVu(PhanQuyenNguCanh context, int order, UUID operation, List<SoLuongThucTe> values, String reason) {
            cacLanGoiThanhVien++;
            thucTeThanhVien = values;
            return KetQua.success(new BienNhan(1, trangThaiThanhVien2, "POSTED".equals(trangThaiThanhVien2) ? values.size() : 0));
        }
        public List<ChoXuLy> getDanhSachTieuHaoDangChoXuLy(PhanQuyenNguCanh context) { return List.of(); }
        public KetQua<BienNhan> xuLyLaiTieuHaoDangCho(PhanQuyenNguCanh context, long id) { throw new UnsupportedOperationException(); }
        public List<BaoCaoDong> getBaoCaoTieuHaoDichVu(PhanQuyenNguCanh context, LocalDateTime from, LocalDateTime to) { return List.of(); }
    }
}

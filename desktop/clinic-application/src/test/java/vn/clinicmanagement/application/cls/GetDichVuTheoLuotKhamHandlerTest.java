package vn.clinicmanagement.application.cls;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.cls.dto.DichVuYeuCauDTO;

import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamHandler;
import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamQuery;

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
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiTietKetQuaXetNghiem;
import vn.clinicmanagement.domain.service.DanhMucDichVu;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GetDichVuTheoLuotKhamHandlerTest {

    private InMemoryServiceRepo dichVuKhoLuuTruThanhVien2;
    private RecordingAuditPort congKiemToanThanhVien;
    private GetDichVuTheoLuotKhamHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        dichVuKhoLuuTruThanhVien2 = new InMemoryServiceRepo();
        congKiemToanThanhVien = new RecordingAuditPort();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new GetDichVuTheoLuotKhamHandler(dichVuKhoLuuTruThanhVien2, congKiemToanThanhVien));
    }

    @Test
    @DisplayName("Doctor successfully queries services and lab results for a visit")
    void doctorQueriesServicesForVisit() {
        DanhMucDichVu catalog = new DanhMucDichVu();
        catalog.setId(50);
        catalog.setMaDichVu("XN-MAU-01");
        catalog.setTenDichVu("Tổng phân tích máu");
        catalog.setLoaiDichVu(LoaiDichVu.XET_NGHIEM);
        dichVuKhoLuuTruThanhVien2.cacDanhMucThanhVien2.put(50, catalog);

        ChiDinhDichVu chiDinh = new ChiDinhDichVu();
        chiDinh.setId(400);
        chiDinh.setMaLuotKham(100);
        chiDinh.setMaDichVu(50);
        chiDinh.setSoLuong(BigDecimal.ONE);
        chiDinh.setDonGia(new BigDecimal("120000"));
        chiDinh.setTrangThai(TrangThaiChiDinhDichVu.DA_CO_KET_QUA);
        dichVuKhoLuuTruThanhVien2.saveChiDinh(chiDinh);

        ChiTietKetQuaXetNghiem dongChiTiet = new ChiTietKetQuaXetNghiem();
        dongChiTiet.setMaChiDinhDichVu(400);
        dongChiTiet.setTenChiSo("WBC");
        dongChiTiet.setGiaTri("6.8");
        dichVuKhoLuuTruThanhVien2.saveKetQua(dongChiTiet);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                10, 1, "DOCTOR", 1, 1, UUID.randomUUID());
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(
                10, 1, "DOCTOR", 1, 1, "WS-01", UUID.randomUUID());

        GetDichVuTheoLuotKhamQuery truyVan = new GetDichVuTheoLuotKhamQuery(100, auth, nguoiThucHien);

        KetQua<List<DichVuYeuCauDTO>> ketQua = boXuLyThanhVien.handle(truyVan);

        assertTrue(ketQua.isSuccess());
        List<DichVuYeuCauDTO> danhSach = ketQua.getValue().orElseThrow();
        assertEquals(1, danhSach.size());
        DichVuYeuCauDTO dto = danhSach.get(0);
        assertEquals(400, dto.idChiDinh());
        assertEquals("XN-MAU-01", dto.maDichVu());
        assertEquals("Tổng phân tích máu", dto.tenDichVu());
        assertEquals(1, dto.ketQuaXetNghiem().size());
        assertEquals("WBC", dto.ketQuaXetNghiem().get(0).tenChiSo());

        assertEquals(1, congKiemToanThanhVien.docLapCacBanGhi.size());
        HeThongKiemToanNhapLieu banGhi = congKiemToanThanhVien.docLapCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.PATIENT_VIEW, banGhi.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.SERVICE_ORDER, banGhi.loaiTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, banGhi.ketQua());
    }

    @Test
    @DisplayName("Receptionist can also view services for billing / patient coordination")
    void receptionistCanViewServices() {
        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                20, 2, "RECEPTIONIST", 1, 1, UUID.randomUUID());

        GetDichVuTheoLuotKhamQuery truyVan = new GetDichVuTheoLuotKhamQuery(100, auth, null);
        KetQua<List<DichVuYeuCauDTO>> ketQua = boXuLyThanhVien.handle(truyVan);
        assertTrue(ketQua.isSuccess());
    }

    @Test
    @DisplayName("Rejects unauthorized role or invalid visit ID")
    void rejectsInvalidRequests() {
        PhanQuyenNguCanh unauth = PhanQuyenTestFixture.nguCanh(
                40, 5, "CASHIER", 1, 1, UUID.randomUUID());
        assertFalse(boXuLyThanhVien.handle(new GetDichVuTheoLuotKhamQuery(100, unauth, null)).isSuccess());

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                10, 1, "DOCTOR", 1, 1, UUID.randomUUID());
        assertFalse(boXuLyThanhVien.handle(new GetDichVuTheoLuotKhamQuery(0, auth, null)).isSuccess());
        assertFalse(boXuLyThanhVien.handle(null).isSuccess());
    }
}

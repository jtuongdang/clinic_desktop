package vn.clinicmanagement.application.cls;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.cls.request.YeuCauDichVuBienNhan;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuCommand;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;
import vn.clinicmanagement.domain.repositories.ITieuChiLoc;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiTietKetQuaXetNghiem;
import vn.clinicmanagement.domain.service.DanhMucDichVu;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class YeuCauDichVuHandlerTest {

    private InMemoryServiceRepo dichVuKhoLuuTruThanhVien2;
    private InMemoryVisitRepo luotKhamKhoLuuTruThanhVien;
    private RecordingAuditPort congKiemToanThanhVien;
    private YeuCauDichVuHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        dichVuKhoLuuTruThanhVien2 = new InMemoryServiceRepo();
        luotKhamKhoLuuTruThanhVien = new InMemoryVisitRepo();
        congKiemToanThanhVien = new RecordingAuditPort();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new YeuCauDichVuHandler(dichVuKhoLuuTruThanhVien2, luotKhamKhoLuuTruThanhVien, congKiemToanThanhVien));
    }

    @Test
    @DisplayName("Doctor successfully orders active lab service for an active visit")
    void doctorOrdersActiveServiceSuccessfully() {
        LuotKham luotKham = new LuotKham();
        luotKham.setId(100);
        luotKham.setTrangThai(TrangThaiLuotKham.DANG_KHAM);
        luotKhamKhoLuuTruThanhVien.save(luotKham);

        DanhMucDichVu catalog = new DanhMucDichVu();
        catalog.setId(50);
        catalog.setMaDichVu("XN-MAU-01");
        catalog.setTenDichVu("Tổng phân tích tế bào máu");
        catalog.setLoaiDichVu(LoaiDichVu.XET_NGHIEM);
        catalog.setDonGia(new BigDecimal("120000"));
        catalog.setHoatDong(true);
        dichVuKhoLuuTruThanhVien2.cacDanhMucThanhVien2.put(50, catalog);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                10, 1, "DOCTOR", 1, 1, UUID.randomUUID());
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(
                10, 1, "DOCTOR", 1, 1, "WS-01", UUID.randomUUID());

        YeuCauDichVuCommand lenh = new YeuCauDichVuCommand(
                100, 50, BigDecimal.ONE, 5, "Xét nghiệm trước khi kê đơn", auth, nguoiThucHien);

        KetQua<YeuCauDichVuBienNhan> ketQua2 = boXuLyThanhVien.handle(lenh);

        assertTrue(ketQua2.isSuccess());
        YeuCauDichVuBienNhan phieuThu = ketQua2.getValue().orElseThrow();
        assertEquals(100, phieuThu.idLuotKham());
        assertEquals(50, phieuThu.idDichVu());
        assertEquals("Tổng phân tích tế bào máu", phieuThu.tenDichVu());
        assertEquals(new BigDecimal("120000"), phieuThu.donGia());
        assertEquals(TrangThaiChiDinhDichVu.DA_CHI_DINH.name(), phieuThu.trangThai());

        LuotKham daCapNhatLuotKham = luotKhamKhoLuuTruThanhVien.findTheoId(100).orElseThrow();
        assertEquals(TrangThaiLuotKham.CHO_CLS, daCapNhatLuotKham.getTrangThai());

        assertEquals(1, congKiemToanThanhVien.giaoDichCacBanGhi.size());
        HeThongKiemToanNhapLieu banGhi = congKiemToanThanhVien.giaoDichCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.SERVICE_ORDERED, banGhi.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.SERVICE_ORDER, banGhi.loaiTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, banGhi.ketQua());
    }

    @Test
    @DisplayName("Rejects order if user is not DOCTOR or ADMIN")
    void rejectsUnauthorizedRole() {
        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                20, 2, "RECEPTIONIST", 1, 1, UUID.randomUUID());
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(
                20, 2, "RECEPTIONIST", 1, 1, "WS-01", UUID.randomUUID());

        YeuCauDichVuCommand lenh = new YeuCauDichVuCommand(
                100, 50, BigDecimal.ONE, 5, "Note", auth, nguoiThucHien);

        KetQua<YeuCauDichVuBienNhan> ketQua2 = boXuLyThanhVien.handle(lenh);

        assertFalse(ketQua2.isSuccess());
        assertEquals("AUTH_ACCESS_DENIED", ketQua2.getErrorCode().orElse(""));
        assertEquals(KiemToanHanhDongMa.AUTH_ACCESS_DENIED, congKiemToanThanhVien.docLapCacBanGhi.get(0).maHanhDong());
    }

    @Test
    @DisplayName("Rejects order if visit is cancelled")
    void rejectsOrderForCancelledVisit() {
        LuotKham luotKham = new LuotKham();
        luotKham.setId(100);
        luotKham.setTrangThai(TrangThaiLuotKham.DA_HUY);
        luotKhamKhoLuuTruThanhVien.save(luotKham);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                10, 1, "DOCTOR", 1, 1, UUID.randomUUID());

        YeuCauDichVuCommand lenh = new YeuCauDichVuCommand(
                100, 50, BigDecimal.ONE, null, null, auth, null);

        KetQua<YeuCauDichVuBienNhan> ketQua2 = boXuLyThanhVien.handle(lenh);

        assertFalse(ketQua2.isSuccess());
        assertEquals("VISIT_CANCELLED", ketQua2.getErrorCode().orElse(""));
    }

    @Test
    @DisplayName("Rejects order if service is inactive")
    void rejectsInactiveService() {
        LuotKham luotKham = new LuotKham();
        luotKham.setId(100);
        luotKham.setTrangThai(TrangThaiLuotKham.DANG_KHAM);
        luotKhamKhoLuuTruThanhVien.save(luotKham);

        DanhMucDichVu catalog = new DanhMucDichVu();
        catalog.setId(50);
        catalog.setTenDichVu("Dịch vụ ngưng");
        catalog.setHoatDong(false);
        dichVuKhoLuuTruThanhVien2.cacDanhMucThanhVien2.put(50, catalog);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                10, 1, "ADMIN", 1, 1, UUID.randomUUID());

        YeuCauDichVuCommand lenh = new YeuCauDichVuCommand(
                100, 50, BigDecimal.ONE, null, null, auth, null);

        KetQua<YeuCauDichVuBienNhan> ketQua2 = boXuLyThanhVien.handle(lenh);

        assertFalse(ketQua2.isSuccess());
        assertEquals("SERVICE_INACTIVE", ketQua2.getErrorCode().orElse(""));
    }

    @Test
    @DisplayName("Validates input constraints")
    void validatesInputConstraints() {
        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                10, 1, "DOCTOR", 1, 1, UUID.randomUUID());

        assertFalse(boXuLyThanhVien.handle(null).isSuccess());
        assertFalse(boXuLyThanhVien.handle(new YeuCauDichVuCommand(0, 50, BigDecimal.ONE, null, null, auth, null)).isSuccess());
        assertFalse(boXuLyThanhVien.handle(new YeuCauDichVuCommand(100, 0, BigDecimal.ONE, null, null, auth, null)).isSuccess());
        assertFalse(boXuLyThanhVien.handle(new YeuCauDichVuCommand(100, 50, BigDecimal.ZERO, null, null, auth, null)).isSuccess());
        assertFalse(boXuLyThanhVien.handle(new YeuCauDichVuCommand(100, 50, new BigDecimal("-1"), null, null, auth, null)).isSuccess());
    }

    static class InMemoryServiceRepo implements IChiDinhDichVuRepository {
        Map<Integer, ChiDinhDichVu> cacChiDinhThanhVien = new HashMap<>();
        Map<Integer, DanhMucDichVu> cacDanhMucThanhVien2 = new HashMap<>();
        List<ChiTietKetQuaXetNghiem> cacKetQuaThanhVien = new ArrayList<>();
        private int boDemThanhVien2 = 1;

        @Override public List<ChiDinhDichVu> getChiDinhTheoLuotKham(int maLuotKham) {
            List<ChiDinhDichVu> danhSach = new ArrayList<>();
            for (ChiDinhDichVu o : cacChiDinhThanhVien.values()) {
                if (o.getMaLuotKham() == maLuotKham) danhSach.add(o);
            }
            return danhSach;
        }

        @Override public List<ChiTietKetQuaXetNghiem> getKetQuaTheoChiDinh(int maChiDinh) {
            List<ChiTietKetQuaXetNghiem> danhSach = new ArrayList<>();
            for (ChiTietKetQuaXetNghiem r : cacKetQuaThanhVien) {
                if (r.getMaChiDinhDichVu() == maChiDinh) danhSach.add(r);
            }
            return danhSach;
        }

        @Override public void saveKetQua(ChiTietKetQuaXetNghiem ketQua) {
            if (ketQua.getId() == null) ketQua.setId(boDemThanhVien2++);
            cacKetQuaThanhVien.add(ketQua);
        }

        @Override public Optional<DanhMucDichVu> findDichVuTheoId(int maDichVu) {
            return Optional.ofNullable(cacDanhMucThanhVien2.get(maDichVu));
        }

        @Override public List<DanhMucDichVu> findDichVu(String keyword, LoaiDichVu loaiDichVu) {
            return new ArrayList<>(cacDanhMucThanhVien2.values());
        }

        @Override public Optional<ChiDinhDichVu> findTheoId(int id) {
            return Optional.ofNullable(cacChiDinhThanhVien.get(id));
        }

        @Override public void saveChiDinh(ChiDinhDichVu entity) {
            if (entity.getId() == null) entity.setId(boDemThanhVien2++);
            cacChiDinhThanhVien.put(entity.getId(), entity);
        }

        @Override public void xoa(ChiDinhDichVu entity) {
            if (entity.getId() != null) cacChiDinhThanhVien.remove(entity.getId());
        }

        @Override public List<ChiDinhDichVu> getTatCa() { return new ArrayList<>(cacChiDinhThanhVien.values()); }
        @Override public List<ChiDinhDichVu> findTheoTieuChi(ITieuChiLoc<ChiDinhDichVu> spec) { return List.of(); }
        @Override public PhanTrangKetQua<ChiDinhDichVu> getTheoTrang(int pageIndex, int pageSize, ITieuChiLoc<ChiDinhDichVu> specification) { return null; }
        @Override public boolean tonTaiTheoTieuChi(ITieuChiLoc<ChiDinhDichVu> specification) { return false; }
        @Override public int demTheoTieuChi(ITieuChiLoc<ChiDinhDichVu> specification) { return cacChiDinhThanhVien.size(); }
        @Override public void them(ChiDinhDichVu entity) { saveChiDinh(entity); }
        @Override public void capNhat(ChiDinhDichVu entity) { saveChiDinh(entity); }
    }

    static class InMemoryVisitRepo implements ILuotKhamRepository {
        Map<Integer, LuotKham> khoDuLieu = new HashMap<>();
        @Override public Optional<LuotKham> findTheoId(int id) { return Optional.ofNullable(khoDuLieu.get(id)); }
        @Override public void them(LuotKham entity) { khoDuLieu.put(entity.getId(), entity); }
        @Override public void capNhat(LuotKham entity) { khoDuLieu.put(entity.getId(), entity); }
        @Override public void xoa(LuotKham entity) { khoDuLieu.remove(entity.getId()); }
        @Override public List<LuotKham> getTatCa() { return new ArrayList<>(khoDuLieu.values()); }
        @Override public List<LuotKham> findTheoTieuChi(ITieuChiLoc<LuotKham> spec) { return List.of(); }
        @Override public PhanTrangKetQua<LuotKham> getTheoTrang(int pageIndex, int pageSize, ITieuChiLoc<LuotKham> spec) { return null; }
        @Override public boolean tonTaiTheoTieuChi(ITieuChiLoc<LuotKham> spec) { return false; }
        @Override public int demTheoTieuChi(ITieuChiLoc<LuotKham> spec) { return khoDuLieu.size(); }
        @Override public List<LuotKham> getLuotKhamTheoBacSi(int maBacSi, java.time.LocalDate date) { return List.of(); }
        @Override public int getSoThuTuKeTiep(int maCoSo, int maKhoa, java.time.LocalDate date) { return 1; }
        public void save(LuotKham entity) { khoDuLieu.put(entity.getId(), entity); }
    }

    static class RecordingAuditPort implements IKiemToanWriteRepository {
        List<HeThongKiemToanNhapLieu> docLapCacBanGhi = new ArrayList<>();
        List<HeThongKiemToanNhapLieu> giaoDichCacBanGhi = new ArrayList<>();
        @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) { giaoDichCacBanGhi.add(entry); }
        @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) { docLapCacBanGhi.add(entry); }
        @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
    }
}

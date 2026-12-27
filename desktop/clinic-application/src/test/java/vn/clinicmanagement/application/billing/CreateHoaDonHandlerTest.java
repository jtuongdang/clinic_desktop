package vn.clinicmanagement.application.billing;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.billing.create.HoaDonMatHangDauVao;

import vn.clinicmanagement.application.billing.create.CreateHoaDonBienNhan;
import vn.clinicmanagement.application.billing.create.CreateHoaDonCommand;
import vn.clinicmanagement.application.billing.create.CreateHoaDonHandler;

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
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;
import vn.clinicmanagement.domain.repositories.ITieuChiLoc;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;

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

class CreateHoaDonHandlerTest {

    private InMemoryInvoiceRepo hoaDonKhoLuuTruThanhVien;
    private InMemoryVisitRepo luotKhamKhoLuuTruThanhVien;
    private RecordingAuditPort congKiemToanThanhVien;
    private CreateHoaDonHandler boXuLyThanhVien;

    @BeforeEach
    void setUp() {
        hoaDonKhoLuuTruThanhVien = new InMemoryInvoiceRepo();
        luotKhamKhoLuuTruThanhVien = new InMemoryVisitRepo();
        congKiemToanThanhVien = new RecordingAuditPort();
        boXuLyThanhVien = PhanQuyenTestFixture.gan(new CreateHoaDonHandler(hoaDonKhoLuuTruThanhVien, luotKhamKhoLuuTruThanhVien, congKiemToanThanhVien));
    }

    @Test
    @DisplayName("Cashier creates invoice successfully with discount, advance, and BHYT")
    void cashierCreatesInvoiceSuccessfully() {
        LuotKham luotKham = new LuotKham();
        luotKham.setId(101);
        luotKham.setMaCoSo(1); luotKham.setMaBenhNhan(2001);
        luotKham.setTrangThai(TrangThaiLuotKham.HOAN_THANH);
        luotKhamKhoLuuTruThanhVien.save(luotKham);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                40, 5, "CASHIER", 1, 1, UUID.randomUUID());
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(
                40, 5, "CASHIER", 1, 1, "WS-CASHIER-01", UUID.randomUUID());

        List<HoaDonMatHangDauVao> cacPhanTu = List.of(
                new HoaDonMatHangDauVao("KHAM_BENH", 1, "Khám chuyên khoa", BigDecimal.ONE, new BigDecimal("150000")),
                new HoaDonMatHangDauVao("DICH_VU_CLS", 2, "X-quang ngực thẳng", BigDecimal.ONE, new BigDecimal("120000")),
                new HoaDonMatHangDauVao("THUOC", 10, "Augmentin 1g", new BigDecimal("14"), new BigDecimal("18000"))
        );
        // Total = 150,000 + 120,000 + 252,000 = 522,000

        CreateHoaDonCommand lenh = new CreateHoaDonCommand(
                101, 2001, 1,
                new BigDecimal("100000"), // BHYT
                new BigDecimal("50000"),  // Tam ung
                new BigDecimal("22000"),  // Giam gia
                BigDecimal.ZERO,
                "Chính sách tri ân khách hàng",
                "Hóa đơn ngoại trú",
                cacPhanTu,
                auth,
                nguoiThucHien
        );

        KetQua<CreateHoaDonBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isSuccess());

        CreateHoaDonBienNhan phieuThu2 = ketQua.getValue().orElseThrow();
        assertEquals(new BigDecimal("522000"), phieuThu2.tongSoTien());
        assertEquals(new BigDecimal("100000"), phieuThu2.soTienBaoHiemDaTra());
        assertEquals(new BigDecimal("50000"), phieuThu2.soTienTamUng());
        assertEquals(new BigDecimal("22000"), phieuThu2.soTienGiamGia());
        // Khoản bệnh nhân đồng chi trả = 522.000 - 100.000 - 50.000 - 22.000 = 350.000.
        assertEquals(new BigDecimal("350000"), phieuThu2.soTienBenhNhanDaTra());
        assertEquals(TrangThaiHoaDon.CHO_THANH_TOAN, phieuThu2.trangThai());
        assertNotNull(phieuThu2.soHoaDon());
        assertTrue(phieuThu2.soHoaDon().startsWith("HD"));

        // Kiểm tra trạng thái repository.
        assertEquals(1, hoaDonKhoLuuTruThanhVien.cacHoaDonThanhVien.size());
        HoaDon daLuu = hoaDonKhoLuuTruThanhVien.cacHoaDonThanhVien.get(phieuThu2.idHoaDon());
        assertNotNull(daLuu);
        assertEquals(3, daLuu.getChiTietHoaDons().size());

        // Kiểm tra nhật ký kiểm toán.
        assertFalse(congKiemToanThanhVien.heThongCacBanGhi.isEmpty());
        HeThongKiemToanNhapLieu kiemToan = congKiemToanThanhVien.heThongCacBanGhi.get(0);
        assertEquals(KiemToanHanhDongMa.BILL_INVOICE_CREATED, kiemToan.maHanhDong());
        assertEquals(KiemToanTaiNguyenLoai.INVOICE, kiemToan.loaiTaiNguyen());
        assertEquals(KiemToanKetQua.SUCCESS, kiemToan.ketQua());
    }

    @Test
    @DisplayName("Admin creates invoice with 100% insurance resulting in DA_THANH_TOAN")
    void adminCreatesFullyCoveredInvoice() {
        LuotKham luotKham = new LuotKham();
        luotKham.setId(102);
        luotKham.setMaCoSo(1); luotKham.setMaBenhNhan(2002);
        luotKhamKhoLuuTruThanhVien.save(luotKham);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                1, 1, "ADMIN", 1, 1, UUID.randomUUID());
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(
                1, 1, "ADMIN", 1, 1, "WS-ADMIN", UUID.randomUUID());

        List<HoaDonMatHangDauVao> cacPhanTu = List.of(
                new HoaDonMatHangDauVao("DICH_VU_CLS", 5, "Xét nghiệm máu", BigDecimal.ONE, new BigDecimal("100000"))
        );

        CreateHoaDonCommand lenh = new CreateHoaDonCommand(
                102, 2002, 1,
                new BigDecimal("100000"), // 100% BHYT
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                "",
                "Miễn phí BHYT",
                cacPhanTu,
                auth,
                nguoiThucHien
        );

        KetQua<CreateHoaDonBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isSuccess());
        CreateHoaDonBienNhan phieuThu2 = ketQua.getValue().orElseThrow();
        assertEquals(BigDecimal.ZERO, phieuThu2.soTienBenhNhanDaTra());
        assertEquals(TrangThaiHoaDon.DA_THANH_TOAN, phieuThu2.trangThai());
    }

    @Test
    @DisplayName("Unauthorized role fails closed with audit log")
    void unauthorizedRoleFailsClosed() {
        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(
                20, 2, "DOCTOR", 1, 1, UUID.randomUUID());
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(
                20, 2, "DOCTOR", 1, 1, "WS-DOC", UUID.randomUUID());

        CreateHoaDonCommand lenh = new CreateHoaDonCommand(
                103, 2003, 1, null, null, null, null, null, null,
                List.of(new HoaDonMatHangDauVao("KHAM", 1, "Khám", BigDecimal.ONE, new BigDecimal("100000"))),
                auth, nguoiThucHien
        );

        KetQua<CreateHoaDonBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isFailure());
        assertEquals("AUTHORIZATION_DENIED", ketQua.getErrorCode().orElse(""));

        assertFalse(congKiemToanThanhVien.heThongCacBanGhi.isEmpty());
        HeThongKiemToanNhapLieu kiemToan = congKiemToanThanhVien.heThongCacBanGhi.get(0);
        assertEquals(KiemToanKetQua.DENIED, kiemToan.ketQua());
    }

    @Test
    @DisplayName("Non existing visit returns VISIT_NOT_FOUND")
    void nonExistingVisitFails() {
        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(40, 5, "CASHIER", 1, 1, UUID.randomUUID());
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(40, 5, "CASHIER", 1, 1, "WS-01", UUID.randomUUID());

        CreateHoaDonCommand lenh = new CreateHoaDonCommand(
                999, 2001, 1, null, null, null, null, null, null,
                List.of(new HoaDonMatHangDauVao("KHAM", 1, "Khám", BigDecimal.ONE, new BigDecimal("100000"))),
                auth, nguoiThucHien
        );

        KetQua<CreateHoaDonBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isFailure());
        assertEquals("VISIT_NOT_FOUND", ketQua.getErrorCode().orElse(""));
    }

    @Test
    @DisplayName("Duplicate invoice for active visit returns INVOICE_ALREADY_EXISTS")
    void duplicateInvoiceFails() {
        LuotKham luotKham = new LuotKham();
        luotKham.setId(104);
        luotKham.setMaCoSo(1); luotKham.setMaBenhNhan(2001);
        luotKhamKhoLuuTruThanhVien.save(luotKham);

        HoaDon existing = new HoaDon();
        existing.setId(1);
        existing.setSoHoaDon("HD-EXISTING-01");
        existing.setMaLuotKham(104);
        existing.setTrangThai(TrangThaiHoaDon.CHO_THANH_TOAN);
        hoaDonKhoLuuTruThanhVien.luu(existing);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(40, 5, "CASHIER", 1, 1, UUID.randomUUID());
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(40, 5, "CASHIER", 1, 1, "WS-01", UUID.randomUUID());

        CreateHoaDonCommand lenh = new CreateHoaDonCommand(
                104, 2001, 1, null, null, null, null, null, null,
                List.of(new HoaDonMatHangDauVao("KHAM", 1, "Khám", BigDecimal.ONE, new BigDecimal("100000"))),
                auth, nguoiThucHien
        );

        KetQua<CreateHoaDonBienNhan> ketQua = boXuLyThanhVien.handle(lenh);
        assertTrue(ketQua.isFailure());
        assertEquals("INVOICE_ALREADY_EXISTS", ketQua.getErrorCode().orElse(""));
    }

    @Test
    @DisplayName("Validation fails when items list is empty or items have invalid price/qty")
    void invalidItemsFailValidation() {
        LuotKham luotKham = new LuotKham();
        luotKham.setId(105);
        luotKham.setMaCoSo(1); luotKham.setMaBenhNhan(2001);
        luotKhamKhoLuuTruThanhVien.save(luotKham);

        PhanQuyenNguCanh auth = PhanQuyenTestFixture.nguCanh(40, 5, "CASHIER", 1, 1, UUID.randomUUID());
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(40, 5, "CASHIER", 1, 1, "WS-01", UUID.randomUUID());

        CreateHoaDonCommand rongCacPhanTuLenh = new CreateHoaDonCommand(
                105, 2001, 1, null, null, null, null, null, null,
                List.of(), auth, nguoiThucHien
        );
        KetQua<CreateHoaDonBienNhan> r1 = boXuLyThanhVien.handle(rongCacPhanTuLenh);
        assertTrue(r1.isFailure());
        assertEquals("EMPTY_ITEMS", r1.getErrorCode().orElse(""));

        CreateHoaDonCommand khongSoLuongLenh = new CreateHoaDonCommand(
                105, 2001, 1, null, null, null, null, null, null,
                List.of(new HoaDonMatHangDauVao("KHAM", 1, "Khám", BigDecimal.ZERO, new BigDecimal("100000"))),
                auth, nguoiThucHien
        );
        KetQua<CreateHoaDonBienNhan> r2 = boXuLyThanhVien.handle(khongSoLuongLenh);
        assertTrue(r2.isFailure());
        assertEquals("INVALID_QUANTITY", r2.getErrorCode().orElse(""));

        CreateHoaDonCommand amGiaLenh = new CreateHoaDonCommand(
                105, 2001, 1, null, null, null, null, null, null,
                List.of(new HoaDonMatHangDauVao("KHAM", 1, "Khám", BigDecimal.ONE, new BigDecimal("-50000"))),
                auth, nguoiThucHien
        );
        KetQua<CreateHoaDonBienNhan> r3 = boXuLyThanhVien.handle(amGiaLenh);
        assertTrue(r3.isFailure());
        assertEquals("INVALID_PRICE", r3.getErrorCode().orElse(""));
    }

    static class InMemoryInvoiceRepo implements IHoaDonRepository {
        final Map<Integer, HoaDon> cacHoaDonThanhVien = new HashMap<>();
        final List<PhieuThu> cacPhieuThuThanhVien = new ArrayList<>();
        final List<CongNoBenhNhan> cacKhoanNoThanhVien = new ArrayList<>();
        int boDemMa = 1;
        int phieuThuBoDem = 1;
        int congNoBoDem = 1;

        @Override
        public Optional<HoaDon> findTheoSoHoaDon(String soHoaDon) {
            return cacHoaDonThanhVien.values().stream().filter(h -> h.getSoHoaDon().equals(soHoaDon)).findFirst();
        }

        @Override
        public Optional<HoaDon> getHoaDonTheoLuotKham(int maLuotKham) {
            return cacHoaDonThanhVien.values().stream().filter(h -> h.getMaLuotKham() == maLuotKham).findFirst();
        }

        @Override
        public List<HoaDon> getHoaDonTheoBenhNhan(int maBenhNhan) {
            return cacHoaDonThanhVien.values().stream().filter(h -> h.getMaBenhNhan() == maBenhNhan).toList();
        }

        @Override
        public HoaDon luu(HoaDon hoaDon) {
            if (hoaDon.getId() == null || hoaDon.getId() == 0) {
                hoaDon.setId(boDemMa++);
            }
            cacHoaDonThanhVien.put(hoaDon.getId(), hoaDon);
            return hoaDon;
        }

        @Override
        public void savePhieuThu(PhieuThu phieuThu) {
            if (phieuThu.getId() == null || phieuThu.getId() == 0) {
                phieuThu.setId(phieuThuBoDem++);
            }
            cacPhieuThuThanhVien.add(phieuThu);
        }

        @Override
        public List<PhieuThu> getPhieuThuTheoHoaDon(int maHoaDon) {
            return cacPhieuThuThanhVien.stream().filter(r -> r.getMaHoaDon() == maHoaDon).toList();
        }

        @Override
        public void saveCongNo(CongNoBenhNhan congNo) {
            if (congNo.getId() == null || congNo.getId() == 0) {
                congNo.setId(congNoBoDem++);
            }
            cacKhoanNoThanhVien.removeIf(d -> d.getId().equals(congNo.getId()));
            cacKhoanNoThanhVien.add(congNo);
        }

        @Override
        public Optional<CongNoBenhNhan> findCongNoTheoHoaDon(int maHoaDon) {
            return cacKhoanNoThanhVien.stream().filter(d -> d.getMaHoaDon() == maHoaDon).findFirst();
        }

        @Override
        public List<CongNoBenhNhan> getCongNoTheoBenhNhan(int maBenhNhan) {
            return cacKhoanNoThanhVien.stream().filter(d -> d.getMaBenhNhan() == maBenhNhan).toList();
        }

        @Override
        public Optional<HoaDon> findTheoId(int id) {
            return Optional.ofNullable(cacHoaDonThanhVien.get(id));
        }

        @Override
        public List<HoaDon> getTatCa() {
            return new ArrayList<>(cacHoaDonThanhVien.values());
        }

        @Override
        public PhanTrangKetQua<HoaDon> getTheoTrang(int pageIndex, int pageSize, ITieuChiLoc<HoaDon> specification) {
            return new PhanTrangKetQua<>(List.of(), 0, pageIndex, pageSize);
        }

        @Override
        public List<HoaDon> findTheoTieuChi(ITieuChiLoc<HoaDon> specification) {
            return List.of();
        }

        @Override
        public boolean tonTaiTheoTieuChi(ITieuChiLoc<HoaDon> specification) {
            return false;
        }

        @Override
        public int demTheoTieuChi(ITieuChiLoc<HoaDon> specification) {
            return cacHoaDonThanhVien.size();
        }

        @Override
        public void them(HoaDon entity) {
            luu(entity);
        }

        @Override
        public void capNhat(HoaDon entity) {
            luu(entity);
        }

        @Override
        public void xoa(HoaDon entity) {
            if (entity.getId() != null) cacHoaDonThanhVien.remove(entity.getId());
        }
    }

    static class InMemoryVisitRepo implements ILuotKhamRepository {
        final Map<Integer, LuotKham> cacLuotKhamThanhVien = new HashMap<>();

        public void save(LuotKham visit) {
            cacLuotKhamThanhVien.put(visit.getId(), visit);
        }

        @Override
        public List<LuotKham> getLuotKhamTheoBacSi(int maBacSi, java.time.LocalDate date) {
            return List.of();
        }

        @Override
        public int getSoThuTuKeTiep(int maCoSo, int maKhoa, java.time.LocalDate date) {
            return 1;
        }

        @Override
        public Optional<LuotKham> findTheoId(int id) {
            return Optional.ofNullable(cacLuotKhamThanhVien.get(id));
        }

        @Override
        public List<LuotKham> getTatCa() {
            return new ArrayList<>(cacLuotKhamThanhVien.values());
        }

        @Override
        public PhanTrangKetQua<LuotKham> getTheoTrang(int pageIndex, int pageSize, ITieuChiLoc<LuotKham> specification) {
            return new PhanTrangKetQua<>(List.of(), 0, pageIndex, pageSize);
        }

        @Override
        public List<LuotKham> findTheoTieuChi(ITieuChiLoc<LuotKham> specification) {
            return List.of();
        }

        @Override
        public boolean tonTaiTheoTieuChi(ITieuChiLoc<LuotKham> specification) {
            return false;
        }

        @Override
        public int demTheoTieuChi(ITieuChiLoc<LuotKham> specification) {
            return cacLuotKhamThanhVien.size();
        }

        @Override
        public void them(LuotKham entity) {
            save(entity);
        }

        @Override
        public void capNhat(LuotKham entity) {
            save(entity);
        }

        @Override
        public void xoa(LuotKham entity) {
            cacLuotKhamThanhVien.remove(entity.getId());
        }
    }

    static class RecordingAuditPort implements IKiemToanWriteRepository {
        final List<HeThongKiemToanNhapLieu> heThongCacBanGhi = new ArrayList<>();
        final List<YTeRecordKiemToanNhapLieu> emrCacBanGhi = new ArrayList<>();

        @Override
        public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {
            heThongCacBanGhi.add(entry);
        }

        @Override
        public void recordDocLap(HeThongKiemToanNhapLieu entry) {
            heThongCacBanGhi.add(entry);
        }

        @Override
        public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {
            emrCacBanGhi.add(entry);
        }

        @Override
        public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {
            emrCacBanGhi.add(entry);
        }
    }
}

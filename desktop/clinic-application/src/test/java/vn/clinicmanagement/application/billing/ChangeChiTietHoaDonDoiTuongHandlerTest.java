package vn.clinicmanagement.application.billing;

import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;

import vn.clinicmanagement.application.billing.interfaces.IDuLieuThanhToanDichVuRepository;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.billing.payer.ChangeChiTietHoaDonDoiTuongCommand;
import vn.clinicmanagement.application.billing.payer.ChangeChiTietHoaDonDoiTuongHandler;
import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuHoanTra;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;
import vn.clinicmanagement.domain.repositories.ITieuChiLoc;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ChangeChiTietHoaDonDoiTuongHandlerTest {

    static BigDecimal bd(String val) { return new BigDecimal(val); }

    static PhanQuyenNguCanh auth(String role, int facility) {
        return PhanQuyenTestFixture.nguCanh(3, 1, role, facility, 1, UUID.randomUUID());
    }

    static KiemToanTacNhanNguCanh actor(String role, int facility) {
        return new KiemToanTacNhanNguCanh(3, 1, role, facility, 1, "WS-TEST", UUID.randomUUID());
    }

    static HoaDon visit5015PaidInvoice() {
        HoaDon inv = new HoaDon();
        inv.setId(2001);
        inv.setSoHoaDon("DK26111900005015");
        inv.setMaLuotKham(5015);
        inv.setMaBenhNhan(3001);
        inv.setMaCoSo(1);
        inv.setNgayLap(LocalDateTime.of(2026, 11, 19, 21, 52));

        ChiTietHoaDon c1 = new ChiTietHoaDon();
        c1.setId(3001);
        c1.setLoaiDoiTuong("DICH_VU_KHAM");
        c1.setMaDoiTuong(2);
        c1.setMoTa("Khám Nội tổng quát");
        c1.setSoLuong(BigDecimal.ONE);
        c1.setDonGia(bd("100000.00"));
        inv.addChiTiet(c1);

        ChiTietHoaDon c2 = new ChiTietHoaDon();
        c2.setId(3002);
        c2.setLoaiDoiTuong("DICH_VU_CLS");
        c2.setMaDoiTuong(3001);
        c2.setMoTa("Tổng phân tích tế bào máu ngoại vi");
        c2.setSoLuong(BigDecimal.ONE);
        c2.setDonGia(bd("85000.00"));
        inv.addChiTiet(c2);

        ChiTietHoaDon c3 = new ChiTietHoaDon();
        c3.setId(3003);
        c3.setLoaiDoiTuong("DON_THUOC");
        c3.setMaDoiTuong(3001);
        c3.setMoTa("Thuốt Mới (Viên)");
        c3.setSoLuong(bd("10"));
        c3.setDonGia(bd("10000.00"));
        inv.addChiTiet(c3);

        ChiTietHoaDon c4 = new ChiTietHoaDon();
        c4.setId(3004);
        c4.setLoaiDoiTuong("DON_THUOC");
        c4.setMaDoiTuong(3001);
        c4.setMoTa("Vitamin C 500mg (Viên)");
        c4.setSoLuong(bd("10"));
        c4.setDonGia(bd("1000.00"));
        inv.addChiTiet(c4);

        inv.recalculateCharges();
        inv.recordPayment(bd("185000.00"), PhuongThucThanhToan.TIEN_MAT, 3, "Thu đợt 1");
        inv.recordPayment(bd("110000.00"), PhuongThucThanhToan.TIEN_MAT, 3, "Thu đợt 2");
        return inv;
    }

    static IDuLieuThanhToanDichVuRepository catalogWithValidCard(int coverageRate) {
        return new IDuLieuThanhToanDichVuRepository() {
            @Override
            public Map<Integer, NguonDong> getHoaDonTheoMa(int invoiceId, int visitId, int facilityId) {
                var at = LocalDateTime.of(2026, 11, 19, 21, 52);
                return Map.of(
                        3001, new NguonDong(at, "DV_KHAM_NOI", "KHAM", "Lần", "Khoa Khám Bệnh", "Đặng J Tường", bd("39000.00"), bd("100000.00")),
                        3002, new NguonDong(at, "XN_CTM", "XET_NGHIEM", "Lần", "Khoa Khám Bệnh", "Đặng J Tường", bd("42000.00"), bd("85000.00")),
                        3003, new NguonDong(at, "DT-3001", "DON_THUOC", "Viên", "Khoa Khám Bệnh", "Đặng J Tường", null, bd("10000.00")),
                        3004, new NguonDong(at, "DT-3001", "DON_THUOC", "Viên", "Khoa Khám Bệnh", "Đặng J Tường", null, bd("1000.00"))
                );
            }

            @Override
            public Optional<ThongTinBaoHiemBenhNhan> getBaoHiemDangHoatDongCuaBenhNhan(int patientId) {
                if (coverageRate <= 0) return Optional.empty();
                return Optional.of(new ThongTinBaoHiemBenhNhan(
                        "DN4010337378888",
                        LocalDate.of(2026, 1, 1),
                        LocalDate.of(2026, 12, 31),
                        coverageRate
                ));
            }
        };
    }

    @Test
    void convertsPaidServiceFromThuPhiToBhytAndBackGeneratingAndClearingPendingRefund() {
        TestInvoiceRepo khoLuuTru = new TestInvoiceRepo(visit5015PaidInvoice());
        var boXuLy = PhanQuyenTestFixture.gan(new ChangeChiTietHoaDonDoiTuongHandler(khoLuuTru, catalogWithValidCard(80), new NoopAudit()));

        // 1. Chuyển Khám Nội tổng quát (100,000) từ Thu phí -> BHYT (giá BHYT 39,000, hưởng 80% = 31,200; BN trả 7,800)
        var toBhyt = boXuLy.handle(new ChangeChiTietHoaDonDoiTuongCommand(
                2001, 3001, "BHYT", auth("DOCTOR", 1), actor("DOCTOR", 1)));
        assertTrue(toBhyt.isSuccess());
        var res1 = toBhyt.valueOrThrow();
        assertEquals("THU_PHI", res1.loaiBenTraTruoc());
        assertEquals("BHYT", res1.loaiBenTraHienTai());
        assertEquals(0, bd("234000.00").compareTo(res1.tongSoTien()));
        assertEquals(0, bd("31200.00").compareTo(res1.soTienBaoHiemDaTra()));
        assertEquals(0, bd("202800.00").compareTo(res1.soTienBenhNhanDaTra()));
        assertEquals(0, bd("295000.00").compareTo(res1.soTienDaThanhToan()));
        assertEquals(0, bd("92200.00").compareTo(res1.soTienChoHoan()));
        assertEquals(0, BigDecimal.ZERO.compareTo(res1.soTienConLai()));
        assertEquals(TrangThaiHoaDon.DA_THANH_TOAN, res1.trangThaiHoaDon());

        // 2. Chuyển ngược lại BHYT -> Thu phí trước khi chi hoàn tiền: Cần hoàn tự về 0, Tổng về 295,000
        var quayLaiToThuPhi = boXuLy.handle(new ChangeChiTietHoaDonDoiTuongCommand(
                2001, 3001, "THU_PHI", auth("CASHIER", 1), actor("CASHIER", 1)));
        assertTrue(quayLaiToThuPhi.isSuccess());
        var res2 = quayLaiToThuPhi.valueOrThrow();
        assertEquals("BHYT", res2.loaiBenTraTruoc());
        assertEquals("THU_PHI", res2.loaiBenTraHienTai());
        assertEquals(0, bd("295000.00").compareTo(res2.tongSoTien()));
        assertEquals(0, BigDecimal.ZERO.compareTo(res2.soTienBaoHiemDaTra()));
        assertEquals(0, bd("295000.00").compareTo(res2.soTienBenhNhanDaTra()));
        assertEquals(0, BigDecimal.ZERO.compareTo(res2.soTienChoHoan()));
        assertEquals(0, BigDecimal.ZERO.compareTo(res2.soTienConLai()));
    }

    @Test
    void convertsToBhytDichVuAndMienPhiAccurately() {
        TestInvoiceRepo khoLuuTru = new TestInvoiceRepo(visit5015PaidInvoice());
        var boXuLy = PhanQuyenTestFixture.gan(new ChangeChiTietHoaDonDoiTuongHandler(khoLuuTru, catalogWithValidCard(80), new NoopAudit()));

        // BHYT + Dịch vụ trên Khám Nội (giữ giá 100,000; BHYT trả 80% của 39,000 = 31,200; BN trả 68,800)
        var bhytDv = boXuLy.handle(new ChangeChiTietHoaDonDoiTuongCommand(
                2001, 3001, "BHYT_DICH_VU", auth("DOCTOR", 1), actor("DOCTOR", 1)));
        assertTrue(bhytDv.isSuccess());
        var r1 = bhytDv.valueOrThrow();
        assertEquals(0, bd("295000.00").compareTo(r1.tongSoTien()));
        assertEquals(0, bd("31200.00").compareTo(r1.soTienBaoHiemDaTra()));
        assertEquals(0, bd("263800.00").compareTo(r1.soTienBenhNhanDaTra()));
        assertEquals(0, bd("31200.00").compareTo(r1.soTienChoHoan()));

        // Chuyển Xét nghiệm (85,000) sang Miễn phí
        var mienPhi = boXuLy.handle(new ChangeChiTietHoaDonDoiTuongCommand(
                2001, 3002, "MIEN_PHI", auth("CASHIER", 1), actor("CASHIER", 1)));
        assertTrue(mienPhi.isSuccess());
        var r2 = mienPhi.valueOrThrow();
        assertEquals(0, bd("85000.00").compareTo(r2.soTienGiamGiaDichVu()));
        assertEquals(0, bd("178800.00").compareTo(r2.soTienBenhNhanDaTra()));
        assertEquals(0, bd("116200.00").compareTo(r2.soTienChoHoan()));
    }

    @Test
    void rejectsBhytConversionWhenCardMissingOrServiceHasNoBhytPrice() {
        TestInvoiceRepo khoLuuTru = new TestInvoiceRepo(visit5015PaidInvoice());

        // Không có thẻ BHYT
        var boXuLyNoThe = PhanQuyenTestFixture.gan(new ChangeChiTietHoaDonDoiTuongHandler(khoLuuTru, catalogWithValidCard(0), new NoopAudit()));
        var ketQuaNoThe = boXuLyNoThe.handle(new ChangeChiTietHoaDonDoiTuongCommand(
                2001, 3001, "BHYT", auth("DOCTOR", 1), actor("DOCTOR", 1)));
        assertTrue(ketQuaNoThe.isFailure());
        assertEquals("BHYT_CARD_MISSING", ketQuaNoThe.getErrorCode().orElseThrow());

        // Có thẻ BHYT nhưng dòng thuốc (3003) không có giá BHYT trong danh mục
        var boXuLyVoiThe = PhanQuyenTestFixture.gan(new ChangeChiTietHoaDonDoiTuongHandler(khoLuuTru, catalogWithValidCard(80), new NoopAudit()));
        var ketQuaNoGia = boXuLyVoiThe.handle(new ChangeChiTietHoaDonDoiTuongCommand(
                2001, 3003, "BHYT", auth("DOCTOR", 1), actor("DOCTOR", 1)));
        assertTrue(ketQuaNoGia.isFailure());
        assertEquals("BHYT_PRICE_MISSING", ketQuaNoGia.getErrorCode().orElseThrow());
    }

    static final class TestInvoiceRepo implements IHoaDonRepository {
        private final Map<Integer, HoaDon> anhXaThanhVien = new HashMap<>();
        private final List<PhieuThu> cacPhieuThuThanhVien = new ArrayList<>();
        private final List<PhieuHoanTra> cacPhieuHoanTraThanhVien = new ArrayList<>();
        private CongNoBenhNhan congNoThanhVien;
        private int hoanTraBoDem = 1;

        TestInvoiceRepo(HoaDon inv) {
            anhXaThanhVien.put(inv.getId(), inv);
            int rId = 1;
            for (PhieuThu pt : inv.getPhieuThus()) {
                pt.setId(rId++);
                pt.setMaHoaDon(inv.getId());
                cacPhieuThuThanhVien.add(pt);
            }
        }

        @Override public Optional<HoaDon> findTheoId(int id) { return Optional.ofNullable(anhXaThanhVien.get(id)); }
        @Override public Optional<HoaDon> findTheoSoHoaDon(String s) { return anhXaThanhVien.values().stream().findFirst(); }
        @Override public Optional<HoaDon> getHoaDonTheoLuotKham(int v) { return anhXaThanhVien.values().stream().filter(i -> i.getMaLuotKham() == v).findFirst(); }
        @Override public List<HoaDon> getHoaDonTheoBenhNhan(int p) { return List.copyOf(anhXaThanhVien.values()); }
        @Override public HoaDon luu(HoaDon h) { anhXaThanhVien.put(h.getId(), h); return h; }
        @Override public void savePhieuThu(PhieuThu pt) { cacPhieuThuThanhVien.add(pt); }
        @Override public List<PhieuThu> getPhieuThuTheoHoaDon(int id) { return cacPhieuThuThanhVien.stream().filter(r -> r.getMaHoaDon() == id).toList(); }
        @Override public void savePhieuHoanTra(PhieuHoanTra pht) { if (pht.getId() == null) pht.setId(hoanTraBoDem++); cacPhieuHoanTraThanhVien.add(pht); }
        @Override public List<PhieuHoanTra> getPhieuHoanTraTheoHoaDon(int id) { return cacPhieuHoanTraThanhVien.stream().filter(r -> r.getMaHoaDon() == id).toList(); }
        @Override public void saveCongNo(CongNoBenhNhan c) { this.congNoThanhVien = c; }
        @Override public Optional<CongNoBenhNhan> findCongNoTheoHoaDon(int id) { return Optional.ofNullable(congNoThanhVien); }
        @Override public List<CongNoBenhNhan> getCongNoTheoBenhNhan(int p) { return congNoThanhVien == null ? List.of() : List.of(congNoThanhVien); }
        @Override public List<HoaDon> getTatCa() { return List.copyOf(anhXaThanhVien.values()); }
        @Override public PhanTrangKetQua<HoaDon> getTheoTrang(int p, int s, ITieuChiLoc<HoaDon> spec) { return new PhanTrangKetQua<>(getTatCa(), anhXaThanhVien.size(), p, s); }
        @Override public List<HoaDon> findTheoTieuChi(ITieuChiLoc<HoaDon> spec) { return getTatCa(); }
        @Override public boolean tonTaiTheoTieuChi(ITieuChiLoc<HoaDon> spec) { return !anhXaThanhVien.isEmpty(); }
        @Override public int demTheoTieuChi(ITieuChiLoc<HoaDon> spec) { return anhXaThanhVien.size(); }
        @Override public void them(HoaDon e) { luu(e); }
        @Override public void capNhat(HoaDon e) { luu(e); }
        @Override public void xoa(HoaDon e) { anhXaThanhVien.remove(e.getId()); }
    }

    static final class NoopAudit implements IKiemToanWriteRepository {
        @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
    }
}

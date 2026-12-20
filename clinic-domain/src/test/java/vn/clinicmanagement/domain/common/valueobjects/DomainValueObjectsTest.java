package vn.clinicmanagement.domain.common.valueobjects;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.appointment.LichHen;
import vn.clinicmanagement.domain.appointment.valueobjects.KhungGioHen;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.valueobjects.ThongTinHoaDonDienTu;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.common.exceptions.EMRDaKhoaNgoaiLe;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.examination.SinhHieu;
import vn.clinicmanagement.domain.examination.valueobjects.BenhAnLamSang;
import vn.clinicmanagement.domain.examination.valueobjects.ChiSoSinhHieu;
import vn.clinicmanagement.domain.examination.valueobjects.TrangThaiKhoaEMR;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.valueobjects.ThongTinLuongNhanVien;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.domain.inventory.valueobjects.GiaMatHang;
import vn.clinicmanagement.domain.inventory.valueobjects.NguongTonKho;
import vn.clinicmanagement.domain.inventory.valueobjects.ThongTinDuocLy;
import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.patient.valueobjects.HieuLucTheBHYT;
import vn.clinicmanagement.domain.patient.valueobjects.LienHeKhanCap;
import vn.clinicmanagement.domain.payroll.BangLuong;
import vn.clinicmanagement.domain.payroll.KyLuong;
import vn.clinicmanagement.domain.prescription.ChiTietDonThuoc;
import vn.clinicmanagement.domain.prescription.valueobjects.LieuDungThuoc;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.domain.service.valueobjects.KetQuaCanLamSang;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class DomainValueObjectsTest {

    @Test
    void benhNhanRoundTripsSharedAndPatientValueObjects() {
        BenhNhan bn = new BenhNhan();
        bn.updateHoTen(new HoTen("  Nguyễn ", " Văn An  "));
        bn.updateDiaChi(new DiaChi("120 Đường 30/4", "001", "120 Đường 30/4, Cần Thơ"));
        bn.updateCccd(new GiayToCccd(" 092082001425 ", LocalDate.of(2021, 6, 10), " Cục CS QLHC "));
        bn.updateLienHeKhanCap(new LienHeKhanCap("Nguyễn Thị Hoa", "0918223344"));
        bn.setDienThoai("0901234501");

        assertEquals("Nguyễn Văn An", bn.getHoTen());
        assertEquals("Nguyễn", bn.getHo());
        assertEquals("Văn An", bn.getTen());
        assertEquals("001", bn.getDiaChiVO().maXa());
        assertTrue(bn.getGiayToCccd().hasSoCccd());
        assertEquals("092082001425", bn.getSoCCCD());
        assertEquals("0918223344", bn.getLienHeKhanCap().toDienThoaiSo().getValue());
        assertEquals("0901234501", bn.getDienThoaiSo().getValue());
    }

    @Test
    void baoHiemHieuLucValidatesNgayKhoangAndExpiry() {
        BaoHiem bh = new BaoHiem();
        bh.updateHieuLuc(new HieuLucTheBHYT(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)));

        assertTrue(bh.conHieuLucTai(LocalDate.of(2026, 6, 15)));
        assertFalse(bh.isDaHetHanTai(LocalDate.of(2026, 12, 31)));
        assertTrue(bh.isDaHetHanTai(LocalDate.of(2027, 1, 1)));
        assertThrows(IllegalArgumentException.class,
                () -> new HieuLucTheBHYT(LocalDate.of(2026, 12, 31), LocalDate.of(2026, 1, 1)));
    }

    @Test
    void luotKhamBenhAnLamSangRespectsEmrLock() {
        LuotKham lk = new LuotKham();
        lk.setId(42);
        BenhAnLamSang ba = new BenhAnLamSang("Đau đầu", "3 ngày", "Không", "Không",
                "Tỉnh táo", "Bình thường", "Đau đầu căng thẳng", "Uống thuốc", "Nghỉ ngơi");
        lk.updateBenhAnLamSang(ba);
        assertEquals(ba, lk.getBenhAnLamSang());
        assertFalse(lk.getTrangThaiKhoaEMR().locked());

        lk.setEmrLocked(true);
        assertThrows(EMRDaKhoaNgoaiLe.class, () -> lk.updateBenhAnLamSang(BenhAnLamSang.RONG));
        assertThrows(IllegalArgumentException.class, () -> TrangThaiKhoaEMR.lock(0, "SIG", null));
    }

    @Test
    void hoaDonAndChiTietDonThuocValueObjectsComputeCorrectly() {
        HoaDon hd = new HoaDon();
        hd.setTongTien(new BigDecimal("250000"));
        hd.updateThongTinHddt(new ThongTinHoaDonDienTu("HDDT-001", "TC-999"));
        assertTrue(hd.getThongTinHddt().isDaPhatHanh());
        assertEquals(0, new BigDecimal("250000").compareTo(hd.getTongTienVO().getAmount()));

        ChiTietDonThuoc ct = new ChiTietDonThuoc();
        ct.setSoLuongKe(new BigDecimal("10"));
        ct.setDonGiaKe(new BigDecimal("5000"));
        ct.updateLieuDung(new LieuDungThuoc("Uống", "1 viên/lần", "2 lần/ngày", 5,
                BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ZERO, "Sau ăn"));
        assertTrue(ct.getLieuDungVO().hasChiDanLieu());
        assertEquals(new BigDecimal("2"), ct.getLieuDungVO().tongLieuMotNgay());
        assertEquals(0, new BigDecimal("50000").compareTo(ct.getThanhTienVO().getAmount()));
    }

    @Test
    void nhanVienInventoryAndServiceValueObjectsWorkCorrectly() {
        NhanVien nv = new NhanVien();
        nv.updateHoTen(new HoTen("Lê", "Bác Sĩ"));
        nv.updateThongTinLuong(new ThongTinLuongNhanVien(new BigDecimal("10000000"), new BigDecimal("1.5"), new BigDecimal("2000000")));
        nv.lockTaiKhoan();
        assertFalse(nv.isHoatDong());
        nv.openKhoaTaiKhoan();
        assertTrue(nv.isHoatDong());
        assertEquals(0, new BigDecimal("17000000").compareTo(nv.getThongTinLuong().tongThuNhapCoDinh().getAmount()));

        MatHang mh = new MatHang();
        mh.updateGiaMacDinh(new GiaMatHang(new BigDecimal("8000"), new BigDecimal("12000")));
        mh.updateNguongTonKho(new NguongTonKho(new BigDecimal("10"), new BigDecimal("500")));
        mh.updateThongTinDuocLy(new ThongTinDuocLy("Paracetamol", "500mg", "Viên nén", "Hộp 10 vỉ", "VD-123", "DHG", "Việt Nam"));
        assertEquals(new BigDecimal("4000"), mh.getGiaMacDinhVO().bienLoiNhuan());
        assertTrue(mh.getNguongTonKho().isDuoiNguongToiThieu(new BigDecimal("5")));
        assertEquals("Paracetamol", mh.getThongTinDuocLy().hoatChat());

        TonKho tk = new TonKho();
        tk.setSoLo("LO-01");
        tk.setHanSuDung(LocalDate.of(2026, 12, 20));
        tk.setSoLuongTon(new BigDecimal("25"));
        assertTrue(tk.conDuTon(new BigDecimal("20")));
        assertTrue(tk.getThongTinLoHang().sapHetHanTrongSoNgay(LocalDate.of(2026, 12, 13), 30));
        assertTrue(tk.isDaHetHanTai(LocalDate.of(2026, 12, 25)));

        ChiDinhDichVu cd = new ChiDinhDichVu();
        cd.setSoLuong(new BigDecimal("2"));
        cd.setDonGia(new BigDecimal("150000"));
        cd.updateKetQuaCanLamSang(new KetQuaCanLamSang("Bình thường", "Không phát hiện bất thường", "pacs://img1"));
        assertTrue(cd.getKetQuaCanLamSang().hasKetQua());
        assertEquals(0, new BigDecimal("300000").compareTo(cd.getThanhTienVO().getAmount()));
        assertTrue(cd.hasTheHuy());
        cd.setTrangThai(TrangThaiChiDinhDichVu.DA_CO_KET_QUA);
        assertTrue(cd.isDaHoanThanh());
        assertFalse(cd.hasTheHuy());
    }

    @Test
    void sinhHieuLichHenAndPayrollValueObjectsWorkCorrectly() {
        SinhHieu sh = new SinhHieu();
        sh.updateChiSoSinhHieu(new ChiSoSinhHieu(
                82, new BigDecimal("38.2"), 145, 92, 20,
                new BigDecimal("70"), new BigDecimal("170"), null, new BigDecimal("93")));
        assertEquals(new BigDecimal("24.22"), sh.getBmi());
        assertTrue(sh.getChiSoSinhHieu().isSot());
        assertTrue(sh.getChiSoSinhHieu().isHaOxyMau());
        assertTrue(sh.getChiSoSinhHieu().isTangHuyetAp());

        LocalDateTime t1 = LocalDateTime.of(2026, 12, 14, 9, 0);
        LocalDateTime t2 = LocalDateTime.of(2026, 12, 14, 9, 30);
        LocalDateTime t3 = LocalDateTime.of(2026, 12, 14, 9, 15);
        LocalDateTime t4 = LocalDateTime.of(2026, 12, 14, 9, 45);
        LichHen lh1 = new LichHen();
        lh1.setThoiGianBatDau(t1);
        lh1.setThoiGianKetThuc(t2);
        LichHen lh2 = new LichHen();
        lh2.setThoiGianBatDau(t3);
        lh2.setThoiGianKetThuc(t4);
        assertEquals(30L, lh1.getKhungGioHen().thoiLuongPhut());
        assertTrue(lh1.hasTrungKhungGioVoi(lh2));
        assertThrows(IllegalArgumentException.class, () -> new KhungGioHen(t2, t1));

        BangLuong bl = new BangLuong();
        bl.setLuongCoBan(new BigDecimal("15000000"));
        bl.setHeSoLuong(new BigDecimal("1.2"));
        bl.setTongPhuCap(new BigDecimal("1000000"));
        bl.setTongThuLaoKham(new BigDecimal("2000000"));
        bl.setThucLinh(new BigDecimal("19500000"));
        assertEquals(0, new BigDecimal("21000000").compareTo(bl.getTongHopLuong().tongThuNhapTruocKhauTru().getAmount()));
        assertEquals(0, new BigDecimal("19500000").compareTo(bl.getTongHopLuong().thucLinhVO().getAmount()));

        KyLuong kl = new KyLuong();
        kl.setThang(12);
        kl.setNam(2026);
        kl.setTuNgay(LocalDate.of(2026, 12, 1));
        kl.setDenNgay(LocalDate.of(2026, 12, 31));
        assertEquals("2026-12", kl.getKyThangNam().maKy());
        kl.closeKy();
        assertTrue(kl.isDaChot());
        kl.reopenKy();
        assertFalse(kl.isDaChot());
    }
}

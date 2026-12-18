package vn.clinicmanagement.infrastructure.persistence.reports;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.LoaiBaoCao;
import vn.clinicmanagement.application.inventory.ports.NhaThuocBaoCaoReadPort.XuatNhapTonOptions;
import vn.clinicmanagement.application.reports.ports.PhieuBaoCaoReadConnection.Loai;
import vn.clinicmanagement.application.reports.ports.PhieuBaoCaoReadConnection.Phieu;
import vn.clinicmanagement.application.reports.ports.PhieuBaoCaoReadConnection.TruyVan;
import vn.clinicmanagement.application.reports.get.GetDoanhThuBaoCaoHandler;
import vn.clinicmanagement.application.reports.get.GetDoanhThuBaoCaoQuery;
import vn.clinicmanagement.application.reports.get.GetKhoBaoCaoHandler;
import vn.clinicmanagement.application.reports.get.GetKhoBaoCaoQuery;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.billing.PhieuInVienPhiRepository;
import vn.clinicmanagement.infrastructure.persistence.billing.QuanLyDoanhThuRepository;
import vn.clinicmanagement.infrastructure.persistence.inventory.NhaThuocBaoCaoRepository;

import java.awt.GraphicsEnvironment;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "clinic.qa.reports.sql", matches = "true")
final class BaoCaoGiaoDichSqlServerTest {
    private static final String NHAN = "RQA-" + UUID.randomUUID().toString().substring(0, 8);
    private static final LocalDate NGAY_THANH_VIEN = LocalDate.of(2026, 11, 9);
    private static final LocalDateTime TU_THANH_VIEN = NGAY_THANH_VIEN.atStartOfDay();
    private static final LocalDateTime KET_THUC_THANH_VIEN = NGAY_THANH_VIEN.plusDays(1).atStartOfDay();
    private static final ThongKeBaoCaoRepository THONG_KE = new ThongKeBaoCaoRepository();
    private static int coSoThanhVien, khacCoSoThanhVien, khoaThanhVien, khacKhoaThanhVien, bacSiThanhVien, benhNhanThanhVien;
    private static int luotKhamThanhVien, hongLuotKham, hoaDonThanhVien, saiHoaDon, khoThanhVien2, khacKho, phanTuThanhVien, loThanhVien, phongThanhVien;
    private static int donThuocThanhVien, hoatDongChiDinh, daHuyChiDinh, lichHenThanhVien;

    @BeforeAll
    static void fixture() throws Exception {
        assertTrue(GraphicsEnvironment.isHeadless());
        try (var c = SqlConnection.getConnection()) {
            assertTrue(c.getCatalog().startsWith("clinic_qa_reports_"), "Cần database QA dành riêng cho báo cáo.");
            c.setAutoCommit(false);
            coSoThanhVien = id(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES (?)", NHAN + " A");
            khacCoSoThanhVien = id(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES (?)", NHAN + " B");
            khoaThanhVien = id(c, "INSERT Khoa(tenKhoa,maCoSo) OUTPUT inserted.id VALUES (?,?)", NHAN + " K1", coSoThanhVien);
            khacKhoaThanhVien = id(c, "INSERT Khoa(tenKhoa,maCoSo) OUTPUT inserted.id VALUES (?,?)", NHAN + " K2", coSoThanhVien);
            int khoaB = id(c, "INSERT Khoa(tenKhoa,maCoSo) OUTPUT inserted.id VALUES (?,?)", NHAN + " KB", khacCoSoThanhVien);
            phongThanhVien = id(c, "INSERT PhongKham(tenPhong,maKhoa) OUTPUT inserted.id VALUES (?,?)", NHAN + " P1", khoaThanhVien);
            bacSiThanhVien = id(c, "INSERT NhanVien(maNhanVien,ho,ten,username) OUTPUT inserted.id VALUES (?,N'QA',N'Bác sĩ',?)", NHAN, NHAN);
            benhNhanThanhVien = patient(c, NHAN);
            int saiBenhNhan = patient(c, NHAN + "-XX");
            luotKhamThanhVien = visit(c, coSoThanhVien, khoaThanhVien, NGAY_THANH_VIEN, phongThanhVien);
            int cungCoSo = visit(c, coSoThanhVien, khacKhoaThanhVien, NGAY_THANH_VIEN, null);
            int luotKhamB = visit(c, khacCoSoThanhVien, khoaB, NGAY_THANH_VIEN, null);
            int earlier = visit(c, coSoThanhVien, khoaThanhVien, NGAY_THANH_VIEN.minusDays(1), phongThanhVien);
            int hong = visit(c, coSoThanhVien, khoaThanhVien, NGAY_THANH_VIEN, phongThanhVien);
            hongLuotKham = hong;
            int cancelled = visit(c, coSoThanhVien, khoaThanhVien, NGAY_THANH_VIEN, phongThanhVien);
            write(c, "UPDATE LuotKham SET trangThai='DA_HUY' WHERE id=?", cancelled);
            write(c, "UPDATE LuotKham SET tomTatBenhAn=? WHERE id=?", NHAN + " Tóm tắt BA", luotKhamThanhVien);
            write(c, "INSERT BaoHiem(maBenhNhan,soBaoHiem,loaiBaoHiem,ngayBatDau,ngayHetHan) VALUES (?,?,'BHYT',?,?)",
                    benhNhanThanhVien, NHAN + "-EXP", NGAY_THANH_VIEN.minusYears(2), NGAY_THANH_VIEN.minusDays(1));
            write(c, "INSERT BaoHiem(maBenhNhan,soBaoHiem,loaiBaoHiem,ngayBatDau,ngayHetHan) VALUES (?,?,'BHYT',?,?)",
                    benhNhanThanhVien, NHAN + "-BHYT", NGAY_THANH_VIEN.minusMonths(1), NGAY_THANH_VIEN.plusMonths(6));
            hoaDonThanhVien = invoice(c, luotKhamThanhVien, benhNhanThanhVien, NHAN, 130000, "THANH_TOAN_MOT_PHAN");
            write(c, "UPDATE HoaDon SET soTienBaoHiemChiTra=32000,soTienBenhNhanChiTra=93000,soTienGiamGia=5000,daThanhToan=60000 WHERE id=?", hoaDonThanhVien);
            saiHoaDon = invoice(c, hong, saiBenhNhan, NHAN + " BAD", 900000, "CHO_THANH_TOAN");
            invoice(c, cungCoSo, benhNhanThanhVien, NHAN + " K2", 500000, "CHO_THANH_TOAN");
            invoice(c, cancelled, benhNhanThanhVien, NHAN + " HUY", 700000, "DA_HUY");
            for (int i = 0; i < 2; i++) {
                write(c, "INSERT PhieuThu(maHoaDon,soTien,ngayThu,phuongThuc,nguoiThu) VALUES (?,?,?,?,?)",
                        hoaDonThanhVien, i == 0 ? 20000 : 40000, TU_THANH_VIEN.plusHours(11), i == 0 ? "TIEN_MAT" : "CHUYEN_KHOAN", bacSiThanhVien);
            }
            write(c, "INSERT PhieuThu(maHoaDon,soTien,ngayThu,phuongThuc,nguoiThu,isDeleted) VALUES (?,88888,?,'TIEN_MAT',?,1)",
                    hoaDonThanhVien, TU_THANH_VIEN, bacSiThanhVien);
            write(c, "INSERT PhieuThu(maHoaDon,soTien,ngayThu,phuongThuc,nguoiThu) VALUES (?,77777,?,'TIEN_MAT',?)",
                    saiHoaDon, TU_THANH_VIEN.plusHours(11), bacSiThanhVien);
            line(c, hoaDonThanhVien, "KHAM_BENH", NHAN + " Khám", 40000, 32000, 8000, 0);
            line(c, hoaDonThanhVien, "DON_THUOC", NHAN + " Thuốc", 90000, 0, 85000, 5000);
            line(c, saiHoaDon, "KHAM_BENH", NHAN + " Sai", 900000, 0, 900000, 0);

            int icd = id(c, "INSERT ICD(maICD,tenBenh) OUTPUT inserted.id VALUES (?,?)", NHAN, "ICD tổng hợp");
            for (int id : List.of(luotKhamThanhVien, cungCoSo, luotKhamB, earlier, cancelled)) {
                write(c, "INSERT ChanDoan(maLuotKham,maICD,chanDoanText) VALUES (?,?,N'Chẩn đoán QA')", id, icd);
            }
            khoThanhVien2 = id(c, "INSERT Kho(tenKho,maCoSo,loaiKho) OUTPUT inserted.id VALUES (?,?,'KHO_LE')", NHAN + " kho", coSoThanhVien);
            khacKho = id(c, "INSERT Kho(tenKho,maCoSo,loaiKho) OUTPUT inserted.id VALUES (?,?,'KHO_LE')", NHAN + " kho B", khacCoSoThanhVien);
            phanTuThanhVien = id(c, "INSERT Item(maItem,tenItem,loaiItem,donViCoBan) OUTPUT inserted.id VALUES (?,?,'THUOC',N'Viên')", NHAN, NHAN + " thuốc");
            loThanhVien = stock(c, khoThanhVien2, NHAN + "-1", 8, 1000);
            stock(c, khoThanhVien2, NHAN + "-2", 5, 2000);
            stock(c, khacKho, NHAN + "-B", 1000, 2000);
            int nhaCungCap = id(c, "INSERT NhaCungCap(tenNhaCungCap) OUTPUT inserted.id VALUES (?)", NHAN);
            int phieuThu = id(c, """
                    INSERT PhieuNhapKho(soPhieuNhap,maKho,maNhaCungCap,ngayNhap,tongTien,trangThai,createdBy)
                    OUTPUT inserted.id VALUES (?,?,?,?,10000,'DA_NHAP',?)
                    """, NHAN + "-PN", khoThanhVien2, nhaCungCap, TU_THANH_VIEN.plusHours(8), bacSiThanhVien);
            int banNhap = id(c, """
                    INSERT PhieuNhapKho(soPhieuNhap,maKho,maNhaCungCap,ngayNhap,tongTien,trangThai,createdBy)
                    OUTPUT inserted.id VALUES (?,?,?,?,99000,'TAM',?)
                    """, NHAN + "-TAM", khoThanhVien2, nhaCungCap, TU_THANH_VIEN.plusHours(8), bacSiThanhVien);
            for (int id : List.of(phieuThu, banNhap)) {
                write(c, "INSERT ChiTietNhapKho(maPhieuNhap,maItem,soLo,hanSuDung,soLuong,giaNhap,giaBan) VALUES (?,?,?,?,?,1000,1500)",
                        id, phanTuThanhVien, NHAN + "-1", NGAY_THANH_VIEN.plusYears(1), id == phieuThu ? 10 : 99);
            }
            int xuatKho = id(c, """
                    INSERT PhieuXuatKho(soPhieuXuat,maKhoXuat,ngayXuat,loaiXuat,trangThaiNoiBo,tongTien,createdBy)
                    OUTPUT inserted.id VALUES (?,?,?,'XUAT_LE','DA_XUAT',3000,?)
                    """, NHAN + "-PX", khoThanhVien2, TU_THANH_VIEN.plusHours(15), bacSiThanhVien);
            write(c, "INSERT ChiTietXuatKho(maPhieuXuat,maItem,maTonKho,soLuong,donGia) VALUES (?,?,?,2,1500)", xuatKho, phanTuThanhVien, loThanhVien);
            int daHuyXuatKho = id(c, """
                    INSERT PhieuXuatKho(soPhieuXuat,maKhoXuat,ngayXuat,loaiXuat,trangThaiNoiBo,tongTien,createdBy)
                    OUTPUT inserted.id VALUES (?,?,?,'XUAT_LE','DA_HUY',77000,?)
                    """, NHAN + "-PX-HUY", khoThanhVien2, TU_THANH_VIEN.plusHours(16), bacSiThanhVien);
            write(c, "INSERT ChiTietXuatKho(maPhieuXuat,maItem,maTonKho,soLuong,donGia) VALUES (?,?,?,50,1540)", daHuyXuatKho, phanTuThanhVien, loThanhVien);
            movement(c, 10, 0, 10, TU_THANH_VIEN.plusHours(8), NHAN + "-PN");
            movement(c, -2, 10, 8, TU_THANH_VIEN.plusHours(15), NHAN + "-PX");

            donThuocThanhVien = id(c, """
                    INSERT DonThuoc(maLuotKham,maBacSi,maCoSo,ngayKe,trangThai)
                    OUTPUT inserted.id VALUES (?,?,?,?,'DA_KE')
                    """, luotKhamThanhVien, bacSiThanhVien, coSoThanhVien, TU_THANH_VIEN.plusHours(10));
            write(c, "INSERT ChiTietDonThuoc(maDonThuoc,maItem,soLuongKe,lieuDung) VALUES (?,?,4,N'Sáng 2 chiều 2')",
                    donThuocThanhVien, phanTuThanhVien);
            int dichVu = id(c, "INSERT DanhMucDichVu(maDichVu,tenDichVu,loaiDichVu,donGia) OUTPUT inserted.id VALUES (?,?,'CLS',50000)",
                    NHAN + "-DV", NHAN + " Siêu âm");
            hoatDongChiDinh = id(c, """
                    INSERT ChiDinhDichVu(maLuotKham,maDichVu,maBacSiChiDinh,thoiGianChiDinh,soLuong,donGia,trangThai)
                    OUTPUT inserted.id VALUES (?,?,?,?,1,50000,'CHO_THUC_HIEN')
                    """, luotKhamThanhVien, dichVu, bacSiThanhVien, TU_THANH_VIEN.plusHours(10));
            daHuyChiDinh = id(c, """
                    INSERT ChiDinhDichVu(maLuotKham,maDichVu,maBacSiChiDinh,thoiGianChiDinh,soLuong,donGia,trangThai)
                    OUTPUT inserted.id VALUES (?,?,?,?,1,50000,'DA_HUY')
                    """, luotKhamThanhVien, dichVu, bacSiThanhVien, TU_THANH_VIEN.plusHours(10));
            lichHenThanhVien = id(c, """
                    INSERT LichHen(maBenhNhan,maBacSi,maCoSo,maKhoa,thoiGianBatDau,thoiGianKetThuc,trangThai,lyDo)
                    OUTPUT inserted.id VALUES (?,?,?,?,?,?,'DA_DAT',?)
                    """, benhNhanThanhVien, bacSiThanhVien, coSoThanhVien, khoaThanhVien, TU_THANH_VIEN.plusDays(7), TU_THANH_VIEN.plusDays(7).plusMinutes(30), NHAN + " Tái khám");
            c.commit();
        }
    }

    @Test
    void visitAndIcdReportsOnlyUseTheSelectedDepartmentAndDate() {
        assertAll(
                () -> assertEquals(3, THONG_KE.getVisits(NGAY_THANH_VIEN, NGAY_THANH_VIEN, coSoThanhVien, khoaThanhVien).size()),
                () -> assertEquals("1", THONG_KE.getIcd10Statistics(NGAY_THANH_VIEN, NGAY_THANH_VIEN, coSoThanhVien, khoaThanhVien).get(0)[3]),
                () -> assertEquals("1", THONG_KE.getIcd10Statistics(NGAY_THANH_VIEN, NGAY_THANH_VIEN, coSoThanhVien, khoaThanhVien).get(0)[4]),
                () -> assertEquals("2", THONG_KE.getDoctorPerformanceStatistics(NGAY_THANH_VIEN, NGAY_THANH_VIEN, coSoThanhVien, khoaThanhVien).get(0)[4]));
    }

    @Test
    void revenueMatchesBilledLinesAndTenderSource() {
        var thucTe = new GetDoanhThuBaoCaoHandler(THONG_KE)
                .handle(new GetDoanhThuBaoCaoQuery(context(), NGAY_THANH_VIEN, NGAY_THANH_VIEN)).valueOrThrow();
        assertEquals(1, thucTe.getTotalInvoices());
        money(130000, thucTe.getTotalRevenue());
        var cacHoaDon = THONG_KE.getInvoices(NGAY_THANH_VIEN, NGAY_THANH_VIEN, coSoThanhVien, khoaThanhVien);
        var tieuDe = cacHoaDon.get(0);
        assertEquals(hoaDonThanhVien, tieuDe.getId().intValue());
        money(5000, tieuDe.getSoTienGiamGia());
        assertEquals(2, tieuDe.getChiTietHoaDons().size());
        money(60000, tieuDe.getPhieuThus().stream().map(p -> p.getSoTien()).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    @Test
    void stockSnapshotOnlyContainsTheFacilityOfTheSession() {
        var ketQua = new GetKhoBaoCaoHandler(THONG_KE).handle(new GetKhoBaoCaoQuery(context(), null)).valueOrThrow();
        money(13, ketQua.getTotalStockQuantity());
        money(18000, ketQua.getTotalStockValue());
        money(0, new GetKhoBaoCaoHandler(THONG_KE).handle(new GetKhoBaoCaoQuery(context(), khacKho))
                .valueOrThrow().getTotalStockQuantity());
    }

    @Test
    void invoiceRegisterAndPrintedPayerSplitsMatchStoredRows() {
        var cacDong = new PhieuBaoCaoRepository().load(scope(), Loai.HOA_DON);
        assertTrue(cacDong.stream().anyMatch(p -> p.id() == hoaDonThanhVien));
        assertFalse(cacDong.stream().anyMatch(p -> p.id() == saiHoaDon));
        var hoaDon = PhieuInVienPhiRepository.load(luotKhamThanhVien, coSoThanhVien, khoaThanhVien);
        assertNotNull(hoaDon);
        money(130000, hoaDon.tongSoTien());
        assertNull(PhieuInVienPhiRepository.load(luotKhamThanhVien, khacCoSoThanhVien, null));
        var daInDichVu = hoaDon.cacDongChiPhi().stream().filter(r -> r.noiDung().equals(NHAN + " Khám")).findFirst().orElseThrow();
        var daInThuoc = hoaDon.cacDongChiPhi().stream().filter(r -> r.noiDung().equals(NHAN + " Thuốc")).findFirst().orElseThrow();
        assertEquals("32000", digits(daInDichVu.soTienQuyBHYTDaTra()));
        assertEquals("0", digits(daInThuoc.soTienQuyBHYTDaTra()));
        assertEquals("85000", digits(daInThuoc.soTienTuChiTra()));
    }

    @Test
    void billingBreakdownsUseValidInvoicesAndCorrectRoomCatalog() {
        var doanhThu = new QuanLyDoanhThuRepository(connections());
        assertTrue(doanhThu.listClinicRooms(coSoThanhVien).stream().anyMatch(option -> option.id() == phongThanhVien));
        var cacDongChiTiet = doanhThu.listServiceTypeReport(coSoThanhVien, TU_THANH_VIEN, KET_THUC_THANH_VIEN.minusNanos(100), phongThanhVien, null, null, false, false);
        assertEquals(2, cacDongChiTiet.size());
        assertTrue(doanhThu.listService019Report(coSoThanhVien, 2, TU_THANH_VIEN, KET_THUC_THANH_VIEN.minusNanos(100)).stream()
                .noneMatch(line -> line.serviceName().equals(NHAN + " Sai")));

        var cacLuotKham = doanhThu.listVisits(coSoThanhVien, false, TU_THANH_VIEN, KET_THUC_THANH_VIEN.minusNanos(100));
        var dongHong = cacLuotKham.stream().filter(v -> v.visitId() == hongLuotKham).findFirst().orElseThrow();
        money(0, dongHong.totalCost());

        var cacPhieuThu = doanhThu.listReceiptReport(coSoThanhVien, true, 0, TU_THANH_VIEN, KET_THUC_THANH_VIEN.minusNanos(100), 0);
        assertEquals(2, cacPhieuThu.size());
        money(60000, cacPhieuThu.stream().map(r -> r.amount()).reduce(BigDecimal.ZERO, BigDecimal::add));

        var cacDongPhong = doanhThu.listRoomReport(coSoThanhVien, TU_THANH_VIEN, KET_THUC_THANH_VIEN.minusNanos(100), phongThanhVien, false, true, false);
        assertEquals(2, cacDongPhong.size());
        var dongHopLePhong = cacDongPhong.stream().filter(r -> r.visitId() == luotKhamThanhVien).findFirst().orElseThrow();
        money(130000, dongHopLePhong.amount());
        money(60000, dongHopLePhong.paid());

        var tongHop = doanhThu.getClinicSummary(coSoThanhVien, TU_THANH_VIEN, KET_THUC_THANH_VIEN.minusNanos(100));
        assertEquals(3, tongHop.visitCount());
        money(630000, tongHop.totalRevenue());
        money(60000, tongHop.totalCollected());
    }

    @Test
    void pharmacyMovementAndPrintOnlyUsePostedQuantitiesOnce() {
        var nhaThuoc = new NhaThuocBaoCaoRepository(connections());
        var thuGon = nhaThuoc.getReport(LoaiBaoCao.XUAT_NHAP_TON, coSoThanhVien, khoThanhVien2, TU_THANH_VIEN, KET_THUC_THANH_VIEN);
        assertEquals(1, thuGon.rows().size());
        money(10, (BigDecimal) thuGon.rows().get(0).get(3));
        var tach = new XuatNhapTonOptions("NONE", "CODE", false, true, false, "ALL",
                false, null, List.of(khoThanhVien2), "", "", "");
        var daIn = nhaThuoc.getXuatNhapTonPrintData(coSoThanhVien, khoThanhVien2, TU_THANH_VIEN, KET_THUC_THANH_VIEN, tach);
        money(10, daIn.rows().stream().map(row -> row.importQty()).reduce(BigDecimal.ZERO, BigDecimal::add));
        money(2, daIn.rows().stream().map(row -> row.exportQty()).reduce(BigDecimal.ZERO, BigDecimal::add));
        money(13, daIn.rows().stream().map(row -> row.closingQty()).reduce(BigDecimal.ZERO, BigDecimal::add));

        var phienBan = nhaThuoc.getReport(LoaiBaoCao.DOANH_THU_NHA_THUOC, coSoThanhVien, khoThanhVien2, TU_THANH_VIEN, KET_THUC_THANH_VIEN);
        assertEquals(1, phienBan.rows().size());
        money(3000, (BigDecimal) phienBan.rows().get(0).get(4));

        var loiNhuan = nhaThuoc.getReport(LoaiBaoCao.LOI_NHUAN_NHA_THUOC, coSoThanhVien, khoThanhVien2, TU_THANH_VIEN, KET_THUC_THANH_VIEN);
        assertEquals(1, loiNhuan.rows().size());
        money(3000, (BigDecimal) loiNhuan.rows().get(0).get(4));
        money(2000, (BigDecimal) loiNhuan.rows().get(0).get(5));
        money(1000, (BigDecimal) loiNhuan.rows().get(0).get(6));

        var cacLanNhap = nhaThuoc.getReport(LoaiBaoCao.PHIEU_NHAP_NCC, coSoThanhVien, khoThanhVien2, TU_THANH_VIEN, KET_THUC_THANH_VIEN);
        assertEquals(1, cacLanNhap.rows().size());
        money(10000, (BigDecimal) cacLanNhap.rows().get(0).get(5));

        var cacDongChiTietNhap = nhaThuoc.getReport(LoaiBaoCao.THUOC_NHAP_NCC, coSoThanhVien, khoThanhVien2, TU_THANH_VIEN, KET_THUC_THANH_VIEN);
        assertEquals(1, cacDongChiTietNhap.rows().size());
        money(10, (BigDecimal) cacDongChiTietNhap.rows().get(0).get(8));

        var xuatKhoCacPhieu = nhaThuoc.getReport(LoaiBaoCao.XUAT_THUOC_THEO_PHIEU, coSoThanhVien, khoThanhVien2, TU_THANH_VIEN, KET_THUC_THANH_VIEN);
        assertEquals(1, xuatKhoCacPhieu.rows().size());
        money(3000, (BigDecimal) xuatKhoCacPhieu.rows().get(0).get(6));

        var cacDongBanHang = nhaThuoc.getReport(LoaiBaoCao.XUAT_BAN_HANG, coSoThanhVien, khoThanhVien2, TU_THANH_VIEN, KET_THUC_THANH_VIEN);
        assertEquals(1, cacDongBanHang.rows().size());
        money(3000, (BigDecimal) cacDongBanHang.rows().get(0).get(8));
    }

    @Test
    void clinicalPrintsMatchScopedSourceAndExcludeCancelledOrExpiredData() {
        var phamViSaiCoSo = new TruyVan(TU_THANH_VIEN, KET_THUC_THANH_VIEN, khacCoSoThanhVien, null);
        var phamViSaiKhoa = new TruyVan(TU_THANH_VIEN, KET_THUC_THANH_VIEN, coSoThanhVien, khacKhoaThanhVien);

        var donThuocPhieu = ticket(Loai.DON_THUOC, donThuocThanhVien, luotKhamThanhVien);
        var rx = PhieuInLamSangRepository.loadPrescriptionData(donThuocPhieu, scope());
        assertEquals(NHAN + "-BHYT", rx.bhyt());
        assertEquals(1, rx.thuoc().size());
        assertEquals("4", rx.thuoc().get(0).soLuong());
        assertThrows(IllegalStateException.class, () -> PhieuInLamSangRepository.loadPrescriptionData(donThuocPhieu, phamViSaiCoSo));

        var chiDinhPhieu = ticket(Loai.CHI_DINH, hoatDongChiDinh, luotKhamThanhVien);
        var chiDinh = PhieuInLamSangRepository.loadClinicalOrderData(chiDinhPhieu, scope());
        assertEquals(NHAN, chiDinh.maHoaDon());
        assertEquals(NHAN + "-BHYT", chiDinh.theBHYTBenhNhan());
        assertEquals(1, chiDinh.cacMatHang().size());
        assertThrows(IllegalStateException.class,
                () -> PhieuInLamSangRepository.loadClinicalOrderData(ticket(Loai.CHI_DINH, daHuyChiDinh, luotKhamThanhVien), scope()));
        assertThrows(IllegalStateException.class,
                () -> PhieuInLamSangRepository.loadClinicalOrderData(chiDinhPhieu, phamViSaiKhoa));

        var phieuBenhAn = ticket(Loai.KHAM_BENH, luotKhamThanhVien, luotKhamThanhVien);
        var mr = PhieuInLamSangRepository.loadMedicalRecordData(phieuBenhAn, scope());
        assertEquals(NHAN + "-BHYT", mr.bhyt());
        assertEquals(NHAN + " Tóm tắt BA", mr.tomTat());
        assertThrows(IllegalStateException.class, () -> PhieuInLamSangRepository.loadMedicalRecordData(phieuBenhAn, phamViSaiKhoa));

        var lichHenPhieu = ticket(Loai.LICH_HEN, lichHenThanhVien, 0);
        var appt = PhieuInLamSangRepository.loadAppointment(lichHenPhieu, scope());
        assertEquals(NHAN + " Tái khám", appt.instructions());
        assertThrows(IllegalStateException.class, () -> PhieuInLamSangRepository.loadAppointment(lichHenPhieu, phamViSaiCoSo));
    }

    private static Phieu ticket(Loai type, int id, int visitId) {
        return new Phieu(type, id, visitId, String.valueOf(id), TU_THANH_VIEN.plusHours(10), "", NHAN, "", "", "", "", null, null, java.util.Map.of());
    }

    private static PhanQuyenNguCanh context() {
        return new PhanQuyenNguCanh(bacSiThanhVien, 1, "ADMIN", coSoThanhVien, khoaThanhVien, UUID.randomUUID());
    }

    private static TruyVan scope() {
        return new TruyVan(TU_THANH_VIEN, KET_THUC_THANH_VIEN, coSoThanhVien, khoaThanhVien);
    }

    private static JdbcConnectionProvider connections() {
        return new JdbcConnectionProvider(new JdbcGiaoDichQuanLy());
    }

    private static int patient(Connection c, String code) throws Exception {
        return id(c, "INSERT BenhNhan(maBenhNhanFormat,ho,ten,ngaySinh) OUTPUT inserted.id VALUES (?,N'QA',N'Bệnh nhân','1990-01-01')", code);
    }

    private static int visit(Connection c, int loc, int dept, LocalDate d, Integer roomId) throws Exception {
        return id(c, """
                INSERT LuotKham(maBenhNhan,maBacSi,maCoSo,maKhoa,maPhongKham,ngayKham,thoiGianTiepNhan,
                                thoiGianBatDauKham,thoiGianKetThucKham,trangThai,doiTuongKham)
                OUTPUT inserted.id VALUES(?,?,?,?,?,?,?,?,?,'HOAN_THANH','BHYT')
                """, benhNhanThanhVien, bacSiThanhVien, loc, dept, roomId, d, d.atTime(8,0), d.atTime(8,10), d.atTime(8,30));
    }

    private static int invoice(Connection c, int encounter, int billedPatient, String code, int amount, String status) throws Exception {
        return id(c, """
                INSERT HoaDon(soHoaDon,maLuotKham,maBenhNhan,maCoSo,ngayLap,tongTien,trangThai)
                OUTPUT inserted.id VALUES(?,?,?,?,?,?,?)
                """, code, encounter, billedPatient, coSoThanhVien, TU_THANH_VIEN.plusHours(9), amount, status);
    }

    private static void line(Connection c, int invoiceId, String type, String desc, int price, int bh, int pay, int discount) throws Exception {
        write(c, """
                INSERT ChiTietHoaDon(maHoaDon,loaiDoiTuong,maDoiTuong,moTa,soLuong,donGia,
                                     doiTuongThanhToan,giaBHYT,tyLeHuong,soTienBHYT,soTienBenhNhan,soTienMienGiam)
                VALUES (?,?,1,?,1,?,?,?,?,?,?,?)
                """, invoiceId, type, desc, price, bh > 0 ? "BHYT" : "THU_PHI", bh > 0 ? price : 0, bh > 0 ? 80 : 0, bh, pay, discount);
    }

    private static int stock(Connection c, int warehouseId, String batch, int qty, int price) throws Exception {
        return id(c, """
                INSERT TonKho(maKho,maItem,soLo,hanSuDung,soLuongTon,giaNhap,giaBan,createdAt)
                OUTPUT inserted.id VALUES(?,?,?,?,?,?,?,?)
                """, warehouseId, phanTuThanhVien, batch, NGAY_THANH_VIEN.plusYears(1), qty, price, price + 500, TU_THANH_VIEN.minusDays(30));
    }

    private static void movement(Connection c, int qty, int before, int after, LocalDateTime time, String document) throws Exception {
        write(c, """
                INSERT InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,
                                            tonTruocKhiThayDoi,tonSauKhiThayDoi,thoiGian,maChungTu)
                VALUES(?,?,?,?,?,?,?,?,?)
                """, khoThanhVien2, phanTuThanhVien, loThanhVien, qty > 0 ? "NHAP_KHO" : "XUAT_LE", qty, before, after, time, document);
    }

    private static int id(Connection c, String sql, Object... args) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) lenhTruyVan.setObject(i+1, args[i]);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                assertTrue(ketQuaTruyVan.next());
                return ketQuaTruyVan.getInt(1);
            }
        }
    }

    private static void write(Connection c, String sql, Object... args) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) lenhTruyVan.setObject(i+1, args[i]);
            lenhTruyVan.executeUpdate();
        }
    }

    private static void money(long expected, BigDecimal actual) {
        assertEquals(0, BigDecimal.valueOf(expected).compareTo(actual), actual.toPlainString());
    }

    private static String digits(String value) {
        return value.replaceAll("[^0-9]", "");
    }
}

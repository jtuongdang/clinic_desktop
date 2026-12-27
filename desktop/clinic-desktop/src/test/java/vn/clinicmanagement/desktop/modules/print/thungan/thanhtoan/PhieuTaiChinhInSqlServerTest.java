package vn.clinicmanagement.desktop.modules.print.thungan.thanhtoan;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong.ActiveSession;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reports.print.BaoCaoMau;
import vn.clinicmanagement.application.reports.print.BaoCaoPhieuTaiChinhDichVu;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository;
import vn.clinicmanagement.desktop.modules.reports.components.DuLieuBaoCaoKhung;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Loai;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.PhieuTaiChinhIn;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.baocao.PhieuBaoCaoRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.awt.print.Printable;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Loai.PHIEU_HOAN_TRA;
import static vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Loai.PHIEU_THU;

@EnabledIfSystemProperty(named = "clinic.qa.sql.enabled", matches = "true")
class PhieuTaiChinhInSqlServerTest {
    private static final String MA_KIEM_THU = UUID.randomUUID().toString().substring(0, 6).toUpperCase(java.util.Locale.ROOT);
    private static final String HOA_DON_THANH_VIEN = "HD-QA-" + MA_KIEM_THU;
    private static final String BENH_NHAN = "BN-QA-" + MA_KIEM_THU;
    private static final String TEN_CO_SO = "Phòng khám Kiểm thử QA";
    private static final String TEN_KHOA = "Khoa Khám bệnh";
    private static final String GHI_CHU_PHIEU_THU = "Thu đợt 1 cho hóa đơn khám ngoại trú.";
    private static final String GHI_CHU_HOAN_TRA = "Hoàn khoản chênh lệch sau khi đối soát viện phí.";
    private static final LocalDateTime THOI_GIAN_PHIEU_THU = LocalDateTime.of(2026, 12, 12, 9, 15, 20);
    private static final LocalDateTime THOI_GIAN_HOAN_TRA = LocalDateTime.of(2026, 12, 12, 10, 35, 10);
    private static final List<Loai> PHIEU_CAC_LOAI = List.of(PHIEU_THU, PHIEU_HOAN_TRA);
    private static int coSoThanhVien, khacCoSoThanhVien, khoaThanhVien, khacKhoaThanhVien, benNgoaiKhoaThanhVien;
    private static int luotKhamThanhVien, phieuThuThanhVien, hoanTraThanhVien, daXoaPhieuThu, hongHoanTra, thuHaiPhieuThu, thuHaiHoanTra;

    @BeforeAll
    static void seed() throws SQLException {
        assertTrue(GraphicsEnvironment.isHeadless(), "Use a headless JVM.");
        String url = System.getenv().getOrDefault("DB_URL", "");
        if (!url.matches("jdbc:sqlserver://127\\.0\\.0\\.1:[0-9]+;databaseName=clinic_qa_[a-z0-9_]+;.*")
                || System.getenv().containsKey("DB_CONNECTION_STRING")) {
            throw new IllegalStateException("Use a dedicated loopback clinic_qa_ database.");
        }
        try (Connection c = SqlConnection.getConnection();
             var stmt = c.prepareStatement("SELECT DB_NAME()");
             var ketQua = stmt.executeQuery()) {
            assertTrue(ketQua.next() && ketQua.getString(1).matches("clinic_qa_[a-z0-9_]+"));
            c.setAutoCommit(false);
            coSoThanhVien = insert(c, "INSERT CoSo (tenCoSo) OUTPUT INSERTED.id VALUES (?)", TEN_CO_SO);
            khacCoSoThanhVien = insert(c, "INSERT CoSo (tenCoSo) OUTPUT INSERTED.id VALUES (N'Cơ sở QA 2')");
            khoaThanhVien = department(c, coSoThanhVien, TEN_KHOA);
            khacKhoaThanhVien = department(c, coSoThanhVien, "Khoa QA 2");
            benNgoaiKhoaThanhVien = department(c, khacCoSoThanhVien, "Khoa cơ sở QA 2");
            assign(c, 1, coSoThanhVien, khoaThanhVien);
            execute(c, "INSERT NhanVienKhoa (maNhanVien, maKhoa) VALUES (1, ?)", khacKhoaThanhVien);
            assign(c, 1, khacCoSoThanhVien, benNgoaiKhoaThanhVien);
            assign(c, 2, coSoThanhVien, khoaThanhVien);
            execute(c, """
                    INSERT MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
                    SELECT 2, 'BAO_CAO', 'XEM', 'KHOA_PHONG', 1
                    WHERE NOT EXISTS (SELECT 1 FROM MaTranPhanQuyen
                        WHERE maVaiTro=2 AND phanHe='BAO_CAO' AND hanhDong='XEM' AND isDeleted=0)
                    """);

            int benhNhan = insert(c, """
                    INSERT BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh) OUTPUT INSERTED.id
                    VALUES (?, N'Bệnh nhân', N'Mẫu QA', '1980-01-01')
                    """, BENH_NHAN);
            int thuNgan = insert(c, """
                    INSERT NhanVien (maNhanVien, ho, ten, username) OUTPUT INSERTED.id
                    VALUES (?, N'Thu ngân', N'Mẫu QA', ?)
                    """, "NV-QA-" + MA_KIEM_THU, "voucher-qa-" + MA_KIEM_THU);
            luotKhamThanhVien = insertVisit(c, benhNhan);
            int hoaDon = invoice(c, HOA_DON_THANH_VIEN, luotKhamThanhVien, benhNhan);
            phieuThuThanhVien = insert(c, """
                    INSERT PhieuThu (maHoaDon, soTien, ngayThu, phuongThuc, nguoiThu, ghiChu)
                    OUTPUT INSERTED.id VALUES (?, 325000.75, ?, 'CHUYEN_KHOAN', ?, ?)
                    """, hoaDon, THOI_GIAN_PHIEU_THU, thuNgan, GHI_CHU_PHIEU_THU);
            thuHaiPhieuThu = insert(c, """
                    INSERT PhieuThu (maHoaDon, soTien, ngayThu, phuongThuc, nguoiThu, ghiChu)
                    OUTPUT INSERTED.id VALUES (?, 175000.25, ?, 'TIEN_MAT', ?, N'Thu đợt 2.')
                    """, hoaDon, THOI_GIAN_PHIEU_THU.plusMinutes(10), thuNgan);
            hoanTraThanhVien = insert(c, """
                    INSERT PhieuHoanTra (maHoaDon, soTien, ngayHoan, phuongThuc, nguoiHoan, lyDo)
                    OUTPUT INSERTED.id VALUES (?, 45000.50, ?, 'CHUYEN_KHOAN', ?, ?)
                    """, hoaDon, THOI_GIAN_HOAN_TRA, thuNgan, GHI_CHU_HOAN_TRA);
            thuHaiHoanTra = insert(c, """
                    INSERT PhieuHoanTra (maHoaDon, soTien, ngayHoan, phuongThuc, nguoiHoan, lyDo)
                    OUTPUT INSERTED.id VALUES (?, 10000.25, ?, 'TIEN_MAT', ?, ?)
                    """, hoaDon, THOI_GIAN_HOAN_TRA.plusMinutes(10), thuNgan,
                    "Điều chỉnh khoản thu sau đối soát. ".repeat(13) + "Kết thúc ghi chú.");
            daXoaPhieuThu = insert(c, """
                    INSERT PhieuThu (maHoaDon, soTien, ngayThu, nguoiThu, isDeleted)
                    OUTPUT INSERTED.id VALUES (?, 100, ?, ?, 1)
                    """, hoaDon, THOI_GIAN_PHIEU_THU, thuNgan);
            int khacBenhNhan = insert(c, """
                    INSERT BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh) OUTPUT INSERTED.id
                    VALUES (?, N'Hồ sơ', N'QA sai liên kết', '1980-01-01')
                    """, BENH_NHAN + "-X");
            int hongHoaDon = invoice(c, HOA_DON_THANH_VIEN + "-X", insertVisit(c, benhNhan), khacBenhNhan);
            hongHoanTra = insert(c, """
                    INSERT PhieuHoanTra (maHoaDon, soTien, ngayHoan, nguoiHoan)
                    OUTPUT INSERTED.id VALUES (?, 200, ?, ?)
                    """, hongHoaDon, THOI_GIAN_HOAN_TRA, thuNgan);
            c.commit();
        }
    }

    @Test
    void receiptPrintUsesEveryFieldFromTheSelectedSqlVoucher() throws IOException {
        var nguoiThucHien = admin(coSoThanhVien, khoaThanhVien);
        var cacBaoCao = service(nguoiThucHien);
        var chiTiet = cacBaoCao.prepareInPhieu(nguoiThucHien, PHIEU_THU, phieuThuThanhVien);
        assertEquals(cacBaoCao.xemPhieu(nguoiThucHien, PHIEU_THU, phieuThuThanhVien), chiTiet);
        assertCommon(chiTiet, phieuThuThanhVien, THOI_GIAN_PHIEU_THU, "CHUYEN_KHOAN", new BigDecimal("325000.75"));
        var tuoiBenhNhan = new PhieuTaiChinhTrangIn(chiTiet);
        assertEquals("PHIẾU THU TIỀN", tuoiBenhNhan.title());
        assertEquals("Mã phiếu: PT-" + phieuThuThanhVien, tuoiBenhNhan.code());
        assertEquals("09:15:20, ngày 12 tháng 12 năm 2026", tuoiBenhNhan.date());
        assertEquals(new PhieuTaiChinhTrangIn.Field("Số tiền thu", "325.000,75 ₫"), tuoiBenhNhan.amount());
        assertEquals("Ba trăm hai mươi lăm nghìn đồng và bảy mươi lăm xu", tuoiBenhNhan.amountInWords());
        assertEquals(fields("Người thu tiền"), tuoiBenhNhan.fields());
        assertEquals(new PhieuTaiChinhTrangIn.Field("Ghi chú", GHI_CHU_PHIEU_THU), tuoiBenhNhan.note());
        var thuHai = cacBaoCao.prepareInPhieu(nguoiThucHien, PHIEU_THU, thuHaiPhieuThu);
        assertCommon(thuHai, thuHaiPhieuThu, THOI_GIAN_PHIEU_THU.plusMinutes(10), "TIEN_MAT", new BigDecimal("175000.25"));
        assertEquals("Thu đợt 2.", thuHai.phieu().chiTiet().get("Ghi chú"));
        verifyPage(tuoiBenhNhan, "mau-phieu-thu-qa.png");
    }

    @Test
    void refundPrintUsesTheSelectedRefundAndWrapsLongReasons() throws IOException {
        var nguoiThucHien = admin(coSoThanhVien, khoaThanhVien);
        var cacBaoCao = service(nguoiThucHien);
        var chiTiet = cacBaoCao.prepareInPhieu(nguoiThucHien, PHIEU_HOAN_TRA, hoanTraThanhVien);
        assertEquals(cacBaoCao.xemPhieu(nguoiThucHien, PHIEU_HOAN_TRA, hoanTraThanhVien), chiTiet);
        assertCommon(chiTiet, hoanTraThanhVien, THOI_GIAN_HOAN_TRA, "CHUYEN_KHOAN", new BigDecimal("45000.50"));
        var tuoiBenhNhan = new PhieuTaiChinhTrangIn(chiTiet);
        assertEquals("PHIẾU HOÀN TIỀN", tuoiBenhNhan.title());
        assertEquals("Mã phiếu: HT-" + hoanTraThanhVien, tuoiBenhNhan.code());
        assertEquals("10:35:10, ngày 12 tháng 12 năm 2026", tuoiBenhNhan.date());
        assertEquals(new PhieuTaiChinhTrangIn.Field("Số tiền hoàn", "45.000,50 ₫"), tuoiBenhNhan.amount());
        assertEquals("Bốn mươi lăm nghìn đồng và năm mươi xu", tuoiBenhNhan.amountInWords());
        assertEquals(fields("Người hoàn tiền"), tuoiBenhNhan.fields());
        assertEquals(new PhieuTaiChinhTrangIn.Field("Lý do hoàn", GHI_CHU_HOAN_TRA), tuoiBenhNhan.note());
        var thuHai = cacBaoCao.prepareInPhieu(nguoiThucHien, PHIEU_HOAN_TRA, thuHaiHoanTra);
        assertCommon(thuHai, thuHaiHoanTra, THOI_GIAN_HOAN_TRA.plusMinutes(10), "TIEN_MAT", new BigDecimal("10000.25"));
        var daiTuoiBenhNhan = new PhieuTaiChinhTrangIn(thuHai);
        assertTrue(daiTuoiBenhNhan.note().value().endsWith("Kết thúc ghi chú."));
        verifyPage(daiTuoiBenhNhan, null);
        verifyPage(tuoiBenhNhan, "mau-phieu-hoan-qa.png");
    }

    @Test
    void administratorCanOnlyViewAndPrintTheExactIdInTheSelectedScope() {
        for (var nguoiThucHien : List.of(admin(coSoThanhVien, khacKhoaThanhVien), admin(khacCoSoThanhVien, benNgoaiKhoaThanhVien))) {
            var cacBaoCao = service(nguoiThucHien);
            assertDoesNotThrow(() -> cacBaoCao.checkIn(nguoiThucHien));
            for (Loai loai : PHIEU_CAC_LOAI) {
                int id = idFor(loai);
                assertThrows(NoSuchElementException.class, () -> cacBaoCao.xemPhieu(nguoiThucHien, loai, id));
                assertThrows(NoSuchElementException.class, () -> cacBaoCao.prepareInPhieu(nguoiThucHien, loai, id));
            }
        }
    }

    @Test
    void viewOnlyGrantCanPreviewBothTypesAndCannotPreparePrinting() {
        var nguoiThucHien = new PhanQuyenNguCanh(2, 2, "DOCTOR", coSoThanhVien, khoaThanhVien, UUID.randomUUID());
        var cacBaoCao = service(nguoiThucHien);
        for (Loai loai : PHIEU_CAC_LOAI) {
            int id = idFor(loai);
            assertEquals(id, cacBaoCao.xemPhieu(nguoiThucHien, loai, id).phieu().id());
            assertThrows(SecurityException.class, () -> cacBaoCao.prepareInPhieu(nguoiThucHien, loai, id));
        }
    }

    @Test
    void revokingPrintAfterPreviewAndChangingSessionStopPrinting() throws SQLException {
        var nguoiThucHien = admin(coSoThanhVien, khoaThanhVien);
        var cacBaoCao = service(nguoiThucHien);
        var phienKhac = admin(coSoThanhVien, khoaThanhVien);
        for (Loai loai : PHIEU_CAC_LOAI) {
            assertEquals(idFor(loai), cacBaoCao.xemPhieu(nguoiThucHien, loai, idFor(loai)).phieu().id());
            assertThrows(SecurityException.class, () -> cacBaoCao.prepareInPhieu(phienKhac, loai, idFor(loai)));
        }
        try (Connection c = SqlConnection.getConnection()) {
            String chinhSua = "UPDATE MaTranPhanQuyen SET duocPhep=? "
                    + "WHERE maVaiTro=1 AND phanHe='BAO_CAO' AND hanhDong='IN' AND isDeleted=0";
            execute(c, chinhSua, false);
            try {
                for (Loai loai : PHIEU_CAC_LOAI) {
                    assertEquals(idFor(loai), cacBaoCao.xemPhieu(nguoiThucHien, loai, idFor(loai)).phieu().id());
                    assertThrows(SecurityException.class, () -> cacBaoCao.prepareInPhieu(nguoiThucHien, loai, idFor(loai)));
                }
            } finally {
                execute(c, chinhSua, true);
            }
        }
    }

    @Test
    void rejectsDeletedMissingAndInconsistentVouchers() {
        var nguoiThucHien = admin(coSoThanhVien, khoaThanhVien);
        var cacBaoCao = service(nguoiThucHien);
        assertThrows(NoSuchElementException.class, () -> cacBaoCao.xemPhieu(nguoiThucHien, PHIEU_THU, daXoaPhieuThu));
        assertThrows(NoSuchElementException.class, () -> cacBaoCao.prepareInPhieu(nguoiThucHien, PHIEU_THU, daXoaPhieuThu));
        assertThrows(NoSuchElementException.class, () -> cacBaoCao.xemPhieu(nguoiThucHien, PHIEU_HOAN_TRA, hongHoanTra));
        assertThrows(NoSuchElementException.class, () -> cacBaoCao.prepareInPhieu(nguoiThucHien, PHIEU_HOAN_TRA, hongHoanTra));
        assertThrows(NoSuchElementException.class, () -> cacBaoCao.prepareInPhieu(nguoiThucHien, PHIEU_THU, Integer.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> cacBaoCao.prepareInPhieu(nguoiThucHien, Loai.HOA_DON, phieuThuThanhVien));
    }

    @Test
    void previewButtonLoadsTheSelectedFilteredVoucherFromSqlOffTheEdt() throws Exception {
        var nguoiThucHien = admin(coSoThanhVien, khoaThanhVien);
        var opened = new AtomicReference<PhieuTaiChinhIn>();
        var khoLuuTru = new PhieuBaoCaoRepository();
        IPhieuBaoCaoRepository observed = new IPhieuBaoCaoRepository() {
            @Override public List<Phieu> loadDuLieuBaoCao(TruyVan query) {
                return khoLuuTru.loadDuLieuBaoCao(query);
            }

            @Override public List<Phieu> loadDuLieuBaoCao(TruyVan query, Loai type) {
                return khoLuuTru.loadDuLieuBaoCao(query, type);
            }

            @Override
            public Optional<PhieuTaiChinhIn> findPhieuTaiChinhTheoLoai(Loai type, int id, int facilityId, Integer departmentId) {
                assertFalse(SwingUtilities.isEventDispatchThread());
                var chiTiet = khoLuuTru.findPhieuTaiChinhTheoLoai(type, id, facilityId, departmentId);
                chiTiet.ifPresent(opened::set);
                return chiTiet;
            }
        };
        var bangDieuKhienThamChieu = new AtomicReference<DuLieuBaoCaoKhung>();
        SwingUtilities.invokeAndWait(() -> bangDieuKhienThamChieu.set(new DuLieuBaoCaoKhung(
                observed, service(nguoiThucHien, observed), () -> nguoiThucHien, () -> {})));
        var bangDieuKhien = bangDieuKhienThamChieu.get();

        for (var loai : PHIEU_CAC_LOAI) {
            opened.set(null);
            var baoCao = new BaoCaoMau(loai.title(), "Viện phí", loai.title(), loai.title(), "", "QA", "");
            SwingUtilities.invokeAndWait(() -> {
                bangDieuKhien.getFromDate().setText("12/12/2026");
                bangDieuKhien.getToDate().setText("12/12/2026");
                bangDieuKhien.openBaoCaoDuLieuTheoMau(baoCao);
            });
            await(bangDieuKhien);
            int expectedId = loai == PHIEU_THU ? thuHaiPhieuThu : thuHaiHoanTra;
            SwingUtilities.invokeAndWait(() -> {
                assertEquals(2, bangDieuKhien.getTable().getRowCount());
                if (loai == PHIEU_THU) {
                    bangDieuKhien.getKeyword().setText("Thu đợt 2");
                    assertEquals(1, bangDieuKhien.getTable().getRowCount());
                    bangDieuKhien.getTable().setRowSelectionInterval(0, 0);
                } else {
                    bangDieuKhien.getTable().getRowSorter().toggleSortOrder(4);
                    bangDieuKhien.getTable().setRowSelectionInterval(1, 1);
                }
                assertEquals(expectedId, bangDieuKhien.selectedTicket().id());
                bangDieuKhien.getOpenSlipButton().doClick(0);
            });
            await(bangDieuKhien);
            assertNotNull(opened.get());
            assertEquals(loai, opened.get().phieu().loai());
            assertEquals(expectedId, opened.get().phieu().id());
        }
    }

    private static void await(DuLieuBaoCaoKhung panel) throws Exception {
        var dangBan = new AtomicBoolean(true);
        long hanChot = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(10);
        do {
            SwingUtilities.invokeAndWait(() -> dangBan.set(panel.isLoading()));
            if (!dangBan.get()) return;
            Thread.sleep(20);
        } while (System.nanoTime() < hanChot);
        fail("Voucher worker did not finish.");
    }

    private static int idFor(Loai type) {
        return type == PHIEU_THU ? phieuThuThanhVien : hoanTraThanhVien;
    }

    private static void assertCommon(PhieuTaiChinhIn detail, int id, LocalDateTime time, String method,
                                     BigDecimal amount) {
        assertEquals(TEN_CO_SO, detail.tenCoSo());
        var dong = detail.phieu();
        assertEquals(id, dong.id());
        assertEquals(luotKhamThanhVien, dong.idLuotKham());
        assertEquals(time, dong.ngay());
        assertEquals(method, dong.trangThai());
        assertEquals(BENH_NHAN, dong.maBenhNhan());
        assertEquals("Bệnh nhân Mẫu QA", dong.tenBenhNhan());
        assertEquals(TEN_KHOA, dong.khoa());
        assertEquals("Thu ngân Mẫu QA", dong.nguoiTao());
        assertEquals(HOA_DON_THANH_VIEN, dong.chiTiet().get("Số hóa đơn"));
        assertEquals(new BigDecimal("500001.00"), dong.soTien());
        assertEquals(amount, dong.daThanhToan());
    }

    private static List<PhieuTaiChinhTrangIn.Field> fields(String role) {
        return List.of(new PhieuTaiChinhTrangIn.Field("Họ và tên", "Bệnh nhân Mẫu QA"),
                new PhieuTaiChinhTrangIn.Field("Mã người bệnh", BENH_NHAN),
                new PhieuTaiChinhTrangIn.Field("Số hóa đơn", HOA_DON_THANH_VIEN),
                new PhieuTaiChinhTrangIn.Field("Mã lượt khám", Integer.toString(luotKhamThanhVien)),
                new PhieuTaiChinhTrangIn.Field("Hình thức", "Chuyển khoản"),
                new PhieuTaiChinhTrangIn.Field(role, "Thu ngân Mẫu QA"));
    }

    private static void verifyPage(PhieuTaiChinhTrangIn page, String fileName) throws IOException {
        BufferedImage hinhAnh = page.preview(2.5);
        var doHoa = hinhAnh.createGraphics();
        try {
            assertEquals(Printable.NO_SUCH_PAGE, page.print(doHoa, PhieuTaiChinhTrangIn.pageFormat(), -1));
            assertEquals(Printable.NO_SUCH_PAGE, page.print(doHoa, PhieuTaiChinhTrangIn.pageFormat(), 1));
        } finally {
            doHoa.dispose();
        }
        assertEquals(1050, hinhAnh.getWidth());
        assertEquals(1488, hinhAnh.getHeight());
        int mucIn = 0;
        int tieuDeXam = 0;
        for (int y = 0; y < hinhAnh.getHeight(); y++) {
            for (int x = 0; x < hinhAnh.getWidth(); x++) {
                int rgb = hinhAnh.getRGB(x, y) & 0xffffff;
                if (rgb == 0xffffff) continue;
                int xam = rgb & 0xff;
                assertEquals(xam * 0x010101, rgb, "Expected monochrome ink");
                if (rgb == 0xd8d8d8) tieuDeXam++;
                assertTrue(x >= 66 && x < hinhAnh.getWidth() - 66 && y >= 66 && y < hinhAnh.getHeight() - 66,
                        "Printed content crossed the paper margins");
                mucIn++;
            }
        }
        assertTrue(mucIn > 10_000, "Expected a populated document");
        assertTrue(tieuDeXam > 20_000, "Expected the gray A5 table header");
        String bangChung = System.getProperty("clinic.qa.voucher.evidence");
        if (fileName != null && bangChung != null) {
            Path thuMuc = Files.createDirectories(Path.of(bangChung));
            assertTrue(ImageIO.write(hinhAnh, "png", thuMuc.resolve(fileName).toFile()));
        }
    }

    private static PhanQuyenNguCanh admin(int facility, Integer department) {
        return new PhanQuyenNguCanh(1, 1, "ADMIN", facility, department, UUID.randomUUID());
    }

    private static BaoCaoPhieuTaiChinhDichVu service(PhanQuyenNguCanh actor) {
        return service(actor, new PhieuBaoCaoRepository());
    }

    private static BaoCaoPhieuTaiChinhDichVu service(PhanQuyenNguCanh actor, IPhieuBaoCaoRepository repository) {
        var phien = new ActiveSession(actor.idPhien(), actor.idNhanVien(), actor.idVaiTro(),
                actor.maVaiTro(), actor.idCoSo(), actor.idKhoa(), true, true, true);
        var nguonKetNoi = new JdbcConnectionProvider(new JdbcGiaoDichQuanLy());
        var truyCap = new PhanQuyenDichVu(id -> id.equals(phien.idPhien()) ? Optional.of(phien) : Optional.empty(),
                new NhanVienRepository(nguonKetNoi), new HeThongRepository(nguonKetNoi));
        return new BaoCaoPhieuTaiChinhDichVu(repository, truyCap::evaluate);
    }

    private static int department(Connection c, int facility, String name) throws SQLException {
        return insert(c, "INSERT Khoa (maCoSo, tenKhoa) OUTPUT INSERTED.id VALUES (?, ?)", facility, name);
    }

    private static void assign(Connection c, int employee, int facility, int department) throws SQLException {
        execute(c, "INSERT PhanQuyenCoSo (maNhanVien, maCoSo) VALUES (?, ?)", employee, facility);
        execute(c, "INSERT NhanVienKhoa (maNhanVien, maKhoa) VALUES (?, ?)", employee, department);
    }

    private static int insertVisit(Connection c, int patient) throws SQLException {
        return insert(c, """
                INSERT LuotKham (maBenhNhan, maCoSo, maKhoa) OUTPUT INSERTED.id VALUES (?, ?, ?)
                """, patient, coSoThanhVien, khoaThanhVien);
    }

    private static int invoice(Connection c, String code, int visitId, int patient) throws SQLException {
        return insert(c, """
                INSERT HoaDon (soHoaDon, maLuotKham, maBenhNhan, maCoSo, tongTien)
                OUTPUT INSERTED.id VALUES (?, ?, ?, ?, 500001.00)
                """, code, visitId, patient, coSoThanhVien);
    }

    private static int insert(Connection c, String sql, Object... args) throws SQLException {
        try (var stmt = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) stmt.setObject(i + 1, args[i]);
            try (var ketQuaTruyVan = stmt.executeQuery()) {
                assertTrue(ketQuaTruyVan.next());
                return ketQuaTruyVan.getInt(1);
            }
        }
    }

    private static void execute(Connection c, String sql, Object... args) throws SQLException {
        try (var stmt = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) stmt.setObject(i + 1, args[i]);
            stmt.executeUpdate();
        }
    }
}

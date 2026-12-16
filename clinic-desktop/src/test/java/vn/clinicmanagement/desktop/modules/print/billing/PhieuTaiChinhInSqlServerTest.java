package vn.clinicmanagement.desktop.modules.print.billing;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.authorization.HoatDongPhienConnection.ActiveSession;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reports.BaoCaoMau;
import vn.clinicmanagement.application.reports.BaoCaoPhieuTaiChinhDichVu;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection;
import vn.clinicmanagement.desktop.modules.reports.components.BaoCaoDuLieuNoiTuyenDesktop;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.Loai;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.PhieuTaiChinhIn;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.reports.PhieuBaoCaoRepository;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository;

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
import static vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.Loai.PHIEU_HOAN_TRA;
import static vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.Loai.PHIEU_THU;

@EnabledIfSystemProperty(named = "clinic.qa.sql.enabled", matches = "true")
class PhieuTaiChinhInSqlServerTest {
    private static final String QA_ID = UUID.randomUUID().toString().substring(0, 6).toUpperCase(java.util.Locale.ROOT);
    private static final String BILL = "HD-QA-" + QA_ID;
    private static final String PATIENT = "BN-QA-" + QA_ID;
    private static final String FACILITY_NAME = "Phòng khám Kiểm thử QA";
    private static final String DEPARTMENT_NAME = "Khoa Khám bệnh";
    private static final String RECEIPT_NOTE = "Thu đợt 1 cho hóa đơn khám ngoại trú.";
    private static final String REFUND_NOTE = "Hoàn khoản chênh lệch sau khi đối soát viện phí.";
    private static final LocalDateTime RECEIPT_TIME = LocalDateTime.of(2026, 12, 12, 9, 15, 20);
    private static final LocalDateTime REFUND_TIME = LocalDateTime.of(2026, 12, 12, 10, 35, 10);
    private static final List<Loai> VOUCHER_TYPES = List.of(PHIEU_THU, PHIEU_HOAN_TRA);
    private static int facility, otherFacility, department, otherDepartment, externalDepartment;
    private static int visit, receipt, refund, deletedReceipt, corruptRefund, secondReceipt, secondRefund;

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
             var result = stmt.executeQuery()) {
            assertTrue(result.next() && result.getString(1).matches("clinic_qa_[a-z0-9_]+"));
            c.setAutoCommit(false);
            facility = insert(c, "INSERT CoSo (tenCoSo) OUTPUT INSERTED.id VALUES (?)", FACILITY_NAME);
            otherFacility = insert(c, "INSERT CoSo (tenCoSo) OUTPUT INSERTED.id VALUES (N'Cơ sở QA 2')");
            department = department(c, facility, DEPARTMENT_NAME);
            otherDepartment = department(c, facility, "Khoa QA 2");
            externalDepartment = department(c, otherFacility, "Khoa cơ sở QA 2");
            assign(c, 1, facility, department);
            execute(c, "INSERT NhanVienKhoa (maNhanVien, maKhoa) VALUES (1, ?)", otherDepartment);
            assign(c, 1, otherFacility, externalDepartment);
            assign(c, 2, facility, department);
            execute(c, """
                    INSERT MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
                    SELECT 2, 'REPORT', 'XEM', 'KHOA_PHONG', 1
                    WHERE NOT EXISTS (SELECT 1 FROM MaTranPhanQuyen
                        WHERE maVaiTro=2 AND phanHe='REPORT' AND hanhDong='XEM' AND isDeleted=0)
                    """);

            int patient = insert(c, """
                    INSERT BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh) OUTPUT INSERTED.id
                    VALUES (?, N'Bệnh nhân', N'Mẫu QA', '1980-01-01')
                    """, PATIENT);
            int cashier = insert(c, """
                    INSERT NhanVien (maNhanVien, ho, ten, username) OUTPUT INSERTED.id
                    VALUES (?, N'Thu ngân', N'Mẫu QA', ?)
                    """, "NV-QA-" + QA_ID, "voucher-qa-" + QA_ID);
            visit = insertVisit(c, patient);
            int invoice = invoice(c, BILL, visit, patient);
            receipt = insert(c, """
                    INSERT PhieuThu (maHoaDon, soTien, ngayThu, phuongThuc, nguoiThu, ghiChu)
                    OUTPUT INSERTED.id VALUES (?, 325000.75, ?, 'CHUYEN_KHOAN', ?, ?)
                    """, invoice, RECEIPT_TIME, cashier, RECEIPT_NOTE);
            secondReceipt = insert(c, """
                    INSERT PhieuThu (maHoaDon, soTien, ngayThu, phuongThuc, nguoiThu, ghiChu)
                    OUTPUT INSERTED.id VALUES (?, 175000.25, ?, 'TIEN_MAT', ?, N'Thu đợt 2.')
                    """, invoice, RECEIPT_TIME.plusMinutes(10), cashier);
            refund = insert(c, """
                    INSERT PhieuHoanTra (maHoaDon, soTien, ngayHoan, phuongThuc, nguoiHoan, lyDo)
                    OUTPUT INSERTED.id VALUES (?, 45000.50, ?, 'CHUYEN_KHOAN', ?, ?)
                    """, invoice, REFUND_TIME, cashier, REFUND_NOTE);
            secondRefund = insert(c, """
                    INSERT PhieuHoanTra (maHoaDon, soTien, ngayHoan, phuongThuc, nguoiHoan, lyDo)
                    OUTPUT INSERTED.id VALUES (?, 10000.25, ?, 'TIEN_MAT', ?, ?)
                    """, invoice, REFUND_TIME.plusMinutes(10), cashier,
                    "Điều chỉnh khoản thu sau đối soát. ".repeat(13) + "Kết thúc ghi chú.");
            deletedReceipt = insert(c, """
                    INSERT PhieuThu (maHoaDon, soTien, ngayThu, nguoiThu, isDeleted)
                    OUTPUT INSERTED.id VALUES (?, 100, ?, ?, 1)
                    """, invoice, RECEIPT_TIME, cashier);
            int otherPatient = insert(c, """
                    INSERT BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh) OUTPUT INSERTED.id
                    VALUES (?, N'Hồ sơ', N'QA sai liên kết', '1980-01-01')
                    """, PATIENT + "-X");
            int corruptInvoice = invoice(c, BILL + "-X", insertVisit(c, patient), otherPatient);
            corruptRefund = insert(c, """
                    INSERT PhieuHoanTra (maHoaDon, soTien, ngayHoan, nguoiHoan)
                    OUTPUT INSERTED.id VALUES (?, 200, ?, ?)
                    """, corruptInvoice, REFUND_TIME, cashier);
            c.commit();
        }
    }

    @Test
    void receiptPrintUsesEveryFieldFromTheSelectedSqlVoucher() throws IOException {
        var actor = admin(facility, department);
        var reports = service(actor);
        var detail = reports.chuanBiInPhieu(actor, PHIEU_THU, receipt);
        assertEquals(reports.xemPhieu(actor, PHIEU_THU, receipt), detail);
        assertCommon(detail, receipt, RECEIPT_TIME, "CHUYEN_KHOAN", new BigDecimal("325000.75"));
        var page = new PhieuTaiChinhTrangIn(detail);
        assertEquals("PHIẾU THU TIỀN", page.title());
        assertEquals("Mã phiếu: PT-" + receipt, page.code());
        assertEquals("09:15:20, ngày 12 tháng 12 năm 2026", page.date());
        assertEquals(new PhieuTaiChinhTrangIn.Field("Số tiền thu", "325.000,75 ₫"), page.amount());
        assertEquals("Ba trăm hai mươi lăm nghìn đồng và bảy mươi lăm xu", page.amountInWords());
        assertEquals(fields("Người thu tiền"), page.fields());
        assertEquals(new PhieuTaiChinhTrangIn.Field("Ghi chú", RECEIPT_NOTE), page.note());
        var second = reports.chuanBiInPhieu(actor, PHIEU_THU, secondReceipt);
        assertCommon(second, secondReceipt, RECEIPT_TIME.plusMinutes(10), "TIEN_MAT", new BigDecimal("175000.25"));
        assertEquals("Thu đợt 2.", second.phieu().details().get("Ghi chú"));
        verifyPage(page, "mau-phieu-thu-qa.png");
    }

    @Test
    void refundPrintUsesTheSelectedRefundAndWrapsLongReasons() throws IOException {
        var actor = admin(facility, department);
        var reports = service(actor);
        var detail = reports.chuanBiInPhieu(actor, PHIEU_HOAN_TRA, refund);
        assertEquals(reports.xemPhieu(actor, PHIEU_HOAN_TRA, refund), detail);
        assertCommon(detail, refund, REFUND_TIME, "CHUYEN_KHOAN", new BigDecimal("45000.50"));
        var page = new PhieuTaiChinhTrangIn(detail);
        assertEquals("PHIẾU HOÀN TIỀN", page.title());
        assertEquals("Mã phiếu: HT-" + refund, page.code());
        assertEquals("10:35:10, ngày 12 tháng 12 năm 2026", page.date());
        assertEquals(new PhieuTaiChinhTrangIn.Field("Số tiền hoàn", "45.000,50 ₫"), page.amount());
        assertEquals("Bốn mươi lăm nghìn đồng và năm mươi xu", page.amountInWords());
        assertEquals(fields("Người hoàn tiền"), page.fields());
        assertEquals(new PhieuTaiChinhTrangIn.Field("Lý do hoàn", REFUND_NOTE), page.note());
        var second = reports.chuanBiInPhieu(actor, PHIEU_HOAN_TRA, secondRefund);
        assertCommon(second, secondRefund, REFUND_TIME.plusMinutes(10), "TIEN_MAT", new BigDecimal("10000.25"));
        var longPage = new PhieuTaiChinhTrangIn(second);
        assertTrue(longPage.note().value().endsWith("Kết thúc ghi chú."));
        verifyPage(longPage, null);
        verifyPage(page, "mau-phieu-hoan-qa.png");
    }

    @Test
    void administratorCanOnlyViewAndPrintTheExactIdInTheSelectedScope() {
        for (var actor : List.of(admin(facility, otherDepartment), admin(otherFacility, externalDepartment))) {
            var reports = service(actor);
            assertDoesNotThrow(() -> reports.kiemTraIn(actor));
            for (Loai type : VOUCHER_TYPES) {
                int id = idFor(type);
                assertThrows(NoSuchElementException.class, () -> reports.xemPhieu(actor, type, id));
                assertThrows(NoSuchElementException.class, () -> reports.chuanBiInPhieu(actor, type, id));
            }
        }
    }

    @Test
    void viewOnlyGrantCanPreviewBothTypesAndCannotPreparePrinting() {
        var actor = new PhanQuyenNguCanh(2, 2, "DOCTOR", facility, department, UUID.randomUUID());
        var reports = service(actor);
        for (Loai type : VOUCHER_TYPES) {
            int id = idFor(type);
            assertEquals(id, reports.xemPhieu(actor, type, id).phieu().id());
            assertThrows(SecurityException.class, () -> reports.chuanBiInPhieu(actor, type, id));
        }
    }

    @Test
    void revokingPrintAfterPreviewAndChangingSessionStopPrinting() throws SQLException {
        var actor = admin(facility, department);
        var reports = service(actor);
        var differentSession = admin(facility, department);
        for (Loai type : VOUCHER_TYPES) {
            assertEquals(idFor(type), reports.xemPhieu(actor, type, idFor(type)).phieu().id());
            assertThrows(SecurityException.class, () -> reports.chuanBiInPhieu(differentSession, type, idFor(type)));
        }
        try (Connection c = SqlConnection.getConnection()) {
            String edit = "UPDATE MaTranPhanQuyen SET duocPhep=? "
                    + "WHERE maVaiTro=1 AND phanHe='REPORT' AND hanhDong='IN' AND isDeleted=0";
            execute(c, edit, false);
            try {
                for (Loai type : VOUCHER_TYPES) {
                    assertEquals(idFor(type), reports.xemPhieu(actor, type, idFor(type)).phieu().id());
                    assertThrows(SecurityException.class, () -> reports.chuanBiInPhieu(actor, type, idFor(type)));
                }
            } finally {
                execute(c, edit, true);
            }
        }
    }

    @Test
    void rejectsDeletedMissingAndInconsistentVouchers() {
        var actor = admin(facility, department);
        var reports = service(actor);
        assertThrows(NoSuchElementException.class, () -> reports.xemPhieu(actor, PHIEU_THU, deletedReceipt));
        assertThrows(NoSuchElementException.class, () -> reports.chuanBiInPhieu(actor, PHIEU_THU, deletedReceipt));
        assertThrows(NoSuchElementException.class, () -> reports.xemPhieu(actor, PHIEU_HOAN_TRA, corruptRefund));
        assertThrows(NoSuchElementException.class, () -> reports.chuanBiInPhieu(actor, PHIEU_HOAN_TRA, corruptRefund));
        assertThrows(NoSuchElementException.class, () -> reports.chuanBiInPhieu(actor, PHIEU_THU, Integer.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> reports.chuanBiInPhieu(actor, Loai.HOA_DON, receipt));
    }

    @Test
    void previewButtonLoadsTheSelectedFilteredVoucherFromSqlOffTheEdt() throws Exception {
        var actor = admin(facility, department);
        var opened = new AtomicReference<PhieuTaiChinhIn>();
        var repository = new PhieuBaoCaoRepository();
        PhieuBaoCaoReadConnection observed = new PhieuBaoCaoReadConnection() {
            @Override public List<Phieu> load(TruyVan query) {
                return repository.load(query);
            }

            @Override public List<Phieu> load(TruyVan query, Loai type) {
                return repository.load(query, type);
            }

            @Override
            public Optional<PhieuTaiChinhIn> findFinancialVoucher(Loai type, int id, int facilityId, Integer departmentId) {
                assertFalse(SwingUtilities.isEventDispatchThread());
                var detail = repository.findFinancialVoucher(type, id, facilityId, departmentId);
                detail.ifPresent(opened::set);
                return detail;
            }
        };
        var panelRef = new AtomicReference<BaoCaoDuLieuNoiTuyenDesktop>();
        SwingUtilities.invokeAndWait(() -> panelRef.set(new BaoCaoDuLieuNoiTuyenDesktop(
                observed, service(actor, observed), () -> actor, () -> {})));
        var panel = panelRef.get();

        for (var type : VOUCHER_TYPES) {
            opened.set(null);
            var report = new BaoCaoMau(type.title(), "Viện phí", type.title(), type.title(), "", "QA", "");
            SwingUtilities.invokeAndWait(() -> {
                panel.getFromDate().setText("12/12/2026");
                panel.getToDate().setText("12/12/2026");
                panel.openReport(report);
            });
            await(panel);
            int expectedId = type == PHIEU_THU ? secondReceipt : secondRefund;
            SwingUtilities.invokeAndWait(() -> {
                assertEquals(2, panel.getTable().getRowCount());
                if (type == PHIEU_THU) {
                    panel.getKeyword().setText("Thu đợt 2");
                    assertEquals(1, panel.getTable().getRowCount());
                    panel.getTable().setRowSelectionInterval(0, 0);
                } else {
                    panel.getTable().getRowSorter().toggleSortOrder(4);
                    panel.getTable().setRowSelectionInterval(1, 1);
                }
                assertEquals(expectedId, panel.selectedTicket().id());
                panel.getOpenSlipButton().doClick(0);
            });
            await(panel);
            assertNotNull(opened.get());
            assertEquals(type, opened.get().phieu().type());
            assertEquals(expectedId, opened.get().phieu().id());
        }
    }

    private static void await(BaoCaoDuLieuNoiTuyenDesktop panel) throws Exception {
        var busy = new AtomicBoolean(true);
        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(10);
        do {
            SwingUtilities.invokeAndWait(() -> busy.set(panel.isLoading()));
            if (!busy.get()) return;
            Thread.sleep(20);
        } while (System.nanoTime() < deadline);
        fail("Voucher worker did not finish.");
    }

    private static int idFor(Loai type) {
        return type == PHIEU_THU ? receipt : refund;
    }

    private static void assertCommon(PhieuTaiChinhIn detail, int id, LocalDateTime time, String method,
                                     BigDecimal amount) {
        assertEquals(FACILITY_NAME, detail.tenCoSo());
        var row = detail.phieu();
        assertEquals(id, row.id());
        assertEquals(visit, row.visitId());
        assertEquals(time, row.date());
        assertEquals(method, row.status());
        assertEquals(PATIENT, row.patientCode());
        assertEquals("Bệnh nhân Mẫu QA", row.patientName());
        assertEquals(DEPARTMENT_NAME, row.department());
        assertEquals("Thu ngân Mẫu QA", row.author());
        assertEquals(BILL, row.details().get("Số hóa đơn"));
        assertEquals(new BigDecimal("500001.00"), row.amount());
        assertEquals(amount, row.paid());
    }

    private static List<PhieuTaiChinhTrangIn.Field> fields(String role) {
        return List.of(new PhieuTaiChinhTrangIn.Field("Họ và tên", "Bệnh nhân Mẫu QA"),
                new PhieuTaiChinhTrangIn.Field("Mã người bệnh", PATIENT),
                new PhieuTaiChinhTrangIn.Field("Số hóa đơn", BILL),
                new PhieuTaiChinhTrangIn.Field("Mã lượt khám", Integer.toString(visit)),
                new PhieuTaiChinhTrangIn.Field("Hình thức", "Chuyển khoản"),
                new PhieuTaiChinhTrangIn.Field(role, "Thu ngân Mẫu QA"));
    }

    private static void verifyPage(PhieuTaiChinhTrangIn page, String fileName) throws IOException {
        BufferedImage image = page.preview(2.5);
        var graphics = image.createGraphics();
        try {
            assertEquals(Printable.NO_SUCH_PAGE, page.print(graphics, PhieuTaiChinhTrangIn.pageFormat(), -1));
            assertEquals(Printable.NO_SUCH_PAGE, page.print(graphics, PhieuTaiChinhTrangIn.pageFormat(), 1));
        } finally {
            graphics.dispose();
        }
        assertEquals(1050, image.getWidth());
        assertEquals(1488, image.getHeight());
        int ink = 0;
        int headerGray = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgb = image.getRGB(x, y) & 0xffffff;
                if (rgb == 0xffffff) continue;
                int gray = rgb & 0xff;
                assertEquals(gray * 0x010101, rgb, "Expected monochrome ink");
                if (rgb == 0xd8d8d8) headerGray++;
                assertTrue(x >= 66 && x < image.getWidth() - 66 && y >= 66 && y < image.getHeight() - 66,
                        "Printed content crossed the paper margins");
                ink++;
            }
        }
        assertTrue(ink > 10_000, "Expected a populated document");
        assertTrue(headerGray > 20_000, "Expected the gray A5 table header");
        String evidence = System.getProperty("clinic.qa.voucher.evidence");
        if (fileName != null && evidence != null) {
            Path directory = Files.createDirectories(Path.of(evidence));
            assertTrue(ImageIO.write(image, "png", directory.resolve(fileName).toFile()));
        }
    }

    private static PhanQuyenNguCanh admin(int facility, Integer department) {
        return new PhanQuyenNguCanh(1, 1, "ADMIN", facility, department, UUID.randomUUID());
    }

    private static BaoCaoPhieuTaiChinhDichVu service(PhanQuyenNguCanh actor) {
        return service(actor, new PhieuBaoCaoRepository());
    }

    private static BaoCaoPhieuTaiChinhDichVu service(PhanQuyenNguCanh actor, PhieuBaoCaoReadConnection repository) {
        var session = new ActiveSession(actor.sessionId(), actor.employeeId(), actor.roleId(),
                actor.roleCode(), actor.facilityId(), actor.departmentId(), true, true, true);
        var connections = new JdbcConnectionProvider(new JdbcGiaoDichQuanLy());
        var access = new PhanQuyenDichVu(id -> id.equals(session.sessionId()) ? Optional.of(session) : Optional.empty(),
                new NhanVienRepository(connections), new HeThongRepository(connections));
        return new BaoCaoPhieuTaiChinhDichVu(repository, access::evaluate);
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
                """, patient, facility, department);
    }

    private static int invoice(Connection c, String code, int visitId, int patient) throws SQLException {
        return insert(c, """
                INSERT HoaDon (soHoaDon, maLuotKham, maBenhNhan, maCoSo, tongTien)
                OUTPUT INSERTED.id VALUES (?, ?, ?, ?, 500001.00)
                """, code, visitId, patient, facility);
    }

    private static int insert(Connection c, String sql, Object... args) throws SQLException {
        try (var stmt = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) stmt.setObject(i + 1, args[i]);
            try (var rs = stmt.executeQuery()) {
                assertTrue(rs.next());
                return rs.getInt(1);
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

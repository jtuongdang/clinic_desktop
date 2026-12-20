package vn.clinicmanagement.desktop.modules.doctor;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.WorkScopeChoice;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reports.emr.DocBenhAnDienTuHandler.Action;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.modules.examination.BenhAnDienTuGhepNoi;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.BenhAnNgoaiTruTrangIn;
import vn.clinicmanagement.desktop.modules.reception.TiepDonCompositionRoot;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;

import javax.swing.*;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "clinic.qa.doctor.sql", matches = "true")
final class BacSiBenhAnDienTuSqlServerTest {
    private static final String NHAN = "EMR-QA-" + UUID.randomUUID().toString().substring(0, 8);
    private static final ZoneId MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String TONG_HOP_CU = "Nội dung lượt cũ";
    private static final String TONG_HOP_MOI = "Tóm tắt của lượt đang chọn";
    private static final String DAI_KET_THUC = "Dòng cuối cùng của kết quả QA";
    private static LocalDate ngayThanhVien;
    private static Account bacSiThanhVien;
    private static Account thuNganThanhVien;
    private static int coSoThanhVien;
    private static int khoaThanhVien;
    private static int cuLuotKhamThanhVien;
    private static int daChonLuotKhamThanhVien;
    private static int khacKhoaLuotKham;
    private static int khacCoSoLuotKham;
    private static int noiTruLuotKham;
    private static int daiLuotKham;
    private static int daXoaLuotKham;

    private PhienVongDoiDichVu vongDoiThanhVien;

    private record Account(int id, int roleId, String roleCode) {}

    @BeforeAll
    static void seed() throws Exception {
        assertTrue(GraphicsEnvironment.isHeadless());
        ngayThanhVien = LocalDate.now(MUI_GIO);
        try (var c = SqlConnection.getConnection()) {
            assertTrue(c.getCatalog().startsWith("clinic_qa_doctor_"), "Cần SQL Server QA dành riêng cho Bàn bác sĩ.");
            c.setAutoCommit(false);
            coSoThanhVien = id(c, "INSERT CoSo(tenCoSo) OUTPUT INSERTED.id VALUES (?)", NHAN + " cơ sở A");
            int coSoB = id(c, "INSERT CoSo(tenCoSo) OUTPUT INSERTED.id VALUES (?)", NHAN + " cơ sở B");
            khoaThanhVien = department(c, coSoThanhVien, "khoa A1");
            int khoaKhac = department(c, coSoThanhVien, "khoa A2");
            int khoaB = department(c, coSoB, "khoa B");
            bacSiThanhVien = account(c, "DOCTOR");
            thuNganThanhVien = account(c, "CASHIER");
            int benhNhan = id(c, """
                    INSERT BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh, gioiTinh)
                    OUTPUT INSERTED.id VALUES (?, N'Bệnh nhân', N'Tổng hợp QA', '1992-01-01', 'F')
                    """, NHAN);
            cuLuotKhamThanhVien = visit(c, benhNhan, coSoThanhVien, khoaThanhVien, ngayThanhVien.minusDays(2), TONG_HOP_CU, "NGOAI_TRU", true);
            daChonLuotKhamThanhVien = visit(c, benhNhan, coSoThanhVien, khoaThanhVien, ngayThanhVien, TONG_HOP_MOI, "NGOAI_TRU", false);
            khacKhoaLuotKham = visit(c, benhNhan, coSoThanhVien, khoaKhac, ngayThanhVien, "Khác khoa", "NGOAI_TRU", false);
            khacCoSoLuotKham = visit(c, benhNhan, coSoB, khoaB, ngayThanhVien, "Khác cơ sở", "NGOAI_TRU", false);
            noiTruLuotKham = visit(c, benhNhan, coSoThanhVien, khoaThanhVien, ngayThanhVien.minusDays(18), "Nội trú QA", "NOI_TRU", true);
            daiLuotKham = visit(c, benhNhan, coSoThanhVien, khoaThanhVien, ngayThanhVien.minusDays(18),
                    ("Diễn biến lâm sàng kéo dài với dữ liệu tổng hợp.\n").repeat(108) + DAI_KET_THUC, "NGOAI_TRU", true);
            daXoaLuotKham = visit(c, benhNhan, coSoThanhVien, khoaThanhVien, ngayThanhVien, "Đã xóa", "NGOAI_TRU", false);
            write(c, "UPDATE LuotKham SET isDeleted=1 WHERE id=?", daXoaLuotKham);
            write(c, "INSERT ChanDoan(maLuotKham,chanDoanText,laChinh) VALUES (?,N'Chẩn đoán lượt cũ',1)", cuLuotKhamThanhVien);
            write(c, "INSERT ChanDoan(maLuotKham,chanDoanText,laChinh) VALUES (?,N'Chẩn đoán lượt mới',1)", daChonLuotKhamThanhVien);
            write(c, "INSERT ChanDoan(maLuotKham,chanDoanText,laChinh,isDeleted) VALUES (?,N'Chẩn đoán đã xóa',0,1)", daChonLuotKhamThanhVien);
            write(c, "UPDATE LuotKham SET doiTuongKham='BHYT' WHERE id=?", daChonLuotKhamThanhVien);
            write(c, "INSERT BaoHiem(maBenhNhan,soBaoHiem,ngayBatDau,ngayHetHan) VALUES (?,'QA-CARD-DUNG',?,?)",
                    benhNhan, ngayThanhVien.minusMonths(1), ngayThanhVien.plusMonths(1));
            write(c, "INSERT BaoHiem(maBenhNhan,soBaoHiem,ngayBatDau,ngayHetHan) VALUES (?,'QA-CARD-SAU',?,?)",
                    benhNhan, ngayThanhVien.plusMonths(2), ngayThanhVien.plusYears(1));
            c.commit();
        }
    }

    @BeforeEach
    void openLifecycle() {
        var nguonKetNoi = new JdbcConnectionProvider(new JdbcGiaoDichQuanLy());
        var kiemToan = new KiemToanWriteRepository(nguonKetNoi, SqlConnection::getConnection);
        vongDoiThanhVien = new PhienVongDoiDichVu(NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)),
                Clock.systemUTC(), kiemToan, Runnable::run);
    }

    @AfterEach
    void clearLifecycle() {
        vongDoiThanhVien.clear();
    }

    @Test
    void readsAndAuthorizesPrintingForTheExactVisitAndAuditsBothActions() throws Exception {
        var nguoiThucHien = signIn(bacSiThanhVien);
        var boXuLy = BenhAnDienTuGhepNoi.create(vongDoiThanhVien);
        int truocKhungHienThi = auditCount(daChonLuotKhamThanhVien, "EMR_VIEW");
        int truocIn = auditCount(daChonLuotKhamThanhVien, "EMR_PRINT");
        var cu = boXuLy.handle(cuLuotKhamThanhVien, nguoiThucHien, audit(nguoiThucHien), Action.VIEW).valueOrThrow();
        var hienTai = boXuLy.handle(daChonLuotKhamThanhVien, nguoiThucHien, audit(nguoiThucHien), Action.VIEW).valueOrThrow();
        assertAll(() -> assertTrue(cu.hoSo().daKhoa()), () -> assertFalse(hienTai.hoSo().daKhoa()),
                () -> assertEquals(TONG_HOP_CU, cu.hoSo().chungTu().tomTat()),
                () -> assertEquals(TONG_HOP_MOI, hienTai.hoSo().chungTu().tomTat()),
                () -> assertEquals("Chẩn đoán lượt mới", hienTai.hoSo().chungTu().chanDoan()),
                () -> assertEquals("QA-CARD-DUNG", hienTai.hoSo().chungTu().bhyt()),
                () -> assertEquals("BA-" + daChonLuotKhamThanhVien, hienTai.hoSo().chungTu().soBenhAn()),
                () -> assertEquals(NHAN + " cơ sở A", hienTai.hoSo().tenCoSo()));
        assertTrue(hienTai.duocIn());
        assertEquals(truocKhungHienThi + 1, auditCount(daChonLuotKhamThanhVien, "EMR_VIEW"));
        assertEquals(truocIn, auditCount(daChonLuotKhamThanhVien, "EMR_PRINT"));
        var duLieuChuanBiIn = boXuLy.handle(daChonLuotKhamThanhVien, nguoiThucHien, audit(nguoiThucHien), Action.PRINT).valueOrThrow();
        assertEquals(hienTai.hoSo(), duLieuChuanBiIn.hoSo());
        assertEquals(truocIn + 1, auditCount(daChonLuotKhamThanhVien, "EMR_PRINT"));
    }

    @Test
    void rejectsOtherFacilitiesDepartmentsDeletedVisitsAndStaleSessions() throws Exception {
        var nguoiThucHien = signIn(bacSiThanhVien);
        var boXuLy = BenhAnDienTuGhepNoi.create(vongDoiThanhVien);
        for (int luotKham : List.of(khacKhoaLuotKham, khacCoSoLuotKham, daXoaLuotKham, Integer.MAX_VALUE)) {
            for (Action hanhDong2 : Action.values()) {
                assertEquals("EMR_NOT_FOUND", boXuLy.handle(luotKham, nguoiThucHien, audit(nguoiThucHien), hanhDong2).getErrorCode().orElseThrow());
            }
        }
        assertEquals("AUTHORIZATION_DENIED",
                boXuLy.handle(daChonLuotKhamThanhVien, nguoiThucHien, audit(signIn(thuNganThanhVien)), Action.VIEW).getErrorCode().orElseThrow());
        assertEquals("AUTHORIZATION_DENIED",
                boXuLy.handle(daChonLuotKhamThanhVien, nguoiThucHien, audit(nguoiThucHien), Action.PRINT).getErrorCode().orElseThrow());
        var khongCoQuyen = vongDoiThanhVien.currentAuthorizationContext().orElseThrow();
        assertEquals("AUTHORIZATION_DENIED",
                boXuLy.handle(daChonLuotKhamThanhVien, khongCoQuyen, audit(khongCoQuyen), Action.VIEW).getErrorCode().orElseThrow());
        assertEquals(0, auditCount(khacKhoaLuotKham, "EMR_PRINT"));
        assertEquals(0, auditCount(khacCoSoLuotKham, "EMR_VIEW"));
    }

    @Test
    void viewOnlyPermissionAndInpatientRecordsCannotPrintOutpatientForms() throws Exception {
        var nguoiThucHien = signIn(bacSiThanhVien);
        var boXuLy = BenhAnDienTuGhepNoi.create(vongDoiThanhVien);
        var noiTru = boXuLy.handle(noiTruLuotKham, nguoiThucHien, audit(nguoiThucHien), Action.VIEW).valueOrThrow();
        assertFalse(noiTru.duocIn());
        assertEquals("EMR_PRINT_UNAVAILABLE",
                boXuLy.handle(noiTruLuotKham, nguoiThucHien, audit(nguoiThucHien), Action.PRINT).getErrorCode().orElseThrow());

        int truoc = auditCount(daChonLuotKhamThanhVien, "EMR_PRINT");
        setPrintGrant(false);
        try {
            assertFalse(boXuLy.handle(daChonLuotKhamThanhVien, nguoiThucHien, audit(nguoiThucHien), Action.VIEW).valueOrThrow().duocIn());
            assertEquals("AUTHORIZATION_DENIED",
                    boXuLy.handle(daChonLuotKhamThanhVien, nguoiThucHien, audit(nguoiThucHien), Action.PRINT).getErrorCode().orElseThrow());
            assertEquals(truoc, auditCount(daChonLuotKhamThanhVien, "EMR_PRINT"));
        } finally {
            setPrintGrant(true);
        }
    }

    @Test
    void doctorPrintButtonOpensPreviewAndUsesTheCurrentQueueSelection() throws Exception {
        signIn(bacSiThanhVien);
        var manHinh = new AtomicReference<BacSiDieuTriManHinh>();
        SwingUtilities.invokeAndWait(() -> {
            manHinh.set(new BacSiDieuTriManHinh(BacSiCompositionRoot.create(vongDoiThanhVien), vongDoiThanhVien));
            assertFalse(manHinh.get().getActionBar().getBtnPrint().isEnabled());
            manHinh.get().onShow();
        });
        var bacSiManHinh = manHinh.get();
        await(() -> bacSiManHinh.getQueueSidebar().getPatients().stream().anyMatch(item -> item.getVisitId() == daChonLuotKhamThanhVien));
        int truoc = auditCount(daChonLuotKhamThanhVien, "EMR_PRINT");
        SwingUtilities.invokeAndWait(() -> {
            var hangDoi = bacSiManHinh.getQueueSidebar();
            int chiSo = java.util.stream.IntStream.range(0, hangDoi.getPatients().size())
                    .filter(i -> hangDoi.getPatients().get(i).getVisitId() == daChonLuotKhamThanhVien).findFirst().orElseThrow();
            hangDoi.selectBacSiBenhNhanTrongHangDoi(chiSo);
            bacSiManHinh.getActionBar().getBtnPrint().doClick(0);
            var cacThe = bacSiManHinh.getClinicalTabs();
            assertEquals("BA Điện Tử", cacThe.getTitleAt(cacThe.getSelectedIndex()));
            assertEquals(-1, cacThe.indexOfTab("Phản Hồi"));
        });
        await(() -> named(bacSiManHinh, "emr.status", JLabel.class).getText().startsWith("BA-" + daChonLuotKhamThanhVien + " "));
        assertEquals(truoc, auditCount(daChonLuotKhamThanhVien, "EMR_PRINT"));
        SwingUtilities.invokeAndWait(() -> named(bacSiManHinh, "emr.print", JButton.class).doClick(0));
        await(() -> named(bacSiManHinh, "emr.print", JButton.class).isEnabled());
        assertEquals(truoc + 1, auditCount(daChonLuotKhamThanhVien, "EMR_PRINT"));
        setPrintGrant(false);
        try {
            SwingUtilities.invokeAndWait(() -> named(bacSiManHinh, "emr.print", JButton.class).doClick(0));
            await(() -> named(bacSiManHinh, "emr.status", JLabel.class).getText().contains("không có quyền"));
            assertEquals(truoc + 1, auditCount(daChonLuotKhamThanhVien, "EMR_PRINT"));
        } finally {
            setPrintGrant(true);
        }
        SwingUtilities.invokeAndWait(() -> {
            bacSiManHinh.onHide();
            assertFalse(bacSiManHinh.getActionBar().getBtnPrint().isEnabled());
            assertFalse(named(bacSiManHinh, "emr.status", JLabel.class).getText().contains("BA-" + daChonLuotKhamThanhVien));
        });
    }

    @Test
    void longSavedRecordKeepsEndTextOnAnAdditionalRenderedA4Page() throws Exception {
        var nguoiThucHien = signIn(bacSiThanhVien);
        var banGhi = BenhAnDienTuGhepNoi.create(vongDoiThanhVien).handle(daiLuotKham, nguoiThucHien, audit(nguoiThucHien), Action.VIEW)
                .valueOrThrow().hoSo();
        SwingUtilities.invokeAndWait(() -> {
            var cacTrang = BenhAnNgoaiTruTrangIn.pages(banGhi);
            assertTrue(cacTrang.size() > 1);
            assertTrue(cacTrang.get(cacTrang.size() - 1).getAccessibleContext().getAccessibleName().contains(DAI_KET_THUC));
            for (var tuoiBenhNhan : cacTrang) {
                assertEquals(1061, tuoiBenhNhan.getPreferredSize().height);
                assertEquals(750, tuoiBenhNhan.getPreferredSize().width);
                var hinhAnh = new BufferedImage(750, 1061, BufferedImage.TYPE_INT_RGB);
                var doHoa = hinhAnh.createGraphics();
                try {
                    tuoiBenhNhan.printAll(doHoa);
                } finally {
                    doHoa.dispose();
                }
                assertEquals(java.awt.Color.WHITE.getRGB(), hinhAnh.getRGB(12, 12));
                assertEquals(java.awt.Color.BLACK.getRGB(), hinhAnh.getRGB(70, 104));
            }
        });
    }

    @Test
    void examTabUsesTheSameReadOnlyPreviewAndClearsOnLeaving() throws Exception {
        signIn(bacSiThanhVien);
        var manHinh = new AtomicReference<KhamBenhManHinh>();
        SwingUtilities.invokeAndWait(() -> {
            var kham = new KhamBenhManHinh(KhamBenhCompositionRoot.createProduction(vongDoiThanhVien),
                    new TiepDonCompositionRoot(vongDoiThanhVien).getPrintSlipHandler(), BenhAnDienTuGhepNoi.create(vongDoiThanhVien));
            manHinh.set(kham);
            kham.openKhamBenhLuotKham(daChonLuotKhamThanhVien, ngayThanhVien, KhamBenhManHinh.MucLuotKham.XU_TRI);
        });
        var kham = manHinh.get();
        await(() -> kham.getClinicalTabs().getTitleAt(kham.getClinicalTabs().getSelectedIndex()).equals("Xử Trí"));
        SwingUtilities.invokeAndWait(() -> kham.getClinicalTabs().setSelectedIndex(kham.getClinicalTabs().indexOfTab("Bệnh Án Điện Tử")));
        await(() -> named(kham.getClinicalTabs(), "emr.status", JLabel.class).getText().startsWith("BA-" + daChonLuotKhamThanhVien + " "));
        SwingUtilities.invokeAndWait(() -> {
            kham.onHide();
            assertFalse(named(kham.getClinicalTabs(), "emr.print", JButton.class).isEnabled());
        });
    }

    private PhanQuyenNguCanh signIn(Account account) {
        vongDoiThanhVien.startSession(new DaHoanTatDangNhapPhien(account.id, NHAN + account.roleCode, "Nhân viên QA",
                new RoleChoice(account.roleId, account.roleCode, account.roleCode),
                new WorkScopeChoice(coSoThanhVien, "Cơ sở QA", khoaThanhVien, "Khoa QA"), UUID.randomUUID(), Instant.now()));
        return vongDoiThanhVien.currentAuthorizationContext().orElseThrow();
    }

    private static KiemToanTacNhanNguCanh audit(PhanQuyenNguCanh actor) {
        return new KiemToanTacNhanNguCanh(actor.idNhanVien(), actor.idVaiTro(), actor.maVaiTro(), actor.idCoSo(),
                actor.idKhoa(), "QA", UUID.randomUUID());
    }

    private static void setPrintGrant(boolean allow) throws Exception {
        try (var c = SqlConnection.getConnection()) {
            assertEquals(1, write(c, "UPDATE MaTranPhanQuyen SET duocPhep=? WHERE maVaiTro=? AND phanHe='BENH_AN_DIEN_TU' AND hanhDong='IN' AND isDeleted=0",
                    allow, bacSiThanhVien.roleId));
        }
    }

    private static int auditCount(int visit, String action) throws SQLException {
        try (var c = SqlConnection.getConnection()) {
            return id(c, """
                    SELECT COUNT(*) FROM NhatKyHoSoBenhAn
                    WHERE maLuotKham=? AND hanhDong=? AND maNhanVien=? AND maCoSo=? AND maKhoa=? AND ketQua='SUCCESS'
                    """, visit, action, bacSiThanhVien.id, coSoThanhVien, khoaThanhVien);
        }
    }

    private static int department(Connection c, int location, String name) throws SQLException {
        return id(c, "INSERT Khoa(maCoSo,tenKhoa) OUTPUT INSERTED.id VALUES (?,?)", location, NHAN + " " + name);
    }

    private static Account account(Connection c, String code) throws SQLException {
        int maVaiTro2 = id(c, "SELECT id FROM VaiTro WHERE tenVaiTro=? AND isDeleted=0", code);
        int nguoiDung = id(c, """
                INSERT NhanVien(maNhanVien,ho,ten,username) OUTPUT INSERTED.id VALUES (?,N'Nhân viên',?,?)
                """, NHAN + code, code, NHAN + code);
        write(c, "INSERT NhanVienVaiTro(maNhanVien,maVaiTro) VALUES (?,?)", nguoiDung, maVaiTro2);
        write(c, "INSERT NhanVienKhoa(maNhanVien,maKhoa) VALUES (?,?)", nguoiDung, khoaThanhVien);
        write(c, "INSERT PhanQuyenCoSo(maNhanVien,maCoSo) VALUES (?,?)", nguoiDung, coSoThanhVien);
        return new Account(nguoiDung, maVaiTro2, code);
    }

    private static int visit(Connection c, int patient, int location, int dept, LocalDate day, String summary,
                             String type, boolean locked) throws SQLException {
        return id(c, """
                INSERT LuotKham(maBenhNhan,maBacSi,maCoSo,maKhoa,ngayKham,thoiGianTiepNhan,
                                tomTatBenhAn,hinhThucDieuTri,trangThai,emrLocked)
                OUTPUT INSERTED.id VALUES (?,?,?,?,?,?,?,?,?,?)
                """, patient, bacSiThanhVien.id, location, dept, day, day.atTime(9, 10), summary, type,
                locked ? "HOAN_THANH" : "DANG_KHAM", locked);
    }

    private static int id(Connection c, String sql, Object... values) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) lenhTruyVan.setObject(i + 1, values[i]);
            try (var cacDong = lenhTruyVan.executeQuery()) {
                assertTrue(cacDong.next());
                return cacDong.getInt(1);
            }
        }
    }

    private static int write(Connection c, String sql, Object... values) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) lenhTruyVan.setObject(i + 1, values[i]);
            return lenhTruyVan.executeUpdate();
        }
    }

    private static void await(BooleanSupplier condition) throws Exception {
        var sanSang = new AtomicBoolean();
        for (int i = 0; i < 200; i++) {
            SwingUtilities.invokeAndWait(() -> sanSang.set(condition.getAsBoolean()));
            if (sanSang.get()) return;
            Thread.sleep(25);
        }
        fail("Hết thời gian chờ cập nhật dữ liệu trên EDT.");
    }

    private static <T extends Component> T named(Container root, String name, Class<T> type) {
        List<Component> dangCho = new ArrayList<>(List.of(root.getComponents()));
        for (int i = 0; i < dangCho.size(); i++) {
            Component thanhPhan = dangCho.get(i);
            if (name.equals(thanhPhan.getName())) return type.cast(thanhPhan);
            if (thanhPhan instanceof Container nutCay) dangCho.addAll(List.of(nutCay.getComponents()));
        }
        throw new AssertionError(name);
    }
}

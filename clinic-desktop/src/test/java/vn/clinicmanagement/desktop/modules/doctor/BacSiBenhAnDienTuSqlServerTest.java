package vn.clinicmanagement.desktop.modules.doctor;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.auth.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.DaXacThucNguoiDung.WorkScopeChoice;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reports.DocBenhAnDienTuHandler.Action;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.modules.examination.BenhAnDienTuGhepNoi;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhDesktop;
import vn.clinicmanagement.desktop.modules.print.examination.BenhAnNgoaiTruTrangIn;
import vn.clinicmanagement.desktop.modules.reception.TiepDonCompositionRoot;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository;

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
    private static final String TAG = "EMR-QA-" + UUID.randomUUID().toString().substring(0, 8);
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String SUMMARY_OLD = "Nội dung lượt cũ";
    private static final String SUMMARY_NEW = "Tóm tắt của lượt đang chọn";
    private static final String LONG_END = "Dòng cuối cùng của kết quả QA";
    private static LocalDate date;
    private static Account doctor;
    private static Account cashier;
    private static int facility;
    private static int department;
    private static int oldVisit;
    private static int selectedVisit;
    private static int otherDepartmentVisit;
    private static int otherFacilityVisit;
    private static int inpatientVisit;
    private static int longVisit;
    private static int deletedVisit;

    private PhienVongDoiDichVu lifecycle;

    private record Account(int id, int roleId, String roleCode) {}

    @BeforeAll
    static void seed() throws Exception {
        assertTrue(GraphicsEnvironment.isHeadless());
        date = LocalDate.now(ZONE);
        try (var c = SqlConnection.getConnection()) {
            assertTrue(c.getCatalog().startsWith("clinic_qa_doctor_"), "Cần SQL Server QA dành riêng cho Bàn bác sĩ.");
            c.setAutoCommit(false);
            facility = id(c, "INSERT CoSo(tenCoSo) OUTPUT INSERTED.id VALUES (?)", TAG + " cơ sở A");
            int facilityB = id(c, "INSERT CoSo(tenCoSo) OUTPUT INSERTED.id VALUES (?)", TAG + " cơ sở B");
            department = department(c, facility, "khoa A1");
            int departmentOther = department(c, facility, "khoa A2");
            int departmentB = department(c, facilityB, "khoa B");
            doctor = account(c, "DOCTOR");
            cashier = account(c, "CASHIER");
            int patient = id(c, """
                    INSERT BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh, gioiTinh)
                    OUTPUT INSERTED.id VALUES (?, N'Bệnh nhân', N'Tổng hợp QA', '1992-01-01', 'F')
                    """, TAG);
            oldVisit = visit(c, patient, facility, department, date.minusDays(2), SUMMARY_OLD, "NGOAI_TRU", true);
            selectedVisit = visit(c, patient, facility, department, date, SUMMARY_NEW, "NGOAI_TRU", false);
            otherDepartmentVisit = visit(c, patient, facility, departmentOther, date, "Khác khoa", "NGOAI_TRU", false);
            otherFacilityVisit = visit(c, patient, facilityB, departmentB, date, "Khác cơ sở", "NGOAI_TRU", false);
            inpatientVisit = visit(c, patient, facility, department, date.minusDays(18), "Nội trú QA", "NOI_TRU", true);
            longVisit = visit(c, patient, facility, department, date.minusDays(18),
                    ("Diễn biến lâm sàng kéo dài với dữ liệu tổng hợp.\n").repeat(108) + LONG_END, "NGOAI_TRU", true);
            deletedVisit = visit(c, patient, facility, department, date, "Đã xóa", "NGOAI_TRU", false);
            write(c, "UPDATE LuotKham SET isDeleted=1 WHERE id=?", deletedVisit);
            write(c, "INSERT ChanDoan(maLuotKham,chanDoanText,laChinh) VALUES (?,N'Chẩn đoán lượt cũ',1)", oldVisit);
            write(c, "INSERT ChanDoan(maLuotKham,chanDoanText,laChinh) VALUES (?,N'Chẩn đoán lượt mới',1)", selectedVisit);
            write(c, "INSERT ChanDoan(maLuotKham,chanDoanText,laChinh,isDeleted) VALUES (?,N'Chẩn đoán đã xóa',0,1)", selectedVisit);
            write(c, "UPDATE LuotKham SET doiTuongKham='BHYT' WHERE id=?", selectedVisit);
            write(c, "INSERT BaoHiem(maBenhNhan,soBaoHiem,ngayBatDau,ngayHetHan) VALUES (?,'QA-CARD-DUNG',?,?)",
                    patient, date.minusMonths(1), date.plusMonths(1));
            write(c, "INSERT BaoHiem(maBenhNhan,soBaoHiem,ngayBatDau,ngayHetHan) VALUES (?,'QA-CARD-SAU',?,?)",
                    patient, date.plusMonths(2), date.plusYears(1));
            c.commit();
        }
    }

    @BeforeEach
    void openLifecycle() {
        var connections = new JdbcConnectionProvider(new JdbcGiaoDichQuanLy());
        var audit = new JdbcKiemToanRepository(connections, SqlConnection::getConnection);
        lifecycle = new PhienVongDoiDichVu(NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)),
                Clock.systemUTC(), audit, Runnable::run);
    }

    @AfterEach
    void clearLifecycle() {
        lifecycle.clear();
    }

    @Test
    void readsAndAuthorizesPrintingForTheExactVisitAndAuditsBothActions() throws Exception {
        var actor = signIn(doctor);
        var handler = BenhAnDienTuGhepNoi.create(lifecycle);
        int beforeView = auditCount(selectedVisit, "EMR_VIEW");
        int beforePrint = auditCount(selectedVisit, "EMR_PRINT");
        var old = handler.handle(oldVisit, actor, audit(actor), Action.VIEW).valueOrThrow();
        var current = handler.handle(selectedVisit, actor, audit(actor), Action.VIEW).valueOrThrow();
        assertAll(() -> assertTrue(old.record().locked()), () -> assertFalse(current.record().locked()),
                () -> assertEquals(SUMMARY_OLD, old.record().document().summary()),
                () -> assertEquals(SUMMARY_NEW, current.record().document().summary()),
                () -> assertEquals("Chẩn đoán lượt mới", current.record().document().diagnosis()),
                () -> assertEquals("QA-CARD-DUNG", current.record().document().bhyt()),
                () -> assertEquals("BA-" + selectedVisit, current.record().document().recordNumber()),
                () -> assertEquals(TAG + " cơ sở A", current.record().facilityName()));
        assertTrue(current.canPrint());
        assertEquals(beforeView + 1, auditCount(selectedVisit, "EMR_VIEW"));
        assertEquals(beforePrint, auditCount(selectedVisit, "EMR_PRINT"));
        var prepared = handler.handle(selectedVisit, actor, audit(actor), Action.PRINT).valueOrThrow();
        assertEquals(current.record(), prepared.record());
        assertEquals(beforePrint + 1, auditCount(selectedVisit, "EMR_PRINT"));
    }

    @Test
    void rejectsOtherFacilitiesDepartmentsDeletedVisitsAndStaleSessions() throws Exception {
        var actor = signIn(doctor);
        var handler = BenhAnDienTuGhepNoi.create(lifecycle);
        for (int visit : List.of(otherDepartmentVisit, otherFacilityVisit, deletedVisit, Integer.MAX_VALUE)) {
            for (Action action : Action.values()) {
                assertEquals("EMR_NOT_FOUND", handler.handle(visit, actor, audit(actor), action).getErrorCode().orElseThrow());
            }
        }
        assertEquals("AUTHORIZATION_DENIED",
                handler.handle(selectedVisit, actor, audit(signIn(cashier)), Action.VIEW).getErrorCode().orElseThrow());
        assertEquals("AUTHORIZATION_DENIED",
                handler.handle(selectedVisit, actor, audit(actor), Action.PRINT).getErrorCode().orElseThrow());
        var unauthorized = lifecycle.currentAuthorizationContext().orElseThrow();
        assertEquals("AUTHORIZATION_DENIED",
                handler.handle(selectedVisit, unauthorized, audit(unauthorized), Action.VIEW).getErrorCode().orElseThrow());
        assertEquals(0, auditCount(otherDepartmentVisit, "EMR_PRINT"));
        assertEquals(0, auditCount(otherFacilityVisit, "EMR_VIEW"));
    }

    @Test
    void viewOnlyPermissionAndInpatientRecordsCannotPrintOutpatientForms() throws Exception {
        var actor = signIn(doctor);
        var handler = BenhAnDienTuGhepNoi.create(lifecycle);
        var inpatient = handler.handle(inpatientVisit, actor, audit(actor), Action.VIEW).valueOrThrow();
        assertFalse(inpatient.canPrint());
        assertEquals("EMR_PRINT_UNAVAILABLE",
                handler.handle(inpatientVisit, actor, audit(actor), Action.PRINT).getErrorCode().orElseThrow());

        int before = auditCount(selectedVisit, "EMR_PRINT");
        setPrintGrant(false);
        try {
            assertFalse(handler.handle(selectedVisit, actor, audit(actor), Action.VIEW).valueOrThrow().canPrint());
            assertEquals("AUTHORIZATION_DENIED",
                    handler.handle(selectedVisit, actor, audit(actor), Action.PRINT).getErrorCode().orElseThrow());
            assertEquals(before, auditCount(selectedVisit, "EMR_PRINT"));
        } finally {
            setPrintGrant(true);
        }
    }

    @Test
    void doctorPrintButtonOpensPreviewAndUsesTheCurrentQueueSelection() throws Exception {
        signIn(doctor);
        var screen = new AtomicReference<BacSiTramDesktop>();
        SwingUtilities.invokeAndWait(() -> {
            screen.set(new BacSiTramDesktop(BacSiCompositionRoot.create(lifecycle), lifecycle));
            assertFalse(screen.get().getActionBar().getBtnPrint().isEnabled());
            screen.get().onShow();
        });
        var doctorScreen = screen.get();
        await(() -> doctorScreen.getQueueSidebar().getPatients().stream().anyMatch(item -> item.getVisitId() == selectedVisit));
        int before = auditCount(selectedVisit, "EMR_PRINT");
        SwingUtilities.invokeAndWait(() -> {
            var queue = doctorScreen.getQueueSidebar();
            int index = java.util.stream.IntStream.range(0, queue.getPatients().size())
                    .filter(i -> queue.getPatients().get(i).getVisitId() == selectedVisit).findFirst().orElseThrow();
            queue.selectPatient(index);
            doctorScreen.getActionBar().getBtnPrint().doClick(0);
            var tabs = doctorScreen.getClinicalTabs();
            assertEquals("BA Điện Tử", tabs.getTitleAt(tabs.getSelectedIndex()));
            assertEquals(-1, tabs.indexOfTab("Phản Hồi"));
        });
        await(() -> named(doctorScreen, "emr.status", JLabel.class).getText().startsWith("BA-" + selectedVisit + " "));
        assertEquals(before, auditCount(selectedVisit, "EMR_PRINT"));
        SwingUtilities.invokeAndWait(() -> named(doctorScreen, "emr.print", JButton.class).doClick(0));
        await(() -> named(doctorScreen, "emr.print", JButton.class).isEnabled());
        assertEquals(before + 1, auditCount(selectedVisit, "EMR_PRINT"));
        setPrintGrant(false);
        try {
            SwingUtilities.invokeAndWait(() -> named(doctorScreen, "emr.print", JButton.class).doClick(0));
            await(() -> named(doctorScreen, "emr.status", JLabel.class).getText().contains("không có quyền"));
            assertEquals(before + 1, auditCount(selectedVisit, "EMR_PRINT"));
        } finally {
            setPrintGrant(true);
        }
        SwingUtilities.invokeAndWait(() -> {
            doctorScreen.onHide();
            assertFalse(doctorScreen.getActionBar().getBtnPrint().isEnabled());
            assertFalse(named(doctorScreen, "emr.status", JLabel.class).getText().contains("BA-" + selectedVisit));
        });
    }

    @Test
    void longSavedRecordKeepsEndTextOnAnAdditionalRenderedA4Page() throws Exception {
        var actor = signIn(doctor);
        var record = BenhAnDienTuGhepNoi.create(lifecycle).handle(longVisit, actor, audit(actor), Action.VIEW)
                .valueOrThrow().record();
        SwingUtilities.invokeAndWait(() -> {
            var pages = BenhAnNgoaiTruTrangIn.pages(record);
            assertTrue(pages.size() > 1);
            assertTrue(pages.get(pages.size() - 1).getAccessibleContext().getAccessibleName().contains(LONG_END));
            for (var page : pages) {
                assertEquals(1061, page.getPreferredSize().height);
                assertEquals(750, page.getPreferredSize().width);
                var image = new BufferedImage(750, 1061, BufferedImage.TYPE_INT_RGB);
                var graphics = image.createGraphics();
                try {
                    page.printAll(graphics);
                } finally {
                    graphics.dispose();
                }
                assertEquals(java.awt.Color.WHITE.getRGB(), image.getRGB(12, 12));
                assertEquals(java.awt.Color.BLACK.getRGB(), image.getRGB(70, 104));
            }
        });
    }

    @Test
    void examTabUsesTheSameReadOnlyPreviewAndClearsOnLeaving() throws Exception {
        signIn(doctor);
        var screen = new AtomicReference<KhamBenhDesktop>();
        SwingUtilities.invokeAndWait(() -> {
            var exam = new KhamBenhDesktop(KhamBenhCompositionRoot.createProduction(lifecycle),
                    new TiepDonCompositionRoot(lifecycle).getPrintSlipHandler(), BenhAnDienTuGhepNoi.create(lifecycle));
            screen.set(exam);
            exam.openVisit(selectedVisit, date, KhamBenhDesktop.MucLuotKham.XU_TRI);
        });
        var exam = screen.get();
        await(() -> exam.getClinicalTabs().getTitleAt(exam.getClinicalTabs().getSelectedIndex()).equals("Xử Trí"));
        SwingUtilities.invokeAndWait(() -> exam.getClinicalTabs().setSelectedIndex(exam.getClinicalTabs().indexOfTab("BA Điện Tử")));
        await(() -> named(exam.getClinicalTabs(), "emr.status", JLabel.class).getText().startsWith("BA-" + selectedVisit + " "));
        SwingUtilities.invokeAndWait(() -> {
            exam.onHide();
            assertFalse(named(exam.getClinicalTabs(), "emr.print", JButton.class).isEnabled());
        });
    }

    private PhanQuyenNguCanh signIn(Account account) {
        lifecycle.startSession(new DaHoanTatDangNhapPhien(account.id, TAG + account.roleCode, "Nhân viên QA",
                new RoleChoice(account.roleId, account.roleCode, account.roleCode),
                new WorkScopeChoice(facility, "Cơ sở QA", department, "Khoa QA"), UUID.randomUUID(), Instant.now()));
        return lifecycle.currentAuthorizationContext().orElseThrow();
    }

    private static KiemToanTacNhanNguCanh audit(PhanQuyenNguCanh actor) {
        return new KiemToanTacNhanNguCanh(actor.employeeId(), actor.roleId(), actor.roleCode(), actor.facilityId(),
                actor.departmentId(), "QA", UUID.randomUUID());
    }

    private static void setPrintGrant(boolean allow) throws Exception {
        try (var c = SqlConnection.getConnection()) {
            assertEquals(1, write(c, "UPDATE MaTranPhanQuyen SET duocPhep=? WHERE maVaiTro=? AND phanHe='EMR' AND hanhDong='IN' AND isDeleted=0",
                    allow, doctor.roleId));
        }
    }

    private static int auditCount(int visit, String action) throws SQLException {
        try (var c = SqlConnection.getConnection()) {
            return id(c, """
                    SELECT COUNT(*) FROM NhatKyHoSoBenhAn
                    WHERE maLuotKham=? AND hanhDong=? AND maNhanVien=? AND maCoSo=? AND maKhoa=? AND ketQua='SUCCESS'
                    """, visit, action, doctor.id, facility, department);
        }
    }

    private static int department(Connection c, int location, String name) throws SQLException {
        return id(c, "INSERT Khoa(maCoSo,tenKhoa) OUTPUT INSERTED.id VALUES (?,?)", location, TAG + " " + name);
    }

    private static Account account(Connection c, String code) throws SQLException {
        int roleId = id(c, "SELECT id FROM VaiTro WHERE tenVaiTro=? AND isDeleted=0", code);
        int user = id(c, """
                INSERT NhanVien(maNhanVien,ho,ten,username) OUTPUT INSERTED.id VALUES (?,N'Nhân viên',?,?)
                """, TAG + code, code, TAG + code);
        write(c, "INSERT NhanVienVaiTro(maNhanVien,maVaiTro) VALUES (?,?)", user, roleId);
        write(c, "INSERT NhanVienKhoa(maNhanVien,maKhoa) VALUES (?,?)", user, department);
        write(c, "INSERT PhanQuyenCoSo(maNhanVien,maCoSo) VALUES (?,?)", user, facility);
        return new Account(user, roleId, code);
    }

    private static int visit(Connection c, int patient, int location, int dept, LocalDate day, String summary,
                             String type, boolean locked) throws SQLException {
        return id(c, """
                INSERT LuotKham(maBenhNhan,maBacSi,maCoSo,maKhoa,ngayKham,thoiGianTiepNhan,
                                tomTatBenhAn,hinhThucDieuTri,trangThai,emrLocked)
                OUTPUT INSERTED.id VALUES (?,?,?,?,?,?,?,?,?,?)
                """, patient, doctor.id, location, dept, day, day.atTime(9, 10), summary, type,
                locked ? "HOAN_THANH" : "DANG_KHAM", locked);
    }

    private static int id(Connection c, String sql, Object... values) throws SQLException {
        try (var ps = c.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) ps.setObject(i + 1, values[i]);
            try (var rows = ps.executeQuery()) {
                assertTrue(rows.next());
                return rows.getInt(1);
            }
        }
    }

    private static int write(Connection c, String sql, Object... values) throws SQLException {
        try (var ps = c.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) ps.setObject(i + 1, values[i]);
            return ps.executeUpdate();
        }
    }

    private static void await(BooleanSupplier condition) throws Exception {
        var ready = new AtomicBoolean();
        for (int i = 0; i < 200; i++) {
            SwingUtilities.invokeAndWait(() -> ready.set(condition.getAsBoolean()));
            if (ready.get()) return;
            Thread.sleep(25);
        }
        fail("Hết thời gian chờ cập nhật dữ liệu trên EDT.");
    }

    private static <T extends Component> T named(Container root, String name, Class<T> type) {
        List<Component> pending = new ArrayList<>(List.of(root.getComponents()));
        for (int i = 0; i < pending.size(); i++) {
            Component component = pending.get(i);
            if (name.equals(component.getName())) return type.cast(component);
            if (component instanceof Container node) pending.addAll(List.of(node.getComponents()));
        }
        throw new AssertionError(name);
    }
}

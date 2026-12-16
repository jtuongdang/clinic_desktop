package vn.clinicmanagement.desktop.modules.hr;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.auth.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.DaXacThucNguoiDung.WorkScopeChoice;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.modules.hr.components.NhanSuTienLuongPanel;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository;

import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "clinic.qa.payroll.sql", matches = "true")
final class TienLuongSqlServerQaTest {
    private static final String TAG = "PQA-" + UUID.randomUUID().toString().substring(0, 8);
    private static int facility;
    private static int department;
    private static int employee;
    private static int admin;
    private static int doctorRole;
    private static int adminRole;
    private static int patient;
    private PhienVongDoiDichVu lifecycle;
    private NhanSuCompositionRoot.Services hr;

    @BeforeEach
    void openSession() {
        var connections = new JdbcConnectionProvider(new JdbcGiaoDichQuanLy());
        var sessionAudit = new JdbcKiemToanRepository(connections, SqlConnection::getConnection);
        lifecycle = new PhienVongDoiDichVu(NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)),
                Clock.systemUTC(), sessionAudit, Runnable::run);
        hr = NhanSuCompositionRoot.createProduction();
    }

    @AfterEach
    void closeSession() {
        lifecycle.clear();
    }

    @BeforeAll
    static void seed() throws Exception {
        assertTrue(GraphicsEnvironment.isHeadless());
        try (var c = SqlConnection.getConnection()) {
            assertTrue(c.getCatalog().startsWith("clinic_qa_payroll_"), "Cần cơ sở dữ liệu QA dành riêng cho tiền lương.");
            c.setAutoCommit(false);
            facility = id(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES (?)", TAG + " cơ sở");
            department = id(c, "INSERT Khoa(maCoSo,tenKhoa) OUTPUT inserted.id VALUES (?,?)", facility, TAG + " khoa");
            adminRole = id(c, "SELECT id FROM VaiTro WHERE tenVaiTro='ADMIN' AND isDeleted=0");
            doctorRole = id(c, "SELECT id FROM VaiTro WHERE tenVaiTro='DOCTOR' AND isDeleted=0");
            admin = addEmployee(c, TAG + "-AD", adminRole);
            employee = addEmployee(c, TAG + "-DR", doctorRole);
            patient = id(c, "INSERT BenhNhan(maBenhNhanFormat, ho, ten, ngaySinh) OUTPUT inserted.id VALUES (?,N'QA',N'Tiền lương','1990-01-01')", TAG);
            c.commit();
        }
    }

    @Test
    void recalculationRefreshesVisitCommissionAndReadsAttendance() throws Exception {
        var actor = signInAdmin();
        LocalDate first = newPeriod();
        int attendanceId;
        try (var c = SqlConnection.getConnection()) {
            visit(c, first.atStartOfDay(), false);
            visit(c, first.minusDays(1).atTime(23, 59), false);
            visit(c, first.plusMonths(1).atStartOfDay(), false);
            visit(c, first.plusDays(1).atTime(9, 0), true);
            int shiftType = id(c, "INSERT LoaiCa(tenLoaiCa) OUTPUT inserted.id VALUES (?)", TAG);
            int shift = id(c, """
                    INSERT CaTruc(maLoaiCa,tenCa,gioBatDau,gioKetThuc)
                    OUTPUT inserted.id VALUES (?,?,'08:00','16:00')
                    """, shiftType, TAG);
            int schedule = id(c, """
                    INSERT LichLamViec(maNhanVien,maCaTruc,maCoSo,maKhoa,ngayLamViec)
                    OUTPUT inserted.id VALUES (?,?,?,?,?)
                    """, employee, shift, facility, department, first);
            attendanceId = id(c, """
                    INSERT ChamCong(maLichLamViec,thoiGianCheckIn,thoiGianCheckOut,soGioLam)
                    OUTPUT inserted.id VALUES (?,?,?,?)
                    """, schedule, first.atTime(8, 0), first.atTime(16, 0), amount(8));
        }
        int period = calculate(first, actor);
        assertEquals(period, period(first));
        money(30000, line(period).examCommission());
        money(5630000, line(period).netSalary());
        var attendance = hr.readPort().listAttendance(facility, first.getMonthValue(), first.getYear());
        assertEquals(1, attendance.size());
        money(8, attendance.get(0).hoursWorked());
        hr.readPort().adjustAttendance(attendanceId, first.atTime(8, 0), first.atTime(14, 0),
                "VE_SOM", admin);
        calculate(first, actor);
        money(5630000, line(period).netSalary());
        money(6, hr.readPort().listAttendance(facility, first.getMonthValue(), first.getYear()).get(0).hoursWorked());
        try (var c = SqlConnection.getConnection()) {
            visit(c, first.plusDays(2).atTime(9, 0), false);
        }
        assertEquals(period, calculate(first, actor));
        money(60000, line(period).examCommission());
        money(5660000, line(period).netSalary());
        assertEquals(3, auditCount(period, "PAYROLL_CALCULATED"));
    }

    @Test
    void repeatCalculationPreservesManualAdjustmentsAndCanRestoreAutomaticValues() throws Exception {
        var actor = signInAdmin();
        LocalDate first = newPeriod();
        int period = calculate(first, actor);
        int lineId = line(period).id();
        hr.payroll().adjust(lineId, amount(240000), amount(46000), amount(12000), actor).valueOrThrow();
        try (var c = SqlConnection.getConnection()) {
            visit(c, first.atTime(9, 0), false);
        }
        calculate(first, actor);
        var updated = line(period);
        assertAll(() -> money(240000, updated.allowance()), () -> money(46000, updated.examCommission()),
                () -> money(12000, updated.deduction()), () -> money(5774000, updated.netSalary()));
        assertTrue(updated.manualAllowance());
        assertTrue(updated.manualCommission());

        hr.payroll().adjust(lineId, null, null, amount(12000), actor).valueOrThrow();
        var automatic = line(period);
        assertAll(() -> money(100000, automatic.allowance()), () -> money(30000, automatic.examCommission()),
                () -> money(5618000, automatic.netSalary()));
        assertFalse(automatic.manualAllowance());
        assertFalse(automatic.manualCommission());
        assertEquals(2, auditCount(lineId, "PAYROLL_LINE_ADJUSTED"));
    }

    @Test
    void verifiesPermissionsWithRealSessionAndAssignments() throws Exception {
        LocalDate first = newPeriod();
        var actor = signInAdmin();
        int period = calculate(first, actor);
        int lineId = line(period).id();

        var doctor = signIn(employee, doctorRole, "DOCTOR");
        assertAll("session and role",
                () -> rejects("AUTHORIZATION_DENIED", hr.payroll().calculate(first.getMonthValue(), first.getYear(), doctor)),
                () -> rejects("AUTHORIZATION_DENIED", hr.payroll().setClosed(period, true, doctor)),
                () -> rejects("AUTHORIZATION_DENIED", hr.payroll().adjust(lineId, null, null, amount(50), doctor)),
                () -> rejects("AUTHORIZATION_DENIED", hr.payroll().setClosed(period, true, actor)),
                () -> rejects("AUTHORIZATION_DENIED", hr.payroll().setClosed(period, true, null)));

        var current = signInAdmin();
        try (var c = SqlConnection.getConnection()) {
            execute(c, "UPDATE NhanVienKhoa SET isDeleted=1 WHERE maKhoa=? AND maNhanVien=?", department, admin);
        }
        try {
            rejects("AUTHORIZATION_DENIED", hr.payroll().setClosed(period, true, current));
        } finally {
            try (var c = SqlConnection.getConnection()) {
                execute(c, "UPDATE NhanVienKhoa SET isDeleted=0 WHERE maKhoa=? AND maNhanVien=?", department, admin);
            }
        }
        lifecycle.clear();
        rejects("AUTHORIZATION_DENIED", hr.payroll().setClosed(period, true, current));
        assertEquals(0, auditCount(period, "PAYROLL_PERIOD_LOCKED"));
        money(0, line(period).deduction());
    }

    @Test
    void headlessPanelReportsLockedCalculationAndClearsPayrollOnRoleChange() throws Exception {
        var actor = signInAdmin();
        var first = newPeriod();
        int period = calculate(first, actor);
        hr.payroll().setClosed(period, true, actor).valueOrThrow();
        var warning = new CountDownLatch(1);
        var loaded = new CountDownLatch(1);
        var status = new AtomicReference<String>();
        var panel = new AtomicReference<NhanSuTienLuongPanel>();
        SwingUtilities.invokeAndWait(() -> {
            panel.set(new NhanSuTienLuongPanel(hr.readPort(), hr.payroll(), new JComboBox<>(), message -> {
                status.set(message);
                warning.countDown();
            }, ignored -> {}, total -> {
                if (!"0đ".equals(total)) loaded.countDown();
            }, (month, year) -> {}));
            panel.get().loadPayrollPeriods("");
        });
        assertTrue(loaded.await(8, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(panel.get().getTblPayrollPeriods().getRowCount() > 0);
            assertTrue(panel.get().getTblPayroll().getRowCount() > 0);
            panel.get().calculatePayroll(first.getMonthValue(), first.getYear());
        });
        assertTrue(warning.await(8, TimeUnit.SECONDS));
        assertTrue(status.get().contains("đã chốt"), status::get);
        assertEquals(1, auditCount(period, "PAYROLL_CALCULATED"));

        signIn(employee, doctorRole, "DOCTOR");
        SwingUtilities.invokeAndWait(() -> {
            panel.get().showPayrollPeriodsOverview("");
            assertEquals(0, panel.get().getTblPayrollPeriods().getRowCount());
            assertEquals(0, panel.get().getTblPayroll().getRowCount());
            assertFalse(panel.get().ownsLoadedPayroll());
        });
    }

    @Test
    void missingPeriodsAndInvalidAmountsAreReported() throws Exception {
        var actor = signInAdmin();
        rejects("PAYROLL_PERIOD_NOT_FOUND", hr.payroll().setClosed(Integer.MAX_VALUE, true, actor));
        rejects("PAYROLL_PERIOD_NOT_FOUND", hr.payroll().setClosed(Integer.MAX_VALUE, false, actor));
        rejects("PAYROLL_LINE_NOT_FOUND", hr.payroll().adjust(Integer.MAX_VALUE, null, null, amount(0), actor));
        rejects("INVALID_PAYROLL_PERIOD", hr.payroll().calculate(13, 2040, actor));
        var first = newPeriod();
        int period = calculate(first, actor);
        int lineId = line(period).id();
        rejects("INVALID_PAYROLL_AMOUNT", hr.payroll().adjust(lineId, amount(-1), null, amount(0), actor));
        rejects("INVALID_PAYROLL_AMOUNT", hr.payroll().adjust(lineId, null, new BigDecimal("0.001"), amount(0), actor));
        rejects("INVALID_PAYROLL_AMOUNT", hr.payroll().adjust(lineId, null, null, null, actor));
        assertEquals(0, auditCount(lineId, "PAYROLL_LINE_ADJUSTED"));
    }

    @Test
    void locksReopensAndAuditsTheActualActor() throws Exception {
        var actor = signInAdmin();
        var first = newPeriod();
        int period = calculate(first, actor);
        int lineId = line(period).id();
        hr.payroll().setClosed(period, true, actor).valueOrThrow();
        assertTrue(hr.readPort().listPayrollPeriods().stream().anyMatch(row -> row.id() == period && row.closed()));
        rejects("PAYROLL_PERIOD_LOCKED", hr.payroll().calculate(first.getMonthValue(), first.getYear(), actor));
        rejects("PAYROLL_PERIOD_LOCKED", hr.payroll().adjust(lineId, amount(9), null, amount(0), actor));
        rejects("PAYROLL_PERIOD_STATE_UNCHANGED", hr.payroll().setClosed(period, true, actor));
        hr.payroll().setClosed(period, false, actor).valueOrThrow();
        assertTrue(hr.readPort().listPayrollPeriods().stream().anyMatch(row -> row.id() == period && !row.closed()));
        rejects("PAYROLL_PERIOD_STATE_UNCHANGED", hr.payroll().setClosed(period, false, actor));
        hr.payroll().adjust(lineId, amount(9), null, amount(0), actor).valueOrThrow();
        assertEquals(1, auditCount(period, "PAYROLL_CALCULATED"));
        assertEquals(1, auditCount(period, "PAYROLL_PERIOD_LOCKED"));
        assertEquals(1, auditCount(period, "PAYROLL_PERIOD_REOPENED"));
        assertEquals(1, auditCount(lineId, "PAYROLL_LINE_ADJUSTED"));
        try (var c = SqlConnection.getConnection()) {
            assertEquals(admin, id(c, "SELECT updatedBy FROM KyLuong WHERE id=?", period));
            assertEquals(admin, id(c, "SELECT updatedBy FROM BangLuong WHERE id=?", lineId));
        }
    }

    @Test
    void legacyValuesRemainAvailableUntilExplicitlyReset() throws Exception {
        var actor = signInAdmin();
        var first = newPeriod();
        int period = calculate(first, actor);
        int lineId = line(period).id();
        try (var c = SqlConnection.getConnection()) {
            execute(c, """
                    UPDATE BangLuong SET phuCapThuCong=NULL, thuLaoKhamThuCong=NULL,
                                         tongPhuCap=212000, tongThuLaoKham=73000
                    WHERE id=?
                    """, lineId);
            visit(c, first.atTime(9, 0), false);
        }
        calculate(first, actor);
        money(212000, line(period).allowance());
        money(73000, line(period).examCommission());
        hr.payroll().adjust(lineId, null, null, amount(0), actor).valueOrThrow();
        money(100000, line(period).allowance());
        money(30000, line(period).examCommission());
    }

    @Test
    void simultaneousCalculationCreatesOnePeriodAndOneLinePerEmployee() throws Exception {
        var actor = signInAdmin();
        var first = newPeriod();
        Callable<KetQua<Integer>> calculate = () -> hr.payroll().calculate(first.getMonthValue(), first.getYear(), actor);
        var results = runTogether(calculate, calculate);
        int period = results.get(0).valueOrThrow();
        assertEquals(period, results.get(1).valueOrThrow());
        try (var c = SqlConnection.getConnection()) {
            assertEquals(1, id(c, "SELECT COUNT(*) FROM KyLuong WHERE nam=? AND thang=? AND isDeleted=0",
                    first.getYear(), first.getMonthValue()));
            assertEquals(0, id(c, """
                    SELECT COUNT(*) FROM (
                        SELECT maNhanVien FROM BangLuong WHERE maKyLuong=? AND isDeleted=0
                        GROUP BY maNhanVien HAVING COUNT(*) > 1
                    ) duplicates
                    """, period));
        }
        assertEquals(2, auditCount(period, "PAYROLL_CALCULATED"));
    }

    @Test
    void concurrentClosingAndAdjustmentCannotModifyAnAlreadyClosedPeriod() throws Exception {
        var actor = signInAdmin();
        int period = calculate(newPeriod(), actor);
        int lineId = line(period).id();
        var results = runTogether(() -> hr.payroll().setClosed(period, true, actor),
                () -> hr.payroll().adjust(lineId, null, null, amount(12000), actor));
        results.get(0).valueOrThrow();
        var adjustment = results.get(1);
        if (adjustment.isSuccess()) {
            try (var c = SqlConnection.getConnection()) {
                int closeEvent = id(c, "SELECT id FROM NhatKyHeThong WHERE hanhDong='PAYROLL_PERIOD_LOCKED' AND maDoiTuong=?", period);
                int adjustEvent = id(c, "SELECT id FROM NhatKyHeThong WHERE hanhDong='PAYROLL_LINE_ADJUSTED' AND maDoiTuong=?", lineId);
                assertTrue(adjustEvent < closeEvent);
            }
            money(12000, line(period).deduction());
        } else {
            rejects("PAYROLL_PERIOD_LOCKED", adjustment);
            money(0, line(period).deduction());
        }
        assertEquals(1, auditCount(period, "PAYROLL_PERIOD_LOCKED"));
        rejects("PAYROLL_PERIOD_LOCKED", hr.payroll().adjust(lineId, null, null, amount(1), actor));
    }

    @Test
    void sqlFailureRollsBackPeriodAndLines() throws Exception {
        var actor = signInAdmin();
        var first = newPeriod();
        try (var c = SqlConnection.getConnection()) {
            execute(c, "UPDATE NhanVien SET luongCoBan=9999999999999999.99, heSoLuong=2 WHERE id=?", employee);
        }
        try {
            rejects("TRANSACTION_FAILED", hr.payroll().calculate(first.getMonthValue(), first.getYear(), actor));
            try (var c = SqlConnection.getConnection()) {
                assertEquals(0, id(c, "SELECT COUNT(*) FROM KyLuong WHERE nam=? AND thang=?",
                        first.getYear(), first.getMonthValue()));
            }
        } finally {
            try (var c = SqlConnection.getConnection()) {
                execute(c, "UPDATE NhanVien SET luongCoBan=5000000, heSoLuong=1.1 WHERE id=?", employee);
            }
        }
        assertEquals(1, auditCount(calculate(first, actor), "PAYROLL_CALCULATED"));
    }

    private static List<KetQua<Integer>> runTogether(Callable<KetQua<Integer>> first,
                                                      Callable<KetQua<Integer>> second) throws Exception {
        var ready = new CountDownLatch(2);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var a = executor.submit(() -> {
                ready.countDown();
                assertTrue(ready.await(5, TimeUnit.SECONDS));
                return first.call();
            });
            var b = executor.submit(() -> {
                ready.countDown();
                assertTrue(ready.await(5, TimeUnit.SECONDS));
                return second.call();
            });
            return List.of(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS));
        } finally {
            executor.shutdownNow();
        }
    }

    private static int auditCount(int resourceId, String event) throws SQLException {
        try (var c = SqlConnection.getConnection()) {
            return id(c, """
                    SELECT COUNT(*) FROM NhatKyHeThong
                    WHERE hanhDong=? AND maDoiTuong=? AND maNhanVien=? AND maVaiTro=?
                      AND maCoSo=? AND maKhoa=? AND ketQua='SUCCESS'
                    """, event, resourceId, admin, adminRole, facility, department);
        }
    }

    private int calculate(LocalDate first, PhanQuyenNguCanh actor) {
        return hr.payroll().calculate(first.getMonthValue(), first.getYear(), actor).valueOrThrow();
    }

    private PhanQuyenNguCanh signInAdmin() {
        return signIn(admin, adminRole, "ADMIN");
    }

    private PhanQuyenNguCanh signIn(int employeeId, int roleId, String role) {
        lifecycle.startSession(new DaHoanTatDangNhapPhien(employeeId, TAG, "Nhân viên QA",
                new RoleChoice(roleId, role, role), new WorkScopeChoice(facility, "Cơ sở QA", department, "Khoa QA"),
                UUID.randomUUID(), Instant.now()));
        return lifecycle.currentAuthorizationContext().orElseThrow();
    }

    private static void rejects(String code, KetQua<?> result) {
        assertEquals(code, result.getErrorCode().orElse(null), () -> result.getError().toString());
    }

    private static LocalDate newPeriod() throws SQLException {
        try (var c = SqlConnection.getConnection()) {
            return LocalDate.of(id(c, "SELECT ISNULL(MAX(nam), 2049) + 1 FROM KyLuong WHERE nam >= 2050"), 2, 1);
        }
    }

    private static int period(LocalDate start) throws SQLException {
        try (var c = SqlConnection.getConnection()) {
            return id(c, "SELECT id FROM KyLuong WHERE nam=? AND thang=? AND isDeleted=0", start.getYear(), start.getMonthValue());
        }
    }

    private static vn.clinicmanagement.application.hr.NhanSuReadPort.PayrollRow line(int period) {
        return NhanSuCompositionRoot.createProduction().readPort().listPayroll(period).stream()
                .filter(row -> row.maNhanVien().equals(TAG + "-DR")).findFirst().orElseThrow();
    }

    private static int addEmployee(Connection c, String code, int role) throws SQLException {
        int id = id(c, """
                INSERT NhanVien(maNhanVien, ho, ten, username, luongCoBan, heSoLuong, phuCap)
                OUTPUT inserted.id VALUES (?,N'QA',N'Tiền lương',?,5000000,1.1,100000)
                """, code, code);
        execute(c, "INSERT NhanVienVaiTro(maNhanVien,maVaiTro) VALUES (?,?)", id, role);
        execute(c, "INSERT NhanVienKhoa(maNhanVien,maKhoa) VALUES (?,?)", id, department);
        execute(c, "INSERT PhanQuyenCoSo(maNhanVien,maCoSo) VALUES (?,?)", id, facility);
        return id;
    }

    private static void visit(Connection c, java.time.LocalDateTime time, boolean deleted) throws SQLException {
        execute(c, """
                INSERT LuotKham(maBenhNhan,maBacSi,maCoSo,maKhoa,ngayKham,thoiGianTiepNhan,isDeleted)
                VALUES (?,?,?,?,?,?,?)
                """, patient, employee, facility, department, time.toLocalDate(), time, deleted);
    }

    private static int id(Connection c, String sql, Object... args) throws SQLException {
        try (var ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            try (var rows = ps.executeQuery()) {
                assertTrue(rows.next(), sql);
                return rows.getInt(1);
            }
        }
    }

    private static void execute(Connection c, String sql, Object... args) throws SQLException {
        try (var ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            ps.executeUpdate();
        }
    }

    private static BigDecimal amount(long value) {
        return BigDecimal.valueOf(value);
    }

    private static void money(long value, BigDecimal actual) {
        assertEquals(0, amount(value).compareTo(actual), () -> "Expected " + value + ", actual " + actual);
    }
}

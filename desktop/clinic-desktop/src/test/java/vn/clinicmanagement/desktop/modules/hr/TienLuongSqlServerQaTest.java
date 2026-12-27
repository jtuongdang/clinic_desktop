package vn.clinicmanagement.desktop.modules.hr;

import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.WorkScopeChoice;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.modules.hr.components.KyLuongVaBangLuongKhung;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;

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
    private static final String NHAN = "PQA-" + UUID.randomUUID().toString().substring(0, 8);
    private static int coSoThanhVien;
    private static int khoaThanhVien;
    private static int nhanVienThanhVien;
    private static int quanTriThanhVien;
    private static int vaiTroBacSi;
    private static int vaiTroQuanTri;
    private static int benhNhanThanhVien;
    private static int qaPeriodCounter;
    private static int qaShift;
    private PhienVongDoiDichVu vongDoiThanhVien;
    private NhanSuCompositionRoot.Services nhanSu;

    @BeforeEach
    void openSession() {
        var nguonKetNoi = new JdbcConnectionProvider(new JdbcGiaoDichQuanLy());
        var phienKiemToan = new KiemToanWriteRepository(nguonKetNoi, SqlConnection::getConnection);
        vongDoiThanhVien = new PhienVongDoiDichVu(NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)),
                Clock.systemUTC(), phienKiemToan, Runnable::run);
        nhanSu = NhanSuCompositionRoot.createProduction();
    }

    @AfterEach
    void closeSession() {
        vongDoiThanhVien.clear();
    }

    @BeforeAll
    static void seed() throws Exception {
        assertTrue(GraphicsEnvironment.isHeadless());
        try (var c = SqlConnection.getConnection()) {
            assertTrue(c.getCatalog().startsWith("clinic_qa_payroll_"), "Cần cơ sở dữ liệu QA dành riêng cho tiền lương.");
            c.setAutoCommit(false);
            coSoThanhVien = id(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES (?)", NHAN + " cơ sở");
            khoaThanhVien = id(c, "INSERT Khoa(maCoSo,tenKhoa) OUTPUT inserted.id VALUES (?,?)", coSoThanhVien, NHAN + " khoa");
            vaiTroQuanTri = id(c, "SELECT id FROM VaiTro WHERE tenVaiTro='ADMIN' AND isDeleted=0");
            vaiTroBacSi = id(c, "SELECT id FROM VaiTro WHERE tenVaiTro='DOCTOR' AND isDeleted=0");
            quanTriThanhVien = addEmployee(c, NHAN + "-AD", vaiTroQuanTri);
            nhanVienThanhVien = addEmployee(c, NHAN + "-DR", vaiTroBacSi);
            benhNhanThanhVien = id(c, "INSERT BenhNhan(maBenhNhanFormat, ho, ten, ngaySinh) OUTPUT inserted.id VALUES (?,N'QA',N'Tiền lương','1990-01-01')", NHAN);
            execute(c, "INSERT CauHinhThamSoLuong(maVaiTro,maKhoa,soNgayCongChuan,soGioCongChuan,heSoTangCa,donGiaLuotKham,phuCapCaTruc,thuongChuyenCan,tyLeBhxh) VALUES(?,?,1,8,1.5,30000,0,0,0)", vaiTroBacSi, khoaThanhVien);
            int type = id(c, "INSERT LoaiCa(tenLoaiCa) OUTPUT inserted.id VALUES(?)", NHAN);
            qaShift = id(c, "INSERT CaTruc(maLoaiCa,tenCa,gioBatDau,gioKetThuc) OUTPUT inserted.id VALUES(?,?,'08:00','16:00')", type, NHAN);
            c.commit();
        }
    }

    @Test
    void recalculationRefreshesVisitCommissionAndReadsAttendance() throws Exception {
        var nguoiThucHien = signInAdmin();
        LocalDate dauTien = newPeriod(false);
        int maChamCong;
        try (var c = SqlConnection.getConnection()) {
            visit(c, dauTien.atStartOfDay(), false);
            visit(c, dauTien.minusDays(1).atTime(23, 59), false);
            visit(c, dauTien.plusMonths(1).atStartOfDay(), false);
            visit(c, dauTien.plusDays(1).atTime(9, 0), true);
            int loaiCaTruc = id(c, "INSERT LoaiCa(tenLoaiCa) OUTPUT inserted.id VALUES (?)", NHAN);
            int caTruc = id(c, """
                    INSERT CaTruc(maLoaiCa,tenCa,gioBatDau,gioKetThuc)
                    OUTPUT inserted.id VALUES (?,?,'08:00','16:00')
                    """, loaiCaTruc, NHAN);
            int lichLamViec = id(c, """
                    INSERT LichLamViec(maNhanVien,maCaTruc,maCoSo,maKhoa,ngayLamViec)
                    OUTPUT inserted.id VALUES (?,?,?,?,?)
                    """, nhanVienThanhVien, caTruc, coSoThanhVien, khoaThanhVien, dauTien);
            maChamCong = id(c, """
                    INSERT ChamCong(maLichLamViec,thoiGianCheckIn,thoiGianCheckOut,soGioLam)
                    OUTPUT inserted.id VALUES (?,?,?,?)
                    """, lichLamViec, dauTien.atTime(8, 0), dauTien.atTime(16, 0), amount(8));
        }
        int ky = calculate(dauTien, nguoiThucHien);
        assertEquals(ky, period(dauTien));
        money(30000, line(ky).hoaHongKham());
        money(5630000, line(ky).luongThucLanh());
        var chamCong = nhanSu.readPort().getBangChamCongTheoThang(coSoThanhVien, dauTien.getMonthValue(), dauTien.getYear());
        assertEquals(1, chamCong.size());
        money(8, chamCong.get(0).soGioLam());
        nhanSu.readPort().adjustBanGhiChamCong(maChamCong, dauTien.atTime(8, 0), dauTien.atTime(14, 0),
                "VE_SOM", quanTriThanhVien);
        calculate(dauTien, nguoiThucHien);
        money(4230000, line(ky).luongThucLanh());
        money(6, nhanSu.readPort().getBangChamCongTheoThang(coSoThanhVien, dauTien.getMonthValue(), dauTien.getYear()).get(0).soGioLam());
        try (var c = SqlConnection.getConnection()) {
            visit(c, dauTien.plusDays(2).atTime(9, 0), false);
        }
        assertEquals(ky, calculate(dauTien, nguoiThucHien));
        money(60000, line(ky).hoaHongKham());
        money(4260000, line(ky).luongThucLanh());
        assertEquals(3, auditCount(ky, "PAYROLL_CALCULATED"));
    }

    @Test
    void repeatCalculationPreservesManualAdjustmentsAndCanRestoreAutomaticValues() throws Exception {
        var nguoiThucHien = signInAdmin();
        LocalDate dauTien = newPeriod();
        int ky = calculate(dauTien, nguoiThucHien);
        int maDongChiTiet = line(ky).id();
        nhanSu.payroll().adjust(maDongChiTiet, amount(240000), amount(46000), amount(12000), nguoiThucHien).valueOrThrow();
        try (var c = SqlConnection.getConnection()) {
            visit(c, dauTien.atTime(9, 0), false);
        }
        calculate(dauTien, nguoiThucHien);
        var updated = line(ky);
        assertAll(() -> money(240000, updated.phuCap()), () -> money(46000, updated.hoaHongKham()),
                () -> money(12000, updated.khoanTru()), () -> money(5774000, updated.luongThucLanh()));
        assertTrue(updated.phuCapThuCong());
        assertTrue(updated.hoaHongThuCong());

        nhanSu.payroll().adjust(maDongChiTiet, null, null, amount(12000), nguoiThucHien).valueOrThrow();
        var tuDong = line(ky);
        assertAll(() -> money(100000, tuDong.phuCap()), () -> money(30000, tuDong.hoaHongKham()),
                () -> money(5618000, tuDong.luongThucLanh()));
        assertFalse(tuDong.phuCapThuCong());
        assertFalse(tuDong.hoaHongThuCong());
        assertEquals(2, auditCount(maDongChiTiet, "PAYROLL_LINE_ADJUSTED"));
    }

    @Test
    void verifiesPermissionsWithRealSessionAndAssignments() throws Exception {
        LocalDate dauTien = newPeriod();
        var nguoiThucHien = signInAdmin();
        int ky = calculate(dauTien, nguoiThucHien);
        int maDongChiTiet = line(ky).id();

        var bacSi = signIn(nhanVienThanhVien, vaiTroBacSi, "DOCTOR");
        assertAll("session and role",
                () -> rejects("AUTHORIZATION_DENIED", nhanSu.payroll().calculate(dauTien.getMonthValue(), dauTien.getYear(), bacSi)),
                () -> rejects("AUTHORIZATION_DENIED", nhanSu.payroll().setClosed(ky, true, bacSi)),
                () -> rejects("AUTHORIZATION_DENIED", nhanSu.payroll().adjust(maDongChiTiet, null, null, amount(50), bacSi)),
                () -> rejects("AUTHORIZATION_DENIED", nhanSu.payroll().setClosed(ky, true, nguoiThucHien)),
                () -> rejects("AUTHORIZATION_DENIED", nhanSu.payroll().setClosed(ky, true, null)));

        var hienTai = signInAdmin();
        try (var c = SqlConnection.getConnection()) {
            execute(c, "UPDATE NhanVienKhoa SET isDeleted=1 WHERE maKhoa=? AND maNhanVien=?", khoaThanhVien, quanTriThanhVien);
        }
        try {
            rejects("AUTHORIZATION_DENIED", nhanSu.payroll().setClosed(ky, true, hienTai));
        } finally {
            try (var c = SqlConnection.getConnection()) {
                execute(c, "UPDATE NhanVienKhoa SET isDeleted=0 WHERE maKhoa=? AND maNhanVien=?", khoaThanhVien, quanTriThanhVien);
            }
        }
        vongDoiThanhVien.clear();
        rejects("AUTHORIZATION_DENIED", nhanSu.payroll().setClosed(ky, true, hienTai));
        assertEquals(0, auditCount(ky, "PAYROLL_PERIOD_LOCKED"));
        money(0, line(ky).khoanTru());
    }

    @Test
    void headlessPanelReportsLockedCalculationAndClearsPayrollOnRoleChange() throws Exception {
        var nguoiThucHien = signInAdmin();
        var dauTien = newPeriod();
        int ky = calculate(dauTien, nguoiThucHien);
        closeConfirmed(ky, nguoiThucHien).valueOrThrow();
        var canhBao = new CountDownLatch(1);
        var daTai = new CountDownLatch(1);
        var trangThai = new AtomicReference<String>();
        var bangDieuKhien = new AtomicReference<KyLuongVaBangLuongKhung>();
        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhien.set(new KyLuongVaBangLuongKhung(nhanSu.readPort(), nhanSu.payroll(), new JComboBox<>(), message -> {
                trangThai.set(message);
                canhBao.countDown();
            }, ignored -> {}, total -> {
                if (!"0đ".equals(total)) daTai.countDown();
            }, (month, year) -> {}));
            bangDieuKhien.get().loadNhanSuKyLuongDanhSachKyLuong("");
        });
        assertTrue(daTai.await(8, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(bangDieuKhien.get().getTblPayrollPeriods().getRowCount() > 0);
            assertTrue(bangDieuKhien.get().getTblPayroll().getRowCount() > 0);
            var periodsTable = bangDieuKhien.get().getTblPayrollPeriods();
            for (int row = 0; row < periodsTable.getRowCount(); row++) {
                Object value = periodsTable.getValueAt(row, 2);
                if (String.valueOf(value).contains(String.valueOf(dauTien.getYear()))) {
                    periodsTable.setRowSelectionInterval(row, row); break;
                }
            }
            bangDieuKhien.get().calculateNhanSuKyLuongDangChon(dauTien.getMonthValue(), dauTien.getYear());
        });
        assertTrue(canhBao.await(8, TimeUnit.SECONDS));
        assertTrue(trangThai.get().contains("đã chốt"), trangThai::get);
        assertEquals(1, auditCount(ky, "PAYROLL_CALCULATED"));

        signIn(nhanVienThanhVien, vaiTroBacSi, "DOCTOR");
        SwingUtilities.invokeAndWait(() -> {
            bangDieuKhien.get().hienThiNhanSuTongQuanKyLuong("");
            assertEquals(0, bangDieuKhien.get().getTblPayrollPeriods().getRowCount());
            assertEquals(0, bangDieuKhien.get().getTblPayroll().getRowCount());
            assertFalse(bangDieuKhien.get().ownsLoadedPayroll());
        });
    }

    @Test
    void missingPeriodsAndInvalidAmountsAreReported() throws Exception {
        var nguoiThucHien = signInAdmin();
        rejects("PAYROLL_PERIOD_NOT_FOUND", nhanSu.payroll().setClosed(Integer.MAX_VALUE, true, nguoiThucHien));
        rejects("PAYROLL_PERIOD_NOT_FOUND", nhanSu.payroll().setClosed(Integer.MAX_VALUE, false, nguoiThucHien));
        rejects("PAYROLL_LINE_NOT_FOUND", nhanSu.payroll().adjust(Integer.MAX_VALUE, null, null, amount(0), nguoiThucHien));
        rejects("INVALID_PAYROLL_PERIOD", nhanSu.payroll().calculate(13, 2040, nguoiThucHien));
        var dauTien = newPeriod();
        int ky = calculate(dauTien, nguoiThucHien);
        int maDongChiTiet = line(ky).id();
        rejects("INVALID_PAYROLL_AMOUNT", nhanSu.payroll().adjust(maDongChiTiet, amount(-1), null, amount(0), nguoiThucHien));
        rejects("INVALID_PAYROLL_AMOUNT", nhanSu.payroll().adjust(maDongChiTiet, null, new BigDecimal("0.001"), amount(0), nguoiThucHien));
        rejects("INVALID_PAYROLL_AMOUNT", nhanSu.payroll().adjust(maDongChiTiet, null, null, null, nguoiThucHien));
        assertEquals(0, auditCount(maDongChiTiet, "PAYROLL_LINE_ADJUSTED"));
    }

    private KetQua<Integer> closeConfirmed(int period, PhanQuyenNguCanh actor) {
        var daKiemTra = nhanSu.payroll().inspectClosing(period, actor).valueOrThrow();
        return nhanSu.payroll().closeConfirmed(period, daKiemTra.maXacNhan(), actor);
    }

    @Test
    void locksReopensAndAuditsTheActualActor() throws Exception {
        var nguoiThucHien = signInAdmin();
        var dauTien = newPeriod();
        int ky = calculate(dauTien, nguoiThucHien);
        int maDongChiTiet = line(ky).id();
        closeConfirmed(ky, nguoiThucHien).valueOrThrow();
        assertTrue(nhanSu.readPort().getDanhSachKyLuong().stream().anyMatch(row -> row.id() == ky && row.daChot()));
        rejects("PAYROLL_PERIOD_LOCKED", nhanSu.payroll().calculate(dauTien.getMonthValue(), dauTien.getYear(), nguoiThucHien));
        rejects("PAYROLL_PERIOD_LOCKED", nhanSu.payroll().adjust(maDongChiTiet, amount(9), null, amount(0), nguoiThucHien));
        rejects("PAYROLL_PERIOD_STATE_UNCHANGED", nhanSu.payroll().setClosed(ky, true, nguoiThucHien));
        nhanSu.payroll().setClosed(ky, false, nguoiThucHien).valueOrThrow();
        assertTrue(nhanSu.readPort().getDanhSachKyLuong().stream().anyMatch(row -> row.id() == ky && !row.daChot()));
        rejects("PAYROLL_PERIOD_STATE_UNCHANGED", nhanSu.payroll().setClosed(ky, false, nguoiThucHien));
        nhanSu.payroll().adjust(maDongChiTiet, amount(9), null, amount(0), nguoiThucHien).valueOrThrow();
        assertEquals(1, auditCount(ky, "PAYROLL_CALCULATED"));
        assertEquals(1, auditCount(ky, "PAYROLL_PERIOD_LOCKED"));
        assertEquals(1, auditCount(ky, "PAYROLL_PERIOD_REOPENED"));
        assertEquals(1, auditCount(maDongChiTiet, "PAYROLL_LINE_ADJUSTED"));
        try (var c = SqlConnection.getConnection()) {
            assertEquals(quanTriThanhVien, id(c, "SELECT updatedBy FROM KyLuong WHERE id=?", ky));
            assertEquals(quanTriThanhVien, id(c, "SELECT updatedBy FROM BangLuong WHERE id=?", maDongChiTiet));
        }
    }

    @Test
    void importedManualValuesRemainAvailableUntilExplicitlyReset() throws Exception {
        var nguoiThucHien = signInAdmin();
        var dauTien = newPeriod();
        int ky = calculate(dauTien, nguoiThucHien);
        int maDongChiTiet = line(ky).id();
        try (var c = SqlConnection.getConnection()) {
            execute(c, """
                    UPDATE BangLuong SET phuCapThuCong=1, thuLaoKhamThuCong=1,
                                         tongPhuCap=212000, tongThuLaoKham=73000
                    WHERE id=?
                    """, maDongChiTiet);
            visit(c, dauTien.atTime(9, 0), false);
        }
        calculate(dauTien, nguoiThucHien);
        money(212000, line(ky).phuCap());
        money(73000, line(ky).hoaHongKham());
        nhanSu.payroll().adjust(maDongChiTiet, null, null, amount(0), nguoiThucHien).valueOrThrow();
        money(100000, line(ky).phuCap());
        money(30000, line(ky).hoaHongKham());
    }

    @Test
    void simultaneousCalculationCreatesOnePeriodAndOneLinePerEmployee() throws Exception {
        var nguoiThucHien = signInAdmin();
        var dauTien = newPeriod();
        Callable<KetQua<Integer>> tinh = () -> nhanSu.payroll().calculate(dauTien.getMonthValue(), dauTien.getYear(), nguoiThucHien);
        var cacKetQua = runTogether(tinh, tinh);
        int ky = cacKetQua.get(0).valueOrThrow();
        assertEquals(ky, cacKetQua.get(1).valueOrThrow());
        try (var c = SqlConnection.getConnection()) {
            assertEquals(1, id(c, "SELECT COUNT(*) FROM KyLuong WHERE nam=? AND thang=? AND isDeleted=0",
                    dauTien.getYear(), dauTien.getMonthValue()));
            assertEquals(0, id(c, """
                    SELECT COUNT(*) FROM (
                        SELECT maNhanVien FROM BangLuong WHERE maKyLuong=? AND isDeleted=0
                        GROUP BY maNhanVien HAVING COUNT(*) > 1
                    ) duplicates
                    """, ky));
        }
        assertEquals(2, auditCount(ky, "PAYROLL_CALCULATED"));
    }

    @Test
    void concurrentClosingAndAdjustmentCannotModifyAnAlreadyClosedPeriod() throws Exception {
        var nguoiThucHien = signInAdmin();
        int ky = calculate(newPeriod(), nguoiThucHien);
        int maDongChiTiet = line(ky).id();
        var cacKetQua = runTogether(() -> closeConfirmed(ky, nguoiThucHien),
                () -> nhanSu.payroll().adjust(maDongChiTiet, null, null, amount(12000), nguoiThucHien));
        if (cacKetQua.get(0).isFailure()) {
            rejects("PAYROLL_CLOSE_CHANGED", cacKetQua.get(0));
            assertEquals(0, auditCount(ky, "PAYROLL_PERIOD_LOCKED"));
            closeConfirmed(ky, nguoiThucHien).valueOrThrow();
        } else cacKetQua.get(0).valueOrThrow();
        var dieuChinh = cacKetQua.get(1);
        if (dieuChinh.isSuccess()) {
            try (var c = SqlConnection.getConnection()) {
                int dongSuKien = id(c, "SELECT id FROM NhatKyHeThong WHERE hanhDong='PAYROLL_PERIOD_LOCKED' AND maDoiTuong=?", ky);
                int dieuChinhSuKien = id(c, "SELECT id FROM NhatKyHeThong WHERE hanhDong='PAYROLL_LINE_ADJUSTED' AND maDoiTuong=?", maDongChiTiet);
                assertTrue(dieuChinhSuKien < dongSuKien);
            }
            money(12000, line(ky).khoanTru());
        } else {
            rejects("PAYROLL_PERIOD_LOCKED", dieuChinh);
            money(0, line(ky).khoanTru());
        }
        assertEquals(1, auditCount(ky, "PAYROLL_PERIOD_LOCKED"));
        rejects("PAYROLL_PERIOD_LOCKED", nhanSu.payroll().adjust(maDongChiTiet, null, null, amount(1), nguoiThucHien));
    }

    @Test
    void sqlFailureRollsBackPeriodAndLines() throws Exception {
        var nguoiThucHien = signInAdmin();
        var dauTien = newPeriod();
        try (var c = SqlConnection.getConnection()) {
            execute(c, "UPDATE NhanVien SET luongCoBan=9999999999999999.99, heSoLuong=2 WHERE id=?", nhanVienThanhVien);
        }
        try {
            rejects("TRANSACTION_FAILED", nhanSu.payroll().calculate(dauTien.getMonthValue(), dauTien.getYear(), nguoiThucHien));
            try (var c = SqlConnection.getConnection()) {
                assertEquals(0, id(c, "SELECT COUNT(*) FROM KyLuong WHERE nam=? AND thang=?",
                        dauTien.getYear(), dauTien.getMonthValue()));
            }
        } finally {
            try (var c = SqlConnection.getConnection()) {
                execute(c, "UPDATE NhanVien SET luongCoBan=5000000, heSoLuong=1.1 WHERE id=?", nhanVienThanhVien);
            }
        }
        assertEquals(1, auditCount(calculate(dauTien, nguoiThucHien), "PAYROLL_CALCULATED"));
    }

    private static List<KetQua<Integer>> runTogether(Callable<KetQua<Integer>> first,
                                                      Callable<KetQua<Integer>> second) throws Exception {
        var sanSang = new CountDownLatch(2);
        var boThucThi = Executors.newFixedThreadPool(2);
        try {
            var a = boThucThi.submit(() -> {
                sanSang.countDown();
                assertTrue(sanSang.await(5, TimeUnit.SECONDS));
                return first.call();
            });
            var b = boThucThi.submit(() -> {
                sanSang.countDown();
                assertTrue(sanSang.await(5, TimeUnit.SECONDS));
                return second.call();
            });
            return List.of(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS));
        } finally {
            boThucThi.shutdownNow();
        }
    }

    private static int auditCount(int resourceId, String event) throws SQLException {
        try (var c = SqlConnection.getConnection()) {
            return id(c, """
                    SELECT COUNT(*) FROM NhatKyHeThong
                    WHERE hanhDong=? AND maDoiTuong=? AND maNhanVien=? AND maVaiTro=?
                      AND maCoSo=? AND maKhoa=? AND ketQua='SUCCESS'
                    """, event, resourceId, quanTriThanhVien, vaiTroQuanTri, coSoThanhVien, khoaThanhVien);
        }
    }

    private int calculate(LocalDate first, PhanQuyenNguCanh actor) {
        return nhanSu.payroll().calculate(first.getMonthValue(), first.getYear(), actor).valueOrThrow();
    }

    private PhanQuyenNguCanh signInAdmin() {
        return signIn(quanTriThanhVien, vaiTroQuanTri, "ADMIN");
    }

    private PhanQuyenNguCanh signIn(int employeeId, int roleId, String role) {
        vongDoiThanhVien.startSession(new DaHoanTatDangNhapPhien(employeeId, NHAN, "Nhân viên QA",
                new RoleChoice(roleId, role, role), new WorkScopeChoice(coSoThanhVien, "Cơ sở QA", khoaThanhVien, "Khoa QA"),
                UUID.randomUUID(), Instant.now()));
        return vongDoiThanhVien.currentAuthorizationContext().orElseThrow();
    }

    private static void rejects(String code, KetQua<?> result) {
        assertEquals(code, result.getErrorCode().orElse(null), () -> result.getError().toString());
    }

    private static LocalDate newPeriod() throws SQLException { return newPeriod(true); }

    private static LocalDate newPeriod(boolean withAttendance) throws SQLException {
        // Historical periods have elapsed attendance; future work must never earn salary.
        LocalDate first = LocalDate.of(2010 + qaPeriodCounter++, 2, 1);
        if (withAttendance) try (var c = SqlConnection.getConnection()) {
            int schedule = id(c, "INSERT LichLamViec(maNhanVien,maCaTruc,maCoSo,maKhoa,ngayLamViec) OUTPUT inserted.id VALUES(?,?,?,?,?)",
                    nhanVienThanhVien, qaShift, coSoThanhVien, khoaThanhVien, first);
            execute(c, "INSERT ChamCong(maLichLamViec,thoiGianCheckIn,thoiGianCheckOut,trangThai,soGioLam) VALUES(?,?,?,'DUNG_GIO',8)",
                    schedule, first.atTime(8,0), first.atTime(16,0));
        }
        return first;
    }

    private static int period(LocalDate start) throws SQLException {
        try (var c = SqlConnection.getConnection()) {
            return id(c, "SELECT id FROM KyLuong WHERE nam=? AND thang=? AND isDeleted=0", start.getYear(), start.getMonthValue());
        }
    }

    private static INhanSuRepository.PayrollRow line(int period) {
        return NhanSuCompositionRoot.createProduction().readPort().getBangLuongTheoKy(period).stream()
                .filter(row -> row.maNhanVien().equals(NHAN + "-DR")).findFirst().orElseThrow();
    }

    private static int addEmployee(Connection c, String code, int role) throws SQLException {
        int id = id(c, """
                INSERT NhanVien(maNhanVien, ho, ten, username, luongCoBan, heSoLuong, phuCap)
                OUTPUT inserted.id VALUES (?,N'QA',N'Tiền lương',?,5000000,1.1,100000)
                """, code, code);
        execute(c, "INSERT NhanVienVaiTro(maNhanVien,maVaiTro) VALUES (?,?)", id, role);
        execute(c, "INSERT NhanVienKhoa(maNhanVien,maKhoa) VALUES (?,?)", id, khoaThanhVien);
        execute(c, "INSERT PhanQuyenCoSo(maNhanVien,maCoSo) VALUES (?,?)", id, coSoThanhVien);
        return id;
    }

    private static void visit(Connection c, java.time.LocalDateTime time, boolean deleted) throws SQLException {
        execute(c, """
                INSERT LuotKham(maBenhNhan,maBacSi,maCoSo,maKhoa,ngayKham,thoiGianTiepNhan,thoiGianKetThucKham,trangThai,isDeleted)
                VALUES (?,?,?,?,?,?,?,'HOAN_THANH',?)
                """, benhNhanThanhVien, nhanVienThanhVien, coSoThanhVien, khoaThanhVien, time.toLocalDate(), time.minusMinutes(20), time, deleted);
    }

    private static int id(Connection c, String sql, Object... args) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) lenhTruyVan.setObject(i + 1, args[i]);
            try (var cacDong = lenhTruyVan.executeQuery()) {
                assertTrue(cacDong.next(), sql);
                return cacDong.getInt(1);
            }
        }
    }

    private static void execute(Connection c, String sql, Object... args) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) lenhTruyVan.setObject(i + 1, args[i]);
            lenhTruyVan.executeUpdate();
        }
    }

    private static BigDecimal amount(long value) {
        return BigDecimal.valueOf(value);
    }

    private static void money(long value, BigDecimal actual) {
        assertEquals(0, amount(value).compareTo(actual), () -> "Expected " + value + ", actual " + actual);
    }
}

package vn.clinicmanagement.infrastructure.persistence.reports;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.authorization.HoatDongPhienConnection.ActiveSession;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reports.BaoCaoPhieuTaiChinhDichVu;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.Loai;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.Phieu;
import vn.clinicmanagement.application.reports.PhieuBaoCaoReadConnection.TruyVan;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "clinic.qa.sql.enabled", matches = "true")
class BaoCaoPhieuTaiChinhSqlServerTest {
    private static final LocalDateTime FROM = LocalDateTime.of(2026, 12, 12, 0, 0);
    private static final LocalDateTime TO = FROM.plusDays(1);
    private static final String TAG = "QA04-" + UUID.randomUUID();
    private static final PhieuBaoCaoRepository REPORTS = new PhieuBaoCaoRepository();
    private static int facility, otherFacility, department, otherDepartment, externalDepartment;
    private static int patient, visit, invoice;
    private static int thu1, thu2, hoan1, hoan2, otherThu, otherHoan, externalThu, externalHoan;

    @BeforeAll
    static void seed() throws SQLException {
        String url = System.getenv().getOrDefault("DB_URL", "");
        if (!url.matches("jdbc:sqlserver://127\\.0\\.0\\.1:[0-9]+;databaseName=clinic_qa_[a-z0-9_]+;.*")
                || System.getenv().containsKey("DB_CONNECTION_STRING")) {
            throw new IllegalStateException("Use a dedicated loopback clinic_qa_ database.");
        }

        try (Connection c = SqlConnection.getConnection();
             var stmt = c.prepareStatement("SELECT DB_NAME()");
             var rs = stmt.executeQuery()) {
            assertTrue(rs.next());
            assertTrue(rs.getString(1).matches("clinic_qa_[a-z0-9_]+"));
            c.setAutoCommit(false);
            facility = insert(c, "INSERT CoSo (tenCoSo) OUTPUT INSERTED.id VALUES (?)", TAG + "-A");
            otherFacility = insert(c, "INSERT CoSo (tenCoSo) OUTPUT INSERTED.id VALUES (?)", TAG + "-B");
            department = department(c, facility, "Khoa A1");
            otherDepartment = department(c, facility, "Khoa A2");
            externalDepartment = department(c, otherFacility, "Khoa B1");
            patient = patient(c, "-P");
            int otherPatient = patient(c, "-Q");
            visit = visit(c, facility, department);
            invoice = invoice(c, visit, patient, facility, "-I", false);

            thu1 = voucher(c, Loai.PHIEU_THU, invoice, FROM, "123456.78", false);
            thu2 = voucher(c, Loai.PHIEU_THU, invoice, TO.minusNanos(100), "4500.05", false);
            hoan1 = voucher(c, Loai.PHIEU_HOAN_TRA, invoice, FROM, "4321.01", false);
            hoan2 = voucher(c, Loai.PHIEU_HOAN_TRA, invoice, TO.minusNanos(100), "500.45", false);
            for (Loai type : List.of(Loai.PHIEU_THU, Loai.PHIEU_HOAN_TRA)) {
                voucher(c, type, invoice, FROM.minusNanos(100), "1.10", false);
                voucher(c, type, invoice, TO, "2.10", false);
                voucher(c, type, invoice, FROM, "3.10", true);
            }

            int otherInvoice = invoice(c, visit(c, facility, otherDepartment), patient, facility, "-A2", false);
            otherThu = voucher(c, Loai.PHIEU_THU, otherInvoice, FROM, "700.80", false);
            otherHoan = voucher(c, Loai.PHIEU_HOAN_TRA, otherInvoice, FROM, "7.80", false);
            int externalInvoice = invoice(c, visit(c, otherFacility, externalDepartment), patient, otherFacility, "-B", false);
            externalThu = voucher(c, Loai.PHIEU_THU, externalInvoice, FROM, "800.90", false);
            externalHoan = voucher(c, Loai.PHIEU_HOAN_TRA, externalInvoice, FROM, "8.90", false);

            seedPair(c, invoice(c, visit(c, facility, department), patient, facility, "-D", true));
            seedPair(c, invoice(c, visit(c, otherFacility, externalDepartment), patient, facility, "-XF", false));
            seedPair(c, invoice(c, visit(c, facility, department), otherPatient, facility, "-XP", false));
            seedPair(c, invoice(c, visit(c, facility, externalDepartment), patient, facility, "-XK", false));
            assign(c, 1, facility, department, otherDepartment);
            assign(c, 1, otherFacility, externalDepartment);
            assign(c, 2, facility, department);
            execute(c, """
                    INSERT MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
                    SELECT 2, 'REPORT', 'XEM', 'KHOA_PHONG', 1
                    WHERE NOT EXISTS (SELECT 1 FROM MaTranPhanQuyen
                        WHERE maVaiTro=2 AND phanHe='REPORT' AND hanhDong='XEM' AND isDeleted=0)
                    """);
            c.commit();
        }
    }

    @Test
    void reconcilesReceiptsIncludingAmountAuthorAndDateBoundaries() {
        List<Phieu> rows = REPORTS.load(query(facility, department), Loai.PHIEU_THU);
        assertEquals(List.of(thu2, thu1), ids(rows));
        assertVoucher(rows.get(1), "PT-", thu1, "123456.78", "Ghi chú", "Thu đợt QA");
        assertEquals(new BigDecimal("4500.05"), rows.get(0).paid());
    }

    @Test
    void reconcilesRefundsIncludingAmountAuthorAndDateBoundaries() {
        List<Phieu> rows = REPORTS.load(query(facility, department), Loai.PHIEU_HOAN_TRA);
        assertEquals(List.of(hoan2, hoan1), ids(rows));
        assertVoucher(rows.get(1), "HT-", hoan1, "4321.01", "Lý do", "Hoàn phần thu QA");
        assertEquals(new BigDecimal("500.45"), rows.get(0).paid());
    }

    @Test
    void separatesDepartmentsAndFacilitiesAndRejectsMismatchedDepartmentEvenInFacilityQuery() {
        assertEquals(List.of(otherThu), ids(REPORTS.load(query(facility, otherDepartment), Loai.PHIEU_THU)));
        assertEquals(List.of(otherHoan), ids(REPORTS.load(query(facility, otherDepartment), Loai.PHIEU_HOAN_TRA)));
        assertEquals(List.of(externalThu), ids(REPORTS.load(query(otherFacility, externalDepartment), Loai.PHIEU_THU)));
        assertEquals(List.of(externalHoan), ids(REPORTS.load(query(otherFacility, externalDepartment), Loai.PHIEU_HOAN_TRA)));
        assertTrue(REPORTS.load(query(facility, externalDepartment), Loai.PHIEU_THU).isEmpty());
        assertTrue(REPORTS.load(query(facility, externalDepartment), Loai.PHIEU_HOAN_TRA).isEmpty());
        assertEquals(Set.of(thu1, thu2, otherThu), Set.copyOf(ids(REPORTS.load(query(facility, null), Loai.PHIEU_THU))));
        assertEquals(Set.of(hoan1, hoan2, otherHoan), Set.copyOf(ids(REPORTS.load(query(facility, null), Loai.PHIEU_HOAN_TRA))));
    }

    @Test
    void authorizedAdminSeesAndCanPrintOnlyVouchersOfTheSelectedDepartmentAndFacility() {
        var first = actor(1, "ADMIN", facility, department);
        var second = actor(1, "ADMIN", facility, otherDepartment);
        var external = actor(1, "ADMIN", otherFacility, externalDepartment);
        assertAuthorizedScope(first, List.of(thu2, thu1), List.of(hoan2, hoan1));
        assertAuthorizedScope(second, List.of(otherThu), List.of(otherHoan));
        assertAuthorizedScope(external, List.of(externalThu), List.of(externalHoan));
    }

    @Test
    void viewOnlyGrantDeniesPrintAndExport() {
        var reader = actor(2, "DOCTOR", facility, department);
        var reports = service(reader);
        assertEquals(List.of(thu2, thu1), ids(reports.xem(reader, FROM, TO, Loai.PHIEU_THU)));
        assertEquals(List.of(hoan2, hoan1), ids(reports.xem(reader, FROM, TO, Loai.PHIEU_HOAN_TRA)));
        assertTrue(assertThrows(SecurityException.class, () -> reports.kiemTraIn(reader))
                .getMessage().contains("quyền in"));
        assertTrue(assertThrows(SecurityException.class, () -> reports.kiemTraXuat(reader))
                .getMessage().contains("quyền xuất"));
    }

    @Test
    void deniesViewAndPrintForMismatchedSessionOrUnassignedWorkScope() {
        var session = actor(2, "DOCTOR", facility, department);
        var changedDepartment = new PhanQuyenNguCanh(2, 2, "DOCTOR", facility, otherDepartment, session.sessionId());
        var changedFacility = new PhanQuyenNguCanh(2, 2, "DOCTOR", otherFacility, externalDepartment, session.sessionId());
        assertUnauthorized(service(session), changedDepartment);
        assertUnauthorized(service(session), changedFacility);
        assertUnauthorized(service(session), actor(2, "DOCTOR", facility, department));
        assertUnauthorized(service(changedDepartment), changedDepartment);
        assertUnauthorized(service(changedFacility), changedFacility);
    }

    @Test
    void losingViewGrantAlsoDeniesPrintEvenWhenPrintIsGranted() throws SQLException {
        var admin = actor(1, "ADMIN", facility, department);
        var reports = service(admin);
        assertDoesNotThrow(() -> reports.kiemTraIn(admin));
        try (Connection c = SqlConnection.getConnection()) {
            execute(c, """
                    UPDATE MaTranPhanQuyen SET duocPhep=0
                    WHERE maVaiTro=1 AND phanHe='REPORT' AND hanhDong='XEM' AND isDeleted=0
                    """);
            try {
                assertUnauthorized(reports, admin);
            } finally {
                execute(c, """
                        UPDATE MaTranPhanQuyen SET duocPhep=1
                        WHERE maVaiTro=1 AND phanHe='REPORT' AND hanhDong='XEM' AND isDeleted=0
                        """);
            }
        }
    }

    private static void assertAuthorizedScope(PhanQuyenNguCanh actor, List<Integer> receipts, List<Integer> refunds) {
        var reports = service(actor);
        assertEquals(receipts, ids(reports.xem(actor, FROM, TO, Loai.PHIEU_THU)));
        assertEquals(refunds, ids(reports.xem(actor, FROM, TO, Loai.PHIEU_HOAN_TRA)));
        assertDoesNotThrow(() -> reports.kiemTraIn(actor));
    }

    private static void assertUnauthorized(BaoCaoPhieuTaiChinhDichVu reports, PhanQuyenNguCanh actor) {
        assertThrows(SecurityException.class, () -> reports.xem(actor, FROM, TO, Loai.PHIEU_THU));
        assertThrows(SecurityException.class, () -> reports.xem(actor, FROM, TO, Loai.PHIEU_HOAN_TRA));
        assertThrows(SecurityException.class, () -> reports.kiemTraIn(actor));
    }

    private static BaoCaoPhieuTaiChinhDichVu service(PhanQuyenNguCanh actor) {
        var session = new ActiveSession(actor.sessionId(), actor.employeeId(), actor.roleId(),
                actor.roleCode(), actor.facilityId(), actor.departmentId(), true, true, true);
        var connections = new JdbcConnectionProvider(new JdbcGiaoDichQuanLy());
        var access = new PhanQuyenDichVu(
                id -> id.equals(session.sessionId()) ? Optional.of(session) : Optional.empty(),
                new NhanVienRepository(connections), new HeThongRepository(connections));
        return new BaoCaoPhieuTaiChinhDichVu(REPORTS, access::evaluate);
    }

    private static PhanQuyenNguCanh actor(int id, String role, int facility, int department) {
        return new PhanQuyenNguCanh(id, id, role, facility, department, UUID.randomUUID());
    }

    private static void assign(Connection c, int employee, int facility, int... departments) throws SQLException {
        execute(c, "INSERT PhanQuyenCoSo (maNhanVien, maCoSo) VALUES (?, ?)", employee, facility);
        for (int department : departments) {
            execute(c, "INSERT NhanVienKhoa (maNhanVien, maKhoa) VALUES (?, ?)", employee, department);
        }
    }

    private static void execute(Connection c, String sql, Object... args) throws SQLException {
        try (var stmt = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) {
                stmt.setObject(i + 1, args[i]);
            }
            stmt.executeUpdate();
        }
    }

    private static void assertVoucher(Phieu row, String prefix, int id, String amount, String label, String detail) {
        assertAll(
                () -> assertEquals(prefix + id, row.code()),
                () -> assertEquals(visit, row.visitId()),
                () -> assertEquals(TAG + "-I", row.details().get("Số hóa đơn")),
                () -> assertEquals(TAG + "-P", row.patientCode()),
                () -> assertEquals("Khoa A1", row.department()),
                () -> assertEquals("CHUYEN_KHOAN", row.status()),
                () -> assertFalse(row.author().isBlank()),
                () -> assertEquals(FROM, row.date()),
                () -> assertEquals(new BigDecimal("250000.00"), row.amount()),
                () -> assertEquals(new BigDecimal(amount), row.paid()),
                () -> assertEquals(detail, row.details().get(label)));
    }

    private static TruyVan query(int facility, Integer department) {
        return new TruyVan(FROM, TO, facility, department);
    }

    private static List<Integer> ids(List<Phieu> rows) {
        return rows.stream().map(Phieu::id).toList();
    }

    private static int department(Connection c, int facility, String name) throws SQLException {
        return insert(c, "INSERT Khoa (maCoSo, tenKhoa) OUTPUT INSERTED.id VALUES (?, ?)", facility, name);
    }

    private static int patient(Connection c, String suffix) throws SQLException {
        return insert(c, """
                INSERT BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh) OUTPUT INSERTED.id
                VALUES (?, N'Bệnh nhân', N'Kiểm thử', '1980-01-01')
                """, TAG + suffix);
    }

    private static int visit(Connection c, int facility, int department) throws SQLException {
        return insert(c, """
                INSERT LuotKham (maBenhNhan, maCoSo, maKhoa) OUTPUT INSERTED.id VALUES (?, ?, ?)
                """, patient, facility, department);
    }

    private static int invoice(Connection c, int visit, int patient, int facility, String suffix, boolean deleted)
            throws SQLException {
        return insert(c, """
                INSERT HoaDon (soHoaDon, maLuotKham, maBenhNhan, maCoSo, tongTien, isDeleted)
                OUTPUT INSERTED.id VALUES (?, ?, ?, ?, 250000, ?)
                """, TAG + suffix, visit, patient, facility, deleted);
    }

    private static void seedPair(Connection c, int invoice) throws SQLException {
        voucher(c, Loai.PHIEU_THU, invoice, FROM, "1.00", false);
        voucher(c, Loai.PHIEU_HOAN_TRA, invoice, FROM, "1.00", false);
    }

    private static int voucher(Connection c, Loai type, int invoice, LocalDateTime date, String amount,
                               boolean deleted) throws SQLException {
        String sql = switch (type) {
            case PHIEU_THU -> """
                    INSERT PhieuThu (maHoaDon, soTien, ngayThu, phuongThuc, nguoiThu, ghiChu, isDeleted)
                    OUTPUT INSERTED.id VALUES (?, ?, ?, 'CHUYEN_KHOAN', 1, N'Thu đợt QA', ?)
                    """;
            case PHIEU_HOAN_TRA -> """
                    INSERT PhieuHoanTra (maHoaDon, soTien, ngayHoan, phuongThuc, nguoiHoan, lyDo, isDeleted)
                    OUTPUT INSERTED.id VALUES (?, ?, ?, 'CHUYEN_KHOAN', 1, N'Hoàn phần thu QA', ?)
                    """;
            default -> throw new IllegalArgumentException(type.name());
        };
        return insert(c, sql, invoice, new BigDecimal(amount), date, deleted);
    }

    private static int insert(Connection c, String sql, Object... args) throws SQLException {
        try (var stmt = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) {
                stmt.setObject(i + 1, args[i]);
            }
            try (var rs = stmt.executeQuery()) {
                assertTrue(rs.next());
                return rs.getInt(1);
            }
        }
    }
}

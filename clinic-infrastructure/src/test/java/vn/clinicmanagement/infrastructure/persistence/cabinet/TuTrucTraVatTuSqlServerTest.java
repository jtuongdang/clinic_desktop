package vn.clinicmanagement.infrastructure.persistence.cabinet;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.HoatDongPhienConnection.ActiveSession;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cabinet.TuTrucConnection.DieuChinhTon;
import vn.clinicmanagement.application.cabinet.TuTrucConnection.Kho;
import vn.clinicmanagement.application.cabinet.TuTrucConnection.LoaiDieuChinh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.infrastructure.persistence.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "clinic.qa.cabinet.sql", matches = "true")
class TuTrucTraVatTuSqlServerTest {
    private static final String TAG = "QA-TRA-" + UUID.randomUUID().toString().substring(0, 8);
    private static final LocalDate EXPIRY = LocalDate.of(2028, 6, 30);
    private static final BigDecimal PRICE = new BigDecimal("1250.00");

    private static Scope scopeA, scopeB;
    private static int pharmacyRole, doctorRole, employee, item;
    private static int alternateA, inactiveA, retailA, unmappedA;
    private static TuTrucRepository repository;

    private record Scope(int facility, int department, int cabinet, int destination, PhanQuyenNguCanh authorization) {}
    private record Ledger(int warehouse, String type, BigDecimal delta, BigDecimal before, BigDecimal after) {}

    @BeforeAll
    static void createFixture() throws Exception {
        try (var c = SqlConnection.getConnection()) {
            assertTrue(c.getCatalog().startsWith("clinic_qa_cabinet_"), "Chỉ ghi fixture vào database tủ trực QA");
            c.setAutoCommit(false);
            pharmacyRole = number(c, "SELECT id FROM VaiTro WHERE tenVaiTro='PHARMACIST' AND isDeleted=0");
            doctorRole = number(c, "SELECT id FROM VaiTro WHERE tenVaiTro='DOCTOR' AND isDeleted=0");
            employee = number(c, """
                    INSERT NhanVien (maNhanVien,ho,ten,username)
                    OUTPUT inserted.id VALUES (?,N'Dược sĩ',N'Tủ trực QA',?)
                    """, TAG, TAG);
            for (int role : List.of(pharmacyRole, doctorRole)) {
                execute(c, "INSERT NhanVienVaiTro (maNhanVien,maVaiTro) VALUES (?,?)", employee, role);
            }
            scopeA = scope(c, "A", "VAT_TU");
            scopeB = scope(c, "B", "KHO_TONG");
            alternateA = warehouse(c, scopeA.facility(), "Kho tổng A", "TONG_HOP", "HOAT_DONG");
            inactiveA = warehouse(c, scopeA.facility(), "Kho ngừng A", "VAT_TU", "NGUNG_HOAT_DONG");
            retailA = warehouse(c, scopeA.facility(), "Kho lẻ A", "KHO_LE", "HOAT_DONG");
            unmappedA = warehouse(c, scopeA.facility(), "Tủ ngoài khoa A", "TU_TRUC_CAP_CUU", "HOAT_DONG");
            int outsideDepartment = number(c, "INSERT Khoa (maCoSo,tenKhoa) OUTPUT inserted.id VALUES (?,N'Khoa ngoài phạm vi A')",
                    scopeA.facility());
            execute(c, "INSERT TuTrucKhoKhoa (maCoSo,maKhoa,maKho) VALUES (?,?,?)",
                    scopeA.facility(), outsideDepartment, unmappedA);
            item = number(c, """
                    INSERT Item (maItem,tenItem,loaiItem,donViCoBan)
                    OUTPUT inserted.id VALUES (?,N'Vật tư tổng hợp QA','VAT_TU',N'Cái')
                    """, TAG);
            c.commit();
        }
        repository = repository(false, scopeA.authorization(), scopeB.authorization());
    }

    @Test
    void offersAndPostsOnlyToEligibleWarehousesInEachFacility() throws Exception {
        assertEquals(Set.of(scopeA.destination(), alternateA), returnWarehouseIds(scopeA));
        assertEquals(Set.of(scopeB.destination()), returnWarehouseIds(scopeB));
        String batch = TAG + "-scope";
        try (var c = SqlConnection.getConnection()) {
            int lotA = lot(c, scopeA.cabinet(), batch, EXPIRY, PRICE, 10);
            int lotB = lot(c, scopeB.cabinet(), batch, EXPIRY, PRICE, 8);
            // Trùng mã lô nhưng khác hạn hoặc giá phải nằm riêng trong kho nhận.
            int otherExpiry = lot(c, scopeA.destination(), batch, EXPIRY.minusMonths(1), PRICE, 4);
            int otherPrice = lot(c, scopeA.destination(), batch, EXPIRY, BigDecimal.TEN, 6);

            String codeA = repository.adjustStock(tra(scopeA, lotA, scopeA.destination(), 3)).valueOrThrow();
            String codeB = repository.adjustStock(tra(scopeB, lotB, scopeB.destination(), 2)).valueOrThrow();
            assertDocument(c, codeA, scopeA, lotA, scopeA.destination(), 3, "CHUYEN_KHO");
            assertDocument(c, codeB, scopeB, lotB, scopeB.destination(), 2, "CHUYEN_KHO");
            assertMoney(7, stock(c, lotA));
            assertMoney(6, stock(c, lotB));
            assertMoney(3, destinationStock(c, scopeA.destination(), batch));
            assertMoney(2, destinationStock(c, scopeB.destination(), batch));
            assertMoney(4, stock(c, otherExpiry));
            assertMoney(6, stock(c, otherPrice));
            assertLedger(c, codeA, scopeA.cabinet(), scopeA.destination(), 3, 10, 7, 0, 3);
            assertLedger(c, codeB, scopeB.cabinet(), scopeB.destination(), 2, 8, 6, 0, 2);
        }
    }

    @Test
    void rejectsWrongFacilityDepartmentWarehouseOrActionWithoutWriting() throws Exception {
        String batch = TAG + "-deny";
        try (var c = SqlConnection.getConnection()) {
            int lotA = lot(c, scopeA.cabinet(), batch, EXPIRY, PRICE, 10);
            int lotB = lot(c, scopeB.cabinet(), batch, EXPIRY, PRICE, 10);
            int lotOutsideDepartment = lot(c, unmappedA, batch, EXPIRY, PRICE, 10);
            for (int destination : List.of(scopeB.destination(), scopeB.cabinet(), inactiveA, retailA)) {
                assertFailure("INVALID_DESTINATION", repository.adjustStock(tra(scopeA, lotA, destination, 1)));
            }
            var auth = scopeA.authorization();
            assertFailure("FORBIDDEN", repository.adjustStock(new DieuChinhTon(auth, LoaiDieuChinh.TRA_KHO_TONG,
                    scopeB.cabinet(), lotB, scopeA.destination(), BigDecimal.ONE, TAG)));
            assertFailure("FORBIDDEN", repository.adjustStock(new DieuChinhTon(auth, LoaiDieuChinh.TRA_KHO_TONG,
                    unmappedA, lotOutsideDepartment, scopeA.destination(), BigDecimal.ONE, TAG)));
            assertFailure("INSUFFICIENT_STOCK", repository.adjustStock(tra(scopeA, lotB, scopeA.destination(), 1)));

            var doctor = new PhanQuyenNguCanh(employee, doctorRole, "DOCTOR", scopeA.facility(),
                    scopeA.department(), UUID.randomUUID());
            var doctorRepository = repository(false, doctor);
            assertTrue(doctorRepository.getReturnWarehouses(doctor).isEmpty());
            assertFailure("FORBIDDEN", doctorRepository.adjustStock(new DieuChinhTon(doctor, LoaiDieuChinh.TRA_KHO_TONG,
                    scopeA.cabinet(), lotA, scopeA.destination(), BigDecimal.ONE, TAG)));
            for (int id : List.of(lotA, lotB, lotOutsideDepartment)) {
                assertMoney(10, stock(c, id));
                assertEquals(0, documentCount(c, id));
                assertEquals(0, number(c, "SELECT COUNT(*) FROM InventoryTransaction WHERE maTonKho=?", id));
            }
        }
    }

    @Test
    void competingReturnsRecheckCurrentStockAndOneIsRejected() throws Exception {
        String batch = TAG + "-overlap";
        try (var c = SqlConnection.getConnection()) {
            int source = lot(c, scopeB.cabinet(), batch, EXPIRY, PRICE, 10);
            lot(c, scopeB.destination(), batch, EXPIRY, PRICE, 2);
            var results = raceOnLot(source, tra(scopeB, source, scopeB.destination(), 7),
                    tra(scopeB, source, scopeB.destination(), 7));
            var accepted = results.stream().filter(KetQua::isSuccess).toList();
            var rejected = results.stream().filter(KetQua::isFailure).toList();
            assertEquals(1, accepted.size());
            assertEquals(1, rejected.size());
            assertFailure("INSUFFICIENT_STOCK", rejected.get(0));
            String code = accepted.get(0).valueOrThrow();
            assertDocument(c, code, scopeB, source, scopeB.destination(), 7, "CHUYEN_KHO");
            assertMoney(3, stock(c, source));
            assertMoney(9, destinationStock(c, scopeB.destination(), batch));
            assertEquals(1, documentCount(c, source));
            assertLedger(c, code, scopeB.cabinet(), scopeB.destination(), 7, 10, 3, 2, 9);
        }
    }

    @Test
    void twoValidConcurrentReturnsUseDistinctDocumentsAndSingleDestinationLot() throws Exception {
        String batch = TAG + "-enough";
        try (var c = SqlConnection.getConnection()) {
            int source = lot(c, scopeA.cabinet(), batch, EXPIRY, PRICE, 10);
            var results = raceOnLot(source, tra(scopeA, source, scopeA.destination(), 4),
                    tra(scopeA, source, scopeA.destination(), 5));
            var codes = results.stream().map(KetQua::valueOrThrow).toList();
            assertNotEquals(codes.get(0), codes.get(1));
            assertEquals(2, documentCount(c, source));
            assertDocument(c, codes.get(0), scopeA, source, scopeA.destination(), 4, "CHUYEN_KHO");
            assertDocument(c, codes.get(1), scopeA, source, scopeA.destination(), 5, "CHUYEN_KHO");
            assertMoney(1, stock(c, source));
            assertMoney(9, destinationStock(c, scopeA.destination(), batch));
            assertEquals(1, number(c, "SELECT COUNT(*) FROM TonKho WHERE maKho=? AND maItem=? AND soLo=?",
                    scopeA.destination(), item, batch));
            var ledger = ledger(c, codes);
            assertEquals(4, ledger.size());
            assertMoney(10, ledger.get(0).before());
            assertEquals(ledger.get(0).after(), ledger.get(2).before());
            assertMoney(1, ledger.get(2).after());
            assertMoney(0, ledger.get(1).before());
            assertEquals(ledger.get(1).after(), ledger.get(3).before());
            assertMoney(9, ledger.get(3).after());
        }
    }

    @Test
    void rollsBackSourceDestinationDocumentLedgerAndAuditOnLateFailure() throws Exception {
        String batch = TAG + "-rollback";
        try (var c = SqlConnection.getConnection()) {
            int source = lot(c, scopeA.cabinet(), batch, EXPIRY, PRICE, 10);
            int target = lot(c, scopeA.destination(), batch, EXPIRY, PRICE, 2);
            int auditBefore = number(c, "SELECT COUNT(*) FROM NhatKyHeThong WHERE maNhanVien=? AND hanhDong='INV_ISSUE_CREATED'", employee);
            var broken = repository(true, scopeA.authorization());
            assertFailure("TRANSACTION_FAILED", broken.adjustStock(tra(scopeA, source, scopeA.destination(), 4)));
            assertMoney(10, stock(c, source));
            assertMoney(2, stock(c, target));
            assertEquals(0, documentCount(c, source));
            assertEquals(0, number(c, "SELECT COUNT(*) FROM InventoryTransaction WHERE maTonKho IN (?,?)", source, target));
            assertEquals(auditBefore, number(c, "SELECT COUNT(*) FROM NhatKyHeThong WHERE maNhanVien=? AND hanhDong='INV_ISSUE_CREATED'", employee));
        }
    }

    @Test
    void stockDisposalRetainsItsExistingOneSidedMovement() throws Exception {
        try (var c = SqlConnection.getConnection()) {
            int source = lot(c, scopeB.cabinet(), TAG + "-discard", EXPIRY, PRICE, 10);
            var command = new DieuChinhTon(scopeB.authorization(), LoaiDieuChinh.XUAT_HUY,
                    scopeB.cabinet(), source, null, BigDecimal.valueOf(3), TAG);
            String code = repository.adjustStock(command).valueOrThrow();
            assertDocument(c, code, scopeB, source, null, 3, "XUAT_HUY");
            var entries = ledger(c, List.of(code));
            assertEquals(1, entries.size());
            assertEntry(entries.get(0), scopeB.cabinet(), "XUAT_HUY", -3, 10, 7);
            assertMoney(7, stock(c, source));
        }
    }

    private static List<KetQua<String>> raceOnLot(int lotId, DieuChinhTon first, DieuChinhTon second)
            throws Exception {
        var workers = Executors.newFixedThreadPool(2);
        try (var gate = SqlConnection.getConnection(); var monitor = SqlConnection.getConnection()) {
            gate.setAutoCommit(false);
            try {
                // Giữ khóa lô cho đến khi cả hai giao dịch đang chờ trên SQL Server.
                int blocker = number(gate, "SELECT @@SPID");
                execute(gate, "UPDATE TonKho WITH (ROWLOCK) SET soLuongTon=soLuongTon WHERE id=?", lotId);
                var ready = new CountDownLatch(2);
                var one = workers.submit(() -> { ready.countDown(); return repository.adjustStock(first); });
                var two = workers.submit(() -> { ready.countDown(); return repository.adjustStock(second); });
                assertTrue(ready.await(5, TimeUnit.SECONDS));
                long deadline = System.nanoTime() + Duration.ofSeconds(8).toNanos();
                int waiting;
                do {
                    waiting = number(monitor, """
                            WITH waiting AS (
                                SELECT session_id FROM sys.dm_exec_requests
                                WHERE database_id=DB_ID() AND blocking_session_id=?
                                UNION ALL
                                SELECT r.session_id FROM sys.dm_exec_requests r
                                JOIN waiting p ON r.blocking_session_id=p.session_id
                                WHERE r.database_id=DB_ID()
                            )
                            SELECT COUNT(DISTINCT session_id) FROM waiting
                            """, blocker);
                    if (waiting < 2) Thread.sleep(20);
                } while (waiting < 2 && System.nanoTime() < deadline);
                assertEquals(2, waiting, "Hai giao dịch phải thực sự chờ khóa trên SQL Server");
                gate.rollback();
                return List.of(one.get(12, TimeUnit.SECONDS), two.get(12, TimeUnit.SECONDS));
            } finally {
                gate.rollback();
            }
        } finally {
            workers.shutdownNow();
        }
    }

    private static void assertDocument(Connection c, String code, Scope scope, int source, Integer target,
                                       int quantity, String type) throws SQLException {
        try (var ps = query(c, """
                SELECT p.maKhoXuat,p.maKhoNhan,p.loaiXuat,d.maTonKho,d.soLuong,p.tongTien,d.donGia,
                       (SELECT COUNT(*) FROM NhatKyHeThong h
                        WHERE h.maDoiTuong=CAST(p.id AS VARCHAR(50)) AND h.hanhDong='INV_ISSUE_CREATED'
                          AND h.loaiDoiTuong='INVENTORY_ISSUE' AND h.maCoSo=? AND h.maKhoa=?) audit_count
                FROM PhieuXuatKho p JOIN ChiTietXuatKho d ON d.maPhieuXuat=p.id
                WHERE p.soPhieuXuat=?
                """, scope.facility(), scope.department(), code); var row = ps.executeQuery()) {
            assertTrue(row.next());
            assertEquals(scope.cabinet(), row.getInt(1));
            assertEquals(target, row.getObject(2));
            assertEquals(type, row.getString(3));
            assertEquals(source, row.getInt(4));
            assertMoney(quantity, row.getBigDecimal(5));
            assertEquals(PRICE.multiply(BigDecimal.valueOf(quantity)), row.getBigDecimal(6));
            assertEquals(PRICE, row.getBigDecimal(7));
            assertEquals(1, row.getInt(8));
            assertFalse(row.next());
        }
    }

    private static void assertLedger(Connection c, String code, int from, int to, int qty,
                                     int fromBefore, int fromAfter, int toBefore, int toAfter) throws SQLException {
        var entries = ledger(c, List.of(code));
        assertEquals(2, entries.size());
        assertEntry(entries.get(0), from, "XUAT_CHUYEN_KHO", -qty, fromBefore, fromAfter);
        assertEntry(entries.get(1), to, "NHAP_CHUYEN_KHO", qty, toBefore, toAfter);
    }

    private static void assertEntry(Ledger entry, int warehouse, String type, int delta, int before, int after) {
        assertEquals(warehouse, entry.warehouse());
        assertEquals(type, entry.type());
        assertMoney(delta, entry.delta());
        assertMoney(before, entry.before());
        assertMoney(after, entry.after());
    }

    private static List<Ledger> ledger(Connection c, List<String> codes) throws SQLException {
        String params = String.join(",", java.util.Collections.nCopies(codes.size(), "?"));
        String sql = """
                SELECT maKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi
                FROM InventoryTransaction WHERE maChungTu IN (%s) ORDER BY id
                """.formatted(params);
        try (var ps = query(c, sql, codes.toArray()); var rows = ps.executeQuery()) {
            List<Ledger> entries = new ArrayList<>();
            while (rows.next()) {
                entries.add(new Ledger(rows.getInt(1), rows.getString(2), rows.getBigDecimal(3),
                        rows.getBigDecimal(4), rows.getBigDecimal(5)));
            }
            return entries;
        }
    }

    private static Set<Integer> returnWarehouseIds(Scope scope) {
        return repository.getReturnWarehouses(scope.authorization()).stream().map(Kho::id).collect(Collectors.toSet());
    }

    private static DieuChinhTon tra(Scope scope, int lot, int destination, int qty) {
        return new DieuChinhTon(scope.authorization(), LoaiDieuChinh.TRA_KHO_TONG,
                scope.cabinet(), lot, destination, BigDecimal.valueOf(qty), TAG);
    }

    private static void assertFailure(String error, KetQua<String> result) {
        assertTrue(result.isFailure());
        assertEquals(error, result.getError().orElseThrow().code());
    }

    private static TuTrucRepository repository(boolean failAfterAudit, PhanQuyenNguCanh... contexts) {
        var tx = new JdbcGiaoDichQuanLy();
        var connections = new JdbcConnectionProvider(tx);
        var authorization = new PhanQuyenDichVu(id -> java.util.Arrays.stream(contexts)
                .filter(ctx -> ctx.sessionId().equals(id)).findFirst().map(ctx -> new ActiveSession(id,
                        ctx.employeeId(), ctx.roleId(), ctx.roleCode(), ctx.facilityId(), ctx.departmentId(),
                        true, true, true)), new NhanVienRepository(connections), new HeThongRepository(connections));
        var actualAudit = new JdbcKiemToanRepository(connections, SqlConnection::getConnection);
        KiemToanWriteConnection audit = failAfterAudit ? new KiemToanWriteConnection() {
            @Override public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) {
                actualAudit.appendInCurrentTransaction(entry);
                throw new IllegalStateException("Lỗi kiểm toán tổng hợp QA");
            }
            @Override public void appendIndependently(HeThongKiemToanNhapLieu entry) {
                fail("Ghi sổ phải dùng audit trong giao dịch");
            }
            @Override public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) {
                fail("Dữ liệu tủ trực không dùng audit bệnh án");
            }
            @Override public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) {
                fail("Dữ liệu tủ trực không dùng audit bệnh án");
            }
        } : actualAudit;
        return new TuTrucRepository(connections, tx, audit, authorization);
    }

    private static Scope scope(Connection c, String label, String centralType) throws SQLException {
        int facility = number(c, "INSERT CoSo (tenCoSo) OUTPUT inserted.id VALUES (?)", "Cơ sở tủ trực QA " + label);
        int department = number(c, "INSERT Khoa (maCoSo,tenKhoa) OUTPUT inserted.id VALUES (?,?)", facility, "Khoa QA " + label);
        int cabinet = warehouse(c, facility, "Tủ trực QA " + label, "TU_TRUC_CAP_CUU", "HOAT_DONG");
        int destination = warehouse(c, facility, "Kho nhận QA " + label, centralType, "HOAT_DONG");
        execute(c, "INSERT TuTrucKhoKhoa (maCoSo,maKhoa,maKho) VALUES (?,?,?)", facility, department, cabinet);
        execute(c, "INSERT PhanQuyenCoSo (maNhanVien,maCoSo) VALUES (?,?)", employee, facility);
        execute(c, "INSERT NhanVienKhoa (maNhanVien,maKhoa) VALUES (?,?)", employee, department);
        return new Scope(facility, department, cabinet, destination,
                new PhanQuyenNguCanh(employee, pharmacyRole, "PHARMACIST", facility, department, UUID.randomUUID()));
    }

    private static int warehouse(Connection c, int facility, String name, String type, String status) throws SQLException {
        return number(c, "INSERT Kho (maCoSo,tenKho,loaiKho,trangThai) OUTPUT inserted.id VALUES (?,?,?,?)",
                facility, name, type, status);
    }

    private static int lot(Connection c, int warehouse, String batch, LocalDate expiry, BigDecimal price, int qty)
            throws SQLException {
        return number(c, """
                INSERT TonKho (maKho,maItem,soLo,hanSuDung,giaNhap,soLuongTon)
                OUTPUT inserted.id VALUES (?,?,?,?,?,?)
                """, warehouse, item, batch, expiry, price, qty);
    }

    private static BigDecimal stock(Connection c, int id) throws SQLException {
        return amount(c, "SELECT soLuongTon FROM TonKho WHERE id=?", id);
    }

    private static BigDecimal destinationStock(Connection c, int destination, String batch) throws SQLException {
        return amount(c, """
                SELECT SUM(soLuongTon) FROM TonKho WHERE maKho=? AND maItem=? AND soLo=? AND hanSuDung=? AND giaNhap=?
                """, destination, item, batch, EXPIRY, PRICE);
    }

    private static int documentCount(Connection c, int lot) throws SQLException {
        return number(c, "SELECT COUNT(*) FROM ChiTietXuatKho WHERE maTonKho=?", lot);
    }

    private static void assertMoney(int expected, BigDecimal actual) {
        assertNotNull(actual);
        assertEquals(0, BigDecimal.valueOf(expected).compareTo(actual));
    }

    private static int number(Connection c, String sql, Object... args) throws SQLException {
        return amount(c, sql, args).intValueExact();
    }

    private static BigDecimal amount(Connection c, String sql, Object... args) throws SQLException {
        try (var ps = query(c, sql, args); var result = ps.executeQuery()) {
            assertTrue(result.next());
            return result.getBigDecimal(1);
        }
    }

    private static void execute(Connection c, String sql, Object... args) throws SQLException {
        try (var ps = query(c, sql, args)) {
            assertEquals(1, ps.executeUpdate());
        }
    }

    private static PreparedStatement query(Connection c, String sql, Object... args) throws SQLException {
        var ps = c.prepareStatement(sql);
        try {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            return ps;
        } catch (SQLException error) {
            ps.close();
            throw error;
        }
    }
}

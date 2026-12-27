package vn.clinicmanagement.infrastructure.persistence.tutruc;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong.ActiveSession;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.DieuChinhTon;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.Kho;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.LoaiDieuChinh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;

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
    private static final String NHAN = "QA-TRA-" + UUID.randomUUID().toString().substring(0, 8);
    private static final LocalDate HAN_DUNG = LocalDate.of(2028, 6, 30);
    private static final BigDecimal GIA = new BigDecimal("1250.00");

    private static Scope phamViA, phamViB;
    private static int vaiTroNhaThuoc, vaiTroBacSi, nhanVienThanhVien, phanTuThanhVien;
    private static int thayTheA, ngungHoatDongA, banLeA, giaTriAChuaAnhXa;
    private static TuTrucRepository khoLuuTruThanhVien;

    private record Scope(int facility, int department, int cabinet, int destination, PhanQuyenNguCanh authorization) {}
    private record Ledger(int warehouse, String type, BigDecimal delta, BigDecimal before, BigDecimal after) {}

    @BeforeAll
    static void createFixture() throws Exception {
        try (var c = SqlConnection.getConnection()) {
            assertTrue(c.getCatalog().startsWith("clinic_qa_cabinet_"), "Chỉ ghi fixture vào database tủ trực QA");
            c.setAutoCommit(false);
            vaiTroNhaThuoc = number(c, "SELECT id FROM VaiTro WHERE tenVaiTro='PHARMACIST' AND isDeleted=0");
            vaiTroBacSi = number(c, "SELECT id FROM VaiTro WHERE tenVaiTro='DOCTOR' AND isDeleted=0");
            nhanVienThanhVien = number(c, """
                    INSERT NhanVien (maNhanVien,ho,ten,username)
                    OUTPUT inserted.id VALUES (?,N'Dược sĩ',N'Tủ trực QA',?)
                    """, NHAN, NHAN);
            for (int vaiTro : List.of(vaiTroNhaThuoc, vaiTroBacSi)) {
                execute(c, "INSERT NhanVienVaiTro (maNhanVien,maVaiTro) VALUES (?,?)", nhanVienThanhVien, vaiTro);
            }
            phamViA = scope(c, "A", "VAT_TU");
            phamViB = scope(c, "B", "KHO_TONG");
            thayTheA = warehouse(c, phamViA.facility(), "Kho tổng A", "TONG_HOP", "HOAT_DONG");
            ngungHoatDongA = warehouse(c, phamViA.facility(), "Kho ngừng A", "VAT_TU", "NGUNG_HOAT_DONG");
            banLeA = warehouse(c, phamViA.facility(), "Kho lẻ A", "KHO_LE", "HOAT_DONG");
            giaTriAChuaAnhXa = warehouse(c, phamViA.facility(), "Tủ ngoài khoa A", "TU_TRUC_CAP_CUU", "HOAT_DONG");
            int benNgoaiKhoa = number(c, "INSERT Khoa (maCoSo,tenKhoa) OUTPUT inserted.id VALUES (?,N'Khoa ngoài phạm vi A')",
                    phamViA.facility());
            execute(c, "INSERT TuTrucKhoKhoa (maCoSo,maKhoa,maKho) VALUES (?,?,?)",
                    phamViA.facility(), benNgoaiKhoa, giaTriAChuaAnhXa);
            phanTuThanhVien = number(c, """
                    INSERT Item (maItem,tenItem,loaiItem,donViCoBan)
                    OUTPUT inserted.id VALUES (?,N'Vật tư tổng hợp QA','VAT_TU',N'Cái')
                    """, NHAN);
            c.commit();
        }
        khoLuuTruThanhVien = repository(false, phamViA.authorization(), phamViB.authorization());
    }

    @Test
    void offersAndPostsOnlyToEligibleWarehousesInEachFacility() throws Exception {
        assertEquals(Set.of(phamViA.destination(), thayTheA), returnWarehouseIds(phamViA));
        assertEquals(Set.of(phamViB.destination()), returnWarehouseIds(phamViB));
        String lo = NHAN + "-scope";
        try (var c = SqlConnection.getConnection()) {
            int loA = lot(c, phamViA.cabinet(), lo, HAN_DUNG, GIA, 10);
            int loB = lot(c, phamViB.cabinet(), lo, HAN_DUNG, GIA, 8);
            // Trùng mã lô nhưng khác hạn hoặc giá phải nằm riêng trong kho nhận.
            int khacHanDung = lot(c, phamViA.destination(), lo, HAN_DUNG.minusMonths(1), GIA, 4);
            int giaKhac = lot(c, phamViA.destination(), lo, HAN_DUNG, BigDecimal.TEN, 6);

            String maA = khoLuuTruThanhVien.adjustTonKhoTuTruc(tra(phamViA, loA, phamViA.destination(), 3)).valueOrThrow();
            String maB = khoLuuTruThanhVien.adjustTonKhoTuTruc(tra(phamViB, loB, phamViB.destination(), 2)).valueOrThrow();
            assertDocument(c, maA, phamViA, loA, phamViA.destination(), 3, "CHUYEN_KHO");
            assertDocument(c, maB, phamViB, loB, phamViB.destination(), 2, "CHUYEN_KHO");
            assertMoney(7, stock(c, loA));
            assertMoney(6, stock(c, loB));
            assertMoney(3, destinationStock(c, phamViA.destination(), lo));
            assertMoney(2, destinationStock(c, phamViB.destination(), lo));
            assertMoney(4, stock(c, khacHanDung));
            assertMoney(6, stock(c, giaKhac));
            assertLedger(c, maA, phamViA.cabinet(), phamViA.destination(), 3, 10, 7, 0, 3);
            assertLedger(c, maB, phamViB.cabinet(), phamViB.destination(), 2, 8, 6, 0, 2);
        }
    }

    @Test
    void rejectsWrongFacilityDepartmentWarehouseOrActionWithoutWriting() throws Exception {
        String lo = NHAN + "-deny";
        try (var c = SqlConnection.getConnection()) {
            int loA = lot(c, phamViA.cabinet(), lo, HAN_DUNG, GIA, 10);
            int loB = lot(c, phamViB.cabinet(), lo, HAN_DUNG, GIA, 10);
            int loBenNgoaiKhoa = lot(c, giaTriAChuaAnhXa, lo, HAN_DUNG, GIA, 10);
            for (int dich : List.of(phamViB.destination(), phamViB.cabinet(), ngungHoatDongA, banLeA)) {
                assertFailure("INVALID_DESTINATION", khoLuuTruThanhVien.adjustTonKhoTuTruc(tra(phamViA, loA, dich, 1)));
            }
            var auth = phamViA.authorization();
            assertFailure("FORBIDDEN", khoLuuTruThanhVien.adjustTonKhoTuTruc(new DieuChinhTon(auth, LoaiDieuChinh.TRA_KHO_TONG,
                    phamViB.cabinet(), loB, phamViA.destination(), BigDecimal.ONE, NHAN)));
            assertFailure("FORBIDDEN", khoLuuTruThanhVien.adjustTonKhoTuTruc(new DieuChinhTon(auth, LoaiDieuChinh.TRA_KHO_TONG,
                    giaTriAChuaAnhXa, loBenNgoaiKhoa, phamViA.destination(), BigDecimal.ONE, NHAN)));
            assertFailure("INSUFFICIENT_STOCK", khoLuuTruThanhVien.adjustTonKhoTuTruc(tra(phamViA, loB, phamViA.destination(), 1)));

            var bacSi = new PhanQuyenNguCanh(nhanVienThanhVien, vaiTroBacSi, "DOCTOR", phamViA.facility(),
                    phamViA.department(), UUID.randomUUID());
            var bacSiKhoLuuTru = repository(false, bacSi);
            assertTrue(bacSiKhoLuuTru.getDanhSachKhoNhanVatTuTraVe(bacSi).isEmpty());
            assertFailure("FORBIDDEN", bacSiKhoLuuTru.adjustTonKhoTuTruc(new DieuChinhTon(bacSi, LoaiDieuChinh.TRA_KHO_TONG,
                    phamViA.cabinet(), loA, phamViA.destination(), BigDecimal.ONE, NHAN)));
            for (int id : List.of(loA, loB, loBenNgoaiKhoa)) {
                assertMoney(10, stock(c, id));
                assertEquals(0, documentCount(c, id));
                assertEquals(0, number(c, "SELECT COUNT(*) FROM InventoryTransaction WHERE maTonKho=?", id));
            }
        }
    }

    @Test
    void competingReturnsRecheckCurrentStockAndOneIsRejected() throws Exception {
        String lo = NHAN + "-overlap";
        try (var c = SqlConnection.getConnection()) {
            int nguon = lot(c, phamViB.cabinet(), lo, HAN_DUNG, GIA, 10);
            lot(c, phamViB.destination(), lo, HAN_DUNG, GIA, 2);
            var cacKetQua = raceOnLot(nguon, tra(phamViB, nguon, phamViB.destination(), 7),
                    tra(phamViB, nguon, phamViB.destination(), 7));
            var daTiepNhan = cacKetQua.stream().filter(KetQua::isSuccess).toList();
            var rejected = cacKetQua.stream().filter(KetQua::isFailure).toList();
            assertEquals(1, daTiepNhan.size());
            assertEquals(1, rejected.size());
            assertFailure("INSUFFICIENT_STOCK", rejected.get(0));
            String ma = daTiepNhan.get(0).valueOrThrow();
            assertDocument(c, ma, phamViB, nguon, phamViB.destination(), 7, "CHUYEN_KHO");
            assertMoney(3, stock(c, nguon));
            assertMoney(9, destinationStock(c, phamViB.destination(), lo));
            assertEquals(1, documentCount(c, nguon));
            assertLedger(c, ma, phamViB.cabinet(), phamViB.destination(), 7, 10, 3, 2, 9);
        }
    }

    @Test
    void twoValidConcurrentReturnsUseDistinctDocumentsAndSingleDestinationLot() throws Exception {
        String lo = NHAN + "-enough";
        try (var c = SqlConnection.getConnection()) {
            int nguon = lot(c, phamViA.cabinet(), lo, HAN_DUNG, GIA, 10);
            var cacKetQua = raceOnLot(nguon, tra(phamViA, nguon, phamViA.destination(), 4),
                    tra(phamViA, nguon, phamViA.destination(), 5));
            var cacMa = cacKetQua.stream().map(KetQua::valueOrThrow).toList();
            assertNotEquals(cacMa.get(0), cacMa.get(1));
            assertEquals(2, documentCount(c, nguon));
            assertDocument(c, cacMa.get(0), phamViA, nguon, phamViA.destination(), 4, "CHUYEN_KHO");
            assertDocument(c, cacMa.get(1), phamViA, nguon, phamViA.destination(), 5, "CHUYEN_KHO");
            assertMoney(1, stock(c, nguon));
            assertMoney(9, destinationStock(c, phamViA.destination(), lo));
            assertEquals(1, number(c, "SELECT COUNT(*) FROM TonKho WHERE maKho=? AND maItem=? AND soLo=?",
                    phamViA.destination(), phanTuThanhVien, lo));
            var soCai = ledger(c, cacMa);
            assertEquals(4, soCai.size());
            assertMoney(10, soCai.get(0).before());
            assertEquals(soCai.get(0).after(), soCai.get(2).before());
            assertMoney(1, soCai.get(2).after());
            assertMoney(0, soCai.get(1).before());
            assertEquals(soCai.get(1).after(), soCai.get(3).before());
            assertMoney(9, soCai.get(3).after());
        }
    }

    @Test
    void rollsBackSourceDestinationDocumentLedgerAndAuditOnLateFailure() throws Exception {
        String lo = NHAN + "-rollback";
        try (var c = SqlConnection.getConnection()) {
            int nguon = lot(c, phamViA.cabinet(), lo, HAN_DUNG, GIA, 10);
            int dich2 = lot(c, phamViA.destination(), lo, HAN_DUNG, GIA, 2);
            int kiemToanTruoc = number(c, "SELECT COUNT(*) FROM NhatKyHeThong WHERE maNhanVien=? AND hanhDong='INV_ISSUE_CREATED'", nhanVienThanhVien);
            var biLoi = repository(true, phamViA.authorization());
            assertFailure("TRANSACTION_FAILED", biLoi.adjustTonKhoTuTruc(tra(phamViA, nguon, phamViA.destination(), 4)));
            assertMoney(10, stock(c, nguon));
            assertMoney(2, stock(c, dich2));
            assertEquals(0, documentCount(c, nguon));
            assertEquals(0, number(c, "SELECT COUNT(*) FROM InventoryTransaction WHERE maTonKho IN (?,?)", nguon, dich2));
            assertEquals(kiemToanTruoc, number(c, "SELECT COUNT(*) FROM NhatKyHeThong WHERE maNhanVien=? AND hanhDong='INV_ISSUE_CREATED'", nhanVienThanhVien));
        }
    }

    @Test
    void stockDisposalRetainsItsExistingOneSidedMovement() throws Exception {
        try (var c = SqlConnection.getConnection()) {
            int nguon = lot(c, phamViB.cabinet(), NHAN + "-discard", HAN_DUNG, GIA, 10);
            var lenh = new DieuChinhTon(phamViB.authorization(), LoaiDieuChinh.XUAT_HUY,
                    phamViB.cabinet(), nguon, null, BigDecimal.valueOf(3), NHAN);
            String ma = khoLuuTruThanhVien.adjustTonKhoTuTruc(lenh).valueOrThrow();
            assertDocument(c, ma, phamViB, nguon, null, 3, "XUAT_HUY");
            var cacBanGhi = ledger(c, List.of(ma));
            assertEquals(1, cacBanGhi.size());
            assertEntry(cacBanGhi.get(0), phamViB.cabinet(), "XUAT_HUY", -3, 10, 7);
            assertMoney(7, stock(c, nguon));
        }
    }

    private static List<KetQua<String>> raceOnLot(int lotId, DieuChinhTon first, DieuChinhTon second)
            throws Exception {
        var cacTacVuNen = Executors.newFixedThreadPool(2);
        try (var congKiemTra = SqlConnection.getConnection(); var boGiamSat = SqlConnection.getConnection()) {
            congKiemTra.setAutoCommit(false);
            try {
                // Giữ khóa lô cho đến khi cả hai giao dịch đang chờ trên SQL Server.
                int boChan = number(congKiemTra, "SELECT @@SPID");
                execute(congKiemTra, "UPDATE TonKho WITH (ROWLOCK) SET soLuongTon=soLuongTon WHERE id=?", lotId);
                var sanSang = new CountDownLatch(2);
                var tacVuDieuChinhThuNhat = cacTacVuNen.submit(() -> { sanSang.countDown(); return khoLuuTruThanhVien.adjustTonKhoTuTruc(first); });
                var hai2 = cacTacVuNen.submit(() -> { sanSang.countDown(); return khoLuuTruThanhVien.adjustTonKhoTuTruc(second); });
                assertTrue(sanSang.await(5, TimeUnit.SECONDS));
                long hanChot = System.nanoTime() + Duration.ofSeconds(8).toNanos();
                int dangCho;
                do {
                    dangCho = number(boGiamSat, """
                            WITH waiting AS (
                                SELECT session_id FROM sys.dm_exec_requests
                                WHERE database_id=DB_ID() AND blocking_session_id=?
                                UNION ALL
                                SELECT r.session_id FROM sys.dm_exec_requests r
                                JOIN waiting p ON r.blocking_session_id=p.session_id
                                WHERE r.database_id=DB_ID()
                            )
                            SELECT COUNT(DISTINCT session_id) FROM waiting
                            """, boChan);
                    if (dangCho < 2) Thread.sleep(20);
                } while (dangCho < 2 && System.nanoTime() < hanChot);
                assertEquals(2, dangCho, "Hai giao dịch phải thực sự chờ khóa trên SQL Server");
                congKiemTra.rollback();
                return List.of(tacVuDieuChinhThuNhat.get(12, TimeUnit.SECONDS), hai2.get(12, TimeUnit.SECONDS));
            } finally {
                congKiemTra.rollback();
            }
        } finally {
            cacTacVuNen.shutdownNow();
        }
    }

    private static void assertDocument(Connection c, String code, Scope scope, int source, Integer target,
                                       int quantity, String type) throws SQLException {
        try (var lenhTruyVan = query(c, """
                SELECT p.maKhoXuat,p.maKhoNhan,p.loaiXuat,d.maTonKho,d.soLuong,p.tongTien,d.donGia,
                       (SELECT COUNT(*) FROM NhatKyHeThong h
                        WHERE h.maDoiTuong=CAST(p.id AS VARCHAR(50)) AND h.hanhDong='INV_ISSUE_CREATED'
                          AND h.loaiDoiTuong='INVENTORY_ISSUE' AND h.maCoSo=? AND h.maKhoa=?) audit_count
                FROM PhieuXuatKho p JOIN ChiTietXuatKho d ON d.maPhieuXuat=p.id
                WHERE p.soPhieuXuat=?
                """, scope.facility(), scope.department(), code); var dong = lenhTruyVan.executeQuery()) {
            assertTrue(dong.next());
            assertEquals(scope.cabinet(), dong.getInt(1));
            assertEquals(target, dong.getObject(2));
            assertEquals(type, dong.getString(3));
            assertEquals(source, dong.getInt(4));
            assertMoney(quantity, dong.getBigDecimal(5));
            assertEquals(GIA.multiply(BigDecimal.valueOf(quantity)), dong.getBigDecimal(6));
            assertEquals(GIA, dong.getBigDecimal(7));
            assertEquals(1, dong.getInt(8));
            assertFalse(dong.next());
        }
    }

    private static void assertLedger(Connection c, String code, int from, int to, int qty,
                                     int fromBefore, int fromAfter, int toBefore, int toAfter) throws SQLException {
        var cacBanGhi = ledger(c, List.of(code));
        assertEquals(2, cacBanGhi.size());
        assertEntry(cacBanGhi.get(0), from, "XUAT_CHUYEN_KHO", -qty, fromBefore, fromAfter);
        assertEntry(cacBanGhi.get(1), to, "NHAP_CHUYEN_KHO", qty, toBefore, toAfter);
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
        try (var lenhTruyVan = query(c, sql, codes.toArray()); var cacDong = lenhTruyVan.executeQuery()) {
            List<Ledger> cacBanGhi = new ArrayList<>();
            while (cacDong.next()) {
                cacBanGhi.add(new Ledger(cacDong.getInt(1), cacDong.getString(2), cacDong.getBigDecimal(3),
                        cacDong.getBigDecimal(4), cacDong.getBigDecimal(5)));
            }
            return cacBanGhi;
        }
    }

    private static Set<Integer> returnWarehouseIds(Scope scope) {
        return khoLuuTruThanhVien.getDanhSachKhoNhanVatTuTraVe(scope.authorization()).stream().map(Kho::id).collect(Collectors.toSet());
    }

    private static DieuChinhTon tra(Scope scope, int lot, int destination, int qty) {
        return new DieuChinhTon(scope.authorization(), LoaiDieuChinh.TRA_KHO_TONG,
                scope.cabinet(), lot, destination, BigDecimal.valueOf(qty), NHAN);
    }

    private static void assertFailure(String error, KetQua<String> result) {
        assertTrue(result.isFailure());
        assertEquals(error, result.getError().orElseThrow().ma());
    }

    private static TuTrucRepository repository(boolean failAfterAudit, PhanQuyenNguCanh... contexts) {
        var giaoDich = new JdbcGiaoDichQuanLy();
        var nguonKetNoi = new JdbcConnectionProvider(giaoDich);
        var phanQuyen = new PhanQuyenDichVu(id -> java.util.Arrays.stream(contexts)
                .filter(ctx -> ctx.idPhien().equals(id)).findFirst().map(ctx -> new ActiveSession(id,
                        ctx.idNhanVien(), ctx.idVaiTro(), ctx.maVaiTro(), ctx.idCoSo(), ctx.idKhoa(),
                        true, true, true)), new NhanVienRepository(nguonKetNoi), new HeThongRepository(nguonKetNoi));
        var thucTeKiemToan = new KiemToanWriteRepository(nguonKetNoi, SqlConnection::getConnection);
        IKiemToanWriteRepository kiemToan = failAfterAudit ? new IKiemToanWriteRepository() {
            @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {
                thucTeKiemToan.recordTrongGiaoDichHienTai(entry);
                throw new IllegalStateException("Lỗi kiểm toán tổng hợp QA");
            }
            @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {
                fail("Ghi sổ phải dùng audit trong giao dịch");
            }
            @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {
                fail("Dữ liệu tủ trực không dùng audit bệnh án");
            }
            @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {
                fail("Dữ liệu tủ trực không dùng audit bệnh án");
            }
        } : thucTeKiemToan;
        return new TuTrucRepository(nguonKetNoi, giaoDich, kiemToan, phanQuyen);
    }

    private static Scope scope(Connection c, String label, String centralType) throws SQLException {
        int coSo = number(c, "INSERT CoSo (tenCoSo) OUTPUT inserted.id VALUES (?)", "Cơ sở tủ trực QA " + label);
        int khoa2 = number(c, "INSERT Khoa (maCoSo,tenKhoa) OUTPUT inserted.id VALUES (?,?)", coSo, "Khoa QA " + label);
        int tuTruc = warehouse(c, coSo, "Tủ trực QA " + label, "TU_TRUC_CAP_CUU", "HOAT_DONG");
        int dich = warehouse(c, coSo, "Kho nhận QA " + label, centralType, "HOAT_DONG");
        execute(c, "INSERT TuTrucKhoKhoa (maCoSo,maKhoa,maKho) VALUES (?,?,?)", coSo, khoa2, tuTruc);
        execute(c, "INSERT PhanQuyenCoSo (maNhanVien,maCoSo) VALUES (?,?)", nhanVienThanhVien, coSo);
        execute(c, "INSERT NhanVienKhoa (maNhanVien,maKhoa) VALUES (?,?)", nhanVienThanhVien, khoa2);
        return new Scope(coSo, khoa2, tuTruc, dich,
                new PhanQuyenNguCanh(nhanVienThanhVien, vaiTroNhaThuoc, "PHARMACIST", coSo, khoa2, UUID.randomUUID()));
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
                """, warehouse, phanTuThanhVien, batch, expiry, price, qty);
    }

    private static BigDecimal stock(Connection c, int id) throws SQLException {
        return amount(c, "SELECT soLuongTon FROM TonKho WHERE id=?", id);
    }

    private static BigDecimal destinationStock(Connection c, int destination, String batch) throws SQLException {
        return amount(c, """
                SELECT SUM(soLuongTon) FROM TonKho WHERE maKho=? AND maItem=? AND soLo=? AND hanSuDung=? AND giaNhap=?
                """, destination, phanTuThanhVien, batch, HAN_DUNG, GIA);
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
        try (var lenhTruyVan = query(c, sql, args); var ketQua = lenhTruyVan.executeQuery()) {
            assertTrue(ketQua.next());
            return ketQua.getBigDecimal(1);
        }
    }

    private static void execute(Connection c, String sql, Object... args) throws SQLException {
        try (var lenhTruyVan = query(c, sql, args)) {
            assertEquals(1, lenhTruyVan.executeUpdate());
        }
    }

    private static PreparedStatement query(Connection c, String sql, Object... args) throws SQLException {
        var lenhTruyVan = c.prepareStatement(sql);
        try {
            for (int i = 0; i < args.length; i++) lenhTruyVan.setObject(i + 1, args[i]);
            return lenhTruyVan;
        } catch (SQLException error) {
            lenhTruyVan.close();
            throw error;
        }
    }
}

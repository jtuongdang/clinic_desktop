package vn.clinicmanagement.infrastructure.persistence.baocao;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong.ActiveSession;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reports.print.BaoCaoPhieuTaiChinhDichVu;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Loai;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.Phieu;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.TruyVan;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;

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
    private static final LocalDateTime TU_THANH_VIEN = LocalDateTime.of(2026, 12, 12, 0, 0);
    private static final LocalDateTime DEN = TU_THANH_VIEN.plusDays(1);
    private static final String NHAN = "QA04-" + UUID.randomUUID();
    private static final PhieuBaoCaoRepository CAC_BAO_CAO = new PhieuBaoCaoRepository();
    private static int coSoThanhVien, khacCoSoThanhVien, khoaThanhVien, khacKhoaThanhVien, benNgoaiKhoaThanhVien;
    private static int benhNhanThanhVien, luotKhamThanhVien, hoaDonThanhVien;
    private static int thu1, thu2, hoan1, hoan2, khacThu, khacHoan, benNgoaiThu, benNgoaiHoan;

    @BeforeAll
    static void seed() throws SQLException {
        String url = System.getenv().getOrDefault("DB_URL", "");
        if (!url.matches("jdbc:sqlserver://127\\.0\\.0\\.1:[0-9]+;databaseName=clinic_qa_[a-z0-9_]+;.*")
                || System.getenv().containsKey("DB_CONNECTION_STRING")) {
            throw new IllegalStateException("Use a dedicated loopback clinic_qa_ database.");
        }

        try (Connection c = SqlConnection.getConnection();
             var stmt = c.prepareStatement("SELECT DB_NAME()");
             var ketQuaTruyVan = stmt.executeQuery()) {
            assertTrue(ketQuaTruyVan.next());
            assertTrue(ketQuaTruyVan.getString(1).matches("clinic_qa_[a-z0-9_]+"));
            c.setAutoCommit(false);
            coSoThanhVien = insert(c, "INSERT CoSo (tenCoSo) OUTPUT INSERTED.id VALUES (?)", NHAN + "-A");
            khacCoSoThanhVien = insert(c, "INSERT CoSo (tenCoSo) OUTPUT INSERTED.id VALUES (?)", NHAN + "-B");
            khoaThanhVien = department(c, coSoThanhVien, "Khoa A1");
            khacKhoaThanhVien = department(c, coSoThanhVien, "Khoa A2");
            benNgoaiKhoaThanhVien = department(c, khacCoSoThanhVien, "Khoa B1");
            benhNhanThanhVien = patient(c, "-P");
            int khacBenhNhan = patient(c, "-Q");
            luotKhamThanhVien = visit(c, coSoThanhVien, khoaThanhVien);
            hoaDonThanhVien = invoice(c, luotKhamThanhVien, benhNhanThanhVien, coSoThanhVien, "-I", false);

            thu1 = voucher(c, Loai.PHIEU_THU, hoaDonThanhVien, TU_THANH_VIEN, "123456.78", false);
            thu2 = voucher(c, Loai.PHIEU_THU, hoaDonThanhVien, DEN.minusNanos(100), "4500.05", false);
            hoan1 = voucher(c, Loai.PHIEU_HOAN_TRA, hoaDonThanhVien, TU_THANH_VIEN, "4321.01", false);
            hoan2 = voucher(c, Loai.PHIEU_HOAN_TRA, hoaDonThanhVien, DEN.minusNanos(100), "500.45", false);
            for (Loai loai : List.of(Loai.PHIEU_THU, Loai.PHIEU_HOAN_TRA)) {
                voucher(c, loai, hoaDonThanhVien, TU_THANH_VIEN.minusNanos(100), "1.10", false);
                voucher(c, loai, hoaDonThanhVien, DEN, "2.10", false);
                voucher(c, loai, hoaDonThanhVien, TU_THANH_VIEN, "3.10", true);
            }

            int khacHoaDon = invoice(c, visit(c, coSoThanhVien, khacKhoaThanhVien), benhNhanThanhVien, coSoThanhVien, "-A2", false);
            khacThu = voucher(c, Loai.PHIEU_THU, khacHoaDon, TU_THANH_VIEN, "700.80", false);
            khacHoan = voucher(c, Loai.PHIEU_HOAN_TRA, khacHoaDon, TU_THANH_VIEN, "7.80", false);
            int benNgoaiHoaDon = invoice(c, visit(c, khacCoSoThanhVien, benNgoaiKhoaThanhVien), benhNhanThanhVien, khacCoSoThanhVien, "-B", false);
            benNgoaiThu = voucher(c, Loai.PHIEU_THU, benNgoaiHoaDon, TU_THANH_VIEN, "800.90", false);
            benNgoaiHoan = voucher(c, Loai.PHIEU_HOAN_TRA, benNgoaiHoaDon, TU_THANH_VIEN, "8.90", false);

            seedPair(c, invoice(c, visit(c, coSoThanhVien, khoaThanhVien), benhNhanThanhVien, coSoThanhVien, "-D", true));
            seedPair(c, invoice(c, visit(c, khacCoSoThanhVien, benNgoaiKhoaThanhVien), benhNhanThanhVien, coSoThanhVien, "-XF", false));
            seedPair(c, invoice(c, visit(c, coSoThanhVien, khoaThanhVien), khacBenhNhan, coSoThanhVien, "-XP", false));
            seedPair(c, invoice(c, visit(c, coSoThanhVien, benNgoaiKhoaThanhVien), benhNhanThanhVien, coSoThanhVien, "-XK", false));
            assign(c, 1, coSoThanhVien, khoaThanhVien, khacKhoaThanhVien);
            assign(c, 1, khacCoSoThanhVien, benNgoaiKhoaThanhVien);
            assign(c, 2, coSoThanhVien, khoaThanhVien);
            execute(c, """
                    INSERT MaTranPhanQuyen (maVaiTro, phanHe, hanhDong, phamViDuLieu, duocPhep)
                    SELECT 2, 'BAO_CAO', 'XEM', 'KHOA_PHONG', 1
                    WHERE NOT EXISTS (SELECT 1 FROM MaTranPhanQuyen
                        WHERE maVaiTro=2 AND phanHe='BAO_CAO' AND hanhDong='XEM' AND isDeleted=0)
                    """);
            c.commit();
        }
    }

    @Test
    void reconcilesReceiptsIncludingAmountAuthorAndDateBoundaries() {
        List<Phieu> cacDong = CAC_BAO_CAO.loadDuLieuBaoCao(query(coSoThanhVien, khoaThanhVien), Loai.PHIEU_THU);
        assertEquals(List.of(thu2, thu1), ids(cacDong));
        assertVoucher(cacDong.get(1), "PT-", thu1, "123456.78", "Ghi chú", "Thu đợt QA");
        assertEquals(new BigDecimal("4500.05"), cacDong.get(0).daThanhToan());
    }

    @Test
    void reconcilesRefundsIncludingAmountAuthorAndDateBoundaries() {
        List<Phieu> cacDong = CAC_BAO_CAO.loadDuLieuBaoCao(query(coSoThanhVien, khoaThanhVien), Loai.PHIEU_HOAN_TRA);
        assertEquals(List.of(hoan2, hoan1), ids(cacDong));
        assertVoucher(cacDong.get(1), "HT-", hoan1, "4321.01", "Lý do", "Hoàn phần thu QA");
        assertEquals(new BigDecimal("500.45"), cacDong.get(0).daThanhToan());
    }

    @Test
    void separatesDepartmentsAndFacilitiesAndRejectsMismatchedDepartmentEvenInFacilityQuery() {
        assertEquals(List.of(khacThu), ids(CAC_BAO_CAO.loadDuLieuBaoCao(query(coSoThanhVien, khacKhoaThanhVien), Loai.PHIEU_THU)));
        assertEquals(List.of(khacHoan), ids(CAC_BAO_CAO.loadDuLieuBaoCao(query(coSoThanhVien, khacKhoaThanhVien), Loai.PHIEU_HOAN_TRA)));
        assertEquals(List.of(benNgoaiThu), ids(CAC_BAO_CAO.loadDuLieuBaoCao(query(khacCoSoThanhVien, benNgoaiKhoaThanhVien), Loai.PHIEU_THU)));
        assertEquals(List.of(benNgoaiHoan), ids(CAC_BAO_CAO.loadDuLieuBaoCao(query(khacCoSoThanhVien, benNgoaiKhoaThanhVien), Loai.PHIEU_HOAN_TRA)));
        assertTrue(CAC_BAO_CAO.loadDuLieuBaoCao(query(coSoThanhVien, benNgoaiKhoaThanhVien), Loai.PHIEU_THU).isEmpty());
        assertTrue(CAC_BAO_CAO.loadDuLieuBaoCao(query(coSoThanhVien, benNgoaiKhoaThanhVien), Loai.PHIEU_HOAN_TRA).isEmpty());
        assertEquals(Set.of(thu1, thu2, khacThu), Set.copyOf(ids(CAC_BAO_CAO.loadDuLieuBaoCao(query(coSoThanhVien, null), Loai.PHIEU_THU))));
        assertEquals(Set.of(hoan1, hoan2, khacHoan), Set.copyOf(ids(CAC_BAO_CAO.loadDuLieuBaoCao(query(coSoThanhVien, null), Loai.PHIEU_HOAN_TRA))));
    }

    @Test
    void authorizedAdminSeesAndCanPrintOnlyVouchersOfTheSelectedDepartmentAndFacility() {
        var dauTien = actor(1, "ADMIN", coSoThanhVien, khoaThanhVien);
        var thuHai = actor(1, "ADMIN", coSoThanhVien, khacKhoaThanhVien);
        var benNgoai = actor(1, "ADMIN", khacCoSoThanhVien, benNgoaiKhoaThanhVien);
        assertAuthorizedScope(dauTien, List.of(thu2, thu1), List.of(hoan2, hoan1));
        assertAuthorizedScope(thuHai, List.of(khacThu), List.of(khacHoan));
        assertAuthorizedScope(benNgoai, List.of(benNgoaiThu), List.of(benNgoaiHoan));
    }

    @Test
    void viewOnlyGrantDeniesPrintAndExport() {
        var boDoc = actor(2, "DOCTOR", coSoThanhVien, khoaThanhVien);
        var cacBaoCao = service(boDoc);
        assertEquals(List.of(thu2, thu1), ids(cacBaoCao.xem(boDoc, TU_THANH_VIEN, DEN, Loai.PHIEU_THU)));
        assertEquals(List.of(hoan2, hoan1), ids(cacBaoCao.xem(boDoc, TU_THANH_VIEN, DEN, Loai.PHIEU_HOAN_TRA)));
        assertTrue(assertThrows(SecurityException.class, () -> cacBaoCao.checkIn(boDoc))
                .getMessage().contains("quyền in"));
        assertTrue(assertThrows(SecurityException.class, () -> cacBaoCao.checkXuat(boDoc))
                .getMessage().contains("quyền xuất"));
    }

    @Test
    void deniesViewAndPrintForMismatchedSessionOrUnassignedWorkScope() {
        var phien = actor(2, "DOCTOR", coSoThanhVien, khoaThanhVien);
        var daDoiKhoa = new PhanQuyenNguCanh(2, 2, "DOCTOR", coSoThanhVien, khacKhoaThanhVien, phien.idPhien());
        var daDoiCoSo = new PhanQuyenNguCanh(2, 2, "DOCTOR", khacCoSoThanhVien, benNgoaiKhoaThanhVien, phien.idPhien());
        assertUnauthorized(service(phien), daDoiKhoa);
        assertUnauthorized(service(phien), daDoiCoSo);
        assertUnauthorized(service(phien), actor(2, "DOCTOR", coSoThanhVien, khoaThanhVien));
        assertUnauthorized(service(daDoiKhoa), daDoiKhoa);
        assertUnauthorized(service(daDoiCoSo), daDoiCoSo);
    }

    @Test
    void losingViewGrantAlsoDeniesPrintEvenWhenPrintIsGranted() throws SQLException {
        var quanTri = actor(1, "ADMIN", coSoThanhVien, khoaThanhVien);
        var cacBaoCao = service(quanTri);
        assertDoesNotThrow(() -> cacBaoCao.checkIn(quanTri));
        try (Connection c = SqlConnection.getConnection()) {
            execute(c, """
                    UPDATE MaTranPhanQuyen SET duocPhep=0
                    WHERE maVaiTro=1 AND phanHe='BAO_CAO' AND hanhDong='XEM' AND isDeleted=0
                    """);
            try {
                assertUnauthorized(cacBaoCao, quanTri);
            } finally {
                execute(c, """
                        UPDATE MaTranPhanQuyen SET duocPhep=1
                        WHERE maVaiTro=1 AND phanHe='BAO_CAO' AND hanhDong='XEM' AND isDeleted=0
                        """);
            }
        }
    }

    private static void assertAuthorizedScope(PhanQuyenNguCanh actor, List<Integer> receipts, List<Integer> refunds) {
        var cacBaoCao = service(actor);
        assertEquals(receipts, ids(cacBaoCao.xem(actor, TU_THANH_VIEN, DEN, Loai.PHIEU_THU)));
        assertEquals(refunds, ids(cacBaoCao.xem(actor, TU_THANH_VIEN, DEN, Loai.PHIEU_HOAN_TRA)));
        assertDoesNotThrow(() -> cacBaoCao.checkIn(actor));
    }

    private static void assertUnauthorized(BaoCaoPhieuTaiChinhDichVu reports, PhanQuyenNguCanh actor) {
        assertThrows(SecurityException.class, () -> reports.xem(actor, TU_THANH_VIEN, DEN, Loai.PHIEU_THU));
        assertThrows(SecurityException.class, () -> reports.xem(actor, TU_THANH_VIEN, DEN, Loai.PHIEU_HOAN_TRA));
        assertThrows(SecurityException.class, () -> reports.checkIn(actor));
    }

    private static BaoCaoPhieuTaiChinhDichVu service(PhanQuyenNguCanh actor) {
        var phien = new ActiveSession(actor.idPhien(), actor.idNhanVien(), actor.idVaiTro(),
                actor.maVaiTro(), actor.idCoSo(), actor.idKhoa(), true, true, true);
        var nguonKetNoi = new JdbcConnectionProvider(new JdbcGiaoDichQuanLy());
        var truyCap = new PhanQuyenDichVu(
                id -> id.equals(phien.idPhien()) ? Optional.of(phien) : Optional.empty(),
                new NhanVienRepository(nguonKetNoi), new HeThongRepository(nguonKetNoi));
        return new BaoCaoPhieuTaiChinhDichVu(CAC_BAO_CAO, truyCap::evaluate);
    }

    private static PhanQuyenNguCanh actor(int id, String role, int facility, int department) {
        return new PhanQuyenNguCanh(id, id, role, facility, department, UUID.randomUUID());
    }

    private static void assign(Connection c, int employee, int facility, int... departments) throws SQLException {
        execute(c, "INSERT PhanQuyenCoSo (maNhanVien, maCoSo) VALUES (?, ?)", employee, facility);
        for (int khoa : departments) {
            execute(c, "INSERT NhanVienKhoa (maNhanVien, maKhoa) VALUES (?, ?)", employee, khoa);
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
                () -> assertEquals(prefix + id, row.ma()),
                () -> assertEquals(luotKhamThanhVien, row.idLuotKham()),
                () -> assertEquals(NHAN + "-I", row.chiTiet().get("Số hóa đơn")),
                () -> assertEquals(NHAN + "-P", row.maBenhNhan()),
                () -> assertEquals("Khoa A1", row.khoa()),
                () -> assertEquals("CHUYEN_KHOAN", row.trangThai()),
                () -> assertFalse(row.nguoiTao().isBlank()),
                () -> assertEquals(TU_THANH_VIEN, row.ngay()),
                () -> assertEquals(new BigDecimal("250000.00"), row.soTien()),
                () -> assertEquals(new BigDecimal(amount), row.daThanhToan()),
                () -> assertEquals(detail, row.chiTiet().get(label)));
    }

    private static TruyVan query(int facility, Integer department) {
        return new TruyVan(TU_THANH_VIEN, DEN, facility, department);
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
                """, NHAN + suffix);
    }

    private static int visit(Connection c, int facility, int department) throws SQLException {
        return insert(c, """
                INSERT LuotKham (maBenhNhan, maCoSo, maKhoa) OUTPUT INSERTED.id VALUES (?, ?, ?)
                """, benhNhanThanhVien, facility, department);
    }

    private static int invoice(Connection c, int visit, int patient, int facility, String suffix, boolean deleted)
            throws SQLException {
        return insert(c, """
                INSERT HoaDon (soHoaDon, maLuotKham, maBenhNhan, maCoSo, tongTien, isDeleted)
                OUTPUT INSERTED.id VALUES (?, ?, ?, ?, 250000, ?)
                """, NHAN + suffix, visit, patient, facility, deleted);
    }

    private static void seedPair(Connection c, int invoice) throws SQLException {
        voucher(c, Loai.PHIEU_THU, invoice, TU_THANH_VIEN, "1.00", false);
        voucher(c, Loai.PHIEU_HOAN_TRA, invoice, TU_THANH_VIEN, "1.00", false);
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
            try (var ketQuaTruyVan = stmt.executeQuery()) {
                assertTrue(ketQuaTruyVan.next());
                return ketQuaTruyVan.getInt(1);
            }
        }
    }
}

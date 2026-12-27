package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import vn.clinicmanagement.infrastructure.persistence.dicu.CoSoDuLieuDiCuChay;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;

import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.ChiDinhDichVuRepository;

import vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonHangDoiRepository;

import vn.clinicmanagement.infrastructure.persistence.benhnhan.BenhNhanRepository;

import vn.clinicmanagement.infrastructure.persistence.benhnhan.BenhNhanCoSoRepository;

import vn.clinicmanagement.infrastructure.persistence.benhnhan.BaoHiemRepository;

import vn.clinicmanagement.infrastructure.persistence.coso.PhongKhamRepository;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.reception.get.GetTiepDonHangDoiHandler;
import vn.clinicmanagement.application.reception.get.GetTiepDonHangDoiQuery;
import vn.clinicmanagement.application.reception.search.BenhNhanSearchMatHang;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanCommand;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanHandler;
import vn.clinicmanagement.application.reception.register.DangKyBienNhan;
import vn.clinicmanagement.application.reception.search.SearchBenhNhanHandler;
import vn.clinicmanagement.application.reception.search.SearchBenhNhanQuery;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.domain.common.enums.GioiTinh;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.LoaiBaoHiem;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.UUID;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KiemToanSQLMayChuLuuTruTest {

    private static final Pattern TEN_CSDL_MAU = Pattern.compile("clinic_test_[A-Za-z0-9_]+");
    private static final Pattern CSDL_TUY_CHON_MAU =
            Pattern.compile("(?i);\\s*(?:databaseName|database)\\s*=[^;]*");
    private static final Pattern NHUNG_THONG_TIN_XAC_THUC_MAU =
            Pattern.compile("(?i);\\s*(?:user|username|" + "pass" + "word)\\s*=");
    private static final String TAM_TU_CHOI_KICH_HOAT = "TR_NhatKyHeThong_RejectSyntheticPatientCreated";

    @Test
    void verifiesV6AppendOnlyAndRollsBackSyntheticReceptionRegistrationWhenPatientCreatedAuditInsertIsRejected()
            throws Exception {
        Assumptions.assumeTrue(
                isOptInEnabled(),
                "Set clinic.sqlserver.audit.enabled=true or clinic.test.sqlserver=true to opt in"
        );

        String tenCsdl = resolveDatabaseName();
        Assumptions.assumeTrue(
                tenCsdl != null && TEN_CSDL_MAU.matcher(tenCsdl).matches(),
                "Set clinic.sqlserver.test.database or clinic.test.sqlserver.databaseName to a clinic_test_* database"
        );

        configureSyntheticDatabase(tenCsdl);

        try (Connection ketNoi = SqlConnection.getConnection()) {
            assertEquals(
                    tenCsdl,
                    queryString(ketNoi, "SELECT DB_NAME()"),
                    "The SQL Server connection must select only the explicitly named clinic_test_* database"
            );
        } catch (SQLException exception) {
            throw new AssertionError(
                    "Could not inspect the selected SQL Server test database; connection details were suppressed"
            );
        }

        if (!runMigrationsWithoutConsoleOutput()) {
            throw new AssertionError("DatabaseMigrationRunner reported a migration failure");
        }

        try (Connection ketNoi = SqlConnection.getConnection()) {
            assertMigrationAndAppendOnlyBehavior(ketNoi);
        } catch (SQLException exception) {
            throw new AssertionError(
                    "Could not verify V6 append-only migration behavior; connection details were suppressed"
            );
        }

        String daTaoHauTo = Long.toString(ThreadLocalRandom.current().nextLong(10_000_000L, 100_000_000L));
        String tongHopCccd = "0000" + daTaoHauTo;
        String tongHopSoDienThoai = "09" + daTaoHauTo;
        String soTongHopThe = "SYNTH" + daTaoHauTo;
        LocalDate homNay = LocalDate.now();

        ReceptionServices cacDichVu = ReceptionServices.create();
        PhongKham phong = cacDichVu.rooms().getPhongDangHoatDong().stream().findFirst()
                .orElseThrow(() -> new AssertionError("No active seeded clinic room is available"));
        int maDichVu;
        try (Connection ketNoi = SqlConnection.getConnection()) {
            maDichVu = queryInt(ketNoi, """
                    SELECT MIN(id) FROM dbo.DanhMucDichVu
                    WHERE loaiDichVu IN ('KHAM','KHAM_BENH') AND hoatDong=1 AND isDeleted=0
                    """);
        }
        assertTrue(maDichVu > 0, "A seeded consultation service is required");
        AuthorizationFixture nguoiThucHien = resolveSyntheticActor(phong);
        PhanQuyenNguCanh phanQuyenNguCanh = nguoiThucHien.authorizationContext();
        KiemToanTacNhanNguCanh nguoiThucHienNguCanh = nguoiThucHien.auditActorContext();
        cacDichVu.authorizationContext().set(nguoiThucHien);

        assertTrue(
                cacDichVu.authorization().evaluate(new PhanQuyenYeuCau(
                        phanQuyenNguCanh, "BENH_NHAN", HanhDongQuyen.TAO,
                        nguoiThucHienNguCanh.idCoSo(), nguoiThucHienNguCanh.idKhoa())).duocPhep(),
                "Synthetic reception actor must be allowed by persisted HeThongRepository grants before trigger installation"
        );

        BenhNhan benhNhan = new BenhNhan();
        benhNhan.setHo("Synthetic");
        benhNhan.setTen("AuditRollback" + daTaoHauTo);
        benhNhan.setNgaySinh(LocalDate.of(1990, 1, 2));
        benhNhan.setGioiTinh(GioiTinh.M);
        benhNhan.setDienThoai(tongHopSoDienThoai);
        benhNhan.setSoCCCD(tongHopCccd);
        benhNhan.setDiaChi("Synthetic audit rollback address");
        benhNhan.setCreatedBy(nguoiThucHienNguCanh.idNhanVien());

        BaoHiem baoHiem = new BaoHiem();
        baoHiem.setLoaiBaoHiem(LoaiBaoHiem.BHYT);
        baoHiem.setSoBaoHiem(soTongHopThe);
        baoHiem.setNgayBatDau(homNay.minusDays(1));
        baoHiem.setNgayHetHan(homNay.plusYears(1));
        baoHiem.setMucHuong(80);
        baoHiem.setCreatedBy(nguoiThucHienNguCanh.idNhanVien());

        Integer daTaoMaBenhNhanTruocHoanTac;
        boolean kichHoatDaCai = false;
        try {
            installTemporaryPatientCreatedRejectTrigger(nguoiThucHienNguCanh.maTuongQuan());
            kichHoatDaCai = true;

            KetQua<DangKyBienNhan> ketQuaDangKy = cacDichVu.registerPatient().handle(
                    new RegisterBenhNhanCommand(
                            benhNhan,
                            baoHiem,
                            phong.getId(),
                            maDichVu,
                            "WALK_IN",
                            "Synthetic audit rollback test",
                            DoiTuongKham.BHYT,
                            false,
                            nguoiThucHienNguCanh.idNhanVien(),
                            phanQuyenNguCanh,
                            nguoiThucHienNguCanh
                    )
            );

            assertTrue(
                    ketQuaDangKy.isFailure(),
                    "Reception registration must fail when PATIENT_CREATED audit insert is rejected"
            );
            assertEquals(
                    "PATIENT_REGISTRATION_FAILED",
                    ketQuaDangKy.getError().orElseThrow().ma(),
                    "Rejected audit insert must surface the safe registration failure code"
            );
            String thongBaoLoi = ketQuaDangKy.getError().orElseThrow().thongDiep();
            assertFalse(thongBaoLoi.contains(tongHopCccd), "Failure message must not expose CCCD");
            assertFalse(thongBaoLoi.contains(soTongHopThe), "Failure message must not expose BHYT");
            assertFalse(
                    thongBaoLoi.contains("Synthetic audit rollback test"),
                    "Failure message must not expose free-text reason"
            );

            daTaoMaBenhNhanTruocHoanTac = benhNhan.getId();
            assertNotNull(
                    daTaoMaBenhNhanTruocHoanTac,
                    "Patient insert must assign a synthetic ID before the PATIENT_CREATED audit insert is rejected"
            );
            assertTrue(
                    daTaoMaBenhNhanTruocHoanTac > 0,
                    "Generated patient ID prior to transaction rollback must be positive"
            );

            try (Connection ketNoi = SqlConnection.getConnection()) {
                assertEquals(
                        0,
                        queryCountByIntOrString(
                                ketNoi,
                                "SELECT COUNT(*) FROM BenhNhan WHERE id = ? OR soCCCD = ?",
                                daTaoMaBenhNhanTruocHoanTac,
                                tongHopCccd
                        ),
                        "Patient row must be rolled back when PATIENT_CREATED audit insert fails"
                );
                assertEquals(
                        0,
                        queryCountByIntOrString(
                                ketNoi,
                                "SELECT COUNT(*) FROM BaoHiem WHERE maBenhNhan = ? OR soBaoHiem = ?",
                                daTaoMaBenhNhanTruocHoanTac,
                                soTongHopThe
                        ),
                        "Insurance row must remain absent when PATIENT_CREATED audit insert fails"
                );
                assertEquals(
                        0,
                        queryCountByInt(
                                ketNoi,
                                "SELECT COUNT(*) FROM LuotKham WHERE maBenhNhan = ?",
                                daTaoMaBenhNhanTruocHoanTac
                        ),
                        "Visit row must remain absent when PATIENT_CREATED audit insert fails"
                );
                assertEquals(
                        0,
                        queryCountByString(
                                ketNoi,
                                "SELECT COUNT(*) FROM NhatKyHeThong WHERE correlationId = ?",
                                nguoiThucHienNguCanh.maTuongQuan().toString()
                        ),
                        "Rejected PATIENT_CREATED audit row must not persist"
                );
            }

            List<BenhNhanSearchMatHang> matches = cacDichVu.searchPatients()
                    .handle(new SearchBenhNhanQuery(tongHopCccd, phanQuyenNguCanh, nguoiThucHienNguCanh))
                    .valueOrThrow();
            assertTrue(matches.isEmpty(), "Rolled-back synthetic patient must not appear in reception search");

            List<TiepDonHangDoiMatHang> hangDoi = cacDichVu.getQueue()
                    .handle(new GetTiepDonHangDoiQuery(homNay, phanQuyenNguCanh, nguoiThucHienNguCanh))
                    .valueOrThrow()
                    .hangDoi();
            assertFalse(
                    hangDoi.stream().anyMatch(item -> item.idBenhNhan() == daTaoMaBenhNhanTruocHoanTac),
                    "Rolled-back synthetic registration must not appear in the reception queue"
            );
            try (Connection ketNoi = SqlConnection.getConnection()) {
                assertEquals(1, querySuccessfulAuditCount(ketNoi, "PATIENT_SEARCH", nguoiThucHienNguCanh.maTuongQuan()),
                        "Protected patient search must persist its successful read audit");
                assertEquals(1, querySuccessfulAuditCount(ketNoi, "PATIENT_VIEW", nguoiThucHienNguCanh.maTuongQuan()),
                        "Protected reception queue read must persist its successful read audit");
            }
        } finally {
            if (kichHoatDaCai) {
                dropTemporaryPatientCreatedRejectTrigger();
            }
        }

        try (Connection ketNoi = SqlConnection.getConnection()) {
            assertEquals(
                    0,
                    queryCountByString(
                            ketNoi,
                            "SELECT COUNT(*) FROM sys.triggers WHERE name = ?",
                            TAM_TU_CHOI_KICH_HOAT
                    ),
                    "Temporary rejecting trigger must be removed in finally"
            );
        }
    }

    private static boolean isOptInEnabled() {
        return Boolean.parseBoolean(System.getProperty("clinic.sqlserver.audit.enabled"))
                || Boolean.parseBoolean(System.getProperty("clinic.test.sqlserver"))
                || Boolean.parseBoolean(System.getProperty("clinic.sqlserver.migration.enabled"));
    }

    private static String resolveDatabaseName() {
        for (String khoa : List.of(
                "clinic.sqlserver.audit.database",
                "clinic.sqlserver.test.database",
                "clinic.test.sqlserver.databaseName")) {
            String giaTri = System.getProperty(khoa);
            if (giaTri != null && !giaTri.isBlank()) {
                return giaTri.trim();
            }
        }
        return null;
    }

    private static void configureSyntheticDatabase(String databaseName) {
        if (databaseName == null || !TEN_CSDL_MAU.matcher(databaseName).matches()) {
            throw new IllegalArgumentException(
                    "SQL Server test database must match clinic_test_[A-Za-z0-9_]+"
            );
        }
        Properties cacThuocTinh = loadLocalProperties();
        String urlCoSo = requiredProperty(cacThuocTinh, "db.url").trim();
        String tenNguoiDung = requiredProperty(cacThuocTinh, "db.username").trim();
        String giaTriThongTinXacThuc = requiredProperty(cacThuocTinh, "db." + "password");
        String urlDaChon = selectDatabase(urlCoSo, databaseName);

        SqlConnection.setConnectionString("");
        SqlConnection.configure(urlDaChon, tenNguoiDung, giaTriThongTinXacThuc);
    }

    private static Properties loadLocalProperties() {
        Properties cacThuocTinh = new Properties();
        String url = System.getenv("DB_URL");
        if (url != null && !url.isBlank()) {
            cacThuocTinh.setProperty("db.url", url);
            cacThuocTinh.setProperty("db.username", System.getenv().getOrDefault("DB_USERNAME", ""));
            cacThuocTinh.setProperty("db.password", System.getenv().getOrDefault("DB_PASSWORD", ""));
            return cacThuocTinh;
        }
        try (InputStream duongDanLopDauVao = KiemToanSQLMayChuLuuTruTest.class.getClassLoader()
                .getResourceAsStream("db.properties")) {
            if (duongDanLopDauVao != null) {
                cacThuocTinh.load(duongDanLopDauVao);
                return cacThuocTinh;
            }
        } catch (IOException exception) {
            throw new AssertionError(
                    "Could not load the ignored local SQL Server configuration after opt-in"
            );
        }

        for (Path ungVien : List.of(
                Path.of("src", "main", "resources", "db.properties"),
                Path.of("clinic-infrastructure", "src", "main", "resources", "db.properties"))) {
            if (Files.isRegularFile(ungVien)) {
                try (InputStream tepDauVao = Files.newInputStream(ungVien)) {
                    cacThuocTinh.load(tepDauVao);
                    return cacThuocTinh;
                } catch (IOException exception) {
                    throw new AssertionError(
                            "Could not load the ignored local SQL Server configuration after opt-in"
                    );
                }
            }
        }
        throw new AssertionError(
                "Could not load the ignored local SQL Server configuration after opt-in"
        );
    }

    private static String requiredProperty(Properties properties, String name) {
        String giaTri = properties.getProperty(name);
        if (giaTri == null || giaTri.isBlank()) {
            throw new IllegalStateException("The ignored local SQL Server configuration is incomplete");
        }
        return giaTri;
    }

    private static String selectDatabase(String baseUrl, String databaseName) {
        if (!baseUrl.toLowerCase(Locale.ROOT).startsWith("jdbc:sqlserver:")
                || NHUNG_THONG_TIN_XAC_THUC_MAU.matcher(baseUrl).find()) {
            throw new IllegalArgumentException(
                    "db.url must be a SQL Server URL without embedded credentials"
            );
        }
        String urlMayChu = CSDL_TUY_CHON_MAU.matcher(baseUrl).replaceAll("")
                .replaceFirst(";+$", "");
        return urlMayChu + ";databaseName=" + databaseName;
    }

    private static boolean runMigrationsWithoutConsoleOutput() {
        PrintStream dauRaGoc = System.out;
        PrintStream banGocLoi = System.err;
        try (PrintStream biBoQua = new PrintStream(OutputStream.nullOutputStream(), true, StandardCharsets.UTF_8)) {
            System.setOut(biBoQua);
            System.setErr(biBoQua);
            try {
                return CoSoDuLieuDiCuChay.runMigrations();
            } finally {
                System.setOut(dauRaGoc);
                System.setErr(banGocLoi);
            }
        }
    }

    private static void assertMigrationAndAppendOnlyBehavior(Connection connection) throws SQLException {
        List<String> batBuocCacDiCu = List.of(
                        "V1__Initial_Clinic_Schema.sql",
                        "V2__Seed_Initial_Data.sql",
                        "V3__Repair_Demo_Account_Passwords.sql",
                        "V4__Enforce_Active_Patient_CCCD_Uniqueness.sql",
                        "V5__Seed_Session_Timeout_Parameters.sql",
                        "V6__Enhance_Audit_Tables_Append_Only.sql",
                        "V7__Harden_Permission_Matrix_Defaults.sql",
                        "V8__Seed_Approved_Permission_Grants.sql",
                        "V9__Enforce_Active_Patient_Facility_Uniqueness.sql"
                );
        assertTrue(queryMigrationRecords(connection).containsAll(batBuocCacDiCu),
                "All V1-V9 migrations must be recorded as successful");
        assertEquals(
                0,
                queryInt(connection,
                        "SELECT COUNT(*) FROM MaTranPhanQuyen WHERE isDeleted = 0 AND duocPhep = 1 "
                                + "AND (phamViDuLieu IS NULL OR phamViDuLieu <> 'KHOA_PHONG')"),
                "V8 grants must be scoped to KHOA_PHONG"
        );
        assertEquals(
                0,
                queryInt(connection,
                        "SELECT COUNT(*) FROM MaTranPhanQuyen m JOIN VaiTro v ON v.id=m.maVaiTro "
                                + "WHERE m.isDeleted=0 AND m.duocPhep=1 "
                                + "AND ((m.phanHe IN ('KIEM_TOAN', 'HE_THONG') AND m.hanhDong='DOC_NHAT_KY_KIEM_TOAN' "
                                + "AND NOT (m.phanHe='HE_THONG' AND v.tenVaiTro='ADMIN')) "
                                + "OR (m.phanHe IN ('CAN_LAM_SANG', 'DON_THUOC') AND m.hanhDong='DUYET' AND v.tenVaiTro<>'ADMIN'))"),
                "Later ADMIN grants must not enable audit-read or approval for other roles"
        );
        assertEquals(
                2,
                queryInt(connection,
                        "SELECT COUNT(*) FROM sys.default_constraints dc "
                                + "JOIN sys.columns c ON c.object_id = dc.parent_object_id "
                                + "AND c.column_id = dc.parent_column_id "
                                + "WHERE dc.parent_object_id = OBJECT_ID('dbo.MaTranPhanQuyen') "
                                + "AND ((c.name = 'phamViDuLieu' AND dc.definition LIKE '%KHOA_PHONG%') "
                                + "OR (c.name = 'duocPhep' AND dc.definition LIKE '%0%'))"),
                "V7 must set KHOA_PHONG and false persistence defaults"
        );
        assertEquals(
                1,
                queryInt(connection,
                        "SELECT COUNT(*) FROM sys.check_constraints "
                                + "WHERE parent_object_id = OBJECT_ID('dbo.MaTranPhanQuyen') "
                                + "AND name = 'CK_MaTranPhanQuyen_ActiveAllowScope' "
                                + "AND is_disabled = 0 AND is_not_trusted = 0"),
                "V7 must enforce active ALLOW scope at the database boundary"
        );
        assertEquals(
                1,
                queryInt(connection,
                        "SELECT COUNT(*) FROM sys.indexes "
                                + "WHERE object_id = OBJECT_ID('dbo.MaTranPhanQuyen') "
                                + "AND name = 'UX_MaTranPhanQuyen_Active_Role_Module_Action' "
                                + "AND is_unique = 1 AND has_filter = 1"),
                "V7 must prevent duplicate active role/module/action rows"
        );
        assertEquals(
                22,
                queryInt(
                        connection,
                        "SELECT COUNT(*) FROM sys.columns c "
                                + "JOIN sys.tables t ON t.object_id = c.object_id "
                                + "WHERE t.name IN ('NhatKyHeThong', 'NhatKyHoSoBenhAn') "
                                + "AND c.name IN ('maVaiTro', 'maVaiTroCode', 'maCoSo', 'maKhoa', "
                                + "'loaiDoiTuong', 'maDoiTuong', 'ketQua', 'maLyDo', 'workstationId', "
                                + "'correlationId', 'occurredAtUtc')"
                ),
                "V6 must add metadata columns to both audit tables"
        );
        assertEquals(
                2,
                queryInt(
                        connection,
                        "SELECT COUNT(*) FROM sys.triggers tr "
                                + "JOIN sys.tables t ON t.object_id = tr.parent_id "
                                + "WHERE t.name IN ('NhatKyHeThong', 'NhatKyHoSoBenhAn') "
                                + "AND tr.name IN ('TR_NhatKyHeThong_AppendOnly', "
                                + "'TR_NhatKyHoSoBenhAn_AppendOnly') AND tr.is_disabled = 0"
                ),
                "V6 must enable append-only triggers on both audit tables"
        );
        assertEquals(
                4,
                queryInt(
                        connection,
                        "SELECT COUNT(*) FROM sys.trigger_events e "
                                + "JOIN sys.triggers tr ON tr.object_id = e.object_id "
                                + "WHERE tr.name IN ('TR_NhatKyHeThong_AppendOnly', "
                                + "'TR_NhatKyHoSoBenhAn_AppendOnly') "
                                + "AND e.type_desc IN ('UPDATE', 'DELETE')"
                ),
                "Each append-only trigger must reject both UPDATE and DELETE"
        );

        int maKiemToan;
        try (Statement cauLenh = connection.createStatement();
             ResultSet ketQuaTruyVan = cauLenh.executeQuery(
                     "INSERT INTO NhatKyHeThong (maNhanVien, hanhDong, chiTiet) "
                             + "OUTPUT INSERTED.id VALUES (NULL, 'SYNTHETIC_APPEND_ONLY_TEST', 'synthetic payload')")) {
            if (!ketQuaTruyVan.next()) {
                throw new SQLException("Synthetic audit insert returned no identity");
            }
            maKiemToan = ketQuaTruyVan.getInt(1);
        }

        try (Statement cauLenh = connection.createStatement()) {
            assertThrows(
                    SQLException.class,
                    () -> cauLenh.executeUpdate(
                            "UPDATE NhatKyHeThong SET chiTiet = 'tampered synthetic payload' WHERE id = " + maKiemToan
                    )
            );
            assertThrows(
                    SQLException.class,
                    () -> cauLenh.executeUpdate(
                            "UPDATE NhatKyHeThong SET isDeleted = 1, deletedAt = SYSDATETIME() WHERE id = " + maKiemToan
                    )
            );
            assertThrows(
                    SQLException.class,
                    () -> cauLenh.executeUpdate(
                            "DELETE FROM NhatKyHeThong WHERE id = " + maKiemToan
                    )
            );
        }

        assertEquals(
                1,
                queryCountByInt(
                        connection,
                        "SELECT COUNT(*) FROM NhatKyHeThong WHERE id = ? AND chiTiet = 'synthetic payload' AND isDeleted = 0",
                        maKiemToan
                ),
                "Append-only trigger must preserve the stored synthetic audit row after rejected UPDATE and DELETE"
        );
    }

    private static AuthorizationFixture resolveSyntheticActor(PhongKham room)
            throws SQLException {
        int maCoSo2 = room.getKhoa().getCoSo().getId();
        int maKhoa2 = room.getKhoa().getId();
        try (Connection ketNoi = SqlConnection.getConnection()) {
            int maNhanVien2 = queryInt(
                    ketNoi,
                    "SELECT TOP 1 id FROM NhanVien WHERE hoatDong = 1 AND isDeleted = 0 ORDER BY id"
            );
            int maVaiTro2 = queryInt(
                    ketNoi,
                    "SELECT id FROM VaiTro WHERE isDeleted = 0 AND tenVaiTro = N'RECEPTIONIST'"
            );
            UUID maPhien = UUID.randomUUID();
            UUID maLienKet = UUID.randomUUID();
            PhanQuyenNguCanh phanQuyenNguCanh = new PhanQuyenNguCanh(
                    maNhanVien2, maVaiTro2, "RECEPTIONIST", maCoSo2, maKhoa2, maPhien);
            KiemToanTacNhanNguCanh kiemToanNguoiThucHienNguCanh = new KiemToanTacNhanNguCanh(
                    maNhanVien2, maVaiTro2, "RECEPTIONIST", maCoSo2, maKhoa2,
                    "synthetic-workstation", maLienKet);
            return new AuthorizationFixture(phanQuyenNguCanh, kiemToanNguoiThucHienNguCanh,
                    maPhien, maNhanVien2, maVaiTro2, maCoSo2, maKhoa2);
        }
    }

    private static int querySuccessfulAuditCount(Connection connection, String action, UUID correlationId)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM NhatKyHeThong WHERE hanhDong = ? AND correlationId = ? "
                + "AND ketQua = 'SUCCESS' AND isDeleted = 0";
        try (PreparedStatement cauLenh = connection.prepareStatement(sql)) {
            cauLenh.setString(1, action);
            cauLenh.setString(2, correlationId.toString());
            try (ResultSet ketQuaTruyVan = cauLenh.executeQuery()) {
                if (!ketQuaTruyVan.next()) throw new SQLException("Audit count query returned no result");
                return ketQuaTruyVan.getInt(1);
            }
        }
    }

    private static void installTemporaryPatientCreatedRejectTrigger(UUID correlationId) throws SQLException {
        String chuoiLienKet = correlationId.toString();
        try (Connection ketNoi = SqlConnection.getConnection()) {
            if (queryCountByString(
                    ketNoi,
                    "SELECT COUNT(*) FROM sys.triggers WHERE name = ?",
                    TAM_TU_CHOI_KICH_HOAT
            ) != 0) {
                throw new SQLException("Refusing to replace an existing test trigger");
            }
        }
        String sqlKichHoat = "CREATE TRIGGER dbo." + TAM_TU_CHOI_KICH_HOAT + "\n"
                + "ON dbo.NhatKyHeThong\n"
                + "AFTER INSERT\n"
                + "AS\n"
                + "BEGIN\n"
                + "    SET NOCOUNT ON;\n"
                + "    IF EXISTS (\n"
                + "        SELECT 1\n"
                + "        FROM inserted\n"
                + "        WHERE hanhDong = N'PATIENT_CREATED'\n"
                + "          AND correlationId = '" + chuoiLienKet + "'\n"
                + "    )\n"
                + "    BEGIN\n"
                + "        THROW 51001, 'Synthetic PATIENT_CREATED audit insert rejected.', 1;\n"
                + "    END;\n"
                + "END;";
        try (Connection ketNoi = SqlConnection.getConnection();
             Statement cauLenh = ketNoi.createStatement()) {
            cauLenh.execute(sqlKichHoat);
        }
    }

    private static void dropTemporaryPatientCreatedRejectTrigger() throws SQLException {
        String sqlTha = "IF OBJECT_ID(N'dbo." + TAM_TU_CHOI_KICH_HOAT + "', N'TR') IS NOT NULL "
                + "DROP TRIGGER dbo." + TAM_TU_CHOI_KICH_HOAT + ";";
        try (Connection ketNoi = SqlConnection.getConnection();
             Statement cauLenh = ketNoi.createStatement()) {
            cauLenh.execute(sqlTha);
        }
    }

    private static List<String> queryMigrationRecords(Connection connection) throws SQLException {
        List<String> kichBanCacTen = new ArrayList<>();
        try (Statement cauLenh = connection.createStatement();
             ResultSet ketQuaTruyVan = cauLenh.executeQuery(
                     "SELECT script_name FROM __schema_migrations WHERE success = 1 ORDER BY script_name"
             )) {
            while (ketQuaTruyVan.next()) {
                kichBanCacTen.add(ketQuaTruyVan.getString(1));
            }
        }
        return kichBanCacTen;
    }

    private static int queryInt(Connection connection, String sql) throws SQLException {
        try (Statement cauLenh = connection.createStatement();
             ResultSet ketQuaTruyVan = cauLenh.executeQuery(sql)) {
            if (!ketQuaTruyVan.next()) {
                throw new SQLException("Scalar int query returned no result");
            }
            return ketQuaTruyVan.getInt(1);
        }
    }

    private static String queryString(Connection connection, String sql) throws SQLException {
        try (Statement cauLenh = connection.createStatement();
             ResultSet ketQuaTruyVan = cauLenh.executeQuery(sql)) {
            if (!ketQuaTruyVan.next()) {
                throw new SQLException("Scalar string query returned no result");
            }
            return ketQuaTruyVan.getString(1);
        }
    }

    private static int queryCountByInt(Connection connection, String sql, int value) throws SQLException {
        try (PreparedStatement cauLenh = connection.prepareStatement(sql)) {
            cauLenh.setInt(1, value);
            try (ResultSet ketQuaTruyVan = cauLenh.executeQuery()) {
                if (!ketQuaTruyVan.next()) {
                    throw new SQLException("Count query returned no result");
                }
                return ketQuaTruyVan.getInt(1);
            }
        }
    }

    private static int queryCountByString(Connection connection, String sql, String value) throws SQLException {
        try (PreparedStatement cauLenh = connection.prepareStatement(sql)) {
            cauLenh.setString(1, value);
            try (ResultSet ketQuaTruyVan = cauLenh.executeQuery()) {
                if (!ketQuaTruyVan.next()) {
                    throw new SQLException("Count query returned no result");
                }
                return ketQuaTruyVan.getInt(1);
            }
        }
    }

    private static int queryCountByIntOrString(Connection connection, String sql, int id, String code)
            throws SQLException {
        try (PreparedStatement cauLenh = connection.prepareStatement(sql)) {
            cauLenh.setInt(1, id);
            cauLenh.setString(2, code);
            try (ResultSet ketQuaTruyVan = cauLenh.executeQuery()) {
                if (!ketQuaTruyVan.next()) {
                    throw new SQLException("Count query returned no result");
                }
                return ketQuaTruyVan.getInt(1);
            }
        }
    }

    private record ReceptionServices(
            PhongKhamRepository rooms,
            RegisterBenhNhanHandler registerPatient,
            SearchBenhNhanHandler searchPatients,
            GetTiepDonHangDoiHandler getQueue,
            AtomicReference<AuthorizationFixture> authorizationContext,
            PhanQuyenDichVu authorization) {

        private static ReceptionServices create() {
            JdbcGiaoDichQuanLy quanLyGiaoDich = new JdbcGiaoDichQuanLy();
            JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
            BenhNhanRepository cacBenhNhan = new BenhNhanRepository(nguonKetNoi);
            BenhNhanCoSoRepository benhNhanCacCoSo = new BenhNhanCoSoRepository(nguonKetNoi);
            BaoHiemRepository baoHiem = new BaoHiemRepository(nguonKetNoi);
            PhongKhamRepository cacPhong = new PhongKhamRepository(nguonKetNoi);
            TiepDonHangDoiRepository hangDoi = new TiepDonHangDoiRepository(nguonKetNoi);
            KiemToanWriteRepository congKiemToan = new KiemToanWriteRepository(
                    nguonKetNoi, SqlConnection::getConnection);
            AtomicReference<AuthorizationFixture> phanQuyenNguCanh = new AtomicReference<>();
            ITraCuuPhienHoatDong hoatDongCacPhien = sessionId -> {
                AuthorizationFixture duLieuKiemThu = phanQuyenNguCanh.get();
                if (duLieuKiemThu == null || !sessionId.equals(duLieuKiemThu.sessionId())) return Optional.empty();
                PhanQuyenNguCanh nguCanh = duLieuKiemThu.authorizationContext();
                return Optional.of(new ITraCuuPhienHoatDong.ActiveSession(sessionId, nguCanh.idNhanVien(),
                        nguCanh.idVaiTro(), nguCanh.maVaiTro(), nguCanh.idCoSo(), nguCanh.idKhoa(),
                        true, true, true));
            };
            INhanVienRepository tongHopCacNhanVien = syntheticEmployeeRepository(phanQuyenNguCanh);
            PhanQuyenDichVu phanQuyen = new PhanQuyenDichVu(hoatDongCacPhien,
                    tongHopCacNhanVien,
                    new HeThongRepository(nguonKetNoi));
            return new ReceptionServices(
                    cacPhong,
                    new RegisterBenhNhanHandler(cacBenhNhan, benhNhanCacCoSo, baoHiem, cacPhong, hangDoi, quanLyGiaoDich,
                            congKiemToan, phanQuyen, new ChiDinhDichVuRepository(nguonKetNoi)),
                    new SearchBenhNhanHandler(cacBenhNhan, baoHiem, phanQuyen, congKiemToan),
                    new GetTiepDonHangDoiHandler(hangDoi, phanQuyen, congKiemToan),
                    phanQuyenNguCanh,
                    phanQuyen
            );
        }
    }

    private static INhanVienRepository syntheticEmployeeRepository(
            AtomicReference<AuthorizationFixture> authorizationContext) {
        return (INhanVienRepository) Proxy.newProxyInstance(
                INhanVienRepository.class.getClassLoader(), new Class<?>[]{INhanVienRepository.class},
                (proxy, method, arguments) -> {
                    AuthorizationFixture duLieuKiemThu = authorizationContext.get();
                    return switch (method.getName()) {
                        case "findTheoId" -> duLieuKiemThu != null && (int) arguments[0] == duLieuKiemThu.employeeId()
                                ? Optional.of(syntheticEmployee(duLieuKiemThu.employeeId())) : Optional.empty();
                        case "getVaiTroDaPhanCong" -> {
                            requireFixture(duLieuKiemThu, (int) arguments[0]);
                            VaiTro vaiTro = new VaiTro();
                            vaiTro.setId(duLieuKiemThu.roleId());
                            vaiTro.setTenVaiTro("RECEPTIONIST");
                            yield List.of(vaiTro);
                        }
                        case "getPhamViLamViecDaPhanCong" -> {
                            requireFixture(duLieuKiemThu, (int) arguments[0]);
                            yield List.of(new NhanVienWorkPhamVi(duLieuKiemThu.facilityId(), "Synthetic facility",
                                    duLieuKiemThu.departmentId(), "Synthetic department"));
                        }
                        case "toString" -> "SyntheticAuthorizationEmployeeRepository";
                        default -> throw new UnsupportedOperationException(
                                "Only synthetic authorization fixture reads are supported");
                    };
                });
    }

    private static void requireFixture(AuthorizationFixture fixture, int employeeId) {
        if (fixture == null || employeeId != fixture.employeeId()) {
            throw new IllegalStateException("Synthetic employee fixture was not initialized");
        }
    }

    private static NhanVien syntheticEmployee(int employeeId) {
        NhanVien nhanVien = new NhanVien();
        nhanVien.setId(employeeId);
        return nhanVien;
    }

    private record AuthorizationFixture(PhanQuyenNguCanh authorizationContext,
                                        KiemToanTacNhanNguCanh auditActorContext,
                                        UUID sessionId,
                                        int employeeId,
                                        int roleId,
                                        int facilityId,
                                        int departmentId) { }
}

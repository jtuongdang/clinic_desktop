package vn.clinicmanagement.desktop.modules.reception;

import vn.clinicmanagement.application.reception.search.SearchBenhNhanQuery;
import vn.clinicmanagement.desktop.modules.reception.TiepDonSQLMayChuLuuTruTest.SyntheticActor;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongQuery;
import vn.clinicmanagement.application.reception.get.GetTiepDonHangDoiQuery;
import vn.clinicmanagement.application.reception.search.BenhNhanSearchMatHang;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanCommand;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.domain.common.enums.GioiTinh;
import vn.clinicmanagement.domain.common.enums.LoaiBaoHiem;
import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.dicu.CoSoDuLieuDiCuChay;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TiepDonSQLMayChuProcessKhoiDongLaiTest {
    private static final String TUY_CHON_IN_THUOC_TINH = "clinic.test.sqlserver";
    private static final String CSDL_THUOC_TINH = "clinic.test.sqlserver.databaseName";
    private static final Pattern HOP_LE_TEN_CSDL =
            Pattern.compile("(?:clinic_orchestrator_review_|clinic_test_)[A-Za-z0-9_]+");
    private static final Pattern TEN_CSDL_THAM_SO = Pattern.compile("(?i)(databaseName\\s*=)[^;]*");
    private static final Pattern URL_THONG_TIN_XAC_THUC_THAM_SO =
            Pattern.compile("(?i);\\s*(?:user|username|password)\\s*=[^;]*");
    private static final String BIEN_MOI_TRUONG_URL = "DB_URL";
    private static final String BIEN_MOI_TRUONG_TEN_DANG_NHAP = "DB_USERNAME";
    private static final String BIEN_MOI_TRUONG_MAT_KHAU = "DB_PASSWORD";
    private static final String BIEN_MOI_TRUONG_CSDL = "CLINIC_TEST_DATABASE_NAME";
    private static final String BIEN_MOI_TRUONG_CCCD = "CLINIC_TEST_SYNTHETIC_CCCD";
    private static final String BIEN_MOI_TRUONG_MA_BENH_NHAN = "CLINIC_TEST_SYNTHETIC_PATIENT_ID";
    private static final String BIEN_MOI_TRUONG_MA_THE = "CLINIC_TEST_SYNTHETIC_CARD_ID";
    private static final String BIEN_MOI_TRUONG_MA_LUOT_KHAM = "CLINIC_TEST_SYNTHETIC_VISIT_ID";
    private static final String BIEN_MOI_TRUONG_PHAM_VI_NGUOI_THUC_HIEN = "CLINIC_TEST_SYNTHETIC_ACTOR_SCOPE";
    private static final String LAN_KIEM_TRA_THANH_CONG = "RECEPTION_PROBE_OK";

    @Test
    void syntheticRegistrationSurvivesASecondJvmWhenExplicitlyEnabled() throws Exception {
        Assumptions.assumeTrue(Boolean.parseBoolean(System.getProperty(TUY_CHON_IN_THUOC_TINH)),
                "SQL Server process restart test requires explicit opt-in");

        String tenCsdl = System.getProperty(CSDL_THUOC_TINH);
        assertNotNull(tenCsdl, "An explicit synthetic SQL Server database name is required");
        assertTrue(HOP_LE_TEN_CSDL.matcher(tenCsdl).matches(),
                "SQL Server target must use an approved synthetic database name");

        DatabaseCredentials thongTinXacThuc = loadCredentials(tenCsdl);
        SqlConnection.setConnectionString("");
        SqlConnection.configure(thongTinXacThuc.url(), thongTinXacThuc.username(), thongTinXacThuc.password());
        assertTrue(runMigrationsWithoutLogging(), "Database migrations did not complete");

        String daTaoHauTo = Long.toString(ThreadLocalRandom.current().nextLong(10_000_000L, 100_000_000L));
        String tongHopCccd = "0000" + daTaoHauTo;
        int maBenhNhan2 = 0;
        int maThe = 0;
        int maLuotKham = 0;
        BenhNhan daTaoBenhNhan = null;
        BaoHiem daTaoBaoHiem = null;
        SyntheticActor nguoiThucHien = TiepDonSQLMayChuLuuTruTest.createSyntheticActor("restart-" + daTaoHauTo);
        try {
            PhienVongDoiDichVu vongDoi = TiepDonSQLMayChuLuuTruTest.syntheticLifecycle(nguoiThucHien);
            PhanQuyenNguCanh phanQuyenNguCanh = vongDoi.currentAuthorizationContext().orElseThrow();
            TiepDonCompositionRoot cacDichVu = new TiepDonCompositionRoot(vongDoi);
            var phong = cacDichVu.getActiveReceptionRoomsHandler().handle(new GetHoatDongTiepDonPhongQuery(
                    phanQuyenNguCanh, vongDoi.currentAuditActorContext().orElseThrow())).valueOrThrow().stream().findFirst()
                    .orElseThrow(() -> new AssertionError("No active seeded clinic room is available"));

            BenhNhan benhNhan = new BenhNhan();
            daTaoBenhNhan = benhNhan;
            benhNhan.setHo("Synthetic");
            benhNhan.setTen("ProcessProbe" + daTaoHauTo);
            benhNhan.setNgaySinh(LocalDate.of(1990, 1, 2));
            benhNhan.setGioiTinh(GioiTinh.M);
            benhNhan.setDienThoai("09" + daTaoHauTo);
            benhNhan.setSoCCCD(tongHopCccd);
            benhNhan.setDiaChi("Synthetic process restart test");

            BaoHiem baoHiem = new BaoHiem();
            daTaoBaoHiem = baoHiem;
            baoHiem.setLoaiBaoHiem(LoaiBaoHiem.BHYT);
            baoHiem.setSoBaoHiem("SYNTH" + daTaoHauTo);
            baoHiem.setNgayBatDau(LocalDate.now().minusDays(1));
            baoHiem.setNgayHetHan(LocalDate.now().plusYears(1));
            baoHiem.setMucHuong(80);

            var ketQua = cacDichVu.registerPatientHandler().handle(new RegisterBenhNhanCommand(benhNhan, baoHiem,
                    phong.getId(), TiepDonSQLMayChuLuuTruTest.seededConsultation().getId(), "WALK_IN", "Synthetic process restart test", DoiTuongKham.BHYT, false,
                    phanQuyenNguCanh.idNhanVien(),
                    phanQuyenNguCanh, vongDoi.currentAuditActorContext().orElseThrow()));
            assertTrue(ketQua.isSuccess(), "Synthetic reception registration failed");
            var phieuThu = ketQua.valueOrThrow();
            maBenhNhan2 = phieuThu.idBenhNhan();
            maThe = baoHiem.getId();
            maLuotKham = phieuThu.idLuotKham();
            assertTrue(maBenhNhan2 > 0 && maThe > 0 && maLuotKham > 0,
                    "Registration did not return all generated identifiers");

            Process lanKiemTra = startProbe(thongTinXacThuc, tenCsdl, tongHopCccd, maBenhNhan2, maThe, maLuotKham, nguoiThucHien);
            boolean exited = lanKiemTra.waitFor(45, TimeUnit.SECONDS);
            if (!exited) {
                lanKiemTra.destroyForcibly();
                lanKiemTra.waitFor(5, TimeUnit.SECONDS);
            }
            byte[] dauRaCacByte = lanKiemTra.getInputStream().readAllBytes();
            String dauRa = new String(dauRaCacByte, StandardCharsets.UTF_8).trim();
            assertTrue(exited, "Reception process probe did not finish");
            assertEquals(0, lanKiemTra.exitValue(), "Reception process probe failed");
            assertEquals(LAN_KIEM_TRA_THANH_CONG, dauRa, "Reception process probe returned unexpected output");
        } finally {
            // Thực thể có thể đã được cấp ID trước khi bước sau thất bại; chỉ dọn các ID mới đã ghi nhận.
            if (maBenhNhan2 <= 0 && daTaoBenhNhan != null && daTaoBenhNhan.getId() != null) {
                maBenhNhan2 = daTaoBenhNhan.getId();
            }
            if (maThe <= 0 && daTaoBaoHiem != null && daTaoBaoHiem.getId() != null) {
                maThe = daTaoBaoHiem.getId();
            }
            try {
                softDeleteGeneratedRecords(maBenhNhan2, maThe, maLuotKham);
            } finally {
                TiepDonSQLMayChuLuuTruTest.softDeleteGeneratedEmployee(nguoiThucHien.employeeId());
            }
        }
    }

    private static DatabaseCredentials loadCredentials(String databaseName) throws Exception {
        Properties cacThuocTinh = new Properties();
        try (InputStream dauVao = TiepDonSQLMayChuProcessKhoiDongLaiTest.class.getClassLoader()
                .getResourceAsStream("db.properties")) {
            if (dauVao == null) {
                throw new IllegalStateException("Local classpath db.properties is required for the opt-in test");
            }
            cacThuocTinh.load(dauVao);
        }

        String configuredUrl = cacThuocTinh.getProperty("db.url");
        String tenNguoiDung = cacThuocTinh.getProperty("db.username");
        String giaTriThongTinXacThuc = cacThuocTinh.getProperty("db." + "password");
        if (configuredUrl == null || !configuredUrl.toLowerCase(Locale.ROOT).startsWith("jdbc:sqlserver:")
                || tenNguoiDung == null || tenNguoiDung.isBlank() || giaTriThongTinXacThuc == null || giaTriThongTinXacThuc.isBlank()) {
            throw new IllegalStateException("Local classpath db.properties must contain SQL Server credentials");
        }

        String url = URL_THONG_TIN_XAC_THUC_THAM_SO.matcher(configuredUrl).replaceAll("");
        Matcher boDoiChieu = TEN_CSDL_THAM_SO.matcher(url);
        String urlDich = boDoiChieu.find()
                ? boDoiChieu.replaceAll("$1" + Matcher.quoteReplacement(databaseName))
                : url + ";databaseName=" + databaseName;
        return new DatabaseCredentials(urlDich, tenNguoiDung, giaTriThongTinXacThuc);
    }

    private static boolean runMigrationsWithoutLogging() {
        PrintStream dauRaGoc = System.out;
        PrintStream banGocLoi = System.err;
        try (PrintStream dich = new PrintStream(OutputStream.nullOutputStream())) {
            System.setOut(dich);
            System.setErr(dich);
            return CoSoDuLieuDiCuChay.runMigrations();
        } finally {
            System.setOut(dauRaGoc);
            System.setErr(banGocLoi);
        }
    }

    private static Process startProbe(DatabaseCredentials credentials, String databaseName, String cccd,
                                      int patientId, int cardId, int visitId, SyntheticActor actor) throws Exception {
        String classpath = System.getProperty("surefire.test.class.path",
                System.getProperty("java.class.path"));
        String chuongTrinhJava = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        ProcessBuilder boTao = new ProcessBuilder(chuongTrinhJava, "-Djava.awt.headless=true", "-cp", classpath,
                ProcessProbe.class.getName());
        boTao.redirectErrorStream(true);
        Map<String, String> moiTruong = boTao.environment();
        moiTruong.remove("DB_CONNECTION_STRING");
        moiTruong.put(BIEN_MOI_TRUONG_URL, credentials.url());
        moiTruong.put(BIEN_MOI_TRUONG_TEN_DANG_NHAP, credentials.username());
        moiTruong.put(BIEN_MOI_TRUONG_MAT_KHAU, credentials.password());
        moiTruong.put(BIEN_MOI_TRUONG_CSDL, databaseName);
        moiTruong.put(BIEN_MOI_TRUONG_CCCD, cccd);
        moiTruong.put(BIEN_MOI_TRUONG_MA_BENH_NHAN, Integer.toString(patientId));
        moiTruong.put(BIEN_MOI_TRUONG_MA_THE, Integer.toString(cardId));
        moiTruong.put(BIEN_MOI_TRUONG_MA_LUOT_KHAM, Integer.toString(visitId));
        moiTruong.put(BIEN_MOI_TRUONG_PHAM_VI_NGUOI_THUC_HIEN, actor.employeeId() + ":" + actor.roleId()
                + ":" + actor.facilityId() + ":" + actor.departmentId());
        return boTao.start();
    }

    private static void softDeleteGeneratedRecords(int patientId, int cardId, int visitId) throws SQLException {
        if (patientId <= 0) return;
        try (Connection ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            try {
                softDeleteGeneratedRecord(ketNoi, "LuotKham", visitId, patientId);
                softDeleteGeneratedRecord(ketNoi, "BaoHiem", cardId, patientId);
                try (PreparedStatement cauLenh = ketNoi.prepareStatement(
                        "UPDATE BenhNhan SET isDeleted=1, deletedAt=SYSDATETIME(), deletedBy=NULL, version=version+1 "
                                + "WHERE id=? AND isDeleted=0")) {
                    cauLenh.setInt(1, patientId);
                    cauLenh.executeUpdate();
                }
                ketNoi.commit();
            } catch (SQLException | RuntimeException ex) {
                ketNoi.rollback();
                throw ex;
            }
        }
    }

    private static void softDeleteGeneratedRecord(Connection connection, String table, int recordId, int patientId)
            throws SQLException {
        if (recordId <= 0) return;
        String sql = "UPDATE " + table
                + " SET isDeleted=1, deletedAt=SYSDATETIME(), deletedBy=NULL, version=version+1 "
                + "WHERE id=? AND maBenhNhan=? AND isDeleted=0";
        try (PreparedStatement cauLenh = connection.prepareStatement(sql)) {
            cauLenh.setInt(1, recordId);
            cauLenh.setInt(2, patientId);
            cauLenh.executeUpdate();
        }
    }

    private record DatabaseCredentials(String url, String username, String password) {}

    /** Điểm vào được nạp bởi JVM tiến trình con riêng biệt. Chỉ phát ra một dấu kết quả cố định. */
    public static final class ProcessProbe {
        private ProcessProbe() {}

        public static void main(String[] args) {
            if (args.length != 0) {
                System.err.print("RECEPTION_PROBE_FAILED");
                System.exit(2);
            }
            PrintStream dauRaGoc = System.out;
            PrintStream banGocLoi = System.err;
            try (PrintStream dich = new PrintStream(OutputStream.nullOutputStream())) {
                System.setOut(dich);
                System.setErr(dich);
                verifyPersistedRegistration();
            } catch (Throwable ignored) {
                System.setOut(dauRaGoc);
                System.setErr(banGocLoi);
                System.err.print("RECEPTION_PROBE_FAILED");
                System.exit(1);
                return;
            } finally {
                System.setOut(dauRaGoc);
                System.setErr(banGocLoi);
            }
            System.out.print(LAN_KIEM_TRA_THANH_CONG);
        }

        private static void verifyPersistedRegistration() {
            String tenCsdl = requiredEnvironment(BIEN_MOI_TRUONG_CSDL);
            if (!HOP_LE_TEN_CSDL.matcher(tenCsdl).matches()) {
                throw new IllegalStateException();
            }
            requiredEnvironment(BIEN_MOI_TRUONG_URL);
            requiredEnvironment(BIEN_MOI_TRUONG_TEN_DANG_NHAP);
            requiredEnvironment(BIEN_MOI_TRUONG_MAT_KHAU);
            String cccd = requiredEnvironment(BIEN_MOI_TRUONG_CCCD);
            int maBenhNhan2 = Integer.parseInt(requiredEnvironment(BIEN_MOI_TRUONG_MA_BENH_NHAN));
            int maThe = Integer.parseInt(requiredEnvironment(BIEN_MOI_TRUONG_MA_THE));
            int maLuotKham = Integer.parseInt(requiredEnvironment(BIEN_MOI_TRUONG_MA_LUOT_KHAM));

            String[] phamVi = requiredEnvironment(BIEN_MOI_TRUONG_PHAM_VI_NGUOI_THUC_HIEN).split(":");
            var nguoiThucHien = new SyntheticActor(Integer.parseInt(phamVi[0]), "synthetic-reception", Integer.parseInt(phamVi[1]),
                    Integer.parseInt(phamVi[2]), "Synthetic facility", Integer.parseInt(phamVi[3]), "Synthetic department");
            PhienVongDoiDichVu vongDoi = TiepDonSQLMayChuLuuTruTest.syntheticLifecycle(nguoiThucHien);
            TiepDonCompositionRoot cacDichVu = new TiepDonCompositionRoot(vongDoi);
            List<BenhNhanSearchMatHang> matches = cacDichVu.searchPatientsHandler()
                    .handle(new vn.clinicmanagement.application.reception.search.SearchBenhNhanQuery(cccd,
                            vongDoi.currentAuthorizationContext().orElseThrow(),
                            vongDoi.currentAuditActorContext().orElseThrow())).valueOrThrow();
            assertEquals(1, matches.size());
            BenhNhanSearchMatHang ketQuaKhop = matches.get(0);
            assertEquals(maBenhNhan2, ketQuaKhop.benhNhan().getId());
            assertEquals(cccd, ketQuaKhop.benhNhan().getSoCCCD());
            assertNotNull(ketQuaKhop.baoHiemMoiNhat());
            assertEquals(maThe, ketQuaKhop.baoHiemMoiNhat().getId());
            assertEquals(LoaiBaoHiem.BHYT, ketQuaKhop.baoHiemMoiNhat().getLoaiBaoHiem());
            List<vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang> hangDoi =
                    cacDichVu.getReceptionQueueHandler()
                    .handle(new GetTiepDonHangDoiQuery(LocalDate.now(),
                            vongDoi.currentAuthorizationContext().orElseThrow(),
                            vongDoi.currentAuditActorContext().orElseThrow())).valueOrThrow().hangDoi();
            assertTrue(hangDoi.stream().anyMatch(item -> item.idLuotKham() == maLuotKham && item.idBenhNhan() == maBenhNhan2));
        }

        private static String requiredEnvironment(String name) {
            String giaTri = System.getenv(name);
            if (giaTri == null || giaTri.isBlank()) throw new IllegalStateException();
            return giaTri;
        }
    }
}

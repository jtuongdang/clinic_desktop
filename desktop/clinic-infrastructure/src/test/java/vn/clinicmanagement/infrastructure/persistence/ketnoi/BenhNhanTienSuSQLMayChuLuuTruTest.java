package vn.clinicmanagement.infrastructure.persistence.ketnoi;

import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;

import vn.clinicmanagement.infrastructure.persistence.benhnhan.TienSuBenhRepository;

import vn.clinicmanagement.infrastructure.persistence.benhnhan.BenhNhanRepository;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.patienthistory.get.GetBenhNhanTienSuHandler;
import vn.clinicmanagement.application.patienthistory.get.GetBenhNhanTienSuQuery;
import vn.clinicmanagement.application.patienthistory.BenhNhanTienSuBienNhan;
import vn.clinicmanagement.application.patienthistory.save.SaveBenhNhanTienSuCommand;
import vn.clinicmanagement.application.patienthistory.save.SaveBenhNhanTienSuHandler;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.LoaiTienSu;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.patient.TienSuBenh;
import vn.clinicmanagement.domain.repositories.IBenhNhanRepository;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BenhNhanTienSuSQLMayChuLuuTruTest {
    private static final Pattern TEN_CSDL_MAU = Pattern.compile("clinic_test_[A-Za-z0-9_]+");
    private static final Pattern CSDL_TUY_CHON_MAU =
            Pattern.compile("(?i);\\s*(?:databaseName|database)\\s*=[^;]*");
    private static final Pattern NHUNG_THONG_TIN_XAC_THUC_MAU =
            Pattern.compile("(?i);\\s*(?:user|username|password)\\s*=");

    @Test
    void persistsAndAuditsTheApprovedPatientHistoryWorkflowOnSqlServer() throws Exception {
        Assumptions.assumeTrue(
                Boolean.parseBoolean(System.getProperty("clinic.test.sqlserver"))
                        || Boolean.parseBoolean(System.getProperty("clinic.sqlserver.audit.enabled")),
                "Set clinic.test.sqlserver=true or clinic.sqlserver.audit.enabled=true to opt in"
        );

        String tenCsdl = resolveDatabaseName();
        Assumptions.assumeTrue(
                tenCsdl != null && TEN_CSDL_MAU.matcher(tenCsdl).matches(),
                "Set clinic.test.sqlserver.databaseName or clinic.sqlserver.test.database "
                        + "to an explicitly named clinic_test_* database"
        );
        configureSyntheticDatabase(tenCsdl);

        try (Connection ketNoi = SqlConnection.getConnection()) {
            if (!tenCsdl.equals(queryString(ketNoi, "SELECT DB_NAME()"))) {
                throw new AssertionError(
                        "The SQL Server connection did not select the exact configured clinic_test_* database"
                );
            }
            assertV10Ready(ketNoi);
        } catch (SQLException exception) {
            throw new AssertionError(
                    "SQL Server is unavailable. Configure an existing migrated clinic_test_* database "
                            + "through the ignored local db.properties and rerun with the SQL Server opt-in; "
                            + "connection details are suppressed."
            );
        }

        Fixture duLieuKiemThu = new Fixture();
        String tamKichHoat = "TR_PatientHistoryReject_" + UUID.randomUUID().toString().replace("-", "");
        boolean kichHoatDaCai = false;
        try {
            createFixture(duLieuKiemThu);
            Workflow workflow = createWorkflow(duLieuKiemThu);

            UUID chenLienKet = UUID.randomUUID();
            KetQua<BenhNhanTienSuBienNhan> ketQuaChen = workflow.saveHandler().handle(
                    command(duLieuKiemThu, workflow, null, null, LoaiTienSu.DI_UNG,
                            "Synthetic allergy history", chenLienKet));
            assertTrue(ketQuaChen.isSuccess(), "The scoped V10-triggered history insert should succeed");
            BenhNhanTienSuBienNhan phieuThu = ketQuaChen.valueOrThrow();
            duLieuKiemThu.lichSuCacMa.add(phieuThu.idTienSu());
            assertTrue(phieuThu.idTienSu() > 0, "The JDBC adapter should return the generated identity");
            assertEquals(0L, phieuThu.phienBan(), "A newly inserted history row starts at version zero");
            assertHistoryMetadata(duLieuKiemThu, workflow, phieuThu.idTienSu(), true);
            assertSuccessfulAudit(chenLienKet, "PATIENT_UPDATED", duLieuKiemThu, workflow);

            int maManTinhDieuKien = insertHistory(
                    duLieuKiemThu.maBenhNhanThanhVien2, duLieuKiemThu.maCoSoThanhVien, duLieuKiemThu.maKhoaThanhVien, "BENH_NEN",
                    "Synthetic chronic history", workflow.employeeId());
            duLieuKiemThu.lichSuCacMa.add(maManTinhDieuKien);
            int maPhauThuat = insertHistory(
                    duLieuKiemThu.maBenhNhanThanhVien2, duLieuKiemThu.maCoSoThanhVien, duLieuKiemThu.maKhoaThanhVien, "PHAU_THUAT",
                    "Synthetic surgery history", workflow.employeeId());
            duLieuKiemThu.lichSuCacMa.add(maPhauThuat);
            duLieuKiemThu.lichSuCacMa.add(insertHistory(
                    duLieuKiemThu.maBenhNhanThanhVien2, duLieuKiemThu.maCoSoThanhVien, duLieuKiemThu.khacMaKhoa, "BENH_NEN",
                    "Synthetic other-department history", workflow.employeeId()));
            duLieuKiemThu.lichSuCacMa.add(insertHistory(
                    duLieuKiemThu.maBenhNhanThanhVien2, duLieuKiemThu.khacMaCoSo, duLieuKiemThu.khacCoSoMaKhoa, "DI_UNG",
                    "Synthetic other-facility history", workflow.employeeId()));
            duLieuKiemThu.lichSuCacMa.add(insertHistory(
                    duLieuKiemThu.khacMaBenhNhan, duLieuKiemThu.maCoSoThanhVien, duLieuKiemThu.maKhoaThanhVien, "DI_UNG",
                    "Synthetic other-patient history", workflow.employeeId()));
            duLieuKiemThu.lichSuCacMa.add(insertHistory(
                    duLieuKiemThu.maBenhNhanThanhVien2, duLieuKiemThu.maCoSoThanhVien, duLieuKiemThu.maKhoaThanhVien, "TIEN_SU_GIA_DINH",
                    "Synthetic unsupported-category history", workflow.employeeId()));
            int maDaXoaLichSu = insertHistory(
                    duLieuKiemThu.maBenhNhanThanhVien2, duLieuKiemThu.maCoSoThanhVien, duLieuKiemThu.maKhoaThanhVien, "DI_UNG",
                    "Synthetic inactive history", workflow.employeeId());
            duLieuKiemThu.lichSuCacMa.add(maDaXoaLichSu);
            executeUpdate("UPDATE TienSuBenh SET isDeleted=1 WHERE id=?", maDaXoaLichSu);

            UUID capNhatLienKet = UUID.randomUUID();
            KetQua<BenhNhanTienSuBienNhan> ketQuaCapNhat = workflow.saveHandler().handle(
                    command(duLieuKiemThu, workflow, phieuThu.idTienSu(), phieuThu.phienBan(), LoaiTienSu.DI_UNG,
                            "Synthetic updated allergy history", capNhatLienKet));
            assertTrue(ketQuaCapNhat.isSuccess(), "The scoped history update should succeed");
            assertEquals(1L, ketQuaCapNhat.valueOrThrow().phienBan(), "The successful update increments version");
            assertHistoryMetadata(duLieuKiemThu, workflow, phieuThu.idTienSu(), false);
            assertSuccessfulAudit(capNhatLienKet, "PATIENT_UPDATED", duLieuKiemThu, workflow);

            UUID docLienKet = UUID.randomUUID();
            KetQua<List<TienSuBenh>> ketQuaDoc = workflow.getHandler().handle(new GetBenhNhanTienSuQuery(
                    duLieuKiemThu.maBenhNhanThanhVien2, workflow.authorizationContext(),
                    workflow.actor(docLienKet)));
            assertTrue(ketQuaDoc.isSuccess(), "The approved exact-scope read should succeed");
            List<TienSuBenh> cacLichSu = ketQuaDoc.valueOrThrow();
            assertEquals(
                    List.of(phieuThu.idTienSu(), maManTinhDieuKien, maPhauThuat),
                    cacLichSu.stream().map(TienSuBenh::getId).toList(),
                    "The read must include only active approved categories for the exact patient and scope"
            );
            assertTrue(cacLichSu.stream().allMatch(row ->
                            row.hasExactOwnershipScope(duLieuKiemThu.maCoSoThanhVien, duLieuKiemThu.maKhoaThanhVien)),
                    "Every returned row must have the exact facility and department pair");
            assertReadAudit(docLienKet, duLieuKiemThu, workflow);

            UUID daTuChoiLienKet = UUID.randomUUID();
            installRejectingTrigger(tamKichHoat, daTuChoiLienKet);
            kichHoatDaCai = true;
            KetQua<BenhNhanTienSuBienNhan> daTuChoiCapNhat = workflow.saveHandler().handle(
                    command(duLieuKiemThu, workflow, phieuThu.idTienSu(), 1L, LoaiTienSu.DI_UNG,
                            "Synthetic update rejected by audit trigger", daTuChoiLienKet));
            assertFalse(daTuChoiCapNhat.isSuccess(), "A rejected audit insert must fail the write workflow");
            assertHistoryUnchangedAfterRejectedAudit(phieuThu.idTienSu(), daTuChoiLienKet);
        } finally {
            cleanup(duLieuKiemThu, tamKichHoat, kichHoatDaCai);
        }
    }

    private static void createFixture(Fixture fixture) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection()) {
            try (Statement cauLenh = ketNoi.createStatement();
                 ResultSet ketQua2 = cauLenh.executeQuery(
                         "SELECT TOP (1) f.id AS facilityId, k.id AS departmentId, "
                                 + "r.id AS roleId, e.id AS employeeId "
                                 + "FROM CoSo f JOIN Khoa k ON k.maCoSo=f.id "
                                 + "CROSS JOIN VaiTro r CROSS JOIN NhanVien e "
                                 + "WHERE f.isDeleted=0 AND f.hoatDong=1 AND k.isDeleted=0 "
                                 + "AND r.isDeleted=0 AND r.tenVaiTro=N'DOCTOR' "
                                 + "AND e.isDeleted=0 AND e.hoatDong=1 ORDER BY f.id, k.id, e.id")) {
                if (!ketQua2.next()) {
                    throw new AssertionError(
                            "The migrated clinic_test_* database must contain an active facility, department, "
                                    + "DOCTOR role, and employee reference."
                    );
                }
                fixture.maCoSoThanhVien = ketQua2.getInt("facilityId");
                fixture.maKhoaThanhVien = ketQua2.getInt("departmentId");
                fixture.maVaiTroThanhVien = ketQua2.getInt("roleId");
                fixture.maNhanVienThanhVien = ketQua2.getInt("employeeId");
            }
        }

        String hauTo = UUID.randomUUID().toString().replace("-", "");
        fixture.khacMaKhoa = insertIdentity(
                "INSERT INTO Khoa (maCoSo, tenKhoa) OUTPUT INSERTED.id VALUES (?, ?)",
                fixture.maCoSoThanhVien, "Synthetic history department " + hauTo);
        fixture.khacMaCoSo = insertIdentity(
                "INSERT INTO CoSo (tenCoSo) OUTPUT INSERTED.id VALUES (?)",
                "Synthetic history facility " + hauTo);
        fixture.khacCoSoMaKhoa = insertIdentity(
                "INSERT INTO Khoa (maCoSo, tenKhoa) OUTPUT INSERTED.id VALUES (?, ?)",
                fixture.khacMaCoSo, "Synthetic other-facility department " + hauTo);
        fixture.maBenhNhanThanhVien2 = insertPatient("HISTORY-" + hauTo + "-A");
        fixture.benhNhanCacMa.add(fixture.maBenhNhanThanhVien2);
        fixture.khacMaBenhNhan = insertPatient("HISTORY-" + hauTo + "-B");
        fixture.benhNhanCacMa.add(fixture.khacMaBenhNhan);
        fixture.luotKhamCacMaThanhVien.add(insertIdentity(
                "INSERT INTO LuotKham (maBenhNhan, maCoSo, maKhoa) OUTPUT INSERTED.id VALUES (?, ?, ?)",
                fixture.maBenhNhanThanhVien2, fixture.maCoSoThanhVien, fixture.maKhoaThanhVien));
    }

    private static Workflow createWorkflow(Fixture fixture) {
        JdbcGiaoDichQuanLy quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        TienSuBenhRepository cacLichSu = new TienSuBenhRepository(nguonKetNoi);
        IBenhNhanRepository cacBenhNhan = new BenhNhanRepository(nguonKetNoi);
        KiemToanWriteRepository kiemToan = new KiemToanWriteRepository(
                nguonKetNoi, SqlConnection::getConnection);
        UUID maPhien = UUID.randomUUID();
        PhanQuyenNguCanh phanQuyenNguCanh = new PhanQuyenNguCanh(
                fixture.maNhanVienThanhVien, fixture.maVaiTroThanhVien, "DOCTOR", fixture.maCoSoThanhVien,
                fixture.maKhoaThanhVien, maPhien);
        PhanQuyenDichVu phanQuyen = new PhanQuyenDichVu(
                requestedSession -> requestedSession.equals(maPhien)
                        ? Optional.of(new ITraCuuPhienHoatDong.ActiveSession(
                                maPhien, fixture.maNhanVienThanhVien, fixture.maVaiTroThanhVien, "DOCTOR",
                                fixture.maCoSoThanhVien, fixture.maKhoaThanhVien, true, true, true))
                        : Optional.empty(),
                syntheticEmployeeRepository(fixture),
                syntheticPermissionRepository(fixture));
        return new Workflow(
                fixture, phanQuyenNguCanh,
                new SaveBenhNhanTienSuHandler(cacLichSu, cacBenhNhan, phanQuyen, quanLyGiaoDich, kiemToan),
                new GetBenhNhanTienSuHandler(cacLichSu, phanQuyen, kiemToan));
    }

    private static INhanVienRepository syntheticEmployeeRepository(Fixture fixture) {
        return (INhanVienRepository) java.lang.reflect.Proxy.newProxyInstance(
                INhanVienRepository.class.getClassLoader(),
                new Class<?>[]{INhanVienRepository.class},
                (proxy, method, arguments) -> switch (method.getName()) {
                    case "findTheoId" -> (int) arguments[0] == fixture.maNhanVienThanhVien
                            ? Optional.of(syntheticEmployee(fixture.maNhanVienThanhVien)) : Optional.empty();
                    case "getVaiTroDaPhanCong" -> {
                        requireSyntheticEmployee(fixture, arguments);
                        VaiTro vaiTro = new VaiTro();
                        vaiTro.setId(fixture.maVaiTroThanhVien);
                        vaiTro.setTenVaiTro("DOCTOR");
                        yield List.of(vaiTro);
                    }
                    case "getPhamViLamViecDaPhanCong" -> {
                        requireSyntheticEmployee(fixture, arguments);
                        yield List.of(new NhanVienWorkPhamVi(
                                fixture.maCoSoThanhVien, "Synthetic test scope",
                                fixture.maKhoaThanhVien, "Synthetic test department"));
                    }
                    case "toString" -> "SyntheticPatientHistoryAuthorizationEmployees";
                    default -> throw new UnsupportedOperationException(
                            "Only synthetic patient-history authorization reads are supported.");
                });
    }

    private static IHeThongRepository syntheticPermissionRepository(Fixture fixture) {
        return new IHeThongRepository() {
            @Override
            public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) {
                if (roleId != fixture.maVaiTroThanhVien) return List.of();
                MaTranPhanQuyen capQuyen = new MaTranPhanQuyen();
                capQuyen.setId(1);
                capQuyen.setMaVaiTro(fixture.maVaiTroThanhVien);
                capQuyen.setPhanHe("PATIENT");
                capQuyen.setHanhDong(HanhDongQuyen.XEM);
                capQuyen.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
                capQuyen.setDuocPhep(true);
                return List.of(capQuyen);
            }

            @Override
            public Optional<String> getGiaTriThamSoHeThong(String key) {
                return Optional.empty();
            }
        };
    }

    private static NhanVien syntheticEmployee(int employeeId) {
        NhanVien nhanVien = new NhanVien();
        nhanVien.setId(employeeId);
        nhanVien.setHoatDong(true);
        return nhanVien;
    }

    private static void requireSyntheticEmployee(Fixture fixture, Object[] arguments) {
        if (arguments == null || arguments.length == 0
                || (int) arguments[0] != fixture.maNhanVienThanhVien) {
            throw new IllegalStateException("Synthetic authorization employee was not selected.");
        }
    }

    private static SaveBenhNhanTienSuCommand command(
            Fixture fixture,
            Workflow workflow,
            Integer historyId,
            Long expectedVersion,
            LoaiTienSu category,
            String narrative,
            UUID correlationId) {
        return new SaveBenhNhanTienSuCommand(
                fixture.maBenhNhanThanhVien2, historyId, expectedVersion, category, narrative,
                workflow.authorizationContext(), workflow.actor(correlationId));
    }

    private static void assertHistoryMetadata(
            Fixture fixture, Workflow workflow, int historyId, boolean inserted) throws SQLException {
        String sieuDuLieuCot = inserted ? "createdAt" : "updatedAt";
        String sql = "SELECT version, createdAt, createdBy, updatedAt, updatedBy, maCoSo, maKhoa, moTa, "
                + "CASE WHEN " + sieuDuLieuCot + " BETWEEN DATEADD(MINUTE, -2, SYSUTCDATETIME()) "
                + "AND DATEADD(MINUTE, 2, SYSUTCDATETIME()) THEN 1 ELSE 0 END AS metadataIsUtc, "
                + "CASE WHEN updatedAt IS NOT NULL AND updatedBy=? THEN 1 ELSE 0 END AS updateActorMatches "
                + "FROM TienSuBenh WHERE id=?";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement(sql)) {
            cauLenh.setInt(1, workflow.employeeId());
            cauLenh.setInt(2, historyId);
            try (ResultSet ketQua2 = cauLenh.executeQuery()) {
                assertTrue(ketQua2.next(), "The synthetic history row should be persisted");
                assertEquals(inserted ? 0L : 1L, ketQua2.getLong("version"));
                assertEquals(fixture.maNhanVienThanhVien, ketQua2.getInt(inserted ? "createdBy" : "updatedBy"));
                assertEquals(fixture.maCoSoThanhVien, ketQua2.getInt("maCoSo"));
                assertEquals(fixture.maKhoaThanhVien, ketQua2.getInt("maKhoa"));
                assertEquals(
                        inserted ? "Synthetic allergy history" : "Synthetic updated allergy history",
                        ketQua2.getString("moTa"));
                Timestamp timestamp = ketQua2.getTimestamp(inserted ? "createdAt" : "updatedAt");
                assertNotNull(timestamp, "The history write should persist UTC metadata");
                assertEquals(
                        1, ketQua2.getInt("metadataIsUtc"),
                        "History metadata must be generated from SQL Server UTC time");
                if (inserted) {
                    assertNull(ketQua2.getObject("updatedBy"), "An inserted history row has no update actor");
                    assertEquals(
                            fixture.maNhanVienThanhVien, ketQua2.getInt("createdBy"),
                            "Creation metadata should use the authenticated actor");
                } else {
                    assertEquals(1, ketQua2.getInt("updateActorMatches"),
                            "An update should store its actor and UTC timestamp");
                }
            }
        }
    }

    private static void assertSuccessfulAudit(
            UUID correlationId, String action, Fixture fixture, Workflow workflow) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement(
                     "SELECT hanhDong, loaiDoiTuong, maDoiTuong, maNhanVien, maVaiTroCode, maCoSo, "
                             + "maKhoa, ketQua, chiTiet FROM NhatKyHeThong WHERE correlationId=?")) {
            cauLenh.setString(1, correlationId.toString());
            try (ResultSet ketQua2 = cauLenh.executeQuery()) {
                assertTrue(ketQua2.next(), "The successful history mutation should be audited");
                assertEquals(action, ketQua2.getString("hanhDong"));
                assertEquals("PATIENT", ketQua2.getString("loaiDoiTuong"));
                assertEquals(Integer.toString(fixture.maBenhNhanThanhVien2), ketQua2.getString("maDoiTuong"));
                assertEquals(workflow.employeeId(), ketQua2.getInt("maNhanVien"));
                assertEquals("DOCTOR", ketQua2.getString("maVaiTroCode"));
                assertEquals(fixture.maCoSoThanhVien, ketQua2.getInt("maCoSo"));
                assertEquals(fixture.maKhoaThanhVien, ketQua2.getInt("maKhoa"));
                assertEquals("SUCCESS", ketQua2.getString("ketQua"));
                assertNull(ketQua2.getString("chiTiet"), "Audit must not contain clinical narrative");
                assertFalse(ketQua2.next(), "Each test correlation ID should identify one audit event");
            }
        }
    }

    private static void assertReadAudit(UUID correlationId, Fixture fixture, Workflow workflow)
            throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement(
                     "SELECT hanhDong, loaiDoiTuong, maDoiTuong, maNhanVien, maVaiTro, maVaiTroCode, "
                             + "maCoSo, maKhoa, ketQua, workstationId, occurredAtUtc, chiTiet "
                             + "FROM NhatKyHeThong WHERE correlationId=?")) {
            cauLenh.setString(1, correlationId.toString());
            try (ResultSet ketQua2 = cauLenh.executeQuery()) {
                assertTrue(ketQua2.next(), "A successful read must commit its audit before returning");
                assertEquals("PATIENT_VIEW", ketQua2.getString("hanhDong"));
                assertEquals("PATIENT", ketQua2.getString("loaiDoiTuong"));
                assertEquals(Integer.toString(fixture.maBenhNhanThanhVien2), ketQua2.getString("maDoiTuong"));
                assertEquals(workflow.employeeId(), ketQua2.getInt("maNhanVien"));
                assertEquals(fixture.maVaiTroThanhVien, ketQua2.getInt("maVaiTro"));
                assertEquals("DOCTOR", ketQua2.getString("maVaiTroCode"));
                assertEquals(fixture.maCoSoThanhVien, ketQua2.getInt("maCoSo"));
                assertEquals(fixture.maKhoaThanhVien, ketQua2.getInt("maKhoa"));
                assertEquals("SUCCESS", ketQua2.getString("ketQua"));
                assertEquals("synthetic-history-workstation", ketQua2.getString("workstationId"));
                Timestamp occurredAt = ketQua2.getTimestamp("occurredAtUtc");
                assertNotNull(occurredAt, "The read audit should have a UTC timestamp");
                assertNull(ketQua2.getString("chiTiet"), "Read audit must not contain clinical narrative");
                assertFalse(ketQua2.next(), "Each test correlation ID should identify one audit event");
            }
        }
        assertEquals(
                1,
                queryCountByString(
                        "SELECT COUNT(*) FROM NhatKyHeThong WHERE correlationId=? AND occurredAtUtc "
                                + "BETWEEN DATEADD(MINUTE, -2, SYSUTCDATETIME()) "
                                + "AND DATEADD(MINUTE, 2, SYSUTCDATETIME())",
                        correlationId.toString()),
                "Read audit time must be UTC");
    }

    private static void assertHistoryUnchangedAfterRejectedAudit(
            int historyId, UUID rejectedCorrelation) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement(
                     "SELECT moTa, version FROM TienSuBenh WHERE id=?")) {
            cauLenh.setInt(1, historyId);
            try (ResultSet ketQua2 = cauLenh.executeQuery()) {
                assertTrue(ketQua2.next(), "The previously committed row should remain");
                assertEquals("Synthetic updated allergy history", ketQua2.getString("moTa"));
                assertEquals(1L, ketQua2.getLong("version"));
            }
        }
        assertEquals(
                0,
                queryCountByString("SELECT COUNT(*) FROM NhatKyHeThong WHERE correlationId=?",
                        rejectedCorrelation.toString()),
                "The rejected audit event must not persist");
    }

    private static int insertHistory(
            int patientId, int facilityId, int departmentId, String category, String narrative, int createdBy)
            throws SQLException {
        String sql = "SET NOCOUNT ON; DECLARE @GeneratedKeys TABLE (id INT); "
                + "INSERT INTO TienSuBenh (maBenhNhan, loaiTienSu, moTa, maCoSo, maKhoa, createdAt, createdBy) "
                + "OUTPUT INSERTED.id INTO @GeneratedKeys (id) "
                + "VALUES (?, ?, ?, ?, ?, SYSUTCDATETIME(), ?); SELECT id FROM @GeneratedKeys;";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement(sql)) {
            cauLenh.setInt(1, patientId);
            cauLenh.setString(2, category);
            cauLenh.setString(3, narrative);
            cauLenh.setInt(4, facilityId);
            cauLenh.setInt(5, departmentId);
            cauLenh.setInt(6, createdBy);
            boolean coKetQua = cauLenh.execute();
            while (!coKetQua && cauLenh.getUpdateCount() != -1) {
                coKetQua = cauLenh.getMoreResults();
            }
            if (!coKetQua) throw new SQLException("Synthetic history insert returned no identity result.");
            try (ResultSet cacKhoa = cauLenh.getResultSet()) {
                if (!cacKhoa.next()) throw new SQLException("Synthetic history insert returned no identity.");
                return cacKhoa.getInt(1);
            }
        }
    }

    private static int insertPatient(String patientCode) throws SQLException {
        return insertIdentity(
                "INSERT INTO BenhNhan (maBenhNhanFormat, ho, ten, ngaySinh) "
                        + "OUTPUT INSERTED.id VALUES (?, N'Synthetic', N'HistoryAcceptance', '2001-02-03')",
                patientCode);
    }

    private static int insertIdentity(String sql, Object... values) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement(sql)) {
            for (int chiSo = 0; chiSo < values.length; chiSo++) {
                if (values[chiSo] instanceof Integer soNguyen) cauLenh.setInt(chiSo + 1, soNguyen);
                else cauLenh.setString(chiSo + 1, values[chiSo].toString());
            }
            try (ResultSet ketQua2 = cauLenh.executeQuery()) {
                if (!ketQua2.next()) throw new SQLException("Synthetic fixture insert returned no identity.");
                return ketQua2.getInt(1);
            }
        }
    }

    private static void installRejectingTrigger(String triggerName, UUID correlationId) throws SQLException {
        String sql = "CREATE TRIGGER dbo.[" + triggerName + "] ON dbo.NhatKyHeThong AFTER INSERT AS "
                + "BEGIN SET NOCOUNT ON; IF EXISTS (SELECT 1 FROM inserted WHERE correlationId=N'"
                + correlationId + "') THROW 51020, 'Synthetic patient-history audit rejection.', 1; END";
        try (Connection ketNoi = SqlConnection.getConnection();
             Statement cauLenh = ketNoi.createStatement()) {
            if (queryCount(ketNoi, "SELECT COUNT(*) FROM sys.triggers WHERE name=N'"
                    + triggerName + "'") != 0) {
                throw new AssertionError("The uniquely named patient-history trigger already exists.");
            }
            cauLenh.execute(sql);
        }
    }

    private static void cleanup(Fixture fixture, String triggerName, boolean triggerInstalled) {
        SQLException loiDonDep = null;
        if (triggerInstalled) {
            try (Connection ketNoi = SqlConnection.getConnection();
                 Statement cauLenh = ketNoi.createStatement()) {
                cauLenh.execute("DROP TRIGGER dbo.[" + triggerName + "]");
            } catch (SQLException exception) {
                loiDonDep = exception;
            }
        }

        try (Connection ketNoi = SqlConnection.getConnection()) {
            for (int maLichSu : fixture.lichSuCacMa) {
                executeUpdate(ketNoi, "DELETE FROM TienSuBenh WHERE id=?", maLichSu);
            }
            for (int maLuotKham : fixture.luotKhamCacMaThanhVien) {
                executeUpdate(ketNoi, "DELETE FROM LuotKham WHERE id=?", maLuotKham);
            }
            for (int maBenhNhan2 : fixture.benhNhanCacMa) {
                executeUpdate(ketNoi, "DELETE FROM BenhNhan WHERE id=?", maBenhNhan2);
            }
            if (fixture.khacCoSoMaKhoa > 0) {
                executeUpdate(ketNoi, "DELETE FROM Khoa WHERE id=?", fixture.khacCoSoMaKhoa);
            }
            if (fixture.khacMaKhoa > 0) {
                executeUpdate(ketNoi, "DELETE FROM Khoa WHERE id=?", fixture.khacMaKhoa);
            }
            if (fixture.khacMaCoSo > 0) {
                executeUpdate(ketNoi, "DELETE FROM CoSo WHERE id=?", fixture.khacMaCoSo);
            }
        } catch (SQLException exception) {
            if (loiDonDep == null) loiDonDep = exception;
            else loiDonDep.addSuppressed(exception);
        }
        if (loiDonDep != null) {
            throw new AssertionError(
                    "Could not remove the test's synthetic patient-history rows or temporary trigger; "
                            + "database details are suppressed.");
        }
    }

    private static void executeUpdate(String sql, int id) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection()) {
            executeUpdate(ketNoi, sql, id);
        }
    }

    private static void executeUpdate(Connection connection, String sql, int id) throws SQLException {
        try (PreparedStatement cauLenh = connection.prepareStatement(sql)) {
            cauLenh.setInt(1, id);
            cauLenh.executeUpdate();
        }
    }

    private static void assertV10Ready(Connection connection) throws SQLException {
        if (queryInt(connection,
                "SELECT CASE WHEN COL_LENGTH('dbo.TienSuBenh','maCoSo') IS NOT NULL "
                        + "AND COL_LENGTH('dbo.TienSuBenh','maKhoa') IS NOT NULL "
                        + "AND OBJECT_ID(N'dbo.TR_TienSuBenh_Require_Scope_On_Insert', N'TR') IS NOT NULL "
                        + "THEN 1 ELSE 0 END") != 1) {
            throw new AssertionError(
                    "Apply the existing migrations through V10 to the explicitly selected clinic_test_* database "
                            + "before running this acceptance test."
            );
        }
    }

    private static void configureSyntheticDatabase(String databaseName) {
        Properties cacThuocTinh = loadLocalProperties();
        String urlCoSo = requiredProperty(cacThuocTinh, "db.url").trim();
        String tenNguoiDung = requiredProperty(cacThuocTinh, "db.username").trim();
        String matKhau = requiredProperty(cacThuocTinh, "db." + "password");
        if (!urlCoSo.toLowerCase(Locale.ROOT).startsWith("jdbc:sqlserver:")
                || NHUNG_THONG_TIN_XAC_THUC_MAU.matcher(urlCoSo).find()) {
            throw new IllegalArgumentException(
                    "The ignored local db.properties must contain a SQL Server URL without embedded credentials.");
        }
        String urlMayChu = CSDL_TUY_CHON_MAU.matcher(urlCoSo).replaceAll("").replaceFirst(";+$", "");
        SqlConnection.setConnectionString("");
        SqlConnection.configure(urlMayChu + ";databaseName=" + databaseName, tenNguoiDung, matKhau);
    }

    private static Properties loadLocalProperties() {
        Properties cacThuocTinh = new Properties();
        try (InputStream duongDanLopDauVao = BenhNhanTienSuSQLMayChuLuuTruTest.class.getClassLoader()
                .getResourceAsStream("db.properties")) {
            if (duongDanLopDauVao != null) {
                cacThuocTinh.load(duongDanLopDauVao);
                return cacThuocTinh;
            }
        } catch (IOException exception) {
            throw new AssertionError("Could not load the ignored local SQL Server configuration.");
        }
        for (Path ungVien : List.of(
                Path.of("src", "main", "resources", "db.properties"),
                Path.of("clinic-infrastructure", "src", "main", "resources", "db.properties"))) {
            if (!Files.isRegularFile(ungVien)) continue;
            try (InputStream tepDauVao = Files.newInputStream(ungVien)) {
                cacThuocTinh.load(tepDauVao);
                return cacThuocTinh;
            } catch (IOException exception) {
                throw new AssertionError("Could not load the ignored local SQL Server configuration.");
            }
        }
        throw new AssertionError(
                "Provide the ignored local db.properties for SQL Server and keep its credentials out of output.");
    }

    private static String requiredProperty(Properties properties, String name) {
        String giaTri = properties.getProperty(name);
        if (giaTri == null || giaTri.isBlank()) {
            throw new AssertionError("The ignored local SQL Server configuration is incomplete.");
        }
        return giaTri;
    }

    private static String resolveDatabaseName() {
        for (String khoa : List.of(
                "clinic.sqlserver.test.database",
                "clinic.test.sqlserver.databaseName",
                "clinic.sqlserver.audit.database")) {
            String giaTri = System.getProperty(khoa);
            if (giaTri != null && !giaTri.isBlank()) return giaTri.trim();
        }
        return null;
    }

    private static String queryString(Connection connection, String sql) throws SQLException {
        try (Statement cauLenh = connection.createStatement();
             ResultSet ketQua2 = cauLenh.executeQuery(sql)) {
            if (!ketQua2.next()) throw new SQLException("Database identity query returned no result.");
            return ketQua2.getString(1);
        }
    }

    private static int queryInt(Connection connection, String sql) throws SQLException {
        try (Statement cauLenh = connection.createStatement();
             ResultSet ketQua2 = cauLenh.executeQuery(sql)) {
            if (!ketQua2.next()) throw new SQLException("SQL Server assertion query returned no result.");
            return ketQua2.getInt(1);
        }
    }

    private static int queryCount(Connection connection, String sql) throws SQLException {
        return queryInt(connection, sql);
    }

    private static int queryCountByString(String sql, String value) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement(sql)) {
            cauLenh.setString(1, value);
            try (ResultSet ketQua2 = cauLenh.executeQuery()) {
                if (!ketQua2.next()) throw new SQLException("Audit count query returned no result.");
                return ketQua2.getInt(1);
            }
        }
    }

    private static final class Fixture {
        private int maCoSoThanhVien;
        private int maKhoaThanhVien;
        private int maVaiTroThanhVien;
        private int maNhanVienThanhVien;
        private int khacMaKhoa;
        private int khacMaCoSo;
        private int khacCoSoMaKhoa;
        private int maBenhNhanThanhVien2;
        private int khacMaBenhNhan;
        private final List<Integer> lichSuCacMa = new ArrayList<>();
        private final List<Integer> benhNhanCacMa = new ArrayList<>();
        private final List<Integer> luotKhamCacMaThanhVien = new ArrayList<>();
    }

    private record Workflow(
            Fixture fixture,
            PhanQuyenNguCanh authorizationContext,
            SaveBenhNhanTienSuHandler saveHandler,
            GetBenhNhanTienSuHandler getHandler) {
        int employeeId() {
            return fixture.maNhanVienThanhVien;
        }

        KiemToanTacNhanNguCanh actor(UUID correlationId) {
            return new KiemToanTacNhanNguCanh(
                    fixture.maNhanVienThanhVien, fixture.maVaiTroThanhVien, "DOCTOR", fixture.maCoSoThanhVien,
                    fixture.maKhoaThanhVien, "synthetic-history-workstation", correlationId);
        }
    }
}

package vn.clinicmanagement.desktop.modules.examination;

import vn.clinicmanagement.infrastructure.persistence.khambenh.MoLaiBenhAnRepository.CheDo;
import vn.clinicmanagement.infrastructure.persistence.khambenh.MoLaiBenhAnRepository.KetQuaMoLai;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong.ActiveSession;
import vn.clinicmanagement.infrastructure.persistence.khambenh.MoLaiBenhAnRepository;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import vn.clinicmanagement.application.examination.add.AddChanDoanCommand;
import vn.clinicmanagement.application.examination.complete.CompleteKhamCommand;
import vn.clinicmanagement.application.examination.start.StartKhamCommand;
import vn.clinicmanagement.application.examination.transfer.TransferLuotKhamCommand;
import vn.clinicmanagement.domain.common.enums.*;
import vn.clinicmanagement.domain.examination.TransferLyDoMa;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "clinic.qa.disposition.sql", matches = "true")
class XuTriSqlServerTest {
    private static final String CSDL_THANH_VIEN = "clinic_qa_disposition_" + UUID.randomUUID().toString().replace("-", "");
    private static String urlBanGoc, tenNguoiDungThanhVien, matKhauThanhVien;
    private static boolean daTao;
    private static int coSoThanhVien, nguonThanhVien, dichThanhVien, benNgoaiThanhVien, phongA, phongB, bacSiA, bacSiB, benhNhanThanhVien;
    private static PhanQuyenNguCanh xacThucThanhVien, nguoiNhanThanhVien;
    private static KhamBenhCompositionRoot.Services cacDichVuThanhVien;

    @BeforeAll static void createDatabase() throws Exception {
        var p = new Properties();
        try (var dauVao = SqlConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
            assertNotNull(dauVao);
            p.load(dauVao);
        }
        urlBanGoc = System.getenv().getOrDefault("DB_URL", p.getProperty("db.url"));
        tenNguoiDungThanhVien = System.getenv().getOrDefault("DB_USERNAME", p.getProperty("db.username"));
        matKhauThanhVien = System.getenv().getOrDefault("DB_PASSWORD", p.getProperty("db.password"));
        String qaUrl = urlBanGoc.replaceAll("(?i)databaseName=[^;]*", "databaseName=" + CSDL_THANH_VIEN);
        assertNotEquals(urlBanGoc, qaUrl);
        try (var c = SqlConnection.getConnection(); var cauLenh = c.createStatement()) {
            cauLenh.execute("CREATE DATABASE [" + CSDL_THANH_VIEN + "]");
            daTao = true;
        }
        SqlConnection.configure(qaUrl, tenNguoiDungThanhVien, matKhauThanhVien);
        try (var c = qaConnection()) {
            applySchema(c, "V1__Initial_Clinic_Schema.sql");
            applySchema(c, "V6__Enhance_Audit_Tables_Append_Only.sql");
            applySchema(c, "V35__Add_Reception_Extra_Fields.sql");
            applySchema(c, "V48__Add_Department_Treatment_Intake.sql");
            applySchema(c, "V48__Add_Department_Treatment_Intake.sql");
            coSoThanhVien = insert(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES(N'QA hiện tại')");
            int khacCoSo = insert(c, "INSERT CoSo(tenCoSo) OUTPUT inserted.id VALUES(N'QA khác')");
            nguonThanhVien = insert(c, "INSERT Khoa(maCoSo,tenKhoa) OUTPUT inserted.id VALUES(?,N'Khoa nguồn QA')", coSoThanhVien);
            dichThanhVien = insert(c, "INSERT Khoa(maCoSo,tenKhoa) OUTPUT inserted.id VALUES(?,N'Khoa nhận QA')", coSoThanhVien);
            benNgoaiThanhVien = insert(c, "INSERT Khoa(maCoSo,tenKhoa) OUTPUT inserted.id VALUES(?,N'Khoa khác cơ sở')", khacCoSo);
            phongA = insert(c, "INSERT PhongKham(maKhoa,tenPhong) OUTPUT inserted.id VALUES(?,N'Phòng A')", nguonThanhVien);
            phongB = insert(c, "INSERT PhongKham(maKhoa,tenPhong) OUTPUT inserted.id VALUES(?,N'Phòng B')", dichThanhVien);
            bacSiA = doctor(c, "A", nguonThanhVien);
            bacSiB = doctor(c, "B", dichThanhVien);
            benhNhanThanhVien = insert(c, "INSERT BenhNhan(ho,ten,ngaySinh,gioiTinh) OUTPUT inserted.id VALUES(N'Bệnh nhân',N'QA','1990-01-01','M')");
            int vaiTro = insert(c, "INSERT VaiTro(tenVaiTro) OUTPUT inserted.id VALUES('DOCTOR')");
            execute(c, "INSERT NhanVienVaiTro(maNhanVien,maVaiTro) VALUES(?,?),(?,?)", bacSiA, vaiTro, bacSiB, vaiTro);
            xacThucThanhVien = new PhanQuyenNguCanh(bacSiA, vaiTro, "DOCTOR", coSoThanhVien, nguonThanhVien, UUID.randomUUID());
            nguoiNhanThanhVien = new PhanQuyenNguCanh(bacSiB, vaiTro, "DOCTOR", coSoThanhVien, dichThanhVien, UUID.randomUUID());
        }
        cacDichVuThanhVien = KhamBenhCompositionRoot.createProduction(sessionId -> {
            var phamVi = xacThucThanhVien.idPhien().equals(sessionId) ? xacThucThanhVien : nguoiNhanThanhVien.idPhien().equals(sessionId) ? nguoiNhanThanhVien : null;
            return phamVi == null ? Optional.empty() : Optional.of(new ActiveSession(phamVi.idPhien(), phamVi.idNhanVien(),
                    phamVi.idVaiTro(), phamVi.maVaiTro(), phamVi.idCoSo(), phamVi.idKhoa(), true, true, true));
        });
    }

    @AfterAll static void dropDatabase() throws Exception {
        if (urlBanGoc != null) SqlConnection.configure(urlBanGoc, tenNguoiDungThanhVien, matKhauThanhVien);
        if (daTao) {
            try (var c = SqlConnection.getConnection(); var cauLenh = c.createStatement()) {
                cauLenh.execute("ALTER DATABASE [" + CSDL_THANH_VIEN + "] SET SINGLE_USER WITH ROLLBACK IMMEDIATE");
                cauLenh.execute("DROP DATABASE [" + CSDL_THANH_VIEN + "]");
            }
        }
    }

    @Test void dischargeKeepsSelectedDateAndClearsOldFieldsWhenBlank() throws Exception {
        for (LocalDate ngay : new LocalDate[]{null, LocalDate.now().plusDays(10)}) {
            int id = visit("CHO_KHAM");
            assertNull(save(id, complete(id, HuongXuTri.CHO_VE_TOA, ngay, null, null, null), null));
            var dong = cacDichVuThanhVien.examQueue().getChiTietLuotKham(id).orElseThrow();
            assertEquals(TrangThaiLuotKham.HOAN_THANH, dong.getTrangThai());
            assertTrue(dong.isEmrLocked());
            assertEquals(ngay, dong.getNgayHenTaiKham());
            assertNull(dong.getHuongDieuTri());
            assertNull(dong.getSoNgayNghiHuongBHXH());
        }
    }

    @Test void reopeningForDispositionAllowsClearingThePreviouslySavedFollowUp() throws Exception {
        int id = visit("DANG_KHAM");
        assertNull(save(id, complete(id, HuongXuTri.CHO_VE_TOA, LocalDate.now().plusDays(2), null, null, null), null));
        var reopened = vn.clinicmanagement.infrastructure.persistence.khambenh.MoLaiBenhAnRepository.reopenBenhAn(
                id, xacThucThanhVien, CheDo.XU_TRI_LAI);
        assertEquals(KetQuaMoLai.DA_MO, reopened);
        assertNull(save(id, complete(id, HuongXuTri.CHO_VE_TOA, null, null, null, null), null));
        var dong = cacDichVuThanhVien.examQueue().getChiTietLuotKham(id).orElseThrow();
        assertNull(dong.getNgayHenTaiKham());
        assertTrue(dong.isEmrLocked());
    }

    @Test void transferReturnsVisitToWaitingAndDoctorAtDestinationCanAcceptIt() throws Exception {
        int id = visit("DANG_KHAM");
        assertNull(save(id, null, new TransferLuotKhamCommand(id, phongB,
                TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL, "Lý do nội bộ", xacThucThanhVien)));
        var dong = cacDichVuThanhVien.examQueue().getChiTietLuotKham(id).orElseThrow();
        assertEquals(TrangThaiLuotKham.CHO_KHAM, dong.getTrangThai());
        assertEquals(phongB, dong.getMaPhongKham());
        assertEquals(dichThanhVien, dong.getMaKhoa());
        assertNull(dong.getMaBacSi());
        assertFalse(dong.isEmrLocked());
        assertEquals(HuongXuTri.CHUYEN_CHUYEN_KHOA, dong.getHuongXuTri());
        assertTrue(cacDichVuThanhVien.examQueue().getHangDoiKhamBenhHomNay(coSoThanhVien, bacSiB, "DOCTOR", dichThanhVien, phongB)
                .stream().anyMatch(item -> item.idLuotKham() == id));
        var nguoiNhan = new PhanQuyenNguCanh(bacSiB, xacThucThanhVien.idVaiTro(), "DOCTOR", coSoThanhVien, dichThanhVien, UUID.randomUUID());
        assertTrue(cacDichVuThanhVien.startExam().handle(new StartKhamCommand(id, bacSiB, nguoiNhan)).isSuccess());
        assertEquals(bacSiB, cacDichVuThanhVien.examQueue().getChiTietLuotKham(id).orElseThrow().getMaBacSi());
    }

    @Test void treatmentOrdersUseRealDepartmentAndLeaveSourceVisitInItsOwnDepartment() throws Exception {
        for (var huong : List.of(HuongXuTri.CHO_VE_TOA, HuongXuTri.NHAP_VIEN_NOI_TRU)) {
            int id = visit("DANG_KHAM");
            assertNull(save(id, complete(id, huong, null, dichThanhVien, null, null), null));
            var dong = cacDichVuThanhVien.examQueue().getChiTietLuotKham(id).orElseThrow();
            assertEquals(nguonThanhVien, dong.getMaKhoa());
            assertEquals((huong == HuongXuTri.NHAP_VIEN_NOI_TRU ? "Nhập viện" : "Điều trị ngoại trú")
                    + " - Khoa nhận QA", dong.getHuongDieuTri());
            assertEquals(HinhThucDieuTri.NGOAI_TRU, dong.getHinhThucDieuTri());
            var tiepNhan = cacDichVuThanhVien.treatmentIntake();
            var chiDinh = tiepNhan.getDanhSachTiepNhanDieuTri(nguoiNhanThanhVien).valueOrThrow().stream().filter(item -> item.idLuotKhamNguon() == id)
                    .findFirst().orElseThrow();
            boolean noiTru = huong == HuongXuTri.NHAP_VIEN_NOI_TRU;
            var loaiMongDoi = noiTru ? HinhThucDieuTri.NOI_TRU : HinhThucDieuTri.NGOAI_TRU;
            assertEquals(loaiMongDoi, chiDinh.loaiDieuTri());
            assertNull(chiDinh.idLuotKhamDichDen());
            assertTrue(tiepNhan.getDanhSachTiepNhanDieuTri(xacThucThanhVien).valueOrThrow().stream().noneMatch(item -> item.idLuotKhamNguon() == id));
            Integer daChonPhong = noiTru ? null : phongB;
            var daTiepNhan = tiepNhan.accept(id, daChonPhong, nguoiNhanThanhVien).valueOrThrow();
            var con = cacDichVuThanhVien.examQueue().getChiTietLuotKham(daTiepNhan.idLuotKham()).orElseThrow();
            assertEquals(dichThanhVien, con.getMaKhoa());
            assertEquals(benhNhanThanhVien, con.getMaBenhNhan());
            assertEquals(loaiMongDoi, con.getHinhThucDieuTri());
            assertEquals(TrangThaiLuotKham.CHO_KHAM, con.getTrangThai());
            assertEquals(daChonPhong, con.getMaPhongKham());
            assertEquals("Chẩn đoán QA", con.getChanDoans().get(0).getChanDoanText());
            assertEquals("SO_BO", con.getChanDoans().get(0).getLoaiChanDoan());
            assertTrue(cacDichVuThanhVien.examQueue().getHangDoiKhamBenhHomNay(coSoThanhVien, bacSiB, "DOCTOR", dichThanhVien, 0).stream()
                    .anyMatch(item -> item.idLuotKham() == daTiepNhan.idLuotKham()));
            assertTrue(cacDichVuThanhVien.startExam().handle(new StartKhamCommand(daTiepNhan.idLuotKham(), bacSiB, nguoiNhanThanhVien)).isSuccess());
            var dongNguon = cacDichVuThanhVien.examQueue().getChiTietLuotKham(id).orElseThrow();
            assertTrue(dongNguon.isEmrLocked());
            assertEquals(nguonThanhVien, dongNguon.getMaKhoa());
            assertNoDoubleCharge(daTiepNhan.idLuotKham());
        }
    }

    @Test void concurrentConfirmationOnlyCreatesOneDestinationVisitAndBlocksSourceRedisposition() throws Exception {
        int id = visit("DANG_KHAM");
        assertNull(save(id, complete(id, HuongXuTri.NHAP_VIEN_NOI_TRU, null, dichThanhVien, null, null), null));
        var tiepNhan = cacDichVuThanhVien.treatmentIntake();
        var boChua = Executors.newFixedThreadPool(2);
        try {
            var dauTien = boChua.submit(() -> tiepNhan.accept(id, null, nguoiNhanThanhVien).valueOrThrow());
            var thuHai = boChua.submit(() -> tiepNhan.accept(id, null, nguoiNhanThanhVien).valueOrThrow());
            var a = dauTien.get(15, TimeUnit.SECONDS);
            var b = thuHai.get(15, TimeUnit.SECONDS);
            assertEquals(a, b);
            assertEquals(a.idLuotKham(), tiepNhan.getDanhSachTiepNhanDieuTri(nguoiNhanThanhVien).valueOrThrow().stream()
                    .filter(item -> item.idLuotKhamNguon() == id).findFirst().orElseThrow().idLuotKhamDichDen());
            try (var c = qaConnection(); var lenhTruyVan = c.prepareStatement("SELECT COUNT(*) FROM LuotKham WHERE lyDoKham=?")) {
                lenhTruyVan.setString(1, "Tiếp nhận chỉ định từ lượt khám #" + id);
                try (var cacDong = lenhTruyVan.executeQuery()) {
                    assertTrue(cacDong.next());
                    assertEquals(1, cacDong.getInt(1));
                }
            }
        } finally {
            boChua.shutdownNow();
        }
        assertEquals(KetQuaMoLai.DA_TIEP_NHAN_DIEU_TRI,
                MoLaiBenhAnRepository.reopenBenhAn(id, xacThucThanhVien, CheDo.XU_TRI_LAI));
    }

    @Test void rejectsWrongRoomWrongDepartmentAndExpiredSessionThenWithdrawsPendingOrderOnReopen() throws Exception {
        int id = visit("DANG_KHAM");
        var tiepNhan = cacDichVuThanhVien.treatmentIntake();
        assertNull(save(id, complete(id, HuongXuTri.CHO_VE_TOA, null, dichThanhVien, null, null), null));
        assertEquals("ROOM_UNAVAILABLE", tiepNhan.accept(id, phongA, nguoiNhanThanhVien).getErrorCode().orElseThrow());
        assertEquals("INTAKE_UNAVAILABLE", tiepNhan.accept(id, null, xacThucThanhVien).getErrorCode().orElseThrow());
        var khongHopLePhien = new PhanQuyenNguCanh(bacSiB, xacThucThanhVien.idVaiTro(), "DOCTOR", coSoThanhVien, dichThanhVien, UUID.randomUUID());
        assertEquals("AUTHORIZATION_DENIED", tiepNhan.accept(id, null, khongHopLePhien).getErrorCode().orElseThrow());
        assertEquals(KetQuaMoLai.DA_MO,
                MoLaiBenhAnRepository.reopenBenhAn(id, xacThucThanhVien, CheDo.XU_TRI_LAI));
        assertTrue(tiepNhan.getDanhSachTiepNhanDieuTri(nguoiNhanThanhVien).valueOrThrow().stream().noneMatch(item -> item.idLuotKhamNguon() == id));
        assertEquals("INTAKE_UNAVAILABLE", tiepNhan.accept(id, null, nguoiNhanThanhVien).getErrorCode().orElseThrow());
        assertNull(save(id, complete(id, HuongXuTri.NHAP_VIEN_NOI_TRU, null, dichThanhVien, null, null), null));
        assertEquals(HinhThucDieuTri.NOI_TRU, tiepNhan.getDanhSachTiepNhanDieuTri(nguoiNhanThanhVien).valueOrThrow().stream()
                .filter(item -> item.idLuotKhamNguon() == id).findFirst().orElseThrow().loaiDieuTri());
    }

    private static void assertNoDoubleCharge(int id) throws Exception {
        try (var c = qaConnection(); var lenhTruyVan = c.prepareStatement("""
                SELECT l.maDichVuKham, (SELECT COUNT(*) FROM HoaDon h WHERE h.maLuotKham=l.id) AS invoiceCount
                FROM LuotKham l WHERE l.id=?
                """)) {
            lenhTruyVan.setInt(1, id);
            try (var cacDong = lenhTruyVan.executeQuery()) {
                assertTrue(cacDong.next());
                assertNull(cacDong.getObject(1));
                assertEquals(0, cacDong.getInt(2));
            }
        }
    }

    @Test void dropoutDeathAndExternalReferralSaveTheirOwnOutcome() throws Exception {
        for (var huong : List.of(HuongXuTri.BO_KHAM, HuongXuTri.TU_VONG, HuongXuTri.CHUYEN_TUYEN_TREN)) {
            int id = visit("DANG_KHAM");
            assertNull(save(id, complete(id, huong, null, null, "Cơ sở nhận QA", "Lý do QA"), null));
            var dong = cacDichVuThanhVien.examQueue().getChiTietLuotKham(id).orElseThrow();
            assertEquals(huong, dong.getHuongXuTri());
            assertEquals(huong == HuongXuTri.BO_KHAM ? TrangThaiLuotKham.DA_HUY : TrangThaiLuotKham.HOAN_THANH,
                    dong.getTrangThai());
            assertEquals(huong != HuongXuTri.BO_KHAM, dong.isEmrLocked());
            assertNull(dong.getNgayHenTaiKham());
            if (huong == HuongXuTri.TU_VONG) assertEquals(KetQuaDieuTri.TU_VONG, dong.getKetQuaDieuTri());
            if (huong == HuongXuTri.CHUYEN_TUYEN_TREN) {
                assertEquals("Chuyển tuyến - Cơ sở nhận QA", dong.getHuongDieuTri());
                assertEquals("Lý do QA", dong.getLyDoChuyenTuyen());
            }
        }
    }

    @Test void rejectedDispositionRollsBackStartAndDiagnosis() throws Exception {
        int id = visit("CHO_KHAM");
        assertEquals("Vui lòng chọn khoa điều trị đang hoạt động trong cơ sở.",
                save(id, complete(id, HuongXuTri.NHAP_VIEN_NOI_TRU, null, benNgoaiThanhVien, null, null), null));
        var dong = cacDichVuThanhVien.examQueue().getChiTietLuotKham(id).orElseThrow();
        assertEquals(TrangThaiLuotKham.CHO_KHAM, dong.getTrangThai());
        assertNull(dong.getThoiGianBatDauKham());
        assertTrue(dong.getChanDoans().isEmpty());
        assertNotNull(save(id, complete(id, HuongXuTri.CHUYEN_TUYEN_TREN, null, null, "", ""), null));
        assertNotNull(save(id, complete(id, HuongXuTri.CAP_GIAY_TO, null, null, "", ""), null));
        assertTrue(cacDichVuThanhVien.examQueue().getChiTietLuotKham(id).orElseThrow().getChanDoans().isEmpty());
    }

    @Test void waitingForLabBlocksCompletionAndRoomTransferWithoutChangingTheVisit() throws Exception {
        int id = visit("CHO_CLS");
        assertTrue(save(id, complete(id, HuongXuTri.CHO_VE_TOA, null, null, null, null), null)
                .contains("đang chờ cận lâm sàng"));
        assertTrue(save(id, null, new TransferLuotKhamCommand(id, phongB, TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL,
                "Lý do QA", xacThucThanhVien)).contains("đang chờ cận lâm sàng"));
        var dong = cacDichVuThanhVien.examQueue().getChiTietLuotKham(id).orElseThrow();
        assertEquals(TrangThaiLuotKham.CHO_CLS, dong.getTrangThai());
        assertEquals(phongA, dong.getMaPhongKham());
        assertTrue(dong.getChanDoans().isEmpty());
    }

    @Test void historicalLookupChecksExactPatientAndScopeAndReadsOlderCompletedVisits() throws Exception {
        int id = visit("HOAN_THANH");
        try (var c = qaConnection()) {
            execute(c, "UPDATE LuotKham SET ngayKham=?,maBacSi=? WHERE id=?", LocalDate.now().minusYears(1), bacSiB, id);
        }
        var dong = cacDichVuThanhVien.examQueue().getLuotKhamLichSu(benhNhanThanhVien, id, xacThucThanhVien).orElseThrow();
        assertEquals(id, dong.idLuotKham());
        assertEquals(benhNhanThanhVien, dong.idBenhNhan());
        assertTrue(cacDichVuThanhVien.examQueue().getLuotKhamLichSu(benhNhanThanhVien + 999, id, xacThucThanhVien).isEmpty());
        assertTrue(cacDichVuThanhVien.examQueue().getLuotKhamLichSu(benhNhanThanhVien, id, nguoiNhanThanhVien).isEmpty());
    }

    private static String save(int id, CompleteKhamCommand command, TransferLuotKhamCommand transfer) {
        var chanDoan = new AddChanDoanCommand(id, bacSiA, null, "Chẩn đoán QA", true, "XAC_DINH", xacThucThanhVien);
        return KhamBenhCompositionRoot.completeDispositionWithAutoStart(
                cacDichVuThanhVien, chanDoan, List.of(), null, command, transfer, command != null);
    }

    private static CompleteKhamCommand complete(int id, HuongXuTri direction, LocalDate date,
            Integer department, String destination, String reason) {
        boolean nhapVien = direction == HuongXuTri.NHAP_VIEN_NOI_TRU;
        String chiDinh2 = department != null && !nhapVien ? "Điều trị ngoại trú" : null;
        return new CompleteKhamCommand(id, bacSiA, KetQuaDieuTri.DO_GIAM, direction, "Lời dặn QA", date, null,
                nhapVien ? HinhThucDieuTri.NOI_TRU : HinhThucDieuTri.NGOAI_TRU, chiDinh2, null, xacThucThanhVien)
                .withDestination(department, destination, reason);
    }

    private static int visit(String status) throws Exception {
        try (var c = qaConnection()) {
            return insert(c, """
                    INSERT LuotKham(maBenhNhan,maCoSo,maKhoa,maPhongKham,maBacSi,trangThai,ngayHenTaiKham,huongDieuTri,soNgayNghiHuongBHXH)
                    OUTPUT inserted.id VALUES(?,?,?,?,?,?,CAST(GETDATE()+14 AS DATE),N'Chỉ định cũ',5)
                    """, benhNhanThanhVien, coSoThanhVien, nguonThanhVien, phongA, bacSiA, status);
        }
    }

    private static int doctor(Connection c, String suffix, int department) throws Exception {
        int id = insert(c, "INSERT NhanVien(maNhanVien,ho,ten,username) OUTPUT inserted.id VALUES(?,N'Bác sĩ',?,?)",
                "QA-" + suffix, suffix, "qa." + suffix);
        execute(c, "INSERT PhanQuyenCoSo(maNhanVien,maCoSo) VALUES(?,?)", id, coSoThanhVien);
        execute(c, "INSERT NhanVienKhoa(maNhanVien,maKhoa) VALUES(?,?)", id, department);
        return id;
    }

    private static Connection qaConnection() throws Exception {
        var c = SqlConnection.getConnection();
        if (CSDL_THANH_VIEN.equals(c.getCatalog())) return c;
        c.close();
        throw new IllegalStateException("Chỉ ghi dữ liệu trong CSDL QA.");
    }

    private static void applySchema(Connection c, String resource) throws Exception {
        try (var luong = SqlConnection.class.getClassLoader().getResourceAsStream("migrations/" + resource);
             var cauLenh = c.createStatement()) {
            assertNotNull(luong);
            for (String lo : new String(luong.readAllBytes(), StandardCharsets.UTF_8).split("(?m)^GO\\s*$")) {
                if (!lo.isBlank()) cauLenh.execute(lo);
            }
        }
    }

    private static int insert(Connection c, String sql, Object... values) throws Exception {
        try (var cauLenh = c.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) cauLenh.setObject(i + 1, values[i]);
            try (var cacDong = cauLenh.executeQuery()) {
                assertTrue(cacDong.next());
                return cacDong.getInt(1);
            }
        }
    }

    private static void execute(Connection c, String sql, Object... values) throws Exception {
        try (var cauLenh = c.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) cauLenh.setObject(i + 1, values[i]);
            cauLenh.executeUpdate();
        }
    }
}

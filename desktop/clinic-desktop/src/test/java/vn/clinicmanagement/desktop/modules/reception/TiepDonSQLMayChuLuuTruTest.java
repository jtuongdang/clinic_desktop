package vn.clinicmanagement.desktop.modules.reception;

import vn.clinicmanagement.desktop.modules.reception.dangky.DangKyKhamBenhBieuMau;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongQuery;
import vn.clinicmanagement.application.reception.get.GetTiepDonHangDoiQuery;
import vn.clinicmanagement.application.reception.search.BenhNhanSearchMatHang;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanCommand;
import vn.clinicmanagement.domain.service.DanhMucDichVu;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.application.reception.search.SearchBenhNhanQuery;
import vn.clinicmanagement.domain.common.enums.GioiTinh;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.LoaiBaoHiem;
import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.WorkScopeChoice;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.dicu.CoSoDuLieuDiCuChay;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonHangDoiRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TiepDonSQLMayChuLuuTruTest {
    private static final IKiemToanWriteRepository RONG_KIEM_TOAN = new IKiemToanWriteRepository() {
        @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
    };
    private static final String TUY_CHON_IN_THUOC_TINH = "clinic.test.sqlserver";
    private static final String CSDL_THUOC_TINH = "clinic.test.sqlserver.databaseName";
    private static final Pattern HOP_LE_TEN_CSDL =
            Pattern.compile("(?:clinic_orchestrator_review_|clinic_test_)[A-Za-z0-9_]*");
    private static final Pattern TEN_CSDL_THAM_SO =
            Pattern.compile("(?i)(databaseName\\s*=)[^;]*");

    @Test
    void registersSearchesQueuesAndReloadsSyntheticReceptionDataWhenExplicitlyEnabled() throws Exception {
        Assumptions.assumeTrue(Boolean.parseBoolean(System.getProperty(TUY_CHON_IN_THUOC_TINH)),
                "SQL Server reception persistence test requires explicit opt-in");

        String tenCsdl = System.getProperty(CSDL_THUOC_TINH);
        assertNotNull(tenCsdl, "An explicit synthetic SQL Server database name is required");
        assertTrue(HOP_LE_TEN_CSDL.matcher(tenCsdl).matches(),
                "SQL Server target must use an approved synthetic database name");

        configureSyntheticDatabase(tenCsdl);
        assertTrue(runMigrationsWithoutLogging(), "Database migrations did not complete");

        String daTaoHauTo = Long.toString(ThreadLocalRandom.current().nextLong(10_000_000L, 100_000_000L));
        String tongHopCccd = "0000" + daTaoHauTo;
        String daDinhDangSoDienThoaiHauTo = daTaoHauTo.substring(0, 3) + "."
                + daTaoHauTo.substring(3, 6) + "-" + daTaoHauTo.substring(6);
        String soTongHopThe = "SYNTH" + daTaoHauTo;
        LocalDate homNay = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        LocalDate banDauTheKetThuc = homNay.minusDays(1);
        LocalDate daCapNhatTheBatDau = homNay.minusDays(2);
        LocalDate daCapNhatTheKetThuc = homNay.plusYears(2);
        int daDangKyMaBenhNhan = 0;
        int maDaTaoThe = 0;
        List<Integer> daTaoLuotKhamCacMa = new ArrayList<>();
        int daTaoMaNhanVien = 0;

        try {
            SyntheticActor nguoiThucHien = createSyntheticActor(daTaoHauTo);
            daTaoMaNhanVien = nguoiThucHien.employeeId();
            PhienVongDoiDichVu vongDoi = syntheticLifecycle(nguoiThucHien);
            PhanQuyenNguCanh phanQuyenNguCanh = vongDoi.currentAuthorizationContext().orElseThrow();
            AuthorizationPorts phanQuyenCacCong = authorizationPortsFor(vongDoi);
            assertTrue(phanQuyenCacCong.employees().findTheoId(nguoiThucHien.employeeId()).isPresent(),
                    "Synthetic employee is not visible to authorization repository");
            assertTrue(phanQuyenCacCong.employees().getVaiTroDaPhanCong(nguoiThucHien.employeeId()).stream()
                            .anyMatch(role -> role.getId() == nguoiThucHien.roleId()
                                    && "RECEPTIONIST".equals(role.getTenVaiTro())),
                    "Synthetic receptionist role assignment is not visible");
            assertTrue(phanQuyenCacCong.employees().getPhamViLamViecDaPhanCong(nguoiThucHien.employeeId()).stream()
                            .anyMatch(scope -> scope.maCoSo() == nguoiThucHien.facilityId()
                                    && scope.maKhoa() == nguoiThucHien.departmentId()),
                    "Synthetic clinic scope assignment is not visible");
            assertTrue(phanQuyenCacCong.system().getMaTranQuyenTheoVaiTro(nguoiThucHien.roleId()).stream()
                            .anyMatch(grant -> "CATALOG".equals(grant.getPhanHe())
                                    && grant.getHanhDong() == HanhDongQuyen.XEM && grant.isDuocPhep()),
                    "Seeded receptionist catalog grant is not visible");
            PhanQuyenQuyetDinh danhMucQuyetDinh = phanQuyenCacCong.authorization().evaluate(new PhanQuyenYeuCau(
                    phanQuyenNguCanh, "CATALOG", HanhDongQuyen.XEM,
                    phanQuyenNguCanh.idCoSo(), phanQuyenNguCanh.idKhoa()));
            assertTrue(danhMucQuyetDinh.duocPhep(), "Synthetic receptionist authorization failed: "
                    + danhMucQuyetDinh.maLyDo());
            TiepDonCompositionRoot cacDichVu = new TiepDonCompositionRoot(vongDoi);
            var phong = cacDichVu.getActiveReceptionRoomsHandler().handle(new GetHoatDongTiepDonPhongQuery(
                    phanQuyenNguCanh, vongDoi.currentAuditActorContext().orElseThrow())).valueOrThrow().stream().findFirst()
                    .orElseThrow(() -> new AssertionError("No active seeded clinic room is available"));

            LocalDate ngaySinh = LocalDate.of(1990, 1, 2);
            LocalDate ngayCccdXuatKho = LocalDate.of(2010, 3, 4);
            LocalDate ngayMienDongChiTra = homNay.minusMonths(3);
            LocalDate ngayDuNamNam = homNay.minusYears(5);
            String benhNhanSoDienThoai = "09" + daTaoHauTo;
            String daDinhDangBenhNhanSoDienThoai = "09 " + daDinhDangSoDienThoaiHauTo;
            String benhNhanDiaChi = "Synthetic test address " + daTaoHauTo;
            String emailBenhNhan = "synthetic." + daTaoHauTo + "@example.invalid";
            String duongBenhNhan = "Synthetic street " + daTaoHauTo;
            String noiSinhBenhNhan = "Synthetic birthplace";
            String benhNhanXuatKhoViTri = "Synthetic issuing office";
            String noiLamViecBenhNhan = "Synthetic workplace";
            String ngheNghiepBenhNhan = "Synthetic occupation";
            String tenBenhNhanLienHe = "Synthetic contact";
            String benhNhanLienHeSoDienThoai = "+848" + daTaoHauTo;
            String daDinhDangLienHeSoDienThoai = "+84 8 " + daDinhDangSoDienThoaiHauTo;
            String maTinh = "SP" + daTaoHauTo.substring(0, 4);
            String maHuyen = "SD" + daTaoHauTo.substring(0, 4);
            String maBuongBenh = "SW" + daTaoHauTo.substring(0, 4);
            String maBaoHiemCoSo = "SF" + daTaoHauTo.substring(0, 4);
            String baoHiemTenCoSo = "Synthetic BHYT facility";
            String baoHiemDiaChi = "Synthetic insurance address";
            BenhNhan mongDoiBenhNhan = new BenhNhan();
            mongDoiBenhNhan.setHo("Synthetic Nguyen");
            mongDoiBenhNhan.setTen("Patient" + daTaoHauTo);
            mongDoiBenhNhan.setNgaySinh(ngaySinh);
            mongDoiBenhNhan.setGioiTinh(GioiTinh.M);
            mongDoiBenhNhan.setDienThoai(benhNhanSoDienThoai);
            mongDoiBenhNhan.setEmail(emailBenhNhan);
            mongDoiBenhNhan.setSoCCCD(tongHopCccd);
            mongDoiBenhNhan.setDiaChi(benhNhanDiaChi);
            mongDoiBenhNhan.setSoNhaThonPho(duongBenhNhan);
            mongDoiBenhNhan.setNoiSinh(noiSinhBenhNhan);
            mongDoiBenhNhan.setNgayCapCCCD(ngayCccdXuatKho);
            mongDoiBenhNhan.setNoiCapCCCD(benhNhanXuatKhoViTri);
            mongDoiBenhNhan.setNoiLamViec(noiLamViecBenhNhan);
            mongDoiBenhNhan.setNgheNghiep(ngheNghiepBenhNhan);
            mongDoiBenhNhan.setDanToc("Tày");
            mongDoiBenhNhan.setQuocTich("Việt Nam");
            mongDoiBenhNhan.setMaTinh(maTinh);
            mongDoiBenhNhan.setMaHuyen(maHuyen);
            mongDoiBenhNhan.setMaXa(maBuongBenh);
            mongDoiBenhNhan.setNguoiLienHeTen(tenBenhNhanLienHe);
            mongDoiBenhNhan.setNguoiLienHeDienThoai(benhNhanLienHeSoDienThoai);
            BaoHiem mongDoiBaoHiem = new BaoHiem();
            mongDoiBaoHiem.setLoaiBaoHiem(LoaiBaoHiem.BHYT);
            mongDoiBaoHiem.setSoBaoHiem(soTongHopThe);
            mongDoiBaoHiem.setNgayBatDau(null);
            mongDoiBaoHiem.setNgayHetHan(banDauTheKetThuc);
            mongDoiBaoHiem.setMucHuong(80);
            mongDoiBaoHiem.setMaNoiSong("K2");
            mongDoiBaoHiem.setMaNoiDangKyKCB(maBaoHiemCoSo);
            mongDoiBaoHiem.setNoiDangKyKCB(baoHiemTenCoSo);
            mongDoiBaoHiem.setDiaChiThe(baoHiemDiaChi);
            mongDoiBaoHiem.setDungTuyen(false);
            mongDoiBaoHiem.setCoGiayKhaiSinh(true);
            mongDoiBaoHiem.setKhongGiuThe(true);
            mongDoiBaoHiem.setMienCungChiTra(true);
            mongDoiBaoHiem.setNgayMienCungChiTra(ngayMienDongChiTra);
            mongDoiBaoHiem.setNgayDu5NamLienTuc(ngayDuNamNam);
            DanhMucDichVu tuVan = seededConsultation();
            RegisterBenhNhanCommand dangKyLenh = onEdt(() -> {
                DangKyKhamBenhBieuMau bieuMau = new DangKyKhamBenhBieuMau();
                bieuMau.setClinicRooms(List.of(phong));
                bieuMau.setClinicalServices(List.of(tuVan));
                bieuMau.selectTiepDonBieuMauBenhNhan(mongDoiBenhNhan, mongDoiBaoHiem);
                setText(bieuMau, "txtTiepDonDangKyKhamBenhDienThoai", daDinhDangBenhNhanSoDienThoai);
                setCombo(bieuMau, "cmpTiepDonDangKyKhamBenhDkKham", "Khám bệnh");
                setCombo(bieuMau, "cmpTiepDonDangKyKhamBenhDoiTuong", "BHYT");
                setCheckBox(bieuMau, "oChonUuTien", true);
                setText(bieuMau, "txtTiepDonDangKyKhamBenhReason", "Synthetic persistence test");
                return bieuMau.toRegisterCommand(vongDoi.currentAuthorizationContext().orElseThrow(),
                        vongDoi.currentAuditActorContext().orElseThrow());
            });
            assertEquals(phanQuyenNguCanh, dangKyLenh.nguCanhPhanQuyen(),
                    "Registration form command must use the active synthetic session context");
            assertEquals(phong.getId(), dangKyLenh.idPhong(),
                    "Registration form command must use the selected active clinic room");
            BenhNhan benhNhan = dangKyLenh.benhNhan();
            BaoHiem baoHiem = dangKyLenh.baoHiem();
            assertTrue(daDinhDangBenhNhanSoDienThoai.equals(benhNhan.getDienThoai()),
                    "Registration form must pass formatted primary phone input to the handler");
            benhNhan.setMaTinh(maTinh);
            benhNhan.setMaHuyen(maHuyen);
            benhNhan.setNguoiLienHeTen(tenBenhNhanLienHe);
            benhNhan.setNguoiLienHeDienThoai(daDinhDangLienHeSoDienThoai);

            var ketQuaDangKy = cacDichVu.registerPatientHandler().handle(dangKyLenh);
            assertTrue(ketQuaDangKy.isSuccess(), "Synthetic reception registration failed");
            var phieuThu = ketQuaDangKy.valueOrThrow();
            daDangKyMaBenhNhan = phieuThu.idBenhNhan();
            maDaTaoThe = baoHiem.getId();
            daTaoLuotKhamCacMa.add(phieuThu.idLuotKham());
            assertPatientAndInsurance(benhNhan, baoHiem, mongDoiBenhNhan, mongDoiBaoHiem);
            assertTrue(daDangKyMaBenhNhan > 0, "Registration did not return a patient identifier");
            assertTrue(phieuThu.idLuotKham() > 0, "Registration did not return a visit identifier");
            assertTrue(maDaTaoThe > 0, "Registration did not return a BHYT card identifier");
            assertActiveFacilityLink(daDangKyMaBenhNhan, phanQuyenNguCanh.idCoSo(),
                    phanQuyenNguCanh.idNhanVien());

            BenhNhanSearchMatHang banDauKetQuaKhop = findByCccd(
                    cacDichVu.searchPatientsHandler().handle(new SearchBenhNhanQuery(tongHopCccd, phanQuyenNguCanh,
                            vongDoi.currentAuditActorContext().orElseThrow())).valueOrThrow(),
                    daDangKyMaBenhNhan);
            assertNotNull(banDauKetQuaKhop.baoHiemMoiNhat(), "BHYT card was not returned after registration");
            assertEquals(maDaTaoThe, banDauKetQuaKhop.baoHiemMoiNhat().getId(),
                    "BHYT card identifier changed during initial reload");
            assertPatientAndInsurance(banDauKetQuaKhop.benhNhan(), banDauKetQuaKhop.baoHiemMoiNhat(),
                    mongDoiBenhNhan, mongDoiBaoHiem);
            TiepDonCompositionRoot moiDangKyCacDichVu = new TiepDonCompositionRoot(vongDoi);
            List<BenhNhanSearchMatHang> moiDangKyCacKetQuaKhop = moiDangKyCacDichVu.searchPatientsHandler()
                    .handle(new SearchBenhNhanQuery(tongHopCccd, phanQuyenNguCanh,
                            vongDoi.currentAuditActorContext().orElseThrow())).valueOrThrow();
            assertEquals(1, moiDangKyCacKetQuaKhop.size(),
                    "Registered synthetic patient was not uniquely returned by scoped CCCD search");
            BenhNhanSearchMatHang moiDangKyKetQuaKhop = findByCccd(moiDangKyCacKetQuaKhop, daDangKyMaBenhNhan);
            assertNotNull(moiDangKyKetQuaKhop.baoHiemMoiNhat(),
                    "Fresh scoped CCCD reload did not return the registered BHYT card");
            assertEquals(maDaTaoThe, moiDangKyKetQuaKhop.baoHiemMoiNhat().getId(),
                    "BHYT card identifier changed during fresh registration reload");
            assertNull(moiDangKyKetQuaKhop.baoHiemMoiNhat().getNgayBatDau(),
                    "Unknown BHYT start date must remain null after persistence");
            assertEquals(banDauTheKetThuc, moiDangKyKetQuaKhop.baoHiemMoiNhat().getNgayHetHan(),
                    "Past BHYT expiry must persist as the exact LocalDate");
            assertQueueContains(cacDichVu.getReceptionQueueHandler()
                            .handle(new GetTiepDonHangDoiQuery(LocalDate.now(), phanQuyenNguCanh,
                                    vongDoi.currentAuditActorContext().orElseThrow())).valueOrThrow().hangDoi(),
                    phieuThu.idLuotKham(), daDangKyMaBenhNhan);

            String tenDaCapNhat = "Updated" + daTaoHauTo;
            // Đổi dạng tiền tố để kiểm tra cả hai trường hợp lưu số điện thoại trong nước và quốc tế.
            String daCapNhatSoDienThoai = "+843" + daTaoHauTo;
            String daDinhDangDaCapNhatSoDienThoai = "+84 3 " + daDinhDangSoDienThoaiHauTo;
            String daCapNhatDiaChi = "Updated synthetic test address";
            String soDaCapNhatThe = soTongHopThe + "U";
            BenhNhan daCapNhatBenhNhan = banDauKetQuaKhop.benhNhan();
            daCapNhatBenhNhan.setTen(tenDaCapNhat);
            daCapNhatBenhNhan.setNgaySinh(LocalDate.of(1991, 2, 3));
            daCapNhatBenhNhan.setGioiTinh(GioiTinh.F);
            daCapNhatBenhNhan.setDiaChi(daCapNhatDiaChi);

            BaoHiem daCapNhatBaoHiem = banDauKetQuaKhop.baoHiemMoiNhat();
            daCapNhatBaoHiem.setSoBaoHiem(soDaCapNhatThe);
            daCapNhatBaoHiem.setNgayBatDau(daCapNhatTheBatDau);
            daCapNhatBaoHiem.setNgayHetHan(daCapNhatTheKetThuc);
            daCapNhatBaoHiem.setMucHuong(90);
            mongDoiBenhNhan.setTen(tenDaCapNhat);
            mongDoiBenhNhan.setNgaySinh(LocalDate.of(1991, 2, 3));
            mongDoiBenhNhan.setGioiTinh(GioiTinh.F);
            mongDoiBenhNhan.setDienThoai(daCapNhatSoDienThoai);
            mongDoiBenhNhan.setDiaChi(daCapNhatDiaChi);
            mongDoiBaoHiem.setSoBaoHiem(soDaCapNhatThe);
            mongDoiBaoHiem.setNgayBatDau(daCapNhatTheBatDau);
            mongDoiBaoHiem.setNgayHetHan(daCapNhatTheKetThuc);
            mongDoiBaoHiem.setMucHuong(90);

            RegisterBenhNhanCommand capNhatLenh = onEdt(() -> {
                DangKyKhamBenhBieuMau bieuMau = new DangKyKhamBenhBieuMau();
                bieuMau.setClinicRooms(List.of(phong));
                bieuMau.setClinicalServices(List.of(tuVan));
                bieuMau.selectTiepDonBieuMauBenhNhan(daCapNhatBenhNhan, daCapNhatBaoHiem);
                setText(bieuMau, "txtTiepDonDangKyKhamBenhDienThoai", daDinhDangDaCapNhatSoDienThoai);
                setCombo(bieuMau, "cmpTiepDonDangKyKhamBenhDkKham", "Khám bệnh");
                setCombo(bieuMau, "cmpTiepDonDangKyKhamBenhDoiTuong", "BHYT");
                setText(bieuMau, "txtTiepDonDangKyKhamBenhReason", "Synthetic update persistence test");
                return bieuMau.toRegisterCommand(vongDoi.currentAuthorizationContext().orElseThrow(),
                        vongDoi.currentAuditActorContext().orElseThrow());
            });
            assertTrue(daDinhDangDaCapNhatSoDienThoai.equals(capNhatLenh.benhNhan().getDienThoai()),
                    "Update form must pass formatted primary phone input to the handler");
            var ketQuaCapNhat = cacDichVu.registerPatientHandler().handle(capNhatLenh);
            assertTrue(ketQuaCapNhat.isSuccess(), "Synthetic existing-patient update failed");
            var capNhatPhieuThu = ketQuaCapNhat.valueOrThrow();
            assertEquals(daDangKyMaBenhNhan, capNhatPhieuThu.idBenhNhan(),
                    "Updating an existing patient created a different patient");
            assertTrue(capNhatPhieuThu.idLuotKham() > 0, "Update registration did not return a visit identifier");
            daTaoLuotKhamCacMa.add(capNhatPhieuThu.idLuotKham());
            assertActiveFacilityLink(daDangKyMaBenhNhan, phanQuyenNguCanh.idCoSo(),
                    phanQuyenNguCanh.idNhanVien());

            TiepDonCompositionRoot moiCacDichVu = new TiepDonCompositionRoot(vongDoi);
            List<BenhNhanSearchMatHang> reloadedMatches = moiCacDichVu.searchPatientsHandler()
                    .handle(new SearchBenhNhanQuery(tongHopCccd, phanQuyenNguCanh,
                            vongDoi.currentAuditActorContext().orElseThrow())).valueOrThrow();
            assertEquals(1, reloadedMatches.size(),
                    "Updating the patient created a duplicate active patient with the same CCCD");
            BenhNhanSearchMatHang daTaiLaiKetQuaKhop = findByCccd(reloadedMatches, daDangKyMaBenhNhan);
            assertPatientAndInsurance(daTaiLaiKetQuaKhop.benhNhan(), daTaiLaiKetQuaKhop.baoHiemMoiNhat(),
                    mongDoiBenhNhan, mongDoiBaoHiem);
            assertEquals(maDaTaoThe, daTaiLaiKetQuaKhop.baoHiemMoiNhat().getId(),
                    "Updating BHYT created a different current card instead of updating the existing card");
            List<TiepDonHangDoiMatHang> daTaiLaiHangDoi = moiCacDichVu.getReceptionQueueHandler()
                    .handle(new GetTiepDonHangDoiQuery(LocalDate.now(), phanQuyenNguCanh,
                            vongDoi.currentAuditActorContext().orElseThrow())).valueOrThrow().hangDoi();
            assertQueueContains(daTaiLaiHangDoi, phieuThu.idLuotKham(), daDangKyMaBenhNhan);
            assertQueueContains(daTaiLaiHangDoi, capNhatPhieuThu.idLuotKham(), daDangKyMaBenhNhan);

            assertActiveDoctorQueueFilters(phieuThu.idLuotKham(), daDangKyMaBenhNhan, daTaoLuotKhamCacMa,
                    phanQuyenNguCanh.idCoSo(), phanQuyenNguCanh.idKhoa());
        } finally {
            try {
                softDeleteGeneratedRecords(daDangKyMaBenhNhan, maDaTaoThe, daTaoLuotKhamCacMa);
            } finally {
                softDeleteGeneratedEmployee(daTaoMaNhanVien);
            }
        }
    }

    private static void assertActiveDoctorQueueFilters(int sourceVisitId, int patientId,
                                                       List<Integer> generatedVisitIds,
                                                       int facilityId, int departmentId) throws SQLException {
        for (int daTaoMaLuotKham : List.copyOf(generatedVisitIds)) {
            if (daTaoMaLuotKham != sourceVisitId) softDeleteGeneratedVisit(daTaoMaLuotKham, patientId);
        }
        LocalDate ngayNghiepVu = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        updateGeneratedVisit(sourceVisitId, patientId, "CHO_KHAM", ngayNghiepVu);
        int maLuotDangKham = cloneGeneratedVisit(sourceVisitId, patientId, "DANG_KHAM", ngayNghiepVu,
                generatedVisitIds);
        int maLuotChoXetNghiem = cloneGeneratedVisit(sourceVisitId, patientId, "CHO_CLS", ngayNghiepVu,
                generatedVisitIds);
        int daHuyMaLuotKham = cloneGeneratedVisit(sourceVisitId, patientId, "DA_HUY", ngayNghiepVu,
                generatedVisitIds);
        int daHoanTatMaLuotKham = cloneGeneratedVisit(sourceVisitId, patientId, "HOAN_THANH", ngayNghiepVu,
                generatedVisitIds);
        int daXoaMaLuotKham = cloneGeneratedVisit(sourceVisitId, patientId, "DANG_KHAM", ngayNghiepVu,
                generatedVisitIds);
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(new JdbcGiaoDichQuanLy());
        TiepDonHangDoiRepository khoLuuTru = new TiepDonHangDoiRepository(nguonKetNoi);
        Set<Integer> mongDoiHoatDongLuotKhamCacMa = Set.of(sourceVisitId, maLuotDangKham, maLuotChoXetNghiem,
                daXoaMaLuotKham);

        List<TiepDonHangDoiMatHang> chinhXacPhamViHangDoi = khoLuuTru.getHangDoiBacSiDangHoatDong(ngayNghiepVu, facilityId,
                departmentId);
        assertEquals(mongDoiHoatDongLuotKhamCacMa, visitIds(chinhXacPhamViHangDoi),
                "Doctor queue must include only CHO_KHAM, DANG_KHAM, and CHO_CLS for the current business date and exact scope");
        assertQueueHasStatus(chinhXacPhamViHangDoi, sourceVisitId, "CHO_KHAM");
        assertQueueHasStatus(chinhXacPhamViHangDoi, maLuotDangKham, "DANG_KHAM");
        assertQueueHasStatus(chinhXacPhamViHangDoi, maLuotChoXetNghiem, "CHO_CLS");
        assertTrue(!visitIds(chinhXacPhamViHangDoi).contains(daHuyMaLuotKham), "Doctor queue must exclude DA_HUY visits");
        assertTrue(!visitIds(chinhXacPhamViHangDoi).contains(daHoanTatMaLuotKham),
                "Doctor queue must exclude HOAN_THANH visits");
        assertTrue(chinhXacPhamViHangDoi.stream().allMatch(item -> item.idBenhNhan() == patientId),
                "Exact-scope queue results must retain the generated patient identifier");
        assertTrue(khoLuuTru.getHangDoiBacSiDangHoatDong(ngayNghiepVu.minusDays(1), facilityId, departmentId).isEmpty(),
                "Doctor queue must exclude visits outside the current Ho Chi Minh business date");
        assertTrue(khoLuuTru.getHangDoiBacSiDangHoatDong(ngayNghiepVu, differentPositiveId(facilityId), departmentId).isEmpty(),
                "Doctor queue must exclude visits outside the exact facility");
        assertTrue(khoLuuTru.getHangDoiBacSiDangHoatDong(ngayNghiepVu, facilityId, differentPositiveId(departmentId)).isEmpty(),
                "Doctor queue must exclude visits outside the exact department");

        softDeleteGeneratedVisit(daXoaMaLuotKham, patientId);
        assertEquals(Set.of(sourceVisitId, maLuotDangKham, maLuotChoXetNghiem),
                visitIds(khoLuuTru.getHangDoiBacSiDangHoatDong(ngayNghiepVu, facilityId, departmentId)),
                "Doctor queue must exclude soft-deleted visits");

        softDeleteGeneratedPatient(patientId);
        assertTrue(khoLuuTru.getHangDoiBacSiDangHoatDong(ngayNghiepVu, facilityId, departmentId).isEmpty(),
                "Doctor queue must exclude visits whose generated patient is soft-deleted");
    }

    private static int cloneGeneratedVisit(int sourceVisitId, int patientId, String status, LocalDate date,
                                           List<Integer> generatedVisitIds)
            throws SQLException {
        String sql = "INSERT INTO LuotKham (maBenhNhan, maCoSo, maKhoa, maPhongKham, trangThai, soThuTu, "
                + "soThuTuDisplay, ngayKham, thoiGianTiepNhan, lyDoKham, doiTuongKham, loaiDangKyKham, "
                + "dnVnTien, createdBy) OUTPUT INSERTED.id SELECT maBenhNhan, maCoSo, maKhoa, maPhongKham, ?, "
                + "ISNULL(soThuTu,0)+1000, CONCAT(ISNULL(soThuTuDisplay,''), '-SYN'), ?, thoiGianTiepNhan, "
                + "lyDoKham, doiTuongKham, loaiDangKyKham, dnVnTien, createdBy FROM LuotKham "
                + "WHERE id=? AND maBenhNhan=? AND isDeleted=0";
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement(sql)) {
            cauLenh.setString(1, status);
            cauLenh.setObject(2, date);
            cauLenh.setInt(3, sourceVisitId);
            cauLenh.setInt(4, patientId);
            try (ResultSet ketQua = cauLenh.executeQuery()) {
                if (!ketQua.next()) throw new SQLException("Synthetic source visit was not available for queue fixture");
                int daTaoMaLuotKham = ketQua.getInt(1);
                generatedVisitIds.add(daTaoMaLuotKham);
                return daTaoMaLuotKham;
            }
        }
    }

    private static void updateGeneratedVisit(int visitId, int patientId, String status, LocalDate date)
            throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement(
                     "UPDATE LuotKham SET trangThai=?, ngayKham=? WHERE id=? AND maBenhNhan=? AND isDeleted=0")) {
            cauLenh.setString(1, status);
            cauLenh.setObject(2, date);
            cauLenh.setInt(3, visitId);
            cauLenh.setInt(4, patientId);
            assertEquals(1, cauLenh.executeUpdate(), "Expected to update exactly one generated visit fixture");
        }
    }

    private static void softDeleteGeneratedVisit(int visitId, int patientId) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement(
                     "UPDATE LuotKham SET isDeleted=1, deletedAt=SYSDATETIME(), deletedBy=NULL, version=version+1 "
                             + "WHERE id=? AND maBenhNhan=? AND isDeleted=0")) {
            cauLenh.setInt(1, visitId);
            cauLenh.setInt(2, patientId);
            assertEquals(1, cauLenh.executeUpdate(), "Expected to soft-delete exactly one generated visit fixture");
        }
    }

    private static void softDeleteGeneratedPatient(int patientId) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement(
                     "UPDATE BenhNhan SET isDeleted=1, deletedAt=SYSDATETIME(), deletedBy=NULL, version=version+1 "
                             + "WHERE id=? AND isDeleted=0")) {
            cauLenh.setInt(1, patientId);
            assertEquals(1, cauLenh.executeUpdate(), "Expected to soft-delete exactly the generated patient");
        }
    }

    private static Set<Integer> visitIds(List<TiepDonHangDoiMatHang> queue) {
        Set<Integer> ids = new HashSet<>();
        for (TiepDonHangDoiMatHang phanTu : queue) ids.add(phanTu.idLuotKham());
        return ids;
    }

    private static void assertQueueHasStatus(List<TiepDonHangDoiMatHang> queue, int visitId, String expectedStatus) {
        assertTrue(queue.stream().anyMatch(item -> item.idLuotKham() == visitId
                        && expectedStatus.equals(item.trangThai())),
                "Expected generated visit " + visitId + " with status " + expectedStatus + " in the doctor queue");
    }

    private static int differentPositiveId(int id) {
        return id == Integer.MAX_VALUE ? id - 1 : id + 1;
    }

    static DanhMucDichVu seededConsultation() throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement("""
                     SELECT TOP (1) id, tenDichVu FROM dbo.DanhMucDichVu
                     WHERE loaiDichVu IN ('KHAM', 'KHAM_BENH') AND hoatDong=1 AND isDeleted=0
                     ORDER BY id
                     """);
             ResultSet ketQua = cauLenh.executeQuery()) {
            assertTrue(ketQua.next(), "A seeded consultation service is required");
            var dichVu = new DanhMucDichVu();
            dichVu.setId(ketQua.getInt("id"));
            dichVu.setTenDichVu(ketQua.getString("tenDichVu"));
            return dichVu;
        }
    }

    private static void configureSyntheticDatabase(String databaseName) throws Exception {
        Properties cacThuocTinh = new Properties();
        try (InputStream dauVao = TiepDonSQLMayChuLuuTruTest.class.getClassLoader()
                .getResourceAsStream("db.properties")) {
            if (dauVao == null) {
                throw new IllegalStateException("Local classpath db.properties is required for the opt-in test");
            }
            cacThuocTinh.load(dauVao);
        }

        String url = cacThuocTinh.getProperty("db.url");
        String tenNguoiDung = cacThuocTinh.getProperty("db.username");
        String giaTriThongTinXacThuc = cacThuocTinh.getProperty("db." + "password");
        if (url == null || !url.toLowerCase(Locale.ROOT).startsWith("jdbc:sqlserver:")
                || tenNguoiDung == null || tenNguoiDung.isBlank() || giaTriThongTinXacThuc == null || giaTriThongTinXacThuc.isBlank()) {
            throw new IllegalStateException("Local classpath db.properties must contain SQL Server credentials");
        }

        Matcher boDoiChieu = TEN_CSDL_THAM_SO.matcher(url);
        String urlDich = boDoiChieu.find()
                ? boDoiChieu.replaceAll("$1" + Matcher.quoteReplacement(databaseName))
                : url + ";databaseName=" + databaseName;
        SqlConnection.setConnectionString("");
        SqlConnection.configure(urlDich, tenNguoiDung, giaTriThongTinXacThuc);
    }

    static PhienVongDoiDichVu syntheticLifecycle(SyntheticActor actor) {
        PhienVongDoiDichVu vongDoi = new PhienVongDoiDichVu(NguoiDungPhien.getInstance(),
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)), Clock.systemUTC(), RONG_KIEM_TOAN);
        String maPhien = UUID.randomUUID().toString();
        vongDoi.startSession(new DaHoanTatDangNhapPhien(actor.employeeId(), actor.username(), "Synthetic Reception",
                new RoleChoice(actor.roleId(), "RECEPTIONIST", "Synthetic Receptionist"),
                new WorkScopeChoice(actor.facilityId(), actor.facilityName(),
                        actor.departmentId(), actor.departmentName()),
                UUID.fromString(maPhien), Instant.now()));
        return vongDoi;
    }

    private static AuthorizationPorts authorizationPortsFor(PhienVongDoiDichVu lifecycle) {
        JdbcGiaoDichQuanLy quanLyGiaoDich = new JdbcGiaoDichQuanLy();
        JdbcConnectionProvider nguonKetNoi = new JdbcConnectionProvider(quanLyGiaoDich);
        NhanVienRepository cacNhanVien = new NhanVienRepository(nguonKetNoi);
        HeThongRepository heThong = new HeThongRepository(nguonKetNoi);
        return new AuthorizationPorts(new PhanQuyenDichVu(lifecycle, cacNhanVien, heThong), cacNhanVien, heThong);
    }

    static SyntheticActor createSyntheticActor(String suffix) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            try {
                int maVaiTro2 = queryRequiredInt(ketNoi,
                        "SELECT id FROM VaiTro WHERE isDeleted=0 AND tenVaiTro=N'RECEPTIONIST'");
                int maCoSo2;
                int maKhoa2;
                String tenCoSo2;
                String tenKhoa2;
                try (PreparedStatement cauLenh = ketNoi.prepareStatement(
                        "SELECT TOP 1 cs.id, cs.tenCoSo, k.id, k.tenKhoa FROM PhongKham p "
                                + "INNER JOIN Khoa k ON k.id=p.maKhoa "
                                + "INNER JOIN CoSo cs ON cs.id=k.maCoSo "
                                + "WHERE p.hoatDong=1 AND p.isDeleted=0 AND k.hoatDong=1 AND k.isDeleted=0 "
                                + "AND cs.hoatDong=1 AND cs.isDeleted=0 ORDER BY cs.id, k.id, p.id")) {
                    try (ResultSet ketQua = cauLenh.executeQuery()) {
                        if (!ketQua.next()) throw new AssertionError("No active seeded clinic room is available");
                        maCoSo2 = ketQua.getInt(1);
                        tenCoSo2 = ketQua.getString(2);
                        maKhoa2 = ketQua.getInt(3);
                        tenKhoa2 = ketQua.getString(4);
                    }
                }

                String ma = "SYNTH-RECEPTION-" + suffix;
                String tenNguoiDung = "synthetic-reception-" + suffix;
                int maNhanVien2;
                try (PreparedStatement cauLenh = ketNoi.prepareStatement(
                        "INSERT INTO NhanVien (maNhanVien, ho, ten, username, hoatDong, "
                                + "ngayVaoLam, createdBy) OUTPUT INSERTED.id VALUES (?, N'Synthetic', "
                                + "N'Reception', ?, 1, CAST(GETDATE() AS DATE), NULL)")) {
                    cauLenh.setString(1, ma);
                    cauLenh.setString(2, tenNguoiDung);
                    try (ResultSet ketQua = cauLenh.executeQuery()) {
                        if (!ketQua.next()) throw new SQLException("Synthetic employee insert returned no identifier");
                        maNhanVien2 = ketQua.getInt(1);
                    }
                }
                insertEmployeeAssignment(ketNoi, "NhanVienVaiTro", "maVaiTro", maNhanVien2, maVaiTro2);
                insertEmployeeAssignment(ketNoi, "PhanQuyenCoSo", "maCoSo", maNhanVien2, maCoSo2);
                insertEmployeeAssignment(ketNoi, "NhanVienKhoa", "maKhoa", maNhanVien2, maKhoa2);
                ketNoi.commit();
                return new SyntheticActor(maNhanVien2, tenNguoiDung, maVaiTro2, maCoSo2, tenCoSo2,
                        maKhoa2, tenKhoa2);
            } catch (SQLException | RuntimeException ex) {
                ketNoi.rollback();
                throw ex;
            }
        }
    }

    private static int queryRequiredInt(Connection connection, String sql) throws SQLException {
        try (PreparedStatement cauLenh = connection.prepareStatement(sql);
             ResultSet ketQua = cauLenh.executeQuery()) {
            if (!ketQua.next()) throw new SQLException("Required seeded authorization record is missing");
            return ketQua.getInt(1);
        }
    }

    private static void insertEmployeeAssignment(Connection connection, String table, String scopeColumn,
                                                 int employeeId, int scopeId) throws SQLException {
        String sql = "INSERT INTO " + table + " (maNhanVien, " + scopeColumn + ") VALUES (?, ?)";
        try (PreparedStatement cauLenh = connection.prepareStatement(sql)) {
            cauLenh.setInt(1, employeeId);
            cauLenh.setInt(2, scopeId);
            cauLenh.executeUpdate();
        }
    }

    static void softDeleteGeneratedEmployee(int employeeId) throws SQLException {
        if (employeeId <= 0) return;
        try (Connection ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            try {
                for (String bang : List.of("NhanVienVaiTro", "PhanQuyenCoSo", "NhanVienKhoa")) {
                    try (PreparedStatement cauLenh = ketNoi.prepareStatement(
                            "UPDATE " + bang + " SET isDeleted=1, deletedAt=SYSDATETIME(), deletedBy=NULL, "
                                    + "version=version+1 WHERE maNhanVien=? AND isDeleted=0")) {
                        cauLenh.setInt(1, employeeId);
                        cauLenh.executeUpdate();
                    }
                }
                try (PreparedStatement cauLenh = ketNoi.prepareStatement(
                        "UPDATE NhanVien SET isDeleted=1, deletedAt=SYSDATETIME(), deletedBy=NULL, "
                                + "version=version+1 WHERE id=? AND isDeleted=0")) {
                    cauLenh.setInt(1, employeeId);
                    cauLenh.executeUpdate();
                }
                ketNoi.commit();
            } catch (SQLException | RuntimeException ex) {
                ketNoi.rollback();
                throw ex;
            }
        }
    }

    record SyntheticActor(int employeeId, String username, int roleId,
                                  int facilityId, String facilityName,
                                  int departmentId, String departmentName) {}

    private record AuthorizationPorts(PhanQuyenDichVu authorization, NhanVienRepository employees,
                                      HeThongRepository system) {}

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

    private static BenhNhanSearchMatHang findByCccd(List<BenhNhanSearchMatHang> matches, int patientId) {
        return matches.stream().filter(match -> match.benhNhan().getId() == patientId).findFirst()
                .orElseThrow(() -> new AssertionError("Registered patient was not found by CCCD"));
    }

    private static void assertPatientAndInsurance(BenhNhan actualPatient, BaoHiem actualInsurance,
                                                  BenhNhan expectedPatient, BaoHiem expectedInsurance) {
        assertEquals(expectedPatient.getHo(), actualPatient.getHo(), "Patient family name did not persist");
        assertEquals(expectedPatient.getTen(), actualPatient.getTen(), "Patient given name did not persist");
        assertEquals(expectedPatient.getNgaySinh(), actualPatient.getNgaySinh(), "Patient birth date did not persist");
        assertEquals(expectedPatient.getGioiTinh(), actualPatient.getGioiTinh(), "Patient gender did not persist");
        // Dùng phép khẳng định boolean để giá trị số điện thoại nhập vào không xuất hiện trong thông tin lỗi.
        assertTrue(expectedPatient.getDienThoai().equals(actualPatient.getDienThoai()),
                "Canonical patient phone and its entered prefix did not persist");
        assertEquals(expectedPatient.getEmail(), actualPatient.getEmail(), "Patient email did not persist");
        assertEquals(expectedPatient.getSoCCCD(), actualPatient.getSoCCCD(), "Patient CCCD did not persist");
        assertEquals(expectedPatient.getDiaChi(), actualPatient.getDiaChi(), "Patient address did not persist");
        assertEquals(expectedPatient.getSoNhaThonPho(), actualPatient.getSoNhaThonPho(),
                "Patient street/neighborhood did not persist");
        assertEquals(expectedPatient.getNoiSinh(), actualPatient.getNoiSinh(), "Patient birthplace did not persist");
        assertEquals(expectedPatient.getNgayCapCCCD(), actualPatient.getNgayCapCCCD(),
                "Patient CCCD issue date did not persist");
        assertEquals(expectedPatient.getNoiCapCCCD(), actualPatient.getNoiCapCCCD(),
                "Patient CCCD issue place did not persist");
        assertEquals(expectedPatient.getNoiLamViec(), actualPatient.getNoiLamViec(),
                "Patient workplace did not persist");
        assertEquals(expectedPatient.getNgheNghiep(), actualPatient.getNgheNghiep(),
                "Patient occupation did not persist");
        assertEquals(expectedPatient.getDanToc(), actualPatient.getDanToc(), "Patient ethnicity did not persist");
        assertEquals(expectedPatient.getQuocTich(), actualPatient.getQuocTich(),
                "Patient nationality did not persist");
        assertEquals(expectedPatient.getMaTinh(), actualPatient.getMaTinh(), "Patient province code did not persist");
        assertEquals(expectedPatient.getMaHuyen(), actualPatient.getMaHuyen(),
                "Patient district code did not persist");
        assertEquals(expectedPatient.getMaXa(), actualPatient.getMaXa(), "Patient ward code did not persist");
        assertEquals(expectedPatient.getNguoiLienHeTen(), actualPatient.getNguoiLienHeTen(),
                "Patient contact name did not persist");
        assertTrue(expectedPatient.getNguoiLienHeDienThoai().equals(actualPatient.getNguoiLienHeDienThoai()),
                "Canonical emergency contact phone and its entered prefix did not persist");

        assertNotNull(actualInsurance, "BHYT card was not returned with the patient");
        assertEquals(expectedInsurance.getLoaiBaoHiem(), actualInsurance.getLoaiBaoHiem(),
                "Insurance type was not persisted");
        assertEquals(expectedInsurance.getSoBaoHiem(), actualInsurance.getSoBaoHiem(),
                "BHYT number did not persist");
        assertEquals(expectedInsurance.getNgayBatDau(), actualInsurance.getNgayBatDau(),
                "BHYT start date did not persist");
        assertEquals(expectedInsurance.getNgayHetHan(), actualInsurance.getNgayHetHan(),
                "BHYT expiry date did not persist");
        assertEquals(expectedInsurance.getMucHuong(), actualInsurance.getMucHuong(),
                "BHYT coverage did not persist");
        assertEquals(expectedInsurance.getMaNoiSong(), actualInsurance.getMaNoiSong(),
                "Insurance living-area code did not persist");
        assertEquals(expectedInsurance.getMaNoiDangKyKCB(), actualInsurance.getMaNoiDangKyKCB(),
                "Insurance facility code did not persist");
        assertEquals(expectedInsurance.getNoiDangKyKCB(), actualInsurance.getNoiDangKyKCB(),
                "Insurance facility name did not persist");
        assertEquals(expectedInsurance.getDiaChiThe(), actualInsurance.getDiaChiThe(),
                "Insurance address did not persist");
        assertEquals(expectedInsurance.isDungTuyen(), actualInsurance.isDungTuyen(),
                "Insurance route status did not persist");
        assertEquals(expectedInsurance.isCoGiayKhaiSinh(), actualInsurance.isCoGiayKhaiSinh(),
                "Insurance birth-certificate flag did not persist");
        assertEquals(expectedInsurance.isKhongGiuThe(), actualInsurance.isKhongGiuThe(),
                "Insurance card-retention flag did not persist");
        assertEquals(expectedInsurance.isMienCungChiTra(), actualInsurance.isMienCungChiTra(),
                "Insurance copay-exemption flag did not persist");
        assertEquals(expectedInsurance.getNgayMienCungChiTra(), actualInsurance.getNgayMienCungChiTra(),
                "Insurance copay-exemption date did not persist");
        assertEquals(expectedInsurance.getNgayDu5NamLienTuc(), actualInsurance.getNgayDu5NamLienTuc(),
                "Insurance five-year date did not persist");
    }

    private static <T> T onEdt(Callable<T> action) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) return action.call();
        AtomicReference<T> ketQua = new AtomicReference<>();
        AtomicReference<Throwable> thatBai = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                ketQua.set(action.call());
            } catch (Exception ex) {
                thatBai.set(ex);
            } catch (Error ex) {
                thatBai.set(ex);
            }
        });
        Throwable ex = thatBai.get();
        if (ex instanceof Exception ngoaiLe) throw ngoaiLe;
        if (ex instanceof Error loi) throw loi;
        if (ex != null) throw new IllegalStateException(ex);
        return ketQua.get();
    }

    private static void setText(DangKyKhamBenhBieuMau form, String fieldName, String value)
            throws ReflectiveOperationException {
        field(form, fieldName, JTextField.class).setText(value);
    }

    private static void setCombo(DangKyKhamBenhBieuMau form, String fieldName, String value)
            throws ReflectiveOperationException {
        field(form, fieldName, JComboBox.class).setSelectedItem(value);
    }

    private static void setCheckBox(DangKyKhamBenhBieuMau form, String fieldName, boolean value)
            throws ReflectiveOperationException {
        field(form, fieldName, JCheckBox.class).setSelected(value);
    }

    private static <T> T field(DangKyKhamBenhBieuMau form, String fieldName, Class<T> type)
            throws ReflectiveOperationException {
        Field truong = DangKyKhamBenhBieuMau.class.getDeclaredField(fieldName);
        truong.setAccessible(true);
        return type.cast(truong.get(form));
    }

    private static void assertQueueContains(List<TiepDonHangDoiMatHang> queue, int visitId, int patientId) {
        assertTrue(queue.stream().anyMatch(item -> item.idLuotKham() == visitId && item.idBenhNhan() == patientId),
                "Registered visit was not present in the reception queue");
    }

    private static void assertActiveFacilityLink(int patientId, int facilityId, int actorId) throws SQLException {
        try (Connection ketNoi = SqlConnection.getConnection();
             PreparedStatement cauLenh = ketNoi.prepareStatement(
                     "SELECT COUNT(*), MIN(createdBy) FROM BenhNhanCoSo "
                             + "WHERE maBenhNhan=? AND maCoSo=? AND isDeleted=0")) {
            cauLenh.setInt(1, patientId);
            cauLenh.setInt(2, facilityId);
            try (var ketQua = cauLenh.executeQuery()) {
                assertTrue(ketQua.next());
                assertEquals(1, ketQua.getInt(1),
                        "Registration must leave exactly one active link to the selected facility");
                assertEquals(actorId, ketQua.getInt(2),
                        "The active patient-facility link must record the authenticated actor");
            }
        }
    }

    private static void softDeleteGeneratedRecords(int patientId, int cardId, List<Integer> visitIds)
            throws SQLException {
        if (patientId <= 0) return;

        try (Connection ketNoi = SqlConnection.getConnection()) {
            ketNoi.setAutoCommit(false);
            try {
                for (int maLuotKham : visitIds) {
                    softDeleteGeneratedRecord(ketNoi, "LuotKham", maLuotKham, patientId);
                }
                softDeleteGeneratedRecord(ketNoi, "BaoHiem", cardId, patientId);
                try (PreparedStatement cauLenh = ketNoi.prepareStatement(
                        "UPDATE BenhNhanCoSo SET isDeleted=1, deletedAt=SYSDATETIME(), deletedBy=NULL, "
                                + "version=version+1 WHERE maBenhNhan=? AND isDeleted=0")) {
                    cauLenh.setInt(1, patientId);
                    cauLenh.executeUpdate();
                }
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
}

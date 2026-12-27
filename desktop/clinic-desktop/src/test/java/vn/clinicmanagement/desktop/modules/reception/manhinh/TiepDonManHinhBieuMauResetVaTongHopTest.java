package vn.clinicmanagement.desktop.modules.reception.manhinh;

import vn.clinicmanagement.desktop.modules.reception.TiepDonKiemThuDuLieu;

import vn.clinicmanagement.desktop.modules.reception.dangky.DangKyKhamNhapLieuNgoaiLe;
import vn.clinicmanagement.desktop.modules.reception.thongbao.TiepDonManHinhThongBaoChinhSach;

import vn.clinicmanagement.desktop.modules.reception.dangky.DangKyKhamBenhBieuMau;

import vn.clinicmanagement.desktop.modules.reception.giaodien.YTeBatLenBoChon;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.RoleChoice;
import vn.clinicmanagement.application.auth.model.DaXacThucNguoiDung.WorkScopeChoice;
import vn.clinicmanagement.application.auth.model.DaHoanTatDangNhapPhien;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.reception.queue.PhongKhamPhongHangDoiTongHop;
import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongHandler;
import vn.clinicmanagement.application.reception.get.GetTiepDonHangDoiHandler;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonHangDoiRepository;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanCommand;
import vn.clinicmanagement.application.session.PhienHetGioChinhSach;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.domain.common.enums.DoiTuongKham;
import vn.clinicmanagement.domain.common.enums.GioiTinh;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TimeZone;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TiepDonManHinhBieuMauResetVaTongHopTest {
    private static final RoleChoice VAI_TRO = new RoleChoice(10, "RECEPTIONIST", "Tiếp đón mẫu");
    private static final WorkScopeChoice PHAM_VI = new WorkScopeChoice(1, "Cơ sở mẫu", 2, "Khoa mẫu");
    private static final int MA_NHAN_VIEN = 101;
    private static final Clock PHIEN_DONG_HO = Clock.fixed(Instant.parse("2026-11-07T08:00:00Z"), ZoneOffset.UTC);

    private final NguoiDungPhien phienThanhVien = NguoiDungPhien.getInstance();
    private final UUID maPhienThanhVien = UUID.randomUUID();
    private final SyntheticQueue hangDoiThanhVien = new SyntheticQueue();
    private volatile boolean thatBaiPhongDanhMuc;
    private PhienVongDoiDichVu vongDoiThanhVien;
    private DangKyKhamBenhManHinh bangDieuKhienThanhVien;

    @BeforeAll
    static void configureHeadlessMode() {
        System.setProperty("java.awt.headless", "true");
    }

    @BeforeEach
    void setUp() throws Exception {
        phienThanhVien.clearSession();
        IKiemToanWriteRepository kiemToan = new IKiemToanWriteRepository() {
            @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
            @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {}
            @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
            @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
        };
        vongDoiThanhVien = new PhienVongDoiDichVu(phienThanhVien,
                new PhienHetGioChinhSach(Duration.ofMinutes(15), Duration.ofHours(12)),
                PHIEN_DONG_HO, kiemToan, Runnable::run);
        vongDoiThanhVien.startSession(new DaHoanTatDangNhapPhien(MA_NHAN_VIEN, "reception.test", "Nhân viên mẫu",
                VAI_TRO, PHAM_VI, maPhienThanhVien, PHIEN_DONG_HO.instant()));
        PhanQuyenDichVu phanQuyen = syntheticAuthorization(vongDoiThanhVien);
        GetTiepDonHangDoiHandler boXuLyHangDoi = new GetTiepDonHangDoiHandler(hangDoiThanhVien, phanQuyen, kiemToan);
        GetHoatDongTiepDonPhongHandler boXuLyCacPhong = new GetHoatDongTiepDonPhongHandler(
                syntheticRoomsRepository(), phanQuyen, kiemToan);
        SwingUtilities.invokeAndWait(() -> bangDieuKhienThanhVien = new DangKyKhamBenhManHinh(
                boXuLyHangDoi, boXuLyCacPhong, null, null, vongDoiThanhVien));
        SwingUtilities.invokeAndWait(() -> TiepDonKiemThuDuLieu.loadService(bangDieuKhienThanhVien));
    }

    @AfterEach
    void tearDown() throws Exception {
        try {
            if (bangDieuKhienThanhVien != null) SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::destroy);
        } finally {
            phienThanhVien.clearSession();
        }
    }

    @Test
    void toolbarNewClearsSelectedPatientAndRestoresDefaults() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            selectPatientAndChangeVisitDefaults();
            clickNew(bangDieuKhienThanhVien.getTopToolbar());
            assertFormReset();
        });
    }

    @Test
    void footerNewClearsSelectedPatientAndRestoresDefaults() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            selectPatientAndChangeVisitDefaults();
            clickNew(((BorderLayout) bangDieuKhienThanhVien.getLayout()).getLayoutComponent(BorderLayout.SOUTH));
            assertFormReset();
        });
    }

    @Test
    void logoutClearsSelectedPatientAndRestoresDefaults() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            selectPatientAndChangeVisitDefaults();
            assertTrue(bangDieuKhienThanhVien.isFormEditable());
            vongDoiThanhVien.logout();
            assertFormReset();
            assertFalse(bangDieuKhienThanhVien.isFormEditable());
        });
    }

    @Test
    void refreshPopulatesBothEmptyRoomTablesAndClearsThemOnEmptySnapshot() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(2, roomTables().size());
            roomTables().forEach(table -> assertEquals(0, table.getRowCount()));
        });

        hangDoiThanhVien.cacPhongThanhVien = List.of(
                new PhongKhamPhongHangDoiTongHop(71, "Phòng mẫu A", "Khoa mẫu", 8, 5, 2),
                new PhongKhamPhongHangDoiTongHop(72, "Phòng mẫu B", "Khoa mẫu", 6, 3, 1));
        refreshAndWait();
        SwingUtilities.invokeAndWait(() -> {
            List<JTable> cacBang = roomTables();
            assertRoomRow(cacBang.get(0), "Phòng mẫu A", 8, 5, 2);
            assertRoomRow(cacBang.get(1), "Phòng mẫu B", 6, 3, 1);
        });

        hangDoiThanhVien.cacPhongThanhVien = List.of();
        refreshAndWait();
        SwingUtilities.invokeAndWait(() -> roomTables().forEach(table -> assertEquals(0, table.getRowCount())));
    }

    @Test
    void failedQueueRefreshClearsPreviouslyDisplayedRoomSummaries() throws Exception {
        hangDoiThanhVien.cacPhongThanhVien = List.of(
                new PhongKhamPhongHangDoiTongHop(71, "Phòng mẫu A", "Khoa mẫu", 8, 5, 2),
                new PhongKhamPhongHangDoiTongHop(72, "Phòng mẫu B", "Khoa mẫu", 6, 3, 1));
        refreshAndWait();
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(1, roomTables().get(0).getRowCount());
            assertEquals(1, roomTables().get(1).getRowCount());
        });

        hangDoiThanhVien.thatBaiHangDoi = true;
        refreshAndWait();
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(0, roomTables().get(0).getRowCount());
            assertEquals(0, roomTables().get(1).getRowCount());
            assertEquals(TiepDonManHinhThongBaoChinhSach.THONG_BAO_TIEP_DON_HANG_DOI_THAT_BAI, bangDieuKhienThanhVien.getLastErrorMessage());
        });
    }

    @Test
    void refreshReportsSafeMessageWhenQueueResultFails() throws Exception {
        hangDoiThanhVien.thatBaiHangDoi = true;
        refreshAndWait();
        SwingUtilities.invokeAndWait(() ->
                assertEquals(TiepDonManHinhThongBaoChinhSach.THONG_BAO_TIEP_DON_HANG_DOI_THAT_BAI, bangDieuKhienThanhVien.getLastErrorMessage()));
    }

    @Test
    void refreshReportsSafeMessageWhenRoomsResultFails() throws Exception {
        thatBaiPhongDanhMuc = true;
        refreshAndWait();
        SwingUtilities.invokeAndWait(() ->
                assertEquals(TiepDonManHinhThongBaoChinhSach.THONG_BAO_PHONG_DANH_MUC_THAT_BAI, bangDieuKhienThanhVien.getLastErrorMessage()));
    }

    @Test
    void refreshQueriesTheClinicDateAcrossMidnightWithUtcJvmAndClock() throws Exception {
        TimeZone truoc = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
            assertQueryDate("2026-11-07T16:59:59Z", LocalDate.of(2026, 11, 7));
            assertQueryDate("2026-11-07T17:00:00Z", LocalDate.of(2026, 11, 8));
        } finally {
            TimeZone.setDefault(truoc);
        }
    }

    private void selectPatientAndChangeVisitDefaults() {
        PhongKham macDinhPhong = new PhongKham();
        macDinhPhong.setId(71);
        macDinhPhong.setTenPhong("Phòng mẫu A");
        PhongKham khacPhong = new PhongKham();
        khacPhong.setId(72);
        khacPhong.setTenPhong("Phòng mẫu B");
        bangDieuKhienThanhVien.updateTiepDonDangKyKhamPhongDangHoatDong(List.of(macDinhPhong, khacPhong));

        BenhNhan benhNhan = new BenhNhan();
        benhNhan.setId(51);
        benhNhan.setTen("Người bệnh mẫu");
        benhNhan.setNgaySinh(java.time.LocalDate.of(1990, 1, 1));
        benhNhan.setGioiTinh(GioiTinh.M);
        benhNhan.setDanToc("Dân tộc mẫu");
        benhNhan.setQuocTich("Quốc tịch mẫu");
        benhNhan.setDiaChi("Địa chỉ mẫu");
        BaoHiem baoHiem = new BaoHiem();
        baoHiem.setMucHuong(80);
        baoHiem.setSoBaoHiem("TEST-BHYT-51");
        baoHiem.setNgayHetHan(java.time.LocalDate.of(2030, 12, 31));
        baoHiem.setDiaChiThe("Địa chỉ thẻ mẫu");

        DangKyKhamBenhBieuMau bieuMau = bangDieuKhienThanhVien.getFormPanel();
        bieuMau.selectTiepDonBieuMauBenhNhan(benhNhan, baoHiem);
        comboStartingWith("Khám bệnh").setSelectedItem("Tái khám");
        comboStartingWith("Viện phí").setSelectedItem("BHYT");
        components(bieuMau, YTeBatLenBoChon.class).stream()
                .filter(chooser -> macDinhPhong.getTenPhong().equals(chooser.getText()))
                .findFirst().orElseThrow().setText(khacPhong.getTenPhong());
        RegisterBenhNhanCommand daChon = formCommand();
        assertEquals(51, daChon.benhNhan().getId());
        assertEquals(72, daChon.idPhong());
        assertEquals("Tái khám", daChon.loaiDangKy());
        assertEquals(DoiTuongKham.BHYT, daChon.loaiBenTra());
        assertEquals(80, daChon.baoHiem().getMucHuong());
    }

    private void assertFormReset() {
        assertNull(TiepDonKiemThuDuLieu.value(bangDieuKhienThanhVien.getFormPanel(), "maBenhNhanThanhVien2"));
        assertEquals("", TiepDonKiemThuDuLieu.text(bangDieuKhienThanhVien.getFormPanel(), "txtTiepDonDangKyKhamBenhHoTen"));
        assertEquals("", ((JLabel)TiepDonKiemThuDuLieu.value(bangDieuKhienThanhVien.getFormPanel(), "lblTiepDonDangKyKhamBenhDiaChi")).getText());
        assertThrows(vn.clinicmanagement.desktop.modules.reception.dangky.DangKyKhamNhapLieuNgoaiLe.class, this::formCommand);
        TiepDonKiemThuDuLieu.fillRequired(bangDieuKhienThanhVien.getFormPanel());
        RegisterBenhNhanCommand cleared = formCommand();
        assertNull(cleared.benhNhan().getId());
        assertEquals(GioiTinh.F, cleared.benhNhan().getGioiTinh());
        assertEquals("Kinh", cleared.benhNhan().getDanToc());
        assertEquals("Việt nam", cleared.benhNhan().getQuocTich());
        assertEquals(5, comboStartingWith("Kinh").getItemCount());
        assertEquals(2, comboStartingWith("Việt nam").getItemCount());
        assertNull(cleared.baoHiem());
        assertEquals(71, cleared.idPhong());
        assertEquals("Khám bệnh", cleared.loaiDangKy());
        assertEquals(DoiTuongKham.THU_PHI, cleared.loaiBenTra());
        assertTrue(components(bangDieuKhienThanhVien.getFormPanel(), JTextField.class).stream()
                .anyMatch(field -> field.getText().matches("\\d{2}:\\d{2} \\d{2}/\\d{2}/\\d{4}")),
                "The reset should restore the registration timestamp");
    }

    private RegisterBenhNhanCommand formCommand() {
        return bangDieuKhienThanhVien.getFormPanel().toRegisterCommand(
                new PhanQuyenNguCanh(MA_NHAN_VIEN, VAI_TRO.id(), VAI_TRO.ma(),
                        PHAM_VI.idCoSo(), PHAM_VI.idKhoa(), maPhienThanhVien),
                new KiemToanTacNhanNguCanh(MA_NHAN_VIEN, VAI_TRO.id(), VAI_TRO.ma(),
                        PHAM_VI.idCoSo(), PHAM_VI.idKhoa(), "SYNTHETIC-01", UUID.randomUUID()));
    }

    private JComboBox<?> comboStartingWith(String firstItem) {
        return components(bangDieuKhienThanhVien.getFormPanel(), JComboBox.class).stream()
                .filter(combo -> firstItem.equals(combo.getItemAt(0)))
                .findFirst().orElseThrow();
    }

    private static void clickNew(Component bar) {
        components(bar, JButton.class).stream()
                .filter(button -> button.getText() != null && button.getText().contains("Bệnh Nhân Mới"))
                .findFirst().orElseThrow().doClick(0);
    }

    private List<JTable> roomTables() {
        // Chỉ hai lưới phòng đầu hiển thị phần tổng hợp. Lưới thứ ba chỉ để trang trí.
        return components(bangDieuKhienThanhVien.getStatusPanel(), JTable.class).stream()
                .filter(table -> table.getColumnCount() == 4)
                .limit(2)
                .toList();
    }

    private static void assertRoomRow(JTable table, String name, int registered, int waiting, int examining) {
        assertEquals(1, table.getRowCount());
        assertEquals(name, table.getValueAt(0, 0));
        assertEquals(registered, table.getValueAt(0, 1));
        assertEquals(waiting, table.getValueAt(0, 2));
        assertEquals(examining, table.getValueAt(0, 3));
    }

    private void assertQueryDate(String instant, LocalDate expected) throws Exception {
        SwingUtilities.invokeAndWait(() -> bangDieuKhienThanhVien.setQueueClock(Clock.fixed(Instant.parse(instant), ZoneOffset.UTC)));
        refreshAndWait();
        assertEquals(expected, hangDoiThanhVien.ngayHangDoi);
        assertEquals(expected, hangDoiThanhVien.ngayTongHop);
    }

    private void refreshAndWait() throws Exception {
        SwingUtilities.invokeAndWait(bangDieuKhienThanhVien::refreshData);
        long hanChot = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (bangDieuKhienThanhVien.getInFlightWorkersCount() > 0 && System.nanoTime() < hanChot) {
            Thread.sleep(10);
        }
        assertEquals(0, bangDieuKhienThanhVien.getInFlightWorkersCount(), "Refresh worker did not finish");
        SwingUtilities.invokeAndWait(() -> {});
    }

    private static <T extends Component> List<T> components(Component root, Class<T> type) {
        List<T> matches = new ArrayList<>();
        if (type.isInstance(root)) matches.add(type.cast(root));
        if (root instanceof Container khungChua) {
            for (Component con : khungChua.getComponents()) {
                matches.addAll(components(con, type));
            }
        }
        return matches;
    }

    private static PhanQuyenDichVu syntheticAuthorization(PhienVongDoiDichVu lifecycle) {
        NhanVien nhanVien = new NhanVien();
        nhanVien.setId(MA_NHAN_VIEN);
        nhanVien.setHoatDong(true);
        VaiTro vaiTro = new VaiTro();
        vaiTro.setId(VAI_TRO.id());
        vaiTro.setTenVaiTro(VAI_TRO.ma());
        NhanVienWorkPhamVi phamVi = new NhanVienWorkPhamVi(
                PHAM_VI.idCoSo(), PHAM_VI.tenCoSo(), PHAM_VI.idKhoa(), PHAM_VI.tenKhoa());
        INhanVienRepository cacNhanVien = (INhanVienRepository) Proxy.newProxyInstance(
                INhanVienRepository.class.getClassLoader(), new Class<?>[]{INhanVienRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "findTheoId" -> Optional.of(nhanVien);
                    case "getVaiTroDaPhanCong" -> List.of(vaiTro);
                    case "getPhamViLamViecDaPhanCong" -> List.of(phamVi);
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        MaTranPhanQuyen capQuyen = new MaTranPhanQuyen();
        capQuyen.setMaVaiTro(VAI_TRO.id());
        capQuyen.setPhanHe("TIEP_DON");
        capQuyen.setHanhDong(HanhDongQuyen.XEM);
        capQuyen.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
        capQuyen.setDuocPhep(true);
        MaTranPhanQuyen danhMucCapQuyen = new MaTranPhanQuyen();
        danhMucCapQuyen.setMaVaiTro(VAI_TRO.id());
        danhMucCapQuyen.setPhanHe("DANH_MUC");
        danhMucCapQuyen.setHanhDong(HanhDongQuyen.XEM);
        danhMucCapQuyen.setPhamViDuLieu(PhamViDuLieu.KHOA_PHONG);
        danhMucCapQuyen.setDuocPhep(true);
        IHeThongRepository heThong = new IHeThongRepository() {
            @Override public List<MaTranPhanQuyen> getMaTranQuyenTheoVaiTro(int roleId) {
                return List.of(capQuyen, danhMucCapQuyen);
            }
            @Override public Optional<String> getGiaTriThamSoHeThong(String key) { return Optional.empty(); }
        };
        return new PhanQuyenDichVu(lifecycle, cacNhanVien, heThong);
    }

    private IPhongKhamRepository syntheticRoomsRepository() {
        return (IPhongKhamRepository) Proxy.newProxyInstance(
                IPhongKhamRepository.class.getClassLoader(), new Class<?>[]{IPhongKhamRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getPhongDangHoatDongTrongPhamVi" -> {
                        if (thatBaiPhongDanhMuc) throw new IllegalStateException("Synthetic room catalog failure");
                        yield List.of();
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static final class SyntheticQueue implements ITiepDonHangDoiRepository {
        private volatile List<PhongKhamPhongHangDoiTongHop> cacPhongThanhVien = List.of();
        private volatile LocalDate ngayHangDoi;
        private volatile LocalDate ngayTongHop;
        private volatile boolean thatBaiHangDoi;

        @Override
        public LuotKham dangKyLuotKham(int patientId, int facilityId, int departmentId, int roomId,
                                      String registrationType, String reason, DoiTuongKham payerType,
                                      boolean priority, int createdBy) {
            throw new UnsupportedOperationException("Refresh tests only read the synthetic queue");
        }

        @Override
        public List<TiepDonHangDoiMatHang> getHangDoiTiepDon(LocalDate date, int facilityId, int departmentId) {
            if (thatBaiHangDoi) throw new IllegalStateException("Synthetic reception queue failure");
            ngayHangDoi = date;
            return List.of();
        }

        @Override
        public List<PhongKhamPhongHangDoiTongHop> getTongHopPhongKhamTheoNgay(LocalDate date, int facilityId, int departmentId) {
            ngayTongHop = date;
            return cacPhongThanhVien;
        }
    }
}

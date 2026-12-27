package vn.clinicmanagement.desktop.modules.reception.dangky;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanCommand;
import vn.clinicmanagement.domain.common.enums.GioiTinh;
import vn.clinicmanagement.domain.common.enums.LoaiBaoHiem;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.patient.BaoHiem;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.service.DanhMucDichVu;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class BenhNhanDangKyBieuMauManHinhTest {
    private static final PhanQuyenNguCanh PHAN_QUYEN =
            new PhanQuyenNguCanh(10, 20, "RECEPTION", 30, 40, UUID.randomUUID());
    private static final KiemToanTacNhanNguCanh KIEM_TOAN =
            new KiemToanTacNhanNguCanh(10, 20, "RECEPTION", 30, 40, "test-workstation", UUID.randomUUID());

    @Test
    void extractsRegistrationCommandAndBindsDemographicsAndInsurance() throws Exception {
        RegisterBenhNhanCommand lenh = onEdt(() -> {
            DangKyKhamBenhBieuMau bangDieuKhien = createPanelWithRoom();
            BenhNhan benhNhan = syntheticPatient();
            BaoHiem baoHiem = syntheticInsurance();
            bangDieuKhien.selectTiepDonBieuMauBenhNhan(benhNhan, baoHiem);
            return bangDieuKhien.toRegisterCommand(PHAN_QUYEN, KIEM_TOAN);
        });

        assertEquals(7, lenh.idPhong());
        assertEquals("Khám bệnh", lenh.loaiDangKy());
        assertEquals(10, lenh.nguoiTao());
        assertEquals(51, lenh.benhNhan().getId());
        assertEquals("PAT-00051", lenh.benhNhan().getMaBenhNhanFormat());
        assertEquals("Nguyễn Văn", lenh.benhNhan().getHo());
        assertEquals("An", lenh.benhNhan().getTen());
        assertEquals(GioiTinh.F, lenh.benhNhan().getGioiTinh());
        assertEquals(LocalDate.of(1990, 4, 12), lenh.benhNhan().getNgaySinh());
        assertEquals("Bắc Ninh", lenh.benhNhan().getNoiSinh());
        assertEquals("12 phố Tổng hợp", lenh.benhNhan().getSoNhaThonPho());
        assertEquals("PATIENT-ADDRESS", lenh.benhNhan().getDiaChi());
        assertEquals("0912345678", lenh.benhNhan().getDienThoai());
        assertEquals("patient@example.test", lenh.benhNhan().getEmail());
        assertEquals("Việt Nam", lenh.benhNhan().getQuocTich());
        assertEquals("123456789012345", lenh.benhNhan().getSoCCCD());
        assertEquals(LocalDate.of(2020, 2, 3), lenh.benhNhan().getNgayCapCCCD());
        assertEquals("Công an", lenh.benhNhan().getNoiCapCCCD());
        assertEquals("Bệnh viện", lenh.benhNhan().getNoiLamViec());
        assertNotNull(lenh.baoHiem());
        assertEquals("AB1234567890123", lenh.baoHiem().getSoBaoHiem());
        assertEquals("K1", lenh.baoHiem().getMaNoiSong());
        assertEquals("01-002", lenh.baoHiem().getMaNoiDangKyKCB());
        assertEquals("Bệnh viện huyện", lenh.baoHiem().getNoiDangKyKCB());
        assertEquals(LocalDate.of(2024, 1, 1), lenh.baoHiem().getNgayBatDau());
        assertEquals(LocalDate.of(2024, 12, 31), lenh.baoHiem().getNgayHetHan());
        assertEquals(80, lenh.baoHiem().getMucHuong());
        assertTrue(lenh.baoHiem().isCoGiayKhaiSinh());
        assertTrue(lenh.baoHiem().isKhongGiuThe());
        assertTrue(lenh.baoHiem().isMienCungChiTra());
        assertEquals(LocalDate.of(2024, 2, 1), lenh.baoHiem().getNgayMienCungChiTra());
        assertEquals(LocalDate.of(2024, 3, 1), lenh.baoHiem().getNgayDu5NamLienTuc());
    }

    @Test
    void rejectsImpossibleInsuranceStartAndEndDates() throws Exception {
        onEdt(() -> {
            DangKyKhamBenhBieuMau bangDieuKhien = createPanelWithRoom();
            bangDieuKhien.selectTiepDonBieuMauBenhNhan(syntheticPatient(), syntheticInsurance());

            editInsuranceDate(bangDieuKhien, 0, "31", "04", "2026");
            assertThrows(IllegalArgumentException.class,
                    () -> bangDieuKhien.toRegisterCommand(PHAN_QUYEN, KIEM_TOAN));

            editInsuranceDate(bangDieuKhien, 0, "01", "01", "2024");
            editInsuranceDate(bangDieuKhien, 1, "29", "02", "2025");
            assertThrows(IllegalArgumentException.class,
                    () -> bangDieuKhien.toRegisterCommand(PHAN_QUYEN, KIEM_TOAN));
            return null;
        });
    }

    @Test
    void mapsOtherGenderAndLegacyComboValuesAndAcceptsExplicitEdits() throws Exception {
        onEdt(() -> {
            DangKyKhamBenhBieuMau bangDieuKhien = createPanelWithRoom();
            BenhNhan benhNhan = syntheticPatient();
            benhNhan.setGioiTinh(GioiTinh.O);
            benhNhan.setDanToc("Legacy ethnicity");
            benhNhan.setQuocTich("Legacy nationality");
            benhNhan.setMaTinh("TINH-01");
            benhNhan.setMaHuyen("HUYEN-01");
            benhNhan.setNguoiLienHeTen("Synthetic Contact");
            benhNhan.setNguoiLienHeDienThoai("legacy extension 42");
            BaoHiem baoHiem = syntheticInsurance();
            baoHiem.setLoaiBaoHiem(LoaiBaoHiem.BAO_HIEM_TAI_NAN);
            baoHiem.setMaNoiSong("K-legacy");
            bangDieuKhien.selectTiepDonBieuMauBenhNhan(benhNhan, baoHiem);

            JComboBox<?> gioiTinh = comboStartingWith(bangDieuKhien, "Nữ");
            JComboBox<?> ethnicity = comboStartingWith(bangDieuKhien, "Kinh");
            JComboBox<?> quocTich = comboStartingWith(bangDieuKhien, "Việt nam");
            assertEquals("Khác", gioiTinh.getSelectedItem());
            assertEquals("Legacy ethnicity", ethnicity.getSelectedItem());
            assertEquals("Legacy nationality", quocTich.getSelectedItem());
            RegisterBenhNhanCommand luotDiVe = bangDieuKhien.toRegisterCommand(PHAN_QUYEN, KIEM_TOAN);
            assertEquals(GioiTinh.O, luotDiVe.benhNhan().getGioiTinh());
            assertEquals("Legacy ethnicity", luotDiVe.benhNhan().getDanToc());
            assertEquals("Legacy nationality", luotDiVe.benhNhan().getQuocTich());
            assertEquals("K-legacy", luotDiVe.baoHiem().getMaNoiSong());

            gioiTinh.setSelectedItem("Nam");
            ethnicity.setSelectedItem("Tày");
            quocTich.setSelectedItem("Khác");
            editText(bangDieuKhien, "patient@example.test", "updated@example.test");
            editText(bangDieuKhien, "01-002", "01-003");
            RegisterBenhNhanCommand edited = bangDieuKhien.toRegisterCommand(PHAN_QUYEN, KIEM_TOAN);
            assertEquals(GioiTinh.M, edited.benhNhan().getGioiTinh());
            assertEquals("Tày", edited.benhNhan().getDanToc());
            assertEquals("Khác", edited.benhNhan().getQuocTich());
            assertEquals("updated@example.test", edited.benhNhan().getEmail());
            assertEquals("01-003", edited.baoHiem().getMaNoiDangKyKCB());
            assertEquals("K-legacy", edited.baoHiem().getMaNoiSong());
            assertNull(edited.benhNhan().getMaTinh());
            assertNull(edited.benhNhan().getMaHuyen());
            assertNull(edited.benhNhan().getNguoiLienHeTen());
            assertNull(edited.benhNhan().getNguoiLienHeDienThoai());
            assertEquals("TINH-01", benhNhan.getMaTinh());
            assertEquals("HUYEN-01", benhNhan.getMaHuyen());
            assertEquals("Synthetic Contact", benhNhan.getNguoiLienHeTen());
            assertEquals("legacy extension 42", benhNhan.getNguoiLienHeDienThoai());
            assertEquals(LoaiBaoHiem.BAO_HIEM_TAI_NAN, baoHiem.getLoaiBaoHiem());
            return null;
        });
    }

    @Test
    void switchingPatientsPreservesUnsetCombosAndClearsPreviouslyLoadedInsurance() throws Exception {
        onEdt(() -> {
            DangKyKhamBenhBieuMau bangDieuKhien = createPanelWithRoom();
            BenhNhan dauTien = syntheticPatient();
            dauTien.setGioiTinh(GioiTinh.O);
            dauTien.setDanToc("Legacy ethnicity");
            dauTien.setQuocTich("Legacy nationality");
            bangDieuKhien.selectTiepDonBieuMauBenhNhan(dauTien, syntheticInsurance());

            BenhNhan thuHai = syntheticPatient();
            thuHai.setId(52);
            thuHai.setDanToc(null);
            thuHai.setQuocTich("");
            bangDieuKhien.selectTiepDonBieuMauBenhNhan(thuHai, null);

            RegisterBenhNhanCommand lenh = bangDieuKhien.toRegisterCommand(PHAN_QUYEN, KIEM_TOAN);
            assertEquals(52, lenh.benhNhan().getId());
            assertEquals(GioiTinh.F, lenh.benhNhan().getGioiTinh());
            assertNull(lenh.benhNhan().getDanToc());
            assertEquals("", lenh.benhNhan().getQuocTich());
            assertNull(lenh.baoHiem());
            assertEquals(5, comboStartingWith(bangDieuKhien, "Kinh").getItemCount());
            assertEquals(3, comboStartingWith(bangDieuKhien, "Việt nam").getItemCount());

            bangDieuKhien.deleteTiepDonBieuMau();
            assertThrows(DangKyKhamNhapLieuNgoaiLe.class, () -> bangDieuKhien.toRegisterCommand(PHAN_QUYEN, KIEM_TOAN));
            assertEquals("Kinh", comboStartingWith(bangDieuKhien, "Kinh").getSelectedItem());
            assertEquals("Việt nam", comboStartingWith(bangDieuKhien, "Việt nam").getSelectedItem());
            assertEquals(2, comboStartingWith(bangDieuKhien, "Việt nam").getItemCount());
            return null;
        });
    }

    @Test
    void enterInEitherSearchFieldInvokesTheSharedSearchCallback() throws Exception {
        List<String> timKiemCacTuKhoa = onEdt(() -> {
            DangKyKhamBenhBieuMau bangDieuKhien = new DangKyKhamBenhBieuMau();
            List<String> cacTuKhoa = new ArrayList<>();
            bangDieuKhien.setOnSearch((phone, cccd) -> cacTuKhoa.add(phone + "|" + cccd));
            List<JTextField> cacTruong = findTextFields(bangDieuKhien);
            cacTruong.get(0).setText(" 0912345678 ");
            cacTruong.get(1).setText(" 123456789012345 ");
            cacTruong.get(0).postActionEvent();
            cacTruong.get(1).postActionEvent();
            return cacTuKhoa;
        });

        assertEquals(List.of("0912345678|123456789012345", "0912345678|123456789012345"), timKiemCacTuKhoa);
    }

    @Test
    void clearFormResetsPatientStateAndSetsCurrentRegistrationTime() throws Exception {
        onEdt(() -> {
            var bangDieuKhien = createPanelWithRoom(); bangDieuKhien.selectTiepDonBieuMauBenhNhan(syntheticPatient(), syntheticInsurance());
            bangDieuKhien.deleteTiepDonBieuMau();
            var loi = assertThrows(DangKyKhamNhapLieuNgoaiLe.class, () -> bangDieuKhien.toRegisterCommand(PHAN_QUYEN, KIEM_TOAN));
            assertTrue(loi.getMessage().contains("họ và tên"));
            List<String> cacGiaTri = findTextFields(bangDieuKhien).stream().map(JTextField::getText).toList();
            assertTrue(cacGiaTri.stream().noneMatch(value -> value.contains("PAT-00051") || value.contains("Nguyễn Văn An")));
            String thoiGian = cacGiaTri.stream().filter(value -> Pattern.matches("\\d{2}:\\d{2} \\d{2}/\\d{2}/\\d{4}", value)).findFirst().orElseThrow();
            assertNotNull(LocalDateTime.parse(thoiGian, DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")));
            return null;
        });
    }

    @Test
    void selectingLegacyResidenceCodeAddsAndSelectsOptionAndSwitchingAwayRemovesIt() throws Exception {
        onEdt(() -> {
            DangKyKhamBenhBieuMau bangDieuKhien = createPanelWithRoom();

            BenhNhan benhNhanVoiCu = syntheticPatient();
            BaoHiem baoHiemVoiCu = syntheticInsurance();
            baoHiemVoiCu.setMaNoiSong("K9-LEGACY");

            bangDieuKhien.selectTiepDonBieuMauBenhNhan(benhNhanVoiCu, baoHiemVoiCu);

            JComboBox<?> hopChonNoiCuTru = findResidenceCombo(bangDieuKhien);
            assertEquals("K9-LEGACY", hopChonNoiCuTru.getSelectedItem(),
                    "Legacy residence code should be selected");
            assertTrue(comboContains(hopChonNoiCuTru, "K9-LEGACY"),
                    "Legacy residence code should be present in combo model");

            // Switch to a patient with no insurance card
            BenhNhan benhNhanKhongCoBaoHiem = syntheticPatient();
            benhNhanKhongCoBaoHiem.setId(99);
            bangDieuKhien.selectTiepDonBieuMauBenhNhan(benhNhanKhongCoBaoHiem, null);

            assertFalse(comboContains(hopChonNoiCuTru, "K9-LEGACY"),
                    "Legacy residence option should be removed when switching to patient with no insurance");
            assertTrue(hopChonNoiCuTru.getSelectedItem() == null || "".equals(hopChonNoiCuTru.getSelectedItem()),
                    "Residence combo should reset to default empty option");

            // Select legacy again, then verify clearForm removes it as well
            bangDieuKhien.selectTiepDonBieuMauBenhNhan(benhNhanVoiCu, baoHiemVoiCu);
            assertTrue(comboContains(hopChonNoiCuTru, "K9-LEGACY"),
                    "Legacy residence code should be present after reselection");

            bangDieuKhien.deleteTiepDonBieuMau();
            assertFalse(comboContains(hopChonNoiCuTru, "K9-LEGACY"),
                    "Legacy residence option should be removed when calling clearForm");
            assertTrue(hopChonNoiCuTru.getSelectedItem() == null || "".equals(hopChonNoiCuTru.getSelectedItem()),
                    "Residence combo should reset after clearForm");

            return null;
        });
    }

    @Test
    void dynamicallySetsClinicalServicesFromDatabase() throws Exception {
        onEdt(() -> {
            DangKyKhamBenhBieuMau bangDieuKhien = createPanelWithRoom();

            DanhMucDichVu dv1 = new DanhMucDichVu();
            dv1.setId(1);
            dv1.setMaDichVu("DV_KHAM_NHI");
            dv1.setTenDichVu("Khám Nhi chuyên khoa");
            dv1.setLoaiDichVu(LoaiDichVu.KHAM);

            DanhMucDichVu dv2 = new DanhMucDichVu();
            dv2.setId(2);
            dv2.setMaDichVu("DV_KHAM_NOI");
            dv2.setTenDichVu("Khám Nội tổng quát");
            dv2.setLoaiDichVu(LoaiDichVu.KHAM);

            bangDieuKhien.setClinicalServices(List.of(dv1, dv2));
            bangDieuKhien.selectTiepDonBieuMauBenhNhan(syntheticPatient(), null);

            assertEquals(2, bangDieuKhien.getClinicalServices().size());
            assertArrayEquals(new String[]{"Khám Nhi chuyên khoa", "Khám Nội tổng quát"},
                    DangKyKhamBenhBieuMau.clinicalServiceChooserLabels(bangDieuKhien.getClinicalServices()));
            assertEquals("Khám Nhi chuyên khoa", bangDieuKhien.getChooserService().getText());

            RegisterBenhNhanCommand macDinhLenh = bangDieuKhien.toRegisterCommand(PHAN_QUYEN, KIEM_TOAN);
            assertEquals(Integer.valueOf(1), macDinhLenh.idDichVu());

            bangDieuKhien.getChooserService().setText("Khám Nội tổng quát");
            RegisterBenhNhanCommand thuHaiLenh = bangDieuKhien.toRegisterCommand(PHAN_QUYEN, KIEM_TOAN);
            assertEquals(Integer.valueOf(2), thuHaiLenh.idDichVu());

            bangDieuKhien.getChooserService().setText("Dịch vụ không tồn tại");
            assertThrows(DangKyKhamNhapLieuNgoaiLe.class, () -> bangDieuKhien.toRegisterCommand(PHAN_QUYEN, KIEM_TOAN));

            bangDieuKhien.getChooserService().setText("");
            assertThrows(DangKyKhamNhapLieuNgoaiLe.class, () -> bangDieuKhien.toRegisterCommand(PHAN_QUYEN, KIEM_TOAN));

            return null;
        });
    }

    private static DangKyKhamBenhBieuMau createPanelWithRoom() {
        DangKyKhamBenhBieuMau bangDieuKhien = new DangKyKhamBenhBieuMau();
        PhongKham phong = new PhongKham();
        phong.setId(7);
        phong.setTenPhong("PK Nhi 1");
        bangDieuKhien.setClinicRooms(List.of(phong));
        var dichVu = new DanhMucDichVu(); dichVu.setId(11); dichVu.setTenDichVu("Khám kiểm thử");
        dichVu.setLoaiDichVu(LoaiDichVu.KHAM); dichVu.setHoatDong(true);
        bangDieuKhien.setClinicalServices(List.of(dichVu));
        return bangDieuKhien;
    }

    private static BenhNhan syntheticPatient() {
        BenhNhan benhNhan = new BenhNhan();
        benhNhan.setId(51);
        benhNhan.setMaBenhNhanFormat("PAT-00051");
        benhNhan.setHo("Nguyễn Văn");
        benhNhan.setTen("An");
        benhNhan.setGioiTinh(GioiTinh.F);
        benhNhan.setNgaySinh(LocalDate.of(1990, 4, 12));
        benhNhan.setNoiSinh("Bắc Ninh");
        benhNhan.setSoNhaThonPho("12 phố Tổng hợp");
        benhNhan.setMaXa("XA-01");
        benhNhan.setDiaChi("PATIENT-ADDRESS");
        benhNhan.setNgheNghiep("Nhân viên");
        benhNhan.setDienThoai("0912345678");
        benhNhan.setEmail("patient@example.test");
        benhNhan.setDanToc("Kinh");
        benhNhan.setQuocTich("Việt Nam");
        benhNhan.setSoCCCD("123456789012345");
        benhNhan.setNgayCapCCCD(LocalDate.of(2020, 2, 3));
        benhNhan.setNoiCapCCCD("Công an");
        benhNhan.setNoiLamViec("Bệnh viện");
        return benhNhan;
    }

    private static BaoHiem syntheticInsurance() {
        BaoHiem baoHiem = new BaoHiem();
        baoHiem.setSoBaoHiem("AB1234567890123");
        baoHiem.setMaNoiSong("K1");
        baoHiem.setMaNoiDangKyKCB("01-002");
        baoHiem.setNoiDangKyKCB("Bệnh viện huyện");
        baoHiem.setNgayBatDau(LocalDate.of(2024, 1, 1));
        baoHiem.setNgayHetHan(LocalDate.of(2024, 12, 31));
        baoHiem.setMucHuong(80);
        baoHiem.setCoGiayKhaiSinh(true);
        baoHiem.setKhongGiuThe(true);
        baoHiem.setMienCungChiTra(true);
        baoHiem.setNgayMienCungChiTra(LocalDate.of(2024, 2, 1));
        baoHiem.setNgayDu5NamLienTuc(LocalDate.of(2024, 3, 1));
        return baoHiem;
    }

    private static List<JTextField> findTextFields(Container container) {
        return findComponents(container, JTextField.class);
    }

    private static void editInsuranceDate(Container panel, int index, String day, String month, String year) {
        var ngay = findComponents(panel, TiepDonNhapNgayKhung.class).get(index);
        List<JTextField> cacTruong = findTextFields(ngay);
        cacTruong.get(0).setText(day); cacTruong.get(1).setText(month); cacTruong.get(2).setText(year);
    }

    private static void editText(Container container, String before, String after) {
        findTextFields(container).stream().filter(field -> before.equals(field.getText()))
                .findFirst().orElseThrow().setText(after);
    }

    private static JComboBox<?> comboStartingWith(Container container, String firstItem) {
        return findComponents(container, JComboBox.class).stream()
                .filter(combo -> firstItem.equals(combo.getItemAt(0)))
                .findFirst().orElseThrow();
    }

    private static JComboBox<?> findResidenceCombo(Container container) {
        return findComponents(container, JComboBox.class).stream()
                .filter(combo -> comboContains(combo, "K1"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing residence code combo"));
    }

    private static boolean comboContains(JComboBox<?> combo, Object item) {
        ComboBoxModel<?> moHinh = combo.getModel();
        for (int i = 0; i < moHinh.getSize(); i++) {
            if (Objects.equals(item, moHinh.getElementAt(i))) {
                return true;
            }
        }
        return false;
    }

    private static <T> List<T> findComponents(Container container, Class<T> type) {
        List<T> ketQua = new ArrayList<>();
        for (Component thanhPhan : container.getComponents()) {
            if (type.isInstance(thanhPhan)) ketQua.add(type.cast(thanhPhan));
            if (thanhPhan instanceof Container con) ketQua.addAll(findComponents(con, type));
        }
        return ketQua;
    }

    private static <T> T onEdt(Callable<T> callable) throws Exception {
        FutureTask<T> tacVu = new FutureTask<>(callable);
        SwingUtilities.invokeAndWait(tacVu);
        return tacVu.get();
    }
}

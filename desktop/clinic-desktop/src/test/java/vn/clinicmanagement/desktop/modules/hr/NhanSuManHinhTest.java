package vn.clinicmanagement.desktop.modules.hr;
import vn.clinicmanagement.desktop.modules.hr.dialogs.HoSoNhanVienBieuMau;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.core.session.PhienThuNganKiemThu;

import javax.swing.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.extension.ExtendWith(vn.clinicmanagement.desktop.core.authorization.PhanQuyenGiaoDienExtension.class)
class NhanSuManHinhTest {
    static {
        System.setProperty("java.awt.headless", "true");
    }

    @AfterEach
    void logout() {
        NguoiDungPhien.getInstance().clearSession();
    }

    @Test
    void loadsEmployeesAttendanceAndPayrollViaPort() throws Exception {
        PhienThuNganKiemThu.login("ADMIN");
        var coSo = NhanSuCompositionRoot.createDefault();
        INhanSuRepository congGiaLap = new INhanSuRepository() {
            @Override public boolean isNhanVienTrongCoSo(int employee, int facility) { return employee == 5 && facility == 1; }
            @Override
            public List<EmployeeRow> getDanhSachNhanVien(int facilityId) {
                assertEquals(1, facilityId);
                return List.of(new EmployeeRow(1, "NV001", "Phạm Quang Dương", "duongpq", "0901234567",
                        "duong@clinic.vn", "Bác sĩ", "Bác sĩ, Quản trị", "Khoa Khám Bệnh", true));
            }
            @Override public List<RoleOption> getDanhSachVaiTro() { return List.of(new RoleOption(1, "ADMIN", "Quản trị")); }
            @Override public List<PositionOption> getDanhSachChucVu() { return List.of(new PositionOption(1, "Bác sĩ")); }
            @Override
            public List<ScheduleRow> getDanhSachLichLamViec(int facilityId, int month, int year) {
                return List.of(new ScheduleRow(1, 1, "NV001", "Phạm Quang Dương", 1, "Ca sáng",
                        LocalTime.of(7, 30), LocalTime.of(11, 30), "Khoa Khám Bệnh", "Phòng 101",
                        LocalDate.of(year, month, 23), "CHUA_DIEM_DANH", "Trực chính"));
            }
            @Override
            public List<AttendanceRow> getBangChamCongTheoThang(int facilityId, int month, int year) {
                return List.of(new AttendanceRow(10, "NV001", "Phạm Quang Dương", LocalDate.of(year, month, 23),
                        "Ca sáng", LocalDateTime.of(year, month, 23, 7, 30), LocalDateTime.of(year, month, 23, 11, 30),
                        "DUNG_GIO", new BigDecimal("4.00"), BigDecimal.ZERO));
            }
            @Override public void recordVaoCaHoacRaCa(int employeeId, int facilityId, boolean checkOut, int actorId) {}
            @Override
            public List<PayrollPeriodOption> getDanhSachKyLuong() {
                return List.of(new PayrollPeriodOption(1, "Kỳ lương Tháng 11/2026", 11, 2026, false));
            }
            @Override
            public List<PayrollRow> getBangLuongTheoKy(int periodId) {
                assertEquals(1, periodId);
                return List.of(new PayrollRow(100, "NV001", "Phạm Quang Dương", "Bác sĩ",
                        new BigDecimal("10000000"), BigDecimal.ONE, new BigDecimal("1000000"),
                        new BigDecimal("300000"), BigDecimal.ZERO, new BigDecimal("11300000"), false, false));
            }
        };

        var cacDichVu = new NhanSuCompositionRoot.Services(
                coSo.createEmployee(), coSo.assignRoles(), coSo.updateStatus(), congGiaLap, null);
        NhanSuManHinh[] manHinh = new NhanSuManHinh[1];
        SwingUtilities.invokeAndWait(() -> manHinh[0] = new NhanSuManHinh(cacDichVu));

        for (int i = 0; i < 100; i++) {
            Thread.sleep(20);
            boolean[] sanSang = {false};
            SwingUtilities.invokeAndWait(() -> sanSang[0] =
                    manHinh[0].getTblEmployees().getRowCount() == 1
                            && manHinh[0].getTblSchedules().getRowCount() == 1
                            && manHinh[0].getTblAttendance().getRowCount() == 1
                            && manHinh[0].getTblPayroll().getRowCount() == 1);
            if (sanSang[0]) break;
        }

        SwingUtilities.invokeAndWait(() -> {
            assertEquals("NV001", manHinh[0].getTblEmployees().getValueAt(0, 1));
            assertEquals("Phạm Quang Dương", manHinh[0].getTblEmployees().getValueAt(0, 2));
            assertEquals("S", manHinh[0].getTblSchedules().getValueAt(0, 2 + 23));
            assertEquals("✓", manHinh[0].getTblAttendance().getValueAt(0, 2 + 23));
            assertEquals(1, manHinh[0].getTblPayrollPeriods().getRowCount());
            assertEquals("Kỳ lương Tháng 11/2026", manHinh[0].getTblPayrollPeriods().getValueAt(0, 1));
            assertEquals("11,300,000", manHinh[0].getTblPayroll().getValueAt(0, manHinh[0].getTblPayroll().getColumnModel().getColumnIndex("Thực lĩnh")));
        });
    }

    @Test
    void loadsAndSavesEmployeeDetailInEditForm() throws Exception {
        PhienThuNganKiemThu.login("ADMIN");
        AtomicReference<INhanSuRepository.EmployeeDetail> daLuuThamChieu = new AtomicReference<>();
        INhanSuRepository congGiaLap = new INhanSuRepository() {
            @Override public boolean isNhanVienTrongCoSo(int employee, int facility) { return employee == 5 && facility == 1; }
            @Override public List<EmployeeRow> getDanhSachNhanVien(int facilityId) { return List.of(); }
            @Override public List<RoleOption> getDanhSachVaiTro() {
                return List.of(new RoleOption(1, "ADMIN", "Quản trị"), new RoleOption(2, "DOCTOR", "Bác sĩ"));
            }
            @Override public List<PositionOption> getDanhSachChucVu() {
                return List.of(new PositionOption(1, "Bác sĩ"), new PositionOption(2, "Điều dưỡng"));
            }
            @Override public List<DepartmentOption> getDanhSachKhoaPhong(int facilityId) {
                return List.of(new DepartmentOption(10, "Khoa Khám Bệnh"), new DepartmentOption(11, "Khoa Nội"));
            }
            @Override
            public EmployeeDetail getChiTietHoSoNhanVien(int employeeId) {
                assertEquals(5, employeeId);
                return new EmployeeDetail(
                        5, "NV005", "Nguyễn Văn", "An", "0909123456", "an@clinic.vn", "123 Lê Lợi",
                        "Nam", LocalDate.of(1990, 5, 10), 1, "annv", "CCHN-005",
                        LocalDate.of(2022, 1, 15), new BigDecimal("12000000"), new BigDecimal("1.5"),
                        new BigDecimal("1500000"), true, List.of(2), List.of(10));
            }
            @Override
            public void saveChiTietHoSoNhanVien(EmployeeDetail detail, char[] newPassword, int actorId) {
                daLuuThamChieu.set(detail);
            }
            @Override public List<AttendanceRow> getBangChamCongTheoThang(int facilityId, int month, int year) { return List.of(); }
            @Override public void recordVaoCaHoacRaCa(int employeeId, int facilityId, boolean checkOut, int actorId) {}
            @Override public List<PayrollPeriodOption> getDanhSachKyLuong() { return List.of(); }
            @Override public List<PayrollRow> getBangLuongTheoKy(int periodId) { return List.of(); }
        };

        HoSoNhanVienBieuMau[] bieuMau = new HoSoNhanVienBieuMau[1];
        SwingUtilities.invokeAndWait(() ->
                bieuMau[0] = new HoSoNhanVienBieuMau(congGiaLap, 5, 1, 1, () -> {}));

        for (int i = 0; i < 100; i++) {
            Thread.sleep(20);
            boolean[] sanSang = {false};
            SwingUtilities.invokeAndWait(() -> sanSang[0] = bieuMau[0].isLoaded());
            if (sanSang[0]) break;
        }

        SwingUtilities.invokeAndWait(() -> {
            assertTrue(bieuMau[0].isLoaded());
            assertEquals("NV005", ((JTextField) bieuMau[0].getField("maNhanVien")).getText());
            assertEquals("Nguyễn Văn", ((JTextField) bieuMau[0].getField("ho")).getText());
            assertEquals("An", ((JTextField) bieuMau[0].getField("ten")).getText());
            assertEquals("0909123456", ((JTextField) bieuMau[0].getField("soDienThoai")).getText());

            ((JTextField) bieuMau[0].getField("soDienThoai")).setText("0988777666");
            ((JTextField) bieuMau[0].getField("luongCoBan")).setText("15000000");
            bieuMau[0].getSaveButton().doClick();
        });

        for (int i = 0; i < 100; i++) {
            Thread.sleep(20);
            if (daLuuThamChieu.get() != null) break;
        }

        assertNotNull(daLuuThamChieu.get());
        assertEquals("0988777666", daLuuThamChieu.get().soDienThoai());
        assertEquals(0, new BigDecimal("15000000").compareTo(daLuuThamChieu.get().luongCoBan()));
        assertEquals(List.of(2), daLuuThamChieu.get().dsIdVaiTro());
        assertEquals(List.of(10), daLuuThamChieu.get().dsIdKhoa());
    }

    @Test
    void createsEmployeeWithLegalContractAndBankProfileInTabbedForm() throws Exception {
        PhienThuNganKiemThu.login("ADMIN");
        AtomicReference<INhanSuRepository.EmployeeDetail> createdRef = new AtomicReference<>();
        INhanSuRepository congGiaLap = new INhanSuRepository() {
            @Override public boolean isNhanVienTrongCoSo(int employee, int facility) { return employee == 5 && facility == 1; }
            @Override public List<EmployeeRow> getDanhSachNhanVien(int facilityId) { return List.of(); }
            @Override public List<RoleOption> getDanhSachVaiTro() {
                return List.of(new RoleOption(2, "DOCTOR", "Bác sĩ"));
            }
            @Override public List<PositionOption> getDanhSachChucVu() {
                return List.of(new PositionOption(1, "Bác sĩ CKI"));
            }
            @Override public List<DepartmentOption> getDanhSachKhoaPhong(int facilityId) {
                return List.of(new DepartmentOption(10, "Khoa Nội"));
            }
            @Override
            public int createChiTietHoSoNhanVien(EmployeeDetail detail, char[] password, int facilityId, int actorId) {
                createdRef.set(detail);
                return 88;
            }
            @Override public List<AttendanceRow> getBangChamCongTheoThang(int facilityId, int month, int year) { return List.of(); }
            @Override public void recordVaoCaHoacRaCa(int employeeId, int facilityId, boolean checkOut, int actorId) {}
            @Override public List<PayrollPeriodOption> getDanhSachKyLuong() { return List.of(); }
            @Override public List<PayrollRow> getBangLuongTheoKy(int periodId) { return List.of(); }
        };

        HoSoNhanVienBieuMau[] bieuMau = new HoSoNhanVienBieuMau[1];
        SwingUtilities.invokeAndWait(() ->
                bieuMau[0] = new HoSoNhanVienBieuMau(congGiaLap, 0, 1, 1, () -> {}));

        for (int i = 0; i < 100; i++) {
            Thread.sleep(20);
            boolean[] sanSang = {false};
            SwingUtilities.invokeAndWait(() -> sanSang[0] = bieuMau[0].isLoaded());
            if (sanSang[0]) break;
        }

        SwingUtilities.invokeAndWait(() -> {
            assertTrue(bieuMau[0].isLoaded());
            ((JTextField) bieuMau[0].getField("maNhanVien")).setText("NV-NEW01");
            ((JTextField) bieuMau[0].getField("ho")).setText("Trần Minh");
            ((JTextField) bieuMau[0].getField("ten")).setText("Khôi");
            ((JTextField) bieuMau[0].getField("soCccd")).setText("079091001234");
            ((JTextField) bieuMau[0].getField("username")).setText("khoitm");
            ((JPasswordField) bieuMau[0].getField("matKhauMoi")).setText("Secret123");
            ((JTextField) bieuMau[0].getField("trinhDoChuyenMon")).setText("BS CKI");
            ((JTextField) bieuMau[0].getField("chuyenKhoa")).setText("Nội tổng quát");
            ((JComboBox<?>) bieuMau[0].getField("loaiHopDong")).setSelectedItem("Có thời hạn");
            ((JTextField) bieuMau[0].getField("ngayHetHanCchn")).setText("31/12/2027");
            ((JTextField) bieuMau[0].getField("soTaiKhoanNganHang")).setText("1903666888999");
            ((JTextField) bieuMau[0].getField("tenNganHang")).setText("Vietcombank");
            bieuMau[0].getRoleBoxes().get(0).setSelected(true);
            bieuMau[0].getDeptBoxes().get(0).setSelected(true);
            bieuMau[0].getSaveButton().doClick();
        });

        for (int i = 0; i < 100; i++) {
            Thread.sleep(20);
            if (createdRef.get() != null) break;
        }

        assertNotNull(createdRef.get());
        assertEquals("NV-NEW01", createdRef.get().maNhanVien());
        assertEquals("079091001234", createdRef.get().boSung().soCccd());
        assertEquals("BS CKI", createdRef.get().boSung().trinhDoChuyenMon());
        assertEquals("Có thời hạn", createdRef.get().boSung().loaiHopDong());
        assertEquals(LocalDate.of(2027, 12, 31), createdRef.get().boSung().ngayHetHanCchn());
        assertEquals("1903666888999", createdRef.get().boSung().soTaiKhoanNganHang());
        assertEquals(List.of(2), createdRef.get().dsIdVaiTro());
        assertEquals(List.of(10), createdRef.get().dsIdKhoa());
    }
}

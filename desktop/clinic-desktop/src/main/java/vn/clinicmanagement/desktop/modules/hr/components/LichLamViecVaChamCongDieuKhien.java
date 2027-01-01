package vn.clinicmanagement.desktop.modules.hr.components;

import vn.clinicmanagement.application.hr.handler.HoSoNhanSuHandler;
import vn.clinicmanagement.application.hr.handler.LichLamViecChamCongHandler;
import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;
import vn.clinicmanagement.application.hr.interfaces.INhanSuHoSoRepository.*;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.hr.dialogs.DanhMucCaTrucBieuMau;
import vn.clinicmanagement.desktop.modules.print.hr.PhieuLuongInHopThoai;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static vn.clinicmanagement.desktop.modules.hr.components.NhanSuTableUi.*;

/**
 * Quản lý ma trận Lịch Làm Việc / Ca Trực và Bảng Chấm Công Tháng theo dạng lưới nhân viên x ngày.
 */
public final class LichLamViecVaChamCongDieuKhien {
    private final INhanSuRepository congDoc;
    private final Supplier<List<EmployeeRow>> cacNhanVienNhaCungCap;
    private final Consumer<String> trangThaiBat;
    private final IntConsumer soLuongBatChamCong;
    private final Runnable batNutChuyenToCacLichLamViec;

    private final DefaultTableModel moHinhLichLamViec = readOnlyModel(new String[]{"STT", "Mã NV", "Nhân viên"});
    private final DefaultTableModel moHinhChamCong = readOnlyModel(new String[]{"STT", "Mã NV", "Nhân viên"});
    private final JTable tblNhanSuLichLamViecChamLichLamViec = createStyledTable(moHinhLichLamViec);
    private final JTable tblNhanSuLichLamViecChamChamCong = createStyledTable(moHinhChamCong);
    private final JPanel pnlNhanSuLichLamViecChamLichLamViecKhungHienThi;
    private final JPanel pnlNhanSuLichLamViecChamChamCongKhungHienThi;

    private boolean lichLamViecTuyChonDangTai;
    private int lichLamViecTaiTheHe;
    private int chamCongTaiTheHe;

    private record ScheduleOptions(List<ShiftOption> shifts, List<DepartmentOption> departments, List<RoomOption> rooms) {}

    private List<ScheduleRow> tatCaCacLichLamViec = List.of();
    private List<AttendanceRow> tatCaChamCong = List.of();
    private final Map<String, List<ScheduleRow>> anhXaLichLamViecO = new HashMap<>();
    private final List<Integer> lichLamViecDongNhanVienCacMa = new ArrayList<>();
    private final Map<String, List<AttendanceRow>> anhXaChamCongO = new HashMap<>();

    private int maTranThang = LocalDate.now().getMonthValue();
    private int maTranNam = LocalDate.now().getYear();
    private String tuKhoaCuoi = "";
    private String cuoiKhoa = "Tất cả khoa";

    public LichLamViecVaChamCongDieuKhien(
            INhanSuRepository readPort,
            Supplier<List<EmployeeRow>> employeesSupplier,
            Consumer<String> onStatus,
            IntConsumer onAttendanceCount,
            Runnable onSwitchToSchedules) {
        this.congDoc = Objects.requireNonNull(readPort, "readPort");
        this.cacNhanVienNhaCungCap = Objects.requireNonNull(employeesSupplier, "employeesSupplier");
        this.trangThaiBat = onStatus;
        this.soLuongBatChamCong = onAttendanceCount;
        this.batNutChuyenToCacLichLamViec = onSwitchToSchedules;

        this.pnlNhanSuLichLamViecChamLichLamViecKhungHienThi = wrapMatrixWithLegend(tblNhanSuLichLamViecChamLichLamViec,
                "Ký hiệu ca:   [S] Ca sáng   [C] Ca chiều   [HC] Hành chính   [Đ] Trực đêm   [S/C] Sáng và chiều     • Nhấp đúp ô ngày để xếp hoặc xóa ca trực");
        this.pnlNhanSuLichLamViecChamChamCongKhungHienThi = wrapMatrixWithLegend(tblNhanSuLichLamViecChamChamCong,
                "Ký hiệu công: [✓] Đúng giờ  [M] Muộn  [S] Sớm  [MS] Muộn & Sớm  [P] Phép  [V] Vắng  [!] Thiếu ra  [?] Chờ xác nhận   • Nhiều ca: S:✓ C:✓; nhấp đúp để chọn ca");

        initInteractions();
    }

    // Khởi tạo interactions
    private void initInteractions() {
        tblNhanSuLichLamViecChamLichLamViec.addMouseListener(new java.awt.event.MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    int dong = tblNhanSuLichLamViecChamLichLamViec.rowAtPoint(e.getPoint());
                    int col = tblNhanSuLichLamViecChamLichLamViec.columnAtPoint(e.getPoint());
                    if (dong >= 0 && col >= 3) {
                        int day = col - 2;
                        int soNgay = YearMonth.of(maTranNam, maTranThang).lengthOfMonth();
                        if (day >= 1 && day <= soNgay) {
                            List<ScheduleRow> existing = anhXaLichLamViecO.getOrDefault(dong + ":" + day, List.of());
                            if (!existing.isEmpty()) {
                                ScheduleRow selected = chooseShift(existing, LichLamViecVaChamCongDieuKhien::scheduleDescription,
                                        pnlNhanSuLichLamViecChamLichLamViecKhungHienThi, "Chọn ca trực cần xem / xóa");
                                if (selected != null) deleteNhanSuLichTrucTheoDong(selected);
                            } else if (dong < lichLamViecDongNhanVienCacMa.size()) {
                                openNhanSuLichTrucChinhSua(lichLamViecDongNhanVienCacMa.get(dong), LocalDate.of(maTranNam, maTranThang, day));
                            }
                        }
                    }
                }
            }
        });

        JPopupMenu pumNhanSuLichLamViecChamLichLamViec = new JPopupMenu();
        addMenuItem(pumNhanSuLichLamViecChamLichLamViec, "Xếp Lịch Làm Việc Mới", () -> openNhanSuLichTrucChinhSua(null, LocalDate.now()));
        addMenuItem(pumNhanSuLichLamViecChamLichLamViec, "Xóa Lịch Trực Ô Đang Chọn", this::deleteNhanSuLichTrucDangChon);
        tblNhanSuLichLamViecChamLichLamViec.setComponentPopupMenu(pumNhanSuLichLamViecChamLichLamViec);

        JPopupMenu pumNhanSuLichLamViecChamChamCong = new JPopupMenu();
        addMenuItem(pumNhanSuLichLamViecChamChamCong, "Điều Chỉnh Giờ Check-in / Check-out", this::openNhanSuHopThoaiDieuChinhChamCong);
        addMenuItem(pumNhanSuLichLamViecChamChamCong, "Danh sách ca thiếu check-out", this::moDanhSachThieuCheckOut);
        tblNhanSuLichLamViecChamChamCong.setComponentPopupMenu(pumNhanSuLichLamViecChamChamCong);
        tblNhanSuLichLamViecChamChamCong.addMouseListener(new java.awt.event.MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    openNhanSuHopThoaiDieuChinhChamCong();
                }
            }
        });
    }

    // Lấy schedules khung hiển thị
    public JPanel getSchedulesView() { return pnlNhanSuLichLamViecChamLichLamViecKhungHienThi; }
    // Lấy chấm công khung hiển thị
    public JPanel getAttendanceView() { return pnlNhanSuLichLamViecChamChamCongKhungHienThi; }
    // Lấy tbl schedules
    public JTable getTblSchedules() { return tblNhanSuLichLamViecChamLichLamViec; }
    // Lấy tbl chấm công
    public JTable getTblAttendance() { return tblNhanSuLichLamViecChamChamCong; }

    // Tải schedules
    public void loadNhanSuLichLamViecTheoThang(int month, int year, String kw, String dept) {
        int theHe = ++lichLamViecTaiTheHe;
        this.maTranThang = month;
        this.maTranNam = year;
        this.tuKhoaCuoi = kw;
        this.cuoiKhoa = dept;
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) return;
        new SwingWorker<List<ScheduleRow>, Void>() {
            @Override protected List<ScheduleRow> doInBackground() { return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new LichLamViecChamCongHandler(congDoc)).getDanhSachLichLamViec(auth.idCoSo(), month, year); }
            @Override protected void done() {
                if (theHe != lichLamViecTaiTheHe || month != maTranThang || year != maTranNam
                        || !auth.equals(KhamBenhPhienNguCanh.current())) return;
                try {
                    tatCaCacLichLamViec = get();
                    renderSchedules(month, year, tuKhoaCuoi, cuoiKhoa);
                } catch (Exception ex) {
                    if (trangThaiBat != null) trangThaiBat.accept("Không thể tải lịch làm việc: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Tải chấm công
    public void loadNhanSuBangChamCongTheoThang(int month, int year, String kw, String dept) {
        int theHe = ++chamCongTaiTheHe;
        this.maTranThang = month;
        this.maTranNam = year;
        this.tuKhoaCuoi = kw;
        this.cuoiKhoa = dept;
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) return;
        new SwingWorker<List<AttendanceRow>, Void>() {
            @Override protected List<AttendanceRow> doInBackground() { return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new LichLamViecChamCongHandler(congDoc)).getBangChamCongTheoThang(auth.idCoSo(), month, year); }
            @Override protected void done() {
                if (theHe != chamCongTaiTheHe || month != maTranThang || year != maTranNam
                        || !auth.equals(KhamBenhPhienNguCanh.current())) return;
                try {
                    tatCaChamCong = get();
                    if (soLuongBatChamCong != null) soLuongBatChamCong.accept(tatCaChamCong.size());
                    renderAttendance(month, year, tuKhoaCuoi, cuoiKhoa);
                } catch (Exception ex) {
                    if (trangThaiBat != null) trangThaiBat.accept("Không thể tải chấm công: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Hiển thị schedules
    public void renderSchedules(int m, int y, String kw, String selectedDept) {
        this.maTranThang = m;
        this.maTranNam = y;
        this.tuKhoaCuoi = kw;
        this.cuoiKhoa = selectedDept;
        int soNgay = YearMonth.of(y, m).lengthOfMonth();

        List<String> cols = new ArrayList<>();
        cols.add("STT");
        cols.add("Mã NV");
        cols.add("Nhân viên");
        for (int d = 1; d <= soNgay; d++) cols.add(String.format("%02d", d));
        cols.add("Tổng ca");
        moHinhLichLamViec.setColumnIdentifiers(cols.toArray());
        moHinhLichLamViec.setRowCount(0);
        anhXaLichLamViecO.clear();
        lichLamViecDongNhanVienCacMa.clear();

        Map<Integer, List<ScheduleRow>> byEmp = new LinkedHashMap<>();
        Map<Integer, String> anhXaNhanVienMa = new HashMap<>();
        Map<Integer, String> anhXaNhanVienTen = new HashMap<>();
        for (EmployeeRow e : cacNhanVienNhaCungCap.get()) {
            if (!e.dangHoatDong()) continue;
            if (selectedDept != null && !"Tất cả khoa".equals(selectedDept) && !e.khoa().contains(selectedDept)) continue;
            String vanBanTimKiem = (e.maNhanVien() + " " + e.hoTen() + " " + e.khoa()).toLowerCase(Locale.ROOT);
            if (!kw.isBlank() && !vanBanTimKiem.contains(kw)) continue;
            byEmp.put(e.id(), new ArrayList<>());
            anhXaNhanVienMa.put(e.id(), e.maNhanVien());
            anhXaNhanVienTen.put(e.id(), e.hoTen());
        }
        for (ScheduleRow s : tatCaCacLichLamViec) {
            if (s.ngayLamViec() == null || s.ngayLamViec().getMonthValue() != m || s.ngayLamViec().getYear() != y) continue;
            if (selectedDept != null && !"Tất cả khoa".equals(selectedDept) && !s.tenKhoa().equals(selectedDept)) continue;
            String vanBanTimKiem = (s.maNhanVien() + " " + s.tenNhanVien() + " " + s.tenCaTruc() + " " + s.tenKhoa() + " " + s.tenPhong()).toLowerCase(Locale.ROOT);
            if (!kw.isBlank() && !vanBanTimKiem.contains(kw)) continue;
            byEmp.computeIfAbsent(s.idNhanVien(), k -> new ArrayList<>()).add(s);
            anhXaNhanVienMa.putIfAbsent(s.idNhanVien(), s.maNhanVien());
            anhXaNhanVienTen.putIfAbsent(s.idNhanVien(), s.tenNhanVien());
        }

        int dongChiSo = 0;
        for (var banGhi : byEmp.entrySet()) {
            int empId = banGhi.getKey();
            lichLamViecDongNhanVienCacMa.add(empId);
            List<ScheduleRow> cacDong = new ArrayList<>(banGhi.getValue());
            cacDong.sort(Comparator.comparing(ScheduleRow::gioBatDau, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparingInt(ScheduleRow::id));
            Object[] dongDuLieu = new Object[3 + soNgay + 1];
            dongDuLieu[0] = dongChiSo + 1;
            dongDuLieu[1] = anhXaNhanVienMa.getOrDefault(empId, "");
            dongDuLieu[2] = anhXaNhanVienTen.getOrDefault(empId, "");
            int soLuong = 0;
            for (ScheduleRow s : cacDong) {
                if (s.ngayLamViec() == null) continue;
                int day = s.ngayLamViec().getDayOfMonth();
                if (day < 1 || day > soNgay) continue;
                List<ScheduleRow> shifts = anhXaLichLamViecO.computeIfAbsent(dongChiSo + ":" + day, key -> new ArrayList<>());
                shifts.add(s);
                dongDuLieu[2 + day] = shifts.stream().map(shift -> shiftBadge(shift.tenCaTruc())).collect(Collectors.joining("/"));
                soLuong++;
            }
            dongDuLieu[3 + soNgay] = soLuong;
            moHinhLichLamViec.addRow(dongDuLieu);
            dongChiSo++;
        }
        configureMatrixTable(tblNhanSuLichLamViecChamLichLamViec, soNgay, 1, false);
    }

    // Hiển thị chấm công
    public void renderAttendance(int m, int y, String kw, String selectedDept) {
        this.maTranThang = m;
        this.maTranNam = y;
        this.tuKhoaCuoi = kw;
        this.cuoiKhoa = selectedDept;
        int soNgay = YearMonth.of(y, m).lengthOfMonth();

        List<String> cols = new ArrayList<>();
        cols.add("STT");
        cols.add("Mã NV");
        cols.add("Nhân viên");
        for (int d = 1; d <= soNgay; d++) cols.add(String.format("%02d", d));
        cols.add("Đúng giờ");
        cols.add("Muộn/Sớm");
        cols.add("Tổng giờ");
        moHinhChamCong.setColumnIdentifiers(cols.toArray());
        moHinhChamCong.setRowCount(0);
        anhXaChamCongO.clear();

        List<EmployeeRow> tatCaCacNhanVien = cacNhanVienNhaCungCap.get();
        Set<String> khoaCacNhanVien = new HashSet<>();
        boolean boLocKhoa = selectedDept != null && !"Tất cả khoa".equals(selectedDept);
        for (EmployeeRow e : tatCaCacNhanVien) {
            if (boLocKhoa && Arrays.stream(Objects.toString(e.khoa(), "").split(",")).map(String::trim)
                    .noneMatch(selectedDept::equals)) continue;
            khoaCacNhanVien.add(e.maNhanVien());
        }
        Map<String, List<AttendanceRow>> byEmp = new LinkedHashMap<>();
        for (EmployeeRow e : tatCaCacNhanVien) {
            if (!e.dangHoatDong()) continue;
            if (!khoaCacNhanVien.contains(e.maNhanVien())) continue;
            String vanBanTimKiem = (e.maNhanVien() + " " + e.hoTen() + " " + e.khoa()).toLowerCase(Locale.ROOT);
            if (!kw.isBlank() && !vanBanTimKiem.contains(kw)) continue;
            byEmp.put(e.maNhanVien(), new ArrayList<>());
        }
        for (AttendanceRow r : tatCaChamCong) {
            if (boLocKhoa && !khoaCacNhanVien.contains(r.maNhanVien())) continue;
            if (r.ngayLamViec() == null || r.ngayLamViec().getMonthValue() != m || r.ngayLamViec().getYear() != y) continue;
            String vanBanTimKiem = (r.maNhanVien() + " " + r.hoTen() + " " + r.tenCaTruc() + " " + r.trangThai()).toLowerCase(Locale.ROOT);
            if (!kw.isBlank() && !vanBanTimKiem.contains(kw)) continue;
            byEmp.computeIfAbsent(r.maNhanVien(), k -> new ArrayList<>()).add(r);
        }

        int dongChiSo = 0;
        for (var banGhi : byEmp.entrySet()) {
            String maNv = banGhi.getKey();
            List<AttendanceRow> cacDong = new ArrayList<>(banGhi.getValue());
            cacDong.sort(Comparator.comparingInt((AttendanceRow row) -> shiftOrder(row.tenCaTruc()))
                    .thenComparing(AttendanceRow::gioVao, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparingInt(AttendanceRow::id));
            String hoTen = cacDong.isEmpty()
                    ? tatCaCacNhanVien.stream().filter(e -> e.maNhanVien().equals(maNv)).map(EmployeeRow::hoTen).findFirst().orElse(maNv)
                    : cacDong.get(0).hoTen();
            Object[] dongDuLieu = new Object[3 + soNgay + 3];
            dongDuLieu[0] = dongChiSo + 1;
            dongDuLieu[1] = maNv;
            dongDuLieu[2] = hoTen;
            int thoiGianBat = 0, muonHoacSom = 0;
            BigDecimal soGioTong = BigDecimal.ZERO;
            for (AttendanceRow r : cacDong) {
                if (r.ngayLamViec() == null) continue;
                int day = r.ngayLamViec().getDayOfMonth();
                if (day < 1 || day > soNgay) continue;
                List<AttendanceRow> shifts = anhXaChamCongO.computeIfAbsent(dongChiSo + ":" + day, key -> new ArrayList<>());
                shifts.add(r);
                dongDuLieu[2 + day] = shifts.size() == 1 ? attendanceBadge(r.trangThai())
                        : shifts.stream().map(shift -> shiftBadge(shift.tenCaTruc()) + ":" + attendanceBadge(shift.trangThai()))
                                .collect(Collectors.joining(" "));
                if ("DUNG_GIO".equals(r.trangThai()) || "DI_DUNG_GIO".equals(r.trangThai())) thoiGianBat++;
                else if ("DI_MUON".equals(r.trangThai()) || "VE_SOM".equals(r.trangThai()) || "DI_MUON_VE_SOM".equals(r.trangThai())) muonHoacSom++;
                if (r.soGioLam() != null) soGioTong = soGioTong.add(r.soGioLam());
            }
            dongDuLieu[3 + soNgay] = thoiGianBat;
            dongDuLieu[4 + soNgay] = muonHoacSom;
            dongDuLieu[5 + soNgay] = soGioTong;
            moHinhChamCong.addRow(dongDuLieu);
            dongChiSo++;
        }
        configureMatrixTable(tblNhanSuLichLamViecChamChamCong, soNgay, 3, true);
    }

    // Chọn ca phù hợp trước khi ghi nhận giờ vào hoặc ra.
    public void recordAttendance(Integer targetEmployeeId, boolean checkOut) {
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) return;
        int empId = targetEmployeeId != null ? targetEmployeeId : auth.idNhanVien();
        new SwingWorker<List<vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.CaChamCong>, Void>() {
            @Override protected List<vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.CaChamCong> doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new LichLamViecChamCongHandler(congDoc))
                        .getCaCoTheChamCong(empId, auth.idCoSo(), checkOut, auth.idNhanVien());
            }
            @Override protected void done() {
                try {
                    var cacCa = get();
                    if (cacCa.isEmpty()) {
                        baoLoiChamCong(checkOut
                                ? "Không có ca đang chấm công trong thời gian cho phép. Nếu quên check-out, liên hệ nhân sự để điều chỉnh."
                                : "Không có ca trong lịch phù hợp với giờ hiện tại.");
                        return;
                    }
                    var ca = cacCa.get(0);
                    if (cacCa.size() > 1) {
                        Object chon = JOptionPane.showInputDialog(pnlNhanSuLichLamViecChamChamCongKhungHienThi,
                                "Có nhiều ca phù hợp. Vui lòng chọn ca cần chấm công.", "Chọn ca",
                                JOptionPane.QUESTION_MESSAGE, null, cacCa.toArray(), ca);
                        if (!(chon instanceof vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.CaChamCong)) return;
                        ca = (vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.CaChamCong) chon;
                    }
                    ghiNhanCa(empId, auth.idCoSo(), auth.idNhanVien(), checkOut, ca.idLich());
                } catch (Exception ex) {
                    baoLoiChamCong(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        }.execute();
    }

    private void ghiNhanCa(int empId, int facilityId, int actorId, boolean checkOut, int scheduleId) {
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new LichLamViecChamCongHandler(congDoc))
                        .recordVaoCaHoacRaCa(empId, facilityId, checkOut, actorId, scheduleId);
                return null;
            }
            @Override protected void done() {
                try {
                    get();
                    loadNhanSuBangChamCongTheoThang(maTranThang, maTranNam, tuKhoaCuoi, cuoiKhoa);
                    loadNhanSuLichLamViecTheoThang(maTranThang, maTranNam, tuKhoaCuoi, cuoiKhoa);
                    if (trangThaiBat != null) trangThaiBat.accept(checkOut ? "Đã ghi nhận Check-out." : "Đã ghi nhận Check-in.");
                } catch (Exception ex) {
                    baoLoiChamCong(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        }.execute();
    }

    private void baoLoiChamCong(String loi) {
        if (trangThaiBat != null) trangThaiBat.accept("Không thể chấm công: " + loi);
        if (!GraphicsEnvironment.isHeadless()) {
            JOptionPane.showMessageDialog(pnlNhanSuLichLamViecChamChamCongKhungHienThi, loi, "Chấm công", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Mở lịch làm việc hộp thoại cho
    public void openNhanSuLichTrucChinhSua(Integer preselectEmployeeId, LocalDate preselectDate) {
        openNhanSuLichTrucChinhSua(preselectEmployeeId, preselectDate, pnlNhanSuLichLamViecChamLichLamViecKhungHienThi::isShowing);
    }

    // Mở lịch làm việc hộp thoại cho
    public void openNhanSuLichTrucChinhSua(Integer preselectEmployeeId, LocalDate preselectDate,
                                      BooleanSupplier requestViewActive) {
        if (GraphicsEnvironment.isHeadless() || lichLamViecTuyChonDangTai || !requestViewActive.getAsBoolean()) return;
        var auth = KhamBenhPhienNguCanh.current();
        Window chuSoHuu = SwingUtilities.getWindowAncestor(pnlNhanSuLichLamViecChamLichLamViecKhungHienThi);
        if (auth == null || chuSoHuu == null) return;
        List<EmployeeRow> cacNhanVien = List.copyOf(cacNhanVienNhaCungCap.get());
        lichLamViecTuyChonDangTai = true;
        if (trangThaiBat != null) trangThaiBat.accept("Đang tải danh mục xếp lịch…");
        DocDuLieuNen.load(() -> new ScheduleOptions(vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new LichLamViecChamCongHandler(congDoc)).getDanhSachCaTruc(),
                vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HoSoNhanSuHandler(congDoc)).getDanhSachKhoaPhong(auth.idCoSo()), vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new LichLamViecChamCongHandler(congDoc)).getDanhSachPhongKham(auth.idCoSo())),
                options -> {
                    try {
                        if (requestViewActive.getAsBoolean() && chuSoHuu == SwingUtilities.getWindowAncestor(pnlNhanSuLichLamViecChamLichLamViecKhungHienThi)
                                && auth.equals(KhamBenhPhienNguCanh.current())) {
                            if (trangThaiBat != null) trangThaiBat.accept("Đã tải danh mục xếp lịch.");
                            openNhanSuLichTrucHopThoai(auth, cacNhanVien, options, preselectEmployeeId, preselectDate);
                        }
                    } finally {
                        lichLamViecTuyChonDangTai = false;
                    }
                }, error -> {
                    lichLamViecTuyChonDangTai = false;
                    if (requestViewActive.getAsBoolean() && chuSoHuu == SwingUtilities.getWindowAncestor(pnlNhanSuLichLamViecChamLichLamViecKhungHienThi)
                            && auth.equals(KhamBenhPhienNguCanh.current()) && trangThaiBat != null) {
                        trangThaiBat.accept("Không tải được danh mục xếp lịch. Vui lòng thử lại.");
                    }
                });
    }

    // Hiển thị lịch làm việc hộp thoại
    private void openNhanSuLichTrucHopThoai(PhanQuyenNguCanh auth, List<EmployeeRow> allEmployees, ScheduleOptions options,
                                    Integer preselectEmployeeId, LocalDate preselectDate) {
        if (allEmployees.isEmpty() || options.shifts().isEmpty()) {
            JOptionPane.showMessageDialog(pnlNhanSuLichLamViecChamLichLamViecKhungHienThi, "Cần có danh sách nhân viên và ca trực hoạt động.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JComboBox<EmployeeRow> cmpNhanSuLichLamViecChamNhanVien = new JComboBox<>(allEmployees.toArray(new EmployeeRow[0]));
        cmpNhanSuLichLamViecChamNhanVien.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> lstNhanSuLichLamViecChamDanhSach, Object v, int i, boolean s, boolean f) {
                super.getListCellRendererComponent(lstNhanSuLichLamViecChamDanhSach, v, i, s, f);
                if (v instanceof EmployeeRow e) setText(e.maNhanVien() + " - " + e.hoTen());
                return this;
            }
        });
        if (preselectEmployeeId != null) {
            for (EmployeeRow e : allEmployees) {
                if (e.id() == preselectEmployeeId) { cmpNhanSuLichLamViecChamNhanVien.setSelectedItem(e); break; }
            }
        }
        JComboBox<ShiftOption> cmpNhanSuLichLamViecChamCaTruc = new JComboBox<>(options.shifts().toArray(new ShiftOption[0]));
        JComboBox<DepartmentOption> cmpNhanSuLichLamViecChamKhoa = new JComboBox<>();
        cmpNhanSuLichLamViecChamKhoa.addItem(new DepartmentOption(0, "(Không chọn khoa)"));
        for (DepartmentOption d : options.departments()) cmpNhanSuLichLamViecChamKhoa.addItem(d);
        JComboBox<RoomOption> cmpNhanSuLichLamViecChamPhong = new JComboBox<>();
        cmpNhanSuLichLamViecChamPhong.addItem(new RoomOption(0, 0, "(Không chọn phòng)"));
        for (RoomOption r : options.rooms()) cmpNhanSuLichLamViecChamPhong.addItem(r);
        LocalDate ngayCoSo = preselectDate != null ? preselectDate : LocalDate.now();
        JTextField txtNhanSuLichLamViecChamTuNgay = new JTextField(ngayCoSo.format(NGAY_DINH_DANG), 12);
        JTextField txtNhanSuLichLamViecChamDenNgay = new JTextField(ngayCoSo.format(NGAY_DINH_DANG), 12);
        JCheckBox chkNhanSuLichLamViecChamBoQuaChuNhat = new JCheckBox("Bỏ qua Chủ Nhật", true);
        JTextField txtNhanSuLichLamViecChamGhiChu = new JTextField(16);

        JPanel pnlNhanSuLichLamViecChamBieuMau2 = new JPanel(new GridLayout(0, 2, 8, 6));
        pnlNhanSuLichLamViecChamBieuMau2.add(new JLabel("Nhân viên (*):")); pnlNhanSuLichLamViecChamBieuMau2.add(cmpNhanSuLichLamViecChamNhanVien);
        pnlNhanSuLichLamViecChamBieuMau2.add(new JLabel("Ca trực (*):")); pnlNhanSuLichLamViecChamBieuMau2.add(cmpNhanSuLichLamViecChamCaTruc);
        pnlNhanSuLichLamViecChamBieuMau2.add(new JLabel("Từ ngày (dd/MM/yyyy):")); pnlNhanSuLichLamViecChamBieuMau2.add(txtNhanSuLichLamViecChamTuNgay);
        pnlNhanSuLichLamViecChamBieuMau2.add(new JLabel("Đến ngày (dd/MM/yyyy):")); pnlNhanSuLichLamViecChamBieuMau2.add(txtNhanSuLichLamViecChamDenNgay);
        pnlNhanSuLichLamViecChamBieuMau2.add(new JLabel("Khoa:")); pnlNhanSuLichLamViecChamBieuMau2.add(cmpNhanSuLichLamViecChamKhoa);
        pnlNhanSuLichLamViecChamBieuMau2.add(new JLabel("Phòng khám:")); pnlNhanSuLichLamViecChamBieuMau2.add(cmpNhanSuLichLamViecChamPhong);
        pnlNhanSuLichLamViecChamBieuMau2.add(new JLabel("Ghi chú:")); pnlNhanSuLichLamViecChamBieuMau2.add(txtNhanSuLichLamViecChamGhiChu);
        pnlNhanSuLichLamViecChamBieuMau2.add(new JLabel("")); pnlNhanSuLichLamViecChamBieuMau2.add(chkNhanSuLichLamViecChamBoQuaChuNhat);

        if (JOptionPane.showConfirmDialog(pnlNhanSuLichLamViecChamLichLamViecKhungHienThi, pnlNhanSuLichLamViecChamBieuMau2, "Xếp Lịch Làm Việc / Hàng Loạt", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        if (!auth.equals(KhamBenhPhienNguCanh.current())) return;
        try {
            LocalDate tuNgay = LocalDate.parse(txtNhanSuLichLamViecChamTuNgay.getText().trim(), NGAY_DINH_DANG);
            LocalDate denNgay = LocalDate.parse(txtNhanSuLichLamViecChamDenNgay.getText().trim(), NGAY_DINH_DANG);
            EmployeeRow emp = (EmployeeRow) cmpNhanSuLichLamViecChamNhanVien.getSelectedItem();
            ShiftOption caTruc = (ShiftOption) cmpNhanSuLichLamViecChamCaTruc.getSelectedItem();
            DepartmentOption dept = (DepartmentOption) cmpNhanSuLichLamViecChamKhoa.getSelectedItem();
            RoomOption phong = (RoomOption) cmpNhanSuLichLamViecChamPhong.getSelectedItem();
            Integer deptId = dept != null && dept.id() > 0 ? dept.id() : null;
            Integer maPhong = phong != null && phong.id() > 0 ? phong.id() : null;
            boolean boQuaChuNhat = chkNhanSuLichLamViecChamBoQuaChuNhat.isSelected();
            String ghiChu = txtNhanSuLichLamViecChamGhiChu.getText().trim();
            new SwingWorker<Integer, Void>() {
                private String loiThanhVien;
                private java.util.List<LocalDate> ngayNghi = java.util.List.of();
                @Override protected Integer doInBackground() {
                    try {
                        var xuLy = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new LichLamViecChamCongHandler(congDoc));
                        ngayNghi = xuLy.getNgayNghiPhep(emp.id(), auth.idCoSo(), tuNgay, denNgay, auth.idNhanVien());
                        return xuLy.createLichLamViecHangLoat(emp.id(), caTruc.id(), auth.idCoSo(), deptId, maPhong,
                                tuNgay, denNgay, boQuaChuNhat, ghiChu, auth.idNhanVien());
                    } catch (Exception ex) {
                        loiThanhVien = ex.getMessage();
                        return 0;
                    }
                }
                @Override protected void done() {
                    try {
                        int soLuong = get();
                        if (loiThanhVien != null) JOptionPane.showMessageDialog(pnlNhanSuLichLamViecChamLichLamViecKhungHienThi, loiThanhVien, "Lỗi", JOptionPane.ERROR_MESSAGE);
                        else {
                            loadNhanSuLichLamViecTheoThang(maTranThang, maTranNam, tuKhoaCuoi, cuoiKhoa);
                            if (batNutChuyenToCacLichLamViec != null) batNutChuyenToCacLichLamViec.run();
                            if (trangThaiBat != null) trangThaiBat.accept("Đã xếp " + soLuong + " ca trực cho " + emp.hoTen());
                            if (!ngayNghi.isEmpty()) JOptionPane.showMessageDialog(pnlNhanSuLichLamViecChamLichLamViecKhungHienThi,
                                    "Đã xếp " + soLuong + " ca. Không xếp các ngày " + emp.hoTen() + " đã được duyệt nghỉ phép:\n"
                                            + ngayNghi.stream().limit(15).map(NGAY_DINH_DANG::format).collect(java.util.stream.Collectors.joining(", "))
                                            + (ngayNghi.size() > 15 ? " và " + (ngayNghi.size() - 15) + " ngày khác" : ""),
                                    "Có ngày nghỉ phép", JOptionPane.WARNING_MESSAGE);
                        }
                    } catch (Exception ignored) {}
                }
            }.execute();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(pnlNhanSuLichLamViecChamLichLamViecKhungHienThi, "Ngày làm việc không đúng định dạng dd/MM/yyyy.", "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Mở ca trực bộ quản lý
    public void openNhanSuDanhMucCaTruc() {
        if (GraphicsEnvironment.isHeadless()) return;
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) return;
        DanhMucCaTrucBieuMau.openNhanSuDanhMucCaTrucHopThoai(pnlNhanSuLichLamViecChamLichLamViecKhungHienThi, congDoc, auth.idNhanVien());
    }

    // In matrix
    public void printNhanSuLichLamViecVaCaTruc(boolean isAttendance) {
        if (GraphicsEnvironment.isHeadless()) return;
        JTable tblNhanSuLichLamViecChamDich = isAttendance ? tblNhanSuLichLamViecChamChamCong : tblNhanSuLichLamViecChamLichLamViec;
        String tieuDe = isAttendance ? "BẢNG CHẤM CÔNG THÁNG " + maTranThang + "/" + maTranNam
                : "BẢNG PHÂN CÔNG LỊCH LÀM VIỆC THÁNG " + maTranThang + "/" + maTranNam;
        String tieuDePhu = "Khoa: " + cuoiKhoa + "  •  Tổng số nhân sự: " + tblNhanSuLichLamViecChamDich.getRowCount();
        PhieuLuongInHopThoai.openHopThoaiInBangLuongTheoBang(SwingUtilities.getWindowAncestor(tblNhanSuLichLamViecChamDich), tieuDe, tieuDePhu, tblNhanSuLichLamViecChamDich);
    }

    // Xóa đang chọn lịch làm việc
    public void deleteNhanSuLichTrucDangChon() {
        if (GraphicsEnvironment.isHeadless()) return;
        int dong = tblNhanSuLichLamViecChamLichLamViec.getSelectedRow();
        int col = tblNhanSuLichLamViecChamLichLamViec.getSelectedColumn();
        if (dong < 0 || col < 3) {
            JOptionPane.showMessageDialog(pnlNhanSuLichLamViecChamLichLamViecKhungHienThi, "Vui lòng chọn ô ngày có ca trực muốn xóa.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<ScheduleRow> shifts = anhXaLichLamViecO.getOrDefault(dong + ":" + (col - 2), List.of());
        if (shifts.isEmpty()) {
            JOptionPane.showMessageDialog(pnlNhanSuLichLamViecChamLichLamViecKhungHienThi, "Ô ngày đang chọn chưa có ca trực.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        ScheduleRow selected = chooseShift(shifts, LichLamViecVaChamCongDieuKhien::scheduleDescription,
                pnlNhanSuLichLamViecChamLichLamViecKhungHienThi, "Chọn ca trực cần xóa");
        if (selected != null) deleteNhanSuLichTrucTheoDong(selected);
    }

    // Xóa lịch làm việc dòng
    private void deleteNhanSuLichTrucTheoDong(ScheduleRow s) {
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) return;
        if (JOptionPane.showConfirmDialog(pnlNhanSuLichLamViecChamLichLamViecKhungHienThi,
                "Ca trực: " + s.tenCaTruc() + " (" + s.gioBatDau() + " - " + s.gioKetThuc() + ")\n"
                        + "Nhân viên: " + s.tenNhanVien() + " | Ngày: " + s.ngayLamViec().format(NGAY_DINH_DANG)
                        + "\nTrạng thái: " + s.trangThai() + "\n\nBạn có muốn XÓA lịch trực này không?",
                "Chi Tiết / Xóa Lịch Trực", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                try { vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new LichLamViecChamCongHandler(congDoc)).deleteLichLamViec(s.id(), auth.idNhanVien()); return null; }
                catch (Exception ex) { return ex.getMessage(); }
            }
            @Override protected void done() {
                try {
                    String err = get();
                    if (err != null) JOptionPane.showMessageDialog(pnlNhanSuLichLamViecChamLichLamViecKhungHienThi, err, "Lỗi", JOptionPane.ERROR_MESSAGE);
                    else { loadNhanSuLichLamViecTheoThang(maTranThang, maTranNam, tuKhoaCuoi, cuoiKhoa); if (trangThaiBat != null) trangThaiBat.accept("Đã xóa lịch trực."); }
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Mở adjust chấm công hộp thoại
    public void openNhanSuHopThoaiDieuChinhChamCong() {
        if (GraphicsEnvironment.isHeadless()) return;
        var auth = KhamBenhPhienNguCanh.current();
        int dong = tblNhanSuLichLamViecChamChamCong.getSelectedRow();
        int col = tblNhanSuLichLamViecChamChamCong.getSelectedColumn();
        if (auth == null || dong < 0 || col < 3) {
            JOptionPane.showMessageDialog(pnlNhanSuLichLamViecChamChamCongKhungHienThi, "Vui lòng chọn một ô ngày đã có chấm công.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<AttendanceRow> shifts = anhXaChamCongO.getOrDefault(dong + ":" + (col - 2), List.of());
        if (shifts.isEmpty()) {
            JOptionPane.showMessageDialog(pnlNhanSuLichLamViecChamChamCongKhungHienThi, "Ngày đang chọn chưa có dữ liệu chấm công.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        AttendanceRow att = chooseShift(shifts, LichLamViecVaChamCongDieuKhien::attendanceDescription,
                pnlNhanSuLichLamViecChamChamCongKhungHienThi, "Chọn ca cần điều chỉnh giờ công");
        if (att != null) dieuChinhChamCong(att);
    }

    private void moDanhSachThieuCheckOut() {
        if (GraphicsEnvironment.isHeadless()) return;
        var auth = KhamBenhPhienNguCanh.current();
        if (!vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.duocPhep(auth, "NHAN_SU",
                vn.clinicmanagement.domain.common.enums.HanhDongQuyen.QUAN_LY_CHAM_CONG)) {
            baoLoiChamCong("Không có quyền điều chỉnh giờ công.");
            return;
        }
        var cacCa = tatCaChamCong.stream().filter(r -> "THIEU_CHECK_OUT".equals(r.trangThai()))
                .map(r -> new ShiftChoice<>(r, r.hoTen() + " | " + r.ngayLamViec() + " | " + r.tenCaTruc())).toList();
        if (cacCa.isEmpty()) {
            JOptionPane.showMessageDialog(pnlNhanSuLichLamViecChamChamCongKhungHienThi,
                    "Không có ca thiếu check-out trong tháng đang xem.");
            return;
        }
        Object chon = JOptionPane.showInputDialog(pnlNhanSuLichLamViecChamChamCongKhungHienThi,
                "Chọn ca để xác nhận giờ ra.", "Ca thiếu check-out", JOptionPane.QUESTION_MESSAGE,
                null, cacCa.toArray(), cacCa.get(0));
        int viTri = cacCa.indexOf(chon);
        if (viTri >= 0) dieuChinhChamCong(cacCa.get(viTri).row());
    }

    private void dieuChinhChamCong(AttendanceRow att) {
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) return;
        JTextField txtNhanSuLichLamViecChamTrong = new JTextField(att.gioVao() != null ? att.gioVao().format(DINH_DANG_NGAY_GIO) : "", 16);
        JTextField txtNhanSuLichLamViecChamDauRa = new JTextField(att.gioRa() != null ? att.gioRa().format(DINH_DANG_NGAY_GIO) : "", 16);
        JComboBox<String> cmpNhanSuLichLamViecChamTrangThai = new JComboBox<>(new String[]{"Tự tính theo giờ vào/ra", "NGHI_PHEP"});
        cmpNhanSuLichLamViecChamTrangThai.setSelectedIndex("NGHI_PHEP".equals(att.trangThai()) ? 1 : 0);

        JPanel pnlNhanSuLichLamViecChamBieuMau = new JPanel(new GridLayout(0, 2, 8, 6));
        pnlNhanSuLichLamViecChamBieuMau.add(new JLabel("Nhân viên:")); pnlNhanSuLichLamViecChamBieuMau.add(new JLabel(att.hoTen()));
        pnlNhanSuLichLamViecChamBieuMau.add(new JLabel("Ca làm việc:"));
        pnlNhanSuLichLamViecChamBieuMau.add(new JLabel(att.tenCaTruc() + " — " + att.ngayLamViec().format(NGAY_DINH_DANG)));
        pnlNhanSuLichLamViecChamBieuMau.add(new JLabel("Giờ vào (HH:mm dd/MM/yyyy):")); pnlNhanSuLichLamViecChamBieuMau.add(txtNhanSuLichLamViecChamTrong);
        pnlNhanSuLichLamViecChamBieuMau.add(new JLabel("Giờ ra (HH:mm dd/MM/yyyy):")); pnlNhanSuLichLamViecChamBieuMau.add(txtNhanSuLichLamViecChamDauRa);
        pnlNhanSuLichLamViecChamBieuMau.add(new JLabel("Trạng thái:")); pnlNhanSuLichLamViecChamBieuMau.add(cmpNhanSuLichLamViecChamTrangThai);

        if (JOptionPane.showConfirmDialog(pnlNhanSuLichLamViecChamChamCongKhungHienThi, pnlNhanSuLichLamViecChamBieuMau, "Điều Chỉnh Giờ Công", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            var dinhDangNghiemNgat = java.time.format.DateTimeFormatter.ofPattern("HH:mm dd/MM/uuuu")
                    .withResolverStyle(java.time.format.ResolverStyle.STRICT);
            LocalDateTime inDt = txtNhanSuLichLamViecChamTrong.getText().trim().isEmpty() ? null : LocalDateTime.parse(txtNhanSuLichLamViecChamTrong.getText().trim(), dinhDangNghiemNgat);
            LocalDateTime dauRaNgayGio = txtNhanSuLichLamViecChamDauRa.getText().trim().isEmpty() ? null : LocalDateTime.parse(txtNhanSuLichLamViecChamDauRa.getText().trim(), dinhDangNghiemNgat);
            String trangThaiKeTiep = Objects.toString(cmpNhanSuLichLamViecChamTrangThai.getSelectedItem(), "DUNG_GIO");
            new SwingWorker<String, Void>() {
                @Override protected String doInBackground() {
                    try { vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new LichLamViecChamCongHandler(congDoc)).adjustBanGhiChamCong(att.id(), inDt, dauRaNgayGio, trangThaiKeTiep, auth.idNhanVien()); return null; }
                    catch (Exception ex) { return ex.getMessage(); }
                }
                @Override protected void done() {
                    try {
                        String err = get();
                        if (err != null) JOptionPane.showMessageDialog(pnlNhanSuLichLamViecChamChamCongKhungHienThi, err, "Lỗi", JOptionPane.ERROR_MESSAGE);
                        else { loadNhanSuBangChamCongTheoThang(maTranThang, maTranNam, tuKhoaCuoi, cuoiKhoa); if (trangThaiBat != null) trangThaiBat.accept("Đã điều chỉnh giờ công cho " + att.hoTen()); }
                    } catch (Exception ignored) {}
                }
            }.execute();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(pnlNhanSuLichLamViecChamChamCongKhungHienThi, "Định dạng ngày giờ phải là HH:mm dd/MM/yyyy.", "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Bọc giao diện matrix với legend
    private JPanel wrapMatrixWithLegend(JTable tblNhanSuLichLamViecChamDanhSach2, String legendText) {
        JPanel pnlNhanSuLichLamViecChamKhung = new JPanel(new BorderLayout());
        pnlNhanSuLichLamViecChamKhung.setBackground(Color.WHITE);
        JLabel lblNhanSuLichLamViecChamChuGiai = new JLabel(legendText);
        lblNhanSuLichLamViecChamChuGiai.setFont(UngDungPhongChu.NHO);
        lblNhanSuLichLamViecChamChuGiai.setForeground(new Color(65, 80, 95));
        lblNhanSuLichLamViecChamChuGiai.setBackground(new Color(245, 248, 252));
        lblNhanSuLichLamViecChamChuGiai.setOpaque(true);
        lblNhanSuLichLamViecChamChuGiai.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(220, 228, 238)),
                new EmptyBorder(4, 8, 4, 8)));
        pnlNhanSuLichLamViecChamKhung.add(lblNhanSuLichLamViecChamChuGiai, BorderLayout.NORTH);
        pnlNhanSuLichLamViecChamKhung.add(scrollOf(tblNhanSuLichLamViecChamDanhSach2), BorderLayout.CENTER);
        return pnlNhanSuLichLamViecChamKhung;
    }

    // Cấu hình matrix bảng
    private void configureMatrixTable(JTable tblNhanSuLichLamViecChamDanhSach, int days, int summaryCols, boolean isAttendance) {
        tblNhanSuLichLamViecChamDanhSach.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        tblNhanSuLichLamViecChamDanhSach.setCellSelectionEnabled(true);
        tblNhanSuLichLamViecChamDanhSach.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblNhanSuLichLamViecChamDanhSach.setShowGrid(true);
        tblNhanSuLichLamViecChamDanhSach.setGridColor(new Color(230, 234, 240));
        var cm = tblNhanSuLichLamViecChamDanhSach.getColumnModel();
        if (cm.getColumnCount() < 3 + days + summaryCols) return;
        cm.getColumn(0).setPreferredWidth(38);
        cm.getColumn(1).setPreferredWidth(72);
        cm.getColumn(2).setPreferredWidth(155);
        for (int d = 1; d <= days; d++) {
            int width = 40;
            for (int row = 0; row < tblNhanSuLichLamViecChamDanhSach.getRowCount(); row++) {
                String value = Objects.toString(tblNhanSuLichLamViecChamDanhSach.getValueAt(row, 2 + d), "");
                width = Math.max(width, tblNhanSuLichLamViecChamDanhSach.getFontMetrics(UngDungPhongChu.NHO.deriveFont(Font.BOLD)).stringWidth(value) + 14);
            }
            cm.getColumn(2 + d).setPreferredWidth(width);
        }
        for (int s = 0; s < summaryCols; s++) cm.getColumn(3 + days + s).setPreferredWidth(68);
        var cmpNhanSuLichLamViecChamBoVe = new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblNhanSuLichLamViecChamBang, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel lblNhanSuLichLamViecChamThongTin = (JLabel) super.getTableCellRendererComponent(tblNhanSuLichLamViecChamBang, value, isSelected, hasFocus, row, col);
                lblNhanSuLichLamViecChamThongTin.setHorizontalAlignment(col == 2 ? SwingConstants.LEFT : SwingConstants.CENTER);
                lblNhanSuLichLamViecChamThongTin.setToolTipText(null);
                if (!isSelected) {
                    lblNhanSuLichLamViecChamThongTin.setBackground(Color.WHITE);
                    lblNhanSuLichLamViecChamThongTin.setForeground(new Color(30, 35, 45));
                    if (col >= 3 && col < 3 + days) {
                        int day = col - 2;
                        boolean chuNhat = LocalDate.of(maTranNam, maTranThang, day).getDayOfWeek() == DayOfWeek.SUNDAY;
                        String vanBan = Objects.toString(value, "");
                        if (!vanBan.isEmpty()) {
                            lblNhanSuLichLamViecChamThongTin.setFont(UngDungPhongChu.NHO.deriveFont(Font.BOLD));
                            applyMatrixBadgeColors(lblNhanSuLichLamViecChamThongTin, vanBan, isAttendance);
                        } else if (chuNhat) {
                            lblNhanSuLichLamViecChamThongTin.setBackground(new Color(243, 244, 247));
                        }
                    } else if (col >= 3 + days) {
                        lblNhanSuLichLamViecChamThongTin.setFont(UngDungPhongChu.THAN_DAM);
                        lblNhanSuLichLamViecChamThongTin.setBackground(new Color(248, 250, 253));
                    }
                }
                if (col >= 3 && col < 3 + days) {
                    int day = col - 2;
                    String tooltip = isAttendance
                            ? anhXaChamCongO.getOrDefault(row + ":" + day, List.of()).stream()
                                    .map(LichLamViecVaChamCongDieuKhien::attendanceDescription).collect(Collectors.joining(" | "))
                            : anhXaLichLamViecO.getOrDefault(row + ":" + day, List.of()).stream()
                                    .map(LichLamViecVaChamCongDieuKhien::scheduleDescription).collect(Collectors.joining(" | "));
                    lblNhanSuLichLamViecChamThongTin.setToolTipText(tooltip.isEmpty() ? null : tooltip);
                }
                return lblNhanSuLichLamViecChamThongTin;
            }
        };
        for (int c = 0; c < cm.getColumnCount(); c++) cm.getColumn(c).setCellRenderer(cmpNhanSuLichLamViecChamBoVe);
    }

    // Áp dụng matrix nhãn trạng thái colors
    private static void applyMatrixBadgeColors(JLabel lblNhanSuLichLamViecChamThongTin2, String badge, boolean isAttendance) {
        if (isAttendance) {
            if (badge.contains(":")) {
                List<String> statuses = Arrays.stream(badge.split(" ")).map(value -> value.substring(value.indexOf(':') + 1)).toList();
                badge = statuses.stream().allMatch("✓"::equals) ? "✓"
                        : statuses.contains("MS") ? "MS" : statuses.contains("M") ? "M" : statuses.contains("S") ? "S" : "?";
            }
            switch (badge) {
                case "✓" -> { lblNhanSuLichLamViecChamThongTin2.setBackground(new Color(232, 245, 233)); lblNhanSuLichLamViecChamThongTin2.setForeground(new Color(27, 94, 32)); }
                case "M" -> { lblNhanSuLichLamViecChamThongTin2.setBackground(new Color(255, 243, 224)); lblNhanSuLichLamViecChamThongTin2.setForeground(new Color(230, 81, 0)); }
                case "S" -> { lblNhanSuLichLamViecChamThongTin2.setBackground(new Color(255, 253, 231)); lblNhanSuLichLamViecChamThongTin2.setForeground(new Color(245, 127, 23)); }
                case "MS" -> { lblNhanSuLichLamViecChamThongTin2.setBackground(new Color(255, 235, 238)); lblNhanSuLichLamViecChamThongTin2.setForeground(new Color(183, 28, 28)); }
                default -> { lblNhanSuLichLamViecChamThongTin2.setBackground(new Color(236, 239, 241)); lblNhanSuLichLamViecChamThongTin2.setForeground(new Color(69, 90, 100)); }
            }
        } else {
            switch (badge) {
                case "S", "S/C" -> { lblNhanSuLichLamViecChamThongTin2.setBackground(new Color(227, 242, 253)); lblNhanSuLichLamViecChamThongTin2.setForeground(new Color(13, 71, 161)); }
                case "C" -> { lblNhanSuLichLamViecChamThongTin2.setBackground(new Color(255, 248, 225)); lblNhanSuLichLamViecChamThongTin2.setForeground(new Color(230, 81, 0)); }
                case "HC" -> { lblNhanSuLichLamViecChamThongTin2.setBackground(new Color(232, 245, 233)); lblNhanSuLichLamViecChamThongTin2.setForeground(new Color(27, 94, 32)); }
                default -> { lblNhanSuLichLamViecChamThongTin2.setBackground(new Color(243, 229, 245)); lblNhanSuLichLamViecChamThongTin2.setForeground(new Color(74, 20, 140)); }
            }
        }
    }

    private record ShiftChoice<T>(T row, String label) {
        @Override public String toString() { return label; }
    }

    private static <T> T chooseShift(List<T> rows, Function<T, String> describe, Component parent, String title) {
        if (rows.isEmpty()) return null;
        if (rows.size() == 1) return rows.get(0);
        List<ShiftChoice<T>> choices = rows.stream().map(row -> new ShiftChoice<>(row, describe.apply(row))).toList();
        Object selected = JOptionPane.showInputDialog(parent, "Ngày này có nhiều ca. Vui lòng chọn đúng ca:", title,
                JOptionPane.QUESTION_MESSAGE, null, choices.toArray(), choices.get(0));
        int index = choices.indexOf(selected);
        return index < 0 ? null : choices.get(index).row();
    }

    private static String scheduleDescription(ScheduleRow row) {
        return row.tenNhanVien() + " | " + row.tenCaTruc() + " (" + row.gioBatDau() + "–" + row.gioKetThuc() + ")"
                + " | " + row.tenKhoa() + " — " + row.tenPhong();
    }

    private static String attendanceDescription(AttendanceRow row) {
        String in = row.gioVao() == null ? "-" : row.gioVao().format(DINH_DANG_NGAY_GIO);
        String out = row.gioRa() == null ? "-" : row.gioRa().format(DINH_DANG_NGAY_GIO);
        return row.hoTen() + " | " + row.tenCaTruc() + " | Vào: " + in + " | Ra: " + out
                + " | " + row.soGioLam() + "h | " + Objects.toString(row.trangThai(), "");
    }

    private static int shiftOrder(String name) {
        return switch (shiftBadge(name)) { case "S" -> 0; case "HC" -> 1; case "C" -> 2; case "Đ" -> 3; default -> 4; };
    }

    // Xử lý ca trực nhãn trạng thái
    private static String shiftBadge(String shiftName) {
        if (shiftName == null) return "Ca";
        String thap = shiftName.toLowerCase(Locale.ROOT);
        if (thap.contains("sáng")) return "S";
        if (thap.contains("chiều")) return "C";
        if (thap.contains("hành chính")) return "HC";
        if (thap.contains("đêm") || thap.contains("trực")) return "Đ";
        return shiftName.length() > 3 ? shiftName.substring(0, 3) : shiftName;
    }

    // Xử lý chấm công nhãn trạng thái
    private static String attendanceBadge(String status) {
        if (status == null) return "?";
        return switch (status) {
            case "DUNG_GIO", "DI_DUNG_GIO" -> "✓";
            case "DI_MUON" -> "M";
            case "VE_SOM" -> "S";
            case "DI_MUON_VE_SOM" -> "MS";
            case "NGHI_PHEP" -> "P";
            case "VANG_MAT", "NGHI_KHONG_PHEP" -> "V";
            case "THIEU_CHECK_OUT" -> "!";
            default -> "?";
        };
    }
}

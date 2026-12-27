package vn.clinicmanagement.desktop.modules.billing.dialogs;

import vn.clinicmanagement.application.billing.dto.HoaDonDTO;
import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

import static vn.clinicmanagement.desktop.modules.billing.components.VienPhiHoaDonUi.formatDesignMoney;
import static vn.clinicmanagement.desktop.modules.billing.components.VienPhiHoaDonUi.safeMoney;

/**
 * Các hộp thoại nghiệp vụ mở từ nút Menu trên màn hình Thu Ngân / Viện Phí.
 */
public final class VienPhiMenuDialog {
    private VienPhiMenuDialog() {}

    // Tổng hợp các hóa đơn đã tải trong kỳ đang chọn.
    public static void openThuNganMenuTomTatHoaDonDaTai(Component parent, List<HoaDonDTO> currentInvoices) {
        if (GraphicsEnvironment.isHeadless()) return;
        BigDecimal soTienTong = BigDecimal.ZERO, tongBhyt = BigDecimal.ZERO, tongDaTra = BigDecimal.ZERO, tongCongNo = BigDecimal.ZERO;
        int soLuongDaTra = 0;
        for (HoaDonDTO inv : currentInvoices) {
            soTienTong = soTienTong.add(safeMoney(inv.tongSoTien()));
            tongBhyt = tongBhyt.add(safeMoney(inv.soTienBaoHiemDaTra()));
            tongDaTra = tongDaTra.add(safeMoney(inv.soTienDaThanhToan()));
            BigDecimal congNo = safeMoney(inv.soTienConLai()).max(BigDecimal.ZERO);
            tongCongNo = tongCongNo.add(congNo);
            if (safeMoney(inv.soTienDaThanhToan()).signum() > 0) soLuongDaTra++;
        }
        String msg = String.format(
                "Số hóa đơn đã tải: %d (Có thu tiền: %d)%nTổng chi phí: %s%nBHYT chi trả: %s%nThực thu: %s%nCòn nợ: %s",
                currentInvoices.size(), soLuongDaTra,
                formatDesignMoney(soTienTong), formatDesignMoney(tongBhyt),
                formatDesignMoney(tongDaTra), formatDesignMoney(tongCongNo));
        JOptionPane.showMessageDialog(parent, msg, "Tổng Hợp Hóa Đơn Đã Tải", JOptionPane.INFORMATION_MESSAGE);
    }

    // Hiển thị viện phí các tùy chọn hộp thoại
    public static void openThuNganMenuTuyChonVienPhi(Component parent, JComboBox<String> cmpThuNganVienPhiBoLocTrangThai, Runnable promptDateRange) {
        if (GraphicsEnvironment.isHeadless()) return;
        JPanel pnlThuNganVienPhiKhung = new JPanel(new GridLayout(0, 1, 0, 6));
        pnlThuNganVienPhiKhung.add(new JLabel("Trạng thái lọc hóa đơn:"));
        pnlThuNganVienPhiKhung.add(cmpThuNganVienPhiBoLocTrangThai);
        JButton btnThuNganVienPhiChonKhoangNgay = new JButton("Chọn khoảng ngày...");
        btnThuNganVienPhiChonKhoangNgay.addActionListener(e -> promptDateRange.run());
        pnlThuNganVienPhiKhung.add(btnThuNganVienPhiChonKhoangNgay);
        JOptionPane.showMessageDialog(parent, pnlThuNganVienPhiKhung, "Tùy Chọn Viện Phí", JOptionPane.PLAIN_MESSAGE);
    }

    // Hiển thị khoa phòng bộ lọc hộp thoại
    public static void openThuNganMenuLocTheoKhoa(
            Component parent,
            Map<Integer, IThongTinVienPhiTheoLuotKhamRepository.ThongTin> visitDetails,
            String currentFilter,
            Consumer<String> onSelected) {
        if (GraphicsEnvironment.isHeadless()) return;
        Set<String> depts = new LinkedHashSet<>();
        depts.add("");
        for (var info : visitDetails.values()) {
            if (info.khoa() != null && !info.khoa().isBlank()) depts.add(info.khoa());
        }
        JComboBox<String> cmpThuNganVienPhiDieuKhien = new JComboBox<>(depts.toArray(new String[0]));
        cmpThuNganVienPhiDieuKhien.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> lstThuNganVienPhiDanhSach, Object value, int index,
                    boolean selected, boolean focus) {
                super.getListCellRendererComponent(lstThuNganVienPhiDanhSach, value, index, selected, focus);
                if (Objects.toString(value, "").isEmpty()) setText("Tất cả khoa/phòng");
                return this;
            }
        });
        cmpThuNganVienPhiDieuKhien.setSelectedItem(currentFilter);
        int res = JOptionPane.showConfirmDialog(parent, cmpThuNganVienPhiDieuKhien, "Lọc Khoa Phòng", JOptionPane.OK_CANCEL_OPTION);
        if (res == JOptionPane.OK_OPTION) {
            onSelected.accept(Objects.toString(cmpThuNganVienPhiDieuKhien.getSelectedItem(), ""));
        }
    }

    // Liệt kê các hóa đơn còn nợ trong dữ liệu đã tải.
    public static void openThuNganMenuHoaDonChuaThanhToan(
            Component parent,
            List<HoaDonDTO> currentInvoices,
            Map<Integer, String> patientNamesByVisitId) {
        if (GraphicsEnvironment.isHeadless()) return;
        var moHinh = new DefaultTableModel(new String[]{"STT", "Mã HĐ", "Bệnh nhân", "Tổng tiền", "Còn nợ"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        int stt = 1;
        for (HoaDonDTO inv : currentInvoices) {
            BigDecimal congNo = safeMoney(inv.soTienConLai()).max(BigDecimal.ZERO);
            if (congNo.signum() > 0 && inv.trangThai() != TrangThaiHoaDon.DA_HUY) {
                String benhNhan = patientNamesByVisitId.getOrDefault(inv.idLuotKham(), "Lượt khám #" + inv.idLuotKham());
                moHinh.addRow(new Object[]{stt++, inv.soHoaDon(), benhNhan,
                        formatDesignMoney(safeMoney(inv.tongSoTien())), formatDesignMoney(congNo)});
            }
        }
        JTable tblThuNganVienPhiDanhSach = new JTable(moHinh);
        tblThuNganVienPhiDanhSach.setRowHeight(24);
        JScrollPane scrThuNganVienPhiVungCuon = new JScrollPane(tblThuNganVienPhiDanhSach);
        scrThuNganVienPhiVungCuon.setPreferredSize(new Dimension(620, 320));
        JOptionPane.showMessageDialog(parent, scrThuNganVienPhiVungCuon, "Danh Sách Hóa Đơn Còn Nợ", JOptionPane.PLAIN_MESSAGE);
    }

}

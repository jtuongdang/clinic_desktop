package vn.clinicmanagement.desktop.modules.billing.dialogs;

import vn.clinicmanagement.application.billing.HoaDonDuLieu;
import vn.clinicmanagement.application.billing.VienPhiManHinhReadConnection;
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

import static vn.clinicmanagement.desktop.modules.billing.components.VienPhiHoaDonUiHoTro.formatDesignMoney;
import static vn.clinicmanagement.desktop.modules.billing.components.VienPhiHoaDonUiHoTro.safeMoney;

/**
 * Các hộp thoại nghiệp vụ mở từ nút Menu trên màn hình Thu Ngân / Viện Phí.
 */
public final class VienPhiMenuHopThoaiHoTro {
    private VienPhiMenuHopThoaiHoTro() {}

    // Tổng hợp các hóa đơn đã tải trong kỳ đang chọn.
    public static void showLoadedInvoiceSummary(Component parent, List<HoaDonDuLieu> currentInvoices) {
        if (GraphicsEnvironment.isHeadless()) return;
        BigDecimal totalAmount = BigDecimal.ZERO, totalBhyt = BigDecimal.ZERO, totalPaid = BigDecimal.ZERO, totalDebt = BigDecimal.ZERO;
        int paidCount = 0;
        for (HoaDonDuLieu inv : currentInvoices) {
            totalAmount = totalAmount.add(safeMoney(inv.totalAmount()));
            totalBhyt = totalBhyt.add(safeMoney(inv.insurancePaidAmount()));
            totalPaid = totalPaid.add(safeMoney(inv.amountPaid()));
            BigDecimal debt = safeMoney(inv.remainingAmount()).max(BigDecimal.ZERO);
            totalDebt = totalDebt.add(debt);
            if (safeMoney(inv.amountPaid()).signum() > 0) paidCount++;
        }
        String msg = String.format(
                "Số hóa đơn đã tải: %d (Có thu tiền: %d)%nTổng chi phí: %s%nBHYT chi trả: %s%nThực thu: %s%nCòn nợ: %s",
                currentInvoices.size(), paidCount,
                formatDesignMoney(totalAmount), formatDesignMoney(totalBhyt),
                formatDesignMoney(totalPaid), formatDesignMoney(totalDebt));
        JOptionPane.showMessageDialog(parent, msg, "Tổng Hợp Hóa Đơn Đã Tải", JOptionPane.INFORMATION_MESSAGE);
    }

    // Hiển thị viện phí các tùy chọn hộp thoại
    public static void showBillingOptionsDialog(Component parent, JComboBox<String> cboFilterStatus, Runnable promptDateRange) {
        if (GraphicsEnvironment.isHeadless()) return;
        JPanel p = new JPanel(new GridLayout(0, 1, 0, 6));
        p.add(new JLabel("Trạng thái lọc hóa đơn:"));
        p.add(cboFilterStatus);
        JButton btnDate = new JButton("Chọn khoảng ngày...");
        btnDate.addActionListener(e -> promptDateRange.run());
        p.add(btnDate);
        JOptionPane.showMessageDialog(parent, p, "Tùy Chọn Viện Phí", JOptionPane.PLAIN_MESSAGE);
    }

    // Hiển thị khoa phòng bộ lọc hộp thoại
    public static void showDepartmentFilterDialog(
            Component parent,
            Map<Integer, VienPhiManHinhReadConnection.ThongTin> visitDetails,
            String currentFilter,
            Consumer<String> onSelected) {
        if (GraphicsEnvironment.isHeadless()) return;
        Set<String> depts = new LinkedHashSet<>();
        depts.add("");
        for (var info : visitDetails.values()) {
            if (info.department() != null && !info.department().isBlank()) depts.add(info.department());
        }
        JComboBox<String> cbo = new JComboBox<>(depts.toArray(new String[0]));
        cbo.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                if (Objects.toString(value, "").isEmpty()) setText("Tất cả khoa/phòng");
                return this;
            }
        });
        cbo.setSelectedItem(currentFilter);
        int res = JOptionPane.showConfirmDialog(parent, cbo, "Lọc Khoa Phòng", JOptionPane.OK_CANCEL_OPTION);
        if (res == JOptionPane.OK_OPTION) {
            onSelected.accept(Objects.toString(cbo.getSelectedItem(), ""));
        }
    }

    // Liệt kê các hóa đơn còn nợ trong dữ liệu đã tải.
    public static void showOutstandingInvoicesDialog(
            Component parent,
            List<HoaDonDuLieu> currentInvoices,
            Map<Integer, String> patientNamesByVisitId) {
        if (GraphicsEnvironment.isHeadless()) return;
        var model = new DefaultTableModel(new String[]{"STT", "Mã HĐ", "Bệnh nhân", "Tổng tiền", "Còn nợ"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        int stt = 1;
        for (HoaDonDuLieu inv : currentInvoices) {
            BigDecimal debt = safeMoney(inv.remainingAmount()).max(BigDecimal.ZERO);
            if (debt.signum() > 0 && inv.status() != TrangThaiHoaDon.DA_HUY) {
                String patient = patientNamesByVisitId.getOrDefault(inv.visitId(), "Lượt khám #" + inv.visitId());
                model.addRow(new Object[]{stt++, inv.invoiceNumber(), patient,
                        formatDesignMoney(safeMoney(inv.totalAmount())), formatDesignMoney(debt)});
            }
        }
        JTable tbl = new JTable(model);
        tbl.setRowHeight(24);
        JScrollPane sp = new JScrollPane(tbl);
        sp.setPreferredSize(new Dimension(620, 320));
        JOptionPane.showMessageDialog(parent, sp, "Danh Sách Hóa Đơn Còn Nợ", JOptionPane.PLAIN_MESSAGE);
    }

}

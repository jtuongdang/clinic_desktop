package vn.clinicmanagement.desktop.core.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;

/**
 * Bảng dữ liệu chuẩn cho phần mềm phòng khám / bệnh viện.
 */
public class CoKieuBang extends JTable {

    public CoKieuBang(DefaultTableModel model) {
        super(model);
        initStyle();
    }

    // Tạo mới thành phần
    public static JTable create(DefaultTableModel model) {
        return new CoKieuBang(model);
    }

    // Khởi tạo kiểu hiển thị
    private void initStyle() {
        setRowHeight(30);
        setFont(UngDungPhongChu.THAN);
        setShowGrid(true);
        setGridColor(new Color(225, 230, 235));
        setSelectionBackground(new Color(210, 230, 250));
        setSelectionForeground(Color.BLACK);

        JTableHeader thdDungChungCoKieuBangTieuDe = getTableHeader();
        thdDungChungCoKieuBangTieuDe.setPreferredSize(new Dimension(100, 32));
        thdDungChungCoKieuBangTieuDe.setFont(UngDungPhongChu.THAN_DAM);
        thdDungChungCoKieuBangTieuDe.setBackground(new Color(236, 240, 245));
        thdDungChungCoKieuBangTieuDe.setForeground(new Color(40, 50, 60));

        DefaultTableCellRenderer rdrDungChungCoKieuBangGiua = new DefaultTableCellRenderer();
        rdrDungChungCoKieuBangGiua.setHorizontalAlignment(SwingConstants.CENTER);
        if (getColumnCount() > 0) {
            getColumnModel().getColumn(0).setCellRenderer(rdrDungChungCoKieuBangGiua);
        }
    }
}

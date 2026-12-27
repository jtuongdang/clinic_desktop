package vn.clinicmanagement.desktop.modules.examination.components.common;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Tab bảng hiển thị danh sách nháp ("Đơn Đang Kê" / "Phiếu Đang Kê") dùng chung nút xóa dòng.
 */
public class PhieuChiDinhDangKeKhung extends JPanel {

    private final DefaultTableModel moHinhBang;
    private final JTable tblKhamBenhPhieuChiDinhDang;

    public PhieuChiDinhDangKeKhung(String removeButtonText, String[] columns, IntConsumer onRemoveRow) {
        super(new BorderLayout());
        setBackground(Color.WHITE);

        JPanel pnlKhamBenhPhieuChiDinhDangKhung = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        pnlKhamBenhPhieuChiDinhDangKhung.setBackground(new Color(245, 248, 252));
        pnlKhamBenhPhieuChiDinhDangKhung.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(210, 218, 228)));

        JButton btnKhamBenhPhieuChiDinhDangGoBo = new JButton(removeButtonText);
        btnKhamBenhPhieuChiDinhDangGoBo.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhPhieuChiDinhDangGoBo.setForeground(new Color(185, 25, 25));
        btnKhamBenhPhieuChiDinhDangGoBo.setBackground(Color.WHITE);
        btnKhamBenhPhieuChiDinhDangGoBo.setFocusPainted(false);
        pnlKhamBenhPhieuChiDinhDangKhung.add(btnKhamBenhPhieuChiDinhDangGoBo);
        add(pnlKhamBenhPhieuChiDinhDangKhung, BorderLayout.NORTH);

        moHinhBang = new DefaultTableModel(columns, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblKhamBenhPhieuChiDinhDang = new JTable(moHinhBang);
        tblKhamBenhPhieuChiDinhDang.setFont(UngDungPhongChu.THAN);
        tblKhamBenhPhieuChiDinhDang.setRowHeight(22);
        tblKhamBenhPhieuChiDinhDang.setShowGrid(true);
        tblKhamBenhPhieuChiDinhDang.setGridColor(new Color(225, 230, 238));
        add(new JScrollPane(tblKhamBenhPhieuChiDinhDang), BorderLayout.CENTER);

        btnKhamBenhPhieuChiDinhDangGoBo.addActionListener(e -> {
            int dong = tblKhamBenhPhieuChiDinhDang.getSelectedRow();
            if (dong >= 0 && onRemoveRow != null) {
                onRemoveRow.accept(dong);
            }
        });
    }

    // Gán các dòng
    public void setRows(List<Object[]> rows) {
        moHinhBang.setRowCount(0);
        if (rows != null) {
            for (Object[] dong : rows) {
                moHinhBang.addRow(dong);
            }
        }
    }
}

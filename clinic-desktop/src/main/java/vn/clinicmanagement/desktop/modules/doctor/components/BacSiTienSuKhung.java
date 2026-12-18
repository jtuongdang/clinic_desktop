package vn.clinicmanagement.desktop.modules.doctor.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.components.CoKieuBang;
import vn.clinicmanagement.desktop.modules.doctor.model.BenhNhanKhamDuLieu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * Bảng lịch sử khám bệnh và điều trị của bệnh nhân
 */
public class BacSiTienSuKhung extends JPanel {

    private final DefaultTableModel lichSuMoHinhBang;
    private final JTable tblBacSiTienSuLichSu;

    public BacSiTienSuKhung() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(210, 218, 226)));

        JLabel lblBacSiTienSuLichSuKhamDieuTri = new JLabel("Lịch Sử Khám và Điều Trị");
        lblBacSiTienSuLichSuKhamDieuTri.setFont(UngDungPhongChu.THAN_DAM);
        lblBacSiTienSuLichSuKhamDieuTri.setForeground(new Color(24, 75, 120));
        lblBacSiTienSuLichSuKhamDieuTri.setBorder(new EmptyBorder(6, 4, 4, 4));
        add(lblBacSiTienSuLichSuKhamDieuTri, BorderLayout.NORTH);

        String[] hCols = {"Ngày Vào", "Hình Thức Vào", "Khoa", "Phòng", "Ngày Ra", "Xử Trí", "Dịch", "Chẩn Đoán"};
        lichSuMoHinhBang = new DefaultTableModel(hCols, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };

        tblBacSiTienSuLichSu = CoKieuBang.create(lichSuMoHinhBang);
        tblBacSiTienSuLichSu.setFont(UngDungPhongChu.THAN);
        tblBacSiTienSuLichSu.setRowHeight(24);

        JScrollPane scrBacSiTienSuLichSuKhungCuon = new JScrollPane(tblBacSiTienSuLichSu);
        scrBacSiTienSuLichSuKhungCuon.setPreferredSize(new Dimension(500, 160));
        scrBacSiTienSuLichSuKhungCuon.setBorder(BorderFactory.createLineBorder(new Color(220, 226, 234)));
        add(scrBacSiTienSuLichSuKhungCuon, BorderLayout.CENTER);
    }

    // Cập nhật lịch sử
    public void capNhatBacSiLichSuTheoBenhNhan(BenhNhanKhamDuLieu p) {
        if (p == null) return;
        lichSuMoHinhBang.setRowCount(0);
        lichSuMoHinhBang.addRow(new Object[]{
                p.getAdmissionDate(), "Nhập viện", p.getDepartment().split(" > ")[0], "P.Điều Trị Ngoại", "", "Đang điều trị", "", p.getDiagnosis()
        });
        lichSuMoHinhBang.addRow(new Object[]{
                "13:42 07/11/2018", "Trực tiếp", "Khoa Khám bệnh", "P. Khám Tổng Hợp", "07:23 07/11/2018", "Nhập viện", "Ngoại Đầu cổ", p.getDiagnosis()
        });
    }
}

package vn.clinicmanagement.desktop.modules.system.dichvu;

import vn.clinicmanagement.desktop.modules.system.giaodien.DichVuCauHinhGiaoDien;

import vn.clinicmanagement.desktop.modules.system.giaodien.DichVuCauHinhGiaoDien;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

/** Hiển thị định mức hóa chất và vật tư hao phí của dịch vụ. */
final class CauHinhHoaChatXetNghiemKhung extends JPanel {
    private final DefaultTableModel moHinhThanhVien = new DefaultTableModel(
            new String[]{"Mã", "Loại", "Hóa chất / vật tư", "Đơn vị", "Quy cách", "Lượng định mức"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JLabel lblHeThongCauHinhHoaChatDangTaiDinhMuc = new JLabel("Đang tải định mức…");
    private final JButton btnHeThongCauHinhHoaChatChonHoaChatVatTu = new JButton("Chọn hóa chất và vật tư");

    CauHinhHoaChatXetNghiemKhung(Runnable openEditor) {
        super(new BorderLayout(0, 8));
        setName("labReagentConfiguration");
        setBackground(DichVuCauHinhGiaoDien.NEN);
        setBorder(new EmptyBorder(DichVuCauHinhGiaoDien.KHOANG_DEM_THE));
        lblHeThongCauHinhHoaChatDangTaiDinhMuc.setFont(UngDungPhongChu.THAN);
        DichVuCauHinhGiaoDien.styleButton(btnHeThongCauHinhHoaChatChonHoaChatVatTu);
        var pnlHeThongCauHinhHoaChatHanhDong = new JPanel(new BorderLayout(8, 0));
        pnlHeThongCauHinhHoaChatHanhDong.setOpaque(false);
        var pnlHeThongCauHinhHoaChatDieuKhien = new JPanel(new FlowLayout(FlowLayout.TRAILING, 0, 0));
        pnlHeThongCauHinhHoaChatDieuKhien.setOpaque(false);
        pnlHeThongCauHinhHoaChatDieuKhien.add(btnHeThongCauHinhHoaChatChonHoaChatVatTu);
        pnlHeThongCauHinhHoaChatHanhDong.add(lblHeThongCauHinhHoaChatDangTaiDinhMuc, BorderLayout.CENTER);
        pnlHeThongCauHinhHoaChatHanhDong.add(pnlHeThongCauHinhHoaChatDieuKhien, BorderLayout.EAST);
        btnHeThongCauHinhHoaChatChonHoaChatVatTu.addActionListener(event -> openEditor.run());
        add(pnlHeThongCauHinhHoaChatHanhDong, BorderLayout.NORTH);

        var tblHeThongCauHinhHoaChatBang = new JTable(moHinhThanhVien);
        tblHeThongCauHinhHoaChatBang.setName("labReagentRows");
        tblHeThongCauHinhHoaChatBang.getAccessibleContext().setAccessibleName("Định mức hóa chất và vật tư xét nghiệm");
        tblHeThongCauHinhHoaChatBang.setFont(UngDungPhongChu.THAN);
        tblHeThongCauHinhHoaChatBang.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblHeThongCauHinhHoaChatBang.setRowHeight(28);
        tblHeThongCauHinhHoaChatBang.setFillsViewportHeight(true);
        tblHeThongCauHinhHoaChatBang.setAutoCreateRowSorter(true);
        tblHeThongCauHinhHoaChatBang.getColumnModel().getColumn(1).setPreferredWidth(100);
        tblHeThongCauHinhHoaChatBang.getColumnModel().getColumn(2).setPreferredWidth(250);
        tblHeThongCauHinhHoaChatBang.getColumnModel().getColumn(3).setPreferredWidth(100);
        add(new JScrollPane(tblHeThongCauHinhHoaChatBang), BorderLayout.CENTER);
    }

    // Hiển thị definition
    void hienThiDinhNghiaHoaChatXetNghiem(String definition, String legacy) {
        moHinhThanhVien.setRowCount(0);
        try {
            var giaTri = VatTuHaoPhiCauHinh.readCauHinhVatTuHaoPhi(definition);
            for (var dongChiTiet : giaTri.cacDong()) {
                moHinhThanhVien.addRow(new Object[]{dongChiTiet.ma(), dongChiTiet.typeLabel(), dongChiTiet.ten(), dongChiTiet.donVi(),
                        dongChiTiet.quyCachDongGoi(), dongChiTiet.soLuong().stripTrailingZeros()});
            }
            if (!giaTri.cacDong().isEmpty()) {
                long cacHoaChat=giaTri.cacDong().stream().filter(line->"HOA_CHAT".equals(line.loaiMatHang())).count();
                long vatTu=giaTri.cacDong().size()-cacHoaChat;
                lblHeThongCauHinhHoaChatDangTaiDinhMuc.setText(giaTri.cacDong().size() + " dòng định mức · " + cacHoaChat + " hóa chất · " + vatTu + " vật tư · " + giaTri.giaiDoan().title()
                        + (giaTri.lamTron() ? " · Làm tròn số lượng" : "")
                        + (giaTri.giaiDoan() == VatTuHaoPhiCauHinh.Stage.RESULT ? "" : " · Chưa tự động ghi tiêu hao ở bước đã chọn"));
            } else {
                lblHeThongCauHinhHoaChatDangTaiDinhMuc.setText(definition.isBlank() && !legacy.isBlank()
                        ? "Có cấu hình cũ. Mở bộ chọn để cập nhật định mức."
                        : "Dịch vụ chưa có định mức hóa chất hoặc vật tư.");
            }
        } catch (IllegalArgumentException ex) {
            lblHeThongCauHinhHoaChatDangTaiDinhMuc.setText(ex.getMessage());
        }
    }

    // Gán cho phép sửa
    void setEditable(boolean editable) {
        btnHeThongCauHinhHoaChatChonHoaChatVatTu.setEnabled(editable);
    }
}

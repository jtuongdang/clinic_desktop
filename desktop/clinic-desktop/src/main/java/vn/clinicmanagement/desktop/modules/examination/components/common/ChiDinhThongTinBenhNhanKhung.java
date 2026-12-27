package vn.clinicmanagement.desktop.modules.examination.components.common;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Banner thông tin hành chính bệnh nhân góc phải trên các màn hình chỉ định (Thuốc, Vật Tư).
 */
public class ChiDinhThongTinBenhNhanKhung extends JPanel {

    private final JLabel lblKhamBenhChiDinhThongTinDong1;
    private final JLabel lblKhamBenhChiDinhThongTinDong2;
    private final JLabel lblKhamBenhChiDinhThongTinDong3;
    private final JLabel lblKhamBenhChiDinhThongTinBaoHiemNhan;

    public ChiDinhThongTinBenhNhanKhung(String initialLine1, String initialLine2, String initialLine3) {
        super(new BorderLayout(8, 0));
        setOpaque(false);
        setBorder(new EmptyBorder(2, 6, 2, 12));

        JPanel pnlKhamBenhChiDinhThongTinVanBan = new JPanel(new GridLayout(3, 1, 0, 0));
        pnlKhamBenhChiDinhThongTinVanBan.setOpaque(false);

        lblKhamBenhChiDinhThongTinDong1 = new JLabel(initialLine1, SwingConstants.RIGHT);
        lblKhamBenhChiDinhThongTinDong1.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhChiDinhThongTinDong1.setForeground(new Color(125, 20, 20));

        lblKhamBenhChiDinhThongTinDong2 = new JLabel(initialLine2, SwingConstants.RIGHT);
        lblKhamBenhChiDinhThongTinDong2.setFont(UngDungPhongChu.NHO);
        lblKhamBenhChiDinhThongTinDong2.setForeground(new Color(125, 20, 20));

        lblKhamBenhChiDinhThongTinDong3 = new JLabel(initialLine3, SwingConstants.RIGHT);
        lblKhamBenhChiDinhThongTinDong3.setFont(UngDungPhongChu.NHO);
        lblKhamBenhChiDinhThongTinDong3.setForeground(new Color(125, 20, 20));

        pnlKhamBenhChiDinhThongTinVanBan.add(lblKhamBenhChiDinhThongTinDong1);
        pnlKhamBenhChiDinhThongTinVanBan.add(lblKhamBenhChiDinhThongTinDong2);
        pnlKhamBenhChiDinhThongTinVanBan.add(lblKhamBenhChiDinhThongTinDong3);

        lblKhamBenhChiDinhThongTinBaoHiemNhan = new JLabel("<html><center><font color='#800000'><b>Viện<br>phí</b></font></center></html>", SwingConstants.CENTER);
        lblKhamBenhChiDinhThongTinBaoHiemNhan.setFont(UngDungPhongChu.THAN_DAM);
        lblKhamBenhChiDinhThongTinBaoHiemNhan.setForeground(new Color(145, 20, 20));
        lblKhamBenhChiDinhThongTinBaoHiemNhan.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(210, 220, 232)),
                new EmptyBorder(0, 10, 0, 4)));

        add(pnlKhamBenhChiDinhThongTinVanBan, BorderLayout.CENTER);
        add(lblKhamBenhChiDinhThongTinBaoHiemNhan, BorderLayout.EAST);
    }

    // Gắn kết bệnh nhân
    public void bindPatient(AdminPatientItem patient) {
        if (patient == null) return;
        String ten = KhamBenhThanhPhanGiaoDien.safeText(patient.tenThanhVien, "Bệnh nhân");
        String ma = KhamBenhThanhPhanGiaoDien.safeText(patient.maThanhVien, "");
        String namSinh = KhamBenhThanhPhanGiaoDien.safeText(patient.namSinhThanhVien, "");
        String tuoi = KhamBenhThanhPhanGiaoDien.safeText(patient.bangThongBaoTuoi, KhamBenhThanhPhanGiaoDien.safeText(patient.bieuMauTuoi, ""));
        String gioiTinh = KhamBenhThanhPhanGiaoDien.safeText(patient.gioiTinhThanhVien, "");

        lblKhamBenhChiDinhThongTinDong1.setText(ten + " | " + ma + " | " + namSinh + (tuoi.isEmpty() ? "" : " (" + tuoi + ")")
                + (gioiTinh.isEmpty() ? "" : " | " + gioiTinh));

        String loaiYeuCau = KhamBenhThanhPhanGiaoDien.safeText(patient.loaiYeuCauThanhVien, "Viện phí");
        String maBhyt = KhamBenhThanhPhanGiaoDien.safeText(patient.soBhytThanhVien, "");
        lblKhamBenhChiDinhThongTinDong2.setText("Mã VP : " + KhamBenhThanhPhanGiaoDien.safeText(patient.maHoaDonThanhVien, "")
                + (maBhyt.isEmpty() ? " | " + loaiYeuCau : " | " + maBhyt));

        lblKhamBenhChiDinhThongTinDong3.setText(KhamBenhThanhPhanGiaoDien.safeText(patient.bangThongBaoDiaChi, KhamBenhThanhPhanGiaoDien.safeText(patient.diaChiThanhVien, "")));

        boolean isBhyt = loaiYeuCau.contains("BHYT") || loaiYeuCau.contains("hiểm");
        int tyLe = patient.tyLeBhytThanhVien > 0 ? patient.tyLeBhytThanhVien : 80;
        lblKhamBenhChiDinhThongTinBaoHiemNhan.setText(isBhyt
                ? "<html><center><font color='#800000'><b>BHYT</b></font><br><font color='#0044CC'><b>" + tyLe + "%</b></font></center></html>"
                : "<html><center><font color='#800000'><b>Viện<br>phí</b></font></center></html>");
    }

    // Lấy dòng 1 nội dung chữ
    public String getLine1Text() {
        return lblKhamBenhChiDinhThongTinDong1.getText();
    }
}

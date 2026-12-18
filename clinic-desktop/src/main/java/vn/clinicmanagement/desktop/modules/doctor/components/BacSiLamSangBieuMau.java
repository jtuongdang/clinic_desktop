package vn.clinicmanagement.desktop.modules.doctor.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.doctor.model.BenhNhanKhamDuLieu;

import javax.swing.*;
import java.awt.*;

/**
 * Lưới thông tin hành chính, bảo hiểm y tế và chẩn đoán lâm sàng bệnh nhân
 */
public class BacSiLamSangBieuMau extends JPanel {

    private final JLabel lblBacSiLamSangMaBN;
    private final JLabel lblBacSiLamSangTenBN;
    private final JLabel lblBacSiLamSangGioiTinh;
    private final JLabel lblBacSiLamSangNgaySinh;
    private final JLabel lblBacSiLamSangNamSinh;
    private final JLabel lblBacSiLamSangNgheNghiep;
    private final JLabel lblBacSiLamSangDanToc;
    private final JLabel lblBacSiLamSangQuocTich;
    private final JLabel lblBacSiLamSangDiaChi;
    private final JLabel lblBacSiLamSangDonTiepLuc;
    private final JLabel lblBacSiLamSangLoaiDonTiep;
    private final JLabel lblBacSiLamSangDoiTuong;
    private final JLabel lblBacSiLamSangSoBHYT;
    private final JLabel lblBacSiLamSangMucHuong;
    private final JLabel lblBacSiLamSangNoiKCBBandau;
    private final JLabel lblBacSiLamSangHanThe;
    private final JLabel lblBacSiLamSangTuyenBHYT;
    private final JLabel lblBacSiLamSangMaBenhAn;
    private final JLabel lblBacSiLamSangSoVaoVien;
    private final JLabel lblBacSiLamSangKhoaPhong;
    private final JLabel lblBacSiLamSangBacSiDieuTri;
    private final JLabel lblBacSiLamSangNgayVao;
    private final JLabel lblBacSiLamSangChanDoan;

    public BacSiLamSangBieuMau() {
        setLayout(new GridBagLayout());
        setBackground(Color.WHITE);

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(2, 4, 2, 4);

        int dong = 0;

        // Hàng 1: Mã BN | Tên BN | Giới tính
        lblBacSiLamSangMaBN = createValueLabel("-", true);
        lblBacSiLamSangTenBN = createValueLabel("Chưa chọn bệnh nhân", true);
        lblBacSiLamSangGioiTinh = createValueLabel("-", false);
        addRow3(c, dong++, "Mã BN:", lblBacSiLamSangMaBN, "Tên bệnh nhân:", lblBacSiLamSangTenBN, "Giới tính:", lblBacSiLamSangGioiTinh);

        // Hàng 2: Ngày sinh | NS | Nghề nghiệp
        lblBacSiLamSangNgaySinh = createValueLabel("-", false);
        lblBacSiLamSangNamSinh = createValueLabel("-", false);
        lblBacSiLamSangNgheNghiep = createValueLabel("-", false);
        addRow3(c, dong++, "Ngày sinh:", lblBacSiLamSangNgaySinh, "NS:", lblBacSiLamSangNamSinh, "Nghề nghiệp:", lblBacSiLamSangNgheNghiep);

        // Hàng 3: Dân tộc | Quốc tịch | Điện thoại | Nhóm máu
        lblBacSiLamSangDanToc = createValueLabel("-", false);
        lblBacSiLamSangQuocTich = createValueLabel("Việt Nam", true);
        JLabel lblBacSiLamSangDienThoai = createValueLabel("", false);
        addRow3(c, dong++, "Dân tộc:", lblBacSiLamSangDanToc, "Quốc tịch:", lblBacSiLamSangQuocTich, "Điện thoại:", lblBacSiLamSangDienThoai);

        // Hàng 4: Địa chỉ | Nơi làm việc
        lblBacSiLamSangDiaChi = createValueLabel("-", true);
        JLabel lblBacSiLamSangNoiLamViec = createValueLabel("", false);
        addRow2(c, dong++, "Địa chỉ:", lblBacSiLamSangDiaChi, "Nơi làm việc:", lblBacSiLamSangNoiLamViec);

        // Hàng 5: Người nhà | Đón tiếp lúc | Loại đón tiếp
        JLabel lblBacSiLamSangNguoiNha = createValueLabel("", false);
        lblBacSiLamSangDonTiepLuc = createValueLabel("-", true);
        lblBacSiLamSangLoaiDonTiep = createValueLabel("Khám bệnh", true);
        addRow3(c, dong++, "Người nhà:", lblBacSiLamSangNguoiNha, "Đón tiếp lúc:", lblBacSiLamSangDonTiepLuc, "Loại đón tiếp:", lblBacSiLamSangLoaiDonTiep);

        // Hàng 6: Đối tượng | Lý do khám | Số BHYT | Mức hưởng
        lblBacSiLamSangDoiTuong = createValueLabel("-", false);
        lblBacSiLamSangSoBHYT = createValueLabel("-", true);
        lblBacSiLamSangMucHuong = createValueLabel("-", false);
        addRow3(c, dong++, "Đối tượng:", lblBacSiLamSangDoiTuong, "Số BHYT:", lblBacSiLamSangSoBHYT, "Mức hưởng:", lblBacSiLamSangMucHuong);

        // Hàng 7: Nơi KCBBĐ | Hạn thẻ | Tuyến BHYT
        lblBacSiLamSangNoiKCBBandau = createValueLabel("-", false);
        lblBacSiLamSangHanThe = createValueLabel("-", true);
        lblBacSiLamSangTuyenBHYT = createValueLabel("-", true);
        addRow3(c, dong++, "Nơi KCBBĐ:", lblBacSiLamSangNoiKCBBandau, "Hạn thẻ:", lblBacSiLamSangHanThe, "Tuyến BHYT:", lblBacSiLamSangTuyenBHYT);

        // Hàng 8: Mã bệnh án | Số vào viện | Số vào khoa | Mã điều trị
        lblBacSiLamSangMaBenhAn = createValueLabel("-", true);
        lblBacSiLamSangSoVaoVien = createValueLabel("-", true);
        JLabel lblBacSiLamSangMaDieuTri = createValueLabel("-", false);
        addRow3(c, dong++, "Mã bệnh án:", lblBacSiLamSangMaBenhAn, "Số vào viện:", lblBacSiLamSangSoVaoVien, "Mã điều trị:", lblBacSiLamSangMaDieuTri);

        // Hàng 9: Khoa phòng | Bác sĩ điều trị | Bệnh án
        lblBacSiLamSangKhoaPhong = createValueLabel("-", true);
        lblBacSiLamSangBacSiDieuTri = createValueLabel("-", true);
        JLabel lblBacSiLamSangBenhAn = createValueLabel("-", false);
        addRow3(c, dong++, "Khoa phòng:", lblBacSiLamSangKhoaPhong, "Bác sĩ điều trị:", lblBacSiLamSangBacSiDieuTri, "Bệnh án:", lblBacSiLamSangBenhAn);

        // Hàng 10: Ngày vào | Ngày ra | Chẩn đoán
        lblBacSiLamSangNgayVao = createValueLabel("-", true);
        JLabel lblBacSiLamSangNgayRa = createValueLabel("", false);
        lblBacSiLamSangChanDoan = createValueLabel("-", true);
        lblBacSiLamSangChanDoan.setFont(UngDungPhongChu.THAN_DAM);
        addRow3(c, dong++, "Ngày vào:", lblBacSiLamSangNgayVao, "Ngày ra:", lblBacSiLamSangNgayRa, "Chẩn đoán:", lblBacSiLamSangChanDoan);

        // Hàng 11: Bệnh kèm theo | Xử trí
        JLabel lblBacSiLamSangBenhKemTheo = createValueLabel("", false);
        JLabel lblBacSiLamSangXuTri = createValueLabel("", false);
        addRow2(c, dong++, "Bệnh kèm theo:", lblBacSiLamSangBenhKemTheo, "Xử trí:", lblBacSiLamSangXuTri);
    }

    // Cập nhật bệnh nhân
    public void capNhatBacSiBieuMauLamSangTheoBenhNhan(BenhNhanKhamDuLieu p) {
        if (p == null) {
            lblBacSiLamSangMaBN.setText("-");
            lblBacSiLamSangTenBN.setText("Chưa chọn bệnh nhân");
            lblBacSiLamSangGioiTinh.setText("-");
            lblBacSiLamSangNgaySinh.setText("-");
            lblBacSiLamSangNamSinh.setText("-");
            lblBacSiLamSangDiaChi.setText("-");
            lblBacSiLamSangSoBHYT.setText("-");
            lblBacSiLamSangMucHuong.setText("-");
            lblBacSiLamSangKhoaPhong.setText("-");
            lblBacSiLamSangBacSiDieuTri.setText("-");
            lblBacSiLamSangNgayVao.setText("-");
            lblBacSiLamSangChanDoan.setText("-");
            return;
        }
        lblBacSiLamSangMaBN.setText(p.getShortCode() != null && !p.getShortCode().isBlank() ? p.getShortCode() : "-");
        lblBacSiLamSangTenBN.setText(p.getName() != null && !p.getName().isBlank() ? p.getName() : "-");
        lblBacSiLamSangGioiTinh.setText(p.getGender() != null && !p.getGender().isBlank() ? p.getGender() : "-");
        lblBacSiLamSangNgaySinh.setText(p.getBirthYear() != null && !p.getBirthYear().isBlank() ? p.getBirthYear() : "-");
        lblBacSiLamSangNamSinh.setText(p.getBirthYear() != null && !p.getBirthYear().isBlank() ? p.getBirthYear() : "-");
        lblBacSiLamSangDiaChi.setText(p.getAddress() != null && !p.getAddress().isBlank() ? p.getAddress() : "-");
        lblBacSiLamSangSoBHYT.setText(p.getBhytCode() != null && !p.getBhytCode().isBlank() ? p.getBhytCode() : "-");
        lblBacSiLamSangMucHuong.setText(p.getBhytRate() != null && !p.getBhytRate().isBlank() ? p.getBhytRate() : "-");
        lblBacSiLamSangKhoaPhong.setText(p.getDepartment() != null && !p.getDepartment().isBlank() ? p.getDepartment() : "-");
        lblBacSiLamSangBacSiDieuTri.setText(p.getDoctor() != null && !p.getDoctor().isBlank() ? p.getDoctor() : "-");
        lblBacSiLamSangNgayVao.setText(p.getAdmissionDate() != null && !p.getAdmissionDate().isBlank() ? p.getAdmissionDate() : "-");
        lblBacSiLamSangChanDoan.setText(p.getDiagnosis() != null && !p.getDiagnosis().isBlank() ? p.getDiagnosis() : "-");
    }

    // Thêm dòng 3
    private void addRow3(GridBagConstraints c, int row,
                         String l1, JComponent cmpBacSiLamSangV1, String l2, JComponent cmpBacSiLamSangV22, String l3, JComponent cmpBacSiLamSangV3) {
        c.gridy = row;

        c.gridx = 0; c.weightx = 0;
        add(createFieldTitle(l1), c);
        c.gridx = 1; c.weightx = 0.35;
        add(cmpBacSiLamSangV1, c);

        c.gridx = 2; c.weightx = 0;
        add(createFieldTitle(l2), c);
        c.gridx = 3; c.weightx = 0.35;
        add(cmpBacSiLamSangV22, c);

        c.gridx = 4; c.weightx = 0;
        add(createFieldTitle(l3), c);
        c.gridx = 5; c.weightx = 0.30;
        add(cmpBacSiLamSangV3, c);
    }

    // Thêm dòng 2
    private void addRow2(GridBagConstraints c, int row,
                         String l1, JComponent cmpBacSiLamSangV12, String l2, JComponent cmpBacSiLamSangV2) {
        c.gridy = row;

        c.gridx = 0; c.weightx = 0;
        add(createFieldTitle(l1), c);
        c.gridx = 1; c.gridwidth = 3; c.weightx = 0.70;
        add(cmpBacSiLamSangV12, c);

        c.gridx = 4; c.gridwidth = 1; c.weightx = 0;
        add(createFieldTitle(l2), c);
        c.gridx = 5; c.weightx = 0.30;
        add(cmpBacSiLamSangV2, c);

        c.gridwidth = 1; // reset
    }

    // Tạo ô nhập tiêu đề
    private JLabel createFieldTitle(String text) {
        JLabel lblBacSiLamSangThongTin = new JLabel(text);
        lblBacSiLamSangThongTin.setFont(UngDungPhongChu.THAN);
        lblBacSiLamSangThongTin.setForeground(new Color(30, 30, 30));
        return lblBacSiLamSangThongTin;
    }

    // Tạo giá trị nhãn
    private JLabel createValueLabel(String text, boolean isLink) {
        JLabel lblBacSiLamSangThongTin2 = new JLabel(text != null && !text.isEmpty() ? text : " ");
        lblBacSiLamSangThongTin2.setFont(UngDungPhongChu.THAN);
        if (isLink) {
            lblBacSiLamSangThongTin2.setForeground(new Color(15, 65, 145)); // Navy link
            lblBacSiLamSangThongTin2.setCursor(new Cursor(Cursor.HAND_CURSOR));
        } else {
            lblBacSiLamSangThongTin2.setForeground(new Color(20, 20, 20));
        }
        lblBacSiLamSangThongTin2.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(200, 205, 215)));
        return lblBacSiLamSangThongTin2;
    }
}

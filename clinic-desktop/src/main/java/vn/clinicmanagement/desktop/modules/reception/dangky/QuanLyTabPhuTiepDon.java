package vn.clinicmanagement.desktop.modules.reception.dangky;

import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.TiepDonThongTinRepository;

import vn.clinicmanagement.application.reception.interfaces.ITiepDonThongTinRepository.ThongTin;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Quản lý nội dung và lưu trữ CSDL cho các tab phụ ở màn hình Đón Tiếp:
 * Sinh Hiệu, Zalo, Thông Tin Xác Thực, Gia Đình, Ghi Chú.
 */
final class QuanLyTabPhuTiepDon {

    private Integer hoatDongMaBenhNhan;
    private Integer hoatDongMaLuotKham;
    private String hoatDongTenBenhNhan = "";
    private long phienBanNguCanh;
    private boolean xacMinhDaTai;

    // Tab Sinh Hiệu
    private final JTextField txtTiepDonPhuMach = field(6);
    private final JTextField txtTiepDonPhuNhietDo = field(6);
    private final JTextField txtTiepDonPhuHuyetApTamThu = field(5);
    private final JTextField txtTiepDonPhuHuyetApTamTruong = field(5);
    private final JTextField txtTiepDonPhuNhipTho = field(6);
    private final JTextField txtTiepDonPhuTrongLuong = field(6);
    private final JTextField txtTiepDonPhuCao = field(6);
    private final JTextField txtTiepDonPhuBmi = field(6);
    private final JTextField txtTiepDonPhuSpo2 = field(6);
    private final JLabel lblTiepDonPhuVitalTrangThai = statusLabel();

    // Tab Zalo
    private final JLabel lblTiepDonPhuNoiDungChonBenhNhan = new JLabel("Chưa chọn bệnh nhân");
    private final JTextField txtTiepDonPhuSoDienThoaiZalo = field(16);
    private final JComboBox<String> cmpTiepDonPhuMauZalo = new JComboBox<>(new String[]{
            "Thông báo số thứ tự phòng khám",
            "Nhắc lịch tái khám",
            "Thông báo hoàn tất kết quả"
    });
    private final JTextArea txaTiepDonPhuXemTruocZalo = new JTextArea(3, 40);
    private final JLabel lblTiepDonPhuTrangThaiZalo = statusLabel();

    // Tab Thông Tin Xác Thực
    private final JTextField txtTiepDonPhuXacThucCCCD = field(16);
    private final JTextField txtTiepDonPhuNgayCapXacThuc = field(14);
    private final JTextField txtTiepDonPhuAuthPlace = field(24);
    private final JTextField txtTiepDonPhuXacThucBHYT = field(18);
    private final JComboBox<String> cmpTiepDonPhuAuthTrangThai = new JComboBox<>(new String[]{
            "Chưa xác thực",
            "Đã đối chiếu CCCD / VNeID",
            "Đã kiểm tra cổng BHYT",
            "Cần kiểm tra lại"
    });
    private final JTextField txtTiepDonPhuAuthGhiChu = field(30);
    private final JLabel lblTiepDonPhuAuthTrangThai = statusLabel();

    // Tab Gia Đình
    private final JTextField txtTiepDonPhuTenNguoiThan = field(26);
    private final JTextField txtTiepDonPhuDienThoaiNguoiThan = field(18);
    private final JLabel lblTiepDonPhuTrangThaiNguoiThan = statusLabel();

    // Tab Ghi Chú
    private final JCheckBox chkTiepDonPhuUuTienTiepDonNguoi = new JCheckBox("Ưu tiên tiếp đón (Người cao tuổi / Trẻ em / Khẩn)");
    private final JTextArea txaTiepDonPhuTiepDonGhiChu = new JTextArea(4, 50);
    private final JLabel lblTiepDonPhuGhiChuTrangThai = statusLabel();

    QuanLyTabPhuTiepDon() {
        txtTiepDonPhuBmi.setEditable(false);
        txtTiepDonPhuXacThucCCCD.setEditable(false);
        txtTiepDonPhuNgayCapXacThuc.setEditable(false);
        txtTiepDonPhuAuthPlace.setEditable(false);
        txtTiepDonPhuXacThucBHYT.setEditable(false);

        var calcBmi = new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { updateBmi(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { updateBmi(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { updateBmi(); }
        };
        txtTiepDonPhuTrongLuong.getDocument().addDocumentListener(calcBmi);
        txtTiepDonPhuCao.getDocument().addDocumentListener(calcBmi);

        cmpTiepDonPhuMauZalo.addActionListener(e -> updateTiepDonThePhuXemTruocTinNhanZalo());
    }

    // Gán ngữ cảnh
    void setContext(Integer patientId, Integer visitId, String patientName) {
        if (Objects.equals(this.hoatDongMaBenhNhan, patientId) && Objects.equals(this.hoatDongMaLuotKham, visitId)) {
            return;
        }
        this.hoatDongMaBenhNhan = patientId;
        this.hoatDongMaLuotKham = visitId;
        this.hoatDongTenBenhNhan = patientName != null ? patientName : "";
        phienBanNguCanh++;
        xacMinhDaTai = false;
        txtTiepDonPhuXacThucCCCD.setText("");
        txtTiepDonPhuNgayCapXacThuc.setText("");
        txtTiepDonPhuAuthPlace.setText("");
        txtTiepDonPhuXacThucBHYT.setText("");
        txtTiepDonPhuAuthGhiChu.setText("");
        cmpTiepDonPhuAuthTrangThai.setSelectedItem(null);
        lblTiepDonPhuAuthTrangThai.setText(visitId == null ? "" : "Đang tải thông tin xác thực…");
        loadTiepDonThePhuDuLieuHoTro();
    }

    // Dựng sinh hiệu dấu hiệu sinh tồn thẻ
    JPanel buildVitalSignsCard() {
        JPanel pnlTiepDonPhuGoc3 = cardRoot();
        JPanel pnlTiepDonPhuBieuMau3 = new JPanel(new GridBagLayout());
        pnlTiepDonPhuBieuMau3.setBackground(Color.WHITE);
        GridBagConstraints g = gbc();

        addPair(pnlTiepDonPhuBieuMau3, g, 0, 0, "Mạch (lần/phút):", txtTiepDonPhuMach);
        addPair(pnlTiepDonPhuBieuMau3, g, 2, 0, "Nhiệt độ (°C):", txtTiepDonPhuNhietDo);
        addPair(pnlTiepDonPhuBieuMau3, g, 4, 0, "Nhịp thở (lần/phút):", txtTiepDonPhuNhipTho);
        addPair(pnlTiepDonPhuBieuMau3, g, 6, 0, "SpO2 (%):", txtTiepDonPhuSpo2);

        addPair(pnlTiepDonPhuBieuMau3, g, 0, 1, "Huyết áp (mmHg):", bpPanel());
        addPair(pnlTiepDonPhuBieuMau3, g, 2, 1, "Cân nặng (kg):", txtTiepDonPhuTrongLuong);
        addPair(pnlTiepDonPhuBieuMau3, g, 4, 1, "Chiều cao (cm):", txtTiepDonPhuCao);
        addPair(pnlTiepDonPhuBieuMau3, g, 6, 1, "BMI:", txtTiepDonPhuBmi);

        JButton btnTiepDonPhuLuuSinhHieu = actionButton("Lưu Sinh Hiệu");
        btnTiepDonPhuLuuSinhHieu.addActionListener(e -> saveTiepDonThePhuSinhHieu());
        pnlTiepDonPhuGoc3.add(wrapForm(pnlTiepDonPhuBieuMau3), BorderLayout.CENTER);
        pnlTiepDonPhuGoc3.add(footerBar(lblTiepDonPhuVitalTrangThai, btnTiepDonPhuLuuSinhHieu), BorderLayout.SOUTH);
        return pnlTiepDonPhuGoc3;
    }

    // Dựng zalo thẻ
    JPanel buildZaloCard() {
        JPanel pnlTiepDonPhuGoc5 = cardRoot();
        JPanel pnlTiepDonPhuBieuMau2 = new JPanel(new GridBagLayout());
        pnlTiepDonPhuBieuMau2.setBackground(Color.WHITE);
        GridBagConstraints g = gbc();

        lblTiepDonPhuNoiDungChonBenhNhan.setFont(UngDungPhongChu.THAN_DAM);
        addPair(pnlTiepDonPhuBieuMau2, g, 0, 0, "Bệnh nhân:", lblTiepDonPhuNoiDungChonBenhNhan);
        addPair(pnlTiepDonPhuBieuMau2, g, 2, 0, "SĐT Zalo:", txtTiepDonPhuSoDienThoaiZalo);
        addPair(pnlTiepDonPhuBieuMau2, g, 4, 0, "Mẫu tin:", cmpTiepDonPhuMauZalo);

        g.gridx = 0; g.gridy = 1; g.weightx = 0;
        pnlTiepDonPhuBieuMau2.add(label("Nội dung mẫu:"), g);
        g.gridx = 1; g.gridwidth = 5; g.weightx = 1; g.fill = GridBagConstraints.BOTH;
        txaTiepDonPhuXemTruocZalo.setFont(UngDungPhongChu.TIEP_DON);
        txaTiepDonPhuXemTruocZalo.setLineWrap(true);
        txaTiepDonPhuXemTruocZalo.setWrapStyleWord(true);
        pnlTiepDonPhuBieuMau2.add(new JScrollPane(txaTiepDonPhuXemTruocZalo), g);

        JButton btnTiepDonPhuSaoChepNoiDungGui = actionButton("Sao chép nội dung gửi Zalo");
        btnTiepDonPhuSaoChepNoiDungGui.addActionListener(e -> {
            if (!GraphicsEnvironment.isHeadless()) {
                Toolkit.getDefaultToolkit().getSystemClipboard()
                        .setContents(new StringSelection(txaTiepDonPhuXemTruocZalo.getText()), null);
            }
            lblTiepDonPhuTrangThaiZalo.setText("Đã sao chép nội dung tin nhắn. Cấu hình Zalo OA Token trong Tham Số Hệ Thống để gửi tự động.");
        });
        updateTiepDonThePhuXemTruocTinNhanZalo();
        pnlTiepDonPhuGoc5.add(wrapForm(pnlTiepDonPhuBieuMau2), BorderLayout.CENTER);
        pnlTiepDonPhuGoc5.add(footerBar(lblTiepDonPhuTrangThaiZalo, btnTiepDonPhuSaoChepNoiDungGui), BorderLayout.SOUTH);
        return pnlTiepDonPhuGoc5;
    }

    // Dựng verification thẻ
    JPanel buildVerificationCard() {
        JPanel pnlTiepDonPhuGoc2 = cardRoot();
        JPanel pnlTiepDonPhuBieuMau4 = new JPanel(new GridBagLayout());
        pnlTiepDonPhuBieuMau4.setBackground(Color.WHITE);
        GridBagConstraints g = gbc();

        addPair(pnlTiepDonPhuBieuMau4, g, 0, 0, "Số CCCD:", txtTiepDonPhuXacThucCCCD);
        addPair(pnlTiepDonPhuBieuMau4, g, 2, 0, "Ngày cấp:", txtTiepDonPhuNgayCapXacThuc);
        addPair(pnlTiepDonPhuBieuMau4, g, 4, 0, "Nơi cấp:", txtTiepDonPhuAuthPlace);

        addPair(pnlTiepDonPhuBieuMau4, g, 0, 1, "Số thẻ BHYT:", txtTiepDonPhuXacThucBHYT);
        addPair(pnlTiepDonPhuBieuMau4, g, 2, 1, "Trạng thái xác thực:", cmpTiepDonPhuAuthTrangThai);
        addPair(pnlTiepDonPhuBieuMau4, g, 4, 1, "Ghi chú đối chiếu:", txtTiepDonPhuAuthGhiChu);

        JButton btnTiepDonPhuLuuXacThuc = actionButton("Lưu Xác Thực");
        btnTiepDonPhuLuuXacThuc.addActionListener(e -> saveTiepDonThePhuXacThucThongTin());
        pnlTiepDonPhuGoc2.add(wrapForm(pnlTiepDonPhuBieuMau4), BorderLayout.CENTER);
        pnlTiepDonPhuGoc2.add(footerBar(lblTiepDonPhuAuthTrangThai, btnTiepDonPhuLuuXacThuc), BorderLayout.SOUTH);
        return pnlTiepDonPhuGoc2;
    }

    // Dựng họ phông chữ thẻ
    JPanel buildFamilyCard() {
        JPanel pnlTiepDonPhuGoc4 = cardRoot();
        JPanel pnlTiepDonPhuBieuMau = new JPanel(new GridBagLayout());
        pnlTiepDonPhuBieuMau.setBackground(Color.WHITE);
        GridBagConstraints g = gbc();

        addPair(pnlTiepDonPhuBieuMau, g, 0, 0, "Họ tên người thân / giám hộ:", txtTiepDonPhuTenNguoiThan);
        addPair(pnlTiepDonPhuBieuMau, g, 2, 0, "Số điện thoại liên hệ:", txtTiepDonPhuDienThoaiNguoiThan);

        JButton btnTiepDonPhuLuuThongTinGiaDinh = actionButton("Lưu Thông Tin Gia Đình");
        btnTiepDonPhuLuuThongTinGiaDinh.addActionListener(e -> saveTiepDonThePhuThongTinGiaDinh());
        pnlTiepDonPhuGoc4.add(wrapForm(pnlTiepDonPhuBieuMau), BorderLayout.CENTER);
        pnlTiepDonPhuGoc4.add(footerBar(lblTiepDonPhuTrangThaiNguoiThan, btnTiepDonPhuLuuThongTinGiaDinh), BorderLayout.SOUTH);
        return pnlTiepDonPhuGoc4;
    }

    // Dựng ghi chú thẻ
    JPanel buildNotesCard() {
        JPanel pnlTiepDonPhuGoc = cardRoot();
        JPanel pnlTiepDonPhuBieuMau5 = new JPanel(new BorderLayout(8, 6));
        pnlTiepDonPhuBieuMau5.setBackground(Color.WHITE);
        pnlTiepDonPhuBieuMau5.setBorder(new EmptyBorder(8, 12, 6, 12));

        chkTiepDonPhuUuTienTiepDonNguoi.setBackground(Color.WHITE);
        chkTiepDonPhuUuTienTiepDonNguoi.setFont(UngDungPhongChu.TIEP_DON);
        pnlTiepDonPhuBieuMau5.add(chkTiepDonPhuUuTienTiepDonNguoi, BorderLayout.NORTH);

        txaTiepDonPhuTiepDonGhiChu.setFont(UngDungPhongChu.TIEP_DON);
        txaTiepDonPhuTiepDonGhiChu.setLineWrap(true);
        txaTiepDonPhuTiepDonGhiChu.setWrapStyleWord(true);
        pnlTiepDonPhuBieuMau5.add(new JScrollPane(txaTiepDonPhuTiepDonGhiChu), BorderLayout.CENTER);

        JButton btnTiepDonPhuLuuGhiChu = actionButton("Lưu Ghi Chú");
        btnTiepDonPhuLuuGhiChu.addActionListener(e -> saveTiepDonThePhuGhiChu());
        pnlTiepDonPhuGoc.add(pnlTiepDonPhuBieuMau5, BorderLayout.CENTER);
        pnlTiepDonPhuGoc.add(footerBar(lblTiepDonPhuGhiChuTrangThai, btnTiepDonPhuLuuGhiChu), BorderLayout.SOUTH);
        return pnlTiepDonPhuGoc;
    }

    // Xử lý huyết áp khung
    private JPanel bpPanel() {
        JPanel pnlTiepDonPhuKhung2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        pnlTiepDonPhuKhung2.setBackground(Color.WHITE);
        pnlTiepDonPhuKhung2.add(txtTiepDonPhuHuyetApTamThu);
        pnlTiepDonPhuKhung2.add(new JLabel("/"));
        pnlTiepDonPhuKhung2.add(txtTiepDonPhuHuyetApTamTruong);
        return pnlTiepDonPhuKhung2;
    }

    // Cập nhật chỉ số BMI
    private void updateBmi() {
        try {
            // Cập nhật BMI dựa trên cân nặng và chiều cao
            double w = Double.parseDouble(txtTiepDonPhuTrongLuong.getText().trim());
            double hCm = Double.parseDouble(txtTiepDonPhuCao.getText().trim());
            if (w > 0 && hCm > 0) {
                double hM = hCm / 100.0;
                BigDecimal bmi = BigDecimal.valueOf(w / (hM * hM)).setScale(1, RoundingMode.HALF_UP);
                txtTiepDonPhuBmi.setText(bmi.toPlainString());
                return;
            }
        } catch (NumberFormatException ignored) {}
        txtTiepDonPhuBmi.setText("");
    }

    // Cập nhật zalo xem trước
    private void updateTiepDonThePhuXemTruocTinNhanZalo() {
        String ten = hoatDongTenBenhNhan.isBlank() ? "Quý khách" : hoatDongTenBenhNhan;
        String tpl = Objects.toString(cmpTiepDonPhuMauZalo.getSelectedItem(), "");
        String msg = switch (tpl) {
            case "Nhắc lịch tái khám" -> "Phòng khám JTuongTech kính nhắc " + ten + " lịch tái khám sắp tới. Vui lòng mang theo giấy hẹn khi đến khám.";
            case "Thông báo hoàn tất kết quả" -> "Phòng khám JTuongTech thông báo hồ sơ khám của " + ten + " đã có kết quả. Vui lòng quay lại phòng khám để bác sĩ tư vấn.";
            default -> "Phòng khám JTuongTech thông báo: Đã tiếp nhận đăng ký khám cho " + ten + ". Vui lòng chờ gọi số tại sảnh phòng khám.";
        };
        txaTiepDonPhuXemTruocZalo.setText(msg);
    }

    // Tải ngữ cảnh dữ liệu bất đồng bộ
    private void loadTiepDonThePhuDuLieuHoTro() {
        final Integer pid = hoatDongMaBenhNhan;
        final Integer vid = hoatDongMaLuotKham;
        if (pid == null && vid == null) return;
        final long phienBan = phienBanNguCanh;
        final String tenBenhNhan = hoatDongTenBenhNhan;

        new SwingWorker<ThongTin, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected ThongTin doInBackground() {
                return UngDungHandlerFactory.getTiepDonThongTinHandler().getNguCanhTiepDon(pid, vid, tenBenhNhan);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (phienBan != phienBanNguCanh) return;
                ThongTin info;
                try {
                    info = get();
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (java.util.concurrent.ExecutionException failure) {
                    lblTiepDonPhuAuthTrangThai.setText("Không tải được thông tin xác thực. Vui lòng chọn lại lượt khám.");
                    return;
                }
                xacMinhDaTai = true;
                lblTiepDonPhuAuthTrangThai.setText("");
                hoatDongTenBenhNhan = info.patName();
                lblTiepDonPhuNoiDungChonBenhNhan.setText(info.patName().isBlank() ? "Chưa chọn bệnh nhân" : info.patName());
                txtTiepDonPhuSoDienThoaiZalo.setText(info.phone());
                updateTiepDonThePhuXemTruocTinNhanZalo();

                txtTiepDonPhuXacThucCCCD.setText(info.cccd());
                txtTiepDonPhuNgayCapXacThuc.setText(info.issued());
                txtTiepDonPhuAuthPlace.setText(info.place());
                txtTiepDonPhuXacThucBHYT.setText(info.bhyt());
                cmpTiepDonPhuAuthTrangThai.setSelectedItem(info.authStatus());
                txtTiepDonPhuAuthGhiChu.setText(info.authNote());

                txtTiepDonPhuTenNguoiThan.setText(info.famName());
                txtTiepDonPhuDienThoaiNguoiThan.setText(info.famPhone());

                chkTiepDonPhuUuTienTiepDonNguoi.setSelected(info.priority());
                txaTiepDonPhuTiepDonGhiChu.setText(info.recNote());

                txtTiepDonPhuMach.setText(info.pulse());
                txtTiepDonPhuNhietDo.setText(info.temp());
                txtTiepDonPhuHuyetApTamThu.setText(info.sys());
                txtTiepDonPhuHuyetApTamTruong.setText(info.dia());
                txtTiepDonPhuNhipTho.setText(info.resp());
                txtTiepDonPhuTrongLuong.setText(info.weight());
                txtTiepDonPhuCao.setText(info.height());
                txtTiepDonPhuBmi.setText(info.bmi());
                txtTiepDonPhuSpo2.setText(info.spo2());
            }
        }.execute();
    }

    // Lưu sinh hiệu dấu hiệu sinh tồn
    private void saveTiepDonThePhuSinhHieu() {
        if (hoatDongMaLuotKham == null || hoatDongMaLuotKham <= 0) {
            lblTiepDonPhuVitalTrangThai.setText("Vui lòng chọn một lượt khám trong tab DS Đăng Ký Khám trước.");
            return;
        }
        final int vid = hoatDongMaLuotKham;
        new SwingWorker<String, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected String doInBackground() throws Exception {
                UngDungHandlerFactory.getTiepDonThongTinHandler().saveSinhHieu(vid, txtTiepDonPhuMach.getText(), txtTiepDonPhuNhietDo.getText(),
                        txtTiepDonPhuHuyetApTamThu.getText(), txtTiepDonPhuHuyetApTamTruong.getText(), txtTiepDonPhuNhipTho.getText(), txtTiepDonPhuTrongLuong.getText(),
                        txtTiepDonPhuCao.getText(), txtTiepDonPhuBmi.getText(), txtTiepDonPhuSpo2.getText());
                return "Đã lưu sinh hiệu cho lượt khám #" + vid;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try { lblTiepDonPhuVitalTrangThai.setText(get()); }
                catch (Exception ex) { lblTiepDonPhuVitalTrangThai.setText("Lỗi lưu sinh hiệu: " + ex.getMessage()); }
            }
        }.execute();
    }

    // Lưu họ phông chữ
    private void saveTiepDonThePhuThongTinGiaDinh() {
        if (hoatDongMaBenhNhan == null || hoatDongMaBenhNhan <= 0) {
            lblTiepDonPhuTrangThaiNguoiThan.setText("Vui lòng chọn bệnh nhân hoặc lượt khám trước.");
            return;
        }
        final int pid = hoatDongMaBenhNhan;
        new SwingWorker<String, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected String doInBackground() throws Exception {
                UngDungHandlerFactory.getTiepDonThongTinHandler().saveThongTinNguoiThan(pid, txtTiepDonPhuTenNguoiThan.getText().trim(), txtTiepDonPhuDienThoaiNguoiThan.getText().trim());
                return "Đã lưu thông tin gia đình cho bệnh nhân #" + pid;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try { lblTiepDonPhuTrangThaiNguoiThan.setText(get()); }
                catch (Exception ex) { lblTiepDonPhuTrangThaiNguoiThan.setText("Lỗi lưu thông tin gia đình: " + ex.getMessage()); }
            }
        }.execute();
    }

    // Lưu verification
    private void saveTiepDonThePhuXacThucThongTin() {
        if (hoatDongMaLuotKham == null || hoatDongMaLuotKham <= 0) {
            lblTiepDonPhuAuthTrangThai.setText("Vui lòng chọn một lượt khám trong tab DS Đăng Ký Khám trước.");
            return;
        }
        if (!xacMinhDaTai) {
            lblTiepDonPhuAuthTrangThai.setText("Cần tải thông tin xác thực trước khi lưu.");
            return;
        }
        final int vid = hoatDongMaLuotKham;
        final long phienBan = phienBanNguCanh;
        final String trangThai = Objects.toString(cmpTiepDonPhuAuthTrangThai.getSelectedItem(), "Chưa xác thực");
        final String ghiChu = txtTiepDonPhuAuthGhiChu.getText().trim();
        new SwingWorker<String, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected String doInBackground() throws Exception {
                UngDungHandlerFactory.getTiepDonThongTinHandler().saveTrangThaiXacThucLuotKham(vid, trangThai, ghiChu);
                return "Đã lưu trạng thái xác thực cho lượt khám #" + vid;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (phienBan != phienBanNguCanh) return;
                try { lblTiepDonPhuAuthTrangThai.setText(get()); }
                catch (Exception ex) { lblTiepDonPhuAuthTrangThai.setText("Lỗi lưu xác thực: " + ex.getMessage()); }
            }
        }.execute();
    }

    // Lưu ghi chú
    private void saveTiepDonThePhuGhiChu() {
        if (hoatDongMaLuotKham == null || hoatDongMaLuotKham <= 0) {
            lblTiepDonPhuGhiChuTrangThai.setText("Vui lòng chọn một lượt khám trong tab DS Đăng Ký Khám trước.");
            return;
        }
        final int vid = hoatDongMaLuotKham;
        new SwingWorker<String, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected String doInBackground() throws Exception {
                UngDungHandlerFactory.getTiepDonThongTinHandler().saveGhiChuVaUuTienTiepDon(vid, txaTiepDonPhuTiepDonGhiChu.getText().trim(), chkTiepDonPhuUuTienTiepDonNguoi.isSelected());
                return "Đã lưu ghi chú tiếp đón cho lượt khám #" + vid;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try { lblTiepDonPhuGhiChuTrangThai.setText(get()); }
                catch (Exception ex) { lblTiepDonPhuGhiChuTrangThai.setText("Lỗi lưu ghi chú: " + ex.getMessage()); }
            }
        }.execute();
    }

    // Tạo thẻ gốc
    private static JPanel cardRoot() {
        JPanel pnlTiepDonPhuKhung3 = new JPanel(new BorderLayout());
        pnlTiepDonPhuKhung3.setBackground(Color.WHITE);
        return pnlTiepDonPhuKhung3;
    }

    // Bọc giao diện biểu mẫu
    private static JPanel wrapForm(JPanel pnlTiepDonPhuBieuMau6) {
        JPanel pnlTiepDonPhuBaoLai = new JPanel(new BorderLayout());
        pnlTiepDonPhuBaoLai.setBackground(Color.WHITE);
        pnlTiepDonPhuBaoLai.setBorder(new EmptyBorder(8, 12, 4, 12));
        pnlTiepDonPhuBaoLai.add(pnlTiepDonPhuBieuMau6, BorderLayout.NORTH);
        return pnlTiepDonPhuBaoLai;
    }

    // Tạo chân trang thanh
    private static JPanel footerBar(JLabel lblTiepDonPhuTrangThai, JButton btnTiepDonPhuAction) {
        JPanel pnlTiepDonPhuKhung = new JPanel(new BorderLayout(8, 0));
        pnlTiepDonPhuKhung.setBackground(new Color(246, 248, 251));
        pnlTiepDonPhuKhung.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(215, 222, 230)),
                new EmptyBorder(4, 10, 4, 10)));
        pnlTiepDonPhuKhung.add(lblTiepDonPhuTrangThai, BorderLayout.CENTER);
        pnlTiepDonPhuKhung.add(btnTiepDonPhuAction, BorderLayout.EAST);
        return pnlTiepDonPhuKhung;
    }

    // Tạo ô nhập
    private static JTextField field(int cols) {
        JTextField txtTiepDonPhuNoiDung = new JTextField(cols);
        txtTiepDonPhuNoiDung.setFont(UngDungPhongChu.TIEP_DON);
        return txtTiepDonPhuNoiDung;
    }

    // Tạo nhãn
    private static JLabel label(String text) {
        JLabel lblTiepDonPhuThongTin = new JLabel(text);
        lblTiepDonPhuThongTin.setFont(UngDungPhongChu.TIEP_DON);
        return lblTiepDonPhuThongTin;
    }

    // Xử lý trạng thái nhãn
    private static JLabel statusLabel() {
        JLabel lblTiepDonPhuChonBenhNhanLuotKham = new JLabel("Chọn bệnh nhân / lượt khám ở DS Đăng Ký Khám để xem hoặc cập nhật.");
        lblTiepDonPhuChonBenhNhanLuotKham.setFont(UngDungPhongChu.NHO);
        lblTiepDonPhuChonBenhNhanLuotKham.setForeground(new Color(70, 80, 95));
        return lblTiepDonPhuChonBenhNhanLuotKham;
    }

    // Xử lý thao tác nút bấm
    private static JButton actionButton(String text) {
        JButton btnTiepDonPhuThaoTac = new JButton(text);
        btnTiepDonPhuThaoTac.setFont(UngDungPhongChu.THAN_DAM);
        btnTiepDonPhuThaoTac.setFocusPainted(false);
        return btnTiepDonPhuThaoTac;
    }

    // Xử lý gbc
    private static GridBagConstraints gbc() {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.anchor = GridBagConstraints.WEST;
        g.fill = GridBagConstraints.HORIZONTAL;
        return g;
    }

    // Thêm cặp thông tin
    private static void addPair(JPanel pnlTiepDonPhuKhung4, GridBagConstraints g, int x, int y, String lbl, Component comp) {
        // Thêm nhãn và ô nhập vào bố cục
        g.gridx = x; g.gridy = y; g.gridwidth = 1; g.weightx = 0;
        pnlTiepDonPhuKhung4.add(label(lbl), g);
        g.gridx = x + 1; g.weightx = 1;
        pnlTiepDonPhuKhung4.add(comp, g);
    }

}

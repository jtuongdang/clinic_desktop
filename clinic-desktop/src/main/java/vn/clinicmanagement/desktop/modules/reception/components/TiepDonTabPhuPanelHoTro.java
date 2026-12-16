package vn.clinicmanagement.desktop.modules.reception.components;

import vn.clinicmanagement.infrastructure.persistence.reception.TiepDonThongTinRepository;

import vn.clinicmanagement.infrastructure.persistence.reception.TiepDonThongTinRepository.ThongTin;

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
final class TiepDonTabPhuPanelHoTro {

    private Integer activePatientId;
    private Integer activeVisitId;
    private String activePatientName = "";
    private long contextVersion;
    private boolean verificationLoaded;

    // Tab Sinh Hiệu
    private final JTextField txtPulse = field(6);
    private final JTextField txtTemp = field(6);
    private final JTextField txtSysBp = field(5);
    private final JTextField txtDiaBp = field(5);
    private final JTextField txtResp = field(6);
    private final JTextField txtWeight = field(6);
    private final JTextField txtHeight = field(6);
    private final JTextField txtBmi = field(6);
    private final JTextField txtSpo2 = field(6);
    private final JLabel lblVitalStatus = statusLabel();

    // Tab Zalo
    private final JLabel lblZaloPatient = new JLabel("Chưa chọn bệnh nhân");
    private final JTextField txtZaloPhone = field(16);
    private final JComboBox<String> cboZaloTemplate = new JComboBox<>(new String[]{
            "Thông báo số thứ tự phòng khám",
            "Nhắc lịch tái khám",
            "Thông báo hoàn tất kết quả"
    });
    private final JTextArea txtZaloPreview = new JTextArea(3, 40);
    private final JLabel lblZaloStatus = statusLabel();

    // Tab Thông Tin Xác Thực
    private final JTextField txtAuthCccd = field(16);
    private final JTextField txtAuthIssued = field(14);
    private final JTextField txtAuthPlace = field(24);
    private final JTextField txtAuthBhyt = field(18);
    private final JComboBox<String> cboAuthStatus = new JComboBox<>(new String[]{
            "Chưa xác thực",
            "Đã đối chiếu CCCD / VNeID",
            "Đã kiểm tra cổng BHYT",
            "Cần kiểm tra lại"
    });
    private final JTextField txtAuthNote = field(30);
    private final JLabel lblAuthStatus = statusLabel();

    // Tab Gia Đình
    private final JTextField txtFamilyName = field(26);
    private final JTextField txtFamilyPhone = field(18);
    private final JLabel lblFamilyStatus = statusLabel();

    // Tab Ghi Chú
    private final JCheckBox chkPriority = new JCheckBox("Ưu tiên tiếp đón (Người cao tuổi / Trẻ em / Khẩn)");
    private final JTextArea txtReceptionNote = new JTextArea(4, 50);
    private final JLabel lblNoteStatus = statusLabel();

    TiepDonTabPhuPanelHoTro() {
        txtBmi.setEditable(false);
        txtAuthCccd.setEditable(false);
        txtAuthIssued.setEditable(false);
        txtAuthPlace.setEditable(false);
        txtAuthBhyt.setEditable(false);

        var calcBmi = new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { updateBmi(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { updateBmi(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { updateBmi(); }
        };
        txtWeight.getDocument().addDocumentListener(calcBmi);
        txtHeight.getDocument().addDocumentListener(calcBmi);

        cboZaloTemplate.addActionListener(e -> updateZaloPreview());
    }

    // Gán ngữ cảnh
    void setContext(Integer patientId, Integer visitId, String patientName) {
        if (Objects.equals(this.activePatientId, patientId) && Objects.equals(this.activeVisitId, visitId)) {
            return;
        }
        this.activePatientId = patientId;
        this.activeVisitId = visitId;
        this.activePatientName = patientName != null ? patientName : "";
        contextVersion++;
        verificationLoaded = false;
        txtAuthCccd.setText("");
        txtAuthIssued.setText("");
        txtAuthPlace.setText("");
        txtAuthBhyt.setText("");
        txtAuthNote.setText("");
        cboAuthStatus.setSelectedItem(null);
        lblAuthStatus.setText(visitId == null ? "" : "Đang tải thông tin xác thực…");
        loadContextDataAsync();
    }

    // Dựng sinh hiệu dấu hiệu sinh tồn thẻ
    JPanel buildVitalSignsCard() {
        JPanel root = cardRoot();
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        GridBagConstraints g = gbc();

        addPair(form, g, 0, 0, "Mạch (lần/phút):", txtPulse);
        addPair(form, g, 2, 0, "Nhiệt độ (°C):", txtTemp);
        addPair(form, g, 4, 0, "Nhịp thở (lần/phút):", txtResp);
        addPair(form, g, 6, 0, "SpO2 (%):", txtSpo2);

        addPair(form, g, 0, 1, "Huyết áp (mmHg):", bpPanel());
        addPair(form, g, 2, 1, "Cân nặng (kg):", txtWeight);
        addPair(form, g, 4, 1, "Chiều cao (cm):", txtHeight);
        addPair(form, g, 6, 1, "BMI:", txtBmi);

        JButton btnSave = actionButton("Lưu Sinh Hiệu");
        btnSave.addActionListener(e -> saveVitalSigns());
        root.add(wrapForm(form), BorderLayout.CENTER);
        root.add(footerBar(lblVitalStatus, btnSave), BorderLayout.SOUTH);
        return root;
    }

    // Dựng zalo thẻ
    JPanel buildZaloCard() {
        JPanel root = cardRoot();
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        GridBagConstraints g = gbc();

        lblZaloPatient.setFont(UngDungPhongChu.BODY_BOLD);
        addPair(form, g, 0, 0, "Bệnh nhân:", lblZaloPatient);
        addPair(form, g, 2, 0, "SĐT Zalo:", txtZaloPhone);
        addPair(form, g, 4, 0, "Mẫu tin:", cboZaloTemplate);

        g.gridx = 0; g.gridy = 1; g.weightx = 0;
        form.add(label("Nội dung mẫu:"), g);
        g.gridx = 1; g.gridwidth = 5; g.weightx = 1; g.fill = GridBagConstraints.BOTH;
        txtZaloPreview.setFont(UngDungPhongChu.TIEP_DON);
        txtZaloPreview.setLineWrap(true);
        txtZaloPreview.setWrapStyleWord(true);
        form.add(new JScrollPane(txtZaloPreview), g);

        JButton btnCopy = actionButton("Sao chép nội dung gửi Zalo");
        btnCopy.addActionListener(e -> {
            if (!GraphicsEnvironment.isHeadless()) {
                Toolkit.getDefaultToolkit().getSystemClipboard()
                        .setContents(new StringSelection(txtZaloPreview.getText()), null);
            }
            lblZaloStatus.setText("Đã sao chép nội dung tin nhắn. Cấu hình Zalo OA Token trong Tham Số Hệ Thống để gửi tự động.");
        });
        updateZaloPreview();
        root.add(wrapForm(form), BorderLayout.CENTER);
        root.add(footerBar(lblZaloStatus, btnCopy), BorderLayout.SOUTH);
        return root;
    }

    // Dựng verification thẻ
    JPanel buildVerificationCard() {
        JPanel root = cardRoot();
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        GridBagConstraints g = gbc();

        addPair(form, g, 0, 0, "Số CCCD:", txtAuthCccd);
        addPair(form, g, 2, 0, "Ngày cấp:", txtAuthIssued);
        addPair(form, g, 4, 0, "Nơi cấp:", txtAuthPlace);

        addPair(form, g, 0, 1, "Số thẻ BHYT:", txtAuthBhyt);
        addPair(form, g, 2, 1, "Trạng thái xác thực:", cboAuthStatus);
        addPair(form, g, 4, 1, "Ghi chú đối chiếu:", txtAuthNote);

        JButton btnSave = actionButton("Lưu Xác Thực");
        btnSave.addActionListener(e -> saveVerification());
        root.add(wrapForm(form), BorderLayout.CENTER);
        root.add(footerBar(lblAuthStatus, btnSave), BorderLayout.SOUTH);
        return root;
    }

    // Dựng họ phông chữ thẻ
    JPanel buildFamilyCard() {
        JPanel root = cardRoot();
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        GridBagConstraints g = gbc();

        addPair(form, g, 0, 0, "Họ tên người thân / giám hộ:", txtFamilyName);
        addPair(form, g, 2, 0, "Số điện thoại liên hệ:", txtFamilyPhone);

        JButton btnSave = actionButton("Lưu Thông Tin Gia Đình");
        btnSave.addActionListener(e -> saveFamily());
        root.add(wrapForm(form), BorderLayout.CENTER);
        root.add(footerBar(lblFamilyStatus, btnSave), BorderLayout.SOUTH);
        return root;
    }

    // Dựng ghi chú thẻ
    JPanel buildNotesCard() {
        JPanel root = cardRoot();
        JPanel form = new JPanel(new BorderLayout(8, 6));
        form.setBackground(Color.WHITE);
        form.setBorder(new EmptyBorder(8, 12, 6, 12));

        chkPriority.setBackground(Color.WHITE);
        chkPriority.setFont(UngDungPhongChu.TIEP_DON);
        form.add(chkPriority, BorderLayout.NORTH);

        txtReceptionNote.setFont(UngDungPhongChu.TIEP_DON);
        txtReceptionNote.setLineWrap(true);
        txtReceptionNote.setWrapStyleWord(true);
        form.add(new JScrollPane(txtReceptionNote), BorderLayout.CENTER);

        JButton btnSave = actionButton("Lưu Ghi Chú");
        btnSave.addActionListener(e -> saveNotes());
        root.add(form, BorderLayout.CENTER);
        root.add(footerBar(lblNoteStatus, btnSave), BorderLayout.SOUTH);
        return root;
    }

    // Xử lý huyết áp khung
    private JPanel bpPanel() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
        p.setBackground(Color.WHITE);
        p.add(txtSysBp);
        p.add(new JLabel("/"));
        p.add(txtDiaBp);
        return p;
    }

    // Cập nhật chỉ số BMI
    private void updateBmi() {
        try {
            double w = Double.parseDouble(txtWeight.getText().trim());
            double hCm = Double.parseDouble(txtHeight.getText().trim());
            if (w > 0 && hCm > 0) {
                double hM = hCm / 100.0;
                BigDecimal bmi = BigDecimal.valueOf(w / (hM * hM)).setScale(1, RoundingMode.HALF_UP);
                txtBmi.setText(bmi.toPlainString());
                return;
            }
        } catch (NumberFormatException ignored) {}
        txtBmi.setText("");
    }

    // Cập nhật zalo xem trước
    private void updateZaloPreview() {
        String name = activePatientName.isBlank() ? "Quý khách" : activePatientName;
        String tpl = Objects.toString(cboZaloTemplate.getSelectedItem(), "");
        String msg = switch (tpl) {
            case "Nhắc lịch tái khám" -> "Phòng khám JTuongTech kính nhắc " + name + " lịch tái khám sắp tới. Vui lòng mang theo giấy hẹn khi đến khám.";
            case "Thông báo hoàn tất kết quả" -> "Phòng khám JTuongTech thông báo hồ sơ khám của " + name + " đã có kết quả. Vui lòng quay lại phòng khám để bác sĩ tư vấn.";
            default -> "Phòng khám JTuongTech thông báo: Đã tiếp nhận đăng ký khám cho " + name + ". Vui lòng chờ gọi số tại sảnh phòng khám.";
        };
        txtZaloPreview.setText(msg);
    }

    // Tải ngữ cảnh dữ liệu bất đồng bộ
    private void loadContextDataAsync() {
        final Integer pid = activePatientId;
        final Integer vid = activeVisitId;
        if (pid == null && vid == null) return;
        final long version = contextVersion;
        final String patientName = activePatientName;

        new SwingWorker<ThongTin, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected ThongTin doInBackground() {
                return TiepDonThongTinRepository.loadContext(pid, vid, patientName);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (version != contextVersion) return;
                ThongTin info;
                try {
                    info = get();
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (java.util.concurrent.ExecutionException failure) {
                    lblAuthStatus.setText("Không tải được thông tin xác thực. Vui lòng chọn lại lượt khám.");
                    return;
                }
                verificationLoaded = true;
                lblAuthStatus.setText("");
                activePatientName = info.patName();
                lblZaloPatient.setText(info.patName().isBlank() ? "Chưa chọn bệnh nhân" : info.patName());
                txtZaloPhone.setText(info.phone());
                updateZaloPreview();

                txtAuthCccd.setText(info.cccd());
                txtAuthIssued.setText(info.issued());
                txtAuthPlace.setText(info.place());
                txtAuthBhyt.setText(info.bhyt());
                cboAuthStatus.setSelectedItem(info.authStatus());
                txtAuthNote.setText(info.authNote());

                txtFamilyName.setText(info.famName());
                txtFamilyPhone.setText(info.famPhone());

                chkPriority.setSelected(info.priority());
                txtReceptionNote.setText(info.recNote());

                txtPulse.setText(info.pulse());
                txtTemp.setText(info.temp());
                txtSysBp.setText(info.sys());
                txtDiaBp.setText(info.dia());
                txtResp.setText(info.resp());
                txtWeight.setText(info.weight());
                txtHeight.setText(info.height());
                txtBmi.setText(info.bmi());
                txtSpo2.setText(info.spo2());
            }
        }.execute();
    }

    // Lưu sinh hiệu dấu hiệu sinh tồn
    private void saveVitalSigns() {
        if (activeVisitId == null || activeVisitId <= 0) {
            lblVitalStatus.setText("Vui lòng chọn một lượt khám trong tab DS Đăng Ký Khám trước.");
            return;
        }
        final int vid = activeVisitId;
        new SwingWorker<String, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected String doInBackground() throws Exception {
                TiepDonThongTinRepository.saveVitalSigns(vid, txtPulse.getText(), txtTemp.getText(),
                        txtSysBp.getText(), txtDiaBp.getText(), txtResp.getText(), txtWeight.getText(),
                        txtHeight.getText(), txtBmi.getText(), txtSpo2.getText());
                return "Đã lưu sinh hiệu cho lượt khám #" + vid;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try { lblVitalStatus.setText(get()); }
                catch (Exception ex) { lblVitalStatus.setText("Lỗi lưu sinh hiệu: " + ex.getMessage()); }
            }
        }.execute();
    }

    // Lưu họ phông chữ
    private void saveFamily() {
        if (activePatientId == null || activePatientId <= 0) {
            lblFamilyStatus.setText("Vui lòng chọn bệnh nhân hoặc lượt khám trước.");
            return;
        }
        final int pid = activePatientId;
        new SwingWorker<String, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected String doInBackground() throws Exception {
                TiepDonThongTinRepository.saveFamily(pid, txtFamilyName.getText().trim(), txtFamilyPhone.getText().trim());
                return "Đã lưu thông tin gia đình cho bệnh nhân #" + pid;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try { lblFamilyStatus.setText(get()); }
                catch (Exception ex) { lblFamilyStatus.setText("Lỗi lưu thông tin gia đình: " + ex.getMessage()); }
            }
        }.execute();
    }

    // Lưu verification
    private void saveVerification() {
        if (activeVisitId == null || activeVisitId <= 0) {
            lblAuthStatus.setText("Vui lòng chọn một lượt khám trong tab DS Đăng Ký Khám trước.");
            return;
        }
        if (!verificationLoaded) {
            lblAuthStatus.setText("Cần tải thông tin xác thực trước khi lưu.");
            return;
        }
        final int vid = activeVisitId;
        final long version = contextVersion;
        final String status = Objects.toString(cboAuthStatus.getSelectedItem(), "Chưa xác thực");
        final String note = txtAuthNote.getText().trim();
        new SwingWorker<String, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected String doInBackground() throws Exception {
                TiepDonThongTinRepository.saveVerification(vid, status, note);
                return "Đã lưu trạng thái xác thực cho lượt khám #" + vid;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (version != contextVersion) return;
                try { lblAuthStatus.setText(get()); }
                catch (Exception ex) { lblAuthStatus.setText("Lỗi lưu xác thực: " + ex.getMessage()); }
            }
        }.execute();
    }

    // Lưu ghi chú
    private void saveNotes() {
        if (activeVisitId == null || activeVisitId <= 0) {
            lblNoteStatus.setText("Vui lòng chọn một lượt khám trong tab DS Đăng Ký Khám trước.");
            return;
        }
        final int vid = activeVisitId;
        new SwingWorker<String, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected String doInBackground() throws Exception {
                TiepDonThongTinRepository.saveNotes(vid, txtReceptionNote.getText().trim(), chkPriority.isSelected());
                return "Đã lưu ghi chú tiếp đón cho lượt khám #" + vid;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try { lblNoteStatus.setText(get()); }
                catch (Exception ex) { lblNoteStatus.setText("Lỗi lưu ghi chú: " + ex.getMessage()); }
            }
        }.execute();
    }

    // Tạo thẻ gốc
    private static JPanel cardRoot() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        return p;
    }

    // Bọc giao diện biểu mẫu
    private static JPanel wrapForm(JPanel form) {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(Color.WHITE);
        wrap.setBorder(new EmptyBorder(8, 12, 4, 12));
        wrap.add(form, BorderLayout.NORTH);
        return wrap;
    }

    // Tạo chân trang thanh
    private static JPanel footerBar(JLabel status, JButton action) {
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setBackground(new Color(246, 248, 251));
        bar.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(215, 222, 230)),
                new EmptyBorder(4, 10, 4, 10)));
        bar.add(status, BorderLayout.CENTER);
        bar.add(action, BorderLayout.EAST);
        return bar;
    }

    // Tạo ô nhập
    private static JTextField field(int cols) {
        JTextField tf = new JTextField(cols);
        tf.setFont(UngDungPhongChu.TIEP_DON);
        return tf;
    }

    // Tạo nhãn
    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UngDungPhongChu.TIEP_DON);
        return l;
    }

    // Xử lý trạng thái nhãn
    private static JLabel statusLabel() {
        JLabel l = new JLabel("Chọn bệnh nhân / lượt khám ở DS Đăng Ký Khám để xem hoặc cập nhật.");
        l.setFont(UngDungPhongChu.SMALL);
        l.setForeground(new Color(70, 80, 95));
        return l;
    }

    // Xử lý thao tác nút bấm
    private static JButton actionButton(String text) {
        JButton b = new JButton(text);
        b.setFont(UngDungPhongChu.BODY_BOLD);
        b.setFocusPainted(false);
        return b;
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
    private static void addPair(JPanel panel, GridBagConstraints g, int x, int y, String lbl, Component comp) {
        g.gridx = x; g.gridy = y; g.gridwidth = 1; g.weightx = 0;
        panel.add(label(lbl), g);
        g.gridx = x + 1; g.weightx = 1;
        panel.add(comp, g);
    }

}

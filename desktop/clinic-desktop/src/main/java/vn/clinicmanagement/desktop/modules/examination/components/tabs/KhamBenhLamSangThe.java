package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import vn.clinicmanagement.application.examination.handler.HangDoiKhamBenhHandler;
import vn.clinicmanagement.application.examination.workflow.LuuKhamLamSangHandler;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.examination.add.AddChanDoanCommand;
import vn.clinicmanagement.application.examination.record.RecordSinhHieuDauHieuCommand;
import vn.clinicmanagement.application.examination.start.StartKhamCommand;
import vn.clinicmanagement.application.examination.update.UpdateEMRLamSangRecordCommand;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.ChanDoan;
import vn.clinicmanagement.domain.examination.ICD;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.examination.SinhHieu;

import javax.swing.*;
import java.util.function.Consumer;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Tab "Khám Bệnh" - Ghi nhận lý do khám, tiền sử, quá trình bệnh lý, triệu chứng,
 * sinh hiệu (Mạch, Nhiệt độ, Huyết áp, SpO2, Nhịp thở, Cân nặng, Chiều cao, BMI),
 * khám toàn thân/bộ phận và chẩn đoán ban đầu.
 */
public class KhamBenhLamSangThe extends JPanel {

    private final KhamBenhCompositionRoot.Services cacDichVuThanhVien;
    private int hienTaiMaLuotKham = 0;
    private long lanTaiChiTiet;
    private int hienTaiMaBacSi = 0;
    private boolean lichSuDocDuyNhat;
    private boolean docDuyNhatDaKhoa = false;
    private boolean daLuuCheDoXem = false;
    private Runnable batDaLuuHamGoiLai;
    private Runnable batDieuTriTrangTinhHamGoiLai;

    private JCheckBox chkKhamBenhLamSangCapSoMoi;
    private JTextField txtKhamBenhLamSangLyDoKham;
    private JCheckBox chkKhamBenhLamSangDiUng;
    private JTextArea txaKhamBenhLamSangTienSuDiUng;
    private JTextArea txaKhamBenhLamSangQuaTrinhBenhLy;
    private JTextArea txaKhamBenhLamSangTrieuChung;
    private JTextArea txaKhamBenhLamSangTienSuBanThan;
    private JTextArea txaKhamBenhLamSangTienSuGiaDinh;

    private JTextField txtKhamBenhLamSangMach;
    private JTextField txtKhamBenhLamSangNhietDo;
    private JTextField txtKhamBenhLamSangHuyetApTamThu;
    private JTextField txtKhamBenhLamSangHuyetApTamTruong;
    private JTextField txtKhamBenhLamSangSpo2;
    private JTextField txtKhamBenhLamSangNhipTho;
    private JTextField txtKhamBenhLamSangCanNang;
    private JTextField txtKhamBenhLamSangChieuCao;
    private JTextField txtKhamBenhLamSangBmi;

    private JTextArea txaKhamBenhLamSangKhamBenh;
    private JTextArea txaKhamBenhLamSangKhamBoPhan;

    private JComboBox<String> cmpKhamBenhLamSangChanDoanBanDau;
    private DefaultListModel<String> moHinhPhu;
    private JList<String> cmpKhamBenhLamSangPhu;
    private List<ICD> danhMucIcd = new ArrayList<>();

    private JButton btnKhamBenhLamSangDenDieuTri;
    private JButton btnKhamBenhLamSangMauKhamBenh;
    private JButton btnKhamBenhLamSangLuu;
    private JLabel lblKhamBenhLamSangTrangThai;

    private String vanBanDaTaiChinhChanDoan = "";

    public KhamBenhLamSangThe(KhamBenhCompositionRoot.Services services) {
        this.cacDichVuThanhVien = services;
        initUI();
        loadIcdCatalog();
    }

    // Khởi tạo bố cục các thành phần giao diện
    private void initUI() {
        setLayout(new BorderLayout(0, 0));
        setBackground(Color.WHITE);

        JPanel pnlKhamBenhLamSangBieuMau = new JPanel(new GridBagLayout());
        pnlKhamBenhLamSangBieuMau.setBackground(Color.WHITE);
        pnlKhamBenhLamSangBieuMau.setBorder(new EmptyBorder(6, 10, 6, 10));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(2, 4, 2, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;

        int dong = 0;

        // Row 0: Checkbox cấp số khám mới
        chkKhamBenhLamSangCapSoMoi = new JCheckBox("Bệnh nhân cấp số khám mới");
        chkKhamBenhLamSangCapSoMoi.setBackground(Color.WHITE);
        chkKhamBenhLamSangCapSoMoi.setFont(UngDungPhongChu.THAN);
        gbc.gridx = 0; gbc.gridy = dong++; gbc.gridwidth = 2; gbc.weightx = 1.0;
        pnlKhamBenhLamSangBieuMau.add(chkKhamBenhLamSangCapSoMoi, gbc);
        gbc.gridwidth = 1;

        // Row 1: Lý do khám
        txtKhamBenhLamSangLyDoKham = createTextField();
        addLabeledRow(pnlKhamBenhLamSangBieuMau, gbc, dong++, "Lý do khám:", txtKhamBenhLamSangLyDoKham);

        // Row 2: Tiền sử dị ứng
        JPanel pnlKhamBenhLamSangDiUng = new JPanel(new BorderLayout(8, 0));
        pnlKhamBenhLamSangDiUng.setOpaque(false);
        chkKhamBenhLamSangDiUng = new JCheckBox("Dị ứng");
        chkKhamBenhLamSangDiUng.setBackground(Color.WHITE);
        chkKhamBenhLamSangDiUng.setFont(UngDungPhongChu.THAN);
        txaKhamBenhLamSangTienSuDiUng = createTextArea(2);
        txaKhamBenhLamSangTienSuDiUng.setEnabled(false);
        chkKhamBenhLamSangDiUng.addActionListener(e -> txaKhamBenhLamSangTienSuDiUng.setEnabled(!docDuyNhatDaKhoa && chkKhamBenhLamSangDiUng.isSelected()));
        pnlKhamBenhLamSangDiUng.add(chkKhamBenhLamSangDiUng, BorderLayout.WEST);
        pnlKhamBenhLamSangDiUng.add(wrapArea(txaKhamBenhLamSangTienSuDiUng, 38), BorderLayout.CENTER);
        addLabeledRow(pnlKhamBenhLamSangBieuMau, gbc, dong++, "Tiền sử dị ứng:", pnlKhamBenhLamSangDiUng);

        // Row 3: Quá trình bệnh lý
        txaKhamBenhLamSangQuaTrinhBenhLy = createTextArea(3);
        addLabeledRow(pnlKhamBenhLamSangBieuMau, gbc, dong++, "Quá trình bệnh lý:", wrapArea(txaKhamBenhLamSangQuaTrinhBenhLy, 52));

        // Row 4: Triệu chứng + nút chọn nhanh
        JPanel pnlKhamBenhLamSangTrieuChung = new JPanel(new BorderLayout(6, 0));
        pnlKhamBenhLamSangTrieuChung.setOpaque(false);
        txaKhamBenhLamSangTrieuChung = createTextArea(2);
        JButton btnKhamBenhLamSangChonTrieuChungMau = createSideIconButton("Chọn triệu chứng mẫu");
        btnKhamBenhLamSangChonTrieuChungMau.addActionListener(e -> insertQuickSymptom());
        pnlKhamBenhLamSangTrieuChung.add(wrapArea(txaKhamBenhLamSangTrieuChung, 42), BorderLayout.CENTER);
        pnlKhamBenhLamSangTrieuChung.add(btnKhamBenhLamSangChonTrieuChungMau, BorderLayout.EAST);
        addLabeledRow(pnlKhamBenhLamSangBieuMau, gbc, dong++, "Triệu chứng:", pnlKhamBenhLamSangTrieuChung);

        // Row 5: Tiền sử bản thân
        txaKhamBenhLamSangTienSuBanThan = createTextArea(2);
        addLabeledRow(pnlKhamBenhLamSangBieuMau, gbc, dong++, "Tiền sử bản thân:", wrapArea(txaKhamBenhLamSangTienSuBanThan, 42));

        // Row 6: Tiền sử gia đình
        txaKhamBenhLamSangTienSuGiaDinh = createTextArea(2);
        addLabeledRow(pnlKhamBenhLamSangBieuMau, gbc, dong++, "Tiền sử gia đình:", wrapArea(txaKhamBenhLamSangTienSuGiaDinh, 42));

        // Row 7-8: Sinh hiệu 2 hàng
        txtKhamBenhLamSangMach = createVitalField("0.00");
        txtKhamBenhLamSangNhietDo = createVitalField("0.00");
        txtKhamBenhLamSangHuyetApTamThu = createVitalField("0.00");
        txtKhamBenhLamSangHuyetApTamTruong = createVitalField("0.00");
        txtKhamBenhLamSangSpo2 = createVitalField("0.00");

        txtKhamBenhLamSangNhipTho = createVitalField("0.00");
        txtKhamBenhLamSangCanNang = createVitalField("0.00");
        txtKhamBenhLamSangChieuCao = createVitalField("0.00");
        txtKhamBenhLamSangBmi = createVitalField("");
        txtKhamBenhLamSangBmi.setEditable(false);
        txtKhamBenhLamSangBmi.setBackground(new Color(235, 238, 244));

        DocumentListener boLangNgheBmi = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updateBmi(); }
            @Override public void removeUpdate(DocumentEvent e) { updateBmi(); }
            @Override public void changedUpdate(DocumentEvent e) { updateBmi(); }
        };
        txtKhamBenhLamSangCanNang.getDocument().addDocumentListener(boLangNgheBmi);
        txtKhamBenhLamSangChieuCao.getDocument().addDocumentListener(boLangNgheBmi);

        JPanel pnlKhamBenhLamSangSinhHieu = new JPanel(new GridLayout(2, 1, 0, 4));
        pnlKhamBenhLamSangSinhHieu.setOpaque(false);
        pnlKhamBenhLamSangSinhHieu.setBorder(new EmptyBorder(3, 0, 3, 0));

        JPanel pnlKhamBenhLamSangSinhHieuDong1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pnlKhamBenhLamSangSinhHieuDong1.setOpaque(false);
        pnlKhamBenhLamSangSinhHieuDong1.add(createVitalLabel("Mạch (lần/phút):"));
        pnlKhamBenhLamSangSinhHieuDong1.add(txtKhamBenhLamSangMach);
        pnlKhamBenhLamSangSinhHieuDong1.add(createVitalLabel("Nhiệt độ (°C):"));
        pnlKhamBenhLamSangSinhHieuDong1.add(txtKhamBenhLamSangNhietDo);
        pnlKhamBenhLamSangSinhHieuDong1.add(createVitalLabel("Huyết áp (mmHg):"));
        pnlKhamBenhLamSangSinhHieuDong1.add(txtKhamBenhLamSangHuyetApTamThu);
        pnlKhamBenhLamSangSinhHieuDong1.add(new JLabel("/"));
        pnlKhamBenhLamSangSinhHieuDong1.add(txtKhamBenhLamSangHuyetApTamTruong);
        pnlKhamBenhLamSangSinhHieuDong1.add(createVitalLabel("SPO2:"));
        pnlKhamBenhLamSangSinhHieuDong1.add(txtKhamBenhLamSangSpo2);

        JPanel pnlKhamBenhLamSangSinhHieuDong2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pnlKhamBenhLamSangSinhHieuDong2.setOpaque(false);
        pnlKhamBenhLamSangSinhHieuDong2.add(createVitalLabel("Nhịp thở (lần/phút):"));
        pnlKhamBenhLamSangSinhHieuDong2.add(txtKhamBenhLamSangNhipTho);
        pnlKhamBenhLamSangSinhHieuDong2.add(createVitalLabel("Cân nặng (Kg):"));
        pnlKhamBenhLamSangSinhHieuDong2.add(txtKhamBenhLamSangCanNang);
        pnlKhamBenhLamSangSinhHieuDong2.add(createVitalLabel("Chiều cao (cm):"));
        pnlKhamBenhLamSangSinhHieuDong2.add(txtKhamBenhLamSangChieuCao);
        pnlKhamBenhLamSangSinhHieuDong2.add(createVitalLabel("BMI:"));
        pnlKhamBenhLamSangSinhHieuDong2.add(txtKhamBenhLamSangBmi);

        pnlKhamBenhLamSangSinhHieu.add(pnlKhamBenhLamSangSinhHieuDong1);
        pnlKhamBenhLamSangSinhHieu.add(pnlKhamBenhLamSangSinhHieuDong2);
        gbc.gridx = 0; gbc.gridy = dong++; gbc.gridwidth = 2; gbc.weightx = 1.0;
        pnlKhamBenhLamSangBieuMau.add(pnlKhamBenhLamSangSinhHieu, gbc);
        gbc.gridwidth = 1;

        // Row 9: Khám bệnh (toàn thân)
        txaKhamBenhLamSangKhamBenh = createTextArea(2);
        addLabeledRow(pnlKhamBenhLamSangBieuMau, gbc, dong++, "Khám bệnh:", wrapArea(txaKhamBenhLamSangKhamBenh, 42));

        // Row 10: Khám các bộ phận
        txaKhamBenhLamSangKhamBoPhan = createTextArea(2);
        addLabeledRow(pnlKhamBenhLamSangBieuMau, gbc, dong++, "Khám các bộ phận:", wrapArea(txaKhamBenhLamSangKhamBoPhan, 42));

        // Row 11: Chẩn đoán ban đầu
        cmpKhamBenhLamSangChanDoanBanDau = new JComboBox<>();
        cmpKhamBenhLamSangChanDoanBanDau.setEditable(true);
        cmpKhamBenhLamSangChanDoanBanDau.setFont(UngDungPhongChu.THAN);
        cmpKhamBenhLamSangChanDoanBanDau.setPreferredSize(new Dimension(280, 24));
        addLabeledRow(pnlKhamBenhLamSangBieuMau, gbc, dong++, "Chẩn đoán ban đầu:", cmpKhamBenhLamSangChanDoanBanDau);

        // Row 12: Link cập nhật chẩn đoán + danh sách bệnh kèm theo + nút Bệnh Kèm Theo
        JPanel pnlKhamBenhLamSangPhu = new JPanel(new BorderLayout(8, 0));
        pnlKhamBenhLamSangPhu.setOpaque(false);

        JButton btnKhamBenhLamSangCapNhatChanDoanTu = new JButton("<html><u>Cập nhật chẩn đoán<br>từ phiếu chỉ định</u></html>");
        btnKhamBenhLamSangCapNhatChanDoanTu.setFont(UngDungPhongChu.NHO);
        btnKhamBenhLamSangCapNhatChanDoanTu.setForeground(new Color(20, 80, 175));
        btnKhamBenhLamSangCapNhatChanDoanTu.setContentAreaFilled(false);
        btnKhamBenhLamSangCapNhatChanDoanTu.setBorder(new EmptyBorder(4, 0, 4, 6));
        btnKhamBenhLamSangCapNhatChanDoanTu.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhLamSangCapNhatChanDoanTu.setVerticalAlignment(SwingConstants.TOP);
        btnKhamBenhLamSangCapNhatChanDoanTu.addActionListener(e -> loadKhamBenhLamSangChanDoanTheoLuotKham());

        moHinhPhu = new DefaultListModel<>();
        cmpKhamBenhLamSangPhu = new JList<>(moHinhPhu);
        cmpKhamBenhLamSangPhu.setFont(UngDungPhongChu.THAN);
        JScrollPane scrKhamBenhLamSangGiayKhungCuon = new JScrollPane(cmpKhamBenhLamSangPhu);
        scrKhamBenhLamSangGiayKhungCuon.setPreferredSize(new Dimension(420, 74));
        scrKhamBenhLamSangGiayKhungCuon.setBorder(new LineBorder(new Color(195, 202, 212), 1));

        JButton btnKhamBenhLamSangBenhKemTheo = new JButton("<html><center>Bệnh<br>Kèm Theo</center></html>");
        btnKhamBenhLamSangBenhKemTheo.setFont(UngDungPhongChu.NHO);
        btnKhamBenhLamSangBenhKemTheo.setBackground(new Color(246, 248, 252));
        btnKhamBenhLamSangBenhKemTheo.setFocusPainted(false);
        btnKhamBenhLamSangBenhKemTheo.setPreferredSize(new Dimension(76, 74));
        btnKhamBenhLamSangBenhKemTheo.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        btnKhamBenhLamSangBenhKemTheo.addActionListener(e -> addSecondaryDiagnosisDialog());

        pnlKhamBenhLamSangPhu.add(btnKhamBenhLamSangCapNhatChanDoanTu, BorderLayout.WEST);
        pnlKhamBenhLamSangPhu.add(scrKhamBenhLamSangGiayKhungCuon, BorderLayout.CENTER);
        pnlKhamBenhLamSangPhu.add(btnKhamBenhLamSangBenhKemTheo, BorderLayout.EAST);

        gbc.gridx = 0; gbc.gridy = dong++; gbc.gridwidth = 2; gbc.weightx = 1.0; gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        pnlKhamBenhLamSangBieuMau.add(pnlKhamBenhLamSangPhu, gbc);

        JScrollPane scrKhamBenhLamSangChinhKhungCuon = new JScrollPane(pnlKhamBenhLamSangBieuMau);
        scrKhamBenhLamSangChinhKhungCuon.setBorder(null);
        scrKhamBenhLamSangChinhKhungCuon.getVerticalScrollBar().setUnitIncrement(16);
        add(scrKhamBenhLamSangChinhKhungCuon, BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        registerSaveShortcut();
    }

    // Dựng phần chân
    private JPanel buildFooter() {
        JPanel pnlKhamBenhLamSangChanTrang = new JPanel(new BorderLayout(8, 0));
        pnlKhamBenhLamSangChanTrang.setBackground(new Color(248, 249, 252));
        pnlKhamBenhLamSangChanTrang.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(210, 218, 228)),
                new EmptyBorder(6, 10, 6, 10)
        ));

        lblKhamBenhLamSangTrangThai = new JLabel("");
        lblKhamBenhLamSangTrangThai.setFont(UngDungPhongChu.NHO);
        lblKhamBenhLamSangTrangThai.setForeground(new Color(180, 75, 25));

        JPanel pnlKhamBenhLamSangPhaiNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlKhamBenhLamSangPhaiNut.setOpaque(false);

        btnKhamBenhLamSangDenDieuTri = createFooterButton("Tờ Điều Trị", new Color(30, 85, 145));
        btnKhamBenhLamSangDenDieuTri.addActionListener(e -> {
            if (batDieuTriTrangTinhHamGoiLai != null) batDieuTriTrangTinhHamGoiLai.run();
        });

        btnKhamBenhLamSangMauKhamBenh = createFooterButton("Mẫu Khám Bệnh ▾", new Color(25, 105, 175));
        btnKhamBenhLamSangMauKhamBenh.addActionListener(e -> openKhamBenhLamSangMenuMauKham());

        btnKhamBenhLamSangLuu = createFooterButton("Lưu (Ctrl+S)", new Color(25, 30, 40));
        btnKhamBenhLamSangLuu.addActionListener(e -> {
            if (daLuuCheDoXem) {
                setEditMode(true);
                txaKhamBenhLamSangQuaTrinhBenhLy.requestFocusInWindow();
            } else {
                saveKhamBenhLamSang();
            }
        });

        pnlKhamBenhLamSangPhaiNut.add(btnKhamBenhLamSangDenDieuTri);
        pnlKhamBenhLamSangPhaiNut.add(btnKhamBenhLamSangMauKhamBenh);
        pnlKhamBenhLamSangPhaiNut.add(btnKhamBenhLamSangLuu);

        pnlKhamBenhLamSangChanTrang.add(lblKhamBenhLamSangTrangThai, BorderLayout.WEST);
        pnlKhamBenhLamSangChanTrang.add(pnlKhamBenhLamSangPhaiNut, BorderLayout.EAST);
        return pnlKhamBenhLamSangChanTrang;
    }

    // Đăng ký lưu phím tắt
    private void registerSaveShortcut() {
        int che = GraphicsEnvironment.isHeadless()
                ? java.awt.event.InputEvent.CTRL_DOWN_MASK
                : Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_S, che), "saveClinicalExam");
        getActionMap().put("saveClinicalExam", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                if (!daLuuCheDoXem && !docDuyNhatDaKhoa) saveKhamBenhLamSang();
            }
        });
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_E, che), "editClinicalExam");
        getActionMap().put("editClinicalExam", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                if (daLuuCheDoXem && !docDuyNhatDaKhoa) {
                    setEditMode(true);
                    txaKhamBenhLamSangQuaTrinhBenhLy.requestFocusInWindow();
                }
            }
        });
    }

    public void setHistoryReadOnly(boolean value) {
        lichSuDocDuyNhat = value;
        if (value) updateLockState(true, false);
    }

    // Gán lượt khám ngữ cảnh
    public void setVisitContext(int visitId, int doctorId) {
        prepareVisit(visitId, doctorId);
        loadKhamBenhLamSangChanDoanTheoLuotKham();
    }

    /** Đồng bộ ngữ cảnh trước khi nhận dữ liệu chung với thẻ xử trí. */
    public Consumer<LuotKham> prepareVisit(int visitId, int doctorId) {
        long generation = ++lanTaiChiTiet;
        boolean changed = this.hienTaiMaLuotKham != visitId;
        this.hienTaiMaLuotKham = visitId;
        this.hienTaiMaBacSi = doctorId;
        if (changed) {
            deleteKhamBenhLamSangBieuMau();
        }
        return visit -> {
            if (generation == lanTaiChiTiet && visitId == hienTaiMaLuotKham) applyVisitDetail(visit);
        };
    }

    // Gán khi đã lưu hàm gọi lại
    public void setOnSavedCallback(Runnable onSavedCallback) {
        this.batDaLuuHamGoiLai = onSavedCallback;
    }

    // Gán khi điều trị sheet hàm gọi lại
    public void setOnTreatmentSheetCallback(Runnable onTreatmentSheetCallback) {
        this.batDieuTriTrangTinhHamGoiLai = onTreatmentSheetCallback;
    }

    // Xóa trắng các ô nhập trên biểu mẫu
    private void deleteKhamBenhLamSangBieuMau() {
        docDuyNhatDaKhoa = false;
        daLuuCheDoXem = false;
        vanBanDaTaiChinhChanDoan = "";
        chkKhamBenhLamSangCapSoMoi.setSelected(false);
        txtKhamBenhLamSangLyDoKham.setText("");
        chkKhamBenhLamSangDiUng.setSelected(false);
        txaKhamBenhLamSangTienSuDiUng.setText("");
        txaKhamBenhLamSangTienSuDiUng.setEnabled(false);
        txaKhamBenhLamSangQuaTrinhBenhLy.setText("");
        txaKhamBenhLamSangTrieuChung.setText("");
        txaKhamBenhLamSangTienSuBanThan.setText("");
        txaKhamBenhLamSangTienSuGiaDinh.setText("");
        txtKhamBenhLamSangMach.setText("0.00");
        txtKhamBenhLamSangNhietDo.setText("0.00");
        txtKhamBenhLamSangHuyetApTamThu.setText("0.00");
        txtKhamBenhLamSangHuyetApTamTruong.setText("0.00");
        txtKhamBenhLamSangSpo2.setText("0.00");
        txtKhamBenhLamSangNhipTho.setText("0.00");
        txtKhamBenhLamSangCanNang.setText("0.00");
        txtKhamBenhLamSangChieuCao.setText("0.00");
        txtKhamBenhLamSangBmi.setText("");
        txaKhamBenhLamSangKhamBenh.setText("");
        txaKhamBenhLamSangKhamBoPhan.setText("");
        if (cmpKhamBenhLamSangChanDoanBanDau.getItemCount() > 0) cmpKhamBenhLamSangChanDoanBanDau.setSelectedItem("");
        moHinhPhu.clear();
        updateLockState(false, false);
    }

    // Tải mã bệnh ICD danh mục
    private void loadIcdCatalog() {
        if (cacDichVuThanhVien == null || cacDichVuThanhVien.examQueue() == null) return;
        new SwingWorker<List<ICD>, Void>() {
            @Override protected List<ICD> doInBackground() {
                try { return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue())).findDanhMucChanDoanIcd(""); }
                catch (Exception ex) { return List.of(); }
            }
            @Override protected void done() {
                try {
                    danhMucIcd = get();
                    DefaultComboBoxModel<String> moHinh = new DefaultComboBoxModel<>();
                    moHinh.addElement("");
                    for (ICD icd : danhMucIcd) {
                        moHinh.addElement(icd.getMaICD() + " - " + icd.getTenBenh());
                    }
                    Object hienTai = cmpKhamBenhLamSangChanDoanBanDau.getEditor().getItem();
                    cmpKhamBenhLamSangChanDoanBanDau.setModel(moHinh);
                    if (hienTai != null) cmpKhamBenhLamSangChanDoanBanDau.setSelectedItem(hienTai);
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Tải chẩn đoán từ lượt khám
    private void loadKhamBenhLamSangChanDoanTheoLuotKham() {
        if (hienTaiMaLuotKham <= 0 || cacDichVuThanhVien == null || cacDichVuThanhVien.examQueue() == null) return;
        final int dichMaLuotKham = hienTaiMaLuotKham;
        long generation = ++lanTaiChiTiet;
        new SwingWorker<java.util.Optional<LuotKham>, Void>() {
            @Override protected java.util.Optional<LuotKham> doInBackground() {
                try { return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue())).getChiTietLuotKham(dichMaLuotKham); }
                catch (Exception ex) { return java.util.Optional.empty(); }
            }
            @Override protected void done() {
                if (generation != lanTaiChiTiet || dichMaLuotKham != hienTaiMaLuotKham) return;
                try {
                    get().ifPresent(KhamBenhLamSangThe.this::applyVisitDetail);
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Áp dụng lượt khám chi tiết
    public void applyVisitDetail(LuotKham visit) {
        if (visit == null) return;
        if (visit.getLyDoKham() != null) txtKhamBenhLamSangLyDoKham.setText(visit.getLyDoKham());
        if (visit.getQuaTrinhBenhLy() != null) txaKhamBenhLamSangQuaTrinhBenhLy.setText(visit.getQuaTrinhBenhLy());
        if (visit.getTienSuBanThan() != null) txaKhamBenhLamSangTienSuBanThan.setText(visit.getTienSuBanThan());
        if (visit.getTienSuGiaDinh() != null) txaKhamBenhLamSangTienSuGiaDinh.setText(visit.getTienSuGiaDinh());
        if (visit.getKhamToanThan() != null) txaKhamBenhLamSangKhamBenh.setText(visit.getKhamToanThan());
        if (visit.getKhamBoPhan() != null) txaKhamBenhLamSangKhamBoPhan.setText(visit.getKhamBoPhan());

        if (visit.getSinhHieus() != null && !visit.getSinhHieus().isEmpty()) {
            SinhHieu moiNhat = visit.getSinhHieus().get(visit.getSinhHieus().size() - 1);
            if (moiNhat.getMach() != null) txtKhamBenhLamSangMach.setText(String.valueOf(moiNhat.getMach()));
            if (moiNhat.getNhietDo() != null) txtKhamBenhLamSangNhietDo.setText(moiNhat.getNhietDo().toPlainString());
            if (moiNhat.getHuyetApTamThu() != null) txtKhamBenhLamSangHuyetApTamThu.setText(String.valueOf(moiNhat.getHuyetApTamThu()));
            if (moiNhat.getHuyetApTamTruong() != null) txtKhamBenhLamSangHuyetApTamTruong.setText(String.valueOf(moiNhat.getHuyetApTamTruong()));
            if (moiNhat.getNhipTho() != null) txtKhamBenhLamSangNhipTho.setText(String.valueOf(moiNhat.getNhipTho()));
            if (moiNhat.getCanNang() != null) txtKhamBenhLamSangCanNang.setText(moiNhat.getCanNang().toPlainString());
            if (moiNhat.getChieuCao() != null) txtKhamBenhLamSangChieuCao.setText(moiNhat.getChieuCao().toPlainString());
            if (moiNhat.getSpo2() != null) txtKhamBenhLamSangSpo2.setText(moiNhat.getSpo2().toPlainString());
            updateBmi();
        }

        moHinhPhu.clear();
        vanBanDaTaiChinhChanDoan = "";
        if (visit.getChanDoans() != null) {
            for (ChanDoan cd : visit.getChanDoans()) {
                if (cd == null || cd.isDeleted()) continue;
                String ma = cd.getIcd() != null && cd.getIcd().getMaICD() != null ? cd.getIcd().getMaICD().trim() : "";
                String vanBan = cd.getChanDoanText() != null ? cd.getChanDoanText().trim() : "";
                String hienThi = !ma.isEmpty() && !vanBan.startsWith(ma) ? ma + " - " + vanBan : vanBan;
                if (cd.isLaChinh()) {
                    vanBanDaTaiChinhChanDoan = hienThi;
                    cmpKhamBenhLamSangChanDoanBanDau.setSelectedItem(hienThi);
                } else if (!hienThi.isEmpty() && !moHinhPhu.contains(hienThi)) {
                    moHinhPhu.addElement(hienThi);
                }
            }
        }

        boolean daKhoa = visit.isEmrLocked() || visit.getTrangThai() == TrangThaiLuotKham.HOAN_THANH;
        boolean cancelled = visit.getTrangThai() == TrangThaiLuotKham.DA_HUY;
        boolean daDaLuu = !txaKhamBenhLamSangQuaTrinhBenhLy.getText().trim().isEmpty()
                || !txaKhamBenhLamSangKhamBenh.getText().trim().isEmpty()
                || !txaKhamBenhLamSangKhamBoPhan.getText().trim().isEmpty();
        updateLockState(daKhoa, cancelled, daDaLuu);
    }

    // Cập nhật trạng thái khóa chỉ đọc hoặc chế độ Sửa/Lưu cho biểu mẫu khám
    private void updateLockState(boolean locked, boolean cancelled) {
        updateLockState(locked, cancelled, false);
    }

    private void updateLockState(boolean locked, boolean cancelled, boolean alreadySaved) {
        docDuyNhatDaKhoa = lichSuDocDuyNhat || locked || cancelled;
        daLuuCheDoXem = !docDuyNhatDaKhoa && alreadySaved;
        applyFieldEditability();
        if (cancelled) {
            lblKhamBenhLamSangTrangThai.setText("Lượt khám đã hủy.");
        } else if (locked) {
            lblKhamBenhLamSangTrangThai.setText("Bệnh án đã hoàn thành/khóa. Chuột phải lượt khám → \"Mở Lại Bệnh Án\" để sửa.");
        } else if (daLuuCheDoXem) {
            lblKhamBenhLamSangTrangThai.setText("Đã lưu thông tin khám bệnh. Bấm [Sửa (Ctrl+E)] nếu cần chỉnh sửa.");
        } else {
            lblKhamBenhLamSangTrangThai.setText("");
        }
    }

    // Chuyển đổi giữa chế độ Sửa (cho nhập và hiện nút Lưu) và chế độ Đã Lưu (khóa ô nhập và hiện nút Sửa)
    private void setEditMode(boolean editing) {
        if (docDuyNhatDaKhoa) return;
        daLuuCheDoXem = !editing;
        applyFieldEditability();
        if (daLuuCheDoXem) {
            lblKhamBenhLamSangTrangThai.setText("Đã lưu thông tin khám bệnh. Bấm [Sửa (Ctrl+E)] nếu cần chỉnh sửa.");
        } else {
            lblKhamBenhLamSangTrangThai.setText("Đang ở chế độ chỉnh sửa. Bấm [Lưu (Ctrl+S)] để cập nhật.");
        }
    }

    // Áp dụng trạng thái khóa/mở lên toàn bộ các ô nhập và cập nhật nhãn nút Lưu / Sửa
    private void applyFieldEditability() {
        boolean canChinhSua = !docDuyNhatDaKhoa && !daLuuCheDoXem;
        chkKhamBenhLamSangCapSoMoi.setEnabled(canChinhSua);
        txtKhamBenhLamSangLyDoKham.setEditable(canChinhSua);
        chkKhamBenhLamSangDiUng.setEnabled(canChinhSua);
        txaKhamBenhLamSangTienSuDiUng.setEnabled(canChinhSua && chkKhamBenhLamSangDiUng.isSelected());
        txaKhamBenhLamSangTienSuDiUng.setEditable(canChinhSua);
        txaKhamBenhLamSangQuaTrinhBenhLy.setEditable(canChinhSua);
        txaKhamBenhLamSangTrieuChung.setEditable(canChinhSua);
        txaKhamBenhLamSangTienSuBanThan.setEditable(canChinhSua);
        txaKhamBenhLamSangTienSuGiaDinh.setEditable(canChinhSua);
        txtKhamBenhLamSangMach.setEditable(canChinhSua);
        txtKhamBenhLamSangNhietDo.setEditable(canChinhSua);
        txtKhamBenhLamSangHuyetApTamThu.setEditable(canChinhSua);
        txtKhamBenhLamSangHuyetApTamTruong.setEditable(canChinhSua);
        txtKhamBenhLamSangSpo2.setEditable(canChinhSua);
        txtKhamBenhLamSangNhipTho.setEditable(canChinhSua);
        txtKhamBenhLamSangCanNang.setEditable(canChinhSua);
        txtKhamBenhLamSangChieuCao.setEditable(canChinhSua);
        txaKhamBenhLamSangKhamBenh.setEditable(canChinhSua);
        txaKhamBenhLamSangKhamBoPhan.setEditable(canChinhSua);
        cmpKhamBenhLamSangChanDoanBanDau.setEnabled(canChinhSua);
        btnKhamBenhLamSangMauKhamBenh.setEnabled(canChinhSua);

        if (docDuyNhatDaKhoa) {
            btnKhamBenhLamSangLuu.setText("Lưu (Ctrl+S)");
            btnKhamBenhLamSangLuu.setForeground(new Color(25, 30, 40));
            btnKhamBenhLamSangLuu.setEnabled(false);
        } else if (daLuuCheDoXem) {
            btnKhamBenhLamSangLuu.setText("Sửa (Ctrl+E)");
            btnKhamBenhLamSangLuu.setForeground(new Color(20, 95, 180));
            btnKhamBenhLamSangLuu.setEnabled(true);
        } else {
            btnKhamBenhLamSangLuu.setText("Lưu (Ctrl+S)");
            btnKhamBenhLamSangLuu.setForeground(new Color(25, 30, 40));
            btnKhamBenhLamSangLuu.setEnabled(true);
        }
    }

    // Xử lý lưu
    private void saveKhamBenhLamSang() {
        if (lichSuDocDuyNhat) return;
        PhanQuyenNguCanh auth = KhamBenhPhienNguCanh.current();
        if (cacDichVuThanhVien == null || hienTaiMaLuotKham <= 0 || auth == null) {
            JOptionPane.showMessageDialog(this, "Chưa chọn lượt khám hoặc phiên bác sĩ hợp lệ.",
                    "Không thể lưu khám bệnh", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (docDuyNhatDaKhoa) {
            JOptionPane.showMessageDialog(this,
                    "Bệnh án đã hoàn thành/khóa. Vui lòng chuột phải lượt khám chọn \"Mở Lại Bệnh Án\" trước khi sửa.",
                    "Bệnh án đã khóa", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        Integer mach = parseIntPositive(txtKhamBenhLamSangMach.getText());
        BigDecimal nhietDo = parseDecimalPositive(txtKhamBenhLamSangNhietDo.getText());
        Integer haThu = parseIntPositive(txtKhamBenhLamSangHuyetApTamThu.getText());
        Integer haTruong = parseIntPositive(txtKhamBenhLamSangHuyetApTamTruong.getText());
        Integer nhipTho = parseIntPositive(txtKhamBenhLamSangNhipTho.getText());
        BigDecimal canNang = parseDecimalPositive(txtKhamBenhLamSangCanNang.getText());
        BigDecimal chieuCao = parseDecimalPositive(txtKhamBenhLamSangChieuCao.getText());
        BigDecimal spo2 = parseDecimalPositive(txtKhamBenhLamSangSpo2.getText());
        boolean coSinhHieu = mach != null || nhietDo != null || haThu != null || haTruong != null
                || nhipTho != null || canNang != null || chieuCao != null || spo2 != null;

        String benhLy = mergeDiseaseProgress();
        String tienSuBanThan = mergePersonalHistory();
        String tienSuGiaDinh = txaKhamBenhLamSangTienSuGiaDinh.getText().trim();
        String khamToanThan = txaKhamBenhLamSangKhamBenh.getText().trim();
        String khamBoPhan = txaKhamBenhLamSangKhamBoPhan.getText().trim();
        String vanBanChanDoan = Objects.toString(cmpKhamBenhLamSangChanDoanBanDau.getEditor().getItem(), "").trim();

        btnKhamBenhLamSangLuu.setEnabled(false);
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                try {
                    var batDau = new StartKhamCommand(hienTaiMaLuotKham, hienTaiMaBacSi, auth);
                    var sinhHieuCacDauHieu = coSinhHieu ? new RecordSinhHieuDauHieuCommand(
                            hienTaiMaLuotKham, mach, nhietDo, haThu, haTruong, nhipTho, canNang, chieuCao, spo2, auth) : null;
                    var lamSangBanGhi = new UpdateEMRLamSangRecordCommand(hienTaiMaLuotKham, hienTaiMaBacSi,
                            benhLy, tienSuBanThan, tienSuGiaDinh, khamToanThan, khamBoPhan, null, null, null, auth);
                    boolean themChanDoan = !vanBanChanDoan.isEmpty() && !vanBanChanDoan.equalsIgnoreCase(vanBanDaTaiChinhChanDoan)
                            && cacDichVuThanhVien.addDiagnosis() != null;
                    var thatBai = LuuKhamLamSangHandler.save(cacDichVuThanhVien.startExam(), cacDichVuThanhVien.recordVitalSigns(),
                            cacDichVuThanhVien.updateEmrClinicalRecord(), cacDichVuThanhVien.addDiagnosis(), batDau, sinhHieuCacDauHieu, lamSangBanGhi,
                            themChanDoan ? () -> new AddChanDoanCommand(hienTaiMaLuotKham, hienTaiMaBacSi, resolveIcdId(vanBanChanDoan),
                                    vanBanChanDoan, true, "SO_BO", auth) : null);
                    if (thatBai == null && themChanDoan) vanBanDaTaiChinhChanDoan = vanBanChanDoan;
                    return thatBai;
                } catch (Exception ex) {
                    return "Lỗi khi lưu thông tin khám bệnh: " + ex.getMessage();
                }
            }

            @Override protected void done() {
                btnKhamBenhLamSangLuu.setEnabled(!docDuyNhatDaKhoa);
                try {
                    String err = get();
                    if (err != null) {
                        JOptionPane.showMessageDialog(KhamBenhLamSangThe.this, err,
                                "Không thể lưu khám bệnh", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    setEditMode(false);
                    if (batDaLuuHamGoiLai != null) batDaLuuHamGoiLai.run();
                    JOptionPane.showMessageDialog(KhamBenhLamSangThe.this,
                            "Đã lưu thông tin khám bệnh vào CSDL thành công.",
                            "Lưu Khám Bệnh", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Gộp disease tiến trình
    private String mergeDiseaseProgress() {
        String lyDo = txtKhamBenhLamSangLyDoKham.getText().trim();
        String quaTrinh = txaKhamBenhLamSangQuaTrinhBenhLy.getText().trim();
        String trieuChung = txaKhamBenhLamSangTrieuChung.getText().trim();
        StringBuilder sb = new StringBuilder();
        if (!quaTrinh.isEmpty()) sb.append(quaTrinh);
        else if (!lyDo.isEmpty()) sb.append(lyDo);
        if (!trieuChung.isEmpty() && !sb.toString().contains(trieuChung)) {
            if (!sb.isEmpty()) sb.append("\nTriệu chứng: ");
            sb.append(trieuChung);
        }
        return sb.toString().trim();
    }

    // Gộp personal lịch sử
    private String mergePersonalHistory() {
        String coSo = txaKhamBenhLamSangTienSuBanThan.getText().trim();
        if (chkKhamBenhLamSangDiUng.isSelected()) {
            String diUng = txaKhamBenhLamSangTienSuDiUng.getText().trim();
            String ghiChu = "Dị ứng" + (diUng.isEmpty() ? "" : ": " + diUng);
            if (!coSo.contains(ghiChu)) {
                return coSo.isEmpty() ? ghiChu : coSo + "\n" + ghiChu;
            }
        }
        return coSo;
    }

    // Xác định mã bệnh ICD mã định danh
    private Integer resolveIcdId(String text) {
        if (text == null || text.isBlank() || danhMucIcd == null) return null;
        String tienTo = text.contains(" - ") ? text.substring(0, text.indexOf(" - ")).trim() : text.trim();
        for (ICD icd : danhMucIcd) {
            if (tienTo.equalsIgnoreCase(icd.getMaICD())) {
                return icd.getId();
            }
        }
        return null;
    }

    // Cập nhật chỉ số BMI
    private void updateBmi() {
        BigDecimal kg = parseDecimalPositive(txtKhamBenhLamSangCanNang.getText());
        BigDecimal cm = parseDecimalPositive(txtKhamBenhLamSangChieuCao.getText());
        if (kg != null && cm != null && cm.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal m = cm.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            BigDecimal bmi = kg.divide(m.multiply(m), 2, RoundingMode.HALF_UP);
            txtKhamBenhLamSangBmi.setText(bmi.toPlainString());
        } else {
            txtKhamBenhLamSangBmi.setText("");
        }
    }

    // Chèn nhanh triệu chứng
    private void insertQuickSymptom() {
        String[] cacMau = {"Sốt, ho khan", "Đau họng, nuốt vướng", "Ho có đờm, sổ mũi", "Đau đầu, chóng mặt", "Đau thượng vị, buồn nôn"};
        String daChon = (String) JOptionPane.showInputDialog(this, "Chọn triệu chứng mẫu:", "Triệu chứng",
                JOptionPane.PLAIN_MESSAGE, null, cacMau, cacMau[0]);
        if (daChon != null) {
            String hienTai = txaKhamBenhLamSangTrieuChung.getText().trim();
            txaKhamBenhLamSangTrieuChung.setText(hienTai.isEmpty() ? daChon : hienTai + "; " + daChon);
        }
    }

    // Thêm phụ chẩn đoán hộp thoại
    private void addSecondaryDiagnosisDialog() {
        if (danhMucIcd == null || danhMucIcd.isEmpty()) return;
        String[] tuyChon = danhMucIcd.stream().map(i -> i.getMaICD() + " - " + i.getTenBenh()).toArray(String[]::new);
        String daChon = (String) JOptionPane.showInputDialog(this, "Chọn bệnh kèm theo:", "Bệnh Kèm Theo",
                JOptionPane.PLAIN_MESSAGE, null, tuyChon, tuyChon[0]);
        if (daChon != null && !moHinhPhu.contains(daChon)) {
            moHinhPhu.addElement(daChon);
        }
    }

    // Hiển thị lâm sàng mẫu kết quả menu
    private void openKhamBenhLamSangMenuMauKham() {
        JPopupMenu pumKhamBenhLamSangTrinhDon = new JPopupMenu();
        JMenuItem mniKhamBenhLamSangMauKhamHoHapTren = new JMenuItem("Mẫu khám hô hấp trên");
        mniKhamBenhLamSangMauKhamHoHapTren.addActionListener(e -> {
            txtKhamBenhLamSangLyDoKham.setText("Ho, đau rát họng");
            txaKhamBenhLamSangQuaTrinhBenhLy.setText("Bệnh khởi phát 2 ngày nay với triệu chứng ho khan, rát họng, không sốt cao.");
            txaKhamBenhLamSangKhamBenh.setText("Tỉnh, tiếp xúc tốt, da niêm hồng, không phù, không xuất huyết dưới da.");
            txaKhamBenhLamSangKhamBoPhan.setText("Họng xung huyết nhẹ, phổi thông khí đều hai bên, chưa nghe rale.");
        });
        JMenuItem mniKhamBenhLamSangMauKhamTieuHoa = new JMenuItem("Mẫu khám tiêu hóa");
        mniKhamBenhLamSangMauKhamTieuHoa.addActionListener(e -> {
            txtKhamBenhLamSangLyDoKham.setText("Đau bụng vùng thượng vị");
            txaKhamBenhLamSangQuaTrinhBenhLy.setText("Đau âm ỉ thượng vị sau ăn, kèm ợ hơi, không nôn.");
            txaKhamBenhLamSangKhamBenh.setText("Tỉnh, tiếp xúc tốt, sinh hiệu ổn định.");
            txaKhamBenhLamSangKhamBoPhan.setText("Bụng mềm, ấn tức nhẹ thượng vị, gan lách không to.");
        });
        pumKhamBenhLamSangTrinhDon.add(mniKhamBenhLamSangMauKhamHoHapTren);
        pumKhamBenhLamSangTrinhDon.add(mniKhamBenhLamSangMauKhamTieuHoa);
        pumKhamBenhLamSangTrinhDon.show(btnKhamBenhLamSangMauKhamBenh, 0, -pumKhamBenhLamSangTrinhDon.getPreferredSize().height);
    }

    // Tải nearest khám bệnh lịch sử
    private void loadKhamBenhLamSangLichSuKhamGanNhat() {
        if (cacDichVuThanhVien == null || cacDichVuThanhVien.examQueue() == null || hienTaiMaLuotKham <= 0) return;
        loadKhamBenhLamSangChanDoanTheoLuotKham();
    }

    // Phân tích int dương
    private static Integer parseIntPositive(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            double v = Double.parseDouble(s.trim().replace(',', '.'));
            return v > 0 ? (int) Math.round(v) : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    // Phân tích decimal dương
    private static BigDecimal parseDecimalPositive(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            BigDecimal v = new BigDecimal(s.trim().replace(',', '.'));
            return v.compareTo(BigDecimal.ZERO) > 0 ? v : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    // Thêm labeled dòng
    private static void addLabeledRow(JPanel pnlKhamBenhLamSangKhung, GridBagConstraints gbc, int row, String label, Component field) {
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.0; gbc.weighty = 0.0; gbc.fill = GridBagConstraints.HORIZONTAL;
        JLabel lblKhamBenhLamSangThongTin2 = new JLabel(label);
        lblKhamBenhLamSangThongTin2.setFont(UngDungPhongChu.THAN);
        lblKhamBenhLamSangThongTin2.setPreferredSize(new Dimension(128, 22));
        pnlKhamBenhLamSangKhung.add(lblKhamBenhLamSangThongTin2, gbc);

        gbc.gridx = 1; gbc.gridy = row; gbc.weightx = 1.0;
        pnlKhamBenhLamSangKhung.add(field, gbc);
    }

    // Tạo nội dung chữ ô nhập
    private static JTextField createTextField() {
        JTextField txtKhamBenhLamSangTf2 = new JTextField();
        txtKhamBenhLamSangTf2.setFont(UngDungPhongChu.THAN);
        txtKhamBenhLamSangTf2.setPreferredSize(new Dimension(240, 24));
        txtKhamBenhLamSangTf2.setBorder(new CompoundBorder(new LineBorder(new Color(195, 202, 212), 1), new EmptyBorder(2, 6, 2, 6)));
        return txtKhamBenhLamSangTf2;
    }

    // Tạo nội dung chữ area
    private static JTextArea createTextArea(int rows) {
        JTextArea txaKhamBenhLamSangTa = new JTextArea(rows, 20);
        txaKhamBenhLamSangTa.setFont(UngDungPhongChu.THAN);
        txaKhamBenhLamSangTa.setLineWrap(true);
        txaKhamBenhLamSangTa.setWrapStyleWord(true);
        txaKhamBenhLamSangTa.setBorder(new EmptyBorder(3, 6, 3, 6));
        return txaKhamBenhLamSangTa;
    }

    // Bọc giao diện area
    private static JScrollPane wrapArea(JTextArea txaKhamBenhLamSangTa2, int height) {
        JScrollPane scrKhamBenhLamSangVungCuon = new JScrollPane(txaKhamBenhLamSangTa2);
        scrKhamBenhLamSangVungCuon.setBorder(new LineBorder(new Color(195, 202, 212), 1));
        scrKhamBenhLamSangVungCuon.setPreferredSize(new Dimension(240, height));
        return scrKhamBenhLamSangVungCuon;
    }

    // Tạo sinh hiệu nhãn
    private static JLabel createVitalLabel(String text) {
        JLabel lblKhamBenhLamSangThongTin = new JLabel(text);
        lblKhamBenhLamSangThongTin.setFont(UngDungPhongChu.THAN);
        return lblKhamBenhLamSangThongTin;
    }

    // Tạo sinh hiệu ô nhập
    private static JTextField createVitalField(String initial) {
        JTextField txtKhamBenhLamSangTf = new JTextField(initial);
        txtKhamBenhLamSangTf.setFont(UngDungPhongChu.THAN);
        txtKhamBenhLamSangTf.setHorizontalAlignment(SwingConstants.RIGHT);
        txtKhamBenhLamSangTf.setPreferredSize(new Dimension(56, 22));
        txtKhamBenhLamSangTf.setBorder(new CompoundBorder(new LineBorder(new Color(195, 202, 212), 1), new EmptyBorder(1, 4, 1, 4)));
        return txtKhamBenhLamSangTf;
    }

    // Tạo side biểu tượng nút bấm
    private static JButton createSideIconButton(String tooltip) {
        JButton btnKhamBenhLamSangThaoTac = new JButton("✎");
        btnKhamBenhLamSangThaoTac.setFont(UngDungPhongChu.THAN_DAM);
        btnKhamBenhLamSangThaoTac.setToolTipText(tooltip);
        btnKhamBenhLamSangThaoTac.setPreferredSize(new Dimension(34, 42));
        btnKhamBenhLamSangThaoTac.setBackground(new Color(246, 248, 252));
        btnKhamBenhLamSangThaoTac.setFocusPainted(false);
        btnKhamBenhLamSangThaoTac.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        return btnKhamBenhLamSangThaoTac;
    }

    // Tạo phần chân nút bấm
    private static JButton createFooterButton(String text, Color fg) {
        JButton btnKhamBenhLamSangThaoTac2 = new JButton(text);
        btnKhamBenhLamSangThaoTac2.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhLamSangThaoTac2.setForeground(fg);
        btnKhamBenhLamSangThaoTac2.setBackground(Color.WHITE);
        btnKhamBenhLamSangThaoTac2.setFocusPainted(false);
        btnKhamBenhLamSangThaoTac2.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhLamSangThaoTac2.setBorder(new CompoundBorder(new LineBorder(new Color(185, 195, 210), 1), new EmptyBorder(4, 10, 4, 10)));
        return btnKhamBenhLamSangThaoTac2;
    }
}

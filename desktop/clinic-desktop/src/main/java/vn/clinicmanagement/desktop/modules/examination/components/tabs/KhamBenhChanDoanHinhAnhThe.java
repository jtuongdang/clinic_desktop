package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.ClinicalOrderData;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.dto.DichVuYeuCauDTO;
import vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauCommand;
import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamQuery;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.paraclinical.support.AnhKetQuaCdhaHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhCanLamSangInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhCanLamSangXemTruocKhung;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.util.function.Consumer;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntConsumer;

/**
 * Tab "Chuyên Khoa" trong phân hệ Khám Bệnh.
 * Hiển thị danh sách dịch vụ kỹ thuật / thủ thuật / phẫu thuật chuyên khoa (`DICH_VU_KY_THUAT`, `CHUYEN_KHOA`, ...),
 * thông tin phiếu chỉ định (`CK-...`), trạng thái thực hiện, in phiếu chỉ định (F2) và hủy chỉ phiếu.
 */
public class KhamBenhChanDoanHinhAnhThe extends JPanel {
    private final LichSuThaoTacBaoVe lichSuBoBaoVe = new LichSuThaoTacBaoVe();

    public void setHistoryReadOnly(boolean value) { lichSuBoBaoVe.setReadOnly(value); }


    private static final DateTimeFormatter NGAY_GIO_DINH_DANG = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final KhamBenhCompositionRoot.Services cacDichVuThanhVien;
    private final boolean chanDoanHinhAnh;
    private final Runnable moChiDinh;
    private JButton btnKhamBenhChanDoanHinhAnhTaoPhieu;
    private SwingWorker<List<DichVuYeuCauDTO>, Void> taiTacVuNen;
    private PhanQuyenNguCanh daTaiCho;
    private int hienTaiMaLuotKham = 0;
    private AdminPatientItem hienTaiBenhNhan;
    private IntConsumer batChiDinhSoLuongDaDoi;
    private Runnable batCacChiDinhDaDoiHamGoiLai;

    private final List<DichVuYeuCauDTO> daTaiCacChiDinh = new ArrayList<>();
    private List<DichVuYeuCauDTO> daHienThiCacChiDinh = List.of();
    private final List<Integer> bangDongChiDinhCacMa = new ArrayList<>();

    private JLabel lblKhamBenhChanDoanHinhAnhMaPhieu;
    private JLabel lblKhamBenhChanDoanHinhAnhNgayYLenh;
    private JLabel lblKhamBenhChanDoanHinhAnhNgayChiDinh;
    private JLabel lblKhamBenhChanDoanHinhAnhNguoiChiDinh;
    private JLabel lblKhamBenhChanDoanHinhAnhNoiChiDinh;
    private JLabel lblKhamBenhChanDoanHinhAnhChanDoan;

    private JTable tblKhamBenhChanDoanHinhAnh;
    private DefaultTableModel moHinhBang;
    private JPanel pnlKhamBenhChanDoanHinhAnhPhieuDanhSach;
    private JButton btnKhamBenhChanDoanHinhAnhXemAnh;
    private JButton btnKhamBenhChanDoanHinhAnhInPhieu;
    private JButton btnKhamBenhChanDoanHinhAnhHuyPhieu;

    // Khung Kết Quả & Hình Ảnh CĐHA ở nửa dưới tab
    private int dangChonChiDinhId = 0;
    private String dangChonTenDichVu = "";
    private JLabel lblKetQuaTieuDe;
    private JLabel lblKetQuaNguoiThucHien;
    private JTextArea txtKetQuaMoTa;
    private JLabel lblKetQuaKetLuan;
    private JPanel pnlAnhThuNho;
    private JLabel lblAnhDem;
    private SwingWorker<?, ?> taiChiTietKetQuaWorker;
    private SwingWorker<?, ?> taiAnhThuNho;

    public KhamBenhChanDoanHinhAnhThe(KhamBenhCompositionRoot.Services services) {
        this(services, false, null);
    }

    public KhamBenhChanDoanHinhAnhThe(KhamBenhCompositionRoot.Services services, Runnable openImagingOrder) {
        this(services, true, java.util.Objects.requireNonNull(openImagingOrder));
    }

    private KhamBenhChanDoanHinhAnhThe(KhamBenhCompositionRoot.Services services, boolean imaging, Runnable openOrder) {
        this.cacDichVuThanhVien = services;
        this.chanDoanHinhAnh = imaging;
        this.moChiDinh = openOrder;
        initUI();
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0
                    && isShowing() && taiChiTietKetQuaWorker == null && dangChonChiDinhId > 0) {
                loadResultAndImagesForOrder(dangChonChiDinhId, dangChonTenDichVu);
            }
        });
    }

    // Chỉ định nhãn
    private String orderLabel() {
        return chanDoanHinhAnh ? "CĐHA" : "chuyên khoa / PTTT";
    }

    // Khởi tạo bố cục các thành phần giao diện
    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        JPanel pnlKhamBenhChanDoanHinhAnhVungLamViecGiua = new JPanel(new BorderLayout(0, 0));
        pnlKhamBenhChanDoanHinhAnhVungLamViecGiua.setBackground(Color.WHITE);
        pnlKhamBenhChanDoanHinhAnhVungLamViecGiua.add(buildHeaderInfoPanel(), BorderLayout.NORTH);

        if (chanDoanHinhAnh) {
            JSplitPane splDoc = new JSplitPane(JSplitPane.VERTICAL_SPLIT, buildTableSection(), buildResultAndImagesPanel());
            splDoc.setResizeWeight(0.38);
            splDoc.setDividerSize(5);
            splDoc.setBorder(BorderFactory.createEmptyBorder());
            splDoc.setContinuousLayout(true);
            pnlKhamBenhChanDoanHinhAnhVungLamViecGiua.add(splDoc, BorderLayout.CENTER);
        } else {
            pnlKhamBenhChanDoanHinhAnhVungLamViecGiua.add(buildTableSection(), BorderLayout.CENTER);
        }

        pnlKhamBenhChanDoanHinhAnhVungLamViecGiua.add(buildFooterBar(), BorderLayout.SOUTH);

        add(pnlKhamBenhChanDoanHinhAnhVungLamViecGiua, BorderLayout.CENTER);
        add(buildTicketSelectorPanel(), BorderLayout.EAST);

        int che = GraphicsEnvironment.isHeadless()
                ? java.awt.event.InputEvent.CTRL_DOWN_MASK
                : Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "printSpecialtyOrder");
        getActionMap().put("printSpecialtyOrder", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { printKhamBenhChanDoanHinhAnhChiDinhDaChon(); }
        });
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_P, che), "printSpecialtyOrderCtrl");
        getActionMap().put("printSpecialtyOrderCtrl", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { printKhamBenhChanDoanHinhAnhChiDinhDaChon(); }
        });

        renderEmptyState();
    }

    // Dựng phần đầu thông tin khung
    private JPanel buildHeaderInfoPanel() {
        JPanel pnlKhamBenhChanDoanHinhAnhNoiDung = new JPanel(new GridBagLayout());
        pnlKhamBenhChanDoanHinhAnhNoiDung.setBackground(Color.WHITE);
        pnlKhamBenhChanDoanHinhAnhNoiDung.setBorder(new EmptyBorder(6, 10, 6, 10));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(2, 4, 2, 12);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        lblKhamBenhChanDoanHinhAnhMaPhieu = createBlueLabel("");
        lblKhamBenhChanDoanHinhAnhNgayYLenh = createBlueLabel("");
        lblKhamBenhChanDoanHinhAnhNgayChiDinh = createBlueLabel("");
        lblKhamBenhChanDoanHinhAnhNguoiChiDinh = createBlueLabel("");
        lblKhamBenhChanDoanHinhAnhNoiChiDinh = createBlueLabel("");
        lblKhamBenhChanDoanHinhAnhChanDoan = createBlueLabel("");

        // Row 0
        gbc.gridy = 0;
        gbc.gridx = 0; gbc.weightx = 0; pnlKhamBenhChanDoanHinhAnhNoiDung.add(createFieldLabel("Mã phiếu:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.28; pnlKhamBenhChanDoanHinhAnhNoiDung.add(wrapUnderlined(lblKhamBenhChanDoanHinhAnhMaPhieu), gbc);
        gbc.gridx = 2; gbc.weightx = 0; pnlKhamBenhChanDoanHinhAnhNoiDung.add(createFieldLabel("Ngày y lệnh:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.32; pnlKhamBenhChanDoanHinhAnhNoiDung.add(wrapUnderlined(lblKhamBenhChanDoanHinhAnhNgayYLenh), gbc);
        gbc.gridx = 4; gbc.weightx = 0; pnlKhamBenhChanDoanHinhAnhNoiDung.add(createFieldLabel("Ngày chỉ định:"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.40; pnlKhamBenhChanDoanHinhAnhNoiDung.add(wrapUnderlined(lblKhamBenhChanDoanHinhAnhNgayChiDinh), gbc);

        // Row 1
        gbc.gridy = 1;
        gbc.gridx = 0; gbc.weightx = 0; pnlKhamBenhChanDoanHinhAnhNoiDung.add(createFieldLabel("Người chỉ định:"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.28; pnlKhamBenhChanDoanHinhAnhNoiDung.add(wrapUnderlined(lblKhamBenhChanDoanHinhAnhNguoiChiDinh), gbc);
        gbc.gridx = 2; gbc.weightx = 0; pnlKhamBenhChanDoanHinhAnhNoiDung.add(createFieldLabel("Nơi chỉ định:"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.72; gbc.gridwidth = 3; pnlKhamBenhChanDoanHinhAnhNoiDung.add(wrapUnderlined(lblKhamBenhChanDoanHinhAnhNoiChiDinh), gbc);
        gbc.gridwidth = 1;

        // Row 2
        gbc.gridy = 2;
        gbc.gridx = 0; gbc.weightx = 0; pnlKhamBenhChanDoanHinhAnhNoiDung.add(createFieldLabel("Chẩn đoán:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0; gbc.gridwidth = 5; pnlKhamBenhChanDoanHinhAnhNoiDung.add(wrapUnderlined(lblKhamBenhChanDoanHinhAnhChanDoan), gbc);

        return pnlKhamBenhChanDoanHinhAnhNoiDung;
    }

    // Dựng bảng mục
    private JScrollPane buildTableSection() {
        String[] cols = {"Tên Dịch Vụ", "SL", "PTTT", "Loại PTTT", "Ghi Chú (Chỉ Định)", "Bắt Đầu", "Kết Thúc"};
        moHinhBang = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblKhamBenhChanDoanHinhAnh = new JTable(moHinhBang);
        tblKhamBenhChanDoanHinhAnh.setRowHeight(24);
        tblKhamBenhChanDoanHinhAnh.setFont(UngDungPhongChu.THAN);
        tblKhamBenhChanDoanHinhAnh.setGridColor(new Color(228, 233, 240));
        tblKhamBenhChanDoanHinhAnh.setSelectionBackground(new Color(210, 228, 248));
        tblKhamBenhChanDoanHinhAnh.setSelectionForeground(new Color(20, 25, 35));
        tblKhamBenhChanDoanHinhAnh.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblKhamBenhChanDoanHinhAnh.getTableHeader().setBackground(new Color(242, 245, 250));
        tblKhamBenhChanDoanHinhAnh.getTableHeader().setReorderingAllowed(false);

        int[] cacDoRong = {270, 38, 85, 110, 140, 115, 115};
        for (int i = 0; i < cacDoRong.length; i++) {
            tblKhamBenhChanDoanHinhAnh.getColumnModel().getColumn(i).setPreferredWidth(cacDoRong[i]);
        }

        tblKhamBenhChanDoanHinhAnh.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tblKhamBenhChanDoanHinhAnhDanhSach, Object value,
                                                                   boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel lblKhamBenhChanDoanHinhAnhThongTin2 = (JLabel) super.getTableCellRendererComponent(tblKhamBenhChanDoanHinhAnhDanhSach, value, isSelected, hasFocus, row, col);
                String dauTienO = String.valueOf(tblKhamBenhChanDoanHinhAnhDanhSach.getValueAt(row, 0));
                if (dauTienO.startsWith("GROUP:")) {
                    lblKhamBenhChanDoanHinhAnhThongTin2.setFont(UngDungPhongChu.NHO_DAM);
                    lblKhamBenhChanDoanHinhAnhThongTin2.setForeground(new Color(25, 85, 175));
                    lblKhamBenhChanDoanHinhAnhThongTin2.setBackground(new Color(244, 247, 252));
                    lblKhamBenhChanDoanHinhAnhThongTin2.setIcon(null);
                    lblKhamBenhChanDoanHinhAnhThongTin2.setText(col == 0 ? dauTienO.substring(6) : "");
                    lblKhamBenhChanDoanHinhAnhThongTin2.setHorizontalAlignment(SwingConstants.LEFT);
                    return lblKhamBenhChanDoanHinhAnhThongTin2;
                }
                lblKhamBenhChanDoanHinhAnhThongTin2.setFont(UngDungPhongChu.THAN);
                lblKhamBenhChanDoanHinhAnhThongTin2.setForeground(new Color(25, 30, 40));
                lblKhamBenhChanDoanHinhAnhThongTin2.setBackground(isSelected ? tblKhamBenhChanDoanHinhAnhDanhSach.getSelectionBackground() : Color.WHITE);
                lblKhamBenhChanDoanHinhAnhThongTin2.setHorizontalAlignment(col == 1 ? SwingConstants.CENTER : SwingConstants.LEFT);
                if (col == 0 && value != null && !value.toString().isBlank()) {
                    int maChiDinh = row < bangDongChiDinhCacMa.size() ? bangDongChiDinhCacMa.get(row) : 0;
                    String trangThai = findStatusByOrderId(maChiDinh);
                    lblKhamBenhChanDoanHinhAnhThongTin2.setIcon(new StatusDotIcon(trangThai));
                    lblKhamBenhChanDoanHinhAnhThongTin2.setIconTextGap(6);
                } else {
                    lblKhamBenhChanDoanHinhAnhThongTin2.setIcon(null);
                }
                return lblKhamBenhChanDoanHinhAnhThongTin2;
            }
        });

        tblKhamBenhChanDoanHinhAnh.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || !chanDoanHinhAnh) return;
            int row = tblKhamBenhChanDoanHinhAnh.getSelectedRow();
            if (row >= 0 && row < bangDongChiDinhCacMa.size()) {
                int orderId = bangDongChiDinhCacMa.get(row);
                if (orderId > 0) {
                    String svcName = String.valueOf(tblKhamBenhChanDoanHinhAnh.getValueAt(row, 0));
                    loadResultAndImagesForOrder(orderId, svcName);
                }
            }
        });

        JScrollPane scrKhamBenhChanDoanHinhAnhVungCuon = new JScrollPane(tblKhamBenhChanDoanHinhAnh);
        scrKhamBenhChanDoanHinhAnhVungCuon.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, new Color(205, 214, 226)));
        scrKhamBenhChanDoanHinhAnhVungCuon.getViewport().setBackground(Color.WHITE);
        return scrKhamBenhChanDoanHinhAnhVungCuon;
    }

    /** Khung nửa dưới tab CĐHA: Cột trái hiển thị Mô tả & Kết luận, Cột phải hiển thị Hình ảnh kết quả (nhấp đúp phóng to). */
    private JPanel buildResultAndImagesPanel() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);
        root.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(180, 195, 215)));

        // Cột trái: Kết quả & Kết luận
        JPanel left = new JPanel(new BorderLayout(0, 6));
        left.setBackground(Color.WHITE);
        left.setBorder(new EmptyBorder(8, 10, 8, 8));

        JPanel leftHead = new JPanel(new BorderLayout(6, 2));
        leftHead.setOpaque(false);
        lblKetQuaTieuDe = new JLabel("Kết quả & Kết luận CĐHA");
        lblKetQuaTieuDe.setFont(UngDungPhongChu.NHO_DAM);
        lblKetQuaTieuDe.setForeground(Color.BLACK);
        lblKetQuaNguoiThucHien = new JLabel(" ");
        lblKetQuaNguoiThucHien.setFont(UngDungPhongChu.THAN);
        lblKetQuaNguoiThucHien.setForeground(Color.BLACK);
        leftHead.add(lblKetQuaTieuDe, BorderLayout.NORTH);
        leftHead.add(lblKetQuaNguoiThucHien, BorderLayout.SOUTH);
        left.add(leftHead, BorderLayout.NORTH);

        txtKetQuaMoTa = new JTextArea();
        txtKetQuaMoTa.setEditable(false);
        txtKetQuaMoTa.setLineWrap(true);
        txtKetQuaMoTa.setWrapStyleWord(true);
        txtKetQuaMoTa.setFont(UngDungPhongChu.THAN);
        txtKetQuaMoTa.setForeground(Color.BLACK);
        txtKetQuaMoTa.setBackground(Color.WHITE);
        txtKetQuaMoTa.setBorder(new EmptyBorder(6, 8, 6, 8));
        JScrollPane scrMoTa = new JScrollPane(txtKetQuaMoTa);
        scrMoTa.setBorder(new LineBorder(new Color(205, 214, 226), 1));
        left.add(scrMoTa, BorderLayout.CENTER);

        JPanel klBar = new JPanel(new BorderLayout(6, 0));
        klBar.setBackground(new Color(248, 249, 252));
        klBar.setBorder(new CompoundBorder(new LineBorder(new Color(205, 214, 226), 1), new EmptyBorder(5, 8, 5, 8)));
        JLabel klTitle = new JLabel("Kết luận:");
        klTitle.setFont(UngDungPhongChu.THAN);
        klTitle.setForeground(Color.BLACK);
        lblKetQuaKetLuan = new JLabel("Chưa có kết luận");
        lblKetQuaKetLuan.setFont(UngDungPhongChu.THAN_DAM);
        lblKetQuaKetLuan.setForeground(Color.BLACK);
        klBar.add(klTitle, BorderLayout.WEST);
        klBar.add(lblKetQuaKetLuan, BorderLayout.CENTER);
        left.add(klBar, BorderLayout.SOUTH);

        // Cột phải: Hình ảnh kết quả
        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.setBackground(Color.WHITE);
        right.setBorder(new EmptyBorder(8, 8, 8, 10));

        JPanel rightHead = new JPanel(new BorderLayout(6, 0));
        rightHead.setOpaque(false);
        lblAnhDem = new JLabel("Hình ảnh kết quả (0)");
        lblAnhDem.setFont(UngDungPhongChu.NHO_DAM);
        lblAnhDem.setForeground(Color.BLACK);
        JButton btnManageImg = new JButton("Xem / Quản lý ảnh");
        btnManageImg.setFont(UngDungPhongChu.NHO_DAM);
        btnManageImg.setForeground(Color.BLACK);
        btnManageImg.setBackground(Color.WHITE);
        btnManageImg.setBorder(new CompoundBorder(new LineBorder(new Color(185, 195, 210), 1), new EmptyBorder(3, 10, 3, 10)));
        btnManageImg.setFocusPainted(false);
        btnManageImg.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnManageImg.addActionListener(e -> openImageDialogForSelected());
        rightHead.add(lblAnhDem, BorderLayout.WEST);
        rightHead.add(btnManageImg, BorderLayout.EAST);
        right.add(rightHead, BorderLayout.NORTH);

        pnlAnhThuNho = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        pnlAnhThuNho.setBackground(Color.WHITE);
        JScrollPane scrAnh = new JScrollPane(pnlAnhThuNho);
        scrAnh.setBorder(new LineBorder(new Color(205, 214, 226), 1));
        scrAnh.getViewport().setBackground(Color.WHITE);
        right.add(scrAnh, BorderLayout.CENTER);

        JSplitPane splNgang = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        splNgang.setResizeWeight(0.52);
        splNgang.setDividerSize(5);
        splNgang.setBorder(BorderFactory.createEmptyBorder());
        splNgang.setContinuousLayout(true);
        root.add(splNgang, BorderLayout.CENTER);
        return root;
    }

    private void openImageDialogForSelected() {
        if (dangChonChiDinhId <= 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn 1 dịch vụ CĐHA trong bảng trước.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String bn = hienTaiBenhNhan != null && hienTaiBenhNhan.tenThanhVien != null ? hienTaiBenhNhan.tenThanhVien : "";
        AnhKetQuaCdhaHopThoai.moTheoChiDinh(this, dangChonChiDinhId, (bn.isBlank() ? "" : bn + " · ") + dangChonTenDichVu);
        // Sau khi đóng hộp thoại -> tải lại ngay ảnh mới đính kèm
        loadResultAndImagesForOrder(dangChonChiDinhId, dangChonTenDichVu);
    }

    private void clearResultAndImagesPanel() {
        if (taiChiTietKetQuaWorker != null) taiChiTietKetQuaWorker.cancel(true);
        taiChiTietKetQuaWorker = null;
        if (taiAnhThuNho != null) taiAnhThuNho.cancel(true);
        taiAnhThuNho = null;
        dangChonChiDinhId = 0;
        dangChonTenDichVu = "";
        if (lblKetQuaTieuDe != null) lblKetQuaTieuDe.setText("Kết quả & Kết luận CĐHA");
        if (lblKetQuaNguoiThucHien != null) lblKetQuaNguoiThucHien.setText("Chọn một dịch vụ CĐHA ở bảng trên để xem kết quả và hình ảnh.");
        if (txtKetQuaMoTa != null) txtKetQuaMoTa.setText("");
        if (lblKetQuaKetLuan != null) lblKetQuaKetLuan.setText("—");
        if (lblAnhDem != null) lblAnhDem.setText("Hình ảnh kết quả (0)");
        if (pnlAnhThuNho != null) {
            pnlAnhThuNho.removeAll();
            pnlAnhThuNho.revalidate();
            pnlAnhThuNho.repaint();
        }
    }

    private void loadResultAndImagesForOrder(int orderId, String serviceName) {
        if (!chanDoanHinhAnh || orderId <= 0) return;
        clearResultAndImagesPanel();
        dangChonChiDinhId = orderId;
        dangChonTenDichVu = serviceName == null ? "" : serviceName;
        if (!isShowing() || daTaiCho == null || !daTaiCho.equals(KhamBenhPhienNguCanh.current())) return;
        var auth = daTaiCho;
        int visitId = hienTaiMaLuotKham;

        record OrderDetailData(String moTa, String ketLuan, String urls, String bacSi, String thoiGianTra, String trangThai) {}

        taiChiTietKetQuaWorker = new SwingWorker<OrderDetailData, Void>() {
            @Override
            protected OrderDetailData doInBackground() {
                String sql = "SELECT ISNULL(cd.ketQua, N'') AS ketQua, ISNULL(cd.ketLuan, N'') AS ketLuan, "
                        + "ISNULL(cd.danhSachHinhAnhUrl, '') AS urls, ISNULL(cd.trangThai, '') AS trangThai, "
                        + "cd.thoiGianTraKetQua, LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) AS tenBS "
                        + "FROM dbo.ChiDinhDichVu cd LEFT JOIN dbo.NhanVien nv ON nv.id = cd.bacSiThucHien "
                        + "WHERE cd.id = ? AND cd.maLuotKham = ? AND cd.isDeleted = 0";
                try (Connection conn = SqlConnection.getConnection();
                     PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, orderId);
                    ps.setInt(2, visitId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            var ts = rs.getTimestamp("thoiGianTraKetQua");
                            String tg = ts == null ? "" : ts.toLocalDateTime().format(NGAY_GIO_DINH_DANG);
                            return new OrderDetailData(
                                    rs.getString("ketQua"), rs.getString("ketLuan"),
                                    rs.getString("urls"), rs.getString("tenBS"), tg, rs.getString("trangThai"));
                        }
                    }
                } catch (SQLException ignored) {}
                return new OrderDetailData("", "", "", "", "", "");
            }

            @Override
            protected void done() {
                if (isCancelled() || taiChiTietKetQuaWorker != this || dangChonChiDinhId != orderId
                        || visitId != hienTaiMaLuotKham || !auth.equals(KhamBenhPhienNguCanh.current())) return;
                try {
                    OrderDetailData d = get();
                    lblKetQuaTieuDe.setText("Kết quả: " + dangChonTenDichVu);
                    String stLabel = TrangThaiChiDinhDichVu.fromCode(d.trangThai()).getDescription();
                    String bsInfo = (d.bacSi() != null && !d.bacSi().isBlank()) ? " · BS thực hiện: " + d.bacSi() : "";
                    String tgInfo = (d.thoiGianTra() != null && !d.thoiGianTra().isBlank()) ? " · Trả KQ: " + d.thoiGianTra() : "";
                    lblKetQuaNguoiThucHien.setText("Trạng thái: " + stLabel + bsInfo + tgInfo);
                    txtKetQuaMoTa.setText(d.moTa() != null && !d.moTa().isBlank() ? d.moTa() : "(Chưa có mô tả kết quả từ phòng CĐHA)");
                    txtKetQuaMoTa.setCaretPosition(0);
                    lblKetQuaKetLuan.setText(d.ketLuan() != null && !d.ketLuan().isBlank() ? d.ketLuan() : "Chưa có kết luận");
                    renderInlineThumbnails(d.urls(), auth);
                } catch (Exception ignored) {}
            }
        };
        taiChiTietKetQuaWorker.execute();
    }

    private static ImageIcon readThumbnail(File file) throws java.io.IOException {
        var image = ImageIO.read(file);
        if (image == null) return null;
        double ratio = Math.min(1, Math.min(132.0 / image.getWidth(), 98.0 / image.getHeight()));
        return new ImageIcon(image.getScaledInstance(Math.max(1, (int) (image.getWidth() * ratio)),
                Math.max(1, (int) (image.getHeight() * ratio)), Image.SCALE_SMOOTH));
    }

    private void renderInlineThumbnails(String urls, PhanQuyenNguCanh auth) {
        if (pnlAnhThuNho == null) return;
        pnlAnhThuNho.removeAll();
        List<String> paths = (urls == null || urls.isBlank()) ? List.of()
                : Arrays.stream(urls.split("[;\n]+")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        lblAnhDem.setText("Hình ảnh kết quả (" + paths.size() + ")");

        if (paths.isEmpty()) {
            JLabel empty = new JLabel("Chưa có ảnh kết quả đính kèm. (Phòng CĐHA hoặc bấm \"Xem / Quản lý ảnh\" để thêm)");
            empty.setFont(UngDungPhongChu.NHO);
            empty.setForeground(new Color(71, 85, 105));
            pnlAnhThuNho.add(empty);
        } else {
            var pictures = new ArrayList<JLabel>();
            for (int i = 0; i < paths.size(); i++) {
                String rawPath = paths.get(i);
                boolean isAiImg = AnhKetQuaCdhaHopThoai.laAnhAi(rawPath);
                File finalFile = AnhKetQuaCdhaHopThoai.resolveFile(rawPath);
                JPanel thumb = new JPanel(new BorderLayout(0, 2));
                thumb.setBackground(isAiImg ? new Color(250, 245, 255) : Color.WHITE);
                thumb.setBorder(new CompoundBorder(
                        new LineBorder(isAiImg ? new Color(124, 58, 237) : new Color(170, 185, 205), isAiImg ? 2 : 1),
                        new EmptyBorder(4, 4, 4, 4)));
                thumb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                thumb.setToolTipText("Nhấp đúp để phóng to ảnh");

                JLabel pic = new JLabel("", SwingConstants.CENTER);
                pic.setPreferredSize(new Dimension(132, 98));
                pic.setText("Đang tải…");
                pictures.add(pic);

                JLabel cap = new JLabel(isAiImg ? "Ảnh AI (Khoanh vùng)" : ("Ảnh " + (i + 1)), SwingConstants.CENTER);
                cap.setFont(isAiImg ? UngDungPhongChu.NHO_DAM : UngDungPhongChu.NHO);
                cap.setForeground(isAiImg ? new Color(109, 40, 217) : Color.BLACK);
                thumb.add(pic, BorderLayout.CENTER);
                thumb.add(cap, BorderLayout.SOUTH);
                thumb.addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent e) {
                        if (e.getClickCount() == 2 && finalFile != null && finalFile.exists()) {
                            zoomImagePopup(finalFile);
                        }
                    }
                });
                pnlAnhThuNho.add(thumb);
            }
            // Giải mã tuần tự để không giữ nhiều ảnh gốc kích thước lớn cùng lúc.
            record Preview(int index, ImageIcon icon, String message) {}
            taiAnhThuNho = new SwingWorker<Void, Preview>() {
                @Override protected Void doInBackground() {
                    for (int i = 0; i < paths.size() && !isCancelled(); i++) {
                        File file = AnhKetQuaCdhaHopThoai.resolveFile(paths.get(i));
                        try {
                            var icon = file != null ? readThumbnail(file) : null;
                            publish(new Preview(i, icon, icon == null ? "Lỗi ảnh" : ""));
                        } catch (java.io.IOException ex) {
                            publish(new Preview(i, null, file != null && file.exists() ? "Lỗi ảnh" : "Thiếu file"));
                        }
                    }
                    return null;
                }

                @Override protected void process(List<Preview> previews) {
                    if (this != taiAnhThuNho || isCancelled() || !auth.equals(KhamBenhPhienNguCanh.current())) return;
                    for (var preview : previews) {
                        var pic = pictures.get(preview.index());
                        pic.setText(preview.message());
                        pic.setIcon(preview.icon());
                    }
                }
            };
            taiAnhThuNho.execute();
        }
        pnlAnhThuNho.revalidate();
        pnlAnhThuNho.repaint();
    }

    private void zoomImagePopup(File file) {
        try {
            BufferedImage img = ImageIO.read(file);
            if (img == null) return;
            Window owner = SwingUtilities.getWindowAncestor(this);
            JDialog dlg = new JDialog(owner, "Xem Ảnh Kết Quả — " + file.getName(), Dialog.ModalityType.APPLICATION_MODAL);
            dlg.setSize(900, 680);
            dlg.setLocationRelativeTo(owner);
            double ratio = Math.min(860.0 / img.getWidth(), 620.0 / img.getHeight());
            ratio = Math.min(ratio, 1.0);
            Image scaled = img.getScaledInstance(Math.max(1, (int) (img.getWidth() * ratio)),
                    Math.max(1, (int) (img.getHeight() * ratio)), Image.SCALE_SMOOTH);
            dlg.add(new JScrollPane(new JLabel(new ImageIcon(scaled), SwingConstants.CENTER)));
            dlg.setVisible(true);
        } catch (Exception ignored) {}
    }

    // Dựng phần chân thanh
    private JPanel buildFooterBar() {
        JPanel pnlKhamBenhChanDoanHinhAnhChanTrang = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        pnlKhamBenhChanDoanHinhAnhChanTrang.setBackground(new Color(248, 249, 252));

        btnKhamBenhChanDoanHinhAnhInPhieu = new JButton("Phiếu Chỉ Định (F2)");
        btnKhamBenhChanDoanHinhAnhInPhieu.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhChanDoanHinhAnhInPhieu.setBackground(Color.WHITE);
        btnKhamBenhChanDoanHinhAnhInPhieu.setFocusPainted(false);
        btnKhamBenhChanDoanHinhAnhInPhieu.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhChanDoanHinhAnhInPhieu.setBorder(new CompoundBorder(new LineBorder(new Color(185, 195, 210), 1), new EmptyBorder(4, 10, 4, 10)));
        btnKhamBenhChanDoanHinhAnhInPhieu.addActionListener(e -> printKhamBenhChanDoanHinhAnhChiDinhDaChon());

        btnKhamBenhChanDoanHinhAnhHuyPhieu = new JButton("Hủy Chỉ Phiếu");
        btnKhamBenhChanDoanHinhAnhHuyPhieu.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhChanDoanHinhAnhHuyPhieu.setForeground(new Color(180, 40, 35));
        btnKhamBenhChanDoanHinhAnhHuyPhieu.setBackground(Color.WHITE);
        btnKhamBenhChanDoanHinhAnhHuyPhieu.setFocusPainted(false);
        btnKhamBenhChanDoanHinhAnhHuyPhieu.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhChanDoanHinhAnhHuyPhieu.setBorder(new CompoundBorder(new LineBorder(new Color(210, 175, 175), 1), new EmptyBorder(4, 10, 4, 10)));
        lichSuBoBaoVe.protect(btnKhamBenhChanDoanHinhAnhHuyPhieu);
        btnKhamBenhChanDoanHinhAnhHuyPhieu.addActionListener(e -> cancelKhamBenhChanDoanHinhAnhChiDinhDaChon());

        if (chanDoanHinhAnh) {
            btnKhamBenhChanDoanHinhAnhXemAnh = new JButton("Xem Ảnh & KQ");
            btnKhamBenhChanDoanHinhAnhXemAnh.setFont(UngDungPhongChu.NHO_DAM);
            btnKhamBenhChanDoanHinhAnhXemAnh.setBackground(Color.WHITE);
            btnKhamBenhChanDoanHinhAnhXemAnh.setFocusPainted(false);
            btnKhamBenhChanDoanHinhAnhXemAnh.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnKhamBenhChanDoanHinhAnhXemAnh.setBorder(new CompoundBorder(new LineBorder(new Color(185, 195, 210), 1), new EmptyBorder(4, 10, 4, 10)));
            btnKhamBenhChanDoanHinhAnhXemAnh.setEnabled(false);
            btnKhamBenhChanDoanHinhAnhXemAnh.addActionListener(e -> openImageDialogForSelected());
            pnlKhamBenhChanDoanHinhAnhChanTrang.add(btnKhamBenhChanDoanHinhAnhXemAnh);

            btnKhamBenhChanDoanHinhAnhTaoPhieu = new JButton("Chỉ định CĐHA");
            btnKhamBenhChanDoanHinhAnhTaoPhieu.setName("examination.imaging.create");
            btnKhamBenhChanDoanHinhAnhTaoPhieu.setEnabled(false);
            lichSuBoBaoVe.protect(btnKhamBenhChanDoanHinhAnhTaoPhieu);
            btnKhamBenhChanDoanHinhAnhTaoPhieu.addActionListener(e -> {
                if (daTaiCho != null && daTaiCho.equals(KhamBenhPhienNguCanh.current())) moChiDinh.run();
            });
            pnlKhamBenhChanDoanHinhAnhChanTrang.add(btnKhamBenhChanDoanHinhAnhTaoPhieu);
        }
        pnlKhamBenhChanDoanHinhAnhChanTrang.add(btnKhamBenhChanDoanHinhAnhInPhieu);
        pnlKhamBenhChanDoanHinhAnhChanTrang.add(btnKhamBenhChanDoanHinhAnhHuyPhieu);
        return pnlKhamBenhChanDoanHinhAnhChanTrang;
    }

    // Dựng phiếu selector khung
    private JPanel buildTicketSelectorPanel() {
        JPanel pnlKhamBenhChanDoanHinhAnhNoiDung2 = new JPanel(new BorderLayout());
        pnlKhamBenhChanDoanHinhAnhNoiDung2.setPreferredSize(new Dimension(145, 500));
        pnlKhamBenhChanDoanHinhAnhNoiDung2.setBackground(Color.WHITE);
        pnlKhamBenhChanDoanHinhAnhNoiDung2.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(205, 214, 226)));

        pnlKhamBenhChanDoanHinhAnhPhieuDanhSach = new JPanel();
        pnlKhamBenhChanDoanHinhAnhPhieuDanhSach.setLayout(new BoxLayout(pnlKhamBenhChanDoanHinhAnhPhieuDanhSach, BoxLayout.Y_AXIS));
        pnlKhamBenhChanDoanHinhAnhPhieuDanhSach.setBackground(Color.WHITE);
        pnlKhamBenhChanDoanHinhAnhNoiDung2.add(pnlKhamBenhChanDoanHinhAnhPhieuDanhSach, BorderLayout.NORTH);
        return pnlKhamBenhChanDoanHinhAnhNoiDung2;
    }

    // Gán bệnh nhân ngữ cảnh
    public void setPatientContext(AdminPatientItem patient) {
        this.hienTaiBenhNhan = patient;
    }

    // Gán khi chỉ định số lượng thay đổi
    public void setOnOrderCountChanged(IntConsumer callback) {
        this.batChiDinhSoLuongDaDoi = callback;
    }

    // Gán khi các chỉ định thay đổi hàm gọi lại
    public void setOnOrdersChangedCallback(Runnable callback) {
        this.batCacChiDinhDaDoiHamGoiLai = callback;
    }

    // Tải các dịch vụ cho lượt khám
    public void loadKhamBenhChanDoanHinhAnhTheoLuotKham(int visitId) {
        loadOrders(visitId, null);
    }

    public void loadOrders(int visitId, Consumer<List<DichVuYeuCauDTO>> labOrders) {
        if (taiTacVuNen != null) taiTacVuNen.cancel(true);
        taiTacVuNen = null;
        hienTaiMaLuotKham = visitId;
        daTaiCho = null;
        daTaiCacChiDinh.clear();
        notifyCountChanged(0);
        renderEmptyState();
        PhanQuyenNguCanh auth = KhamBenhPhienNguCanh.current();
        boolean hopLe = visitId > 0 && cacDichVuThanhVien != null && cacDichVuThanhVien.getServicesByVisit() != null && auth != null;
        if (btnKhamBenhChanDoanHinhAnhTaoPhieu != null) btnKhamBenhChanDoanHinhAnhTaoPhieu.setEnabled(false);
        if (!hopLe) return;
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(
                auth.idNhanVien(), auth.idVaiTro(), auth.maVaiTro(),
                auth.idCoSo(), auth.idKhoa(), "DESKTOP-HIS", UUID.randomUUID());

        taiTacVuNen = new SwingWorker<>() {
            @Override protected List<DichVuYeuCauDTO> doInBackground() {
                var truyVan = new GetDichVuTheoLuotKhamQuery(visitId, auth, nguoiThucHien);
                var ketQua = cacDichVuThanhVien.getServicesByVisit().handle(truyVan);
                if (ketQua == null || ketQua.isFailure()) {
                    throw new IllegalStateException("Không tải được chỉ định.");
                }
                return ketQua.valueOrThrow();
            }

            @Override protected void done() {
                if (taiTacVuNen != this || isCancelled()) return;
                taiTacVuNen = null;
                if (!auth.equals(KhamBenhPhienNguCanh.current())) return;
                try {
                    var orders = get();
                    if (labOrders != null) labOrders.accept(orders);
                    daTaiCho = auth;
                    applyLoadedOrders(chanDoanHinhAnh ? locKhamBenhChanDoanHinhAnhTheoTuKhoa(orders)
                            : locKhamBenhChanDoanHinhAnhTheoChuyenKhoa(orders));
                    if (btnKhamBenhChanDoanHinhAnhTaoPhieu != null) btnKhamBenhChanDoanHinhAnhTaoPhieu.setEnabled(true);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException ex) {
                    renderEmptyState();
                    moHinhBang.setValueAt("GROUP:Không tải được chỉ định " + orderLabel() + ".", 0, 0);
                }
            }
        };
        taiTacVuNen.execute();
    }

    // Lọc chẩn đoán hình ảnh các chỉ định
    static List<DichVuYeuCauDTO> locKhamBenhChanDoanHinhAnhTheoTuKhoa(List<DichVuYeuCauDTO> allOrders) {
        if (allOrders == null) return List.of();
        return allOrders.stream()
                .filter(o -> o != null && !"DA_HUY".equalsIgnoreCase(o.trangThai()) && isImagingType(o.loaiDichVu()))
                .toList();
    }

    // Kiểm tra xem có phải chẩn đoán hình ảnh loại
    private static boolean isImagingType(String type) {
        return type != null && ("CDHA".equalsIgnoreCase(type.trim())
                || "CHAN_DOAN_HINH_ANH".equalsIgnoreCase(type.trim()));
    }

    /** Giữ lại các chỉ định chuyên khoa / dịch vụ kỹ thuật / PTTT (khác KHAM, XET_NGHIEM, CDHA). */
    static List<DichVuYeuCauDTO> locKhamBenhChanDoanHinhAnhTheoChuyenKhoa(List<DichVuYeuCauDTO> allOrders) {
        if (allOrders == null || allOrders.isEmpty()) return List.of();
        return allOrders.stream()
                .filter(o -> o != null && !"DA_HUY".equalsIgnoreCase(o.trangThai()) && isSpecialtyType(o.loaiDichVu()))
                .toList();
    }

    // Kiểm tra xem có phải chuyên khoa loại
    private static boolean isSpecialtyType(String serviceType) {
        if (serviceType == null || serviceType.isBlank()) return false;
        String t = serviceType.trim().toUpperCase(Locale.ROOT);
        return "DICH_VU_KY_THUAT".equals(t) || "CHUYEN_KHOA".equals(t) || "THU_THUAT".equals(t) || "PHAU_THUAT".equals(t);
    }

    // Áp dụng loaded các chỉ định
    private void applyLoadedOrders(List<DichVuYeuCauDTO> orders) {
        daTaiCacChiDinh.clear();
        daTaiCacChiDinh.addAll(orders);
        notifyCountChanged(orders.size());

        if (orders.isEmpty()) {
            renderEmptyState();
            return;
        }

        Map<LocalDate, List<DichVuYeuCauDTO>> daNhom = new LinkedHashMap<>();
        for (DichVuYeuCauDTO o : orders) {
            LocalDate day = o.thoiDiemChiDinh() != null ? o.thoiDiemChiDinh().toLocalDate() : LocalDate.now();
            daNhom.computeIfAbsent(day, k -> new ArrayList<>()).add(o);
        }

        pnlKhamBenhChanDoanHinhAnhPhieuDanhSach.removeAll();
        boolean dauTien = true;
        for (var banGhi : daNhom.entrySet()) {
            LocalDate day = banGhi.getKey();
            List<DichVuYeuCauDTO> dayCacChiDinh = banGhi.getValue();
            String ma = (chanDoanHinhAnh ? "CĐHA-" : "CK-") + day.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            JPanel pnlKhamBenhChanDoanHinhAnhThe = createTicketCard(ma, (chanDoanHinhAnh ? "CĐHA (" : "Chuyên khoa (") + dayCacChiDinh.size() + ")", dauTien,
                    () -> displayOrderGroup(day, dayCacChiDinh));
            pnlKhamBenhChanDoanHinhAnhPhieuDanhSach.add(pnlKhamBenhChanDoanHinhAnhThe);
            dauTien = false;
        }
        pnlKhamBenhChanDoanHinhAnhPhieuDanhSach.revalidate();
        pnlKhamBenhChanDoanHinhAnhPhieuDanhSach.repaint();

        var dauTienBanGhi = daNhom.entrySet().iterator().next();
        displayOrderGroup(dauTienBanGhi.getKey(), dauTienBanGhi.getValue());
    }

    // Hiển thị chỉ định nhóm
    private void displayOrderGroup(LocalDate dateKey, List<DichVuYeuCauDTO> groupOrders) {
        daHienThiCacChiDinh = groupOrders;
        DichVuYeuCauDTO dauTien = groupOrders.get(0);
        String dayNhan = dateKey != null ? dateKey.format(DateTimeFormatter.ofPattern("yyMMdd")) : "";
        lblKhamBenhChanDoanHinhAnhMaPhieu.setText((chanDoanHinhAnh ? "CĐHA" : "CK") + dayNhan + "." + dauTien.idChiDinh());
        lblKhamBenhChanDoanHinhAnhNgayYLenh.setText(dauTien.thoiDiemChiDinh() != null ? dauTien.thoiDiemChiDinh().format(NGAY_GIO_DINH_DANG) : "");
        lblKhamBenhChanDoanHinhAnhNgayChiDinh.setText(lblKhamBenhChanDoanHinhAnhNgayYLenh.getText());
        lblKhamBenhChanDoanHinhAnhNguoiChiDinh.setText(hienTaiBenhNhan != null && hienTaiBenhNhan.bacSiThanhVien != null && !hienTaiBenhNhan.bacSiThanhVien.isBlank()
                ? hienTaiBenhNhan.bacSiThanhVien : "Bác sĩ khám");
        lblKhamBenhChanDoanHinhAnhNoiChiDinh.setText(hienTaiBenhNhan != null && hienTaiBenhNhan.phongKhamTenPhong != null && !hienTaiBenhNhan.phongKhamTenPhong.isBlank()
                ? hienTaiBenhNhan.phongKhamTenPhong : "Khoa Khám Bệnh");
        lblKhamBenhChanDoanHinhAnhChanDoan.setText(hienTaiBenhNhan != null && hienTaiBenhNhan.chanDoanThanhVien != null ? hienTaiBenhNhan.chanDoanThanhVien : "");

        moHinhBang.setRowCount(0);
        bangDongChiDinhCacMa.clear();

        String trangThaiMoTa = TrangThaiChiDinhDichVu.fromCode(dauTien.trangThai()).getDescription();
        String ketThucThongTin = dauTien.thoiDiemTra() != null ? ", Thời gian kết thúc: " + dauTien.thoiDiemTra().format(NGAY_GIO_DINH_DANG) : "";
        moHinhBang.addRow(new Object[]{
                "GROUP:Dịch vụ " + orderLabel() + ", Ngày " + (dateKey != null ? dateKey.format(NGAY_DINH_DANG) : "") + ", " + trangThaiMoTa + ketThucThongTin,
                "", "", "", "", "", ""
        });
        bangDongChiDinhCacMa.add(0);

        for (DichVuYeuCauDTO o : groupOrders) {
            moHinhBang.addRow(new Object[]{
                    o.tenDichVu(),
                    o.soLuong() != null ? o.soLuong().stripTrailingZeros().toPlainString() : "1",
                    "Thực hiện chính",
                    o.loaiDichVu(),
                    o.ketLuan() != null && !o.ketLuan().isBlank() ? o.ketLuan()
                            : (o.tomTatKetQua() != null ? o.tomTatKetQua() : ""),
                    o.thoiDiemThucHien() != null ? o.thoiDiemThucHien().format(NGAY_GIO_DINH_DANG)
                            : (o.thoiDiemChiDinh() != null ? o.thoiDiemChiDinh().format(NGAY_GIO_DINH_DANG) : ""),
                    o.thoiDiemTra() != null ? o.thoiDiemTra().format(NGAY_GIO_DINH_DANG) : ""
            });
            bangDongChiDinhCacMa.add(o.idChiDinh());
        }
        btnKhamBenhChanDoanHinhAnhInPhieu.setEnabled(true);
        btnKhamBenhChanDoanHinhAnhHuyPhieu.setEnabled(true);
        if (btnKhamBenhChanDoanHinhAnhXemAnh != null) btnKhamBenhChanDoanHinhAnhXemAnh.setEnabled(true);
        if (chanDoanHinhAnh && !groupOrders.isEmpty()) {
            if (tblKhamBenhChanDoanHinhAnh.getRowCount() > 1) {
                tblKhamBenhChanDoanHinhAnh.setRowSelectionInterval(1, 1);
            }
        }
    }

    // Hiển thị trống trạng thái
    private void renderEmptyState() {
        daHienThiCacChiDinh = List.of();
        clearResultAndImagesPanel();
        if (btnKhamBenhChanDoanHinhAnhXemAnh != null) btnKhamBenhChanDoanHinhAnhXemAnh.setEnabled(false);
        lblKhamBenhChanDoanHinhAnhMaPhieu.setText("");
        lblKhamBenhChanDoanHinhAnhNgayYLenh.setText("");
        lblKhamBenhChanDoanHinhAnhNgayChiDinh.setText("");
        lblKhamBenhChanDoanHinhAnhNguoiChiDinh.setText("");
        lblKhamBenhChanDoanHinhAnhNoiChiDinh.setText("");
        lblKhamBenhChanDoanHinhAnhChanDoan.setText("");
        if (pnlKhamBenhChanDoanHinhAnhPhieuDanhSach != null) {
            pnlKhamBenhChanDoanHinhAnhPhieuDanhSach.removeAll();
            pnlKhamBenhChanDoanHinhAnhPhieuDanhSach.revalidate();
            pnlKhamBenhChanDoanHinhAnhPhieuDanhSach.repaint();
        }
        moHinhBang.setRowCount(0);
        bangDongChiDinhCacMa.clear();
        moHinhBang.addRow(new Object[]{"GROUP:Chưa có chỉ định " + orderLabel() + " cho lượt khám này", "", "", "", "", "", ""});
        bangDongChiDinhCacMa.add(0);
        btnKhamBenhChanDoanHinhAnhInPhieu.setEnabled(false);
        btnKhamBenhChanDoanHinhAnhHuyPhieu.setEnabled(false);
    }

    // Xử lý in chỉ định
    private void printKhamBenhChanDoanHinhAnhChiDinhDaChon() {
        if (daTaiCho == null || !daTaiCho.equals(KhamBenhPhienNguCanh.current())
                || daHienThiCacChiDinh.isEmpty() || GraphicsEnvironment.isHeadless()) return;
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        ClinicalOrderData duLieu =
                PhieuChiDinhCanLamSangXemTruocKhung.fromVisitOrders(hienTaiBenhNhan, daHienThiCacChiDinh, Map.of());
        new PhieuChiDinhCanLamSangInHopThoai(chuSoHuu, duLieu).setVisible(true);
    }

    // Xử lý hủy chỉ định
    private void cancelKhamBenhChanDoanHinhAnhChiDinhDaChon() {
        if (lichSuBoBaoVe.isReadOnly()) return;
        if (cacDichVuThanhVien == null || cacDichVuThanhVien.cancelServiceOrder() == null) return;
        PhanQuyenNguCanh auth = KhamBenhPhienNguCanh.current();
        if (auth == null || !auth.equals(daTaiCho) || GraphicsEnvironment.isHeadless()) return;

        int luotKhamTaiLuaChon = hienTaiMaLuotKham;
        int dong = tblKhamBenhChanDoanHinhAnh.getSelectedRow();
        int maChiDinh = (dong >= 0 && dong < bangDongChiDinhCacMa.size()) ? bangDongChiDinhCacMa.get(dong) : 0;
        if (maChiDinh <= 0 && !chanDoanHinhAnh && !daHienThiCacChiDinh.isEmpty()) {
            maChiDinh = daHienThiCacChiDinh.get(0).idChiDinh();
        }
        if (maChiDinh <= 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn chỉ định " + orderLabel() + " cần hủy.",
                    "Hủy Chỉ Phiếu", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String lyDo = JOptionPane.showInputDialog(this, "Nhập lý do hủy chỉ định:", "Hủy Chỉ Phiếu", JOptionPane.QUESTION_MESSAGE);
        if (lyDo == null || luotKhamTaiLuaChon != hienTaiMaLuotKham || !auth.equals(daTaiCho)
                || !auth.equals(KhamBenhPhienNguCanh.current())) return;
        if (lyDo.isBlank()) lyDo = "Bác sĩ hủy chỉ định " + orderLabel();

        final int dichMaChiDinh = maChiDinh;
        final String lyDoCuoi = lyDo.trim();
        KiemToanTacNhanNguCanh nguoiThucHien = new KiemToanTacNhanNguCanh(
                auth.idNhanVien(), auth.idVaiTro(), auth.maVaiTro(),
                auth.idCoSo(), auth.idKhoa(), "DESKTOP-HIS", UUID.randomUUID());

        new SwingWorker<KetQua<?>, Void>() {
            @Override protected KetQua<?> doInBackground() {
                return cacDichVuThanhVien.cancelServiceOrder().handle(new CancelDichVuYeuCauCommand(dichMaChiDinh, lyDoCuoi, auth, nguoiThucHien));
            }
            @Override protected void done() {
                if (luotKhamTaiLuaChon != hienTaiMaLuotKham || !auth.equals(KhamBenhPhienNguCanh.current())) return;
                try {
                    KetQua<?> res = get();
                    if (res != null && res.isSuccess()) {
                        loadKhamBenhChanDoanHinhAnhTheoLuotKham(hienTaiMaLuotKham);
                        if (batCacChiDinhDaDoiHamGoiLai != null) batCacChiDinhDaDoiHamGoiLai.run();
                    } else {
                        String msg = res == null ? "Không thể hủy chỉ định."
                                : res.getError().map(err -> err.thongDiep()).orElse("Không thể hủy chỉ định.");
                        JOptionPane.showMessageDialog(KhamBenhChanDoanHinhAnhThe.this, msg,
                                "Không thể hủy chỉ phiếu", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Tìm trạng thái theo chỉ định mã định danh
    private String findStatusByOrderId(int orderId) {
        for (DichVuYeuCauDTO o : daHienThiCacChiDinh) {
            if (o.idChiDinh() == orderId) return o.trangThai();
        }
        return "";
    }

    // Thông báo số lượng thay đổi
    private void notifyCountChanged(int count) {
        if (batChiDinhSoLuongDaDoi != null) batChiDinhSoLuongDaDoi.accept(count);
    }

    // Tạo ô nhập nhãn
    private static JLabel createFieldLabel(String text) {
        JLabel lblKhamBenhChanDoanHinhAnhThongTin3 = new JLabel(text);
        lblKhamBenhChanDoanHinhAnhThongTin3.setFont(UngDungPhongChu.THAN);
        lblKhamBenhChanDoanHinhAnhThongTin3.setForeground(new Color(45, 50, 60));
        return lblKhamBenhChanDoanHinhAnhThongTin3;
    }

    // Tạo blue nhãn
    private static JLabel createBlueLabel(String text) {
        JLabel lblKhamBenhChanDoanHinhAnhThongTin = new JLabel(text);
        lblKhamBenhChanDoanHinhAnhThongTin.setFont(UngDungPhongChu.THAN);
        lblKhamBenhChanDoanHinhAnhThongTin.setForeground(new Color(25, 85, 175));
        return lblKhamBenhChanDoanHinhAnhThongTin;
    }

    // Bọc giao diện underlined
    private static JPanel wrapUnderlined(JLabel lblKhamBenhChanDoanHinhAnhThongTin4) {
        JPanel pnlKhamBenhChanDoanHinhAnhKhung = new JPanel(new BorderLayout());
        pnlKhamBenhChanDoanHinhAnhKhung.setOpaque(false);
        pnlKhamBenhChanDoanHinhAnhKhung.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(210, 218, 228)));
        pnlKhamBenhChanDoanHinhAnhKhung.add(lblKhamBenhChanDoanHinhAnhThongTin4, BorderLayout.CENTER);
        return pnlKhamBenhChanDoanHinhAnhKhung;
    }

    // Tạo phiếu thẻ
    private static JPanel createTicketCard(String title, String subtitle, boolean selected, Runnable onClick) {
        JPanel pnlKhamBenhChanDoanHinhAnhThe2 = new JPanel(new GridLayout(2, 1, 0, 2));
        pnlKhamBenhChanDoanHinhAnhThe2.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(225, 230, 238)),
                new EmptyBorder(6, 8, 6, 8)));
        pnlKhamBenhChanDoanHinhAnhThe2.setBackground(selected ? new Color(30, 120, 215) : Color.WHITE);
        pnlKhamBenhChanDoanHinhAnhThe2.setCursor(new Cursor(Cursor.HAND_CURSOR));
        JLabel lblKhamBenhChanDoanHinhAnhL1 = new JLabel(title);
        lblKhamBenhChanDoanHinhAnhL1.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhChanDoanHinhAnhL1.setForeground(selected ? Color.WHITE : new Color(25, 30, 40));
        JLabel lblKhamBenhChanDoanHinhAnhL2 = new JLabel(subtitle);
        lblKhamBenhChanDoanHinhAnhL2.setFont(UngDungPhongChu.NHO);
        lblKhamBenhChanDoanHinhAnhL2.setForeground(selected ? new Color(230, 240, 255) : new Color(95, 105, 120));
        pnlKhamBenhChanDoanHinhAnhThe2.add(lblKhamBenhChanDoanHinhAnhL1);
        pnlKhamBenhChanDoanHinhAnhThe2.add(lblKhamBenhChanDoanHinhAnhL2);
        pnlKhamBenhChanDoanHinhAnhThe2.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { onClick.run(); }
        });
        return pnlKhamBenhChanDoanHinhAnhThe2;
    }

    private static final class StatusDotIcon implements Icon {
        private final String trangThaiThanhVien2;
        StatusDotIcon(String status) { this.trangThaiThanhVien2 = status; }
        @Override public int getIconWidth() { return 12; }
        @Override public int getIconHeight() { return 12; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean daXong = "DA_CO_KET_QUA".equalsIgnoreCase(trangThaiThanhVien2) || "HOAN_THANH".equalsIgnoreCase(trangThaiThanhVien2);
            g2.setColor(daXong ? new Color(34, 150, 85) : new Color(235, 155, 35));
            g2.fillOval(x, y, 11, 11);
            if (daXong) {
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(1.6f));
                g2.drawLine(x + 3, y + 6, x + 5, y + 8);
                g2.drawLine(x + 5, y + 8, x + 9, y + 3);
            }
            g2.dispose();
        }
    }
}

package vn.clinicmanagement.desktop.modules.paraclinical.dialogs;

import vn.clinicmanagement.application.inventory.interfaces.ITieuHaoDichVuRepository;
import vn.clinicmanagement.desktop.modules.paraclinical.support.XetNghiemChiSoMau;
import vn.clinicmanagement.desktop.modules.paraclinical.support.ChanDoanHinhAnhKetQuaMau;
import vn.clinicmanagement.desktop.modules.paraclinical.CanLamSangCompositionRoot;

import vn.clinicmanagement.application.cls.handler.ChiDinhCanLamSangHandler;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.record.XetNghiemKetQuaMatHangDauVao;
import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaBienNhan;
import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaCommand;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.service.ThietLapThucHienDichVu;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.TextAttribute;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Hộp thoại Nhập Kết Quả Cận Lâm Sàng & Kết Luận Chuyên Khoa.
 * Giao diện kết hợp đồng bộ giữa "Tùy Chọn Báo Cáo" (nền sáng xám nhạt #F5F5F5, tiêu đề đỏ đậm,
 * khung nhóm TitledBorder mảnh, liên kết thao tác nhanh màu xanh gạch chân, nút phẳng sắc nét không dùng icon emoji)
 * và "Đón Tiếp" (bảng lưới chuẩn y tế kẻ ô toàn khung, hàng gọn 22px, ô nhập viền mảnh rõ nét).
 */
public class KetQuaCanLamSangHopThoai extends JDialog {
    private static final String TIEU_DE_NHAP = "Nhập kết quả cận lâm sàng";
    private static final String TIEU_DE_XEM = "Xem kết quả cận lâm sàng";

    private static final Color HOP_THOAI_MAU_NEN = new Color(245, 245, 245);
    private static final Color NHOM_VIEN = new Color(195, 198, 204);
    private static final Color VIEN_DAU_VAO = new Color(175, 182, 190);
    private static final Color MAU_LUOI_THANH_VIEN = new Color(225, 230, 235);
    private static final Color TIEU_DE_MAU_NEN = new Color(242, 245, 249);
    private static final Color CHON_MAU_NEN = new Color(210, 232, 252);
    private static final Color TIEU_DE_DO = new Color(180, 0, 0);
    private static final Color LIEN_KET_XANH_DUONG = new Color(0, 78, 178);

    private final int maChiDinhThanhVien;
    private final String tenBenhNhanThanhVien;
    private final String tenDichVuThanhVien;
    private final CanLamSangCompositionRoot.Services cacDichVuThanhVien;
    private final Runnable batDaLuuHamGoiLai;
    private final boolean chanDoanHinhAnhCheDo;

    private final JLabel lblCanLamSangKetQuaCanLamCheDo = new JLabel(TIEU_DE_NHAP.toUpperCase(Locale.ROOT));
    private DefaultTableModel moHinhBang;
    private JTable tblCanLamSangKetQuaCanLam;
    private JTextArea txaCanLamSangKetQuaCanLamTongHop;
    private JTextArea txaCanLamSangKetQuaCanLamKetLuan;
    private JButton btnCanLamSangKetQuaCanLamLuu;
    private JButton btnCanLamSangKetQuaCanLamHuy;
    private JButton btnCanLamSangKetQuaCanLamThemRow;
    private JButton btnCanLamSangKetQuaCanLamXoaRow;
    private final List<JLabel> cacLienKetMau = new ArrayList<>();
    private boolean docDuyNhatCheDo;
    private int capMauDangDung = -1;
    private boolean daGiaiPhong;
    private SwingWorker<ExistingResult, Void> taiTacVuNen;

    private record ExistingResult(TrangThaiChiDinhDichVu status, String summary, String conclusion,
                                  String attachments, ThietLapThucHienDichVu settings, List<Object[]> rows) {}

    private ThietLapThucHienDichVu thucHienCaiDat = ThietLapThucHienDichVu.MAC_DINH;
    private String cacHinhAnhDinhKemHienCo = "";
    private final UUID khoaTieuHaoThaoTac = UUID.randomUUID();

    public KetQuaCanLamSangHopThoai(int orderId, String patientName, String serviceName,
                                            CanLamSangCompositionRoot.Services services) {
        this(null, orderId, patientName, serviceName, services, null,
                ChanDoanHinhAnhKetQuaMau.hoTro(serviceName));
    }

    public KetQuaCanLamSangHopThoai(Window owner, int orderId, String patientName, String serviceName,
                                            CanLamSangCompositionRoot.Services services, Runnable onSavedCallback) {
        this(owner, orderId, patientName, serviceName, services, onSavedCallback,
                ChanDoanHinhAnhKetQuaMau.hoTro(serviceName));
    }

    public KetQuaCanLamSangHopThoai(Window owner, int orderId, String patientName, String serviceName,
                                            CanLamSangCompositionRoot.Services services, Runnable onSavedCallback,
                                            boolean imagingMode) {
        super(owner, TIEU_DE_NHAP + " — CLS-" + orderId, ModalityType.MODELESS);
        this.maChiDinhThanhVien = orderId;
        this.tenBenhNhanThanhVien = patientName != null ? patientName : "Bệnh nhân";
        this.tenDichVuThanhVien = serviceName != null ? serviceName : "Dịch vụ cận lâm sàng";
        this.cacDichVuThanhVien = services != null ? services : CanLamSangCompositionRoot.createDefault();
        this.batDaLuuHamGoiLai = onSavedCallback;
        this.chanDoanHinhAnhCheDo = imagingMode;

        initUI();
    }

    // Khởi tạo bố cục các thành phần giao diện
    private void initUI() {
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setSize(840, 580);
        setMinimumSize(new Dimension(760, 520));
        setLocationRelativeTo(getOwner());
        setLayout(new BorderLayout(0, 4));
        getContentPane().setBackground(HOP_THOAI_MAU_NEN);

        // Tiêu đề chế độ nhập hoặc xem và thông tin chỉ định.
        JPanel pnlCanLamSangKetQuaCanLamTieuDe = new JPanel(new BorderLayout(0, 4));
        pnlCanLamSangKetQuaCanLamTieuDe.setOpaque(false);
        pnlCanLamSangKetQuaCanLamTieuDe.setBorder(new EmptyBorder(8, 12, 2, 12));

        lblCanLamSangKetQuaCanLamCheDo.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        lblCanLamSangKetQuaCanLamCheDo.setForeground(TIEU_DE_DO);

        JPanel pnlCanLamSangKetQuaCanLamThongTinCatBo = new JPanel(new GridBagLayout());
        pnlCanLamSangKetQuaCanLamThongTinCatBo.setBackground(Color.WHITE);
        pnlCanLamSangKetQuaCanLamThongTinCatBo.setBorder(new CompoundBorder(
                new LineBorder(NHOM_VIEN, 1),
                new EmptyBorder(5, 10, 5, 10)));
        GridBagConstraints ig = new GridBagConstraints();
        ig.insets = new Insets(1, 0, 1, 16);
        ig.anchor = GridBagConstraints.WEST;

        ig.gridx = 0; ig.gridy = 0;
        pnlCanLamSangKetQuaCanLamThongTinCatBo.add(metaPair("Mã chỉ định:", "CLS-" + maChiDinhThanhVien, TIEU_DE_DO), ig);
        ig.gridx = 1;
        pnlCanLamSangKetQuaCanLamThongTinCatBo.add(metaPair("Người bệnh:", tenBenhNhanThanhVien.toUpperCase(), new Color(20, 30, 45)), ig);
        ig.gridx = 2; ig.weightx = 1.0; ig.fill = GridBagConstraints.HORIZONTAL; ig.insets = new Insets(1, 0, 1, 0);
        pnlCanLamSangKetQuaCanLamThongTinCatBo.add(metaPair("Dịch vụ:", tenDichVuThanhVien, new Color(16, 72, 135)), ig);

        pnlCanLamSangKetQuaCanLamTieuDe.add(lblCanLamSangKetQuaCanLamCheDo, BorderLayout.NORTH);
        pnlCanLamSangKetQuaCanLamTieuDe.add(pnlCanLamSangKetQuaCanLamThongTinCatBo, BorderLayout.CENTER);
        if (chanDoanHinhAnhCheDo) {
            JLabel lblCanLamSangKetQuaCanLamGoiY = new JLabel(ChanDoanHinhAnhKetQuaMau.recordChuMau());
            lblCanLamSangKetQuaCanLamGoiY.setFont(UngDungPhongChu.NHO);
            lblCanLamSangKetQuaCanLamGoiY.setForeground(new Color(142, 82, 10));
            pnlCanLamSangKetQuaCanLamTieuDe.add(lblCanLamSangKetQuaCanLamGoiY, BorderLayout.SOUTH);
        }
        add(pnlCanLamSangKetQuaCanLamTieuDe, BorderLayout.NORTH);

        // --- 2. THÂN GIỮA: 2 KHUNG NHÓM TITLED BORDER MẢNH ĐỒNG BỘ ---
        JPanel pnlCanLamSangKetQuaCanLamThan = new JPanel(new BorderLayout(0, 6));
        pnlCanLamSangKetQuaCanLamThan.setOpaque(false);
        pnlCanLamSangKetQuaCanLamThan.setBorder(new EmptyBorder(2, 10, 4, 10));

        pnlCanLamSangKetQuaCanLamThan.add(buildIndicesGroupPanel(), BorderLayout.CENTER);
        pnlCanLamSangKetQuaCanLamThan.add(buildConclusionGroupPanel(), BorderLayout.SOUTH);
        add(pnlCanLamSangKetQuaCanLamThan, BorderLayout.CENTER);

        // --- 3. CHÂN TRANG: NÚT PHẲNG SẮC NÉT KHÔNG DÙNG ICON EMOJI ---
        add(buildFooterPanel(), BorderLayout.SOUTH);

        loadCanLamSangKetQuaDaLuu();
    }

    // Dựng indices nhóm khung
    private JPanel buildIndicesGroupPanel() {
        JPanel pnlCanLamSangKetQuaCanLamNhom = new JPanel(new BorderLayout(0, 5));
        pnlCanLamSangKetQuaCanLamNhom.setOpaque(false);
        pnlCanLamSangKetQuaCanLamNhom.setBorder(createGroupBorder(chanDoanHinhAnhCheDo
                ? ChanDoanHinhAnhKetQuaMau.tieuDeBang() : "Chi tiết các chỉ số đo nghiệm"));

        // Thanh liên kết nạp mẫu nhanh (bên trái) + nút dòng (bên phải) — không dùng bất kỳ icon nào
        JPanel pnlCanLamSangKetQuaCanLamTren = new JPanel(new BorderLayout(8, 0));
        pnlCanLamSangKetQuaCanLamTren.setOpaque(false);
        pnlCanLamSangKetQuaCanLamTren.setBorder(new EmptyBorder(0, 4, 2, 4));

        JPanel pnlCanLamSangKetQuaCanLamNhanhLienKet = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 2));
        pnlCanLamSangKetQuaCanLamNhanhLienKet.setOpaque(false);
        JLabel lblCanLamSangKetQuaCanLamMauBaoCaoNhanh = new JLabel(chanDoanHinhAnhCheDo ? "Mẫu báo cáo nhanh:" : "Mẫu kết quả nhanh:");
        lblCanLamSangKetQuaCanLamMauBaoCaoNhanh.setFont(UngDungPhongChu.THAN);
        lblCanLamSangKetQuaCanLamMauBaoCaoNhanh.setForeground(new Color(70, 75, 85));
        pnlCanLamSangKetQuaCanLamNhanhLienKet.add(lblCanLamSangKetQuaCanLamMauBaoCaoNhanh);
        pnlCanLamSangKetQuaCanLamNhanhLienKet.add(createActionLink("Mức bình thường", () -> datCanLamSangKetQuaTheoMoc(0)));
        pnlCanLamSangKetQuaCanLamNhanhLienKet.add(createActionLink("Bất thường nhẹ", () -> datCanLamSangKetQuaTheoMoc(1)));
        pnlCanLamSangKetQuaCanLamNhanhLienKet.add(createActionLink("Bất thường nặng", () -> datCanLamSangKetQuaTheoMoc(2)));

        JPanel pnlCanLamSangKetQuaCanLamDongNut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pnlCanLamSangKetQuaCanLamDongNut.setOpaque(false);
        btnCanLamSangKetQuaCanLamThemRow = createFlatButton("Thêm chỉ số", new Color(25, 35, 45), false);
        btnCanLamSangKetQuaCanLamThemRow.addActionListener(e -> moHinhBang.addRow(new Object[]{"", "", "", "", ""}));

        btnCanLamSangKetQuaCanLamXoaRow = createFlatButton("Xóa chỉ số", new Color(155, 30, 25), false);
        btnCanLamSangKetQuaCanLamXoaRow.addActionListener(e -> {
            int daChon = tblCanLamSangKetQuaCanLam.getSelectedRow();
            if (daChon >= 0 && daChon < moHinhBang.getRowCount()) {
                moHinhBang.removeRow(daChon);
            } else if (moHinhBang.getRowCount() > 0) {
                moHinhBang.removeRow(moHinhBang.getRowCount() - 1);
            }
        });
        pnlCanLamSangKetQuaCanLamDongNut.add(btnCanLamSangKetQuaCanLamThemRow);
        pnlCanLamSangKetQuaCanLamDongNut.add(btnCanLamSangKetQuaCanLamXoaRow);

        pnlCanLamSangKetQuaCanLamTren.add(pnlCanLamSangKetQuaCanLamNhanhLienKet, BorderLayout.WEST);
        pnlCanLamSangKetQuaCanLamTren.add(pnlCanLamSangKetQuaCanLamDongNut, BorderLayout.EAST);
        pnlCanLamSangKetQuaCanLamNhom.add(pnlCanLamSangKetQuaCanLamTren, BorderLayout.NORTH);

        // Bảng chỉ số kiểu lưới y tế Đón Tiếp (kẻ ô toàn khung, hàng 22px, không lệch pha)
        String[] cols = chanDoanHinhAnhCheDo
                ? new String[]{"Cấu trúc / thông số", "Mô tả / số đo", "Tiêu chí tham chiếu", "Đơn vị", "Đánh giá"}
                : new String[]{"Tên Chỉ Số", "Kết Quả", "Khoảng Tham Chiếu", "Đơn Vị", "Đánh Giá"};
        moHinhBang = new DefaultTableModel(cols, 0);

        tblCanLamSangKetQuaCanLam = new JTable(moHinhBang) {
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int rh = getRowHeight();
                int daDungChieuCao = getRowCount() * rh;
                int khungHienThiChieuCao = getHeight();
                if (daDungChieuCao < khungHienThiChieuCao) {
                    g.setColor(MAU_LUOI_THANH_VIEN);
                    for (int y = daDungChieuCao; y < khungHienThiChieuCao; y += rh) {
                        g.drawLine(0, y, getWidth(), y);
                    }
                    int x = 0;
                    for (int c = 0; c < getColumnCount(); c++) {
                        x += getColumnModel().getColumn(c).getWidth();
                        g.drawLine(x - 1, daDungChieuCao, x - 1, khungHienThiChieuCao);
                    }
                }
            }
        };
        tblCanLamSangKetQuaCanLam.setRowHeight(22);
        tblCanLamSangKetQuaCanLam.setFont(UngDungPhongChu.THAN);
        tblCanLamSangKetQuaCanLam.setShowGrid(true);
        tblCanLamSangKetQuaCanLam.setGridColor(MAU_LUOI_THANH_VIEN);
        tblCanLamSangKetQuaCanLam.setFillsViewportHeight(true);
        tblCanLamSangKetQuaCanLam.setSelectionBackground(CHON_MAU_NEN);
        tblCanLamSangKetQuaCanLam.setSelectionForeground(Color.BLACK);
        tblCanLamSangKetQuaCanLam.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JTableHeader thdCanLamSangKetQuaCanLamTieuDe = tblCanLamSangKetQuaCanLam.getTableHeader();
        thdCanLamSangKetQuaCanLamTieuDe.setPreferredSize(new Dimension(0, 24));
        thdCanLamSangKetQuaCanLamTieuDe.setReorderingAllowed(false);
        thdCanLamSangKetQuaCanLamTieuDe.setDefaultRenderer(new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblCanLamSangKetQuaCanLamDanhSach2, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(tblCanLamSangKetQuaCanLamDanhSach2, v, false, false, r, c);
                setFont(UngDungPhongChu.THAN_DAM);
                setBackground(TIEU_DE_MAU_NEN);
                setForeground(new Color(30, 40, 52));
                setHorizontalAlignment(c == 0 ? SwingConstants.LEFT : SwingConstants.CENTER);
                setBorder(new CompoundBorder(
                        new MatteBorder(0, 0, 1, 1, MAU_LUOI_THANH_VIEN),
                        new EmptyBorder(0, 6, 0, 6)));
                return this;
            }
        });

        DefaultTableCellRenderer rdrCanLamSangKetQuaCanLamOBoVe = new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblCanLamSangKetQuaCanLamDanhSach, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(tblCanLamSangKetQuaCanLamDanhSach, v, s, false, r, c);
                setHorizontalAlignment(c == 0 ? SwingConstants.LEFT : SwingConstants.CENTER);
                setBorder(new EmptyBorder(0, 6, 0, 6));
                setToolTipText(v == null || v.toString().isBlank() ? null : v.toString());
                if (!s) {
                    setBackground(r % 2 == 0 ? Color.WHITE : new Color(249, 251, 253));
                    if (c == 4) {
                        String vanBan = Objects.toString(v, "");
                        if (vanBan.contains("nặng") || vanBan.contains("Nguy hiểm") || vanBan.contains("Dương tính")) {
                            setForeground(new Color(180, 24, 24));
                            setFont(UngDungPhongChu.THAN_DAM);
                        } else if (vanBan.contains("nhẹ") || vanBan.contains("Bất thường")) {
                            setForeground(new Color(175, 92, 10));
                            setFont(UngDungPhongChu.THAN_DAM);
                        } else if (vanBan.contains("Bình thường") || vanBan.contains("Âm tính")) {
                            setForeground(new Color(18, 112, 54));
                            setFont(UngDungPhongChu.THAN);
                        } else {
                            setForeground(Color.BLACK);
                            setFont(UngDungPhongChu.THAN);
                        }
                    } else {
                        setForeground(new Color(22, 28, 36));
                        setFont(c == 1 ? UngDungPhongChu.THAN_DAM : UngDungPhongChu.THAN);
                    }
                } else {
                    setForeground(Color.BLACK);
                    setFont(c == 1 ? UngDungPhongChu.THAN_DAM : UngDungPhongChu.THAN);
                }
                return this;
            }
        };
        for (int c = 0; c < cols.length; c++) {
            tblCanLamSangKetQuaCanLam.getColumnModel().getColumn(c).setCellRenderer(rdrCanLamSangKetQuaCanLamOBoVe);
        }
        int[] cacDoRong = {245, 95, 145, 85, 165};
        for (int c = 0; c < cacDoRong.length; c++) {
            tblCanLamSangKetQuaCanLam.getColumnModel().getColumn(c).setPreferredWidth(cacDoRong[c]);
        }

        // Dropdown chọn nhanh mức độ đánh giá trên cột 4 (Đánh Giá)
        JComboBox<String> cmpCanLamSangKetQuaCanLamEval = new JComboBox<>(XetNghiemChiSoMau.CAC_LUA_CHON_DANH_GIA);
        cmpCanLamSangKetQuaCanLamEval.setEditable(true);
        cmpCanLamSangKetQuaCanLamEval.setFont(UngDungPhongChu.THAN);
        tblCanLamSangKetQuaCanLam.getColumnModel().getColumn(4).setCellEditor(new DefaultCellEditor(cmpCanLamSangKetQuaCanLamEval));

        // Tự động tính lại Đánh Giá khi KTV gõ giá trị vào cột Kết Quả (cột 1)
        final boolean[] dangDanhGiaTuDong = {false};
        moHinhBang.addTableModelListener(ev -> {
            if (chanDoanHinhAnhCheDo) return; // Ngưỡng CĐHA/ECG phụ thuộc tuổi và quy trình; không tự phân loại như xét nghiệm số.
            if (dangDanhGiaTuDong[0] || ev.getType() != javax.swing.event.TableModelEvent.UPDATE) return;
            if (ev.getColumn() == 1 && ev.getFirstRow() >= 0 && ev.getFirstRow() < moHinhBang.getRowCount()) {
                int r = ev.getFirstRow();
                String val = Objects.toString(moHinhBang.getValueAt(r, 1), "");
                String ref = Objects.toString(moHinhBang.getValueAt(r, 2), "");
                String tuDongDanhGia = XetNghiemChiSoMau.evaluateResult(val, ref);
                if (!tuDongDanhGia.isEmpty()) {
                    dangDanhGiaTuDong[0] = true;
                    try { moHinhBang.setValueAt(tuDongDanhGia, r, 4); }
                    finally { dangDanhGiaTuDong[0] = false; }
                }
            }
        });

        JScrollPane scrCanLamSangKetQuaCanLamBang = new JScrollPane(tblCanLamSangKetQuaCanLam);
        scrCanLamSangKetQuaCanLamBang.setColumnHeaderView(tblCanLamSangKetQuaCanLam.getTableHeader());
        scrCanLamSangKetQuaCanLamBang.setBorder(new LineBorder(VIEN_DAU_VAO, 1));
        scrCanLamSangKetQuaCanLamBang.getViewport().setBackground(Color.WHITE);
        JPanel pnlCanLamSangKetQuaCanLamBaoLai = new JPanel(new BorderLayout());
        pnlCanLamSangKetQuaCanLamBaoLai.setOpaque(false);
        pnlCanLamSangKetQuaCanLamBaoLai.setBorder(new EmptyBorder(0, 4, 4, 4));
        pnlCanLamSangKetQuaCanLamBaoLai.add(scrCanLamSangKetQuaCanLamBang, BorderLayout.CENTER);
        pnlCanLamSangKetQuaCanLamNhom.add(pnlCanLamSangKetQuaCanLamBaoLai, BorderLayout.CENTER);

        return pnlCanLamSangKetQuaCanLamNhom;
    }

    // Dựng kết luận nhóm khung
    private JPanel buildConclusionGroupPanel() {
        JPanel pnlCanLamSangKetQuaCanLamNhom2 = new JPanel(new GridBagLayout());
        pnlCanLamSangKetQuaCanLamNhom2.setOpaque(false);
        pnlCanLamSangKetQuaCanLamNhom2.setBorder(createGroupBorder(chanDoanHinhAnhCheDo ? ChanDoanHinhAnhKetQuaMau.tieuDeKhung()
                : "Nhận xét diễn biến & Kết luận chuyên khoa"));

        txaCanLamSangKetQuaCanLamTongHop = createCleanTextArea(2);
        txaCanLamSangKetQuaCanLamKetLuan = createCleanTextArea(2);

        JScrollPane scrCanLamSangKetQuaCanLamTongHopKhungCuon = new JScrollPane(txaCanLamSangKetQuaCanLamTongHop);
        scrCanLamSangKetQuaCanLamTongHopKhungCuon.setBorder(new LineBorder(VIEN_DAU_VAO, 1));
        scrCanLamSangKetQuaCanLamTongHopKhungCuon.setPreferredSize(new Dimension(0, 46));

        JScrollPane scrCanLamSangKetQuaCanLamKetLuan = new JScrollPane(txaCanLamSangKetQuaCanLamKetLuan);
        scrCanLamSangKetQuaCanLamKetLuan.setBorder(new LineBorder(VIEN_DAU_VAO, 1));
        scrCanLamSangKetQuaCanLamKetLuan.setPreferredSize(new Dimension(0, 42));

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(3, 6, 3, 6);
        gc.anchor = GridBagConstraints.NORTHWEST;

        JLabel lblCanLamSangKetQuaCanLamMoTaDienBien = new JLabel("Mô tả / Diễn biến:");
        lblCanLamSangKetQuaCanLamMoTaDienBien.setFont(UngDungPhongChu.THAN);
        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
        pnlCanLamSangKetQuaCanLamNhom2.add(lblCanLamSangKetQuaCanLamMoTaDienBien, gc);

        gc.gridx = 1; gc.weightx = 1.0; gc.fill = GridBagConstraints.HORIZONTAL;
        pnlCanLamSangKetQuaCanLamNhom2.add(scrCanLamSangKetQuaCanLamTongHopKhungCuon, gc);

        JLabel lblCanLamSangKetQuaCanLamKetLuanChuyenKhoa = new JLabel("Kết luận chuyên khoa:");
        lblCanLamSangKetQuaCanLamKetLuanChuyenKhoa.setFont(UngDungPhongChu.THAN);
        gc.gridx = 0; gc.gridy = 1; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
        pnlCanLamSangKetQuaCanLamNhom2.add(lblCanLamSangKetQuaCanLamKetLuanChuyenKhoa, gc);

        gc.gridx = 1; gc.weightx = 1.0; gc.fill = GridBagConstraints.HORIZONTAL;
        pnlCanLamSangKetQuaCanLamNhom2.add(scrCanLamSangKetQuaCanLamKetLuan, gc);

        return pnlCanLamSangKetQuaCanLamNhom2;
    }

    // Dựng phần chân khung
    private JPanel buildFooterPanel() {
        JPanel pnlCanLamSangKetQuaCanLamChanTrang = new JPanel(new BorderLayout());
        pnlCanLamSangKetQuaCanLamChanTrang.setBackground(HOP_THOAI_MAU_NEN);
        pnlCanLamSangKetQuaCanLamChanTrang.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(215, 218, 224)),
                new EmptyBorder(6, 12, 8, 12)));

        JPanel pnlCanLamSangKetQuaCanLamPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlCanLamSangKetQuaCanLamPhai.setOpaque(false);

        btnCanLamSangKetQuaCanLamLuu = createFlatButton("Lưu và trả kết quả", new Color(18, 102, 46), true);
        btnCanLamSangKetQuaCanLamLuu.setPreferredSize(new Dimension(150, 28));
        btnCanLamSangKetQuaCanLamLuu.addActionListener(e -> saveCanLamSangKetQua());

        btnCanLamSangKetQuaCanLamHuy = createFlatButton("Đóng", new Color(35, 40, 48), false);
        btnCanLamSangKetQuaCanLamHuy.setPreferredSize(new Dimension(86, 28));
        btnCanLamSangKetQuaCanLamHuy.addActionListener(e -> dispose());

        pnlCanLamSangKetQuaCanLamPhai.add(btnCanLamSangKetQuaCanLamLuu);
        pnlCanLamSangKetQuaCanLamPhai.add(btnCanLamSangKetQuaCanLamHuy);

        pnlCanLamSangKetQuaCanLamChanTrang.add(pnlCanLamSangKetQuaCanLamPhai, BorderLayout.EAST);
        return pnlCanLamSangKetQuaCanLamChanTrang;
    }

    // Áp dụng nhanh preset
    private void datCanLamSangKetQuaTheoMoc(int level) {
        if (docDuyNhatCheDo) return;
        if (tblCanLamSangKetQuaCanLam.isEditing() && tblCanLamSangKetQuaCanLam.getCellEditor() != null) {
            tblCanLamSangKetQuaCanLam.getCellEditor().stopCellEditing();
        }
        moHinhBang.setRowCount(0);
        if (chanDoanHinhAnhCheDo) {
            capMauDangDung = level;
            ChanDoanHinhAnhKetQuaMau.mau(tenDichVuThanhVien, level).forEach(moHinhBang::addRow);
            txaCanLamSangKetQuaCanLamTongHop.setText(ChanDoanHinhAnhKetQuaMau.openTaMau(tenDichVuThanhVien, level));
            txaCanLamSangKetQuaCanLamKetLuan.setText(ChanDoanHinhAnhKetQuaMau.ketLuanMau(level));
            return;
        }
        capMauDangDung = -1;
        for (Object[] dongMacDinh : XetNghiemChiSoMau.defaultRowsFor(
                tenDichVuThanhVien, thucHienCaiDat.thamChieuXetNghiem(), thucHienCaiDat.donViXetNghiem())) {
            String ten = Objects.toString(dongMacDinh[0], "");
            String binhThuongGiaTri = Objects.toString(dongMacDinh[1], "");
            String ref = Objects.toString(dongMacDinh[2], "");
            String donVi = Objects.toString(dongMacDinh[3], "");
            String val = XetNghiemChiSoMau.sampleValueForLevel(ref, binhThuongGiaTri, level);
            String eval = level == 0 ? Objects.toString(dongMacDinh[4], "Bình thường")
                    : XetNghiemChiSoMau.evaluateResult(val, ref);
            moHinhBang.addRow(new Object[]{ten, val, ref, donVi, eval});
        }
        if (level == 0) {
            txaCanLamSangKetQuaCanLamTongHop.setText("Các chỉ số xét nghiệm trong giới hạn bình thường.");
            txaCanLamSangKetQuaCanLamKetLuan.setText("Bình thường");
        } else if (level == 1) {
            txaCanLamSangKetQuaCanLamTongHop.setText("Một số chỉ số biến động nhẹ ngoài khoảng tham chiếu, cần đối chiếu lâm sàng.");
            txaCanLamSangKetQuaCanLamKetLuan.setText("Bất thường nhẹ - Cần theo dõi");
        } else {
            txaCanLamSangKetQuaCanLamTongHop.setText("Chỉ số vượt ngưỡng cảnh báo đáng kể, đề nghị bác sĩ lâm sàng đánh giá ngay.");
            txaCanLamSangKetQuaCanLamKetLuan.setText("Bất thường nặng - Cần xử trí");
        }
    }

    // Tạo nhóm đường viền
    private static TitledBorder createGroupBorder(String title) {
        return BorderFactory.createTitledBorder(
                new LineBorder(NHOM_VIEN, 1),
                title, TitledBorder.LEFT, TitledBorder.TOP,
                UngDungPhongChu.NHO, new Color(65, 70, 80));
    }

    // Xử lý meta cặp thông tin
    private static JPanel metaPair(String caption, String value, Color valueColor) {
        JPanel pnlCanLamSangKetQuaCanLamKhung = new JPanel(new BorderLayout(5, 0));
        pnlCanLamSangKetQuaCanLamKhung.setOpaque(false);
        JLabel lblCanLamSangKetQuaCanLamL1 = new JLabel(caption);
        lblCanLamSangKetQuaCanLamL1.setFont(UngDungPhongChu.THAN);
        lblCanLamSangKetQuaCanLamL1.setForeground(new Color(85, 92, 102));
        JLabel lblCanLamSangKetQuaCanLamL2 = new JLabel(value);
        lblCanLamSangKetQuaCanLamL2.setFont(UngDungPhongChu.THAN_DAM);
        lblCanLamSangKetQuaCanLamL2.setForeground(valueColor);
        lblCanLamSangKetQuaCanLamL2.setToolTipText(value);
        pnlCanLamSangKetQuaCanLamKhung.add(lblCanLamSangKetQuaCanLamL1, BorderLayout.WEST);
        pnlCanLamSangKetQuaCanLamKhung.add(lblCanLamSangKetQuaCanLamL2, BorderLayout.CENTER);
        return pnlCanLamSangKetQuaCanLamKhung;
    }

    // Tạo thao tác link
    private JLabel createActionLink(String text, Runnable action) {
        JLabel lblCanLamSangKetQuaCanLamLienKet = new JLabel(text);
        Map<TextAttribute, Object> attrs = new HashMap<>(UngDungPhongChu.THAN.getAttributes());
        attrs.put(TextAttribute.UNDERLINE, TextAttribute.UNDERLINE_ON);
        lblCanLamSangKetQuaCanLamLienKet.setFont(UngDungPhongChu.THAN.deriveFont(attrs));
        lblCanLamSangKetQuaCanLamLienKet.setForeground(LIEN_KET_XANH_DUONG);
        lblCanLamSangKetQuaCanLamLienKet.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lblCanLamSangKetQuaCanLamLienKet.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                if (lblCanLamSangKetQuaCanLamLienKet.isEnabled()) action.run();
            }
        });
        cacLienKetMau.add(lblCanLamSangKetQuaCanLamLienKet);
        return lblCanLamSangKetQuaCanLamLienKet;
    }

    // Tạo flat nút bấm
    private static JButton createFlatButton(String text, Color fg, boolean bold) {
        JButton btnCanLamSangKetQuaCanLamThaoTac = new JButton(text);
        btnCanLamSangKetQuaCanLamThaoTac.setFont(bold ? UngDungPhongChu.THAN_DAM : UngDungPhongChu.THAN);
        btnCanLamSangKetQuaCanLamThaoTac.setForeground(fg);
        btnCanLamSangKetQuaCanLamThaoTac.setBackground(Color.WHITE);
        btnCanLamSangKetQuaCanLamThaoTac.setFocusPainted(false);
        btnCanLamSangKetQuaCanLamThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnCanLamSangKetQuaCanLamThaoTac.setBorder(new CompoundBorder(
                new LineBorder(new Color(182, 188, 196), 1),
                new EmptyBorder(3, 10, 3, 10)));
        return btnCanLamSangKetQuaCanLamThaoTac;
    }

    // Tạo sạch nội dung chữ area
    private static JTextArea createCleanTextArea(int rows) {
        JTextArea txaCanLamSangKetQuaCanLamVung = new JTextArea(rows, 20);
        txaCanLamSangKetQuaCanLamVung.setFont(UngDungPhongChu.THAN);
        txaCanLamSangKetQuaCanLamVung.setLineWrap(true);
        txaCanLamSangKetQuaCanLamVung.setWrapStyleWord(true);
        txaCanLamSangKetQuaCanLamVung.setBorder(new EmptyBorder(3, 6, 3, 6));
        return txaCanLamSangKetQuaCanLamVung;
    }

    // Tải existing từ kho dữ liệu
    private void loadCanLamSangKetQuaDaLuu() {
        datCanLamSangKetQuaChoPhepSua(false);
        if (maChiDinhThanhVien <= 0) {
            btnCanLamSangKetQuaCanLamLuu.setText("Chỉ định không hợp lệ");
            return;
        }
        btnCanLamSangKetQuaCanLamLuu.setText("Đang tải chỉ định…");
        taiTacVuNen = DocDuLieuNen.load(this::readExistingResult, result -> {
            if (daGiaiPhong) return;
            taiTacVuNen = null;
            if (result == null) {
                btnCanLamSangKetQuaCanLamLuu.setText("Không tìm thấy chỉ định");
                return;
            }

            thucHienCaiDat = result.settings();
            cacHinhAnhDinhKemHienCo = result.attachments();
            txaCanLamSangKetQuaCanLamTongHop.setText(result.summary());
            txaCanLamSangKetQuaCanLamKetLuan.setText(result.conclusion());
            result.rows().forEach(moHinhBang::addRow);
            if (result.status() == TrangThaiChiDinhDichVu.DA_CO_KET_QUA
                    || result.status() == TrangThaiChiDinhDichVu.DA_HUY) {
                applyReadOnlyMode(result.status());
                return;
            }
            if (moHinhBang.getRowCount() == 0) {
                if (chanDoanHinhAnhCheDo) {
                    ChanDoanHinhAnhKetQuaMau.dongTrong(tenDichVuThanhVien).forEach(moHinhBang::addRow);
                } else {
                    XetNghiemChiSoMau.blankEntryRowsFor(tenDichVuThanhVien,
                            thucHienCaiDat.thamChieuXetNghiem(), thucHienCaiDat.donViXetNghiem())
                            .forEach(moHinhBang::addRow);
                }
            }
            btnCanLamSangKetQuaCanLamLuu.setText("Lưu và trả kết quả");
            datCanLamSangKetQuaChoPhepSua(true);
        }, error -> {
            if (daGiaiPhong) return;
            taiTacVuNen = null;
            btnCanLamSangKetQuaCanLamLuu.setToolTipText("Không tải được cấu hình hoặc kết quả. Mở lại chỉ định để thử lại.");
            btnCanLamSangKetQuaCanLamLuu.setText("Không tải được chỉ định");
        });
    }

    // Đọc existing kết quả
    private ExistingResult readExistingResult() {
        var khoLuuTru = cacDichVuThanhVien.serviceRepository();
        var chiDinh = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ChiDinhCanLamSangHandler(khoLuuTru)).findChiDinhTheoId(maChiDinhThanhVien).orElse(null);
        if (chiDinh == null) return null;

        var caiDat = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ChiDinhCanLamSangHandler(khoLuuTru)).getCauHinhThucHienDichVu(maChiDinhThanhVien);
        var cacDongChiTiet = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ChiDinhCanLamSangHandler(khoLuuTru)).getKetQuaTheoChiDinh(maChiDinhThanhVien);
        List<Object[]> cacDong = new ArrayList<>();
        if (cacDongChiTiet != null) {
            for (var dongChiTiet : cacDongChiTiet) {
                cacDong.add(new Object[]{dongChiTiet.getTenChiSo(), dongChiTiet.getGiaTri(), dongChiTiet.getKhoangThamChieu(),
                        dongChiTiet.getDonViDo(), dongChiTiet.getDanhGia()});
            }
        }
        return new ExistingResult(chiDinh.getTrangThai(), chiDinh.getKetQua(), chiDinh.getKetLuan(),
                Objects.toString(chiDinh.getDanhSachHinhAnhUrl(), ""),
                Objects.requireNonNullElse(caiDat, ThietLapThucHienDichVu.MAC_DINH), cacDong);
    }

    // Đóng cửa sổ và giải phóng tài nguyên
    @Override
    public void dispose() {
        daGiaiPhong = true;
        if (taiTacVuNen != null) {
            taiTacVuNen.cancel(true);
            taiTacVuNen = null;
        }
        super.dispose();
    }

    // Hiển thị configuration
    public static void openCanLamSangCauHinhKetQua(Component parent, ThietLapThucHienDichVu settings) {
        if (GraphicsEnvironment.isHeadless()) return;
        var cacBanGhi = new ArrayList<String>();
        addSetting(cacBanGhi, "Đơn vị xét nghiệm", settings.donViXetNghiem());
        addSetting(cacBanGhi, "Thông tin tham chiếu", settings.thamChieuXetNghiem());
        addSetting(cacBanGhi, "Hướng dẫn nhập và trả kết quả", settings.huongDanTraKetQua());
        addSetting(cacBanGhi, "Mẫu nội dung", settings.mauNoiDungKetQua());
        addSetting(cacBanGhi, "Mẫu kết luận", settings.mauKetLuan());
        var txaCanLamSangKetQuaCanLamVanBan = new JTextArea(cacBanGhi.isEmpty() ? "Dịch vụ chưa có nội dung cấu hình CLS."
                : String.join("\n\n", cacBanGhi), 12, 54);
        txaCanLamSangKetQuaCanLamVanBan.setEditable(false);
        txaCanLamSangKetQuaCanLamVanBan.setLineWrap(true);
        txaCanLamSangKetQuaCanLamVanBan.setWrapStyleWord(true);
        txaCanLamSangKetQuaCanLamVanBan.setCaretPosition(0);
        JOptionPane.showMessageDialog(parent, new JScrollPane(txaCanLamSangKetQuaCanLamVanBan), "Cấu hình CLS", JOptionPane.PLAIN_MESSAGE);
    }

    // Thêm cài đặt
    private static void addSetting(List<String> entries, String title, String value) {
        if (!value.isBlank()) entries.add(title + "\n" + value);
    }

    // Áp dụng read chỉ mode
    private void applyReadOnlyMode(TrangThaiChiDinhDichVu status) {
        this.docDuyNhatCheDo = true;
        setTitle(TIEU_DE_XEM + " — CLS-" + maChiDinhThanhVien + " (Chỉ đọc)");
        lblCanLamSangKetQuaCanLamCheDo.setText(TIEU_DE_XEM.toUpperCase(Locale.ROOT));
        datCanLamSangKetQuaChoPhepSua(false);
        btnCanLamSangKetQuaCanLamLuu.setText(status == TrangThaiChiDinhDichVu.DA_HUY ? "Đã hủy" : "Đã trả kết quả");
    }

    // Gán kết quả cho phép sửa
    private void datCanLamSangKetQuaChoPhepSua(boolean editable) {
        tblCanLamSangKetQuaCanLam.setEnabled(editable);
        txaCanLamSangKetQuaCanLamTongHop.setEditable(editable);
        txaCanLamSangKetQuaCanLamKetLuan.setEditable(editable);
        btnCanLamSangKetQuaCanLamThemRow.setEnabled(editable);
        btnCanLamSangKetQuaCanLamXoaRow.setEnabled(editable);
        for (JLabel lblCanLamSangKetQuaCanLamLienKet2 : cacLienKetMau) lblCanLamSangKetQuaCanLamLienKet2.setEnabled(editable);
        btnCanLamSangKetQuaCanLamLuu.setEnabled(editable);
    }

    // Lưu kết quả
    public void saveCanLamSangKetQua() {
        if (daGiaiPhong || docDuyNhatCheDo || !btnCanLamSangKetQuaCanLamLuu.isEnabled()) return;
        if (tblCanLamSangKetQuaCanLam.isEditing() && !tblCanLamSangKetQuaCanLam.getCellEditor().stopCellEditing()) return;
        btnCanLamSangKetQuaCanLamLuu.setEnabled(false);

        List<XetNghiemKetQuaMatHangDauVao> cacPhanTu = new ArrayList<>();
        for (int r = 0; r < moHinhBang.getRowCount(); r++) {
            String ten = Objects.toString(moHinhBang.getValueAt(r, 0), "");
            String val = Objects.toString(moHinhBang.getValueAt(r, 1), "");
            String ref = Objects.toString(moHinhBang.getValueAt(r, 2), "");
            String donVi = Objects.toString(moHinhBang.getValueAt(r, 3), "");
            String eval = Objects.toString(moHinhBang.getValueAt(r, 4), "");
            if (!ten.isBlank() && !val.isBlank()) cacPhanTu.add(new XetNghiemKetQuaMatHangDauVao(ten, val, donVi, ref, eval));
        }

        String tongHop = txaCanLamSangKetQuaCanLamTongHop.getText().trim();
        String ketLuan = txaCanLamSangKetQuaCanLamKetLuan.getText().trim();
        if (chanDoanHinhAnhCheDo) {
            var loiKiemTra = ChanDoanHinhAnhKetQuaMau.loiTruocKhiLuu(capMauDangDung, tongHop, ketLuan,
                    cacPhanTu.stream().map(XetNghiemKetQuaMatHangDauVao::giaTri).toList());
            if (loiKiemTra.isPresent()) {
                rejectResult(loiKiemTra.get());
                return;
            }
        }
        if (cacPhanTu.isEmpty() && tongHop.isEmpty() && ketLuan.isEmpty()) {
            btnCanLamSangKetQuaCanLamLuu.setEnabled(true);
            if (isShowing()) JOptionPane.showMessageDialog(this, "Nhập kết quả trước khi lưu.");
            return;
        }

        PhanQuyenNguCanh auth = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        if (auth == null) {
            btnCanLamSangKetQuaCanLamLuu.setEnabled(true);
            if (isShowing()) JOptionPane.showMessageDialog(this, "Phiên làm việc không hợp lệ. Vui lòng đăng nhập lại.");
            return;
        }
        KiemToanTacNhanNguCanh kiemToan = new KiemToanTacNhanNguCanh(auth.idNhanVien(), auth.idVaiTro(),
                auth.maVaiTro(), auth.idCoSo(), auth.idKhoa(), "DESKTOP", UUID.randomUUID());

        new SwingWorker<List<ITieuHaoDichVuRepository.CauHinh>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected List<ITieuHaoDichVuRepository.CauHinh> doInBackground() {
                return cacDichVuThanhVien.recordResult().getConsumptionDefinition(auth, maChiDinhThanhVien);
            }
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            protected void done() {
                if (daGiaiPhong || !auth.equals(vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current())) return;
                try {
                    List<ITieuHaoDichVuRepository.CauHinh> dinhNghia = get();
                    var thucTe = HopThoaiXacNhanVatTuTieuHao.ask(KetQuaCanLamSangHopThoai.this, dinhNghia);
                    if (thucTe == null) {
                        btnCanLamSangKetQuaCanLamLuu.setEnabled(true);
                        return;
                    }
                    if (!daGiaiPhong && auth.equals(vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current())) {
                        persistResult(cacPhanTu, tongHop, ketLuan, auth, kiemToan, thucTe);
                    }
                } catch (Exception ex) {
                    btnCanLamSangKetQuaCanLamLuu.setEnabled(true);
                    if (isShowing()) JOptionPane.showMessageDialog(KetQuaCanLamSangHopThoai.this,
                            "Không tải được định mức tiêu hao: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void rejectResult(String message) {
        btnCanLamSangKetQuaCanLamLuu.setEnabled(true);
        btnCanLamSangKetQuaCanLamLuu.setToolTipText(message);
        if (isShowing() && !GraphicsEnvironment.isHeadless()) {
            JOptionPane.showMessageDialog(this, message, "Kiểm tra kết quả", JOptionPane.WARNING_MESSAGE);
        }
    }

    // Lưu vào cơ sở dữ liệu kết quả
    private void persistResult(List<XetNghiemKetQuaMatHangDauVao> items, String summary, String conclusion,
                               PhanQuyenNguCanh auth, KiemToanTacNhanNguCanh audit,
                               List<ITieuHaoDichVuRepository.SoLuongThucTe> actual) {
        RecordDichVuKetQuaCommand cmd = new RecordDichVuKetQuaCommand(maChiDinhThanhVien, summary, conclusion,
                cacHinhAnhDinhKemHienCo, items, auth, audit, actual, khoaTieuHaoThaoTac, true);
        new SwingWorker<KetQua<RecordDichVuKetQuaBienNhan>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected KetQua<RecordDichVuKetQuaBienNhan> doInBackground() {
                return cacDichVuThanhVien.recordResult().handle(cmd);
            }
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            protected void done() {
                btnCanLamSangKetQuaCanLamLuu.setEnabled(true);
                try {
                    var ketQua = get();
                    if (ketQua != null && ketQua.isSuccess()) {
                        String trangThai = ketQua.getValue().map(RecordDichVuKetQuaBienNhan::trangThaiTieuHao).orElse("PENDING");
                        String thongBaoTieuHao = switch (trangThai) {
                            case "POSTED" -> " Đã ghi tiêu hao vào kho tủ trực.";
                            case "PENDING" -> " Tiêu hao đang chờ do kho thiếu tồn.";
                            case "NO_DEFINITION" -> " Chưa có định mức tiêu hao cho dịch vụ.";
                            case "NOT_TRIGGERED" -> " Định mức của dịch vụ này dùng thời điểm kê khác.";
                            default -> "";
                        };
                        if (isShowing() && !GraphicsEnvironment.isHeadless()) JOptionPane.showMessageDialog(
                                KetQuaCanLamSangHopThoai.this,
                                "Đã lưu kết quả CLS-" + maChiDinhThanhVien + " thành công." + thongBaoTieuHao,
                                "Thành Công", JOptionPane.INFORMATION_MESSAGE);
                        if (batDaLuuHamGoiLai != null) batDaLuuHamGoiLai.run();
                        dispose();
                    } else {
                        String thongBao = ketQua == null ? "Lỗi không xác định." : ketQua.getError().map(e -> e.thongDiep()).orElse("Lỗi không xác định.");
                        if (isShowing() && !GraphicsEnvironment.isHeadless()) JOptionPane.showMessageDialog(
                                KetQuaCanLamSangHopThoai.this,
                                "Không thể lưu kết quả: " + thongBao, "Thông Báo Lỗi", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception ex) {
                    if (isShowing() && !GraphicsEnvironment.isHeadless()) JOptionPane.showMessageDialog(
                            KetQuaCanLamSangHopThoai.this,
                            "Lỗi hệ thống: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Lấy chỉ định mã định danh
    public int getOrderId() { return maChiDinhThanhVien; }
    // Lấy bệnh nhân tên
    public String getPatientName() { return tenBenhNhanThanhVien; }
    // Lấy dịch vụ tên
    public String getServiceName() { return tenDichVuThanhVien; }
    // Lấy nút lưu
    public JButton getBtnSave() { return btnCanLamSangKetQuaCanLamLuu; }
    // Lấy nút hủy
    public JButton getBtnCancel() { return btnCanLamSangKetQuaCanLamHuy; }
    // Lấy nút thêm dòng
    public JButton getBtnAddRow() { return btnCanLamSangKetQuaCanLamThemRow; }
    // Lấy nút xóa dòng
    public JButton getBtnDeleteRow() { return btnCanLamSangKetQuaCanLamXoaRow; }
    // Lấy txt tóm tắt
    public JTextArea getTxtSummary() { return txaCanLamSangKetQuaCanLamTongHop; }
    // Lấy txt mô tả
    public JTextArea getTxtDescription() { return txaCanLamSangKetQuaCanLamTongHop; }
    // Lấy txt kết luận
    public JTextArea getTxtConclusion() { return txaCanLamSangKetQuaCanLamKetLuan; }
    // Lấy bảng mô hình dữ liệu
    public DefaultTableModel getTableModel() { return moHinhBang; }
    // Lấy bảng
    public JTable getTable() { return tblCanLamSangKetQuaCanLam; }
}

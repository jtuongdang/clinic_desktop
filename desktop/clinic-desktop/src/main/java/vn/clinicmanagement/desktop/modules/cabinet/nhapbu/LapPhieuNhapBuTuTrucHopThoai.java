package vn.clinicmanagement.desktop.modules.cabinet.nhapbu;

import vn.clinicmanagement.application.cabinet.handler.TuTrucVatTuHandler;
import vn.clinicmanagement.desktop.modules.cabinet.TuTrucVatTuManHinh;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cabinet.DeXuatNhapBuTuTruc;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.*;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

/**
 * Màn hình bước 2 để lập phiếu nhập bù tủ trực
 * - Trái: danh sách bệnh nhân phát sinh nhu cầu tiêu hao cần bù (lấy thật từ CSDL) kèm checkbox, tìm kiếm, chọn theo phòng.
 * - Phải: tổng hợp vật tư / hóa chất dạng cha–con (dòng cha cho sửa SL Yêu Cầu, hiển thị SL Tồn kho cấp; dòng con là từng bệnh nhân).
 * - Khi không có nhu cầu bệnh nhân hoặc người dùng muốn nhập bù trực tiếp theo cơ số, có thể dùng nút "Nhập bù theo cơ số".
 */
final class LapPhieuNhapBuTuTrucHopThoai extends JDialog {
    private static final String TIEU_DE = "Lập phiếu nhập bù tủ trực";

    private static final Color TIEU_DE_DO = new Color(150, 22, 22);
    private static final Color DONG_DO = new Color(155, 28, 28);
    private static final Color TIM_KIEM_VANG = new Color(255, 250, 204);
    private static final Color LUU_VANG = new Color(255, 241, 180);
    private static final Color VIEN_XAM = new Color(195, 203, 214);
    private static final Color TIEU_DE_MAU_NEN = new Color(242, 245, 249);
    private static final DecimalFormat DINH_DANG_SO_LUONG = new DecimalFormat("#,##0.####");

    private final ITuTrucRepository duLieuThanhVien;
    private final Kho tuTrucThanhVien;
    private final Kho nguonKho;
    private final int maKhoaThanhVien;
    private final Runnable batDaLuu;
    private final UUID khoaThaoTac = UUID.randomUUID();
    private final String phienThanhVien;

    private final JTextField txtTuTrucLapPhieuNhapBuTimKiemTrai = new JTextField();
    private final JTextField txtTuTrucLapPhieuNhapBuTimKiemPhai = new JTextField();
    private final JLabel lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu = new JLabel("Đang tải dữ liệu nhu cầu bù và tồn kho cấp...");
    private final JButton btnTuTrucLapPhieuNhapBuTongHopThu = new JButton("Tổng Hợp Thử");
    private final JButton btnTuTrucLapPhieuNhapBuNhapBuCoSo = new JButton("Nhập bù cơ số");
    private final JButton btnTuTrucLapPhieuNhapBuChonTatCa = new JButton("✓ Chọn Tất Cả");
    private final JButton btnTuTrucLapPhieuNhapBuBoChonTatCa = new JButton("✕ Bỏ Chọn Tất Cả");
    private final JButton btnTuTrucLapPhieuNhapBuChonTheoPhongChiDinh = new JButton("☰ Chọn Theo Phòng Chỉ Định");
    private final JButton btnTuTrucLapPhieuNhapBuLuu = new JButton("Lưu");

    private final DefaultTableModel moHinhBenhNhan = new DefaultTableModel(
            new String[]{"", "Mã BN", "Tên Bệnh Nhân", "Phòng Chỉ Định", "Giới Tính", "Tuổi", "Số Thẻ BHYT"}, 0) {
        @Override public Class<?> getColumnClass(int col) { return col == 0 ? Boolean.class : String.class; }
        @Override public boolean isCellEditable(int row, int col) { return col == 0; }
    };
    private final JTable tblTuTrucLapPhieuNhapBuBenhNhan = new JTable(moHinhBenhNhan);

    private final DefaultTableModel moHinhTongHop = new DefaultTableModel(
            new String[]{"Mã Thuốc", "Tên Thuốc", "SL Yêu Cầu", "SL Tồn"}, 0) {
        @Override public boolean isCellEditable(int row, int col) {
            return col == 2 && row >= 0 && row < cacDongDaHienThiTongHop.size() && cacDongDaHienThiTongHop.get(row).isParent();
        }
    };
    private final JTable tblTuTrucLapPhieuNhapBuTongHop = new JTable(moHinhTongHop);

    private List<PatientGroup> tatCaBenhNhanCacNhom = List.of();
    private List<PatientGroup> hienThiBenhNhanCacNhom = List.of();
    private List<SummaryRow> cacDongDaHienThiTongHop = List.of();
    private List<Lo> nguonCacLo = List.of();
    private Map<Integer, BigDecimal> nguonTonKhoTheoPhanTu = Map.of();
    private Map<Integer, Lo> maPhanTuSieuDuLieuTheo = Map.of();
    private final Map<Integer, BigDecimal> tuyChinhSoLuongCacGhiDe = new LinkedHashMap<>();

    private boolean cheDoThuCong = false;
    private boolean dangCapNhatCacBang = false;
    private boolean dangLuu = false;
    private boolean daGiaiPhong = false;

    static void openTuTrucVatTuHopThoaiLapPhieuNhapBu(Window owner, ITuTrucRepository data, Kho cabinet, Kho sourceWarehouse,
                     int departmentId, Runnable onSaved) {
        if (GraphicsEnvironment.isHeadless()) return;
        LapPhieuNhapBuTuTrucHopThoai hopThoai = new LapPhieuNhapBuTuTrucHopThoai(owner, data, cabinet, sourceWarehouse,
                departmentId, onSaved);
        hopThoai.setVisible(true);
    }

    private LapPhieuNhapBuTuTrucHopThoai(Window owner, ITuTrucRepository data, Kho cabinet, Kho sourceWarehouse,
                                   int departmentId, Runnable onSaved) {
        super(owner, buildWindowTitle(), ModalityType.DOCUMENT_MODAL);
        this.duLieuThanhVien = data;
        this.tuTrucThanhVien = cabinet;
        this.nguonKho = sourceWarehouse;
        this.maKhoaThanhVien = departmentId;
        this.batDaLuu = onSaved;
        PhanQuyenNguCanh nguCanh = KhamBenhPhienNguCanh.current();
        this.phienThanhVien = nguCanh == null ? "" : nguCanh.idPhien().toString();

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { if (!dangLuu) dispose(); }
            @Override public void windowClosed(WindowEvent e) { daGiaiPhong = true; }
        });

        setContentPane(buildUi());
        Rectangle manHinh = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1340, manHinh.width - 20), Math.min(760, manHinh.height - 30));
        setLocationRelativeTo(owner);

        wireEvents();
        loadTuTrucVatTuDuLieuPhieuNhapBuTuCSDL();
    }

    private static String buildWindowTitle() {
        String nguoiDung = NguoiDungPhien.getInstance().getFullName();
        if (nguoiDung == null || nguoiDung.isBlank()) nguoiDung = "Quản Trị Hệ Thống";
        return TIEU_DE + " — Người đăng nhập: " + nguoiDung;
    }

    private JPanel buildUi() {
        JPanel pnlTuTrucLapPhieuNhapBuGoc = new JPanel(new BorderLayout());
        pnlTuTrucLapPhieuNhapBuGoc.setBackground(Color.WHITE);

        // Top toolbar
        JPanel pnlTuTrucLapPhieuNhapBuN = new JPanel(new BorderLayout(8, 0));
        pnlTuTrucLapPhieuNhapBuN.setBackground(new Color(248, 250, 252));
        pnlTuTrucLapPhieuNhapBuN.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, VIEN_XAM),
                new EmptyBorder(6, 12, 6, 14)));

        JPanel pnlTuTrucLapPhieuNhapBuNTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        pnlTuTrucLapPhieuNhapBuNTrai.setOpaque(false);
        pnlTuTrucLapPhieuNhapBuNTrai.add(new JLabel(new MenuBarsIcon()));

        styleFlatAction(btnTuTrucLapPhieuNhapBuTongHopThu, new Color(40, 128, 70));
        btnTuTrucLapPhieuNhapBuTongHopThu.setText("✓ Tổng Hợp Thử");
        pnlTuTrucLapPhieuNhapBuNTrai.add(btnTuTrucLapPhieuNhapBuTongHopThu);

        styleFlatAction(btnTuTrucLapPhieuNhapBuNhapBuCoSo, new Color(35, 95, 165));
        btnTuTrucLapPhieuNhapBuNhapBuCoSo.setToolTipText("Hiển thị toàn bộ vật tư/hóa chất còn tồn ở kho cấp để nhập bù thủ công");
        pnlTuTrucLapPhieuNhapBuNTrai.add(btnTuTrucLapPhieuNhapBuNhapBuCoSo);

        pnlTuTrucLapPhieuNhapBuN.add(pnlTuTrucLapPhieuNhapBuNTrai, BorderLayout.WEST);

        JLabel lblTuTrucLapPhieuNhapBuTieuDe = new JLabel(TIEU_DE.toUpperCase(java.util.Locale.ROOT) + " — " + tuTrucThanhVien.ten() + " → " + nguonKho.ten());
        lblTuTrucLapPhieuNhapBuTieuDe.setFont(UngDungPhongChu.TIEU_DE_THANH_VIEN.deriveFont(Font.BOLD, 15.5f));
        lblTuTrucLapPhieuNhapBuTieuDe.setForeground(TIEU_DE_DO);
        pnlTuTrucLapPhieuNhapBuN.add(lblTuTrucLapPhieuNhapBuTieuDe, BorderLayout.EAST);
        pnlTuTrucLapPhieuNhapBuGoc.add(pnlTuTrucLapPhieuNhapBuN, BorderLayout.NORTH);

        // Split pane: Left (patients) | Right (aggregated items)
        JPanel pnlTuTrucLapPhieuNhapBuTraiKhung = buildLeftPatientPane();
        JPanel pnlTuTrucLapPhieuNhapBuPhaiKhung = buildRightSummaryPane();

        JSplitPane splTuTrucLapPhieuNhapBuTach = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, pnlTuTrucLapPhieuNhapBuTraiKhung, pnlTuTrucLapPhieuNhapBuPhaiKhung);
        splTuTrucLapPhieuNhapBuTach.setResizeWeight(0.52);
        splTuTrucLapPhieuNhapBuTach.setDividerSize(5);
        splTuTrucLapPhieuNhapBuTach.setBorder(null);
        splTuTrucLapPhieuNhapBuTach.setContinuousLayout(true);
        pnlTuTrucLapPhieuNhapBuGoc.add(splTuTrucLapPhieuNhapBuTach, BorderLayout.CENTER);

        // Bottom footer
        JPanel pnlTuTrucLapPhieuNhapBuChanTrang = new JPanel(new BorderLayout(8, 0));
        pnlTuTrucLapPhieuNhapBuChanTrang.setBackground(new Color(248, 250, 252));
        pnlTuTrucLapPhieuNhapBuChanTrang.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, VIEN_XAM),
                new EmptyBorder(6, 10, 6, 10)));

        JPanel pnlTuTrucLapPhieuNhapBuChanTrangTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        pnlTuTrucLapPhieuNhapBuChanTrangTrai.setOpaque(false);
        styleFlatAction(btnTuTrucLapPhieuNhapBuChonTatCa, new Color(35, 95, 175));
        styleFlatAction(btnTuTrucLapPhieuNhapBuBoChonTatCa, new Color(185, 45, 45));
        styleFlatAction(btnTuTrucLapPhieuNhapBuChonTheoPhongChiDinh, new Color(55, 65, 80));
        pnlTuTrucLapPhieuNhapBuChanTrangTrai.add(btnTuTrucLapPhieuNhapBuChonTatCa);
        pnlTuTrucLapPhieuNhapBuChanTrangTrai.add(btnTuTrucLapPhieuNhapBuBoChonTatCa);
        pnlTuTrucLapPhieuNhapBuChanTrangTrai.add(btnTuTrucLapPhieuNhapBuChonTheoPhongChiDinh);
        pnlTuTrucLapPhieuNhapBuChanTrang.add(pnlTuTrucLapPhieuNhapBuChanTrangTrai, BorderLayout.WEST);

        lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setFont(UngDungPhongChu.NHO);
        lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setForeground(new Color(70, 82, 98));
        lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setHorizontalAlignment(SwingConstants.CENTER);
        pnlTuTrucLapPhieuNhapBuChanTrang.add(lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu, BorderLayout.CENTER);

        btnTuTrucLapPhieuNhapBuLuu.setFont(UngDungPhongChu.THAN_DAM);
        btnTuTrucLapPhieuNhapBuLuu.setIcon(new SaveIcon());
        btnTuTrucLapPhieuNhapBuLuu.setIconTextGap(8);
        btnTuTrucLapPhieuNhapBuLuu.setBackground(LUU_VANG);
        btnTuTrucLapPhieuNhapBuLuu.setOpaque(true);
        btnTuTrucLapPhieuNhapBuLuu.setBorder(new LineBorder(new Color(195, 168, 90)));
        btnTuTrucLapPhieuNhapBuLuu.setPreferredSize(new Dimension(118, 32));
        btnTuTrucLapPhieuNhapBuLuu.setFocusPainted(false);
        btnTuTrucLapPhieuNhapBuLuu.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnTuTrucLapPhieuNhapBuLuu.setEnabled(false);
        pnlTuTrucLapPhieuNhapBuChanTrang.add(btnTuTrucLapPhieuNhapBuLuu, BorderLayout.EAST);

        pnlTuTrucLapPhieuNhapBuGoc.add(pnlTuTrucLapPhieuNhapBuChanTrang, BorderLayout.SOUTH);
        return pnlTuTrucLapPhieuNhapBuGoc;
    }

    private JPanel buildLeftPatientPane() {
        JPanel pnlTuTrucLapPhieuNhapBuChua = new JPanel(new BorderLayout());
        pnlTuTrucLapPhieuNhapBuChua.setBackground(Color.WHITE);
        pnlTuTrucLapPhieuNhapBuChua.add(buildSearchBar(txtTuTrucLapPhieuNhapBuTimKiemTrai, "Tìm kiếm (Ctrl+F)"), BorderLayout.NORTH);

        configureTable(tblTuTrucLapPhieuNhapBuBenhNhan);
        tblTuTrucLapPhieuNhapBuBenhNhan.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] cacDoRong = {30, 96, 165, 155, 68, 72, 130};
        for (int i = 0; i < cacDoRong.length; i++) {
            tblTuTrucLapPhieuNhapBuBenhNhan.getColumnModel().getColumn(i).setPreferredWidth(cacDoRong[i]);
        }
        DefaultTableCellRenderer rdrTuTrucLapPhieuNhapBuDoVanBanBoVe = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tblTuTrucLapPhieuNhapBuDanhSach2, Object v, boolean sel, boolean focus, int r, int c) {
                JLabel lblTuTrucLapPhieuNhapBuThongTin = (JLabel) super.getTableCellRendererComponent(tblTuTrucLapPhieuNhapBuDanhSach2, v, sel, false, r, c);
                lblTuTrucLapPhieuNhapBuThongTin.setFont(UngDungPhongChu.NHO);
                lblTuTrucLapPhieuNhapBuThongTin.setBorder(new EmptyBorder(0, 5, 0, 5));
                if (!sel) {
                    lblTuTrucLapPhieuNhapBuThongTin.setBackground(r % 2 == 0 ? Color.WHITE : new Color(250, 251, 253));
                    lblTuTrucLapPhieuNhapBuThongTin.setForeground(DONG_DO);
                }
                return lblTuTrucLapPhieuNhapBuThongTin;
            }
        };
        for (int i = 1; i < tblTuTrucLapPhieuNhapBuBenhNhan.getColumnCount(); i++) {
            tblTuTrucLapPhieuNhapBuBenhNhan.getColumnModel().getColumn(i).setCellRenderer(rdrTuTrucLapPhieuNhapBuDoVanBanBoVe);
        }

        JScrollPane scrTuTrucLapPhieuNhapBuCuon2 = new JScrollPane(tblTuTrucLapPhieuNhapBuBenhNhan);
        scrTuTrucLapPhieuNhapBuCuon2.setBorder(new MatteBorder(1, 0, 0, 0, VIEN_XAM));
        scrTuTrucLapPhieuNhapBuCuon2.getViewport().setBackground(Color.WHITE);
        pnlTuTrucLapPhieuNhapBuChua.add(scrTuTrucLapPhieuNhapBuCuon2, BorderLayout.CENTER);
        return pnlTuTrucLapPhieuNhapBuChua;
    }

    private JPanel buildRightSummaryPane() {
        JPanel pnlTuTrucLapPhieuNhapBuChua2 = new JPanel(new BorderLayout());
        pnlTuTrucLapPhieuNhapBuChua2.setBackground(Color.WHITE);
        pnlTuTrucLapPhieuNhapBuChua2.add(buildSearchBar(txtTuTrucLapPhieuNhapBuTimKiemPhai, "Tìm kiếm (Ctrl+F)"), BorderLayout.NORTH);

        configureTable(tblTuTrucLapPhieuNhapBuTongHop);
        tblTuTrucLapPhieuNhapBuTongHop.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        tblTuTrucLapPhieuNhapBuTongHop.getColumnModel().getColumn(0).setPreferredWidth(115);
        tblTuTrucLapPhieuNhapBuTongHop.getColumnModel().getColumn(1).setPreferredWidth(295);
        tblTuTrucLapPhieuNhapBuTongHop.getColumnModel().getColumn(2).setPreferredWidth(92);
        tblTuTrucLapPhieuNhapBuTongHop.getColumnModel().getColumn(3).setPreferredWidth(92);

        DefaultTableCellRenderer rdrTuTrucLapPhieuNhapBuTongHopBoVe = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tblTuTrucLapPhieuNhapBuDanhSach, Object v, boolean sel, boolean focus, int r, int c) {
                JLabel lblTuTrucLapPhieuNhapBuThongTin2 = (JLabel) super.getTableCellRendererComponent(tblTuTrucLapPhieuNhapBuDanhSach, v, sel, false, r, c);
                boolean cha2 = r >= 0 && r < cacDongDaHienThiTongHop.size() && cacDongDaHienThiTongHop.get(r).isParent();
                lblTuTrucLapPhieuNhapBuThongTin2.setFont(cha2 ? UngDungPhongChu.NHO_DAM : UngDungPhongChu.NHO);
                lblTuTrucLapPhieuNhapBuThongTin2.setHorizontalAlignment(c >= 2 ? SwingConstants.RIGHT : SwingConstants.LEFT);
                lblTuTrucLapPhieuNhapBuThongTin2.setBorder(new EmptyBorder(0, 6, 0, 6));
                if (!sel) {
                    lblTuTrucLapPhieuNhapBuThongTin2.setBackground(cha2 ? new Color(249, 251, 255) : Color.WHITE);
                    lblTuTrucLapPhieuNhapBuThongTin2.setForeground(cha2 ? new Color(20, 28, 38) : new Color(65, 74, 88));
                }
                return lblTuTrucLapPhieuNhapBuThongTin2;
            }
        };
        for (int i = 0; i < tblTuTrucLapPhieuNhapBuTongHop.getColumnCount(); i++) {
            tblTuTrucLapPhieuNhapBuTongHop.getColumnModel().getColumn(i).setCellRenderer(rdrTuTrucLapPhieuNhapBuTongHopBoVe);
        }

        JScrollPane scrTuTrucLapPhieuNhapBuCuon = new JScrollPane(tblTuTrucLapPhieuNhapBuTongHop);
        scrTuTrucLapPhieuNhapBuCuon.setBorder(new MatteBorder(1, 0, 0, 0, VIEN_XAM));
        scrTuTrucLapPhieuNhapBuCuon.getViewport().setBackground(Color.WHITE);
        pnlTuTrucLapPhieuNhapBuChua2.add(scrTuTrucLapPhieuNhapBuCuon, BorderLayout.CENTER);
        return pnlTuTrucLapPhieuNhapBuChua2;
    }

    private JPanel buildSearchBar(JTextField txtTuTrucLapPhieuNhapBuTruong, String placeholder) {
        JPanel pnlTuTrucLapPhieuNhapBuKhung = new JPanel(new BorderLayout());
        pnlTuTrucLapPhieuNhapBuKhung.setBackground(TIM_KIEM_VANG);
        pnlTuTrucLapPhieuNhapBuKhung.setBorder(new MatteBorder(0, 0, 1, 0, VIEN_XAM));

        txtTuTrucLapPhieuNhapBuTruong.setFont(UngDungPhongChu.THAN);
        txtTuTrucLapPhieuNhapBuTruong.setBackground(TIM_KIEM_VANG);
        txtTuTrucLapPhieuNhapBuTruong.setBorder(new EmptyBorder(4, 8, 4, 6));
        txtTuTrucLapPhieuNhapBuTruong.putClientProperty("JTextField.placeholderText", placeholder);
        pnlTuTrucLapPhieuNhapBuKhung.add(txtTuTrucLapPhieuNhapBuTruong, BorderLayout.CENTER);

        JButton btnTuTrucLapPhieuNhapBuTim = new JButton("🔍");
        btnTuTrucLapPhieuNhapBuTim.setFont(UngDungPhongChu.NHO);
        btnTuTrucLapPhieuNhapBuTim.setFocusable(false);
        btnTuTrucLapPhieuNhapBuTim.setBorder(new MatteBorder(0, 1, 0, 0, VIEN_XAM));
        btnTuTrucLapPhieuNhapBuTim.setPreferredSize(new Dimension(30, 26));
        btnTuTrucLapPhieuNhapBuTim.setBackground(new Color(245, 247, 250));
        btnTuTrucLapPhieuNhapBuTim.addActionListener(e -> txtTuTrucLapPhieuNhapBuTruong.requestFocusInWindow());
        pnlTuTrucLapPhieuNhapBuKhung.add(btnTuTrucLapPhieuNhapBuTim, BorderLayout.EAST);
        return pnlTuTrucLapPhieuNhapBuKhung;
    }

    private void configureTable(JTable tblTuTrucLapPhieuNhapBuLe) {
        tblTuTrucLapPhieuNhapBuLe.setFont(UngDungPhongChu.NHO);
        tblTuTrucLapPhieuNhapBuLe.setRowHeight(24);
        tblTuTrucLapPhieuNhapBuLe.setShowGrid(true);
        tblTuTrucLapPhieuNhapBuLe.setGridColor(new Color(228, 233, 240));
        tblTuTrucLapPhieuNhapBuLe.setFillsViewportHeight(true);
        tblTuTrucLapPhieuNhapBuLe.setSelectionBackground(new Color(214, 233, 252));
        tblTuTrucLapPhieuNhapBuLe.setSelectionForeground(new Color(20, 25, 35));
        tblTuTrucLapPhieuNhapBuLe.getTableHeader().setPreferredSize(new Dimension(0, 25));
        tblTuTrucLapPhieuNhapBuLe.getTableHeader().setBackground(TIEU_DE_MAU_NEN);
        tblTuTrucLapPhieuNhapBuLe.getTableHeader().setFont(UngDungPhongChu.NHO_DAM);
    }

    private void styleFlatAction(JButton btnTuTrucLapPhieuNhapBuThaoTac, Color fg) {
        btnTuTrucLapPhieuNhapBuThaoTac.setFont(UngDungPhongChu.NHO_DAM);
        btnTuTrucLapPhieuNhapBuThaoTac.setForeground(fg);
        btnTuTrucLapPhieuNhapBuThaoTac.setContentAreaFilled(false);
        btnTuTrucLapPhieuNhapBuThaoTac.setBorder(new EmptyBorder(4, 6, 4, 6));
        btnTuTrucLapPhieuNhapBuThaoTac.setFocusPainted(false);
        btnTuTrucLapPhieuNhapBuThaoTac.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private void wireEvents() {
        // Ctrl+F focuses left search
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("ctrl F"), "focusSearch");
        getRootPane().getActionMap().put("focusSearch", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                txtTuTrucLapPhieuNhapBuTimKiemTrai.requestFocusInWindow();
                txtTuTrucLapPhieuNhapBuTimKiemTrai.selectAll();
            }
        });

        DocumentListener traiBoLoc = simpleDocListener(this::updateTuTrucVatTuBangBenhNhan);
        txtTuTrucLapPhieuNhapBuTimKiemTrai.getDocument().addDocumentListener(traiBoLoc);
        DocumentListener phaiBoLoc = simpleDocListener(this::rebuildSummaryTable);
        txtTuTrucLapPhieuNhapBuTimKiemPhai.getDocument().addDocumentListener(phaiBoLoc);

        moHinhBenhNhan.addTableModelListener(e -> {
            if (dangCapNhatCacBang || e.getColumn() != 0) return;
            int dong = e.getFirstRow();
            if (dong >= 0 && dong < hienThiBenhNhanCacNhom.size()) {
                boolean daKiemTra = Boolean.TRUE.equals(moHinhBenhNhan.getValueAt(dong, 0));
                hienThiBenhNhanCacNhom.get(dong).daChonThanhVien = daKiemTra;
                tuyChinhSoLuongCacGhiDe.clear();
                rebuildSummaryTable();
            }
        });

        moHinhTongHop.addTableModelListener(e -> {
            if (dangCapNhatCacBang || e.getColumn() != 2) return;
            int dong = e.getFirstRow();
            if (dong >= 0 && dong < cacDongDaHienThiTongHop.size() && cacDongDaHienThiTongHop.get(dong).isParent()) {
                SummaryRow sr = cacDongDaHienThiTongHop.get(dong);
                try {
                    BigDecimal val = parseQty(moHinhTongHop.getValueAt(dong, 2));
                    if (val.signum() < 0) throw new NumberFormatException();
                    tuyChinhSoLuongCacGhiDe.put(sr.maMatHangThanhVien, val);
                    lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setText("Đã điều chỉnh SL yêu cầu cho " + sr.maThanhVien + ".");
                } catch (NumberFormatException ex) {
                    lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setText("SL Yêu Cầu phải là số hợp lệ >= 0.");
                }
            }
        });

        btnTuTrucLapPhieuNhapBuChonTatCa.addActionListener(e -> {
            for (PatientGroup g : hienThiBenhNhanCacNhom) g.daChonThanhVien = true;
            tuyChinhSoLuongCacGhiDe.clear();
            updateTuTrucVatTuBangBenhNhan();
            rebuildSummaryTable();
        });
        btnTuTrucLapPhieuNhapBuBoChonTatCa.addActionListener(e -> {
            for (PatientGroup g : hienThiBenhNhanCacNhom) g.daChonThanhVien = false;
            tuyChinhSoLuongCacGhiDe.clear();
            updateTuTrucVatTuBangBenhNhan();
            rebuildSummaryTable();
        });
        btnTuTrucLapPhieuNhapBuChonTheoPhongChiDinh.addActionListener(e -> selectTuTrucVatTuTheoPhongDat());
        btnTuTrucLapPhieuNhapBuTongHopThu.addActionListener(e -> {
            rebuildSummaryTable();
            lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setText("Đã tổng hợp thử " + countRequestedItems() + " mặt hàng cần bù.");
        });
        btnTuTrucLapPhieuNhapBuNhapBuCoSo.addActionListener(e -> {
            cheDoThuCong = !cheDoThuCong;
            btnTuTrucLapPhieuNhapBuNhapBuCoSo.setText(cheDoThuCong ? "✓ Đang hiện tất cả VT kho cấp" : "Nhập bù cơ số");
            rebuildSummaryTable();
        });
        btnTuTrucLapPhieuNhapBuLuu.addActionListener(e -> sendTuTrucVatTuPhieuNhapBu());
    }

    private void loadTuTrucVatTuDuLieuPhieuNhapBuTuCSDL() {
        PhanQuyenNguCanh nguCanh = KhamBenhPhienNguCanh.current();
        if (nguCanh == null) {
            lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setText("Vui lòng đăng nhập lại.");
            return;
        }
        lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setText("Đang tải nhu cầu hao phí bệnh nhân và tồn kho cấp...");
        TuTrucVatTuManHinh.async(() -> new Object[]{
                new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachNhuCauNhapBuKhaDung(nguCanh, tuTrucThanhVien.id(), maKhoaThanhVien),
                new TuTrucVatTuHandler(duLieuThanhVien).getDanhSachLoTonKho(nguCanh, nguonKho.id())
        }, loaded -> {
            if (daGiaiPhong || !TuTrucVatTuManHinh.current(phienThanhVien)) return;
            @SuppressWarnings("unchecked")
            List<NhuCauBu> cacNhuCau = (List<NhuCauBu>) loaded[0];
            @SuppressWarnings("unchecked")
            List<Lo> tonKho = (List<Lo>) loaded[1];

            LocalDate homNay = LocalDate.now();
            nguonCacLo = tonKho.stream()
                    .filter(b -> b.phanLoaiNhapBu() != null && b.hanSuDung() != null && !b.hanSuDung().isBefore(homNay))
                    .toList();

            Map<Integer, BigDecimal> tonKhoCacTong = new LinkedHashMap<>();
            Map<Integer, Lo> sieuDuLieu = new LinkedHashMap<>();
            for (Lo b : nguonCacLo) {
                tonKhoCacTong.merge(b.idMatHang(), b.soLuong(), BigDecimal::add);
                sieuDuLieu.putIfAbsent(b.idMatHang(), b);
            }
            nguonTonKhoTheoPhanTu = tonKhoCacTong;
            maPhanTuSieuDuLieuTheo = sieuDuLieu;

            // Group demands by patient + orderingRoom
            Map<String, PatientGroup> theoBenhNhan = new LinkedHashMap<>();
            for (NhuCauBu d : cacNhuCau) {
                String maBenhNhan = safe(d.maBenhNhan()).isEmpty() ? ("HAOPHI-" + d.id()) : d.maBenhNhan().trim();
                String tenBenhNhan = safe(d.tenBenhNhan()).isEmpty() ? "Hao phí tủ trực (không gắn BN)" : d.tenBenhNhan().trim();
                String phong = safe(d.phongChiDinh());
                String khoa = maBenhNhan + "|" + phong;
                PatientGroup grp = theoBenhNhan.computeIfAbsent(khoa, k -> new PatientGroup(
                        maBenhNhan, tenBenhNhan, phong, safe(d.gioiTinh()), safe(d.tuoiDangChu()), safe(d.soTheBHYT()), true));
                grp.cacNhuCauThanhVien.add(d);
            }
            tatCaBenhNhanCacNhom = new ArrayList<>(theoBenhNhan.values());

            if (tatCaBenhNhanCacNhom.isEmpty() && !nguonTonKhoTheoPhanTu.isEmpty()) {
                cheDoThuCong = true;
                btnTuTrucLapPhieuNhapBuNhapBuCoSo.setText("✓ Đang hiện tất cả VT kho cấp");
            }

            updateTuTrucVatTuBangBenhNhan();
            rebuildSummaryTable();
            btnTuTrucLapPhieuNhapBuLuu.setEnabled(!nguonTonKhoTheoPhanTu.isEmpty());

            if (tatCaBenhNhanCacNhom.isEmpty()) {
                lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setText(nguonTonKhoTheoPhanTu.isEmpty()
                        ? "Kho cấp chưa có vật tư / hóa chất còn hạn."
                        : "Chưa có hao phí bệnh nhân chờ bù — đang hiện danh sách VT kho cấp để nhập SL Yêu Cầu.");
            } else {
                lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setText("Tìm thấy " + tatCaBenhNhanCacNhom.size() + " bệnh nhân cần bù hao phí. Kiểm tra và bấm Lưu.");
            }
        }, err -> {
            if (!daGiaiPhong) {
                lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setText("Không tải được dữ liệu: " + Objects.toString(err.getMessage(), ""));
            }
        });
    }

    private void updateTuTrucVatTuBangBenhNhan() {
        String q = safe(txtTuTrucLapPhieuNhapBuTimKiemTrai.getText()).toLowerCase(Locale.ROOT);
        List<PatientGroup> filtered = new ArrayList<>();
        for (PatientGroup g : tatCaBenhNhanCacNhom) {
            if (q.isEmpty()
                    || g.maBenhNhanThanhVien.toLowerCase(Locale.ROOT).contains(q)
                    || g.tenBenhNhanThanhVien.toLowerCase(Locale.ROOT).contains(q)
                    || g.phongChiDinh.toLowerCase(Locale.ROOT).contains(q)
                    || g.soBhytThanhVien.toLowerCase(Locale.ROOT).contains(q)) {
                filtered.add(g);
            }
        }
        hienThiBenhNhanCacNhom = filtered;
        dangCapNhatCacBang = true;
        try {
            moHinhBenhNhan.setRowCount(0);
            for (PatientGroup g : hienThiBenhNhanCacNhom) {
                moHinhBenhNhan.addRow(new Object[]{
                        g.daChonThanhVien, g.maBenhNhanThanhVien, g.tenBenhNhanThanhVien, g.phongChiDinh, g.gioiTinhThanhVien, g.vanBanTuoiThanhVien, g.soBhytThanhVien
                });
            }
        } finally {
            dangCapNhatCacBang = false;
        }
    }

    private void rebuildSummaryTable() {
        if (tblTuTrucLapPhieuNhapBuTongHop.isEditing()) tblTuTrucLapPhieuNhapBuTongHop.getCellEditor().stopCellEditing();
        String q = safe(txtTuTrucLapPhieuNhapBuTimKiemPhai.getText()).toLowerCase(Locale.ROOT);

        // Aggregate selected patient demands by itemId
        Map<Integer, List<PatientDemandLine>> cacPhanTuConTheoPhanTu = new LinkedHashMap<>();
        Map<Integer, String> maTheoPhanTu = new LinkedHashMap<>();
        Map<Integer, String> tenTheoPhanTu = new LinkedHashMap<>();

        for (PatientGroup g : tatCaBenhNhanCacNhom) {
            if (!g.daChonThanhVien) continue;
            for (NhuCauBu d : g.cacNhuCauThanhVien) {
                maTheoPhanTu.putIfAbsent(d.idMatHang(), safe(d.ma()));
                tenTheoPhanTu.putIfAbsent(d.idMatHang(), safe(d.ten()));
                cacPhanTuConTheoPhanTu.computeIfAbsent(d.idMatHang(), k -> new ArrayList<>())
                        .add(new PatientDemandLine(g, d));
            }
        }

        // If manualMode is active, include all items available in source warehouse
        if (cheDoThuCong) {
            for (Map.Entry<Integer, Lo> banGhi : maPhanTuSieuDuLieuTheo.entrySet()) {
                int maMatHang = banGhi.getKey();
                Lo sieuDuLieu = banGhi.getValue();
                maTheoPhanTu.putIfAbsent(maMatHang, safe(sieuDuLieu.ma()));
                tenTheoPhanTu.putIfAbsent(maMatHang, safe(sieuDuLieu.ten()));
                cacPhanTuConTheoPhanTu.computeIfAbsent(maMatHang, k -> new ArrayList<>());
            }
        }

        List<SummaryRow> cacDong = new ArrayList<>();
        for (Integer maMatHang : maTheoPhanTu.keySet()) {
            String ma = maTheoPhanTu.get(maMatHang);
            String ten = tenTheoPhanTu.get(maMatHang);
            if (!q.isEmpty()
                    && !ma.toLowerCase(Locale.ROOT).contains(q)
                    && !ten.toLowerCase(Locale.ROOT).contains(q)) {
                continue;
            }
            List<PatientDemandLine> cacPhanTuCon = cacPhanTuConTheoPhanTu.getOrDefault(maMatHang, List.of());
            BigDecimal nhuCauTong = cacPhanTuCon.stream()
                    .map(c -> c.demand.soLuongKhaDung())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal reqQty = tuyChinhSoLuongCacGhiDe.getOrDefault(maMatHang, nhuCauTong);
            BigDecimal khaDungTonKho = nguonTonKhoTheoPhanTu.getOrDefault(maMatHang, BigDecimal.ZERO);

            cacDong.add(SummaryRow.parent(maMatHang, ma, ten, reqQty, khaDungTonKho));
            for (PatientDemandLine ch : cacPhanTuCon) {
                String info = ch.group.tenBenhNhanThanhVien
                        + (ch.group.vanBanTuoiThanhVien.isEmpty() ? "" : " ( " + ch.group.vanBanTuoiThanhVien + " )")
                        + (ch.group.gioiTinhThanhVien.isEmpty() ? "" : " - " + ch.group.gioiTinhThanhVien);
                cacDong.add(SummaryRow.child(maMatHang, ch.group.maBenhNhanThanhVien, info, ch.demand.soLuongKhaDung()));
            }
        }

        cacDongDaHienThiTongHop = cacDong;
        dangCapNhatCacBang = true;
        try {
            moHinhTongHop.setRowCount(0);
            for (SummaryRow r : cacDongDaHienThiTongHop) {
                if (r.isParent()) {
                    moHinhTongHop.addRow(new Object[]{
                            "⊟ " + r.maThanhVien, r.tenThanhVien, formatQty(r.soLuongYeuCauThanhVien), formatQty(r.khaDungTonKhoThanhVien)
                    });
                } else {
                    moHinhTongHop.addRow(new Object[]{
                            "   └─ " + r.maThanhVien, r.tenThanhVien, formatQty(r.soLuongYeuCauThanhVien), ""
                    });
                }
            }
        } finally {
            dangCapNhatCacBang = false;
        }
    }

    private void selectTuTrucVatTuTheoPhongDat() {
        Set<String> cacPhong = new LinkedHashSet<>();
        for (PatientGroup g : tatCaBenhNhanCacNhom) {
            cacPhong.add(g.phongChiDinh.isEmpty() ? "(Không rõ phòng)" : g.phongChiDinh);
        }
        if (cacPhong.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Chưa có bệnh nhân nào trong danh sách.",
                    "Chọn Theo Phòng Chỉ Định", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String[] phongMang = cacPhong.toArray(String[]::new);
        String daChon = (String) JOptionPane.showInputDialog(
                this, "Chọn Phòng Chỉ Định muốn lấy:", "Chọn Theo Phòng Chỉ Định",
                JOptionPane.QUESTION_MESSAGE, null, phongMang, phongMang[0]);
        if (daChon == null) return;
        for (PatientGroup g : tatCaBenhNhanCacNhom) {
            String r = g.phongChiDinh.isEmpty() ? "(Không rõ phòng)" : g.phongChiDinh;
            g.daChonThanhVien = r.equals(daChon);
        }
        tuyChinhSoLuongCacGhiDe.clear();
        updateTuTrucVatTuBangBenhNhan();
        rebuildSummaryTable();
        lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setText("Đã chọn bệnh nhân thuộc phòng: " + daChon);
    }

    private int countRequestedItems() {
        int soLuong = 0;
        for (SummaryRow r : cacDongDaHienThiTongHop) {
            if (r.isParent() && r.soLuongYeuCauThanhVien != null && r.soLuongYeuCauThanhVien.signum() > 0) soLuong++;
        }
        return soLuong;
    }

    private void sendTuTrucVatTuPhieuNhapBu() {
        if (dangLuu || daGiaiPhong) return;
        if (tblTuTrucLapPhieuNhapBuTongHop.isEditing() && !tblTuTrucLapPhieuNhapBuTongHop.getCellEditor().stopCellEditing()) return;

        Map<Integer, BigDecimal> daYeuCauTheoPhanTu = new LinkedHashMap<>();
        Map<Integer, List<NhuCauBu>> daChonCacNhuCauTheoPhanTu = new LinkedHashMap<>();
        for (PatientGroup g : tatCaBenhNhanCacNhom) {
            if (!g.daChonThanhVien) continue;
            for (NhuCauBu d : g.cacNhuCauThanhVien) {
                daChonCacNhuCauTheoPhanTu.computeIfAbsent(d.idMatHang(), k -> new ArrayList<>()).add(d);
            }
        }

        for (int i = 0; i < cacDongDaHienThiTongHop.size(); i++) {
            SummaryRow sr = cacDongDaHienThiTongHop.get(i);
            if (!sr.isParent()) continue;
            BigDecimal qty;
            try {
                qty = parseQty(moHinhTongHop.getValueAt(i, 2));
                if (qty.signum() < 0 || qty.scale() > 4) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setText("SL Yêu Cầu không hợp lệ tại mã " + sr.maThanhVien + ".");
                JOptionPane.showMessageDialog(this, "SL Yêu Cầu không hợp lệ tại mã " + sr.maThanhVien + ".",
                        "Nhập Xuất Bù Tủ Trực", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (qty.signum() > 0) {
                BigDecimal khaDung = nguonTonKhoTheoPhanTu.getOrDefault(sr.maMatHangThanhVien, BigDecimal.ZERO);
                if (qty.compareTo(khaDung) > 0) {
                    String msg = "SL Yêu Cầu của " + sr.maThanhVien + " (" + formatQty(qty) + ") vượt tồn kho cấp (" + formatQty(khaDung) + ").";
                    lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setText(msg);
                    JOptionPane.showMessageDialog(this, msg, "Nhập Xuất Bù Tủ Trực", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                daYeuCauTheoPhanTu.put(sr.maMatHangThanhVien, qty);
            }
        }

        if (daYeuCauTheoPhanTu.isEmpty()) {
            lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setText("Chưa có vật tư nào có SL Yêu Cầu > 0 để lưu.");
            JOptionPane.showMessageDialog(this, "Vui lòng chọn ít nhất một bệnh nhân hoặc nhập SL Yêu Cầu > 0.",
                    "Nhập Xuất Bù Tủ Trực", JOptionPane.WARNING_MESSAGE);
            return;
        }

        PhanQuyenNguCanh nguCanh = KhamBenhPhienNguCanh.current();
        if (nguCanh == null) {
            lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setText("Phiên đăng nhập không hợp lệ.");
            return;
        }

        List<DongYeuCau> cacDongChiTiet = DeXuatNhapBuTuTruc.allocate(daYeuCauTheoPhanTu, daChonCacNhuCauTheoPhanTu);
        String ghiChu = "Nhập xuất bù tủ trực: " + tuTrucThanhVien.ten() + " <= " + nguonKho.ten();
        YeuCau yeuCau = new YeuCau(tuTrucThanhVien.id(), nguonKho.id(), ghiChu, cacDongChiTiet, nguCanh, khoaThaoTac, maKhoaThanhVien);

        dangLuu = true;
        btnTuTrucLapPhieuNhapBuLuu.setEnabled(false);
        lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setText("Đang lưu phiếu yêu cầu nhập bù vào CSDL...");
        TuTrucVatTuManHinh.async(() -> new TuTrucVatTuHandler(duLieuThanhVien).createYeuCauNhapBuTuTruc(yeuCau), result -> {
            if (daGiaiPhong || !TuTrucVatTuManHinh.current(phienThanhVien)) return;
            if (result != null && result.isSuccess()) {
                dispose();
                if (batDaLuu != null) batDaLuu.run();
                return;
            }
            dangLuu = false;
            btnTuTrucLapPhieuNhapBuLuu.setEnabled(true);
            String err = result == null ? "Không lưu được yêu cầu nhập bù."
                    : result.getError().map(e -> e.thongDiep()).orElse("Không lưu được yêu cầu nhập bù.");
            lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setText(err);
            JOptionPane.showMessageDialog(this, err, "Nhập Xuất Bù Tủ Trực", JOptionPane.ERROR_MESSAGE);
        }, err -> {
            if (!daGiaiPhong) {
                dangLuu = false;
                btnTuTrucLapPhieuNhapBuLuu.setEnabled(true);
                lblTuTrucLapPhieuNhapBuDangTaiDuLieuNhu.setText("Lỗi kết nối khi lưu yêu cầu.");
                JOptionPane.showMessageDialog(this, "Không xác nhận được kết quả lưu: " + err.getMessage(),
                        "Nhập Xuất Bù Tủ Trực", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private static BigDecimal parseQty(Object value) {
        String s = Objects.toString(value, "0").trim().replace(",", "");
        if (s.isEmpty()) return BigDecimal.ZERO;
        return new BigDecimal(s);
    }

    private static String formatQty(BigDecimal value) {
        if (value == null) return "0";
        return DINH_DANG_SO_LUONG.format(value);
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private static DocumentListener simpleDocListener(Runnable action) {
        return new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { action.run(); }
            @Override public void removeUpdate(DocumentEvent e) { action.run(); }
            @Override public void changedUpdate(DocumentEvent e) { action.run(); }
        };
    }

    private static final class PatientGroup {
        final String maBenhNhanThanhVien;
        final String tenBenhNhanThanhVien;
        final String phongChiDinh;
        final String gioiTinhThanhVien;
        final String vanBanTuoiThanhVien;
        final String soBhytThanhVien;
        final List<NhuCauBu> cacNhuCauThanhVien = new ArrayList<>();
        boolean daChonThanhVien;

        PatientGroup(String patientCode, String patientName, String orderingRoom,
                     String gender, String ageText, String bhytNumber, boolean selected) {
            this.maBenhNhanThanhVien = patientCode;
            this.tenBenhNhanThanhVien = patientName;
            this.phongChiDinh = orderingRoom;
            this.gioiTinhThanhVien = gender;
            this.vanBanTuoiThanhVien = ageText;
            this.soBhytThanhVien = bhytNumber;
            this.daChonThanhVien = selected;
        }
    }

    private record PatientDemandLine(PatientGroup group, NhuCauBu demand) {}

    private static final class SummaryRow {
        final boolean chaThanhVien;
        final int maMatHangThanhVien;
        final String maThanhVien;
        final String tenThanhVien;
        final BigDecimal soLuongYeuCauThanhVien;
        final BigDecimal khaDungTonKhoThanhVien;

        private SummaryRow(boolean parent, int itemId, String code, String name, BigDecimal requestedQty, BigDecimal availableStock) {
            this.chaThanhVien = parent;
            this.maMatHangThanhVien = itemId;
            this.maThanhVien = code;
            this.tenThanhVien = name;
            this.soLuongYeuCauThanhVien = requestedQty;
            this.khaDungTonKhoThanhVien = availableStock;
        }

        static SummaryRow parent(int itemId, String code, String name, BigDecimal req, BigDecimal stock) {
            return new SummaryRow(true, itemId, code, name, req, stock);
        }

        static SummaryRow child(int itemId, String code, String name, BigDecimal qty) {
            return new SummaryRow(false, itemId, code, name, qty, null);
        }

        boolean isParent() { return chaThanhVien; }
    }

    private static final class MenuBarsIcon implements Icon {
        @Override public int getIconWidth() { return 20; }
        @Override public int getIconHeight() { return 16; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            g.setColor(new Color(72, 118, 175));
            g.fillRect(x, y + 1, 20, 3);
            g.fillRect(x, y + 6, 20, 3);
            g.fillRect(x, y + 11, 20, 3);
        }
    }

    private static final class SaveIcon implements Icon {
        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 18; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(122, 108, 175));
            g2.fillRoundRect(x + 1, y + 1, 16, 16, 3, 3);
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 4, y + 2, 10, 5);
            g2.fillRect(x + 4, y + 10, 10, 6);
            g2.dispose();
        }
    }
}

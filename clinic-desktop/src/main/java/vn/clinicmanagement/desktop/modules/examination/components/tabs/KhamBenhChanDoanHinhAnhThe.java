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
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhCanLamSangInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhCanLamSangXemTruocKhung;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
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
    private JButton btnKhamBenhChanDoanHinhAnhInPhieu;
    private JButton btnKhamBenhChanDoanHinhAnhHuyPhieu;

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
        pnlKhamBenhChanDoanHinhAnhVungLamViecGiua.add(buildTableSection(), BorderLayout.CENTER);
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

        JScrollPane scrKhamBenhChanDoanHinhAnhVungCuon = new JScrollPane(tblKhamBenhChanDoanHinhAnh);
        scrKhamBenhChanDoanHinhAnhVungCuon.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, new Color(205, 214, 226)));
        scrKhamBenhChanDoanHinhAnhVungCuon.getViewport().setBackground(Color.WHITE);
        return scrKhamBenhChanDoanHinhAnhVungCuon;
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
                var tatCaCacChiDinh = ketQua.valueOrThrow();
                return chanDoanHinhAnh ? locKhamBenhChanDoanHinhAnhTheoTuKhoa(tatCaCacChiDinh) : locKhamBenhChanDoanHinhAnhTheoChuyenKhoa(tatCaCacChiDinh);
            }

            @Override protected void done() {
                if (taiTacVuNen != this || isCancelled()) return;
                taiTacVuNen = null;
                if (!auth.equals(KhamBenhPhienNguCanh.current())) return;
                try {
                    var cacChiDinh = get();
                    daTaiCho = auth;
                    applyLoadedOrders(cacChiDinh);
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
    }

    // Hiển thị trống trạng thái
    private void renderEmptyState() {
        daHienThiCacChiDinh = List.of();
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

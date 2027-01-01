package vn.clinicmanagement.desktop.modules.pharmacy.phieu;

import vn.clinicmanagement.application.inventory.handler.DanhSachNhaThuocHandler;
import vn.clinicmanagement.application.prescription.handler.DonThuocTraCuuHandler;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.Phieu;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.DonThuocChoCap;
import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.desktop.modules.pharmacy.thuoc.CayDanhMucKhoThuoc;
import vn.clinicmanagement.desktop.modules.pharmacy.giaodien.NhaThuocBieuTuong;

import vn.clinicmanagement.application.inventory.dispense.CapPhatDonThuocHandler;

import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.NhaThuocPhieuRepository;

import vn.clinicmanagement.desktop.modules.pharmacy.thuoc.CayDanhMucKhoThuoc.CategoryFilter;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.dispense.DispenseDonThuocCommand;
import vn.clinicmanagement.application.inventory.dispense.DispenseDonThuocBienNhan;
import vn.clinicmanagement.application.inventory.get.GetTonKhoKhaDungQuery;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository;
import vn.clinicmanagement.application.inventory.dto.TonKhoKhaDungDTO;
import vn.clinicmanagement.application.prescription.approve.ApproveDonThuocCommand;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.pharmacy.NhaThuocCompositionRoot;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;
import vn.clinicmanagement.domain.prescription.ChiTietDonThuoc;
import vn.clinicmanagement.domain.prescription.DonThuoc;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Bảng dữ liệu danh sách phiếu kho dược / vật tư / đơn thuốc chờ cấp phát.
 * Khớp 100% giao diện HIS EHC:
 * - Thanh tìm kiếm vàng nhạt "Tìm kiếm (Ctrl+F)" và icon kính lúp.
 * - 9 cột dữ liệu chuẩn HIS với vạch kẻ ô DataGridView tràn màn hình.
 * - Cột "Trạng Thái Phiếu" có chấm tròn đỏ 🔴 và badge bo góc sinh động.
 * - 2 phím cuộn nhanh nổi bên phải (Nút tam giác xám tròn Lên / Xuống).
 * - Đấu nối Clean Architecture Handlers với SwingWorker không block EDT.
 */
public class DanhSachPhieuKhoThuocKhung extends JPanel {

    private INhaThuocDanhSachRepository dangHoatDongDoc;
    private INhaThuocDanhSachRepository.NgayLoc ngayBoLocCheDo=INhaThuocDanhSachRepository.NgayLoc.TONG_HOP;
    private java.time.LocalDateTime tuNgayThanhVien=java.time.LocalDate.now().minusDays(29).atStartOfDay(),denNgayThanhVien=java.time.LocalDate.now().plusDays(1).atStartOfDay();
    private String trangThaiBoLocThanhVien="ALL";
    private boolean dangHoatDongCacCotDaChiDinh;
    // Lọc trạng thái
    public void locNhaThuocDanhSachPhieuTheoTrangThai(String status){trangThaiBoLocThanhVien=status;applyCurrentFilter();}
    private List<Phieu> dangHoatDongCacPhieu=List.of();
    private final java.util.concurrent.atomic.AtomicLong taiTrinhTu=new java.util.concurrent.atomic.AtomicLong();
    // Gán live read
    public void setLiveRead(INhaThuocDanhSachRepository read){dangHoatDongDoc=read;}
    // Gán ngày khoảng thời gian
    public void datNhaThuocDanhSachPhieuKhoangNgay(java.time.LocalDateTime from,java.time.LocalDateTime to){tuNgayThanhVien=from;denNgayThanhVien=to;}
    // Gán ngày bộ lọc mode
    public void datNhaThuocDanhSachPhieuCheDoLocNgay(INhaThuocDanhSachRepository.NgayLoc mode){ngayBoLocCheDo=mode!=null?mode:INhaThuocDanhSachRepository.NgayLoc.TONG_HOP;}
    public static class TicketRow {
        public final int id;
        public final String loaiThanhVien; // "NHAP_KHO", "XUAT_KHO", "DON_THUOC"
        public final String trangThaiThanhVien2; // "Đã nhập kho", "Đã xuất kho", "Chờ cấp phát", "Đã cấp phát"
        public final String ngayDaTao;
        public final String ngayChiDinhThanhVien;
        public final String maThanhVien;
        public final String maThamChieuThanhVien;
        public final String phieuLoaiHienThi;
        public final String dichBenhNhan;
        public final String khoaThanhVien;
        public final String viTriThanhVien;
        public final int maKhoThanhVien;
        public final Integer maDonThuocThanhVien;
        public final boolean laDonThuoc;
        /** Ghi chú trên đơn, gồm cả cảnh báo dị ứng hoặc trùng thuốc mà bác sĩ đã chấp nhận. */
        public final String ghiChuDon;

        public TicketRow(int id, String type, String status, String createdDate, String orderDate,
                         String code, String refCode, String ticketTypeDisplay, String targetPatient,
                         String department, String location, int warehouseId, Integer prescriptionId,
                         boolean isPrescription) {
            this(id, type, status, createdDate, orderDate, code, refCode, ticketTypeDisplay, targetPatient,
                    department, location, warehouseId, prescriptionId, isPrescription, "");
        }

        /** Phần nối vào câu hỏi xác nhận cấp phát; rỗng khi đơn không có ghi chú. */
        String loiNhacGhiChu() {
            if (ghiChuDon.isBlank()) return "";
            return "\n\nGHI CHÚ TRÊN ĐƠN, hãy đọc trước khi giao thuốc:\n" + ghiChuDon.trim().replaceAll("(.{1,90})(\\s+|$)", "$1\n").stripTrailing();
        }

        public TicketRow(int id, String type, String status, String createdDate, String orderDate,
                         String code, String refCode, String ticketTypeDisplay, String targetPatient,
                         String department, String location, int warehouseId, Integer prescriptionId,
                         boolean isPrescription, String note) {
            this.ghiChuDon = note == null ? "" : note;
            this.id = id;
            this.loaiThanhVien = type;
            this.trangThaiThanhVien2 = status;
            this.ngayDaTao = createdDate;
            this.ngayChiDinhThanhVien = orderDate;
            this.maThanhVien = code;
            this.maThamChieuThanhVien = refCode;
            this.phieuLoaiHienThi = ticketTypeDisplay;
            this.dichBenhNhan = targetPatient;
            this.khoaThanhVien = department;
            this.viTriThanhVien = location;
            this.maKhoThanhVien = warehouseId;
            this.maDonThuocThanhVien = prescriptionId;
            this.laDonThuoc = isPrescription;
        }
    }

    private final NhaThuocCompositionRoot.Services cacDichVuThanhVien;
    private CayDanhMucKhoThuoc cmpNhaThuocDanhSachPhieuKhoDanhMucCay;
    private CategoryFilter hienTaiBoLoc = new CategoryFilter(null, CategoryFilter.TAT_CA_THANH_VIEN);

    private final List<TicketRow> tatCaCacPhieu = new ArrayList<>();
    private final List<TicketRow> cacDongDaHienThi = new ArrayList<>();

    private final JTable tblNhaThuocDanhSachPhieuKho;
    private final DefaultTableModel moHinhBang;
    private final JScrollPane scrNhaThuocDanhSachPhieuKhoVien2;
    private final JTextField txtNhaThuocDanhSachPhieuKhoTimKiem;
    private final JButton btnNhaThuocDanhSachPhieuKhoNoiLen;
    private final JButton btnNhaThuocDanhSachPhieuKhoNoiXuong;

    public DanhSachPhieuKhoThuocKhung() {
        this(NhaThuocCompositionRoot.createDefault());
    }

    public DanhSachPhieuKhoThuocKhung(NhaThuocCompositionRoot.Services services) {this(services,null);}
    public DanhSachPhieuKhoThuocKhung(NhaThuocCompositionRoot.Services services,INhaThuocDanhSachRepository read) {
        dangHoatDongDoc=read;
        this.cacDichVuThanhVien = Objects.requireNonNull(services, "services");
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        // --- 1. THANH TÌM KIẾM VÀNG NHẠT (Ctrl+F) ---
        JPanel pnlNhaThuocDanhSachPhieuKhoTimKiem = new JPanel(new BorderLayout());
        pnlNhaThuocDanhSachPhieuKhoTimKiem.setPreferredSize(new Dimension(800, 26));
        pnlNhaThuocDanhSachPhieuKhoTimKiem.setBackground(new Color(255, 254, 198)); // Nền vàng nhạt đặc trưng EHC
        pnlNhaThuocDanhSachPhieuKhoTimKiem.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(221, 217, 157)));

        txtNhaThuocDanhSachPhieuKhoTimKiem = new JTextField("Tìm kiếm (Ctrl+F)");
        txtNhaThuocDanhSachPhieuKhoTimKiem.setFont(UngDungPhongChu.THAN);
        txtNhaThuocDanhSachPhieuKhoTimKiem.setForeground(new Color(90, 90, 90));
        txtNhaThuocDanhSachPhieuKhoTimKiem.setOpaque(false);
        txtNhaThuocDanhSachPhieuKhoTimKiem.setBorder(new EmptyBorder(2, 8, 2, 8));

        txtNhaThuocDanhSachPhieuKhoTimKiem.addFocusListener(new java.awt.event.FocusAdapter() {
            // Xử lý khi ô nhập nhận tiêu điểm
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                if ("Tìm kiếm (Ctrl+F)".equals(txtNhaThuocDanhSachPhieuKhoTimKiem.getText())) {
                    txtNhaThuocDanhSachPhieuKhoTimKiem.setText("");
                    txtNhaThuocDanhSachPhieuKhoTimKiem.setForeground(Color.BLACK);
                }
            }

            // Xử lý khi ô nhập mất tiêu điểm
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                if (txtNhaThuocDanhSachPhieuKhoTimKiem.getText().trim().isEmpty()) {
                    txtNhaThuocDanhSachPhieuKhoTimKiem.setText("Tìm kiếm (Ctrl+F)");
                    txtNhaThuocDanhSachPhieuKhoTimKiem.setForeground(new Color(90, 90, 90));
                }
            }
        });

        txtNhaThuocDanhSachPhieuKhoTimKiem.addKeyListener(new KeyAdapter() {
            // Xử lý khi người dùng thả phím
            @Override
            public void keyReleased(KeyEvent e) {
                applyCurrentFilter();
            }
        });

        // Nút kính lúp bên phải thanh tìm kiếm
        JPanel pnlNhaThuocDanhSachPhieuKhoTimKiemBieuTuongHop = new JPanel(new GridBagLayout());
        pnlNhaThuocDanhSachPhieuKhoTimKiemBieuTuongHop.setOpaque(false);
        pnlNhaThuocDanhSachPhieuKhoTimKiemBieuTuongHop.setPreferredSize(new Dimension(28, 26));
        pnlNhaThuocDanhSachPhieuKhoTimKiemBieuTuongHop.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(221, 217, 157)));
        JLabel lblNhaThuocDanhSachPhieuKhoTimKiemBieuTuong = new JLabel(NhaThuocBieuTuong.createSearchIcon());
        lblNhaThuocDanhSachPhieuKhoTimKiemBieuTuong.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblNhaThuocDanhSachPhieuKhoTimKiemBieuTuong.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                applyCurrentFilter();
            }
        });
        pnlNhaThuocDanhSachPhieuKhoTimKiemBieuTuongHop.add(lblNhaThuocDanhSachPhieuKhoTimKiemBieuTuong);

        pnlNhaThuocDanhSachPhieuKhoTimKiem.add(txtNhaThuocDanhSachPhieuKhoTimKiem, BorderLayout.CENTER);
        pnlNhaThuocDanhSachPhieuKhoTimKiem.add(pnlNhaThuocDanhSachPhieuKhoTimKiemBieuTuongHop, BorderLayout.EAST);
        add(pnlNhaThuocDanhSachPhieuKhoTimKiem, BorderLayout.NORTH);

        // --- 2. BẢNG DỮ LIỆU 9 CỘT CHUẨN HIS ---
        String[] cacCot = {
                "Trạng Thái Phiếu",
                "Ngày Tạo",
                "Ngày Y Lệnh",
                "Mã Phiếu",
                "Mã Phiếu Th...",
                "Loại Phiếu",
                "Đối Tượng BN",
                "Khoa Lập Phiếu",
                "Nơi Lập Phiếu"
        };

        moHinhBang = new DefaultTableModel(cacCot, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblNhaThuocDanhSachPhieuKho = new JTable(moHinhBang) {
            @Override public Component prepareRenderer(javax.swing.table.TableCellRenderer renderer,int row,int column){
                Component o=super.prepareRenderer(renderer,row,column);
                boolean cancelled=row<cacDongDaHienThi.size()&&"Đã hủy".equals(cacDongDaHienThi.get(row).trangThaiThanhVien2);
                var cacThuocTinh=new java.util.HashMap<java.awt.font.TextAttribute,Object>(getFont().getAttributes());
                if(cancelled)cacThuocTinh.put(java.awt.font.TextAttribute.STRIKETHROUGH,java.awt.font.TextAttribute.STRIKETHROUGH_ON);
                o.setFont(getFont().deriveFont(cacThuocTinh));if(!isRowSelected(row))o.setForeground(cancelled?Color.RED:Color.BLACK);
                return o;
            }
            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int soLuongDong = getRowCount();
                int chieuCaoDong = getRowHeight();
                int chieuCaoBang = soLuongDong * chieuCaoDong;
                int chieuCaoKhungHienThi = getHeight();

                if (chieuCaoBang < chieuCaoKhungHienThi) {
                    g.setColor(getGridColor());
                    for (int y = chieuCaoBang; y < chieuCaoKhungHienThi; y += chieuCaoDong) {
                        g.drawLine(0, y, getWidth(), y);
                    }

                    int x = 0;
                    for (int col = 0; col < getColumnCount(); col++) {
                        x += getColumnModel().getColumn(col).getWidth();
                        g.drawLine(x - 1, chieuCaoBang, x - 1, chieuCaoKhungHienThi);
                    }
                }
            }
        };

        tblNhaThuocDanhSachPhieuKho.setRowHeight(24);
        tblNhaThuocDanhSachPhieuKho.setFillsViewportHeight(true);
        tblNhaThuocDanhSachPhieuKho.setFont(UngDungPhongChu.THAN);
        tblNhaThuocDanhSachPhieuKho.setShowGrid(true);
        tblNhaThuocDanhSachPhieuKho.setGridColor(new Color(226, 231, 237));
        tblNhaThuocDanhSachPhieuKho.setSelectionBackground(new Color(16, 104, 188));
        tblNhaThuocDanhSachPhieuKho.setSelectionForeground(Color.WHITE);
        tblNhaThuocDanhSachPhieuKho.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        // Đầu trang. bảng
        JTableHeader thdNhaThuocDanhSachPhieuKhoTieuDe = tblNhaThuocDanhSachPhieuKho.getTableHeader();
        thdNhaThuocDanhSachPhieuKhoTieuDe.setPreferredSize(new Dimension(100, 26));
        thdNhaThuocDanhSachPhieuKhoTieuDe.setFont(UngDungPhongChu.THAN_DAM);
        thdNhaThuocDanhSachPhieuKhoTieuDe.setBackground(new Color(235, 240, 246));
        thdNhaThuocDanhSachPhieuKhoTieuDe.setForeground(new Color(30, 40, 50));
        thdNhaThuocDanhSachPhieuKhoTieuDe.setReorderingAllowed(false);

        // Đặt độ rộng các cột
        int[] cacDoRong = {145, 130, 110, 85, 95, 95, 105, 135, 220};
        for (int i = 0; i < cacDoRong.length && i < tblNhaThuocDanhSachPhieuKho.getColumnCount(); i++) {
            tblNhaThuocDanhSachPhieuKho.getColumnModel().getColumn(i).setPreferredWidth(cacDoRong[i]);
        }

        // Custom renderer cho cột "Trạng Thái Phiếu"
        tblNhaThuocDanhSachPhieuKho.getColumnModel().getColumn(0).setCellRenderer(new TicketStatusCellRenderer());

        // Renderer cho các cột ngày tháng, mã phiếu (căn giữa)
        DefaultTableCellRenderer rdrNhaThuocDanhSachPhieuKhoGiuaBoVe = new DefaultTableCellRenderer();
        rdrNhaThuocDanhSachPhieuKhoGiuaBoVe.setHorizontalAlignment(SwingConstants.CENTER);
        tblNhaThuocDanhSachPhieuKho.getColumnModel().getColumn(1).setCellRenderer(rdrNhaThuocDanhSachPhieuKhoGiuaBoVe);
        tblNhaThuocDanhSachPhieuKho.getColumnModel().getColumn(2).setCellRenderer(rdrNhaThuocDanhSachPhieuKhoGiuaBoVe);
        tblNhaThuocDanhSachPhieuKho.getColumnModel().getColumn(3).setCellRenderer(rdrNhaThuocDanhSachPhieuKhoGiuaBoVe);

        // Context menu và tương tác nhấp đúp
        tblNhaThuocDanhSachPhieuKho.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    int dong = tblNhaThuocDanhSachPhieuKho.getSelectedRow();
                    if (dong >= 0 && dong < cacDongDaHienThi.size()) {
                        TicketRow tr = cacDongDaHienThi.get(dong);
                        openNhaThuocDanhSachPhieuChiTiet(tr);
                    }
                }
            }

            // Xử lý khi người dùng giữ chuột
            @Override
            public void mousePressed(MouseEvent e) {
                maybeShowContextMenu(e);
            }

            // Xử lý khi người dùng thả chuột
            @Override
            public void mouseReleased(MouseEvent e) {
                maybeShowContextMenu(e);
            }
        });

        scrNhaThuocDanhSachPhieuKhoVien2 = new JScrollPane(tblNhaThuocDanhSachPhieuKho);
        scrNhaThuocDanhSachPhieuKhoVien2.setColumnHeaderView(tblNhaThuocDanhSachPhieuKho.getTableHeader());
        scrNhaThuocDanhSachPhieuKhoVien2.setBorder(BorderFactory.createEmptyBorder());
        scrNhaThuocDanhSachPhieuKhoVien2.getViewport().setBackground(Color.WHITE);

        // --- 3. KHUNG NỔI CHỨA 2 PHÍM CUỘN TRÒN LÊN / XUỐNG (FLOATING SCROLL) ---
        JLayeredPane lypNhaThuocDanhSachPhieuKhoPhanLop = new JLayeredPane();
        lypNhaThuocDanhSachPhieuKhoPhanLop.setLayout(new LayoutManager() {
            // Thêm bố cục thành phần giao diện
            @Override
            public void addLayoutComponent(String name, Component comp) {}
            // Xóa bố cục thành phần giao diện
            @Override
            public void removeLayoutComponent(Component comp) {}
            // Xử lý mặc định bố cục kích thước
            @Override
            public Dimension preferredLayoutSize(Container parent) {
                return scrNhaThuocDanhSachPhieuKhoVien2.getPreferredSize();
            }
            // Xử lý minimum bố cục kích thước
            @Override
            public Dimension minimumLayoutSize(Container parent) {
                return scrNhaThuocDanhSachPhieuKhoVien2.getMinimumSize();
            }
            // Sắp xếp bố cục khung chứa
            @Override
            public void layoutContainer(Container parent) {
                int w = parent.getWidth();
                int h = parent.getHeight();
                scrNhaThuocDanhSachPhieuKhoVien2.setBounds(0, 0, w, h);

                int btnW = 46;
                int btnH = 42;
                int btnX = Math.max(10, w - btnW - 12);
                int btnY = Math.max(10, (h / 2) - btnH - 10);

                btnNhaThuocDanhSachPhieuKhoNoiLen.setBounds(btnX, btnY, btnW, btnH);
                btnNhaThuocDanhSachPhieuKhoNoiXuong.setBounds(btnX, btnY + btnH + 6, btnW, btnH);
            }
        });

        btnNhaThuocDanhSachPhieuKhoNoiLen = createFloatingScrollButton(NhaThuocBieuTuong.createChevronUpIcon(), true);
        btnNhaThuocDanhSachPhieuKhoNoiXuong = createFloatingScrollButton(NhaThuocBieuTuong.createChevronDownIcon(), false);

        lypNhaThuocDanhSachPhieuKhoPhanLop.add(scrNhaThuocDanhSachPhieuKhoVien2, JLayeredPane.DEFAULT_LAYER);
        // Cuộn bằng thanh cuộn chuẩn để không che dữ liệu phiếu.


        add(lypNhaThuocDanhSachPhieuKhoPhanLop, BorderLayout.CENTER);

        // Nạp dữ liệu
        loadNhaThuocDanhSachPhieu();
    }

    // Lấy các dịch vụ
    public NhaThuocCompositionRoot.Services getServices() {
        return cacDichVuThanhVien;
    }

    // Gán nhóm danh mục cây danh mục khung
    public void setCategoryTreePanel(CayDanhMucKhoThuoc cmpNhaThuocDanhSachPhieuKhoDanhMucTreeKhung) {
        this.cmpNhaThuocDanhSachPhieuKhoDanhMucCay = cmpNhaThuocDanhSachPhieuKhoDanhMucTreeKhung;
        updateCategoryCounts();
    }

    // Lấy nhóm danh mục cây danh mục khung
    public CayDanhMucKhoThuoc getCategoryTreePanel() {
        return cmpNhaThuocDanhSachPhieuKhoDanhMucCay;
    }

    // Lấy hiện tại bộ lọc
    public CategoryFilter getCurrentFilter() {
        return hienTaiBoLoc;
    }

    // Lấy bảng
    public JTable getTable() {
        return tblNhaThuocDanhSachPhieuKho;
    }

    // Lấy bảng mô hình dữ liệu
    public DefaultTableModel getTableModel() {
        return moHinhBang;
    }

    // Lấy txt tìm kiếm
    public JTextField getTxtSearch() {
        return txtNhaThuocDanhSachPhieuKhoTimKiem;
    }

    // Lấy tất cả các phiếu
    public List<TicketRow> getAllTickets() {
        return tatCaCacPhieu;
    }

    // Lấy displayed các dòng
    public List<TicketRow> getDisplayedRows() {
        return cacDongDaHienThi;
    }

    // Lọc danh sách theo điều kiện đang chọn
    public void locNhaThuocDanhSachPhieuTheoBoLoc(CategoryFilter filter) {
        trangThaiBoLocThanhVien="ALL";
        this.hienTaiBoLoc = filter != null ? filter : new CategoryFilter(null, CategoryFilter.TAT_CA_THANH_VIEN);
        applyCurrentFilter();
    }

    // Tìm kiếm theo từ khóa
    public void findNhaThuocDanhSachPhieuTheoTuKhoa(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            txtNhaThuocDanhSachPhieuKhoTimKiem.setText("");
            txtNhaThuocDanhSachPhieuKhoTimKiem.setForeground(new Color(90, 90, 90));
        } else {
            txtNhaThuocDanhSachPhieuKhoTimKiem.setText(keyword.trim());
            txtNhaThuocDanhSachPhieuKhoTimKiem.setForeground(Color.BLACK);
        }
        applyCurrentFilter();
    }

    // Lọc theo phiếu mã
    public void locNhaThuocDanhSachPhieuTheoMaPhieu(String code) {
        findNhaThuocDanhSachPhieuTheoTuKhoa(code);
    }

    // Tải mẫu dữ liệu
    public void loadSampleData() {
        loadNhaThuocDanhSachPhieu();
    }

    // Tải dữ liệu từ hệ thống lên giao diện
    public void loadNhaThuocDanhSachPhieu() {
        if(dangHoatDongDoc!=null){loadLiveData();return;}
        SwingWorker<List<TicketRow>, Void> tacVuNen = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<TicketRow> doInBackground() {
                List<TicketRow> danhSach = new ArrayList<>();
                if (!GraphicsEnvironment.isHeadless()) {
                    for (var dong : vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getNhaThuocPhieuDocHandler()).getDanhSachPhieuKhoNhaThuoc()) {
                        danhSach.add(new TicketRow(dong.id(), dong.type(), dong.status(), dong.created(), dong.orderDate(),
                                dong.code(), dong.visitCode(), dong.description(), dong.patientOrSource(), dong.department(),
                                dong.warehouse(), dong.warehouseId(), dong.prescriptionId(), dong.dispensable()));
                    }
                }

                // Fallback nếu CSDL chưa có dữ liệu hoặc offline
                if (danhSach.isEmpty()) {
                    if (cacDichVuThanhVien != null && cacDichVuThanhVien.prescriptionRepository() != null) {
                        List<DonThuoc> rxs = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new DonThuocTraCuuHandler(cacDichVuThanhVien.prescriptionRepository(), cacDichVuThanhVien.khoRepository())).getTatCaDonThuoc();
                        for (DonThuoc dt : rxs) {
                            String st = (dt.getTrangThai() == TrangThaiDonThuoc.DA_DUYET) ? "Chờ cấp phát" : "Đã cấp phát";
                            danhSach.add(new TicketRow(
                                    dt.getId() != null ? dt.getId() : 1,
                                    "DON_THUOC",
                                    st,
                                    "10:00 14/09/2021",
                                    "2021-09-14",
                                    "DT-00" + (dt.getId() != null ? dt.getId() : 1),
                                    "LK-" + dt.getMaLuotKham(),
                                    "Đơn ngoại trú",
                                    "Bệnh nhân ngoại trú",
                                    "Khoa Khám Bệnh",
                                    "Nhà Thuốc",
                                    1,
                                    dt.getId(),
                                    true,
                                    dt.getGhiChu()
                            ));
                        }
                    }

                    if (danhSach.isEmpty()) {
                        danhSach.add(new TicketRow(
                                1,
                                "NHAP_KHO",
                                "Đã nhập kho",
                                "08:14 14/09/2021",
                                "2021-09-14",
                                "PNK0001",
                                "",
                                "Nhập bù",
                                "Nội bộ",
                                "Hóa chất khoa sinh hóa",
                                "Kho Hóa Chất",
                                1,
                                null,
                                false
                        ));
                    }
                }
                return danhSach;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    List<TicketRow> ketQua = get();
                    tatCaCacPhieu.clear();
                    tatCaCacPhieu.addAll(ketQua);
                    applyCurrentFilter();
                    updateCategoryCounts();
                } catch (Exception ignored) {}
            }
        };
        tacVuNen.execute();
    }

    // Tải live dữ liệu
    private void loadLiveData(){
        long trinhTu=taiTrinhTu.incrementAndGet();
        var auth=vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        if(auth==null||!java.util.Set.of("ADMIN","PHARMACIST","WAREHOUSE_MANAGER").contains(auth.maVaiTro())){tatCaCacPhieu.clear();dangHoatDongCacPhieu=List.of();applyCurrentFilter();updateCategoryCounts();return;}
        var tu=tuNgayThanhVien;var to=denNgayThanhVien;var cheDo=ngayBoLocCheDo;
        new SwingWorker<Object[],Void>(){
            // Chạy tác vụ tải dữ liệu ở luồng nền
            protected Object[] doInBackground(){
                var cacPhieu=vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new DanhSachNhaThuocHandler(dangHoatDongDoc)).getDanhSachPhieu(auth.idCoSo(),tu,to,cheDo);
                var cacDonThuoc=java.util.Set.of("ADMIN", "PHARMACIST").contains(auth.maVaiTro())
                        ?vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new DanhSachNhaThuocHandler(dangHoatDongDoc)).getDanhSachDonThuoc(auth.idCoSo(),tu,to,cheDo)
                        :List.<DonThuocChoCap>of();
                return new Object[]{cacPhieu,cacDonThuoc};
            }
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @SuppressWarnings("unchecked")
            protected void done(){
                if(trinhTu!=taiTrinhTu.get())return;
                var hienTai=vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
                if(hienTai==null||!auth.idPhien().equals(hienTai.idPhien()))return;
                try{
                    Object[] ketQua=get();
                    dangHoatDongCacPhieu=(List<Phieu>)ketQua[0];
                    var cacDonThuoc=(List<DonThuocChoCap>)ketQua[1];
                    tatCaCacPhieu.clear();var dinhDang=DateTimeFormatter.ofPattern("dd/MM/yyyy");
                    for(var p:dangHoatDongCacPhieu){String trangThai=p.thoiDiemHuy()!=null||"DA_HUY".equals(p.trangThai())?"Đã hủy":switch(Objects.toString(p.trangThai(),"")){case "HOAN_THANH","DA_NHAP"->"Đã nhập kho";case "DA_XUAT"->"Đã xuất kho";case "DA_NHAN"->"Đã chuyển kho";case "CHO_DUYET"->"Chờ duyệt";case "TAM"->"Lưu tạm";default->Objects.toString(p.trangThai(),"");};
                        tatCaCacPhieu.add(new TicketRow(p.id(),p.loai(),trangThai,p.thoiDiemTao()==null?"":p.thoiDiemTao().format(dinhDang),p.ngay()==null?"":p.ngay().format(dinhDang),p.ma(),p.thoiDiemHuy()==null?"":p.thoiDiemHuy().format(dinhDang),typeName(p.loaiChiTiet()),p.nguoiHuy(),p.kho(),p.dichDen(),p.idKho(),null,false));
                    }
                    for(var d:cacDonThuoc){
                        String st=switch(Objects.toString(d.trangThai(),"")){
                            case "DA_DUYET","TAM"->d.daThanhToan()?"Đã thu - Chờ xuất":"Chờ thu tiền";
                            case "DA_XUAT_HET"->"Đã xuất kho";
                            case "HUY"->"Đã hủy";
                            default->Objects.toString(d.trangThai(),"");
                        };
                        String dich=d.tenBenhNhan().isBlank()?"Đơn ngoại trú":d.tenBenhNhan();
                        String dest=d.tenBacSi().isBlank()?d.maLuotKham():d.maLuotKham()+" - BS "+d.tenBacSi();
                        tatCaCacPhieu.add(new TicketRow(d.id(),"DON_THUOC",st,d.thoiDiemTao()==null?"":d.thoiDiemTao().format(dinhDang),d.ngay()==null?"":d.ngay().format(dinhDang),d.ma(),"","Xuất bệnh nhân",dich,d.kho(),dest,d.idKho()!=null?d.idKho():0,d.id(),true,d.ghiChu()));
                    }
                    // Model remains compatible with dispensing actions; visible headings follow the warehouse ledger.
                    String[] cacTieuDe={"Trạng thái","Ngày tạo","Ngày nhập xuất","Mã phiếu","Ngày hủy","Loại phiếu","Người hủy / BN","Kho thuốc","Kho đích / Bác sĩ"};
                    for(int i=0;i<tblNhaThuocDanhSachPhieuKho.getColumnCount();i++){var cot=tblNhaThuocDanhSachPhieuKho.getColumnModel().getColumn(i);cot.setHeaderValue(cacTieuDe[cot.getModelIndex()]);}
                    if(!dangHoatDongCacCotDaChiDinh){tblNhaThuocDanhSachPhieuKho.moveColumn(4,3);tblNhaThuocDanhSachPhieuKho.moveColumn(6,4);dangHoatDongCacCotDaChiDinh=true;
                        int[] cacDoRong={130,95,110,110,100,105,145,140,145};for(int i=0;i<cacDoRong.length;i++)tblNhaThuocDanhSachPhieuKho.getColumnModel().getColumn(i).setPreferredWidth(cacDoRong[i]);}
                    tblNhaThuocDanhSachPhieuKho.getTableHeader().repaint();
                    applyCurrentFilter();updateCategoryCounts();
                }catch(Exception ex){tatCaCacPhieu.clear();dangHoatDongCacPhieu=List.of();applyCurrentFilter();updateCategoryCounts();if(isShowing())JOptionPane.showMessageDialog(DanhSachPhieuKhoThuocKhung.this,"Không thể tải phiếu từ CSDL. Vui lòng thử lại.","Lỗi tải dữ liệu",JOptionPane.ERROR_MESSAGE);}
            }
        }.execute();
    }
    // Kiểm tra xem có phải đang chờ trạng thái
    private static boolean isPendingStatus(String status) {
        return "Chờ duyệt".equals(status) || "Lưu tạm".equals(status)
                || "Chờ thu tiền".equals(status) || "Đã thu - Chờ xuất".equals(status);
    }

    // Xử lý loại tên
    private static String typeName(String type){return switch(Objects.toString(type,"")){case "BAN_THUOC","XUAT_LE"->"Xuất lẻ";case "XUAT_DON","XUAT_DON_THUOC"->"Xuất bệnh nhân";case "TRA_NCC"->"Trả nhà cung cấp";case "CHUYEN_KHO"->"Chuyển kho";default->Objects.toString(type,"");};}
    // Cập nhật live totals
    private void updateLiveTotals(){
        if(dangHoatDongDoc==null||cmpNhaThuocDanhSachPhieuKhoDanhMucCay==null)return;
        java.math.BigDecimal cacLanNhap=java.math.BigDecimal.ZERO,cacKhoanTra=java.math.BigDecimal.ZERO,banLe=java.math.BigDecimal.ZERO;
        for(var p:dangHoatDongCacPhieu){if(p.thoiDiemHuy()!=null||"DA_HUY".equals(p.trangThai()))continue;
            if(hienTaiBoLoc!=null&&hienTaiBoLoc.warehouseId()!=null&&p.idKho()!=hienTaiBoLoc.warehouseId())continue;
            if("NHAP_KHO".equals(p.loai())&&("HOAN_THANH".equals(p.trangThai())||"DA_NHAP".equals(p.trangThai())))cacLanNhap=cacLanNhap.add(p.soTien());
            if("DA_XUAT".equals(p.trangThai())){if("TRA_NCC".equals(p.loaiChiTiet()))cacKhoanTra=cacKhoanTra.add(p.soTien());if("BAN_THUOC".equals(p.loaiChiTiet())||"XUAT_LE".equals(p.loaiChiTiet()))banLe=banLe.add(p.soTien());}
        }
        cmpNhaThuocDanhSachPhieuKhoDanhMucCay.updateMoney(cacLanNhap,cacKhoanTra,banLe,java.math.BigDecimal.ZERO);
    }

    // Áp dụng hiện tại bộ lọc
    private void applyCurrentFilter() {
        updateLiveTotals();
        moHinhBang.setRowCount(0);
        cacDongDaHienThi.clear();

        String tuKhoaNhap = txtNhaThuocDanhSachPhieuKhoTimKiem.getText().trim();
        if ("Tìm kiếm (Ctrl+F)".equalsIgnoreCase(tuKhoaNhap)) {
            tuKhoaNhap = "";
        }
        String kw = tuKhoaNhap.toLowerCase();

        for (TicketRow r : tatCaCacPhieu) {
            if("ACTIVE".equals(trangThaiBoLocThanhVien)&&"Đã hủy".equals(r.trangThaiThanhVien2)||"CANCELLED".equals(trangThaiBoLocThanhVien)&&!"Đã hủy".equals(r.trangThaiThanhVien2)
                    ||"EXPORTED".equals(trangThaiBoLocThanhVien)&&!isExported(r.trangThaiThanhVien2)
                    ||"PENDING".equals(trangThaiBoLocThanhVien)&&!isPendingStatus(r.trangThaiThanhVien2))continue;
            // Lọc theo kho
            if (hienTaiBoLoc != null && hienTaiBoLoc.warehouseId() != null) {
                if (r.maKhoThanhVien != hienTaiBoLoc.warehouseId()) {
                    continue;
                }
            }

            // Lọc theo loại phiếu
            if (hienTaiBoLoc != null && hienTaiBoLoc.ticketType() != null
                    && !CategoryFilter.TAT_CA_THANH_VIEN.equalsIgnoreCase(hienTaiBoLoc.ticketType())) {
                boolean matches = switch(hienTaiBoLoc.ticketType()) {
                    case CategoryFilter.XUAT_LE -> "Xuất lẻ".equals(r.phieuLoaiHienThi);
                    case CategoryFilter.XUAT_BENH_NHAN -> "Xuất bệnh nhân".equals(r.phieuLoaiHienThi);
                    default -> hienTaiBoLoc.ticketType().equalsIgnoreCase(r.loaiThanhVien);
                };
                if (!matches) continue;
            }

            // Lọc theo từ khóa tìm kiếm
            if (!kw.isEmpty()) {
                boolean ketQuaKhop = (r.maThanhVien != null && r.maThanhVien.toLowerCase().contains(kw))
                        || (r.maThamChieuThanhVien != null && r.maThamChieuThanhVien.toLowerCase().contains(kw))
                        || (r.dichBenhNhan != null && r.dichBenhNhan.toLowerCase().contains(kw))
                        || (r.trangThaiThanhVien2 != null && r.trangThaiThanhVien2.toLowerCase().contains(kw))
                        || (r.viTriThanhVien != null && r.viTriThanhVien.toLowerCase().contains(kw))
                        || (r.phieuLoaiHienThi != null && r.phieuLoaiHienThi.toLowerCase().contains(kw));
                if (!ketQuaKhop) continue;
            }

            cacDongDaHienThi.add(r);
            moHinhBang.addRow(new Object[]{
                    r.trangThaiThanhVien2,
                    r.ngayDaTao,
                    r.ngayChiDinhThanhVien,
                    r.maThanhVien,
                    r.maThamChieuThanhVien,
                    r.phieuLoaiHienThi,
                    r.dichBenhNhan,
                    r.khoaThanhVien,
                    r.viTriThanhVien
            });
        }
    }

    // Cập nhật nhóm danh mục counts
    private void updateCategoryCounts() {
        int soLuongNhap = 0;
        int soLuongXuat = 0;
        int soLuongDonThuoc = 0;

        for (TicketRow r : tatCaCacPhieu) {
            if ("NHAP_KHO".equalsIgnoreCase(r.loaiThanhVien)) soLuongNhap++;
            else if ("XUAT_KHO".equalsIgnoreCase(r.loaiThanhVien)) soLuongXuat++;
            else if ("DON_THUOC".equalsIgnoreCase(r.loaiThanhVien)) soLuongDonThuoc++;
        }
        int soLuongTatCa = soLuongNhap + soLuongXuat + soLuongDonThuoc;

        if (cmpNhaThuocDanhSachPhieuKhoDanhMucCay != null) {
            if(dangHoatDongDoc!=null){
                int banLe=(int)tatCaCacPhieu.stream().filter(p->"Xuất lẻ".equals(p.phieuLoaiHienThi)).count();
                int benhNhan=(int)tatCaCacPhieu.stream().filter(p->"Xuất bệnh nhân".equals(p.phieuLoaiHienThi)).count();
                cmpNhaThuocDanhSachPhieuKhoDanhMucCay.updateTicketCounts(soLuongTatCa,soLuongNhap,banLe,benhNhan);
            }else cmpNhaThuocDanhSachPhieuKhoDanhMucCay.updateTicketCounts(soLuongTatCa, soLuongNhap, soLuongXuat, soLuongDonThuoc);
            if(dangHoatDongDoc!=null){int cancelled=(int)tatCaCacPhieu.stream().filter(p->"Đã hủy".equals(p.trangThaiThanhVien2)).count();
                int dangCho=(int)tatCaCacPhieu.stream().filter(p->isPendingStatus(p.trangThaiThanhVien2)).count();
                cmpNhaThuocDanhSachPhieuKhoDanhMucCay.updateStatusCounts(soLuongTatCa-cancelled,cancelled,(int)tatCaCacPhieu.stream().filter(p->isExported(p.trangThaiThanhVien2)).count(),dangCho);}
        }
    }

    private static boolean isExported(String status) {
        return "Đã xuất kho".equals(status) || "Đã chuyển kho".equals(status);
    }

    // Cấp phát đang chọn đơn thuốc
    public void dispenseSelectedPrescription() {
        int dong = tblNhaThuocDanhSachPhieuKho.getSelectedRow();
        if (dong < 0 || dong >= cacDongDaHienThi.size()) {
            if (isShowing() && !GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn một đơn thuốc trong danh sách.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }
        dispensePrescription(cacDongDaHienThi.get(dong));
    }

    // Cấp phát đơn thuốc
    public void dispensePrescription(TicketRow tr) {
        PhanQuyenNguCanh auth = currentAuthorizationContext();
        if (auth == null || !java.util.Set.of("ADMIN", "PHARMACIST").contains(auth.maVaiTro())) {
            if (isShowing() && !GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(this, "Chỉ Quản trị viên hoặc dược sĩ được cấp phát đơn thuốc.", "Không có quyền", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }
        if (tr == null || !tr.laDonThuoc || tr.maDonThuocThanhVien == null) {
            if (isShowing() && !GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(this, "Chỉ có thể cấp phát cho các dòng đơn thuốc.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }
        if ("Đã cấp phát".equalsIgnoreCase(tr.trangThaiThanhVien2) || "Đã xuất kho".equalsIgnoreCase(tr.trangThaiThanhVien2)) {
            if (isShowing() && !GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(this, "Đơn thuốc này đã được cấp phát trước đó.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            }
            return;
        }
        if ("Đã hủy".equalsIgnoreCase(tr.trangThaiThanhVien2)) {
            if (isShowing() && !GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(this, "Không thể cấp phát đơn thuốc đã hủy.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }

        boolean laBanNhap = "Lưu tạm".equalsIgnoreCase(tr.trangThaiThanhVien2);
        boolean duocDuyetVaCapPhat = laBanNhap
                && cacDichVuThanhVien.approvePrescription() != null
                && auth != null && auth.isValid()
                && ("ADMIN".equalsIgnoreCase(auth.maVaiTro()) || "DOCTOR".equalsIgnoreCase(auth.maVaiTro()));

        if (laBanNhap && !duocDuyetVaCapPhat) {
            if (isShowing() && !GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(this,
                        "Đơn thuốc " + tr.maThanhVien + " đang ở trạng thái Lưu tạm.\nCần Bác sĩ hoặc Quản trị viên duyệt đơn trước khi cấp phát.",
                        "Chưa thể cấp phát", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }

        if (tr.maKhoThanhVien <= 0) {
            if (isShowing() && !GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(this, "Cơ sở chưa có Kho Tổng khả dụng.", "Chưa thể cấp phát", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }

        if (isShowing() && !GraphicsEnvironment.isHeadless()) {
            String loiNhac = duocDuyetVaCapPhat
                    ? "Đơn " + tr.maThanhVien + " đang ở trạng thái Lưu tạm.\nDuyệt đơn và cấp phát thuốc theo FEFO cho " + tr.dichBenhNhan + " ngay?"
                    : "Xác nhận cấp phát thuốc theo FEFO cho đơn " + tr.maThanhVien + " (Bệnh nhân: " + tr.dichBenhNhan + ")?";
            int xacNhan = JOptionPane.showConfirmDialog(this,
                    loiNhac + tr.loiNhacGhiChu(),
                    "Xác nhận cấp phát thuốc",
                    JOptionPane.YES_NO_OPTION);
            if (xacNhan != JOptionPane.YES_OPTION) {
                return;
            }
        }

        int maDuocSi = auth != null && auth.isValid() ? auth.idNhanVien() : 1;
        int maKho = tr.maKhoThanhVien;
        DispenseDonThuocCommand cmd = new DispenseDonThuocCommand(
                tr.maDonThuocThanhVien,
                maDuocSi,
                maKho,
                auth,
                currentAuditActorContext()
        );

        SwingWorker<KetQua<DispenseDonThuocBienNhan>, Void> tacVuNen = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected KetQua<DispenseDonThuocBienNhan> doInBackground() {
                var pheDuyet = duocDuyetVaCapPhat
                        ? new ApproveDonThuocCommand(tr.maDonThuocThanhVien, maDuocSi, auth) : null;
                return CapPhatDonThuocHandler.dispense(cacDichVuThanhVien.approvePrescription(), cacDichVuThanhVien.dispensePrescription(),
                        pheDuyet, cmd);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    KetQua<DispenseDonThuocBienNhan> res = get();
                    if (res != null && res.isSuccess()) {
                        DispenseDonThuocBienNhan rc = res.getValue().orElse(null);
                        String info = (rc != null && rc.soPhieuXuat() != null)
                                ? " (Số phiếu xuất: " + rc.soPhieuXuat() + ")"
                                : "";
                        if (isShowing() && !GraphicsEnvironment.isHeadless()) {
                            JOptionPane.showMessageDialog(DanhSachPhieuKhoThuocKhung.this,
                                    "Cấp phát đơn thuốc " + tr.maThanhVien + " thành công!" + info,
                                    "Thành công",
                                    JOptionPane.INFORMATION_MESSAGE);
                        }
                        loadNhaThuocDanhSachPhieu();
                    } else {
                        String msg = (res != null && res.getError().isPresent())
                                ? res.getError().get().thongDiep()
                                : "Lỗi không xác định khi cấp phát thuốc.";
                        if (isShowing() && !GraphicsEnvironment.isHeadless()) {
                            JOptionPane.showMessageDialog(DanhSachPhieuKhoThuocKhung.this,
                                    "Không thể cấp phát: " + msg,
                                    "Thông báo lỗi",
                                    JOptionPane.ERROR_MESSAGE);
                        }
                    }
                } catch (Exception ex) {
                    if (isShowing() && !GraphicsEnvironment.isHeadless()) {
                        JOptionPane.showMessageDialog(DanhSachPhieuKhoThuocKhung.this,
                                "Lỗi hệ thống khi cấp phát: " + ex.getMessage(),
                                "Lỗi",
                                JOptionPane.ERROR_MESSAGE);
                    }
                }
            }
        };
        tacVuNen.execute();
    }

    // Kiểm tra tồn kho cho đang chọn đơn thuốc
    public void checkStockForSelectedPrescription() {
        int dong = tblNhaThuocDanhSachPhieuKho.getSelectedRow();
        if (dong < 0 || dong >= cacDongDaHienThi.size()) {
            if (isShowing() && !GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn một dòng để kiểm tra tồn kho.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }
        TicketRow tr = cacDongDaHienThi.get(dong);
        int maKho = tr.maKhoThanhVien;
        PhanQuyenNguCanh auth = currentAuthorizationContext();
        KiemToanTacNhanNguCanh nguoiThucHien = currentAuditActorContext();

        SwingWorker<String, Void> tacVuNen = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected String doInBackground() {
                if (tr.laDonThuoc && tr.maDonThuocThanhVien != null) {
                    var rxOpt = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new DonThuocTraCuuHandler(cacDichVuThanhVien.prescriptionRepository(), cacDichVuThanhVien.khoRepository())).findDonThuocTheoId(tr.maDonThuocThanhVien);
                    if (rxOpt.isEmpty() || rxOpt.get().getChiTietDonThuocs() == null || rxOpt.get().getChiTietDonThuocs().isEmpty()) {
                        return "Không tìm thấy chi tiết thuốc trong đơn " + tr.maThanhVien + ".";
                    }
                    StringBuilder sb = new StringBuilder("Tồn kho khả dụng cho " + tr.maThanhVien + " (" + tr.khoaThanhVien + "):\n\n");
                    for (ChiTietDonThuoc ct : rxOpt.get().getChiTietDonThuocs()) {
                        String ten = ct.getItem() != null && ct.getItem().getTenItem() != null
                                ? ct.getItem().getTenItem()
                                : "Item #" + ct.getMaItem();
                        var res = cacDichVuThanhVien.checkStock().handle(new GetTonKhoKhaDungQuery(maKho, ct.getMaItem(), auth, nguoiThucHien));
                        if (res.isSuccess()) {
                            TonKhoKhaDungDTO dto = res.valueOrThrow();
                            var khaDung = dto.tongTonKhaDung();
                            var needed = ct.getSoLuongKe() != null ? ct.getSoLuongKe() : java.math.BigDecimal.ZERO;
                            String du = khaDung.compareTo(needed) >= 0 ? "Đủ tồn" : "THIẾU";
                            sb.append("- ").append(ten)
                                    .append(" | Kê: ").append(needed.stripTrailingZeros().toPlainString())
                                    .append(" | Tồn khả dụng: ").append(khaDung.stripTrailingZeros().toPlainString())
                                    .append(" -> ").append(du).append("\n");
                        } else {
                            sb.append("- ").append(ten).append(": ")
                                    .append(res.getError().map(e -> e.thongDiep()).orElse("Không tra cứu được")).append("\n");
                        }
                    }
                    return sb.toString();
                }
                var res = cacDichVuThanhVien.checkStock().handle(new GetTonKhoKhaDungQuery(maKho, 1, auth, nguoiThucHien));
                if (res.isSuccess()) {
                    return "Tổng tồn khả dụng: " + res.valueOrThrow().tongTonKhaDung();
                }
                return "Không tra cứu được tồn kho: " + res.getError().map(e -> e.thongDiep()).orElse("Không tìm thấy");
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    String thongBao = get();
                    if (isShowing() && !GraphicsEnvironment.isHeadless()) {
                        JOptionPane.showMessageDialog(DanhSachPhieuKhoThuocKhung.this,
                                thongBao,
                                "Thông tin tồn kho",
                                JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception ignored) {}
            }
        };
        tacVuNen.execute();
    }

    // Lấy thông tin hiện tại authorization ngữ cảnh
    private PhanQuyenNguCanh currentAuthorizationContext() {
        return vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
    }

    // Lấy thông tin hiện tại kiểm toán actor ngữ cảnh
    private KiemToanTacNhanNguCanh currentAuditActorContext() {
        PhanQuyenNguCanh auth = currentAuthorizationContext();
        if (auth != null && auth.isValid()) {
            return new KiemToanTacNhanNguCanh(
                    auth.idNhanVien(), auth.idVaiTro(), auth.maVaiTro(),
                    auth.idCoSo(), auth.idKhoa(), "DESKTOP", auth.idPhien());
        }
        return null;
    }

    // Thực hiện nếu đủ điều kiện hiện ngữ cảnh menu
    private void maybeShowContextMenu(MouseEvent e) {
        if (!e.isPopupTrigger()) return;
        int dong = tblNhaThuocDanhSachPhieuKho.rowAtPoint(e.getPoint());
        if (dong >= 0 && dong < cacDongDaHienThi.size()) {
            tblNhaThuocDanhSachPhieuKho.setRowSelectionInterval(dong, dong);
            TicketRow tr = cacDongDaHienThi.get(dong);

            JPopupMenu pumNhaThuocDanhSachPhieuKhoTrinhDon = new JPopupMenu();
            if (tr.laDonThuoc) {
                var auth = currentAuthorizationContext();
                if (auth != null && java.util.Set.of("ADMIN", "PHARMACIST").contains(auth.maVaiTro())) {
                    JMenuItem mniNhaThuocDanhSachPhieuKhoCapPhatThuoc = new JMenuItem("💊 Cấp Phát Thuốc ");
                    mniNhaThuocDanhSachPhieuKhoCapPhatThuoc.addActionListener(ev -> dispensePrescription(tr));
                    pumNhaThuocDanhSachPhieuKhoTrinhDon.add(mniNhaThuocDanhSachPhieuKhoCapPhatThuoc);
                }

                JMenuItem mniNhaThuocDanhSachPhieuKhoKiemTraTonKho = new JMenuItem("📦 Kiểm Tra Tồn Kho");
                mniNhaThuocDanhSachPhieuKhoKiemTraTonKho.addActionListener(ev -> checkStockForSelectedPrescription());
                pumNhaThuocDanhSachPhieuKhoTrinhDon.add(mniNhaThuocDanhSachPhieuKhoKiemTraTonKho);
                pumNhaThuocDanhSachPhieuKhoTrinhDon.addSeparator();
            }

            JMenuItem mniNhaThuocDanhSachPhieuKhoXemChiTietPhieu = new JMenuItem("📄 Xem Chi Tiết Phiếu");
            mniNhaThuocDanhSachPhieuKhoXemChiTietPhieu.addActionListener(ev -> openNhaThuocDanhSachPhieuChiTiet(tr));
            pumNhaThuocDanhSachPhieuKhoTrinhDon.add(mniNhaThuocDanhSachPhieuKhoXemChiTietPhieu);

            pumNhaThuocDanhSachPhieuKhoTrinhDon.show(e.getComponent(), e.getX(), e.getY());
        }
    }

    // Hiển thị phiếu chi tiết hộp thoại
    private void openNhaThuocDanhSachPhieuChiTiet(TicketRow tr) {
        if (tr == null || GraphicsEnvironment.isHeadless()) return;
        PhanQuyenNguCanh auth = currentAuthorizationContext();
        if (dangHoatDongDoc == null || auth == null || !auth.isValid()) {
            JOptionPane.showMessageDialog(this,
                    "Mã phiếu: " + tr.maThanhVien + "\nTrạng thái: " + tr.trangThaiThanhVien2 + "\nĐối tượng: " + tr.dichBenhNhan,
                    "Chi Tiết Phiếu",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        var cmpNhaThuocDanhSachPhieuKhoDieuKhien = new ChiTietPhieuKhoThuocKhung(tr, dangHoatDongDoc, cacDichVuThanhVien, this::loadNhaThuocDanhSachPhieu);
        JDialog hopThoai = new JDialog(chuSoHuu, "Chi Tiết Phiếu - " + tr.maThanhVien, Dialog.ModalityType.MODELESS);
        hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        hopThoai.setContentPane(cmpNhaThuocDanhSachPhieuKhoDieuKhien);
        hopThoai.pack();
        var gc = hopThoai.getGraphicsConfiguration();
        if (gc != null) {
            Rectangle vung = gc.getBounds();
            Insets le = Toolkit.getDefaultToolkit().getScreenInsets(gc);
            hopThoai.setSize(
                    Math.min(hopThoai.getWidth(), vung.width - le.left - le.right),
                    Math.min(hopThoai.getHeight(), vung.height - le.top - le.bottom));
        }
        hopThoai.setLocationRelativeTo(chuSoHuu);
        hopThoai.setVisible(true);
    }

    // Tạo floating cuộn nút bấm
    private JButton createFloatingScrollButton(Icon icon, boolean isUp) {
        JButton btnNhaThuocDanhSachPhieuKhoThaoTac = new JButton(icon) {
            private boolean dangReChuot = false;

            {
                addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) { dangReChuot = true; repaint(); }
                    @Override public void mouseExited(MouseEvent e) { dangReChuot = false; repaint(); }
                });
            }

            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();

                g2.setColor(dangReChuot ? new Color(95, 105, 115, 230) : new Color(125, 135, 145, 215));
                g2.fill(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 8, 8));
                g2.dispose();

                super.paintComponent(g);
            }
        };

        btnNhaThuocDanhSachPhieuKhoThaoTac.setFocusPainted(false);
        btnNhaThuocDanhSachPhieuKhoThaoTac.setContentAreaFilled(false);
        btnNhaThuocDanhSachPhieuKhoThaoTac.setBorderPainted(false);
        btnNhaThuocDanhSachPhieuKhoThaoTac.setOpaque(false);
        btnNhaThuocDanhSachPhieuKhoThaoTac.setCursor(new Cursor(Cursor.HAND_CURSOR));

        btnNhaThuocDanhSachPhieuKhoThaoTac.addActionListener(e -> {
            JScrollBar sbrNhaThuocDanhSachPhieuKhoVbar = scrNhaThuocDanhSachPhieuKhoVien2.getVerticalScrollBar();
            if (sbrNhaThuocDanhSachPhieuKhoVbar != null) {
                int soTien = sbrNhaThuocDanhSachPhieuKhoVbar.getBlockIncrement() * (isUp ? -1 : 1);
                sbrNhaThuocDanhSachPhieuKhoVbar.setValue(sbrNhaThuocDanhSachPhieuKhoVbar.getValue() + soTien);
            }
        });

        return btnNhaThuocDanhSachPhieuKhoThaoTac;
    }

    /**
     * CellRenderer đặc biệt cho cột "Trạng Thái Phiếu":
     * - Dấu chấm tròn đỏ đặc trưng
     * - Khối Badge nền bo góc nhẹ bao quanh chữ trạng thái
     */
    private static class TicketStatusCellRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable tblNhaThuocDanhSachPhieuKhoBang,Object value,boolean selected,boolean focus,int row,int column){
            super.getTableCellRendererComponent(tblNhaThuocDanhSachPhieuKhoBang,value,selected,focus,row,column);
            String vanBan=Objects.toString(value,"");
            Color dauCham="Đã xuất kho".equals(vanBan)?new Color(0,150,30)
                    :"Đã thu - Chờ xuất".equals(vanBan)?new Color(0,120,215)
                    :"Chờ thu tiền".equals(vanBan)||"Đã hủy".equals(vanBan)?new Color(240,155,0)
                    :new Color(210,0,0);
            setIcon(new Icon(){public int getIconWidth(){return 14;}public int getIconHeight(){return 14;}
                // Vẽ biểu tượng trên giao diện
                public void paintIcon(Component c,Graphics g,int x,int y){g.setColor(dauCham);g.fillOval(x+2,y+2,10,10);}});
            setIconTextGap(4);setBorder(new EmptyBorder(0,2,0,2));
            return this;
        }
    }
}

package vn.clinicmanagement.desktop.modules.reception.dangky;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.lichhen.LichHenTiepDonRepository;

import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.LichHen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.service.DanhMucDichVu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Tab "Lịch Hẹn" tích hợp trong màn hình Đón Tiếp:
 */
public final class TiepDonLichHenThe extends JPanel {

    private static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter DINH_DANG_NGAY_GIO = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    public record AppointmentDetail(
            int id, int patientId, String patientCode, String fullName, LocalDate dob,
            String gender, String phone, String cccd, String address,
            int doctorId, int facilityId, int deptId, LocalDateTime startAt,
            String source, String status, String reason
    ) {}

    private final JTextField txtTiepDonLichHenTu = new JTextField(8);
    private final JTextField txtTiepDonLichHenDen = new JTextField(8);
    private final JComboBox<String> cmpTiepDonLichHenTrangThai = new JComboBox<>(new String[]{
            "Tất cả", "CHO_XAC_NHAN", "DA_XAC_NHAN", "HOAN_THANH", "KHONG_DEN", "DA_HUY"
    });
    private final JTextField txtTiepDonLichHenTimKiem = new JTextField(20);
    private final DefaultTableModel moHinhThanhVien;
    private final TableRowSorter<DefaultTableModel> boSapXepThanhVien;
    private final JTable tblTiepDonLichHen;
    private final JPopupMenu pumTiepDonLichHenNguCanh = new JPopupMenu();
    private final JLabel lblTiepDonLichHenBamDongDeNapLen = new JLabel("Click dòng để nạp lên form · Chuột phải để thao tác");
    private final List<AppointmentDetail> tatCaChiTietLichHen = new ArrayList<>();
    private final List<Object[]> tatCaDongBangLichHen = new ArrayList<>();
    private final List<AppointmentDetail> cacDongDuLieu = new ArrayList<>();
    private final vn.clinicmanagement.desktop.core.components.ThanhPhanTrang thanhPhanTrangLichHen =
            new vn.clinicmanagement.desktop.core.components.ThanhPhanTrang(50, false);

    private Consumer<AppointmentDetail> batChonBoLangNghe;
    private Runnable batDaKiemTraInHamGoiLai;
    private Runnable batMoiDaYeuCauHamGoiLai;
    private long taiTheHeThanhVien;
    private boolean hanhDongDangCho;
    private Supplier<List<PhongKham>> gioVaoCacPhong = List::of;
    private Supplier<List<DanhMucDichVu>> gioVaoCacDichVu = List::of;

    private record RoomChoice(int id, int departmentId, String label) {
        @Override public String toString() { return label; }
    }

    private record ServiceChoice(int id, String label) {
        @Override public String toString() { return label; }
    }

    public TiepDonLichHenThe() {
        super(new BorderLayout());
        setBackground(Color.WHITE);

        LocalDate homNay = LocalDate.now();
        txtTiepDonLichHenTu.setText(homNay.minusDays(7).format(NGAY_DINH_DANG));
        txtTiepDonLichHenDen.setText(homNay.plusDays(14).format(NGAY_DINH_DANG));

        JPanel pnlTiepDonLichHenKhung = new JPanel(new BorderLayout(6, 0));
        pnlTiepDonLichHenKhung.setBackground(new Color(242, 246, 251));
        pnlTiepDonLichHenKhung.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(210, 220, 232)),
                new EmptyBorder(3, 6, 3, 6)));

        JPanel pnlTiepDonLichHenTrai = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        pnlTiepDonLichHenTrai.setOpaque(false);
        for (JComponent cmpTiepDonLichHenThanhPhan : new JComponent[]{txtTiepDonLichHenTu, txtTiepDonLichHenDen, cmpTiepDonLichHenTrangThai, txtTiepDonLichHenTimKiem}) cmpTiepDonLichHenThanhPhan.setFont(UngDungPhongChu.TIEP_DON);
        txtTiepDonLichHenTimKiem.setBackground(new Color(255, 255, 204));
        txtTiepDonLichHenTimKiem.putClientProperty("JTextField.placeholderText", "Tìm Mã BN, Tên, SĐT, Bác sĩ...");

        pnlTiepDonLichHenTrai.add(label("Từ:")); pnlTiepDonLichHenTrai.add(txtTiepDonLichHenTu);
        pnlTiepDonLichHenTrai.add(label("Đến:")); pnlTiepDonLichHenTrai.add(txtTiepDonLichHenDen);
        pnlTiepDonLichHenTrai.add(label("Trạng thái:")); pnlTiepDonLichHenTrai.add(cmpTiepDonLichHenTrangThai);
        pnlTiepDonLichHenTrai.add(txtTiepDonLichHenTimKiem);

        txtTiepDonLichHenTu.addActionListener(e -> loadTiepDonLichHen());
        txtTiepDonLichHenDen.addActionListener(e -> loadTiepDonLichHen());
        cmpTiepDonLichHenTrangThai.addActionListener(e -> loadTiepDonLichHen());

        lblTiepDonLichHenBamDongDeNapLen.setFont(UngDungPhongChu.TIEP_DON);
        lblTiepDonLichHenBamDongDeNapLen.setForeground(new Color(45, 75, 115));
        pnlTiepDonLichHenKhung.add(pnlTiepDonLichHenTrai, BorderLayout.WEST);
        pnlTiepDonLichHenKhung.add(lblTiepDonLichHenBamDongDeNapLen, BorderLayout.EAST);
        add(pnlTiepDonLichHenKhung, BorderLayout.NORTH);

        String[] cols = {"STT", "Thời Gian Hẹn", "Mã BN", "Họ Và Tên", "SĐT", "Bác Sĩ Hẹn", "Nguồn", "Trạng Thái", "Lý Do / Ghi Chú"};
        moHinhThanhVien = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblTiepDonLichHen = new JTable(moHinhThanhVien);
        tblTiepDonLichHen.setRowHeight(21);
        tblTiepDonLichHen.setFont(UngDungPhongChu.TIEP_DON);
        tblTiepDonLichHen.setShowGrid(true);
        tblTiepDonLichHen.setGridColor(new Color(230, 230, 230));
        tblTiepDonLichHen.setSelectionBackground(new Color(210, 232, 252));
        tblTiepDonLichHen.setSelectionForeground(Color.BLACK);
        tblTiepDonLichHen.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblTiepDonLichHen.setFillsViewportHeight(true);

        JTableHeader thdTiepDonLichHenTieuDe = tblTiepDonLichHen.getTableHeader();
        thdTiepDonLichHenTieuDe.setPreferredSize(new Dimension(100, 22));
        thdTiepDonLichHenTieuDe.setFont(UngDungPhongChu.TIEP_DON);
        thdTiepDonLichHenTieuDe.setBackground(Color.WHITE);
        thdTiepDonLichHenTieuDe.setReorderingAllowed(false);
        thdTiepDonLichHenTieuDe.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tblTiepDonLichHenDanhSach2, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(tblTiepDonLichHenDanhSach2, v, false, false, r, c);
                setFont(UngDungPhongChu.TIEP_DON);
                setBackground(new Color(244, 248, 252));
                setHorizontalAlignment(c == 0 || c == 7 ? SwingConstants.CENTER : SwingConstants.LEFT);
                setBorder(new MatteBorder(0, 0, 1, 1, new Color(220, 226, 234)));
                return this;
            }
        });
        tblTiepDonLichHen.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tblTiepDonLichHenDanhSach, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(tblTiepDonLichHenDanhSach, v, s, false, r, c);
                setFont(UngDungPhongChu.TIEP_DON);
                setBorder(new EmptyBorder(0, 5, 0, 5));
                setHorizontalAlignment(c == 0 || c == 7 ? SwingConstants.CENTER : SwingConstants.LEFT);
                if (!s) {
                    setBackground(r % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                    String val = Objects.toString(v, "");
                    if (c == 7 && "DA_HUY".equals(val)) setForeground(new Color(180, 35, 25));
                    else if (c == 7 && "HOAN_THANH".equals(val)) setForeground(new Color(18, 115, 58));
                    else if (c == 7 && "DA_XAC_NHAN".equals(val)) setForeground(new Color(20, 90, 180));
                    else setForeground(new Color(25, 30, 40));
                }
                return this;
            }
        });

        int[] cacDoRong = {38, 115, 95, 155, 92, 135, 78, 100, 290};
        for (int i = 0; i < cacDoRong.length; i++) tblTiepDonLichHen.getColumnModel().getColumn(i).setPreferredWidth(cacDoRong[i]);

        boSapXepThanhVien = new TableRowSorter<>(moHinhThanhVien);
        tblTiepDonLichHen.setRowSorter(boSapXepThanhVien);
        txtTiepDonLichHenTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { locTiepDonLichHenTheoTuKhoa(); }
            @Override public void removeUpdate(DocumentEvent e) { locTiepDonLichHenTheoTuKhoa(); }
            @Override public void changedUpdate(DocumentEvent e) { locTiepDonLichHenTheoTuKhoa(); }
        });

        // Click chọn dòng -> tự động nạp dữ liệu lên form phía trên
        tblTiepDonLichHen.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            AppointmentDetail chiTiet = selectedRow();
            if (chiTiet != null && batChonBoLangNghe != null) {
                batChonBoLangNghe.accept(chiTiet);
            }
        });

        // Menu chuột phải trực tiếp trên từng dòng lịch hẹn
        buildContextMenu();
        tblTiepDonLichHen.addMouseListener(new MouseAdapter() {
            // Thực hiện nếu đủ điều kiện hiện bật lên
            private void maybeShowPopup(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    int dong = tblTiepDonLichHen.rowAtPoint(e.getPoint());
                    if (dong >= 0) {
                        tblTiepDonLichHen.setRowSelectionInterval(dong, dong);
                        pumTiepDonLichHenNguCanh.show(tblTiepDonLichHen, e.getX(), e.getY());
                    }
                }
            }
            @Override public void mousePressed(MouseEvent e) { maybeShowPopup(e); }
            @Override public void mouseReleased(MouseEvent e) { maybeShowPopup(e); }
        });

        JScrollPane scrTiepDonLichHenVungCuon = new JScrollPane(tblTiepDonLichHen);
        scrTiepDonLichHenVungCuon.setBorder(BorderFactory.createEmptyBorder());
        add(scrTiepDonLichHenVungCuon, BorderLayout.CENTER);
        thanhPhanTrangLichHen.setOnPageChange((page, size) -> renderAppointmentPage());
        add(thanhPhanTrangLichHen, BorderLayout.SOUTH);
    }

    // Dựng ngữ cảnh menu
    private void buildContextMenu() {
        JMenuItem mniTiepDonLichHenSuaLichHenNapLen = menuItem("Sửa lịch hẹn", e -> {
            AppointmentDetail d = selectedRow();
            if (appointmentActor(d, HanhDongQuyen.SUA) != null && batChonBoLangNghe != null) batChonBoLangNghe.accept(d);
        });
        JMenuItem mniTiepDonLichHenXacNhanLichHen = menuItem("Xác nhận lịch hẹn", e -> confirmTiepDonLichHenDaChon());
        JMenuItem mniTiepDonLichHenTiepDonNgayTaoLuot = menuItem("Tiếp đón ngay", e -> checkInSelected());
        JMenuItem mniTiepDonLichHenKhongDen = menuItem("Bệnh nhân không đến", e -> recordKhongDenDaChon());
        JMenuItem mniTiepDonLichHenHuyLichHen = menuItem("Hủy lịch hẹn...", e -> cancelTiepDonLichHenDaChon());
        mniTiepDonLichHenHuyLichHen.setForeground(new Color(180, 35, 25));
        JMenuItem mniTiepDonLichHenTaoLichHenMoi1 = menuItem("Tạo lịch hẹn mới", e -> {
            tblTiepDonLichHen.clearSelection();
            if (batMoiDaYeuCauHamGoiLai != null) batMoiDaYeuCauHamGoiLai.run();
        });

        pumTiepDonLichHenNguCanh.add(mniTiepDonLichHenSuaLichHenNapLen);
        pumTiepDonLichHenNguCanh.add(mniTiepDonLichHenXacNhanLichHen);
        pumTiepDonLichHenNguCanh.add(mniTiepDonLichHenTiepDonNgayTaoLuot);
        pumTiepDonLichHenNguCanh.add(mniTiepDonLichHenKhongDen);
        pumTiepDonLichHenNguCanh.add(mniTiepDonLichHenHuyLichHen);
        pumTiepDonLichHenNguCanh.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
            @Override public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent event) {
                var auth = KhamBenhPhienNguCanh.current();
                mniTiepDonLichHenSuaLichHenNapLen.setEnabled(coQuyen(auth, HanhDongQuyen.SUA));
                mniTiepDonLichHenXacNhanLichHen.setEnabled(coQuyen(auth, HanhDongQuyen.XAC_NHAN));
                mniTiepDonLichHenTiepDonNgayTaoLuot.setEnabled(coQuyen(auth, HanhDongQuyen.GHI_NHAN_DEN_KHAM));
                mniTiepDonLichHenHuyLichHen.setEnabled(coQuyen(auth, HanhDongQuyen.HUY));
                mniTiepDonLichHenTaoLichHenMoi1.setEnabled(coQuyen(auth, HanhDongQuyen.TAO));
            }
            @Override public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent event) {}
            @Override public void popupMenuCanceled(javax.swing.event.PopupMenuEvent event) {}
        });
        pumTiepDonLichHenNguCanh.addSeparator();
        pumTiepDonLichHenNguCanh.add(mniTiepDonLichHenTaoLichHenMoi1);
    }

    // Tạo menu mục
    private static JMenuItem menuItem(String text, java.awt.event.ActionListener listener) {
        JMenuItem mniTiepDonLichHenPhanTu = new JMenuItem(text);
        mniTiepDonLichHenPhanTu.setFont(UngDungPhongChu.TIEP_DON);
        mniTiepDonLichHenPhanTu.addActionListener(listener);
        return mniTiepDonLichHenPhanTu;
    }

    // Gán khi chọn bộ lắng nghe sự kiện
    public void setOnSelectListener(Consumer<AppointmentDetail> listener) { this.batChonBoLangNghe = listener; }
    // Gán kiểm tra trong danh mục
    public void setCheckInCatalog(Supplier<List<PhongKham>> rooms, Supplier<List<DanhMucDichVu>> services) {
        gioVaoCacPhong = Objects.requireNonNull(rooms);
        gioVaoCacDichVu = Objects.requireNonNull(services);
    }

    // Gán khi checked trong hàm gọi lại
    public void setOnCheckedInCallback(Runnable callback) { this.batDaKiemTraInHamGoiLai = callback; }
    // Gán khi mới requested hàm gọi lại
    public void setOnNewRequestedCallback(Runnable callback) { this.batMoiDaYeuCauHamGoiLai = callback; }
    // Lấy bảng mô hình dữ liệu
    public DefaultTableModel getTableModel() { return moHinhThanhVien; }
    // Lấy bảng
    public JTable getTable() { return tblTiepDonLichHen; }
    // Lấy ngữ cảnh menu
    public JPopupMenu getContextMenu() { return pumTiepDonLichHenNguCanh; }
    // Gán thông tin nội dung chữ
    public void setInfoText(String text) { lblTiepDonLichHenBamDongDeNapLen.setText(text); }
    // Thêm dòng dữ liệu cho xem trước
    public void addRowDataForPreview(AppointmentDetail detail, Object[] tableRow) {
        cacDongDuLieu.add(detail);
        moHinhThanhVien.addRow(tableRow);
    }

    // Tạo nhãn
    private static JLabel label(String text) {
        JLabel lblTiepDonLichHenThongTin = new JLabel(text);
        lblTiepDonLichHenThongTin.setFont(UngDungPhongChu.TIEP_DON);
        return lblTiepDonLichHenThongTin;
    }

    // Áp dụng tìm kiếm
    private void locTiepDonLichHenTheoTuKhoa() {
        String kw = txtTiepDonLichHenTimKiem.getText() == null ? "" : txtTiepDonLichHenTimKiem.getText().trim();
        boSapXepThanhVien.setRowFilter(kw.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(kw)));
    }

    // Xử lý đang chọn dòng
    private AppointmentDetail selectedRow() {
        int vr = tblTiepDonLichHen.getSelectedRow();
        if (vr < 0) return null;
        int mr = tblTiepDonLichHen.convertRowIndexToModel(vr);
        return mr >= 0 && mr < cacDongDuLieu.size() ? cacDongDuLieu.get(mr) : null;
    }

    // Tải lịch hẹn bất đồng bộ
    public void loadTiepDonLichHen() {
        long theHe = ++taiTheHeThanhVien;
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null) {
            cacDongDuLieu.clear();
            moHinhThanhVien.setRowCount(0);
            lblTiepDonLichHenBamDongDeNapLen.setText("Phiên làm việc không hợp lệ.");
            return;
        }
        LocalDate tu;
        LocalDate to;
        try {
            tu = LocalDate.parse(txtTiepDonLichHenTu.getText().trim(), NGAY_DINH_DANG);
            to = LocalDate.parse(txtTiepDonLichHenDen.getText().trim(), NGAY_DINH_DANG);
        } catch (DateTimeParseException ex) {
            lblTiepDonLichHenBamDongDeNapLen.setText("Nhập ngày hợp lệ theo dạng dd/MM/yyyy.");
            return;
        }
        if (to.isBefore(tu)) {
            lblTiepDonLichHenBamDongDeNapLen.setText("Đến ngày không được trước từ ngày.");
            return;
        }
        String trangThaiBoLoc = Objects.toString(cmpTiepDonLichHenTrangThai.getSelectedItem(), "Tất cả");
        lblTiepDonLichHenBamDongDeNapLen.setText("Đang tải...");

        new SwingWorker<List<Object[]>, Void>() {
            final List<AppointmentDetail> daTaiThanhVien = new ArrayList<>();
            @Override protected List<Object[]> doInBackground() throws Exception {
                List<Object[]> ketQua = new ArrayList<>();
                int stt = 1;
                for (LichHen dong : vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getLichHenTiepDonHandler()).getDanhSachLichHen(tu, to,
                        "Tất cả".equals(trangThaiBoLoc) ? null : trangThaiBoLoc, auth.idCoSo())) {
                    String ghiChuHienThi = dong.ghiChuHuy().isBlank()
                            ? dong.lyDo() : dong.lyDo() + " [Hủy: " + dong.ghiChuHuy() + "]";
                    daTaiThanhVien.add(new AppointmentDetail(
                            dong.id(), dong.idBenhNhan(), dong.maBenhNhan(), dong.hoTen(), dong.ngaySinh(), dong.maGioiTinh(),
                            dong.soDienThoai(), dong.cccd(), dong.diaChi(), dong.idBacSi(), dong.idCoSo(), dong.idKhoa(),
                            dong.thoiDiemBatDau(), dong.nguon(), dong.trangThai(), dong.lyDo()));
                    ketQua.add(new Object[]{stt++, dong.thoiDiemBatDau() != null ? dong.thoiDiemBatDau().format(DINH_DANG_NGAY_GIO) : "",
                            dong.maBenhNhan(), dong.hoTen(), dong.soDienThoai(), dong.tenBacSi(), dong.nguon(),
                            dong.trangThai(), ghiChuHienThi});
                }
                return ketQua;
            }
            @Override protected void done() {
                if (theHe != taiTheHeThanhVien || !auth.equals(KhamBenhPhienNguCanh.current())) return;
                try {
                    List<Object[]> cacDong = get();
                    tatCaChiTietLichHen.clear();
                    tatCaChiTietLichHen.addAll(daTaiThanhVien);
                    tatCaDongBangLichHen.clear();
                    tatCaDongBangLichHen.addAll(cacDong);
                    thanhPhanTrangLichHen.update(1, thanhPhanTrangLichHen.getPageSize(), tatCaDongBangLichHen.size());
                    renderAppointmentPage();
                    lblTiepDonLichHenBamDongDeNapLen.setText(cacDong.size() + " lịch hẹn · Click chọn: nạp lên form · Chuột phải: thao tác");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    tatCaChiTietLichHen.clear();
                    tatCaDongBangLichHen.clear();
                    cacDongDuLieu.clear();
                    moHinhThanhVien.setRowCount(0);
                    thanhPhanTrangLichHen.update(1, thanhPhanTrangLichHen.getPageSize(), 0);
                    lblTiepDonLichHenBamDongDeNapLen.setText("Không tải được lịch hẹn. Hãy thử lại.");
                }
            }
        }.execute();
    }

    private void renderAppointmentPage() {
        cacDongDuLieu.clear();
        cacDongDuLieu.addAll(vn.clinicmanagement.desktop.core.components.ThanhPhanTrang.slice(
                tatCaChiTietLichHen, thanhPhanTrangLichHen.getPageIndex(), thanhPhanTrangLichHen.getPageSize()));
        List<Object[]> pageRows = vn.clinicmanagement.desktop.core.components.ThanhPhanTrang.slice(
                tatCaDongBangLichHen, thanhPhanTrangLichHen.getPageIndex(), thanhPhanTrangLichHen.getPageSize());
        moHinhThanhVien.setRowCount(0);
        for (Object[] r : pageRows) moHinhThanhVien.addRow(r);
    }

    // Xác nhận đang chọn
    private void confirmTiepDonLichHenDaChon() {
        AppointmentDetail dong = selectedRow();
        var auth = appointmentActor(dong, HanhDongQuyen.XAC_NHAN);
        if (auth == null) return;
        if (!"CHO_XAC_NHAN".equals(dong.status())) {
            JOptionPane.showMessageDialog(this, "Chỉ xác nhận được lịch hẹn đang chờ xác nhận.");
            return;
        }
        xuLyTiepDonLichHenTheoTacVu(auth, "Không xác nhận được lịch hẹn", () -> {
            vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getLichHenTiepDonHandler()).confirmLichHen(dong.id(), auth.idCoSo(), auth.idNhanVien());
            return null;
        }, ignored -> {});
    }

    // Ghi nhận bệnh nhân không đến
    private void recordKhongDenDaChon() {
        AppointmentDetail dong = selectedRow();
        var auth = appointmentActor(dong, HanhDongQuyen.GHI_NHAN_DEN_KHAM);
        if (auth == null || !canChange(dong)) return;
        xuLyTiepDonLichHenTheoTacVu(auth, "Không ghi nhận được", () -> vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop
                .gan(UngDungHandlerFactory.getLichHenTiepDonHandler()).recordKhongDen(dong.id(), auth.idCoSo(), auth.idNhanVien()), ignored -> {});
    }

    // Hủy đang chọn
    private void cancelTiepDonLichHenDaChon() {
        AppointmentDetail dong = selectedRow();
        var auth = appointmentActor(dong, HanhDongQuyen.HUY);
        if (auth == null || !canChange(dong)) return;
        String ghiChu = JOptionPane.showInputDialog(this, "Nhập lý do hủy lịch hẹn #" + dong.id() + ":",
                "Hủy Lịch Hẹn", JOptionPane.QUESTION_MESSAGE);
        if (ghiChu == null) return;
        if (ghiChu.isBlank()) {
            JOptionPane.showMessageDialog(this, "Lý do hủy lịch hẹn không được để trống.");
            return;
        }
        xuLyTiepDonLichHenTheoTacVu(auth, "Không hủy được lịch hẹn", () -> {
            vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getLichHenTiepDonHandler()).cancelLichHen(dong.id(), auth.idCoSo(), auth.idNhanVien(), ghiChu);
            return null;
        }, ignored -> {});
    }

    // Kiểm tra trong đang chọn
    private void checkInSelected() {
        AppointmentDetail dong = selectedRow();
        var auth = appointmentActor(dong, HanhDongQuyen.GHI_NHAN_DEN_KHAM);
        if (auth == null || !canChange(dong)) return;
        boolean toanCoSo = PhanQuyenDesktop.coQuyenToanCoSo(auth, "LICH_HEN", HanhDongQuyen.GHI_NHAN_DEN_KHAM);
        RoomChoice[] cacPhong = gioVaoCacPhong.get().stream()
                .filter(room -> room.isHoatDong() && room.getId() != null && room.getId() > 0
                        && (toanCoSo || room.getMaKhoa() == auth.idKhoa()))
                .map(room -> new RoomChoice(room.getId(), room.getMaKhoa(),
                        room.getTenPhong() + " (#" + room.getId() + ")"))
                .toArray(RoomChoice[]::new);
        ServiceChoice[] cacDichVu = gioVaoCacDichVu.get().stream()
                .filter(service -> service.isHoatDong() && service.getId() != null && service.getId() > 0)
                .map(service -> new ServiceChoice(service.getId(),
                        service.getMaDichVu() + " - " + service.getTenDichVu()))
                .toArray(ServiceChoice[]::new);
        if (cacPhong.length == 0 || cacDichVu.length == 0) {
            lblTiepDonLichHenBamDongDeNapLen.setText("Chưa có phòng hoặc dịch vụ khám phù hợp. Kiểm tra danh mục và làm mới.");
            return;
        }
        JComboBox<RoomChoice> cmpTiepDonLichHenPhongDauVao = new JComboBox<>(cacPhong);
        JComboBox<ServiceChoice> cmpTiepDonLichHenDichVuDauVao = new JComboBox<>(cacDichVu);
        cmpTiepDonLichHenPhongDauVao.setSelectedIndex(-1);
        cmpTiepDonLichHenDichVuDauVao.setSelectedIndex(-1);
        JPanel pnlTiepDonLichHenBieuMau = new JPanel(new GridLayout(0, 1, 4, 4));
        pnlTiepDonLichHenBieuMau.add(new JLabel(dong.fullName() + " · Lịch hẹn #" + dong.id()));
        pnlTiepDonLichHenBieuMau.add(new JLabel("Phòng khám"));
        pnlTiepDonLichHenBieuMau.add(cmpTiepDonLichHenPhongDauVao);
        pnlTiepDonLichHenBieuMau.add(new JLabel("Dịch vụ khám thu phí"));
        pnlTiepDonLichHenBieuMau.add(cmpTiepDonLichHenDichVuDauVao);
        int cauTraLoi = JOptionPane.showConfirmDialog(this, pnlTiepDonLichHenBieuMau, "Tiếp Đón Từ Lịch Hẹn", JOptionPane.OK_CANCEL_OPTION);
        if (cauTraLoi != JOptionPane.OK_OPTION) return;
        RoomChoice phong = (RoomChoice) cmpTiepDonLichHenPhongDauVao.getSelectedItem();
        ServiceChoice dichVu = (ServiceChoice) cmpTiepDonLichHenDichVuDauVao.getSelectedItem();
        if (phong == null || dichVu == null) {
            lblTiepDonLichHenBamDongDeNapLen.setText("Vui lòng chọn phòng khám và dịch vụ trước khi tiếp đón.");
            return;
        }

        LocalDate homNay = LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
        xuLyTiepDonLichHenTheoTacVu(auth, "Không tiếp đón được từ lịch hẹn",
                () -> vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getLichHenTiepDonHandler()).recordDenKham(dong.id(), dong.patientId(), dong.doctorId(),
                        auth.idCoSo(), phong.departmentId(), phong.id(), dichVu.id(), dong.reason(), auth.idNhanVien(), homNay),
                receipt -> {
                    JOptionPane.showMessageDialog(this, "Đã tiếp đón vào hàng đợi (Lượt khám #"
                            + receipt.idLuotKham() + ", STT " + receipt.soThuTu() + ").",
                            "Tiếp Đón Thành Công", JOptionPane.INFORMATION_MESSAGE);
                    if (batDaKiemTraInHamGoiLai != null) batDaKiemTraInHamGoiLai.run();
                });
    }

    // Xử lý lịch hẹn actor
    private static boolean coQuyen(PhanQuyenNguCanh auth, HanhDongQuyen action) {
        return PhanQuyenDesktop.coQuyenTheoPhamVi(auth, "LICH_HEN", action);
    }

    private PhanQuyenNguCanh appointmentActor(AppointmentDetail row, HanhDongQuyen action) {
        if (row == null || hanhDongDangCho) return null;
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null || row.facilityId() != auth.idCoSo()
                || !coQuyen(auth, action)) {
            lblTiepDonLichHenBamDongDeNapLen.setText("Phiên hiện tại không có quyền thao tác lịch hẹn này.");
            return null;
        }
        return auth;
    }

    // Kiểm tra có được phép change
    private boolean canChange(AppointmentDetail row) {
        if ("CHO_XAC_NHAN".equals(row.status()) || "DA_XAC_NHAN".equals(row.status())) {
            return true;
        }
        JOptionPane.showMessageDialog(this, "Lịch hẹn không còn ở trạng thái chờ tiếp đón.");
        return false;
    }

    // Chạy lịch hẹn thao tác
    private <T> void xuLyTiepDonLichHenTheoTacVu(PhanQuyenNguCanh auth, String failureMessage,
                                          Callable<T> action, Consumer<T> onSuccess) {
        if (hanhDongDangCho || !auth.equals(KhamBenhPhienNguCanh.current())) return;
        hanhDongDangCho = true;
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception {
                return action.call();
            }

            @Override protected void done() {
                try {
                    if (!auth.equals(KhamBenhPhienNguCanh.current())) return;
                    onSuccess.accept(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    String chiTiet = ex.getCause() instanceof IllegalStateException ? ex.getCause().getMessage()
                            : "Kiểm tra kết nối rồi thử lại.";
                    JOptionPane.showMessageDialog(TiepDonLichHenThe.this, chiTiet, failureMessage,
                            JOptionPane.ERROR_MESSAGE);
                } finally {
                    hanhDongDangCho = false;
                    if (auth.equals(KhamBenhPhienNguCanh.current())) loadTiepDonLichHen();
                }
            }
        }.execute();
    }
}

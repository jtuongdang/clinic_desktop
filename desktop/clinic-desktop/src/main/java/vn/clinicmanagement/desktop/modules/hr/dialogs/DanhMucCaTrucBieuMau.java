package vn.clinicmanagement.desktop.modules.hr.dialogs;

import vn.clinicmanagement.application.hr.handler.LichLamViecChamCongHandler;
import vn.clinicmanagement.application.hr.interfaces.INhanSuRepository;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.ShiftDetail;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.ShiftTypeOption;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/**
 * Hộp thoại quản lý danh mục Ca Trực (dbo.CaTruc).
 */
public final class DanhMucCaTrucBieuMau extends JPanel {
    public static final String TIEU_DE = "Quản Lý Danh Mục Ca Trực";
    private static final DateTimeFormatter THOI_GIAN_DINH_DANG = DateTimeFormatter.ofPattern("HH:mm");

    private final INhanSuRepository congDoc;
    private final int maNguoiThucHienThanhVien;
    private final DefaultTableModel moHinhThanhVien = new DefaultTableModel(
            new String[]{"ID", "Loại ca", "Tên ca trực", "Giờ bắt đầu", "Giờ kết thúc", "Hoạt động"}, 0) {
        // Kiểm tra ô trong bảng có cho phép sửa không
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable tblNhanSuDanhMucCaTruc = new JTable(moHinhThanhVien);

    private final JComboBox<ShiftTypeOption> cmpNhanSuDanhMucCaTrucLoai = new JComboBox<>();
    private final JTextField txtNhanSuDanhMucCaTrucTen = new JTextField(16);
    private final JTextField txtNhanSuDanhMucCaTrucBatDau = new JTextField("07:30", 8);
    private final JTextField txtNhanSuDanhMucCaTrucKetThuc = new JTextField("11:30", 8);
    private final JCheckBox chkNhanSuDanhMucCaTrucDangHoatDong = new JCheckBox("Đang hoạt động", true);
    private final JLabel lblNhanSuDanhMucCaTrucChonMotCaDeSua = new JLabel("Chọn một ca để sửa hoặc nhấn Làm Mới để thêm ca mới.");

    private List<ShiftDetail> tatCaCacCaTruc = List.of();
    private int maDangSua = 0;

    public DanhMucCaTrucBieuMau(INhanSuRepository readPort, int actorId) {
        this.congDoc = Objects.requireNonNull(readPort, "readPort");
        this.maNguoiThucHienThanhVien = actorId;
        setLayout(new BorderLayout(0, 8));
        setBackground(new Color(249, 249, 249));
        setBorder(new EmptyBorder(10, 12, 10, 12));

        tblNhanSuDanhMucCaTruc.setRowHeight(24);
        tblNhanSuDanhMucCaTruc.setFont(UngDungPhongChu.THAN);
        tblNhanSuDanhMucCaTruc.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblNhanSuDanhMucCaTruc.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) selectNhanSuDanhMucCaTrucTheoDong();
        });
        add(new JScrollPane(tblNhanSuDanhMucCaTruc), BorderLayout.CENTER);

        JPanel pnlNhanSuDanhMucCaTrucBieuMauBaoLai = new JPanel(new BorderLayout(0, 6));
        pnlNhanSuDanhMucCaTrucBieuMauBaoLai.setOpaque(false);
        pnlNhanSuDanhMucCaTrucBieuMauBaoLai.setBorder(BorderFactory.createTitledBorder("Thông tin Ca Trực"));

        JPanel pnlNhanSuDanhMucCaTrucLuoi = new JPanel(new GridLayout(2, 4, 10, 6));
        pnlNhanSuDanhMucCaTrucLuoi.setOpaque(false);
        pnlNhanSuDanhMucCaTrucLuoi.setBorder(new EmptyBorder(4, 8, 4, 8));
        pnlNhanSuDanhMucCaTrucLuoi.add(new JLabel("Loại ca:"));
        pnlNhanSuDanhMucCaTrucLuoi.add(cmpNhanSuDanhMucCaTrucLoai);
        pnlNhanSuDanhMucCaTrucLuoi.add(new JLabel("Tên ca trực (*):"));
        pnlNhanSuDanhMucCaTrucLuoi.add(txtNhanSuDanhMucCaTrucTen);
        pnlNhanSuDanhMucCaTrucLuoi.add(new JLabel("Giờ bắt đầu (HH:mm):"));
        pnlNhanSuDanhMucCaTrucLuoi.add(txtNhanSuDanhMucCaTrucBatDau);
        pnlNhanSuDanhMucCaTrucLuoi.add(new JLabel("Giờ kết thúc (HH:mm):"));
        pnlNhanSuDanhMucCaTrucLuoi.add(txtNhanSuDanhMucCaTrucKetThuc);
        pnlNhanSuDanhMucCaTrucBieuMauBaoLai.add(pnlNhanSuDanhMucCaTrucLuoi, BorderLayout.CENTER);

        JPanel pnlNhanSuDanhMucCaTrucHanhDong = new JPanel(new BorderLayout());
        pnlNhanSuDanhMucCaTrucHanhDong.setOpaque(false);
        pnlNhanSuDanhMucCaTrucHanhDong.setBorder(new EmptyBorder(0, 8, 4, 8));
        chkNhanSuDanhMucCaTrucDangHoatDong.setOpaque(false);
        pnlNhanSuDanhMucCaTrucHanhDong.add(chkNhanSuDanhMucCaTrucDangHoatDong, BorderLayout.WEST);

        JPanel pnlNhanSuDanhMucCaTrucBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlNhanSuDanhMucCaTrucBtns.setOpaque(false);
        JButton btnNhanSuDanhMucCaTrucThemMoiDatLai = new JButton("Thêm Mới (Reset)");
        btnNhanSuDanhMucCaTrucThemMoiDatLai.addActionListener(e -> resetForm());
        JButton btnNhanSuDanhMucCaTrucLuuCaTruc = new JButton("Lưu Ca Trực");
        btnNhanSuDanhMucCaTrucLuuCaTruc.setFont(UngDungPhongChu.THAN_DAM);
        btnNhanSuDanhMucCaTrucLuuCaTruc.setForeground(new Color(18, 92, 166));
        btnNhanSuDanhMucCaTrucLuuCaTruc.addActionListener(e -> saveNhanSuDanhMucCaTruc());
        pnlNhanSuDanhMucCaTrucBtns.add(btnNhanSuDanhMucCaTrucThemMoiDatLai);
        pnlNhanSuDanhMucCaTrucBtns.add(btnNhanSuDanhMucCaTrucLuuCaTruc);
        pnlNhanSuDanhMucCaTrucHanhDong.add(pnlNhanSuDanhMucCaTrucBtns, BorderLayout.EAST);
        pnlNhanSuDanhMucCaTrucBieuMauBaoLai.add(pnlNhanSuDanhMucCaTrucHanhDong, BorderLayout.SOUTH);

        JPanel pnlNhanSuDanhMucCaTrucPhiaDuoi = new JPanel(new BorderLayout(0, 6));
        pnlNhanSuDanhMucCaTrucPhiaDuoi.setOpaque(false);
        pnlNhanSuDanhMucCaTrucPhiaDuoi.add(pnlNhanSuDanhMucCaTrucBieuMauBaoLai, BorderLayout.CENTER);
        lblNhanSuDanhMucCaTrucChonMotCaDeSua.setFont(UngDungPhongChu.NHO);
        pnlNhanSuDanhMucCaTrucPhiaDuoi.add(lblNhanSuDanhMucCaTrucChonMotCaDeSua, BorderLayout.SOUTH);
        add(pnlNhanSuDanhMucCaTrucPhiaDuoi, BorderLayout.SOUTH);

        loadNhanSuDanhMucCaTruc();
    }

    // Tải dữ liệu từ hệ thống lên giao diện
    private void loadNhanSuDanhMucCaTruc() {
        new SwingWorker<Void, Void>() {
            List<ShiftTypeOption> cacLoaiThanhVien;
            List<ShiftDetail> cacCaTruc;

            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected Void doInBackground() {
                cacLoaiThanhVien = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new LichLamViecChamCongHandler(congDoc)).getDanhSachLoaiCaTruc();
                cacCaTruc = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new LichLamViecChamCongHandler(congDoc)).getToanBoCaTruc();
                return null;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    get();
                    cmpNhanSuDanhMucCaTrucLoai.removeAllItems();
                    for (ShiftTypeOption t : cacLoaiThanhVien) cmpNhanSuDanhMucCaTrucLoai.addItem(t);
                    tatCaCacCaTruc = cacCaTruc;
                    moHinhThanhVien.setRowCount(0);
                    for (ShiftDetail s : tatCaCacCaTruc) {
                        moHinhThanhVien.addRow(new Object[]{
                                s.id(), s.tenLoaiCaTruc(), s.ten(),
                                s.gioBatDau().format(THOI_GIAN_DINH_DANG), s.gioKetThuc().format(THOI_GIAN_DINH_DANG),
                                s.dangHoatDong() ? "Đang hoạt động" : "Ngưng"
                        });
                    }
                    lblNhanSuDanhMucCaTrucChonMotCaDeSua.setText("Đã tải " + tatCaCacCaTruc.size() + " ca trực.");
                } catch (Exception ex) {
                    lblNhanSuDanhMucCaTrucChonMotCaDeSua.setText("Lỗi tải ca trực: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Xử lý sự kiện dòng đang chọn
    private void selectNhanSuDanhMucCaTrucTheoDong() {
        int r = tblNhanSuDanhMucCaTruc.getSelectedRow();
        if (r < 0 || r >= tatCaCacCaTruc.size()) return;
        ShiftDetail s = tatCaCacCaTruc.get(r);
        maDangSua = s.id();
        for (int i = 0; i < cmpNhanSuDanhMucCaTrucLoai.getItemCount(); i++) {
            if (cmpNhanSuDanhMucCaTrucLoai.getItemAt(i).id() == s.idLoaiCaTruc()) {
                cmpNhanSuDanhMucCaTrucLoai.setSelectedIndex(i);
                break;
            }
        }
        txtNhanSuDanhMucCaTrucTen.setText(s.ten());
        txtNhanSuDanhMucCaTrucBatDau.setText(s.gioBatDau().format(THOI_GIAN_DINH_DANG));
        txtNhanSuDanhMucCaTrucKetThuc.setText(s.gioKetThuc().format(THOI_GIAN_DINH_DANG));
        chkNhanSuDanhMucCaTrucDangHoatDong.setSelected(s.dangHoatDong());
        lblNhanSuDanhMucCaTrucChonMotCaDeSua.setText("Đang sửa ca #" + s.id() + ": " + s.ten());
    }

    // Đặt lại biểu mẫu về trạng thái ban đầu
    private void resetForm() {
        maDangSua = 0;
        tblNhanSuDanhMucCaTruc.clearSelection();
        txtNhanSuDanhMucCaTrucTen.setText("");
        txtNhanSuDanhMucCaTrucBatDau.setText("07:30");
        txtNhanSuDanhMucCaTrucKetThuc.setText("11:30");
        chkNhanSuDanhMucCaTrucDangHoatDong.setSelected(true);
        lblNhanSuDanhMucCaTrucChonMotCaDeSua.setText("Nhập thông tin ca mới và bấm Lưu Ca Trực.");
    }

    // Lưu ca trực
    private void saveNhanSuDanhMucCaTruc() {
        if (!(cmpNhanSuDanhMucCaTrucLoai.getSelectedItem() instanceof ShiftTypeOption loai)) return;
        String ten = txtNhanSuDanhMucCaTrucTen.getText().trim();
        if (ten.isEmpty()) {
            lblNhanSuDanhMucCaTrucChonMotCaDeSua.setText("Tên ca trực không được để trống.");
            return;
        }
        LocalTime st;
        LocalTime et;
        try {
            st = LocalTime.parse(txtNhanSuDanhMucCaTrucBatDau.getText().trim(), THOI_GIAN_DINH_DANG);
            et = LocalTime.parse(txtNhanSuDanhMucCaTrucKetThuc.getText().trim(), THOI_GIAN_DINH_DANG);
        } catch (Exception ex) {
            lblNhanSuDanhMucCaTrucChonMotCaDeSua.setText("Giờ phải đúng định dạng HH:mm (ví dụ 07:30).");
            return;
        }
        ShiftDetail chiTiet = new ShiftDetail(maDangSua, loai.id(), loai.ten(), ten, st, et, chkNhanSuDanhMucCaTrucDangHoatDong.isSelected());
        new SwingWorker<Void, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected Void doInBackground() {
                vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new LichLamViecChamCongHandler(congDoc)).saveCaTruc(chiTiet, maNguoiThucHienThanhVien);
                return null;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    get();
                    resetForm();
                    loadNhanSuDanhMucCaTruc();
                    lblNhanSuDanhMucCaTrucChonMotCaDeSua.setText("Đã lưu ca trực thành công.");
                } catch (Exception ex) {
                    lblNhanSuDanhMucCaTrucChonMotCaDeSua.setText("Lỗi lưu ca trực: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Hiển thị hộp thoại
    public static void openNhanSuDanhMucCaTrucHopThoai(Component parent, INhanSuRepository readPort, int actorId) {
        Window chuSoHuu = parent != null ? SwingUtilities.getWindowAncestor(parent) : null;
        JDialog hopThoai = new JDialog(chuSoHuu, TIEU_DE, Dialog.ModalityType.APPLICATION_MODAL);
        hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        hopThoai.setContentPane(new DanhMucCaTrucBieuMau(readPort, actorId));
        hopThoai.setSize(760, 480);
        hopThoai.setLocationRelativeTo(chuSoHuu);
        hopThoai.setVisible(true);
    }
}

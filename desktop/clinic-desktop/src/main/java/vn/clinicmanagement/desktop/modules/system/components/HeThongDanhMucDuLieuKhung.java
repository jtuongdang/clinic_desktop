package vn.clinicmanagement.desktop.modules.system.components;

import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongBangQuanTriRepository;
import vn.clinicmanagement.application.system.interfaces.IHeThongBangQuanTriRepository.DepartmentRecord;
import vn.clinicmanagement.application.system.interfaces.IHeThongBangQuanTriRepository.OptionItem;
import vn.clinicmanagement.application.system.interfaces.IHeThongBangQuanTriRepository.RoomRecord;
import vn.clinicmanagement.application.system.interfaces.IHeThongBangQuanTriRepository.WarehouseRecord;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Khung dữ liệu nội tuyến (hiển thị ngay bên dưới bảng chính, đồng bộ phong cách Báo Cáo)
 * cho các danh mục có bảng CSDL tương ứng.
 */
public final class HeThongDanhMucDuLieuKhung extends JPanel {

    private static final Color LUOI = new Color(221, 227, 234);
    private static final Color TIEU_DE_MAU_NEN = new Color(234, 239, 245);
    private static final Color XANH_DUONG = new Color(0, 142, 255);

    private final String tenMatHangThanhVien;
    private final DefaultTableModel moHinhThanhVien;
    private final JTable tblHeThongDanhMucDuLieu;
    private final TableRowSorter<DefaultTableModel> boSapXepThanhVien;
    private final JTextField txtHeThongDanhMucDuLieuTimKiem;
    private final JLabel lblHeThongDanhMucDuLieuTrangThai;

    public HeThongDanhMucDuLieuKhung(String itemName, Runnable onClose) {
        super(new BorderLayout());
        this.tenMatHangThanhVien = itemName;
        setBackground(Color.WHITE);

        JPanel pnlHeThongDanhMucDuLieuTren = new JPanel(new BorderLayout(8, 0));
        pnlHeThongDanhMucDuLieuTren.setBackground(new Color(235, 241, 247));
        pnlHeThongDanhMucDuLieuTren.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(189, 202, 215)),
                new EmptyBorder(4, 10, 4, 8)));

        JLabel lblHeThongDanhMucDuLieuTieuDe = new JLabel(itemName);
        lblHeThongDanhMucDuLieuTieuDe.setFont(UngDungPhongChu.THAN_DAM);
        lblHeThongDanhMucDuLieuTieuDe.setForeground(new Color(35, 43, 53));

        JPanel pnlHeThongDanhMucDuLieuPhaiHanhDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pnlHeThongDanhMucDuLieuPhaiHanhDong.setOpaque(false);
        txtHeThongDanhMucDuLieuTimKiem = new JTextField(20);
        txtHeThongDanhMucDuLieuTimKiem.setFont(UngDungPhongChu.NHO);
        txtHeThongDanhMucDuLieuTimKiem.putClientProperty("JTextField.placeholderText", "Lọc nhanh...");

        JButton btnHeThongDanhMucDuLieuLamMoi = new JButton("Làm mới");
        btnHeThongDanhMucDuLieuLamMoi.setFont(UngDungPhongChu.NHO);
        btnHeThongDanhMucDuLieuLamMoi.setFocusPainted(false);
        btnHeThongDanhMucDuLieuLamMoi.addActionListener(e -> loadHeThongDanhMucDuLieu());

        JButton btnHeThongDanhMucDuLieuDong = new JButton("✕ Đóng");
        btnHeThongDanhMucDuLieuDong.setFont(UngDungPhongChu.NHO);
        btnHeThongDanhMucDuLieuDong.setFocusPainted(false);
        btnHeThongDanhMucDuLieuDong.addActionListener(e -> onClose.run());

        if (isEditableEntity()) {
            JButton btnHeThongDanhMucDuLieuThem = new JButton("+ Thêm");
            btnHeThongDanhMucDuLieuThem.setFont(UngDungPhongChu.NHO_DAM);
            btnHeThongDanhMucDuLieuThem.setFocusPainted(false);
            btnHeThongDanhMucDuLieuThem.addActionListener(e -> addHeThongDanhMucMoi());

            JButton btnHeThongDanhMucDuLieuSua = new JButton("Sửa");
            btnHeThongDanhMucDuLieuSua.setFont(UngDungPhongChu.NHO);
            btnHeThongDanhMucDuLieuSua.setFocusPainted(false);
            btnHeThongDanhMucDuLieuSua.addActionListener(e -> suaHeThongDanhMucDaChon());

            JButton btnHeThongDanhMucDuLieuKhoaMo = new JButton("Khóa / Mở");
            btnHeThongDanhMucDuLieuKhoaMo.setFont(UngDungPhongChu.NHO);
            btnHeThongDanhMucDuLieuKhoaMo.setFocusPainted(false);
            btnHeThongDanhMucDuLieuKhoaMo.addActionListener(e -> doiHeThongDanhMucTrangThaiHoatDong());

            pnlHeThongDanhMucDuLieuPhaiHanhDong.add(btnHeThongDanhMucDuLieuThem);
            pnlHeThongDanhMucDuLieuPhaiHanhDong.add(btnHeThongDanhMucDuLieuSua);
            pnlHeThongDanhMucDuLieuPhaiHanhDong.add(btnHeThongDanhMucDuLieuKhoaMo);
        }
        pnlHeThongDanhMucDuLieuPhaiHanhDong.add(new JLabel("Tìm:"));
        pnlHeThongDanhMucDuLieuPhaiHanhDong.add(txtHeThongDanhMucDuLieuTimKiem);
        pnlHeThongDanhMucDuLieuPhaiHanhDong.add(btnHeThongDanhMucDuLieuLamMoi);
        pnlHeThongDanhMucDuLieuPhaiHanhDong.add(btnHeThongDanhMucDuLieuDong);
        pnlHeThongDanhMucDuLieuTren.add(lblHeThongDanhMucDuLieuTieuDe, BorderLayout.WEST);
        pnlHeThongDanhMucDuLieuTren.add(pnlHeThongDanhMucDuLieuPhaiHanhDong, BorderLayout.EAST);
        add(pnlHeThongDanhMucDuLieuTren, BorderLayout.NORTH);

        moHinhThanhVien = new DefaultTableModel(columnsFor(itemName), 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tblHeThongDanhMucDuLieu = new JTable(moHinhThanhVien);
        tblHeThongDanhMucDuLieu.setFont(UngDungPhongChu.THAN);
        tblHeThongDanhMucDuLieu.setRowHeight(24);
        tblHeThongDanhMucDuLieu.setShowGrid(true);
        tblHeThongDanhMucDuLieu.setGridColor(LUOI);
        tblHeThongDanhMucDuLieu.setFillsViewportHeight(true);
        tblHeThongDanhMucDuLieu.setSelectionBackground(XANH_DUONG);
        tblHeThongDanhMucDuLieu.setSelectionForeground(Color.WHITE);
        tblHeThongDanhMucDuLieu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        if (isEditableEntity()) {
            tblHeThongDanhMucDuLieu.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2 && tblHeThongDanhMucDuLieu.getSelectedRow() >= 0) {
                        suaHeThongDanhMucDaChon();
                    }
                }
            });
        }
        tblHeThongDanhMucDuLieu.getTableHeader().setPreferredSize(new Dimension(0, 26));
        tblHeThongDanhMucDuLieu.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblHeThongDanhMucDuLieuDanhSach, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(tblHeThongDanhMucDuLieuDanhSach, v, false, false, r, c);
                setFont(UngDungPhongChu.THAN_DAM);
                setBackground(TIEU_DE_MAU_NEN);
                setForeground(new Color(35, 43, 53));
                setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 1, LUOI), new EmptyBorder(0, 8, 0, 4)));
                return this;
            }
        });
        boSapXepThanhVien = new TableRowSorter<>(moHinhThanhVien);
        tblHeThongDanhMucDuLieu.setRowSorter(boSapXepThanhVien);

        txtHeThongDanhMucDuLieuTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { locHeThongDanhMucTheoTuKhoa(); }
            @Override public void removeUpdate(DocumentEvent e) { locHeThongDanhMucTheoTuKhoa(); }
            @Override public void changedUpdate(DocumentEvent e) { locHeThongDanhMucTheoTuKhoa(); }
        });

        JScrollPane scrHeThongDanhMucDuLieuCuon = new JScrollPane(tblHeThongDanhMucDuLieu);
        scrHeThongDanhMucDuLieuCuon.setBorder(null);
        scrHeThongDanhMucDuLieuCuon.getViewport().setBackground(Color.WHITE);
        add(scrHeThongDanhMucDuLieuCuon, BorderLayout.CENTER);

        lblHeThongDanhMucDuLieuTrangThai = new JLabel("Đang tải dữ liệu...");
        lblHeThongDanhMucDuLieuTrangThai.setFont(UngDungPhongChu.NHO);
        lblHeThongDanhMucDuLieuTrangThai.setBorder(new EmptyBorder(3, 10, 3, 10));
        add(lblHeThongDanhMucDuLieuTrangThai, BorderLayout.SOUTH);

        loadHeThongDanhMucDuLieu();
    }

    // Lọc danh sách theo điều kiện đang chọn
    private void locHeThongDanhMucTheoTuKhoa() {
        String vanBan = txtHeThongDanhMucDuLieuTimKiem.getText();
        if (vanBan == null || vanBan.trim().isEmpty()) {
            boSapXepThanhVien.setRowFilter(null);
        } else {
            boSapXepThanhVien.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(vanBan.trim())));
        }
    }

    // Tải dữ liệu bất đồng bộ
    private void loadHeThongDanhMucDuLieu() {
        lblHeThongDanhMucDuLieuTrangThai.setText("Đang tải dữ liệu...");
        new SwingWorker<List<Object[]>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<Object[]> doInBackground() throws Exception {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getHeThongBangQuanTriHandler()).getDanhMuc(tenMatHangThanhVien);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    List<Object[]> cacDong = get();
                    moHinhThanhVien.setRowCount(0);
                    for (Object[] r : cacDong) moHinhThanhVien.addRow(r);
                    lblHeThongDanhMucDuLieuTrangThai.setText("Tổng số dòng: " + cacDong.size());
                } catch (Exception ex) {
                    lblHeThongDanhMucDuLieuTrangThai.setText("Không thể tải dữ liệu: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private boolean isDepartmentMode() {
        return "Danh Sách Khoa".equals(tenMatHangThanhVien);
    }

    private boolean isRoomMode() {
        return "Danh Sách Phòng".equals(tenMatHangThanhVien);
    }

    private boolean isWarehouseMode() {
        return "Danh Sách Phòng Lưu Thuốc".equals(tenMatHangThanhVien);
    }

    private boolean isEditableEntity() {
        return isDepartmentMode() || isRoomMode() || isWarehouseMode();
    }

    private Integer currentActorId() {
        int uid = NguoiDungPhien.getInstance().getUserId();
        return uid > 0 ? uid : null;
    }

    private int selectedEntityId() {
        int dongHienThi = tblHeThongDanhMucDuLieu.getSelectedRow();
        if (dongHienThi < 0) return -1;
        int dongMoHinh = tblHeThongDanhMucDuLieu.convertRowIndexToModel(dongHienThi);
        try {
            return Integer.parseInt(Objects.toString(moHinhThanhVien.getValueAt(dongMoHinh, 0), "").trim());
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    private boolean selectedEntityActive() {
        int dongHienThi = tblHeThongDanhMucDuLieu.getSelectedRow();
        if (dongHienThi < 0) return true;
        int dongMoHinh = tblHeThongDanhMucDuLieu.convertRowIndexToModel(dongHienThi);
        String st = Objects.toString(moHinhThanhVien.getValueAt(dongMoHinh, moHinhThanhVien.getColumnCount() - 1), "").trim();
        return "Hoạt động".equalsIgnoreCase(st) || "HOAT_DONG".equalsIgnoreCase(st);
    }

    private String selectedEntityName() {
        int dongHienThi = tblHeThongDanhMucDuLieu.getSelectedRow();
        if (dongHienThi < 0) return "";
        int dongMoHinh = tblHeThongDanhMucDuLieu.convertRowIndexToModel(dongHienThi);
        return Objects.toString(moHinhThanhVien.getValueAt(dongMoHinh, 1), "");
    }

    private void addHeThongDanhMucMoi() {
        if (isDepartmentMode()) {
            openHeThongDanhMucKhoaPhong(null);
        } else if (isRoomMode()) {
            openHeThongDanhMucPhong(null);
        } else if (isWarehouseMode()) {
            openHeThongDanhMucKho(null);
        }
    }

    private void suaHeThongDanhMucDaChon() {
        int id = selectedEntityId();
        if (id <= 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một dòng để sửa.", tenMatHangThanhVien, JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (isDepartmentMode()) {
            openHeThongDanhMucKhoaPhong(id);
        } else if (isRoomMode()) {
            openHeThongDanhMucPhong(id);
        } else if (isWarehouseMode()) {
            openHeThongDanhMucKho(id);
        }
    }

    private void doiHeThongDanhMucTrangThaiHoatDong() {
        int id = selectedEntityId();
        if (id <= 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một dòng để khóa / mở khóa.", tenMatHangThanhVien, JOptionPane.WARNING_MESSAGE);
            return;
        }
        boolean dangHoatDong = selectedEntityActive();
        boolean keTiepHoatDong = !dangHoatDong;
        String nhan = isDepartmentMode() ? "Khoa" : (isRoomMode() ? "Phòng" : "Kho");
        String vanBanHanhDong = keTiepHoatDong ? "mở hoạt động lại" : "ngừng hoạt động";
        int cauTraLoi = JOptionPane.showConfirmDialog(this,
                "Bạn có chắc muốn " + vanBanHanhDong + " " + nhan + " \"" + selectedEntityName() + "\"?",
                tenMatHangThanhVien, JOptionPane.YES_NO_OPTION);
        if (cauTraLoi != JOptionPane.YES_OPTION) return;

        Integer maNguoiThucHien = currentActorId();
        lblHeThongDanhMucDuLieuTrangThai.setText("Đang cập nhật trạng thái...");
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                try {
                    if (isDepartmentMode()) vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getHeThongBangQuanTriHandler()).updateTrangThaiHoatDongKhoa(id, keTiepHoatDong, maNguoiThucHien);
                    else if (isRoomMode()) vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getHeThongBangQuanTriHandler()).updateTrangThaiHoatDongPhong(id, keTiepHoatDong, maNguoiThucHien);
                    else vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getHeThongBangQuanTriHandler()).updateTrangThaiHoatDongKho(id, keTiepHoatDong, maNguoiThucHien);
                    return null;
                } catch (Exception ex) {
                    return ex.getMessage();
                }
            }

            @Override protected void done() {
                try {
                    String err = get();
                    if (err != null) {
                        lblHeThongDanhMucDuLieuTrangThai.setText("Lỗi cập nhật trạng thái.");
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuKhung.this,
                                "Không thể cập nhật trạng thái: " + err, tenMatHangThanhVien, JOptionPane.ERROR_MESSAGE);
                    } else {
                        loadHeThongDanhMucDuLieu();
                    }
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    private void openHeThongDanhMucKhoaPhong(Integer editId) {
        lblHeThongDanhMucDuLieuTrangThai.setText("Đang tải thông tin khoa...");
        new SwingWorker<Object[], Void>() {
            private String loiThanhVien;
            @Override protected Object[] doInBackground() {
                try {
                    List<OptionItem> cacCoSo = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getHeThongBangQuanTriHandler()).getDanhSachCoSo();
                    DepartmentRecord rec = editId != null ? vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getHeThongBangQuanTriHandler()).findKhoa(editId) : null;
                    return new Object[]{cacCoSo, rec};
                } catch (Exception ex) {
                    loiThanhVien = ex.getMessage();
                    return null;
                }
            }

            @Override protected void done() {
                try {
                    Object[] daTai = get();
                    if (loiThanhVien != null || daTai == null) {
                        lblHeThongDanhMucDuLieuTrangThai.setText("Không tải được danh sách cơ sở.");
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuKhung.this,
                                "Không tải được dữ liệu: " + Objects.toString(loiThanhVien, ""), tenMatHangThanhVien, JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    @SuppressWarnings("unchecked")
                    List<OptionItem> cacCoSo = (List<OptionItem>) daTai[0];
                    DepartmentRecord rec = (DepartmentRecord) daTai[1];
                    if (cacCoSo.isEmpty()) {
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuKhung.this,
                                "Chưa có Cơ Sở nào trong CSDL.", tenMatHangThanhVien, JOptionPane.WARNING_MESSAGE);
                        return;
                    }

                    JComboBox<OptionItem> cmpHeThongDanhMucDuLieuCoSo2 = new JComboBox<>(cacCoSo.toArray(new OptionItem[0]));
                    int maDichCoSo = rec != null ? rec.facilityId() : NguoiDungPhien.getInstance().getFacilityId();
                    for (int i = 0; i < cacCoSo.size(); i++) {
                        if (cacCoSo.get(i).id() == maDichCoSo) {
                            cmpHeThongDanhMucDuLieuCoSo2.setSelectedIndex(i);
                            break;
                        }
                    }
                    JTextField txtHeThongDanhMucDuLieuTen = new JTextField(rec != null ? rec.name() : "", 26);
                    JTextField txtHeThongDanhMucDuLieuDesc = new JTextField(rec != null ? rec.description() : "", 26);
                    JCheckBox chkHeThongDanhMucDuLieuDangHoatDong = new JCheckBox("Đang hoạt động", rec == null || rec.active());

                    JPanel pnlHeThongDanhMucDuLieuBieuMau3 = new JPanel(new GridBagLayout());
                    GridBagConstraints gc = new GridBagConstraints();
                    gc.insets = new Insets(4, 4, 4, 4);
                    gc.anchor = GridBagConstraints.WEST;
                    gc.fill = GridBagConstraints.HORIZONTAL;
                    gc.gridx = 0; gc.gridy = 0; gc.weightx = 0; pnlHeThongDanhMucDuLieuBieuMau3.add(new JLabel("Cơ sở (*):"), gc);
                    gc.gridx = 1; gc.weightx = 1; pnlHeThongDanhMucDuLieuBieuMau3.add(cmpHeThongDanhMucDuLieuCoSo2, gc);
                    gc.gridx = 0; gc.gridy = 1; gc.weightx = 0; pnlHeThongDanhMucDuLieuBieuMau3.add(new JLabel("Tên khoa (*):"), gc);
                    gc.gridx = 1; gc.weightx = 1; pnlHeThongDanhMucDuLieuBieuMau3.add(txtHeThongDanhMucDuLieuTen, gc);
                    gc.gridx = 0; gc.gridy = 2; gc.weightx = 0; pnlHeThongDanhMucDuLieuBieuMau3.add(new JLabel("Mô tả:"), gc);
                    gc.gridx = 1; gc.weightx = 1; pnlHeThongDanhMucDuLieuBieuMau3.add(txtHeThongDanhMucDuLieuDesc, gc);
                    gc.gridx = 1; gc.gridy = 3; gc.weightx = 1; pnlHeThongDanhMucDuLieuBieuMau3.add(chkHeThongDanhMucDuLieuDangHoatDong, gc);

                    String tieuDe = editId == null ? "Thêm Khoa Mới" : "Sửa Thông Tin Khoa #" + editId;
                    int cauTraLoi = JOptionPane.showConfirmDialog(HeThongDanhMucDuLieuKhung.this, pnlHeThongDanhMucDuLieuBieuMau3, tieuDe,
                            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                    if (cauTraLoi != JOptionPane.OK_OPTION) {
                        lblHeThongDanhMucDuLieuTrangThai.setText("Tổng số dòng: " + moHinhThanhVien.getRowCount());
                        return;
                    }
                    OptionItem daChonCoSo = (OptionItem) cmpHeThongDanhMucDuLieuCoSo2.getSelectedItem();
                    int facId = daChonCoSo != null ? daChonCoSo.id() : 0;
                    String ten = txtHeThongDanhMucDuLieuTen.getText().trim();
                    String desc = txtHeThongDanhMucDuLieuDesc.getText().trim();
                    boolean hoatDong = chkHeThongDanhMucDuLieuDangHoatDong.isSelected();
                    if (ten.isEmpty()) {
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuKhung.this,
                                "Vui lòng nhập Tên Khoa.", tieuDe, JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    Integer maNguoiThucHien = currentActorId();
                    lblHeThongDanhMucDuLieuTrangThai.setText("Đang lưu Khoa vào CSDL...");
                    new SwingWorker<String, Void>() {
                        @Override protected String doInBackground() {
                            try {
                                vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getHeThongBangQuanTriHandler()).saveKhoa(editId, facId, ten, desc, hoatDong, maNguoiThucHien);
                                return null;
                            } catch (Exception ex) {
                                return ex.getMessage();
                            }
                        }

                        @Override protected void done() {
                            try {
                                String err = get();
                                if (err != null) {
                                    lblHeThongDanhMucDuLieuTrangThai.setText("Lỗi lưu Khoa.");
                                    JOptionPane.showMessageDialog(HeThongDanhMucDuLieuKhung.this,
                                            "Không thể lưu Khoa: " + err, tieuDe, JOptionPane.ERROR_MESSAGE);
                                } else {
                                    loadHeThongDanhMucDuLieu();
                                }
                            } catch (Exception ignored) {}
                        }
                    }.execute();
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    private void openHeThongDanhMucPhong(Integer editId) {
        lblHeThongDanhMucDuLieuTrangThai.setText("Đang tải thông tin phòng...");
        new SwingWorker<Object[], Void>() {
            private String loiThanhVien;
            @Override protected Object[] doInBackground() {
                try {
                    List<OptionItem> cacKhoa = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getHeThongBangQuanTriHandler()).getDanhSachKhoa();
                    RoomRecord rec = editId != null ? vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getHeThongBangQuanTriHandler()).findPhong(editId) : null;
                    return new Object[]{cacKhoa, rec};
                } catch (Exception ex) {
                    loiThanhVien = ex.getMessage();
                    return null;
                }
            }

            @Override protected void done() {
                try {
                    Object[] daTai = get();
                    if (loiThanhVien != null || daTai == null) {
                        lblHeThongDanhMucDuLieuTrangThai.setText("Không tải được danh sách khoa.");
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuKhung.this,
                                "Không tải được dữ liệu: " + Objects.toString(loiThanhVien, ""), tenMatHangThanhVien, JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    @SuppressWarnings("unchecked")
                    List<OptionItem> cacKhoa = (List<OptionItem>) daTai[0];
                    RoomRecord rec = (RoomRecord) daTai[1];
                    if (cacKhoa.isEmpty()) {
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuKhung.this,
                                "Chưa có Khoa nào trong CSDL. Vui lòng tạo Khoa trước.", tenMatHangThanhVien, JOptionPane.WARNING_MESSAGE);
                        return;
                    }

                    JComboBox<OptionItem> cmpHeThongDanhMucDuLieuKhoa = new JComboBox<>(cacKhoa.toArray(new OptionItem[0]));
                    int maDichKhoa = rec != null ? rec.departmentId() : NguoiDungPhien.getInstance().getDepartmentId();
                    for (int i = 0; i < cacKhoa.size(); i++) {
                        if (cacKhoa.get(i).id() == maDichKhoa) {
                            cmpHeThongDanhMucDuLieuKhoa.setSelectedIndex(i);
                            break;
                        }
                    }
                    JTextField txtHeThongDanhMucDuLieuTen3 = new JTextField(rec != null ? rec.name() : "", 26);
                    JTextField txtHeThongDanhMucDuLieuLoc = new JTextField(rec != null ? rec.location() : "", 26);
                    JCheckBox chkHeThongDanhMucDuLieuDangHoatDong2 = new JCheckBox("Đang hoạt động", rec == null || rec.active());

                    JPanel pnlHeThongDanhMucDuLieuBieuMau = new JPanel(new GridBagLayout());
                    GridBagConstraints gc = new GridBagConstraints();
                    gc.insets = new Insets(4, 4, 4, 4);
                    gc.anchor = GridBagConstraints.WEST;
                    gc.fill = GridBagConstraints.HORIZONTAL;
                    gc.gridx = 0; gc.gridy = 0; gc.weightx = 0; pnlHeThongDanhMucDuLieuBieuMau.add(new JLabel("Khoa (*):"), gc);
                    gc.gridx = 1; gc.weightx = 1; pnlHeThongDanhMucDuLieuBieuMau.add(cmpHeThongDanhMucDuLieuKhoa, gc);
                    gc.gridx = 0; gc.gridy = 1; gc.weightx = 0; pnlHeThongDanhMucDuLieuBieuMau.add(new JLabel("Tên phòng (*):"), gc);
                    gc.gridx = 1; gc.weightx = 1; pnlHeThongDanhMucDuLieuBieuMau.add(txtHeThongDanhMucDuLieuTen3, gc);
                    gc.gridx = 0; gc.gridy = 2; gc.weightx = 0; pnlHeThongDanhMucDuLieuBieuMau.add(new JLabel("Vị trí / Tầng:"), gc);
                    gc.gridx = 1; gc.weightx = 1; pnlHeThongDanhMucDuLieuBieuMau.add(txtHeThongDanhMucDuLieuLoc, gc);
                    gc.gridx = 1; gc.gridy = 3; gc.weightx = 1; pnlHeThongDanhMucDuLieuBieuMau.add(chkHeThongDanhMucDuLieuDangHoatDong2, gc);

                    String tieuDe = editId == null ? "Thêm Phòng Khám Mới" : "Sửa Thông Tin Phòng #" + editId;
                    int cauTraLoi = JOptionPane.showConfirmDialog(HeThongDanhMucDuLieuKhung.this, pnlHeThongDanhMucDuLieuBieuMau, tieuDe,
                            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                    if (cauTraLoi != JOptionPane.OK_OPTION) {
                        lblHeThongDanhMucDuLieuTrangThai.setText("Tổng số dòng: " + moHinhThanhVien.getRowCount());
                        return;
                    }
                    OptionItem daChonKhoa = (OptionItem) cmpHeThongDanhMucDuLieuKhoa.getSelectedItem();
                    int deptId = daChonKhoa != null ? daChonKhoa.id() : 0;
                    String ten = txtHeThongDanhMucDuLieuTen3.getText().trim();
                    String loc = txtHeThongDanhMucDuLieuLoc.getText().trim();
                    boolean hoatDong = chkHeThongDanhMucDuLieuDangHoatDong2.isSelected();
                    if (ten.isEmpty()) {
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuKhung.this,
                                "Vui lòng nhập Tên Phòng.", tieuDe, JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    Integer maNguoiThucHien = currentActorId();
                    lblHeThongDanhMucDuLieuTrangThai.setText("Đang lưu Phòng vào CSDL...");
                    new SwingWorker<String, Void>() {
                        @Override protected String doInBackground() {
                            try {
                                vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getHeThongBangQuanTriHandler()).savePhong(editId, deptId, ten, loc, hoatDong, maNguoiThucHien);
                                return null;
                            } catch (Exception ex) {
                                return ex.getMessage();
                            }
                        }

                        @Override protected void done() {
                            try {
                                String err = get();
                                if (err != null) {
                                    lblHeThongDanhMucDuLieuTrangThai.setText("Lỗi lưu Phòng.");
                                    JOptionPane.showMessageDialog(HeThongDanhMucDuLieuKhung.this,
                                            "Không thể lưu Phòng: " + err, tieuDe, JOptionPane.ERROR_MESSAGE);
                                } else {
                                    loadHeThongDanhMucDuLieu();
                                }
                            } catch (Exception ignored) {}
                        }
                    }.execute();
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    private void openHeThongDanhMucKho(Integer editId) {
        lblHeThongDanhMucDuLieuTrangThai.setText("Đang tải thông tin kho...");
        new SwingWorker<Object[], Void>() {
            private String loiThanhVien;
            @Override protected Object[] doInBackground() {
                try {
                    List<OptionItem> cacCoSo = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getHeThongBangQuanTriHandler()).getDanhSachCoSo();
                    List<OptionItem> cacNhanVien = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getHeThongBangQuanTriHandler()).getDanhSachNhanVien();
                    WarehouseRecord rec = editId != null ? vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getHeThongBangQuanTriHandler()).findKho(editId) : null;
                    return new Object[]{cacCoSo, cacNhanVien, rec};
                } catch (Exception ex) {
                    loiThanhVien = ex.getMessage();
                    return null;
                }
            }

            @Override protected void done() {
                try {
                    Object[] daTai = get();
                    if (loiThanhVien != null || daTai == null) {
                        lblHeThongDanhMucDuLieuTrangThai.setText("Không tải được dữ liệu kho.");
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuKhung.this,
                                "Không tải được dữ liệu: " + Objects.toString(loiThanhVien, ""), tenMatHangThanhVien, JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    @SuppressWarnings("unchecked")
                    List<OptionItem> cacCoSo = (List<OptionItem>) daTai[0];
                    @SuppressWarnings("unchecked")
                    List<OptionItem> cacNhanVien = (List<OptionItem>) daTai[1];
                    WarehouseRecord rec = (WarehouseRecord) daTai[2];
                    if (cacCoSo.isEmpty()) {
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuKhung.this,
                                "Chưa có Cơ Sở nào trong CSDL.", tenMatHangThanhVien, JOptionPane.WARNING_MESSAGE);
                        return;
                    }

                    JComboBox<OptionItem> cmpHeThongDanhMucDuLieuCoSo = new JComboBox<>(cacCoSo.toArray(new OptionItem[0]));
                    int maDichCoSo = rec != null ? rec.facilityId() : NguoiDungPhien.getInstance().getFacilityId();
                    for (int i = 0; i < cacCoSo.size(); i++) {
                        if (cacCoSo.get(i).id() == maDichCoSo) {
                            cmpHeThongDanhMucDuLieuCoSo.setSelectedIndex(i);
                            break;
                        }
                    }

                    String[] macDinhCacLoai = {"KHO_TONG", "TONG_HOP", "KHO_LE", "VAT_TU", "TU_TRUC", "TU_TRUC_CLS", "TU_TRUC_CAP_CUU"};
                    JComboBox<String> cmpHeThongDanhMucDuLieuLoai = new JComboBox<>(macDinhCacLoai);
                    cmpHeThongDanhMucDuLieuLoai.setEditable(true);
                    cmpHeThongDanhMucDuLieuLoai.setSelectedItem(rec != null && !rec.type().isBlank() ? rec.type() : "KHO_TONG");

                    JComboBox<OptionItem> cmpHeThongDanhMucDuLieuBoQuanLy = new JComboBox<>(cacNhanVien.toArray(new OptionItem[0]));
                    if (rec != null && rec.managerId() != null) {
                        for (int i = 0; i < cacNhanVien.size(); i++) {
                            if (cacNhanVien.get(i).id() == rec.managerId()) {
                                cmpHeThongDanhMucDuLieuBoQuanLy.setSelectedIndex(i);
                                break;
                            }
                        }
                    }

                    JTextField txtHeThongDanhMucDuLieuTen2 = new JTextField(rec != null ? rec.name() : "", 26);
                    JCheckBox chkHeThongDanhMucDuLieuDangHoatDong3 = new JCheckBox("Đang hoạt động", rec == null || rec.active());

                    JPanel pnlHeThongDanhMucDuLieuBieuMau2 = new JPanel(new GridBagLayout());
                    GridBagConstraints gc = new GridBagConstraints();
                    gc.insets = new Insets(4, 4, 4, 4);
                    gc.anchor = GridBagConstraints.WEST;
                    gc.fill = GridBagConstraints.HORIZONTAL;
                    gc.gridx = 0; gc.gridy = 0; gc.weightx = 0; pnlHeThongDanhMucDuLieuBieuMau2.add(new JLabel("Cơ sở (*):"), gc);
                    gc.gridx = 1; gc.weightx = 1; pnlHeThongDanhMucDuLieuBieuMau2.add(cmpHeThongDanhMucDuLieuCoSo, gc);
                    gc.gridx = 0; gc.gridy = 1; gc.weightx = 0; pnlHeThongDanhMucDuLieuBieuMau2.add(new JLabel("Tên kho (*):"), gc);
                    gc.gridx = 1; gc.weightx = 1; pnlHeThongDanhMucDuLieuBieuMau2.add(txtHeThongDanhMucDuLieuTen2, gc);
                    gc.gridx = 0; gc.gridy = 2; gc.weightx = 0; pnlHeThongDanhMucDuLieuBieuMau2.add(new JLabel("Loại kho (*):"), gc);
                    gc.gridx = 1; gc.weightx = 1; pnlHeThongDanhMucDuLieuBieuMau2.add(cmpHeThongDanhMucDuLieuLoai, gc);
                    gc.gridx = 0; gc.gridy = 3; gc.weightx = 0; pnlHeThongDanhMucDuLieuBieuMau2.add(new JLabel("Người phụ trách:"), gc);
                    gc.gridx = 1; gc.weightx = 1; pnlHeThongDanhMucDuLieuBieuMau2.add(cmpHeThongDanhMucDuLieuBoQuanLy, gc);
                    gc.gridx = 1; gc.gridy = 4; gc.weightx = 1; pnlHeThongDanhMucDuLieuBieuMau2.add(chkHeThongDanhMucDuLieuDangHoatDong3, gc);

                    String tieuDe = editId == null ? "Thêm Kho / Tủ Trực Mới" : "Sửa Thông Tin Kho #" + editId;
                    int cauTraLoi = JOptionPane.showConfirmDialog(HeThongDanhMucDuLieuKhung.this, pnlHeThongDanhMucDuLieuBieuMau2, tieuDe,
                            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                    if (cauTraLoi != JOptionPane.OK_OPTION) {
                        lblHeThongDanhMucDuLieuTrangThai.setText("Tổng số dòng: " + moHinhThanhVien.getRowCount());
                        return;
                    }
                    OptionItem daChonCoSo = (OptionItem) cmpHeThongDanhMucDuLieuCoSo.getSelectedItem();
                    int facId = daChonCoSo != null ? daChonCoSo.id() : 0;
                    String ten = txtHeThongDanhMucDuLieuTen2.getText().trim();
                    String loai = Objects.toString(cmpHeThongDanhMucDuLieuLoai.getEditor().getItem(), "KHO_LE").trim();
                    OptionItem nguoiQuanLyDangChon = (OptionItem) cmpHeThongDanhMucDuLieuBoQuanLy.getSelectedItem();
                    Integer mgrId = nguoiQuanLyDangChon != null && nguoiQuanLyDangChon.id() > 0 ? nguoiQuanLyDangChon.id() : null;
                    boolean hoatDong = chkHeThongDanhMucDuLieuDangHoatDong3.isSelected();
                    if (ten.isEmpty()) {
                        JOptionPane.showMessageDialog(HeThongDanhMucDuLieuKhung.this,
                                "Vui lòng nhập Tên Kho.", tieuDe, JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    Integer maNguoiThucHien = currentActorId();
                    lblHeThongDanhMucDuLieuTrangThai.setText("Đang lưu Kho vào CSDL...");
                    new SwingWorker<String, Void>() {
                        @Override protected String doInBackground() {
                            try {
                                vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getHeThongBangQuanTriHandler()).saveKho(editId, facId, ten, loai, mgrId, hoatDong, maNguoiThucHien);
                                return null;
                            } catch (Exception ex) {
                                return ex.getMessage();
                            }
                        }

                        @Override protected void done() {
                            try {
                                String err = get();
                                if (err != null) {
                                    lblHeThongDanhMucDuLieuTrangThai.setText("Lỗi lưu Kho.");
                                    JOptionPane.showMessageDialog(HeThongDanhMucDuLieuKhung.this,
                                            "Không thể lưu Kho: " + err, tieuDe, JOptionPane.ERROR_MESSAGE);
                                } else {
                                    loadHeThongDanhMucDuLieu();
                                }
                            } catch (Exception ignored) {}
                        }
                    }.execute();
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Xử lý các cột cho
    private static String[] columnsFor(String name) {
        return switch (name) {
            case "Danh Sách Cơ Sở Y Tế Phân Tán" ->
                    new String[]{"ID", "Tên Cơ Sở", "Loại Cơ Sở", "Địa Chỉ", "Điện Thoại", "Trạng Thái"};
            case "Danh Sách Khoa" ->
                    new String[]{"ID", "Tên Khoa", "Cơ Sở", "Trạng Thái"};
            case "Danh Sách Phòng" ->
                    new String[]{"ID", "Tên Phòng", "Khoa", "Vị Trí", "Trạng Thái"};
            case "Danh Sách Phòng Lưu Thuốc" ->
                    new String[]{"ID", "Tên Kho / Tủ Trực", "Loại Kho", "Cơ Sở", "Trạng Thái"};
            case "Danh Sách Thuốc Bán Lẻ" ->
                    new String[]{"ID", "Mã Thuốc", "Tên Thuốc", "Đơn Vị", "Giá Bán Mặc Định", "Trạng Thái"};
            default ->
                    new String[]{"ID", "Mã Hàng Hóa", "Tên Hàng Hóa", "Loại", "Đơn Vị", "Giá Bán Mặc Định", "Trạng Thái"};
        };
    }


}

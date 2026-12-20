package vn.clinicmanagement.desktop.modules.doctor.components;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.doctor.model.BenhNhanKhamDuLieu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

/**
 * Cột trái: Hàng đợi bệnh nhân chờ khám & chỉ số tiếp nhận
 */
public class BacSiHangDoiThanhBen extends JPanel {

    private final JTable tblBacSiHangDoiBenhNhanHangDoi;
    private final DefaultTableModel hangDoiMoHinhBang;
    private final List<BenhNhanKhamDuLieu> cacBenhNhanThanhVien;
    private Consumer<BenhNhanKhamDuLieu> batBenhNhanDaChon;

    public BacSiHangDoiThanhBen(List<BenhNhanKhamDuLieu> patients) {
        this.cacBenhNhanThanhVien = patients;
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(210, 218, 226)));

        // 1. Bộ lọc ngày & đối tượng tiếp đón phía trên
        JPanel pnlBacSiHangDoiTieuDeBoLoc = new JPanel(new BorderLayout(4, 0));
        pnlBacSiHangDoiTieuDeBoLoc.setBackground(new Color(255, 255, 215)); // Light yellow
        pnlBacSiHangDoiTieuDeBoLoc.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(200, 208, 218)),
                new EmptyBorder(3, 6, 3, 6)
        ));

        JLabel lblBacSiHangDoi1311181311 = new JLabel("13/11/18 >> 13/11/18 - BH(115...");
        lblBacSiHangDoi1311181311.setFont(UngDungPhongChu.THAN);
        JLabel lblBacSiHangDoiBoLocTimKiem = new JLabel("🔍");
        lblBacSiHangDoiBoLocTimKiem.setCursor(new Cursor(Cursor.HAND_CURSOR));

        pnlBacSiHangDoiTieuDeBoLoc.add(lblBacSiHangDoi1311181311, BorderLayout.CENTER);
        pnlBacSiHangDoiTieuDeBoLoc.add(lblBacSiHangDoiBoLocTimKiem, BorderLayout.EAST);
        add(pnlBacSiHangDoiTieuDeBoLoc, BorderLayout.NORTH);

        // 2. Bảng hàng đợi bệnh nhân
        String[] qCols = {"Tên Bệnh Nhân", "STT"};
        hangDoiMoHinhBang = new DefaultTableModel(qCols, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };

        for (BenhNhanKhamDuLieu p : patients) {
            hangDoiMoHinhBang.addRow(new Object[]{p, "1"});
        }

        tblBacSiHangDoiBenhNhanHangDoi = new JTable(hangDoiMoHinhBang);
        tblBacSiHangDoiBenhNhanHangDoi.setRowHeight(38);
        tblBacSiHangDoiBenhNhanHangDoi.setShowGrid(false);
        tblBacSiHangDoiBenhNhanHangDoi.setIntercellSpacing(new Dimension(0, 1));
        tblBacSiHangDoiBenhNhanHangDoi.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblBacSiHangDoiBenhNhanHangDoi.getTableHeader().setFont(UngDungPhongChu.THAN_DAM);
        tblBacSiHangDoiBenhNhanHangDoi.getTableHeader().setPreferredSize(new Dimension(100, 24));
        tblBacSiHangDoiBenhNhanHangDoi.getTableHeader().setBackground(new Color(238, 242, 246));

        // Renderer 2 dòng cho bệnh nhân (vẽ trực tiếp bằng Graphics2D sắc nét)
        tblBacSiHangDoiBenhNhanHangDoi.getColumnModel().getColumn(0).setCellRenderer(new javax.swing.table.TableCellRenderer() {
            private BenhNhanKhamDuLieu phanTuThanhVien;
            private boolean daChonThanhVien;
            private final JComponent cmpBacSiHangDoi = new JComponent() {
                // Vẽ giao diện thành phần
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(daChonThanhVien ? new Color(0, 120, 215) : Color.WHITE);
                    g2.fillRect(0, 0, getWidth(), getHeight());
                    if (phanTuThanhVien != null) {
                        g2.setFont(UngDungPhongChu.NHO_DAM);
                        g2.setColor(daChonThanhVien ? Color.WHITE : new Color(20, 20, 20));
                        g2.drawString(phanTuThanhVien.getName(), 8, 16);
                        g2.setFont(UngDungPhongChu.NHO);
                        g2.setColor(daChonThanhVien ? new Color(225, 238, 255) : new Color(80, 80, 80));
                        g2.drawString(phanTuThanhVien.getCode(), 8, 31);
                    }
                    g2.dispose();
                }
            };
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblBacSiHangDoiBang, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                this.phanTuThanhVien = value instanceof BenhNhanKhamDuLieu ? (BenhNhanKhamDuLieu) value : null;
                this.daChonThanhVien = isSelected;
                return cmpBacSiHangDoi;
            }
        });

        // Cột số lượng / badge
        tblBacSiHangDoiBenhNhanHangDoi.getColumnModel().getColumn(1).setMaxWidth(30);
        tblBacSiHangDoiBenhNhanHangDoi.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblBacSiHangDoiBang2, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel lblBacSiHangDoiThongTin = (JLabel) super.getTableCellRendererComponent(tblBacSiHangDoiBang2, value, isSelected, hasFocus, row, col);
                lblBacSiHangDoiThongTin.setHorizontalAlignment(SwingConstants.CENTER);
                lblBacSiHangDoiThongTin.setFont(UngDungPhongChu.NHO);
                if (isSelected) {
                    lblBacSiHangDoiThongTin.setBackground(new Color(0, 120, 215));
                    lblBacSiHangDoiThongTin.setForeground(Color.WHITE);
                } else {
                    lblBacSiHangDoiThongTin.setBackground(Color.WHITE);
                    lblBacSiHangDoiThongTin.setForeground(Color.GRAY);
                }
                return lblBacSiHangDoiThongTin;
            }
        });

        // Sự kiện chọn bệnh nhân
        tblBacSiHangDoiBenhNhanHangDoi.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int dong = tblBacSiHangDoiBenhNhanHangDoi.getSelectedRow();
                if (dong >= 0 && dong < patients.size()) {
                    if (batBenhNhanDaChon != null) {
                        batBenhNhanDaChon.accept(patients.get(dong));
                    }
                }
            }
        });

        JScrollPane scrBacSiHangDoiHangDoiKhungCuon = new JScrollPane(tblBacSiHangDoiBenhNhanHangDoi);
        scrBacSiHangDoiHangDoiKhungCuon.setColumnHeaderView(tblBacSiHangDoiBenhNhanHangDoi.getTableHeader());
        scrBacSiHangDoiHangDoiKhungCuon.getViewport().setBackground(Color.WHITE);
        scrBacSiHangDoiHangDoiKhungCuon.setBorder(BorderFactory.createEmptyBorder());
        add(scrBacSiHangDoiHangDoiKhungCuon, BorderLayout.CENTER);

        // 3. Footer bộ lọc dưới (2 hộp chọn có viền và mũi tên ▾ bên phải)
        JPanel pnlBacSiHangDoiChanTrangTrai = new JPanel(new GridLayout(2, 1, 0, 2));
        pnlBacSiHangDoiChanTrangTrai.setBackground(new Color(240, 243, 248));
        pnlBacSiHangDoiChanTrangTrai.setBorder(new EmptyBorder(2, 0, 2, 0));

        pnlBacSiHangDoiChanTrangTrai.add(createDropdownBox("(Tất cả bệnh nhân) - 1176", new Color(25, 45, 110), true));
        pnlBacSiHangDoiChanTrangTrai.add(createDropdownBox("(Tất cả khoa)", new Color(145, 35, 35), false));
        add(pnlBacSiHangDoiChanTrangTrai, BorderLayout.SOUTH);
    }

    // Tạo hộp chọn hộp
    private JPanel createDropdownBox(String text, Color textColor, boolean bold) {
        JPanel pnlBacSiHangDoiKhung = new JPanel(new BorderLayout());
        pnlBacSiHangDoiKhung.setBackground(Color.WHITE);
        pnlBacSiHangDoiKhung.setBorder(BorderFactory.createLineBorder(new Color(185, 192, 202), 1));
        pnlBacSiHangDoiKhung.setPreferredSize(new Dimension(100, 24));

        JLabel lblBacSiHangDoiThongTin2 = new JLabel(text);
        lblBacSiHangDoiThongTin2.setFont(bold ? UngDungPhongChu.THAN_DAM : UngDungPhongChu.THAN);
        lblBacSiHangDoiThongTin2.setForeground(textColor);
        lblBacSiHangDoiThongTin2.setBorder(new EmptyBorder(0, 6, 0, 4));

        JLabel lblBacSiHangDoiMuiTen = new JLabel("▾", SwingConstants.CENTER);
        lblBacSiHangDoiMuiTen.setFont(UngDungPhongChu.NHO);
        lblBacSiHangDoiMuiTen.setForeground(new Color(90, 90, 90));
        lblBacSiHangDoiMuiTen.setOpaque(true);
        lblBacSiHangDoiMuiTen.setBackground(new Color(238, 240, 244));
        lblBacSiHangDoiMuiTen.setPreferredSize(new Dimension(18, 22));
        lblBacSiHangDoiMuiTen.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(195, 200, 208)));

        pnlBacSiHangDoiKhung.add(lblBacSiHangDoiThongTin2, BorderLayout.CENTER);
        pnlBacSiHangDoiKhung.add(lblBacSiHangDoiMuiTen, BorderLayout.EAST);
        return pnlBacSiHangDoiKhung;
    }

    // Gán khi bệnh nhân đang chọn bộ lắng nghe sự kiện
    public void setOnPatientSelectedListener(Consumer<BenhNhanKhamDuLieu> listener) {
        this.batBenhNhanDaChon = listener;
    }

    // Gán danh sách bệnh nhân
    public void setPatients(List<BenhNhanKhamDuLieu> newPatients) {
        this.cacBenhNhanThanhVien.clear();
        if (newPatients != null) {
            this.cacBenhNhanThanhVien.addAll(newPatients);
        }
        hangDoiMoHinhBang.setRowCount(0);
        for (BenhNhanKhamDuLieu p : this.cacBenhNhanThanhVien) {
            hangDoiMoHinhBang.addRow(new Object[]{p, "1"});
        }
        if (!this.cacBenhNhanThanhVien.isEmpty()) {
            selectBacSiBenhNhanTrongHangDoi(0);
        } else {
            tblBacSiHangDoiBenhNhanHangDoi.clearSelection();
            if (batBenhNhanDaChon != null) {
                batBenhNhanDaChon.accept(null);
            }
        }
    }

    // Lấy danh sách bệnh nhân
    public List<BenhNhanKhamDuLieu> getPatients() {
        return List.copyOf(cacBenhNhanThanhVien);
    }

    // Chọn bệnh nhân
    public void selectBacSiBenhNhanTrongHangDoi(int index) {
        if (index >= 0 && index < cacBenhNhanThanhVien.size()) {
            tblBacSiHangDoiBenhNhanHangDoi.setRowSelectionInterval(index, index);
            if (batBenhNhanDaChon != null) {
                batBenhNhanDaChon.accept(cacBenhNhanThanhVien.get(index));
            }
        } else if (cacBenhNhanThanhVien.isEmpty()) {
            tblBacSiHangDoiBenhNhanHangDoi.clearSelection();
            if (batBenhNhanDaChon != null) {
                batBenhNhanDaChon.accept(null);
            }
        }
    }
}

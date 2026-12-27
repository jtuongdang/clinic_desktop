package vn.clinicmanagement.desktop.modules.system.views;
import vn.clinicmanagement.desktop.modules.system.components.HeThongCayDieuHuongKhung;

import vn.clinicmanagement.application.system.handler.CauHinhHeThongHandler;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;

/**
 * Giao diện Ma Trận Phân Quyền theo nhóm phân hệ (có thể đóng/mở từng nhóm).
 */
public final class MaTranPhanQuyenDieuKhien {

    private final IHeThongRepository heThongKhoLuuTruThanhVien;
    private final JTable tblHeThongMaTranPhanQuyenCauHinh;
    private final JTableHeader thdHeThongMaTranPhanQuyenTieuDeMacDinh;
    private final AtomicInteger tacVuDangChay;
    private final BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> moHinhBoTiepNhan;

    private final Set<String> daThuGonQuyenCacPhanHe = new HashSet<>();
    private final List<String> quyenDongNhomCacKhoa = new ArrayList<>();
    private List<MaTranPhanQuyen> daTaiQuyenMaTran = List.of();
    private DefaultTableModel moHinhHienTai;

    public MaTranPhanQuyenDieuKhien(
            IHeThongRepository systemRepository,
            JTable tblHeThongMaTranPhanQuyenCauHinhBang,
            JTableHeader thdHeThongMaTranPhanQuyenDefaultDauTrang,
            AtomicInteger inFlightWorkers,
            BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> modelConsumer) {
        this.heThongKhoLuuTruThanhVien = systemRepository;
        this.tblHeThongMaTranPhanQuyenCauHinh = tblHeThongMaTranPhanQuyenCauHinhBang;
        this.thdHeThongMaTranPhanQuyenTieuDeMacDinh = thdHeThongMaTranPhanQuyenDefaultDauTrang;
        this.tacVuDangChay = inFlightWorkers;
        this.moHinhBoTiepNhan = modelConsumer;
    }

    // Xử lý bảng bấm chuột
    public boolean xuLyHeThongMaTranPhanQuyenNhanVaoBang(MouseEvent e) {
        int dongHienThi = tblHeThongMaTranPhanQuyenCauHinh.rowAtPoint(e.getPoint());
        if (dongHienThi < 0) return false;
        int dongMoHinh = tblHeThongMaTranPhanQuyenCauHinh.convertRowIndexToModel(dongHienThi);
        if (dongMoHinh >= 0 && dongMoHinh < quyenDongNhomCacKhoa.size()) {
            String khoaNhom = quyenDongNhomCacKhoa.get(dongMoHinh);
            if (khoaNhom != null && (e.getClickCount() == 2 || e.getX() < 28)) {
                if (!daThuGonQuyenCacPhanHe.add(khoaNhom)) {
                    daThuGonQuyenCacPhanHe.remove(khoaNhom);
                }
                rebuildTable();
                return true;
            }
        }
        return false;
    }

    // Tải khung hiển thị
    public void loadHeThongMaTranPhanQuyen() {
        tblHeThongMaTranPhanQuyenCauHinh.setTableHeader(thdHeThongMaTranPhanQuyenTieuDeMacDinh);
        tblHeThongMaTranPhanQuyenCauHinh.setShowGrid(true);
        tblHeThongMaTranPhanQuyenCauHinh.setGridColor(new Color(221, 227, 234));

        String[] cols = {"Phân Hệ", "Hành Động", "Phạm Vi Dữ Liệu", "Được Phép"};
        moHinhHienTai = new DefaultTableModel(cols, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tblHeThongMaTranPhanQuyenCauHinh.setModel(moHinhHienTai);
        TableRowSorter<DefaultTableModel> boSapXep = new TableRowSorter<>(moHinhHienTai);
        tblHeThongMaTranPhanQuyenCauHinh.setRowSorter(boSapXep);
        moHinhBoTiepNhan.accept(moHinhHienTai, boSapXep);

        DefaultTableCellRenderer rdrHeThongMaTranPhanQuyenDaNhomBoVe = new DefaultTableCellRenderer() {
            private boolean dongLaNhomThanhVien;
            private boolean laDaMoRong;
            private int chiSoCot;

            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblHeThongMaTranPhanQuyenBang, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(tblHeThongMaTranPhanQuyenBang, value, isSelected, false, row, column);
                int dongMoHinh = tblHeThongMaTranPhanQuyenBang.convertRowIndexToModel(row);
                String khoaNhom = (dongMoHinh >= 0 && dongMoHinh < quyenDongNhomCacKhoa.size())
                        ? quyenDongNhomCacKhoa.get(dongMoHinh) : null;
                dongLaNhomThanhVien = khoaNhom != null;
                laDaMoRong = dongLaNhomThanhVien && !daThuGonQuyenCacPhanHe.contains(khoaNhom);
                chiSoCot = column;

                setFont(dongLaNhomThanhVien ? UngDungPhongChu.THAN_DAM : UngDungPhongChu.THAN);
                setHorizontalAlignment(column >= 2 ? SwingConstants.CENTER : SwingConstants.LEFT);
                setBorder(new EmptyBorder(0, column == 0 ? (dongLaNhomThanhVien ? 22 : 44) : 8, 0, 6));

                if (isSelected) {
                    setBackground(HeThongCayDieuHuongKhung.CAY_XANH_DUONG);
                    setForeground(Color.WHITE);
                } else if (dongLaNhomThanhVien) {
                    setBackground(new Color(240, 245, 252));
                    setForeground(new Color(20, 40, 75));
                } else {
                    setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                    if (column == 3) {
                        String txt = Objects.toString(value, "");
                        setForeground("Được phép".equals(txt) ? new Color(21, 101, 61) : new Color(180, 35, 24));
                    } else {
                        setForeground(Color.BLACK);
                    }
                }
                return this;
            }

            // Vẽ giao diện thành phần
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                if (chiSoCot != 0) return;
                Graphics2D g = (Graphics2D) graphics.create();
                int giua = getHeight() / 2;
                if (dongLaNhomThanhVien) {
                    int x = 6, kichThuoc = 10;
                    g.setColor(Color.WHITE);
                    g.fillRect(x, giua - kichThuoc / 2, kichThuoc, kichThuoc);
                    g.setColor(new Color(50, 90, 235));
                    g.drawRect(x, giua - kichThuoc / 2, kichThuoc, kichThuoc);
                    g.drawLine(x + 2, giua, x + kichThuoc - 2, giua);
                    if (!laDaMoRong) {
                        g.drawLine(x + kichThuoc / 2, giua - kichThuoc / 2 + 2, x + kichThuoc / 2, giua + kichThuoc / 2 - 2);
                    }
                } else {
                    g.setColor(HeThongCayDieuHuongKhung.CAY_DONG_CHI_TIET);
                    g.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{1, 2}, 0));
                    int chaX = 11;
                    g.drawLine(chaX, 0, chaX, getHeight());
                    g.drawLine(chaX, giua, 36, giua);
                }
                g.dispose();
            }
        };

        for (int c = 0; c < 4; c++) {
            tblHeThongMaTranPhanQuyenCauHinh.getColumnModel().getColumn(c).setCellRenderer(rdrHeThongMaTranPhanQuyenDaNhomBoVe);
        }

        tacVuDangChay.incrementAndGet();
        new SwingWorker<List<MaTranPhanQuyen>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<MaTranPhanQuyen> doInBackground() {
                try {
                    int maVaiTro = 1;
                    try {
                        NguoiDungPhien phien = NguoiDungPhien.getInstance();
                        if (phien != null && phien.getRoleId() > 0) maVaiTro = phien.getRoleId();
                    } catch (Exception ignored) {}
                    return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new CauHinhHeThongHandler(heThongKhoLuuTruThanhVien)).getMaTranQuyenTheoVaiTro(maVaiTro);
                } catch (Exception ex) {
                    return List.of();
                }
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    List<MaTranPhanQuyen> danhSach = get();
                    if (danhSach == null) danhSach = List.of();
                    daTaiQuyenMaTran = List.copyOf(danhSach);
                    rebuildTable();
                } catch (Exception ignored) {
                } finally {
                    tacVuDangChay.decrementAndGet();
                }
            }
        }.execute();
    }

    // Dựng lại bảng
    public void rebuildTable() {
        if (moHinhHienTai == null) return;
        moHinhHienTai.setRowCount(0);
        quyenDongNhomCacKhoa.clear();
        Map<String, List<MaTranPhanQuyen>> daNhom = new LinkedHashMap<>();
        for (MaTranPhanQuyen m : daTaiQuyenMaTran) {
            String phanHe = m.getPhanHe() != null && !m.getPhanHe().isBlank() ? m.getPhanHe() : "Khác";
            daNhom.computeIfAbsent(phanHe, ignored -> new ArrayList<>()).add(m);
        }
        daNhom.forEach((module, items) -> {
            long soLuongDuocPhep = items.stream().filter(MaTranPhanQuyen::isDuocPhep).count();
            moHinhHienTai.addRow(new Object[]{
                    module + " (" + items.size() + " quyền)",
                    "—",
                    "—",
                    soLuongDuocPhep + "/" + items.size() + " bật"
            });
            quyenDongNhomCacKhoa.add(module);
            if (!daThuGonQuyenCacPhanHe.contains(module)) {
                for (MaTranPhanQuyen m : items) {
                    moHinhHienTai.addRow(new Object[]{
                            module,
                            m.getHanhDong() != null ? m.getHanhDong().ma() : "XEM",
                            m.getPhamViDuLieu() != null ? m.getPhamViDuLieu().name() : "KHOA_PHONG",
                            m.isDuocPhep() ? "Được phép" : "Bị cấm"
                    });
                    quyenDongNhomCacKhoa.add(null);
                }
            }
        });
    }
}

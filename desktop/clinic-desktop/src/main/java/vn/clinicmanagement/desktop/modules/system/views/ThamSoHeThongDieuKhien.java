package vn.clinicmanagement.desktop.modules.system.views;

import vn.clinicmanagement.application.system.handler.CauHinhHeThongHandler;
import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.print.ThongTinCoSoIn;
import vn.clinicmanagement.desktop.core.audit.NhatKyKiemToanDesktop;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.ThamSoHeThong;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;

/**
 * Giao diện Cấu Hình Tham Số Hệ Thống.
 */
public final class ThamSoHeThongDieuKhien {

    private final Component chaThanhVien;
    private final IHeThongRepository heThongKhoLuuTruThanhVien;
    private final JTable tblHeThongThamSoHeThongCauHinh;
    private final JTableHeader thdHeThongThamSoHeThongTieuDeMacDinh;
    private final AtomicInteger tacVuDangChay;
    private final BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> moHinhBoTiepNhan;

    private DefaultTableModel moHinhHienTai;

    public ThamSoHeThongDieuKhien(
            Component parent,
            IHeThongRepository systemRepository,
            JTable tblHeThongThamSoHeThongCauHinhBang,
            JTableHeader thdHeThongThamSoHeThongDefaultDauTrang,
            AtomicInteger inFlightWorkers,
            BiConsumer<DefaultTableModel, TableRowSorter<DefaultTableModel>> modelConsumer) {
        this.chaThanhVien = parent;
        this.heThongKhoLuuTruThanhVien = systemRepository;
        this.tblHeThongThamSoHeThongCauHinh = tblHeThongThamSoHeThongCauHinhBang;
        this.thdHeThongThamSoHeThongTieuDeMacDinh = thdHeThongThamSoHeThongDefaultDauTrang;
        this.tacVuDangChay = inFlightWorkers;
        this.moHinhBoTiepNhan = modelConsumer;
    }

    // Tải khung hiển thị
    public void loadHeThongThamSoHeThong() {
        tblHeThongThamSoHeThongCauHinh.setTableHeader(thdHeThongThamSoHeThongTieuDeMacDinh);
        tblHeThongThamSoHeThongCauHinh.setShowGrid(true);
        tblHeThongThamSoHeThongCauHinh.setGridColor(new Color(230, 235, 240));

        String[] cols = {"Mã Tham Số", "Tên Tham Số", "Giá Trị Cấu Hình", "Mô Tả"};
        moHinhHienTai = new DefaultTableModel(cols, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 2;
            }
        };
        tblHeThongThamSoHeThongCauHinh.setModel(moHinhHienTai);
        TableRowSorter<DefaultTableModel> boSapXep = new TableRowSorter<>(moHinhHienTai);
        tblHeThongThamSoHeThongCauHinh.setRowSorter(boSapXep);
        moHinhBoTiepNhan.accept(moHinhHienTai, boSapXep);

        DefaultTableCellRenderer rdrHeThongThamSoHeThongDamBoVe = new DefaultTableCellRenderer();
        rdrHeThongThamSoHeThongDamBoVe.setFont(UngDungPhongChu.THAN_DAM);
        tblHeThongThamSoHeThongCauHinh.getColumnModel().getColumn(0).setCellRenderer(rdrHeThongThamSoHeThongDamBoVe);
        tblHeThongThamSoHeThongCauHinh.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer());

        tacVuDangChay.incrementAndGet();
        new SwingWorker<List<ThamSoHeThong>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<ThamSoHeThong> doInBackground() {
                List<ThamSoHeThong> cacThamSo = new ArrayList<>(vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new CauHinhHeThongHandler(heThongKhoLuuTruThanhVien)).getTatCaThamSoHeThong());
                int maCoSo = NguoiDungPhien.getInstance().getFacilityId();
                vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new CauHinhHeThongHandler(heThongKhoLuuTruThanhVien)).getTenCoSo(maCoSo).ifPresent(name -> {
                    ThamSoHeThong tenPhongKham = cacThamSo.stream()
                            .filter(parameter -> "CLINIC_NAME".equals(parameter.getMaThamSo()))
                            .findFirst().orElseGet(() -> {
                                ThamSoHeThong thamSo = new ThamSoHeThong();
                                thamSo.setMaThamSo("CLINIC_NAME");
                                thamSo.setTenThamSo("Tên cơ sở");
                                thamSo.setMoTa("Tên cơ sở đang đăng nhập");
                                cacThamSo.add(thamSo);
                                return thamSo;
                            });
                    tenPhongKham.setGiaTri(name);
                });
                return cacThamSo;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    List<ThamSoHeThong> danhSach = get();
                    if (danhSach == null) danhSach = List.of();
                    moHinhHienTai.setRowCount(0);
                    for (ThamSoHeThong p : danhSach) {
                        moHinhHienTai.addRow(new Object[]{
                                p.getMaThamSo(),
                                p.getTenThamSo(),
                                p.getGiaTri(),
                                p.getMoTa() != null ? p.getMoTa() : ""
                        });
                    }
                } catch (Exception ignored) {
                    if (chaThanhVien.isShowing() && !GraphicsEnvironment.isHeadless()) {
                        JOptionPane.showMessageDialog(chaThanhVien,
                                "Không thể tải cấu hình hệ thống: " + ignored.getMessage(),
                                "Lỗi Tải Cấu Hình", JOptionPane.ERROR_MESSAGE);
                    }
                } finally {
                    tacVuDangChay.decrementAndGet();
                }
            }
        }.execute();
    }

    // Xử lý sự kiện sửa được bấm
    public void suaHeThongThamSoDaChon() {
        int dong = tblHeThongThamSoHeThongCauHinh.getSelectedRow();
        if (dong < 0) {
            if (chaThanhVien.isShowing() && !GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(chaThanhVien, "Vui lòng chọn một tham số để chỉnh sửa.", "Thông Báo", JOptionPane.INFORMATION_MESSAGE);
            }
            return;
        }
        String khoa = Objects.toString(tblHeThongThamSoHeThongCauHinh.getValueAt(dong, 0), "");
        String hienTaiGiaTri = Objects.toString(tblHeThongThamSoHeThongCauHinh.getValueAt(dong, 2), "");

        if (!GraphicsEnvironment.isHeadless()) {
            String moiGiaTri = JOptionPane.showInputDialog(chaThanhVien, "Nhập giá trị mới cho tham số " + khoa + ":", hienTaiGiaTri);
            if (moiGiaTri != null) {
                saveHeThongThamSoCauHinh(khoa, moiGiaTri.trim());
            }
        }
    }

    // Xử lý sự kiện lưu được bấm
    public void saveHeThongThamSoDaChon() {
        if (moHinhHienTai == null) return;
        if (tblHeThongThamSoHeThongCauHinh.isEditing()) {
            tblHeThongThamSoHeThongCauHinh.getCellEditor().stopCellEditing();
        }
        int dong = tblHeThongThamSoHeThongCauHinh.getSelectedRow();
        if (dong >= 0 && dong < moHinhHienTai.getRowCount()) {
            String khoa = Objects.toString(tblHeThongThamSoHeThongCauHinh.getValueAt(dong, 0), "");
            String val = Objects.toString(tblHeThongThamSoHeThongCauHinh.getValueAt(dong, 2), "");
            saveHeThongThamSoCauHinh(khoa, val);
        } else {
            for (int r = 0; r < moHinhHienTai.getRowCount(); r++) {
                String k = Objects.toString(moHinhHienTai.getValueAt(r, 0), "");
                String v = Objects.toString(moHinhHienTai.getValueAt(r, 2), "");
                saveHeThongThamSoCauHinh(k, v);
            }
        }
    }

    // Lưu parameter
    public void saveHeThongThamSoCauHinh(String key, String newValue) {
        if (key == null || key.isBlank()) return;
        int updatedBy = 1;
        try {
            NguoiDungPhien phien = NguoiDungPhien.getInstance();
            if (phien != null && phien.getUserId() > 0) {
                updatedBy = phien.getUserId();
            }
        } catch (Exception ignored) {}

        try {
            if ("CLINIC_NAME".equals(key)) {
                int maCoSo = NguoiDungPhien.getInstance().getFacilityId();
                if (maCoSo <= 0) throw new IllegalStateException("Không xác định được cơ sở đang đăng nhập.");
                vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new CauHinhHeThongHandler(heThongKhoLuuTruThanhVien)).updateTenCoSo(maCoSo, newValue, updatedBy);
            } else {
                vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new CauHinhHeThongHandler(heThongKhoLuuTruThanhVien)).updateThamSoHeThong(key, newValue, updatedBy);
            }
            ThongTinCoSoIn.clearCache();
            NhatKyKiemToanDesktop.logAction(
                    KiemToanHanhDongMa.SYSTEM_PARAM_UPDATED,
                    KiemToanTaiNguyenLoai.SYSTEM_PARAMETER,
                    null);
        } catch (Exception ex) {
            if (chaThanhVien.isShowing() && !GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(chaThanhVien,
                        "Không thể lưu tham số " + key + ": " + ex.getMessage(),
                        "Lỗi Lưu Cấu Hình", JOptionPane.ERROR_MESSAGE);
            }
            return;
        }

        if (moHinhHienTai != null) {
            for (int i = 0; i < moHinhHienTai.getRowCount(); i++) {
                if (key.equals(moHinhHienTai.getValueAt(i, 0))) {
                    moHinhHienTai.setValueAt(newValue, i, 2);
                    break;
                }
            }
        }

        if (chaThanhVien.isShowing() && !GraphicsEnvironment.isHeadless()) {
            JOptionPane.showMessageDialog(chaThanhVien,
                    "Cập nhật tham số " + key + " thành công!",
                    "Cấu Hình Hệ Thống", JOptionPane.INFORMATION_MESSAGE);
        }
    }
}

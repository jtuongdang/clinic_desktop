package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reports.emr.DocBenhAnDienTuHandler;
import vn.clinicmanagement.application.reports.emr.DocBenhAnDienTuHandler.Action;
import vn.clinicmanagement.application.reports.emr.DocBenhAnDienTuHandler.View;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;
import vn.clinicmanagement.desktop.core.print.PhieuInUi;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.BenhAnNgoaiTruTrangIn;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/** Xem hồ sơ đã lưu và in bệnh án ngoại trú. Quyền và dữ liệu được lấy lại trước lệnh in. */
public final class KhamBenhBenhAnDienTuThe extends JPanel {
    private final LichSuThaoTacBaoVe lichSuBoBaoVe = new LichSuThaoTacBaoVe();

    public void setHistoryReadOnly(boolean value) { lichSuBoBaoVe.setReadOnly(value); }

    private final DocBenhAnDienTuHandler boXuLyThanhVien;
    private final Supplier<PhanQuyenNguCanh> hienTaiNguoiThucHien;
    private final JPanel pnlKhamBenhBenhAnDienTuTrangTinh = new JPanel();
    private final JLabel lblKhamBenhBenhAnDienTuTrangThaiVien2 = new JLabel();
    private final JButton btnKhamBenhBenhAnDienTuKyKhoaBenhAn = new JButton("Ký & khóa bệnh án");
    private final JButton btnKhamBenhBenhAnDienTuTrongBenhAnNgoaiTru = new JButton("In bệnh án ngoại trú");
    private SwingWorker<?, ?> tacVuNenThanhVien;
    private int maLuotKhamThanhVien;
    private PhanQuyenNguCanh nguoiThucHienThanhVien;
    private long lanSua;
    private View khungHienThiThanhVien;

    public KhamBenhBenhAnDienTuThe(DocBenhAnDienTuHandler handler, Supplier<PhanQuyenNguCanh> currentActor) {
        this.boXuLyThanhVien = Objects.requireNonNull(handler);
        this.hienTaiNguoiThucHien = Objects.requireNonNull(currentActor);
        setLayout(new BorderLayout());
        var pnlKhamBenhBenhAnDienTuCongCu = new JPanel(new BorderLayout(8, 0));
        pnlKhamBenhBenhAnDienTuCongCu.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
        lblKhamBenhBenhAnDienTuTrangThaiVien2.setName("emr.status");
        btnKhamBenhBenhAnDienTuKyKhoaBenhAn.setName("emr.lock");
        lichSuBoBaoVe.protect(btnKhamBenhBenhAnDienTuKyKhoaBenhAn);
        btnKhamBenhBenhAnDienTuKyKhoaBenhAn.addActionListener(event -> requestLock());
        btnKhamBenhBenhAnDienTuTrongBenhAnNgoaiTru.setName("emr.print");
        btnKhamBenhBenhAnDienTuTrongBenhAnNgoaiTru.addActionListener(event -> request(Action.PRINT));
        var pnlKhamBenhBenhAnDienTuHanhDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pnlKhamBenhBenhAnDienTuHanhDong.setOpaque(false);
        pnlKhamBenhBenhAnDienTuHanhDong.add(btnKhamBenhBenhAnDienTuKyKhoaBenhAn);
        pnlKhamBenhBenhAnDienTuHanhDong.add(btnKhamBenhBenhAnDienTuTrongBenhAnNgoaiTru);
        pnlKhamBenhBenhAnDienTuCongCu.add(lblKhamBenhBenhAnDienTuTrangThaiVien2, BorderLayout.CENTER);
        pnlKhamBenhBenhAnDienTuCongCu.add(pnlKhamBenhBenhAnDienTuHanhDong, BorderLayout.EAST);
        add(pnlKhamBenhBenhAnDienTuCongCu, BorderLayout.NORTH);
        pnlKhamBenhBenhAnDienTuTrangTinh.setLayout(new BoxLayout(pnlKhamBenhBenhAnDienTuTrangTinh, BoxLayout.Y_AXIS));
        pnlKhamBenhBenhAnDienTuTrangTinh.setBackground(PhieuInUi.XEM_TRUOC_MAU_NEN);
        pnlKhamBenhBenhAnDienTuTrangTinh.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        add(new JScrollPane(pnlKhamBenhBenhAnDienTuTrangTinh), BorderLayout.CENTER);
        clear();
    }

    // Mở lượt khám
    public void openVisit(int id) {
        var phien = hienTaiNguoiThucHien.get();
        if (id > 0 && phien != null && id == maLuotKhamThanhVien && phien.equals(nguoiThucHienThanhVien) && (tacVuNenThanhVien != null || khungHienThiThanhVien != null)) return;
        clear();
        if (id <= 0 || phien == null) return;
        maLuotKhamThanhVien = id;
        nguoiThucHienThanhVien = phien;
        request(Action.VIEW);
    }

    // Xóa trắng
    public void clear() {
        if (lanSua > 0 && maLuotKhamThanhVien == 0 && tacVuNenThanhVien == null) return;
        ++lanSua;
        if (tacVuNenThanhVien != null) tacVuNenThanhVien.cancel(true);
        tacVuNenThanhVien = null;
        khungHienThiThanhVien = null;
        maLuotKhamThanhVien = 0;
        nguoiThucHienThanhVien = null;
        showPages(List.of());
        btnKhamBenhBenhAnDienTuKyKhoaBenhAn.setEnabled(false);
        btnKhamBenhBenhAnDienTuTrongBenhAnNgoaiTru.setEnabled(false);
        lblKhamBenhBenhAnDienTuTrangThaiVien2.setText("Chọn một lượt khám để xem bệnh án đã lưu.");
    }

    // Xử lý request
    private void request(Action action) {
        var phien = nguoiThucHienThanhVien;
        int id = maLuotKhamThanhVien;
        long daYeuCauLanSua = lanSua;
        if (!current(daYeuCauLanSua, phien) || id <= 0) {
            clear();
            return;
        }
        if (tacVuNenThanhVien != null || action == Action.PRINT && (khungHienThiThanhVien == null || !khungHienThiThanhVien.duocIn())) return;
        btnKhamBenhBenhAnDienTuKyKhoaBenhAn.setEnabled(false);
        btnKhamBenhBenhAnDienTuTrongBenhAnNgoaiTru.setEnabled(false);
        lblKhamBenhBenhAnDienTuTrangThaiVien2.setText(action == Action.PRINT ? "Đang kiểm tra quyền in…" : "Đang tải bệnh án…");
        var kiemToan = new KiemToanTacNhanNguCanh(phien.idNhanVien(), phien.idVaiTro(), phien.maVaiTro(),
                phien.idCoSo(), phien.idKhoa(), "DESKTOP", UUID.randomUUID());
        tacVuNenThanhVien = DocDuLieuNen.load(() -> boXuLyThanhVien.handle(id, phien, kiemToan, action), result -> {
            if (!complete(daYeuCauLanSua, phien)) return;
            if (result.isFailure()) {
                showFailure(result.getError().orElseThrow().thongDiep());
                return;
            }
            khungHienThiThanhVien = result.valueOrThrow();
            var banGhi = khungHienThiThanhVien.hoSo();
            List<JComponent> cacTrang = BenhAnNgoaiTruTrangIn.pages(banGhi);
            showPages(cacTrang);
            btnKhamBenhBenhAnDienTuKyKhoaBenhAn.setEnabled(khungHienThiThanhVien.canKhoa());
            btnKhamBenhBenhAnDienTuTrongBenhAnNgoaiTru.setEnabled(khungHienThiThanhVien.duocIn());
            String truyCap = khungHienThiThanhVien.duocIn() ? "" : "  ·  Xem hồ sơ";
            lblKhamBenhBenhAnDienTuTrangThaiVien2.setText(banGhi.chungTu().soBenhAn() + "  ·  " + label(banGhi.trangThaiLuotKham())
                    + (banGhi.daKhoa() ? "  ·  Đã khóa" : "  ·  Chưa khóa") + truyCap);
            if (action == Action.PRINT) {
                PhieuInUi.printPages(this, cacTrang, banGhi.chungTu().soBenhAn(),
                        () -> current(daYeuCauLanSua, phien));
            }
        }, error -> {
            if (complete(daYeuCauLanSua, phien)) showFailure("Không thể tải bệnh án. Vui lòng thử lại.");
        });
    }

    // Xử lý request khóa
    private void requestLock() {
        if (lichSuBoBaoVe.isReadOnly()) return;
        var phien = nguoiThucHienThanhVien;
        int id = maLuotKhamThanhVien;
        long daYeuCauLanSua = lanSua;
        if (!current(daYeuCauLanSua, phien) || id <= 0) {
            clear();
            return;
        }
        if (tacVuNenThanhVien != null || khungHienThiThanhVien == null || !khungHienThiThanhVien.canKhoa()) return;
        if (isShowing()) {
            int luaChon = JOptionPane.showConfirmDialog(this,
                    "Xác nhận ký và khóa bệnh án? Sau khi khóa sẽ không thể chỉnh sửa hồ sơ.",
                    "Ký & khóa bệnh án", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (luaChon != JOptionPane.YES_OPTION) return;
        }
        btnKhamBenhBenhAnDienTuKyKhoaBenhAn.setEnabled(false);
        btnKhamBenhBenhAnDienTuTrongBenhAnNgoaiTru.setEnabled(false);
        lblKhamBenhBenhAnDienTuTrangThaiVien2.setText("Đang ký và khóa bệnh án…");
        var kiemToan = new KiemToanTacNhanNguCanh(phien.idNhanVien(), phien.idVaiTro(), phien.maVaiTro(),
                phien.idCoSo(), phien.idKhoa(), "DESKTOP", UUID.randomUUID());
        tacVuNenThanhVien = DocDuLieuNen.load(() -> boXuLyThanhVien.lock(id, phien, kiemToan), result -> {
            if (!complete(daYeuCauLanSua, phien)) return;
            if (result.isFailure()) {
                btnKhamBenhBenhAnDienTuKyKhoaBenhAn.setEnabled(khungHienThiThanhVien != null && khungHienThiThanhVien.canKhoa());
                btnKhamBenhBenhAnDienTuTrongBenhAnNgoaiTru.setEnabled(khungHienThiThanhVien != null && khungHienThiThanhVien.duocIn());
                showFailure(result.getError().orElseThrow().thongDiep());
                return;
            }
            request(Action.VIEW);
        }, error -> {
            if (complete(daYeuCauLanSua, phien)) {
                btnKhamBenhBenhAnDienTuKyKhoaBenhAn.setEnabled(khungHienThiThanhVien != null && khungHienThiThanhVien.canKhoa());
                btnKhamBenhBenhAnDienTuTrongBenhAnNgoaiTru.setEnabled(khungHienThiThanhVien != null && khungHienThiThanhVien.duocIn());
                showFailure("Không thể ký và khóa bệnh án. Vui lòng thử lại.");
            }
        });
    }

    // Hoàn tất
    private boolean complete(long request, PhanQuyenNguCanh session) {
        if (request != lanSua) return false;
        tacVuNenThanhVien = null;
        if (current(request, session)) return true;
        clear();
        return false;
    }

    // Lấy thông tin hiện tại
    private boolean current(long request, PhanQuyenNguCanh session) {
        return request == lanSua && session != null && session.equals(hienTaiNguoiThucHien.get());
    }

    // Hiển thị failure
    private void showFailure(String message) {
        khungHienThiThanhVien = null;
        showPages(List.of());
        lblKhamBenhBenhAnDienTuTrangThaiVien2.setText(message);
    }

    // Hiển thị các trang
    private void showPages(List<JComponent> pages) {
        pnlKhamBenhBenhAnDienTuTrangTinh.removeAll();
        for (JComponent cmpKhamBenhBenhAnDienTuTuoiBenhNhan : pages) {
            if (pnlKhamBenhBenhAnDienTuTrangTinh.getComponentCount() > 0) pnlKhamBenhBenhAnDienTuTrangTinh.add(Box.createVerticalStrut(12));
            cmpKhamBenhBenhAnDienTuTuoiBenhNhan.setAlignmentX(Component.CENTER_ALIGNMENT);
            pnlKhamBenhBenhAnDienTuTrangTinh.add(cmpKhamBenhBenhAnDienTuTuoiBenhNhan);
        }
        pnlKhamBenhBenhAnDienTuTrangTinh.revalidate();
        pnlKhamBenhBenhAnDienTuTrangTinh.repaint();
    }

    // Tạo nhãn
    private static String label(String status) {
        try {
            return TrangThaiLuotKham.valueOf(status).getDescription();
        } catch (IllegalArgumentException ex) {
            return "Trạng thái lượt khám: " + status;
        }
    }
}

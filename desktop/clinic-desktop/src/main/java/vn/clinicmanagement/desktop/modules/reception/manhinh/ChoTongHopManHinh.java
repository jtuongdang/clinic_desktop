package vn.clinicmanagement.desktop.modules.reception.manhinh;

import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonBangTheoDoiRepository.RoomQueueInfo;

import vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonBangTheoDoiRepository;

import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Màn hình Chờ Tổng Hợp (hiển thị hàng chờ theo từng phòng khám trong ngày, tự động làm mới).
 */
public final class ChoTongHopManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Màn Hình Chờ Tổng Hợp";

    private static final DateTimeFormatter DONG_HO_DINH_DANG = DateTimeFormatter.ofPattern("HH:mm:ss - dd/MM/yyyy");

    private final JPanel pnlTiepDonChoTongHopLuoiBangTongHop = new JPanel(new GridLayout(0, 3, 12, 12));
    private final JLabel lblTiepDonChoTongHopDongHo = new JLabel();
    private final JLabel lblTiepDonChoTongHopDangTaiBang = new JLabel("Đang tải bảng chờ...");
    private final JCheckBox chkTiepDonChoTongHopTuDongCapNhat10 = new JCheckBox("Tự động cập nhật (10s)", true);
    private final Timer lamMoiBoDemGio;

    public ChoTongHopManHinh() {
        super("reception-waiting-board", TIEU_DE, "📺");
        setLayout(new BorderLayout());
        setBackground(new Color(240, 245, 250));

        JPanel pnlTiepDonChoTongHopTieuDe = new JPanel(new BorderLayout(12, 0));
        pnlTiepDonChoTongHopTieuDe.setBackground(new Color(18, 68, 128));
        pnlTiepDonChoTongHopTieuDe.setBorder(new EmptyBorder(10, 16, 10, 16));

        JLabel lblTiepDonChoTongHopBenh = new JLabel("BẢNG THEO DÕI HÀNG CHỜ KHÁM BỆNH");
        lblTiepDonChoTongHopBenh.setFont(new Font("Arial", Font.BOLD, 18));
        lblTiepDonChoTongHopBenh.setForeground(Color.WHITE);

        JPanel pnlTiepDonChoTongHopTieuDePhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        pnlTiepDonChoTongHopTieuDePhai.setOpaque(false);
        lblTiepDonChoTongHopDongHo.setFont(new Font("Arial", Font.BOLD, 14));
        lblTiepDonChoTongHopDongHo.setForeground(new Color(255, 243, 176));
        lblTiepDonChoTongHopDongHo.setText(LocalDateTime.now().format(DONG_HO_DINH_DANG));

        chkTiepDonChoTongHopTuDongCapNhat10.setOpaque(false);
        chkTiepDonChoTongHopTuDongCapNhat10.setForeground(Color.WHITE);
        chkTiepDonChoTongHopTuDongCapNhat10.setFont(UngDungPhongChu.THAN);

        JButton btnTiepDonChoTongHopLamMoi = new JButton("Làm Mới");
        btnTiepDonChoTongHopLamMoi.setFont(UngDungPhongChu.THAN_DAM);
        btnTiepDonChoTongHopLamMoi.addActionListener(e -> loadTiepDonChoTongHopHangDoi());

        pnlTiepDonChoTongHopTieuDePhai.add(lblTiepDonChoTongHopDongHo);
        pnlTiepDonChoTongHopTieuDePhai.add(chkTiepDonChoTongHopTuDongCapNhat10);
        pnlTiepDonChoTongHopTieuDePhai.add(btnTiepDonChoTongHopLamMoi);
        pnlTiepDonChoTongHopTieuDe.add(lblTiepDonChoTongHopBenh, BorderLayout.WEST);
        pnlTiepDonChoTongHopTieuDe.add(pnlTiepDonChoTongHopTieuDePhai, BorderLayout.EAST);
        add(pnlTiepDonChoTongHopTieuDe, BorderLayout.NORTH);

        pnlTiepDonChoTongHopLuoiBangTongHop.setBackground(new Color(240, 245, 250));
        pnlTiepDonChoTongHopLuoiBangTongHop.setBorder(new EmptyBorder(14, 14, 14, 14));

        JScrollPane scrTiepDonChoTongHopCuon = new JScrollPane(pnlTiepDonChoTongHopLuoiBangTongHop);
        scrTiepDonChoTongHopCuon.setBorder(null);
        scrTiepDonChoTongHopCuon.getVerticalScrollBar().setUnitIncrement(24);
        add(scrTiepDonChoTongHopCuon, BorderLayout.CENTER);

        JPanel pnlTiepDonChoTongHopChanTrang = new JPanel(new BorderLayout());
        pnlTiepDonChoTongHopChanTrang.setBackground(new Color(246, 248, 251));
        pnlTiepDonChoTongHopChanTrang.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(211, 219, 228)),
                new EmptyBorder(4, 12, 4, 12)));
        lblTiepDonChoTongHopDangTaiBang.setFont(UngDungPhongChu.NHO);
        pnlTiepDonChoTongHopChanTrang.add(lblTiepDonChoTongHopDangTaiBang, BorderLayout.CENTER);
        add(pnlTiepDonChoTongHopChanTrang, BorderLayout.SOUTH);

        lamMoiBoDemGio = new Timer(10_000, e -> {
            lblTiepDonChoTongHopDongHo.setText(LocalDateTime.now().format(DONG_HO_DINH_DANG));
            if (chkTiepDonChoTongHopTuDongCapNhat10.isSelected() && isShowing()) {
                loadTiepDonChoTongHopHangDoi();
            }
        });
        lamMoiBoDemGio.start();
        loadTiepDonChoTongHopHangDoi();
    }

    // Xử lý sự kiện hiện
    @Override
    public void onShow() {
        if (!lamMoiBoDemGio.isRunning()) lamMoiBoDemGio.start();
        loadTiepDonChoTongHopHangDoi();
    }

    // Xử lý sự kiện ẩn
    @Override
    public void onHide() {
        lamMoiBoDemGio.stop();
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        loadTiepDonChoTongHopHangDoi();
    }

    // Tải board bất đồng bộ
    private void loadTiepDonChoTongHopHangDoi() {
        lblTiepDonChoTongHopDongHo.setText(LocalDateTime.now().format(DONG_HO_DINH_DANG));
        final int maCoSo = Math.max(1, NguoiDungPhien.getInstance().getFacilityId());

        new SwingWorker<List<RoomQueueInfo>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<RoomQueueInfo> doInBackground() throws Exception {
                return UngDungHandlerFactory.getTiepDonBangTheoDoiHandler().getBangTheoDoiTiepDon(maCoSo);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    List<RoomQueueInfo> cacPhong = get();
                    pnlTiepDonChoTongHopLuoiBangTongHop.removeAll();
                    for (RoomQueueInfo info : cacPhong) {
                        pnlTiepDonChoTongHopLuoiBangTongHop.add(buildRoomCard(info));
                    }
                    pnlTiepDonChoTongHopLuoiBangTongHop.revalidate();
                    pnlTiepDonChoTongHopLuoiBangTongHop.repaint();
                    lblTiepDonChoTongHopDangTaiBang.setText("Cập nhật lúc " + LocalDateTime.now().format(DONG_HO_DINH_DANG) + " | Số phòng đang hoạt động: " + cacPhong.size());
                } catch (Exception ex) {
                    lblTiepDonChoTongHopDangTaiBang.setText("Không tải được bảng chờ: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Dựng phòng khám thẻ
    private static JPanel buildRoomCard(RoomQueueInfo info) {
        JPanel pnlTiepDonChoTongHopThe = new JPanel(new BorderLayout(0, 6));
        pnlTiepDonChoTongHopThe.setBackground(Color.WHITE);
        pnlTiepDonChoTongHopThe.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 200, 218), 1),
                new EmptyBorder(10, 12, 10, 12)));

        JLabel lblTiepDonChoTongHopPhong = new JLabel(info.roomName());
        lblTiepDonChoTongHopPhong.setFont(new Font("Arial", Font.BOLD, 15));
        lblTiepDonChoTongHopPhong.setForeground(new Color(18, 68, 128));
        lblTiepDonChoTongHopPhong.setBorder(new MatteBorder(0, 0, 1, 0, new Color(220, 228, 238)));
        pnlTiepDonChoTongHopThe.add(lblTiepDonChoTongHopPhong, BorderLayout.NORTH);

        JPanel pnlTiepDonChoTongHopThan = new JPanel(new BorderLayout(0, 6));
        pnlTiepDonChoTongHopThan.setOpaque(false);

        JLabel lblTiepDonChoTongHopHienTai = new JLabel("ĐANG KHÁM: " + info.currentServing());
        lblTiepDonChoTongHopHienTai.setFont(new Font("Arial", Font.BOLD, 14));
        lblTiepDonChoTongHopHienTai.setOpaque(true);
        lblTiepDonChoTongHopHienTai.setBackground(new Color(220, 252, 231));
        lblTiepDonChoTongHopHienTai.setForeground(new Color(21, 128, 61));
        lblTiepDonChoTongHopHienTai.setBorder(new EmptyBorder(6, 8, 6, 8));
        pnlTiepDonChoTongHopThan.add(lblTiepDonChoTongHopHienTai, BorderLayout.NORTH);

        DefaultListModel<String> moHinhDanhSach = new DefaultListModel<>();
        List<String> w = info.waitingList();
        if (w.isEmpty()) {
            moHinhDanhSach.addElement("(Không có bệnh nhân đang chờ)");
        } else {
            int gioiHan = Math.min(5, w.size());
            for (int i = 0; i < gioiHan; i++) {
                moHinhDanhSach.addElement("Chờ " + (i + 1) + ": " + w.get(i));
            }
            if (w.size() > gioiHan) {
                moHinhDanhSach.addElement("... và " + (w.size() - gioiHan) + " lượt khác");
            }
        }
        JList<String> cmpTiepDonChoTongHopDanhSach = new JList<>(moHinhDanhSach);
        cmpTiepDonChoTongHopDanhSach.setFont(UngDungPhongChu.THAN);
        cmpTiepDonChoTongHopDanhSach.setBackground(new Color(248, 250, 252));
        pnlTiepDonChoTongHopThan.add(cmpTiepDonChoTongHopDanhSach, BorderLayout.CENTER);
        pnlTiepDonChoTongHopThe.add(pnlTiepDonChoTongHopThan, BorderLayout.CENTER);
        return pnlTiepDonChoTongHopThe;
    }
}

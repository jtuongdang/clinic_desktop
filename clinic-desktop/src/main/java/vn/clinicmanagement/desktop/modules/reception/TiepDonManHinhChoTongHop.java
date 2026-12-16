package vn.clinicmanagement.desktop.modules.reception;

import vn.clinicmanagement.infrastructure.persistence.reception.TiepDonBangTheoDoiRepository.RoomQueueInfo;

import vn.clinicmanagement.infrastructure.persistence.reception.TiepDonBangTheoDoiRepository;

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
public final class TiepDonManHinhChoTongHop extends CoSoManHinhDesktop {

    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm:ss - dd/MM/yyyy");

    private final JPanel boardGrid = new JPanel(new GridLayout(0, 3, 12, 12));
    private final JLabel lblClock = new JLabel();
    private final JLabel lblStatus = new JLabel("Đang tải bảng chờ...");
    private final JCheckBox chkAutoRefresh = new JCheckBox("Tự động cập nhật (10s)", true);
    private final Timer refreshTimer;

    public TiepDonManHinhChoTongHop() {
        super("reception-waiting-board", "Màn Hình Chờ Tổng Hợp", "📺");
        setLayout(new BorderLayout());
        setBackground(new Color(240, 245, 250));

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(new Color(18, 68, 128));
        header.setBorder(new EmptyBorder(10, 16, 10, 16));

        JLabel lblTitle = new JLabel("BẢNG THEO DÕI HÀNG CHỜ KHÁM BỆNH");
        lblTitle.setFont(new Font("Arial", Font.BOLD, 18));
        lblTitle.setForeground(Color.WHITE);

        JPanel rightHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightHeader.setOpaque(false);
        lblClock.setFont(new Font("Arial", Font.BOLD, 14));
        lblClock.setForeground(new Color(255, 243, 176));
        lblClock.setText(LocalDateTime.now().format(CLOCK_FMT));

        chkAutoRefresh.setOpaque(false);
        chkAutoRefresh.setForeground(Color.WHITE);
        chkAutoRefresh.setFont(UngDungPhongChu.BODY);

        JButton btnRefresh = new JButton("Làm Mới");
        btnRefresh.setFont(UngDungPhongChu.BODY_BOLD);
        btnRefresh.addActionListener(e -> loadBoardAsync());

        rightHeader.add(lblClock);
        rightHeader.add(chkAutoRefresh);
        rightHeader.add(btnRefresh);
        header.add(lblTitle, BorderLayout.WEST);
        header.add(rightHeader, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        boardGrid.setBackground(new Color(240, 245, 250));
        boardGrid.setBorder(new EmptyBorder(14, 14, 14, 14));

        JScrollPane scroll = new JScrollPane(boardGrid);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        add(scroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(new Color(246, 248, 251));
        footer.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(211, 219, 228)),
                new EmptyBorder(4, 12, 4, 12)));
        lblStatus.setFont(UngDungPhongChu.SMALL);
        footer.add(lblStatus, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);

        refreshTimer = new Timer(10_000, e -> {
            lblClock.setText(LocalDateTime.now().format(CLOCK_FMT));
            if (chkAutoRefresh.isSelected() && isShowing()) {
                loadBoardAsync();
            }
        });
        refreshTimer.start();
        loadBoardAsync();
    }

    // Xử lý sự kiện hiện
    @Override
    public void onShow() {
        if (!refreshTimer.isRunning()) refreshTimer.start();
        loadBoardAsync();
    }

    // Xử lý sự kiện ẩn
    @Override
    public void onHide() {
        refreshTimer.stop();
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        loadBoardAsync();
    }

    // Tải board bất đồng bộ
    private void loadBoardAsync() {
        lblClock.setText(LocalDateTime.now().format(CLOCK_FMT));
        final int facilityId = Math.max(1, NguoiDungPhien.getInstance().getFacilityId());

        new SwingWorker<List<RoomQueueInfo>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<RoomQueueInfo> doInBackground() throws Exception {
                return TiepDonBangTheoDoiRepository.loadBoard(facilityId);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    List<RoomQueueInfo> rooms = get();
                    boardGrid.removeAll();
                    for (RoomQueueInfo info : rooms) {
                        boardGrid.add(buildRoomCard(info));
                    }
                    boardGrid.revalidate();
                    boardGrid.repaint();
                    lblStatus.setText("Cập nhật lúc " + LocalDateTime.now().format(CLOCK_FMT) + " | Số phòng đang hoạt động: " + rooms.size());
                } catch (Exception ex) {
                    lblStatus.setText("Không tải được bảng chờ: " + ex.getMessage());
                }
            }
        }.execute();
    }

    // Dựng phòng khám thẻ
    private static JPanel buildRoomCard(RoomQueueInfo info) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 200, 218), 1),
                new EmptyBorder(10, 12, 10, 12)));

        JLabel lblRoom = new JLabel(info.roomName());
        lblRoom.setFont(new Font("Arial", Font.BOLD, 15));
        lblRoom.setForeground(new Color(18, 68, 128));
        lblRoom.setBorder(new MatteBorder(0, 0, 1, 0, new Color(220, 228, 238)));
        card.add(lblRoom, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 6));
        body.setOpaque(false);

        JLabel lblNow = new JLabel("ĐANG KHÁM: " + info.currentServing());
        lblNow.setFont(new Font("Arial", Font.BOLD, 14));
        lblNow.setOpaque(true);
        lblNow.setBackground(new Color(220, 252, 231));
        lblNow.setForeground(new Color(21, 128, 61));
        lblNow.setBorder(new EmptyBorder(6, 8, 6, 8));
        body.add(lblNow, BorderLayout.NORTH);

        DefaultListModel<String> listModel = new DefaultListModel<>();
        List<String> w = info.waitingList();
        if (w.isEmpty()) {
            listModel.addElement("(Không có bệnh nhân đang chờ)");
        } else {
            int limit = Math.min(5, w.size());
            for (int i = 0; i < limit; i++) {
                listModel.addElement("Chờ " + (i + 1) + ": " + w.get(i));
            }
            if (w.size() > limit) {
                listModel.addElement("... và " + (w.size() - limit) + " lượt khác");
            }
        }
        JList<String> list = new JList<>(listModel);
        list.setFont(UngDungPhongChu.BODY);
        list.setBackground(new Color(248, 250, 252));
        body.add(list, BorderLayout.CENTER);
        card.add(body, BorderLayout.CENTER);
        return card;
    }
}

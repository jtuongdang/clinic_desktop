package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.reports.DocBenhAnDienTuHandler;
import vn.clinicmanagement.application.reports.DocBenhAnDienTuHandler.Action;
import vn.clinicmanagement.application.reports.DocBenhAnDienTuHandler.View;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;
import vn.clinicmanagement.desktop.core.print.PhieuInKhungHoTro;
import vn.clinicmanagement.desktop.modules.print.examination.BenhAnNgoaiTruTrangIn;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/** Xem hồ sơ đã lưu và in bệnh án ngoại trú. Quyền và dữ liệu được lấy lại trước lệnh in. */
public final class BenhAnDienTuTheDesktop extends JPanel {
    private final LichSuThaoTacBaoVe historyGuard = new LichSuThaoTacBaoVe();

    public void setHistoryReadOnly(boolean value) { historyGuard.setReadOnly(value); }

    private final DocBenhAnDienTuHandler handler;
    private final Supplier<PhanQuyenNguCanh> currentActor;
    private final JPanel sheets = new JPanel();
    private final JLabel status = new JLabel();
    private final JButton lock = new JButton("Ký & khóa bệnh án");
    private final JButton print = new JButton("In bệnh án ngoại trú");
    private SwingWorker<?, ?> worker;
    private int visitId;
    private PhanQuyenNguCanh actor;
    private long revision;
    private View view;

    public BenhAnDienTuTheDesktop(DocBenhAnDienTuHandler handler, Supplier<PhanQuyenNguCanh> currentActor) {
        this.handler = Objects.requireNonNull(handler);
        this.currentActor = Objects.requireNonNull(currentActor);
        setLayout(new BorderLayout());
        var toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
        status.setName("emr.status");
        lock.setName("emr.lock");
        historyGuard.protect(lock);
        lock.addActionListener(event -> requestLock());
        print.setName("emr.print");
        print.addActionListener(event -> request(Action.PRINT));
        var actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        actions.add(lock);
        actions.add(print);
        toolbar.add(status, BorderLayout.CENTER);
        toolbar.add(actions, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);
        sheets.setLayout(new BoxLayout(sheets, BoxLayout.Y_AXIS));
        sheets.setBackground(PhieuInKhungHoTro.PREVIEW_BG);
        sheets.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        add(new JScrollPane(sheets), BorderLayout.CENTER);
        clear();
    }

    // Mở lượt khám
    public void openVisit(int id) {
        var session = currentActor.get();
        if (id > 0 && session != null && id == visitId && session.equals(actor) && (worker != null || view != null)) return;
        clear();
        if (id <= 0 || session == null) return;
        visitId = id;
        actor = session;
        request(Action.VIEW);
    }

    // Xóa trắng
    public void clear() {
        ++revision;
        if (worker != null) worker.cancel(true);
        worker = null;
        view = null;
        visitId = 0;
        actor = null;
        showPages(List.of());
        lock.setEnabled(false);
        print.setEnabled(false);
        status.setText("Chọn một lượt khám để xem bệnh án đã lưu.");
    }

    // Xử lý request
    private void request(Action action) {
        var session = actor;
        int id = visitId;
        long requestedRevision = revision;
        if (!current(requestedRevision, session) || id <= 0) {
            clear();
            return;
        }
        if (worker != null || action == Action.PRINT && (view == null || !view.canPrint())) return;
        lock.setEnabled(false);
        print.setEnabled(false);
        status.setText(action == Action.PRINT ? "Đang kiểm tra quyền in…" : "Đang tải bệnh án…");
        var audit = new KiemToanTacNhanNguCanh(session.employeeId(), session.roleId(), session.roleCode(),
                session.facilityId(), session.departmentId(), "DESKTOP", UUID.randomUUID());
        worker = DocDuLieuNen.load(() -> handler.handle(id, session, audit, action), result -> {
            if (!complete(requestedRevision, session)) return;
            if (result.isFailure()) {
                showFailure(result.getError().orElseThrow().message());
                return;
            }
            view = result.valueOrThrow();
            var record = view.record();
            List<JComponent> pages = BenhAnNgoaiTruTrangIn.pages(record);
            showPages(pages);
            lock.setEnabled(view.canLock());
            print.setEnabled(view.canPrint());
            String access = view.canPrint() ? "" : "  ·  Xem hồ sơ";
            status.setText(record.document().recordNumber() + "  ·  " + label(record.visitStatus())
                    + (record.locked() ? "  ·  Đã khóa" : "  ·  Chưa khóa") + access);
            if (action == Action.PRINT) {
                PhieuInKhungHoTro.printPages(this, pages, record.document().recordNumber(),
                        () -> current(requestedRevision, session));
            }
        }, error -> {
            if (complete(requestedRevision, session)) showFailure("Không thể tải bệnh án. Vui lòng thử lại.");
        });
    }

    // Xử lý request khóa
    private void requestLock() {
        if (historyGuard.isReadOnly()) return;
        var session = actor;
        int id = visitId;
        long requestedRevision = revision;
        if (!current(requestedRevision, session) || id <= 0) {
            clear();
            return;
        }
        if (worker != null || view == null || !view.canLock()) return;
        if (isShowing()) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "Xác nhận ký và khóa bệnh án? Sau khi khóa sẽ không thể chỉnh sửa hồ sơ.",
                    "Ký & khóa bệnh án", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) return;
        }
        lock.setEnabled(false);
        print.setEnabled(false);
        status.setText("Đang ký và khóa bệnh án…");
        var audit = new KiemToanTacNhanNguCanh(session.employeeId(), session.roleId(), session.roleCode(),
                session.facilityId(), session.departmentId(), "DESKTOP", UUID.randomUUID());
        worker = DocDuLieuNen.load(() -> handler.lock(id, session, audit), result -> {
            if (!complete(requestedRevision, session)) return;
            if (result.isFailure()) {
                lock.setEnabled(view != null && view.canLock());
                print.setEnabled(view != null && view.canPrint());
                showFailure(result.getError().orElseThrow().message());
                return;
            }
            request(Action.VIEW);
        }, error -> {
            if (complete(requestedRevision, session)) {
                lock.setEnabled(view != null && view.canLock());
                print.setEnabled(view != null && view.canPrint());
                showFailure("Không thể ký và khóa bệnh án. Vui lòng thử lại.");
            }
        });
    }

    // Hoàn tất
    private boolean complete(long request, PhanQuyenNguCanh session) {
        if (request != revision) return false;
        worker = null;
        if (current(request, session)) return true;
        clear();
        return false;
    }

    // Lấy thông tin hiện tại
    private boolean current(long request, PhanQuyenNguCanh session) {
        return request == revision && session != null && session.equals(currentActor.get());
    }

    // Hiển thị failure
    private void showFailure(String message) {
        view = null;
        showPages(List.of());
        status.setText(message);
    }

    // Hiển thị các trang
    private void showPages(List<JComponent> pages) {
        sheets.removeAll();
        for (JComponent page : pages) {
            if (sheets.getComponentCount() > 0) sheets.add(Box.createVerticalStrut(12));
            page.setAlignmentX(Component.CENTER_ALIGNMENT);
            sheets.add(page);
        }
        sheets.revalidate();
        sheets.repaint();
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

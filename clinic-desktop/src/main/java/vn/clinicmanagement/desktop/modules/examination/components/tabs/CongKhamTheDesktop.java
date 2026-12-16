package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import vn.clinicmanagement.application.audit.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.QueryHandler;
import vn.clinicmanagement.application.reception.PhieuDangKyKhamDuLieu;
import vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamQuery;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;
import vn.clinicmanagement.desktop.modules.print.reception.PhieuDangKyKhamTrang;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/** Hiển thị công khám đã chốt ở tiếp đón theo đúng lượt và phạm vi của phiên. */
public final class CongKhamTheDesktop extends JPanel {
    private final QueryHandler<GetPhieuDangKyKhamQuery, PhieuDangKyKhamDuLieu> query;
    private final Supplier<PhanQuyenNguCanh> currentAuthorization;
    private final JLabel status = new JLabel();
    private final JLabel room = new JLabel();
    private final DefaultTableModel services = new DefaultTableModel(
            new String[]{"Dịch vụ khám", "Số lượng", "Đơn giá", "Thành tiền"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private SwingWorker<KetQua<PhieuDangKyKhamDuLieu>, Void> worker;
    private long generation;

    public CongKhamTheDesktop(QueryHandler<GetPhieuDangKyKhamQuery, PhieuDangKyKhamDuLieu> query,
                             Supplier<PhanQuyenNguCanh> currentAuthorization) {
        super(new BorderLayout(0, 6));
        this.query = Objects.requireNonNull(query);
        this.currentAuthorization = Objects.requireNonNull(currentAuthorization);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JTable table = new JTable(services);
        table.setName("examination.consultation.price");
        status.setName("examination.consultation.status");
        add(room, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        clear();
    }

    // Xóa trắng
    public void clear() {
        generation++;
        if (worker != null) worker.cancel(true);
        worker = null;
        services.setRowCount(0);
        room.setText(" ");
        status.setText("Chọn lượt khám để xem công khám.");
    }

    // Tải dữ liệu giao diện
    public void load(int visitId) {
        clear();
        var auth = currentAuthorization.get();
        if (visitId <= 0 || auth == null || !auth.isValid()) return;
        long request = generation;
        status.setText("Đang tải công khám…");
        var actor = new KiemToanTacNhanNguCanh(auth.employeeId(), auth.roleId(), auth.roleCode(),
                auth.facilityId(), auth.departmentId(), "DESKTOP", UUID.randomUUID());
        worker = DocDuLieuNen.load(() -> query.handle(new GetPhieuDangKyKhamQuery(visitId, auth, actor)),
                result -> {
                    if (request != generation) return;
                    worker = null;
                    if (!auth.equals(currentAuthorization.get())) {
                        clear();
                        return;
                    }
                    if (result == null || result.isFailure()) {
                        status.setText(result == null ? "Không tải được công khám." :
                                result.getError().orElseThrow().message());
                        return;
                    }
                    var data = result.valueOrThrow();
                    if (data.visitId() != visitId) {
                        status.setText("Dữ liệu công khám không khớp với lượt đã chọn.");
                        return;
                    }
                    room.setText("Phòng khám: " + Objects.toString(data.roomName(), ""));
                    for (var line : data.services()) {
                        services.addRow(new Object[]{line.name(), line.quantity().stripTrailingZeros().toPlainString(),
                                PhieuDangKyKhamTrang.money(line.unitPrice()),
                                PhieuDangKyKhamTrang.money(line.unitPrice() == null ? null
                                        : line.unitPrice().multiply(line.quantity()))});
                    }
                    status.setText(data.services().isEmpty() ? "Lượt khám chưa có dòng công khám."
                            : "Tổng công khám: " + PhieuDangKyKhamTrang.money(data.total()));
                }, error -> {
                    if (request != generation) return;
                    worker = null;
                    status.setText(auth.equals(currentAuthorization.get())
                            ? "Không tải được công khám. Vui lòng thử lại." : "Phiên làm việc đã thay đổi.");
                });
    }
}

package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
import vn.clinicmanagement.application.reception.print.PhieuDangKyKhamDTO;
import vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamQuery;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;
import vn.clinicmanagement.desktop.modules.print.reception.PhieuDangKyKhamTrangIn;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/** Hiển thị công khám đã chốt ở tiếp đón theo đúng lượt và phạm vi của phiên. */
public final class KhamBenhCongKhamThe extends JPanel {
    private final IQueryHandler<GetPhieuDangKyKhamQuery, PhieuDangKyKhamDTO> truyVanThanhVien;
    private final Supplier<PhanQuyenNguCanh> hienTaiPhanQuyen;
    private final JLabel lblKhamBenhCongKhamTrangThaiVien2 = new JLabel();
    private final JLabel lblKhamBenhCongKhamPhong = new JLabel();
    private final DefaultTableModel cacDichVuThanhVien = new DefaultTableModel(
            new String[]{"Dịch vụ khám", "Số lượng", "Đơn giá", "Thành tiền"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private SwingWorker<KetQua<PhieuDangKyKhamDTO>, Void> tacVuNenThanhVien;
    private long theHeThanhVien;

    public KhamBenhCongKhamThe(IQueryHandler<GetPhieuDangKyKhamQuery, PhieuDangKyKhamDTO> query,
                             Supplier<PhanQuyenNguCanh> currentAuthorization) {
        super(new BorderLayout(0, 6));
        this.truyVanThanhVien = Objects.requireNonNull(query);
        this.hienTaiPhanQuyen = Objects.requireNonNull(currentAuthorization);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JTable tblKhamBenhCongKhamBang = new JTable(cacDichVuThanhVien);
        tblKhamBenhCongKhamBang.setName("examination.consultation.price");
        lblKhamBenhCongKhamTrangThaiVien2.setName("examination.consultation.status");
        add(lblKhamBenhCongKhamPhong, BorderLayout.NORTH);
        add(new JScrollPane(tblKhamBenhCongKhamBang), BorderLayout.CENTER);
        add(lblKhamBenhCongKhamTrangThaiVien2, BorderLayout.SOUTH);
        clear();
    }

    // Xóa trắng
    public void clear() {
        theHeThanhVien++;
        if (tacVuNenThanhVien != null) tacVuNenThanhVien.cancel(true);
        tacVuNenThanhVien = null;
        cacDichVuThanhVien.setRowCount(0);
        lblKhamBenhCongKhamPhong.setText(" ");
        lblKhamBenhCongKhamTrangThaiVien2.setText("Chọn lượt khám để xem công khám.");
    }

    // Tải dữ liệu giao diện
    public void load(int visitId) {
        clear();
        var auth = hienTaiPhanQuyen.get();
        if (visitId <= 0 || auth == null || !auth.isValid()) return;
        long yeuCau = theHeThanhVien;
        lblKhamBenhCongKhamTrangThaiVien2.setText("Đang tải công khám…");
        var nguoiThucHien = new KiemToanTacNhanNguCanh(auth.idNhanVien(), auth.idVaiTro(), auth.maVaiTro(),
                auth.idCoSo(), auth.idKhoa(), "DESKTOP", UUID.randomUUID());
        tacVuNenThanhVien = DocDuLieuNen.load(() -> truyVanThanhVien.handle(new GetPhieuDangKyKhamQuery(visitId, auth, nguoiThucHien)),
                result -> {
                    if (yeuCau != theHeThanhVien) return;
                    tacVuNenThanhVien = null;
                    if (!auth.equals(hienTaiPhanQuyen.get())) {
                        clear();
                        return;
                    }
                    if (result == null || result.isFailure()) {
                        lblKhamBenhCongKhamTrangThaiVien2.setText(result == null ? "Không tải được công khám." :
                                result.getError().orElseThrow().thongDiep());
                        return;
                    }
                    var duLieu = result.valueOrThrow();
                    if (duLieu.idLuotKham() != visitId) {
                        lblKhamBenhCongKhamTrangThaiVien2.setText("Dữ liệu công khám không khớp với lượt đã chọn.");
                        return;
                    }
                    lblKhamBenhCongKhamPhong.setText("Phòng khám: " + Objects.toString(duLieu.tenPhong(), ""));
                    for (var dongChiTiet : duLieu.cacDichVu()) {
                        cacDichVuThanhVien.addRow(new Object[]{dongChiTiet.ten(), dongChiTiet.soLuong().stripTrailingZeros().toPlainString(),
                                PhieuDangKyKhamTrangIn.money(dongChiTiet.donGia()),
                                PhieuDangKyKhamTrangIn.money(dongChiTiet.donGia() == null ? null
                                        : dongChiTiet.donGia().multiply(dongChiTiet.soLuong()))});
                    }
                    lblKhamBenhCongKhamTrangThaiVien2.setText(duLieu.cacDichVu().isEmpty() ? "Lượt khám chưa có dòng công khám."
                            : "Tổng công khám: " + PhieuDangKyKhamTrangIn.money(duLieu.total()));
                }, error -> {
                    if (yeuCau != theHeThanhVien) return;
                    tacVuNenThanhVien = null;
                    lblKhamBenhCongKhamTrangThaiVien2.setText(auth.equals(hienTaiPhanQuyen.get())
                            ? "Không tải được công khám. Vui lòng thử lại." : "Phiên làm việc đã thay đổi.");
                });
    }
}

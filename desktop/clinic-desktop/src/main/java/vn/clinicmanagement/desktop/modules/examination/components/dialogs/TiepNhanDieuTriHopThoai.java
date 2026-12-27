package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.application.examination.handler.HangDoiKhamBenhHandler;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.examination.interfaces.IKhamBenhHangDoiRepository;
import vn.clinicmanagement.application.examination.interfaces.ITiepNhanDieuTriRepository.ChiDinh;
import vn.clinicmanagement.application.examination.interfaces.ITiepNhanDieuTriRepository.DaTiepNhan;
import vn.clinicmanagement.application.examination.treatment.TiepNhanDieuTriDichVu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.domain.common.enums.HinhThucDieuTri;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public final class TiepNhanDieuTriHopThoai extends JDialog {
    private static final DateTimeFormatter THOI_GIAN = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private final TiepNhanDieuTriDichVu tiepNhanThanhVien;
    private final IKhamBenhHangDoiRepository hangDoiThanhVien;
    private final PhanQuyenNguCanh phamViThanhVien;
    private final Consumer<DaTiepNhan> moLuotKham;
    private final IntakeModel moHinhThanhVien = new IntakeModel();
    private final JTable tblKhamBenhTiepNhanDieuTri = new JTable(moHinhThanhVien);
    private final JComboBox<RoomChoice> cmpKhamBenhTiepNhanDieuTriPhong = new JComboBox<>();
    private final JButton btnKhamBenhTiepNhanDieuTriLamMoi = new JButton("Làm mới");
    private final JButton btnKhamBenhTiepNhanDieuTriTiepNhan = new JButton("Tiếp nhận");
    private final JLabel lblKhamBenhTiepNhanDieuTriTrangThaiVien2 = new JLabel(" ");
    private boolean dangBanThanhVien;
    private List<RoomChoice> cacPhong = List.of();

    record RoomChoice(Integer id, String name, Integer departmentId) {
        RoomChoice(Integer id, String name) { this(id, name, null); }
        @Override public String toString() { return name; }
    }

    private record Data(KetQua<List<ChiDinh>> result, List<RoomChoice> rooms) {}

    public TiepNhanDieuTriHopThoai(Window owner, TiepNhanDieuTriDichVu intake, IKhamBenhHangDoiRepository queue,
            PhanQuyenNguCanh scope, Consumer<DaTiepNhan> openVisit) {
        super(owner, "Tiếp nhận điều trị", ModalityType.APPLICATION_MODAL);
        this.tiepNhanThanhVien = intake;
        this.hangDoiThanhVien = queue;
        this.phamViThanhVien = scope;
        this.moLuotKham = openVisit;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(1000, 500);
        setLocationRelativeTo(owner);
        var pnlKhamBenhTiepNhanDieuTriThan = new JPanel(new BorderLayout(0, 8));
        pnlKhamBenhTiepNhanDieuTriThan.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        var pnlKhamBenhTiepNhanDieuTriTieuDe = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlKhamBenhTiepNhanDieuTriTieuDe.add(new JLabel("Phòng tiếp nhận"));
        cmpKhamBenhTiepNhanDieuTriPhong.setPrototypeDisplayValue(new RoomChoice(null, "Chưa phân phòng khám"));
        pnlKhamBenhTiepNhanDieuTriTieuDe.add(cmpKhamBenhTiepNhanDieuTriPhong);
        pnlKhamBenhTiepNhanDieuTriTieuDe.add(btnKhamBenhTiepNhanDieuTriLamMoi);
        pnlKhamBenhTiepNhanDieuTriThan.add(pnlKhamBenhTiepNhanDieuTriTieuDe, BorderLayout.NORTH);

        tblKhamBenhTiepNhanDieuTri.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblKhamBenhTiepNhanDieuTri.setAutoCreateRowSorter(true);
        tblKhamBenhTiepNhanDieuTri.setRowHeight(26);
        tblKhamBenhTiepNhanDieuTri.getColumnModel().getColumn(2).setPreferredWidth(150);
        tblKhamBenhTiepNhanDieuTri.getColumnModel().getColumn(5).setPreferredWidth(200);
        pnlKhamBenhTiepNhanDieuTriThan.add(new JScrollPane(tblKhamBenhTiepNhanDieuTri), BorderLayout.CENTER);

        var pnlKhamBenhTiepNhanDieuTriChanTrang = new JPanel(new BorderLayout(8, 0));
        pnlKhamBenhTiepNhanDieuTriChanTrang.add(lblKhamBenhTiepNhanDieuTriTrangThaiVien2, BorderLayout.CENTER);
        var pnlKhamBenhTiepNhanDieuTriHanhDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        var btnKhamBenhTiepNhanDieuTriDong = new JButton("Đóng");
        pnlKhamBenhTiepNhanDieuTriHanhDong.add(btnKhamBenhTiepNhanDieuTriTiepNhan);
        pnlKhamBenhTiepNhanDieuTriHanhDong.add(btnKhamBenhTiepNhanDieuTriDong);
        pnlKhamBenhTiepNhanDieuTriChanTrang.add(pnlKhamBenhTiepNhanDieuTriHanhDong, BorderLayout.EAST);
        pnlKhamBenhTiepNhanDieuTriThan.add(pnlKhamBenhTiepNhanDieuTriChanTrang, BorderLayout.SOUTH);
        setContentPane(pnlKhamBenhTiepNhanDieuTriThan);
        btnKhamBenhTiepNhanDieuTriDong.addActionListener(e -> dispose());
        btnKhamBenhTiepNhanDieuTriLamMoi.addActionListener(e -> loadLaiKhamBenhTiepNhanDieuTri());
        tblKhamBenhTiepNhanDieuTri.getSelectionModel().addListSelectionListener(e -> { locPhongTheoChiDinh(); updateActions(); });
        btnKhamBenhTiepNhanDieuTriTiepNhan.addActionListener(e -> receiveSelected());
        loadLaiKhamBenhTiepNhanDieuTri();
    }

    private void loadLaiKhamBenhTiepNhanDieuTri() {
        setBusy(true);
        lblKhamBenhTiepNhanDieuTriTrangThaiVien2.setText("Đang tải chỉ định tiếp nhận…");
        new SwingWorker<Data, Void>() {
            @Override protected Data doInBackground() {
                var ketQua = tiepNhanThanhVien.getDanhSachTiepNhanDieuTri(phamViThanhVien);
                var hoatDongCacPhong = ketQua.isSuccess() ? vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(hangDoiThanhVien)).getDanhSachPhongKhamDangHoatDong(phamViThanhVien.idCoSo(),
                        vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.coQuyenToanCoSo(phamViThanhVien, "BENH_AN_DIEN_TU", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM) ? 0 : phamViThanhVien.idKhoa())
                        .stream().map(room -> new RoomChoice(room.getId(), room.getTenPhong(), room.getMaKhoa())).toList() : List.<RoomChoice>of();
                return new Data(ketQua, hoatDongCacPhong);
            }

            @Override protected void done() {
                try {
                    if (!isCurrent()) return;
                    var duLieu = get();
                    if (duLieu.result().isFailure()) {
                        lblKhamBenhTiepNhanDieuTriTrangThaiVien2.setText(message(duLieu.result(), "Không thể tải chỉ định."));
                        moHinhThanhVien.replace(List.of());
                        return;
                    }
                    cmpKhamBenhTiepNhanDieuTriPhong.removeAllItems();
                    cmpKhamBenhTiepNhanDieuTriPhong.addItem(new RoomChoice(null, "Chưa phân phòng"));
                    cacPhong = duLieu.rooms();
                    locPhongTheoChiDinh();
                    var cacDong = duLieu.result().valueOrThrow();
                    moHinhThanhVien.replace(cacDong);
                    lblKhamBenhTiepNhanDieuTriTrangThaiVien2.setText(cacDong.isEmpty() ? "Chưa có chỉ định tiếp nhận trong phạm vi đã chọn." : cacDong.size() + " chỉ định");
                } catch (Exception ex) {
                    lblKhamBenhTiepNhanDieuTriTrangThaiVien2.setText("Không thể tải chỉ định. Vui lòng thử lại.");
                    moHinhThanhVien.replace(List.of());
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    private void receiveSelected() {
        var daChon = selected();
        if (daChon == null || dangBanThanhVien || !isCurrent()) return;
        if (daChon.idLuotKhamDichDen() != null) {
            if (daChon.ngayKhamDichDen() != null)
                openKhamBenhHopThoaiTiepNhanDieuTri(new DaTiepNhan(daChon.idLuotKhamDichDen(), daChon.ngayKhamDichDen()));
            return;
        }
        var phong = (RoomChoice) cmpKhamBenhTiepNhanDieuTriPhong.getSelectedItem();
        String tenPhong = phong == null ? "Chưa phân phòng" : phong.name();
        String loai = treatmentLabel(daChon.loaiDieuTri());
        if (JOptionPane.showConfirmDialog(this, "Tiếp nhận " + loai.toLowerCase(java.util.Locale.ROOT)
                + " cho " + daChon.tenBenhNhan() + " (" + Objects.toString(daChon.maBenhNhan(), "") + ")?\n" + tenPhong,
                "Xác nhận tiếp nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION || !isCurrent()) return;
        setBusy(true);
        lblKhamBenhTiepNhanDieuTriTrangThaiVien2.setText("Đang tiếp nhận…");
        new SwingWorker<KetQua<DaTiepNhan>, Void>() {
            @Override protected KetQua<DaTiepNhan> doInBackground() {
                return tiepNhanThanhVien.accept(daChon.idLuotKhamNguon(), phong != null ? phong.id() : null, phamViThanhVien);
            }

            @Override protected void done() {
                try {
                    if (!isCurrent()) return;
                    var ketQua = get();
                    if (ketQua.isSuccess()) {
                        openKhamBenhHopThoaiTiepNhanDieuTri(ketQua.valueOrThrow());
                    } else {
                        lblKhamBenhTiepNhanDieuTriTrangThaiVien2.setText(message(ketQua, "Không thể tiếp nhận."));
                    }
                } catch (Exception ex) {
                    lblKhamBenhTiepNhanDieuTriTrangThaiVien2.setText("Không thể xác nhận kết quả. Hãy làm mới danh sách.");
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    private void openKhamBenhHopThoaiTiepNhanDieuTri(DaTiepNhan visit) {
        dispose();
        moLuotKham.accept(visit);
    }

    private boolean isCurrent() {
        if (phamViThanhVien.equals(KhamBenhPhienNguCanh.current())) return isDisplayable();
        dispose();
        return false;
    }

    private ChiDinh selected() {
        int dong2 = tblKhamBenhTiepNhanDieuTri.getSelectedRow();
        return dong2 < 0 ? null : moHinhThanhVien.cacDongThanhVien.get(tblKhamBenhTiepNhanDieuTri.convertRowIndexToModel(dong2));
    }

    private void setBusy(boolean value) {
        dangBanThanhVien = value;
        btnKhamBenhTiepNhanDieuTriLamMoi.setEnabled(!value);
        updateActions();
    }

    private void locPhongTheoChiDinh() {
        var selected = selected();
        var previous = (RoomChoice) cmpKhamBenhTiepNhanDieuTriPhong.getSelectedItem();
        cmpKhamBenhTiepNhanDieuTriPhong.removeAllItems();
        cmpKhamBenhTiepNhanDieuTriPhong.addItem(new RoomChoice(null, "Chưa phân phòng"));
        for (var room : cacPhong) {
            if (selected != null && selected.idKhoaDich() != null && !selected.idKhoaDich().equals(room.departmentId())) continue;
            cmpKhamBenhTiepNhanDieuTriPhong.addItem(room);
            if (room.equals(previous)) cmpKhamBenhTiepNhanDieuTriPhong.setSelectedItem(room);
        }
    }

    private void updateActions() {
        var dong2 = selected();
        boolean dangCho = dong2 != null && dong2.idLuotKhamDichDen() == null;
        btnKhamBenhTiepNhanDieuTriTiepNhan.setText(dangCho || dong2 == null ? "Tiếp nhận" : "Mở lượt điều trị");
        btnKhamBenhTiepNhanDieuTriTiepNhan.setEnabled(!dangBanThanhVien && dong2 != null && (dangCho || dong2.ngayKhamDichDen() != null));
        cmpKhamBenhTiepNhanDieuTriPhong.setEnabled(!dangBanThanhVien && dangCho);
    }

    private static String message(KetQua<?> result, String fallback) {
        return result.getError().map(error -> error.thongDiep()).orElse(fallback);
    }

    private static String treatmentLabel(HinhThucDieuTri type) {
        return type == HinhThucDieuTri.NOI_TRU ? "Nội trú" : "Ngoại trú";
    }

    private static final class IntakeModel extends AbstractTableModel {
        private static final String[] CAC_COT = {"Giờ chỉ định", "Mã BN", "Người bệnh", "Khoa gửi",
                "Loại điều trị", "Chẩn đoán", "Lượt gửi", "Trạng thái", "Khoa tiếp nhận"};
        private List<ChiDinh> cacDongThanhVien = List.of();

        void replace(List<ChiDinh> newRows) {
            cacDongThanhVien = newRows;
            fireTableDataChanged();
        }
        @Override public int getRowCount() { return cacDongThanhVien.size(); }
        @Override public int getColumnCount() { return CAC_COT.length; }
        @Override public String getColumnName(int col) { return CAC_COT[col]; }
        @Override public Object getValueAt(int row, int col) {
            var phanTu = cacDongThanhVien.get(row);
            return switch (col) {
                case 0 -> THOI_GIAN.format(phanTu.thoiDiemChiDinh());
                case 1 -> phanTu.maBenhNhan();
                case 2 -> phanTu.tenBenhNhan();
                case 3 -> phanTu.khoaNguon();
                case 4 -> treatmentLabel(phanTu.loaiDieuTri());
                case 5 -> phanTu.chanDoan();
                case 6 -> "#" + phanTu.idLuotKhamNguon();
                case 7 -> phanTu.idLuotKhamDichDen() == null ? "Chờ tiếp nhận" : "Đã nhận #" + phanTu.idLuotKhamDichDen();
                case 8 -> phanTu.tenKhoaDich();
                default -> null;
            };
        }
    }
}

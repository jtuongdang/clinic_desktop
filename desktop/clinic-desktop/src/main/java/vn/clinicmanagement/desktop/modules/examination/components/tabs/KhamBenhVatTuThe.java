package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhVatTuYTeXemTruocKhung;


import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.prescription.cancel.CancelDonThuocBienNhan;
import vn.clinicmanagement.application.prescription.cancel.CancelDonThuocCommand;
import vn.clinicmanagement.application.prescription.DonThuocDTO;
import vn.clinicmanagement.application.prescription.DonThuocMatHangDTO;
import vn.clinicmanagement.application.prescription.get.GetDonThuocTheoLuotKhamQuery;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhVatTuYTeXemTruocKhung.SupplyItem;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhVatTuYTeXemTruocKhung.SupplySlipData;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhVatTuYTeInHopThoai;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;

import javax.swing.*;
import java.util.function.Consumer;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntConsumer;

/**
 * Tab "Vật Tư(N)" trong phân hệ Khám Bệnh:
 * nạp danh sách phiếu chỉ định vật tư y tế (`VAT_TU`) thật của lượt khám từ CSDL `clinicDb`.
 */
public class KhamBenhVatTuThe extends JPanel {
    private final LichSuThaoTacBaoVe lichSuBoBaoVe = new LichSuThaoTacBaoVe();

    public void setHistoryReadOnly(boolean value) { lichSuBoBaoVe.setReadOnly(value); }


    private static final DateTimeFormatter PHIEU_NGAY_GIO_DINH_DANG = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final Color DA_CHON_THE_MAU_NEN = new Color(18, 55, 125);

    private final KhamBenhCompositionRoot.Services cacDichVuThanhVien;
    private final List<DonThuocDTO> daTaiVatTuCacChiDinh = new ArrayList<>();
    private final AtomicLong taiTheHeThanhVien = new AtomicLong(0);

    private JTable tblKhamBenhVatTuVatTu;
    private DefaultTableModel moHinhBang;
    private JPanel pnlKhamBenhVatTuPhieuDanhSach;
    private JPanel pnlKhamBenhVatTuDaChonPhieuThe;

    private JLabel lblKhamBenhVatTuNgayYLenh;
    private JLabel lblKhamBenhVatTuNgayChiDinh;
    private JLabel lblKhamBenhVatTuMaPhieu;
    private JLabel lblKhamBenhVatTuTrangThai;
    private JLabel lblKhamBenhVatTuKhoa;
    private JLabel lblKhamBenhVatTuLoaiPhieu;
    private JLabel lblKhamBenhVatTuNguoiChiDinh;
    private JLabel lblKhamBenhVatTuNoiChiDinh;
    private JLabel lblKhamBenhVatTuChanDoan;

    private JButton btnKhamBenhVatTuIn;
    private JButton btnKhamBenhVatTuHuy;

    private AdminPatientItem benhNhanThanhVien;
    private DonThuocDTO daChonVatTuChiDinh;
    private IntConsumer batVatTuSoLuongDaDoi;
    private Runnable batVatTuDaDoiHamGoiLai;

    private int hienTaiMaLuotKham = 0;
    private int hienTaiMaBacSi = 0;
    private int hienTaiVatTuMaChiDinh = 0;
    private String maBenhNhanThanhVien = "";
    private String tenBenhNhanThanhVien = "";
    private String maHienTaiPhieu = "";
    private boolean daHuyThanhVien3 = false;
    private boolean anHopThoai = false;

    public KhamBenhVatTuThe() {
        this((AdminPatientItem) null, null);
    }

    public KhamBenhVatTuThe(AdminPatientItem patient) {
        this(patient, null);
    }

    public KhamBenhVatTuThe(KhamBenhCompositionRoot.Services services) {
        this(null, services);
    }

    public KhamBenhVatTuThe(AdminPatientItem patient, KhamBenhCompositionRoot.Services services) {
        this.cacDichVuThanhVien = services;
        this.benhNhanThanhVien = patient;
        if (patient != null) {
            this.tenBenhNhanThanhVien = safeText(patient.tenThanhVien);
            this.maBenhNhanThanhVien = safeText(patient.maThanhVien);
        }
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        add(buildTicketSelectorPanel(), BorderLayout.EAST);
        add(buildTicketDetailPanel(), BorderLayout.CENTER);

        if (patient != null) {
            applyPatientData(patient);
        } else {
            renderEmptySupplyState();
        }
    }

    // Gán khi vật tư số lượng thay đổi
    public void setOnSupplyCountChanged(IntConsumer listener) {
        this.batVatTuSoLuongDaDoi = listener;
    }

    // Gán khi vật tư y tế thay đổi hàm gọi lại
    public void setOnSuppliesChangedCallback(Runnable callback) {
        this.batVatTuDaDoiHamGoiLai = callback;
    }

    // Gán bệnh nhân
    public void setPatient(AdminPatientItem patient) {
        this.benhNhanThanhVien = patient;
        if (patient != null) {
            this.tenBenhNhanThanhVien = safeText(patient.tenThanhVien);
            this.maBenhNhanThanhVien = safeText(patient.maThanhVien);
            applyPatientData(patient);
        }
    }

    // Gán lượt khám ngữ cảnh
    public void setVisitContext(int visitId, int doctorId) {
        this.hienTaiMaLuotKham = Math.max(visitId, 0);
        this.hienTaiMaBacSi = Math.max(doctorId, 0);
        loadSuppliesForVisit(this.hienTaiMaLuotKham);
    }

    /** Nhận phần vật tư từ cùng truy vấn với thẻ thuốc. */
    public Consumer<List<DonThuocDTO>> prepareSharedOrders(int visitId, int doctorId) {
        hienTaiMaLuotKham = visitId;
        hienTaiMaBacSi = doctorId;
        long generation = taiTheHeThanhVien.incrementAndGet();
        applyLoadedSupplyOrders(List.of());
        return orders -> {
            if (generation == taiTheHeThanhVien.get()) applyLoadedSupplyOrders(orders);
        };
    }

    // Tải vật tư y tế cho lượt khám
    public void loadSuppliesForVisit(int visitId) {
        final long theHe = taiTheHeThanhVien.incrementAndGet();
        applyLoadedSupplyOrders(List.of());
        if (cacDichVuThanhVien == null || cacDichVuThanhVien.getPrescriptionByVisit() == null || visitId <= 0) {
            applyLoadedSupplyOrders(List.of());
            return;
        }
        PhanQuyenNguCanh auth = KhamBenhPhienNguCanh.current();
        if (auth == null || !auth.isValid()) {
            applyLoadedSupplyOrders(List.of());
            return;
        }

        SwingWorker<KetQua<List<DonThuocDTO>>, Void> tacVuNen = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected KetQua<List<DonThuocDTO>> doInBackground() {
                return cacDichVuThanhVien.getPrescriptionByVisit().handle(new GetDonThuocTheoLuotKhamQuery(visitId, auth));
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (theHe != taiTheHeThanhVien.get()) return;
                try {
                    KetQua<List<DonThuocDTO>> res = get();
                    if (res != null && res.isSuccess()) {
                        applyLoadedSupplyOrders(res.getValue().orElse(List.of()));
                    } else {
                        applyLoadedSupplyOrders(List.of());
                    }
                } catch (Exception ex) {
                    applyLoadedSupplyOrders(List.of());
                }
            }
        };
        tacVuNen.execute();
    }

    // Áp dụng loaded vật tư các chỉ định
    public void applyLoadedSupplyOrders(List<DonThuocDTO> rawList) {
        daTaiVatTuCacChiDinh.clear();
        if (rawList != null) {
            for (DonThuocDTO rx : rawList) {
                if (rx != null && rx.trangThai() != TrangThaiDonThuoc.HUY && rx.isSupplyOrder()) {
                    daTaiVatTuCacChiDinh.add(rx);
                }
            }
        }
        int tongPhanTu = 0;
        for (DonThuocDTO rx : daTaiVatTuCacChiDinh) {
            if (rx.cacMatHang() != null) {
                tongPhanTu += rx.cacMatHang().size();
            }
        }
        if (batVatTuSoLuongDaDoi != null) {
            batVatTuSoLuongDaDoi.accept(tongPhanTu);
        }

        if (pnlKhamBenhVatTuPhieuDanhSach != null) {
            pnlKhamBenhVatTuPhieuDanhSach.removeAll();
            pnlKhamBenhVatTuDaChonPhieuThe = null;
        }
        if (daTaiVatTuCacChiDinh.isEmpty()) {
            renderEmptySupplyState();
            if (pnlKhamBenhVatTuPhieuDanhSach != null) {
                JLabel lblKhamBenhVatTuNoiDungCoPhieuVatTu = new JLabel("Chưa có phiếu vật tư");
                lblKhamBenhVatTuNoiDungCoPhieuVatTu.setFont(UngDungPhongChu.NHO);
                lblKhamBenhVatTuNoiDungCoPhieuVatTu.setForeground(Color.GRAY);
                lblKhamBenhVatTuNoiDungCoPhieuVatTu.setBorder(new EmptyBorder(12, 10, 8, 10));
                pnlKhamBenhVatTuPhieuDanhSach.add(lblKhamBenhVatTuNoiDungCoPhieuVatTu);
                pnlKhamBenhVatTuPhieuDanhSach.revalidate();
                pnlKhamBenhVatTuPhieuDanhSach.repaint();
            }
            return;
        }

        for (int i = 0; i < daTaiVatTuCacChiDinh.size(); i++) {
            DonThuocDTO rx = daTaiVatTuCacChiDinh.get(i);
            String maPhieu = "VT-" + rx.id();
            String vanBanThoiGian = rx.ngayKe() != null ? rx.ngayKe().format(PHIEU_NGAY_GIO_DINH_DANG) : LocalDateTime.now().format(PHIEU_NGAY_GIO_DINH_DANG);
            String tieuDePhu = "(Khám bệnh) Lúc " + vanBanThoiGian;
            JPanel pnlKhamBenhVatTuThe = createTicketCard(rx, maPhieu, tieuDePhu, i == 0);
            if (i == 0) {
                pnlKhamBenhVatTuDaChonPhieuThe = pnlKhamBenhVatTuThe;
            }
            if (pnlKhamBenhVatTuPhieuDanhSach != null) {
                pnlKhamBenhVatTuPhieuDanhSach.add(pnlKhamBenhVatTuThe);
            }
        }
        if (pnlKhamBenhVatTuPhieuDanhSach != null) {
            pnlKhamBenhVatTuPhieuDanhSach.revalidate();
            pnlKhamBenhVatTuPhieuDanhSach.repaint();
        }
        displaySupplyOrderDetail(daTaiVatTuCacChiDinh.get(0));
    }

    // Hiển thị trống vật tư trạng thái
    private void renderEmptySupplyState() {
        this.daChonVatTuChiDinh = null;
        this.hienTaiVatTuMaChiDinh = 0;
        this.maHienTaiPhieu = "";
        this.daHuyThanhVien3 = false;
        if (lblKhamBenhVatTuMaPhieu != null) lblKhamBenhVatTuMaPhieu.setText("");
        if (lblKhamBenhVatTuNgayYLenh != null) lblKhamBenhVatTuNgayYLenh.setText("");
        if (lblKhamBenhVatTuNgayChiDinh != null) lblKhamBenhVatTuNgayChiDinh.setText("");
        if (lblKhamBenhVatTuTrangThai != null) lblKhamBenhVatTuTrangThai.setText("Chưa có phiếu vật tư");
        if (moHinhBang != null) {
            moHinhBang.setRowCount(0);
            padEmptyRows(18);
        }
        applyPatientData(benhNhanThanhVien);
    }

    // Hiển thị vật tư chỉ định chi tiết
    private void displaySupplyOrderDetail(DonThuocDTO rx) {
        if (rx == null) {
            renderEmptySupplyState();
            return;
        }
        this.daChonVatTuChiDinh = rx;
        this.hienTaiVatTuMaChiDinh = rx.id();
        this.maHienTaiPhieu = "VT-" + rx.id();
        this.daHuyThanhVien3 = rx.trangThai() == TrangThaiDonThuoc.HUY;

        String vanBanThoiGian = rx.ngayKe() != null ? rx.ngayKe().format(PHIEU_NGAY_GIO_DINH_DANG) : "";
        if (lblKhamBenhVatTuLoaiPhieu != null) lblKhamBenhVatTuLoaiPhieu.setText("Phiếu chỉ định vật tư");
        if (lblKhamBenhVatTuMaPhieu != null) lblKhamBenhVatTuMaPhieu.setText(maHienTaiPhieu);
        if (lblKhamBenhVatTuNgayYLenh != null) lblKhamBenhVatTuNgayYLenh.setText(vanBanThoiGian);
        if (lblKhamBenhVatTuNgayChiDinh != null) lblKhamBenhVatTuNgayChiDinh.setText(vanBanThoiGian);
        if (lblKhamBenhVatTuTrangThai != null) lblKhamBenhVatTuTrangThai.setText(formatStatus(rx.trangThai()));
        if (lblKhamBenhVatTuNguoiChiDinh != null && rx.tenBacSi() != null && !rx.tenBacSi().isBlank()) {
            lblKhamBenhVatTuNguoiChiDinh.setText(rx.tenBacSi());
        } else {
            applyPatientData(benhNhanThanhVien);
        }

        if (moHinhBang != null) {
            moHinhBang.setRowCount(0);
            int stt = 1;
            if (rx.cacMatHang() != null) {
                for (DonThuocMatHangDTO phanTu : rx.cacMatHang()) {
                    String qty = phanTu.soLuongKe() == null ? "0" : phanTu.soLuongKe().stripTrailingZeros().toPlainString();
                    moHinhBang.addRow(new Object[]{
                            String.valueOf(stt++),
                            safeText(phanTu.maMatHang()),
                            safeText(phanTu.tenMatHang()),
                            safeText(phanTu.donViTinh()),
                            qty
                    });
                }
            }
            padEmptyRows(18);
        }
    }

    // Áp dụng bệnh nhân dữ liệu
    private void applyPatientData(AdminPatientItem p) {
        if (p == null) {
            if (lblKhamBenhVatTuChanDoan != null) lblKhamBenhVatTuChanDoan.setText("");
            if (lblKhamBenhVatTuNoiChiDinh != null) lblKhamBenhVatTuNoiChiDinh.setText("");
            if (lblKhamBenhVatTuNguoiChiDinh != null) lblKhamBenhVatTuNguoiChiDinh.setText("");
            if (lblKhamBenhVatTuKhoa != null) lblKhamBenhVatTuKhoa.setText("Khoa Khám Bệnh");
            return;
        }
        if (lblKhamBenhVatTuChanDoan != null) lblKhamBenhVatTuChanDoan.setText(safeText(p.chanDoanThanhVien));
        if (lblKhamBenhVatTuNoiChiDinh != null) {
            String phong = safeText(p.phongKhamTenPhong).isBlank() ? safeText(p.khoaThanhVien) : safeText(p.phongKhamTenPhong);
            lblKhamBenhVatTuNoiChiDinh.setText(phong);
        }
        if (lblKhamBenhVatTuNguoiChiDinh != null && (daChonVatTuChiDinh == null || daChonVatTuChiDinh.tenBacSi() == null || daChonVatTuChiDinh.tenBacSi().isBlank())) {
            lblKhamBenhVatTuNguoiChiDinh.setText(safeText(p.bacSiThanhVien));
        }
        if (lblKhamBenhVatTuKhoa != null) {
            String dept = safeText(p.tenKhoaThanhVien).isBlank() ? safeText(p.khoaThanhVien) : safeText(p.tenKhoaThanhVien);
            lblKhamBenhVatTuKhoa.setText(dept.isBlank() ? "Khoa Khám Bệnh" : dept);
        }
    }

    // Gán vật tư y tế
    public void setSupplies(List<Object[]> suppliesList) {
        if (moHinhBang == null) return;
        moHinhBang.setRowCount(0);
        int soLuong = 0;
        if (suppliesList != null && !suppliesList.isEmpty()) {
            int stt = 1;
            for (Object[] phanTu : suppliesList) {
                if (phanTu.length >= 5) {
                    moHinhBang.addRow(new Object[]{String.valueOf(stt++), phanTu[1], phanTu[2], phanTu[3], phanTu[4]});
                    soLuong++;
                } else if (phanTu.length == 4) {
                    moHinhBang.addRow(new Object[]{String.valueOf(stt++), phanTu[0], phanTu[1], phanTu[2], phanTu[3]});
                    soLuong++;
                } else if (phanTu.length > 0) {
                    moHinhBang.addRow(phanTu);
                    soLuong++;
                }
            }
        }
        padEmptyRows(18);
        this.daHuyThanhVien3 = false;
        if (lblKhamBenhVatTuTrangThai != null) {
            lblKhamBenhVatTuTrangThai.setText(soLuong > 0 ? "Lưu tạm" : "Chưa có phiếu vật tư");
        }
        if (batVatTuSoLuongDaDoi != null) {
            batVatTuSoLuongDaDoi.accept(soLuong);
        }
    }

    // Xử lý pad trống các dòng
    private void padEmptyRows(int minRows) {
        if (moHinhBang == null) return;
        for (int i = moHinhBang.getRowCount(); i < minRows; i++) {
            moHinhBang.addRow(new Object[]{"", "", "", "", ""});
        }
    }

    // Định dạng trạng thái
    private static String formatStatus(TrangThaiDonThuoc status) {
        if (status == null) return "Lưu tạm";
        return switch (status) {
            case TAM -> "Lưu tạm";
            case DA_DUYET -> "Đã duyệt";
            case DA_XUAT_HET -> "Đã xuất hết";
            case HUY -> "Đã hủy";
        };
    }

    // Gán suppress dialogs
    public void setSuppressDialogs(boolean suppressDialogs) {
        this.anHopThoai = suppressDialogs;
    }

    // Kiểm tra xem có phải suppress dialogs
    public boolean isSuppressDialogs() {
        return anHopThoai;
    }

    // Kiểm tra xem có phải hộp thoại allowed
    private boolean isModalDialogAllowed() {
        if (anHopThoai || GraphicsEnvironment.isHeadless()) return false;
        String surefire = System.getProperty("surefire.test.class.path");
        return surefire == null || surefire.isBlank();
    }

    // Dựng vật tư phiếu dữ liệu
    public SupplySlipData buildSupplySlipData() {
        List<SupplyItem> cacPhanTu = new ArrayList<>();
        if (moHinhBang != null) {
            for (int i = 0; i < moHinhBang.getRowCount(); i++) {
                String ma2 = cellText(i, 1);
                String ten = cellText(i, 2);
                String donVi = cellText(i, 3);
                String qty = cellText(i, 4);
                if (!ten.isEmpty()) {
                    cacPhanTu.add(new SupplyItem(ma2, ten, donVi, qty, ""));
                }
            }
        }
        String nhanPhieu = maHienTaiPhieu.isBlank() ? "Phiếu vật tư" : maHienTaiPhieu;
        String namSinh = benhNhanThanhVien != null ? safeText(benhNhanThanhVien.namSinhThanhVien) : "";
        String tuoi = benhNhanThanhVien != null ? safeText(benhNhanThanhVien.hangDoiTuoi) : "";
        String gioiTinh = benhNhanThanhVien != null ? safeText(benhNhanThanhVien.gioiTinhThanhVien) : "";
        String loaiYeuCau = benhNhanThanhVien != null && !safeText(benhNhanThanhVien.loaiYeuCauThanhVien).isEmpty() ? safeText(benhNhanThanhVien.loaiYeuCauThanhVien) : "Viện phí";
        String bhyt = benhNhanThanhVien != null ? safeText(benhNhanThanhVien.soBhytThanhVien) : "";
        String doiTuong = (!bhyt.isEmpty() || loaiYeuCau.toUpperCase(java.util.Locale.ROOT).contains("BH"))
                ? (benhNhanThanhVien != null && benhNhanThanhVien.tyLeBhytThanhVien > 0 ? "BHYT " + benhNhanThanhVien.tyLeBhytThanhVien + "%" : loaiYeuCau)
                : "Viện phí";
        String diaChi = benhNhanThanhVien != null
                ? (!safeText(benhNhanThanhVien.bangThongBaoDiaChi).isEmpty() ? safeText(benhNhanThanhVien.bangThongBaoDiaChi) : safeText(benhNhanThanhVien.diaChiThanhVien))
                : "";
        String dept = lblKhamBenhVatTuKhoa != null && !lblKhamBenhVatTuKhoa.getText().isBlank() ? lblKhamBenhVatTuKhoa.getText().trim()
                : (benhNhanThanhVien != null ? safeText(benhNhanThanhVien.tenKhoaThanhVien) : "");
        String phong = lblKhamBenhVatTuNoiChiDinh != null && !lblKhamBenhVatTuNoiChiDinh.getText().isBlank() ? lblKhamBenhVatTuNoiChiDinh.getText().trim()
                : (benhNhanThanhVien != null ? safeText(benhNhanThanhVien.phongKhamTenPhong) : "");
        String bacSi = lblKhamBenhVatTuNguoiChiDinh != null && !lblKhamBenhVatTuNguoiChiDinh.getText().isBlank() ? lblKhamBenhVatTuNguoiChiDinh.getText().trim()
                : (benhNhanThanhVien != null ? safeText(benhNhanThanhVien.bacSiThanhVien) : "");
        String chanDoan = lblKhamBenhVatTuChanDoan != null && !lblKhamBenhVatTuChanDoan.getText().isBlank() ? lblKhamBenhVatTuChanDoan.getText().trim()
                : (benhNhanThanhVien != null ? safeText(benhNhanThanhVien.chanDoanThanhVien) : "");
        String daChiDinhTai = lblKhamBenhVatTuNgayChiDinh != null ? safeText(lblKhamBenhVatTuNgayChiDinh.getText()) : "";

        return new SupplySlipData(
                nhanPhieu,
                maBenhNhanThanhVien,
                tenBenhNhanThanhVien,
                namSinh,
                tuoi,
                gioiTinh,
                doiTuong,
                bhyt,
                diaChi,
                dept,
                phong,
                bacSi,
                chanDoan,
                daChiDinhTai,
                cacPhanTu);
    }

    // Xử lý ô nội dung chữ
    private String cellText(int row, int col) {
        Object v = moHinhBang != null ? moHinhBang.getValueAt(row, col) : null;
        return v == null ? "" : v.toString().trim();
    }

    // Thực thi in
    public void executePrint() {
        SupplySlipData phieuDuLieu = buildSupplySlipData();
        if (phieuDuLieu.items().isEmpty()) {
            if (isModalDialogAllowed()) {
                JOptionPane.showMessageDialog(this, "Chưa có vật tư nào để in phiếu.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            }
            return;
        }
        if (isModalDialogAllowed()) {
            Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
            new PhieuChiDinhVatTuYTeInHopThoai(chuSoHuu, phieuDuLieu).setVisible(true);
        }
    }

    // Thực thi hủy
    public void executeCancel() {
        if (lichSuBoBaoVe.isReadOnly()) return;
        if (cacDichVuThanhVien != null && cacDichVuThanhVien.cancelPrescription() != null) {
            if (hienTaiVatTuMaChiDinh <= 0) {
                if (isModalDialogAllowed()) {
                    JOptionPane.showMessageDialog(this,
                            "Chưa có phiếu vật tư hợp lệ để hủy.",
                            "Không thể hủy phiếu", JOptionPane.WARNING_MESSAGE);
                }
                return;
            }
            if (isModalDialogAllowed()) {
                int xacNhan = JOptionPane.showConfirmDialog(this,
                        "Bạn có chắc chắn muốn hủy phiếu vật tư " + maHienTaiPhieu + "?",
                        "Xác Nhận Hủy Gửi Phiếu", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (xacNhan != JOptionPane.YES_OPTION) return;
            }
            PhanQuyenNguCanh auth = KhamBenhPhienNguCanh.current();
            if (auth == null || !auth.isValid()) {
                if (isModalDialogAllowed()) {
                    JOptionPane.showMessageDialog(this,
                            "Phiên đăng nhập chưa có quyền bác sĩ để hủy phiếu vật tư.",
                            "Không thể hủy phiếu", JOptionPane.ERROR_MESSAGE);
                }
                return;
            }
            int huyMaBacSi = auth.idNhanVien() > 0 ? auth.idNhanVien() : hienTaiMaBacSi;
            int maChiDinhToHuy = hienTaiVatTuMaChiDinh;
            CancelDonThuocCommand cmd = new CancelDonThuocCommand(
                    maChiDinhToHuy,
                    huyMaBacSi,
                    "Hủy chỉ định vật tư theo yêu cầu của bác sĩ khám",
                    auth);
            SwingWorker<KetQua<CancelDonThuocBienNhan>, Void> tacVuNen = new SwingWorker<>() {
                // Chạy tác vụ tải dữ liệu ở luồng nền
                @Override
                protected KetQua<CancelDonThuocBienNhan> doInBackground() {
                    return cacDichVuThanhVien.cancelPrescription().handle(cmd);
                }

                // Cập nhật giao diện sau khi luồng nền hoàn tất
                @Override
                protected void done() {
                    try {
                        KetQua<CancelDonThuocBienNhan> res = get();
                        if (res != null && res.isSuccess()) {
                            daHuyThanhVien3 = true;
                            loadSuppliesForVisit(hienTaiMaLuotKham);
                            if (batVatTuDaDoiHamGoiLai != null) {
                                batVatTuDaDoiHamGoiLai.run();
                            }
                            if (isModalDialogAllowed()) {
                                JOptionPane.showMessageDialog(KhamBenhVatTuThe.this,
                                        "Đã hủy phiếu vật tư VT-" + maChiDinhToHuy + " thành công trên CSDL!",
                                        "Thông Báo", JOptionPane.INFORMATION_MESSAGE);
                            }
                        } else if (isModalDialogAllowed()) {
                            String err = res == null ? "Không nhận được kết quả hủy."
                                    : res.getError().map(e -> e.thongDiep()).orElse("Không thể hủy phiếu vật tư.");
                            JOptionPane.showMessageDialog(KhamBenhVatTuThe.this, err,
                                    "Không thể hủy phiếu", JOptionPane.ERROR_MESSAGE);
                        }
                    } catch (Exception ex) {
                        if (isModalDialogAllowed()) {
                            JOptionPane.showMessageDialog(KhamBenhVatTuThe.this,
                                    "Hủy phiếu vật tư thất bại: " + ex.getMessage(),
                                    "Lỗi", JOptionPane.ERROR_MESSAGE);
                        }
                    }
                }
            };
            tacVuNen.execute();
            return;
        }

        if (isModalDialogAllowed()) {
            int xacNhan = JOptionPane.showConfirmDialog(this,
                    "Bạn có chắc chắn muốn hủy phiếu chỉ định vật tư " + maHienTaiPhieu + "?",
                    "Xác Nhận Hủy Gửi Phiếu", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (xacNhan != JOptionPane.YES_OPTION) return;
        }

        this.daHuyThanhVien3 = true;
        if (lblKhamBenhVatTuTrangThai != null) {
            lblKhamBenhVatTuTrangThai.setText("ĐÃ HỦY PHIẾU [" + maHienTaiPhieu + "]");
        }
        if (moHinhBang != null) {
            for (int i = 0; i < moHinhBang.getRowCount(); i++) {
                Object tenDoiTuong = moHinhBang.getValueAt(i, 2);
                if (tenDoiTuong != null && !tenDoiTuong.toString().trim().isEmpty()) {
                    String str = tenDoiTuong.toString().trim();
                    if (!str.contains("[Đã hủy]")) {
                        moHinhBang.setValueAt(str + " [Đã hủy]", i, 2);
                    }
                }
            }
        }
        if (isModalDialogAllowed()) {
            JOptionPane.showMessageDialog(this, "Đã hủy phiếu vật tư thành công!", "Thông Báo", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // Dựng phiếu selector khung
    private JPanel buildTicketSelectorPanel() {
        JPanel pnlKhamBenhVatTuNoiDung = new JPanel(new BorderLayout());
        pnlKhamBenhVatTuNoiDung.setPreferredSize(new Dimension(215, 500));
        pnlKhamBenhVatTuNoiDung.setBackground(Color.WHITE);
        pnlKhamBenhVatTuNoiDung.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(205, 214, 226)));

        JPanel pnlKhamBenhVatTuTimKiem = new JPanel(new BorderLayout(4, 0));
        pnlKhamBenhVatTuTimKiem.setBackground(new Color(255, 255, 208));
        pnlKhamBenhVatTuTimKiem.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 212, 195)),
                new EmptyBorder(2, 6, 2, 6)
        ));
        pnlKhamBenhVatTuTimKiem.setPreferredSize(new Dimension(215, 24));

        JLabel lblKhamBenhVatTuDanhSachPhieuVatTu = new JLabel("Danh sách phiếu vật tư");
        lblKhamBenhVatTuDanhSachPhieuVatTu.setFont(UngDungPhongChu.NHO);
        lblKhamBenhVatTuDanhSachPhieuVatTu.setForeground(new Color(40, 40, 40));
        pnlKhamBenhVatTuTimKiem.add(lblKhamBenhVatTuDanhSachPhieuVatTu, BorderLayout.WEST);
        pnlKhamBenhVatTuNoiDung.add(pnlKhamBenhVatTuTimKiem, BorderLayout.NORTH);

        pnlKhamBenhVatTuPhieuDanhSach = new JPanel();
        pnlKhamBenhVatTuPhieuDanhSach.setLayout(new BoxLayout(pnlKhamBenhVatTuPhieuDanhSach, BoxLayout.Y_AXIS));
        pnlKhamBenhVatTuPhieuDanhSach.setBackground(Color.WHITE);
        pnlKhamBenhVatTuNoiDung.add(new JScrollPane(pnlKhamBenhVatTuPhieuDanhSach), BorderLayout.CENTER);
        return pnlKhamBenhVatTuNoiDung;
    }

    // Tạo phiếu thẻ
    private JPanel createTicketCard(DonThuocDTO rx, String ticketCode, String subtitle, boolean isSelected) {
        JPanel pnlKhamBenhVatTuThe2 = new JPanel(new BorderLayout(4, 2));
        pnlKhamBenhVatTuThe2.setMaximumSize(new Dimension(215, 46));
        pnlKhamBenhVatTuThe2.setPreferredSize(new Dimension(215, 46));
        pnlKhamBenhVatTuThe2.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(215, 222, 232)),
                new EmptyBorder(4, 8, 4, 8)
        ));
        pnlKhamBenhVatTuThe2.setCursor(new Cursor(Cursor.HAND_CURSOR));
        styleTicketCard(pnlKhamBenhVatTuThe2, isSelected);

        JLabel lblKhamBenhVatTuL1 = new JLabel(ticketCode);
        lblKhamBenhVatTuL1.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhVatTuL1.setForeground(isSelected ? Color.WHITE : new Color(30, 30, 30));

        JLabel lblKhamBenhVatTuL2 = new JLabel(subtitle);
        lblKhamBenhVatTuL2.setFont(UngDungPhongChu.CHU_RAT_NHO);
        lblKhamBenhVatTuL2.setForeground(isSelected ? new Color(220, 235, 255) : new Color(110, 110, 110));

        pnlKhamBenhVatTuThe2.add(lblKhamBenhVatTuL1, BorderLayout.NORTH);
        pnlKhamBenhVatTuThe2.add(lblKhamBenhVatTuL2, BorderLayout.SOUTH);

        MouseAdapter nhapChuotBoChuyenDoi = new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    if (pnlKhamBenhVatTuDaChonPhieuThe != null) {
                        styleTicketCard(pnlKhamBenhVatTuDaChonPhieuThe, false);
                    }
                    pnlKhamBenhVatTuDaChonPhieuThe = pnlKhamBenhVatTuThe2;
                    styleTicketCard(pnlKhamBenhVatTuThe2, true);
                    displaySupplyOrderDetail(rx);
                }
            }
        };
        pnlKhamBenhVatTuThe2.addMouseListener(nhapChuotBoChuyenDoi);
        lblKhamBenhVatTuL1.addMouseListener(nhapChuotBoChuyenDoi);
        lblKhamBenhVatTuL2.addMouseListener(nhapChuotBoChuyenDoi);
        return pnlKhamBenhVatTuThe2;
    }

    // Định kiểu giao diện phiếu thẻ
    private void styleTicketCard(JPanel pnlKhamBenhVatTuCard, boolean selected) {
        pnlKhamBenhVatTuCard.setBackground(selected ? DA_CHON_THE_MAU_NEN : Color.WHITE);
        for (Component comp : pnlKhamBenhVatTuCard.getComponents()) {
            if (comp instanceof JLabel lblKhamBenhVatTuThongTin3) {
                if (lblKhamBenhVatTuThongTin3.getFont().isBold()) {
                    lblKhamBenhVatTuThongTin3.setForeground(selected ? Color.WHITE : new Color(30, 30, 30));
                } else {
                    lblKhamBenhVatTuThongTin3.setForeground(selected ? new Color(220, 235, 255) : new Color(110, 110, 110));
                }
            }
        }
    }

    // Lấy đang chọn phiếu thẻ
    public JPanel getSelectedTicketCard() {
        return pnlKhamBenhVatTuDaChonPhieuThe;
    }

    // Dựng phiếu chi tiết khung
    private JPanel buildTicketDetailPanel() {
        JPanel pnlKhamBenhVatTuNoiDung2 = new JPanel(new BorderLayout());
        pnlKhamBenhVatTuNoiDung2.setBackground(Color.WHITE);

        JPanel pnlKhamBenhVatTuTieuDeBieuMau = buildTicketHeaderForm();
        pnlKhamBenhVatTuNoiDung2.add(pnlKhamBenhVatTuTieuDeBieuMau, BorderLayout.NORTH);

        String[] cols = {"STT", "Mã Vật Tư", "Tên Vật Tư", "Đơn Vị", "Số Lượng"};
        moHinhBang = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        padEmptyRows(18);

        tblKhamBenhVatTuVatTu = new JTable(moHinhBang);
        tblKhamBenhVatTuVatTu.setRowHeight(21);
        tblKhamBenhVatTuVatTu.setFont(UngDungPhongChu.THAN);
        tblKhamBenhVatTuVatTu.setShowGrid(true);
        tblKhamBenhVatTuVatTu.setGridColor(new Color(230, 235, 242));
        tblKhamBenhVatTuVatTu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblKhamBenhVatTuVatTu.setBackground(Color.WHITE);

        JTableHeader thdKhamBenhVatTuTh = tblKhamBenhVatTuVatTu.getTableHeader();
        thdKhamBenhVatTuTh.setFont(UngDungPhongChu.NHO_DAM);
        thdKhamBenhVatTuTh.setPreferredSize(new Dimension(800, 24));
        thdKhamBenhVatTuTh.setBackground(new Color(242, 246, 252));
        thdKhamBenhVatTuTh.setForeground(new Color(25, 30, 40));
        thdKhamBenhVatTuTh.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 214, 226)));

        DefaultTableCellRenderer rdrKhamBenhVatTuGiuaVe = new DefaultTableCellRenderer();
        rdrKhamBenhVatTuGiuaVe.setHorizontalAlignment(SwingConstants.CENTER);

        tblKhamBenhVatTuVatTu.getColumnModel().getColumn(0).setPreferredWidth(45);
        tblKhamBenhVatTuVatTu.getColumnModel().getColumn(0).setMaxWidth(50);
        tblKhamBenhVatTuVatTu.getColumnModel().getColumn(0).setCellRenderer(rdrKhamBenhVatTuGiuaVe);

        tblKhamBenhVatTuVatTu.getColumnModel().getColumn(1).setPreferredWidth(95);
        tblKhamBenhVatTuVatTu.getColumnModel().getColumn(1).setMaxWidth(110);

        tblKhamBenhVatTuVatTu.getColumnModel().getColumn(2).setPreferredWidth(340);

        tblKhamBenhVatTuVatTu.getColumnModel().getColumn(3).setPreferredWidth(65);
        tblKhamBenhVatTuVatTu.getColumnModel().getColumn(3).setMaxWidth(75);
        tblKhamBenhVatTuVatTu.getColumnModel().getColumn(3).setCellRenderer(rdrKhamBenhVatTuGiuaVe);

        tblKhamBenhVatTuVatTu.getColumnModel().getColumn(4).setPreferredWidth(65);
        tblKhamBenhVatTuVatTu.getColumnModel().getColumn(4).setMaxWidth(75);
        tblKhamBenhVatTuVatTu.getColumnModel().getColumn(4).setCellRenderer(rdrKhamBenhVatTuGiuaVe);

        JScrollPane scrKhamBenhVatTuCuon = new JScrollPane(tblKhamBenhVatTuVatTu);
        scrKhamBenhVatTuCuon.setBorder(BorderFactory.createEmptyBorder());
        scrKhamBenhVatTuCuon.getViewport().setBackground(Color.WHITE);
        pnlKhamBenhVatTuNoiDung2.add(scrKhamBenhVatTuCuon, BorderLayout.CENTER);

        JPanel pnlKhamBenhVatTuChanTrangHanhDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 6));
        pnlKhamBenhVatTuChanTrangHanhDong.setBackground(new Color(248, 250, 253));
        pnlKhamBenhVatTuChanTrangHanhDong.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(210, 218, 228)));
        pnlKhamBenhVatTuChanTrangHanhDong.setPreferredSize(new Dimension(800, 38));

        btnKhamBenhVatTuIn = new JButton(" In Phiếu (F3)", new PrinterIcon());
        btnKhamBenhVatTuIn.setFont(UngDungPhongChu.THAN_DAM);
        btnKhamBenhVatTuIn.setForeground(new Color(25, 25, 25));
        btnKhamBenhVatTuIn.setBackground(Color.WHITE);
        btnKhamBenhVatTuIn.setFocusPainted(false);
        btnKhamBenhVatTuIn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhVatTuIn.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 208), 1),
                new EmptyBorder(3, 10, 3, 10)
        ));
        btnKhamBenhVatTuIn.addActionListener(e -> executePrint());

        btnKhamBenhVatTuHuy = new JButton(" Hủy Gửi Phiếu", new RedCrossIcon());
        btnKhamBenhVatTuHuy.setFont(UngDungPhongChu.THAN_DAM);
        btnKhamBenhVatTuHuy.setForeground(new Color(185, 20, 20));
        btnKhamBenhVatTuHuy.setBackground(Color.WHITE);
        btnKhamBenhVatTuHuy.setFocusPainted(false);
        btnKhamBenhVatTuHuy.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhVatTuHuy.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 208), 1),
                new EmptyBorder(3, 10, 3, 10)
        ));
        lichSuBoBaoVe.protect(btnKhamBenhVatTuHuy);
        btnKhamBenhVatTuHuy.addActionListener(e -> executeCancel());

        pnlKhamBenhVatTuChanTrangHanhDong.add(btnKhamBenhVatTuIn);
        pnlKhamBenhVatTuChanTrangHanhDong.add(btnKhamBenhVatTuHuy);

        pnlKhamBenhVatTuNoiDung2.add(pnlKhamBenhVatTuChanTrangHanhDong, BorderLayout.SOUTH);
        return pnlKhamBenhVatTuNoiDung2;
    }

    // Dựng phiếu phần đầu biểu mẫu
    private JPanel buildTicketHeaderForm() {
        JPanel pnlKhamBenhVatTuBieuMau = new JPanel(new GridBagLayout());
        pnlKhamBenhVatTuBieuMau.setBackground(Color.WHITE);
        pnlKhamBenhVatTuBieuMau.setBorder(new EmptyBorder(6, 8, 8, 8));

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(2, 4, 2, 4);

        int r = 0;

        lblKhamBenhVatTuLoaiPhieu = createUnderlineValue("Phiếu chỉ định vật tư");
        lblKhamBenhVatTuNgayYLenh = createUnderlineValue("");
        lblKhamBenhVatTuNgayChiDinh = createUnderlineValue("");
        addHeaderRow(pnlKhamBenhVatTuBieuMau, c, r++,
                "Loại phiếu:", lblKhamBenhVatTuLoaiPhieu, 1,
                "Ngày y lệnh:", lblKhamBenhVatTuNgayYLenh, 1,
                "Ngày chỉ định:", lblKhamBenhVatTuNgayChiDinh, 1);

        lblKhamBenhVatTuMaPhieu = createUnderlineValue("");
        lblKhamBenhVatTuNoiChiDinh = createUnderlineValue("");
        addHeaderRow(pnlKhamBenhVatTuBieuMau, c, r++,
                "Mã phiếu:", lblKhamBenhVatTuMaPhieu, 1,
                "Nơi chỉ định:", lblKhamBenhVatTuNoiChiDinh, 3,
                null, null, 0);

        lblKhamBenhVatTuNguoiChiDinh = createUnderlineValue("");
        lblKhamBenhVatTuTrangThai = createUnderlineValue("Chưa có phiếu vật tư");
        addHeaderRow(pnlKhamBenhVatTuBieuMau, c, r++,
                "Người chỉ định :", lblKhamBenhVatTuNguoiChiDinh, 1,
                "Trạng thái:", lblKhamBenhVatTuTrangThai, 3,
                null, null, 0);

        lblKhamBenhVatTuKhoa = createUnderlineValue("");
        lblKhamBenhVatTuChanDoan = createUnderlineValue("");
        addHeaderRow(pnlKhamBenhVatTuBieuMau, c, r,
                "Khoa:", lblKhamBenhVatTuKhoa, 1,
                "Chẩn đoán:", lblKhamBenhVatTuChanDoan, 3,
                null, null, 0);

        return pnlKhamBenhVatTuBieuMau;
    }

    // Thêm phần đầu dòng
    private void addHeaderRow(JPanel pnlKhamBenhVatTuKhung, GridBagConstraints c, int row,
                              String l1, JComponent cmpKhamBenhVatTuV1, int span1,
                              String l2, JComponent cmpKhamBenhVatTuV2, int span2,
                              String l3, JComponent cmpKhamBenhVatTuV3, int span3) {
        c.gridy = row;
        int col = 0;

        String[] cacNhan = {l1, l2, l3};
        JComponent[] vals = {cmpKhamBenhVatTuV1, cmpKhamBenhVatTuV2, cmpKhamBenhVatTuV3};
        int[] cacDoan = {span1, span2, span3};

        for (int i = 0; i < 3; i++) {
            if (cacNhan[i] == null || vals[i] == null) continue;

            c.gridx = col++;
            c.gridwidth = 1;
            c.weightx = 0;
            JLabel lblKhamBenhVatTuThongTin = new JLabel(cacNhan[i]);
            lblKhamBenhVatTuThongTin.setFont(UngDungPhongChu.NHO);
            lblKhamBenhVatTuThongTin.setForeground(new Color(30, 30, 30));
            pnlKhamBenhVatTuKhung.add(lblKhamBenhVatTuThongTin, c);

            c.gridx = col;
            c.gridwidth = cacDoan[i];
            c.weightx = cacDoan[i] >= 3 ? 0.6 : 0.3;
            pnlKhamBenhVatTuKhung.add(vals[i], c);
            col += cacDoan[i];
        }
    }

    // Tạo underline giá trị
    private JLabel createUnderlineValue(String text) {
        JLabel lblKhamBenhVatTuThongTin2 = new JLabel(text);
        lblKhamBenhVatTuThongTin2.setFont(UngDungPhongChu.NHO);
        lblKhamBenhVatTuThongTin2.setForeground(new Color(18, 45, 130));
        lblKhamBenhVatTuThongTin2.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(185, 195, 210)));
        return lblKhamBenhVatTuThongTin2;
    }

    // Lấy giá trị an toàn nội dung chữ
    private static String safeText(String val) {
        return val == null ? "" : val;
    }

    // Lấy nút in
    public JButton getBtnPrint() { return btnKhamBenhVatTuIn; }
    // Lấy nút hủy
    public JButton getBtnCancel() { return btnKhamBenhVatTuHuy; }
    // Lấy vật tư y tế bảng
    public JTable getSuppliesTable() { return tblKhamBenhVatTuVatTu; }
    // Lấy bảng mô hình dữ liệu
    public DefaultTableModel getTableModel() { return moHinhBang; }
    // Lấy lbl trang thai
    public JLabel getLblTrangThai() { return lblKhamBenhVatTuTrangThai; }
    // Lấy lbl ma phieu
    public JLabel getLblMaPhieu() { return lblKhamBenhVatTuMaPhieu; }
    // Lấy lbl chan doan
    public JLabel getLblChanDoan() { return lblKhamBenhVatTuChanDoan; }
    // Lấy bệnh nhân
    public AdminPatientItem getPatient() { return benhNhanThanhVien; }
    // Kiểm tra xem có phải đã hủy
    public boolean isCancelled() { return daHuyThanhVien3; }
    // Lấy hiện tại phiếu mã
    public String getCurrentTicketCode() { return maHienTaiPhieu; }

    private static class PrinterIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 16; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(60, 60, 60));
            g2.fillRect(x + 3, y + 1, 10, 4);
            g2.fillRoundRect(x + 1, y + 4, 14, 7, 2, 2);
            g2.setColor(new Color(230, 230, 230));
            g2.fillRect(x + 3, y + 8, 10, 5);
            g2.setColor(new Color(100, 100, 100));
            g2.drawRect(x + 3, y + 8, 10, 5);
            g2.dispose();
        }
    }

    private static class RedCrossIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 14; }
        @Override public int getIconHeight() { return 14; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(205, 30, 30));
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 2, y + 2, x + 12, y + 12);
            g2.drawLine(x + 12, y + 2, x + 2, y + 12);
            g2.dispose();
        }
    }

    public static class CheckmarkMiniIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 14; }
        @Override public int getIconHeight() { return 14; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(30, 35, 45));
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 2, y + 7, x + 5, y + 10);
            g2.drawLine(x + 5, y + 10, x + 11, y + 3);
            g2.dispose();
        }
    }
}

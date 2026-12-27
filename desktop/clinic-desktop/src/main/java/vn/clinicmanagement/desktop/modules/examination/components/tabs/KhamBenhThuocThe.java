package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.PrescriptionItem;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.PrescriptionData;

import vn.clinicmanagement.desktop.modules.print.khambenh.donthuoc.DonThuocInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.donthuoc.DonThuocXemTruocKhung;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.prescription.cancel.CancelDonThuocCommand;
import vn.clinicmanagement.application.prescription.cancel.CancelDonThuocBienNhan;
import vn.clinicmanagement.application.prescription.get.GetDonThuocTheoLuotKhamQuery;
import vn.clinicmanagement.application.prescription.DonThuocDTO;
import vn.clinicmanagement.application.prescription.DonThuocMatHangDTO;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.domain.common.enums.TrangThaiDonThuoc;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntConsumer;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Tab "Thuốc(1)" trong phân hệ Khám Bệnh.
 * Hiển thị chi tiết đơn thuốc chỉ định sau khi nhấn "Lưu + Đóng" từ màn hình kê đơn.
 * Khớp 100% giao diện trong ảnh chụp mẫu thực tế:
 * - Cột phải: Khung tìm kiếm màu vàng nhạt + Thẻ phiếu TH220809.1 (màu xanh dương đậm)
 * - Khung chính:
 *   + Tiêu đề phiếu: Loại phiếu, Mã phiếu, Người chỉ định, Khoa, Ngày y lệnh, Ngày chỉ định, Nơi chỉ định, Trạng thái (Chờ xuất/nhập), Chẩn đoán (H20-Viêm màng bồ đào)
 *   + Bảng thuốc chi tiết: STT, Tên Thuốc, Mã Thuốc, Đơn Vị, Kê, Liều, Đường Dùng, Hướng Dẫn Sử Dụng (dòng 1: Attapulgite... | X191.DK36 | Gói | Liều: 10 | Uống | uống ngày 1 lần)
 *   + Cụm nút chân trang: [🖨 Phiếu Truyền HC (F2)], [🖨 Đơn Thuốc (F3)] và [❌ Hủy Gửi Đơn Thuốc]
 */
public class KhamBenhThuocThe extends JPanel {
    private final LichSuThaoTacBaoVe lichSuBoBaoVe = new LichSuThaoTacBaoVe();

    public void setHistoryReadOnly(boolean value) { lichSuBoBaoVe.setReadOnly(value); }


    private static final DateTimeFormatter NGAY_GIO_DINH_DANG = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final KhamBenhCompositionRoot.Services cacDichVuThanhVien;
    private final AtomicLong taiTrinhTu = new AtomicLong();
    private final List<DonThuocDTO> daTaiCacDonThuoc = new ArrayList<>();
    private AdminPatientItem benhNhanNguCanh;
    private DonThuocDTO daChonDonThuoc;
    private IntConsumer batDonThuocSoLuongDaDoi;
    private Runnable batCacDonThuocDaDoiHamGoiLai;

    private int hienTaiMaLuotKham = 0;
    private int hienTaiMaBacSi = 0;
    private int maHienTaiDonThuoc = 0;

    private JTable tblKhamBenhThuocDonThuoc;
    private DefaultTableModel moHinhBang;
    private JPanel pnlKhamBenhThuocPhieuDanhSach;
    private JLabel lblKhamBenhThuocNgayYLenh;
    private JLabel lblKhamBenhThuocNgayChiDinh;
    private JLabel lblKhamBenhThuocMaPhieu;
    private JLabel lblKhamBenhThuocTrangThai;
    private JLabel lblKhamBenhThuocKhoa;
    private JLabel lblKhamBenhThuocNguoiChiDinh;
    private JLabel lblKhamBenhThuocNoiChiDinh;
    private JLabel lblKhamBenhThuocChanDoan;
    private JPanel pnlKhamBenhThuocDaChonPhieuThe;

    public KhamBenhThuocThe() {
        this(resolveDefaultServices());
    }

    public KhamBenhThuocThe(KhamBenhCompositionRoot.Services services) {
        this.cacDichVuThanhVien = services != null ? services : resolveDefaultServices();
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        // 1. CỘT PHẢI: KHUNG CHỌN PHIẾU THUỐC (TÌM KIẾM + DANH SÁCH THẺ PHIẾU THUỐC)
        add(buildTicketSelectorPanel(), BorderLayout.EAST);

        // 2. KHUNG TRUNG TÂM: CHI TIẾT ĐƠN THUỐC (THÔNG TIN HÀNH CHÍNH + BẢNG THUỐC + CỤM NÚT IN)
        add(buildTicketDetailPanel(), BorderLayout.CENTER);
    }

    // Xác định mặc định các dịch vụ
    private static KhamBenhCompositionRoot.Services resolveDefaultServices() {
        try {
            return KhamBenhCompositionRoot.createDefault();
        } catch (Exception ex) {
            return null;
        }
    }

    // Gán khi đơn thuốc số lượng thay đổi
    public void setOnPrescriptionCountChanged(IntConsumer listener) {
        this.batDonThuocSoLuongDaDoi = listener;
    }

    // Gán khi danh sách đơn thuốc thay đổi hàm gọi lại
    public void setOnPrescriptionsChangedCallback(Runnable callback) {
        this.batCacDonThuocDaDoiHamGoiLai = callback;
    }

    // Gán bệnh nhân ngữ cảnh
    public void setPatientContext(AdminPatientItem patient) {
        this.benhNhanNguCanh = patient;
        if (lblKhamBenhThuocNguoiChiDinh != null) {
            lblKhamBenhThuocNguoiChiDinh.setText(patient != null && patient.bacSiThanhVien != null ? patient.bacSiThanhVien : "");
        }
        if (lblKhamBenhThuocNoiChiDinh != null) {
            lblKhamBenhThuocNoiChiDinh.setText(patient != null && patient.phongKhamTenPhong != null && !patient.phongKhamTenPhong.isBlank()
                    ? patient.phongKhamTenPhong : (patient != null ? patient.tenKhoaThanhVien : ""));
        }
        if (lblKhamBenhThuocKhoa != null) {
            lblKhamBenhThuocKhoa.setText(patient != null && patient.tenKhoaThanhVien != null ? patient.tenKhoaThanhVien : "");
        }
        if (lblKhamBenhThuocChanDoan != null) {
            lblKhamBenhThuocChanDoan.setText(patient != null && patient.chanDoanThanhVien != null ? patient.chanDoanThanhVien : "");
        }
    }

    // Gán lượt khám ngữ cảnh
    public void setVisitContext(int visitId, int doctorId) {
        this.hienTaiMaLuotKham = visitId;
        this.hienTaiMaBacSi = doctorId;
        loadKhamBenhThuocTheoLuotKham(visitId);
    }

    // Tải danh sách đơn thuốc cho lượt khám
    public void loadKhamBenhThuocTheoLuotKham(int visitId) {
        long seq = taiTrinhTu.incrementAndGet();
        applyLoadedPrescriptions(List.of());
        if (cacDichVuThanhVien == null || cacDichVuThanhVien.getPrescriptionByVisit() == null || visitId <= 0) {
            applyLoadedPrescriptions(List.of());
            return;
        }
        PhanQuyenNguCanh auth = KhamBenhPhienNguCanh.current();
        if (auth == null) {
            applyLoadedPrescriptions(List.of());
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
                if (seq != taiTrinhTu.get() || visitId != hienTaiMaLuotKham) {
                    return;
                }
                try {
                    KetQua<List<DonThuocDTO>> res = get();
                    if (res != null && res.isSuccess()) {
                        applyLoadedPrescriptions(res.getValue().orElse(List.of()));
                    } else {
                        applyLoadedPrescriptions(List.of());
                    }
                } catch (Exception ignored) {
                    applyLoadedPrescriptions(List.of());
                }
            }
        };
        tacVuNen.execute();
    }

    /** Đổ danh sách đơn thuốc thật lên bảng và cột thẻ bên phải (hỗ trợ cả unit test). */
    public void applyLoadedPrescriptions(List<DonThuocDTO> rawList) {
        daTaiCacDonThuoc.clear();
        if (rawList != null) {
            for (DonThuocDTO rx : rawList) {
                if (rx != null && rx.trangThai() != TrangThaiDonThuoc.HUY && !rx.isSupplyOrder()) {
                    daTaiCacDonThuoc.add(rx);
                }
            }
        }
        int tongPhanTu = 0;
        for (DonThuocDTO rx : daTaiCacDonThuoc) {
            if (rx.cacMatHang() != null) {
                tongPhanTu += rx.cacMatHang().size();
            }
        }
        if (batDonThuocSoLuongDaDoi != null) {
            batDonThuocSoLuongDaDoi.accept(tongPhanTu);
        }

        if (pnlKhamBenhThuocPhieuDanhSach != null) {
            pnlKhamBenhThuocPhieuDanhSach.removeAll();
            pnlKhamBenhThuocDaChonPhieuThe = null;
        }
        if (daTaiCacDonThuoc.isEmpty()) {
            renderEmptyPrescriptionState();
            return;
        }

        String loaiDangKy = benhNhanNguCanh != null && benhNhanNguCanh.loaiDangKyThanhVien != null && !benhNhanNguCanh.loaiDangKyThanhVien.isBlank()
                ? benhNhanNguCanh.loaiDangKyThanhVien : "Khám bệnh";
        boolean dauTien = true;
        for (DonThuocDTO rx : daTaiCacDonThuoc) {
            JPanel pnlKhamBenhThuocThe2 = createTicketCard(rx, loaiDangKy, dauTien);
            if (dauTien) {
                pnlKhamBenhThuocDaChonPhieuThe = pnlKhamBenhThuocThe2;
                dauTien = false;
            }
            if (pnlKhamBenhThuocPhieuDanhSach != null) {
                pnlKhamBenhThuocPhieuDanhSach.add(pnlKhamBenhThuocThe2);
            }
        }
        if (pnlKhamBenhThuocPhieuDanhSach != null) {
            pnlKhamBenhThuocPhieuDanhSach.revalidate();
            pnlKhamBenhThuocPhieuDanhSach.repaint();
        }
        displayPrescriptionDetail(daTaiCacDonThuoc.get(0));
    }

    // Hiển thị trống đơn thuốc trạng thái
    private void renderEmptyPrescriptionState() {
        daChonDonThuoc = null;
        maHienTaiDonThuoc = 0;
        if (lblKhamBenhThuocMaPhieu != null) lblKhamBenhThuocMaPhieu.setText("");
        if (lblKhamBenhThuocNgayYLenh != null) lblKhamBenhThuocNgayYLenh.setText("");
        if (lblKhamBenhThuocNgayChiDinh != null) lblKhamBenhThuocNgayChiDinh.setText("");
        if (lblKhamBenhThuocTrangThai != null) lblKhamBenhThuocTrangThai.setText("Chưa có đơn thuốc");
        if (pnlKhamBenhThuocPhieuDanhSach != null) {
            pnlKhamBenhThuocPhieuDanhSach.revalidate();
            pnlKhamBenhThuocPhieuDanhSach.repaint();
        }
        if (moHinhBang != null) {
            moHinhBang.setRowCount(0);
            moHinhBang.addRow(new Object[]{"", "Chưa có đơn thuốc được kê cho lượt khám này", "", "", "", "", "", ""});
            padEmptyRows(15);
        }
    }

    // Hiển thị đơn thuốc chi tiết
    private void displayPrescriptionDetail(DonThuocDTO rx) {
        if (rx == null) {
            renderEmptyPrescriptionState();
            return;
        }
        this.daChonDonThuoc = rx;
        this.maHienTaiDonThuoc = rx.id();

        String thoiGianChuoi = rx.ngayKe() != null ? rx.ngayKe().format(NGAY_GIO_DINH_DANG) : "";
        if (lblKhamBenhThuocMaPhieu != null) lblKhamBenhThuocMaPhieu.setText("DT-" + rx.id());
        if (lblKhamBenhThuocNgayYLenh != null) lblKhamBenhThuocNgayYLenh.setText(thoiGianChuoi);
        if (lblKhamBenhThuocNgayChiDinh != null) lblKhamBenhThuocNgayChiDinh.setText(thoiGianChuoi);
        if (lblKhamBenhThuocTrangThai != null) lblKhamBenhThuocTrangThai.setText(formatPrescriptionStatus(rx.trangThai()));

        if (moHinhBang != null) {
            moHinhBang.setRowCount(0);
            int stt = 1;
            if (rx.cacMatHang() != null) {
                for (DonThuocMatHangDTO phanTu : rx.cacMatHang()) {
                    moHinhBang.addRow(new Object[]{
                            String.valueOf(stt++),
                            phanTu.tenMatHang(),
                            phanTu.maMatHang(),
                            phanTu.donViTinh(),
                            phanTu.soLuongKe() != null ? phanTu.soLuongKe().stripTrailingZeros().toPlainString() : "1",
                            phanTu.lieuDung(),
                            phanTu.duongDung(),
                            phanTu.huongDan()
                    });
                }
            }
            padEmptyRows(15);
        }
    }

    // Xử lý pad trống các dòng
    private void padEmptyRows(int minRows) {
        int remaining = Math.max(0, minRows - moHinhBang.getRowCount());
        for (int i = 0; i < remaining; i++) {
            moHinhBang.addRow(new Object[]{"", "", "", "", "", "", "", ""});
        }
    }

    // Định dạng đơn thuốc trạng thái
    private static String formatPrescriptionStatus(TrangThaiDonThuoc status) {
        if (status == null) return "Lưu tạm";
        return switch (status) {
            case TAM -> "Chờ duyệt / xuất thuốc";
            case DA_DUYET -> "Đã duyệt - Chờ xuất kho";
            case DA_XUAT_HET -> "Đã cấp phát";
            case HUY -> "Đã hủy";
        };
    }

    // Tạo phiếu thẻ
    private JPanel createTicketCard(DonThuocDTO rx, String regType, boolean active) {
        String vanBanNgay = rx.ngayKe() != null ? rx.ngayKe().format(NGAY_DINH_DANG) : "";
        String vanBanThoiGian = rx.ngayKe() != null ? rx.ngayKe().format(NGAY_GIO_DINH_DANG) : "";

        JPanel pnlKhamBenhThuocThe = new JPanel(new GridLayout(2, 1, 0, 2));
        pnlKhamBenhThuocThe.setBackground(active ? new Color(0, 120, 215) : new Color(242, 246, 252));
        pnlKhamBenhThuocThe.setBorder(new EmptyBorder(4, 8, 4, 6));
        pnlKhamBenhThuocThe.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        pnlKhamBenhThuocThe.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JLabel lblKhamBenhThuocL1 = new JLabel("DT-" + rx.id() + (vanBanNgay.isEmpty() ? "" : " - " + vanBanNgay));
        lblKhamBenhThuocL1.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhThuocL1.setForeground(active ? Color.WHITE : new Color(25, 35, 50));

        JLabel lblKhamBenhThuocL2 = new JLabel("[" + regType + "]" + (vanBanThoiGian.isEmpty() ? "" : " lúc " + vanBanThoiGian));
        lblKhamBenhThuocL2.setFont(UngDungPhongChu.NHO);
        lblKhamBenhThuocL2.setForeground(active ? new Color(235, 245, 255) : new Color(80, 90, 105));

        pnlKhamBenhThuocThe.add(lblKhamBenhThuocL1);
        pnlKhamBenhThuocThe.add(lblKhamBenhThuocL2);

        MouseAdapter boXuLyNhapChuot = new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    pnlKhamBenhThuocDaChonPhieuThe = pnlKhamBenhThuocThe;
                    displayPrescriptionDetail(rx);
                }
            }
        };
        pnlKhamBenhThuocThe.addMouseListener(boXuLyNhapChuot);
        lblKhamBenhThuocL1.addMouseListener(boXuLyNhapChuot);
        lblKhamBenhThuocL2.addMouseListener(boXuLyNhapChuot);
        return pnlKhamBenhThuocThe;
    }

    // Dựng phiếu selector khung
    private JPanel buildTicketSelectorPanel() {
        JPanel pnlKhamBenhThuocNoiDung = new JPanel(new BorderLayout());
        pnlKhamBenhThuocNoiDung.setPreferredSize(new Dimension(210, 500));
        pnlKhamBenhThuocNoiDung.setBackground(Color.WHITE);
        pnlKhamBenhThuocNoiDung.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(205, 214, 226)));

        // Hàng tìm kiếm màu vàng nhạt trên cùng
        JPanel pnlKhamBenhThuocTimKiem = new JPanel(new BorderLayout(4, 0));
        pnlKhamBenhThuocTimKiem.setBackground(new Color(255, 255, 208));
        pnlKhamBenhThuocTimKiem.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 212, 195)),
                new EmptyBorder(2, 6, 2, 6)
        ));
        pnlKhamBenhThuocTimKiem.setPreferredSize(new Dimension(210, 24));

        JLabel lblKhamBenhThuocTimKiem = new JLabel("Tìm kiếm");
        lblKhamBenhThuocTimKiem.setFont(UngDungPhongChu.NHO);
        lblKhamBenhThuocTimKiem.setForeground(new Color(40, 40, 40));

        JLabel lblKhamBenhThuocTimKiemBieuTuong = new JLabel("🔍");
        lblKhamBenhThuocTimKiemBieuTuong.setFont(new Font("Segoe UI", Font.PLAIN, 11));

        pnlKhamBenhThuocTimKiem.add(lblKhamBenhThuocTimKiem, BorderLayout.WEST);
        pnlKhamBenhThuocTimKiem.add(lblKhamBenhThuocTimKiemBieuTuong, BorderLayout.EAST);
        pnlKhamBenhThuocNoiDung.add(pnlKhamBenhThuocTimKiem, BorderLayout.NORTH);

        // Danh sách thẻ phiếu
        pnlKhamBenhThuocPhieuDanhSach = new JPanel();
        pnlKhamBenhThuocPhieuDanhSach.setLayout(new BoxLayout(pnlKhamBenhThuocPhieuDanhSach, BoxLayout.Y_AXIS));
        pnlKhamBenhThuocPhieuDanhSach.setBackground(Color.WHITE);

        pnlKhamBenhThuocNoiDung.add(pnlKhamBenhThuocPhieuDanhSach, BorderLayout.CENTER);

        return pnlKhamBenhThuocNoiDung;
    }

    // Tạo chỉ định ngày ngữ cảnh menu
    private JPopupMenu createOrderDateContextMenu(String ticketCode, JLabel lblKhamBenhThuocSubtitle) {
        JPopupMenu pumKhamBenhThuocTrinhDon = new JPopupMenu();
        pumKhamBenhThuocTrinhDon.setBackground(Color.WHITE);
        pumKhamBenhThuocTrinhDon.setBorder(BorderFactory.createLineBorder(new Color(130, 145, 165), 1));

        JMenuItem mniKhamBenhThuocChuyenNgayLenh = new JMenuItem("Chuyển Ngày Y Lệnh", new CheckmarkMiniIcon());
        mniKhamBenhThuocChuyenNgayLenh.setFont(UngDungPhongChu.NHO);
        mniKhamBenhThuocChuyenNgayLenh.setForeground(new Color(25, 30, 40));
        mniKhamBenhThuocChuyenNgayLenh.setBackground(Color.WHITE);
        mniKhamBenhThuocChuyenNgayLenh.setPreferredSize(new Dimension(175, 24));
        mniKhamBenhThuocChuyenNgayLenh.setBorder(new EmptyBorder(2, 6, 2, 8));
        mniKhamBenhThuocChuyenNgayLenh.setCursor(new Cursor(Cursor.HAND_CURSOR));

        mniKhamBenhThuocChuyenNgayLenh.addMouseListener(new MouseAdapter() {
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                mniKhamBenhThuocChuyenNgayLenh.setBackground(new Color(225, 238, 252));
            }
            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                mniKhamBenhThuocChuyenNgayLenh.setBackground(Color.WHITE);
            }
        });

        mniKhamBenhThuocChuyenNgayLenh.addActionListener(e -> {
            String hienTai = lblKhamBenhThuocNgayYLenh != null ? lblKhamBenhThuocNgayYLenh.getText() : "10:23 09/08/2022";
            String ngayMoi = null;
            if (!GraphicsEnvironment.isHeadless()) {
                ngayMoi = JOptionPane.showInputDialog(this,
                        "Nhập ngày y lệnh mới cho phiếu " + ticketCode + ":",
                        hienTai);
            }
            if (ngayMoi != null && !ngayMoi.trim().isEmpty()) {
                if (lblKhamBenhThuocNgayYLenh != null) {
                    lblKhamBenhThuocNgayYLenh.setText(ngayMoi.trim());
                }
                lblKhamBenhThuocSubtitle.setText("[Khám Bệnh] lúc " + ngayMoi.trim());
            }
        });

        pumKhamBenhThuocTrinhDon.add(mniKhamBenhThuocChuyenNgayLenh);
        return pumKhamBenhThuocTrinhDon;
    }

    // Lấy đang chọn phiếu thẻ
    public JPanel getSelectedTicketCard() {
        return pnlKhamBenhThuocDaChonPhieuThe;
    }

    // Dựng phiếu chi tiết khung
    private JPanel buildTicketDetailPanel() {
        JPanel pnlKhamBenhThuocNoiDung2 = new JPanel(new BorderLayout());
        pnlKhamBenhThuocNoiDung2.setBackground(Color.WHITE);

        // 1. Khung thông tin hành chính của phiếu
        JPanel pnlKhamBenhThuocTieuDeBieuMau = buildTicketHeaderForm();
        pnlKhamBenhThuocNoiDung2.add(pnlKhamBenhThuocTieuDeBieuMau, BorderLayout.NORTH);

        // 2. Bảng danh sách thuốc chi tiết (8 cột)
        String[] cols = {
                "STT",
                "Tên Thuốc",
                "Mã Thuốc",
                "Đơn Vị",
                "Kê",
                "Liều",
                "Đường Dùng",
                "Hướng Dẫn Sử Dụng"
        };

        moHinhBang = new DefaultTableModel(cols, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };

        padEmptyRows(15);

        tblKhamBenhThuocDonThuoc = new JTable(moHinhBang);
        tblKhamBenhThuocDonThuoc.setFont(UngDungPhongChu.NHO);
        tblKhamBenhThuocDonThuoc.setRowHeight(24);
        tblKhamBenhThuocDonThuoc.setGridColor(new Color(230, 235, 243));
        tblKhamBenhThuocDonThuoc.setShowGrid(true);
        tblKhamBenhThuocDonThuoc.setSelectionBackground(new Color(214, 232, 255));
        tblKhamBenhThuocDonThuoc.setSelectionForeground(new Color(15, 20, 25));

        JTableHeader thdKhamBenhThuocTieuDe = tblKhamBenhThuocDonThuoc.getTableHeader();
        thdKhamBenhThuocTieuDe.setFont(UngDungPhongChu.NHO_DAM);
        thdKhamBenhThuocTieuDe.setBackground(new Color(242, 246, 252));
        thdKhamBenhThuocTieuDe.setForeground(new Color(30, 35, 45));
        thdKhamBenhThuocTieuDe.setPreferredSize(new Dimension(100, 24));

        DefaultTableCellRenderer rdrKhamBenhThuocGiuaVe = new DefaultTableCellRenderer();
        rdrKhamBenhThuocGiuaVe.setHorizontalAlignment(SwingConstants.CENTER);

        tblKhamBenhThuocDonThuoc.getColumnModel().getColumn(0).setPreferredWidth(40);
        tblKhamBenhThuocDonThuoc.getColumnModel().getColumn(0).setCellRenderer(rdrKhamBenhThuocGiuaVe);

        tblKhamBenhThuocDonThuoc.getColumnModel().getColumn(1).setPreferredWidth(270);

        tblKhamBenhThuocDonThuoc.getColumnModel().getColumn(2).setPreferredWidth(75);
        tblKhamBenhThuocDonThuoc.getColumnModel().getColumn(2).setCellRenderer(rdrKhamBenhThuocGiuaVe);

        tblKhamBenhThuocDonThuoc.getColumnModel().getColumn(3).setPreferredWidth(55);
        tblKhamBenhThuocDonThuoc.getColumnModel().getColumn(3).setCellRenderer(rdrKhamBenhThuocGiuaVe);

        tblKhamBenhThuocDonThuoc.getColumnModel().getColumn(4).setPreferredWidth(45);
        tblKhamBenhThuocDonThuoc.getColumnModel().getColumn(4).setCellRenderer(rdrKhamBenhThuocGiuaVe);

        tblKhamBenhThuocDonThuoc.getColumnModel().getColumn(5).setPreferredWidth(45);
        tblKhamBenhThuocDonThuoc.getColumnModel().getColumn(5).setCellRenderer(rdrKhamBenhThuocGiuaVe);

        tblKhamBenhThuocDonThuoc.getColumnModel().getColumn(6).setPreferredWidth(75);
        tblKhamBenhThuocDonThuoc.getColumnModel().getColumn(6).setCellRenderer(rdrKhamBenhThuocGiuaVe);

        tblKhamBenhThuocDonThuoc.getColumnModel().getColumn(7).setPreferredWidth(200);

        JScrollPane scrKhamBenhThuocCuon = new JScrollPane(tblKhamBenhThuocDonThuoc);
        scrKhamBenhThuocCuon.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, new Color(205, 214, 226)));
        scrKhamBenhThuocCuon.getViewport().setBackground(Color.WHITE);
        pnlKhamBenhThuocNoiDung2.add(scrKhamBenhThuocCuon, BorderLayout.CENTER);

        // 3. Cụm nút thao tác chân trang: [🖨 Phiếu Truyền HC (F2)] | [🖨 Đơn Thuốc (F3)] | [❌ Hủy Gửi Đơn Thuốc]
        JPanel pnlKhamBenhThuocChanTrangHanhDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        pnlKhamBenhThuocChanTrangHanhDong.setBackground(Color.WHITE);
        pnlKhamBenhThuocChanTrangHanhDong.setPreferredSize(new Dimension(500, 36));

        JButton btnKhamBenhThuocPhieuTruyen2 = new JButton(" Phiếu Truyền HC (F2)", new PrinterIcon());
        btnKhamBenhThuocPhieuTruyen2.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhThuocPhieuTruyen2.setBackground(Color.WHITE);
        btnKhamBenhThuocPhieuTruyen2.setFocusPainted(false);
        btnKhamBenhThuocPhieuTruyen2.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhThuocPhieuTruyen2.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(3, 8, 3, 8)
        ));

        JButton btnKhamBenhThuocDonThuoc3 = new JButton(" Đơn Thuốc (F3)", new PrinterIcon());
        btnKhamBenhThuocDonThuoc3.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhThuocDonThuoc3.setBackground(Color.WHITE);
        btnKhamBenhThuocDonThuoc3.setFocusPainted(false);
        btnKhamBenhThuocDonThuoc3.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhThuocDonThuoc3.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(3, 8, 3, 8)
        ));

        JButton btnKhamBenhThuocHuyGuiDonThuoc = new JButton(" Hủy Gửi Đơn Thuốc", new RedCrossIcon());
        btnKhamBenhThuocHuyGuiDonThuoc.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhThuocHuyGuiDonThuoc.setBackground(Color.WHITE);
        btnKhamBenhThuocHuyGuiDonThuoc.setFocusPainted(false);
        btnKhamBenhThuocHuyGuiDonThuoc.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhThuocHuyGuiDonThuoc.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(3, 8, 3, 8)
        ));

        btnKhamBenhThuocPhieuTruyen2.addActionListener(e -> {
            if (daChonDonThuoc == null) {
                JOptionPane.showMessageDialog(this,
                        "Chưa có đơn thuốc nào để in phiếu truyền.",
                        "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            String maPhieu = lblKhamBenhThuocMaPhieu != null ? lblKhamBenhThuocMaPhieu.getText() : ("DT-" + daChonDonThuoc.id());
            String nhanBenhNhan = benhNhanNguCanh != null
                    ? (safeText(benhNhanNguCanh.tenThanhVien) + " (" + safeText(benhNhanNguCanh.maThanhVien) + ")")
                    : "Chưa chọn bệnh nhân";
            JOptionPane.showMessageDialog(this,
                    "In phiếu truyền HC:\n▶ Phiếu: " + maPhieu + "\n▶ Bệnh nhân: " + nhanBenhNhan,
                    "In Phiếu Truyền HC", JOptionPane.INFORMATION_MESSAGE);
        });

        btnKhamBenhThuocDonThuoc3.addActionListener(e -> {
            openKhamBenhThuocHopThoaiInDon();
        });

        lichSuBoBaoVe.protect(btnKhamBenhThuocHuyGuiDonThuoc);
        btnKhamBenhThuocHuyGuiDonThuoc.addActionListener(e -> {
            if (lichSuBoBaoVe.isReadOnly()) return;
            if (maHienTaiDonThuoc <= 0) {
                JOptionPane.showMessageDialog(this,
                        "Chưa có đơn thuốc hợp lệ để hủy.",
                        "Không thể hủy đơn thuốc", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int ketQua = JOptionPane.showConfirmDialog(this,
                    "Bạn có chắc chắn muốn hủy gửi đơn thuốc DT-" + maHienTaiDonThuoc + " không?",
                    "Xác Nhận Hủy Gửi Đơn Thuốc", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ketQua == JOptionPane.YES_OPTION) {
                if (cacDichVuThanhVien != null && cacDichVuThanhVien.cancelPrescription() != null) {
                    PhanQuyenNguCanh auth = KhamBenhPhienNguCanh.current();
                    if (auth == null || !auth.isValid()) {
                        JOptionPane.showMessageDialog(this,
                                "Phiên đăng nhập chưa có quyền bác sĩ để hủy đơn thuốc.",
                                "Không thể hủy đơn thuốc", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    int huyMaBacSi = auth.idNhanVien() > 0 ? auth.idNhanVien() : hienTaiMaBacSi;
                    int donThuocIdToHuy = maHienTaiDonThuoc;
                    CancelDonThuocCommand cmd = new CancelDonThuocCommand(
                            donThuocIdToHuy,
                            huyMaBacSi,
                            "Hủy theo yêu cầu của bác sĩ khám",
                            auth
                    );
                    SwingWorker<KetQua<CancelDonThuocBienNhan>, Void> huyTacVuNen = new SwingWorker<>() {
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
                                    loadKhamBenhThuocTheoLuotKham(hienTaiMaLuotKham);
                                    if (batCacDonThuocDaDoiHamGoiLai != null) {
                                        batCacDonThuocDaDoiHamGoiLai.run();
                                    }
                                    JOptionPane.showMessageDialog(KhamBenhThuocThe.this,
                                            "Đã hủy đơn thuốc DT-" + donThuocIdToHuy + " thành công trên CSDL!",
                                            "Hủy Đơn Thuốc", JOptionPane.INFORMATION_MESSAGE);
                                } else {
                                    JOptionPane.showMessageDialog(KhamBenhThuocThe.this,
                                            res == null ? "Không nhận được kết quả hủy."
                                                    : res.getError().map(error -> error.thongDiep()).orElse("Không thể hủy đơn thuốc."),
                                            "Không thể hủy đơn thuốc", JOptionPane.ERROR_MESSAGE);
                                }
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(KhamBenhThuocThe.this,
                                        "Hủy đơn thuốc thất bại. Dữ liệu được giữ nguyên.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                            }
                        }
                    };
                    huyTacVuNen.execute();
                } else {
                    moHinhBang.setRowCount(0);
                    padEmptyRows(15);
                }
            }
        });

        pnlKhamBenhThuocChanTrangHanhDong.add(btnKhamBenhThuocPhieuTruyen2);
        pnlKhamBenhThuocChanTrangHanhDong.add(btnKhamBenhThuocDonThuoc3);
        pnlKhamBenhThuocChanTrangHanhDong.add(btnKhamBenhThuocHuyGuiDonThuoc);

        pnlKhamBenhThuocNoiDung2.add(pnlKhamBenhThuocChanTrangHanhDong, BorderLayout.SOUTH);
        return pnlKhamBenhThuocNoiDung2;
    }

    // Dựng phiếu phần đầu biểu mẫu
    private JPanel buildTicketHeaderForm() {
        JPanel pnlKhamBenhThuocBieuMau = new JPanel(new GridBagLayout());
        pnlKhamBenhThuocBieuMau.setBackground(Color.WHITE);
        pnlKhamBenhThuocBieuMau.setBorder(new EmptyBorder(6, 8, 8, 8));

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(2, 4, 2, 4);

        int r = 0;

        // Hàng 1: Loại phiếu | Ngày y lệnh | Ngày chỉ định
        JLabel lblKhamBenhThuocDonThuoc = createUnderlineValue("Đơn thuốc");
        this.lblKhamBenhThuocNgayYLenh = createUnderlineValue("");
        this.lblKhamBenhThuocNgayChiDinh = createUnderlineValue("");
        addHeaderRow(pnlKhamBenhThuocBieuMau, c, r++,
                "Loại phiếu:", lblKhamBenhThuocDonThuoc, 1,
                "Ngày y lệnh:", lblKhamBenhThuocNgayYLenh, 1,
                "Ngày chỉ định:", lblKhamBenhThuocNgayChiDinh, 1);

        // Hàng 2: Mã phiếu | Nơi chỉ định
        this.lblKhamBenhThuocMaPhieu = createUnderlineValue("");
        this.lblKhamBenhThuocNoiChiDinh = createUnderlineValue("");
        addHeaderRow(pnlKhamBenhThuocBieuMau, c, r++,
                "Mã phiếu:", lblKhamBenhThuocMaPhieu, 1,
                "Nơi chỉ định:", lblKhamBenhThuocNoiChiDinh, 3,
                null, null, 0);

        // Hàng 3: Người chỉ định | Trạng thái
        this.lblKhamBenhThuocNguoiChiDinh = createUnderlineValue("");
        this.lblKhamBenhThuocTrangThai = createUnderlineValue("Chưa có đơn thuốc");
        addHeaderRow(pnlKhamBenhThuocBieuMau, c, r++,
                "Người chỉ định :", lblKhamBenhThuocNguoiChiDinh, 1,
                "Trạng thái:", lblKhamBenhThuocTrangThai, 3,
                null, null, 0);

        // Hàng 4: Khoa | Chẩn đoán
        this.lblKhamBenhThuocKhoa = createUnderlineValue("");
        this.lblKhamBenhThuocChanDoan = createUnderlineValue("");
        addHeaderRow(pnlKhamBenhThuocBieuMau, c, r,
                "Khoa:", lblKhamBenhThuocKhoa, 1,
                "Chẩn đoán:", lblKhamBenhThuocChanDoan, 3,
                null, null, 0);

        return pnlKhamBenhThuocBieuMau;
    }

    // Thêm phần đầu dòng
    private void addHeaderRow(JPanel pnlKhamBenhThuocKhung, GridBagConstraints c, int row,
                              String l1, JComponent cmpKhamBenhThuocV1, int span1,
                              String l2, JComponent cmpKhamBenhThuocV2, int span2,
                              String l3, JComponent cmpKhamBenhThuocV3, int span3) {
        c.gridy = row;
        int col = 0;

        String[] cacNhan = {l1, l2, l3};
        JComponent[] vals = {cmpKhamBenhThuocV1, cmpKhamBenhThuocV2, cmpKhamBenhThuocV3};
        int[] cacDoan = {span1, span2, span3};

        for (int i = 0; i < 3; i++) {
            if (cacNhan[i] == null || vals[i] == null) continue;

            c.gridx = col++;
            c.gridwidth = 1;
            c.weightx = 0;
            JLabel lblKhamBenhThuocThongTin2 = new JLabel(cacNhan[i]);
            lblKhamBenhThuocThongTin2.setFont(UngDungPhongChu.NHO);
            lblKhamBenhThuocThongTin2.setForeground(new Color(30, 30, 30));
            pnlKhamBenhThuocKhung.add(lblKhamBenhThuocThongTin2, c);

            c.gridx = col;
            c.gridwidth = cacDoan[i];
            c.weightx = cacDoan[i] >= 3 ? 0.6 : 0.3;
            pnlKhamBenhThuocKhung.add(vals[i], c);
            col += cacDoan[i];
        }
    }

    // Tạo underline giá trị
    private JLabel createUnderlineValue(String text) {
        JLabel lblKhamBenhThuocThongTin = new JLabel(text);
        lblKhamBenhThuocThongTin.setFont(UngDungPhongChu.NHO);
        lblKhamBenhThuocThongTin.setForeground(new Color(18, 45, 130)); // Chữ màu xanh dương đậm
        lblKhamBenhThuocThongTin.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(185, 195, 210)));
        return lblKhamBenhThuocThongTin;
    }

    // =========================================================================
    // VECTOR ICONS
    // =========================================================================

    // Dựng đơn thuốc in dữ liệu
    public PrescriptionData buildPrescriptionPrintData() {
        String tenBenhNhan = benhNhanNguCanh != null ? safeText(benhNhanNguCanh.tenThanhVien) : "";
        String maBenhNhan = benhNhanNguCanh != null ? safeText(benhNhanNguCanh.maThanhVien) : "";
        String namSinh = benhNhanNguCanh != null ? safeText(benhNhanNguCanh.namSinhThanhVien) : "";
        String gioiTinh = benhNhanNguCanh != null ? safeText(benhNhanNguCanh.gioiTinhThanhVien) : "";
        String bhyt = benhNhanNguCanh != null ? safeText(benhNhanNguCanh.soBhytThanhVien) : "";
        String chanDoan = benhNhanNguCanh != null ? safeText(benhNhanNguCanh.chanDoanThanhVien) : "";
        String tenBacSi = daChonDonThuoc != null && daChonDonThuoc.tenBacSi() != null
                && !daChonDonThuoc.tenBacSi().isBlank()
                ? daChonDonThuoc.tenBacSi()
                : (benhNhanNguCanh != null ? safeText(benhNhanNguCanh.bacSiThanhVien) : "");

        List<PrescriptionItem> cacPhanTu = new ArrayList<>();
        if (daChonDonThuoc != null && daChonDonThuoc.cacMatHang() != null) {
            for (DonThuocMatHangDTO phanTu : daChonDonThuoc.cacMatHang()) {
                String qty = phanTu.soLuongKe() == null ? "0" : phanTu.soLuongKe().stripTrailingZeros().toPlainString();
                StringBuilder instr = new StringBuilder();
                if (phanTu.duongDung() != null && !phanTu.duongDung().isBlank()) {
                    instr.append(phanTu.duongDung());
                }
                if (phanTu.lieuDung() != null && !phanTu.lieuDung().isBlank()) {
                    if (!instr.isEmpty()) instr.append(" - ");
                    instr.append(phanTu.lieuDung());
                }
                if (phanTu.huongDan() != null && !phanTu.huongDan().isBlank()) {
                    if (!instr.isEmpty()) instr.append(" | ");
                    instr.append(phanTu.huongDan());
                }
                cacPhanTu.add(new PrescriptionItem(
                        safeText(phanTu.tenMatHang()),
                        qty,
                        safeText(phanTu.donViTinh()),
                        instr.toString()));
            }
        }
        return new PrescriptionData(
                tenBenhNhan,
                maBenhNhan,
                namSinh,
                gioiTinh,
                bhyt,
                chanDoan,
                cacPhanTu,
                tenBacSi);
    }

    // Mở đơn thuốc in hộp thoại
    public void openKhamBenhThuocHopThoaiInDon() {
        if (daChonDonThuoc == null) {
            JOptionPane.showMessageDialog(this,
                    "Chưa có đơn thuốc nào để xem / in.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        DonThuocInHopThoai dlg = new DonThuocInHopThoai(chuSoHuu, buildPrescriptionPrintData());
        dlg.setVisible(true);
    }

    // Lấy giá trị an toàn nội dung chữ
    private static String safeText(String text) {
        return text == null ? "" : text;
    }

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

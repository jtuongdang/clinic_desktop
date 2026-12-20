package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.KetQuaXetNghiemTrangIn;


import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.ClinicalOrderData;

import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamHandler;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauBienNhan;
import vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauCommand;
import vn.clinicmanagement.application.cls.dto.DichVuYeuCauDTO;
import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamQuery;
import vn.clinicmanagement.application.cls.dto.XetNghiemKetQuaDTO;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.examination.components.dialogs.ChiDinhDichVuHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.KetQuaXetNghiemTrangIn.LabResultSlipData;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.KetQuaXetNghiemXemTruocKhung;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.KetQuaXetNghiemInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhCanLamSangInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhCanLamSangXemTruocKhung;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntConsumer;

/**
 * Tab "Xét Nghiệm" trong phân hệ Khám Bệnh.
 * Đọc danh sách chỉ định xét nghiệm (`XET_NGHIEM`) và chi tiết kết quả từ DB qua `GetDichVuTheoLuotKhamHandler`.
 */
public class KhamBenhXetNghiemThe extends JPanel {
    private final LichSuThaoTacBaoVe lichSuBoBaoVe = new LichSuThaoTacBaoVe();

    public void setHistoryReadOnly(boolean value) { lichSuBoBaoVe.setReadOnly(value); }


    private static final DateTimeFormatter NGAY_GIO_DINH_DANG = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
    private static final DateTimeFormatter NGAY_DINH_DANG = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private JTable tblKhamBenhXetNghiemXetNghiem;
    private DefaultTableModel moHinhBang;
    private JPanel pnlKhamBenhXetNghiemPhieuDanhSach;
    private JLabel lblKhamBenhXetNghiemMaPhieu;
    private JLabel lblKhamBenhXetNghiemNgayYLenh;
    private JLabel lblKhamBenhXetNghiemNgayChiDinh;
    private JLabel lblKhamBenhXetNghiemNguoiChiDinh;
    private JLabel lblKhamBenhXetNghiemNoiChiDinh;
    private JLabel lblKhamBenhXetNghiemChanDoan;
    private JPanel pnlKhamBenhXetNghiemDaChonPhieuThe;
    private JPanel pnlKhamBenhXetNghiemThongBaoNhanhBangThongBao;
    private JLabel lblKhamBenhXetNghiemToast;
    private JPanel pnlKhamBenhXetNghiemPhaiHanhDongHop;
    private boolean daHuyThanhVien2 = false;
    private Runnable batChinhSuaChiDinhHamGoiLai;
    private Runnable batCacChiDinhDaDoiHamGoiLai;
    private IntConsumer batXetNghiemChiDinhSoLuongDaDoi;

    private final KhamBenhCompositionRoot.Services cacDichVuThanhVien;
    private final AtomicLong taiTrinhTu = new AtomicLong();
    private final List<DichVuYeuCauDTO> daTaiXetNghiemCacChiDinh = new ArrayList<>();
    private final List<DichVuYeuCauDTO> daTaiLuotKhamClsCacChiDinh = new ArrayList<>();
    private final List<DichVuYeuCauDTO> hienTaiNhomCacChiDinh = new ArrayList<>();
    private final List<Integer> bangDongChiDinhCacMa = new ArrayList<>();
    private AdminPatientItem benhNhanNguCanh;
    private int hienTaiMaLuotKham = 0;
    private int hienTaiMaChiDinh = 0;

    public KhamBenhXetNghiemThe() {
        this(null, resolveDefaultServices());
    }

    public KhamBenhXetNghiemThe(Runnable onEditOrderCallback) {
        this(onEditOrderCallback, resolveDefaultServices());
    }

    public KhamBenhXetNghiemThe(Runnable onEditOrderCallback, KhamBenhCompositionRoot.Services services) {
        this.batChinhSuaChiDinhHamGoiLai = onEditOrderCallback;
        this.cacDichVuThanhVien = services != null ? services : resolveDefaultServices();
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        add(buildTicketSelectorPanel(), BorderLayout.EAST);
        add(buildTicketDetailPanel(), BorderLayout.CENTER);
        renderEmptyState();
    }

    // Xác định mặc định các dịch vụ
    private static KhamBenhCompositionRoot.Services resolveDefaultServices() {
        try {
            return KhamBenhCompositionRoot.createDefault();
        } catch (Exception ex) {
            return null;
        }
    }

    // Gán khi xét nghiệm chỉ định số lượng thay đổi
    public void setOnLabOrderCountChanged(IntConsumer listener) {
        this.batXetNghiemChiDinhSoLuongDaDoi = listener;
    }

    // Gán khi các chỉ định thay đổi hàm gọi lại
    public void setOnOrdersChangedCallback(Runnable callback) {
        this.batCacChiDinhDaDoiHamGoiLai = callback;
    }

    // Gán bệnh nhân ngữ cảnh
    public void setPatientContext(AdminPatientItem patient) {
        this.benhNhanNguCanh = patient;
    }

    /** Tải toàn bộ chỉ định xét nghiệm từ CSDL cho lượt khám đang chọn. */
    public void loadKhamBenhXetNghiemTheoLuotKham(int visitId) {
        this.hienTaiMaLuotKham = visitId;
        this.hienTaiMaChiDinh = 0;
        long seq = taiTrinhTu.incrementAndGet();
        renderEmptyState();
        daTaiLuotKhamClsCacChiDinh.clear();
        notifyCountChanged(0);

        if (cacDichVuThanhVien == null || cacDichVuThanhVien.getServicesByVisit() == null || visitId <= 0) {
            renderEmptyState();
            notifyCountChanged(0);
            return;
        }
        PhanQuyenNguCanh auth = KhamBenhPhienNguCanh.current();
        if (auth == null) {
            renderEmptyState();
            notifyCountChanged(0);
            return;
        }
        KiemToanTacNhanNguCanh nguoiThucHien = createActorContext(auth);

        SwingWorker<KetQua<List<DichVuYeuCauDTO>>, Void> tacVuNen = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected KetQua<List<DichVuYeuCauDTO>> doInBackground() {
                return cacDichVuThanhVien.getServicesByVisit().handle(
                        new GetDichVuTheoLuotKhamQuery(visitId, auth, nguoiThucHien));
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (seq != taiTrinhTu.get() || visitId != hienTaiMaLuotKham) {
                    return;
                }
                try {
                    KetQua<List<DichVuYeuCauDTO>> res = get();
                    if (res != null && res.isSuccess()) {
                        List<DichVuYeuCauDTO> tatCaCacChiDinh = res.getValue().orElse(List.of());
                        daTaiLuotKhamClsCacChiDinh.clear();
                        if (tatCaCacChiDinh != null) {
                            daTaiLuotKhamClsCacChiDinh.addAll(tatCaCacChiDinh);
                        }
                        List<DichVuYeuCauDTO> xetNghiemCacChiDinh = locKhamBenhXetNghiemTheoTuKhoa(tatCaCacChiDinh);
                        applyLoadedOrders(xetNghiemCacChiDinh);
                    } else {
                        renderEmptyState();
                        notifyCountChanged(0);
                    }
                } catch (Exception ex) {
                    renderEmptyState();
                    notifyCountChanged(0);
                }
            }
        };
        tacVuNen.execute();
    }

    /** Chỉ giữ lại các chỉ định thuộc nhóm xét nghiệm (`XET_NGHIEM`) và chưa bị hủy. */
    static List<DichVuYeuCauDTO> locKhamBenhXetNghiemTheoTuKhoa(List<DichVuYeuCauDTO> allOrders) {
        if (allOrders == null || allOrders.isEmpty()) {
            return List.of();
        }
        return allOrders.stream()
                .filter(o -> o != null
                        && !"DA_HUY".equalsIgnoreCase(o.trangThai())
                        && ("XET_NGHIEM".equalsIgnoreCase(o.loaiDichVu()) || isLabServiceCode(o.maDichVu())))
                .toList();
    }

    // Kiểm tra xem có phải xét nghiệm dịch vụ mã
    private static boolean isLabServiceCode(String serviceCode) {
        return serviceCode != null && serviceCode.trim().toUpperCase(Locale.ROOT).startsWith("XN");
    }

    // Định dạng chỉ định trạng thái
    public static String formatOrderStatus(String status) {
        if (status == null || status.isBlank()) {
            return "Đang chờ";
        }
        return vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu
                .fromCode(status)
                .getDescription();
    }

    // Áp dụng loaded các chỉ định
    private void applyLoadedOrders(List<DichVuYeuCauDTO> orders) {
        daTaiXetNghiemCacChiDinh.clear();
        daTaiXetNghiemCacChiDinh.addAll(orders);
        notifyCountChanged(orders.size());

        if (orders.isEmpty()) {
            renderEmptyState();
            return;
        }

        // Nhóm theo ngày chỉ định để hiển thị ở cột phiếu bên phải
        Map<LocalDate, List<DichVuYeuCauDTO>> ngayDaNhomTheo = new LinkedHashMap<>();
        for (DichVuYeuCauDTO chiDinh : orders) {
            LocalDate khoaNgay = chiDinh.thoiDiemChiDinh() != null
                    ? chiDinh.thoiDiemChiDinh().toLocalDate()
                    : LocalDate.now();
            ngayDaNhomTheo.computeIfAbsent(khoaNgay, k -> new ArrayList<>()).add(chiDinh);
        }

        rebuildTicketCards(ngayDaNhomTheo);

        // Hiển thị đợt mới nhất
        Map.Entry<LocalDate, List<DichVuYeuCauDTO>> nhomDauTien = ngayDaNhomTheo.entrySet().iterator().next();
        displayOrderGroup(nhomDauTien.getKey(), nhomDauTien.getValue());
    }

    // Dựng lại phiếu cards
    private void rebuildTicketCards(Map<LocalDate, List<DichVuYeuCauDTO>> groupedByDate) {
        if (pnlKhamBenhXetNghiemPhieuDanhSach == null) return;
        pnlKhamBenhXetNghiemPhieuDanhSach.removeAll();
        pnlKhamBenhXetNghiemDaChonPhieuThe = null;
        String loaiLuotKham = benhNhanNguCanh != null && benhNhanNguCanh.loaiDangKyThanhVien != null
                && !benhNhanNguCanh.loaiDangKyThanhVien.isBlank()
                ? benhNhanNguCanh.loaiDangKyThanhVien : "Khám bệnh";

        boolean dauTien = true;
        for (Map.Entry<LocalDate, List<DichVuYeuCauDTO>> banGhi : groupedByDate.entrySet()) {
            LocalDate ngay = banGhi.getKey();
            List<DichVuYeuCauDTO> dayCacChiDinh = banGhi.getValue();
            String nhanNgay = ngay.format(NGAY_DINH_DANG);
            JPanel pnlKhamBenhXetNghiemThe2 = createTicketCard(nhanNgay, loaiLuotKham, dauTien, () -> displayOrderGroup(ngay, dayCacChiDinh));
            if (dauTien) {
                pnlKhamBenhXetNghiemDaChonPhieuThe = pnlKhamBenhXetNghiemThe2;
                dauTien = false;
            }
            pnlKhamBenhXetNghiemPhieuDanhSach.add(pnlKhamBenhXetNghiemThe2);
        }
        pnlKhamBenhXetNghiemPhieuDanhSach.revalidate();
        pnlKhamBenhXetNghiemPhieuDanhSach.repaint();
    }

    // Hiển thị chỉ định nhóm
    private void displayOrderGroup(LocalDate date, List<DichVuYeuCauDTO> groupOrders) {
        if (groupOrders == null || groupOrders.isEmpty()) {
            renderEmptyState();
            return;
        }
        hienTaiNhomCacChiDinh.clear();
        hienTaiNhomCacChiDinh.addAll(groupOrders);
        bangDongChiDinhCacMa.clear();

        DichVuYeuCauDTO dau = groupOrders.get(0);
        hienTaiMaChiDinh = dau.idChiDinh();
        daHuyThanhVien2 = groupOrders.stream().allMatch(o -> "DA_HUY".equalsIgnoreCase(o.trangThai()));

        String daChiDinhThoiGianChuoi = formatDateTime(dau.thoiDiemChiDinh());
        String vanBanBacSi = benhNhanNguCanh != null && benhNhanNguCanh.bacSiThanhVien != null
                && !benhNhanNguCanh.bacSiThanhVien.isBlank() && !"Chưa phân công".equals(benhNhanNguCanh.bacSiThanhVien)
                ? benhNhanNguCanh.bacSiThanhVien
                : (dau.idBacSi() > 0 ? "BS #" + dau.idBacSi() : "");
        String vanBanPhongKham = benhNhanNguCanh != null && benhNhanNguCanh.phongKhamTenPhong != null
                && !benhNhanNguCanh.phongKhamTenPhong.isBlank()
                ? benhNhanNguCanh.phongKhamTenPhong
                : (benhNhanNguCanh != null ? benhNhanNguCanh.tenKhoaThanhVien : "");
        String vanBanChanDoan = benhNhanNguCanh != null ? benhNhanNguCanh.chanDoanThanhVien : "";

        lblKhamBenhXetNghiemMaPhieu.setText("XN-" + dau.idChiDinh());
        lblKhamBenhXetNghiemNgayYLenh.setText(daChiDinhThoiGianChuoi);
        lblKhamBenhXetNghiemNgayChiDinh.setText(daChiDinhThoiGianChuoi);
        lblKhamBenhXetNghiemNguoiChiDinh.setText(vanBanBacSi);
        lblKhamBenhXetNghiemNoiChiDinh.setText(vanBanPhongKham);
        lblKhamBenhXetNghiemChanDoan.setText(vanBanChanDoan);

        moHinhBang.setRowCount(0);
        String ngayChuoi = date != null ? date.format(NGAY_DINH_DANG) : "";
        String trangThaiNhom = formatOrderStatus(dau.trangThai());
        moHinhBang.addRow(new Object[]{
                "GROUP:Phòng Xét nghiệm, Ngày " + ngayChuoi + ", Mã phiếu: XN-" + dau.idChiDinh() + ", " + trangThaiNhom,
                "", "", "", ""
        });
        bangDongChiDinhCacMa.add(0);

        for (DichVuYeuCauDTO chiDinh : groupOrders) {
            String qty = formatQuantity(chiDinh.soLuong());
            List<XetNghiemKetQuaDTO> cacChiTiet = chiDinh.ketQuaXetNghiem();
            if (cacChiTiet != null && !cacChiTiet.isEmpty()) {
                for (XetNghiemKetQuaDTO dongChiTiet : cacChiTiet) {
                    String ketQuaGiaTri = dongChiTiet.giaTri() != null ? dongChiTiet.giaTri() : "(Chưa thực hiện)";
                    if (dongChiTiet.danhGia() != null && !dongChiTiet.danhGia().isBlank()) {
                        ketQuaGiaTri = ketQuaGiaTri + " (" + dongChiTiet.danhGia() + ")";
                    }
                    moHinhBang.addRow(new Object[]{
                            "  " + chiDinh.tenDichVu() + " - " + dongChiTiet.tenChiSo(),
                            qty,
                            ketQuaGiaTri,
                            dongChiTiet.donVi() != null ? dongChiTiet.donVi() : "",
                            dongChiTiet.khoangThamChieu() != null ? dongChiTiet.khoangThamChieu() : ""
                    });
                    bangDongChiDinhCacMa.add(chiDinh.idChiDinh());
                }
            } else {
                String ketQuaO = chiDinh.tomTatKetQua() != null && !chiDinh.tomTatKetQua().isBlank()
                        ? chiDinh.tomTatKetQua()
                        : "(Chưa thực hiện - " + formatOrderStatus(chiDinh.trangThai()) + ")";
                moHinhBang.addRow(new Object[]{
                        "  " + chiDinh.tenDichVu(),
                        qty,
                        ketQuaO,
                        "",
                        ""
                });
                bangDongChiDinhCacMa.add(chiDinh.idChiDinh());
            }
        }

        padEmptyRows(15);
        updateFooterButtons(daHuyThanhVien2);
        pnlKhamBenhXetNghiemThongBaoNhanhBangThongBao.setVisible(false);
    }

    // Hiển thị trống trạng thái
    private void renderEmptyState() {
        daTaiXetNghiemCacChiDinh.clear();
        daTaiLuotKhamClsCacChiDinh.clear();
        hienTaiNhomCacChiDinh.clear();
        bangDongChiDinhCacMa.clear();
        hienTaiMaChiDinh = 0;
        daHuyThanhVien2 = false;

        if (pnlKhamBenhXetNghiemPhieuDanhSach != null) {
            pnlKhamBenhXetNghiemPhieuDanhSach.removeAll();
            pnlKhamBenhXetNghiemDaChonPhieuThe = null;
            pnlKhamBenhXetNghiemPhieuDanhSach.revalidate();
            pnlKhamBenhXetNghiemPhieuDanhSach.repaint();
        }
        if (lblKhamBenhXetNghiemMaPhieu != null) lblKhamBenhXetNghiemMaPhieu.setText("");
        if (lblKhamBenhXetNghiemNgayYLenh != null) lblKhamBenhXetNghiemNgayYLenh.setText("");
        if (lblKhamBenhXetNghiemNgayChiDinh != null) lblKhamBenhXetNghiemNgayChiDinh.setText("");
        if (lblKhamBenhXetNghiemNguoiChiDinh != null) {
            lblKhamBenhXetNghiemNguoiChiDinh.setText(benhNhanNguCanh != null ? benhNhanNguCanh.bacSiThanhVien : "");
        }
        if (lblKhamBenhXetNghiemNoiChiDinh != null) {
            lblKhamBenhXetNghiemNoiChiDinh.setText(benhNhanNguCanh != null && !benhNhanNguCanh.phongKhamTenPhong.isBlank()
                    ? benhNhanNguCanh.phongKhamTenPhong : "");
        }
        if (lblKhamBenhXetNghiemChanDoan != null) {
            lblKhamBenhXetNghiemChanDoan.setText(benhNhanNguCanh != null ? benhNhanNguCanh.chanDoanThanhVien : "");
        }
        if (moHinhBang != null) {
            moHinhBang.setRowCount(0);
            moHinhBang.addRow(new Object[]{
                    "GROUP:[Chưa có chỉ định xét nghiệm cho lượt khám này]",
                    "", "", "", ""
            });
            padEmptyRows(15);
        }
        if (pnlKhamBenhXetNghiemPhaiHanhDongHop != null) {
            updateFooterButtons(false);
        }
        if (pnlKhamBenhXetNghiemThongBaoNhanhBangThongBao != null) {
            pnlKhamBenhXetNghiemThongBaoNhanhBangThongBao.setVisible(false);
        }
    }

    // Xử lý pad trống các dòng
    private void padEmptyRows(int minRows) {
        int remaining = Math.max(0, minRows - moHinhBang.getRowCount());
        for (int i = 0; i < remaining; i++) {
            moHinhBang.addRow(new Object[]{"", "", "", "", ""});
            bangDongChiDinhCacMa.add(0);
        }
    }

    // Thông báo số lượng thay đổi
    private void notifyCountChanged(int count) {
        if (batXetNghiemChiDinhSoLuongDaDoi != null) {
            batXetNghiemChiDinhSoLuongDaDoi.accept(count);
        }
    }

    // Định dạng ngày thời gian
    private static String formatDateTime(LocalDateTime time) {
        return time != null ? time.format(NGAY_GIO_DINH_DANG) : "";
    }

    // Định dạng số lượng
    private static String formatQuantity(BigDecimal qty) {
        if (qty == null) return "1";
        return qty.stripTrailingZeros().toPlainString();
    }

    // Tạo actor ngữ cảnh
    private static KiemToanTacNhanNguCanh createActorContext(PhanQuyenNguCanh auth) {
        return new KiemToanTacNhanNguCanh(
                auth.idNhanVien(),
                auth.idVaiTro(),
                auth.maVaiTro(),
                auth.idCoSo(),
                auth.idKhoa(),
                "DESKTOP-HIS",
                UUID.randomUUID()
        );
    }

    // Gán khi sửa chỉ định hàm gọi lại
    public void setOnEditOrderCallback(Runnable onEditOrderCallback) {
        this.batChinhSuaChiDinhHamGoiLai = onEditOrderCallback;
    }

    // Dựng phiếu selector khung
    private JPanel buildTicketSelectorPanel() {
        JPanel pnlKhamBenhXetNghiemNoiDung2 = new JPanel(new BorderLayout());
        pnlKhamBenhXetNghiemNoiDung2.setPreferredSize(new Dimension(145, 500));
        pnlKhamBenhXetNghiemNoiDung2.setBackground(Color.WHITE);
        pnlKhamBenhXetNghiemNoiDung2.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(205, 214, 226)));

        pnlKhamBenhXetNghiemPhieuDanhSach = new JPanel();
        pnlKhamBenhXetNghiemPhieuDanhSach.setLayout(new BoxLayout(pnlKhamBenhXetNghiemPhieuDanhSach, BoxLayout.Y_AXIS));
        pnlKhamBenhXetNghiemPhieuDanhSach.setBackground(Color.WHITE);

        pnlKhamBenhXetNghiemNoiDung2.add(pnlKhamBenhXetNghiemPhieuDanhSach, BorderLayout.NORTH);
        return pnlKhamBenhXetNghiemNoiDung2;
    }

    // Tạo phiếu thẻ
    private JPanel createTicketCard(String dateStr, String typeStr, boolean isSelected, Runnable onClick) {
        JPanel pnlKhamBenhXetNghiemThe3 = new JPanel(new GridLayout(2, 1, 0, 2));
        pnlKhamBenhXetNghiemThe3.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(225, 230, 238)),
                new EmptyBorder(5, 10, 5, 8)
        ));
        pnlKhamBenhXetNghiemThe3.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        pnlKhamBenhXetNghiemThe3.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JLabel lblKhamBenhXetNghiemL1 = new JLabel(dateStr);
        lblKhamBenhXetNghiemL1.setFont(UngDungPhongChu.NHO_DAM);

        JLabel lblKhamBenhXetNghiemL22 = new JLabel(typeStr);
        lblKhamBenhXetNghiemL22.setFont(UngDungPhongChu.NHO);

        applyCardStyle(pnlKhamBenhXetNghiemThe3, lblKhamBenhXetNghiemL1, lblKhamBenhXetNghiemL22, isSelected);

        pnlKhamBenhXetNghiemThe3.add(lblKhamBenhXetNghiemL1);
        pnlKhamBenhXetNghiemThe3.add(lblKhamBenhXetNghiemL22);

        JPopupMenu pumKhamBenhXetNghiemNguCanh = createOrderDateContextMenu(dateStr, lblKhamBenhXetNghiemL1);
        MouseAdapter boChuyenDoi = new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    highlightSelectedCard(pnlKhamBenhXetNghiemThe3);
                    if (onClick != null) onClick.run();
                }
            }

            // Xử lý khi người dùng giữ chuột
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.isPopupTrigger() || SwingUtilities.isRightMouseButton(e)) {
                    pumKhamBenhXetNghiemNguCanh.show(e.getComponent(), e.getX(), e.getY());
                }
            }

            // Xử lý khi người dùng thả chuột
            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.isPopupTrigger() || SwingUtilities.isRightMouseButton(e)) {
                    pumKhamBenhXetNghiemNguCanh.show(e.getComponent(), e.getX(), e.getY());
                }
            }
        };

        pnlKhamBenhXetNghiemThe3.addMouseListener(boChuyenDoi);
        lblKhamBenhXetNghiemL1.addMouseListener(boChuyenDoi);
        lblKhamBenhXetNghiemL22.addMouseListener(boChuyenDoi);

        return pnlKhamBenhXetNghiemThe3;
    }

    // Đánh dấu nổi bật đang chọn thẻ
    private void highlightSelectedCard(JPanel pnlKhamBenhXetNghiemActiveCard) {
        if (pnlKhamBenhXetNghiemPhieuDanhSach == null) return;
        for (Component comp : pnlKhamBenhXetNghiemPhieuDanhSach.getComponents()) {
            if (comp instanceof JPanel pnlKhamBenhXetNghiemThe && pnlKhamBenhXetNghiemThe.getComponentCount() >= 2
                    && pnlKhamBenhXetNghiemThe.getComponent(0) instanceof JLabel lblKhamBenhXetNghiemL13
                    && pnlKhamBenhXetNghiemThe.getComponent(1) instanceof JLabel lblKhamBenhXetNghiemL23) {
                applyCardStyle(pnlKhamBenhXetNghiemThe, lblKhamBenhXetNghiemL13, lblKhamBenhXetNghiemL23, pnlKhamBenhXetNghiemThe == pnlKhamBenhXetNghiemActiveCard);
            }
        }
        pnlKhamBenhXetNghiemDaChonPhieuThe = pnlKhamBenhXetNghiemActiveCard;
    }

    // Áp dụng thẻ kiểu hiển thị
    private static void applyCardStyle(JPanel pnlKhamBenhXetNghiemCard, JLabel lblKhamBenhXetNghiemL12, JLabel lblKhamBenhXetNghiemL2, boolean isSelected) {
        if (isSelected) {
            pnlKhamBenhXetNghiemCard.setBackground(new Color(0, 120, 215));
            lblKhamBenhXetNghiemL12.setForeground(Color.WHITE);
            lblKhamBenhXetNghiemL2.setForeground(new Color(235, 245, 255));
        } else {
            pnlKhamBenhXetNghiemCard.setBackground(Color.WHITE);
            lblKhamBenhXetNghiemL12.setForeground(new Color(30, 35, 45));
            lblKhamBenhXetNghiemL2.setForeground(new Color(90, 95, 105));
        }
    }

    // Tạo chỉ định ngày ngữ cảnh menu
    private JPopupMenu createOrderDateContextMenu(String currentVal, JLabel lblKhamBenhXetNghiemNgay) {
        JPopupMenu pumKhamBenhXetNghiemTrinhDon = new JPopupMenu();
        pumKhamBenhXetNghiemTrinhDon.setBackground(Color.WHITE);
        pumKhamBenhXetNghiemTrinhDon.setBorder(BorderFactory.createLineBorder(new Color(130, 145, 165), 1));

        JMenuItem mniKhamBenhXetNghiemChuyenNgayLenh = new JMenuItem("Chuyển Ngày Y Lệnh", new CheckmarkMiniIcon());
        mniKhamBenhXetNghiemChuyenNgayLenh.setFont(UngDungPhongChu.NHO);
        mniKhamBenhXetNghiemChuyenNgayLenh.setForeground(new Color(25, 30, 40));
        mniKhamBenhXetNghiemChuyenNgayLenh.setBackground(Color.WHITE);
        mniKhamBenhXetNghiemChuyenNgayLenh.setPreferredSize(new Dimension(175, 24));
        mniKhamBenhXetNghiemChuyenNgayLenh.setBorder(new EmptyBorder(2, 6, 2, 8));
        mniKhamBenhXetNghiemChuyenNgayLenh.setCursor(new Cursor(Cursor.HAND_CURSOR));

        mniKhamBenhXetNghiemChuyenNgayLenh.addActionListener(e -> {
            String hienTai = lblKhamBenhXetNghiemNgayYLenh != null ? lblKhamBenhXetNghiemNgayYLenh.getText() : currentVal;
            String ngayMoi = !GraphicsEnvironment.isHeadless()
                    ? JOptionPane.showInputDialog(this, "Nhập ngày y lệnh mới cho phiếu xét nghiệm:", hienTai)
                    : null;
            if (ngayMoi != null && !ngayMoi.trim().isEmpty()) {
                if (lblKhamBenhXetNghiemNgayYLenh != null) lblKhamBenhXetNghiemNgayYLenh.setText(ngayMoi.trim());
                lblKhamBenhXetNghiemNgay.setText(ngayMoi.trim());
            }
        });

        pumKhamBenhXetNghiemTrinhDon.add(mniKhamBenhXetNghiemChuyenNgayLenh);
        return pumKhamBenhXetNghiemTrinhDon;
    }

    // Dựng phiếu chi tiết khung
    private JPanel buildTicketDetailPanel() {
        JPanel pnlKhamBenhXetNghiemNoiDung4 = new JPanel(new BorderLayout());
        pnlKhamBenhXetNghiemNoiDung4.setBackground(Color.WHITE);
        pnlKhamBenhXetNghiemNoiDung4.add(buildHeaderPanel(), BorderLayout.NORTH);
        pnlKhamBenhXetNghiemNoiDung4.add(buildLabTablePanel(), BorderLayout.CENTER);
        pnlKhamBenhXetNghiemNoiDung4.add(buildActionFooterPanel(), BorderLayout.SOUTH);
        return pnlKhamBenhXetNghiemNoiDung4;
    }

    // Dựng phần đầu khung
    private JPanel buildHeaderPanel() {
        JPanel pnlKhamBenhXetNghiemNoiDung = new JPanel(new BorderLayout());
        pnlKhamBenhXetNghiemNoiDung.setBackground(Color.WHITE);
        pnlKhamBenhXetNghiemNoiDung.setBorder(new EmptyBorder(6, 8, 8, 8));

        JPanel pnlKhamBenhXetNghiemBieuMau = new JPanel(new GridBagLayout());
        pnlKhamBenhXetNghiemBieuMau.setBackground(Color.WHITE);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(2, 4, 2, 4);

        int r = 0;

        this.lblKhamBenhXetNghiemMaPhieu = createUnderlineValue("");
        this.lblKhamBenhXetNghiemNgayYLenh = createUnderlineValue("");
        this.lblKhamBenhXetNghiemNgayChiDinh = createUnderlineValue("");
        addHeaderRow(pnlKhamBenhXetNghiemBieuMau, c, r++,
                "Mã phiếu:", lblKhamBenhXetNghiemMaPhieu, 1,
                "Ngày y lệnh:", lblKhamBenhXetNghiemNgayYLenh, 1,
                "Ngày chỉ định:", lblKhamBenhXetNghiemNgayChiDinh, 1);

        this.lblKhamBenhXetNghiemNguoiChiDinh = createUnderlineValue("");
        this.lblKhamBenhXetNghiemNoiChiDinh = createUnderlineValue("");
        addHeaderRow(pnlKhamBenhXetNghiemBieuMau, c, r++,
                "Người chỉ định:", lblKhamBenhXetNghiemNguoiChiDinh, 1,
                "Nơi chỉ định:", lblKhamBenhXetNghiemNoiChiDinh, 3,
                null, null, 0);

        this.lblKhamBenhXetNghiemChanDoan = createUnderlineValue("");
        addHeaderRow(pnlKhamBenhXetNghiemBieuMau, c, r,
                "Chẩn đoán:", lblKhamBenhXetNghiemChanDoan, 5,
                null, null, 0,
                null, null, 0);

        pnlKhamBenhXetNghiemNoiDung.add(pnlKhamBenhXetNghiemBieuMau, BorderLayout.CENTER);

        JPanel pnlKhamBenhXetNghiemCongCuHop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        pnlKhamBenhXetNghiemCongCuHop.setBackground(Color.WHITE);

        JButton btnKhamBenhXetNghiemLichSu = new JButton(" Lịch sử", new HistoryClockIcon());
        btnKhamBenhXetNghiemLichSu.setFont(UngDungPhongChu.NHO);
        btnKhamBenhXetNghiemLichSu.setBackground(Color.WHITE);
        btnKhamBenhXetNghiemLichSu.setFocusPainted(false);
        btnKhamBenhXetNghiemLichSu.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhXetNghiemLichSu.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(205, 215, 226), 1),
                new EmptyBorder(3, 8, 3, 8)
        ));
        btnKhamBenhXetNghiemLichSu.addActionListener(e -> openKhamBenhXetNghiemLichSuChiDinh());

        JButton btnKhamBenhXetNghiemBieuDo = new JButton(" Biểu Đồ", new BarChartIcon());
        btnKhamBenhXetNghiemBieuDo.setFont(UngDungPhongChu.NHO);
        btnKhamBenhXetNghiemBieuDo.setBackground(Color.WHITE);
        btnKhamBenhXetNghiemBieuDo.setFocusPainted(false);
        btnKhamBenhXetNghiemBieuDo.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhXetNghiemBieuDo.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(205, 215, 226), 1),
                new EmptyBorder(3, 8, 3, 8)
        ));
        btnKhamBenhXetNghiemBieuDo.addActionListener(e -> {
            String tongHop = daTaiXetNghiemCacChiDinh.isEmpty()
                    ? "Chưa có dữ liệu xét nghiệm để vẽ biểu đồ."
                    : "Số chỉ định xét nghiệm hiện có: " + daTaiXetNghiemCacChiDinh.size();
            JOptionPane.showMessageDialog(this, tongHop, "Biểu Đồ Xu Hướng Xét Nghiệm", JOptionPane.INFORMATION_MESSAGE);
        });

        pnlKhamBenhXetNghiemCongCuHop.add(btnKhamBenhXetNghiemLichSu);
        pnlKhamBenhXetNghiemCongCuHop.add(btnKhamBenhXetNghiemBieuDo);
        pnlKhamBenhXetNghiemNoiDung.add(pnlKhamBenhXetNghiemCongCuHop, BorderLayout.EAST);

        return pnlKhamBenhXetNghiemNoiDung;
    }

    // Hiển thị chỉ định lịch sử hộp thoại
    private void openKhamBenhXetNghiemLichSuChiDinh() {
        if (daTaiXetNghiemCacChiDinh.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Chưa có lịch sử chỉ định xét nghiệm cho lượt khám này.",
                    "Lịch Sử Xét Nghiệm", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        StringBuilder sb = new StringBuilder("Danh sách chỉ định xét nghiệm của lượt khám:\n");
        for (DichVuYeuCauDTO o : daTaiXetNghiemCacChiDinh) {
            sb.append("- ").append(formatDateTime(o.thoiDiemChiDinh()))
                    .append(": XN-").append(o.idChiDinh())
                    .append(" · ").append(o.tenDichVu())
                    .append(" (").append(formatOrderStatus(o.trangThai())).append(")\n");
        }
        JOptionPane.showMessageDialog(this, sb.toString(), "Lịch Sử Xét Nghiệm", JOptionPane.INFORMATION_MESSAGE);
    }

    // Dựng xét nghiệm bảng khung
    private JPanel buildLabTablePanel() {
        JPanel pnlKhamBenhXetNghiemNoiDung3 = new JPanel(new BorderLayout());
        pnlKhamBenhXetNghiemNoiDung3.setBackground(Color.WHITE);

        String[] cols = {"Tên Xét nghiệm", "SL", "Kết Quả", "Đơn Vị", "Loại Bệnh Phẩm"};
        moHinhBang = new DefaultTableModel(cols, 0) {
            // Kiểm tra ô trong bảng có cho phép sửa không
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        tblKhamBenhXetNghiemXetNghiem = new JTable(moHinhBang);
        tblKhamBenhXetNghiemXetNghiem.setFont(UngDungPhongChu.NHO);
        tblKhamBenhXetNghiemXetNghiem.setRowHeight(22);
        tblKhamBenhXetNghiemXetNghiem.setShowGrid(true);
        tblKhamBenhXetNghiemXetNghiem.setGridColor(new Color(230, 235, 243));
        tblKhamBenhXetNghiemXetNghiem.setSelectionBackground(new Color(214, 232, 255));
        tblKhamBenhXetNghiemXetNghiem.setSelectionForeground(new Color(15, 20, 25));

        JTableHeader thdKhamBenhXetNghiemTieuDe = tblKhamBenhXetNghiemXetNghiem.getTableHeader();
        thdKhamBenhXetNghiemTieuDe.setFont(UngDungPhongChu.NHO_DAM);
        thdKhamBenhXetNghiemTieuDe.setBackground(new Color(242, 246, 252));
        thdKhamBenhXetNghiemTieuDe.setForeground(new Color(30, 35, 45));
        thdKhamBenhXetNghiemTieuDe.setPreferredSize(new Dimension(800, 24));
        thdKhamBenhXetNghiemTieuDe.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 214, 226)));

        DefaultTableCellRenderer rdrKhamBenhXetNghiemTuyChinhBoVe = new DefaultTableCellRenderer() {
            // Hiển thị nội dung từng ô trong bảng
            @Override
            public Component getTableCellRendererComponent(JTable tblKhamBenhXetNghiemBang, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int col) {
                JLabel lblKhamBenhXetNghiemThongTin = (JLabel) super.getTableCellRendererComponent(tblKhamBenhXetNghiemBang, value, isSelected, hasFocus, row, col);
                Object dauTienCotGiaTri = tblKhamBenhXetNghiemBang.getValueAt(row, 0);
                boolean laNhom = dauTienCotGiaTri != null && dauTienCotGiaTri.toString().startsWith("GROUP:");

                if (laNhom) {
                    lblKhamBenhXetNghiemThongTin.setBackground(new Color(237, 243, 249));
                    if (dauTienCotGiaTri.toString().contains("[Chưa có chỉ định")
                            || dauTienCotGiaTri.toString().contains("[Không có phòng thực hiện]")) {
                        lblKhamBenhXetNghiemThongTin.setForeground(new Color(0, 102, 204));
                    } else {
                        lblKhamBenhXetNghiemThongTin.setForeground(new Color(25, 40, 60));
                    }
                    lblKhamBenhXetNghiemThongTin.setFont(UngDungPhongChu.NHO_DAM);
                    if (col == 0) {
                        lblKhamBenhXetNghiemThongTin.setText(" " + dauTienCotGiaTri.toString().substring(6));
                        lblKhamBenhXetNghiemThongTin.setHorizontalAlignment(SwingConstants.LEFT);
                    } else if (col == 4) {
                        lblKhamBenhXetNghiemThongTin.setText("^ ");
                        lblKhamBenhXetNghiemThongTin.setHorizontalAlignment(SwingConstants.RIGHT);
                    } else {
                        lblKhamBenhXetNghiemThongTin.setText("");
                    }
                } else {
                    if (isSelected) {
                        lblKhamBenhXetNghiemThongTin.setBackground(new Color(214, 232, 255));
                        lblKhamBenhXetNghiemThongTin.setForeground(new Color(15, 20, 25));
                    } else {
                        lblKhamBenhXetNghiemThongTin.setBackground(Color.WHITE);
                        lblKhamBenhXetNghiemThongTin.setForeground(new Color(30, 35, 45));
                    }
                    lblKhamBenhXetNghiemThongTin.setFont(UngDungPhongChu.NHO);
                    if (col == 1) {
                        lblKhamBenhXetNghiemThongTin.setHorizontalAlignment(SwingConstants.CENTER);
                    } else {
                        lblKhamBenhXetNghiemThongTin.setHorizontalAlignment(SwingConstants.LEFT);
                        if (col == 2 && value != null && value.toString().contains("(Chưa thực hiện")) {
                            lblKhamBenhXetNghiemThongTin.setForeground(new Color(120, 125, 135));
                        }
                    }
                }
                return lblKhamBenhXetNghiemThongTin;
            }
        };

        for (int i = 0; i < tblKhamBenhXetNghiemXetNghiem.getColumnCount(); i++) {
            tblKhamBenhXetNghiemXetNghiem.getColumnModel().getColumn(i).setCellRenderer(rdrKhamBenhXetNghiemTuyChinhBoVe);
        }

        tblKhamBenhXetNghiemXetNghiem.getColumnModel().getColumn(0).setPreferredWidth(520);
        tblKhamBenhXetNghiemXetNghiem.getColumnModel().getColumn(1).setPreferredWidth(40);
        tblKhamBenhXetNghiemXetNghiem.getColumnModel().getColumn(1).setMaxWidth(50);
        tblKhamBenhXetNghiemXetNghiem.getColumnModel().getColumn(2).setPreferredWidth(140);
        tblKhamBenhXetNghiemXetNghiem.getColumnModel().getColumn(3).setPreferredWidth(60);
        tblKhamBenhXetNghiemXetNghiem.getColumnModel().getColumn(4).setPreferredWidth(120);

        JScrollPane scrKhamBenhXetNghiemCuon = new JScrollPane(tblKhamBenhXetNghiemXetNghiem);
        scrKhamBenhXetNghiemCuon.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, new Color(205, 214, 226)));
        scrKhamBenhXetNghiemCuon.getViewport().setBackground(Color.WHITE);

        pnlKhamBenhXetNghiemThongBaoNhanhBangThongBao = new JPanel(new BorderLayout());
        pnlKhamBenhXetNghiemThongBaoNhanhBangThongBao.setBackground(Color.BLACK);
        lblKhamBenhXetNghiemToast = new JLabel("", SwingConstants.CENTER);
        lblKhamBenhXetNghiemToast.setFont(UngDungPhongChu.THAN_DAM);
        lblKhamBenhXetNghiemToast.setForeground(Color.WHITE);
        pnlKhamBenhXetNghiemThongBaoNhanhBangThongBao.add(lblKhamBenhXetNghiemToast, BorderLayout.CENTER);
        pnlKhamBenhXetNghiemThongBaoNhanhBangThongBao.setVisible(false);

        JLayeredPane lypKhamBenhXetNghiemPhanLop = new JLayeredPane() {
            // Thực hiện bố cục
            @Override
            public void doLayout() {
                scrKhamBenhXetNghiemCuon.setBounds(0, 0, getWidth(), getHeight());
                int bangThongBaoY = Math.min(220, Math.max(80, getHeight() / 2 - 14));
                pnlKhamBenhXetNghiemThongBaoNhanhBangThongBao.setBounds(0, bangThongBaoY, getWidth(), 28);
            }
        };
        lypKhamBenhXetNghiemPhanLop.add(scrKhamBenhXetNghiemCuon, JLayeredPane.DEFAULT_LAYER);
        lypKhamBenhXetNghiemPhanLop.add(pnlKhamBenhXetNghiemThongBaoNhanhBangThongBao, JLayeredPane.PALETTE_LAYER);

        pnlKhamBenhXetNghiemNoiDung3.add(lypKhamBenhXetNghiemPhanLop, BorderLayout.CENTER);
        return pnlKhamBenhXetNghiemNoiDung3;
    }

    // Dựng thao tác phần chân khung
    private JPanel buildActionFooterPanel() {
        JPanel pnlKhamBenhXetNghiemChanTrang = new JPanel(new BorderLayout());
        pnlKhamBenhXetNghiemChanTrang.setBackground(Color.WHITE);
        pnlKhamBenhXetNghiemChanTrang.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(215, 222, 232)));
        pnlKhamBenhXetNghiemChanTrang.setPreferredSize(new Dimension(800, 36));

        JPanel pnlKhamBenhXetNghiemTraiHop = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        pnlKhamBenhXetNghiemTraiHop.setBackground(Color.WHITE);
        JButton btnKhamBenhXetNghiemBatTat = new JButton("I");
        btnKhamBenhXetNghiemBatTat.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnKhamBenhXetNghiemBatTat.setPreferredSize(new Dimension(24, 24));
        btnKhamBenhXetNghiemBatTat.setMargin(new Insets(0, 0, 0, 0));
        btnKhamBenhXetNghiemBatTat.setBackground(Color.WHITE);
        btnKhamBenhXetNghiemBatTat.setFocusPainted(false);
        pnlKhamBenhXetNghiemTraiHop.add(btnKhamBenhXetNghiemBatTat);
        pnlKhamBenhXetNghiemChanTrang.add(pnlKhamBenhXetNghiemTraiHop, BorderLayout.WEST);

        pnlKhamBenhXetNghiemPhaiHanhDongHop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        pnlKhamBenhXetNghiemPhaiHanhDongHop.setBackground(Color.WHITE);
        updateFooterButtons(false);
        pnlKhamBenhXetNghiemChanTrang.add(pnlKhamBenhXetNghiemPhaiHanhDongHop, BorderLayout.EAST);
        return pnlKhamBenhXetNghiemChanTrang;
    }

    // Cập nhật phần chân các nút bấm
    private void updateFooterButtons(boolean canceled) {
        pnlKhamBenhXetNghiemPhaiHanhDongHop.removeAll();

        JButton btnKhamBenhXetNghiemChiDinhSuaPhieu = new JButton(" Chỉ Định / Sửa Phiếu", new EditPencilIcon());
        styleButton(btnKhamBenhXetNghiemChiDinhSuaPhieu);
        lichSuBoBaoVe.protect(btnKhamBenhXetNghiemChiDinhSuaPhieu);
        btnKhamBenhXetNghiemChiDinhSuaPhieu.addActionListener(e -> {
            if (batChinhSuaChiDinhHamGoiLai != null) {
                batChinhSuaChiDinhHamGoiLai.run();
            } else {
                Window cuaSo = SwingUtilities.getWindowAncestor(this);
                new ChiDinhDichVuHopThoai(cuaSo).setVisible(true);
            }
        });
        pnlKhamBenhXetNghiemPhaiHanhDongHop.add(btnKhamBenhXetNghiemChiDinhSuaPhieu);

        JButton btnKhamBenhXetNghiemPhieuChiDinh2 = new JButton(" Phiếu Chỉ Định (F2)", new PrinterIcon());
        styleButton(btnKhamBenhXetNghiemPhieuChiDinh2);
        btnKhamBenhXetNghiemPhieuChiDinh2.addActionListener(e -> openKhamBenhXetNghiemHopThoaiInChiDinh());
        pnlKhamBenhXetNghiemPhaiHanhDongHop.add(btnKhamBenhXetNghiemPhieuChiDinh2);

        JButton btnKhamBenhXetNghiemPhieuKetQua3 = new JButton(" Phiếu Kết Quả (F3)", new PrinterIcon());
        styleButton(btnKhamBenhXetNghiemPhieuKetQua3);
        btnKhamBenhXetNghiemPhieuKetQua3.addActionListener(e -> openKhamBenhXetNghiemHopThoaiInKetQua());
        pnlKhamBenhXetNghiemPhaiHanhDongHop.add(btnKhamBenhXetNghiemPhieuKetQua3);

        if (!canceled && hienTaiMaChiDinh > 0) {
            JButton btnKhamBenhXetNghiemHuyGuiPhieu = new JButton(" Hủy Gửi Phiếu", new RedCrossIcon());
            styleButton(btnKhamBenhXetNghiemHuyGuiPhieu);
            lichSuBoBaoVe.protect(btnKhamBenhXetNghiemHuyGuiPhieu);
        btnKhamBenhXetNghiemHuyGuiPhieu.addActionListener(e -> cancelKhamBenhXetNghiemChiDinhHienTai());
            pnlKhamBenhXetNghiemPhaiHanhDongHop.add(btnKhamBenhXetNghiemHuyGuiPhieu);
        }

        pnlKhamBenhXetNghiemPhaiHanhDongHop.revalidate();
        pnlKhamBenhXetNghiemPhaiHanhDongHop.repaint();
    }

    // Xử lý hủy hiện tại chỉ định
    private void cancelKhamBenhXetNghiemChiDinhHienTai() {
        if (lichSuBoBaoVe.isReadOnly()) return;
        if (hienTaiMaChiDinh <= 0 && hienTaiNhomCacChiDinh.isEmpty()) return;

        int dongDangChon = tblKhamBenhXetNghiemXetNghiem != null ? tblKhamBenhXetNghiemXetNghiem.getSelectedRow() : -1;
        int daChonMaChiDinh = (dongDangChon >= 0 && dongDangChon < bangDongChiDinhCacMa.size())
                ? bangDongChiDinhCacMa.get(dongDangChon) : 0;

        boolean nhomNhieuChiDinh = hienTaiNhomCacChiDinh.size() > 1;
        List<String> tuyChon = new ArrayList<>();
        if (nhomNhieuChiDinh) {
            tuyChon.add("Hủy toàn bộ phiếu (" + hienTaiNhomCacChiDinh.size() + " dịch vụ)");
            if (daChonMaChiDinh > 0) {
                tuyChon.add("Chỉ hủy dòng đang chọn");
            }
            if (batChinhSuaChiDinhHamGoiLai != null) {
                tuyChon.add("Hủy & Chọn lại dịch vụ");
            }
        } else {
            tuyChon.add("Hủy phiếu");
            if (batChinhSuaChiDinhHamGoiLai != null) {
                tuyChon.add("Hủy & Chọn lại dịch vụ");
            }
        }
        tuyChon.add("Đóng");

        int luaChon = JOptionPane.showOptionDialog(
                this,
                nhomNhieuChiDinh
                        ? "Phiếu xét nghiệm XN-" + hienTaiMaChiDinh + " hiện có " + hienTaiNhomCacChiDinh.size()
                        + " dịch vụ. Bác sĩ muốn hủy như thế nào?"
                        : "Bạn có chắc chắn muốn hủy phiếu xét nghiệm XN-" + hienTaiMaChiDinh + " không?",
                "Xác Nhận Hủy Gửi Phiếu Xét Nghiệm",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.WARNING_MESSAGE,
                null,
                tuyChon.toArray(),
                tuyChon.get(tuyChon.size() - 1));

        if (luaChon < 0 || luaChon >= tuyChon.size() - 1) {
            return;
        }
        String nhanDaChon = tuyChon.get(luaChon);
        boolean dongHuyDuyNhat = "Chỉ hủy dòng đang chọn".equals(nhanDaChon);
        boolean moLaiChiDinhManHinh = "Hủy & Chọn lại dịch vụ".equals(nhanDaChon);

        List<Integer> dichChiDinhCacMa = resolveTargetOrderIdsForCancel(!dongHuyDuyNhat, dongDangChon);
        if (dichChiDinhCacMa.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Các dịch vụ được chọn đều đã có kết quả hoặc đã hủy trước đó.",
                    "Không thể hủy phiếu", JOptionPane.WARNING_MESSAGE);
            return;
        }

        PhanQuyenNguCanh auth = KhamBenhPhienNguCanh.current();
        if (auth == null || cacDichVuThanhVien == null || cacDichVuThanhVien.cancelServiceOrder() == null) {
            JOptionPane.showMessageDialog(this,
                    "Phiên làm việc không hợp lệ hoặc dịch vụ hủy chưa sẵn sàng.",
                    "Không thể hủy phiếu", JOptionPane.ERROR_MESSAGE);
            return;
        }
        KiemToanTacNhanNguCanh nguoiThucHien = createActorContext(auth);
        new SwingWorker<CancelBatchOutcome, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected CancelBatchOutcome doInBackground() {
                int soLuongDaHuy = 0;
                List<String> cacLoiDaBoQua = new ArrayList<>();
                for (int maChiDinh : dichChiDinhCacMa) {
                    CancelDichVuYeuCauCommand cmd = new CancelDichVuYeuCauCommand(
                            maChiDinh, "Hủy theo yêu cầu của bác sĩ", auth, nguoiThucHien);
                    KetQua<CancelDichVuYeuCauBienNhan> res = cacDichVuThanhVien.cancelServiceOrder().handle(cmd);
                    if (res != null && res.isSuccess()) {
                        soLuongDaHuy++;
                    } else {
                        String err = res == null ? "Không nhận được phản hồi"
                                : res.getError().map(e -> e.thongDiep()).orElse("Không thể hủy mã #" + maChiDinh);
                        cacLoiDaBoQua.add("XN-" + maChiDinh + ": " + err);
                    }
                }
                return new CancelBatchOutcome(soLuongDaHuy, cacLoiDaBoQua);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    CancelBatchOutcome ketQua = get();
                    if (ketQua.canceledCount == 0) {
                        JOptionPane.showMessageDialog(KhamBenhXetNghiemThe.this,
                                ketQua.errors.isEmpty() ? "Không thể hủy phiếu." : String.join("\n", ketQua.errors),
                                "Không thể hủy phiếu", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    lblKhamBenhXetNghiemToast.setText("Đã hủy " + ketQua.canceledCount + " chỉ định xét nghiệm thành công !");
                    pnlKhamBenhXetNghiemThongBaoNhanhBangThongBao.setVisible(true);
                    if (!ketQua.errors.isEmpty()) {
                        JOptionPane.showMessageDialog(KhamBenhXetNghiemThe.this,
                                "Đã hủy " + ketQua.canceledCount + " dịch vụ.\nMột số dịch vụ không thể hủy:\n"
                                        + String.join("\n", ketQua.errors),
                                "Thông báo hủy một phần", JOptionPane.WARNING_MESSAGE);
                    }
                    loadKhamBenhXetNghiemTheoLuotKham(hienTaiMaLuotKham);
                    if (batCacChiDinhDaDoiHamGoiLai != null) {
                        batCacChiDinhDaDoiHamGoiLai.run();
                    }
                    if (moLaiChiDinhManHinh && batChinhSuaChiDinhHamGoiLai != null) {
                        batChinhSuaChiDinhHamGoiLai.run();
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(KhamBenhXetNghiemThe.this,
                            "Hủy phiếu thất bại. Dữ liệu được giữ nguyên.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    /** Xác định danh sách mã chỉ định (`orderId`) hợp lệ để hủy (bỏ qua dòng đã có kết quả hoặc đã hủy). */
    public List<Integer> resolveTargetOrderIdsForCancel(boolean cancelWholeGroup, int selectedTableRow) {
        if (!cancelWholeGroup) {
            int dongMaChiDinh = (selectedTableRow >= 0 && selectedTableRow < bangDongChiDinhCacMa.size())
                    ? bangDongChiDinhCacMa.get(selectedTableRow) : 0;
            if (dongMaChiDinh > 0) {
                for (DichVuYeuCauDTO o : hienTaiNhomCacChiDinh) {
                    if (o.idChiDinh() == dongMaChiDinh && isCancelableStatus(o.trangThai())) {
                        return List.of(dongMaChiDinh);
                    }
                }
            }
            return List.of();
        }
        List<Integer> ids = new ArrayList<>();
        for (DichVuYeuCauDTO o : hienTaiNhomCacChiDinh) {
            if (o != null && o.idChiDinh() > 0 && isCancelableStatus(o.trangThai())) {
                ids.add(o.idChiDinh());
            }
        }
        if (ids.isEmpty() && hienTaiMaChiDinh > 0 && hienTaiNhomCacChiDinh.isEmpty()) {
            ids.add(hienTaiMaChiDinh);
        }
        return ids;
    }

    // Kiểm tra xem có phải cancelable trạng thái
    private static boolean isCancelableStatus(String status) {
        if (status == null || status.isBlank()) {
            return true;
        }
        String chuanHoa = status.trim().toUpperCase(Locale.ROOT);
        return !"DA_HUY".equals(chuanHoa) && !"DA_CO_KET_QUA".equals(chuanHoa);
    }

    private record CancelBatchOutcome(int canceledCount, List<String> errors) {}

    // Định kiểu giao diện nút bấm
    private void styleButton(JButton btnKhamBenhXetNghiemThaoTac) {
        btnKhamBenhXetNghiemThaoTac.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhXetNghiemThaoTac.setBackground(Color.WHITE);
        btnKhamBenhXetNghiemThaoTac.setFocusPainted(false);
        btnKhamBenhXetNghiemThaoTac.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhXetNghiemThaoTac.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(3, 8, 3, 8)
        ));
    }

    // Dựng lâm sàng chỉ định dữ liệu
    public ClinicalOrderData buildClinicalOrderData() {
        List<DichVuYeuCauDTO> nguonCacChiDinh = !daTaiLuotKhamClsCacChiDinh.isEmpty()
                ? daTaiLuotKhamClsCacChiDinh : daTaiXetNghiemCacChiDinh;
        return PhieuChiDinhCanLamSangXemTruocKhung.fromVisitOrders(benhNhanNguCanh, nguonCacChiDinh, null);
    }

    // Mở lâm sàng chỉ định in hộp thoại
    public void openKhamBenhXetNghiemHopThoaiInChiDinh() {
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        new PhieuChiDinhCanLamSangInHopThoai(chuSoHuu, buildClinicalOrderData()).setVisible(true);
    }

    // Dựng xét nghiệm kết quả phiếu dữ liệu
    public LabResultSlipData buildLabResultSlipData() {
        List<DichVuYeuCauDTO> nguonCacChiDinh = !hienTaiNhomCacChiDinh.isEmpty()
                ? hienTaiNhomCacChiDinh : daTaiXetNghiemCacChiDinh;
        String maChiDinh2 = lblKhamBenhXetNghiemMaPhieu != null ? lblKhamBenhXetNghiemMaPhieu.getText() : "";
        String tenBacSi = lblKhamBenhXetNghiemNguoiChiDinh != null ? lblKhamBenhXetNghiemNguoiChiDinh.getText() : "";
        String tenPhongKham = lblKhamBenhXetNghiemNoiChiDinh != null ? lblKhamBenhXetNghiemNoiChiDinh.getText() : "";
        String chanDoan = lblKhamBenhXetNghiemChanDoan != null ? lblKhamBenhXetNghiemChanDoan.getText() : "";
        return KetQuaXetNghiemXemTruocKhung.fromVisitOrders(
                benhNhanNguCanh, nguonCacChiDinh, maChiDinh2, tenBacSi, tenPhongKham, chanDoan);
    }

    // Mở xét nghiệm kết quả in hộp thoại
    public void openKhamBenhXetNghiemHopThoaiInKetQua() {
        LabResultSlipData duLieu = buildLabResultSlipData();
        if (duLieu == null || duLieu.rows() == null || duLieu.rows().isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Chưa có phiếu kết quả xét nghiệm để in.",
                    "In Phiếu Kết Quả Xét Nghiệm", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        new KetQuaXetNghiemInHopThoai(chuSoHuu, duLieu).setVisible(true);
    }

    // Kiểm tra xem có phải chỉ định canceled
    public boolean isOrderCanceled() {
        return daHuyThanhVien2;
    }

    // Thêm phần đầu dòng
    private void addHeaderRow(JPanel pnlKhamBenhXetNghiemKhung, GridBagConstraints c, int row,
                              String l1, JComponent cmpKhamBenhXetNghiemV1, int span1,
                              String l2, JComponent cmpKhamBenhXetNghiemV2, int span2,
                              String l3, JComponent cmpKhamBenhXetNghiemV3, int span3) {
        c.gridy = row;
        int col = 0;

        String[] cacNhan = {l1, l2, l3};
        JComponent[] vals = {cmpKhamBenhXetNghiemV1, cmpKhamBenhXetNghiemV2, cmpKhamBenhXetNghiemV3};
        int[] cacDoan = {span1, span2, span3};

        for (int i = 0; i < 3; i++) {
            if (cacNhan[i] == null || vals[i] == null) continue;
            c.gridx = col++;
            c.gridwidth = 1;
            c.weightx = 0;
            JLabel lblKhamBenhXetNghiemThongTin3 = new JLabel(cacNhan[i]);
            lblKhamBenhXetNghiemThongTin3.setFont(UngDungPhongChu.NHO);
            lblKhamBenhXetNghiemThongTin3.setForeground(new Color(30, 30, 30));
            pnlKhamBenhXetNghiemKhung.add(lblKhamBenhXetNghiemThongTin3, c);

            c.gridx = col;
            c.gridwidth = cacDoan[i];
            c.weightx = cacDoan[i] >= 3 ? 0.6 : 0.3;
            pnlKhamBenhXetNghiemKhung.add(vals[i], c);
            col += cacDoan[i];
        }
    }

    // Tạo underline giá trị
    private JLabel createUnderlineValue(String text) {
        JLabel lblKhamBenhXetNghiemThongTin2 = new JLabel(text);
        lblKhamBenhXetNghiemThongTin2.setFont(UngDungPhongChu.NHO);
        lblKhamBenhXetNghiemThongTin2.setForeground(new Color(18, 45, 130));
        lblKhamBenhXetNghiemThongTin2.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(185, 195, 210)));
        return lblKhamBenhXetNghiemThongTin2;
    }

    // Lấy đang chọn phiếu thẻ
    public JPanel getSelectedTicketCard() {
        return pnlKhamBenhXetNghiemDaChonPhieuThe;
    }

    // Lấy bảng mô hình dữ liệu cho kiểm thử
    public DefaultTableModel getTableModelForTest() {
        return moHinhBang;
    }

    // Lấy phần đầu chỉ định mã cho kiểm thử
    public String getHeaderOrderCodeForTest() {
        return lblKhamBenhXetNghiemMaPhieu != null ? lblKhamBenhXetNghiemMaPhieu.getText() : "";
    }

    // Lấy phiếu thẻ số lượng cho kiểm thử
    public int getTicketCardCountForTest() {
        return pnlKhamBenhXetNghiemPhieuDanhSach != null ? pnlKhamBenhXetNghiemPhieuDanhSach.getComponentCount() : 0;
    }

    // Áp dụng loaded các chỉ định cho kiểm thử
    void applyLoadedOrdersForTest(List<DichVuYeuCauDTO> orders) {
        applyLoadedOrders(orders);
    }

    // =========================================================================
    // VECTOR ICONS
    // =========================================================================

    public static class PrinterIcon implements Icon {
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

    public static class RedCrossIcon implements Icon {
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

    public static class HistoryClockIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 15; }
        @Override public int getIconHeight() { return 15; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0, 110, 200));
            g2.drawOval(x + 1, y + 1, 12, 12);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 7, y + 4, x + 7, y + 7);
            g2.drawLine(x + 7, y + 7, x + 10, y + 7);
            g2.dispose();
        }
    }

    public static class BarChartIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 16; }
        @Override public int getIconHeight() { return 14; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(245, 175, 35));
            g2.fillRect(x + 1, y + 6, 3, 7);
            g2.setColor(new Color(30, 130, 220));
            g2.fillRect(x + 6, y + 2, 3, 11);
            g2.setColor(new Color(230, 50, 50));
            g2.fillRect(x + 11, y + 4, 3, 9);
            g2.dispose();
        }
    }

    public static class EditPencilIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 15; }
        @Override public int getIconHeight() { return 15; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0, 102, 204));
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 3, y + 11, x + 10, y + 4);
            g2.drawLine(x + 4, y + 12, x + 11, y + 5);
            g2.drawLine(x + 2, y + 13, x + 4, y + 12);
            g2.drawLine(x + 2, y + 13, x + 3, y + 11);
            g2.drawLine(x + 10, y + 4, x + 12, y + 2);
            g2.drawLine(x + 11, y + 5, x + 13, y + 3);
            g2.dispose();
        }
    }

    public static class CheckmarkSendIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 15; }
        @Override public int getIconHeight() { return 15; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(40, 150, 70));
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 2, y + 8, x + 6, y + 12);
            g2.drawLine(x + 6, y + 12, x + 13, y + 3);
            g2.dispose();
        }
    }
}

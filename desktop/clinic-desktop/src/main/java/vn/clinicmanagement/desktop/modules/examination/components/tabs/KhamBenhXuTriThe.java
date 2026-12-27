package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import vn.clinicmanagement.application.examination.handler.HangDoiKhamBenhHandler;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.PhieuKhamVaoVienInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.PhieuKhamVaoVienXemTruocKhung;
import vn.clinicmanagement.desktop.modules.print.khambenh.xutri.InPhieuChiDinhChuyenTuyen;
import vn.clinicmanagement.desktop.modules.print.khambenh.xutri.PhieuChuyenPhongKhamInHopThoai;


import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.examination.add.AddChanDoanCommand;
import vn.clinicmanagement.application.examination.complete.CompleteKhamCommand;
import vn.clinicmanagement.application.examination.transfer.TransferLuotKhamCommand;
import vn.clinicmanagement.application.examination.update.UpdateEMRLamSangRecordCommand;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.desktop.modules.examination.components.dialogs.ThongTinRaVienHopThoai;
import vn.clinicmanagement.desktop.modules.examination.components.dialogs.ChonDanhMucIcdHopThoai;
import vn.clinicmanagement.desktop.modules.examination.components.dialogs.ChanDoanBenhKemTheoHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.xutri.PhieuHenTaiKhamInHopThoai;
import vn.clinicmanagement.domain.common.enums.HinhThucDieuTri;
import vn.clinicmanagement.domain.common.enums.HuongXuTri;
import vn.clinicmanagement.domain.common.enums.KetQuaDieuTri;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.ChanDoan;
import vn.clinicmanagement.domain.examination.ICD;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.examination.TransferLyDoMa;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.facility.Khoa;

import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import javax.swing.*;
import java.util.function.Consumer;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Giao diện tab "Xử Trí" trong phân hệ Khám Bệnh.
 * Khớp 100% chi tiết trong ảnh chụp thực tế media_1793373144739_058baf99.png:
 * 1. Khung trên bên trái:
 *    - Tiêu đề: "Chẩn đoán xác định" (trái), link xanh "Chọn chẩn đoán" (phải)
 *    - Ô nhập đa dòng text area lớn viền mảnh
 * 2. Khung trên bên phải:
 *    - Hàng 1: "Bệnh chính - ICD10" -> Ô mã ICD10 (A02), Ô tên bệnh (Nhiễm salmonella khác) có nút tìm kiếm/xổ
 *    - Hàng 2: "Bệnh kèm theo - ICD10" -> Tiêu đề và link xanh "Cập nhật chẩn đoán"
 *    - Danh sách bệnh kèm theo: Dòng 1 chọn nổi bật nền xanh đậm (A02 - Nhiễm salmonella khác)
 *    - Cột nút thao tác bên phải: Nút "Bệnh kèm Theo" với biểu tượng sổ bệnh án, nút tài liệu
 * 3. Khung dưới:
 *    - Hàng 1: Thời gian xử trí ( :   /  /     ▾), Kết quả điều trị (Combobox ▾)
 *    - Hàng 2: Hình thức xử trí (Combobox ▾)
 *    - Hàng 3: Lời dặn của bác sĩ -> Text area lớn
 *    - Nút [💾 Lưu] góc phải dưới cùng
 */
public class KhamBenhXuTriThe extends JPanel {
    private final LichSuThaoTacBaoVe lichSuBoBaoVe = new LichSuThaoTacBaoVe();

    public void setHistoryReadOnly(boolean value) { lichSuBoBaoVe.setReadOnly(value); }


    private JTextArea txaKhamBenhXuTriChanDoanXacDinh;
    private JTextField txtKhamBenhXuTriMaICDChinh;
    private JTextField txtKhamBenhXuTriTenICDChinh;
    private DefaultListModel<String> moHinhPhuIcd;
    private JList<String> cmpKhamBenhXuTriPhuICD;
    private JTextArea txaKhamBenhXuTriTrieuChung;
    private JTextArea txaKhamBenhXuTriKhamLamSang;
    private JTextField txtKhamBenhXuTriThoiGianXuTri;
    private JTextField txtKhamBenhXuTriNgayHenTaiKham;
    private JTextField txtKhamBenhXuTriSoNgayTaiKham;
    private LocalDate ngayDaChonTaiKham;
    private boolean dangCapNhatTaiKhamCacTruong = false;
    private boolean hopThoaiAnXuTri = false;
    private Runnable batXuTriDaLuuHamGoiLai;
    private JComboBox<String> cmpKhamBenhXuTriKetQuaDieuTri;
    private JComboBox<String> cmpKhamBenhXuTriHinhThucXuTri;
    private JPanel pnlKhamBenhXuTriKhoaDieuTri;
    private static final String CU_TAI_LIEU = "Cấp giấy tờ (đã lưu)";
    private static final String CU_THEO_DOI = "Theo dõi tại phòng khám (đã lưu)";
    private JPanel pnlKhamBenhXuTriInstructionsKhoangTrong;
    private JLabel lblKhamBenhXuTriKhoa;
    private final List<Khoa> dieuTriCacKhoa = new ArrayList<>();
    private JPanel pnlKhamBenhXuTriReferral;
    private JTextField txtKhamBenhXuTriReferralDestination;
    private JTextField txtKhamBenhXuTriReferralReason;
    private boolean dangLuuXuTri;
    private boolean dangTaiLuotKhamChiTiet;
    private int luotKhamChiTietTheHe;
    private String ketQuaTruocTuVong;
    private boolean daApDungKetQuaTuVong;
    private int khoaTaiTheHe;
    private JComboBox<String> cmpKhamBenhXuTriKhoaDieuTri;
    private final List<PhongKham> tuyChonChuyenPhong = new ArrayList<>();
    private JTextArea txaKhamBenhXuTriLoiDanBacSi;
    private JButton btnKhamBenhXuTriLuu;
    private JLabel lblKhamBenhXuTriLuuTrangThai;

    private final KhamBenhCompositionRoot.Services cacDichVuThanhVien;
    private int hienTaiMaLuotKham;
    private int hienTaiMaBacSi;
    private Integer hienTaiMaPhong;
    private boolean hienTaiLuotKhamDaHoanTat = false;
    private boolean hienTaiLuotKhamEmrDaKhoa = false;
    private boolean hienTaiLuotKhamDaHuy = false;

    public KhamBenhXuTriThe() {
        this(resolveDefaultServices());
    }

    public KhamBenhXuTriThe(KhamBenhCompositionRoot.Services services) {
        this.cacDichVuThanhVien = services != null ? services : resolveDefaultServices();
        initUI();
    }

    // Xác định mặc định các dịch vụ
    private static KhamBenhCompositionRoot.Services resolveDefaultServices() {
        try {
            return KhamBenhCompositionRoot.createDefault();
        } catch (Exception ex) {
            return null;
        }
    }

    // Gán lượt khám ngữ cảnh
    public void setVisitContext(int visitId, int doctorId) {
        setVisitContext(visitId, doctorId, null);
    }

    public void setVisitContext(int visitId, int doctorId, Consumer<LuotKham> clinicalDetail) {
        boolean luotKhamDaDoi = this.hienTaiMaLuotKham != visitId;
        this.hienTaiMaLuotKham = visitId;
        this.hienTaiMaBacSi = doctorId;
        if (txtKhamBenhXuTriThoiGianXuTri != null) {
            txtKhamBenhXuTriThoiGianXuTri.setText(LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")));
        }
        if (luotKhamDaDoi) {
            hienTaiMaPhong = null;
            hienTaiLuotKhamDaHoanTat = false;
            hienTaiLuotKhamEmrDaKhoa = false;
            hienTaiLuotKhamDaHuy = false;
            updateSaveButtonState();
            setReexamDate(null);
            if (moHinhPhuIcd != null) moHinhPhuIcd.clear();
            if (txaKhamBenhXuTriTrieuChung != null) {
                txaKhamBenhXuTriTrieuChung.setText("Triệu chứng ...");
                txaKhamBenhXuTriTrieuChung.setForeground(new Color(120, 130, 145));
            }
            if (txaKhamBenhXuTriKhamLamSang != null) {
                txaKhamBenhXuTriKhamLamSang.setText("Khám lâm sàng ...");
                txaKhamBenhXuTriKhamLamSang.setForeground(new Color(120, 130, 145));
            }
            daApDungKetQuaTuVong = false;
            ketQuaTruocTuVong = null;
            if (cmpKhamBenhXuTriHinhThucXuTri != null) cmpKhamBenhXuTriHinhThucXuTri.removeItem(CU_TAI_LIEU);
            if (txtKhamBenhXuTriReferralDestination != null) txtKhamBenhXuTriReferralDestination.setText("");
            if (txtKhamBenhXuTriReferralReason != null) txtKhamBenhXuTriReferralReason.setText("");
            hopThoaiAnXuTri = true;
            try {
                if (cmpKhamBenhXuTriKetQuaDieuTri != null) cmpKhamBenhXuTriKetQuaDieuTri.setSelectedItem("Không thay đổi");
                if (cmpKhamBenhXuTriHinhThucXuTri != null) cmpKhamBenhXuTriHinhThucXuTri.setSelectedItem("Cấp toa cho về");
                if (txaKhamBenhXuTriLoiDanBacSi != null) txaKhamBenhXuTriLoiDanBacSi.setText("Cấp toa cho về");
            } finally {
                hopThoaiAnXuTri = false;
            }
        }
        loadVisitDetailFromDatabase(visitId, clinicalDetail);
    }

    // Tải lượt khám chi tiết từ database
    private void loadVisitDetailFromDatabase(int visitId, Consumer<LuotKham> clinicalDetail) {
        int theHe = ++luotKhamChiTietTheHe;
        dangTaiLuotKhamChiTiet = visitId > 0 && cacDichVuThanhVien != null && cacDichVuThanhVien.examQueue() != null;
        cmpKhamBenhXuTriHinhThucXuTri.setEnabled(!dangTaiLuotKhamChiTiet);
        updateSaveButtonState();
        if (!dangTaiLuotKhamChiTiet) return;
        var auth = KhamBenhPhienNguCanh.current();
        new SwingWorker<java.util.Optional<LuotKham>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected java.util.Optional<LuotKham> doInBackground() {
                try {
                    return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue())).getChiTietLuotKham(visitId);
                } catch (Exception ex) {
                    return java.util.Optional.empty();
                }
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (visitId != hienTaiMaLuotKham || theHe != luotKhamChiTietTheHe) return;
                try {
                    if (!java.util.Objects.equals(auth, KhamBenhPhienNguCanh.current())) return;
                    get().ifPresent(visit -> {
                        applyVisitDetail(visit);
                        if (clinicalDetail != null) clinicalDetail.accept(visit);
                    });
                } catch (Exception ignored) {
                } finally {
                    dangTaiLuotKhamChiTiet = false;
                    cmpKhamBenhXuTriHinhThucXuTri.setEnabled(true);
                    updateSaveButtonState();
                }
            }
        }.execute();
    }

    /** Nạp dữ liệu xử trí, lâm sàng và bệnh kèm theo đã lưu của `LuotKham` lên tab Xử Trí. */
    public void applyVisitDetail(LuotKham visit) {
        if (visit == null) return;
        hienTaiMaPhong = visit.getMaPhongKham();
        if (visit.getChanDoans() != null && moHinhPhuIcd != null) {
            moHinhPhuIcd.clear();
            for (ChanDoan cd : visit.getChanDoans()) {
                if (cd == null || cd.isDeleted()) continue;
                if ("KEM_THEO".equalsIgnoreCase(cd.getLoaiChanDoan()) && !cd.isLaChinh()) {
                    String ma2 = cd.getIcd() != null && cd.getIcd().getMaICD() != null ? cd.getIcd().getMaICD().trim() : "";
                    String vanBan = cd.getChanDoanText() != null ? cd.getChanDoanText().trim() : "";
                    String hienThi = !ma2.isEmpty() && !vanBan.isEmpty() ? ma2 + " - " + vanBan : vanBan;
                    if (!hienThi.isEmpty() && !moHinhPhuIcd.contains(hienThi)) {
                        moHinhPhuIcd.addElement(hienThi);
                    }
                }
            }
            if (moHinhPhuIcd.getSize() > 0 && cmpKhamBenhXuTriPhuICD != null) {
                cmpKhamBenhXuTriPhuICD.setSelectedIndex(0);
            }
        }
        if (txaKhamBenhXuTriTrieuChung != null && visit.getQuaTrinhBenhLy() != null && !visit.getQuaTrinhBenhLy().isBlank()) {
            txaKhamBenhXuTriTrieuChung.setText(visit.getQuaTrinhBenhLy().trim());
            txaKhamBenhXuTriTrieuChung.setForeground(new Color(25, 30, 40));
        }
        if (txaKhamBenhXuTriKhamLamSang != null && visit.getKhamBoPhan() != null && !visit.getKhamBoPhan().isBlank()) {
            txaKhamBenhXuTriKhamLamSang.setText(visit.getKhamBoPhan().trim());
            txaKhamBenhXuTriKhamLamSang.setForeground(new Color(25, 30, 40));
        }
        if (txtKhamBenhXuTriThoiGianXuTri != null && visit.getThoiGianKetThucKham() != null) {
            txtKhamBenhXuTriThoiGianXuTri.setText(visit.getThoiGianKetThucKham().format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")));
        }
        if (txaKhamBenhXuTriLoiDanBacSi != null && visit.getLoiDanBacSi() != null && !visit.getLoiDanBacSi().isBlank()) {
            txaKhamBenhXuTriLoiDanBacSi.setText(visit.getLoiDanBacSi().trim());
        }
        setReexamDate(visit.getNgayHenTaiKham());
        if (txtKhamBenhXuTriReferralDestination != null) txtKhamBenhXuTriReferralDestination.setText(
                visit.getHuongDieuTri() != null && visit.getHuongDieuTri().startsWith("Chuyển tuyến - ")
                        ? visit.getHuongDieuTri().substring("Chuyển tuyến - ".length()) : "");
        if (txtKhamBenhXuTriReferralReason != null) txtKhamBenhXuTriReferralReason.setText(
                visit.getHuongXuTri() == HuongXuTri.CHUYEN_TUYEN_TREN ? java.util.Objects.toString(visit.getLyDoChuyenTuyen(), "") : "");
        hopThoaiAnXuTri = true;
        try {
            if (cmpKhamBenhXuTriKetQuaDieuTri != null && visit.getKetQuaDieuTri() != null) {
                String nhanKetQua = switch (visit.getKetQuaDieuTri()) {
                    case KHOI -> "Khỏi";
                    case DO_GIAM -> "Đỡ, giảm";
                    case KHONG_THAY_DOI -> "Không thay đổi";
                    case NANG_HON -> "Nặng hơn";
                    case TU_VONG -> "Tử vong";
                };
                cmpKhamBenhXuTriKetQuaDieuTri.setSelectedItem(nhanKetQua);
            }
            if (cmpKhamBenhXuTriHinhThucXuTri != null && visit.getHuongXuTri() != null) {
                String nhanHuongXuTri = switch (visit.getHuongXuTri()) {
                    case CHO_VE_TOA, HEN_TAI_KHAM -> (visit.getHuongDieuTri() != null
                            && visit.getHuongDieuTri().startsWith("Điều trị ngoại trú"))
                            ? "Điều trị ngoại trú" : "Cấp toa cho về";
                    case NHAP_VIEN_NOI_TRU -> "Nhập viện";
                    case CHUYEN_TUYEN_TREN -> "Chuyển tuyến";
                    case CHUYEN_CHUYEN_KHOA -> visit.getTrangThai() == TrangThaiLuotKham.CHO_KHAM
                            || visit.getTrangThai() == TrangThaiLuotKham.DANG_KHAM
                            ? "Cấp toa cho về" : "Chuyển phòng khám";
                    case BO_KHAM -> "Bỏ khám";
                    case TU_VONG -> "Tử vong";
                    case CAP_GIAY_TO -> CU_TAI_LIEU;
                    case THEO_DOI -> CU_THEO_DOI;
                };
                cmpKhamBenhXuTriHinhThucXuTri.removeItem(CU_TAI_LIEU);
                if (CU_TAI_LIEU.equals(nhanHuongXuTri)) cmpKhamBenhXuTriHinhThucXuTri.addItem(CU_TAI_LIEU);
                cmpKhamBenhXuTriHinhThucXuTri.removeItem(CU_THEO_DOI);
                if (CU_THEO_DOI.equals(nhanHuongXuTri)) cmpKhamBenhXuTriHinhThucXuTri.addItem(CU_THEO_DOI);
                cmpKhamBenhXuTriHinhThucXuTri.setSelectedItem(nhanHuongXuTri);
                if (visit.getHuongDieuTri() != null && cmpKhamBenhXuTriKhoaDieuTri != null) {
                    String tienToDauRa = "Điều trị ngoại trú - ";
                    String tienToIn = "Nhập viện - ";
                    if (visit.getHuongDieuTri().startsWith(tienToDauRa)) {
                        populateRealDepartmentsDropdown(visit.getHuongDieuTri().substring(tienToDauRa.length()));
                    } else if (visit.getHuongDieuTri().startsWith(tienToIn)) {
                        populateRealDepartmentsDropdown(visit.getHuongDieuTri().substring(tienToIn.length()));
                    }
                }
            }
        } finally {
            hopThoaiAnXuTri = false;
        }
        daApDungKetQuaTuVong = visit.getHuongXuTri() == HuongXuTri.TU_VONG;
        ketQuaTruocTuVong = "";
        hienTaiLuotKhamDaHoanTat = visit.getTrangThai() == TrangThaiLuotKham.HOAN_THANH;
        hienTaiLuotKhamEmrDaKhoa = visit.isEmrLocked();
        hienTaiLuotKhamDaHuy = visit.getTrangThai() == TrangThaiLuotKham.DA_HUY;
        updateSaveButtonState();
    }

    // Gán khi disposition đã lưu hàm gọi lại
    public void setOnDispositionSavedCallback(Runnable callback) {
        this.batXuTriDaLuuHamGoiLai = callback;
    }

    // Lấy các dịch vụ
    public KhamBenhCompositionRoot.Services getServices() {
        return cacDichVuThanhVien;
    }

    // Lấy hiện tại lượt khám mã định danh
    public int getCurrentVisitId() {
        return hienTaiMaLuotKham;
    }

    // Lấy hiện tại bác sĩ mã định danh
    public int getCurrentDoctorId() {
        return hienTaiMaBacSi;
    }

    // Lấy nút lưu
    public JButton getBtnSave() {
        return btnKhamBenhXuTriLuu;
    }

    // Lấy txt chan doan xac dinh
    public JTextArea getTxtChanDoanXacDinh() {
        return txaKhamBenhXuTriChanDoanXacDinh;
    }

    // Lấy txt ma mã bệnh ICD chinh
    public JTextField getTxtMaIcdChinh() {
        return txtKhamBenhXuTriMaICDChinh;
    }

    // Lấy txt ten mã bệnh ICD chinh
    public JTextField getTxtTenIcdChinh() {
        return txtKhamBenhXuTriTenICDChinh;
    }

    // Khởi tạo bố cục các thành phần giao diện
    private void initUI() {
        setLayout(new BorderLayout(0, 8));
        setBackground(Color.WHITE);
        setBorder(new EmptyBorder(4, 4, 4, 4));

        // Phân tách 2 khu vực: Nửa trên (Chẩn đoán & ICD10) và Nửa dưới (Phương án xử trí & Lời dặn)
        JPanel pnlKhamBenhXuTriNoiDungChinh = new JPanel();
        pnlKhamBenhXuTriNoiDungChinh.setLayout(new BoxLayout(pnlKhamBenhXuTriNoiDungChinh, BoxLayout.Y_AXIS));
        pnlKhamBenhXuTriNoiDungChinh.setBackground(Color.WHITE);

        pnlKhamBenhXuTriNoiDungChinh.add(buildTopDiagnosisSection());
        pnlKhamBenhXuTriNoiDungChinh.add(Box.createVerticalStrut(8));
        pnlKhamBenhXuTriNoiDungChinh.add(buildBottomDispositionSection());
        pnlKhamBenhXuTriNoiDungChinh.add(Box.createVerticalGlue());

        add(pnlKhamBenhXuTriNoiDungChinh, BorderLayout.CENTER);
        add(buildFooterActions(), BorderLayout.SOUTH);
    }

    /**
     * Nửa trên: Gồm 2 cột (Chẩn đoán xác định ~30%, ICD-10 chính & kèm theo ~70%)
     * Căn chỉnh khớp 1:1 theo ảnh thực tế media_1793376204973_a6f871f0.png
     */
    private JPanel buildTopDiagnosisSection() {
        JPanel pnlKhamBenhXuTriNoiDung = new JPanel(new BorderLayout());
        pnlKhamBenhXuTriNoiDung.setBackground(Color.WHITE);

        JPanel pnlKhamBenhXuTriChanDoan = buildDefinitiveDiagnosisPanel();
        JPanel pnlKhamBenhXuTriICD = buildIcd10SectionPanel();
        pnlKhamBenhXuTriChanDoan.setMinimumSize(new Dimension(0, 0));
        pnlKhamBenhXuTriICD.setMinimumSize(new Dimension(0, 0));

        JSplitPane splKhamBenhXuTriChia = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, pnlKhamBenhXuTriChanDoan, pnlKhamBenhXuTriICD);
        splKhamBenhXuTriChia.setBorder(null);
        splKhamBenhXuTriChia.setContinuousLayout(true);
        splKhamBenhXuTriChia.setDividerSize(4);
        splKhamBenhXuTriChia.setResizeWeight(0.30);
        splKhamBenhXuTriChia.setMinimumSize(new Dimension(0, 0));
        splKhamBenhXuTriChia.addComponentListener(new ComponentAdapter() {
            private boolean daKhoiTao;

            // Cập nhật bố cục khi cửa sổ thay đổi kích thước
            @Override
            public void componentResized(ComponentEvent e) {
                if (!daKhoiTao && splKhamBenhXuTriChia.getWidth() > 0) {
                    splKhamBenhXuTriChia.setDividerLocation(0.30);
                    daKhoiTao = true;
                }
            }
        });
        pnlKhamBenhXuTriNoiDung.add(splKhamBenhXuTriChia, BorderLayout.CENTER);

        pnlKhamBenhXuTriNoiDung.setMaximumSize(new Dimension(Integer.MAX_VALUE, 237));
        pnlKhamBenhXuTriNoiDung.setPreferredSize(new Dimension(1000, 237));

        return pnlKhamBenhXuTriNoiDung;
    }

    // Dựng definitive chẩn đoán khung
    private JPanel buildDefinitiveDiagnosisPanel() {
        JPanel pnlKhamBenhXuTriKhung3 = new JPanel(new BorderLayout(0, 4));
        pnlKhamBenhXuTriKhung3.setBackground(Color.WHITE);

        // Tiêu đề hàng: "Chẩn đoán xác định" bên trái, link xanh "Chọn chẩn đoán" bên phải
        JPanel pnlKhamBenhXuTriTieuDe = new JPanel(new BorderLayout());
        pnlKhamBenhXuTriTieuDe.setBackground(Color.WHITE);

        JLabel lblKhamBenhXuTriChanDoanXacDinh = new JLabel("Chẩn đoán xác định");
        lblKhamBenhXuTriChanDoanXacDinh.setFont(UngDungPhongChu.NHO);
        lblKhamBenhXuTriChanDoanXacDinh.setForeground(new Color(25, 30, 40));

        JLabel lblKhamBenhXuTriChonChanDoan = new JLabel("Chọn chẩn đoán");
        lblKhamBenhXuTriChonChanDoan.setFont(UngDungPhongChu.NHO);
        lblKhamBenhXuTriChonChanDoan.setForeground(new Color(0, 102, 204));
        lblKhamBenhXuTriChonChanDoan.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblKhamBenhXuTriChonChanDoan.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                openKhamBenhXuTriChonChanDoan(lblKhamBenhXuTriChonChanDoan);
            }
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                lblKhamBenhXuTriChonChanDoan.setText("<html><u>Chọn chẩn đoán</u></html>");
            }
            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                lblKhamBenhXuTriChonChanDoan.setText("Chọn chẩn đoán");
            }
        });

        pnlKhamBenhXuTriTieuDe.add(lblKhamBenhXuTriChanDoanXacDinh, BorderLayout.WEST);
        pnlKhamBenhXuTriTieuDe.add(lblKhamBenhXuTriChonChanDoan, BorderLayout.EAST);
        pnlKhamBenhXuTriKhung3.add(pnlKhamBenhXuTriTieuDe, BorderLayout.NORTH);

        // Vùng nhập văn bản chẩn đoán xác định
        txaKhamBenhXuTriChanDoanXacDinh = new JTextArea();
        txaKhamBenhXuTriChanDoanXacDinh.setFont(UngDungPhongChu.NHO);
        txaKhamBenhXuTriChanDoanXacDinh.setLineWrap(true);
        txaKhamBenhXuTriChanDoanXacDinh.setWrapStyleWord(true);
        txaKhamBenhXuTriChanDoanXacDinh.setBorder(new EmptyBorder(4, 6, 4, 6));

        JScrollPane scrKhamBenhXuTriCuon = new JScrollPane(txaKhamBenhXuTriChanDoanXacDinh);
        scrKhamBenhXuTriCuon.setBorder(new LineBorder(new Color(195, 205, 220), 1));
        scrKhamBenhXuTriCuon.setPreferredSize(new Dimension(280, 220));
        pnlKhamBenhXuTriKhung3.add(scrKhamBenhXuTriCuon, BorderLayout.CENTER);

        return pnlKhamBenhXuTriKhung3;
    }

    // Dựng mã bệnh ICD 10 mục khung
    private JPanel buildIcd10SectionPanel() {
        JPanel pnlKhamBenhXuTriKhung = new JPanel(new BorderLayout(0, 6));
        pnlKhamBenhXuTriKhung.setBackground(Color.WHITE);

        // 1. Phần Bệnh chính - ICD10 (Khớp media_1793376950126_1a3e6673.png)
        JPanel pnlKhamBenhXuTriChinhICDKhung = new JPanel(new BorderLayout(0, 3));
        pnlKhamBenhXuTriChinhICDKhung.setBackground(Color.WHITE);

        JLabel lblKhamBenhXuTriBenhChinh10 = new JLabel("Bệnh chính - ICD10");
        lblKhamBenhXuTriBenhChinh10.setFont(UngDungPhongChu.NHO);
        lblKhamBenhXuTriBenhChinh10.setForeground(new Color(25, 30, 40));
        pnlKhamBenhXuTriChinhICDKhung.add(lblKhamBenhXuTriBenhChinh10, BorderLayout.NORTH);

        JPanel pnlKhamBenhXuTriChinhICDDauVao = new JPanel(new BorderLayout(4, 0));
        pnlKhamBenhXuTriChinhICDDauVao.setBackground(Color.WHITE);

        JPanel pnlKhamBenhXuTriMa = new JPanel(new BorderLayout());
        pnlKhamBenhXuTriMa.setBackground(Color.WHITE);
        pnlKhamBenhXuTriMa.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        pnlKhamBenhXuTriMa.setPreferredSize(new Dimension(78, 24));

        txtKhamBenhXuTriMaICDChinh = new JTextField();
        txtKhamBenhXuTriMaICDChinh.setFont(UngDungPhongChu.NHO_DAM);
        txtKhamBenhXuTriMaICDChinh.setHorizontalAlignment(SwingConstants.CENTER);
        txtKhamBenhXuTriMaICDChinh.setBorder(new EmptyBorder(2, 4, 2, 2));
        txtKhamBenhXuTriMaICDChinh.addActionListener(e -> openKhamBenhXuTriDanhMucIcd(true));

        JButton btnKhamBenhXuTriICDDauCham = new JButton("...");
        btnKhamBenhXuTriICDDauCham.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhXuTriICDDauCham.setPreferredSize(new Dimension(22, 22));
        btnKhamBenhXuTriICDDauCham.setBackground(new Color(245, 247, 250));
        btnKhamBenhXuTriICDDauCham.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(205, 214, 226)));
        btnKhamBenhXuTriICDDauCham.setFocusPainted(false);
        btnKhamBenhXuTriICDDauCham.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhXuTriICDDauCham.addActionListener(e -> openKhamBenhXuTriDanhMucIcd(true));

        pnlKhamBenhXuTriMa.add(txtKhamBenhXuTriMaICDChinh, BorderLayout.CENTER);
        pnlKhamBenhXuTriMa.add(btnKhamBenhXuTriICDDauCham, BorderLayout.EAST);

        JPanel pnlKhamBenhXuTriTen = new JPanel(new BorderLayout());
        pnlKhamBenhXuTriTen.setBackground(Color.WHITE);
        pnlKhamBenhXuTriTen.setBorder(new LineBorder(new Color(185, 195, 210), 1));

        txtKhamBenhXuTriTenICDChinh = new JTextField();
        txtKhamBenhXuTriTenICDChinh.setFont(UngDungPhongChu.NHO_DAM);
        txtKhamBenhXuTriTenICDChinh.setBorder(new EmptyBorder(2, 6, 2, 4));
        txtKhamBenhXuTriTenICDChinh.addActionListener(e -> openKhamBenhXuTriDanhMucIcd(true));

        JButton btnKhamBenhXuTriTimKiemChinhICD = new JButton("▾");
        btnKhamBenhXuTriTimKiemChinhICD.setFont(UngDungPhongChu.NHO);
        btnKhamBenhXuTriTimKiemChinhICD.setPreferredSize(new Dimension(18, 22));
        btnKhamBenhXuTriTimKiemChinhICD.setBackground(new Color(245, 247, 250));
        btnKhamBenhXuTriTimKiemChinhICD.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(205, 214, 226)));
        btnKhamBenhXuTriTimKiemChinhICD.setFocusPainted(false);
        btnKhamBenhXuTriTimKiemChinhICD.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhXuTriTimKiemChinhICD.addActionListener(e -> openKhamBenhXuTriDanhMucIcd(true));

        pnlKhamBenhXuTriTen.add(txtKhamBenhXuTriTenICDChinh, BorderLayout.CENTER);
        pnlKhamBenhXuTriTen.add(btnKhamBenhXuTriTimKiemChinhICD, BorderLayout.EAST);

        pnlKhamBenhXuTriChinhICDDauVao.add(pnlKhamBenhXuTriMa, BorderLayout.WEST);
        pnlKhamBenhXuTriChinhICDDauVao.add(pnlKhamBenhXuTriTen, BorderLayout.CENTER);
        pnlKhamBenhXuTriChinhICDKhung.add(pnlKhamBenhXuTriChinhICDDauVao, BorderLayout.CENTER);

        // 2. Container giữa: Bệnh kèm theo + Triệu chứng + Khám lâm sàng + Nút Bệnh kèm Theo
        JPanel pnlKhamBenhXuTriGiua = new JPanel(new BorderLayout(4, 0));
        pnlKhamBenhXuTriGiua.setBackground(Color.WHITE);

        JPanel pnlKhamBenhXuTriTruongCot = new JPanel(new GridLayout(3, 1, 0, 4));
        pnlKhamBenhXuTriTruongCot.setBackground(Color.WHITE);

        // 2a. Bệnh kèm theo - ICD10
        JPanel pnlKhamBenhXuTriSec = new JPanel(new BorderLayout(0, 2));
        pnlKhamBenhXuTriSec.setBackground(Color.WHITE);

        JPanel pnlKhamBenhXuTriTieuDeGiay = new JPanel(new BorderLayout());
        pnlKhamBenhXuTriTieuDeGiay.setBackground(Color.WHITE);

        JLabel lblKhamBenhXuTriBenhKemTheo10 = new JLabel("Bệnh kèm theo - ICD10");
        lblKhamBenhXuTriBenhKemTheo10.setFont(UngDungPhongChu.NHO);
        lblKhamBenhXuTriBenhKemTheo10.setForeground(new Color(25, 30, 40));

        JLabel lblKhamBenhXuTriCapNhatChanDoan = new JLabel("Cập nhật chẩn đoán");
        lblKhamBenhXuTriCapNhatChanDoan.setFont(UngDungPhongChu.NHO);
        lblKhamBenhXuTriCapNhatChanDoan.setForeground(new Color(0, 102, 204));
        lblKhamBenhXuTriCapNhatChanDoan.setCursor(new Cursor(Cursor.HAND_CURSOR));
        lblKhamBenhXuTriCapNhatChanDoan.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                syncDiagnosesToText();
            }
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                lblKhamBenhXuTriCapNhatChanDoan.setText("<html><u>Cập nhật chẩn đoán</u></html>");
            }
            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                lblKhamBenhXuTriCapNhatChanDoan.setText("Cập nhật chẩn đoán");
            }
        });

        pnlKhamBenhXuTriTieuDeGiay.add(lblKhamBenhXuTriBenhKemTheo10, BorderLayout.WEST);
        pnlKhamBenhXuTriTieuDeGiay.add(lblKhamBenhXuTriCapNhatChanDoan, BorderLayout.EAST);

        moHinhPhuIcd = new DefaultListModel<>();

        cmpKhamBenhXuTriPhuICD = new JList<>(moHinhPhuIcd);
        cmpKhamBenhXuTriPhuICD.setFont(UngDungPhongChu.NHO_DAM);
        cmpKhamBenhXuTriPhuICD.setForeground(new Color(0, 51, 153));
        cmpKhamBenhXuTriPhuICD.setBackground(Color.WHITE);
        cmpKhamBenhXuTriPhuICD.setBorder(new EmptyBorder(1, 4, 1, 4));

        JScrollPane scrKhamBenhXuTriGiayKhungCuon = new JScrollPane(cmpKhamBenhXuTriPhuICD);
        scrKhamBenhXuTriGiayKhungCuon.setBorder(new LineBorder(new Color(195, 205, 220), 1));
        scrKhamBenhXuTriGiayKhungCuon.setPreferredSize(new Dimension(1, 22));
        scrKhamBenhXuTriGiayKhungCuon.setMinimumSize(new Dimension(1, 22));
        scrKhamBenhXuTriGiayKhungCuon.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        pnlKhamBenhXuTriSec.setLayout(new BoxLayout(pnlKhamBenhXuTriSec, BoxLayout.Y_AXIS));
        pnlKhamBenhXuTriTieuDeGiay.setMaximumSize(new Dimension(Integer.MAX_VALUE, pnlKhamBenhXuTriTieuDeGiay.getPreferredSize().height));
        pnlKhamBenhXuTriSec.add(pnlKhamBenhXuTriTieuDeGiay);
        pnlKhamBenhXuTriSec.add(scrKhamBenhXuTriGiayKhungCuon);
        pnlKhamBenhXuTriSec.add(Box.createVerticalGlue());
        pnlKhamBenhXuTriTruongCot.add(pnlKhamBenhXuTriSec);

        // 2b. Triệu chứng:
        JPanel pnlKhamBenhXuTriTc = new JPanel(new BorderLayout(0, 2));
        pnlKhamBenhXuTriTc.setBackground(Color.WHITE);

        JLabel lblKhamBenhXuTriTrieuChung = new JLabel("Triệu chứng:");
        lblKhamBenhXuTriTrieuChung.setFont(UngDungPhongChu.NHO);
        lblKhamBenhXuTriTrieuChung.setForeground(new Color(25, 30, 40));

        txaKhamBenhXuTriTrieuChung = new JTextArea("Triệu chứng ...");
        txaKhamBenhXuTriTrieuChung.setFont(UngDungPhongChu.NHO);
        txaKhamBenhXuTriTrieuChung.setForeground(new Color(120, 130, 145));
        txaKhamBenhXuTriTrieuChung.setLineWrap(true);
        txaKhamBenhXuTriTrieuChung.setWrapStyleWord(true);
        txaKhamBenhXuTriTrieuChung.setBorder(new EmptyBorder(2, 4, 2, 4));

        JScrollPane scrKhamBenhXuTriTrieuChung = new JScrollPane(txaKhamBenhXuTriTrieuChung);
        scrKhamBenhXuTriTrieuChung.setBorder(new LineBorder(new Color(195, 205, 220), 1));
        scrKhamBenhXuTriTrieuChung.setPreferredSize(new Dimension(1, 22));
        scrKhamBenhXuTriTrieuChung.setMinimumSize(new Dimension(1, 22));
        scrKhamBenhXuTriTrieuChung.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        pnlKhamBenhXuTriTc.setLayout(new BoxLayout(pnlKhamBenhXuTriTc, BoxLayout.Y_AXIS));
        lblKhamBenhXuTriTrieuChung.setMaximumSize(new Dimension(Integer.MAX_VALUE, lblKhamBenhXuTriTrieuChung.getPreferredSize().height));
        pnlKhamBenhXuTriTc.add(lblKhamBenhXuTriTrieuChung);
        pnlKhamBenhXuTriTc.add(scrKhamBenhXuTriTrieuChung);
        pnlKhamBenhXuTriTc.add(Box.createVerticalGlue());
        pnlKhamBenhXuTriTruongCot.add(pnlKhamBenhXuTriTc);

        // 2c. Khám lâm sàng:
        JPanel pnlKhamBenhXuTriKls = new JPanel(new BorderLayout(0, 2));
        pnlKhamBenhXuTriKls.setBackground(Color.WHITE);

        JLabel lblKhamBenhXuTriKhamLamSang = new JLabel("Khám lâm sàng:");
        lblKhamBenhXuTriKhamLamSang.setFont(UngDungPhongChu.NHO);
        lblKhamBenhXuTriKhamLamSang.setForeground(new Color(25, 30, 40));

        txaKhamBenhXuTriKhamLamSang = new JTextArea("Khám lâm sàng ...");
        txaKhamBenhXuTriKhamLamSang.setFont(UngDungPhongChu.NHO);
        txaKhamBenhXuTriKhamLamSang.setForeground(new Color(120, 130, 145));
        txaKhamBenhXuTriKhamLamSang.setLineWrap(true);
        txaKhamBenhXuTriKhamLamSang.setWrapStyleWord(true);
        txaKhamBenhXuTriKhamLamSang.setBorder(new EmptyBorder(2, 4, 2, 4));

        JScrollPane scrKhamBenhXuTriKhamLamSang = new JScrollPane(txaKhamBenhXuTriKhamLamSang);
        scrKhamBenhXuTriKhamLamSang.setBorder(new LineBorder(new Color(195, 205, 220), 1));
        scrKhamBenhXuTriKhamLamSang.setPreferredSize(new Dimension(1, 22));
        scrKhamBenhXuTriKhamLamSang.setMinimumSize(new Dimension(1, 22));
        scrKhamBenhXuTriKhamLamSang.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        pnlKhamBenhXuTriKls.setLayout(new BoxLayout(pnlKhamBenhXuTriKls, BoxLayout.Y_AXIS));
        lblKhamBenhXuTriKhamLamSang.setMaximumSize(new Dimension(Integer.MAX_VALUE, lblKhamBenhXuTriKhamLamSang.getPreferredSize().height));
        pnlKhamBenhXuTriKls.add(lblKhamBenhXuTriKhamLamSang);
        pnlKhamBenhXuTriKls.add(scrKhamBenhXuTriKhamLamSang);
        pnlKhamBenhXuTriKls.add(Box.createVerticalGlue());
        pnlKhamBenhXuTriTruongCot.add(pnlKhamBenhXuTriKls);

        pnlKhamBenhXuTriGiua.add(pnlKhamBenhXuTriTruongCot, BorderLayout.CENTER);

        // 2d. Cột nút bên phải: Cân đối 2 nút [Bệnh kèm theo] & [Ảnh kết quả]
        JPanel pnlKhamBenhXuTriHanhDongCot = new JPanel();
        pnlKhamBenhXuTriHanhDongCot.setLayout(new BoxLayout(pnlKhamBenhXuTriHanhDongCot, BoxLayout.Y_AXIS));
        pnlKhamBenhXuTriHanhDongCot.setBackground(Color.WHITE);
        pnlKhamBenhXuTriHanhDongCot.setPreferredSize(new Dimension(76, 184));
        pnlKhamBenhXuTriHanhDongCot.add(Box.createVerticalStrut(11));

        JButton btnKhamBenhXuTriBenhKemTheo = new JButton("<html><center>Bệnh<br>kèm theo</center></html>", new DocumentSheetIcon());
        btnKhamBenhXuTriBenhKemTheo.setFont(UngDungPhongChu.NHO);
        btnKhamBenhXuTriBenhKemTheo.setForeground(Color.BLACK);
        btnKhamBenhXuTriBenhKemTheo.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnKhamBenhXuTriBenhKemTheo.setHorizontalTextPosition(SwingConstants.CENTER);
        btnKhamBenhXuTriBenhKemTheo.setBackground(new Color(246, 248, 252));
        btnKhamBenhXuTriBenhKemTheo.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(180, 192, 210), 1),
                new EmptyBorder(6, 4, 6, 4)
        ));
        btnKhamBenhXuTriBenhKemTheo.setFocusPainted(false);
        btnKhamBenhXuTriBenhKemTheo.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhXuTriBenhKemTheo.setMaximumSize(new Dimension(76, 82));
        btnKhamBenhXuTriBenhKemTheo.setPreferredSize(new Dimension(76, 82));
        btnKhamBenhXuTriBenhKemTheo.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnKhamBenhXuTriBenhKemTheo.addActionListener(e -> openKhamBenhXuTriChanDoanKemTheo());

        pnlKhamBenhXuTriHanhDongCot.add(btnKhamBenhXuTriBenhKemTheo);
        pnlKhamBenhXuTriHanhDongCot.add(Box.createVerticalStrut(8));

        JButton btnKhamBenhXuTriAnhKetQua = new JButton("<html><center>Ảnh<br>kết quả</center></html>", new DiagnosisFolderIcon());
        btnKhamBenhXuTriAnhKetQua.setToolTipText("Xem & đính kèm ảnh kết quả CĐHA của lượt khám");
        btnKhamBenhXuTriAnhKetQua.getAccessibleContext().setAccessibleName("Ảnh kết quả CĐHA");
        btnKhamBenhXuTriAnhKetQua.setFont(UngDungPhongChu.NHO);
        btnKhamBenhXuTriAnhKetQua.setForeground(Color.BLACK);
        btnKhamBenhXuTriAnhKetQua.setVerticalTextPosition(SwingConstants.BOTTOM);
        btnKhamBenhXuTriAnhKetQua.setHorizontalTextPosition(SwingConstants.CENTER);
        btnKhamBenhXuTriAnhKetQua.setBackground(new Color(246, 248, 252));
        btnKhamBenhXuTriAnhKetQua.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(180, 192, 210), 1),
                new EmptyBorder(6, 4, 6, 4)
        ));
        btnKhamBenhXuTriAnhKetQua.setFocusPainted(false);
        btnKhamBenhXuTriAnhKetQua.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhXuTriAnhKetQua.setMaximumSize(new Dimension(76, 82));
        btnKhamBenhXuTriAnhKetQua.setPreferredSize(new Dimension(76, 82));
        btnKhamBenhXuTriAnhKetQua.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnKhamBenhXuTriAnhKetQua.addActionListener(e ->
                vn.clinicmanagement.desktop.modules.paraclinical.support.AnhKetQuaCdhaHopThoai.moTheoLuotKham(this, hienTaiMaLuotKham));
        pnlKhamBenhXuTriHanhDongCot.add(btnKhamBenhXuTriAnhKetQua);

        pnlKhamBenhXuTriGiua.add(pnlKhamBenhXuTriHanhDongCot, BorderLayout.EAST);

        pnlKhamBenhXuTriKhung.add(pnlKhamBenhXuTriChinhICDKhung, BorderLayout.NORTH);
        pnlKhamBenhXuTriKhung.add(pnlKhamBenhXuTriGiua, BorderLayout.CENTER);

        return pnlKhamBenhXuTriKhung;
    }

    /**
     * Nửa dưới: Thời gian xử trí, Kết quả điều trị, Hình thức xử trí, Lời dặn của bác sĩ
     */
    private JPanel buildBottomDispositionSection() {
        JPanel pnlKhamBenhXuTriKhung2 = new JPanel(new GridBagLayout());
        pnlKhamBenhXuTriKhung2.setBackground(Color.WHITE);

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(2, 0, 4, 4);
        c.anchor = GridBagConstraints.WEST;

        // --- HÀNG 1: Thời gian xử trí & Kết quả điều trị ---
        // Cụm Thời gian xử trí
        JPanel pnlKhamBenhXuTriThoiGian = new JPanel(new BorderLayout(0, 2));
        pnlKhamBenhXuTriThoiGian.setBackground(Color.WHITE);
        pnlKhamBenhXuTriThoiGian.setPreferredSize(new Dimension(152, 40));
        pnlKhamBenhXuTriThoiGian.setMinimumSize(new Dimension(152, 40));
        pnlKhamBenhXuTriThoiGian.setMaximumSize(new Dimension(152, 40));
        JLabel lblKhamBenhXuTriThoiGianXuTri = new JLabel("Thời gian xử trí");
        lblKhamBenhXuTriThoiGianXuTri.setFont(UngDungPhongChu.NHO);
        lblKhamBenhXuTriThoiGianXuTri.setForeground(new Color(30, 35, 45));

        JPanel pnlKhamBenhXuTriThoiGianDauVao = new JPanel(new BorderLayout());
        pnlKhamBenhXuTriThoiGianDauVao.setBackground(Color.WHITE);
        pnlKhamBenhXuTriThoiGianDauVao.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        pnlKhamBenhXuTriThoiGianDauVao.setPreferredSize(new Dimension(152, 24));

        txtKhamBenhXuTriThoiGianXuTri = new JTextField("09:34 23/08/2022");
        txtKhamBenhXuTriThoiGianXuTri.setFont(UngDungPhongChu.NHO);
        txtKhamBenhXuTriThoiGianXuTri.setBorder(new EmptyBorder(2, 4, 2, 4));

        JButton btnKhamBenhXuTriLich = new JButton("▾");
        btnKhamBenhXuTriLich.setFont(UngDungPhongChu.NHO);
        btnKhamBenhXuTriLich.setPreferredSize(new Dimension(18, 22));
        btnKhamBenhXuTriLich.setBackground(new Color(245, 247, 250));
        btnKhamBenhXuTriLich.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(205, 214, 226)));
        btnKhamBenhXuTriLich.setFocusPainted(false);
        btnKhamBenhXuTriLich.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhXuTriLich.addActionListener(e -> {
            SimpleDateFormat sdf = new SimpleDateFormat("HH:mm dd/MM/yyyy");
            txtKhamBenhXuTriThoiGianXuTri.setText(sdf.format(new Date()));
        });

        pnlKhamBenhXuTriThoiGianDauVao.add(txtKhamBenhXuTriThoiGianXuTri, BorderLayout.CENTER);
        pnlKhamBenhXuTriThoiGianDauVao.add(btnKhamBenhXuTriLich, BorderLayout.EAST);

        pnlKhamBenhXuTriThoiGian.add(lblKhamBenhXuTriThoiGianXuTri, BorderLayout.NORTH);
        pnlKhamBenhXuTriThoiGian.add(pnlKhamBenhXuTriThoiGianDauVao, BorderLayout.CENTER);

        c.gridx = 0; c.gridy = 0; c.weightx = 0.0;
        pnlKhamBenhXuTriKhung2.add(pnlKhamBenhXuTriThoiGian, c);

        // Cụm Kết quả điều trị
        JPanel pnlKhamBenhXuTriKetQua = new JPanel(new BorderLayout(0, 2));
        pnlKhamBenhXuTriKetQua.setBackground(Color.WHITE);
        pnlKhamBenhXuTriKetQua.setPreferredSize(new Dimension(152, 40));
        pnlKhamBenhXuTriKetQua.setMinimumSize(new Dimension(152, 40));
        pnlKhamBenhXuTriKetQua.setMaximumSize(new Dimension(152, 40));
        JLabel lblKhamBenhXuTriKetQuaDieuTri = new JLabel("Kết quả điều trị");
        lblKhamBenhXuTriKetQuaDieuTri.setFont(UngDungPhongChu.NHO);
        lblKhamBenhXuTriKetQuaDieuTri.setForeground(new Color(30, 35, 45));

        cmpKhamBenhXuTriKetQuaDieuTri = new JComboBox<>(new String[]{"", "Khỏi", "Đỡ, giảm", "Không thay đổi", "Nặng hơn", "Tử vong"});
        cmpKhamBenhXuTriKetQuaDieuTri.setFont(UngDungPhongChu.NHO);
        cmpKhamBenhXuTriKetQuaDieuTri.setBackground(Color.WHITE);
        cmpKhamBenhXuTriKetQuaDieuTri.setPreferredSize(new Dimension(152, 24));
        cmpKhamBenhXuTriKetQuaDieuTri.setSelectedItem("Không thay đổi");

        pnlKhamBenhXuTriKetQua.add(lblKhamBenhXuTriKetQuaDieuTri, BorderLayout.NORTH);
        pnlKhamBenhXuTriKetQua.add(cmpKhamBenhXuTriKetQuaDieuTri, BorderLayout.CENTER);

        c.gridx = 1; c.gridy = 0; c.weightx = 0.0;
        pnlKhamBenhXuTriKhung2.add(pnlKhamBenhXuTriKetQua, c);

        // Cụm Hẹn tái khám (Ngày tái khám + Sau N ngày -> lưu xuống LuotKham.ngayHenTaiKham)
        JPanel pnlKhamBenhXuTriHenTaiKham = buildReexamControlPanel();
        c.gridx = 2; c.gridy = 0; c.weightx = 1.0;
        pnlKhamBenhXuTriKhung2.add(pnlKhamBenhXuTriHenTaiKham, c);

        // --- HÀNG 2: Hình thức xử trí (Trái) & Tiến khoa / Ghi chú xử trí (Phải) ---
        JPanel pnlKhamBenhXuTriHinhThuc = new JPanel(new BorderLayout(0, 2));
        pnlKhamBenhXuTriHinhThuc.setBackground(Color.WHITE);
        pnlKhamBenhXuTriHinhThuc.setPreferredSize(new Dimension(152, 40));
        pnlKhamBenhXuTriHinhThuc.setMinimumSize(new Dimension(152, 40));
        pnlKhamBenhXuTriHinhThuc.setMaximumSize(new Dimension(152, 40));
        JLabel lblKhamBenhXuTriHinhThucXuTri = new JLabel("Hình thức xử trí");
        lblKhamBenhXuTriHinhThucXuTri.setFont(UngDungPhongChu.NHO);
        lblKhamBenhXuTriHinhThucXuTri.setForeground(new Color(30, 35, 45));

        // Danh mục hình thức xử trí chính xác tuyệt đối theo yêu cầu
        String[] tuyChonXuTri = {
                "Cấp toa cho về",
                "Chuyển phòng khám",
                "Điều trị ngoại trú",
                "Nhập viện",
                "Bỏ khám",
                "Chuyển tuyến",
                "Tử vong"
        };
        cmpKhamBenhXuTriHinhThucXuTri = new JComboBox<>(tuyChonXuTri);
        cmpKhamBenhXuTriHinhThucXuTri.setFont(UngDungPhongChu.NHO);
        cmpKhamBenhXuTriHinhThucXuTri.setBackground(new Color(255, 255, 235)); // Màu kem nhạt khi focus
        cmpKhamBenhXuTriHinhThucXuTri.setPreferredSize(new Dimension(152, 24));
        cmpKhamBenhXuTriHinhThucXuTri.setSelectedItem("Cấp toa cho về");

        // Renderer cho popup danh sách: Mục đang được trỏ chuột / chọn được bôi màu vàng
        DefaultListCellRenderer rdrKhamBenhXuTriBoHienThiXuTri = new DefaultListCellRenderer() {
            // Hiển thị từng dòng trong danh sách
            @Override
            public Component getListCellRendererComponent(JList<?> lstKhamBenhXuTriDanhSach2, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel lblKhamBenhXuTriThongTin = (JLabel) super.getListCellRendererComponent(lstKhamBenhXuTriDanhSach2, value, index, isSelected, cellHasFocus);
                lblKhamBenhXuTriThongTin.setFont(UngDungPhongChu.NHO);
                if ("Nhập viện".equals(value)) lblKhamBenhXuTriThongTin.setText("Chỉ định nhập viện");
                if ("Điều trị ngoại trú".equals(value)) lblKhamBenhXuTriThongTin.setText("Chỉ định ngoại trú");
                if (isSelected) {
                    lblKhamBenhXuTriThongTin.setBackground(new Color(255, 238, 140)); // Màu vàng highlight khi trỏ chuột vào
                    lblKhamBenhXuTriThongTin.setForeground(new Color(20, 25, 35));
                } else {
                    lblKhamBenhXuTriThongTin.setBackground(Color.WHITE);
                    lblKhamBenhXuTriThongTin.setForeground(new Color(30, 35, 45));
                }
                lblKhamBenhXuTriThongTin.setBorder(new EmptyBorder(3, 8, 3, 8));
                return lblKhamBenhXuTriThongTin;
            }
        };
        cmpKhamBenhXuTriHinhThucXuTri.setRenderer(rdrKhamBenhXuTriBoHienThiXuTri);

        pnlKhamBenhXuTriHinhThuc.add(lblKhamBenhXuTriHinhThucXuTri, BorderLayout.NORTH);
        pnlKhamBenhXuTriHinhThuc.add(cmpKhamBenhXuTriHinhThucXuTri, BorderLayout.CENTER);

        c.gridx = 0; c.gridy = 1; c.gridwidth = 1; c.weightx = 0.0;
        c.anchor = GridBagConstraints.NORTHWEST;

        // Khu vực bên phải hàng 2: Gồm cụm Tiến khoa (chỉ khi Nhập viện/Nội trú) và Ô ghi chú/lời dặn
        JPanel pnlKhamBenhXuTriXuTriBenPhai = new JPanel(new BorderLayout(0, 4));
        pnlKhamBenhXuTriXuTriBenPhai.setBackground(Color.WHITE);

        // Cụm Tiến khoa / Khoa ngoại trú (Xuất hiện khi chọn Nhập viện hoặc Điều trị ngoại trú)
        pnlKhamBenhXuTriKhoaDieuTri = new JPanel(new BorderLayout(0, 2));
        pnlKhamBenhXuTriKhoaDieuTri.setBackground(Color.WHITE);
        pnlKhamBenhXuTriKhoaDieuTri.setVisible(false); // Mặc định ẩn vì là "Cấp toa cho về"

        lblKhamBenhXuTriKhoa = new JLabel("Tên Khoa ngoại trú");
        lblKhamBenhXuTriKhoa.setFont(UngDungPhongChu.NHO);
        lblKhamBenhXuTriKhoa.setForeground(new Color(30, 35, 45));

        cmpKhamBenhXuTriKhoaDieuTri = new JComboBox<>();
        cmpKhamBenhXuTriKhoaDieuTri.setFont(UngDungPhongChu.NHO);
        cmpKhamBenhXuTriKhoaDieuTri.setBackground(new Color(255, 255, 245));
        cmpKhamBenhXuTriKhoaDieuTri.setMaximumRowCount(16);
        cmpKhamBenhXuTriKhoaDieuTri.setPreferredSize(new Dimension(500, 24));
        if (cmpKhamBenhXuTriKhoaDieuTri.getItemCount() > 0) {
            cmpKhamBenhXuTriKhoaDieuTri.setSelectedIndex(0);
        }

        DefaultListCellRenderer rdrKhamBenhXuTriKhoaBoVe = new DefaultListCellRenderer() {
            // Hiển thị từng dòng trong danh sách
            @Override
            public Component getListCellRendererComponent(JList<?> lstKhamBenhXuTriDanhSach, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel lblKhamBenhXuTriThongTin2 = (JLabel) super.getListCellRendererComponent(lstKhamBenhXuTriDanhSach, value, index, isSelected, cellHasFocus);
                lblKhamBenhXuTriThongTin2.setFont(UngDungPhongChu.NHO);
                if (isSelected) {
                    lblKhamBenhXuTriThongTin2.setBackground(new Color(0, 120, 215));
                    lblKhamBenhXuTriThongTin2.setForeground(Color.WHITE);
                } else {
                    lblKhamBenhXuTriThongTin2.setBackground(Color.WHITE);
                    lblKhamBenhXuTriThongTin2.setForeground(new Color(30, 35, 45));
                }
                lblKhamBenhXuTriThongTin2.setBorder(new EmptyBorder(2, 6, 2, 6));
                return lblKhamBenhXuTriThongTin2;
            }
        };
        cmpKhamBenhXuTriKhoaDieuTri.setRenderer(rdrKhamBenhXuTriKhoaBoVe);
        pnlKhamBenhXuTriKhoaDieuTri.add(lblKhamBenhXuTriKhoa, BorderLayout.NORTH);
        pnlKhamBenhXuTriKhoaDieuTri.add(cmpKhamBenhXuTriKhoaDieuTri, BorderLayout.CENTER);

        // Ô văn bản ghi chú xử trí / lời dặn: Tự động hiển thị "Cấp toa cho về" khớp 100% media_1793376950126_1a3e6673.png
        txaKhamBenhXuTriLoiDanBacSi = new JTextArea("Cấp toa cho về", 4, 50);
        txaKhamBenhXuTriLoiDanBacSi.setFont(UngDungPhongChu.NHO);
        txaKhamBenhXuTriLoiDanBacSi.setLineWrap(true);
        txaKhamBenhXuTriLoiDanBacSi.setWrapStyleWord(true);
        txaKhamBenhXuTriLoiDanBacSi.setBorder(new EmptyBorder(4, 6, 4, 6));

        JScrollPane scrKhamBenhXuTriLoiDan = new JScrollPane(txaKhamBenhXuTriLoiDanBacSi);
        scrKhamBenhXuTriLoiDan.setBorder(new LineBorder(new Color(195, 205, 220), 1));
        scrKhamBenhXuTriLoiDan.setPreferredSize(new Dimension(650, 65));

        JLabel lblKhamBenhXuTriLoiDanBacSi = new JLabel("Lời dặn của bác sĩ");
        lblKhamBenhXuTriLoiDanBacSi.setFont(UngDungPhongChu.NHO);
        lblKhamBenhXuTriLoiDanBacSi.setForeground(new Color(30, 35, 45));
        lblKhamBenhXuTriLoiDanBacSi.setHorizontalAlignment(SwingConstants.LEFT);

        JPanel pnlKhamBenhXuTriBacSiHuongDan = new JPanel(new BorderLayout());
        pnlKhamBenhXuTriBacSiHuongDan.setBackground(Color.WHITE);
        pnlKhamBenhXuTriBacSiHuongDan.setMaximumSize(new Dimension(Integer.MAX_VALUE, lblKhamBenhXuTriLoiDanBacSi.getPreferredSize().height));
        pnlKhamBenhXuTriBacSiHuongDan.add(lblKhamBenhXuTriLoiDanBacSi, BorderLayout.WEST);

        JPanel pnlKhamBenhXuTriTraiXuTri = new JPanel();
        pnlKhamBenhXuTriTraiXuTri.setLayout(new BoxLayout(pnlKhamBenhXuTriTraiXuTri, BoxLayout.Y_AXIS));
        pnlKhamBenhXuTriTraiXuTri.setBackground(Color.WHITE);
        pnlKhamBenhXuTriTraiXuTri.setPreferredSize(new Dimension(152, 94));
        pnlKhamBenhXuTriTraiXuTri.setMinimumSize(new Dimension(152, 94));
        pnlKhamBenhXuTriTraiXuTri.setMaximumSize(new Dimension(152, 94));
        pnlKhamBenhXuTriTraiXuTri.add(pnlKhamBenhXuTriHinhThuc);
        pnlKhamBenhXuTriTraiXuTri.add(Box.createVerticalStrut(4));
        pnlKhamBenhXuTriBacSiHuongDan.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlKhamBenhXuTriTraiXuTri.add(pnlKhamBenhXuTriBacSiHuongDan);

        pnlKhamBenhXuTriXuTriBenPhai.setLayout(new BoxLayout(pnlKhamBenhXuTriXuTriBenPhai, BoxLayout.Y_AXIS));
        pnlKhamBenhXuTriInstructionsKhoangTrong = new JPanel();
        pnlKhamBenhXuTriInstructionsKhoangTrong.setOpaque(false);
        pnlKhamBenhXuTriInstructionsKhoangTrong.setPreferredSize(new Dimension(1, 42));
        pnlKhamBenhXuTriInstructionsKhoangTrong.setMinimumSize(new Dimension(1, 42));
        pnlKhamBenhXuTriInstructionsKhoangTrong.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        pnlKhamBenhXuTriXuTriBenPhai.add(pnlKhamBenhXuTriInstructionsKhoangTrong);
        pnlKhamBenhXuTriXuTriBenPhai.add(pnlKhamBenhXuTriKhoaDieuTri);
        pnlKhamBenhXuTriReferral = new JPanel(new GridLayout(2, 2, 6, 2));
        pnlKhamBenhXuTriReferral.setOpaque(false);
        txtKhamBenhXuTriReferralDestination = new JTextField();
        txtKhamBenhXuTriReferralReason = new JTextField();
        pnlKhamBenhXuTriReferral.add(new JLabel("Cơ sở tiếp nhận"));
        pnlKhamBenhXuTriReferral.add(txtKhamBenhXuTriReferralDestination);
        pnlKhamBenhXuTriReferral.add(new JLabel("Lý do chuyển tuyến"));
        pnlKhamBenhXuTriReferral.add(txtKhamBenhXuTriReferralReason);
        pnlKhamBenhXuTriReferral.setVisible(false);
        pnlKhamBenhXuTriXuTriBenPhai.add(pnlKhamBenhXuTriReferral);
        pnlKhamBenhXuTriXuTriBenPhai.add(scrKhamBenhXuTriLoiDan);

        txaKhamBenhXuTriLoiDanBacSi.addMouseListener(new MouseAdapter() {
            // Xử lý khi người dùng nhấn chuột
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && "Cấp toa cho về".equals(cmpKhamBenhXuTriHinhThucXuTri.getSelectedItem())) {
                    openKhamBenhXuTriThongTinRaVien();
                }
            }
        });

        cmpKhamBenhXuTriHinhThucXuTri.addActionListener(e -> {
            String daChon = (String) cmpKhamBenhXuTriHinhThucXuTri.getSelectedItem();
            khoaTaiTheHe++;
            pnlKhamBenhXuTriReferral.setVisible("Chuyển tuyến".equals(daChon));
            if (!hopThoaiAnXuTri) {
                if ("Tử vong".equals(daChon)) {
                    if (!daApDungKetQuaTuVong) ketQuaTruocTuVong = (String) cmpKhamBenhXuTriKetQuaDieuTri.getSelectedItem();
                    daApDungKetQuaTuVong = true;
                } else if (daApDungKetQuaTuVong) {
                    if ("Tử vong".equals(cmpKhamBenhXuTriKetQuaDieuTri.getSelectedItem()))
                        cmpKhamBenhXuTriKetQuaDieuTri.setSelectedItem(ketQuaTruocTuVong != null && !"Tử vong".equals(ketQuaTruocTuVong) ? ketQuaTruocTuVong : "");
                    daApDungKetQuaTuVong = false;
                }
            }
            boolean choPhepTaiKham = !"Tử vong".equals(daChon) && !"Bỏ khám".equals(daChon)
                    && !"Chuyển phòng khám".equals(daChon);
            setReexamInputsEnabled(choPhepTaiKham);
            if ("Điều trị ngoại trú".equals(daChon)) {
                lblKhamBenhXuTriKhoa.setText("Khoa tiếp nhận ngoại trú");
                pnlKhamBenhXuTriKhoaDieuTri.setVisible(true);
                pnlKhamBenhXuTriInstructionsKhoangTrong.setVisible(false);
                populateRealDepartmentsDropdown(null);
                if ("Cấp toa cho về".equals(txaKhamBenhXuTriLoiDanBacSi.getText().trim())) {
                    txaKhamBenhXuTriLoiDanBacSi.setText("");
                }
            } else if ("Nhập viện".equals(daChon)) {
                lblKhamBenhXuTriKhoa.setText("Khoa tiếp nhận nội trú");
                pnlKhamBenhXuTriKhoaDieuTri.setVisible(true);
                pnlKhamBenhXuTriInstructionsKhoangTrong.setVisible(false);
                populateRealDepartmentsDropdown(null);
                if ("Cấp toa cho về".equals(txaKhamBenhXuTriLoiDanBacSi.getText().trim())) {
                    txaKhamBenhXuTriLoiDanBacSi.setText("");
                }
            } else if ("Chuyển phòng khám".equals(daChon)) {
                lblKhamBenhXuTriKhoa.setText("Phòng khám chuyển đến");
                pnlKhamBenhXuTriKhoaDieuTri.setVisible(true);
                pnlKhamBenhXuTriInstructionsKhoangTrong.setVisible(false);
                populateTransferRoomsDropdown();
                if ("Cấp toa cho về".equals(txaKhamBenhXuTriLoiDanBacSi.getText().trim())) {
                    txaKhamBenhXuTriLoiDanBacSi.setText("");
                }
            } else if ("Tử vong".equals(daChon)) {
                pnlKhamBenhXuTriKhoaDieuTri.setVisible(false);
                pnlKhamBenhXuTriInstructionsKhoangTrong.setVisible(true);
                if (cmpKhamBenhXuTriKetQuaDieuTri != null) {
                    cmpKhamBenhXuTriKetQuaDieuTri.setSelectedItem("Tử vong");
                }
                setReexamDate(null);
            } else if ("Bỏ khám".equals(daChon)) {
                pnlKhamBenhXuTriKhoaDieuTri.setVisible(false);
                pnlKhamBenhXuTriInstructionsKhoangTrong.setVisible(true);
                setReexamDate(null);
            } else if ("Cấp toa cho về".equals(daChon)) {
                pnlKhamBenhXuTriKhoaDieuTri.setVisible(false);
                pnlKhamBenhXuTriInstructionsKhoangTrong.setVisible(true);
                if (txaKhamBenhXuTriLoiDanBacSi.getText().trim().isEmpty() || "Nhập viện".equals(txaKhamBenhXuTriLoiDanBacSi.getText().trim())) {
                    txaKhamBenhXuTriLoiDanBacSi.setText("Cấp toa cho về");
                }

            } else {
                pnlKhamBenhXuTriKhoaDieuTri.setVisible(false);
                pnlKhamBenhXuTriInstructionsKhoangTrong.setVisible(!"Chuyển tuyến".equals(daChon));
            }
            pnlKhamBenhXuTriKhung2.revalidate();
            pnlKhamBenhXuTriKhung2.repaint();
        });

        c.gridx = 0; c.gridy = 1; c.gridwidth = 1; c.weightx = 0.0; c.fill = GridBagConstraints.HORIZONTAL;
        pnlKhamBenhXuTriKhung2.add(pnlKhamBenhXuTriTraiXuTri, c);

        c.gridx = 1; c.gridy = 1; c.gridwidth = 2; c.weightx = 1.0; c.fill = GridBagConstraints.BOTH;
        pnlKhamBenhXuTriKhung2.add(pnlKhamBenhXuTriXuTriBenPhai, c);

        pnlKhamBenhXuTriKhung2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 190));
        pnlKhamBenhXuTriKhung2.setPreferredSize(new Dimension(1000, 190));

        return pnlKhamBenhXuTriKhung2;
    }

    /**
     * Nút thao tác dưới cùng bên phải: [💾 Lưu]
     */
    private JPanel buildFooterActions() {
        JPanel pnlKhamBenhXuTriChanTrang = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        pnlKhamBenhXuTriChanTrang.setBackground(Color.WHITE);

        lblKhamBenhXuTriLuuTrangThai = new JLabel("");
        lblKhamBenhXuTriLuuTrangThai.setFont(UngDungPhongChu.NHO);
        lblKhamBenhXuTriLuuTrangThai.setForeground(new Color(180, 75, 25));

        btnKhamBenhXuTriLuu = new JButton("Lưu", new SaveDiskIcon());
        btnKhamBenhXuTriLuu.setFont(UngDungPhongChu.NHO_DAM);
        btnKhamBenhXuTriLuu.setForeground(new Color(25, 30, 40));
        btnKhamBenhXuTriLuu.setBackground(Color.WHITE);
        btnKhamBenhXuTriLuu.setFocusPainted(false);
        btnKhamBenhXuTriLuu.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhXuTriLuu.setToolTipText("Lưu xử trí, hoàn thành lượt khám và khóa bệnh án");
        btnKhamBenhXuTriLuu.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(185, 195, 210), 1),
                new EmptyBorder(3, 10, 3, 10)
        ));
        lichSuBoBaoVe.protect(btnKhamBenhXuTriLuu);
        btnKhamBenhXuTriLuu.addActionListener(e -> saveKhamBenhXuTri());

        pnlKhamBenhXuTriChanTrang.add(lblKhamBenhXuTriLuuTrangThai);
        pnlKhamBenhXuTriChanTrang.add(btnKhamBenhXuTriLuu);
        updateSaveButtonState();
        return pnlKhamBenhXuTriChanTrang;
    }

    // Cập nhật lưu nút bấm trạng thái
    private void updateSaveButtonState() {
        if (btnKhamBenhXuTriLuu == null) return;
        if (dangTaiLuotKhamChiTiet || dangLuuXuTri) {
            btnKhamBenhXuTriLuu.setEnabled(false);
            btnKhamBenhXuTriLuu.setText(dangTaiLuotKhamChiTiet ? "Đang tải hồ sơ..." : "Đang lưu...");
            return;
        }
        if (hienTaiLuotKhamEmrDaKhoa || hienTaiLuotKhamDaHoanTat || hienTaiLuotKhamDaHuy) {
            btnKhamBenhXuTriLuu.setEnabled(false);
            if (hienTaiLuotKhamDaHuy) {
                btnKhamBenhXuTriLuu.setText("Đã hủy khám");
                if (lblKhamBenhXuTriLuuTrangThai != null) {
                    lblKhamBenhXuTriLuuTrangThai.setText("Lượt khám đã hủy.");
                }
            } else {
                btnKhamBenhXuTriLuu.setText(hienTaiLuotKhamEmrDaKhoa ? "Đã lưu & khóa bệnh án" : "Đã lưu xử trí");
                if (lblKhamBenhXuTriLuuTrangThai != null) {
                    lblKhamBenhXuTriLuuTrangThai.setText("Đã lưu xử trí. Chuột phải lượt khám → \"Mở Lại Bệnh Án\" để sửa.");
                }
            }
        } else {
            btnKhamBenhXuTriLuu.setEnabled(true);
            btnKhamBenhXuTriLuu.setText("Lưu");
            if (lblKhamBenhXuTriLuuTrangThai != null) {
                lblKhamBenhXuTriLuuTrangThai.setText("");
            }
        }
    }

    // Đồng bộ chẩn đoán đến nội dung chữ
    private void syncDiagnosesToText() {
        StringBuilder sb = new StringBuilder();
        String maChinhIcd = txtKhamBenhXuTriMaICDChinh.getText().trim();
        String tenChinhIcd = txtKhamBenhXuTriTenICDChinh.getText().trim();
        if (!tenChinhIcd.isEmpty()) {
            sb.append("Bệnh chính: ").append(tenChinhIcd);
            if (!maChinhIcd.isEmpty()) {
                sb.append(" (").append(maChinhIcd).append(")");
            }
            sb.append("\n");
        }

        if (moHinhPhuIcd.getSize() > 0) {
            sb.append("Bệnh kèm theo:\n");
            for (int i = 0; i < moHinhPhuIcd.getSize(); i++) {
                sb.append("- ").append(moHinhPhuIcd.getElementAt(i)).append("\n");
            }
        }

        if (txaKhamBenhXuTriTrieuChung != null) {
            String tc = txaKhamBenhXuTriTrieuChung.getText().trim();
            if (!tc.isEmpty() && !tc.equals("Triệu chứng ...")) {
                sb.append("Triệu chứng: ").append(tc).append("\n");
            }
        }

        if (txaKhamBenhXuTriKhamLamSang != null) {
            String kls = txaKhamBenhXuTriKhamLamSang.getText().trim();
            if (!kls.isEmpty() && !kls.equals("Khám lâm sàng ...")) {
                sb.append("Khám lâm sàng: ").append(kls).append("\n");
            }
        }

        txaKhamBenhXuTriChanDoanXacDinh.setText(sb.toString().trim());
    }

    // Mở chọn chẩn đoán bật lên
    private void openKhamBenhXuTriChonChanDoan(Component anchor) {
        JPopupMenu pumKhamBenhXuTriTrinhDon = new JPopupMenu();
        pumKhamBenhXuTriTrinhDon.setFont(UngDungPhongChu.NHO);

        List<ICD> catalog = fetchIcdCatalogFromServices();
        if (!catalog.isEmpty()) {
            int gioiHan = Math.min(12, catalog.size());
            for (int i = 0; i < gioiHan; i++) {
                ICD icd = catalog.get(i);
                String ma2 = icd.getMaICD() != null ? icd.getMaICD().trim() : "";
                String ten2 = icd.getTenBenh() != null ? icd.getTenBenh().trim() : "";
                String nhan = ma2.isEmpty() ? ten2 : (ten2 + " (" + ma2 + ")");
                JMenuItem mniKhamBenhXuTriPhanTu3 = new JMenuItem(nhan);
                mniKhamBenhXuTriPhanTu3.setFont(UngDungPhongChu.NHO);
                mniKhamBenhXuTriPhanTu3.addActionListener(e -> {
                    applyKhamBenhXuTriChanDoanChinh(ma2, ten2);
                });
                pumKhamBenhXuTriTrinhDon.add(mniKhamBenhXuTriPhanTu3);
            }
        } else {
            String[] cacMau = {
                    "Nhiễm khuẩn đường ruột (A09)",
                    "Viêm phế quản cấp (J20)",
                    "Viêm họng cấp (J02)",
                    "Sốt xuất huyết Dengue (A90)",
                    "Viêm dạ dày ruột cấp (K52.9)"
            };
            for (String mau : cacMau) {
                JMenuItem mniKhamBenhXuTriPhanTu2 = new JMenuItem(mau);
                mniKhamBenhXuTriPhanTu2.setFont(UngDungPhongChu.NHO);
                mniKhamBenhXuTriPhanTu2.addActionListener(e -> {
                    String hienTai = txaKhamBenhXuTriChanDoanXacDinh.getText();
                    if (hienTai.isEmpty()) {
                        txaKhamBenhXuTriChanDoanXacDinh.setText(mau);
                    } else {
                        txaKhamBenhXuTriChanDoanXacDinh.setText(hienTai + "\n" + mau);
                    }
                });
                pumKhamBenhXuTriTrinhDon.add(mniKhamBenhXuTriPhanTu2);
            }
        }

        pumKhamBenhXuTriTrinhDon.show(anchor, 0, anchor.getHeight());
    }

    // Mở mã bệnh ICD danh mục hộp thoại
    public void openKhamBenhXuTriDanhMucIcd(boolean isMain) {
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        String vanBanMa = txtKhamBenhXuTriMaICDChinh != null ? txtKhamBenhXuTriMaICDChinh.getText().trim() : "";
        String vanBanTen = txtKhamBenhXuTriTenICDChinh != null ? txtKhamBenhXuTriTenICDChinh.getText().trim() : "";
        String banDau = isMain ? (!vanBanMa.isEmpty() ? vanBanMa : vanBanTen) : "";
        ChonDanhMucIcdHopThoai dlg = new ChonDanhMucIcdHopThoai(
                chuSoHuu, banDau, fetchIcdCatalogFromServices(), (code, name) -> {
            if (isMain) {
                applyKhamBenhXuTriChanDoanChinh(code, name);
            } else {
                String dayDu = code + " - " + name;
                if (!moHinhPhuIcd.contains(dayDu)) {
                    moHinhPhuIcd.addElement(dayDu);
                }
            }
        });
        dlg.setVisible(true);
    }

    // Áp dụng chính chẩn đoán
    private void applyKhamBenhXuTriChanDoanChinh(String code, String name) {
        String c = code != null ? code.trim() : "";
        String n = name != null ? name.trim() : "";
        if (txtKhamBenhXuTriMaICDChinh != null) txtKhamBenhXuTriMaICDChinh.setText(c);
        if (txtKhamBenhXuTriTenICDChinh != null) txtKhamBenhXuTriTenICDChinh.setText(n);
        if (txaKhamBenhXuTriChanDoanXacDinh != null) {
            if (!n.isEmpty() && !c.isEmpty()) {
                txaKhamBenhXuTriChanDoanXacDinh.setText(n + " (" + c + ")");
            } else {
                txaKhamBenhXuTriChanDoanXacDinh.setText(!n.isEmpty() ? n : c);
            }
        }
    }

    // Mở phụ chẩn đoán hộp thoại
    public void openKhamBenhXuTriChanDoanKemTheo() {
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        List<String> hienTai2 = new ArrayList<>();
        for (int i = 0; i < moHinhPhuIcd.getSize(); i++) {
            hienTai2.add(moHinhPhuIcd.getElementAt(i));
        }

        ChanDoanBenhKemTheoHopThoai dlg = new ChanDoanBenhKemTheoHopThoai(chuSoHuu, hienTai2, fetchIcdCatalogFromServices(), (updatedList) -> {
            moHinhPhuIcd.clear();
            for (String phanTu : updatedList) {
                moHinhPhuIcd.addElement(phanTu);
            }
            if (moHinhPhuIcd.getSize() > 0) {
                cmpKhamBenhXuTriPhuICD.setSelectedIndex(0);
            }
        });
        dlg.setVisible(true);
    }

    // Mở ra viện tóm tắt hộp thoại
    public void openKhamBenhXuTriThongTinRaVien() {
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        ThongTinRaVienHopThoai dlg = new ThongTinRaVienHopThoai(chuSoHuu, data -> {
            if (data != null) {
                StringBuilder sb = new StringBuilder();
                if (data.tinhTrangRaVien != null && !data.tinhTrangRaVien.isEmpty()) {
                    sb.append("Tình trạng: ").append(data.tinhTrangRaVien).append(". ");
                }
                if (data.henTaiKham != null && !data.henTaiKham.isEmpty() && !"Chọn ngày".equals(data.henTaiKham)) {
                    sb.append("Hẹn tái khám: ").append(data.henTaiKham).append(". ");
                    LocalDate parsedReexam = parseReexamDate(data.henTaiKham);
                    if (parsedReexam != null) {
                        setReexamDate(parsedReexam);
                    }
                }
                if (sb.length() > 0) {
                    txaKhamBenhXuTriLoiDanBacSi.setText("Cấp toa cho về - " + sb.toString().trim());
                } else {
                    txaKhamBenhXuTriLoiDanBacSi.setText("Cấp toa cho về");
                }
            }
        });
        dlg.setVisible(true);
    }

    /**
     * Cấu hình trạng thái "Cấp toa cho về" khớp 100% media_1793376950126_1a3e6673.png
     */
    public void setCapToaChoVeState(String thoiGian, String ketQua, String maIcd, String tenIcd, String secIcd, String trieuChung, String khamLamSang, String loiDan) {
        if (thoiGian != null) txtKhamBenhXuTriThoiGianXuTri.setText(thoiGian);
        if (ketQua != null) cmpKhamBenhXuTriKetQuaDieuTri.setSelectedItem(ketQua);
        if (maIcd != null) txtKhamBenhXuTriMaICDChinh.setText(maIcd);
        if (tenIcd != null) txtKhamBenhXuTriTenICDChinh.setText(tenIcd);
        if (secIcd != null) {
            moHinhPhuIcd.clear();
            moHinhPhuIcd.addElement(secIcd);
            cmpKhamBenhXuTriPhuICD.setSelectedIndex(0);
        }
        if (trieuChung != null && txaKhamBenhXuTriTrieuChung != null) txaKhamBenhXuTriTrieuChung.setText(trieuChung);
        if (khamLamSang != null && txaKhamBenhXuTriKhamLamSang != null) txaKhamBenhXuTriKhamLamSang.setText(khamLamSang);
        if (loiDan != null) txaKhamBenhXuTriLoiDanBacSi.setText(loiDan);

        cmpKhamBenhXuTriHinhThucXuTri.setSelectedItem("Cấp toa cho về");
        if (pnlKhamBenhXuTriKhoaDieuTri != null) {
            pnlKhamBenhXuTriKhoaDieuTri.setVisible(false);
        }
    }

    // Gán nhập viện trạng thái
    public void setAdmissionState(String thoiGian, String ketQua, String maIcd, String tenIcd, String secIcd, String dept) {
        if (thoiGian != null) txtKhamBenhXuTriThoiGianXuTri.setText(thoiGian);
        if (ketQua != null) cmpKhamBenhXuTriKetQuaDieuTri.setSelectedItem(ketQua);
        if (maIcd != null) txtKhamBenhXuTriMaICDChinh.setText(maIcd);
        if (tenIcd != null) txtKhamBenhXuTriTenICDChinh.setText(tenIcd);
        if (secIcd != null) {
            moHinhPhuIcd.clear();
            moHinhPhuIcd.addElement(secIcd);
            cmpKhamBenhXuTriPhuICD.setSelectedIndex(0);
        }
        cmpKhamBenhXuTriHinhThucXuTri.setSelectedItem("Nhập viện");
        if (pnlKhamBenhXuTriKhoaDieuTri != null) {
            pnlKhamBenhXuTriKhoaDieuTri.setVisible(true);
        }
        if (dept != null && cmpKhamBenhXuTriKhoaDieuTri != null) {
            cmpKhamBenhXuTriKhoaDieuTri.setSelectedItem(dept);
        }
    }

    /**
     * Cấu hình trạng thái "Điều trị ngoại trú" khớp 100% media_1793379640679_89d5bbca.jpg
     */
    public void setOutpatientState(String thoiGian, String ketQua, String maIcd, String tenIcd, String khoaNgoaiTru, String loiDan) {
        if (thoiGian != null) txtKhamBenhXuTriThoiGianXuTri.setText(thoiGian);
        if (ketQua != null) cmpKhamBenhXuTriKetQuaDieuTri.setSelectedItem(ketQua);
        if (maIcd != null) txtKhamBenhXuTriMaICDChinh.setText(maIcd);
        if (tenIcd != null) txtKhamBenhXuTriTenICDChinh.setText(tenIcd);
        if (loiDan != null) txaKhamBenhXuTriLoiDanBacSi.setText(loiDan);

        cmpKhamBenhXuTriHinhThucXuTri.setSelectedItem("Điều trị ngoại trú");
        if (lblKhamBenhXuTriKhoa != null) {
            lblKhamBenhXuTriKhoa.setText("Khoa tiếp nhận ngoại trú");
        }
        if (pnlKhamBenhXuTriKhoaDieuTri != null) {
            pnlKhamBenhXuTriKhoaDieuTri.setVisible(true);
        }
        if (cmpKhamBenhXuTriKhoaDieuTri != null) {
            populateRealDepartmentsDropdown(khoaNgoaiTru);
        }
    }

    // Lấy cbo hinh thuc xu tri
    JComboBox<String> getCboKetQuaDieuTri() { return cmpKhamBenhXuTriKetQuaDieuTri; }

    public JComboBox<String> getCboHinhThucXuTri() {
        return cmpKhamBenhXuTriHinhThucXuTri;
    }

    // Lấy cbo khoa dieu tri
    public JComboBox<String> getCboKhoaDieuTri() {
        return cmpKhamBenhXuTriKhoaDieuTri;
    }

    // Lấy pnl khoa dieu tri
    public JPanel getPnlKhoaDieuTri() {
        return pnlKhamBenhXuTriKhoaDieuTri;
    }

    // Lấy txt trieu chung
    public JTextArea getTxtTrieuChung() {
        return txaKhamBenhXuTriTrieuChung;
    }

    // Lấy txt kham lam sang
    public JTextArea getTxtKhamLamSang() {
        return txaKhamBenhXuTriKhamLamSang;
    }

    // Lấy txt loi dan bac si
    public JTextArea getTxtLoiDanBacSi() {
        return txaKhamBenhXuTriLoiDanBacSi;
    }

    private String hienTaiMaBenhNhan = "22001770";
    private String hienTaiTenBenhNhan = "NGUYỄN THỊ LIÊN";
    private String hienTaiBenhNhanTuoi = "38";
    private String hienTaiBenhNhanGioiTinh = "Nữ";
    private String hienTaiBenhNhanDiaChi = "Xã Mường Lai, Huyện Lục Yên, Tỉnh Yên Bái";
    private String hienTaiTenBacSi = "bieuCBT";

    // Gán bệnh nhân thông tin
    public void setPatientInfo(String code, String name, String age, String gender, String address, String doctor) {
        setPatientInfo(code, name, age, gender, address, doctor, null);
    }

    /** Nạp đầy đủ thông tin bệnh nhân kèm chẩn đoán hiện tại từ CSDL (`ChanDoan` / `ICD`). */
    public void setPatientInfo(String code, String name, String age, String gender,
                               String address, String doctor, String diagnosisDisplay) {
        if (code != null) this.hienTaiMaBenhNhan = code;
        if (name != null) this.hienTaiTenBenhNhan = name;
        if (age != null) this.hienTaiBenhNhanTuoi = age;
        if (gender != null) this.hienTaiBenhNhanGioiTinh = gender;
        if (address != null) this.hienTaiBenhNhanDiaChi = address;
        if (doctor != null) this.hienTaiTenBacSi = doctor;
        if (diagnosisDisplay != null) {
            setPatientDiagnosis(diagnosisDisplay);
        }
    }

    // Gán bệnh nhân chẩn đoán
    public void setPatientDiagnosis(String diagnosisDisplay) {
        String diag = diagnosisDisplay != null ? diagnosisDisplay.trim() : "";
        if (diag.isEmpty()) {
            applyKhamBenhXuTriChanDoanChinh("", "");
            return;
        }
        int sep = diag.indexOf(" - ");
        if (sep > 0) {
            applyKhamBenhXuTriChanDoanChinh(diag.substring(0, sep).trim(), diag.substring(sep + 3).trim());
            return;
        }
        int dauGach = diag.indexOf('-');
        if (dauGach > 0 && dauGach <= 8 && !diag.substring(0, dauGach).contains(" ")) {
            applyKhamBenhXuTriChanDoanChinh(diag.substring(0, dauGach).trim(), diag.substring(dauGach + 1).trim());
            return;
        }
        for (ICD icd : fetchIcdCatalogFromServices()) {
            if (icd != null && icd.getMaICD() != null && diag.equalsIgnoreCase(icd.getMaICD().trim())) {
                applyKhamBenhXuTriChanDoanChinh(icd.getMaICD().trim(), icd.getTenBenh() != null ? icd.getTenBenh().trim() : "");
                return;
            }
        }
        applyKhamBenhXuTriChanDoanChinh("", diag);
    }

    private static final DateTimeFormatter DINH_DANG_TAI_KHAM = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(java.time.format.ResolverStyle.STRICT);

    // Dựng tái khám control khung
    private JPanel buildReexamControlPanel() {
        JPanel pnlKhamBenhXuTriBao = new JPanel(new BorderLayout(0, 2));
        pnlKhamBenhXuTriBao.setBackground(Color.WHITE);

        JLabel lblKhamBenhXuTriHenTaiKhamTuyChon = new JLabel("Hẹn tái khám (tùy chọn)");
        lblKhamBenhXuTriHenTaiKhamTuyChon.setFont(UngDungPhongChu.NHO);
        lblKhamBenhXuTriHenTaiKhamTuyChon.setForeground(new Color(30, 35, 45));

        JPanel pnlKhamBenhXuTriDong = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        pnlKhamBenhXuTriDong.setOpaque(false);

        JPanel pnlKhamBenhXuTriNgay = new JPanel(new BorderLayout());
        pnlKhamBenhXuTriNgay.setBackground(Color.WHITE);
        pnlKhamBenhXuTriNgay.setBorder(new LineBorder(new Color(185, 195, 210), 1));
        pnlKhamBenhXuTriNgay.setPreferredSize(new Dimension(112, 24));

        txtKhamBenhXuTriNgayHenTaiKham = new JTextField();
        txtKhamBenhXuTriNgayHenTaiKham.setFont(UngDungPhongChu.NHO);
        txtKhamBenhXuTriNgayHenTaiKham.setHorizontalAlignment(SwingConstants.CENTER);
        txtKhamBenhXuTriNgayHenTaiKham.setBorder(new EmptyBorder(2, 4, 2, 4));
        txtKhamBenhXuTriNgayHenTaiKham.setToolTipText("Định dạng dd/MM/yyyy (VD: 25/11/2026). Để trống nếu không hẹn tái khám.");

        JButton btnKhamBenhXuTriNhanhTaiKham = new JButton("▾");
        btnKhamBenhXuTriNhanhTaiKham.setFont(UngDungPhongChu.NHO);
        btnKhamBenhXuTriNhanhTaiKham.setPreferredSize(new Dimension(18, 22));
        btnKhamBenhXuTriNhanhTaiKham.setBackground(new Color(245, 247, 250));
        btnKhamBenhXuTriNhanhTaiKham.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(205, 214, 226)));
        btnKhamBenhXuTriNhanhTaiKham.setFocusPainted(false);
        btnKhamBenhXuTriNhanhTaiKham.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnKhamBenhXuTriNhanhTaiKham.addActionListener(e -> openKhamBenhXuTriMenuHenTaiKham(btnKhamBenhXuTriNhanhTaiKham));

        pnlKhamBenhXuTriNgay.add(txtKhamBenhXuTriNgayHenTaiKham, BorderLayout.CENTER);
        pnlKhamBenhXuTriNgay.add(btnKhamBenhXuTriNhanhTaiKham, BorderLayout.EAST);

        JLabel lblKhamBenhXuTriSau = new JLabel("Sau:");
        lblKhamBenhXuTriSau.setFont(UngDungPhongChu.NHO);
        txtKhamBenhXuTriSoNgayTaiKham = new JTextField("0");
        txtKhamBenhXuTriSoNgayTaiKham.setFont(UngDungPhongChu.NHO);
        txtKhamBenhXuTriSoNgayTaiKham.setPreferredSize(new Dimension(34, 24));
        txtKhamBenhXuTriSoNgayTaiKham.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel lblKhamBenhXuTriNgay = new JLabel("ngày");
        lblKhamBenhXuTriNgay.setFont(UngDungPhongChu.NHO_DAM);
        lblKhamBenhXuTriNgay.setForeground(new Color(180, 25, 25));

        pnlKhamBenhXuTriDong.add(pnlKhamBenhXuTriNgay);
        pnlKhamBenhXuTriDong.add(Box.createHorizontalStrut(4));
        pnlKhamBenhXuTriDong.add(lblKhamBenhXuTriSau);
        pnlKhamBenhXuTriDong.add(txtKhamBenhXuTriSoNgayTaiKham);
        pnlKhamBenhXuTriDong.add(lblKhamBenhXuTriNgay);

        pnlKhamBenhXuTriBao.add(lblKhamBenhXuTriHenTaiKhamTuyChon, BorderLayout.NORTH);
        pnlKhamBenhXuTriBao.add(pnlKhamBenhXuTriDong, BorderLayout.CENTER);
        wireReexamFieldListeners();
        return pnlKhamBenhXuTriBao;
    }

    // Hiển thị tái khám nhanh menu
    private void openKhamBenhXuTriMenuHenTaiKham(Component anchor) {
        JPopupMenu pumKhamBenhXuTriTrinhDon2 = new JPopupMenu();
        int[] cacDoLech = {2, 7, 14, 30};
        String[] cacNhan = {"2 ngày sau", "1 tuần sau (7 ngày)", "2 tuần sau (14 ngày)", "1 tháng sau (30 ngày)"};
        for (int i = 0; i < cacDoLech.length; i++) {
            int soNgay = cacDoLech[i];
            JMenuItem mniKhamBenhXuTriPhanTu = new JMenuItem(cacNhan[i]);
            mniKhamBenhXuTriPhanTu.setFont(UngDungPhongChu.NHO);
            mniKhamBenhXuTriPhanTu.addActionListener(e -> setReexamDate(LocalDate.now().plusDays(soNgay)));
            pumKhamBenhXuTriTrinhDon2.add(mniKhamBenhXuTriPhanTu);
        }
        pumKhamBenhXuTriTrinhDon2.addSeparator();
        JMenuItem mniKhamBenhXuTriXoaNgayHen = new JMenuItem("Xóa ngày hẹn");
        mniKhamBenhXuTriXoaNgayHen.setFont(UngDungPhongChu.NHO);
        mniKhamBenhXuTriXoaNgayHen.addActionListener(e -> setReexamDate(null));
        pumKhamBenhXuTriTrinhDon2.add(mniKhamBenhXuTriXoaNgayHen);
        pumKhamBenhXuTriTrinhDon2.show(anchor, 0, anchor.getHeight());
    }

    // Kết nối tái khám ô nhập các bộ lắng nghe sự kiện
    private void wireReexamFieldListeners() {
        txtKhamBenhXuTriSoNgayTaiKham.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { syncFromDays(); }
            @Override public void removeUpdate(DocumentEvent e) { syncFromDays(); }
            @Override public void changedUpdate(DocumentEvent e) { syncFromDays(); }

            // Đồng bộ từ số ngày
            private void syncFromDays() {
                if (dangCapNhatTaiKhamCacTruong) return;
                String tho = txtKhamBenhXuTriSoNgayTaiKham.getText().trim();
                dangCapNhatTaiKhamCacTruong = true;
                try {
                    if (tho.isEmpty() || "0".equals(tho)) {
                        ngayDaChonTaiKham = null;
                        txtKhamBenhXuTriNgayHenTaiKham.setText("");
                        return;
                    }
                    int soNgay = Integer.parseInt(tho);
                    if (soNgay > 0) {
                        LocalDate dich = LocalDate.now().plusDays(soNgay);
                        ngayDaChonTaiKham = dich;
                        txtKhamBenhXuTriNgayHenTaiKham.setText(dich.format(DINH_DANG_TAI_KHAM));
                    } else {
                        ngayDaChonTaiKham = null;
                        txtKhamBenhXuTriNgayHenTaiKham.setText("");
                    }
                } catch (NumberFormatException ignored) {
                } finally {
                    dangCapNhatTaiKhamCacTruong = false;
                }
            }
        });

        txtKhamBenhXuTriNgayHenTaiKham.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { syncFromDate(); }
            @Override public void removeUpdate(DocumentEvent e) { syncFromDate(); }
            @Override public void changedUpdate(DocumentEvent e) { syncFromDate(); }

            // Đồng bộ từ ngày
            private void syncFromDate() {
                if (dangCapNhatTaiKhamCacTruong) return;
                String tho = txtKhamBenhXuTriNgayHenTaiKham.getText().trim();
                dangCapNhatTaiKhamCacTruong = true;
                try {
                    if (tho.isEmpty()) {
                        ngayDaChonTaiKham = null;
                        txtKhamBenhXuTriSoNgayTaiKham.setText("0");
                        return;
                    }
                    LocalDate parsed = parseReexamDate(tho);
                    if (parsed != null) {
                        ngayDaChonTaiKham = parsed;
                        long diff = Math.max(0L, ChronoUnit.DAYS.between(LocalDate.now(), parsed));
                        txtKhamBenhXuTriSoNgayTaiKham.setText(String.valueOf(diff));
                    }
                } finally {
                    dangCapNhatTaiKhamCacTruong = false;
                }
            }
        });
    }

    // Gán tái khám ngày
    public void setReexamDate(LocalDate date) {
        this.ngayDaChonTaiKham = date;
        dangCapNhatTaiKhamCacTruong = true;
        try {
            if (txtKhamBenhXuTriNgayHenTaiKham != null) {
                txtKhamBenhXuTriNgayHenTaiKham.setText(date != null ? date.format(DINH_DANG_TAI_KHAM) : "");
            }
            if (txtKhamBenhXuTriSoNgayTaiKham != null) {
                long diff = date != null ? Math.max(0L, ChronoUnit.DAYS.between(LocalDate.now(), date)) : 0L;
                txtKhamBenhXuTriSoNgayTaiKham.setText(String.valueOf(diff));
            }
        } finally {
            dangCapNhatTaiKhamCacTruong = false;
        }
    }

    // Xác định tái khám ngày cho lưu
    public LocalDate resolveReexamDateForSave() {
        if (txtKhamBenhXuTriNgayHenTaiKham != null && !txtKhamBenhXuTriNgayHenTaiKham.getText().trim().isEmpty()) {
            LocalDate parsed = parseReexamDate(txtKhamBenhXuTriNgayHenTaiKham.getText().trim());
            if (parsed != null) return parsed;
        }
        if (txtKhamBenhXuTriSoNgayTaiKham != null) {
            try {
                int soNgay = Integer.parseInt(txtKhamBenhXuTriSoNgayTaiKham.getText().trim());
                if (soNgay > 0) return LocalDate.now().plusDays(soNgay);
            } catch (NumberFormatException ignored) {
            }
        }
        return ngayDaChonTaiKham;
    }

    // Phân tích tái khám ngày
    static LocalDate parseReexamDate(String text) {
        if (text == null || text.isBlank()) return null;
        String daLamSach = text.trim();
        for (DateTimeFormatter fmt : new DateTimeFormatter[]{DINH_DANG_TAI_KHAM, DateTimeFormatter.ISO_LOCAL_DATE}) {
            try {
                return LocalDate.parse(daLamSach, fmt);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    // Lấy mã bệnh ICD danh mục từ các dịch vụ
    private List<ICD> fetchIcdCatalogFromServices() {
        if (cacDichVuThanhVien == null || cacDichVuThanhVien.examQueue() == null) return List.of();
        try {
            return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue())).findDanhMucChanDoanIcd("");
        } catch (Exception ignored) {
            return List.of();
        }
    }

    // Xác định mã bệnh ICD mã định danh
    private Integer resolveIcdId(String code) {
        if (code == null || code.isBlank()) return null;
        String q = code.trim();
        for (ICD icd : fetchIcdCatalogFromServices()) {
            if (icd != null && icd.getMaICD() != null && q.equalsIgnoreCase(icd.getMaICD().trim())) {
                return icd.getId();
            }
        }
        return null;
    }

    // Lấy txt ngay hen tai kham
    public JTextField getTxtNgayHenTaiKham() { return txtKhamBenhXuTriNgayHenTaiKham; }
    // Lấy txt so ngay tai kham
    public JTextField getTxtSoNgayTaiKham() { return txtKhamBenhXuTriSoNgayTaiKham; }
    // Lấy đang chọn tái khám ngày
    public LocalDate getSelectedReexamDate() { return ngayDaChonTaiKham; }

    // In lại phiếu hẹn bằng ngày hẹn và lời dặn đã lưu, kể cả bệnh án đã khóa.
    public void openKhamBenhXuTriLichHenTaiKham() {
        if (GraphicsEnvironment.isHeadless()) return;
        int maLuotKham = hienTaiMaLuotKham;
        int theHe = luotKhamChiTietTheHe;
        var auth = KhamBenhPhienNguCanh.current();
        if (maLuotKham <= 0 || auth == null || !auth.isValid()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn lượt khám trong phiên làm việc hợp lệ.",
                    "Phiếu Hẹn Tái Khám", JOptionPane.WARNING_MESSAGE);
            return;
        }
        java.util.function.BooleanSupplier vanHienTai = () -> isDisplayable()
                && maLuotKham == hienTaiMaLuotKham && theHe == luotKhamChiTietTheHe
                && auth.equals(KhamBenhPhienNguCanh.current());
        vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen.load(
                () -> vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue())).getChiTietLuotKham(maLuotKham).orElse(null),
                visit -> {
                    if (!vanHienTai.getAsBoolean()) return;
                    if (visit == null || visit.getMaCoSo() != auth.idCoSo()) {
                        JOptionPane.showMessageDialog(this, "Không tải được dữ liệu lượt khám để in phiếu hẹn.",
                                "Phiếu Hẹn Tái Khám", JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    if (visit.getNgayHenTaiKham() == null) {
                        JOptionPane.showMessageDialog(this,
                                "Lượt khám chưa có ngày hẹn tái khám đã lưu. Vui lòng nhập và lưu ngày hẹn ở tab Xử Trí.",
                                "Phiếu Hẹn Tái Khám", JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }
                    openKhamBenhXuTriLichHenTaiKham(visit.getNgayHenTaiKham(), visit.getLoiDanBacSi());
                }, error -> {
                    if (vanHienTai.getAsBoolean()) {
                        JOptionPane.showMessageDialog(this, "Không tải được phiếu hẹn tái khám. Vui lòng thử lại.",
                                "Phiếu Hẹn Tái Khám", JOptionPane.WARNING_MESSAGE);
                    }
                });
    }

    private void openKhamBenhXuTriLichHenTaiKham(LocalDate displayDate, String instructions) {
        if (displayDate == null || GraphicsEnvironment.isHeadless()) return;
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        LocalDate homNay = LocalDate.now();
        String thoiGianLichHen = String.format("Ngày %02d tháng %02d năm %04d",
                displayDate.getDayOfMonth(), displayDate.getMonthValue(), displayDate.getYear());
        String ngayChuoi = String.format("Ngày %02d tháng %02d năm %04d",
                homNay.getDayOfMonth(), homNay.getMonthValue(), homNay.getYear());
        PhieuHenTaiKhamInHopThoai dlg = new PhieuHenTaiKhamInHopThoai(
                chuSoHuu,
                hienTaiMaBenhNhan,
                hienTaiTenBenhNhan,
                hienTaiBenhNhanTuoi,
                hienTaiBenhNhanGioiTinh,
                hienTaiBenhNhanDiaChi,
                thoiGianLichHen,
                instructions,
                ngayChuoi,
                hienTaiTenBacSi
        );
        dlg.setVisible(true);
    }

    // Gán tái khám các ô nhập cho phép thao tác
    private void setReexamInputsEnabled(boolean enabled) {
        if (txtKhamBenhXuTriNgayHenTaiKham != null) txtKhamBenhXuTriNgayHenTaiKham.setEnabled(enabled);
        if (txtKhamBenhXuTriSoNgayTaiKham != null) txtKhamBenhXuTriSoNgayTaiKham.setEnabled(enabled);
    }

    private void populateRealDepartmentsDropdown(String preferredDept) {
        if (cmpKhamBenhXuTriKhoaDieuTri == null) return;
        int theHe = ++khoaTaiTheHe;
        var nguCanh = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        int maCoSo = nguCanh != null ? nguCanh.idCoSo() : 0;
        dieuTriCacKhoa.clear();
        cmpKhamBenhXuTriKhoaDieuTri.setModel(new DefaultComboBoxModel<>(new String[]{"Đang tải khoa điều trị..."}));
        cmpKhamBenhXuTriKhoaDieuTri.setEnabled(false);
        java.util.function.Consumer<List<Khoa>> apDung = departments -> {
            if (theHe != khoaTaiTheHe) return;
            dieuTriCacKhoa.clear();
            dieuTriCacKhoa.addAll(departments);
            var moHinh = new DefaultComboBoxModel<String>();
            var cacTen = departments.stream().collect(java.util.stream.Collectors.groupingBy(
                    Khoa::getTenKhoa, java.util.stream.Collectors.counting()));
            for (Khoa khoa2 : departments) {
                String ten2 = khoa2.getTenKhoa();
                moHinh.addElement(cacTen.get(ten2) > 1 ? ten2 + " (#" + khoa2.getId() + ")" : ten2);
            }
            if (moHinh.getSize() == 0) moHinh.addElement("Không có khoa điều trị hợp lệ");
            cmpKhamBenhXuTriKhoaDieuTri.setModel(moHinh);
            cmpKhamBenhXuTriKhoaDieuTri.setEnabled(!departments.isEmpty());
            cmpKhamBenhXuTriKhoaDieuTri.setSelectedIndex(-1);
            if (preferredDept != null && cacTen.getOrDefault(preferredDept, 0L) == 1L)
                cmpKhamBenhXuTriKhoaDieuTri.setSelectedItem(preferredDept);
        };
        if (GraphicsEnvironment.isHeadless()) {
            apDung.accept(vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue())).getDanhSachKhoaDieuTri(maCoSo));
            return;
        }
        new SwingWorker<List<Khoa>, Void>() {
            protected List<Khoa> doInBackground() { return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue())).getDanhSachKhoaDieuTri(maCoSo); }
            protected void done() {
                try { apDung.accept(get()); }
                catch (Exception ex) { apDung.accept(List.of()); }
            }
        }.execute();
    }

    private Integer selectedTreatmentDepartmentId() {
        int chiSo = cmpKhamBenhXuTriKhoaDieuTri.getSelectedIndex();
        return chiSo >= 0 && chiSo < dieuTriCacKhoa.size() ? dieuTriCacKhoa.get(chiSo).getId() : null;
    }

    static LocalDateTime parseDispositionTime(String text) {
        return LocalDateTime.parse(text.trim(), DateTimeFormatter.ofPattern("HH:mm dd/MM/uuuu")
                .withResolverStyle(java.time.format.ResolverStyle.STRICT));
    }

    private void populateTransferRoomsDropdown() {
        int theHe = ++khoaTaiTheHe;
        tuyChonChuyenPhong.clear();
        cmpKhamBenhXuTriKhoaDieuTri.setModel(new DefaultComboBoxModel<>(new String[]{"Đang tải phòng khám..."}));
        cmpKhamBenhXuTriKhoaDieuTri.setEnabled(false);
        var nguCanh = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        if (nguCanh == null) return;
        Integer nguonPhong = hienTaiMaPhong;
        new SwingWorker<List<PhongKham>, Void>() {
            @Override protected List<PhongKham> doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue())).getDanhSachPhongKhamDangHoatDong(nguCanh.idCoSo()).stream()
                        .filter(room -> room.getId() != null && !room.getId().equals(nguonPhong)).toList();
            }

            @Override protected void done() {
                if (theHe != khoaTaiTheHe) return;
                var moHinh = new DefaultComboBoxModel<String>();
                try {
                    tuyChonChuyenPhong.addAll(get());
                    for (PhongKham phong : tuyChonChuyenPhong) {
                        String khoa2 = phong.getKhoa() != null ? " (" + phong.getKhoa().getTenKhoa() + ")" : "";
                        moHinh.addElement(phong.getId() + " - " + phong.getTenPhong() + khoa2);
                    }
                    if (moHinh.getSize() == 0) moHinh.addElement("Không có phòng khám đích hợp lệ");
                } catch (Exception ex) {
                    moHinh.addElement("Không tải được danh sách phòng khám");
                }
                cmpKhamBenhXuTriKhoaDieuTri.setModel(moHinh);
                cmpKhamBenhXuTriKhoaDieuTri.setEnabled(!tuyChonChuyenPhong.isEmpty());
                if (!tuyChonChuyenPhong.isEmpty()) cmpKhamBenhXuTriKhoaDieuTri.setSelectedIndex(-1);
            }
        }.execute();
    }

    // Xác định đang chọn chuyển phòng khám phòng khám mã định danh
    private Integer resolveSelectedTransferRoomId() {
        if (!tuyChonChuyenPhong.isEmpty() && cmpKhamBenhXuTriKhoaDieuTri != null && cmpKhamBenhXuTriKhoaDieuTri.getSelectedIndex() >= 0
                && cmpKhamBenhXuTriKhoaDieuTri.getSelectedIndex() < tuyChonChuyenPhong.size()) {
            return tuyChonChuyenPhong.get(cmpKhamBenhXuTriKhoaDieuTri.getSelectedIndex()).getId();
        }
        return null;
    }

    // Xử lý lưu disposition
    private void saveKhamBenhXuTri() {
        if (lichSuBoBaoVe.isReadOnly() || dangTaiLuotKhamChiTiet || dangLuuXuTri) return;
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm dd/MM/yyyy");
        if (txtKhamBenhXuTriThoiGianXuTri != null && txtKhamBenhXuTriThoiGianXuTri.getText().trim().equals(":   /  /")) {
            txtKhamBenhXuTriThoiGianXuTri.setText(sdf.format(new Date()));
        }

        if (cacDichVuThanhVien == null || hienTaiMaLuotKham <= 0 ||
                vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current() == null) {
            JOptionPane.showMessageDialog(this, "Chưa có lượt khám hoặc phiên bác sĩ hợp lệ.",
                    "Không thể lưu xử trí", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (hienTaiLuotKhamEmrDaKhoa || hienTaiLuotKhamDaHoanTat || hienTaiLuotKhamDaHuy) {
            JOptionPane.showMessageDialog(this,
                    "Lượt khám này đã lưu xử trí / khóa bệnh án, không thể lưu tiếp.\n"
                            + "Nếu cần chỉnh sửa hoặc xử trí lại, vui lòng chuột phải vào lượt khám và chọn \"Mở Lại Bệnh Án\".",
                    "Bệnh án đã lưu xử trí", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        if (txtKhamBenhXuTriNgayHenTaiKham != null && !txtKhamBenhXuTriNgayHenTaiKham.getText().trim().isEmpty()
                && parseReexamDate(txtKhamBenhXuTriNgayHenTaiKham.getText().trim()) == null) {
            JOptionPane.showMessageDialog(this, "Ngày hẹn tái khám chưa đúng định dạng dd/MM/yyyy.",
                    "Ngày tái khám không hợp lệ", JOptionPane.WARNING_MESSAGE);
            return;
        }

        LocalDateTime thoiGianXuTri = null;
        if (txtKhamBenhXuTriThoiGianXuTri != null && !txtKhamBenhXuTriThoiGianXuTri.getText().trim().isEmpty()) {
            try {
                thoiGianXuTri = parseDispositionTime(txtKhamBenhXuTriThoiGianXuTri.getText());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Thời gian xử trí chưa đúng định dạng HH:mm dd/MM/yyyy.",
                        "Thời gian xử trí không hợp lệ", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }

        String chinhChanDoan = (txaKhamBenhXuTriChanDoanXacDinh != null && !txaKhamBenhXuTriChanDoanXacDinh.getText().isBlank())
                ? txaKhamBenhXuTriChanDoanXacDinh.getText().trim()
                : (!txtKhamBenhXuTriTenICDChinh.getText().isBlank() ? txtKhamBenhXuTriTenICDChinh.getText().trim() : "Khám bệnh");
        String bacSiHuongDan = txaKhamBenhXuTriLoiDanBacSi != null ? txaKhamBenhXuTriLoiDanBacSi.getText().trim() : "";
        String xuTri = cmpKhamBenhXuTriHinhThucXuTri != null ? (String) cmpKhamBenhXuTriHinhThucXuTri.getSelectedItem() : "Cấp toa cho về";
        boolean laChuyenPhong = "Chuyển phòng khám".equalsIgnoreCase(xuTri);
        boolean laHoanTatKham = !laChuyenPhong;

        KetQuaDieuTri ketQua2 = switch (String.valueOf(cmpKhamBenhXuTriKetQuaDieuTri.getSelectedItem())) {
            case "Khỏi" -> KetQuaDieuTri.KHOI;
            case "Đỡ, giảm" -> KetQuaDieuTri.DO_GIAM;
            case "Không thay đổi" -> KetQuaDieuTri.KHONG_THAY_DOI;
            case "Nặng hơn" -> KetQuaDieuTri.NANG_HON;
            case "Tử vong" -> KetQuaDieuTri.TU_VONG;
            default -> null;
        };
        HuongXuTri huong = switch (java.util.Objects.toString(xuTri, "")) {
            case "Cấp toa cho về", "Điều trị ngoại trú" -> HuongXuTri.CHO_VE_TOA;
            case "Nhập viện" -> HuongXuTri.NHAP_VIEN_NOI_TRU;
            case "Chuyển tuyến" -> HuongXuTri.CHUYEN_TUYEN_TREN;
            case "Chuyển phòng khám" -> HuongXuTri.CHUYEN_CHUYEN_KHOA;
            case "Bỏ khám" -> HuongXuTri.BO_KHAM;
            case "Tử vong" -> HuongXuTri.TU_VONG;
            case CU_TAI_LIEU -> HuongXuTri.CAP_GIAY_TO;
            case CU_THEO_DOI -> HuongXuTri.THEO_DOI;
            default -> null;
        };
        if (hienTaiMaBacSi <= 0 || huong == null) {
            JOptionPane.showMessageDialog(this, "Bác sĩ hoặc hình thức xử trí chưa hợp lệ.",
                    "Không thể lưu xử trí", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (huong != HuongXuTri.TU_VONG && ketQua2 == KetQuaDieuTri.TU_VONG) {
            JOptionPane.showMessageDialog(this, "Kết quả tử vong phải đi cùng hình thức xử trí Tử vong.");
            return;
        }
        if (huong == HuongXuTri.TU_VONG) ketQua2 = KetQuaDieuTri.TU_VONG;
        if (huong == HuongXuTri.CAP_GIAY_TO) {
            JOptionPane.showMessageDialog(this, "Chức năng cấp giấy tờ chưa được triển khai."); return;
        }
        if (huong == HuongXuTri.THEO_DOI) {
            JOptionPane.showMessageDialog(this, "Lượt khám đang theo dõi. Chọn hình thức xử trí kết thúc khi hoàn tất khám."); return;
        }
        if ((huong == HuongXuTri.TU_VONG || huong == HuongXuTri.BO_KHAM)
                && JOptionPane.showConfirmDialog(this,
                    "Xác nhận ghi nhận " + xuTri + " cho " + hienTaiTenBenhNhan + " (" + hienTaiMaBenhNhan + ")?",
                    "Xác nhận xử trí", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
        Integer dichMaKhoa = null;
        if ("Nhập viện".equals(xuTri) || "Điều trị ngoại trú".equals(xuTri)) {
            dichMaKhoa = selectedTreatmentDepartmentId();
            if (dichMaKhoa == null) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn khoa điều trị hợp lệ."); return;
            }
        }
        String chuyenKhamDich = txtKhamBenhXuTriReferralDestination.getText().trim();
        String lyDoChuyenKham = txtKhamBenhXuTriReferralReason.getText().trim();
        if (huong == HuongXuTri.CHUYEN_TUYEN_TREN && (chuyenKhamDich.isEmpty() || lyDoChuyenKham.isEmpty())) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập cơ sở tiếp nhận và lý do chuyển tuyến."); return;
        }

        Integer chuyenMaPhong = laChuyenPhong ? resolveSelectedTransferRoomId() : null;
        if (laChuyenPhong && (chuyenMaPhong == null || chuyenMaPhong <= 0)) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn phòng khám chuyển đến.",
                    "Thiếu phòng khám đích", JOptionPane.WARNING_MESSAGE);
            return;
        }

        HinhThucDieuTri loaiDieuTri = "Nhập viện".equals(xuTri)
                ? HinhThucDieuTri.NOI_TRU : HinhThucDieuTri.NGOAI_TRU;
        String vanBanDieuTriHuong = null;
        if (("Điều trị ngoại trú".equals(xuTri) || "Nhập viện".equals(xuTri))
                && cmpKhamBenhXuTriKhoaDieuTri != null && cmpKhamBenhXuTriKhoaDieuTri.getSelectedItem() != null) {
            vanBanDieuTriHuong = xuTri + " - " + cmpKhamBenhXuTriKhoaDieuTri.getSelectedItem().toString().trim();
        }

        LocalDate ngayTaiKham = (huong == HuongXuTri.TU_VONG || huong == HuongXuTri.BO_KHAM)
                ? null : resolveReexamDateForSave();
        Integer maChinhIcd2 = resolveIcdId(txtKhamBenhXuTriMaICDChinh != null ? txtKhamBenhXuTriMaICDChinh.getText() : "");
        var auth = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();

        AddChanDoanCommand diagCmd = new AddChanDoanCommand(
                hienTaiMaLuotKham,
                hienTaiMaBacSi,
                maChinhIcd2,
                chinhChanDoan,
                true,
                "XAC_DINH",
                auth
        );

        List<AddChanDoanCommand> phuCacLenh = new ArrayList<>();
        if (moHinhPhuIcd != null) {
            for (int i = 0; i < moHinhPhuIcd.getSize(); i++) {
                String banGhi = moHinhPhuIcd.getElementAt(i);
                if (banGhi == null || banGhi.isBlank()) continue;
                String maGiay = "";
                String tenGiay = banGhi.trim();
                int sep = tenGiay.indexOf(" - ");
                if (sep > 0) {
                    maGiay = tenGiay.substring(0, sep).trim();
                    tenGiay = tenGiay.substring(sep + 3).trim();
                } else {
                    int dauGach = tenGiay.indexOf('-');
                    if (dauGach > 0 && dauGach <= 8 && !tenGiay.substring(0, dauGach).contains(" ")) {
                        maGiay = tenGiay.substring(0, dauGach).trim();
                        tenGiay = tenGiay.substring(dauGach + 1).trim();
                    }
                }
                if (!tenGiay.isEmpty()) {
                    phuCacLenh.add(new AddChanDoanCommand(
                            hienTaiMaLuotKham, hienTaiMaBacSi, resolveIcdId(maGiay),
                            tenGiay, false, "KEM_THEO", auth));
                }
            }
        }

        String vanBanTrieuChung = cleanPlaceholder(txaKhamBenhXuTriTrieuChung, "Triệu chứng ...");
        String vanBanLamSangKham = cleanPlaceholder(txaKhamBenhXuTriKhamLamSang, "Khám lâm sàng ...");
        UpdateEMRLamSangRecordCommand lamSangLenh = (vanBanTrieuChung != null || vanBanLamSangKham != null)
                ? new UpdateEMRLamSangRecordCommand(
                        hienTaiMaLuotKham, hienTaiMaBacSi,
                        vanBanTrieuChung, null, null, null, vanBanLamSangKham,
                        null, null, null, auth)
                : null;

        TransferLuotKhamCommand chuyenLenh = laChuyenPhong
                ? new TransferLuotKhamCommand(hienTaiMaLuotKham, chuyenMaPhong, TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL, bacSiHuongDan, auth)
                : null;

        CompleteKhamCommand hoanTatLenh = laHoanTatKham
                ? new CompleteKhamCommand(
                        hienTaiMaLuotKham, hienTaiMaBacSi, ketQua2, huong,
                        bacSiHuongDan, ngayTaiKham, thoiGianXuTri,
                        loaiDieuTri, vanBanDieuTriHuong, null, auth)
                        .withDestination(dichMaKhoa, chuyenKhamDich, lyDoChuyenKham)
                : null;

        final int daLuuMaLuotKham = hienTaiMaLuotKham;
        final String daLuuMaBenhNhan = hienTaiMaBenhNhan;
        final String daLuuTenBenhNhan = hienTaiTenBenhNhan;
        final String daLuuDich = laChuyenPhong ? cmpKhamBenhXuTriKhoaDieuTri.getSelectedItem().toString()
                : dichMaKhoa != null ? dieuTriCacKhoa.get(cmpKhamBenhXuTriKhoaDieuTri.getSelectedIndex()).getTenKhoa() : "";
        dangLuuXuTri = true;
        updateSaveButtonState();


        SwingWorker<String, Void> tacVuNen = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected String doInBackground() {
                try {
                    return KhamBenhCompositionRoot.completeDispositionWithAutoStart(
                            cacDichVuThanhVien, diagCmd, phuCacLenh, lamSangLenh, hoanTatLenh, chuyenLenh, laHoanTatKham);
                } catch (Exception ex) {
                    return "Lưu xử trí thất bại. Vui lòng thử lại.";
                }
            }
            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                boolean daLuu = false;
                try {
                    String loi2 = get();
                    if (loi2 != null) {
                        JOptionPane.showMessageDialog(KhamBenhXuTriThe.this, loi2,
                                "Không thể lưu xử trí", JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    daLuu = true;
                    if (hienTaiMaLuotKham != daLuuMaLuotKham) return;
                    hienTaiLuotKhamDaHoanTat = laHoanTatKham && huong != HuongXuTri.BO_KHAM;
                    hienTaiLuotKhamDaHuy = huong == HuongXuTri.BO_KHAM;
                    updateSaveButtonState();
                    if (laChuyenPhong) {
                        if (!GraphicsEnvironment.isHeadless()) {
                            String nhanPhong = daLuuDich;
                            Window chuSoHuu = SwingUtilities.getWindowAncestor(KhamBenhXuTriThe.this);
                            new vn.clinicmanagement.desktop.modules.print.khambenh.xutri.PhieuChuyenPhongKhamInHopThoai(
                                    chuSoHuu, daLuuTenBenhNhan, daLuuMaBenhNhan, nhanPhong).setVisible(true);
                        }
                    } else if (laHoanTatKham && huong == HuongXuTri.NHAP_VIEN_NOI_TRU) {
                        openKhamBenhXuTriPhieuNhapVien(daLuuDich, chinhChanDoan);
                    } else if ("Điều trị ngoại trú".equals(xuTri) && cacDichVuThanhVien.treatmentIntake() != null) {
                        JOptionPane.showMessageDialog(KhamBenhXuTriThe.this,
                                "Đã gửi chỉ định ngoại trú đến " + daLuuDich + ".",
                                "Tiếp nhận điều trị", JOptionPane.INFORMATION_MESSAGE);
                        if (ngayTaiKham != null) openKhamBenhXuTriLichHenTaiKham(ngayTaiKham, bacSiHuongDan);
                    } else if (huong == HuongXuTri.CHUYEN_TUYEN_TREN) {
                        vn.clinicmanagement.desktop.modules.print.khambenh.xutri.InPhieuChiDinhChuyenTuyen.openHoTroInPhieuChuyenTuyen(
                                SwingUtilities.getWindowAncestor(KhamBenhXuTriThe.this), daLuuMaBenhNhan, daLuuTenBenhNhan,
                                chinhChanDoan, chuyenKhamDich, lyDoChuyenKham, bacSiHuongDan);
                    } else if (laHoanTatKham
                            && huong != HuongXuTri.TU_VONG
                            && huong != HuongXuTri.BO_KHAM
                            && ngayTaiKham != null) {
                        openKhamBenhXuTriLichHenTaiKham(ngayTaiKham, bacSiHuongDan);
                    } else {
                        JOptionPane.showMessageDialog(KhamBenhXuTriThe.this,
                                laHoanTatKham && huong != HuongXuTri.BO_KHAM
                                        ? "Đã lưu xử trí, hoàn thành lượt khám và khóa bệnh án."
                                        : "Đã lưu thông tin xử trí vào CSDL thành công.",
                                "Lưu Xử Trí", JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(KhamBenhXuTriThe.this,
                            "Không thể hoàn tất hiển thị kết quả. Vui lòng tải lại lượt khám để kiểm tra trạng thái đã lưu.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                } finally {
                    dangLuuXuTri = false;
                    updateSaveButtonState();
                    if (daLuu && batXuTriDaLuuHamGoiLai != null) batXuTriDaLuuHamGoiLai.run();
                }
            }
        };
        tacVuNen.execute();
    }

    // Mở nhập viện biểu mẫu hộp thoại
    private void openKhamBenhXuTriPhieuNhapVien(String targetDepartment, String primaryDiagnosis) {
        if (GraphicsEnvironment.isHeadless()) return;
        LuotKham luotKham = null;
        if (cacDichVuThanhVien != null && cacDichVuThanhVien.examQueue() != null && hienTaiMaLuotKham > 0) {
            try {
                luotKham = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue())).getChiTietLuotKham(hienTaiMaLuotKham).orElse(null);
            } catch (Exception ignored) {}
        }
        var duLieu = vn.clinicmanagement.desktop.modules.print.khambenh.benhan.PhieuKhamVaoVienXemTruocKhung.fromVisit(
                luotKham,
                hienTaiMaBenhNhan,
                hienTaiTenBenhNhan,
                hienTaiBenhNhanTuoi,
                hienTaiBenhNhanGioiTinh,
                hienTaiBenhNhanDiaChi,
                primaryDiagnosis,
                targetDepartment,
                "PK Khám Bệnh");
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        new vn.clinicmanagement.desktop.modules.print.khambenh.benhan.PhieuKhamVaoVienInHopThoai(chuSoHuu, duLieu).setVisible(true);
    }

    // Xử lý sạch chữ gợi ý
    private static String cleanPlaceholder(JTextArea txaKhamBenhXuTriArea, String placeholder) {
        if (txaKhamBenhXuTriArea == null) return null;
        String vanBan = txaKhamBenhXuTriArea.getText().trim();
        return (vanBan.isEmpty() || vanBan.equals(placeholder)) ? null : vanBan;
    }

    public static class DocumentSheetIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 24; }
        @Override public int getIconHeight() { return 28; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = 18;
            int h = 22;
            int gap = 5;
            int px = x + 3;
            int py = y + 3;

            // Tờ giấy trắng viền xám xanh
            Polygon p = new Polygon();
            p.addPoint(px, py);
            p.addPoint(px + w - gap, py);
            p.addPoint(px + w, py + gap);
            p.addPoint(px + w, py + h);
            p.addPoint(px, py + h);

            g2.setColor(Color.WHITE);
            g2.fillPolygon(p);
            g2.setColor(new Color(160, 180, 205));
            g2.drawPolygon(p);

            // Góc gấp hình tam giác
            Polygon daGiacGap = new Polygon();
            daGiacGap.addPoint(px + w - gap, py);
            daGiacGap.addPoint(px + w - gap, py + gap);
            daGiacGap.addPoint(px + w, py + gap);
            g2.setColor(new Color(230, 240, 252));
            g2.fillPolygon(daGiacGap);
            g2.setColor(new Color(160, 180, 205));
            g2.drawPolygon(daGiacGap);

            // Cây bút vẽ xiên góc dưới phải khớp media_1793376950126_1a3e6673.png
            g2.setColor(new Color(0, 102, 204));
            g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(px + w - 4, py + h - 2, px + w + 1, py + h - 7);
            g2.setColor(new Color(40, 60, 90));
            g2.drawLine(px + w - 5, py + h - 1, px + w - 4, py + h - 2);

            g2.dispose();
        }
    }

    public static class DiagnosisFolderIcon implements Icon {
        @Override public int getIconWidth() { return 20; }
        @Override public int getIconHeight() { return 16; }

        // Vẽ biểu tượng trên giao diện
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(225, 238, 250));
            g2.fillRoundRect(x + 1, y + 4, 18, 11, 2, 2);
            g2.setColor(new Color(125, 160, 195));
            g2.drawRoundRect(x + 1, y + 4, 18, 11, 2, 2);
            g2.setColor(new Color(190, 218, 242));
            g2.fillRect(x + 3, y + 2, 7, 4);
            g2.setColor(new Color(125, 160, 195));
            g2.drawLine(x + 3, y + 2, x + 10, y + 2);
            g2.drawLine(x + 10, y + 2, x + 12, y + 4);
            g2.dispose();
        }
    }

    public static class SaveDiskIcon implements Icon {
        // Vẽ biểu tượng trên giao diện
        @Override public int getIconWidth() { return 15; }
        @Override public int getIconHeight() { return 15; }
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Đĩa mềm màu tím violet chuẩn biểu tượng Lưu trong ảnh thực tế
            g2.setColor(new Color(110, 60, 140));
            g2.fillRoundRect(x + 1, y + 1, 13, 13, 2, 2);
            g2.setColor(Color.WHITE);
            g2.fillRect(x + 4, y + 2, 7, 4);
            g2.fillRect(x + 3, y + 8, 9, 5);
            g2.setColor(new Color(110, 60, 140));
            g2.fillRect(x + 7, y + 2, 2, 3);

            g2.dispose();
        }
    }
}

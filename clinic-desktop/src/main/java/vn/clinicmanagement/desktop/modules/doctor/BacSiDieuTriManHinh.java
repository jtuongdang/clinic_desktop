package vn.clinicmanagement.desktop.modules.doctor;

import vn.clinicmanagement.desktop.core.components.TabChuaKetNoi;
import vn.clinicmanagement.desktop.modules.examination.components.tabs.KhamBenhBenhAnDienTuThe;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.MucLuotKham;

import vn.clinicmanagement.desktop.modules.doctor.model.BenhNhanKhamDuLieu;

import vn.clinicmanagement.desktop.modules.doctor.components.BacSiHangDoiThanhBen;

import vn.clinicmanagement.desktop.modules.doctor.components.BacSiTienSuKhung;

import vn.clinicmanagement.desktop.modules.doctor.components.BacSiLamSangBieuMau;

import vn.clinicmanagement.desktop.modules.doctor.components.BacSiHanhDongThanh;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.reception.get.GetBacSiHangDoiQuery;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;
import vn.clinicmanagement.desktop.core.diagnostics.MayTinhTacVuNenChanDoanLoi;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Màn hình Bàn Khám Bác Sĩ & Quản Lý Điều Trị (Doctor Station)
 * Đóng gói độc lập trong package vn.clinicmanagement.desktop.modules.doctor
 * Tách biệt hoàn toàn với Admin và các phân hệ khác để dễ mở rộng & bảo trì.
 */
public class BacSiDieuTriManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Điều Trị";

    private static final ZoneId NGHIEP_VU_MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");

    private final BacSiCompositionRoot.Services cacDichVuThanhVien;
    private final PhienVongDoiDichVu phienVongDoiDichVu;
    private final BiConsumer<BenhNhanKhamDuLieu, MucLuotKham> moKhamBenh;
    private final Map<MucLuotKham, JButton> khamBenhCacNut = new EnumMap<>(MucLuotKham.class);
    private PhanQuyenNguCanh phamViDaHienThiHangDoi;
    private final List<SwingWorker<?, ?>> tacVuDangChay = new CopyOnWriteArrayList<>();
    private final AtomicLong lamMoiTrinhTu = new AtomicLong();
    private final AtomicLong khungHienThiPhienMocThoiGian = new AtomicLong();

    private BacSiHanhDongThanh cmpBacSiDieuTriHanhDong;
    private BacSiHangDoiThanhBen cmpBacSiDieuTriHangDoiBen;
    private BacSiLamSangBieuMau cmpBacSiDieuTriLamSangBieuMau;
    private BacSiTienSuKhung cmpBacSiDieuTriLichSu;
    private JTabbedPane tabBacSiDieuTriLamSangThe;
    private KhamBenhBenhAnDienTuThe cmpBacSiDieuTriTheBenhAnBanGhi;
    private BenhNhanKhamDuLieu hienTaiBenhNhan;

    public BacSiDieuTriManHinh() {
        this(resolveDefaultServices(), null);
    }

    public BacSiDieuTriManHinh(BacSiCompositionRoot.Services services) {
        this(services, null);
    }

    public BacSiDieuTriManHinh(BacSiCompositionRoot.Services services, PhienVongDoiDichVu sessionLifecycleService) {
        this(services, sessionLifecycleService, null);
    }

    public BacSiDieuTriManHinh(BacSiCompositionRoot.Services services, PhienVongDoiDichVu sessionLifecycleService,
                             BiConsumer<BenhNhanKhamDuLieu, MucLuotKham> openExamination) {
        super("treatment", TIEU_DE, "👨‍⚕️");
        this.cacDichVuThanhVien = services;
        this.phienVongDoiDichVu = sessionLifecycleService;
        this.moKhamBenh = openExamination;
        buildUI();
    }

    // Xác định mặc định các dịch vụ
    private static BacSiCompositionRoot.Services resolveDefaultServices() {
        try {
            return BacSiCompositionRoot.createDefault();
        } catch (Exception ex) {
            return null;
        }
    }

    // Dựng các thành phần hiển thị trên giao diện
    private void buildUI() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        // 1. Top Action Bar + Banner tóm tắt bệnh nhân
        cmpBacSiDieuTriHanhDong = new BacSiHanhDongThanh();
        cmpBacSiDieuTriHanhDong.setOnActionClickListener(this::xuLyBacSiDieuTriThaoTacTheoNut);
        cmpBacSiDieuTriHanhDong.getBtnPrint().setEnabled(false);
        cmpBacSiDieuTriHanhDong.getBtnPrint().setToolTipText("Mở bệnh án ngoại trú đã lưu để xem trước khi in.");
        add(cmpBacSiDieuTriHanhDong, BorderLayout.NORTH);

        // 2. Main Split: Cột trái (Hàng đợi) + Cột phải (Hồ sơ khám)
        JSplitPane splBacSiDieuTriChinhTach = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splBacSiDieuTriChinhTach.setDividerLocation(250);
        splBacSiDieuTriChinhTach.setDividerSize(4);
        splBacSiDieuTriChinhTach.setBorder(null);

        // Cột trái
        cmpBacSiDieuTriHangDoiBen = new BacSiHangDoiThanhBen(new ArrayList<>());
        cmpBacSiDieuTriHangDoiBen.setOnPatientSelectedListener(this::xuLyBacSiDieuTriKhiChonBenhNhan);
        splBacSiDieuTriChinhTach.setLeftComponent(cmpBacSiDieuTriHangDoiBen);

        // Cột phải
        JPanel pnlBacSiDieuTriPhaiLamViec = new JPanel(new BorderLayout());
        pnlBacSiDieuTriPhaiLamViec.setBackground(Color.WHITE);

        tabBacSiDieuTriLamSangThe = new JTabbedPane();
        tabBacSiDieuTriLamSangThe.setFont(UngDungPhongChu.THAN_DAM);

        // Tab "Bệnh Nhân"
        JPanel pnlBacSiDieuTriTheBenhNhan = new JPanel(new BorderLayout(0, 4));
        pnlBacSiDieuTriTheBenhNhan.setBackground(Color.WHITE);
        pnlBacSiDieuTriTheBenhNhan.setBorder(new EmptyBorder(8, 12, 8, 12));

        cmpBacSiDieuTriLamSangBieuMau = new BacSiLamSangBieuMau();
        pnlBacSiDieuTriTheBenhNhan.add(cmpBacSiDieuTriLamSangBieuMau, BorderLayout.NORTH);

        cmpBacSiDieuTriLichSu = new BacSiTienSuKhung();
        pnlBacSiDieuTriTheBenhNhan.add(cmpBacSiDieuTriLichSu, BorderLayout.CENTER);

        tabBacSiDieuTriLamSangThe.addTab("Bệnh Nhân", pnlBacSiDieuTriTheBenhNhan);
        addExaminationLink("Công Khám", MucLuotKham.CONG_KHAM);
        addExaminationLink("Thuốc", MucLuotKham.THUOC);
        addExaminationLink("Xử Trí", MucLuotKham.XU_TRI);
        if (cacDichVuThanhVien != null && cacDichVuThanhVien.medicalRecord() != null && phienVongDoiDichVu != null) {
            cmpBacSiDieuTriTheBenhAnBanGhi = new KhamBenhBenhAnDienTuThe(cacDichVuThanhVien.medicalRecord(), this::currentAuthorizationContext);
            tabBacSiDieuTriLamSangThe.addTab("BA Điện Tử", cmpBacSiDieuTriTheBenhAnBanGhi);
            tabBacSiDieuTriLamSangThe.addChangeListener(event -> capNhatBacSiDieuTriBenhAnDangChon());
        } else {
            TabChuaKetNoi.addTo(tabBacSiDieuTriLamSangThe, "BA Điện Tử");
        }

        pnlBacSiDieuTriPhaiLamViec.add(tabBacSiDieuTriLamSangThe, BorderLayout.CENTER);
        splBacSiDieuTriChinhTach.setRightComponent(pnlBacSiDieuTriPhaiLamViec);

        add(splBacSiDieuTriChinhTach, BorderLayout.CENTER);
    }

    // Thêm khám bệnh link
    private void addExaminationLink(String title, MucLuotKham section) {
        if (moKhamBenh == null) {
            TabChuaKetNoi.addTo(tabBacSiDieuTriLamSangThe, title);
            return;
        }
        JPanel pnlBacSiDieuTriNoiDung = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnBacSiDieuTriMo = new JButton("Mở " + title + " tại Khám Bệnh");
        btnBacSiDieuTriMo.setName("doctor.open." + section.name());
        btnBacSiDieuTriMo.setEnabled(false);
        btnBacSiDieuTriMo.addActionListener(event -> {
            var nguoiThucHien = currentAuthorizationContext();
            if (nguoiThucHien == null || !nguoiThucHien.equals(phamViDaHienThiHangDoi)
                    || hienTaiBenhNhan == null || hienTaiBenhNhan.getVisitId() <= 0) return;
            moKhamBenh.accept(hienTaiBenhNhan, section);
        });
        khamBenhCacNut.put(section, btnBacSiDieuTriMo);
        pnlBacSiDieuTriNoiDung.add(btnBacSiDieuTriMo);
        tabBacSiDieuTriLamSangThe.addTab(title, pnlBacSiDieuTriNoiDung);
    }

    // Xử lý sự kiện bệnh nhân thay đổi
    private void xuLyBacSiDieuTriKhiChonBenhNhan(BenhNhanKhamDuLieu p) {
        this.hienTaiBenhNhan = p;
        khamBenhCacNut.values().forEach(btnBacSiDieuTriThaoTac2 -> btnBacSiDieuTriThaoTac2.setEnabled(
                phamViDaHienThiHangDoi != null && p != null && p.getVisitId() > 0));
        cmpBacSiDieuTriHanhDong.capNhatBacSiThanhThaoTacTheoBenhNhan(p);
        cmpBacSiDieuTriLamSangBieuMau.capNhatBacSiBieuMauLamSangTheoBenhNhan(p);
        cmpBacSiDieuTriLichSu.capNhatBacSiLichSuTheoBenhNhan(p);
        cmpBacSiDieuTriHanhDong.getBtnPrint().setEnabled(cmpBacSiDieuTriTheBenhAnBanGhi != null && selectedMedicalVisit() > 0);
        capNhatBacSiDieuTriBenhAnDangChon();
    }

    // Xử lý đang chọn y tế lượt khám
    private int selectedMedicalVisit() {
        var nguoiThucHien = currentAuthorizationContext();
        return nguoiThucHien != null && nguoiThucHien.equals(phamViDaHienThiHangDoi) && hienTaiBenhNhan != null
                ? hienTaiBenhNhan.getVisitId() : 0;
    }

    // Cập nhật y tế hồ sơ
    private void capNhatBacSiDieuTriBenhAnDangChon() {
        if (cmpBacSiDieuTriTheBenhAnBanGhi == null) return;
        if (tabBacSiDieuTriLamSangThe.getSelectedComponent() == cmpBacSiDieuTriTheBenhAnBanGhi) {
            cmpBacSiDieuTriTheBenhAnBanGhi.openVisit(selectedMedicalVisit());
        } else {
            cmpBacSiDieuTriTheBenhAnBanGhi.clear();
        }
    }

    // Xử lý bác sĩ thao tác
    private void xuLyBacSiDieuTriThaoTacTheoNut(String action) {
        if (action == null) return;
        switch (action) {
            case "Làm mới" -> refreshData();
            case "Bệnh Án" -> {
                if (tabBacSiDieuTriLamSangThe != null && tabBacSiDieuTriLamSangThe.getTabCount() > 0) {
                    if (cmpBacSiDieuTriTheBenhAnBanGhi == null) tabBacSiDieuTriLamSangThe.setSelectedIndex(0);
                    else tabBacSiDieuTriLamSangThe.setSelectedComponent(cmpBacSiDieuTriTheBenhAnBanGhi);
                }
            }
            case "Thuốc/VT" -> {
                int chiSo = tabBacSiDieuTriLamSangThe.indexOfTab("Thuốc");
                if (chiSo >= 0 && tabBacSiDieuTriLamSangThe.isEnabledAt(chiSo)) tabBacSiDieuTriLamSangThe.setSelectedIndex(chiSo);
            }
            case "Tìm Kiếm" -> {
                if (cmpBacSiDieuTriHangDoiBen != null) {
                    cmpBacSiDieuTriHangDoiBen.requestFocusInWindow();
                }
            }
            case "In" -> inBacSiDieuTriTomTatBenhNhan();
            case "Menu" -> {
                if (isShowing() && !java.awt.GraphicsEnvironment.isHeadless()) {
                    JOptionPane.showMessageDialog(this,
                            "Menu tác vụ mở rộng của Bác sĩ đang hoạt động.",
                            "Tác Vụ Bác Sĩ",
                            JOptionPane.INFORMATION_MESSAGE);
                }
            }
            default -> {}
        }
    }

    // In bệnh nhân tóm tắt
    public void inBacSiDieuTriTomTatBenhNhan() {
        if (cmpBacSiDieuTriTheBenhAnBanGhi == null || selectedMedicalVisit() <= 0) {
            cmpBacSiDieuTriHanhDong.getBtnPrint().setEnabled(false);
            if (cmpBacSiDieuTriTheBenhAnBanGhi != null) cmpBacSiDieuTriTheBenhAnBanGhi.clear();
            return;
        }
        tabBacSiDieuTriLamSangThe.setSelectedComponent(cmpBacSiDieuTriTheBenhAnBanGhi);
        capNhatBacSiDieuTriBenhAnDangChon();
    }

    // Xử lý sự kiện hiện
    @Override
    public void onShow() {
        refreshData();
    }

    // Xử lý sự kiện ẩn
    @Override
    public void onHide() {
        khungHienThiPhienMocThoiGian.incrementAndGet();
        cancelInFlightWorkers();
        phamViDaHienThiHangDoi = null;
        cmpBacSiDieuTriHangDoiBen.setPatients(List.of());
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        if (cacDichVuThanhVien == null || cacDichVuThanhVien.doctorQueue() == null) {
            cmpBacSiDieuTriHangDoiBen.setPatients(List.of());
            xuLyBacSiDieuTriKhiChonBenhNhan(null);
            return;
        }

        cancelInFlightWorkers();
        phamViDaHienThiHangDoi = null;
        cmpBacSiDieuTriHanhDong.getBtnPrint().setEnabled(false);
        if (cmpBacSiDieuTriTheBenhAnBanGhi != null) cmpBacSiDieuTriTheBenhAnBanGhi.clear();
        khamBenhCacNut.values().forEach(btnBacSiDieuTriThaoTac -> btnBacSiDieuTriThaoTac.setEnabled(false));

        PhanQuyenNguCanh phanQuyenNguCanh = currentAuthorizationContext();
        KiemToanTacNhanNguCanh kiemToanNguCanh = currentAuditActorContext();
        if (phanQuyenNguCanh == null) {
            cmpBacSiDieuTriHangDoiBen.setPatients(List.of());
            xuLyBacSiDieuTriKhiChonBenhNhan(null);
            return;
        }

        long mocThoiGian = khungHienThiPhienMocThoiGian.get();
        long trinhTu = lamMoiTrinhTu.incrementAndGet();

        SwingWorker<KetQua<List<TiepDonHangDoiMatHang>>, Void> tacVuNen = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected KetQua<List<TiepDonHangDoiMatHang>> doInBackground() {
                GetBacSiHangDoiQuery truyVan = new GetBacSiHangDoiQuery(
                        LocalDate.now(NGHIEP_VU_MUI_GIO), phanQuyenNguCanh, kiemToanNguCanh);
                return cacDichVuThanhVien.doctorQueue().handle(truyVan);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                tacVuDangChay.remove(this);
                if (mocThoiGian != khungHienThiPhienMocThoiGian.get() || trinhTu != lamMoiTrinhTu.get() || isCancelled()) {
                    return;
                }
                try {
                    KetQua<List<TiepDonHangDoiMatHang>> ketQua = get();
                    if (ketQua != null && ketQua.isSuccess()) {
                        List<TiepDonHangDoiMatHang> cacPhanTu = ketQua.getValue().orElse(List.of());
                        if (phienVongDoiDichVu != null
                                && !phanQuyenNguCanh.equals(currentAuthorizationContext())) {
                            cmpBacSiDieuTriHangDoiBen.setPatients(List.of());
                            return;
                        }
                        List<BenhNhanKhamDuLieu> mapped = new ArrayList<>();
                        DateTimeFormatter boDinhDang = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
                        for (TiepDonHangDoiMatHang phanTu : cacPhanTu) {
                            if (phanTu == null) continue;
                            String gioDangKy = phanTu.thoiDiemDangKy() != null
                                    ? phanTu.thoiDiemDangKy().format(boDinhDang)
                                    : "";
                            mapped.add(new BenhNhanKhamDuLieu(
                                    phanTu.tenBenhNhan(),
                                    phanTu.maBenhNhan() != null ? phanTu.maBenhNhan() : "",
                                    "-",
                                    "-",
                                    "-",
                                    "",
                                    "-",
                                    "-",
                                    "",
                                    gioDangKy,
                                    phanQuyenNguCanh.maVaiTro(),
                                    phanTu.tenPhong() != null ? phanTu.tenPhong() : "",
                                    phanTu.trangThai() != null ? phanTu.trangThai() : "",
                                    "",
                                    phanTu.idLuotKham(),
                                    phanTu.ngayKham()
                            ));
                        }
                        phamViDaHienThiHangDoi = phanQuyenNguCanh;
                        cmpBacSiDieuTriHangDoiBen.setPatients(mapped);
                    } else {
                        cmpBacSiDieuTriHangDoiBen.setPatients(List.of());
                        xuLyBacSiDieuTriKhiChonBenhNhan(null);
                    }
                } catch (InterruptedException ex) {
                    MayTinhTacVuNenChanDoanLoi.restoreInterruptStatus();
                } catch (CancellationException ex) {
                    // Normal worker cancellation
                } catch (ExecutionException ex) {
                    cmpBacSiDieuTriHangDoiBen.setPatients(List.of());
                    xuLyBacSiDieuTriKhiChonBenhNhan(null);
                }
            }
        };

        tacVuDangChay.add(tacVuNen);
        tacVuNen.execute();
    }

    // Hủy trong flight workers
    public void cancelInFlightWorkers() {
        for (SwingWorker<?, ?> tacVuNen : tacVuDangChay) {
            tacVuNen.cancel(true);
        }
        tacVuDangChay.clear();
    }

    // Lấy trong flight workers số lượng
    public int getInFlightWorkersCount() {
        return tacVuDangChay.size();
    }

    // Lấy các dịch vụ
    public BacSiCompositionRoot.Services getServices() {
        return cacDichVuThanhVien;
    }

    // Lấy hàng chờ khám thanh bên
    public BacSiHangDoiThanhBen getQueueSidebar() {
        return cmpBacSiDieuTriHangDoiBen;
    }

    // Lấy thao tác thanh
    public BacSiHanhDongThanh getActionBar() {
        return cmpBacSiDieuTriHanhDong;
    }

    // Lấy lâm sàng biểu mẫu
    public BacSiLamSangBieuMau getClinicalForm() {
        return cmpBacSiDieuTriLamSangBieuMau;
    }

    // Lấy lịch sử khung
    public BacSiTienSuKhung getHistoryPanel() {
        return cmpBacSiDieuTriLichSu;
    }

    // Lấy lâm sàng các thẻ
    public JTabbedPane getClinicalTabs() {
        return tabBacSiDieuTriLamSangThe;
    }

    // Lấy thông tin hiện tại authorization ngữ cảnh
    private PhanQuyenNguCanh currentAuthorizationContext() {
        if (phienVongDoiDichVu != null) {
            return phienVongDoiDichVu.currentAuthorizationContext().orElse(null);
        }
        NguoiDungPhien phien = NguoiDungPhien.getInstance();
        int maNhanVien = phien.getUserId() > 0 ? phien.getUserId() : 1;
        int maVaiTro = phien.getRoleId() > 0 ? phien.getRoleId() : 1;
        String maVaiTro2 = phien.getRoleCode() != null && !phien.getRoleCode().isBlank()
                ? phien.getRoleCode() : "DOCTOR";
        int maCoSo = phien.getFacilityId() > 0 ? phien.getFacilityId() : 1;
        int maKhoa = phien.getDepartmentId() > 0 ? phien.getDepartmentId() : 1;
        UUID maPhien;
        try {
            maPhien = phien.getSessionId() != null ? UUID.fromString(phien.getSessionId()) : UUID.randomUUID();
        } catch (Exception ex) {
            maPhien = UUID.randomUUID();
        }
        return new PhanQuyenNguCanh(maNhanVien, maVaiTro, maVaiTro2, maCoSo, maKhoa, maPhien);
    }

    // Lấy thông tin hiện tại kiểm toán actor ngữ cảnh
    private KiemToanTacNhanNguCanh currentAuditActorContext() {
        if (phienVongDoiDichVu != null) {
            return phienVongDoiDichVu.currentAuditActorContext().orElse(null);
        }
        NguoiDungPhien phien = NguoiDungPhien.getInstance();
        int maNhanVien = phien.getUserId() > 0 ? phien.getUserId() : 1;
        int maVaiTro = phien.getRoleId() > 0 ? phien.getRoleId() : 1;
        String maVaiTro2 = phien.getRoleCode() != null && !phien.getRoleCode().isBlank()
                ? phien.getRoleCode() : "DOCTOR";
        int maCoSo = phien.getFacilityId() > 0 ? phien.getFacilityId() : 1;
        int maKhoa = phien.getDepartmentId() > 0 ? phien.getDepartmentId() : 1;
        String maMayTram = phien.getWorkstationId();
        if (maMayTram == null || maMayTram.isBlank()) {
            maMayTram = "DOCTOR-01";
        }
        return new KiemToanTacNhanNguCanh(maNhanVien, maVaiTro, maVaiTro2, maCoSo, maKhoa, maMayTram, UUID.randomUUID());
    }
}

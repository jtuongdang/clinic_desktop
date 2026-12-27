package vn.clinicmanagement.desktop.modules.reception.manhinh;

import vn.clinicmanagement.application.reception.handler.HangDoiTiepDonHandler;
import vn.clinicmanagement.application.examination.handler.HangDoiKhamBenhHandler;
import vn.clinicmanagement.application.cls.handler.ChiDinhCanLamSangHandler;
import vn.clinicmanagement.application.reception.print.PhieuDangKyKhamDTO;
import vn.clinicmanagement.application.examination.transfer.TransferLuotKhamCommand;
import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;
import vn.clinicmanagement.desktop.modules.reception.TiepDonCompositionRoot;

import vn.clinicmanagement.desktop.modules.reception.dangky.DangKyKhamNhapLieuNgoaiLe;
import vn.clinicmanagement.desktop.modules.reception.thongbao.TiepDonManHinhThongBaoChinhSach;

import vn.clinicmanagement.desktop.modules.print.khambenh.xutri.PhieuChuyenPhongKhamInHopThoai;


import vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonBangTheoDoiRepository;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.lichhen.LichHenTiepDonRepository;

import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.DatHen;

import vn.clinicmanagement.desktop.modules.reception.giaodien.TiepDonThanhCongCu;

import vn.clinicmanagement.desktop.modules.reception.giaodien.TiepDonChanTrangThanh;

import vn.clinicmanagement.desktop.modules.reception.dangky.DangKyKhamBenhBieuMau;

import vn.clinicmanagement.desktop.modules.reception.giaodien.YTeBatLenBoChon;

import vn.clinicmanagement.desktop.modules.reception.dangky.TrangThaiPhongKhamKhung;

import vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamHandler;
import vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamQuery;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongHandler;
import vn.clinicmanagement.application.reception.get.GetHoatDongTiepDonPhongQuery;
import vn.clinicmanagement.application.reception.get.GetTiepDonHangDoiHandler;
import vn.clinicmanagement.application.reception.get.GetTiepDonHangDoiQuery;
import vn.clinicmanagement.application.reception.search.BenhNhanSearchMatHang;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiMatHang;
import vn.clinicmanagement.application.reception.queue.TiepDonHangDoiAnhChup;
import vn.clinicmanagement.application.reception.queue.TiepDonLichSuKhamMatHang;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanCommand;
import vn.clinicmanagement.application.reception.register.RegisterBenhNhanHandler;
import vn.clinicmanagement.application.reception.register.DangKyBienNhan;
import vn.clinicmanagement.application.reception.search.SearchBenhNhanHandler;
import vn.clinicmanagement.application.reception.search.SearchBenhNhanQuery;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.diagnostics.MayTinhTacVuNenChanDoanLoi;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.desktop.core.session.NguoiDungPhien;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.service.DanhMucDichVu;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.sql.SQLException;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Phân hệ Đón Tiếp & Đăng Ký Khám Bệnh (EHC Reception Station).
 * Khớp 100% chi tiết trong ảnh chụp mẫu:
 * - Thanh công cụ đỉnh (Menu, In, Làm mới, Bệnh nhân mới, Cửa đón tiếp 2, Gọi số tiếp theo)
 * - Khung nhập liệu hành chính bệnh nhân & thẻ BHYT
 * - Dải 9 Tab lâm sàng và 3 cột bảng trạng thái phòng khám
 * - Thanh phím tắt chân trang: F1 (Mới), F2 (Lưu), F3 (In phiếu), F4 (Thẻ KCB)
 */
public class DangKyKhamBenhManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Đăng Ký Khám Bệnh";
    private final GetPhieuDangKyKhamHandler boXuLyInPhieu;
    private Integer cuoiDaDangKyMaLuotKham;
    private boolean dangXemTruocBanIn;
    private boolean dangKyDangLuu;
    private boolean lichHenDangLuu;
    private JDialog hopThoaiInXemTruoc;


    private static final ZoneId PHONG_KHAM_MUI_GIO = ZoneId.of("Asia/Ho_Chi_Minh");

    private final TiepDonThanhCongCu cmpTiepDonDangKyKhamBenhTrenCongCu;
    private final DangKyKhamBenhBieuMau cmpTiepDonDangKyKhamBenhBieuMau;
    private final TrangThaiPhongKhamKhung cmpTiepDonDangKyKhamBenhTrangThai;
    private final TiepDonChanTrangThanh cmpTiepDonDangKyKhamBenhChanTrang;

    private final TiepDonCompositionRoot gocKhoiTaoUngDung;
    private final GetTiepDonHangDoiHandler boXuLyHangDoiThanhVien;
    private final GetHoatDongTiepDonPhongHandler boXuLyCacPhongThanhVien;
    private final RegisterBenhNhanHandler boXuLyDangKyBenhNhan;
    private final SearchBenhNhanHandler boXuLyTimKiemCacBenhNhan;
    private final IChiDinhDichVuRepository dichVuKhoLuuTruThanhVien;
    private final PhienVongDoiDichVu phienVongDoiDichVu;
    private final PhienVongDoiDichVu.SessionListener phienBoLangNghe;

    private final List<SwingWorker<?, ?>> tacVuDangChay = new CopyOnWriteArrayList<>();
    private final AtomicLong khungHienThiPhienMocThoiGian = new AtomicLong();
    private final AtomicLong lamMoiTrinhTu = new AtomicLong();
    private final AtomicLong timKiemTrinhTu = new AtomicLong();
    private volatile boolean daGiaiPhong;
    private Clock hangDoiDongHo = Clock.system(PHONG_KHAM_MUI_GIO);

    // Các điểm móc kiểm thử không cần giao diện.
    private volatile String cuoiThongBaoLoi;
    private volatile String thongBaoCuoiThongTin;
    private java.util.function.Consumer<String> loiBoLangNghe;
    private java.util.function.Consumer<RegisterBenhNhanCommand> boTiepNhanLenhKiemThu;

    public DangKyKhamBenhManHinh() {
        this(new TiepDonCompositionRoot(), null);
    }

    public DangKyKhamBenhManHinh(TiepDonCompositionRoot compositionRoot) {
        this(compositionRoot, null);
    }

    public DangKyKhamBenhManHinh(TiepDonCompositionRoot compositionRoot, PhienVongDoiDichVu sessionLifecycleService) {
        this(
                compositionRoot != null ? compositionRoot.getGetReceptionQueueHandler() : null,
                compositionRoot != null ? compositionRoot.getGetActiveReceptionRoomsHandler() : null,
                compositionRoot != null ? compositionRoot.getRegisterPatientHandler() : null,
                compositionRoot != null ? compositionRoot.getSearchPatientsHandler() : null,
                compositionRoot,
                sessionLifecycleService
        );
    }

    public DangKyKhamBenhManHinh(
            GetTiepDonHangDoiHandler queueHandler,
            GetHoatDongTiepDonPhongHandler roomsHandler,
            RegisterBenhNhanHandler registerPatientHandler,
            SearchBenhNhanHandler searchPatientsHandler,
            PhienVongDoiDichVu sessionLifecycleService) {
        this(queueHandler, roomsHandler, registerPatientHandler, searchPatientsHandler, null, sessionLifecycleService);
    }

    private DangKyKhamBenhManHinh(
            GetTiepDonHangDoiHandler queueHandler,
            GetHoatDongTiepDonPhongHandler roomsHandler,
            RegisterBenhNhanHandler registerPatientHandler,
            SearchBenhNhanHandler searchPatientsHandler,
            TiepDonCompositionRoot compositionRoot,
            PhienVongDoiDichVu sessionLifecycleService) {
        super("reception", TIEU_DE, "📋");
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        this.gocKhoiTaoUngDung = compositionRoot;
        this.boXuLyInPhieu = compositionRoot == null ? null : compositionRoot.getPrintSlipHandler();
        this.boXuLyHangDoiThanhVien = queueHandler;
        this.boXuLyCacPhongThanhVien = roomsHandler;
        this.boXuLyDangKyBenhNhan = registerPatientHandler;
        this.boXuLyTimKiemCacBenhNhan = searchPatientsHandler;
        this.dichVuKhoLuuTruThanhVien = compositionRoot != null ? compositionRoot.getServiceRepository() : null;
        this.phienVongDoiDichVu = sessionLifecycleService;

        // 1. Thanh công cụ đỉnh
        cmpTiepDonDangKyKhamBenhTrenCongCu = new TiepDonThanhCongCu();
        add(cmpTiepDonDangKyKhamBenhTrenCongCu, BorderLayout.NORTH);

        // 2. Vùng trung tâm: Chia dọc (Trên: Form đăng ký; Dưới: Trạng thái phòng khám)
        cmpTiepDonDangKyKhamBenhBieuMau = new DangKyKhamBenhBieuMau();
        cmpTiepDonDangKyKhamBenhTrangThai = new TrangThaiPhongKhamKhung();

        // Đồng bộ khi chọn phòng khám trên form -> Đổi màu đỏ phòng trong bảng trạng thái
        cmpTiepDonDangKyKhamBenhBieuMau.setOnClinicRoomChanged(room -> cmpTiepDonDangKyKhamBenhTrangThai.setSelectedClinicRoom(room));
        cmpTiepDonDangKyKhamBenhTrangThai.setOnTransferRoomRequested(this::chuyenTiepDonDangKyKhamLuotDangCho);
        cmpTiepDonDangKyKhamBenhTrangThai.setOnTabChangedListener(idx -> cmpTiepDonDangKyKhamBenhBieuMau.setAppointmentMode(idx == 8));
        cmpTiepDonDangKyKhamBenhTrangThai.setOnQueueRowSelectedListener(this::loadTiepDonDangKyKhamTuLuotDangCho);
        var cmpTiepDonDangKyKhamBenhTheLichHen = cmpTiepDonDangKyKhamBenhTrangThai.getAppointmentsTabPanel();
        cmpTiepDonDangKyKhamBenhTheLichHen.setOnCheckedInCallback(this::refreshData);
        cmpTiepDonDangKyKhamBenhTheLichHen.setCheckInCatalog(cmpTiepDonDangKyKhamBenhBieuMau::getClinicRooms, cmpTiepDonDangKyKhamBenhBieuMau::getClinicalServices);
        cmpTiepDonDangKyKhamBenhTheLichHen.setOnNewRequestedCallback(this::deleteTiepDonDangKyKhamBieuMau);
        cmpTiepDonDangKyKhamBenhTheLichHen.setOnSelectListener(detail -> {
            cmpTiepDonDangKyKhamBenhBieuMau.setAppointmentMode(true);
            cmpTiepDonDangKyKhamBenhBieuMau.loadTiepDonBieuMauTuLichHen(
                    detail.id(), detail.patientId(), detail.patientCode(), detail.fullName(),
                    detail.dob(), detail.gender(), detail.phone(), detail.cccd(), detail.address(),
                    detail.startAt(), detail.doctorId(), detail.source(), detail.reason());
        });

        // Form cao đúng 216 đơn vị Swing theo mẫu; phần bảng nhận diện tích còn lại.
        JPanel pnlTiepDonDangKyKhamBenhNoiDung = new JPanel(new BorderLayout());
        cmpTiepDonDangKyKhamBenhBieuMau.setPreferredSize(new Dimension(1392, 216));
        pnlTiepDonDangKyKhamBenhNoiDung.add(cmpTiepDonDangKyKhamBenhBieuMau, BorderLayout.NORTH);
        pnlTiepDonDangKyKhamBenhNoiDung.add(cmpTiepDonDangKyKhamBenhTrangThai, BorderLayout.CENTER);
        add(pnlTiepDonDangKyKhamBenhNoiDung, BorderLayout.CENTER);

        // 3. Thanh phím tắt chân trang
        cmpTiepDonDangKyKhamBenhChanTrang = new TiepDonChanTrangThanh();
        add(cmpTiepDonDangKyKhamBenhChanTrang, BorderLayout.SOUTH);

        // Gắn các nút thanh công cụ và bộ lắng nghe thao tác.
        cmpTiepDonDangKyKhamBenhTrenCongCu.setOnRefresh(this::refreshData);
        cmpTiepDonDangKyKhamBenhTrenCongCu.setOnNew(this::deleteTiepDonDangKyKhamBieuMau);
        cmpTiepDonDangKyKhamBenhChanTrang.setOnSave(this::saveTiepDonDangKyKhamHoSo);
        cmpTiepDonDangKyKhamBenhChanTrang.setOnPrint(this::printTiepDonDangKyKhamPhieuTiepNhan);
        cmpTiepDonDangKyKhamBenhTrenCongCu.setOnPrint(this::printTiepDonDangKyKhamPhieuTiepNhan);
        cmpTiepDonDangKyKhamBenhChanTrang.setOnNew(this::deleteTiepDonDangKyKhamBieuMau);
        cmpTiepDonDangKyKhamBenhBieuMau.setOnSearch(this::findTiepDonDangKyKhamBenhNhan);

        // Wire session lifecycle listener
        if (this.phienVongDoiDichVu != null) {
            this.phienBoLangNghe = this::xuLyTiepDonDangKyKhamThayDoiPhienLamViec;
            this.phienVongDoiDichVu.addSessionListener(this.phienBoLangNghe);
            xuLyTiepDonDangKyKhamThayDoiPhienLamViec();
        } else {
            this.phienBoLangNghe = null;
        }
    }

    // Xử lý phiên làm việc thay đổi
    private void xuLyTiepDonDangKyKhamThayDoiPhienLamViec() {
        if (phienVongDoiDichVu == null) return;
        closePrintPreview();
        cuoiDaDangKyMaLuotKham = null;
        khungHienThiPhienMocThoiGian.incrementAndGet();
        PhienVongDoiDichVu.State trangThai = phienVongDoiDichVu.evaluate();
        if (trangThai != PhienVongDoiDichVu.State.ACTIVE) {
            cancelInFlightWorkers();
            runOnEdt(() -> {
                setFormEditable(false);
                if (trangThai == PhienVongDoiDichVu.State.LOGGED_OUT) {
                    deleteTiepDonDangKyKhamBieuMau();
                }
            });
        } else {
            runOnEdt(() -> setFormEditable(true));
        }
    }

    // Xử lý sự kiện hiện
    @Override
    public void onShow() {
        refreshData();
    }

    // Xử lý sự kiện ẩn
    @Override
    public void onHide() {
        closePrintPreview();
        khungHienThiPhienMocThoiGian.incrementAndGet();
        cancelInFlightWorkers();
    }

    // Gán hàng chờ khám đồng hồ
    void setQueueClock(Clock clock) {
        hangDoiDongHo = clock.withZone(PHONG_KHAM_MUI_GIO);
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::refreshData);
            return;
        }
        if (daGiaiPhong) return;
        if (phienVongDoiDichVu != null && phienVongDoiDichVu.evaluate() != PhienVongDoiDichVu.State.ACTIVE) {
            cancelInFlightWorkers();
            return;
        }
        if (cmpTiepDonDangKyKhamBenhBieuMau.isAppointmentMode()) {
            cmpTiepDonDangKyKhamBenhTrangThai.getAppointmentsTabPanel().loadTiepDonLichHen();
        }

        PhanQuyenNguCanh phanQuyenNguCanh = currentAuthorizationContext();
        KiemToanTacNhanNguCanh kiemToanNguCanh = currentAuditActorContext();
        if (phanQuyenNguCanh == null || kiemToanNguCanh == null) return;
        long mocThoiGian = khungHienThiPhienMocThoiGian.get();
        long trinhTu = lamMoiTrinhTu.incrementAndGet();
        Clock dongHo = hangDoiDongHo;
        if (dichVuKhoLuuTruThanhVien != null) cmpTiepDonDangKyKhamBenhBieuMau.beginClinicalServiceLoad();

        SwingWorker<RefreshDataSnapshot, Void> tacVuNen = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected RefreshDataSnapshot doInBackground() {
                KetQua<TiepDonHangDoiAnhChup> ketQuaHangDoi = null;
                if (boXuLyHangDoiThanhVien != null) {
                    ketQuaHangDoi = boXuLyHangDoiThanhVien.handle(
                            new GetTiepDonHangDoiQuery(LocalDate.now(dongHo), phanQuyenNguCanh, freshAuditContext(kiemToanNguCanh)));
                }
                KetQua<List<PhongKham>> ketQuaCacPhong = null;
                if (boXuLyCacPhongThanhVien != null) {
                    ketQuaCacPhong = boXuLyCacPhongThanhVien.handle(
                            new GetHoatDongTiepDonPhongQuery(phanQuyenNguCanh, freshAuditContext(kiemToanNguCanh)));
                }
                List<DanhMucDichVu> ketQuaCacDichVu = null;
                if (dichVuKhoLuuTruThanhVien != null) {
                    try {
                        ketQuaCacDichVu = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ChiDinhCanLamSangHandler(dichVuKhoLuuTruThanhVien)).findDichVu("", LoaiDichVu.KHAM);
                    } catch (Exception ex) {
                        // Giữ null để phía giao diện xóa danh mục cũ và thông báo không thể đăng ký.
                    }
                }
                return new RefreshDataSnapshot(ketQuaHangDoi, ketQuaCacPhong, ketQuaCacDichVu);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                tacVuDangChay.remove(this);
                if (!isCurrentWorker(mocThoiGian) || trinhTu != lamMoiTrinhTu.get() || isCancelled()) return;
                try {
                    RefreshDataSnapshot anhChup = get();
                    if (anhChup != null) {
                        if (anhChup.queueResult != null && anhChup.queueResult.isSuccess()) {
                            anhChup.queueResult.getValue().ifPresent(DangKyKhamBenhManHinh.this::updateTiepDonDangKyKhamTongHopHangDoiPhong);
                        } else if (anhChup.queueResult != null && anhChup.queueResult.isFailure()) {
                            DangKyKhamBenhManHinh.this.clearQueueAndRoomSummaries();
                            showError(TiepDonManHinhThongBaoChinhSach.toUserMessage(anhChup.queueResult));
                        }
                        if (anhChup.roomsResult != null && anhChup.roomsResult.isSuccess()) {
                            DangKyKhamBenhManHinh.this.updateTiepDonDangKyKhamPhongDangHoatDong(anhChup.roomsResult.getValue().orElse(List.of()));
                        } else if (anhChup.roomsResult != null && anhChup.roomsResult.isFailure()) {
                            DangKyKhamBenhManHinh.this.updateTiepDonDangKyKhamPhongDangHoatDong(List.of());
                            showError(TiepDonManHinhThongBaoChinhSach.toUserMessage(anhChup.roomsResult));
                        }
                        if (dichVuKhoLuuTruThanhVien != null) DangKyKhamBenhManHinh.this.updateTiepDonDangKyKhamDichVuKham(anhChup.servicesResult == null ? List.of() : anhChup.servicesResult);
                        if (dichVuKhoLuuTruThanhVien != null && (anhChup.servicesResult == null || anhChup.servicesResult.isEmpty()))
                            showError(anhChup.servicesResult == null
                                    ? "Không thể tải danh mục dịch vụ khám. Vui lòng bấm Làm Mới để thử lại."
                                    : "Danh mục chưa có dịch vụ khám đang hoạt động. Vui lòng kiểm tra cấu hình dịch vụ trước khi đăng ký.");
                    }
                } catch (InterruptedException ex) {
                    MayTinhTacVuNenChanDoanLoi.restoreInterruptStatus();
                } catch (CancellationException ex) {
                    // Hủy an toàn khi khóa phiên hoặc đóng cửa sổ.
                } catch (ExecutionException ex) {
                    DangKyKhamBenhManHinh.this.clearQueueAndRoomSummaries();
                    DangKyKhamBenhManHinh.this.updateTiepDonDangKyKhamPhongDangHoatDong(List.of());
                    DangKyKhamBenhManHinh.this.updateTiepDonDangKyKhamDichVuKham(List.of());
                    showError(TiepDonManHinhThongBaoChinhSach.THONG_BAO_TIEP_DON_HANG_DOI_THAT_BAI);
                }
            }
        };

        tacVuDangChay.add(tacVuNen);
        tacVuNen.execute();
    }

    // Hủy trong flight workers
    public void cancelInFlightWorkers() {
        for (SwingWorker<?, ?> tacVuNen : tacVuDangChay) {
            if (!tacVuNen.isDone()) {
                tacVuNen.cancel(true);
            }
        }
        tacVuDangChay.clear();
    }

    // Lấy trong flight workers số lượng
    public int getInFlightWorkersCount() {
        return tacVuDangChay.size();
    }

    // Lấy trong flight workers
    public List<SwingWorker<?, ?>> getInFlightWorkers() {
        return List.copyOf(tacVuDangChay);
    }

    // Gán biểu mẫu cho phép sửa
    public void setFormEditable(boolean editable) {
        setComponentsEditable(cmpTiepDonDangKyKhamBenhBieuMau, editable);
    }

    // Kiểm tra xem có phải biểu mẫu cho phép sửa
    public boolean isFormEditable() {
        List<JTextField> vanBanCacTruong = findComponents(cmpTiepDonDangKyKhamBenhBieuMau, JTextField.class);
        for (JTextField txtTiepDonDangKyKhamBenhNoiDung : vanBanCacTruong) {
            if (!txtTiepDonDangKyKhamBenhNoiDung.isEditable()) {
                return false;
            }
        }
        return true;
    }

    // Chuyển hàng chờ khám lượt khám
    private void chuyenTiepDonDangKyKhamLuotDangCho(TiepDonHangDoiMatHang item) {
        if (item == null || item.idLuotKham() <= 0 || GraphicsEnvironment.isHeadless()) return;
        var auth = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        if (auth == null || !auth.isValid()) {
            JOptionPane.showMessageDialog(this, "Phiên làm việc không hợp lệ.", "Chuyển Phòng Khám", JOptionPane.WARNING_MESSAGE);
            return;
        }
        var cacDichVu = vn.clinicmanagement.desktop.modules.examination.KhamBenhCompositionRoot.createDefault();
        List<PhongKham> hoatDongCacPhong = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVu.examQueue())).getDanhSachPhongKhamDangHoatDong(auth.idCoSo());
        if (hoatDongCacPhong.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Không có phòng khám đang hoạt động trong cơ sở hiện tại.", "Chuyển Phòng Khám", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        PhongKham daChonPhong = vn.clinicmanagement.desktop.modules.examination.components.dialogs.ChonPhongKhamChuyenDenHopThoai
                .selectRoom(this, hoatDongCacPhong);
        if (daChonPhong == null) return;

        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        new SwingWorker<String, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected String doInBackground() {
                var res = cacDichVu.transferVisit().handle(new TransferLuotKhamCommand(
                        item.idLuotKham(),
                        daChonPhong.getId(),
                        vn.clinicmanagement.domain.examination.TransferLyDoMa.CLINIC_LOAD_BALANCING,
                        "Chuyển phòng từ DS Đăng Ký Khám",
                        auth));
                if (res != null && res.isSuccess()) return null;
                return res == null ? "Không nhận được kết quả chuyển phòng."
                        : res.getError().map(err -> err.thongDiep()).orElse("Không thể chuyển phòng khám.");
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    String err = get();
                    if (err != null) {
                        JOptionPane.showMessageDialog(DangKyKhamBenhManHinh.this, err, "Không thể chuyển phòng khám", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    refreshData();
                    new vn.clinicmanagement.desktop.modules.print.khambenh.xutri.PhieuChuyenPhongKhamInHopThoai(
                            chuSoHuu, item.tenBenhNhan(), item.maBenhNhan(), daChonPhong.getTenPhong()).setVisible(true);
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Xóa trắng các ô nhập trên biểu mẫu
    public void deleteTiepDonDangKyKhamBieuMau() {
        closePrintPreview();
        khungHienThiPhienMocThoiGian.incrementAndGet();
        cuoiDaDangKyMaLuotKham = null;
        dangKyDangLuu = false;
        cmpTiepDonDangKyKhamBenhTrangThai.getQueueTable().clearSelection();
        cmpTiepDonDangKyKhamBenhBieuMau.deleteTiepDonBieuMau();
        cmpTiepDonDangKyKhamBenhTrangThai.setPatientHistory(List.of());
        cmpTiepDonDangKyKhamBenhChanTrang.setSaving(false);
    }

    // Gán các thành phần giao diện cho phép sửa
    private void setComponentsEditable(Component comp, boolean editable) {
        if (comp instanceof JTextField txtTiepDonDangKyKhamBenhNoiDung2) {
            txtTiepDonDangKyKhamBenhNoiDung2.setEditable(editable);
        } else if (comp instanceof JComboBox<?> || comp instanceof JCheckBox || comp instanceof JButton) {
            comp.setEnabled(editable);
        }
        if (comp instanceof Container khungChua) {
            for (Component con : khungChua.getComponents()) {
                setComponentsEditable(con, editable);
            }
        }
    }

    // Cập nhật hàng chờ khám và phòng khám summaries
    private void updateTiepDonDangKyKhamTongHopHangDoiPhong(TiepDonHangDoiAnhChup snapshot) {
        if (snapshot == null) return;
        // Cập nhật dữ liệu hiển thị và ánh xạ ID lượt khám cùng lúc để chọn đúng phiếu.
        cmpTiepDonDangKyKhamBenhTrangThai.setQueue(snapshot.hangDoi() == null ? List.of() : snapshot.hangDoi());
        cmpTiepDonDangKyKhamBenhTrangThai.setRoomSummaries(snapshot.phong());
        cmpTiepDonDangKyKhamBenhTrangThai.revalidate();
        cmpTiepDonDangKyKhamBenhTrangThai.repaint();
        loadTiepDonDangKyKhamLichTrucHomNay();
    }

    private void loadTiepDonDangKyKhamLichTrucHomNay() {
        PhanQuyenNguCanh phanQuyen = currentAuthorizationContext();
        int maCoSo = phanQuyen != null ? phanQuyen.idCoSo() : 1;
        long mocThoiGian = khungHienThiPhienMocThoiGian.get();
        SwingWorker<List<TiepDonBangTheoDoiRepository.LichTrucPhongHomNay>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<TiepDonBangTheoDoiRepository.LichTrucPhongHomNay> doInBackground() {
                try {
                    return new ArrayList<>(TiepDonBangTheoDoiRepository.loadLichTrucPhongHomNay(maCoSo).values());
                } catch (SQLException e) {
                    return List.of();
                }
            }

            @Override
            protected void done() {
                tacVuDangChay.remove(this);
                if (!isCurrentWorker(mocThoiGian) || isCancelled()) return;
                try {
                    cmpTiepDonDangKyKhamBenhTrangThai.setRoomDuties(get());
                } catch (Exception ignored) {
                    cmpTiepDonDangKyKhamBenhTrangThai.setRoomDuties(List.of());
                }
            }
        };
        tacVuDangChay.add(worker);
        worker.execute();
    }

    // Tải bệnh nhân lượt khám lịch sử
    public void loadTiepDonDangKyKhamLichSuLuotKham(Integer patientId) {
        if (patientId == null || patientId <= 0 || gocKhoiTaoUngDung == null
                || gocKhoiTaoUngDung.getQueueRepository() == null) {
            runOnEdt(() -> cmpTiepDonDangKyKhamBenhTrangThai.setPatientHistory(List.of()));
            return;
        }
        PhanQuyenNguCanh phanQuyenNguCanh = currentAuthorizationContext();
        int maCoSo = phanQuyenNguCanh != null ? phanQuyenNguCanh.idCoSo() : 1;
        int maKhoa = phanQuyenNguCanh != null ? phanQuyenNguCanh.idKhoa() : 1;
        long mocThoiGian = khungHienThiPhienMocThoiGian.get();

        SwingWorker<List<TiepDonLichSuKhamMatHang>, Void> tacVuNen = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<TiepDonLichSuKhamMatHang> doInBackground() {
                return new HangDoiTiepDonHandler(gocKhoiTaoUngDung.getQueueRepository()
                        ).getLichSuLuotKhamBenhNhan(patientId, maCoSo, maKhoa);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                tacVuDangChay.remove(this);
                if (!isCurrentWorker(mocThoiGian) || isCancelled()) return;
                try {
                    List<TiepDonLichSuKhamMatHang> lichSu = get();
                    cmpTiepDonDangKyKhamBenhTrangThai.setPatientHistory(lichSu != null ? lichSu : List.of());
                } catch (Exception ignored) {
                    cmpTiepDonDangKyKhamBenhTrangThai.setPatientHistory(List.of());
                }
            }
        };
        tacVuDangChay.add(tacVuNen);
        tacVuNen.execute();
    }

    // Xóa trắng hàng chờ khám và phòng khám summaries
    private void clearQueueAndRoomSummaries() {
        cmpTiepDonDangKyKhamBenhTrangThai.setQueue(List.of());
        cmpTiepDonDangKyKhamBenhTrangThai.setRoomSummaries(List.of());
        cmpTiepDonDangKyKhamBenhTrangThai.revalidate();
        cmpTiepDonDangKyKhamBenhTrangThai.repaint();
    }

    // Cập nhật đang hoạt động các phòng khám
    void updateTiepDonDangKyKhamPhongDangHoatDong(List<PhongKham> rooms) {
        List<PhongKham> hopLeCacPhong = rooms != null ? rooms : List.of();
        runOnEdt(() -> cmpTiepDonDangKyKhamBenhBieuMau.setClinicRooms(hopLeCacPhong));
    }

    // Cập nhật lâm sàng các dịch vụ
    void updateTiepDonDangKyKhamDichVuKham(List<DanhMucDichVu> services) {
        List<DanhMucDichVu> hopLeCacDichVu = services != null ? services : List.of();
        runOnEdt(() -> cmpTiepDonDangKyKhamBenhBieuMau.setClinicalServices(hopLeCacDichVu));
    }

    // Lấy thông tin hiện tại authorization ngữ cảnh
    private PhanQuyenNguCanh currentAuthorizationContext() {
        return phienVongDoiDichVu != null
                ? phienVongDoiDichVu.currentAuthorizationContext().orElse(null)
                : vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
    }

    // Lấy thông tin hiện tại kiểm toán actor ngữ cảnh
    private KiemToanTacNhanNguCanh currentAuditActorContext() {
        if (phienVongDoiDichVu != null) {
            return phienVongDoiDichVu.currentAuditActorContext().orElse(null);
        }
        var auth = currentAuthorizationContext();
        return auth == null ? null : new KiemToanTacNhanNguCanh(auth.idNhanVien(), auth.idVaiTro(),
                auth.maVaiTro(), auth.idCoSo(), auth.idKhoa(), "DESKTOP", UUID.randomUUID());
    }

    // Xử lý mới kiểm toán ngữ cảnh
    private static KiemToanTacNhanNguCanh freshAuditContext(KiemToanTacNhanNguCanh context) {
        return new KiemToanTacNhanNguCanh(context.idNhanVien(), context.idVaiTro(), context.maVaiTro(),
                context.idCoSo(), context.idKhoa(), context.idMayTram(), UUID.randomUUID());
    }

    // Kiểm tra xem có phải hiện tại tác vụ nền
    private boolean isCurrentWorker(long epoch) {
        if (phienVongDoiDichVu != null
                && phienVongDoiDichVu.evaluate() != PhienVongDoiDichVu.State.ACTIVE) return false;
        return !daGiaiPhong && khungHienThiPhienMocThoiGian.get() == epoch;
    }

    // Xử lý destroy
    public void destroy() {
        closePrintPreview();
        daGiaiPhong = true;
        khungHienThiPhienMocThoiGian.incrementAndGet();
        cancelInFlightWorkers();
        if (phienVongDoiDichVu != null && phienBoLangNghe != null) {
            phienVongDoiDichVu.removeSessionListener(phienBoLangNghe);
        }
    }

    // Chạy khi edt
    private static void runOnEdt(Runnable task) {
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    // Tìm các thành phần giao diện
    @SuppressWarnings("unchecked")
    private static <T extends Component> List<T> findComponents(Component root, Class<T> clazz) {
        List<T> ketQua = new ArrayList<>();
        findComponentsRecursive(root, clazz, ketQua);
        return ketQua;
    }

    // Tìm các thành phần giao diện recursive
    @SuppressWarnings("unchecked")
    private static <T extends Component> void findComponentsRecursive(Component comp, Class<T> clazz, List<T> result) {
        if (clazz.isInstance(comp)) {
            result.add((T) comp);
        }
        if (comp instanceof Container khungChua) {
            for (Component con : khungChua.getComponents()) {
                findComponentsRecursive(con, clazz, result);
            }
        }
    }

    // Tìm nút bấm theo nội dung chữ
    private static Optional<JButton> findButtonByText(Container container, String textSubstring) {
        List<JButton> cacNut = findComponents(container, JButton.class);
        for (JButton btnTiepDonDangKyKhamBenhThaoTac : cacNut) {
            if (btnTiepDonDangKyKhamBenhThaoTac.getText() != null && btnTiepDonDangKyKhamBenhThaoTac.getText().contains(textSubstring)) {
                return Optional.of(btnTiepDonDangKyKhamBenhThaoTac);
            }
        }
        return Optional.empty();
    }

    // Lấy bộ gõ gốc
    public TiepDonCompositionRoot getCompositionRoot() {
        return gocKhoiTaoUngDung;
    }

    // Lấy hàng chờ khám bộ xử lý
    public GetTiepDonHangDoiHandler getQueueHandler() {
        return boXuLyHangDoiThanhVien;
    }

    // Lấy các phòng khám bộ xử lý
    public GetHoatDongTiepDonPhongHandler getRoomsHandler() {
        return boXuLyCacPhongThanhVien;
    }

    // Lấy đăng ký khám bệnh nhân bộ xử lý
    public RegisterBenhNhanHandler getRegisterPatientHandler() {
        return boXuLyDangKyBenhNhan;
    }

    // Lấy tìm kiếm danh sách bệnh nhân bộ xử lý
    public SearchBenhNhanHandler getSearchPatientsHandler() {
        return boXuLyTimKiemCacBenhNhan;
    }

    // Lấy phiên làm việc lifecycle dịch vụ
    public PhienVongDoiDichVu getSessionLifecycleService() {
        return phienVongDoiDichVu;
    }

    // Lấy biểu mẫu khung
    public DangKyKhamBenhBieuMau getFormPanel() {
        return cmpTiepDonDangKyKhamBenhBieuMau;
    }

    // Lấy trạng thái khung
    public TrangThaiPhongKhamKhung getStatusPanel() {
        return cmpTiepDonDangKyKhamBenhTrangThai;
    }

    // Lấy nổi bật thanh công cụ
    public TiepDonThanhCongCu getTopToolbar() {
        return cmpTiepDonDangKyKhamBenhTrenCongCu;
    }

    /** Đọc lại phiếu từ DB cho lượt vừa lưu hoặc lượt được chọn, có kiểm tra phiên và loại bỏ kết quả cũ. */
    public void printTiepDonDangKyKhamPhieuTiepNhan() {
        if (!SwingUtilities.isEventDispatchThread()) { SwingUtilities.invokeLater(this::printTiepDonDangKyKhamPhieuTiepNhan); return; }
        if (daGiaiPhong || dangXemTruocBanIn || dangKyDangLuu) return;
        if (!printSessionActive()) { showError("Phiên làm việc không hợp lệ hoặc đã hết hạn."); return; }
        if (hopThoaiInXemTruoc != null && hopThoaiInXemTruoc.isDisplayable()) { hopThoaiInXemTruoc.toFront(); return; }
        Integer daChonLuotKham = cmpTiepDonDangKyKhamBenhTrangThai.getSelectedVisitId();
        Integer luotKham = daChonLuotKham != null ? daChonLuotKham : cuoiDaDangKyMaLuotKham;
        if (luotKham == null) { showError("Vui lòng lưu hoặc chọn lượt đăng ký trước khi in phiếu."); return; }
        if (boXuLyInPhieu == null) { showError("Chưa kết nối dịch vụ đọc phiếu."); return; }
        var phanQuyen = currentAuthorizationContext();
        var nguoiThucHien = currentAuditActorContext();
        if (phanQuyen == null || nguoiThucHien == null) { showError("Phiên làm việc không hợp lệ hoặc đã hết hạn."); return; }
        long mocThoiGian = khungHienThiPhienMocThoiGian.get(); dangXemTruocBanIn = true;
        SwingWorker<KetQua<PhieuDangKyKhamDTO>, Void> tacVuNen = new SwingWorker<>() {
            @Override protected KetQua<PhieuDangKyKhamDTO> doInBackground() {
                return boXuLyInPhieu.handle(new GetPhieuDangKyKhamQuery(luotKham, phanQuyen, nguoiThucHien));
            }
            @Override protected void done() {
                tacVuDangChay.remove(this); dangXemTruocBanIn = false;
                if (!isCurrentWorker(mocThoiGian) || isCancelled() || !printSessionActive()) return;
                try {
                    var ketQua = get();
                    if (ketQua.isFailure()) { showError(ketQua.getError().map(KetQua.ApplicationError::thongDiep).orElse("Không thể tải phiếu.")); return; }
                    if (!GraphicsEnvironment.isHeadless()) hopThoaiInXemTruoc = vn.clinicmanagement.desktop.modules.print.reception.PhieuDangKyKhamXemTruocKhung.openXemTruocPhieuDangKyKham(
                            SwingUtilities.getWindowAncestor(DangKyKhamBenhManHinh.this), ketQua.getValue().orElseThrow(),
                            () -> !daGiaiPhong && khungHienThiPhienMocThoiGian.get() == mocThoiGian && printSessionActive(),
                            action -> boXuLyInPhieu.handle(new GetPhieuDangKyKhamQuery(luotKham, phanQuyen, freshAuditActor(nguoiThucHien), action)).isSuccess());
                } catch (InterruptedException error) { Thread.currentThread().interrupt(); }
                catch (CancellationException ignored) { }
                catch (ExecutionException error) { showError("Không thể tải phiếu từ cơ sở dữ liệu."); }
            }
        };
        tacVuDangChay.add(tacVuNen); tacVuNen.execute();
    }

    // Xử lý mới kiểm toán actor
    private static KiemToanTacNhanNguCanh freshAuditActor(KiemToanTacNhanNguCanh actor) {
        return new KiemToanTacNhanNguCanh(actor.idNhanVien(), actor.idVaiTro(), actor.maVaiTro(), actor.idCoSo(),
                actor.idKhoa(), actor.idMayTram(), java.util.UUID.randomUUID());
    }
    // In phiên làm việc đang hoạt động
    private boolean printSessionActive() {
        return phienVongDoiDichVu == null || phienVongDoiDichVu.evaluate() == PhienVongDoiDichVu.State.ACTIVE;
    }
    // Đóng in xem trước
    private void closePrintPreview() {
        if (hopThoaiInXemTruoc != null) { hopThoaiInXemTruoc.dispose(); hopThoaiInXemTruoc = null; }
    }

    // Lưu lịch hẹn từ biểu mẫu
    private void saveTiepDonDangKyKhamLichHenTuBieuMau() {
        var auth = vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current();
        if (auth == null) {
            showError("Phiên hiện tại không có quyền lưu lịch hẹn.");
            return;
        }
        if (lichHenDangLuu) return;
        DangKyKhamBenhBieuMau.AppointmentDraft banNhap;
        try {
            banNhap = cmpTiepDonDangKyKhamBenhBieuMau.buildAppointmentDraft();
        } catch (vn.clinicmanagement.desktop.modules.reception.dangky.DangKyKhamNhapLieuNgoaiLe ex) {
            showError(ex.getMessage());
            ex.focusInput();
            return;
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
            return;
        }
        var quyenLichHen = banNhap.editingAppointmentId() == null
                ? vn.clinicmanagement.domain.common.enums.HanhDongQuyen.TAO
                : vn.clinicmanagement.domain.common.enums.HanhDongQuyen.SUA;
        if (!vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.coQuyenTheoPhamVi(auth, "LICH_HEN", quyenLichHen)) {
            showError("Phiên hiện tại không có quyền lưu lịch hẹn.");
            return;
        }
        var lichHen = new DatHen(banNhap.editingAppointmentId(), banNhap.patientId(), banNhap.patientCode(),
                banNhap.fullName(), banNhap.genderCode(), banNhap.dob(), banNhap.phone(), banNhap.cccd(), banNhap.address(),
                banNhap.reason(), banNhap.startAt(), banNhap.doctorId(), banNhap.source());

        long mocThoiGian = khungHienThiPhienMocThoiGian.get();
        lichHenDangLuu = true;
        cmpTiepDonDangKyKhamBenhChanTrang.setSaving(true);
        SwingWorker<Integer, Void> tacVuNen = new SwingWorker<>() {
            @Override protected Integer doInBackground() throws SQLException {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(UngDungHandlerFactory.getLichHenTiepDonHandler()).saveLichHen(lichHen, auth.idCoSo(), auth.idKhoa(), auth.idNhanVien());
            }

            @Override protected void done() {
                tacVuDangChay.remove(this);
                lichHenDangLuu = false;
                if (!isCurrentWorker(mocThoiGian)
                        || !auth.equals(vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh.current())) return;
                cmpTiepDonDangKyKhamBenhChanTrang.setSaving(false);
                if (isCancelled()) return;
                try {
                    int maLichHen = get();
                    showMessage(banNhap.editingAppointmentId() == null
                                    ? "Đã đặt lịch hẹn #" + maLichHen + " thành công."
                                    : "Đã cập nhật lịch hẹn #" + maLichHen + " thành công.",
                            "Lịch Hẹn", JOptionPane.INFORMATION_MESSAGE);
                    if (!isCurrentWorker(mocThoiGian)) return;
                    deleteTiepDonDangKyKhamBieuMau();
                    cmpTiepDonDangKyKhamBenhTrangThai.getAppointmentsTabPanel().loadTiepDonLichHen();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    showError(ex.getCause() instanceof IllegalStateException ? ex.getCause().getMessage()
                            : "Không lưu được lịch hẹn. Kiểm tra kết nối và dữ liệu đã nhập.");
                }
            }
        };
        tacVuDangChay.add(tacVuNen);
        tacVuNen.execute();
    }

    // Lưu đăng ký khám
    public void saveTiepDonDangKyKhamHoSo() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::saveTiepDonDangKyKhamHoSo);
            return;
        }
        if (daGiaiPhong || dangKyDangLuu || lichHenDangLuu) return;
        if (phienVongDoiDichVu != null
                && phienVongDoiDichVu.evaluate() != PhienVongDoiDichVu.State.ACTIVE) {
            showError("Phiên làm việc không hợp lệ hoặc đã hết hạn.");
            return;
        }
        if (cmpTiepDonDangKyKhamBenhBieuMau.isAppointmentMode()) {
            saveTiepDonDangKyKhamLichHenTuBieuMau();
            return;
        }
        if (boXuLyDangKyBenhNhan == null) return;
        PhanQuyenNguCanh phanQuyenNguCanh = currentAuthorizationContext();
        KiemToanTacNhanNguCanh kiemToanNguCanh = currentAuditActorContext();
        if (phanQuyenNguCanh == null || kiemToanNguCanh == null) {
            showError("Phiên làm việc không hợp lệ hoặc đã hết hạn.");
            return;
        }

        final RegisterBenhNhanCommand lenh;
        try {
            lenh = cmpTiepDonDangKyKhamBenhBieuMau.toRegisterCommand(phanQuyenNguCanh, kiemToanNguCanh);
        } catch (vn.clinicmanagement.desktop.modules.reception.dangky.DangKyKhamNhapLieuNgoaiLe ex) {
            showError(ex.getMessage());
            ex.focusInput();
            return;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError(TiepDonManHinhThongBaoChinhSach.toUserMessage("PATIENT_VALIDATION"));
            return;
        }

        if (boTiepNhanLenhKiemThu != null) {
            boTiepNhanLenhKiemThu.accept(lenh);
        }

        String submittedCccd = cmpTiepDonDangKyKhamBenhBieuMau.enteredCccd();
        long mocThoiGian = khungHienThiPhienMocThoiGian.get();
        dangKyDangLuu = true;
        cmpTiepDonDangKyKhamBenhChanTrang.setSaving(true);
        setComponentsEditable(cmpTiepDonDangKyKhamBenhBieuMau, false);
        SwingWorker<KetQua<DangKyBienNhan>, Void> tacVuNen = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected KetQua<DangKyBienNhan> doInBackground() {
                KetQua<DangKyBienNhan> ketQua = boXuLyDangKyBenhNhan.handle(lenh);
                if (ketQua != null && ketQua.isSuccess()) {
                    ketQua.getValue().ifPresent(bienNhan -> {
                        int maCoSo = lenh.nguCanhPhanQuyen() != null ? lenh.nguCanhPhanQuyen().idCoSo() : 1;
                        TiepDonBangTheoDoiRepository.ganBacSiTrucNeuChuaCo(bienNhan.idLuotKham(), maCoSo, lenh.idPhong());
                    });
                }
                return ketQua;
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                tacVuDangChay.remove(this);
                dangKyDangLuu = false;
                if (!isCurrentWorker(mocThoiGian)) return;
                cmpTiepDonDangKyKhamBenhChanTrang.setSaving(false);
                setComponentsEditable(cmpTiepDonDangKyKhamBenhBieuMau, phienVongDoiDichVu == null
                        || phienVongDoiDichVu.evaluate() == PhienVongDoiDichVu.State.ACTIVE);
                if (isCancelled()) return;
                try {
                    KetQua<DangKyBienNhan> ketQua = get();
                    if (ketQua.isFailure()) {
                        String maLoi = ketQua.getError().map(KetQua.ApplicationError::ma).orElse("DEFAULT");
                        if ("PATIENT_DUPLICATE_CCCD".equals(maLoi) || "PATIENT_IDENTITY_CONFLICT".equals(maLoi)) {
                            xuLyTiepDonDangKyKhamTrungCanCuoc(submittedCccd);
                        } else {
                            showError(TiepDonManHinhThongBaoChinhSach.toUserMessage(ketQua));
                            if ("SERVICE_UNAVAILABLE".equals(maLoi) || "SERVICE_CATALOG_FAILED".equals(maLoi))
                                new vn.clinicmanagement.desktop.modules.reception.dangky.DangKyKhamNhapLieuNgoaiLe(
                                        "Vui lòng kiểm tra lại dịch vụ khám.", cmpTiepDonDangKyKhamBenhBieuMau.getChooserService().getTextField()).focusInput();
                        }
                        return;
                    }
                    DangKyBienNhan phieuThu = ketQua.getValue().orElseThrow();
                    showMessage("Đã đăng ký người bệnh " + phieuThu.maBenhNhan() + " · Số tiếp đón " + phieuThu.soThuTuHienThi(),
                            "Đăng ký thành công", JOptionPane.INFORMATION_MESSAGE);
                    if (!isCurrentWorker(mocThoiGian)) return;
                    deleteTiepDonDangKyKhamBieuMau();
                    cuoiDaDangKyMaLuotKham = phieuThu.idLuotKham();
                    refreshData();
                } catch (InterruptedException ex) {
                    MayTinhTacVuNenChanDoanLoi.restoreInterruptStatus();
                } catch (CancellationException ex) {
                    // Hủy an toàn.
                } catch (ExecutionException ex) {
                    showError("Không thể lưu đăng ký. Vui lòng thử lại.");
                }
            }
        };

        tacVuDangChay.add(tacVuNen);
        tacVuNen.execute();
    }

    // Tìm kiếm danh sách bệnh nhân
    public void findTiepDonDangKyKhamBenhNhan(String phone, String cccd) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> findTiepDonDangKyKhamBenhNhan(phone, cccd));
            return;
        }
        if (daGiaiPhong) return;
        if (phienVongDoiDichVu != null
                && phienVongDoiDichVu.evaluate() != PhienVongDoiDichVu.State.ACTIVE) {
            showError("Phiên làm việc không hợp lệ hoặc đã hết hạn.");
            return;
        }
        if (boXuLyTimKiemCacBenhNhan == null) return;
        String dauTien = phone == null ? "" : phone.trim();
        String thuHai = cccd == null ? "" : cccd.trim();
        if (dauTien.isBlank() && thuHai.isBlank()) {
            showError("Nhập số điện thoại hoặc CCCD để tìm hồ sơ.");
            return;
        }

        PhanQuyenNguCanh phanQuyenNguCanh = currentAuthorizationContext();
        KiemToanTacNhanNguCanh kiemToanNguCanh = currentAuditActorContext();
        if (phanQuyenNguCanh == null || kiemToanNguCanh == null) {
            showError("Phiên làm việc không hợp lệ hoặc đã hết hạn.");
            return;
        }

        long mocThoiGian = khungHienThiPhienMocThoiGian.get();
        long trinhTu = timKiemTrinhTu.incrementAndGet();
        SwingWorker<KetQua<List<BenhNhanSearchMatHang>>, Void> tacVuNen = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected KetQua<List<BenhNhanSearchMatHang>> doInBackground() {
                Map<Integer, BenhNhanSearchMatHang> cacKetQua = new LinkedHashMap<>();
                if (!dauTien.isBlank() && !isCancelled()) {
                    KetQua<List<BenhNhanSearchMatHang>> r1 = boXuLyTimKiemCacBenhNhan.handle(
                            new SearchBenhNhanQuery(dauTien, phanQuyenNguCanh, freshAuditContext(kiemToanNguCanh)));
                    if (r1.isFailure()) return r1;
                    r1.getValue().ifPresent(items -> items.forEach(it -> cacKetQua.put(it.benhNhan().getId(), it)));
                }
                if (!thuHai.isBlank() && !thuHai.equals(dauTien) && !isCancelled()) {
                    KetQua<List<BenhNhanSearchMatHang>> r2 = boXuLyTimKiemCacBenhNhan.handle(
                            new SearchBenhNhanQuery(thuHai, phanQuyenNguCanh, freshAuditContext(kiemToanNguCanh)));
                    if (r2.isFailure()) return r2;
                    r2.getValue().ifPresent(items -> items.forEach(it -> cacKetQua.put(it.benhNhan().getId(), it)));
                }
                return KetQua.success(cacKetQua.values().stream().limit(50).toList());
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                tacVuDangChay.remove(this);
                if (!isCurrentWorker(mocThoiGian) || trinhTu != timKiemTrinhTu.get() || isCancelled()) return;
                try {
                    KetQua<List<BenhNhanSearchMatHang>> ketQua = get();
                    if (ketQua.isFailure()) {
                        showError(TiepDonManHinhThongBaoChinhSach.toUserMessage(ketQua));
                        return;
                    }
                    List<BenhNhanSearchMatHang> matches = ketQua.getValue().orElse(List.of());
                    if (matches.isEmpty()) {
                        showMessage("Không tìm thấy hồ sơ phù hợp. Dữ liệu đang nhập vẫn được giữ nguyên.",
                                "Tìm người bệnh", JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }
                    BenhNhanSearchMatHang daChon = matches.size() == 1 ? matches.get(0) : choosePatient(matches);
                    if (daChon != null && isCurrentWorker(mocThoiGian) && trinhTu == timKiemTrinhTu.get()) {
                        cuoiDaDangKyMaLuotKham = null;
                        cmpTiepDonDangKyKhamBenhTrangThai.getQueueTable().clearSelection();
                        cmpTiepDonDangKyKhamBenhBieuMau.selectTiepDonBieuMauBenhNhan(daChon.benhNhan(), daChon.baoHiemMoiNhat());
                        loadTiepDonDangKyKhamLichSuLuotKham(daChon.benhNhan().getId());
                    }
                } catch (InterruptedException ex) {
                    MayTinhTacVuNenChanDoanLoi.restoreInterruptStatus();
                } catch (CancellationException ex) {
                    // Hủy an toàn.
                } catch (ExecutionException ex) {
                    showError("Không thể tìm hồ sơ người bệnh. Kiểm tra kết nối cơ sở dữ liệu.");
                }
            }
        };

        tacVuDangChay.add(tacVuNen);
        tacVuNen.execute();
    }

    // Tự điền thông tin bệnh nhân lên các ô nhập khi lễ tân bấm chọn một dòng trong DS Đăng Ký Khám
    private void loadTiepDonDangKyKhamTuLuotDangCho(TiepDonHangDoiMatHang item) {
        if (item == null || item.idBenhNhan() <= 0 || boXuLyTimKiemCacBenhNhan == null) return;
        cuoiDaDangKyMaLuotKham = item.idLuotKham() > 0 ? item.idLuotKham() : null;
        if (item.tenPhong() != null && !item.tenPhong().isBlank()) {
            cmpTiepDonDangKyKhamBenhBieuMau.selectClinicRoomByName(item.tenPhong());
            cmpTiepDonDangKyKhamBenhTrangThai.setSelectedClinicRoom(item.tenPhong());
        }
        loadTiepDonDangKyKhamLichSuLuotKham(item.idBenhNhan());

        String khoaTraCuu = item.maBenhNhan() != null && !item.maBenhNhan().isBlank()
                ? item.maBenhNhan().trim()
                : (item.tenBenhNhan() != null ? item.tenBenhNhan().trim() : "");
        if (khoaTraCuu.isBlank()) return;

        final PhanQuyenNguCanh phanQuyenNguCanh = currentAuthorizationContext();
        final KiemToanTacNhanNguCanh kiemToanNguCanh = currentAuditActorContext();
        if (phanQuyenNguCanh == null || kiemToanNguCanh == null) return;

        final long mocThoiGian = khungHienThiPhienMocThoiGian.get();
        final long trinhTu = timKiemTrinhTu.incrementAndGet();

        SwingWorker<KetQua<List<BenhNhanSearchMatHang>>, Void> tacVuNen = new SwingWorker<>() {
            // Tải thông tin hồ sơ bệnh nhân và thẻ BHYT ở luồng nền
            @Override
            protected KetQua<List<BenhNhanSearchMatHang>> doInBackground() {
                return boXuLyTimKiemCacBenhNhan.handle(
                        new SearchBenhNhanQuery(khoaTraCuu, phanQuyenNguCanh, freshAuditContext(kiemToanNguCanh)));
            }

            // Điền dữ liệu bệnh nhân lên biểu mẫu khi tải xong
            @Override
            protected void done() {
                tacVuDangChay.remove(this);
                if (!isCurrentWorker(mocThoiGian) || trinhTu != timKiemTrinhTu.get() || isCancelled()) return;
                try {
                    KetQua<List<BenhNhanSearchMatHang>> ketQua = get();
                    if (ketQua == null || ketQua.isFailure()) return;
                    List<BenhNhanSearchMatHang> matches = ketQua.getValue().orElse(List.of());
                    BenhNhanSearchMatHang matched = matches.stream()
                            .filter(m -> m.benhNhan() != null && Objects.equals(m.benhNhan().getId(), item.idBenhNhan()))
                            .findFirst()
                            .orElse(matches.isEmpty() ? null : matches.get(0));
                    if (matched != null) {
                        cmpTiepDonDangKyKhamBenhBieuMau.selectTiepDonBieuMauBenhNhan(matched.benhNhan(), matched.baoHiemMoiNhat());
                        if (item.tenPhong() != null && !item.tenPhong().isBlank()) {
                            cmpTiepDonDangKyKhamBenhBieuMau.selectClinicRoomByName(item.tenPhong());
                        }
                    }
                } catch (InterruptedException ex) {
                    MayTinhTacVuNenChanDoanLoi.restoreInterruptStatus();
                } catch (CancellationException | ExecutionException ignored) {
                }
            }
        };
        tacVuDangChay.add(tacVuNen);
        tacVuNen.execute();
    }

    // Xử lý duplicate căn cước công dân
    private void xuLyTiepDonDangKyKhamTrungCanCuoc(String cccd) {
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        String msg = TiepDonManHinhThongBaoChinhSach.toDuplicateCccdMessage(cccd);
        int luaChon = JOptionPane.showConfirmDialog(this, msg, "Trùng số CCCD", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (luaChon == JOptionPane.YES_OPTION) {
            cmpTiepDonDangKyKhamBenhBieuMau.prepareDuplicateCccdSearch();
            findTiepDonDangKyKhamBenhNhan("", cccd);
        }
    }

    // Chọn bệnh nhân
    private BenhNhanSearchMatHang choosePatient(List<BenhNhanSearchMatHang> matches) {
        if (GraphicsEnvironment.isHeadless()) {
            return matches.isEmpty() ? null : matches.get(0);
        }
        JOptionPane dlgTiepDonDangKyKhamBenhDieuKhien = new JOptionPane("Chọn hồ sơ người bệnh hiện có (Hủy để giữ thông tin đang nhập):",
                JOptionPane.PLAIN_MESSAGE, JOptionPane.OK_CANCEL_OPTION);
        dlgTiepDonDangKyKhamBenhDieuKhien.setWantsInput(true);
        dlgTiepDonDangKyKhamBenhDieuKhien.setSelectionValues(matches.toArray());
        dlgTiepDonDangKyKhamBenhDieuKhien.setInitialSelectionValue(matches.get(0));
        JDialog hopThoai = dlgTiepDonDangKyKhamBenhDieuKhien.createDialog(this, "Kết quả tìm kiếm");
        try {
            hopThoai.setVisible(true);
        } finally {
            hopThoai.dispose();
        }
        return dlgTiepDonDangKyKhamBenhDieuKhien.getInputValue() instanceof BenhNhanSearchMatHang phanTu ? phanTu : null;
    }

    // Hiển thị thông báo
    private void showMessage(String message, String title, int type) {
        if (type == JOptionPane.ERROR_MESSAGE) {
            this.cuoiThongBaoLoi = message;
            if (loiBoLangNghe != null) {
                loiBoLangNghe.accept(message);
            }
        } else {
            this.thongBaoCuoiThongTin = message;
        }
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        JOptionPane.showMessageDialog(this, message, title, type);
    }

    // Hiển thị lỗi
    private void showError(String message) {
        showMessage(message, "Thông báo lỗi", JOptionPane.ERROR_MESSAGE);
    }

    // Gán lỗi bộ lắng nghe sự kiện cho kiểm thử
    public void setErrorListenerForTest(java.util.function.Consumer<String> listener) {
        this.loiBoLangNghe = listener;
    }

    // Gán lệnh xử lý hàm nhận dữ liệu cho kiểm thử
    public void setCommandConsumerForTest(java.util.function.Consumer<RegisterBenhNhanCommand> consumer) {
        this.boTiepNhanLenhKiemThu = consumer;
    }

    // Lấy cuối cùng lỗi thông báo
    public String getLastErrorMessage() {
        return cuoiThongBaoLoi;
    }

    // Lấy cuối cùng thông tin thông báo
    public String getLastInfoMessage() {
        return thongBaoCuoiThongTin;
    }

    // Xóa trắng cuối cùng messages cho kiểm thử
    public void clearLastMessagesForTest() {
        this.cuoiThongBaoLoi = null;
        this.thongBaoCuoiThongTin = null;
    }

    // Lấy phần chân thanh
    public TiepDonChanTrangThanh getFooterBar() {
        return cmpTiepDonDangKyKhamBenhChanTrang;
    }

    // Lấy dịch vụ kho dữ liệu
    public IChiDinhDichVuRepository getServiceRepository() {
        return dichVuKhoLuuTruThanhVien;
    }

    private record RefreshDataSnapshot(
            KetQua<TiepDonHangDoiAnhChup> queueResult,
            KetQua<List<PhongKham>> roomsResult,
            List<DanhMucDichVu> servicesResult
    ) {}
}

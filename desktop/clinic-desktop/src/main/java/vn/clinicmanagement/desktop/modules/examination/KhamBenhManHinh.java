package vn.clinicmanagement.desktop.modules.examination;

import vn.clinicmanagement.application.examination.interfaces.IKhamBenhThaoTacHangDoiRepository;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository;

import vn.clinicmanagement.application.examination.handler.HangDoiKhamBenhHandler;
import vn.clinicmanagement.application.examination.handler.ThaoTacHangDoiKhamBenhHandler;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.ToDieuTriDuLieuNap;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.ToDieuTriInHopThoai;


import vn.clinicmanagement.desktop.modules.examination.components.KhamBenhHangDoiThanhBen;
import vn.clinicmanagement.desktop.modules.examination.components.KhamBenhBieuTuongVaHienThiBang;
import static vn.clinicmanagement.desktop.modules.examination.components.KhamBenhBieuTuongVaHienThiBang.*;
import vn.clinicmanagement.desktop.modules.print.thungan.bangke.BangKeChiPhiKhamChuaBenhXemTruocKhung;
import vn.clinicmanagement.desktop.modules.print.thungan.bangke.BangKeChiPhiKhamChuaBenhInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.canlamsang.PhieuChiDinhCanLamSangInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.PhieuKhamVaoVienXemTruocKhung;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.PhieuKhamVaoVienInHopThoai;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.BenhAnKhamBenhXemTruocKhung;
import vn.clinicmanagement.desktop.modules.print.khambenh.benhan.BenhAnKhamBenhInHopThoai;
import vn.clinicmanagement.desktop.modules.examination.components.tabs.KhamBenhThongTinBenhNhanThe;

import vn.clinicmanagement.desktop.modules.examination.components.tabs.KhamBenhXuTriThe;

import vn.clinicmanagement.desktop.modules.print.khambenh.xutri.PhieuChuyenPhongKhamInHopThoai;

import vn.clinicmanagement.desktop.modules.examination.components.dialogs.ChonPhongKhamChuyenDenHopThoai;

import vn.clinicmanagement.desktop.modules.examination.components.dialogs.XacNhanChuyenPhongKhamHopThoai;

import vn.clinicmanagement.desktop.modules.examination.components.tabs.KhamBenhVatTuThe;

import vn.clinicmanagement.desktop.modules.examination.components.dialogs.ChiDinhDichVuBieuMau;

import vn.clinicmanagement.desktop.modules.examination.components.dialogs.ChiDinhDichVuHopThoai;

import vn.clinicmanagement.desktop.modules.examination.components.menus.KhamBenhInMenu;

import vn.clinicmanagement.desktop.modules.examination.components.menus.BenhNhanHangDoiNguCanhMenu;

import vn.clinicmanagement.desktop.modules.examination.components.tabs.KhamBenhChanDoanHinhAnhThe;

import vn.clinicmanagement.desktop.modules.examination.components.tabs.KhamBenhLamSangThe;

import vn.clinicmanagement.desktop.modules.examination.components.tabs.KhamBenhThuocThe;

import vn.clinicmanagement.desktop.modules.examination.components.tabs.ChiDinhThuocBieuMau;

import vn.clinicmanagement.desktop.modules.examination.components.menus.ThuocVatTuBatLenMenu;

import vn.clinicmanagement.desktop.modules.examination.components.dialogs.MoLaiBenhAnHopThoai;

import vn.clinicmanagement.desktop.modules.examination.components.dialogs.ChiDinhVatTuYTeBieuMau;

import vn.clinicmanagement.desktop.modules.examination.components.dialogs.ChiDinhVatTuYTeHopThoai;



import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.reception.get.GetPhieuDangKyKhamQuery;
import vn.clinicmanagement.application.reception.print.PhieuDangKyKhamDTO;
import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
import vn.clinicmanagement.desktop.modules.examination.components.tabs.KhamBenhCongKhamThe;
import vn.clinicmanagement.desktop.modules.examination.components.tabs.KhamBenhBenhAnDienTuThe;
import vn.clinicmanagement.desktop.core.concurrent.DocDuLieuNen;
import vn.clinicmanagement.desktop.modules.print.reception.PhieuDangKyKhamXemTruocKhung;
import vn.clinicmanagement.desktop.modules.reception.TiepDonCompositionRoot;
import vn.clinicmanagement.application.reports.emr.DocBenhAnDienTuHandler;

import vn.clinicmanagement.desktop.modules.examination.components.tabs.KhamBenhXetNghiemThe;


import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.examination.interfaces.IKhamBenhHangDoiRepository;
import vn.clinicmanagement.application.examination.queue.KhamBenhHangDoiMatHang;
import vn.clinicmanagement.application.examination.queue.KhamBenhHangDoiMatHang.ThongTinXacThuc;
import vn.clinicmanagement.application.examination.queue.KhamBenhLichSuMatHang;
import vn.clinicmanagement.domain.examination.HangDoiUuTienChinhSach;
import vn.clinicmanagement.domain.examination.HangDoiUuTienChinhSach.UngVien;
import vn.clinicmanagement.domain.facility.Khoa;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.config.UngDungPhongChu;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.InputEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntSupplier;

/**
 * Phân hệ Khám Bệnh - Màn hình điều phối không gian làm việc ngoại trú.
 * Dữ liệu hàng đợi và lịch sử khám đi qua cổng `IKhamBenhHangDoiRepository` trên nền `SwingWorker`;
 * các khu vực hiển thị con được tách sang `KhamBenhHangDoiThanhBen` và `KhamBenhThongTinBenhNhanThe`.
 */
public class KhamBenhManHinh extends CoSoManHinhDesktop {
    public static final String TIEU_DE = "Khám Bệnh";

    private static final DateTimeFormatter NGAY_GIO_BO_DINH_DANG = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    public static class AdminPatientItem {
        public final String stt;
        public String thongTinHangCho = "";
        public final String tenThanhVien;
        public final String maThanhVien;
        public final String loaiYeuCauThanhVien;
        public final String hangDoiTuoi;
        public final boolean coDauChamCam;
        public final String gioiTinhThanhVien;
        public final String namSinhThanhVien;
        public final String bangThongBaoTuoi;
        public final String bieuMauTuoi;
        public final String ngaySinhThanhVien;
        public final String diaChiThanhVien;
        public final String bangThongBaoDiaChi;
        public final String soDienThoaiThanhVien;
        public final String maBenhAnBanGhi;
        public final String ngayNhapVien;
        public final String khoaThanhVien;
        public final String bacSiThanhVien;
        public final String chanDoanThanhVien;
        public final String maHoaDonThanhVien;
        public final int maBenhNhanThanhVien2;
        public final int maLuotKhamThanhVien;
        public final String trangThaiLuotKham;
        public final String loaiDangKyThanhVien;
        public final String tenKhoaThanhVien;
        public final String phongKhamTenPhong;
        public final String danTocThanhVien;
        public final String ngheNghiepThanhVien;
        public final String quocTichThanhVien;
        public final String cccd;
        public final String soBhytThanhVien;
        public final int tyLeBhytThanhVien;
        public final String thoiGianRaVienThanhVien;
        public final ThongTinXacThuc xacThuc;

        public AdminPatientItem(String stt, String name, String code, String requestType, String queueAge,
                                boolean hasOrangeDot, String gender, String birthYear, String bannerAge, String formAge,
                                String birthDate, String address, String bannerAddress, String phone,
                                String medicalRecordCode, String admissionDate, String department, String doctor,
                                String diagnosis, String invoiceCode) {
            this(stt, name, code, requestType, queueAge, hasOrangeDot, gender, birthYear, bannerAge, formAge,
                    birthDate, address, bannerAddress, phone, medicalRecordCode, admissionDate, department, doctor,
                    diagnosis, invoiceCode, 0, parseVisitIdFromInvoice(invoiceCode),
                    hasOrangeDot ? "CHO_KHAM" : "HOAN_THANH", "Khám bệnh", "Khoa Khám Bệnh", "",
                    "Kinh", "", "Việt Nam", "", "", 0, "");
        }

        public AdminPatientItem(String stt, String name, String code, String requestType, String queueAge,
                                boolean hasOrangeDot, String gender, String birthYear, String bannerAge, String formAge,
                                String birthDate, String address, String bannerAddress, String phone,
                                String medicalRecordCode, String admissionDate, String department, String doctor,
                                String diagnosis, String invoiceCode, int patientId, int visitId, String visitStatus,
                                String registrationType, String departmentName, String clinicRoomName,
                                String ethnicity, String occupation, String nationality, String cccd,
                                String bhytNumber, int bhytRate, String dischargeTime) {
            this(stt, name, code, requestType, queueAge, hasOrangeDot, gender, birthYear, bannerAge, formAge,
                    birthDate, address, bannerAddress, phone, medicalRecordCode, admissionDate, department, doctor,
                    diagnosis, invoiceCode, patientId, visitId, visitStatus, registrationType, departmentName,
                    clinicRoomName, ethnicity, occupation, nationality, cccd, bhytNumber, bhytRate, dischargeTime, null);
        }

        public AdminPatientItem(String stt, String name, String code, String requestType, String queueAge,
                                boolean hasOrangeDot, String gender, String birthYear, String bannerAge, String formAge,
                                String birthDate, String address, String bannerAddress, String phone,
                                String medicalRecordCode, String admissionDate, String department, String doctor,
                                String diagnosis, String invoiceCode, int patientId, int visitId, String visitStatus,
                                String registrationType, String departmentName, String clinicRoomName,
                                String ethnicity, String occupation, String nationality, String cccd,
                                String bhytNumber, int bhytRate, String dischargeTime, ThongTinXacThuc xacThuc) {
            this.stt = stt;
            this.tenThanhVien = name;
            this.maThanhVien = code;
            this.loaiYeuCauThanhVien = requestType;
            this.hangDoiTuoi = queueAge;
            this.coDauChamCam = hasOrangeDot;
            this.gioiTinhThanhVien = gender;
            this.namSinhThanhVien = birthYear;
            this.bangThongBaoTuoi = bannerAge;
            this.bieuMauTuoi = formAge;
            this.ngaySinhThanhVien = birthDate;
            this.diaChiThanhVien = address;
            this.bangThongBaoDiaChi = bannerAddress;
            this.soDienThoaiThanhVien = phone;
            this.maBenhAnBanGhi = medicalRecordCode;
            this.ngayNhapVien = admissionDate;
            this.khoaThanhVien = department;
            this.bacSiThanhVien = doctor;
            this.chanDoanThanhVien = diagnosis;
            this.maHoaDonThanhVien = invoiceCode;
            this.maBenhNhanThanhVien2 = patientId;
            this.maLuotKhamThanhVien = visitId;
            this.trangThaiLuotKham = visitStatus != null ? visitStatus : (hasOrangeDot ? "CHO_KHAM" : "HOAN_THANH");
            this.loaiDangKyThanhVien = registrationType;
            this.tenKhoaThanhVien = departmentName;
            this.phongKhamTenPhong = clinicRoomName;
            this.danTocThanhVien = ethnicity;
            this.ngheNghiepThanhVien = occupation;
            this.quocTichThanhVien = nationality;
            this.cccd = cccd;
            this.soBhytThanhVien = bhytNumber;
            this.tyLeBhytThanhVien = bhytRate;
            this.thoiGianRaVienThanhVien = dischargeTime;
            this.xacThuc = xacThuc;
        }
    }

    public enum MucLuotKham { KHAM_LAM_SANG, CONG_KHAM, THUOC, XU_TRI }

    private record MoLuotKham(int visitId, MucLuotKham section) {}

    private final KhamBenhCompositionRoot.Services cacDichVuThanhVien;
    private final IQueryHandler<GetPhieuDangKyKhamQuery, PhieuDangKyKhamDTO> dangKyPhieu;
    private MoLuotKham daYeuCauLuotKham;
    private AdminPatientItem hienTaiHangDoiBenhNhan;
    private AdminPatientItem daHienThiBenhNhan;
    private boolean lichSuCheDo;
    private final AtomicLong lichSuLuotKhamTrinhTu = new AtomicLong();
    private final JLabel lblKhamBenhChinhTrangThaiLichSuKhungHienThi = new JLabel(" ");
    private final JButton btnKhamBenhChinhQuayLaiLuotHienTai = new JButton("Quay lại lượt hiện tại");
    private final java.util.List<JComponent> lichSuGhiCacHanhDong = new ArrayList<>();
    private Component theDichVuChiDinhTraVe;
    private final AtomicLong hangDoiLamMoiTrinhTu = new AtomicLong();
    private SwingWorker<List<AdminPatientItem>, Void> taiHangDoi;
    private final AtomicLong lichSuTaiTrinhTu = new AtomicLong();
    private final AtomicLong boLocTrinhDonTrinhTu = new AtomicLong();
    private final AtomicLong taiKhoaTuyChonTrinhTu = new AtomicLong();
    private PhanQuyenNguCanh nguCanhKhoaTuyChon;
    private List<Khoa> cacKhoaTuyChon = List.of();

    private int daChonMaKhoa;
    private int daChonMaPhong;
    private String daChonTenKhoa;
    private String daChonTenPhong;
    private final Map<Integer, String> daCapQuyenKhoaCacTen = new HashMap<>();
    private final Map<Integer, String> khaDungPhongCacTen = new HashMap<>();

    private CardLayout theBoCucThanhVien;
    private JPanel pnlKhamBenhChinhThe;
    private KhamBenhHangDoiThanhBen cmpKhamBenhChinhHangDoiBen;
    private KhamBenhThongTinBenhNhanThe cmpKhamBenhChinhBenhNhanThe;
    private KhamBenhLamSangThe cmpKhamBenhChinhLamSangKhamThe;
    private ChiDinhVatTuYTeBieuMau cmpKhamBenhChinhVatTuChiDinh;
    private ChiDinhThuocBieuMau cmpKhamBenhChinhDonThuocChiDinh;
    private ChiDinhDichVuBieuMau cmpKhamBenhChinhDichVuChiDinh;

    private JTabbedPane tabKhamBenhChinhLamSangThe;
    private KhamBenhVatTuThe cmpKhamBenhChinhVatTuThe;
    private KhamBenhThuocThe cmpKhamBenhChinhDonThuocThe;
    private KhamBenhXetNghiemThe cmpKhamBenhChinhXetNghiemChiDinhThe;
    private KhamBenhChanDoanHinhAnhThe cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe;
    private KhamBenhCongKhamThe cmpKhamBenhChinhTheTuVan;
    private KhamBenhXuTriThe cmpKhamBenhChinhXuTriDieuTri;
    private final DocBenhAnDienTuHandler benhAnBanGhi;
    private KhamBenhBenhAnDienTuThe cmpKhamBenhChinhTheBenhAnBanGhi;

    private JLabel lblKhamBenhChinhThongTinDong1;
    private JLabel lblKhamBenhChinhThongTinReqNhan;
    private JLabel lblKhamBenhChinhThongTinDong2;
    private JLabel lblKhamBenhChinhThongTinDong3;

    public KhamBenhManHinh() {
        this(resolveDefaultServices());
    }

    public KhamBenhManHinh(KhamBenhCompositionRoot.Services services) {
        this(services, new TiepDonCompositionRoot().getPrintSlipHandler());
    }

    public KhamBenhManHinh(KhamBenhCompositionRoot.Services services,
                            IQueryHandler<GetPhieuDangKyKhamQuery, PhieuDangKyKhamDTO> registrationSlip) {
        this(services, registrationSlip, BenhAnDienTuGhepNoi.createCurrent());
    }

    public KhamBenhManHinh(KhamBenhCompositionRoot.Services services,
                           IQueryHandler<GetPhieuDangKyKhamQuery, PhieuDangKyKhamDTO> registrationSlip,
                           DocBenhAnDienTuHandler medicalRecord) {
        super("examination", TIEU_DE, "🩺");
        this.benhAnBanGhi = Objects.requireNonNull(medicalRecord);
        this.dangKyPhieu = Objects.requireNonNull(registrationSlip);
        this.cacDichVuThanhVien = services != null ? services : resolveDefaultServices();
        var dangNhapNguCanh = KhamBenhPhienNguCanh.current();
        if (dangNhapNguCanh != null && "DOCTOR".equalsIgnoreCase(dangNhapNguCanh.maVaiTro())) {
            daChonMaKhoa = dangNhapNguCanh.idKhoa();
            daChonTenKhoa = vn.clinicmanagement.desktop.core.session.NguoiDungPhien.getInstance().getDepartmentName();
        }
        buildUI();
        updateClinicSelectionLabel();
        deleteKhamBenhLuaChonBenhNhan();
    }

    // Xác định mặc định các dịch vụ
    private static KhamBenhCompositionRoot.Services resolveDefaultServices() {
        try {
            return KhamBenhCompositionRoot.createProduction();
        } catch (Exception ex) {
            return null;
        }
    }

    // Phân tích lượt khám mã định danh từ hóa đơn
    static int parseVisitIdFromInvoice(String invoiceCode) {
        if (invoiceCode != null && invoiceCode.startsWith("VP-")) {
            try {
                return Integer.parseInt(invoiceCode.substring(3).trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return 0;
    }

    // Kiểm tra xem có phải đã hoàn tất hoặc đã hủy lượt khám trạng thái
    public static boolean isCompletedOrCancelledVisitStatus(String status) {
        if (status == null || status.isBlank()) {
            return false;
        }
        return switch (status.trim().toUpperCase(Locale.ROOT)) {
            case "DA_KHAM", "KET_LUAN", "HOAN_THANH", "HOAN_TAT", "DA_HUY" -> true;
            default -> false;
        };
    }

    // Định dạng lượt khám trạng thái
    public static String formatVisitStatus(String status) {
        if (status == null || status.isBlank()) {
            return "Chờ khám";
        }
        return switch (status.trim().toUpperCase(Locale.ROOT)) {
            case "CHO_KHAM" -> "Chờ khám";
            case "DANG_KHAM" -> "Đang khám";
            case "CHO_CLS" -> "Chờ cận lâm sàng";
            case "DA_KHAM" -> "Đã khám";
            case "KET_LUAN" -> "Kết luận";
            case "HOAN_THANH", "HOAN_TAT" -> "Hoàn thành";
            case "DA_HUY" -> "Đã hủy";
            default -> status.trim();
        };
    }

    // Định dạng payer loại
    private static String formatPayerType(String doiTuongKham) {
        if ("BHYT".equalsIgnoreCase(doiTuongKham)) {
            return "BHYT";
        }
        if ("DICH_VU_YEU_CAU".equalsIgnoreCase(doiTuongKham)) {
            return "Yêu cầu";
        }
        return "Viện phí";
    }

    // Lấy hàng chờ khám các mục
    private List<AdminPatientItem> fetchQueueItems(PhanQuyenNguCanh context, int departmentId, int roomId,
                                                 LocalDate fromDate, LocalDate toDate) {
        if (cacDichVuThanhVien == null || context == null || !context.isValid()) {
            return List.of();
        }
        IKhamBenhHangDoiRepository khamHangDoi = cacDichVuThanhVien.examQueue();
        int maCoSo = context.idCoSo();
        if ("DOCTOR".equalsIgnoreCase(context.maVaiTro())) {
            departmentId = context.idKhoa();
        }
        List<KhamBenhHangDoiMatHang> cacPhanTuTho = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(khamHangDoi)).getHangDoiKhamBenhTheoTieuChi(maCoSo,
                context.idNhanVien(), context.maVaiTro(), departmentId, roomId, fromDate, toDate);
        return mapQueueItems(cacPhanTuTho);
    }

    private List<AdminPatientItem> mapQueueItems(List<KhamBenhHangDoiMatHang> rawItems) {
        List<AdminPatientItem> cacPhanTu = new ArrayList<>(rawItems.size());
        int stt = 1;
        HangDoiUuTienChinhSach hangChoPolicy = vn.clinicmanagement.application.examination.queue.HangDoiUuTienCauHinh.hienTai();
        var hangChoNow = java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
        int hienTaiNam = LocalDate.now().getYear();
        for (KhamBenhHangDoiMatHang tho : rawItems) {
            int namSinh = tho.ngaySinh() != null ? tho.ngaySinh().getYear() : 1990;
            int tuoi = hienTaiNam - namSinh;
            String gioiTinhChuoi = "F".equalsIgnoreCase(tho.maGioiTinh()) ? "Nữ"
                    : ("O".equalsIgnoreCase(tho.maGioiTinh()) ? "Khác" : "Nam");
            String thoiGianNhapVien = tho.thoiGianNhapVien() != null ? tho.thoiGianNhapVien().format(NGAY_GIO_BO_DINH_DANG) : "";
            String thoiGianRaVien = tho.thoiGianXuatVien() != null ? tho.thoiGianXuatVien().format(NGAY_GIO_BO_DINH_DANG) : "";
            String tenKhoa = tho.tenKhoa().isBlank() ? "Khoa Khám Bệnh" : tho.tenKhoa();
            String dept = tho.tenPhongKham().isBlank() ? tenKhoa : tenKhoa + " > " + tho.tenPhongKham();
            String nhanBenChiTra = formatPayerType(tho.loaiBenTra());
            String bhytNo = "BHYT".equals(nhanBenChiTra) ? tho.soTheBHYT() : "";
            int tyLeBhyt = "BHYT".equals(nhanBenChiTra) ? tho.tyLeBHYT() : 0;
            int idRef = tho.idLuotKham() > 0 ? tho.idLuotKham() : tho.idBenhNhan();

            cacPhanTu.add(new AdminPatientItem(
                    tho.soThuTuHienThi() != null ? tho.soThuTuHienThi() : String.valueOf(stt),
                    tho.hoTen(),
                    tho.maBenhNhan() != null ? tho.maBenhNhan() : "BN-" + tho.idBenhNhan(),
                    nhanBenChiTra,
                    String.valueOf(tuoi),
                    !isCompletedOrCancelledVisitStatus(tho.trangThaiLuotKham()),
                    gioiTinhChuoi,
                    String.valueOf(namSinh),
                    tuoi + " tuổi",
                    String.valueOf(tuoi),
                    tho.ngaySinh() != null ? tho.ngaySinh().toString() : String.valueOf(namSinh),
                    tho.diaChi(),
                    tho.diaChi(),
                    tho.soDienThoai(),
                    "BA-" + idRef,
                    thoiGianNhapVien,
                    dept,
                    tho.tenBacSi().isBlank() ? "Chưa phân công" : tho.tenBacSi(),
                    tho.lyDo(),
                    "VP-" + idRef,
                    tho.idBenhNhan(),
                    tho.idLuotKham(),
                    tho.trangThaiLuotKham(),
                    tho.loaiDangKy().isBlank() ? "Khám bệnh" : tho.loaiDangKy(),
                    tenKhoa,
                    tho.tenPhongKham(),
                    tho.danToc(),
                    tho.ngheNghiep(),
                    tho.quocTich(),
                    tho.cccd(),
                    bhytNo,
                    tyLeBhyt,
                    thoiGianRaVien,
                    tho.xacThuc()
            ));
            if (tho.hangCho() != null) {
                UngVien candidate=tho.hangCho().ungVien();
                String appointment=candidate.gioHen() == null ? "" : "Hẹn " + candidate.gioHen().format(DateTimeFormatter.ofPattern("HH:mm")) + " · ";
                cacPhanTu.get(cacPhanTu.size()-1).thongTinHangCho = appointment
                        + ("CHO_KHAM".equals(tho.trangThaiLuotKham()) ? hangChoPolicy.nhom(candidate,hangChoNow).moTa() : "");
            }
            stt++;
        }
        return cacPhanTu;
    }

    // Dựng các thành phần hiển thị trên giao diện
    private void buildUI() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        theBoCucThanhVien = new CardLayout();
        pnlKhamBenhChinhThe = new JPanel(theBoCucThanhVien);

        JPanel pnlKhamBenhChinhChinhKhamKhungHienThi = new JPanel(new BorderLayout());
        pnlKhamBenhChinhChinhKhamKhungHienThi.setBackground(Color.WHITE);

        // 1. Thanh công cụ phụ + Banner bệnh nhân
        JPanel pnlKhamBenhChinhTrenCongCu2 = buildTopToolbar();
        pnlKhamBenhChinhChinhKhamKhungHienThi.add(pnlKhamBenhChinhTrenCongCu2, BorderLayout.NORTH);

        // 2. Main split: Hàng đợi bên trái (300px) + Hồ sơ khám bên phải
        JSplitPane splKhamBenhChinhChia = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splKhamBenhChinhChia.setDividerLocation(300);
        splKhamBenhChinhChia.setResizeWeight(0.24);
        splKhamBenhChinhChia.setDividerSize(3);
        splKhamBenhChinhChia.setBorder(null);

        cmpKhamBenhChinhHangDoiBen = new KhamBenhHangDoiThanhBen(
                this::selectKhamBenhBenhNhan,
                this::openKhamBenhTrinhDonBenhNhan,
                this::openBoLocKhamBenhTheoKhoa,
                this::openBoLocKhamBenhTheoPhong
        );
        cmpKhamBenhChinhHangDoiBen.setOnDateRangeChanged(this::refreshData);
        cmpKhamBenhChinhHangDoiBen.setOnCallNext(this::goiLuotKhamTiepTheo);
        capNhatKhoaTrongTuyChon();
        splKhamBenhChinhChia.setLeftComponent(cmpKhamBenhChinhHangDoiBen);

        JPanel pnlKhamBenhChinhPhai = new JPanel(new BorderLayout());
        pnlKhamBenhChinhPhai.setBackground(new Color(224, 235, 248));

        tabKhamBenhChinhLamSangThe = KhamBenhBieuTuongVaHienThiBang.createStyledTabbedPane();
        cmpKhamBenhChinhBenhNhanThe = new KhamBenhThongTinBenhNhanThe();
        tabKhamBenhChinhLamSangThe.addTab("Bệnh Nhân", new SmallFormIcon(), cmpKhamBenhChinhBenhNhanThe);
        cmpKhamBenhChinhLamSangKhamThe = new KhamBenhLamSangThe(cacDichVuThanhVien);
        cmpKhamBenhChinhLamSangKhamThe.setOnSavedCallback(() -> refreshData(cmpKhamBenhChinhLamSangKhamThe));
        cmpKhamBenhChinhLamSangKhamThe.setOnTreatmentSheetCallback(this::openKhamBenhPhieuXuTri);
        tabKhamBenhChinhLamSangThe.addTab(TIEU_DE, cmpKhamBenhChinhLamSangKhamThe);
        cmpKhamBenhChinhTheTuVan = new KhamBenhCongKhamThe(dangKyPhieu, KhamBenhPhienNguCanh::current);
        tabKhamBenhChinhLamSangThe.addTab("Công Khám", cmpKhamBenhChinhTheTuVan);
        cmpKhamBenhChinhXetNghiemChiDinhThe = new KhamBenhXetNghiemThe(() -> openKhamBenhChiDinhDichVu(cmpKhamBenhChinhXetNghiemChiDinhThe), cacDichVuThanhVien);
        cmpKhamBenhChinhXetNghiemChiDinhThe.setOnLabOrderCountChanged(count -> {
            int chiSoThe = tabKhamBenhChinhLamSangThe.indexOfComponent(cmpKhamBenhChinhXetNghiemChiDinhThe);
            if (chiSoThe >= 0) {
                tabKhamBenhChinhLamSangThe.setTitleAt(chiSoThe, "Xét Nghiệm(" + count + ")");
            }
        });
        cmpKhamBenhChinhXetNghiemChiDinhThe.setOnOrdersChangedCallback(() -> refreshData(cmpKhamBenhChinhXetNghiemChiDinhThe));
        tabKhamBenhChinhLamSangThe.addTab("Xét Nghiệm(0)", cmpKhamBenhChinhXetNghiemChiDinhThe);
        cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe = new KhamBenhChanDoanHinhAnhThe(cacDichVuThanhVien,
                () -> openKhamBenhChiDinhDichVu(cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe));
        cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe.setOnOrderCountChanged(count -> {
            int chiSoThe = tabKhamBenhChinhLamSangThe.indexOfComponent(cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe);
            if (chiSoThe >= 0) tabKhamBenhChinhLamSangThe.setTitleAt(chiSoThe, "CĐHA(" + count + ")");
        });
        cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe.setOnOrdersChangedCallback(() -> refreshData(cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe));
        tabKhamBenhChinhLamSangThe.addTab("CĐHA(0)", cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe);
        cmpKhamBenhChinhDonThuocThe = new KhamBenhThuocThe(cacDichVuThanhVien);
        cmpKhamBenhChinhDonThuocThe.setOnPrescriptionCountChanged(count -> {
            int chiSoThe = tabKhamBenhChinhLamSangThe.indexOfComponent(cmpKhamBenhChinhDonThuocThe);
            if (chiSoThe >= 0) {
                tabKhamBenhChinhLamSangThe.setTitleAt(chiSoThe, "Thuốc(" + count + ")");
            }
        });
        cmpKhamBenhChinhDonThuocThe.setOnPrescriptionsChangedCallback(() -> refreshData(cmpKhamBenhChinhDonThuocThe));
        tabKhamBenhChinhLamSangThe.addTab("Thuốc(0)", cmpKhamBenhChinhDonThuocThe);
        cmpKhamBenhChinhVatTuThe = new KhamBenhVatTuThe(cacDichVuThanhVien);
        cmpKhamBenhChinhVatTuThe.setOnSupplyCountChanged(count -> {
            int chiSoThe = tabKhamBenhChinhLamSangThe.indexOfComponent(cmpKhamBenhChinhVatTuThe);
            if (chiSoThe >= 0) {
                tabKhamBenhChinhLamSangThe.setTitleAt(chiSoThe, "Vật Tư(" + count + ")");
            }
        });
        cmpKhamBenhChinhVatTuThe.setOnSuppliesChangedCallback(() -> refreshData(cmpKhamBenhChinhVatTuThe));
        tabKhamBenhChinhLamSangThe.addTab("Vật Tư(0)", cmpKhamBenhChinhVatTuThe);
        cmpKhamBenhChinhXuTriDieuTri = new KhamBenhXuTriThe(cacDichVuThanhVien);
        cmpKhamBenhChinhXuTriDieuTri.setOnDispositionSavedCallback(() -> refreshData(cmpKhamBenhChinhXuTriDieuTri));
        tabKhamBenhChinhLamSangThe.addTab("Xử Trí", cmpKhamBenhChinhXuTriDieuTri);
        cmpKhamBenhChinhTheBenhAnBanGhi = new KhamBenhBenhAnDienTuThe(benhAnBanGhi, KhamBenhPhienNguCanh::current);
        tabKhamBenhChinhLamSangThe.addTab("Bệnh Án Điện Tử", cmpKhamBenhChinhTheBenhAnBanGhi);

        cmpKhamBenhChinhBenhNhanThe.setOnHistoryVisitSelected(this::openKhamBenhLuotKhamTrongLichSu);
        tabKhamBenhChinhLamSangThe.addChangeListener(event -> {
            loadKhamBenhCongKhamLuotDangChon();
            loadKhamBenhBenhAnDienTuLuotDangChon();
        });
        var pnlKhamBenhChinhLichSuCongCu = new JPanel(new BorderLayout(8, 0));
        pnlKhamBenhChinhLichSuCongCu.setBorder(new EmptyBorder(4, 8, 4, 8));
        lblKhamBenhChinhTrangThaiLichSuKhungHienThi.setName("examination.history.status");
        btnKhamBenhChinhQuayLaiLuotHienTai.setName("examination.history.return");
        btnKhamBenhChinhQuayLaiLuotHienTai.setVisible(false);
        btnKhamBenhChinhQuayLaiLuotHienTai.addActionListener(event -> returnToCurrentVisit());
        pnlKhamBenhChinhLichSuCongCu.add(lblKhamBenhChinhTrangThaiLichSuKhungHienThi, BorderLayout.CENTER);
        pnlKhamBenhChinhLichSuCongCu.add(btnKhamBenhChinhQuayLaiLuotHienTai, BorderLayout.EAST);
        pnlKhamBenhChinhPhai.add(pnlKhamBenhChinhLichSuCongCu, BorderLayout.NORTH);
        pnlKhamBenhChinhPhai.add(tabKhamBenhChinhLamSangThe, BorderLayout.CENTER);
        splKhamBenhChinhChia.setRightComponent(pnlKhamBenhChinhPhai);
        pnlKhamBenhChinhChinhKhamKhungHienThi.add(splKhamBenhChinhChia, BorderLayout.CENTER);

        pnlKhamBenhChinhThe.add(pnlKhamBenhChinhChinhKhamKhungHienThi, "EXAM_MAIN");

        int phimTatChe = resolveShortcutMask(
                GraphicsEnvironment.isHeadless(),
                () -> Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx());
        KeyStroke ctrlT = KeyStroke.getKeyStroke('T', phimTatChe);
        getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(ctrlT, "openPrescriptionOrder");
        getActionMap().put("openPrescriptionOrder", new AbstractAction() {
            // Xử lý khi người dùng bấm nút
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                xuLyKhamBenhTacVuThuoc("Chỉ Định Thuốc");
            }
        });

        add(pnlKhamBenhChinhThe, BorderLayout.CENTER);
    }

    // Dựng nổi bật thanh công cụ
    private JPanel buildTopToolbar() {
        JPanel pnlKhamBenhChinhTrenCongCu = new JPanel(new BorderLayout());
        pnlKhamBenhChinhTrenCongCu.setBackground(new Color(246, 248, 252));
        pnlKhamBenhChinhTrenCongCu.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(205, 214, 226)));
        pnlKhamBenhChinhTrenCongCu.setPreferredSize(new Dimension(100, 56));

        JPanel pnlKhamBenhChinhTraiHanhDong = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 1));
        pnlKhamBenhChinhTraiHanhDong.setOpaque(false);
        pnlKhamBenhChinhTraiHanhDong.add(createToolbarButton("In", "print", true));
        pnlKhamBenhChinhTraiHanhDong.add(createToolbarButton("Làm mới", "refresh", false));
        pnlKhamBenhChinhTraiHanhDong.add(createToolbarButton("Tìm Kiếm", "search", false));
        pnlKhamBenhChinhTraiHanhDong.add(createToolbarButton("Dịch Vụ", "service", true));
        pnlKhamBenhChinhTraiHanhDong.add(createToolbarButton("Thuốc/VT", "medicine", true));
        pnlKhamBenhChinhTraiHanhDong.add(createToolbarButton("Thanh Toán", "payment", false));
        var auth = KhamBenhPhienNguCanh.current();
        boolean coTiepNhan = cacDichVuThanhVien.treatmentIntake() != null;
        boolean coPhanGiuong = resolveQueueActionsPort() != null;
        if (auth != null && (coTiepNhan || coPhanGiuong)) {
            DocDuLieuNen.load(() -> PhanQuyenDesktop.duocPhep(auth, "BENH_AN_DIEN_TU", HanhDongQuyen.XEM), allowed -> {
                if (!allowed || !auth.equals(KhamBenhPhienNguCanh.current())) return;
                if (coTiepNhan) {
                    var tiepNhan = createToolbarButton("Tiếp nhận điều trị", "service", false);
                    tiepNhan.addActionListener(e -> openKhamBenhTiepNhanDieuTri());
                    pnlKhamBenhChinhTraiHanhDong.add(tiepNhan);
                }
                if (coPhanGiuong) {
                    var phanGiuong = createToolbarButton("Phân giường", "service", false);
                    phanGiuong.setName("examination.inpatientBed");
                    phanGiuong.addActionListener(e -> openKhamBenhPhanGiuongNoiTru());
                    pnlKhamBenhChinhTraiHanhDong.add(phanGiuong);
                }
                pnlKhamBenhChinhTraiHanhDong.revalidate();
                pnlKhamBenhChinhTraiHanhDong.repaint();
            }, error -> java.util.logging.Logger.getLogger(KhamBenhManHinh.class.getName())
                    .warning("Không kiểm tra được quyền hiển thị nút điều trị."));
        }
        pnlKhamBenhChinhTrenCongCu.add(pnlKhamBenhChinhTraiHanhDong, BorderLayout.WEST);

        JPanel pnlKhamBenhChinhTieuDeBenhNhanBangThongBao = new JPanel(new BorderLayout(0, 0));
        pnlKhamBenhChinhTieuDeBenhNhanBangThongBao.setOpaque(false);
        pnlKhamBenhChinhTieuDeBenhNhanBangThongBao.setBorder(new EmptyBorder(2, 8, 2, 10));

        JPanel pnlKhamBenhChinhBangThongBaoVanBan = new JPanel(new GridLayout(3, 1, 0, 0));
        pnlKhamBenhChinhBangThongBaoVanBan.setOpaque(false);
        pnlKhamBenhChinhBangThongBaoVanBan.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(205, 214, 226)),
                new EmptyBorder(0, 0, 0, 10)
        ));

        lblKhamBenhChinhThongTinDong1 = new JLabel("", SwingConstants.RIGHT);
        lblKhamBenhChinhThongTinDong1.setFont(UngDungPhongChu.MUC);
        lblKhamBenhChinhThongTinDong1.setForeground(new Color(125, 15, 15));

        lblKhamBenhChinhThongTinDong2 = new JLabel("", SwingConstants.RIGHT);
        lblKhamBenhChinhThongTinDong2.setFont(UngDungPhongChu.THAN);
        lblKhamBenhChinhThongTinDong2.setForeground(new Color(125, 15, 15));

        lblKhamBenhChinhThongTinDong3 = new JLabel("", SwingConstants.RIGHT);
        lblKhamBenhChinhThongTinDong3.setFont(UngDungPhongChu.THAN);
        lblKhamBenhChinhThongTinDong3.setForeground(new Color(125, 15, 15));

        pnlKhamBenhChinhBangThongBaoVanBan.add(lblKhamBenhChinhThongTinDong1);
        pnlKhamBenhChinhBangThongBaoVanBan.add(lblKhamBenhChinhThongTinDong2);
        pnlKhamBenhChinhBangThongBaoVanBan.add(lblKhamBenhChinhThongTinDong3);

        lblKhamBenhChinhThongTinReqNhan = new JLabel("", SwingConstants.CENTER);
        lblKhamBenhChinhThongTinReqNhan.setFont(UngDungPhongChu.THAN_DAM);
        lblKhamBenhChinhThongTinReqNhan.setForeground(new Color(125, 15, 15));
        lblKhamBenhChinhThongTinReqNhan.setBorder(new EmptyBorder(0, 10, 0, 4));

        pnlKhamBenhChinhTieuDeBenhNhanBangThongBao.add(pnlKhamBenhChinhBangThongBaoVanBan, BorderLayout.CENTER);
        pnlKhamBenhChinhTieuDeBenhNhanBangThongBao.add(lblKhamBenhChinhThongTinReqNhan, BorderLayout.EAST);
        pnlKhamBenhChinhTrenCongCu.add(pnlKhamBenhChinhTieuDeBenhNhanBangThongBao, BorderLayout.EAST);
        return pnlKhamBenhChinhTrenCongCu;
    }

    private void openKhamBenhTiepNhanDieuTri() {
        var phamVi = KhamBenhPhienNguCanh.current();
        if (!vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.duocPhep(phamVi, "BENH_AN_DIEN_TU", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM)) return;
        var hopThoai = new vn.clinicmanagement.desktop.modules.examination.components.dialogs.TiepNhanDieuTriHopThoai(
                SwingUtilities.getWindowAncestor(this), cacDichVuThanhVien.treatmentIntake(), cacDichVuThanhVien.examQueue(), phamVi, visit -> {
                    if (!phamVi.equals(KhamBenhPhienNguCanh.current())) return;
                    if (vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.coQuyenToanCoSo(phamVi, "BENH_AN_DIEN_TU", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM)) {
                        daChonMaKhoa = 0;
                        daChonMaPhong = 0;
                        daChonTenKhoa = null;
                        daChonTenPhong = null;
                    } else if (daChonMaKhoa != phamVi.idKhoa()) {
                        daChonMaKhoa = phamVi.idKhoa();
                        daChonTenKhoa = daCapQuyenKhoaCacTen.get(daChonMaKhoa);
                    }
                    openKhamBenhLuotKham(visit.idLuotKham(), visit.ngay(), MucLuotKham.KHAM_LAM_SANG);
                });
        hopThoai.setVisible(true);
    }

    private void openKhamBenhPhanGiuongNoiTru() {
        var phamVi = KhamBenhPhienNguCanh.current();
        if (!vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.duocPhep(phamVi, "BENH_AN_DIEN_TU", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM)) return;
        IKhamBenhThaoTacHangDoiRepository cong = resolveQueueActionsPort();
        if (cong == null) {
            JOptionPane.showMessageDialog(this, "Chức năng phân giường nội trú chưa sẵn sàng.", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Integer initialVisitId = daHienThiBenhNhan != null && daHienThiBenhNhan.maLuotKhamThanhVien > 0
                ? daHienThiBenhNhan.maLuotKhamThanhVien
                : null;
        var hopThoai = new vn.clinicmanagement.desktop.modules.examination.components.dialogs.PhanGiuongNoiTruHopThoai(
                SwingUtilities.getWindowAncestor(this), cong, phamVi, initialVisitId);
        hopThoai.setVisible(true);
    }

    // Xác định phím tắt mask
    static int resolveShortcutMask(boolean headless, IntSupplier platformMaskSupplier) {
        if (headless) {
            return InputEvent.CTRL_DOWN_MASK;
        }
        try {
            return platformMaskSupplier.getAsInt();
        } catch (RuntimeException ex) {
            return InputEvent.CTRL_DOWN_MASK;
        }
    }

    private void initSuppliesOrder() {
        if (cmpKhamBenhChinhVatTuChiDinh != null) return;
        cmpKhamBenhChinhVatTuChiDinh = ChiDinhVatTuYTeBieuMau.createForWorkspace(() -> {
            theBoCucThanhVien.show(pnlKhamBenhChinhThe, "EXAM_MAIN");
            refreshData(cmpKhamBenhChinhVatTuThe);
            tabKhamBenhChinhLamSangThe.setSelectedComponent(cmpKhamBenhChinhVatTuThe);
        }, cacDichVuThanhVien);
        cmpKhamBenhChinhVatTuChiDinh.setOnSuppliesSavedCallback(supplies -> {
            if (cmpKhamBenhChinhVatTuThe != null) {
                cmpKhamBenhChinhVatTuThe.loadSuppliesForVisit(
                        cmpKhamBenhChinhVatTuChiDinh.getPatient() != null ? cmpKhamBenhChinhVatTuChiDinh.getPatient().maLuotKhamThanhVien : 0);
            }
        });
        pnlKhamBenhChinhThe.add(cmpKhamBenhChinhVatTuChiDinh, "SUPPLIES_ORDER");
        var auth = KhamBenhPhienNguCanh.current();
        if (daHienThiBenhNhan != null && auth != null) {
            cmpKhamBenhChinhVatTuChiDinh.setVisitContext(daHienThiBenhNhan.maLuotKhamThanhVien, doctorId(auth), auth.idCoSo());
            cmpKhamBenhChinhVatTuChiDinh.setPatient(daHienThiBenhNhan);
        }
    }

    private void initPrescriptionOrder() {
        if (cmpKhamBenhChinhDonThuocChiDinh != null) return;
        cmpKhamBenhChinhDonThuocChiDinh = ChiDinhThuocBieuMau.createForWorkspace(() -> {
            theBoCucThanhVien.show(pnlKhamBenhChinhThe, "EXAM_MAIN");
            refreshData(cmpKhamBenhChinhDonThuocThe);
            tabKhamBenhChinhLamSangThe.setSelectedComponent(cmpKhamBenhChinhDonThuocThe);
        }, cacDichVuThanhVien);
        pnlKhamBenhChinhThe.add(cmpKhamBenhChinhDonThuocChiDinh, "PRESCRIPTION_ORDER");
        var auth = KhamBenhPhienNguCanh.current();
        if (daHienThiBenhNhan != null && auth != null) {
            cmpKhamBenhChinhDonThuocChiDinh.setVisitContext(daHienThiBenhNhan.maLuotKhamThanhVien, doctorId(auth), auth.idCoSo());
            cmpKhamBenhChinhDonThuocChiDinh.setPatientContext(daHienThiBenhNhan);
        }
    }

    private void initServiceOrder() {
        if (cmpKhamBenhChinhDichVuChiDinh != null) return;
        cmpKhamBenhChinhDichVuChiDinh = ChiDinhDichVuBieuMau.createForWorkspace(() -> {
            theBoCucThanhVien.show(pnlKhamBenhChinhThe, "EXAM_MAIN");
            Component dich = theDichVuChiDinhTraVe == null ? cmpKhamBenhChinhXetNghiemChiDinhThe : theDichVuChiDinhTraVe;
            refreshData(dich);
            tabKhamBenhChinhLamSangThe.setSelectedComponent(dich);
        }, cacDichVuThanhVien);
        pnlKhamBenhChinhThe.add(cmpKhamBenhChinhDichVuChiDinh, "SERVICE_ORDER");
    }

    private static int doctorId(PhanQuyenNguCanh auth) {
        return auth != null && ("DOCTOR".equals(auth.maVaiTro()) || "ADMIN".equals(auth.maVaiTro()))
                ? auth.idNhanVien() : 0;
    }

    // Mở dịch vụ chỉ định
    private void openKhamBenhChiDinhDichVu(Component returnTab) {
        var nguCanh = KhamBenhPhienNguCanh.current();
        if (lichSuCheDo || daHienThiBenhNhan == null || nguCanh == null) return;
        theDichVuChiDinhTraVe = returnTab;
        initServiceOrder();
        cmpKhamBenhChinhDichVuChiDinh.setVisitContext(daHienThiBenhNhan.maLuotKhamThanhVien, doctorId(nguCanh), nguCanh.idCoSo());
        cmpKhamBenhChinhDichVuChiDinh.setPatientContext(daHienThiBenhNhan);
        cmpKhamBenhChinhDichVuChiDinh.loadPerformingRooms(nguCanh);
        cmpKhamBenhChinhDichVuChiDinh.preferImagingCategory(returnTab == cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe);
        theBoCucThanhVien.show(pnlKhamBenhChinhThe, "SERVICE_ORDER");
    }

    // Tải consultation nếu đang chọn
    private void loadKhamBenhCongKhamLuotDangChon() {
        if (tabKhamBenhChinhLamSangThe.getSelectedComponent() != cmpKhamBenhChinhTheTuVan) return;
        AdminPatientItem phanTu = daHienThiBenhNhan;
        cmpKhamBenhChinhTheTuVan.load(phanTu == null ? 0 : phanTu.maLuotKhamThanhVien);
    }

    /** Mở nghiệp vụ đúng lượt đã chọn ở bàn bác sĩ, qua danh sách khám được giới hạn theo phiên. */
    public void openKhamBenhLuotKham(int visitId, LocalDate date, MucLuotKham section) {
        if (visitId <= 0 || section == null || KhamBenhPhienNguCanh.current() == null) return;
        daYeuCauLuotKham = new MoLuotKham(visitId, section);
        daChonMaPhong = 0;
        daChonTenPhong = null;
        updateClinicSelectionLabel();
        cmpKhamBenhChinhHangDoiBen.setPatients(List.of(), null);
        deleteKhamBenhLuaChonBenhNhan();
        lblKhamBenhChinhThongTinDong1.setText("Đang tải lượt khám đã chọn…");
        cmpKhamBenhChinhHangDoiBen.datKhamBenhHangDoiKhoangNgay(date, date);
    }

    // Áp dụng requested lượt khám
    private void applyRequestedVisit(List<AdminPatientItem> items, MoLuotKham request) {
        cmpKhamBenhChinhHangDoiBen.setPatients(items, null);
        List<AdminPatientItem> hienThi = cmpKhamBenhChinhHangDoiBen.getPatientList();
        for (int chiSo = 0; chiSo < hienThi.size(); chiSo++) {
            if (hienThi.get(chiSo).maLuotKhamThanhVien == request.visitId()) {
                tabKhamBenhChinhLamSangThe.setSelectedComponent(switch (request.section()) {
                    case KHAM_LAM_SANG -> cmpKhamBenhChinhLamSangKhamThe;
                    case CONG_KHAM -> cmpKhamBenhChinhTheTuVan;
                    case THUOC -> cmpKhamBenhChinhDonThuocThe;
                    case XU_TRI -> cmpKhamBenhChinhXuTriDieuTri;
                });
                selectKhamBenhBenhNhanTheoViTri(chiSo);
                return;
            }
        }
        deleteKhamBenhLuaChonBenhNhan();
        lblKhamBenhChinhThongTinDong1.setText("Lượt khám đã chọn không có trong danh sách. Kiểm tra ngày, bộ lọc và phạm vi làm việc.");
    }

    // Áp dụng hàng chờ khám các mục
    private void applyQueueItems(List<AdminPatientItem> items, String preferredInvoiceCode) {
        if (cmpKhamBenhChinhHangDoiBen == null) return;
        int truocLuaChon = cmpKhamBenhChinhHangDoiBen.setPatients(items, preferredInvoiceCode);
        if (cmpKhamBenhChinhHangDoiBen.getPatientList().isEmpty()) {
            deleteKhamBenhLuaChonBenhNhan();
        } else {
            selectKhamBenhBenhNhanTheoViTri(truocLuaChon >= 0 ? truocLuaChon : 0);
        }
    }

    // Xóa trắng bệnh nhân vùng chọn
    private void deleteKhamBenhLuaChonBenhNhan() {
        lichSuTaiTrinhTu.incrementAndGet();
        lichSuLuotKhamTrinhTu.incrementAndGet();
        hienTaiHangDoiBenhNhan = null;
        daHienThiBenhNhan = null;
        setHistoryMode(false);
        cmpKhamBenhChinhTheBenhAnBanGhi.clear();
        tabKhamBenhChinhLamSangThe.setVisible(false);
        lblKhamBenhChinhThongTinDong1.setText("Không có bệnh nhân trong danh sách khám");
        lblKhamBenhChinhThongTinDong2.setText("");
        lblKhamBenhChinhThongTinDong3.setText("");
        lblKhamBenhChinhThongTinReqNhan.setText("");
        cmpKhamBenhChinhBenhNhanThe.clearHistory();
        cmpKhamBenhChinhBenhNhanThe.clearVerification();

        if (cmpKhamBenhChinhDonThuocChiDinh != null) {
            cmpKhamBenhChinhDonThuocChiDinh.setPatientContext(null);
            cmpKhamBenhChinhDonThuocChiDinh.setVisitContext(0, 0, 0);
        }
        cmpKhamBenhChinhDonThuocThe.setPatientContext(null);
        cmpKhamBenhChinhDonThuocThe.setVisitContext(0, 0);
        if (cmpKhamBenhChinhDichVuChiDinh != null) {
            cmpKhamBenhChinhDichVuChiDinh.setPatientContext(null);
            cmpKhamBenhChinhDichVuChiDinh.setVisitContext(0, 0, 0);
        }
        cmpKhamBenhChinhXetNghiemChiDinhThe.setPatientContext(null);
        cmpKhamBenhChinhXetNghiemChiDinhThe.loadKhamBenhXetNghiemTheoLuotKham(0);
        cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe.setPatientContext(null);
        cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe.loadKhamBenhChanDoanHinhAnhTheoLuotKham(0);
        cmpKhamBenhChinhTheTuVan.clear();
        cmpKhamBenhChinhXuTriDieuTri.setVisitContext(0, 0);
        cmpKhamBenhChinhLamSangKhamThe.setVisitContext(0, 0);
        cmpKhamBenhChinhVatTuThe.setPatient(null);
        cmpKhamBenhChinhVatTuThe.setVisitContext(0, 0);
        if (cmpKhamBenhChinhVatTuChiDinh != null) {
            cmpKhamBenhChinhVatTuChiDinh.setPatient(null);
            cmpKhamBenhChinhVatTuChiDinh.setVisitContext(0, 0, 0);
        }
        theBoCucThanhVien.show(pnlKhamBenhChinhThe, "EXAM_MAIN");
    }

    // Chọn bệnh nhân
    private void selectKhamBenhBenhNhan(AdminPatientItem p) {
        if (p == null) {
            deleteKhamBenhLuaChonBenhNhan();
            return;
        }
        lichSuLuotKhamTrinhTu.incrementAndGet();
        hienTaiHangDoiBenhNhan = p;
        setHistoryMode(false);
        bindDisplayedVisit(p);
        loadKhamBenhLichSuBenhNhan(p);
    }

    private void bindDisplayedVisit(AdminPatientItem p) {
        daHienThiBenhNhan = p;
        tabKhamBenhChinhLamSangThe.setVisible(true);
        cmpKhamBenhChinhTheBenhAnBanGhi.clear();

        boolean isBhyt = p.loaiYeuCauThanhVien != null && (p.loaiYeuCauThanhVien.contains("BHYT") || p.loaiYeuCauThanhVien.contains("hiểm"));
        lblKhamBenhChinhThongTinDong1.setText(p.tenThanhVien + " | " + p.maThanhVien + " | " + p.namSinhThanhVien + " (" + p.bangThongBaoTuoi + ") | " + p.gioiTinhThanhVien);
        lblKhamBenhChinhThongTinDong2.setText("VP: " + p.maHoaDonThanhVien + " | " + p.loaiYeuCauThanhVien);
        lblKhamBenhChinhThongTinDong3.setText(p.bangThongBaoDiaChi + " | " + p.soDienThoaiThanhVien);
        String tyLeHtml = p.tyLeBhytThanhVien > 0 ? "<br><font color='#0044CC'><b>" + p.tyLeBhytThanhVien + "%</b></font>" : "";
        lblKhamBenhChinhThongTinReqNhan.setText(isBhyt
                ? "<html><center><font color='#800000'><b>BHYT</b></font>" + tyLeHtml + "</center></html>"
                : "<html><center><font color='#800000'><b>" + p.loaiYeuCauThanhVien + "</b></font></center></html>");

        if (cmpKhamBenhChinhBenhNhanThe != null) {
            cmpKhamBenhChinhBenhNhanThe.bindPatient(p);
        }
        if (cmpKhamBenhChinhXuTriDieuTri != null) {
            cmpKhamBenhChinhXuTriDieuTri.setPatientInfo(
                    p.maThanhVien, p.tenThanhVien, p.bieuMauTuoi, p.gioiTinhThanhVien, p.diaChiThanhVien,
                    p.bacSiThanhVien != null ? p.bacSiThanhVien : "Chưa phân công",
                    p.chanDoanThanhVien != null ? p.chanDoanThanhVien : "");
        }

        int maLuotKham = Math.max(p.maLuotKhamThanhVien, 0);

        var nguCanh = KhamBenhPhienNguCanh.current();
        int maBacSi = doctorId(nguCanh);
        int maCoSo = nguCanh != null ? nguCanh.idCoSo() : 0;
        if (cmpKhamBenhChinhDonThuocChiDinh != null) {
            cmpKhamBenhChinhDonThuocChiDinh.setVisitContext(maLuotKham, maBacSi, maCoSo);
            cmpKhamBenhChinhDonThuocChiDinh.setPatientContext(p);
        }
        // Các thẻ có bộ đếm nhận cùng một kết quả cho mỗi cặp, kể cả khi chưa hiển thị.
        cmpKhamBenhChinhVatTuThe.setPatient(p);
        cmpKhamBenhChinhDonThuocThe.setPatientContext(p);
        cmpKhamBenhChinhDonThuocThe.setVisitContext(maLuotKham, maBacSi,
                cmpKhamBenhChinhVatTuThe.prepareSharedOrders(maLuotKham, maBacSi));
        if (cmpKhamBenhChinhDichVuChiDinh != null) {
            cmpKhamBenhChinhDichVuChiDinh.setVisitContext(maLuotKham, maBacSi, maCoSo,
                    cmpKhamBenhChinhDichVuChiDinh.isVisible());
            cmpKhamBenhChinhDichVuChiDinh.setPatientContext(p);
        }
        cmpKhamBenhChinhXetNghiemChiDinhThe.setPatientContext(p);
        cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe.setPatientContext(p);
        cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe.loadOrders(maLuotKham,
                cmpKhamBenhChinhXetNghiemChiDinhThe.prepareSharedOrders(maLuotKham));
        cmpKhamBenhChinhXuTriDieuTri.setVisitContext(maLuotKham, maBacSi,
                cmpKhamBenhChinhLamSangKhamThe.prepareVisit(maLuotKham, maBacSi));
        if (cmpKhamBenhChinhVatTuChiDinh != null) {
            cmpKhamBenhChinhVatTuChiDinh.setVisitContext(maLuotKham, maBacSi, maCoSo);
            cmpKhamBenhChinhVatTuChiDinh.setPatient(p);
        }
        cmpKhamBenhChinhTheTuVan.clear();
        loadKhamBenhCongKhamLuotDangChon();
        loadKhamBenhBenhAnDienTuLuotDangChon();
        cmpKhamBenhChinhBenhNhanThe.selectHistoryVisit(maLuotKham);
    }

    private void openKhamBenhLuotKhamTrongLichSu(int visitId) {
        AdminPatientItem benhNhan = hienTaiHangDoiBenhNhan;
        var nguoiThucHien = KhamBenhPhienNguCanh.current();
        if (benhNhan == null || nguoiThucHien == null || visitId <= 0) return;
        if (visitId == benhNhan.maLuotKhamThanhVien) { returnToCurrentVisit(); return; }
        long yeuCau = lichSuLuotKhamTrinhTu.incrementAndGet();
        setHistoryMode(true);
        daHienThiBenhNhan = null;
        // Giữ nguyên vùng tab trong lúc tải lượt cũ để tránh nhấp nháy toàn bộ màn hình.
        // Khi tải xong, bindDisplayedVisit sẽ cập nhật đồng bộ ngữ cảnh lượt khám cho từng tab.
        tabKhamBenhChinhLamSangThe.setVisible(true);
        lblKhamBenhChinhTrangThaiLichSuKhungHienThi.setText("Đang tải lượt khám #" + visitId + "…");
        new SwingWorker<java.util.Optional<KhamBenhHangDoiMatHang>, Void>() {
            @Override protected java.util.Optional<KhamBenhHangDoiMatHang> doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue())).getLuotKhamLichSu(benhNhan.maBenhNhanThanhVien2, visitId, nguoiThucHien);
            }
            @Override protected void done() {
                if (yeuCau != lichSuLuotKhamTrinhTu.get() || hienTaiHangDoiBenhNhan != benhNhan
                        || !nguoiThucHien.equals(KhamBenhPhienNguCanh.current())) return;
                try {
                    var tho = get().filter(row -> row.idBenhNhan() == benhNhan.maBenhNhanThanhVien2 && row.idLuotKham() == visitId);
                    if (tho.isEmpty()) {
                        returnToCurrentVisit();
                        lblKhamBenhChinhTrangThaiLichSuKhungHienThi.setText("Không tải được lượt cũ trong phạm vi được cấp quyền. Đã quay lại lượt hiện tại.");
                        return;
                    }
                    var phanTu = mapQueueItems(List.of(tho.orElseThrow())).get(0);
                    bindDisplayedVisit(phanTu);
                    lblKhamBenhChinhTrangThaiLichSuKhungHienThi.setText("Đang xem lượt cũ #" + phanTu.maLuotKhamThanhVien + " · " + phanTu.ngayNhapVien + " · Chỉ xem");
                } catch (Exception ex) {
                    returnToCurrentVisit();
                    lblKhamBenhChinhTrangThaiLichSuKhungHienThi.setText("Không tải được lượt cũ. Đã quay lại lượt hiện tại.");
                }
            }
        }.execute();
    }

    private void returnToCurrentVisit() {
        lichSuLuotKhamTrinhTu.incrementAndGet();
        if (hienTaiHangDoiBenhNhan == null) return;
        setHistoryMode(false);
        bindDisplayedVisit(hienTaiHangDoiBenhNhan);
    }

    private void setHistoryMode(boolean value) {
        lichSuCheDo = value;
        lblKhamBenhChinhTrangThaiLichSuKhungHienThi.setText(value ? "Đang xem lượt cũ" : " ");
        btnKhamBenhChinhQuayLaiLuotHienTai.setVisible(value);
        for (JComponent cmpKhamBenhChinhHanhDong : lichSuGhiCacHanhDong) cmpKhamBenhChinhHanhDong.setEnabled(!value);
        if (cmpKhamBenhChinhLamSangKhamThe != null) cmpKhamBenhChinhLamSangKhamThe.setHistoryReadOnly(value);
        if (cmpKhamBenhChinhXuTriDieuTri != null) cmpKhamBenhChinhXuTriDieuTri.setHistoryReadOnly(value);
        if (cmpKhamBenhChinhDonThuocThe != null) cmpKhamBenhChinhDonThuocThe.setHistoryReadOnly(value);
        if (cmpKhamBenhChinhVatTuThe != null) cmpKhamBenhChinhVatTuThe.setHistoryReadOnly(value);
        if (cmpKhamBenhChinhXetNghiemChiDinhThe != null) cmpKhamBenhChinhXetNghiemChiDinhThe.setHistoryReadOnly(value);
        if (cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe != null) cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe.setHistoryReadOnly(value);
        if (cmpKhamBenhChinhTheBenhAnBanGhi != null) cmpKhamBenhChinhTheBenhAnBanGhi.setHistoryReadOnly(value);
    }

    // Tải bệnh nhân lịch sử
    private void loadKhamBenhLichSuBenhNhan(AdminPatientItem p) {
        if (cmpKhamBenhChinhBenhNhanThe == null || p == null) return;
        final long trinhTu = lichSuTaiTrinhTu.incrementAndGet();
        if (cacDichVuThanhVien == null || p.maBenhNhanThanhVien2 <= 0) {
            cmpKhamBenhChinhBenhNhanThe.setVisitHistory(p, List.of());
            return;
        }
        // Hiển thị nhanh trạng thái hiện tại, đồng thời tải toàn bộ lịch sử lượt khám trên luồng nền
        cmpKhamBenhChinhBenhNhanThe.setVisitHistory(p, List.of());
        new SwingWorker<List<KhamBenhLichSuMatHang>, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<KhamBenhLichSuMatHang> doInBackground() {
                try {
                    return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue())).getLichSuLuotKhamBenhNhan(p.maBenhNhanThanhVien2);
                } catch (Exception ex) {
                    return List.of();
                }
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (trinhTu != lichSuTaiTrinhTu.get()) return;
                try {
                    List<KhamBenhLichSuMatHang> cacDong = get();
                    if (cacDong != null && !cacDong.isEmpty()) {
                        cmpKhamBenhChinhBenhNhanThe.setVisitHistory(p, cacDong);
                        if (daHienThiBenhNhan != null) cmpKhamBenhChinhBenhNhanThe.selectHistoryVisit(daHienThiBenhNhan.maLuotKhamThanhVien);
                    }
                } catch (Exception ignored) {
                }
            }
        }.execute();
    }

    // Chọn bệnh nhân theo vị trí
    public void selectKhamBenhBenhNhanTheoViTri(int index) {
        if (cmpKhamBenhChinhHangDoiBen != null) {
            cmpKhamBenhChinhHangDoiBen.selectKhamBenhHangDoiTheoViTri(index);
        }
    }

    // Chọn bệnh nhân theo tên
    public void selectKhamBenhBenhNhanTheoTen(String name) {
        if (name == null || cmpKhamBenhChinhHangDoiBen == null) return;
        List<AdminPatientItem> cacPhanTu = cmpKhamBenhChinhHangDoiBen.getPatientList();
        for (int i = 0; i < cacPhanTu.size(); i++) {
            if (name.equalsIgnoreCase(cacPhanTu.get(i).tenThanhVien)) {
                selectKhamBenhBenhNhanTheoViTri(i);
                return;
            }
        }
    }

    // Hiển thị hàng chờ khám ngữ cảnh menu
    public void openKhamBenhTrinhDonHangDoi(Component comp, int x, int y) {
        AdminPatientItem benhNhan = cmpKhamBenhChinhHangDoiBen != null ? cmpKhamBenhChinhHangDoiBen.getSelectedPatient() : null;
        openKhamBenhTrinhDonBenhNhan(comp, x, y, -1, benhNhan);
    }

    private void openKhamBenhTrinhDonBenhNhan(Component comp, int x, int y, int row, AdminPatientItem patient) {
        if (patient == null || !comp.isShowing()) return;
        String ten = patient != null ? patient.tenThanhVien : "Bệnh nhân";
        String ma = patient != null ? patient.maThanhVien : "";
        boolean isExamined = patient != null && !patient.coDauChamCam;

        BenhNhanHangDoiNguCanhMenu cmpKhamBenhChinhTrinhDon = new BenhNhanHangDoiNguCanhMenu(ten, ma, isExamined, action -> {
            xuLyKhamBenhTacVuHangDoiBenhNhan(action, patient);
        });
        cmpKhamBenhChinhTrinhDon.show(comp, x, y);
    }

    // Xử lý bệnh nhân hàng chờ khám thao tác
    private void xuLyKhamBenhTacVuHangDoiBenhNhan(String action, AdminPatientItem patient) {
        String ten = patient != null ? patient.tenThanhVien : "Bệnh nhân";
        String ma = patient != null ? patient.maThanhVien : "";

        if ("Bệnh Án".equalsIgnoreCase(action)) {
            selectTabKhamBenhBenhAnDienTu();
        } else if ("Mở Lại Bệnh Án".equalsIgnoreCase(action)) {
            Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
            MoLaiBenhAnHopThoai dlg = new MoLaiBenhAnHopThoai(chuSoHuu, patient, req -> {
                if ("Mở lại bệnh án, huỷ xử trí".equals(req.loaiMoLai)
                        || "Mở lại bệnh án do yêu cầu".equals(req.loaiMoLai)
                        || "Mở tạm để sửa chữa hồ sơ (có cho xử trí lại)".equals(req.loaiMoLai)) {
                    selectTabKhamBenhXuTri();
                    refreshData(cmpKhamBenhChinhXuTriDieuTri);
                } else {
                    selectTabKhamBenhBenhAnDienTu();
                    refreshData(cmpKhamBenhChinhTheBenhAnBanGhi);
                }
            });
            dlg.setVisible(true);
        } else if ("Lịch Sử Khám Bệnh".equalsIgnoreCase(action)) {
            openKhamBenhLichSuTaiKham(patient);
        } else if ("Chuyển Bệnh Nhân Sang Phòng Khác".equalsIgnoreCase(action)) {
            if (patient == null || patient.maLuotKhamThanhVien <= 0 || cacDichVuThanhVien == null || cacDichVuThanhVien.transferVisit() == null) {
                JOptionPane.showMessageDialog(this, "Chưa chọn lượt khám hợp lệ để chuyển phòng.",
                        "Chuyển Phòng Khám", JOptionPane.WARNING_MESSAGE);
                return;
            }
            var auth = KhamBenhPhienNguCanh.current();
            if (auth == null || !auth.isValid()) {
                JOptionPane.showMessageDialog(this, "Phiên làm việc không hợp lệ.",
                        "Chuyển Phòng Khám", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (XacNhanChuyenPhongKhamHopThoai.showConfirm(this)) {
                List<PhongKham> hoatDongCacPhong;
                try {
                    hoatDongCacPhong = vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue())).getDanhSachPhongKhamDangHoatDong(auth.idCoSo());
                } catch (RuntimeException ex) {
                    JOptionPane.showMessageDialog(this, "Không tải được danh sách phòng khám. Vui lòng thử lại.",
                            "Chuyển Phòng Khám", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                if (hoatDongCacPhong.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Không có phòng khám đang hoạt động trong cơ sở hiện tại.",
                            "Chuyển Phòng Khám", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                var daChonPhong = ChonPhongKhamChuyenDenHopThoai.selectRoom(this, hoatDongCacPhong);
                if (daChonPhong != null) {
                    Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
                    new SwingWorker<String, Void>() {
                        @Override protected String doInBackground() {
                            var res = cacDichVuThanhVien.transferVisit().handle(new vn.clinicmanagement.application.examination.transfer.TransferLuotKhamCommand(
                                    patient.maLuotKhamThanhVien,
                                    daChonPhong.getId(),
                                    vn.clinicmanagement.domain.examination.TransferLyDoMa.CLINICAL_SPECIALTY_REFERRAL,
                                    "Chuyển phòng khám từ danh sách chờ",
                                    auth));
                            if (res != null && res.isSuccess()) return null;
                            return res == null ? "Không nhận được kết quả chuyển phòng."
                                    : res.getError().map(err -> err.thongDiep()).orElse("Không thể chuyển phòng khám.");
                        }
                        @Override protected void done() {
                            try {
                                String err = get();
                                if (err != null) {
                                    JOptionPane.showMessageDialog(KhamBenhManHinh.this, err,
                                            "Không thể chuyển phòng khám", JOptionPane.ERROR_MESSAGE);
                                    return;
                                }
                                refreshData(null);
                                new PhieuChuyenPhongKhamInHopThoai(chuSoHuu, ten, ma, daChonPhong.getTenPhong()).setVisible(true);
                            } catch (Exception ignored) {}
                        }
                    }.execute();
                }
            }
        } else if ("Chuyển Lượt Khám Sang Hôm Nay".equalsIgnoreCase(action)) {
            chuyenKhamBenhLuotKhamSangHomNay(patient);
        } else if ("Hủy tiếp đón".equalsIgnoreCase(action)) {
            cancelKhamBenhTiepNhan(patient);
        } else if ("Gọi Bệnh Nhân".equalsIgnoreCase(action)) {
            goiKhamBenhBenhNhan(patient);
        } else if ("Đặt Hẹn".equalsIgnoreCase(action)) {
            datKhamBenhLichHen(patient);
        } else if ("Sửa Thông Tin Bố, Mẹ, NND".equalsIgnoreCase(action)) {
            suaKhamBenhThongTinNguoiGiamHo(patient);
        } else if ("Thông Tin Ghi Chú".equalsIgnoreCase(action)) {
            recordKhamBenhGhiChuLuotKham(patient);
        } else if ("Lịch sử khám lại".equalsIgnoreCase(action)) {
            openKhamBenhLichSuTaiKham(patient);
        } else if ("In vòng tay người bệnh".equalsIgnoreCase(action)) {
            printKhamBenhVongTayHoacTheBenhNhan(patient, true);
        } else if ("In thẻ khám bệnh".equalsIgnoreCase(action)) {
            printKhamBenhVongTayHoacTheBenhNhan(patient, false);
        } else if (action != null && action.startsWith("Đổi đối tượng khám")) {
            doiKhamBenhDoiTuongLuotKham(patient);
        } else if (action != null && action.startsWith("Đồng bộ dữ liệu EMR")) {
            syncKhamBenhBenhAnDienTu(patient);
        } else {
            JOptionPane.showMessageDialog(this,
                    "Đang thực hiện chức năng: " + action + "\n▶ Bệnh nhân: " + ten + " (" + ma + ")",
                    "Thao Tác Bệnh Nhân", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private IKhamBenhThaoTacHangDoiRepository congHangDoiCacHanhDong;

    // Gán hàng chờ khám các thao tác cổng kết nối
    public void setQueueActionsPort(IKhamBenhThaoTacHangDoiRepository port) {
        this.congHangDoiCacHanhDong = port;
    }

    // Xác định hàng chờ khám các thao tác cổng kết nối
    private IKhamBenhThaoTacHangDoiRepository resolveQueueActionsPort() {
        if (congHangDoiCacHanhDong != null) return congHangDoiCacHanhDong;
        if (GraphicsEnvironment.isHeadless() || System.getProperty("surefire.test.class.path") != null) return null;
        return KhamBenhCompositionRoot.createQueueActions();
    }

    // Xử lý move lượt khám đến hôm nay
    private void chuyenKhamBenhLuotKhamSangHomNay(AdminPatientItem patient) {
        var cong = resolveQueueActionsPort();
        var auth = KhamBenhPhienNguCanh.current();
        if (patient == null || patient.maLuotKhamThanhVien <= 0 || cong == null || auth == null) {
            JOptionPane.showMessageDialog(this, "Chưa chọn lượt khám hợp lệ để chuyển ngày.",
                    "Chuyển Lượt Khám Sang Hôm Nay", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int xacNhan = JOptionPane.showConfirmDialog(
                this,
                "Chuyển lượt khám của bệnh nhân " + patient.tenThanhVien + " (" + patient.maThanhVien + ") sang ngày hôm nay\n"
                        + "và cấp lại số thứ tự mới cho phòng khám hiện tại?",
                "Chuyển Lượt Khám Sang Hôm Nay",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (xacNhan != JOptionPane.YES_OPTION) {
            return;
        }
        new SwingWorker<IKhamBenhThaoTacHangDoiRepository.CarryOverResult, Void>() {
            private String thongBaoLoiThanhVien;

            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected IKhamBenhThaoTacHangDoiRepository.CarryOverResult doInBackground() {
                try {
                    return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ThaoTacHangDoiKhamBenhHandler(cong)).moveLuotKhamVeHomNay(patient.maLuotKhamThanhVien, auth.idCoSo(), auth.idNhanVien());
                } catch (Exception ex) {
                    thongBaoLoiThanhVien = ex.getMessage();
                    return null;
                }
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    var ketQua = get();
                    if (thongBaoLoiThanhVien != null || ketQua == null) {
                        JOptionPane.showMessageDialog(KhamBenhManHinh.this,
                                thongBaoLoiThanhVien != null ? thongBaoLoiThanhVien : "Không thể chuyển lượt khám sang hôm nay.",
                                "Chuyển Lượt Khám Sang Hôm Nay", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    if (ketQua.daThucHienHomNay()) {
                        JOptionPane.showMessageDialog(KhamBenhManHinh.this,
                                "Lượt khám này đã ở trong danh sách ngày hôm nay (STT: " + ketQua.hienThiHangDoiMoi() + ").",
                                "Thông Báo", JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }
                    refreshData(null);
                    JOptionPane.showMessageDialog(KhamBenhManHinh.this,
                            "Đã chuyển lượt khám của " + patient.tenThanhVien + " (" + patient.maThanhVien + ") sang ngày "
                                    + ketQua.ngayKhamMoi().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                                    + ".\nSố thứ tự mới: " + ketQua.hienThiHangDoiMoi(),
                            "Chuyển Lượt Khám Thành Công", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    private void goiLuotKhamTiepTheo() {
        var auth=KhamBenhPhienNguCanh.current();
        var port=resolveQueueActionsPort();
        if (auth == null || port == null) return;
        int room=daChonMaPhong;
        if (room<=0) {
            JOptionPane.showMessageDialog(this,"Chọn một phòng khám ở cuối danh sách trước khi gọi tiếp.",
                    "Gọi lượt tiếp theo",JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        cmpKhamBenhChinhHangDoiBen.setCallingNext(true);
        new SwingWorker<List<IKhamBenhThaoTacHangDoiRepository.BacSiHangDoi>,Void>() {
            @Override protected List<IKhamBenhThaoTacHangDoiRepository.BacSiHangDoi> doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(
                        new ThaoTacHangDoiKhamBenhHandler(port)).getBacSiGoiKham(room);
            }
            @Override protected void done() {
                cmpKhamBenhChinhHangDoiBen.setCallingNext(false);
                if (!Objects.equals(auth,KhamBenhPhienNguCanh.current())) return;
                try {
                    var doctors=get();
                    if (doctors.isEmpty()) throw new IllegalStateException("Không có bác sĩ phù hợp trong phòng đã chọn.");
                    var doctor=doctors.size()==1 ? doctors.get(0) :
                            (IKhamBenhThaoTacHangDoiRepository.BacSiHangDoi) JOptionPane.showInputDialog(
                                    KhamBenhManHinh.this,"Chọn bác sĩ gọi khám", "Gọi lượt tiếp theo",
                                    JOptionPane.QUESTION_MESSAGE,null,doctors.toArray(),doctors.get(0));
                    if (doctor != null) nhanLuotKhamTiepTheo(auth,port,room,doctor.id());
                } catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
                catch (Exception ex) { thongBaoLoiGoiTiep(ex); }
            }
        }.execute();
    }
    private void nhanLuotKhamTiepTheo(PhanQuyenNguCanh auth,IKhamBenhThaoTacHangDoiRepository port,int room,int doctor) {
        cmpKhamBenhChinhHangDoiBen.setCallingNext(true);
        new SwingWorker<java.util.Optional<IKhamBenhThaoTacHangDoiRepository.LuotDuocGoi>,Void>() {
            @Override protected java.util.Optional<IKhamBenhThaoTacHangDoiRepository.LuotDuocGoi> doInBackground() {
                if (!Objects.equals(auth,KhamBenhPhienNguCanh.current())) throw new SecurityException("Phiên làm việc đã thay đổi.");
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(
                        new ThaoTacHangDoiKhamBenhHandler(port)).callLuotTiepTheo(room,doctor);
            }
            @Override protected void done() {
                cmpKhamBenhChinhHangDoiBen.setCallingNext(false);
                if (!Objects.equals(auth,KhamBenhPhienNguCanh.current())) return;
                try {
                    var result=get();
                    if (result.isEmpty()) {
                        JOptionPane.showMessageDialog(KhamBenhManHinh.this,"Chưa có bệnh nhân đủ điều kiện gọi. Lịch hẹn đến sớm sẽ chờ đến giờ hẹn.",
                                "Gọi lượt tiếp theo",JOptionPane.INFORMATION_MESSAGE);
                        refreshData(null);
                        return;
                    }
                    var called=result.orElseThrow();
                    cmpKhamBenhChinhHangDoiBen.datKhamBenhHangDoiKhoangNgay(java.time.LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh")),
                            java.time.LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh")));
                    daYeuCauLuotKham=new MoLuotKham(called.idLuotKham(),MucLuotKham.KHAM_LAM_SANG);
                    refreshData(null);
                    JOptionPane.showMessageDialog(KhamBenhManHinh.this,"Đã gọi STT " + called.soThuTu() + " — " + called.tenBenhNhan()
                            + "\n" + called.lyDoUuTien(),"Gọi lượt tiếp theo",JOptionPane.INFORMATION_MESSAGE);
                } catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
                catch (Exception ex) { thongBaoLoiGoiTiep(ex); }
            }
        }.execute();
    }
    private void thongBaoLoiGoiTiep(Exception ex) {
        Throwable cause=ex instanceof java.util.concurrent.ExecutionException ? ex.getCause() : ex;
        JOptionPane.showMessageDialog(this,cause.getMessage()==null ? "Không gọi được bệnh nhân. Vui lòng tải lại." : cause.getMessage(),
                "Gọi lượt tiếp theo",JOptionPane.WARNING_MESSAGE);
    }

    // Xử lý call bệnh nhân
    private void goiKhamBenhBenhNhan(AdminPatientItem patient) {
        var cong = resolveQueueActionsPort();
        var auth = KhamBenhPhienNguCanh.current();
        if (patient == null || patient.maLuotKhamThanhVien <= 0 || cong == null || auth == null) return;
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                try { vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ThaoTacHangDoiKhamBenhHandler(cong)).callBenhNhanVaoPhong(patient.maLuotKhamThanhVien, auth.idCoSo(), auth.idNhanVien()); return null; }
                catch (Exception ex) { return ex.getMessage(); }
            }
            @Override protected void done() {
                try {
                    String err = get();
                    if (err != null) JOptionPane.showMessageDialog(KhamBenhManHinh.this, err, "Gọi Bệnh Nhân", JOptionPane.ERROR_MESSAGE);
                    else {
                        refreshData(null);
                        JOptionPane.showMessageDialog(KhamBenhManHinh.this,
                                "Đã gọi bệnh nhân " + patient.tenThanhVien + " (" + patient.maThanhVien + ") vào phòng khám.",
                                "Gọi Bệnh Nhân", JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Xử lý book lịch hẹn
    private void datKhamBenhLichHen(AdminPatientItem patient) {
        var cong = resolveQueueActionsPort();
        var auth = KhamBenhPhienNguCanh.current();
        if (patient == null || patient.maBenhNhanThanhVien2 <= 0 || cong == null || auth == null || GraphicsEnvironment.isHeadless()) return;
        JTextField txtKhamBenhChinhNgay = new JTextField(java.time.LocalDate.now().plusDays(7).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")), 12);
        JTextField txtKhamBenhChinhLyDo = new JTextField("Tái khám", 20);
        JPanel pnlKhamBenhChinhKhung = new JPanel(new GridLayout(0, 2, 8, 6));
        pnlKhamBenhChinhKhung.add(new JLabel("Bệnh nhân:")); pnlKhamBenhChinhKhung.add(new JLabel(patient.tenThanhVien + " (" + patient.maThanhVien + ")"));
        pnlKhamBenhChinhKhung.add(new JLabel("Ngày hẹn (dd/MM/yyyy):")); pnlKhamBenhChinhKhung.add(txtKhamBenhChinhNgay);
        pnlKhamBenhChinhKhung.add(new JLabel("Lý do hẹn:")); pnlKhamBenhChinhKhung.add(txtKhamBenhChinhLyDo);
        if (JOptionPane.showConfirmDialog(this, pnlKhamBenhChinhKhung, "Đặt Hẹn Tái Khám", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        java.time.LocalDateTime thoiGianLichHen;
        try {
            thoiGianLichHen = LocalDate.parse(txtKhamBenhChinhNgay.getText().trim(), DateTimeFormatter.ofPattern("dd/MM/uuuu")
                    .withResolverStyle(java.time.format.ResolverStyle.STRICT)).atTime(8, 0);
        } catch (java.time.format.DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Ngày hẹn phải là ngày hợp lệ theo dạng dd/MM/yyyy.",
                    "Kiểm tra ngày", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String lyDo = txtKhamBenhChinhLyDo.getText().trim();
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                try { vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ThaoTacHangDoiKhamBenhHandler(cong)).bookLichTaiKham(patient.maLuotKhamThanhVien, patient.maBenhNhanThanhVien2, auth.idNhanVien(), auth.idCoSo(), thoiGianLichHen, lyDo); return null; }
                catch (Exception ex) { return ex.getMessage(); }
            }
            @Override protected void done() {
                try {
                    String err = get();
                    if (err != null) JOptionPane.showMessageDialog(KhamBenhManHinh.this, err, "Lỗi đặt hẹn", JOptionPane.ERROR_MESSAGE);
                    else JOptionPane.showMessageDialog(KhamBenhManHinh.this, "Đã lưu lịch hẹn tái khám vào CSDL.", "Đặt Hẹn", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Xử lý sửa guardian thông tin
    private void suaKhamBenhThongTinNguoiGiamHo(AdminPatientItem patient) {
        var cong = resolveQueueActionsPort();
        var auth = KhamBenhPhienNguCanh.current();
        if (patient == null || patient.maBenhNhanThanhVien2 <= 0 || cong == null || auth == null || GraphicsEnvironment.isHeadless()) return;
        new SwingWorker<IKhamBenhThaoTacHangDoiRepository.GuardianInfo, Void>() {
            @Override protected IKhamBenhThaoTacHangDoiRepository.GuardianInfo doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ThaoTacHangDoiKhamBenhHandler(cong)).getThongTinNguoiGiamHo(patient.maBenhNhanThanhVien2);
            }
            @Override protected void done() {
                try {
                    var hienTai = get();
                    JTextField txtKhamBenhChinhTen = new JTextField(hienTai.tenNguoiLienHe(), 20);
                    JTextField txtKhamBenhChinhSoDienThoai = new JTextField(hienTai.soDienThoaiLienHe(), 15);
                    JPanel pnlKhamBenhChinhKhung2 = new JPanel(new GridLayout(0, 2, 8, 6));
                    pnlKhamBenhChinhKhung2.add(new JLabel("Họ tên Bố/Mẹ/NND:")); pnlKhamBenhChinhKhung2.add(txtKhamBenhChinhTen);
                    pnlKhamBenhChinhKhung2.add(new JLabel("SĐT liên hệ:")); pnlKhamBenhChinhKhung2.add(txtKhamBenhChinhSoDienThoai);
                    if (JOptionPane.showConfirmDialog(KhamBenhManHinh.this, pnlKhamBenhChinhKhung2, "Sửa Thông Tin Bố, Mẹ, NND", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                        var keTiep = new IKhamBenhThaoTacHangDoiRepository.GuardianInfo(txtKhamBenhChinhTen.getText().trim(), txtKhamBenhChinhSoDienThoai.getText().trim());
                        vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ThaoTacHangDoiKhamBenhHandler(cong)).updateThongTinNguoiGiamHo(patient.maBenhNhanThanhVien2, keTiep, auth.idNhanVien());
                        JOptionPane.showMessageDialog(KhamBenhManHinh.this, "Đã cập nhật thông tin người thân.", "Thành công", JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(KhamBenhManHinh.this, "Lỗi: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Xử lý lượt khám ghi chú
    private void recordKhamBenhGhiChuLuotKham(AdminPatientItem patient) {
        var cong = resolveQueueActionsPort();
        var auth = KhamBenhPhienNguCanh.current();
        if (patient == null || patient.maLuotKhamThanhVien <= 0 || cong == null || auth == null || GraphicsEnvironment.isHeadless()) return;
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() { return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ThaoTacHangDoiKhamBenhHandler(cong)).getGhiChuLuotKham(patient.maLuotKhamThanhVien); }
            @Override protected void done() {
                try {
                    JTextArea txaKhamBenhChinhVung = new JTextArea(get(), 5, 32);
                    txaKhamBenhChinhVung.setLineWrap(true); txaKhamBenhChinhVung.setWrapStyleWord(true);
                    if (JOptionPane.showConfirmDialog(KhamBenhManHinh.this, new JScrollPane(txaKhamBenhChinhVung), "Thông Tin Ghi Chú - " + patient.tenThanhVien, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                        vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ThaoTacHangDoiKhamBenhHandler(cong)).updateGhiChuLuotKham(patient.maLuotKhamThanhVien, txaKhamBenhChinhVung.getText().trim(), auth.idNhanVien());
                        JOptionPane.showMessageDialog(KhamBenhManHinh.this, "Đã lưu ghi chú lượt khám.", "Thành công", JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(KhamBenhManHinh.this, "Lỗi: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Xử lý tái khám lịch sử
    private void openKhamBenhLichSuTaiKham(AdminPatientItem patient) {
        var cong = resolveQueueActionsPort();
        var auth = KhamBenhPhienNguCanh.current();
        if (patient == null || patient.maBenhNhanThanhVien2 <= 0 || cong == null || auth == null || GraphicsEnvironment.isHeadless()) return;
        new SwingWorker<List<IKhamBenhThaoTacHangDoiRepository.ReexamHistoryRow>, Void>() {
            @Override protected List<IKhamBenhThaoTacHangDoiRepository.ReexamHistoryRow> doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ThaoTacHangDoiKhamBenhHandler(cong)).getLichSuTaiKham(patient.maBenhNhanThanhVien2, auth.idCoSo());
            }
            @Override protected void done() {
                try {
                    var danhSach = get();
                    var tm = new javax.swing.table.DefaultTableModel(new String[]{"Mã LK", "Ngày khám", "Phòng khám", "Chẩn đoán", "Trạng thái"}, 0);
                    var fmt = java.time.format.DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
                    for (var r : danhSach) {
                        tm.addRow(new Object[]{r.maLuotKham(), r.thoiDiemKham() != null ? r.thoiDiemKham().format(fmt) : "", r.tenPhong(), r.chanDoan(), r.trangThai()});
                    }
                    JTable tblKhamBenhChinhDanhSach = new JTable(tm); tblKhamBenhChinhDanhSach.setRowHeight(24);
                    JScrollPane scrKhamBenhChinhVungCuon = new JScrollPane(tblKhamBenhChinhDanhSach); scrKhamBenhChinhVungCuon.setPreferredSize(new Dimension(700, 300));
                    JOptionPane.showMessageDialog(KhamBenhManHinh.this, scrKhamBenhChinhVungCuon, "Lịch sử khám lại - " + patient.tenThanhVien, JOptionPane.PLAIN_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(KhamBenhManHinh.this, "Lỗi: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Xử lý in bệnh nhân band hoặc thẻ
    private void printKhamBenhVongTayHoacTheBenhNhan(AdminPatientItem patient, boolean wristband) {
        var cong = resolveQueueActionsPort();
        var auth = KhamBenhPhienNguCanh.current();
        if (patient == null || patient.maLuotKhamThanhVien <= 0 || cong == null || auth == null || GraphicsEnvironment.isHeadless()) return;
        new SwingWorker<IKhamBenhThaoTacHangDoiRepository.PatientCardData, Void>() {
            @Override protected IKhamBenhThaoTacHangDoiRepository.PatientCardData doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ThaoTacHangDoiKhamBenhHandler(cong)).getThongTinTheBenhNhan(patient.maLuotKhamThanhVien, auth.idCoSo());
            }
            @Override protected void done() {
                try {
                    var d = get();
                    if (d == null) return;
                    String tieuDe = wristband ? "IN VÒNG TAY NGƯỜI BỆNH" : "IN THẺ KHÁM BỆNH";
                    JTextArea txaKhamBenhChinhXemTruoc = new JTextArea(String.format(
                            "%s%n----------------------------------------%nMã BN: %s   |   Mã LK: %s%nHọ tên: %s (%s)%nNgày sinh: %s%nKhoa/Phòng: %s > %s%nĐối tượng: %s %s%nĐịa chỉ: %s",
                            tieuDe, d.maBenhNhan(), d.maLuotKham(), d.tenBenhNhan(), d.gioiTinh(),
                            d.ngaySinh() != null ? d.ngaySinh().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "",
                            d.tenKhoa(), d.tenPhong(), d.loaiDoiTuong(),
                            d.soTheBHYT().isBlank() ? "" : "(" + d.soTheBHYT() + ")", d.diaChi()));
                    txaKhamBenhChinhXemTruoc.setEditable(false); txaKhamBenhChinhXemTruoc.setFont(new Font("Monospaced", Font.PLAIN, 13));
                    int res = JOptionPane.showOptionDialog(KhamBenhManHinh.this, new JScrollPane(txaKhamBenhChinhXemTruoc), tieuDe,
                            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE, null, new String[]{"In ngay", "Đóng"}, "In ngay");
                    if (res == 0) txaKhamBenhChinhXemTruoc.print();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(KhamBenhManHinh.this, "Lỗi in: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Xử lý change lượt khám subject
    private void doiKhamBenhDoiTuongLuotKham(AdminPatientItem patient) {
        var cong = resolveQueueActionsPort();
        var auth = KhamBenhPhienNguCanh.current();
        if (patient == null || patient.maLuotKhamThanhVien <= 0 || cong == null || auth == null || GraphicsEnvironment.isHeadless()) return;
        String[] tuyChon = {"BHYT", "THU_PHI", "YEU_CAU"};
        String daChon = (String) JOptionPane.showInputDialog(this, "Chọn đối tượng khám mới cho " + patient.tenThanhVien + ":",
                "Đổi Đối Tượng Khám", JOptionPane.QUESTION_MESSAGE, null, tuyChon, "BHYT");
        if (daChon == null || daChon.isBlank()) return;
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                try { vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ThaoTacHangDoiKhamBenhHandler(cong)).changeDoiTuongLuotKham(patient.maLuotKhamThanhVien, daChon, auth.idNhanVien()); return null; }
                catch (Exception ex) { return ex.getMessage(); }
            }
            @Override protected void done() {
                try {
                    String err = get();
                    if (err != null) JOptionPane.showMessageDialog(KhamBenhManHinh.this, err, "Lỗi", JOptionPane.ERROR_MESSAGE);
                    else {
                        refreshData(null);
                        JOptionPane.showMessageDialog(KhamBenhManHinh.this, "Đã đổi đối tượng khám sang " + daChon + ".", "Thành công", JOptionPane.INFORMATION_MESSAGE);
                    }
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // Xử lý sync bệnh án điện tử
    private void syncKhamBenhBenhAnDienTu(AdminPatientItem patient) {
        var cong = resolveQueueActionsPort();
        var auth = KhamBenhPhienNguCanh.current();
        if (patient == null || patient.maLuotKhamThanhVien <= 0 || cong == null || auth == null || GraphicsEnvironment.isHeadless()) return;
        new SwingWorker<IKhamBenhThaoTacHangDoiRepository.EmrSyncSummary, Void>() {
            @Override protected IKhamBenhThaoTacHangDoiRepository.EmrSyncSummary doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new ThaoTacHangDoiKhamBenhHandler(cong)).syncTomTatBenhAn(patient.maLuotKhamThanhVien, auth.idCoSo(), auth.idNhanVien());
            }
            @Override protected void done() {
                try {
                    var s = get();
                    JOptionPane.showMessageDialog(KhamBenhManHinh.this,
                            String.format("Đồng bộ EMR thành công cho lượt khám #%d:%n- Sinh hiệu: %d%n- Chẩn đoán: %d%n- Chỉ định CLS: %d%n- Đơn thuốc: %d",
                                    s.idLuotKham(), s.soChiSoSinhHieu(), s.soChanDoan(), s.soChiDinhDichVu(), s.soDonThuoc()),
                            "Đồng Bộ EMR", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(KhamBenhManHinh.this, "Lỗi đồng bộ EMR: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Xử lý hủy đón tiếp
    private void cancelKhamBenhTiepNhan(AdminPatientItem patient) {
        if (patient == null || patient.maLuotKhamThanhVien <= 0 || cacDichVuThanhVien == null || cacDichVuThanhVien.cancelVisit() == null) {
            JOptionPane.showMessageDialog(this, "Chưa chọn lượt khám hợp lệ để hủy tiếp đón.",
                    "Hủy Tiếp Đón", JOptionPane.WARNING_MESSAGE);
            return;
        }
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null || !auth.isValid()) {
            JOptionPane.showMessageDialog(this, "Phiên làm việc không hợp lệ.",
                    "Hủy Tiếp Đón", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (GraphicsEnvironment.isHeadless()) return;
        String lyDo = JOptionPane.showInputDialog(this,
                "Nhập lý do hủy tiếp đón cho bệnh nhân " + patient.tenThanhVien + " (" + patient.maThanhVien + "):",
                "Hủy Tiếp Đón", JOptionPane.QUESTION_MESSAGE);
        if (lyDo == null || lyDo.isBlank()) {
            return;
        }
        int xacNhan = JOptionPane.showConfirmDialog(this,
                "Xác nhận hủy tiếp đón lượt khám của bệnh nhân " + patient.tenThanhVien + "?",
                "Xác Nhận Hủy Tiếp Đón", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (xacNhan != JOptionPane.YES_OPTION) {
            return;
        }
        new SwingWorker<String, Void>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected String doInBackground() {
                return executeCancelReception(patient.maLuotKhamThanhVien, lyDo.trim());
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                try {
                    String err = get();
                    if (err != null) {
                        JOptionPane.showMessageDialog(KhamBenhManHinh.this, err,
                                "Không thể hủy tiếp đón", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    refreshData(null);
                    JOptionPane.showMessageDialog(KhamBenhManHinh.this,
                            "Đã hủy tiếp đón thành công cho bệnh nhân: " + patient.tenThanhVien,
                            "Hủy Tiếp Đón", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(KhamBenhManHinh.this,
                            "Không thể hủy tiếp đón: " + ex.getMessage(),
                            "Lỗi", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Thực thi hủy đón tiếp
    String executeCancelReception(int visitId, String reason) {
        var auth = KhamBenhPhienNguCanh.current();
        if (cacDichVuThanhVien == null || cacDichVuThanhVien.cancelVisit() == null || auth == null || !auth.isValid()) {
            return "Phiên làm việc hoặc dịch vụ hủy tiếp đón không hợp lệ.";
        }
        String ws = vn.clinicmanagement.desktop.core.session.NguoiDungPhien.getInstance().getWorkstationId();
        var nguoiThucHien = new vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh(
                auth.idNhanVien(), auth.idVaiTro(), auth.maVaiTro(), auth.idCoSo(), auth.idKhoa(),
                ws != null && !ws.isBlank() ? ws : "DESKTOP", java.util.UUID.randomUUID());
        var res = cacDichVuThanhVien.cancelVisit().handle(
                new vn.clinicmanagement.application.examination.cancel.CancelLuotKhamCommand(
                        visitId, reason, auth, nguoiThucHien));
        if (res != null && res.isSuccess()) {
            return null;
        }
        return res == null ? "Không nhận được kết quả hủy tiếp đón."
                : res.getError().map(err -> err.thongDiep()).orElse("Không thể hủy tiếp đón.");
    }

    // Tạo thanh công cụ nút bấm
    private JButton createToolbarButton(String text, String iconType, boolean hasDropdownArrow) {
        JButton btnKhamBenhChinhThaoTac = new JButton();
        btnKhamBenhChinhThaoTac.setLayout(new BorderLayout(0, 1));
        btnKhamBenhChinhThaoTac.setContentAreaFilled(false);
        btnKhamBenhChinhThaoTac.setBorder(new EmptyBorder(3, 7, 3, 7));
        btnKhamBenhChinhThaoTac.setFocusPainted(false);
        btnKhamBenhChinhThaoTac.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JLabel lblKhamBenhChinhBieuTuong = new JLabel(new SubToolbarVectorIcon(iconType), SwingConstants.CENTER);
        JLabel lblKhamBenhChinhVanBan = new JLabel(hasDropdownArrow ? text + " ▾" : text, SwingConstants.CENTER);
        lblKhamBenhChinhVanBan.setFont(UngDungPhongChu.NHO);
        lblKhamBenhChinhVanBan.setForeground(new Color(35, 35, 35));

        btnKhamBenhChinhThaoTac.add(lblKhamBenhChinhBieuTuong, BorderLayout.CENTER);
        btnKhamBenhChinhThaoTac.add(lblKhamBenhChinhVanBan, BorderLayout.SOUTH);

        btnKhamBenhChinhThaoTac.addMouseListener(new MouseAdapter() {
            // Xử lý khi chuột đi vào vùng giao diện
            @Override
            public void mouseEntered(MouseEvent e) {
                btnKhamBenhChinhThaoTac.setBackground(new Color(228, 236, 248));
                btnKhamBenhChinhThaoTac.setOpaque(true);
            }

            // Xử lý khi chuột rời khỏi vùng giao diện
            @Override
            public void mouseExited(MouseEvent e) {
                btnKhamBenhChinhThaoTac.setOpaque(false);
            }
        });

        if (List.of("Dịch Vụ", "Thuốc/VT", "Thanh Toán", "Tiếp nhận điều trị").contains(text)) {
            lichSuGhiCacHanhDong.add(btnKhamBenhChinhThaoTac);
        }
        if ("Làm mới".equalsIgnoreCase(text)) {
            btnKhamBenhChinhThaoTac.addActionListener(e -> refreshData());
        } else if ("Tìm Kiếm".equalsIgnoreCase(text)) {
            btnKhamBenhChinhThaoTac.addActionListener(e -> findKhamBenhBenhNhanTrongHangDoi());
        } else if ("In".equalsIgnoreCase(text)) {
            KhamBenhInMenu cmpKhamBenhChinhIn = new KhamBenhInMenu(btnKhamBenhChinhThaoTac, this::xuLyKhamBenhTacVuIn);
            btnKhamBenhChinhThaoTac.addActionListener(e -> cmpKhamBenhChinhIn.show(btnKhamBenhChinhThaoTac, 0, btnKhamBenhChinhThaoTac.getHeight()));
        } else if ("Thuốc/VT".equalsIgnoreCase(text)) {
            ThuocVatTuBatLenMenu cmpKhamBenhChinhThuoc = new ThuocVatTuBatLenMenu(btnKhamBenhChinhThaoTac, this::xuLyKhamBenhTacVuThuoc);
            btnKhamBenhChinhThaoTac.addActionListener(e -> cmpKhamBenhChinhThuoc.show(btnKhamBenhChinhThaoTac, 0, btnKhamBenhChinhThaoTac.getHeight()));
        } else if ("Thanh Toán".equalsIgnoreCase(text)) {
            btnKhamBenhChinhThaoTac.setName("examination.payment");
            btnKhamBenhChinhThaoTac.addActionListener(e -> {
                if (!lichSuCheDo) vn.clinicmanagement.desktop.modules.billing.khambenh.ThanhToanVienPhiHopThoai.showForVisit(
                    this, daHienThiBenhNhan);
            });
        } else if ("Dịch Vụ".equalsIgnoreCase(text)) {
            btnKhamBenhChinhThaoTac.addActionListener(e -> openKhamBenhChiDinhDichVu(
                    tabKhamBenhChinhLamSangThe.getSelectedComponent() == cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe ? cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe : cmpKhamBenhChinhXetNghiemChiDinhThe));
        }
        return btnKhamBenhChinhThaoTac;
    }

    // Tìm kiếm bệnh nhân trong hàng chờ khám
    private void findKhamBenhBenhNhanTrongHangDoi() {
        if (cmpKhamBenhChinhHangDoiBen == null) return;
        String keyword = JOptionPane.showInputDialog(this, "Nhập tên hoặc mã bệnh nhân:");
        if (keyword == null || keyword.isBlank()) return;
        String truyVan = keyword.trim().toLowerCase(Locale.ROOT);
        List<AdminPatientItem> cacPhanTu = cmpKhamBenhChinhHangDoiBen.getPatientList();
        for (int i = 0; i < cacPhanTu.size(); i++) {
            AdminPatientItem phanTu = cacPhanTu.get(i);
            if (phanTu.tenThanhVien.toLowerCase(Locale.ROOT).contains(truyVan)
                    || phanTu.maThanhVien.toLowerCase(Locale.ROOT).contains(truyVan)) {
                selectKhamBenhBenhNhanTheoViTri(i);
                return;
            }
        }
        JOptionPane.showMessageDialog(this, "Không tìm thấy bệnh nhân trong danh sách hiện tại.");
    }

    // Xử lý in thao tác
    private void xuLyKhamBenhTacVuIn(String reportTitle) {
        if (GraphicsEnvironment.isHeadless()) return;
        if (reportTitle != null && reportTitle.contains("Đăng Ký Khám Bệnh, Chữa Bệnh")) {
            openKhamBenhBanInLuotDangChon(true);
        } else if (reportTitle != null && reportTitle.contains("Bệnh Án Khám Bệnh")) {
            openKhamBenhBanInLuotDangChon(false);
        } else if (reportTitle != null && reportTitle.contains("Phiếu Điều Trị")) {
            openKhamBenhPhieuXuTri();
        } else if ("Phiếu Khám Bệnh".equals(reportTitle)) {
            openKhamBenhPhieuKhamNhapVien();
        } else if ("Phiếu Hẹn Tái Khám".equals(reportTitle)) {
            cmpKhamBenhChinhXuTriDieuTri.openKhamBenhXuTriLichHenTaiKham();
        } else if (reportTitle != null && reportTitle.contains("Phiếu Tổng Hợp Kết Quả CLS")) {
            if (cmpKhamBenhChinhXetNghiemChiDinhThe != null) {
                cmpKhamBenhChinhXetNghiemChiDinhThe.openKhamBenhXetNghiemHopThoaiInKetQua();
            } else {
                JOptionPane.showMessageDialog(this, "Chưa có phiếu kết quả xét nghiệm để in.",
                        "In Phiếu Kết Quả Xét Nghiệm", JOptionPane.WARNING_MESSAGE);
            }
        } else if (reportTitle != null && reportTitle.contains("Phiếu Thanh Toán Viện Phí")) {
            openKhamBenhPhieuVienPhi();
        } else if (reportTitle != null && reportTitle.contains("Phiếu Chỉ Định")) {
            if (cmpKhamBenhChinhXetNghiemChiDinhThe != null) {
                cmpKhamBenhChinhXetNghiemChiDinhThe.openKhamBenhXetNghiemHopThoaiInChiDinh();
            } else {
                new PhieuChiDinhCanLamSangInHopThoai(SwingUtilities.getWindowAncestor(this)).setVisible(true);
            }
        } else if (!GraphicsEnvironment.isHeadless()) {
            AdminPatientItem hienTaiP = currentOrFirstPatient();
            String pInfo = hienTaiP != null ? hienTaiP.tenThanhVien + " | " + hienTaiP.maThanhVien + " (" + hienTaiP.loaiYeuCauThanhVien + ")" : "Bệnh nhân hiện tại";
            String pDoc = hienTaiP != null && hienTaiP.bacSiThanhVien != null ? hienTaiP.bacSiThanhVien : "Chưa phân công";
            String pDept = hienTaiP != null && hienTaiP.khoaThanhVien != null ? hienTaiP.khoaThanhVien : "Khoa Khám Bệnh";
            JOptionPane.showMessageDialog(this,
                    "Hệ thống đang chuẩn bị xuất bản in:\n"
                            + "▶ " + reportTitle + "\n\n"
                            + "Bệnh nhân: " + pInfo + "\n"
                            + "Bác sĩ chỉ định: " + pDoc + "\n"
                            + "Khoa phòng: " + pDept,
                    "Xuất & In Phiếu Khám Bệnh JTuongTech", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // Tải y tế hồ sơ nếu đang chọn
    private void loadKhamBenhBenhAnDienTuLuotDangChon() {
        if (tabKhamBenhChinhLamSangThe.getSelectedComponent() == cmpKhamBenhChinhTheBenhAnBanGhi) {
            var benhNhan = daHienThiBenhNhan;
            cmpKhamBenhChinhTheBenhAnBanGhi.openVisit(benhNhan == null ? 0 : benhNhan.maLuotKhamThanhVien);
        } else {
            cmpKhamBenhChinhTheBenhAnBanGhi.clear();
        }
    }

    // Mở đang chọn lượt khám in
    private void openKhamBenhBanInLuotDangChon(boolean registration) {
        AdminPatientItem benhNhan = daHienThiBenhNhan;
        var auth = KhamBenhPhienNguCanh.current();
        if (benhNhan == null || benhNhan.maLuotKhamThanhVien <= 0 || auth == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn lượt khám trong phiên làm việc hợp lệ.");
            return;
        }
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        int maLuotKham = benhNhan.maLuotKhamThanhVien;
        java.util.function.BooleanSupplier vanHienTai = () -> isShowing()
                && auth.equals(KhamBenhPhienNguCanh.current())
                && daHienThiBenhNhan == benhNhan;
        if (!registration) {
            DocDuLieuNen.load(() -> BenhAnKhamBenhXemTruocKhung.loadFromDatabase(maLuotKham),
                    data -> {
                        if (!vanHienTai.getAsBoolean()) return;
                        if (data == null) {
                            JOptionPane.showMessageDialog(this,
                                    "Không tìm thấy dữ liệu bệnh án cho lượt khám hiện tại.",
                                    "Không thể mở phiếu in", JOptionPane.WARNING_MESSAGE);
                            return;
                        }
                        BenhAnKhamBenhInHopThoai hopThoai = new BenhAnKhamBenhInHopThoai(chuSoHuu, data);
                        hopThoai.setVisible(true);
                    }, error -> {
                        if (vanHienTai.getAsBoolean()) {
                            JOptionPane.showMessageDialog(this,
                                    "Không tải được dữ liệu bệnh án. Vui lòng thử lại.",
                                    "Không thể mở phiếu in", JOptionPane.WARNING_MESSAGE);
                        }
                    });
            return;
        }
        DocDuLieuNen.load(() -> dangKyPhieu.handle(new GetPhieuDangKyKhamQuery(maLuotKham, auth, printActor(auth))),
                result -> {
                    if (!vanHienTai.getAsBoolean()) return;
                    if (result.isFailure()) {
                        JOptionPane.showMessageDialog(this,
                                result.getError().map(error -> error.thongDiep()).orElse("Không tải được phiếu đăng ký khám."));
                        return;
                    }
                    PhieuDangKyKhamXemTruocKhung.openXemTruocPhieuDangKyKham(chuSoHuu, result.getValue().orElseThrow(), vanHienTai,
                            action -> dangKyPhieu.handle(new GetPhieuDangKyKhamQuery(
                                    maLuotKham, auth, printActor(auth), action)).isSuccess());
                }, error -> {
                    if (vanHienTai.getAsBoolean()) {
                        JOptionPane.showMessageDialog(this, "Không tải được dữ liệu in. Kiểm tra quyền và thử lại.",
                                "Không thể mở phiếu in", JOptionPane.WARNING_MESSAGE);
                    }
                });
    }

    // In actor
    private static KiemToanTacNhanNguCanh printActor(PhanQuyenNguCanh auth) {
        return new KiemToanTacNhanNguCanh(auth.idNhanVien(), auth.idVaiTro(), auth.maVaiTro(),
                auth.idCoSo(), auth.idKhoa(), "DESKTOP", java.util.UUID.randomUUID());
    }

    private INhaThuocBaoCaoRepository congBaoCaoThucPhamChucNang;

    // Gán tpcn báo cáo cổng kết nối
    public void setTpcnReportPort(INhaThuocBaoCaoRepository tpcnReportPort) {
        this.congBaoCaoThucPhamChucNang = tpcnReportPort;
    }

    // Tạo functional food khung
    public vn.clinicmanagement.desktop.modules.examination.components.dialogs.ChiDinhThucPhamChucNangBieuMau createFunctionalFoodPanel() {
        AdminPatientItem hienTaiP = currentOrFirstPatient();
        int maLuotKham = hienTaiP != null ? hienTaiP.maLuotKhamThanhVien : 0;
        var auth = KhamBenhPhienNguCanh.current();
        int docId = auth != null ? auth.idNhanVien() : 0;
        String tenBenhNhan = hienTaiP != null ? hienTaiP.tenThanhVien : "";
        String maBenhNhan = hienTaiP != null ? hienTaiP.maThanhVien : "";
        var cong = congBaoCaoThucPhamChucNang != null ? congBaoCaoThucPhamChucNang
                : (GraphicsEnvironment.isHeadless() || System.getProperty("surefire.test.class.path") != null
                ? null
                : new vn.clinicmanagement.infrastructure.persistence.kho.baocao.NhaThuocBaoCaoRepository(
                        new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider(
                                new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy())));
        return new vn.clinicmanagement.desktop.modules.examination.components.dialogs.ChiDinhThucPhamChucNangBieuMau(
                cacDichVuThanhVien, cong, maLuotKham, docId, tenBenhNhan, maBenhNhan);
    }

    // Xử lý thuốc thao tác
    private void xuLyKhamBenhTacVuThuoc(String actionTitle) {
        if (lichSuCheDo) return;
        if (actionTitle != null && actionTitle.contains("Chỉ Định Vật Tư")) {
            initSuppliesOrder();
            theBoCucThanhVien.show(pnlKhamBenhChinhThe, "SUPPLIES_ORDER");
        } else if (actionTitle != null && actionTitle.contains("Chỉ Định Thuốc")) {
            initPrescriptionOrder();
            theBoCucThanhVien.show(pnlKhamBenhChinhThe, "PRESCRIPTION_ORDER");
        } else if (actionTitle != null && actionTitle.contains("Thực Phẩm Chức Năng")) {
            if (GraphicsEnvironment.isHeadless()) return;
            var cmpKhamBenhChinhDieuKhien = createFunctionalFoodPanel();
            JDialog hopThoai = new JDialog(SwingUtilities.getWindowAncestor(this),
                    "Chỉ định thực phẩm chức năng", Dialog.ModalityType.MODELESS);
            hopThoai.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
            hopThoai.setContentPane(cmpKhamBenhChinhDieuKhien);
            hopThoai.pack();
            hopThoai.setLocationRelativeTo(this);
            hopThoai.setVisible(true);
        } else {
            AdminPatientItem hienTaiP = currentOrFirstPatient();
            String pInfo = hienTaiP != null ? hienTaiP.tenThanhVien + " | " + hienTaiP.maThanhVien + " (" + hienTaiP.loaiYeuCauThanhVien + ")" : "Bệnh nhân hiện tại";
            String pDoc = hienTaiP != null && hienTaiP.bacSiThanhVien != null ? hienTaiP.bacSiThanhVien : "Chưa phân công";
            String pDept = hienTaiP != null && hienTaiP.khoaThanhVien != null ? hienTaiP.khoaThanhVien : "Khoa Khám Bệnh";
            JOptionPane.showMessageDialog(this,
                    "Hệ thống đang mở phân hệ:\n"
                            + "▶ " + actionTitle + "\n\n"
                            + "Bệnh nhân: " + pInfo + "\n"
                            + "Bác sĩ chỉ định: " + pDoc + "\n"
                            + "Khoa phòng: " + pDept,
                    "Quản Lý Thuốc & Vật Tư Y Tế", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // Lấy thông tin hiện tại hoặc đầu tiên bệnh nhân
    private AdminPatientItem currentOrFirstPatient() {
        if (cmpKhamBenhChinhHangDoiBen == null) return null;
        AdminPatientItem daChon2 = daHienThiBenhNhan;
        if (daChon2 != null) return daChon2;
        List<AdminPatientItem> cacPhanTu = cmpKhamBenhChinhHangDoiBen.getPatientList();
        return cacPhanTu.isEmpty() ? null : cacPhanTu.get(0);
    }

    // Xử lý sự kiện hiện
    @Override
    public void onShow() {
        refreshData();
    }

    // Xử lý sự kiện ẩn
    @Override
    public void onHide() {
        daYeuCauLuotKham = null;
        hangDoiLamMoiTrinhTu.incrementAndGet();
        if (taiHangDoi != null) taiHangDoi.cancel(true);
        lichSuTaiTrinhTu.incrementAndGet();
        lichSuLuotKhamTrinhTu.incrementAndGet();
        cmpKhamBenhChinhTheTuVan.clear();
        cmpKhamBenhChinhTheBenhAnBanGhi.clear();
        cmpKhamBenhChinhBenhNhanThe.clearVerification();
        cmpKhamBenhChinhChanDoanHinhAnhChiDinhThe.loadKhamBenhChanDoanHinhAnhTheoLuotKham(0);
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    @Override
    public void refreshData() {
        refreshData(null);
    }

    // Làm mới dữ liệu hiển thị trên giao diện
    public void refreshData(Component tabToSelectAfterReload) {
        if (cmpKhamBenhChinhHangDoiBen == null) return;
        capNhatKhoaTrongTuyChon();
        AdminPatientItem hienTai = hienTaiHangDoiBenhNhan;
        String maUuTienHoaDon = hienTai != null ? hienTai.maHoaDonThanhVien : null;
        int maKhoa = daChonMaKhoa;
        int maPhong = daChonMaPhong;
        var nguCanh = KhamBenhPhienNguCanh.current();
        MoLuotKham yeuCau = daYeuCauLuotKham;
        LocalDate tuNgay = cmpKhamBenhChinhHangDoiBen.getFromDate();
        LocalDate denNgay = cmpKhamBenhChinhHangDoiBen.getToDate();
        long trinhTu = hangDoiLamMoiTrinhTu.incrementAndGet();
        if (taiHangDoi != null) taiHangDoi.cancel(true);
        taiHangDoi = new SwingWorker<>() {
            // Chạy tác vụ tải dữ liệu ở luồng nền
            @Override
            protected List<AdminPatientItem> doInBackground() {
                return fetchQueueItems(nguCanh, maKhoa, maPhong, tuNgay, denNgay);
            }

            // Cập nhật giao diện sau khi luồng nền hoàn tất
            @Override
            protected void done() {
                if (taiHangDoi == this) taiHangDoi = null;
                if (isCancelled() || trinhTu != hangDoiLamMoiTrinhTu.get()
                        || !Objects.equals(nguCanh, KhamBenhPhienNguCanh.current())) return;
                try {
                    List<AdminPatientItem> cacPhanTu = get();
                    daYeuCauLuotKham = null;
                    if (yeuCau != null) {
                        applyRequestedVisit(cacPhanTu, yeuCau);
                        return;
                    }
                    applyQueueItems(cacPhanTu, maUuTienHoaDon);
                    if (tabToSelectAfterReload != null && tabKhamBenhChinhLamSangThe.isVisible()) {
                        tabKhamBenhChinhLamSangThe.setSelectedComponent(tabToSelectAfterReload);
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException ex) {
                    daYeuCauLuotKham = null;
                    java.util.logging.Logger.getLogger(KhamBenhManHinh.class.getName())
                            .log(java.util.logging.Level.WARNING, "Không tải được hàng đợi khám bệnh.", ex.getCause());
                    applyQueueItems(List.of(), null);
                    lblKhamBenhChinhThongTinDong1.setText("Không tải được danh sách khám. Bấm Làm Mới để thử lại.");
                }
            }
        };
        taiHangDoi.execute();
    }

    private void capNhatKhoaTrongTuyChon() {
        if (cmpKhamBenhChinhHangDoiBen == null) return;
        var auth = KhamBenhPhienNguCanh.current();
        if (!Objects.equals(auth, nguCanhKhoaTuyChon)) {
            taiKhoaTuyChonTrinhTu.incrementAndGet();
            nguCanhKhoaTuyChon = auth;
            cacKhoaTuyChon = List.of();
        }
        boolean admin = auth != null && "ADMIN".equalsIgnoreCase(auth.maVaiTro());
        cmpKhamBenhChinhHangDoiBen.setDepartmentOptions(admin, daChonMaKhoa, cacKhoaTuyChon,
                this::taiKhoaTrongTuyChon, id -> selectKhoaBoLocKhamBenh(id, false));
    }

    private void taiKhoaTrongTuyChon() {
        var auth = KhamBenhPhienNguCanh.current();
        if (auth == null || !"ADMIN".equalsIgnoreCase(auth.maVaiTro())
                || cacDichVuThanhVien == null || cacDichVuThanhVien.examQueue() == null) return;
        long trinhTu = taiKhoaTuyChonTrinhTu.incrementAndGet();
        new SwingWorker<List<Khoa>, Void>() {
            @Override protected List<Khoa> doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop
                        .gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue()))
                        .getDanhSachKhoaDuocQuyen(auth.idCoSo(), auth.idNhanVien());
            }
            @Override protected void done() {
                if (trinhTu != taiKhoaTuyChonTrinhTu.get()
                        || !Objects.equals(auth, KhamBenhPhienNguCanh.current())) return;
                try {
                    cacKhoaTuyChon = get();
                    capNhatKhoaTrongTuyChon();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException ex) {
                    java.util.logging.Logger.getLogger(KhamBenhManHinh.class.getName())
                            .log(java.util.logging.Level.WARNING, "Không tải được danh sách khoa.", ex.getCause());
                }
            }
        }.execute();
    }

    // Mở khoa phòng bộ lọc
    private void openBoLocKhamBenhTheoKhoa() {
        var nguCanh = KhamBenhPhienNguCanh.current();
        if (nguCanh == null || cacDichVuThanhVien == null || cacDichVuThanhVien.examQueue() == null) return;
        long trinhTu = boLocTrinhDonTrinhTu.incrementAndGet();
        new SwingWorker<List<Khoa>, Void>() {
            @Override protected List<Khoa> doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue())).getDanhSachKhoaDuocQuyen(nguCanh.idCoSo(), nguCanh.idNhanVien());
            }

            @Override protected void done() {
                if (trinhTu != boLocTrinhDonTrinhTu.get() || cmpKhamBenhChinhHangDoiBen == null || !cmpKhamBenhChinhHangDoiBen.isShowing()) return;
                try {
                    List<Khoa> cacKhoa = get();
                    boolean bacSi = "DOCTOR".equalsIgnoreCase(nguCanh.maVaiTro());
                    if (bacSi) {
                        cacKhoa = cacKhoa.stream()
                                .filter(department -> department.getId() != null
                                        && department.getId() == nguCanh.idKhoa())
                                .toList();
                    }
                    daCapQuyenKhoaCacTen.clear();
                    for (Khoa khoa2 : cacKhoa) {
                        if (khoa2.getId() != null) daCapQuyenKhoaCacTen.put(khoa2.getId(), khoa2.getTenKhoa());
                    }
                    daChonTenKhoa = daCapQuyenKhoaCacTen.getOrDefault(daChonMaKhoa, daChonTenKhoa);
                    cmpKhamBenhChinhHangDoiBen.openKhamBenhHangDoiLocTheoKhoa(cacKhoa, daChonMaKhoa, !bacSi,
                            KhamBenhManHinh.this::selectKhoaBoLocKhamBenh);
                } catch (Exception ignored) {
                }
            }
        }.execute();
    }

    // Chọn khoa phòng bộ lọc
    private void selectKhoaBoLocKhamBenh(int departmentId) {
        selectKhoaBoLocKhamBenh(departmentId, true);
    }

    private void selectKhoaBoLocKhamBenh(int departmentId, boolean moPhong) {
        var nguCanh = KhamBenhPhienNguCanh.current();
        if (nguCanh == null || ("DOCTOR".equalsIgnoreCase(nguCanh.maVaiTro())
                && departmentId != nguCanh.idKhoa())) return;
        daChonMaKhoa = departmentId;
        daChonMaPhong = 0;
        daChonTenPhong = null;
        daChonTenKhoa = departmentId == 0 ? null : daCapQuyenKhoaCacTen.get(departmentId);
        updateClinicSelectionLabel();
        refreshData();
        if (moPhong && departmentId > 0) openBoLocKhamBenhTheoPhong();
    }

    // Mở phòng khám bộ lọc
    private void openBoLocKhamBenhTheoPhong() {
        if (daChonMaKhoa <= 0) {
            openBoLocKhamBenhTheoKhoa();
            return;
        }
        var nguCanh = KhamBenhPhienNguCanh.current();
        if (nguCanh == null || cacDichVuThanhVien == null || cacDichVuThanhVien.examQueue() == null) return;
        int maKhoa = daChonMaKhoa;
        long trinhTu = boLocTrinhDonTrinhTu.incrementAndGet();
        new SwingWorker<List<PhongKham>, Void>() {
            @Override protected List<PhongKham> doInBackground() {
                return vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue())).getDanhSachPhongKhamDangHoatDong(nguCanh.idCoSo(), maKhoa);
            }

            @Override protected void done() {
                if (trinhTu != boLocTrinhDonTrinhTu.get() || cmpKhamBenhChinhHangDoiBen == null || !cmpKhamBenhChinhHangDoiBen.isShowing()
                        || maKhoa != daChonMaKhoa) return;
                try {
                    List<PhongKham> cacPhong = get();
                    khaDungPhongCacTen.clear();
                    for (PhongKham phong : cacPhong) {
                        if (phong.getId() != null) khaDungPhongCacTen.put(phong.getId(), phong.getTenPhong());
                    }
                    daChonTenPhong = khaDungPhongCacTen.getOrDefault(daChonMaPhong, daChonTenPhong);
                    cmpKhamBenhChinhHangDoiBen.openKhamBenhHangDoiLocTheoPhong(cacPhong, daChonMaPhong, KhamBenhManHinh.this::selectPhongBoLocKhamBenh);
                } catch (Exception ignored) {
                }
            }
        }.execute();
    }

    // Chọn phòng khám bộ lọc
    private void selectPhongBoLocKhamBenh(int roomId) {
        daChonMaPhong = roomId;
        daChonTenPhong = roomId == 0 ? null : khaDungPhongCacTen.get(roomId);
        updateClinicSelectionLabel();
        refreshData();
    }

    // Cập nhật phòng khám vùng chọn nhãn
    private void updateClinicSelectionLabel() {
        if (cmpKhamBenhChinhHangDoiBen == null) return;
        if (daChonMaKhoa == 0) {
            cmpKhamBenhChinhHangDoiBen.setClinicSelectionLabel("(Tất cả phòng khám)");
        } else if (daChonMaPhong == 0) {
            cmpKhamBenhChinhHangDoiBen.setClinicSelectionLabel("(" + (daChonTenKhoa == null ? "Khoa đã chọn" : daChonTenKhoa)
                    + " · Tất cả phòng)");
        } else {
            cmpKhamBenhChinhHangDoiBen.setClinicSelectionLabel("(" + (daChonTenKhoa == null ? "Khoa đã chọn" : daChonTenKhoa)
                    + " · " + (daChonTenPhong == null ? "Phòng đã chọn" : daChonTenPhong) + ")");
        }
    }


    // Lấy xét nghiệm chỉ định thẻ khung
    public KhamBenhXetNghiemThe getLabOrderTabPanel() { return cmpKhamBenhChinhXetNghiemChiDinhThe; }
    // Lấy vật tư y tế thẻ khung
    public KhamBenhVatTuThe getSuppliesTabPanel() { return cmpKhamBenhChinhVatTuThe; }
    // Lấy đơn thuốc thẻ khung
    public KhamBenhThuocThe getPrescriptionTabPanel() { return cmpKhamBenhChinhDonThuocThe; }
    // Lấy điều trị xử trí thẻ khung
    public KhamBenhXuTriThe getTreatmentResolutionTabPanel() { return cmpKhamBenhChinhXuTriDieuTri; }
    // Mở điều trị sheet hộp thoại
    private void openKhamBenhPhieuXuTri() {
        if (GraphicsEnvironment.isHeadless()) return;
        AdminPatientItem hienTai2 = cmpKhamBenhChinhHangDoiBen != null ? daHienThiBenhNhan : null;
        if (hienTai2 == null || hienTai2.maLuotKhamThanhVien <= 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn lượt khám để xem/in Tờ Điều Trị.",
                    "Tờ Điều Trị", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (cacDichVuThanhVien == null || cacDichVuThanhVien.examQueue() == null) {
            JOptionPane.showMessageDialog(this, "Chưa kết nối dữ liệu tờ điều trị.", "Tờ Điều Trị", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        var nguoiThucHien = KhamBenhPhienNguCanh.current();
        vn.clinicmanagement.desktop.modules.print.khambenh.benhan.ToDieuTriInHopThoai.openHopThoaiInToDieuTri(
                chuSoHuu, () -> vn.clinicmanagement.desktop.modules.print.khambenh.benhan.ToDieuTriDuLieuNap.load(cacDichVuThanhVien, hienTai2, nguoiThucHien));
    }

    // Mở hộp thoại Phiếu Khám Bệnh Vào Viện (MS: 43BV-01) với dữ liệu thật từ CSDL
    private void openKhamBenhPhieuKhamNhapVien() {
        if (GraphicsEnvironment.isHeadless()) return;
        AdminPatientItem hienTai2 = cmpKhamBenhChinhHangDoiBen != null ? daHienThiBenhNhan : null;
        var auth = KhamBenhPhienNguCanh.current();
        if (hienTai2 == null || hienTai2.maLuotKhamThanhVien <= 0 || auth == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn lượt khám để xem/in Phiếu Khám Bệnh.",
                    "Phiếu Khám Bệnh", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (cacDichVuThanhVien == null || cacDichVuThanhVien.examQueue() == null) {
            JOptionPane.showMessageDialog(this, "Chưa kết nối dữ liệu lượt khám.",
                    "Phiếu Khám Bệnh", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        int maLuotKham = hienTai2.maLuotKhamThanhVien;
        java.util.function.BooleanSupplier vanHienTai = () -> isShowing()
                && auth.equals(KhamBenhPhienNguCanh.current())
                && daHienThiBenhNhan == hienTai2;
        DocDuLieuNen.load(() -> vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop.gan(new HangDoiKhamBenhHandler(cacDichVuThanhVien.examQueue())).getChiTietLuotKham(maLuotKham).orElse(null),
                visit -> {
                    if (!vanHienTai.getAsBoolean()) return;
                    if (visit == null) {
                        JOptionPane.showMessageDialog(this,
                                "Không tìm thấy dữ liệu lượt khám trong CSDL.",
                                "Phiếu Khám Bệnh", JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    String dichKhoa = visit.getKhoa() != null && visit.getKhoa().getTenKhoa() != null
                            ? visit.getKhoa().getTenKhoa()
                            : (hienTai2.tenKhoaThanhVien != null ? hienTai2.tenKhoaThanhVien : "");
                    String duPhongPhong = hienTai2.phongKhamTenPhong != null ? hienTai2.phongKhamTenPhong : "PK Khám Bệnh";
                    var duLieu = PhieuKhamVaoVienXemTruocKhung.fromVisit(
                            visit, hienTai2.maThanhVien, hienTai2.tenThanhVien, hienTai2.hangDoiTuoi, hienTai2.gioiTinhThanhVien,
                            hienTai2.bangThongBaoDiaChi, hienTai2.chanDoanThanhVien, dichKhoa, duPhongPhong);
                    new PhieuKhamVaoVienInHopThoai(chuSoHuu, duLieu).setVisible(true);
                }, error -> {
                    if (vanHienTai.getAsBoolean()) {
                        JOptionPane.showMessageDialog(this,
                                "Không tải được dữ liệu Phiếu Khám Bệnh. Vui lòng thử lại.",
                                "Phiếu Khám Bệnh", JOptionPane.WARNING_MESSAGE);
                    }
                });
    }

    // Mở hộp thoại Bảng Kê Chi Phí Khám Bệnh (Mẫu 01/KCCB) với dữ liệu thật từ CSDL
    private void openKhamBenhPhieuVienPhi() {
        if (GraphicsEnvironment.isHeadless()) return;
        AdminPatientItem hienTai2 = cmpKhamBenhChinhHangDoiBen != null ? daHienThiBenhNhan : null;
        var auth = KhamBenhPhienNguCanh.current();
        if (hienTai2 == null || hienTai2.maLuotKhamThanhVien <= 0 || auth == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn lượt khám để xem/in Phiếu Thanh Toán Viện Phí.",
                    "Phiếu Thanh Toán Viện Phí", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Window chuSoHuu = SwingUtilities.getWindowAncestor(this);
        int maLuotKham = hienTai2.maLuotKhamThanhVien;
        java.util.function.BooleanSupplier vanHienTai = () -> isShowing()
                && auth.equals(KhamBenhPhienNguCanh.current())
                && daHienThiBenhNhan == hienTai2;
        DocDuLieuNen.load(() -> BangKeChiPhiKhamChuaBenhXemTruocKhung.loadFromDatabase(maLuotKham),
                slip -> {
                    if (!vanHienTai.getAsBoolean()) return;
                    if (slip == null) {
                        JOptionPane.showMessageDialog(this,
                                "Lượt khám này chưa có bảng kê chi phí / hóa đơn viện phí để in.",
                                "Phiếu Thanh Toán Viện Phí", JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    new BangKeChiPhiKhamChuaBenhInHopThoai(chuSoHuu, slip).setVisible(true);
                }, error -> {
                    if (vanHienTai.getAsBoolean()) {
                        JOptionPane.showMessageDialog(this,
                                "Không tải được bảng kê chi phí khám bệnh. Vui lòng thử lại.",
                                "Phiếu Thanh Toán Viện Phí", JOptionPane.WARNING_MESSAGE);
                    }
                });
    }

    // Chọn y tế hồ sơ thẻ
    public void selectTabKhamBenhBenhAnDienTu() { tabKhamBenhChinhLamSangThe.setSelectedComponent(cmpKhamBenhChinhTheBenhAnBanGhi); }
    // Chọn điều trị thẻ
    public void selectTabKhamBenhXuTri() { tabKhamBenhChinhLamSangThe.setSelectedComponent(cmpKhamBenhChinhXuTriDieuTri); }
    // Lấy dịch vụ chỉ định khung
    public ChiDinhDichVuBieuMau getServiceOrderPanel() {
        initServiceOrder();
        return cmpKhamBenhChinhDichVuChiDinh;
    }
    // Lấy lâm sàng các thẻ
    public JTabbedPane getClinicalTabs() { return tabKhamBenhChinhLamSangThe; }

    // Lấy lịch sử mô hình dữ liệu cho kiểm thử
    DefaultTableModel getHistoryModelForTest() { return cmpKhamBenhChinhBenhNhanThe != null ? cmpKhamBenhChinhBenhNhanThe.getHistoryModel() : null; }
    // Lấy thẻ danh sách bệnh nhân nội dung chữ cho kiểm thử
    String getTabPatientsTextForTest() { return cmpKhamBenhChinhHangDoiBen != null ? cmpKhamBenhChinhHangDoiBen.getTabPatientsText() : ""; }
    // Lấy bộ lọc tóm tắt nội dung chữ cho kiểm thử
    String getFilterSummaryTextForTest() { return cmpKhamBenhChinhHangDoiBen != null ? cmpKhamBenhChinhHangDoiBen.getFilterSummaryText() : ""; }
    // Chọn bệnh nhân cho kiểm thử
    void selectPatientForTest(AdminPatientItem item) { selectKhamBenhBenhNhan(item); }
}

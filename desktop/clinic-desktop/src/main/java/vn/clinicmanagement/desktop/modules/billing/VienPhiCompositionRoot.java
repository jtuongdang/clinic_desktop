package vn.clinicmanagement.desktop.modules.billing;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop;

import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository;

import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.billing.create.CreateHoaDonHandler;
import vn.clinicmanagement.application.billing.get.GetHoaDonTheoLuotKhamHandler;
import vn.clinicmanagement.application.billing.get.GetBenhNhanCongNoHandler;
import vn.clinicmanagement.application.billing.record.RecordThanhToanHandler;
import vn.clinicmanagement.application.billing.refund.RecordHoanTraHandler;
import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuHoanTra;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;
import vn.clinicmanagement.domain.repositories.ITieuChiLoc;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Composition root cho phân hệ Thu ngân Viện phí (Billing & Invoicing).
 * Khởi tạo và lắp ráp sạch sẽ CreateInvoiceHandler, GetInvoiceByVisitHandler,
 * RecordPaymentHandler, GetPatientDebtHandler.
 * Tuân thủ nghiêm ngặt Hợp đồng Cách ly 18847587: 100% in-memory, không chạm clinicDb.
 */
public final class VienPhiCompositionRoot {

    private static final IKiemToanWriteRepository DU_PHONG_KIEM_TOAN = new IKiemToanWriteRepository() {
        @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
    };

    private final CreateHoaDonHandler boXuLyTaoHoaDon;
    private final GetHoaDonTheoLuotKhamHandler layHoaDonTheoLuotKhamBoXuLy;
    private final RecordThanhToanHandler boXuLyBanGhiThanhToan;
    private final GetBenhNhanCongNoHandler layBenhNhanCongNoBoXuLy;

    public VienPhiCompositionRoot(
            CreateHoaDonHandler createInvoiceHandler,
            GetHoaDonTheoLuotKhamHandler getInvoiceByVisitHandler,
            RecordThanhToanHandler recordPaymentHandler,
            GetBenhNhanCongNoHandler getPatientDebtHandler) {
        this.boXuLyTaoHoaDon = Objects.requireNonNull(createInvoiceHandler, "createInvoiceHandler");
        this.layHoaDonTheoLuotKhamBoXuLy = Objects.requireNonNull(getInvoiceByVisitHandler, "getInvoiceByVisitHandler");
        this.boXuLyBanGhiThanhToan = Objects.requireNonNull(recordPaymentHandler, "recordPaymentHandler");
        this.layBenhNhanCongNoBoXuLy = Objects.requireNonNull(getPatientDebtHandler, "getPatientDebtHandler");
    }

    public VienPhiCompositionRoot(
            IHoaDonRepository invoiceRepository,
            ILuotKhamRepository visitRepository,
            IKiemToanWriteRepository auditWritePort) {
        this(
                PhanQuyenDesktop.gan(new CreateHoaDonHandler(invoiceRepository, visitRepository, auditWritePort)),
                PhanQuyenDesktop.gan(new GetHoaDonTheoLuotKhamHandler(invoiceRepository, visitRepository, auditWritePort)),
                PhanQuyenDesktop.gan(new RecordThanhToanHandler(invoiceRepository, auditWritePort)),
                PhanQuyenDesktop.gan(new GetBenhNhanCongNoHandler(invoiceRepository, auditWritePort))
        );
    }

    public VienPhiCompositionRoot(IHoaDonRepository invoiceRepository, ILuotKhamRepository visitRepository,
                             IKiemToanWriteRepository auditWritePort, ITransactionBoundary transactions) {
        this(
                PhanQuyenDesktop.gan(new CreateHoaDonHandler(invoiceRepository, visitRepository, auditWritePort, transactions)),
                PhanQuyenDesktop.gan(new GetHoaDonTheoLuotKhamHandler(invoiceRepository, visitRepository, auditWritePort)),
                PhanQuyenDesktop.gan(new RecordThanhToanHandler(invoiceRepository, auditWritePort, transactions)),
                PhanQuyenDesktop.gan(new GetBenhNhanCongNoHandler(invoiceRepository, auditWritePort))
        );
    }

    // Tạo mới thành phần
    public static Services create(
            CreateHoaDonHandler createInvoiceHandler,
            GetHoaDonTheoLuotKhamHandler getInvoiceByVisitHandler,
            RecordThanhToanHandler recordPaymentHandler,
            GetBenhNhanCongNoHandler getPatientDebtHandler) {
        return new Services(createInvoiceHandler, getInvoiceByVisitHandler, recordPaymentHandler, getPatientDebtHandler);
    }

    // Tạo mới thành phần
    public static Services create(
            IHoaDonRepository invoiceRepository,
            ILuotKhamRepository visitRepository,
            IKiemToanWriteRepository auditWritePort) {
        Objects.requireNonNull(invoiceRepository, "invoiceRepository");
        Objects.requireNonNull(visitRepository, "visitRepository");
        Objects.requireNonNull(auditWritePort, "auditWritePort");
        return new Services(
                PhanQuyenDesktop.gan(new CreateHoaDonHandler(invoiceRepository, visitRepository, auditWritePort)),
                PhanQuyenDesktop.gan(new GetHoaDonTheoLuotKhamHandler(invoiceRepository, visitRepository, auditWritePort)),
                PhanQuyenDesktop.gan(new RecordThanhToanHandler(invoiceRepository, auditWritePort)),
                PhanQuyenDesktop.gan(new GetBenhNhanCongNoHandler(invoiceRepository, auditWritePort)),
                null,
                PhanQuyenDesktop.gan(new RecordHoanTraHandler(invoiceRepository, auditWritePort))
        );
    }

    // Tạo mới thành phần
    public static Services create(IHoaDonRepository invoiceRepository, ILuotKhamRepository visitRepository,
                                  IKiemToanWriteRepository auditWritePort, ITransactionBoundary transactions) {
        Objects.requireNonNull(invoiceRepository, "invoiceRepository");
        Objects.requireNonNull(visitRepository, "visitRepository");
        Objects.requireNonNull(auditWritePort, "auditWritePort");
        Objects.requireNonNull(transactions, "transactions");
        return new Services(
                PhanQuyenDesktop.gan(new CreateHoaDonHandler(invoiceRepository, visitRepository, auditWritePort, transactions)),
                PhanQuyenDesktop.gan(new GetHoaDonTheoLuotKhamHandler(invoiceRepository, visitRepository, auditWritePort)),
                PhanQuyenDesktop.gan(new RecordThanhToanHandler(invoiceRepository, auditWritePort, transactions)),
                PhanQuyenDesktop.gan(new GetBenhNhanCongNoHandler(invoiceRepository, auditWritePort)),
                null,
                PhanQuyenDesktop.gan(new RecordHoanTraHandler(invoiceRepository, auditWritePort, transactions))
        );
    }

    // Tạo mới thành phần
    public static Services create(vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu sessionLifecycle) {
        return createDefault();
    }

    // Khởi tạo cấu hình mặc định cho màn hình
    public static Services createDefault() {
        InMemoryInvoiceRepository hoaDonKhoLuuTru = new InMemoryInvoiceRepository();
        InMemoryVisitRepository luotKhamKhoLuuTru = new InMemoryVisitRepository();
        return create(hoaDonKhoLuuTru, luotKhamKhoLuuTru, DU_PHONG_KIEM_TOAN);
    }

    // Lấy tạo hóa đơn bộ xử lý
    public CreateHoaDonHandler getCreateInvoiceHandler() {
        return boXuLyTaoHoaDon;
    }

    // Tạo hóa đơn bộ xử lý
    public CreateHoaDonHandler createInvoiceHandler() {
        return boXuLyTaoHoaDon;
    }

    // Lấy get hóa đơn theo lượt khám bộ xử lý
    public GetHoaDonTheoLuotKhamHandler getGetInvoiceByVisitHandler() {
        return layHoaDonTheoLuotKhamBoXuLy;
    }

    // Lấy hóa đơn theo lượt khám bộ xử lý
    public GetHoaDonTheoLuotKhamHandler getInvoiceByVisitHandler() {
        return layHoaDonTheoLuotKhamBoXuLy;
    }

    // Lấy hồ sơ thanh toán bộ xử lý
    public RecordThanhToanHandler getRecordPaymentHandler() {
        return boXuLyBanGhiThanhToan;
    }

    // Ghi nhận thanh toán bộ xử lý
    public RecordThanhToanHandler recordPaymentHandler() {
        return boXuLyBanGhiThanhToan;
    }

    // Lấy get bệnh nhân công nợ bộ xử lý
    public GetBenhNhanCongNoHandler getGetPatientDebtHandler() {
        return layBenhNhanCongNoBoXuLy;
    }

    // Lấy bệnh nhân công nợ bộ xử lý
    public GetBenhNhanCongNoHandler getPatientDebtHandler() {
        return layBenhNhanCongNoBoXuLy;
    }

    // Xử lý bệnh nhân công nợ bộ xử lý
    public GetBenhNhanCongNoHandler patientDebtHandler() {
        return layBenhNhanCongNoBoXuLy;
    }

    // Lấy các dịch vụ
    public Services getServices() {
        return new Services(boXuLyTaoHoaDon, layHoaDonTheoLuotKhamBoXuLy, boXuLyBanGhiThanhToan, layBenhNhanCongNoBoXuLy);
    }

    // Xử lý các dịch vụ
    public Services services() {
        return getServices();
    }

    public record Services(
            CreateHoaDonHandler createInvoice,
            GetHoaDonTheoLuotKhamHandler getInvoiceByVisit,
            RecordThanhToanHandler recordPayment,
            GetBenhNhanCongNoHandler patientDebt,
            IThongTinVienPhiTheoLuotKhamRepository screenRead,
            RecordHoanTraHandler recordRefund) {
        public Services(CreateHoaDonHandler createInvoice, GetHoaDonTheoLuotKhamHandler getInvoiceByVisit,
                RecordThanhToanHandler recordPayment, GetBenhNhanCongNoHandler patientDebt) {
            this(createInvoice, getInvoiceByVisit, recordPayment, patientDebt, null, null);
        }
        public Services(CreateHoaDonHandler createInvoice, GetHoaDonTheoLuotKhamHandler getInvoiceByVisit,
                RecordThanhToanHandler recordPayment, GetBenhNhanCongNoHandler patientDebt,
                IThongTinVienPhiTheoLuotKhamRepository screenRead) {
            this(createInvoice, getInvoiceByVisit, recordPayment, patientDebt, screenRead, null);
        }
        // Xử lý với màn hình read
        public Services withScreenRead(IThongTinVienPhiTheoLuotKhamRepository read) {
            return new Services(createInvoice, getInvoiceByVisit, recordPayment, patientDebt, read, recordRefund);
        }
        // Xử lý với hồ sơ hoàn tiền
        public Services withRecordRefund(RecordHoanTraHandler refundHandler) {
            return new Services(createInvoice, getInvoiceByVisit, recordPayment, patientDebt, screenRead, refundHandler);
        }
        public Services {
            Objects.requireNonNull(createInvoice, "createInvoice");
            Objects.requireNonNull(getInvoiceByVisit, "getInvoiceByVisit");
            Objects.requireNonNull(recordPayment, "recordPayment");
            Objects.requireNonNull(patientDebt, "patientDebt");
        }

        // Lấy tạo hóa đơn
        public CreateHoaDonHandler getCreateInvoice() {
            return createInvoice;
        }

        // Lấy get hóa đơn theo lượt khám
        public GetHoaDonTheoLuotKhamHandler getGetInvoiceByVisit() {
            return getInvoiceByVisit;
        }

        // Lấy hồ sơ thanh toán
        public RecordThanhToanHandler getRecordPayment() {
            return recordPayment;
        }

        // Lấy bệnh nhân công nợ
        public GetBenhNhanCongNoHandler getPatientDebt() {
            return patientDebt;
        }

        // Lấy hồ sơ hoàn tiền
        public RecordHoanTraHandler getRecordRefund() {
            return recordRefund;
        }
    }

    /** Cài đặt `IHoaDonRepository` trong bộ nhớ để ghép nối desktop độc lập. */
    public static final class InMemoryInvoiceRepository implements IHoaDonRepository {
        private final Map<Integer, HoaDon> cacHoaDonThanhVien = new ConcurrentHashMap<>();
        private final List<PhieuThu> cacPhieuThuThanhVien = new ArrayList<>();
        private final List<PhieuHoanTra> cacPhieuHoanTraThanhVien = new ArrayList<>();
        private final List<CongNoBenhNhan> cacKhoanNoThanhVien = new ArrayList<>();
        private int boDemMa = 1;
        private int phieuThuBoDem = 1;
        private int hoanTraBoDem = 1;
        private int congNoBoDem = 1;

        // Lấy theo so hoa don
        @Override
        public synchronized Optional<HoaDon> findTheoSoHoaDon(String soHoaDon) {
            if (soHoaDon == null) return Optional.empty();
            return cacHoaDonThanhVien.values().stream().filter(h -> soHoaDon.equals(h.getSoHoaDon())).findFirst();
        }

        // Lấy theo luot kham
        @Override
        public synchronized Optional<HoaDon> getHoaDonTheoLuotKham(int maLuotKham) {
            return cacHoaDonThanhVien.values().stream().filter(h -> h.getMaLuotKham() == maLuotKham).findFirst();
        }

        // Lấy theo benh nhan
        @Override
        public synchronized List<HoaDon> getHoaDonTheoBenhNhan(int maBenhNhan) {
            return cacHoaDonThanhVien.values().stream().filter(h -> h.getMaBenhNhan() == maBenhNhan).toList();
        }

        // Lưu dữ liệu giao diện
        @Override
        public synchronized HoaDon luu(HoaDon hoaDon) {
            if (hoaDon.getId() == null || hoaDon.getId() == 0) {
                hoaDon.setId(boDemMa++);
            }
            cacHoaDonThanhVien.put(hoaDon.getId(), hoaDon);
            return hoaDon;
        }

        // Lưu phieu thu
        @Override
        public synchronized void savePhieuThu(PhieuThu phieuThu) {
            if (phieuThu.getId() == null || phieuThu.getId() == 0) {
                phieuThu.setId(phieuThuBoDem++);
            }
            cacPhieuThuThanhVien.add(phieuThu);
        }

        // Lấy phieu thu theo hoa don
        @Override
        public synchronized List<PhieuThu> getPhieuThuTheoHoaDon(int maHoaDon) {
            return cacPhieuThuThanhVien.stream().filter(r -> r.getMaHoaDon() == maHoaDon).toList();
        }

        // Lưu phieu hoan tra
        @Override
        public synchronized void savePhieuHoanTra(PhieuHoanTra phieuHoanTra) {
            if (phieuHoanTra.getId() == null || phieuHoanTra.getId() == 0) {
                phieuHoanTra.setId(hoanTraBoDem++);
            }
            cacPhieuHoanTraThanhVien.add(phieuHoanTra);
        }

        // Lấy phieu hoan tra theo hoa don
        @Override
        public synchronized List<PhieuHoanTra> getPhieuHoanTraTheoHoaDon(int maHoaDon) {
            return cacPhieuHoanTraThanhVien.stream().filter(r -> r.getMaHoaDon() == maHoaDon).toList();
        }

        // Lưu cong không
        @Override
        public synchronized void saveCongNo(CongNoBenhNhan congNo) {
            if (congNo.getId() == null || congNo.getId() == 0) {
                congNo.setId(congNoBoDem++);
            }
            cacKhoanNoThanhVien.removeIf(d -> Objects.equals(d.getId(), congNo.getId()));
            cacKhoanNoThanhVien.add(congNo);
        }

        // Lấy cong không theo hoa don
        @Override
        public synchronized Optional<CongNoBenhNhan> findCongNoTheoHoaDon(int maHoaDon) {
            return cacKhoanNoThanhVien.stream().filter(d -> d.getMaHoaDon() == maHoaDon).findFirst();
        }

        // Lấy cong không theo benh nhan
        @Override
        public synchronized List<CongNoBenhNhan> getCongNoTheoBenhNhan(int maBenhNhan) {
            return cacKhoanNoThanhVien.stream().filter(d -> d.getMaBenhNhan() == maBenhNhan).toList();
        }

        // Lấy theo mã định danh
        @Override
        public synchronized Optional<HoaDon> findTheoId(int id) {
            return Optional.ofNullable(cacHoaDonThanhVien.get(id));
        }

        // Lấy tất cả
        @Override
        public synchronized List<HoaDon> getTatCa() {
            return new ArrayList<>(cacHoaDonThanhVien.values());
        }

        // Lấy paged
        @Override
        public PhanTrangKetQua<HoaDon> getTheoTrang(int pageIndex, int pageSize, ITieuChiLoc<HoaDon> specification) {
            return new PhanTrangKetQua<>(List.of(), 0, pageIndex, pageSize);
        }

        // Tìm
        @Override
        public List<HoaDon> findTheoTieuChi(ITieuChiLoc<HoaDon> specification) {
            return List.of();
        }

        // Xử lý exists
        @Override
        public boolean tonTaiTheoTieuChi(ITieuChiLoc<HoaDon> specification) {
            return false;
        }

        // Đếm số lượng
        @Override
        public int demTheoTieuChi(ITieuChiLoc<HoaDon> specification) {
            return cacHoaDonThanhVien.size();
        }

        // Thêm dữ liệu giao diện
        @Override
        public void them(HoaDon entity) {
            luu(entity);
        }

        // Cập nhật
        @Override
        public void capNhat(HoaDon entity) {
            luu(entity);
        }

        // Xóa
        @Override
        public void xoa(HoaDon entity) {
            if (entity != null && entity.getId() != null) {
                cacHoaDonThanhVien.remove(entity.getId());
            }
        }
    }

    /** Cài đặt `ILuotKhamRepository` trong bộ nhớ để ghép nối desktop độc lập. */
    public static final class InMemoryVisitRepository implements ILuotKhamRepository {
        private final Map<Integer, LuotKham> cacLuotKhamThanhVien = new ConcurrentHashMap<>();
        private int boDemMa = 1;

        // Thêm dữ liệu giao diện
        @Override
        public void them(LuotKham entity) {
            save(entity);
        }

        // Cập nhật
        @Override
        public void capNhat(LuotKham entity) {
            save(entity);
        }

        // Xóa
        @Override
        public void xoa(LuotKham entity) {
            if (entity != null && entity.getId() != null) {
                cacLuotKhamThanhVien.remove(entity.getId());
            }
        }

        // Lưu dữ liệu giao diện
        public synchronized LuotKham save(LuotKham visit) {
            if (visit.getId() == null || visit.getId() == 0) {
                visit.setId(boDemMa++);
            }
            cacLuotKhamThanhVien.put(visit.getId(), visit);
            return visit;
        }

        // Lấy các lượt khám theo bác sĩ
        @Override
        public List<LuotKham> getLuotKhamTheoBacSi(int maBacSi, LocalDate date) {
            return List.of();
        }

        // Lấy tiếp theo hàng chờ khám số
        @Override
        public int getSoThuTuKeTiep(int maCoSo, int maKhoa, LocalDate date) {
            return 1;
        }

        // Lấy theo mã định danh
        @Override
        public Optional<LuotKham> findTheoId(int id) {
            return Optional.ofNullable(cacLuotKhamThanhVien.get(id));
        }

        // Lấy tất cả
        @Override
        public List<LuotKham> getTatCa() {
            return new ArrayList<>(cacLuotKhamThanhVien.values());
        }

        // Lấy paged
        @Override
        public PhanTrangKetQua<LuotKham> getTheoTrang(int pageIndex, int pageSize, ITieuChiLoc<LuotKham> specification) {
            return new PhanTrangKetQua<>(List.of(), 0, pageIndex, pageSize);
        }

        // Tìm
        @Override
        public List<LuotKham> findTheoTieuChi(ITieuChiLoc<LuotKham> specification) {
            return List.of();
        }

        // Xử lý exists
        @Override
        public boolean tonTaiTheoTieuChi(ITieuChiLoc<LuotKham> specification) {
            return false;
        }

        // Đếm số lượng
        @Override
        public int demTheoTieuChi(ITieuChiLoc<LuotKham> specification) {
            return cacLuotKhamThanhVien.size();
        }
    }
}

package vn.clinicmanagement.desktop.modules.billing;

import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.common.TransactionBoundary;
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
import vn.clinicmanagement.domain.repositories.ITieuChuan;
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

    private static final KiemToanWriteConnection DU_PHONG_KIEM_TOAN = new KiemToanWriteConnection() {
        @Override public void ghiTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
        @Override public void ghiDocLap(HeThongKiemToanNhapLieu entry) {}
        @Override public void ghiBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void ghiBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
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
            KiemToanWriteConnection auditWritePort) {
        this(
                new CreateHoaDonHandler(invoiceRepository, visitRepository, auditWritePort),
                new GetHoaDonTheoLuotKhamHandler(invoiceRepository, auditWritePort),
                new RecordThanhToanHandler(invoiceRepository, auditWritePort),
                new GetBenhNhanCongNoHandler(invoiceRepository, auditWritePort)
        );
    }

    public VienPhiCompositionRoot(IHoaDonRepository invoiceRepository, ILuotKhamRepository visitRepository,
                             KiemToanWriteConnection auditWritePort, TransactionBoundary transactions) {
        this(
                new CreateHoaDonHandler(invoiceRepository, visitRepository, auditWritePort, transactions),
                new GetHoaDonTheoLuotKhamHandler(invoiceRepository, auditWritePort),
                new RecordThanhToanHandler(invoiceRepository, auditWritePort, transactions),
                new GetBenhNhanCongNoHandler(invoiceRepository, auditWritePort)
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
            KiemToanWriteConnection auditWritePort) {
        Objects.requireNonNull(invoiceRepository, "invoiceRepository");
        Objects.requireNonNull(visitRepository, "visitRepository");
        Objects.requireNonNull(auditWritePort, "auditWritePort");
        return new Services(
                new CreateHoaDonHandler(invoiceRepository, visitRepository, auditWritePort),
                new GetHoaDonTheoLuotKhamHandler(invoiceRepository, auditWritePort),
                new RecordThanhToanHandler(invoiceRepository, auditWritePort),
                new GetBenhNhanCongNoHandler(invoiceRepository, auditWritePort),
                null,
                new RecordHoanTraHandler(invoiceRepository, auditWritePort)
        );
    }

    // Tạo mới thành phần
    public static Services create(IHoaDonRepository invoiceRepository, ILuotKhamRepository visitRepository,
                                  KiemToanWriteConnection auditWritePort, TransactionBoundary transactions) {
        Objects.requireNonNull(invoiceRepository, "invoiceRepository");
        Objects.requireNonNull(visitRepository, "visitRepository");
        Objects.requireNonNull(auditWritePort, "auditWritePort");
        Objects.requireNonNull(transactions, "transactions");
        return new Services(
                new CreateHoaDonHandler(invoiceRepository, visitRepository, auditWritePort, transactions),
                new GetHoaDonTheoLuotKhamHandler(invoiceRepository, auditWritePort),
                new RecordThanhToanHandler(invoiceRepository, auditWritePort, transactions),
                new GetBenhNhanCongNoHandler(invoiceRepository, auditWritePort),
                null,
                new RecordHoanTraHandler(invoiceRepository, auditWritePort, transactions)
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
            vn.clinicmanagement.application.billing.ports.VienPhiManHinhReadConnection screenRead,
            RecordHoanTraHandler recordRefund) {
        public Services(CreateHoaDonHandler createInvoice, GetHoaDonTheoLuotKhamHandler getInvoiceByVisit,
                RecordThanhToanHandler recordPayment, GetBenhNhanCongNoHandler patientDebt) {
            this(createInvoice, getInvoiceByVisit, recordPayment, patientDebt, null, null);
        }
        public Services(CreateHoaDonHandler createInvoice, GetHoaDonTheoLuotKhamHandler getInvoiceByVisit,
                RecordThanhToanHandler recordPayment, GetBenhNhanCongNoHandler patientDebt,
                vn.clinicmanagement.application.billing.ports.VienPhiManHinhReadConnection screenRead) {
            this(createInvoice, getInvoiceByVisit, recordPayment, patientDebt, screenRead, null);
        }
        // Xử lý với màn hình read
        public Services withScreenRead(vn.clinicmanagement.application.billing.ports.VienPhiManHinhReadConnection read) {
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
        public synchronized Optional<HoaDon> getBySoHoaDon(String soHoaDon) {
            if (soHoaDon == null) return Optional.empty();
            return cacHoaDonThanhVien.values().stream().filter(h -> soHoaDon.equals(h.getSoHoaDon())).findFirst();
        }

        // Lấy theo luot kham
        @Override
        public synchronized Optional<HoaDon> getByLuotKham(int maLuotKham) {
            return cacHoaDonThanhVien.values().stream().filter(h -> h.getMaLuotKham() == maLuotKham).findFirst();
        }

        // Lấy theo benh nhan
        @Override
        public synchronized List<HoaDon> getByBenhNhan(int maBenhNhan) {
            return cacHoaDonThanhVien.values().stream().filter(h -> h.getMaBenhNhan() == maBenhNhan).toList();
        }

        // Lưu dữ liệu giao diện
        @Override
        public synchronized HoaDon save(HoaDon hoaDon) {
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
        public synchronized List<PhieuThu> getPhieuThuByHoaDon(int maHoaDon) {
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
        public synchronized List<PhieuHoanTra> getPhieuHoanTraByHoaDon(int maHoaDon) {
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
        public synchronized Optional<CongNoBenhNhan> getCongNoByHoaDon(int maHoaDon) {
            return cacKhoanNoThanhVien.stream().filter(d -> d.getMaHoaDon() == maHoaDon).findFirst();
        }

        // Lấy cong không theo benh nhan
        @Override
        public synchronized List<CongNoBenhNhan> getCongNoByBenhNhan(int maBenhNhan) {
            return cacKhoanNoThanhVien.stream().filter(d -> d.getMaBenhNhan() == maBenhNhan).toList();
        }

        // Lấy theo mã định danh
        @Override
        public synchronized Optional<HoaDon> getById(int id) {
            return Optional.ofNullable(cacHoaDonThanhVien.get(id));
        }

        // Lấy tất cả
        @Override
        public synchronized List<HoaDon> getAll() {
            return new ArrayList<>(cacHoaDonThanhVien.values());
        }

        // Lấy paged
        @Override
        public PhanTrangKetQua<HoaDon> getPaged(int pageIndex, int pageSize, ITieuChuan<HoaDon> specification) {
            return new PhanTrangKetQua<>(List.of(), 0, pageIndex, pageSize);
        }

        // Tìm
        @Override
        public List<HoaDon> find(ITieuChuan<HoaDon> specification) {
            return List.of();
        }

        // Xử lý exists
        @Override
        public boolean exists(ITieuChuan<HoaDon> specification) {
            return false;
        }

        // Đếm số lượng
        @Override
        public int count(ITieuChuan<HoaDon> specification) {
            return cacHoaDonThanhVien.size();
        }

        // Thêm dữ liệu giao diện
        @Override
        public void add(HoaDon entity) {
            save(entity);
        }

        // Cập nhật
        @Override
        public void update(HoaDon entity) {
            save(entity);
        }

        // Xóa
        @Override
        public void delete(HoaDon entity) {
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
        public void add(LuotKham entity) {
            save(entity);
        }

        // Cập nhật
        @Override
        public void update(LuotKham entity) {
            save(entity);
        }

        // Xóa
        @Override
        public void delete(LuotKham entity) {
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
        public List<LuotKham> getVisitsByDoctor(int maBacSi, LocalDate date) {
            return List.of();
        }

        // Lấy tiếp theo hàng chờ khám số
        @Override
        public int getNextQueueNumber(int maCoSo, int maKhoa, LocalDate date) {
            return 1;
        }

        // Lấy theo mã định danh
        @Override
        public Optional<LuotKham> getById(int id) {
            return Optional.ofNullable(cacLuotKhamThanhVien.get(id));
        }

        // Lấy tất cả
        @Override
        public List<LuotKham> getAll() {
            return new ArrayList<>(cacLuotKhamThanhVien.values());
        }

        // Lấy paged
        @Override
        public PhanTrangKetQua<LuotKham> getPaged(int pageIndex, int pageSize, ITieuChuan<LuotKham> specification) {
            return new PhanTrangKetQua<>(List.of(), 0, pageIndex, pageSize);
        }

        // Tìm
        @Override
        public List<LuotKham> find(ITieuChuan<LuotKham> specification) {
            return List.of();
        }

        // Xử lý exists
        @Override
        public boolean exists(ITieuChuan<LuotKham> specification) {
            return false;
        }

        // Đếm số lượng
        @Override
        public int count(ITieuChuan<LuotKham> specification) {
            return cacLuotKhamThanhVien.size();
        }
    }
}

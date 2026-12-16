package vn.clinicmanagement.desktop.modules.paraclinical;

import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauHandler;
import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamHandler;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuHandler;
import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaHandler;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;
import vn.clinicmanagement.domain.repositories.ITieuChuan;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.domain.service.ChiTietKetQuaXetNghiem;
import vn.clinicmanagement.domain.service.DanhMucDichVu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Composition root cho phân hệ Cận Lâm Sàng & Kết Quả CLS (Paraclinical Module).
 * Khởi tạo và lắp ráp sạch sẽ 4 Clean Architecture Handlers:
 * - RecordServiceResultHandler: Nhập kết quả định tính, định lượng và kết luận CLS
 * - GetServicesByVisitHandler: Lấy danh sách chỉ định dịch vụ theo lượt khám
 * - OrderServiceHandler: Bác sĩ/KTV chỉ định dịch vụ kỹ thuật
 * - CancelServiceOrderHandler: Hủy chỉ định dịch vụ kỹ thuật
 * Cùng với Repository:
 * - IChiDinhDichVuRepository: Quản lý phiếu chỉ định, chi tiết kết quả và danh mục dịch vụ
 */
public final class CanLamSangCompositionRoot {

    private static final KiemToanWriteConnection FALLBACK_AUDIT = new KiemToanWriteConnection() {
        @Override public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) {}
        @Override public void appendIndependently(HeThongKiemToanNhapLieu entry) {}
        @Override public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) {}
    };

    public record Services(
            RecordDichVuKetQuaHandler recordResult,
            GetDichVuTheoLuotKhamHandler getServices,
            YeuCauDichVuHandler orderService,
            CancelDichVuYeuCauHandler cancelOrder,
            IChiDinhDichVuRepository serviceRepository) {
        public Services {
            Objects.requireNonNull(recordResult, "recordResult");
            Objects.requireNonNull(getServices, "getServices");
            Objects.requireNonNull(orderService, "orderService");
            Objects.requireNonNull(cancelOrder, "cancelOrder");
            Objects.requireNonNull(serviceRepository, "serviceRepository");
        }

        // Lấy hồ sơ kết quả
        public RecordDichVuKetQuaHandler getRecordResult() { return recordResult; }
        // Lấy get các dịch vụ
        public GetDichVuTheoLuotKhamHandler getGetServices() { return getServices; }
        // Lấy chỉ định dịch vụ
        public YeuCauDichVuHandler getOrderService() { return orderService; }
        // Lấy hủy chỉ định
        public CancelDichVuYeuCauHandler getCancelOrder() { return cancelOrder; }
        // Lấy dịch vụ kho dữ liệu
        public IChiDinhDichVuRepository getServiceRepository() { return serviceRepository; }
    }

    private final Services services;

    public CanLamSangCompositionRoot(
            RecordDichVuKetQuaHandler recordResult,
            GetDichVuTheoLuotKhamHandler getServices,
            YeuCauDichVuHandler orderService,
            CancelDichVuYeuCauHandler cancelOrder,
            IChiDinhDichVuRepository serviceRepository) {
        this(new Services(recordResult, getServices, orderService, cancelOrder, serviceRepository));
    }

    public CanLamSangCompositionRoot(Services services) {
        this.services = Objects.requireNonNull(services, "services");
    }

    // Tạo mới thành phần
    public static Services create(
            RecordDichVuKetQuaHandler recordResult,
            GetDichVuTheoLuotKhamHandler getServices,
            YeuCauDichVuHandler orderService,
            CancelDichVuYeuCauHandler cancelOrder,
            IChiDinhDichVuRepository serviceRepository) {
        return new Services(recordResult, getServices, orderService, cancelOrder, serviceRepository);
    }

    // Tạo mới thành phần
    public static Services create(
            IChiDinhDichVuRepository serviceRepository,
            KiemToanWriteConnection auditWritePort) {
        Objects.requireNonNull(serviceRepository, "serviceRepository");
        Objects.requireNonNull(auditWritePort, "auditWritePort");

        RecordDichVuKetQuaHandler recordResult = new RecordDichVuKetQuaHandler(serviceRepository, auditWritePort);
        GetDichVuTheoLuotKhamHandler getServices = new GetDichVuTheoLuotKhamHandler(serviceRepository, auditWritePort);
        YeuCauDichVuHandler orderService = new YeuCauDichVuHandler(serviceRepository, auditWritePort);
        CancelDichVuYeuCauHandler cancelOrder = new CancelDichVuYeuCauHandler(serviceRepository, auditWritePort);

        return new Services(recordResult, getServices, orderService, cancelOrder, serviceRepository);
    }

    // Tạo mới thành phần
    public static Services create(
            IChiDinhDichVuRepository serviceRepository,
            ILuotKhamRepository visitRepository,
            KiemToanWriteConnection auditWritePort) {
        Objects.requireNonNull(serviceRepository, "serviceRepository");
        Objects.requireNonNull(visitRepository, "visitRepository");
        Objects.requireNonNull(auditWritePort, "auditWritePort");

        RecordDichVuKetQuaHandler recordResult = new RecordDichVuKetQuaHandler(
                serviceRepository, visitRepository, null, auditWritePort);
        GetDichVuTheoLuotKhamHandler getServices = new GetDichVuTheoLuotKhamHandler(serviceRepository, auditWritePort);
        YeuCauDichVuHandler orderService = new YeuCauDichVuHandler(serviceRepository, visitRepository, auditWritePort);
        CancelDichVuYeuCauHandler cancelOrder = new CancelDichVuYeuCauHandler(
                serviceRepository, visitRepository, null, auditWritePort);

        return new Services(recordResult, getServices, orderService, cancelOrder, serviceRepository);
    }

    // Tạo mới thành phần
    public static Services create(PhienVongDoiDichVu sessionLifecycle) {
        return createDefault();
    }

    // Tạo production
    public static Services createProduction() {
        return createProduction(vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh::findActiveSession);
    }

    // Tạo production
    public static Services createProduction(PhienVongDoiDichVu lifecycle) {
        return createProduction((vn.clinicmanagement.application.authorization.HoatDongPhienConnection) lifecycle);
    }

    // Tạo production
    private static Services createProduction(vn.clinicmanagement.application.authorization.HoatDongPhienConnection activeSessionPort) {
        var transactions = new vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy();
        var connections = new vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider(transactions);
        var audit = new vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository(
                connections, vn.clinicmanagement.infrastructure.persistence.SqlConnection::getConnection);
        var orders = new vn.clinicmanagement.infrastructure.persistence.service.ChiDinhDichVuRepository(connections);
        var visits = new vn.clinicmanagement.infrastructure.persistence.examination.LuotKhamRepository(connections);
        var authorization=new vn.clinicmanagement.application.authorization.PhanQuyenDichVu(activeSessionPort,
                new vn.clinicmanagement.infrastructure.persistence.identity.NhanVienRepository(connections),
                new vn.clinicmanagement.infrastructure.persistence.system.HeThongRepository(connections));
        var scope = new vn.clinicmanagement.infrastructure.persistence.service.PhamViGhiClsRepository(connections, authorization);
        var consumption=new vn.clinicmanagement.infrastructure.persistence.inventory.TieuHaoDichVuRepository(connections,transactions,authorization,audit);
        var billing = new vn.clinicmanagement.application.billing.ClsVienPhiDongBo(
                new vn.clinicmanagement.infrastructure.persistence.billing.HoaDonRepository(connections));
        return new Services(new RecordDichVuKetQuaHandler(orders, visits, transactions, audit, consumption, scope),
                new GetDichVuTheoLuotKhamHandler(orders, audit),
                new YeuCauDichVuHandler(orders, visits, transactions, audit, billing, scope),
                new CancelDichVuYeuCauHandler(orders, visits, transactions, audit, billing, scope), orders);
    }

    // Khởi tạo cấu hình mặc định cho màn hình
    public static Services createDefault() {
        InMemoryChiDinhDichVuRepository serviceRepo = new InMemoryChiDinhDichVuRepository();
        return create(serviceRepo, FALLBACK_AUDIT);
    }

    // Lấy các dịch vụ
    public Services getServices() {
        return services;
    }

    // Xử lý các dịch vụ
    public Services services() {
        return services;
    }

    // Lấy hồ sơ kết quả
    public RecordDichVuKetQuaHandler getRecordResult() {
        return services.recordResult();
    }

    // Lấy get các dịch vụ
    public GetDichVuTheoLuotKhamHandler getGetServices() {
        return services.getServices();
    }

    // Lấy chỉ định dịch vụ
    public YeuCauDichVuHandler getOrderService() {
        return services.orderService();
    }

    // Lấy hủy chỉ định
    public CancelDichVuYeuCauHandler getCancelOrder() {
        return services.cancelOrder();
    }

    // Lấy dịch vụ kho dữ liệu
    public IChiDinhDichVuRepository getServiceRepository() {
        return services.serviceRepository();
    }

    /**
     * In-memory implementation của {@link IChiDinhDichVuRepository} phục vụ chạy độc lập,
     * demo offline hoặc kiểm thử tích hợp không chạm CSDL thật.
     */
    public static final class InMemoryChiDinhDichVuRepository implements IChiDinhDichVuRepository {

        private final Map<Integer, ChiDinhDichVu> orders = new ConcurrentHashMap<>();
        private final List<ChiTietKetQuaXetNghiem> results = Collections.synchronizedList(new ArrayList<>());
        private final Map<Integer, DanhMucDichVu> catalog = new ConcurrentHashMap<>();
        private int idSeq = 1;

        // Lưu dữ liệu giao diện
        @Override
        public synchronized void save(ChiDinhDichVu chiDinh) {
            if (chiDinh != null) {
                if (chiDinh.getId() == null || chiDinh.getId() == 0) {
                    chiDinh.setId(idSeq++);
                }
                orders.put(chiDinh.getId(), chiDinh);
            }
        }

        // Lấy theo luot kham
        @Override
        public synchronized List<ChiDinhDichVu> getByLuotKham(int maLuotKham) {
            return orders.values().stream()
                    .filter(c -> c.getMaLuotKham() == maLuotKham)
                    .toList();
        }

        // Lấy ket qua theo chi dinh
        @Override
        public synchronized List<ChiTietKetQuaXetNghiem> getKetQuaByChiDinh(int maChiDinh) {
            return results.stream()
                    .filter(r -> r.getMaChiDinhDichVu() == maChiDinh)
                    .toList();
        }

        // Lưu ket qua
        @Override
        public synchronized void saveKetQua(ChiTietKetQuaXetNghiem ketQua) {
            if (ketQua != null) {
                results.removeIf(r -> r.getMaChiDinhDichVu() == ketQua.getMaChiDinhDichVu()
                        && Objects.equals(r.getTenChiSo(), ketQua.getTenChiSo()));
                results.add(ketQua);
            }
        }

        // Lấy dich vu theo mã định danh
        @Override
        public Optional<DanhMucDichVu> getDichVuById(int maDichVu) {
            return Optional.ofNullable(catalog.get(maDichVu));
        }

        private int serviceIdSeq = 100;

        // Tìm kiếm dich vu
        @Override
        public List<DanhMucDichVu> searchDichVu(String keyword, LoaiDichVu loaiDichVu) {
            return catalog.values().stream()
                    .filter(d -> loaiDichVu == null || d.getLoaiDichVu() == loaiDichVu)
                    .filter(d -> {
                        if (keyword == null || keyword.isBlank()) return true;
                        String kw = keyword.toLowerCase();
                        return (d.getTenDichVu() != null && d.getTenDichVu().toLowerCase().contains(kw))
                                || (d.getMaDichVu() != null && d.getMaDichVu().toLowerCase().contains(kw));
                    })
                    .toList();
        }

        // Lấy theo mã định danh
        @Override
        public Optional<ChiDinhDichVu> getById(int id) {
            return Optional.ofNullable(orders.get(id));
        }

        // Lấy tất cả
        @Override
        public List<ChiDinhDichVu> getAll() {
            return new ArrayList<>(orders.values());
        }

        // Lấy paged
        @Override
        public PhanTrangKetQua<ChiDinhDichVu> getPaged(int pageIndex, int pageSize, ITieuChuan<ChiDinhDichVu> specification) {
            List<ChiDinhDichVu> all = getAll();
            return new PhanTrangKetQua<>(all, all.size(), pageIndex, pageSize);
        }

        // Tìm
        @Override
        public List<ChiDinhDichVu> find(ITieuChuan<ChiDinhDichVu> specification) {
            return getAll();
        }

        // Xử lý exists
        @Override
        public boolean exists(ITieuChuan<ChiDinhDichVu> specification) {
            return !orders.isEmpty();
        }

        // Đếm số lượng
        @Override
        public int count(ITieuChuan<ChiDinhDichVu> specification) {
            return orders.size();
        }

        // Thêm dữ liệu giao diện
        @Override
        public void add(ChiDinhDichVu entity) {
            save(entity);
        }

        // Cập nhật
        @Override
        public void update(ChiDinhDichVu entity) {
            save(entity);
        }

        // Xóa
        @Override
        public void delete(ChiDinhDichVu entity) {
            if (entity != null && entity.getId() != null) {
                orders.remove(entity.getId());
            }
        }

        // Thêm dich vu
        public synchronized void addDichVu(DanhMucDichVu dv) {
            if (dv != null) {
                if (dv.getId() == null || dv.getId() == 0) {
                    dv.setId(serviceIdSeq++);
                }
                catalog.put(dv.getId(), dv);
            }
        }

        // Xóa trắng
        public void clear() {
            orders.clear();
            results.clear();
            catalog.clear();
        }
    }
}

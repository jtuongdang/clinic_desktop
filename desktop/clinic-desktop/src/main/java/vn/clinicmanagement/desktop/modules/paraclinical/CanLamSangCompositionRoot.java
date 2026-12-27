package vn.clinicmanagement.desktop.modules.paraclinical;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop;

import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;

import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauHandler;
import vn.clinicmanagement.application.cls.get.GetDichVuTheoLuotKhamHandler;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuHandler;
import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaHandler;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;
import vn.clinicmanagement.domain.repositories.ITieuChiLoc;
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

    private static final IKiemToanWriteRepository DU_PHONG_KIEM_TOAN = new IKiemToanWriteRepository() {
        @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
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

    private final Services cacDichVuThanhVien;

    public CanLamSangCompositionRoot(
            RecordDichVuKetQuaHandler recordResult,
            GetDichVuTheoLuotKhamHandler getServices,
            YeuCauDichVuHandler orderService,
            CancelDichVuYeuCauHandler cancelOrder,
            IChiDinhDichVuRepository serviceRepository) {
        this(new Services(recordResult, getServices, orderService, cancelOrder, serviceRepository));
    }

    public CanLamSangCompositionRoot(Services services) {
        this.cacDichVuThanhVien = Objects.requireNonNull(services, "services");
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
            IKiemToanWriteRepository auditWritePort) {
        Objects.requireNonNull(serviceRepository, "serviceRepository");
        Objects.requireNonNull(auditWritePort, "auditWritePort");

        RecordDichVuKetQuaHandler ketQuaBanGhi = PhanQuyenDesktop.gan(new RecordDichVuKetQuaHandler(serviceRepository, auditWritePort));
        GetDichVuTheoLuotKhamHandler layCacDichVu = PhanQuyenDesktop.gan(new GetDichVuTheoLuotKhamHandler(serviceRepository, auditWritePort));
        YeuCauDichVuHandler chiDinhDichVu = PhanQuyenDesktop.gan(new YeuCauDichVuHandler(serviceRepository, auditWritePort));
        CancelDichVuYeuCauHandler huyChiDinh = PhanQuyenDesktop.gan(new CancelDichVuYeuCauHandler(serviceRepository, auditWritePort));

        return new Services(ketQuaBanGhi, layCacDichVu, chiDinhDichVu, huyChiDinh, serviceRepository);
    }

    // Tạo mới thành phần
    public static Services create(
            IChiDinhDichVuRepository serviceRepository,
            ILuotKhamRepository visitRepository,
            IKiemToanWriteRepository auditWritePort) {
        Objects.requireNonNull(serviceRepository, "serviceRepository");
        Objects.requireNonNull(visitRepository, "visitRepository");
        Objects.requireNonNull(auditWritePort, "auditWritePort");

        RecordDichVuKetQuaHandler ketQuaBanGhi = PhanQuyenDesktop.gan(new RecordDichVuKetQuaHandler(
                serviceRepository, visitRepository, null, auditWritePort));
        GetDichVuTheoLuotKhamHandler layCacDichVu = PhanQuyenDesktop.gan(new GetDichVuTheoLuotKhamHandler(serviceRepository, auditWritePort));
        YeuCauDichVuHandler chiDinhDichVu = PhanQuyenDesktop.gan(new YeuCauDichVuHandler(serviceRepository, visitRepository, auditWritePort));
        CancelDichVuYeuCauHandler huyChiDinh = PhanQuyenDesktop.gan(new CancelDichVuYeuCauHandler(
                serviceRepository, visitRepository, null, auditWritePort));

        return new Services(ketQuaBanGhi, layCacDichVu, chiDinhDichVu, huyChiDinh, serviceRepository);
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
        return createProduction((ITraCuuPhienHoatDong) lifecycle);
    }

    // Tạo production
    private static Services createProduction(ITraCuuPhienHoatDong activeSessionPort) {
        var quanLyGiaoDich = new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy();
        var nguonKetNoi = new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider(quanLyGiaoDich);
        var kiemToan = new vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository(
                nguonKetNoi, vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection::getConnection);
        var cacChiDinh = new vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.ChiDinhDichVuRepository(nguonKetNoi);
        var cacLuotKham = new vn.clinicmanagement.infrastructure.persistence.khambenh.LuotKhamRepository(nguonKetNoi);
        var phanQuyen=new vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu(activeSessionPort,
                new vn.clinicmanagement.infrastructure.persistence.nhansu.NhanVienRepository(nguonKetNoi),
                new vn.clinicmanagement.infrastructure.persistence.hethong.HeThongRepository(nguonKetNoi));
        var phamVi = new vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.KiemTraPhamViGhiCanLamSang(nguonKetNoi, phanQuyen);
        var tieuHao=new vn.clinicmanagement.infrastructure.persistence.kho.TieuHaoDichVuRepository(nguonKetNoi,quanLyGiaoDich,phanQuyen,kiemToan);
        var vienPhi = new vn.clinicmanagement.application.billing.sync.ClsVienPhiDongBo(
                new vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonRepository(nguonKetNoi));
        return new Services(PhanQuyenDesktop.gan(new RecordDichVuKetQuaHandler(cacChiDinh, cacLuotKham, quanLyGiaoDich, kiemToan, tieuHao, phamVi)),
                PhanQuyenDesktop.gan(new GetDichVuTheoLuotKhamHandler(cacChiDinh, kiemToan,
                        cacChiDinh::getChiDinhTheoLuotKhamDuocPhep)),
                PhanQuyenDesktop.gan(new YeuCauDichVuHandler(cacChiDinh, cacLuotKham, quanLyGiaoDich, kiemToan, vienPhi, phamVi)),
                PhanQuyenDesktop.gan(new CancelDichVuYeuCauHandler(cacChiDinh, cacLuotKham, quanLyGiaoDich, kiemToan, vienPhi, phamVi)), cacChiDinh);
    }

    // Khởi tạo cấu hình mặc định cho màn hình
    public static Services createDefault() {
        InMemoryChiDinhDichVuRepository dichVuKhoLuuTru = new InMemoryChiDinhDichVuRepository();
        return create(dichVuKhoLuuTru, DU_PHONG_KIEM_TOAN);
    }

    // Lấy các dịch vụ
    public Services getServices() {
        return cacDichVuThanhVien;
    }

    // Xử lý các dịch vụ
    public Services services() {
        return cacDichVuThanhVien;
    }

    // Lấy hồ sơ kết quả
    public RecordDichVuKetQuaHandler getRecordResult() {
        return cacDichVuThanhVien.recordResult();
    }

    // Lấy get các dịch vụ
    public GetDichVuTheoLuotKhamHandler getGetServices() {
        return cacDichVuThanhVien.getServices();
    }

    // Lấy chỉ định dịch vụ
    public YeuCauDichVuHandler getOrderService() {
        return cacDichVuThanhVien.orderService();
    }

    // Lấy hủy chỉ định
    public CancelDichVuYeuCauHandler getCancelOrder() {
        return cacDichVuThanhVien.cancelOrder();
    }

    // Lấy dịch vụ kho dữ liệu
    public IChiDinhDichVuRepository getServiceRepository() {
        return cacDichVuThanhVien.serviceRepository();
    }

    /**
     * In-memory implementation của {@link IChiDinhDichVuRepository} phục vụ chạy độc lập,
     * demo offline hoặc kiểm thử tích hợp không chạm CSDL thật.
     */
    public static final class InMemoryChiDinhDichVuRepository implements IChiDinhDichVuRepository {

        private final Map<Integer, ChiDinhDichVu> cacChiDinhThanhVien = new ConcurrentHashMap<>();
        private final List<ChiTietKetQuaXetNghiem> cacKetQuaThanhVien = Collections.synchronizedList(new ArrayList<>());
        private final Map<Integer, DanhMucDichVu> danhMucThanhVien2 = new ConcurrentHashMap<>();
        private int boDemMa = 1;

        // Lưu dữ liệu giao diện
        @Override
        public synchronized void saveChiDinh(ChiDinhDichVu chiDinh) {
            if (chiDinh != null) {
                if (chiDinh.getId() == null || chiDinh.getId() == 0) {
                    chiDinh.setId(boDemMa++);
                }
                cacChiDinhThanhVien.put(chiDinh.getId(), chiDinh);
            }
        }

        // Lấy theo luot kham
        @Override
        public synchronized List<ChiDinhDichVu> getChiDinhTheoLuotKham(int maLuotKham) {
            return cacChiDinhThanhVien.values().stream()
                    .filter(c -> c.getMaLuotKham() == maLuotKham)
                    .toList();
        }

        // Lấy ket qua theo chi dinh
        @Override
        public synchronized List<ChiTietKetQuaXetNghiem> getKetQuaTheoChiDinh(int maChiDinh) {
            return cacKetQuaThanhVien.stream()
                    .filter(r -> r.getMaChiDinhDichVu() == maChiDinh)
                    .toList();
        }

        // Lưu ket qua
        @Override
        public synchronized void saveKetQua(ChiTietKetQuaXetNghiem ketQua) {
            if (ketQua != null) {
                cacKetQuaThanhVien.removeIf(r -> r.getMaChiDinhDichVu() == ketQua.getMaChiDinhDichVu()
                        && Objects.equals(r.getTenChiSo(), ketQua.getTenChiSo()));
                cacKetQuaThanhVien.add(ketQua);
            }
        }

        // Lấy dich vu theo mã định danh
        @Override
        public Optional<DanhMucDichVu> findDichVuTheoId(int maDichVu) {
            return Optional.ofNullable(danhMucThanhVien2.get(maDichVu));
        }

        private int maDichVuBoDem = 100;

        // Tìm kiếm dich vu
        @Override
        public List<DanhMucDichVu> findDichVu(String keyword, LoaiDichVu loaiDichVu) {
            return danhMucThanhVien2.values().stream()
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
        public Optional<ChiDinhDichVu> findTheoId(int id) {
            return Optional.ofNullable(cacChiDinhThanhVien.get(id));
        }

        // Lấy tất cả
        @Override
        public List<ChiDinhDichVu> getTatCa() {
            return new ArrayList<>(cacChiDinhThanhVien.values());
        }

        // Lấy paged
        @Override
        public PhanTrangKetQua<ChiDinhDichVu> getTheoTrang(int pageIndex, int pageSize, ITieuChiLoc<ChiDinhDichVu> specification) {
            List<ChiDinhDichVu> tatCa = getTatCa();
            return new PhanTrangKetQua<>(tatCa, tatCa.size(), pageIndex, pageSize);
        }

        // Tìm
        @Override
        public List<ChiDinhDichVu> findTheoTieuChi(ITieuChiLoc<ChiDinhDichVu> specification) {
            return getTatCa();
        }

        // Xử lý exists
        @Override
        public boolean tonTaiTheoTieuChi(ITieuChiLoc<ChiDinhDichVu> specification) {
            return !cacChiDinhThanhVien.isEmpty();
        }

        // Đếm số lượng
        @Override
        public int demTheoTieuChi(ITieuChiLoc<ChiDinhDichVu> specification) {
            return cacChiDinhThanhVien.size();
        }

        // Thêm dữ liệu giao diện
        @Override
        public void them(ChiDinhDichVu entity) {
            saveChiDinh(entity);
        }

        // Cập nhật
        @Override
        public void capNhat(ChiDinhDichVu entity) {
            saveChiDinh(entity);
        }

        // Xóa
        @Override
        public void xoa(ChiDinhDichVu entity) {
            if (entity != null && entity.getId() != null) {
                cacChiDinhThanhVien.remove(entity.getId());
            }
        }

        // Thêm dich vu
        public synchronized void addDichVu(DanhMucDichVu dv) {
            if (dv != null) {
                if (dv.getId() == null || dv.getId() == 0) {
                    dv.setId(maDichVuBoDem++);
                }
                danhMucThanhVien2.put(dv.getId(), dv);
            }
        }

        // Xóa trắng
        public void clear() {
            cacChiDinhThanhVien.clear();
            cacKetQuaThanhVien.clear();
            danhMucThanhVien2.clear();
        }
    }
}

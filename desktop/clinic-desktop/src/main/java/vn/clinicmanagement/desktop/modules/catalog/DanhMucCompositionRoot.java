package vn.clinicmanagement.desktop.modules.catalog;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop;

import vn.clinicmanagement.application.catalog.service.DanhMucDuLieuDichVu;

import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.catalog.interfaces.IDanhMucRepository;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.application.facility.create.CreatePhongHandler;
import vn.clinicmanagement.application.inventory.create.CreateMatHangHandler;
import vn.clinicmanagement.application.inventory.get.GetMatHangDanhMucHandler;
import vn.clinicmanagement.desktop.modules.paraclinical.CanLamSangCompositionRoot;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.danhmuc.DanhMucRepository;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.inventory.DonDatHang;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.Kho;
import vn.clinicmanagement.domain.inventory.PhieuNhapKho;
import vn.clinicmanagement.domain.inventory.PhieuXuatKho;
import vn.clinicmanagement.domain.inventory.KiemKe;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.repositories.IKhoRepository;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;
import vn.clinicmanagement.domain.service.DanhMucDichVu;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Composition root cho phân hệ Quản Trị Danh Mục Dùng Chung (Catalog Module - HD-INTEG-04).
 * Lắp ráp và cấu hình:
 * - CreateItemHandler: Tạo mới mặt hàng, thuốc, vật tư y tế
 * - GetItemCatalogHandler: Tra cứu danh mục dược & vật tư
 * - CreateRoomHandler: Tạo mới phòng khám / buồng kỹ thuật
 * - IKhoRepository: Kho lưu trữ hàng hóa, dược phẩm
 * - IPhongKhamRepository: Kho lưu trữ phòng khám & cơ sở vật chất
 * - IChiDinhDichVuRepository: Kho danh mục dịch vụ kỹ thuật, viện phí
 */
public final class DanhMucCompositionRoot {

    private static final IKiemToanWriteRepository DU_PHONG_KIEM_TOAN = new IKiemToanWriteRepository() {
        @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
    };

    private static final ITransactionBoundary TRUC_TIEP_QUAN_LY_GIAO_DICH = new ITransactionBoundary() {
        // Xử lý trong transaction
        @Override
        public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
            try {
                return operation.get();
            } catch (Exception ex) {
                return KetQua.failure("TX_ERROR", ex.getMessage());
            }
        }
    };

    // Tạo dữ liệu dịch vụ
    static DanhMucDuLieuDichVu createDataService(Services services, IDanhMucRepository catalogPort) {
        java.util.function.Consumer<DanhMucDichVu> themCucBoDichVu = services.serviceRepository()
                instanceof CanLamSangCompositionRoot.InMemoryChiDinhDichVuRepository boNho ? boNho::addDichVu : null;
        return new DanhMucDuLieuDichVu(services.serviceRepository(), services.inventoryRepository(),
                services.roomRepository(), services.createItem(), services.createRoom(), catalogPort, themCucBoDichVu,
                vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh::current,
                PhanQuyenDesktop::duocPhepDanhMuc);
    }

    public record Services(
            CreateMatHangHandler createItem,
            GetMatHangDanhMucHandler getItemCatalog,
            CreatePhongHandler createRoom,
            IKhoRepository inventoryRepository,
            IPhongKhamRepository roomRepository,
            IChiDinhDichVuRepository serviceRepository) {
        public Services {
            Objects.requireNonNull(createItem, "createItem");
            Objects.requireNonNull(getItemCatalog, "getItemCatalog");
            Objects.requireNonNull(createRoom, "createRoom");
            Objects.requireNonNull(inventoryRepository, "inventoryRepository");
            Objects.requireNonNull(roomRepository, "roomRepository");
            Objects.requireNonNull(serviceRepository, "serviceRepository");
        }

        // Lấy tạo mục
        public CreateMatHangHandler getCreateItem() { return createItem; }
        // Lấy get mục danh mục
        public GetMatHangDanhMucHandler getGetItemCatalog() { return getItemCatalog; }
        // Lấy tạo phòng khám
        public CreatePhongHandler getCreateRoom() { return createRoom; }
        // Lấy kho hàng kho dữ liệu
        public IKhoRepository getInventoryRepository() { return inventoryRepository; }
        // Lấy phòng khám kho dữ liệu
        public IPhongKhamRepository getRoomRepository() { return roomRepository; }
        // Lấy dịch vụ kho dữ liệu
        public IChiDinhDichVuRepository getServiceRepository() { return serviceRepository; }
    }

    private static volatile Services theHienThanhVien;

    private DanhMucCompositionRoot() {}

    // Lấy instance
    public static synchronized Services getInstance() {
        if (theHienThanhVien == null) {
            theHienThanhVien = createDefault();
        }
        return theHienThanhVien;
    }

    // Cấu hình
    public static synchronized void configure(Services services) {
        theHienThanhVien = Objects.requireNonNull(services, "services");
    }

    // Đặt lại
    public static synchronized void reset() {
        theHienThanhVien = null;
    }

    /** Tạo cổng kết nối JDBC cho màn hình Quản Lý Danh Mục. */
    public static IDanhMucRepository createDefaultCatalogPort() {
        try {
            JdbcGiaoDichQuanLy giaoDich = new JdbcGiaoDichQuanLy();
            JdbcConnectionProvider nhaCungCap = new JdbcConnectionProvider(giaoDich);
            return new DanhMucRepository(nhaCungCap);
        } catch (Throwable ignored) {
            return null;
        }
    }

    // Khởi tạo cấu hình mặc định cho màn hình
    public static Services createDefault() {
        InMemoryKhoRepository khoRepo = new InMemoryKhoRepository();
        seedDefaultItems(khoRepo);

        InMemoryPhongKhamRepository phongKhoLuuTru = new InMemoryPhongKhamRepository();
        seedDefaultRooms(phongKhoLuuTru);

        CanLamSangCompositionRoot.InMemoryChiDinhDichVuRepository dichVuKhoLuuTru =
                new CanLamSangCompositionRoot.InMemoryChiDinhDichVuRepository();
        seedDefaultServices(dichVuKhoLuuTru);

        return create(khoRepo, phongKhoLuuTru, dichVuKhoLuuTru, TRUC_TIEP_QUAN_LY_GIAO_DICH, DU_PHONG_KIEM_TOAN);
    }

    // Tạo mới thành phần
    public static Services create(
            IKhoRepository inventoryRepository,
            IPhongKhamRepository roomRepository,
            IChiDinhDichVuRepository serviceRepository) {
        return create(inventoryRepository, roomRepository, serviceRepository, TRUC_TIEP_QUAN_LY_GIAO_DICH, DU_PHONG_KIEM_TOAN);
    }

    // Tạo mới thành phần
    public static Services create(
            IKhoRepository inventoryRepository,
            IPhongKhamRepository roomRepository,
            IChiDinhDichVuRepository serviceRepository,
            ITransactionBoundary transactions,
            IKiemToanWriteRepository audit) {
        Objects.requireNonNull(inventoryRepository, "inventoryRepository");
        Objects.requireNonNull(roomRepository, "roomRepository");
        Objects.requireNonNull(serviceRepository, "serviceRepository");
        Objects.requireNonNull(transactions, "transactions");
        Objects.requireNonNull(audit, "audit");

        CreateMatHangHandler taoPhanTu = PhanQuyenDesktop.gan(new CreateMatHangHandler(inventoryRepository, transactions, audit));
        GetMatHangDanhMucHandler layPhanTuDanhMuc = PhanQuyenDesktop.gan(new GetMatHangDanhMucHandler(inventoryRepository, audit));
        CreatePhongHandler taoPhong = PhanQuyenDesktop.gan(new CreatePhongHandler(roomRepository, transactions, audit));

        return new Services(taoPhanTu, layPhanTuDanhMuc, taoPhong, inventoryRepository, roomRepository, serviceRepository);
    }

    // Xử lý seed mặc định các mục
    private static void seedDefaultItems(InMemoryKhoRepository repo) {
        MatHang phanTu1 = new MatHang();
        phanTu1.setMaItem("MED-PARA-500");
        phanTu1.setTenItem("Paracetamol 500mg");
        phanTu1.setLoaiItem(LoaiMatHang.THUOC);
        phanTu1.setHoatChat("Paracetamol");
        phanTu1.setHamLuong("500mg");
        phanTu1.setDonViCoBan("Viên");
        phanTu1.setGiaBanMacDinh(new BigDecimal("1500"));
        phanTu1.setHoatDong(true);
        repo.saveMatHang(phanTu1);

        MatHang phanTu2 = new MatHang();
        phanTu2.setMaItem("MED-AMOX-500");
        phanTu2.setTenItem("Amoxicillin 500mg");
        phanTu2.setLoaiItem(LoaiMatHang.THUOC);
        phanTu2.setHoatChat("Amoxicillin trihydrat");
        phanTu2.setHamLuong("500mg");
        phanTu2.setDonViCoBan("Viên");
        phanTu2.setGiaBanMacDinh(new BigDecimal("2500"));
        phanTu2.setHoatDong(true);
        repo.saveMatHang(phanTu2);

        MatHang phanTu3 = new MatHang();
        phanTu3.setMaItem("MED-IBU-400");
        phanTu3.setTenItem("Ibuprofen 400mg");
        phanTu3.setLoaiItem(LoaiMatHang.THUOC);
        phanTu3.setHoatChat("Ibuprofen");
        phanTu3.setHamLuong("400mg");
        phanTu3.setDonViCoBan("Viên");
        phanTu3.setGiaBanMacDinh(new BigDecimal("3000"));
        phanTu3.setHoatDong(true);
        repo.saveMatHang(phanTu3);
    }

    // Xử lý seed mặc định các phòng khám
    private static void seedDefaultRooms(InMemoryPhongKhamRepository repo) {
        PhongKham r1 = new PhongKham();
        r1.setMaPhong("PK-101");
        r1.setTenPhong("Phòng Khám Nội 01");
        r1.setMaKhoa(1);
        r1.setViTri("Tầng 1 - Khu A");
        r1.setHoatDong(true);
        repo.add(r1);

        PhongKham r2 = new PhongKham();
        r2.setMaPhong("PK-102");
        r2.setTenPhong("Phòng Khám Ngoại 01");
        r2.setMaKhoa(2);
        r2.setViTri("Tầng 1 - Khu B");
        r2.setHoatDong(true);
        repo.add(r2);

        PhongKham r3 = new PhongKham();
        r3.setMaPhong("PK-201");
        r3.setTenPhong("Phòng Siêu Âm Màu");
        r3.setMaKhoa(3);
        r3.setViTri("Tầng 2 - Khu CĐHA");
        r3.setHoatDong(true);
        repo.add(r3);
    }

    // Xử lý seed mặc định các dịch vụ
    private static void seedDefaultServices(CanLamSangCompositionRoot.InMemoryChiDinhDichVuRepository repo) {
        DanhMucDichVu dv1 = new DanhMucDichVu();
        dv1.setId(1);
        dv1.setMaDichVu("DV-XN-01");
        dv1.setTenDichVu("Tổng phân tích tế bào máu ngoại vi");
        dv1.setLoaiDichVu(LoaiDichVu.XET_NGHIEM);
        dv1.setDonGia(new BigDecimal("80000"));
        dv1.setGiaBHYT(new BigDecimal("50000"));
        dv1.setHoatDong(true);
        repo.addDichVu(dv1);

        DanhMucDichVu dv2 = new DanhMucDichVu();
        dv2.setId(2);
        dv2.setMaDichVu("DV-XN-02");
        dv2.setTenDichVu("Sinh hóa máu - Glucose lúc đói");
        dv2.setLoaiDichVu(LoaiDichVu.XET_NGHIEM);
        dv2.setDonGia(new BigDecimal("45000"));
        dv2.setGiaBHYT(new BigDecimal("30000"));
        dv2.setHoatDong(true);
        repo.addDichVu(dv2);

        DanhMucDichVu dv3 = new DanhMucDichVu();
        dv3.setId(3);
        dv3.setMaDichVu("DV-CDHA-01");
        dv3.setTenDichVu("Chụp X-Quang ngực thẳng");
        dv3.setLoaiDichVu(LoaiDichVu.CHAN_DOAN_HINH_ANH);
        dv3.setDonGia(new BigDecimal("120000"));
        dv3.setGiaBHYT(new BigDecimal("85000"));
        dv3.setHoatDong(true);
        repo.addDichVu(dv3);

        DanhMucDichVu dv4 = new DanhMucDichVu();
        dv4.setId(4);
        dv4.setMaDichVu("DV-CDHA-02");
        dv4.setTenDichVu("Siêu âm ổ bụng tổng quát");
        dv4.setLoaiDichVu(LoaiDichVu.CHAN_DOAN_HINH_ANH);
        dv4.setDonGia(new BigDecimal("150000"));
        dv4.setGiaBHYT(new BigDecimal("100000"));
        dv4.setHoatDong(true);
        repo.addDichVu(dv4);
    }

    /**
     * In-memory implementation của {@link IKhoRepository} cho phân hệ Catalog.
     */
    public static final class InMemoryKhoRepository implements IKhoRepository {
        private final Map<Integer, MatHang> cacPhanTuThanhVien = new ConcurrentHashMap<>();
        private final Map<Integer, Kho> cacKhoThanhVien = new ConcurrentHashMap<>();
        private final Map<Integer, TonKho> cacLoThanhVien = new ConcurrentHashMap<>();
        private int phanTuBoDem = 1;

        // Lấy mục theo mã định danh
        @Override
        public Optional<MatHang> findMatHangTheoId(int id) {
            return Optional.ofNullable(cacPhanTuThanhVien.get(id));
        }

        // Lấy mục theo mã
        @Override
        public Optional<MatHang> findMatHangTheoMa(String code) {
            if (code == null) return Optional.empty();
            return cacPhanTuThanhVien.values().stream()
                    .filter(i -> Objects.equals(i.getMaItem(), code))
                    .findFirst();
        }

        // Lưu mục
        @Override
        public synchronized MatHang saveMatHang(MatHang item) {
            if (item == null) return null;
            if (item.getId() == null || item.getId() == 0) {
                item.setId(phanTuBoDem++);
            }
            cacPhanTuThanhVien.put(item.getId(), item);
            return item;
        }

        // Tìm kiếm các mục
        @Override
        public List<MatHang> findMatHang(String keyword, Boolean hoatDong) {
            return cacPhanTuThanhVien.values().stream()
                    .filter(i -> {
                        if (hoatDong != null && i.isHoatDong() != hoatDong) return false;
                        if (keyword == null || keyword.isBlank()) return true;
                        String kw = keyword.toLowerCase();
                        return (i.getMaItem() != null && i.getMaItem().toLowerCase().contains(kw))
                                || (i.getTenItem() != null && i.getTenItem().toLowerCase().contains(kw))
                                || (i.getHoatChat() != null && i.getHoatChat().toLowerCase().contains(kw));
                    })
                    .toList();
        }

        // Lấy kho theo mã định danh
        @Override
        public Optional<Kho> findKhoTheoId(int id) {
            return Optional.ofNullable(cacKhoThanhVien.get(id));
        }

        // Lấy available batches
        @Override
        public List<TonKho> getDanhSachLoConTon(int maKho, int maItem) {
            return cacLoThanhVien.values().stream()
                    .filter(b -> b.getMaKho() == maKho && b.getMaItem() == maItem)
                    .toList();
        }

        // Lấy batches theo kho
        @Override
        public List<TonKho> getDanhSachLoTheoKho(int maKho) {
            return cacLoThanhVien.values().stream().filter(b -> b.getMaKho() == maKho).toList();
        }

        // Lấy hàng loạt theo mã định danh
        @Override
        public Optional<TonKho> findLoTheoId(int id) {
            return Optional.ofNullable(cacLoThanhVien.get(id));
        }

        // Lưu ton kho
        @Override
        public synchronized TonKho saveTonKho(TonKho tonKho) {
            if (tonKho != null && tonKho.getId() != null) {
                cacLoThanhVien.put(tonKho.getId(), tonKho);
            }
            return tonKho;
        }

        // Lưu phieu nhap kho
        @Override
        public PhieuNhapKho savePhieuNhapKho(PhieuNhapKho phieuNhapKho) {
            return phieuNhapKho;
        }

        // Lấy phieu nhap kho theo mã định danh
        @Override
        public Optional<PhieuNhapKho> findPhieuNhapKhoTheoId(int id) {
            return Optional.empty();
        }

        // Lưu phieu xuat kho
        @Override
        public PhieuXuatKho savePhieuXuatKho(PhieuXuatKho phieuXuatKho) {
            return phieuXuatKho;
        }

        // Lấy phieu xuat kho theo mã định danh
        @Override
        public Optional<PhieuXuatKho> findPhieuXuatKhoTheoId(int id) {
            return Optional.empty();
        }

        // Lưu purchase chỉ định
        @Override
        public DonDatHang saveYeuCauMuaHang(DonDatHang donDatHang) {
            return donDatHang;
        }

        // Lấy purchase chỉ định theo mã định danh
        @Override
        public Optional<DonDatHang> findYeuCauMuaHangTheoId(int id) {
            return Optional.empty();
        }

        // Lưu stocktake
        @Override
        public KiemKe savePhieuKiemKe(KiemKe stocktake) {
            return stocktake;
        }

        // Lấy stocktake theo mã định danh
        @Override
        public Optional<KiemKe> findPhieuKiemKeTheoId(int id) {
            return Optional.empty();
        }

        // Xóa trắng
        public void clear() {
            cacPhanTuThanhVien.clear();
            cacKhoThanhVien.clear();
            cacLoThanhVien.clear();
        }
    }

    /**
     * In-memory implementation của {@link IPhongKhamRepository} cho phân hệ Catalog.
     */
    public static final class InMemoryPhongKhamRepository implements IPhongKhamRepository {
        private final Map<Integer, PhongKham> khoThanhVien = new ConcurrentHashMap<>();
        private final Map<String, PhongKham> maToPhong = new ConcurrentHashMap<>();
        private int boDemMa = 1;

        // Lấy theo mã định danh
        @Override
        public Optional<PhongKham> findTheoId(int id) {
            return Optional.ofNullable(khoThanhVien.get(id));
        }

        // Lấy theo ma phong
        @Override
        public Optional<PhongKham> getByMaPhong(String maPhong) {
            if (maPhong == null) return Optional.empty();
            return Optional.ofNullable(maToPhong.get(maPhong.trim().toUpperCase()));
        }

        // Xử lý exists theo ma phong
        @Override
        public boolean existsByMaPhong(String maPhong) {
            if (maPhong == null) return false;
            return maToPhong.containsKey(maPhong.trim().toUpperCase());
        }

        // Lấy tất cả
        @Override
        public List<PhongKham> getAll() {
            return new ArrayList<>(khoThanhVien.values());
        }

        // Lấy đang hoạt động các phòng khám
        @Override
        public List<PhongKham> getPhongDangHoatDong() {
            return khoThanhVien.values().stream().filter(PhongKham::isHoatDong).toList();
        }

        // Lấy đang hoạt động các phòng khám trong phạm vi khoa phòng
        @Override
        public List<PhongKham> getPhongDangHoatDongTrongPhamVi(int facilityId, int departmentId) {
            return khoThanhVien.values().stream()
                    .filter(PhongKham::isHoatDong)
                    .filter(p -> departmentId <= 0 || p.getMaKhoa() == departmentId)
                    .toList();
        }

        // Lấy theo ma khoa
        @Override
        public List<PhongKham> getByMaKhoa(int maKhoa) {
            return khoThanhVien.values().stream().filter(p -> p.getMaKhoa() == maKhoa).toList();
        }

        // Lấy theo ma co so
        @Override
        public List<PhongKham> getByMaCoSo(int maCoSo) {
            return new ArrayList<>(khoThanhVien.values());
        }

        // Thêm dữ liệu giao diện
        @Override
        public synchronized void add(PhongKham phongKham) {
            if (phongKham == null) return;
            if (phongKham.getId() == null || phongKham.getId() == 0) {
                phongKham.setId(boDemMa++);
            }
            khoThanhVien.put(phongKham.getId(), phongKham);
            if (phongKham.getMaPhong() != null) {
                maToPhong.put(phongKham.getMaPhong().trim().toUpperCase(), phongKham);
            }
            if (phongKham.getTenPhong() != null) {
                maToPhong.put(phongKham.getTenPhong().trim().toUpperCase(), phongKham);
            }
        }

        // Cập nhật
        @Override
        public synchronized void update(PhongKham phongKham) {
            if (phongKham != null && phongKham.getId() != null) {
                khoThanhVien.put(phongKham.getId(), phongKham);
                if (phongKham.getMaPhong() != null) {
                    maToPhong.put(phongKham.getMaPhong().trim().toUpperCase(), phongKham);
                }
            }
        }

        // Xóa
        @Override
        public synchronized void delete(PhongKham phongKham) {
            if (phongKham != null && phongKham.getId() != null) {
                khoThanhVien.remove(phongKham.getId());
                if (phongKham.getMaPhong() != null) {
                    maToPhong.remove(phongKham.getMaPhong().trim().toUpperCase());
                }
            }
        }

        // Xóa trắng
        public void clear() {
            khoThanhVien.clear();
            maToPhong.clear();
        }
    }
}

package vn.clinicmanagement.desktop.modules.pharmacy;

import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.inventory.receive.NhapNhaCungCap;
import vn.clinicmanagement.application.inventory.retail.XuatLe;
import vn.clinicmanagement.application.prescription.approve.ApproveDonThuocHandler;
import vn.clinicmanagement.infrastructure.persistence.examination.LuotKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.inventory.NhapNhaCungCapRepository;
import vn.clinicmanagement.infrastructure.persistence.inventory.XuatLeRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.TransactionBoundary;
import vn.clinicmanagement.application.inventory.approve.ApproveKiemKeHandler;
import vn.clinicmanagement.application.inventory.dispense.DispenseDonThuocHandler;
import vn.clinicmanagement.application.inventory.get.GetTonKhoKhaDungHandler;
import vn.clinicmanagement.application.inventory.receive.ReceiveKhoTonKhoHandler;
import vn.clinicmanagement.domain.inventory.DonDatHang;
import vn.clinicmanagement.domain.inventory.FEFOPhanBoDichVu;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.Kho;
import vn.clinicmanagement.domain.inventory.PhieuNhapKho;
import vn.clinicmanagement.domain.inventory.PhieuXuatKho;
import vn.clinicmanagement.domain.inventory.KiemKe;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.domain.prescription.DonThuoc;
import vn.clinicmanagement.domain.repositories.IDonThuocRepository;
import vn.clinicmanagement.domain.repositories.IKhoRepository;
import vn.clinicmanagement.domain.repositories.ITieuChuan;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Composition root cho phân hệ Quản Lý Dược & Kho Tủ Trực (Pharmacy & Inventory).
 * Khởi tạo và lắp ráp 4 Clean Architecture Handlers:
 * - DispensePrescriptionHandler: Cấp phát đơn thuốc
 * - ReceiveWarehouseStockHandler: Nhập kho dược / vật tư
 * - GetStockAvailabilityHandler: Kiểm tra tồn kho khả dụng
 * - ApproveStocktakeHandler: Phê duyệt biên bản kiểm kê
 * Cùng với 2 Repositories:
 * - IKhoRepository: Quản lý kho, lô hàng, tồn kho, phiếu nhập/xuất, kiểm kê
 * - IDonThuocRepository: Quản lý đơn thuốc
 */
public final class NhaThuocCompositionRoot {

    private static final KiemToanWriteConnection DU_PHONG_KIEM_TOAN = new KiemToanWriteConnection() {
        @Override public void ghiTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
        @Override public void ghiDocLap(HeThongKiemToanNhapLieu entry) {}
        @Override public void ghiBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void ghiBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
    };

    private static final TransactionBoundary TRUC_TIEP_QUAN_LY_GIAO_DICH = new TransactionBoundary() {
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

    public record Services(
            DispenseDonThuocHandler dispensePrescription,
            ReceiveKhoTonKhoHandler receiveStock,
            GetTonKhoKhaDungHandler checkStock,
            ApproveKiemKeHandler approveStocktake,
            IKhoRepository khoRepository,
            IDonThuocRepository prescriptionRepository,
            vn.clinicmanagement.application.inventory.create.CreateMatHangHandler createItem,
            vn.clinicmanagement.application.inventory.create.CreateThuocDayDuHandler saveDrug, XuatLe retail,
            NhapNhaCungCap supplierReceipt, ApproveDonThuocHandler approvePrescription) {
        public Services(DispenseDonThuocHandler dispensePrescription,ReceiveKhoTonKhoHandler receiveStock,
                GetTonKhoKhaDungHandler checkStock,ApproveKiemKeHandler approveStocktake,IKhoRepository khoRepository,
                IDonThuocRepository prescriptionRepository,vn.clinicmanagement.application.inventory.create.CreateMatHangHandler createItem){
            this(dispensePrescription,receiveStock,checkStock,approveStocktake,khoRepository,prescriptionRepository,createItem,null,null,null,null);
        }
        public Services(DispenseDonThuocHandler dispensePrescription,ReceiveKhoTonKhoHandler receiveStock,
                GetTonKhoKhaDungHandler checkStock,ApproveKiemKeHandler approveStocktake,IKhoRepository khoRepository,
                IDonThuocRepository prescriptionRepository,vn.clinicmanagement.application.inventory.create.CreateMatHangHandler createItem,
                vn.clinicmanagement.application.inventory.create.CreateThuocDayDuHandler saveDrug){
            this(dispensePrescription,receiveStock,checkStock,approveStocktake,khoRepository,prescriptionRepository,createItem,saveDrug,null,null,null);
        }
        public Services(DispenseDonThuocHandler dispensePrescription,ReceiveKhoTonKhoHandler receiveStock,
                GetTonKhoKhaDungHandler checkStock,ApproveKiemKeHandler approveStocktake,IKhoRepository khoRepository,
                IDonThuocRepository prescriptionRepository,vn.clinicmanagement.application.inventory.create.CreateMatHangHandler createItem,
                vn.clinicmanagement.application.inventory.create.CreateThuocDayDuHandler saveDrug, XuatLe retail){
            this(dispensePrescription,receiveStock,checkStock,approveStocktake,khoRepository,prescriptionRepository,createItem,saveDrug,retail,null,null);
        }
        // Xử lý với thuốc biểu mẫu
        public Services withDrugForm(vn.clinicmanagement.application.inventory.create.CreateThuocDayDuHandler handler){
            return withPharmacyForms(handler,retail,supplierReceipt,approvePrescription);
        }
        // Xử lý với nhà thuốc forms
        private Services withPharmacyForms(vn.clinicmanagement.application.inventory.create.CreateThuocDayDuHandler handler,
                XuatLe retail, NhapNhaCungCap supplierReceipt, ApproveDonThuocHandler approvePrescription){
            return new Services(dispensePrescription,receiveStock,checkStock,approveStocktake,khoRepository,prescriptionRepository,createItem,handler,retail,supplierReceipt,approvePrescription);
        }
        public Services(DispenseDonThuocHandler dispensePrescription,ReceiveKhoTonKhoHandler receiveStock,
                GetTonKhoKhaDungHandler checkStock,ApproveKiemKeHandler approveStocktake,
                IKhoRepository khoRepository,IDonThuocRepository prescriptionRepository){
            this(dispensePrescription,receiveStock,checkStock,approveStocktake,khoRepository,prescriptionRepository,null);
        }
        public Services {
            Objects.requireNonNull(dispensePrescription, "dispensePrescription");
            Objects.requireNonNull(receiveStock, "receiveStock");
            Objects.requireNonNull(checkStock, "checkStock");
            Objects.requireNonNull(approveStocktake, "approveStocktake");
            Objects.requireNonNull(khoRepository, "khoRepository");
            Objects.requireNonNull(prescriptionRepository, "prescriptionRepository");
        }
    }

    private NhaThuocCompositionRoot() {
        // Lớp tiện ích/khởi tạo đối tượng.
    }

    // Tạo production
    public static Services createProduction(){
        var giaoDich=new vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy();
        var nhaCungCap=new vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider(giaoDich);
        var tonKho2=new vn.clinicmanagement.infrastructure.persistence.inventory.KhoRepository(nhaCungCap);
        var kiemToan=new vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository(nhaCungCap,vn.clinicmanagement.infrastructure.persistence.SqlConnection::getConnection);
        var cacDonThuoc = new vn.clinicmanagement.infrastructure.persistence.prescription.DonThuocRepository(nhaCungCap);
        var cacLuotKham = new LuotKhamRepository(nhaCungCap);
        var cacHoaDon = new vn.clinicmanagement.infrastructure.persistence.billing.HoaDonRepository(nhaCungCap);
        var donThuocVienPhi = new vn.clinicmanagement.application.billing.sync.DonThuocVienPhiDongBo(cacHoaDon);
        return create(tonKho2, cacDonThuoc, new FEFOPhanBoDichVu(), giaoDich, kiemToan, donThuocVienPhi)
            .withPharmacyForms(
                new vn.clinicmanagement.application.inventory.create.CreateThuocDayDuHandler(tonKho2,new vn.clinicmanagement.infrastructure.persistence.inventory.NhaThuocDanhSachRepository(nhaCungCap),giaoDich,kiemToan),
                new XuatLeRepository(nhaCungCap,giaoDich),
                new NhapNhaCungCapRepository(nhaCungCap, giaoDich, kiemToan),
                new ApproveDonThuocHandler(cacDonThuoc, cacLuotKham, giaoDich, kiemToan, donThuocVienPhi));
    }

    // Khởi tạo cấu hình mặc định cho màn hình
    public static Services createDefault() {
        InMemoryInventoryRepository khoRepo = new InMemoryInventoryRepository();
        IDonThuocRepository donThuocKhoLuuTru = new InMemoryPrescriptionRepository();
        FEFOPhanBoDichVu fefoDichVu = new FEFOPhanBoDichVu();

        Kho macDinhKho = new Kho();
        macDinhKho.setId(1);
        macDinhKho.setTenKho("Kho Tổng");
        macDinhKho.setLoaiKho(vn.clinicmanagement.domain.common.enums.LoaiKho.THUOC);
        macDinhKho.setTrangThai(vn.clinicmanagement.domain.common.enums.TrangThaiKho.HOAT_DONG);
        khoRepo.addKho(macDinhKho);

        return create(
                khoRepo,
                donThuocKhoLuuTru,
                fefoDichVu,
                TRUC_TIEP_QUAN_LY_GIAO_DICH,
                DU_PHONG_KIEM_TOAN
        );
    }

    // Tạo mới thành phần
    public static Services create(
            IKhoRepository khoRepository,
            IDonThuocRepository prescriptionRepository,
            FEFOPhanBoDichVu fefoService,
            TransactionBoundary transactions,
            KiemToanWriteConnection audit) {
        return create(khoRepository, prescriptionRepository, fefoService, transactions, audit, null);
    }

    // Tạo mới thành phần
    public static Services create(
            IKhoRepository khoRepository,
            IDonThuocRepository prescriptionRepository,
            FEFOPhanBoDichVu fefoService,
            TransactionBoundary transactions,
            KiemToanWriteConnection audit,
            vn.clinicmanagement.application.billing.sync.DonThuocVienPhiDongBo rxBilling) {
        Objects.requireNonNull(khoRepository, "khoRepository");
        Objects.requireNonNull(prescriptionRepository, "prescriptionRepository");
        Objects.requireNonNull(fefoService, "fefoService");
        Objects.requireNonNull(transactions, "transactions");
        Objects.requireNonNull(audit, "audit");

        DispenseDonThuocHandler capPhatDonThuoc = new DispenseDonThuocHandler(
                prescriptionRepository,
                khoRepository,
                fefoService,
                transactions,
                audit,
                rxBilling
        );
        ReceiveKhoTonKhoHandler nhanTonKho = new ReceiveKhoTonKhoHandler(
                khoRepository,
                transactions,
                audit
        );
        GetTonKhoKhaDungHandler kiemTraTonKho = new GetTonKhoKhaDungHandler(
                khoRepository,
                audit
        );
        ApproveKiemKeHandler duyetKiemKe = new ApproveKiemKeHandler(
                khoRepository,
                transactions,
                audit
        );

        return new Services(
                capPhatDonThuoc,
                nhanTonKho,
                kiemTraTonKho,
                duyetKiemKe,
                khoRepository,
                prescriptionRepository,
                new vn.clinicmanagement.application.inventory.create.CreateMatHangHandler(khoRepository,transactions,audit)
        );
    }

    public static final class InMemoryInventoryRepository implements IKhoRepository {
        private final Map<Integer, MatHang> cacPhanTuThanhVien = new ConcurrentHashMap<>();
        private final Map<Integer, TonKho> cacLoThanhVien = new ConcurrentHashMap<>();
        private final Map<Integer, Kho> cacKhoThanhVien = new ConcurrentHashMap<>();
        private final Map<Integer, PhieuNhapKho> nhapKhos = new ConcurrentHashMap<>();
        private final Map<Integer, PhieuXuatKho> xuatKhos = new ConcurrentHashMap<>();
        private final Map<Integer, DonDatHang> muaHangCacChiDinh = new ConcurrentHashMap<>();
        private final Map<Integer, KiemKe> cacKiemKe = new ConcurrentHashMap<>();

        private int phanTuBoDem = 1;
        private int loBoDem = 1;
        private int boDemNhapKho = 1;
        private int boDemXuatKho = 1;
        private int boDemDonDatHang = 1;
        private int boDemKiemKe = 1;

        // Thêm kho
        public void addKho(Kho kho) {
            if (kho != null && kho.getId() != null) {
                cacKhoThanhVien.put(kho.getId(), kho);
            }
        }

        // Lấy tất cả kho
        public List<Kho> getAllKho() {
            return new ArrayList<>(cacKhoThanhVien.values());
        }

        // Lấy mục theo mã định danh
        @Override
        public Optional<MatHang> getItemById(int id) {
            return Optional.ofNullable(cacPhanTuThanhVien.get(id));
        }

        // Lấy mục theo mã
        @Override
        public Optional<MatHang> getItemByCode(String code) {
            return cacPhanTuThanhVien.values().stream().filter(i -> Objects.equals(i.getMaItem(), code)).findFirst();
        }

        // Lưu mục
        @Override
        public synchronized MatHang saveItem(MatHang item) {
            if (item.getId() == null || item.getId() == 0) {
                item.setId(phanTuBoDem++);
            }
            cacPhanTuThanhVien.put(item.getId(), item);
            return item;
        }

        // Tìm kiếm các mục
        @Override
        public List<MatHang> searchItems(String keyword, Boolean hoatDong) {
            return cacPhanTuThanhVien.values().stream()
                    .filter(i -> {
                        if (hoatDong != null && i.isHoatDong() != hoatDong) return false;
                        if (keyword == null || keyword.isBlank()) return true;
                        String kw = keyword.toLowerCase();
                        return (i.getMaItem() != null && i.getMaItem().toLowerCase().contains(kw))
                                || (i.getTenItem() != null && i.getTenItem().toLowerCase().contains(kw));
                    })
                    .toList();
        }

        // Lấy kho theo mã định danh
        @Override
        public Optional<Kho> getKhoById(int id) {
            return Optional.ofNullable(cacKhoThanhVien.get(id));
        }

        // Lấy available batches
        @Override
        public List<TonKho> getAvailableBatches(int maKho, int maItem) {
            return cacLoThanhVien.values().stream()
                    .filter(b -> b.getMaKho() == maKho && b.getMaItem() == maItem)
                    .toList();
        }

        // Lấy batches theo kho
        @Override
        public List<TonKho> getBatchesByKho(int maKho) {
            return cacLoThanhVien.values().stream()
                    .filter(b -> b.getMaKho() == maKho)
                    .toList();
        }

        // Lấy hàng loạt theo mã định danh
        @Override
        public Optional<TonKho> getBatchById(int id) {
            return Optional.ofNullable(cacLoThanhVien.get(id));
        }

        // Lưu ton kho
        @Override
        public synchronized TonKho saveTonKho(TonKho tonKho) {
            if (tonKho.getId() == null || tonKho.getId() == 0) {
                tonKho.setId(loBoDem++);
            }
            cacLoThanhVien.put(tonKho.getId(), tonKho);
            return tonKho;
        }

        // Lưu phieu nhap kho
        @Override
        public synchronized PhieuNhapKho savePhieuNhapKho(PhieuNhapKho phieu) {
            if (phieu.getId() == null || phieu.getId() == 0) {
                phieu.setId(boDemNhapKho++);
            }
            nhapKhos.put(phieu.getId(), phieu);
            return phieu;
        }

        // Lấy phieu nhap kho theo mã định danh
        @Override
        public Optional<PhieuNhapKho> getPhieuNhapKhoById(int id) {
            return Optional.ofNullable(nhapKhos.get(id));
        }

        // Lưu phieu xuat kho
        @Override
        public synchronized PhieuXuatKho savePhieuXuatKho(PhieuXuatKho phieu) {
            if (phieu.getId() == null || phieu.getId() == 0) {
                phieu.setId(boDemXuatKho++);
            }
            xuatKhos.put(phieu.getId(), phieu);
            return phieu;
        }

        // Lấy phieu xuat kho theo mã định danh
        @Override
        public Optional<PhieuXuatKho> getPhieuXuatKhoById(int id) {
            return Optional.ofNullable(xuatKhos.get(id));
        }

        // Lưu purchase chỉ định
        @Override
        public synchronized DonDatHang savePurchaseOrder(DonDatHang don) {
            if (don.getId() == null || don.getId() == 0) {
                don.setId(boDemDonDatHang++);
            }
            muaHangCacChiDinh.put(don.getId(), don);
            return don;
        }

        // Lấy purchase chỉ định theo mã định danh
        @Override
        public Optional<DonDatHang> getPurchaseOrderById(int id) {
            return Optional.ofNullable(muaHangCacChiDinh.get(id));
        }

        // Lưu stocktake
        @Override
        public synchronized KiemKe saveStocktake(KiemKe stocktake) {
            if (stocktake.getId() == null || stocktake.getId() == 0) {
                stocktake.setId(boDemKiemKe++);
            }
            cacKiemKe.put(stocktake.getId(), stocktake);
            return stocktake;
        }

        // Lấy stocktake theo mã định danh
        @Override
        public Optional<KiemKe> getStocktakeById(int id) {
            return Optional.ofNullable(cacKiemKe.get(id));
        }
    }

    public static final class InMemoryPrescriptionRepository implements IDonThuocRepository {
        private final Map<Integer, DonThuoc> cacDonThuocThanhVien = new ConcurrentHashMap<>();
        private int boDemMa = 1;

        // Lấy theo luot kham mã định danh
        @Override
        public synchronized List<DonThuoc> getByLuotKhamId(int maLuotKham) {
            return cacDonThuocThanhVien.values().stream()
                    .filter(d -> d.getMaLuotKham() == maLuotKham)
                    .toList();
        }

        // Lấy theo mã định danh
        @Override
        public synchronized Optional<DonThuoc> getById(int id) {
            return Optional.ofNullable(cacDonThuocThanhVien.get(id));
        }

        // Lấy tất cả
        @Override
        public synchronized List<DonThuoc> getAll() {
            return new ArrayList<>(cacDonThuocThanhVien.values());
        }

        // Lấy paged
        @Override
        public PhanTrangKetQua<DonThuoc> getPaged(int pageIndex, int pageSize, ITieuChuan<DonThuoc> specification) {
            return new PhanTrangKetQua<>(List.of(), 0, pageIndex, pageSize);
        }

        // Tìm
        @Override
        public List<DonThuoc> find(ITieuChuan<DonThuoc> specification) {
            return List.of();
        }

        // Xử lý exists
        @Override
        public boolean exists(ITieuChuan<DonThuoc> specification) {
            return false;
        }

        // Đếm số lượng
        @Override
        public int count(ITieuChuan<DonThuoc> specification) {
            return cacDonThuocThanhVien.size();
        }

        // Thêm dữ liệu giao diện
        @Override
        public synchronized void add(DonThuoc entity) {
            if (entity.getId() == null || entity.getId() == 0) {
                entity.setId(boDemMa++);
            }
            cacDonThuocThanhVien.put(entity.getId(), entity);
        }

        // Cập nhật
        @Override
        public synchronized void update(DonThuoc entity) {
            if (entity.getId() != null) {
                cacDonThuocThanhVien.put(entity.getId(), entity);
            }
        }

        // Xóa
        @Override
        public synchronized void delete(DonThuoc entity) {
            if (entity != null && entity.getId() != null) {
                cacDonThuocThanhVien.remove(entity.getId());
            }
        }
    }
}

package vn.clinicmanagement.application.reports.get;

import vn.clinicmanagement.application.audit.KiemToanKetQua;
import vn.clinicmanagement.application.audit.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.QueryHandler;
import vn.clinicmanagement.application.reports.IKhoBaoCaoDuLieuNguon;
import vn.clinicmanagement.application.reports.KhoBaoCaoDuLieu;
import vn.clinicmanagement.application.reports.KhoBaoCaoMatHangDuLieu;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Xử lý truy vấn báo cáo xuất nhập tồn kho dược & cảnh báo hết hạn (RPT-01).
 * Thẩm quyền yêu cầu: ADMIN, DIRECTOR, PHARMACIST.
 */
public final class GetKhoBaoCaoHandler implements QueryHandler<GetKhoBaoCaoQuery, KhoBaoCaoDuLieu> {

    private static final Set<String> ALLOWED_ROLES = Set.of("ADMIN", "DIRECTOR", "PHARMACIST");

    private final IKhoBaoCaoDuLieuNguon dataSource;
    private final KiemToanWriteConnection auditWritePort;

    public GetKhoBaoCaoHandler(IKhoBaoCaoDuLieuNguon dataSource, KiemToanWriteConnection auditWritePort) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource");
        this.auditWritePort = auditWritePort;
    }

    public GetKhoBaoCaoHandler(IKhoBaoCaoDuLieuNguon dataSource) {
        this(dataSource, null);
    }

    public GetKhoBaoCaoHandler(IKhoRepository khoRepository, KiemToanWriteConnection auditWritePort) {
        this(fromRepository(khoRepository), auditWritePort);
    }

    public GetKhoBaoCaoHandler(IKhoRepository khoRepository) {
        this(fromRepository(khoRepository), null);
    }

    public GetKhoBaoCaoHandler(IKhoRepository khoRepository, IKhoBaoCaoDuLieuNguon dataSource) {
        this(dataSource != null ? dataSource : fromRepository(khoRepository), null);
    }

    public GetKhoBaoCaoHandler(IKhoRepository khoRepository, IKhoBaoCaoDuLieuNguon dataSource, KiemToanWriteConnection auditWritePort) {
        this(dataSource != null ? dataSource : fromRepository(khoRepository), auditWritePort);
    }

    private static IKhoBaoCaoDuLieuNguon fromRepository(IKhoRepository khoRepository) {
        Objects.requireNonNull(khoRepository, "khoRepository");
        return new IKhoBaoCaoDuLieuNguon() {
            @Override
            public List<TonKho> getBatches(Integer warehouseId) {
                if (warehouseId != null && warehouseId > 0) {
                    List<TonKho> list = khoRepository.getBatchesByKho(warehouseId);
                    return list != null ? list : List.of();
                }
                List<MatHang> allItems = khoRepository.searchItems(null, true);
                if (allItems == null) return List.of();
                List<TonKho> result = new ArrayList<>();
                for (MatHang item : allItems) {
                    if (item != null && item.getTonKhos() != null) result.addAll(item.getTonKhos());
                }
                if (result.isEmpty()) {
                    for (int k = 1; k <= 5; k++) {
                        List<TonKho> b = khoRepository.getBatchesByKho(k);
                        if (b != null) result.addAll(b);
                    }
                }
                return result;
            }

            @Override public MatHang getItemById(int itemId) { return khoRepository.getItemById(itemId).orElse(null); }

            @Override
            public List<MatHang> getAllItems() {
                List<MatHang> items = khoRepository.searchItems(null, true);
                return items != null ? items : List.of();
            }
        };
    }

    @Override
    public KetQua<KhoBaoCaoDuLieu> handle(GetKhoBaoCaoQuery query) {
        if (query == null) {
            return KetQua.failure("QUERY_INVALID", "Truy vấn báo cáo tồn kho dược phẩm không được để trống.");
        }

        if (!BaoCaoTruyVanHoTro.isRoleAllowed(query.getEffectiveRole(), ALLOWED_ROLES)) {
            BaoCaoTruyVanHoTro.logAudit(auditWritePort, query.getAuditActorContext(),
                    KiemToanTaiNguyenLoai.ITEM, 1, KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN);
            return KetQua.failure("AUTHZ_DENIED",
                    "Chỉ Quản trị viên (ADMIN), Giám đốc (DIRECTOR) hoặc Dược sĩ (PHARMACIST) mới có quyền truy cập báo cáo kho dược phẩm.");
        }

        LocalDate asOfDate = query.getToDate() != null ? query.getToDate() : LocalDate.now();
        int alertDays = query.getExpiryAlertDays();

        List<TonKho> batches;
        try {
            var context = query.getAuthorizationContext();
            batches = dataSource.getBatches(query.getWarehouseId(), context != null ? context.facilityId() : null);
            if (batches == null) batches = List.of();
        } catch (Exception ex) {
            return KetQua.failure("DATA_FETCH_FAILED", "Không thể lấy dữ liệu tồn kho: " + ex.getMessage());
        }

        Map<Integer, MatHang> itemMap = loadItemMap();
        Map<Integer, BigDecimal> itemTotalQuantities = sumQuantitiesByItem(batches);

        BigDecimal totalStockQuantity = BigDecimal.ZERO;
        BigDecimal totalStockValue = BigDecimal.ZERO;
        BigDecimal totalRetailValue = BigDecimal.ZERO;
        Set<Integer> uniqueItemIds = new HashSet<>();
        Set<Integer> lowStockItemIds = new HashSet<>();

        List<KhoBaoCaoMatHangDuLieu> items = new ArrayList<>();
        List<KhoBaoCaoMatHangDuLieu> expiryAlerts = new ArrayList<>();
        List<KhoBaoCaoMatHangDuLieu> lowStockAlerts = new ArrayList<>();

        int expiredCount = 0;
        int nearExpiryCount = 0;
        int stt = 1;

        for (TonKho tk : batches) {
            if (tk == null || tk.isDeleted()) continue;
            int itemId = tk.getMaItem();
            uniqueItemIds.add(itemId);

            MatHang item = itemMap.computeIfAbsent(itemId, dataSource::getItemById);
            String itemCode = (item != null && item.getMaItem() != null) ? item.getMaItem() : "ITM-" + itemId;
            String itemName = (item != null && item.getTenItem() != null) ? item.getTenItem() : "Dược phẩm #" + itemId;
            String unit = (item != null && item.getDonViCoBan() != null && !item.getDonViCoBan().isBlank()) ? item.getDonViCoBan() : "Đơn vị";

            BigDecimal qty = tk.getSoLuongTon() != null ? tk.getSoLuongTon() : BigDecimal.ZERO;
            BigDecimal importPrice = resolvePrice(tk.getGiaNhap(), item != null ? item.getGiaNhapMacDinh() : null);
            BigDecimal retailPrice = resolvePrice(tk.getGiaBan(), item != null ? item.getGiaBanMacDinh() : null);

            BigDecimal lineValue = qty.multiply(importPrice);
            totalStockQuantity = totalStockQuantity.add(qty);
            totalStockValue = totalStockValue.add(lineValue);
            totalRetailValue = totalRetailValue.add(qty.multiply(retailPrice));

            LocalDate exp = tk.getHanSuDung();
            var batchInfo = tk.getThongTinLoHang();
            Long daysToExpiry = exp != null ? ChronoUnit.DAYS.between(asOfDate, exp) : null;
            boolean isExpired = batchInfo.daHetHanTai(asOfDate);
            boolean isNearExpiry = batchInfo.sapHetHanTrongSoNgay(asOfDate, alertDays);
            if (isExpired) expiredCount++;
            else if (isNearExpiry) nearExpiryCount++;

            BigDecimal totalItemQty = itemTotalQuantities.getOrDefault(itemId, BigDecimal.ZERO);
            boolean isLowStock = item != null && item.getNguongTonKho().laDuoiNguongToiThieu(totalItemQty);
            if (isLowStock) lowStockItemIds.add(itemId);

            String status = isExpired ? "HẾT HẠN" : (isNearExpiry ? "CẬN HẠN" : "BÌNH THƯỜNG");
            String note = isExpired ? "ĐÃ HẾT HẠN - Khóa xuất kho ngay"
                    : (isNearExpiry ? "Ưu tiên cấp phát FEFO (còn " + daysToExpiry + " ngày)"
                    : (isLowStock ? "Dưới mức tồn tối thiểu" : ""));

            KhoBaoCaoMatHangDuLieu itemDto = new KhoBaoCaoMatHangDuLieu(
                    stt++, itemId, itemCode, itemName, unit, tk.getMaKho(),
                    "Kho Dược " + (tk.getMaKho() > 0 ? tk.getMaKho() : 1), tk.getSoLo(), exp,
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, qty,
                    importPrice, retailPrice, lineValue, daysToExpiry,
                    isExpired, isNearExpiry, isLowStock, status, note);

            items.add(itemDto);
            if (isExpired || isNearExpiry) expiryAlerts.add(itemDto);
            if (isLowStock) lowStockAlerts.add(itemDto);
        }

        KhoBaoCaoDuLieu dto = new KhoBaoCaoDuLieu(
                asOfDate, query.getWarehouseId(), uniqueItemIds.size(), totalStockQuantity,
                totalStockValue, totalRetailValue, expiredCount, nearExpiryCount,
                lowStockItemIds.size(), items, expiryAlerts, lowStockAlerts);

        BaoCaoTruyVanHoTro.logAudit(auditWritePort, query.getAuditActorContext(),
                KiemToanTaiNguyenLoai.ITEM, 1, KiemToanKetQua.SUCCESS, null);
        return KetQua.success(dto);
    }

    private Map<Integer, MatHang> loadItemMap() {
        Map<Integer, MatHang> itemMap = new HashMap<>();
        try {
            List<MatHang> allItems = dataSource.getAllItems();
            if (allItems != null) {
                for (MatHang it : allItems) {
                    if (it != null && it.getId() != null) itemMap.put(it.getId(), it);
                }
            }
        } catch (Exception ignored) {
        }
        return itemMap;
    }

    private static Map<Integer, BigDecimal> sumQuantitiesByItem(List<TonKho> batches) {
        Map<Integer, BigDecimal> totals = new HashMap<>();
        for (TonKho tk : batches) {
            if (tk == null || tk.isDeleted()) continue;
            BigDecimal qty = tk.getSoLuongTon() != null ? tk.getSoLuongTon() : BigDecimal.ZERO;
            totals.put(tk.getMaItem(), totals.getOrDefault(tk.getMaItem(), BigDecimal.ZERO).add(qty));
        }
        return totals;
    }

    private static BigDecimal resolvePrice(BigDecimal batchPrice, BigDecimal defaultPrice) {
        if (batchPrice != null && batchPrice.compareTo(BigDecimal.ZERO) > 0) return batchPrice;
        return defaultPrice != null ? defaultPrice : BigDecimal.ZERO;
    }
}

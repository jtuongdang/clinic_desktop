package vn.clinicmanagement.web.inventory;

import jakarta.servlet.http.HttpServletRequest;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.application.inventory.dispense.DispenseDonThuocHandler;
import vn.clinicmanagement.application.inventory.dispense.DispenseDonThuocCommand;
import org.springframework.web.bind.annotation.*;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuNhapNhaCungCapRepository;
import vn.clinicmanagement.application.inventory.interfaces.IPhieuXuatLeRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.infrastructure.persistence.kho.nhacungcap.PhieuNhapNhaCungCapRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.NhaThuocDanhSachRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.PhieuXuatLeRepository;
import vn.clinicmanagement.infrastructure.persistence.tutruc.TuTrucRepository;
import vn.clinicmanagement.web.common.ApiException;
import vn.clinicmanagement.web.security.HisAuthFilter;
import vn.clinicmanagement.web.security.HisSessionPrincipal;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/his/inventory")
public class HisInventoryController {

    public record RetailLineInput(int lotId, BigDecimal soLuong, BigDecimal vat, BigDecimal giamGia, String huongDan) {}
    public record RetailRequest(
            int warehouseId,
            String customerName,
            String customerPhone,
            String customerAddress,
            String note,
            List<RetailLineInput> lines) {}

    public record SupplierImportLineInput(
            int itemId, String maMatHang, String tenMatHang, String donVi,
            String soLo, String hanSuDung, BigDecimal soLuong,
            BigDecimal donGiaVon, BigDecimal phanTramVAT, BigDecimal phanTramGiamGia, BigDecimal giaBan) {}
    public record SupplierImportRequest(
            int warehouseId,
            int supplierId,
            String soHoaDon,
            String nguoiGiaoHang,
            String ghiChu,
            List<SupplierImportLineInput> lines) {}

    public record CabinetAdjustLine(int lotId, BigDecimal soLuong) {}
    public record CabinetAdjustRequest(
            int cabinetId,
            String type, // TRA_KHO_TONG | XUAT_HUY
            Integer destWarehouseId,
            String reason,
            List<CabinetAdjustLine> lines) {}

    public record CabinetReplenishLine(int itemId, BigDecimal soLuong) {}
    public record CabinetReplenishRequest(
            int cabinetId,
            int sourceWarehouseId,
            String note,
            List<CabinetReplenishLine> lines) {}

    private final NhaThuocDanhSachRepository pharmacyListRepo;
    private final PhieuXuatLeRepository retailRepo;
    private final PhieuNhapNhaCungCapRepository importRepo;
    private final TuTrucRepository cabinetRepo;
    private final DispenseDonThuocHandler dispenseHandler;
    private final PhanQuyenDichVu auth;

    public HisInventoryController(
            NhaThuocDanhSachRepository pharmacyListRepo,
            PhieuXuatLeRepository retailRepo,
            PhieuNhapNhaCungCapRepository importRepo,
            TuTrucRepository cabinetRepo, DispenseDonThuocHandler dispenseHandler, PhanQuyenDichVu auth) {
        this.pharmacyListRepo = pharmacyListRepo;
        this.retailRepo = retailRepo;
        this.importRepo = importRepo;
        this.cabinetRepo = cabinetRepo;
        this.dispenseHandler = dispenseHandler;
        this.auth = auth;
    }

    // ==================== 1. KHO NHÀ THUỐC (KHO_THUOC) ====================

    @GetMapping("/pharmacy/init")
    public Map<String, Object> pharmacyInit(HttpServletRequest req) {
        requireGrant(req, "KHO", HanhDongQuyen.XEM);
        PhanQuyenNguCanh ctx = requireContext(req);
        return Map.of(
                "warehouses", retailRepo.getDanhSachKho(ctx),
                "suppliers", importRepo.getDanhSachNhaCungCap(ctx),
                "drugs", importRepo.getDanhSachThuoc(ctx)
        );
    }

    @GetMapping("/pharmacy/tickets")
    public Map<String, Object> listPharmacyTickets(
            HttpServletRequest req,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(defaultValue = "") String keyword) {
        requireGrant(req, "KHO", HanhDongQuyen.XEM);
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        LocalDateTime fromDt = parseDateOr(from, LocalDate.now().minusDays(30)).atStartOfDay();
        LocalDateTime toDt = parseDateOr(to, LocalDate.now()).plusDays(1).atStartOfDay();
        var tickets = pharmacyListRepo.getDanhSachPhieu(p.facilityId(), fromDt, toDt);
        String kw = keyword.trim().toLowerCase(Locale.ROOT);
        if (!kw.isEmpty()) {
            tickets = tickets.stream().filter(t ->
                    (safe(t.ma()) + " " + safe(t.kho()) + " " + safe(t.loaiChiTiet()) + " " + safe(t.trangThai()))
                            .toLowerCase(Locale.ROOT).contains(kw)
            ).toList();
        }
        return Map.of("items", tickets, "total", tickets.size());
    }

    @GetMapping("/pharmacy/tickets/{type}/{id}")
    public List<INhaThuocDanhSachRepository.PhieuChiTietDong> getTicketDetail(
            HttpServletRequest req,
            @PathVariable String type,
            @PathVariable int id) {
        if ("DON_THUOC".equals(type)) requireGrant(req, "DON_THUOC", HanhDongQuyen.CAP_PHAT);
        else requireGrant(req, "KHO", HanhDongQuyen.XEM);
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        return pharmacyListRepo.getChiTietPhieu(type, id, p.facilityId());
    }

    @GetMapping("/pharmacy/prescriptions")
    public Map<String, Object> listPendingPrescriptions(
            HttpServletRequest req,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to) {
        requireGrant(req, "DON_THUOC", HanhDongQuyen.CAP_PHAT);
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        LocalDateTime fromDt = parseDateOr(from, LocalDate.now().minusDays(30)).atStartOfDay();
        LocalDateTime toDt = parseDateOr(to, LocalDate.now()).plusDays(1).atStartOfDay();
        var list = pharmacyListRepo.getDanhSachDonThuoc(p.facilityId(), fromDt, toDt);
        return Map.of("items", list, "total", list.size());
    }

    @PostMapping("/pharmacy/prescriptions/{prescriptionId}/dispense")
    public Map<String, Object> dispensePrescription(
            HttpServletRequest req,
            @PathVariable int prescriptionId,
            @RequestParam(required = false) Integer warehouseId) throws SQLException {
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        int warehouse = warehouseId != null ? warehouseId : 0;
        if (warehouse <= 0) try (Connection connection = SqlConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT TOP 1 k.id FROM dbo.DonThuoc d JOIN dbo.Kho k ON k.maCoSo=d.maCoSo "
                        + "WHERE d.id=? AND d.maCoSo=? AND d.isDeleted=0 AND k.isDeleted=0 "
                        + "AND k.trangThai='HOAT_DONG' AND k.loaiKho IN ('KHO_LE','KHO_TONG') "
                        + "ORDER BY CASE WHEN k.id=d.maKhoXuat THEN 0 WHEN k.loaiKho='KHO_LE' THEN 1 ELSE 2 END,k.id")) {
            statement.setInt(1, prescriptionId); statement.setInt(2, p.facilityId());
            try (ResultSet rows = statement.executeQuery()) { if (rows.next()) warehouse = rows.getInt(1); }
        }
        if (warehouse <= 0) throw new ApiException(400, "NO_WAREHOUSE", "Vui lòng chọn kho xuất hợp lệ.");
        var result = dispenseHandler.handle(new DispenseDonThuocCommand(prescriptionId, p.userId(), warehouse,
                p.toPhanQuyenNguCanh(), p.toKiemToanTacNhanNguCanh()));
        if (result.isFailure()) {
            var error = result.getError().orElseThrow();
            throw new ApiException(409, error.ma(), error.thongDiep());
        }
        var receipt = result.valueOrThrow();
        return Map.of("ok", true, "issueCode", receipt.soPhieuXuat(), "issueId", receipt.idPhieuXuat());
    }

    @GetMapping("/pharmacy/catalog")
    public Map<String, Object> listDrugCatalog(
            HttpServletRequest req,
            @RequestParam(required = false) Integer warehouseId,
            @RequestParam(defaultValue = "") String keyword) {
        requireGrant(req, "KHO", HanhDongQuyen.XEM);
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        var list = pharmacyListRepo.getDanhMucThuoc(p.facilityId(), warehouseId);
        String kw = keyword.trim().toLowerCase(Locale.ROOT);
        if (!kw.isEmpty()) {
            list = list.stream().filter(d ->
                    (safe(d.ma()) + " " + safe(d.ten()) + " " + safe(d.hoatChat()) + " " + safe(d.lo()) + " " + safe(d.nhom()))
                            .toLowerCase(Locale.ROOT).contains(kw)
            ).toList();
        }
        return Map.of("items", list, "total", list.size());
    }

    @GetMapping("/pharmacy/stock-card/{itemId}")
    public INhaThuocDanhSachRepository.TheKhoPhanTrang getStockCard(
            HttpServletRequest req,
            @PathVariable int itemId,
            @RequestParam(required = false) Integer warehouseId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int pageSize) {
        requireGrant(req, "KHO", HanhDongQuyen.XEM);
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        return pharmacyListRepo.getTheKhoPhanTrang(itemId, p.facilityId(), warehouseId, page, pageSize);
    }

    @GetMapping("/pharmacy/lots")
    public List<IPhieuXuatLeRepository.Lot> listRetailLots(
            HttpServletRequest req,
            @RequestParam int warehouseId) {
        requireGrant(req, "KHO", HanhDongQuyen.XEM);
        PhanQuyenNguCanh ctx = requireContext(req);
        return retailRepo.getDanhSachLoTon(warehouseId, ctx);
    }

    @PostMapping("/pharmacy/retail")
    public Map<String, Object> createRetailTicket(HttpServletRequest req, @RequestBody RetailRequest body) {
        PhanQuyenNguCanh ctx = requireContext(req);
        if (body == null || body.warehouseId() <= 0 || body.lines() == null || body.lines().isEmpty()) {
            throw new ApiException(400, "INVALID_RETAIL", "Vui lòng chọn kho và ít nhất 1 lô thuốc.");
        }
        var lotsById = new HashMap<Integer, IPhieuXuatLeRepository.Lot>();
        for (var l : retailRepo.getDanhSachLoTon(body.warehouseId(), ctx)) {
            lotsById.put(l.id(), l);
        }
        List<IPhieuXuatLeRepository.Line> lines = new ArrayList<>();
        for (var in : body.lines()) {
            var lot = lotsById.get(in.lotId());
            if (lot == null) throw new ApiException(404, "LOT_NOT_FOUND", "Không tìm thấy lô #" + in.lotId());
            lines.add(new IPhieuXuatLeRepository.Line(
                    lot,
                    in.soLuong() != null ? in.soLuong() : BigDecimal.ONE,
                    in.vat() != null ? in.vat() : BigDecimal.ZERO,
                    in.giamGia() != null ? in.giamGia() : BigDecimal.ZERO,
                    safe(in.huongDan()),
                    ""
            ));
        }
        var customer = new IPhieuXuatLeRepository.Customer(
                "", safe(body.customerName()), "", "", safe(body.customerAddress()),
                safe(body.customerPhone()), "", safe(body.note()), "");
        var ticket = new IPhieuXuatLeRepository.Ticket(UUID.randomUUID(), body.warehouseId(), LocalDate.now(), customer, lines);
        var res = retailRepo.savePhieuXuatLe(ticket, ctx);
        if (res.isFailure()) {
            throw new ApiException(400, "RETAIL_FAILED", res.getError().map(e -> e.thongDiep()).orElse("Không lưu được phiếu xuất lẻ."));
        }
        return Map.of("ok", true, "ticketCode", res.getValue().orElse(""));
    }

    @PostMapping("/pharmacy/supplier-import")
    public Map<String, Object> createSupplierImport(HttpServletRequest req, @RequestBody SupplierImportRequest body) {
        PhanQuyenNguCanh ctx = requireContext(req);
        if (body == null || body.warehouseId() <= 0 || body.supplierId() <= 0 || body.lines() == null || body.lines().isEmpty()) {
            throw new ApiException(400, "INVALID_IMPORT", "Vui lòng chọn kho, nhà cung cấp và ít nhất 1 dòng thuốc.");
        }
        List<IPhieuNhapNhaCungCapRepository.ReceiptLine> lines = new ArrayList<>();
        for (var l : body.lines()) {
            if (l.hanSuDung() == null || l.hanSuDung().isBlank()) {
                throw new ApiException(400, "EXPIRY_REQUIRED", "Cần nhập hạn dùng của từng lô thuốc.");
            }
            LocalDate exp = LocalDate.parse(l.hanSuDung().trim());
            lines.add(new IPhieuNhapNhaCungCapRepository.ReceiptLine(
                    l.itemId(), safe(l.maMatHang()), safe(l.tenMatHang()), safe(l.donVi()),
                    safe(l.soLo()), exp,
                    l.soLuong() != null ? l.soLuong() : BigDecimal.ONE,
                    l.donGiaVon() != null ? l.donGiaVon() : BigDecimal.ZERO,
                    l.phanTramVAT() != null ? l.phanTramVAT() : BigDecimal.ZERO,
                    l.phanTramGiamGia() != null ? l.phanTramGiamGia() : BigDecimal.ZERO,
                    l.giaBan() != null ? l.giaBan() : BigDecimal.ZERO
            ));
        }
        var draft = new IPhieuNhapNhaCungCapRepository.DraftReceipt(
                "", body.warehouseId(), body.supplierId(), LocalDate.now(), LocalDate.now(),
                safe(body.soHoaDon()), safe(body.nguoiGiaoHang()), safe(body.ghiChu()), lines, true);
        var res = importRepo.savePhieuNhapNhaCungCap(draft, ctx);
        if (res.isFailure()) {
            throw new ApiException(400, "IMPORT_FAILED", res.getError().map(e -> e.thongDiep()).orElse("Không lưu được phiếu nhập kho."));
        }
        return Map.of("ok", true, "receiptCode", res.getValue().orElse(""));
    }

    // ==================== 2. TỦ TRỰC VẬT TƯ (TU_TRUC) ====================

    @GetMapping("/cabinet/init")
    public Map<String, Object> cabinetInit(HttpServletRequest req) {
        requireGrant(req, "KHO", HanhDongQuyen.XEM);
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        PhanQuyenNguCanh ctx = requireContext(req);
        var cabinets = "ADMIN".equalsIgnoreCase(p.roleCode())
                ? cabinetRepo.getDanhSachTuTruc(p.facilityId())
                : cabinetRepo.getDanhSachTuTruc(ctx);
        return Map.of(
                "cabinets", cabinets,
                "supplyWarehouses", cabinetRepo.getDanhSachKhoCapVatTu(p.facilityId()),
                "returnWarehouses", cabinetRepo.getDanhSachKhoNhanVatTuTraVe(ctx)
        );
    }

    @GetMapping("/cabinet/{cabinetId}/tickets")
    public Map<String, Object> listCabinetTickets(
            HttpServletRequest req,
            @PathVariable int cabinetId,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to) {
        requireCabinet(req, cabinetId);
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        LocalDateTime fromDt = parseDateOr(from, LocalDate.now().minusDays(30)).atStartOfDay();
        LocalDateTime toDt = parseDateOr(to, LocalDate.now()).plusDays(1).atStartOfDay();
        var list = cabinetRepo.getDanhSachPhieuTuTruc(p.facilityId(), cabinetId, fromDt, toDt);
        return Map.of("items", list, "total", list.size());
    }

    @GetMapping("/cabinet/{cabinetId}/lots")
    public List<ITuTrucRepository.Lo> listCabinetLots(HttpServletRequest req, @PathVariable int cabinetId) {
        requireCabinet(req, cabinetId);
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        return cabinetRepo.getDanhSachLoTonKho(p.facilityId(), cabinetId);
    }

    @PostMapping("/cabinet/adjust")
    public Map<String, Object> adjustCabinet(HttpServletRequest req, @RequestBody CabinetAdjustRequest body) {
        PhanQuyenNguCanh ctx = requireContext(req);
        if (body == null || body.cabinetId() <= 0 || body.lines() == null || body.lines().isEmpty()) {
            throw new ApiException(400, "INVALID_ADJUST", "Vui lòng chọn tủ trực và ít nhất 1 lô vật tư.");
        }
        ITuTrucRepository.LoaiDieuChinh kind = "TRA_KHO_TONG".equalsIgnoreCase(body.type())
                ? ITuTrucRepository.LoaiDieuChinh.TRA_KHO_TONG
                : ITuTrucRepository.LoaiDieuChinh.XUAT_HUY;
        List<String> codes = new ArrayList<>();
        for (var l : body.lines()) {
            var cmd = new ITuTrucRepository.DieuChinhTon(
                    ctx, kind, body.cabinetId(), l.lotId(),
                    kind == ITuTrucRepository.LoaiDieuChinh.TRA_KHO_TONG ? body.destWarehouseId() : null,
                    l.soLuong() != null ? l.soLuong() : BigDecimal.ONE,
                    safe(body.reason())
            );
            var res = cabinetRepo.adjustTonKhoTuTruc(cmd);
            if (res.isFailure()) {
                throw new ApiException(400, "ADJUST_FAILED", res.getError().map(e -> e.thongDiep()).orElse("Không thực hiện được điều chỉnh tủ trực."));
            }
            res.getValue().ifPresent(codes::add);
        }
        return Map.of("ok", true, "codes", codes);
    }

    @PostMapping("/cabinet/replenish")
    public Map<String, Object> replenishCabinet(HttpServletRequest req, @RequestBody CabinetReplenishRequest body) {
        PhanQuyenNguCanh ctx = requireContext(req);
        if (body == null || body.cabinetId() <= 0 || body.sourceWarehouseId() <= 0
                || body.lines() == null || body.lines().isEmpty()) {
            throw new ApiException(400, "INVALID_REPLENISH", "Vui lòng chọn tủ trực, kho cấp và danh sách vật tư.");
        }
        List<ITuTrucRepository.DongYeuCau> lines = body.lines().stream()
                .map(l -> new ITuTrucRepository.DongYeuCau(l.itemId(), l.soLuong() != null ? l.soLuong() : BigDecimal.ONE))
                .toList();
        var reqCmd = new ITuTrucRepository.YeuCau(body.cabinetId(), body.sourceWarehouseId(), safe(body.note()), lines, ctx);
        var res = cabinetRepo.createYeuCauNhapBuTuTruc(reqCmd);
        if (res.isFailure()) {
            throw new ApiException(400, "REPLENISH_FAILED", res.getError().map(e -> e.thongDiep()).orElse("Không lập được phiếu nhập bù."));
        }
        return Map.of("ok", true, "code", res.getValue().orElse(""));
    }

    // ==================== HELPERS ====================

    /** Danh sách thuốc và đơn của bệnh nhân chỉ mở cho vai trò được cấp quyền kho hoặc cấp phát. */
    private void requireGrant(HttpServletRequest req, String module, HanhDongQuyen action) {
        if (auth.getPhamViDuLieu(requireContext(req), module, action).isEmpty()) {
            throw new ApiException(403, "AUTHORIZATION_DENIED", "Tài khoản không có quyền xem dữ liệu nhà thuốc.");
        }
    }

    /** Chỉ xem được tủ trực được giao; quản trị xem mọi tủ của cơ sở. */
    private void requireCabinet(HttpServletRequest req, int cabinetId) {
        requireGrant(req, "KHO", HanhDongQuyen.XEM);
        HisSessionPrincipal p = HisAuthFilter.requirePrincipal(req);
        var duocXem = "ADMIN".equalsIgnoreCase(p.roleCode()) ? cabinetRepo.getDanhSachTuTruc(p.facilityId()) : cabinetRepo.getDanhSachTuTruc(requireContext(req));
        if (duocXem.stream().noneMatch(t -> t.id() == cabinetId)) {
            throw new ApiException(403, "AUTHORIZATION_DENIED", "Tủ trực không thuộc phạm vi được giao.");
        }
    }

    private static PhanQuyenNguCanh requireContext(HttpServletRequest req) {
        HisAuthFilter.requirePrincipal(req);
        PhanQuyenNguCanh ctx = HisAuthFilter.currentContext();
        if (ctx == null || !ctx.isValid()) throw new ApiException(401, "UNAUTHORIZED", "Phiên làm việc không hợp lệ.");
        return ctx;
    }

    private static LocalDate parseDateOr(String raw, LocalDate fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try { return LocalDate.parse(raw.trim()); } catch (Exception e) { return fallback; }
    }

    private static String safe(String s) { return s == null ? "" : s.trim(); }
}

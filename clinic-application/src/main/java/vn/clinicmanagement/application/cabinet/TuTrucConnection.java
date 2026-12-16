package vn.clinicmanagement.application.cabinet;

import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.NhaThuocDanhSachReadConnection;
import vn.clinicmanagement.application.inventory.TieuHaoDichVuConnection;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Dữ liệu tủ trực, tách khỏi kho bán thuốc. Phiếu nhập bù là phiếu chuyển kho đến tủ. */
public interface TuTrucConnection {
    record Kho(int id, String name, String type) {
        public Kho(int id, String name) { this(id, name, null); }
        @Override public String toString() { return name; }
    }
    record Phieu(int id, String sourceType, String status, LocalDateTime createdAt,
                 LocalDateTime orderDate, String code, String executionCode, String type,
                 String patientType, String department, String location) {}
    record HaoPhiXetNghiem(long id, String orderCode, String serviceName) {}
    enum LoaiVatTuNhapBu { HOA_CHAT, VAT_TU }
    enum NhomTonKho { VAT_TU, THUOC, HOA_CHAT }
    record Lo(int id, int itemId, String code, String name, String unit, String batch, LocalDate expiry,
              BigDecimal quantity, String itemType, BigDecimal unitCost, String registrationNo) {
        public Lo(int id, int itemId, String code, String name, String unit, String batch, LocalDate expiry,
                  BigDecimal quantity, String itemType) {
            this(id, itemId, code, name, unit, batch, expiry, quantity, itemType, null, null);
        }
        public Lo(int id, int itemId, String code, String name, String unit, String batch, LocalDate expiry,
                  BigDecimal quantity) {
            this(id, itemId, code, name, unit, batch, expiry, quantity, null);
        }
        public Lo(int id, String code, String name, String unit, String batch, LocalDate expiry, BigDecimal quantity) {
            this(id, 0, code, name, unit, batch, expiry, quantity);
        }

        public LoaiVatTuNhapBu replenishmentCategory() {
            var group = stockCategory();
            if (group == NhomTonKho.HOA_CHAT) return LoaiVatTuNhapBu.HOA_CHAT;
            return group == NhomTonKho.VAT_TU ? LoaiVatTuNhapBu.VAT_TU : null;
        }

        public NhomTonKho stockCategory() {
            if ("THUOC".equalsIgnoreCase(itemType)) return NhomTonKho.THUOC;
            if ("HOA_CHAT".equalsIgnoreCase(itemType)) return NhomTonKho.HOA_CHAT;
            if (!"VAT_TU".equalsIgnoreCase(itemType)) return null;
            // Older catalogs use VAT_TU and the HC prefix for chemical reagents.
            return code != null && code.regionMatches(true, 0, "HC", 0, 2)
                    ? NhomTonKho.HOA_CHAT : NhomTonKho.VAT_TU;
        }
    }
    enum LoaiDieuChinh { TRA_KHO_TONG, XUAT_HUY }
    record DieuChinhTon(PhanQuyenNguCanh context, LoaiDieuChinh type, int cabinetId, int lotId,
                        Integer destinationWarehouseId, BigDecimal quantity, String reason) {}
    record NhuCauBu(long id, int itemId, String code, String name, String unit, BigDecimal quantityAvailable,
                    String patientCode, String patientName, String orderingRoom,
                    String gender, String ageText, String bhytNumber) {
        public NhuCauBu(long id, int itemId, String code, String name, String unit, BigDecimal quantityAvailable) {
            this(id, itemId, code, name, unit, quantityAvailable, "", "", "", "", "", "");
        }
    }
    record TonTheoLo(int itemId,String code,String name,String unit,String batch,LocalDate expiry,
                     BigDecimal opening,BigDecimal received,BigDecimal issued,BigDecimal ending) {}
    record GiaoDichTon(LocalDateTime occurredAt,int itemId,String code,String name,String unit,String batch,
                       String transactionType,String documentCode,BigDecimal delta,BigDecimal before,BigDecimal after) {}
    record BaoCaoTon(List<TonTheoLo> balances,List<GiaoDichTon> transactions) {
        public BaoCaoTon { balances=balances==null?List.of():List.copyOf(balances);transactions=transactions==null?List.of():List.copyOf(transactions); }
    }
    record ClaimNhuCau(long demandId,BigDecimal quantity) {}
    record DongYeuCau(int itemId, BigDecimal quantity,List<ClaimNhuCau> claims) {
        public DongYeuCau(int itemId,BigDecimal quantity){this(itemId,quantity,List.of());}
        public DongYeuCau { claims=claims==null?List.of():List.copyOf(claims); }
    }
    record YeuCau(int cabinetId, int sourceWarehouseId, String note, List<DongYeuCau> lines,
                  PhanQuyenNguCanh context, UUID operationKey, int departmentId) {
        public YeuCau(int cabinetId, int sourceWarehouseId, String note, List<DongYeuCau> lines,
                      PhanQuyenNguCanh context, UUID operationKey) {
            this(cabinetId, sourceWarehouseId, note, lines, context, operationKey,
                    context == null ? 0 : context.departmentId());
        }
        public YeuCau(int cabinetId, int sourceWarehouseId, String note, List<DongYeuCau> lines,
                      PhanQuyenNguCanh context) {
            this(cabinetId, sourceWarehouseId, note, lines, context, UUID.randomUUID());
        }
        public YeuCau { lines = lines == null ? List.of() : List.copyOf(lines); }
    }
    record DongChuyenKho(int id, int itemId, String code, String name, String unit,
                         BigDecimal requested, BigDecimal approved, BigDecimal issued, BigDecimal received) {}
    record LoChuyenKho(int id, int lineId, int batchId, String batch, LocalDate expiry,
                       BigDecimal issued, BigDecimal received) {}
    record ChuyenKho(int id, String code, String status, long version, List<DongChuyenKho> lines,
                     List<LoChuyenKho> lots) {
        public ChuyenKho(int id,String code,String status,long version,List<DongChuyenKho> lines){
            this(id,code,status,version,lines,List.of());
        }
        public ChuyenKho { lines = lines == null ? List.of() : List.copyOf(lines); lots=lots==null?List.of():List.copyOf(lots); }
    }
    record CapDuyet(int lineId, BigDecimal quantity) {}
    record PhanBoXuat(int lineId, int batchId, BigDecimal quantity) {}
    record PhanBoNhan(int allocationId, BigDecimal quantity, String reason) {}
    record DinhMucTuTruc(int itemId,BigDecimal minimum,BigDecimal target,BigDecimal maximum,long version) {}
    record KhoaTuTruc(int id,String name,boolean assigned) { @Override public String toString(){return name;} }
    record LuuDinhMuc(PhanQuyenNguCanh context,int cabinetId,int itemId,BigDecimal minimum,
                      BigDecimal target,BigDecimal maximum,long expectedVersion) {}
    record ThaoTac(int documentId, long expectedVersion, UUID operationKey, String reason,
                   PhanQuyenNguCanh context) {}
    record LenhDuyet(ThaoTac thaoTac, List<CapDuyet> lines) {
        public LenhDuyet { lines = lines == null ? List.of() : List.copyOf(lines); }
    }
    record LenhXuat(ThaoTac thaoTac, List<PhanBoXuat> allocations) {
        public LenhXuat { allocations = allocations == null ? List.of() : List.copyOf(allocations); }
    }
    record LenhNhan(ThaoTac thaoTac, List<PhanBoNhan> allocations) {
        public LenhNhan { allocations = allocations == null ? List.of() : List.copyOf(allocations); }
    }
    /** Lấy danh sách tủ trực đang hoạt động theo mã cơ sở. */
    List<Kho> getCabinets(int facilityId);

    /** Lấy danh sách tủ trực thuộc khoa và cơ sở của phiên đăng nhập hiện tại. */
    default List<Kho> getCabinets(PhanQuyenNguCanh context) { return context==null?List.of():getCabinets(context.facilityId()); }

    /** Lấy danh sách các khoa có tủ trực dành cho quản trị viên hoặc tài khoản có quyền duyệt. */
    default List<KhoaTuTruc> getDepartmentsWithCabinets(PhanQuyenNguCanh context) { return List.of(); }

    /** Lấy danh sách tủ trực theo khoa được chọn. */
    default List<Kho> getCabinets(PhanQuyenNguCanh context, int departmentId) { return getCabinets(context); }

    /** Lấy danh sách kho nguồn cung cấp vật tư cho tủ trực theo cơ sở. */
    List<Kho> getSupplyWarehouses(int facilityId);

    /** Lấy danh sách kho nguồn cung cấp vật tư trong phạm vi phiên đăng nhập. */
    default List<Kho> getSupplyWarehouses(PhanQuyenNguCanh context) { return context==null?List.of():getSupplyWarehouses(context.facilityId()); }

    /** Kho tổng và kho vật tư hoạt động tại cơ sở đang làm việc. */
    default List<Kho> getReturnWarehouses(PhanQuyenNguCanh context) { return List.of(); }

    /** Trả vật tư hoặc xuất hủy từ lô tủ trực, đồng thời ghi sổ tồn. */
    default KetQua<String> adjustStock(DieuChinhTon command) {
        return KetQua.failure("NOT_SUPPORTED", "Chưa hỗ trợ điều chỉnh tồn tủ trực.");
    }

    /** Lấy danh sách phiếu tủ trực trong khoảng thời gian theo cơ sở và tủ trực. */
    List<Phieu> getTickets(int facilityId, int cabinetId, LocalDateTime from, LocalDateTime until);

    /** Lấy danh sách phiếu tủ trực theo ngữ cảnh phiên đăng nhập hiện tại. */
    default List<Phieu> getTickets(PhanQuyenNguCanh context,int cabinetId,LocalDateTime from,LocalDateTime until) { return context==null?List.of():getTickets(context.facilityId(),cabinetId,from,until); }

    /** Lấy danh sách phiếu tủ trực theo khoa được chọn. */
    default List<Phieu> getTickets(PhanQuyenNguCanh context,int departmentId,int cabinetId,LocalDateTime from,LocalDateTime until) { return getTickets(context,cabinetId,from,until); }

    /** Lấy các ca xét nghiệm vừa ghi sổ hao phí tại tủ trực CLS trong phạm vi phiên đăng nhập. */
    default List<HaoPhiXetNghiem> getRecentPostedLabConsumption(PhanQuyenNguCanh context, int departmentId, int cabinetId) {
        return List.of();
    }

    /** Lấy danh sách lô tồn kho của một kho theo cơ sở. */
    List<Lo> getStock(int facilityId, int warehouseId);

    /** Lấy danh sách lô tồn kho trong phạm vi phiên đăng nhập. */
    default List<Lo> getStock(PhanQuyenNguCanh context,int warehouseId) { return context==null?List.of():getStock(context.facilityId(),warehouseId); }

    /** Kho và tủ trực đang hoạt động trong phạm vi được phép tra cứu tồn. */
    default List<Kho> getStockLookupWarehouses(PhanQuyenNguCanh context) { return List.of(); }

    /** Các lô của kho được phép tra cứu, kể cả lô đã hết tồn. */
    default List<Lo> getStockForLookup(PhanQuyenNguCanh context, int warehouseId) { return getStock(context, warehouseId); }

    /** Lấy danh mục vật tư đang hoạt động, kể cả vật tư chưa có lô tồn trong kho cấp. */
    default List<Lo> getActiveItems(PhanQuyenNguCanh context) { return List.of(); }

    /** Lấy bảng chi tiết các dòng vật tư của một phiếu tủ trực. */
    NhaThuocDanhSachReadConnection.Bang getDetails(int facilityId, int cabinetId, Phieu ticket);

    /** Lấy bảng chi tiết phiếu tủ trực trong phạm vi phiên đăng nhập. */
    default NhaThuocDanhSachReadConnection.Bang getDetails(PhanQuyenNguCanh context,int cabinetId,Phieu ticket) {
        if(context==null)throw new IllegalStateException("Phiên hiện tại không hợp lệ.");
        return getDetails(context.facilityId(),cabinetId,ticket);
    }

    /** Lấy bảng chi tiết phiếu tủ trực theo khoa được chọn. */
    default NhaThuocDanhSachReadConnection.Bang getDetails(PhanQuyenNguCanh context,int departmentId,int cabinetId,Phieu ticket) {
        return getDetails(context,cabinetId,ticket);
    }

    /** Lập yêu cầu nhập bù cơ số tủ trực ở trạng thái chờ duyệt, chưa trừ kho cấp. */
    KetQua<String> requestReplenishment(YeuCau request);

    /** Đọc thông tin đầy đủ của phiếu chuyển kho vào tủ trực. */
    default ChuyenKho getTransfer(int facilityId, int cabinetId, int documentId) {
        throw new UnsupportedOperationException("Chưa hỗ trợ đọc chi tiết chuyển kho.");
    }

    /** Đọc thông tin phiếu chuyển kho theo ngữ cảnh phiên đăng nhập. */
    default ChuyenKho getTransfer(PhanQuyenNguCanh context,int cabinetId,int documentId) {
        if(context==null)throw new IllegalStateException("Phiên hiện tại không hợp lệ.");
        return getTransfer(context.facilityId(),cabinetId,documentId);
    }

    /** Lấy cấu hình định mức cơ số tối thiểu, mục tiêu và tối đa của tủ trực. */
    default List<DinhMucTuTruc> getPar(PhanQuyenNguCanh context,int cabinetId) { return List.of(); }

    /** Lấy danh sách nhu cầu nhập bù phát sinh từ tiêu hao dịch vụ chưa được lập phiếu. */
    default List<NhuCauBu> getAvailableDemand(PhanQuyenNguCanh context,int cabinetId){return List.of();}

    /** Lấy nhu cầu nhập bù trong khoa được chọn của tủ trực. */
    default List<NhuCauBu> getAvailableDemand(PhanQuyenNguCanh context, int cabinetId, int departmentId) {
        return context != null && departmentId == context.departmentId()
                ? getAvailableDemand(context, cabinetId) : List.of();
    }

    /** Lấy báo cáo xuất nhập tồn theo kỳ của kho hoặc tủ trực. */
    default BaoCaoTon getStockMovement(PhanQuyenNguCanh context,int warehouseId,LocalDateTime from,LocalDateTime until){return new BaoCaoTon(List.of(),List.of());}

    /** Lấy danh sách khoa phòng kèm trạng thái được phân công quản lý tủ trực. */
    default List<KhoaTuTruc> getCabinetDepartments(PhanQuyenNguCanh context,int cabinetId) { return List.of(); }

    /** Lưu danh sách khoa phòng được phân công quản lý tủ trực. */
    default KetQua<Boolean> saveCabinetDepartments(PhanQuyenNguCanh context,int cabinetId,List<Integer> departmentIds) {
        return KetQua.failure("NOT_SUPPORTED","Chưa hỗ trợ gán tủ trực cho khoa/phòng.");
    }

    /** Lấy danh sách các bản ghi tiêu hao dịch vụ đang chờ xử lý lại. */
    default List<TieuHaoDichVuConnection.ChoXuLy> getPendingConsumption(PhanQuyenNguCanh context){return List.of();}

    /** Thử ghi sổ lại một bản ghi tiêu hao đang chờ sau khi đã bổ sung tồn kho. */
    default KetQua<TieuHaoDichVuConnection.BienNhan> retryPendingConsumption(PhanQuyenNguCanh context,long consumptionId){return KetQua.failure("NOT_SUPPORTED","Chưa hỗ trợ xử lý tiêu hao chờ.");}

    /** Lấy dữ liệu báo cáo tiêu hao vật tư theo khoa phòng trong khoảng thời gian. */
    default List<TieuHaoDichVuConnection.BaoCaoDong> getConsumptionReport(PhanQuyenNguCanh context,LocalDateTime from,LocalDateTime until){return List.of();}

    /** Lưu cấu hình định mức cơ số cho một vật tư trong tủ trực. */
    default KetQua<DinhMucTuTruc> savePar(LuuDinhMuc command) {
        return KetQua.failure("NOT_SUPPORTED","Chưa hỗ trợ cấu hình cơ số tủ trực.");
    }

    /** Duyệt phiếu yêu cầu nhập bù tủ trực. */
    default KetQua<ChuyenKho> approve(LenhDuyet command) {
        return KetQua.failure("NOT_SUPPORTED", "Chưa hỗ trợ duyệt phiếu tủ trực.");
    }

    /** Xuất kho nguồn theo lô cho phiếu nhập bù tủ trực đã duyệt. */
    default KetQua<ChuyenKho> issue(LenhXuat command) {
        return KetQua.failure("NOT_SUPPORTED", "Chưa hỗ trợ xuất phiếu tủ trực.");
    }

    /** Xác nhận nhận vật tư vào tủ trực từ phiếu đã xuất kho. */
    default KetQua<ChuyenKho> receive(LenhNhan command) {
        return KetQua.failure("NOT_SUPPORTED", "Chưa hỗ trợ nhận phiếu tủ trực.");
    }

    /** Hủy phiếu yêu cầu nhập bù khi chưa xuất kho. */
    default KetQua<ChuyenKho> cancel(ThaoTac command) {
        return KetQua.failure("NOT_SUPPORTED", "Chưa hỗ trợ hủy phiếu tủ trực.");
    }

    /** Đảo giao dịch phiếu tủ trực đã hoàn tất để hoàn tồn kho. */
    default KetQua<ChuyenKho> reverse(ThaoTac command) {
        return KetQua.failure("NOT_SUPPORTED", "Chưa hỗ trợ đảo phiếu tủ trực.");
    }
}

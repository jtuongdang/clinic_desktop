package vn.clinicmanagement.infrastructure.persistence.cabinet;

import vn.clinicmanagement.application.cabinet.TuTrucConnection;
import vn.clinicmanagement.application.inventory.TieuHaoDichVuConnection;
import vn.clinicmanagement.application.inventory.NhaThuocDanhSachReadConnection.Bang;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.authorization.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.PhanQuyenYeuCau;
import vn.clinicmanagement.application.audit.*;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.infrastructure.persistence.*;
import vn.clinicmanagement.infrastructure.persistence.inventory.NhaThuocDanhSachRepository;
import vn.clinicmanagement.infrastructure.persistence.inventory.TieuHaoDichVuRepository;
import java.math.BigDecimal;
import java.sql.*;
import java.time.*;
import java.util.*;

public final class TuTrucRepository implements TuTrucConnection {
    // Existing installations store cabinet subtypes such as TU_TRUC_CAP_CUU.
    private static final String CABINET = "k.loaiKho LIKE 'TU[_]TRUC%'";
    private static final String ACTIVE_WAREHOUSE = "k.maCoSo=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG'";
    private static final String DEPARTMENT_STOCK_SCOPE = " AND (NOT (" + CABINET + ") OR EXISTS ("
            + "SELECT 1 FROM dbo.TuTrucKhoKhoa m WHERE m.maKho=k.id AND m.maCoSo=k.maCoSo AND m.maKhoa=?))";
    private static final String RETURN_WAREHOUSE =
            "k.trangThai='HOAT_DONG' AND k.isDeleted=0 AND k.loaiKho IN ('VAT_TU','KHO_TONG','TONG_HOP')";
    private final JdbcConnectionProvider connections;
    private final JdbcGiaoDichQuanLy transactions;
    private final KiemToanWriteConnection audit;
    private final PhanQuyenDichVu authorization;
    private final TieuHaoDichVuRepository consumption;
    private final TuTrucChuyenKhoRepository transfers;

    public TuTrucRepository(JdbcConnectionProvider connections, JdbcGiaoDichQuanLy transactions,
                           KiemToanWriteConnection audit) {
        this(connections, transactions, audit, null);
    }

    public TuTrucRepository(JdbcConnectionProvider connections, JdbcGiaoDichQuanLy transactions,
                           KiemToanWriteConnection audit, PhanQuyenDichVu authorization) {
        this.connections = Objects.requireNonNull(connections);
        this.transactions = Objects.requireNonNull(transactions);
        this.audit = Objects.requireNonNull(audit);
        this.authorization = authorization;
        this.consumption = authorization==null?null:new TieuHaoDichVuRepository(connections,transactions,authorization,audit);
        this.transfers = new TuTrucChuyenKhoRepository(this.connections, this.transactions, this.audit, this);
    }

    /** Lấy danh sách tiêu hao dịch vụ đang chờ xử lý lại trong phạm vi phiên. */
    @Override public List<TieuHaoDichVuConnection.ChoXuLy> getPendingConsumption(PhanQuyenNguCanh context){return consumption==null?List.of():consumption.getPending(context);}

    /** Thử ghi sổ lại một bản ghi tiêu hao đang chờ sau khi bổ sung tồn kho. */
    @Override public KetQua<TieuHaoDichVuConnection.BienNhan> retryPendingConsumption(PhanQuyenNguCanh context,long id){return consumption==null?KetQua.failure("NOT_SUPPORTED","Chưa hỗ trợ xử lý tiêu hao chờ."):consumption.retryPending(context,id);}

    /** Lấy báo cáo tiêu hao vật tư theo khoa phòng trong khoảng thời gian. */
    @Override public List<TieuHaoDichVuConnection.BaoCaoDong> getConsumptionReport(PhanQuyenNguCanh context,LocalDateTime from,LocalDateTime until){return consumption==null?List.of():consumption.getReport(context,from,until);}

    /** Lấy tất cả tủ trực đang hoạt động theo cơ sở. */
    @Override public List<Kho> getCabinets(int facilityId) { return warehouses(facilityId, true); }

    /** Lấy tất cả kho nguồn cung cấp vật tư theo cơ sở. */
    @Override public List<Kho> getSupplyWarehouses(int facilityId) { return warehouses(facilityId, false); }

    /** Lấy danh sách tủ trực thuộc khoa và cơ sở của phiên đăng nhập hiện tại. */
    @Override public List<Kho> getCabinets(PhanQuyenNguCanh context){
        if(!isAuthorized(context,HanhDongQuyen.XEM))return List.of();
        String sql="SELECT k.id,k.tenKho FROM dbo.Kho k JOIN dbo.TuTrucKhoKhoa m ON m.maKho=k.id AND m.maCoSo=k.maCoSo WHERE k.maCoSo=? AND m.maKhoa=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG' AND "+CABINET+" ORDER BY k.tenKho,k.id";
        return scopedWarehouses(sql,context.facilityId(),context.departmentId());
    }

    /** Quyền duyệt chứng từ không mở rộng phạm vi khoa của tài khoản. */
    @Override public List<KhoaTuTruc> getDepartmentsWithCabinets(PhanQuyenNguCanh context){
        if(!canBrowseAllDepartments(context))return List.of();
        String sql="SELECT DISTINCT d.id,d.tenKhoa,CAST(1 AS BIT) FROM dbo.Khoa d JOIN dbo.TuTrucKhoKhoa m ON m.maKhoa=d.id AND m.maCoSo=d.maCoSo JOIN dbo.Kho k ON k.id=m.maKho AND k.maCoSo=m.maCoSo WHERE d.maCoSo=? AND d.isDeleted=0 AND d.hoatDong=1 AND k.isDeleted=0 AND k.trangThai='HOAT_DONG' AND "+CABINET+" ORDER BY d.tenKhoa,d.id";
        try(var lease=connections.acquire();var ps=lease.connection().prepareStatement(sql)){
            ps.setInt(1,context.facilityId());
            List<KhoaTuTruc> rows=new ArrayList<>();
            try(var rs=ps.executeQuery()){while(rs.next())rows.add(new KhoaTuTruc(rs.getInt(1),rs.getString(2),rs.getBoolean(3)));}
            return List.copyOf(rows);
        }catch(SQLException ex){throw new IllegalStateException("Không tải được danh sách khoa có tủ trực.",ex);}
    }

    /** Lấy danh sách tủ trực theo khoa được chọn khi tài khoản có quyền xem nhiều khoa. */
    @Override public List<Kho> getCabinets(PhanQuyenNguCanh context,int departmentId){
        if(departmentId<=0||context==null||departmentId==context.departmentId())return getCabinets(context);
        if(!canBrowseAllDepartments(context))return List.of();
        String sql="SELECT k.id,k.tenKho FROM dbo.Kho k JOIN dbo.TuTrucKhoKhoa m ON m.maKho=k.id AND m.maCoSo=k.maCoSo WHERE k.maCoSo=? AND m.maKhoa=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG' AND "+CABINET+" ORDER BY k.tenKho,k.id";
        return scopedWarehouses(sql,context.facilityId(),departmentId);
    }

    /** Lấy danh sách kho nguồn cung cấp vật tư trong phạm vi phiên đăng nhập. */
    @Override public List<Kho> getSupplyWarehouses(PhanQuyenNguCanh context){return isAuthorized(context,HanhDongQuyen.XEM)?getSupplyWarehouses(context.facilityId()):List.of();}

    @Override
    public List<Kho> getReturnWarehouses(PhanQuyenNguCanh context) {
        if (!isAuthorized(context, HanhDongQuyen.XUAT_KHO)) return List.of();
        String sql = "SELECT k.id,k.tenKho FROM dbo.Kho k WHERE k.maCoSo=? AND "
                + RETURN_WAREHOUSE + " ORDER BY k.tenKho,k.id";
        try (var lease = connections.acquire(); var statement = lease.connection().prepareStatement(sql)) {
            statement.setInt(1, context.facilityId());
            List<Kho> warehouses = new ArrayList<>();
            try (var result = statement.executeQuery()) {
                while (result.next()) warehouses.add(new Kho(result.getInt(1), result.getString(2)));
            }
            return List.copyOf(warehouses);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được kho nhận vật tư của cơ sở.", ex);
        }
    }

    @Override
    public KetQua<String> adjustStock(DieuChinhTon command) {
        if (command == null || !isAuthorized(command.context(), HanhDongQuyen.XUAT_KHO)) {
            return KetQua.failure("FORBIDDEN", "Phiên hiện tại không có quyền xuất vật tư tủ trực.");
        }
        var quantity = command.quantity();
        String reason = Objects.toString(command.reason(), "").strip();
        if (command.type() == null || command.cabinetId() <= 0 || command.lotId() <= 0
                || quantity == null || quantity.signum() <= 0 || quantity.stripTrailingZeros().scale() > 4
                || reason.length() > 500) {
            return KetQua.failure("INVALID", "Chọn đúng lô, nhập số lượng dương tối đa 4 chữ số thập phân và lý do tối đa 500 ký tự.");
        }
        boolean returning = command.type() == LoaiDieuChinh.TRA_KHO_TONG;
        Integer destination = command.destinationWarehouseId();
        if (returning ? destination == null || destination <= 0 || destination == command.cabinetId()
                : destination != null) {
            return KetQua.failure("INVALID_DESTINATION", "Chọn kho nhận hợp lệ cho phiếu trả vật tư.");
        }
        var context = command.context();
        return transactions.inTransaction(() -> {
            if (!cabinetMapped(context, command.cabinetId())) {
                return KetQua.failure("FORBIDDEN", "Tủ trực không thuộc phạm vi làm việc hiện tại.");
            }
            try (var lease = connections.acquire()) {
                Connection connection = lease.connection();
                if (returning && !canReceiveReturn(connection, context.facilityId(), destination)) {
                    return KetQua.failure("INVALID_DESTINATION", "Kho nhận phải đang hoạt động và thuộc cơ sở hiện tại.");
                }
                var posted = TuTrucDieuChinhRepository.post(connection, command, reason);
                if (posted == null) {
                    return KetQua.failure("INSUFFICIENT_STOCK",
                            "Lô không còn khả dụng hoặc không đủ tồn. Vui lòng tải lại và kiểm tra số lượng.");
                }
                transfers.auditAction(context, posted.id(), KiemToanHanhDongMa.INV_ISSUE_CREATED);
                return KetQua.success(posted.code());
            } catch (SQLException ex) {
                throw new IllegalStateException("Không thể ghi phiếu điều chỉnh tủ trực.", ex);
            }
        });
    }

    private static boolean canReceiveReturn(Connection connection, int facilityId, int warehouseId) throws SQLException {
        String sql = "SELECT 1 FROM dbo.Kho k WITH (HOLDLOCK) WHERE k.id=? AND k.maCoSo=? AND " + RETURN_WAREHOUSE;
        try (var statement = connection.prepareStatement(sql)) {
            statement.setInt(1, warehouseId);
            statement.setInt(2, facilityId);
            try (var result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    /** Lấy danh sách phiếu tủ trực trong phạm vi khoa phòng của phiên đăng nhập. */
    @Override public List<Phieu> getTickets(PhanQuyenNguCanh context,int cabinetId,LocalDateTime from,LocalDateTime until){
        if(!isAuthorized(context,HanhDongQuyen.XEM)||!cabinetMapped(context,cabinetId))return List.of();
        return getTicketsScoped(context.facilityId(),isAdmin(context)?null:context.departmentId(),cabinetId,from,until);
    }

    /** Lấy danh sách phiếu tủ trực theo khoa được chọn cho tài khoản có quyền xem nhiều khoa. */
    @Override public List<Phieu> getTickets(PhanQuyenNguCanh context,int departmentId,int cabinetId,LocalDateTime from,LocalDateTime until){
        if(departmentId<=0||context==null||departmentId==context.departmentId())return getTickets(context,cabinetId,from,until);
        return canBrowseAllDepartments(context)&&cabinetMapped(context.facilityId(),departmentId,cabinetId)
                ?getTicketsScoped(context.facilityId(),departmentId,cabinetId,from,until):List.of();
    }

    @Override
    public List<HaoPhiXetNghiem> getRecentPostedLabConsumption(
            PhanQuyenNguCanh context, int departmentId, int cabinetId) {
        if (context == null || cabinetId <= 0) return List.of();
        int scopedDepartment = departmentId > 0 ? departmentId : context.departmentId();
        boolean canView = scopedDepartment == context.departmentId()
                ? isAuthorized(context, HanhDongQuyen.XEM) : canBrowseAllDepartments(context);
        if (!canView) return List.of();

        String sql = """
                SELECT h.id,
                       COALESCE(NULLIF(cd.maPhieuChiDinh, ''), CONCAT('CD-', cd.id)) orderCode,
                       dv.tenDichVu
                FROM dbo.TuTrucTieuHao h
                JOIN dbo.ChiDinhDichVu cd ON cd.id = h.maChiDinhDichVu
                JOIN dbo.DanhMucDichVu dv ON dv.id = h.maDichVu AND dv.loaiDichVu = 'XET_NGHIEM'
                JOIN dbo.Kho k ON k.id = ? AND k.maCoSo = h.maCoSo
                    AND k.loaiKho = 'TU_TRUC_CLS' AND k.isDeleted = 0 AND k.trangThai = 'HOAT_DONG'
                JOIN dbo.TuTrucKhoKhoa m ON m.maKho = k.id AND m.maCoSo = k.maCoSo AND m.maKhoa = h.maKhoa
                WHERE h.maCoSo = ? AND h.maKhoa = ? AND h.trangThai = 'POSTED'
                  AND h.executedAt >= DATEADD(DAY, -1, SYSUTCDATETIME())
                  AND EXISTS (SELECT 1 FROM dbo.TuTrucTieuHaoDong d
                              WHERE d.maTieuHao = h.id AND d.maKho = k.id AND d.soLuongThucTe > 0)
                ORDER BY h.executedAt DESC, h.id DESC
                """;
        try (var lease = connections.acquire(); var statement = lease.connection().prepareStatement(sql)) {
            statement.setInt(1, cabinetId);
            statement.setInt(2, context.facilityId());
            statement.setInt(3, scopedDepartment);
            statement.setQueryTimeout(5);
            List<HaoPhiXetNghiem> notices = new ArrayList<>();
            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    notices.add(new HaoPhiXetNghiem(rows.getLong("id"), rows.getString("orderCode"),
                            rows.getString("tenDichVu")));
                }
            }
            return List.copyOf(notices);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được thông báo tiêu hao xét nghiệm.", ex);
        }
    }

    /** Lấy danh sách lô tồn kho của một kho hoặc tủ trực thuộc phạm vi phiên đăng nhập. */
    @Override public List<Lo> getStock(PhanQuyenNguCanh context,int warehouseId){return isAuthorized(context,HanhDongQuyen.XEM)&&warehouseScoped(context,warehouseId)?getStock(context.facilityId(),warehouseId):List.of();}

    @Override
    public List<Kho> getStockLookupWarehouses(PhanQuyenNguCanh context) {
        if (!isAuthorized(context, HanhDongQuyen.XEM)) return List.of();
        boolean admin = isAdmin(context);
        String sql = "SELECT k.id,k.tenKho,k.loaiKho FROM dbo.Kho k WHERE " + ACTIVE_WAREHOUSE
                + (admin ? "" : DEPARTMENT_STOCK_SCOPE) + " ORDER BY k.tenKho,k.id";
        try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, context.facilityId());
            if (!admin) ps.setInt(2, context.departmentId());
            List<Kho> warehouses = new ArrayList<>();
            try (var rs = ps.executeQuery()) {
                while (rs.next()) warehouses.add(new Kho(rs.getInt(1), rs.getString(2), rs.getString(3)));
            }
            return List.copyOf(warehouses);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh sách kho tra cứu tồn.", ex);
        }
    }

    @Override
    public List<Lo> getStockForLookup(PhanQuyenNguCanh context, int warehouseId) {
        if (!isAuthorized(context, HanhDongQuyen.XEM) || !warehouseScoped(context, warehouseId)) return List.of();
        return readStock(context.facilityId(), warehouseId, true);
    }

    /** Lấy toàn bộ danh mục vật tư đang hoạt động để lập định mức cơ số. */
    @Override public List<Lo> getActiveItems(PhanQuyenNguCanh context){
        if(!isAuthorized(context,HanhDongQuyen.XEM))return List.of();
        String sql = """
                SELECT i.id,i.maItem,i.tenItem,i.donViCoBan,i.loaiItem
                FROM dbo.Item i
                WHERE i.isDeleted=0 AND i.hoatDong=1 AND i.loaiItem IN ('VAT_TU','HOA_CHAT')
                ORDER BY i.tenItem,i.id
                """;
        try(var lease=connections.acquire();var ps=lease.connection().prepareStatement(sql);var rs=ps.executeQuery()){
            List<Lo> rows = new ArrayList<>();
            while (rs.next()) rows.add(new Lo(0, rs.getInt(1), rs.getString(2), rs.getString(3),
                    rs.getString(4), "", null, BigDecimal.ZERO, rs.getString(5)));
            return List.copyOf(rows);
        }catch(SQLException ex){throw new IllegalStateException("Không tải được danh mục vật tư hoạt động.",ex);}
    }
    /** Lấy chi tiết phiếu tủ trực trong phạm vi phiên đăng nhập. */
    @Override public Bang getDetails(PhanQuyenNguCanh context,int cabinetId,Phieu ticket){
        if(!isAuthorized(context,HanhDongQuyen.XEM)||!cabinetMapped(context,cabinetId))throw new IllegalStateException("Phiên hiện tại không có quyền xem tủ trực này.");
        if(!isAdmin(context)){
            try(var lease=connections.acquire();var ps=lease.connection().prepareStatement("SELECT maKhoa FROM dbo.TuTrucChuyenKho WHERE maPhieuXuat=? AND maCoSo=?")){
                ps.setInt(1,ticket.id());ps.setInt(2,context.facilityId());try(var rs=ps.executeQuery()){if(rs.next()&&rs.getInt(1)!=context.departmentId())throw new IllegalStateException("Phiếu không thuộc khoa/phòng của phiên hiện tại.");}
            }catch(SQLException ex){throw new IllegalStateException("Không kiểm tra được phạm vi phiếu.",ex);}
        }
        return getDetails(context.facilityId(),cabinetId,ticket);
    }
    /** Lấy chi tiết phiếu tủ trực theo khoa được chọn cho tài khoản có quyền xem nhiều khoa. */
    @Override public Bang getDetails(PhanQuyenNguCanh context,int departmentId,int cabinetId,Phieu ticket){
        if(departmentId<=0||context==null||departmentId==context.departmentId())return getDetails(context,cabinetId,ticket);
        if(!canBrowseAllDepartments(context)||!cabinetMapped(context.facilityId(),departmentId,cabinetId))throw new IllegalStateException("Phiên hiện tại không có quyền xem tủ trực này.");
        try(var lease=connections.acquire();var ps=lease.connection().prepareStatement("SELECT maKhoa FROM dbo.TuTrucChuyenKho WHERE maPhieuXuat=? AND maCoSo=?")){
            ps.setInt(1,ticket.id());ps.setInt(2,context.facilityId());try(var rs=ps.executeQuery()){if(rs.next()&&rs.getInt(1)!=departmentId)throw new IllegalStateException("Phiếu không thuộc khoa/phòng đã chọn.");}
        }catch(SQLException ex){throw new IllegalStateException("Không kiểm tra được phạm vi phiếu.",ex);}
        return getDetails(context.facilityId(),cabinetId,ticket);
    }
    /** Đọc thông tin phiếu chuyển kho vào tủ trực theo ngữ cảnh phiên đăng nhập. */
    @Override public ChuyenKho getTransfer(PhanQuyenNguCanh context,int cabinetId,int documentId){
        if(!isAuthorized(context,HanhDongQuyen.XEM)||!cabinetMapped(context,cabinetId))throw new IllegalStateException("Phiên hiện tại không có quyền xem tủ trực này.");
        if(!isAdmin(context)){
            try(var lease=connections.acquire();var ps=lease.connection().prepareStatement("SELECT maKhoa FROM dbo.TuTrucChuyenKho WHERE maPhieuXuat=? AND maCoSo=?")){
                ps.setInt(1,documentId);ps.setInt(2,context.facilityId());try(var rs=ps.executeQuery()){if(!rs.next()||rs.getInt(1)!=context.departmentId())throw new IllegalStateException("Phiếu không thuộc khoa/phòng của phiên hiện tại.");}
            }catch(SQLException ex){throw new IllegalStateException("Không kiểm tra được phạm vi phiếu tủ trực.",ex);}
        }
        return getTransfer(context.facilityId(),cabinetId,documentId);
    }
    /** Lấy danh sách định mức cơ số tối thiểu, mục tiêu và tối đa của tủ trực. */
    @Override public List<DinhMucTuTruc> getPar(PhanQuyenNguCanh context,int cabinetId){
        if(!isAuthorized(context,HanhDongQuyen.XEM)||!cabinetMapped(context,cabinetId))return List.of();
        String sql="SELECT maItem,soLuongToiThieu,soLuongMucTieu,soLuongToiDa,version FROM dbo.TuTrucDinhMuc WHERE maCoSo=?"+(isAdmin(context)?"":" AND maKhoa=?")+" AND maKho=? AND isDeleted=0 ORDER BY maItem";
        try(var lease=connections.acquire();var ps=lease.connection().prepareStatement(sql)){
            int idx=1;ps.setInt(idx++,context.facilityId());if(!isAdmin(context))ps.setInt(idx++,context.departmentId());ps.setInt(idx,cabinetId);
            List<DinhMucTuTruc> rows=new ArrayList<>();try(var rs=ps.executeQuery()){while(rs.next())rows.add(new DinhMucTuTruc(rs.getInt(1),rs.getBigDecimal(2),rs.getBigDecimal(3),rs.getBigDecimal(4),rs.getLong(5)));}
            return List.copyOf(rows);
        }catch(SQLException ex){throw new IllegalStateException("Không tải được cơ số tủ trực.",ex);}
    }
    /** Lấy danh sách nhu cầu nhập bù phát sinh từ tiêu hao dịch vụ chưa được lập phiếu (kèm thông tin bệnh nhân & phòng chỉ định). */
    @Override public List<NhuCauBu> getAvailableDemand(PhanQuyenNguCanh context,int cabinetId){
        return context == null ? List.of() : getAvailableDemand(context, cabinetId, context.departmentId());
    }

    @Override public List<NhuCauBu> getAvailableDemand(PhanQuyenNguCanh context, int cabinetId, int departmentId) {
        if (!isAuthorized(context, HanhDongQuyen.XEM) || !replenishmentCabinetMapped(context, cabinetId, departmentId)) {
            return List.of();
        }
        String sql="SELECT n.id,n.maItem,i.maItem,i.tenItem,i.donViCoBan,n.soLuongCoTheBu-n.soLuongDaClaim,"
                +"ISNULL(bn.maBenhNhanFormat,''),LTRIM(RTRIM(ISNULL(bn.ho,'')+N' '+ISNULL(bn.ten,''))),"
                +"COALESCE(pk.tenPhong,k.tenKhoa,N''),ISNULL(bn.gioiTinh,''),bn.ngaySinh,ISNULL(bh.soBaoHiem,'') "
                +"FROM dbo.TuTrucNhuCauBu n "
                +"JOIN dbo.Item i ON i.id=n.maItem "
                +"LEFT JOIN dbo.TuTrucTieuHaoDong d ON d.id=n.maTieuHaoDong "
                +"LEFT JOIN dbo.TuTrucTieuHao h ON h.id=d.maTieuHao "
                +"LEFT JOIN dbo.ChiDinhDichVu cd ON cd.id=h.maChiDinhDichVu "
                +"LEFT JOIN dbo.LuotKham lk ON lk.id=cd.maLuotKham "
                +"LEFT JOIN dbo.BenhNhan bn ON bn.id=lk.maBenhNhan "
                +"LEFT JOIN dbo.PhongKham pk ON pk.id=lk.maPhongKham "
                +"LEFT JOIN dbo.Khoa k ON k.id=lk.maKhoa "
                +"OUTER APPLY (SELECT TOP 1 b.soBaoHiem FROM dbo.BaoHiem b WHERE b.maBenhNhan=bn.id AND b.isDeleted=0 ORDER BY b.ngayHetHan DESC,b.id DESC) bh "
                +"WHERE n.maCoSo=? AND n.maKhoa=?"
                +" AND n.maKho=? AND n.trangThai IN ('OPEN','PARTIAL') AND n.soLuongCoTheBu>n.soLuongDaClaim "
                +"AND i.isDeleted=0 AND i.hoatDong=1 ORDER BY n.id";
        try(var lease=connections.acquire();var ps=lease.connection().prepareStatement(sql)){
            ps.setInt(1, context.facilityId());
            ps.setInt(2, departmentId);
            ps.setInt(3, cabinetId);
            List<NhuCauBu> rows=new ArrayList<>();
            try(var rs=ps.executeQuery()){
                while(rs.next()){
                    String rawGender = Objects.toString(rs.getString(10), "").trim();
                    String gender = "NAM".equalsIgnoreCase(rawGender) || "M".equalsIgnoreCase(rawGender) ? "Nam"
                            : ("NU".equalsIgnoreCase(rawGender) || "NỮ".equalsIgnoreCase(rawGender) || "F".equalsIgnoreCase(rawGender) ? "Nữ" : rawGender);
                    java.sql.Date dobSql = rs.getDate(11);
                    String ageText = formatAge(dobSql == null ? null : dobSql.toLocalDate());
                    rows.add(new NhuCauBu(
                            rs.getLong(1), rs.getInt(2), rs.getString(3), rs.getString(4), rs.getString(5), rs.getBigDecimal(6),
                            Objects.toString(rs.getString(7), ""), Objects.toString(rs.getString(8), ""),
                            Objects.toString(rs.getString(9), ""), gender, ageText, Objects.toString(rs.getString(12), "")));
                }
            }
            return List.copyOf(rows);
        }catch(SQLException ex){throw new IllegalStateException("Không tải được nhu cầu bù từ tiêu hao.",ex);}
    }
    private static String formatAge(LocalDate dob){
        if(dob==null)return "";
        LocalDate today=LocalDate.now();
        if(dob.isAfter(today))return "";
        long months=java.time.temporal.ChronoUnit.MONTHS.between(dob,today);
        if(months<72)return Math.max(1,months)+" tháng";
        return (today.getYear()-dob.getYear())+" tuổi";
    }
    /** Truy vấn báo cáo xuất nhập tồn theo kỳ của kho hoặc tủ trực. */
    @Override public BaoCaoTon getStockMovement(PhanQuyenNguCanh context,int warehouseId,LocalDateTime from,LocalDateTime until){
        if(!isAuthorized(context,HanhDongQuyen.XEM)||!warehouseScoped(context,warehouseId))throw new IllegalStateException("Không có quyền xem sổ tồn của kho này.");
        if(from==null||until==null||!from.isBefore(until))throw new IllegalArgumentException("Khoảng báo cáo phải theo [từ,đến) và thời điểm bắt đầu nhỏ hơn kết thúc.");
        String balanceSql="SELECT i.id,i.maItem,i.tenItem,i.donViCoBan,t.soLo,t.hanSuDung,t.soLuongTon "
                +",ISNULL(SUM(CASE WHEN x.thoiGian>=? THEN x.soLuongThayDoi ELSE 0 END),0) futureDelta "
                +",ISNULL(SUM(CASE WHEN x.thoiGian>=? AND x.thoiGian<? AND x.soLuongThayDoi>0 THEN x.soLuongThayDoi ELSE 0 END),0) received "
                +",ISNULL(SUM(CASE WHEN x.thoiGian>=? AND x.thoiGian<? AND x.soLuongThayDoi<0 THEN -x.soLuongThayDoi ELSE 0 END),0) issued "
                +"FROM dbo.TonKho t JOIN dbo.Item i ON i.id=t.maItem LEFT JOIN dbo.InventoryTransaction x ON x.maTonKho=t.id AND x.isDeleted=0 "
                +"WHERE t.maKho=? AND t.isDeleted=0 AND i.isDeleted=0 GROUP BY i.id,i.maItem,i.tenItem,i.donViCoBan,t.soLo,t.hanSuDung,t.soLuongTon ORDER BY i.tenItem,t.hanSuDung,t.soLo";
        String txSql="SELECT x.thoiGian,i.id,i.maItem,i.tenItem,i.donViCoBan,t.soLo,x.loaiGiaoDich,ISNULL(x.maChungTu,''),x.soLuongThayDoi,x.tonTruocKhiThayDoi,x.tonSauKhiThayDoi FROM dbo.InventoryTransaction x JOIN dbo.Item i ON i.id=x.maItem JOIN dbo.TonKho t ON t.id=x.maTonKho WHERE x.maKho=? AND x.thoiGian>=? AND x.thoiGian<? AND x.isDeleted=0 ORDER BY x.thoiGian,x.id";
        try(var lease=connections.acquire()){
            Connection c=lease.connection();List<TonTheoLo> balances=new ArrayList<>();
            try(var ps=c.prepareStatement(balanceSql)){
                ps.setTimestamp(1,Timestamp.valueOf(from));ps.setTimestamp(2,Timestamp.valueOf(from));ps.setTimestamp(3,Timestamp.valueOf(until));ps.setTimestamp(4,Timestamp.valueOf(from));ps.setTimestamp(5,Timestamp.valueOf(until));ps.setInt(6,warehouseId);
                try(var rs=ps.executeQuery()){while(rs.next()){
                    BigDecimal opening=rs.getBigDecimal("soLuongTon").subtract(rs.getBigDecimal("futureDelta"));BigDecimal received=rs.getBigDecimal("received"),issued=rs.getBigDecimal("issued");
                    balances.add(new TonTheoLo(rs.getInt(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5),rs.getDate(6).toLocalDate(),opening,received,issued,opening.add(received).subtract(issued)));
                }}
            }
            List<GiaoDichTon> entries=new ArrayList<>();try(var ps=c.prepareStatement(txSql)){
                ps.setInt(1,warehouseId);ps.setTimestamp(2,Timestamp.valueOf(from));ps.setTimestamp(3,Timestamp.valueOf(until));try(var rs=ps.executeQuery()){while(rs.next())entries.add(new GiaoDichTon(rs.getTimestamp(1).toLocalDateTime(),rs.getInt(2),rs.getString(3),rs.getString(4),rs.getString(5),rs.getString(6),rs.getString(7),rs.getString(8),rs.getBigDecimal(9),rs.getBigDecimal(10),rs.getBigDecimal(11)));}
            }
            return new BaoCaoTon(balances,entries);
        }catch(SQLException ex){throw new IllegalStateException("Không truy vấn được sổ tồn theo kỳ.",ex);}
    }
    /** Lưu hoặc cập nhật định mức cơ số cho một vật tư trong tủ trực. */
    @Override public KetQua<DinhMucTuTruc> savePar(LuuDinhMuc command){
        if(command==null||!isAuthorized(command.context(),HanhDongQuyen.SUA))
            return KetQua.failure("FORBIDDEN","Phiên hiện tại không có quyền sửa cơ số tủ trực.");
        if(command.cabinetId()<=0||command.itemId()<=0||command.minimum()==null||command.target()==null||command.maximum()==null
                ||command.minimum().signum()<0||command.minimum().scale()>4||command.target().scale()>4||command.maximum().scale()>4
                ||command.target().compareTo(command.minimum())<0||command.maximum().compareTo(command.target())<0
                ||command.expectedVersion()<0)return KetQua.failure("INVALID_PAR","Cơ số cần thỏa 0 ≤ min ≤ target ≤ max; tối đa 4 số lẻ.");
        return transactions.inTransaction(()->{
            try(var lease=connections.acquire()){
                Connection c=lease.connection();
                try(var warehouse=c.prepareStatement("SELECT 1 FROM dbo.Kho k JOIN dbo.TuTrucKhoKhoa m ON m.maKho=k.id AND m.maCoSo=k.maCoSo WHERE k.id=? AND k.maCoSo=? AND m.maKhoa=? AND k.loaiKho LIKE 'TU[_]TRUC%' AND k.isDeleted=0 AND k.trangThai='HOAT_DONG'")){
                    warehouse.setInt(1,command.cabinetId());warehouse.setInt(2,command.context().facilityId());warehouse.setInt(3,command.context().departmentId());try(var rs=warehouse.executeQuery()){if(!rs.next())return KetQua.failure("SCOPE","Tủ trực chưa được gán cho khoa/phòng của phiên hiện tại.");}}
                try(var item=c.prepareStatement("SELECT 1 FROM dbo.Item WHERE id=? AND isDeleted=0 AND hoatDong=1")){
                    item.setInt(1,command.itemId());try(var rs=item.executeQuery()){if(!rs.next())return KetQua.failure("ITEM","Vật tư không còn hoạt động.");}}
                DinhMucTuTruc saved;
                if(command.expectedVersion()==0){
                    try(var ps=c.prepareStatement("INSERT INTO dbo.TuTrucDinhMuc(maCoSo,maKhoa,maKho,maItem,soLuongToiThieu,soLuongMucTieu,soLuongToiDa,createdBy) OUTPUT INSERTED.version VALUES(?,?,?,?,?,?,?,?)")){
                        ps.setInt(1,command.context().facilityId());ps.setInt(2,command.context().departmentId());ps.setInt(3,command.cabinetId());ps.setInt(4,command.itemId());ps.setBigDecimal(5,command.minimum());ps.setBigDecimal(6,command.target());ps.setBigDecimal(7,command.maximum());ps.setInt(8,command.context().employeeId());
                        try(var rs=ps.executeQuery()){if(!rs.next())throw new SQLException("Missing par version");saved=new DinhMucTuTruc(command.itemId(),command.minimum(),command.target(),command.maximum(),rs.getLong(1));}
                    }
                }else{
                    try(var ps=c.prepareStatement("UPDATE dbo.TuTrucDinhMuc SET soLuongToiThieu=?,soLuongMucTieu=?,soLuongToiDa=?,version=version+1,updatedAt=SYSUTCDATETIME(),updatedBy=? OUTPUT INSERTED.version WHERE maCoSo=? AND maKhoa=? AND maKho=? AND maItem=? AND version=? AND isDeleted=0")){
                        ps.setBigDecimal(1,command.minimum());ps.setBigDecimal(2,command.target());ps.setBigDecimal(3,command.maximum());ps.setInt(4,command.context().employeeId());ps.setInt(5,command.context().facilityId());ps.setInt(6,command.context().departmentId());ps.setInt(7,command.cabinetId());ps.setInt(8,command.itemId());ps.setLong(9,command.expectedVersion());
                        try(var rs=ps.executeQuery()){if(!rs.next())return KetQua.failure("VERSION_CONFLICT","Cơ số đã đổi hoặc chưa được cấu hình. Tải lại trước khi lưu.");saved=new DinhMucTuTruc(command.itemId(),command.minimum(),command.target(),command.maximum(),rs.getLong(1));}
                    }
                }
                audit.appendInCurrentTransaction(new HeThongKiemToanNhapLieu(command.context().employeeId(),command.context().roleId(),command.context().roleCode(),command.context().facilityId(),command.context().departmentId(),KiemToanHanhDongMa.INV_CABINET_PAR_UPDATED,KiemToanTaiNguyenLoai.CABINET_PAR,command.cabinetId(),KiemToanKetQua.SUCCESS,null,Instant.now(),null,command.context().sessionId()));
                return KetQua.success(saved);
            }catch(SQLException ex){
                if(ex.getErrorCode()==2627||ex.getErrorCode()==2601)return KetQua.failure("PAR_EXISTS","Cơ số đã được tạo ở một phiên khác. Tải lại trước khi sửa.");
                throw new IllegalStateException("Không lưu được cơ số tủ trực.",ex);
            }
        });
    }
    /** Lấy danh sách khoa phòng kèm trạng thái được phân công quản lý tủ trực. */
    @Override public List<KhoaTuTruc> getCabinetDepartments(PhanQuyenNguCanh context,int cabinetId){
        if(!isAuthorized(context,HanhDongQuyen.XEM)||cabinetId<=0)return List.of();
        String sql="SELECT d.id,d.tenKhoa,CASE WHEN m.id IS NULL THEN CAST(0 AS BIT) ELSE CAST(1 AS BIT) END assigned FROM dbo.Khoa d LEFT JOIN dbo.TuTrucKhoKhoa m ON m.maKhoa=d.id AND m.maKho=? AND m.maCoSo=d.maCoSo WHERE d.maCoSo=? AND d.isDeleted=0 AND d.hoatDong=1 ORDER BY d.tenKhoa,d.id";
        try(var lease=connections.acquire();var ps=lease.connection().prepareStatement(sql)){ps.setInt(1,cabinetId);ps.setInt(2,context.facilityId());List<KhoaTuTruc> rows=new ArrayList<>();try(var rs=ps.executeQuery()){while(rs.next())rows.add(new KhoaTuTruc(rs.getInt(1),rs.getString(2),rs.getBoolean(3)));}return List.copyOf(rows);}
        catch(SQLException ex){throw new IllegalStateException("Không tải được phạm vi khoa/phòng của tủ.",ex);}
    }
    /** Lưu danh sách khoa phòng được phân công quản lý tủ trực, chỉ dành cho quản trị viên. */
    @Override public KetQua<Boolean> saveCabinetDepartments(PhanQuyenNguCanh context,int cabinetId,List<Integer> departmentIds){
        if(context==null||!isAuthorized(context,HanhDongQuyen.SUA)||!"ADMIN".equalsIgnoreCase(context.roleCode()))return KetQua.failure("FORBIDDEN","Chỉ quản trị viên có quyền gán tủ trực cho khoa/phòng.");
        List<Integer> ids=departmentIds==null?List.of():List.copyOf(departmentIds);
        if(cabinetId<=0||ids.stream().anyMatch(id->id==null||id<=0)||ids.stream().distinct().count()!=ids.size())return KetQua.failure("INVALID","Danh sách khoa/phòng không hợp lệ.");
        return transactions.inTransaction(()->{try(var lease=connections.acquire()){Connection c=lease.connection();
            try(var check=c.prepareStatement("SELECT 1 FROM dbo.Kho WHERE id=? AND maCoSo=? AND loaiKho LIKE 'TU[_]TRUC%' AND isDeleted=0 AND trangThai='HOAT_DONG'")){check.setInt(1,cabinetId);check.setInt(2,context.facilityId());try(var rs=check.executeQuery()){if(!rs.next())return KetQua.failure("SCOPE","Tủ trực không thuộc cơ sở hiện tại.");}}
            if(!ids.isEmpty()){String marks=String.join(",",Collections.nCopies(ids.size(),"?"));try(var check=c.prepareStatement("SELECT COUNT(*) FROM dbo.Khoa WHERE maCoSo=? AND isDeleted=0 AND hoatDong=1 AND id IN ("+marks+")")){check.setInt(1,context.facilityId());for(int i=0;i<ids.size();i++)check.setInt(i+2,ids.get(i));try(var rs=check.executeQuery()){rs.next();if(rs.getInt(1)!=ids.size())return KetQua.failure("SCOPE","Có khoa/phòng ngoài cơ sở hoặc đã ngừng hoạt động.");}}}
            try(var del=c.prepareStatement("DELETE FROM dbo.TuTrucKhoKhoa WHERE maCoSo=? AND maKho=?")){del.setInt(1,context.facilityId());del.setInt(2,cabinetId);del.executeUpdate();}
            try(var ins=c.prepareStatement("INSERT INTO dbo.TuTrucKhoKhoa(maCoSo,maKhoa,maKho,createdBy) VALUES(?,?,?,?)")){for(int id:ids){ins.setInt(1,context.facilityId());ins.setInt(2,id);ins.setInt(3,cabinetId);ins.setInt(4,context.employeeId());ins.addBatch();}if(!ids.isEmpty())ins.executeBatch();}
            audit.appendInCurrentTransaction(new HeThongKiemToanNhapLieu(context.employeeId(),context.roleId(),context.roleCode(),context.facilityId(),context.departmentId(),KiemToanHanhDongMa.INV_CABINET_SCOPE_UPDATED,KiemToanTaiNguyenLoai.CABINET_SCOPE,cabinetId,KiemToanKetQua.SUCCESS,null,Instant.now(),null,context.sessionId()));
            return KetQua.success(Boolean.TRUE);
        }catch(SQLException ex){throw new IllegalStateException("Không lưu được phạm vi tủ trực.",ex);}});
    }
    private List<Kho> warehouses(int facilityId, boolean cabinets) {
        if (facilityId <= 0) return List.of();
        String sql = "SELECT k.id,k.tenKho,k.loaiKho FROM Kho k WHERE k.maCoSo=? AND k.isDeleted=0 "
                + "AND k.trangThai='HOAT_DONG' AND " + (cabinets ? CABINET : "NOT (" + CABINET + ")")
                + " ORDER BY k.tenKho,k.id";
        try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            List<Kho> result = new ArrayList<>();
            try (var rs = ps.executeQuery()) { while (rs.next()) result.add(new Kho(rs.getInt(1), rs.getString(2), rs.getString(3))); }
            return List.copyOf(result);
        } catch (SQLException ex) { throw new IllegalStateException("Không tải được danh sách tủ/kho.", ex); }
    }
    private List<Kho> scopedWarehouses(String sql,int facilityId,int departmentId){
        try(var lease=connections.acquire();var ps=lease.connection().prepareStatement(sql)){ps.setInt(1,facilityId);ps.setInt(2,departmentId);List<Kho> rows=new ArrayList<>();try(var rs=ps.executeQuery()){while(rs.next())rows.add(new Kho(rs.getInt(1),rs.getString(2)));}return List.copyOf(rows);}
        catch(SQLException ex){throw new IllegalStateException("Không tải được tủ theo khoa/phòng.",ex);}
    }
    static boolean isAdmin(PhanQuyenNguCanh ctx){return ctx!=null&&"ADMIN".equalsIgnoreCase(ctx.roleCode());}
    boolean replenishmentCabinetMapped(PhanQuyenNguCanh context, int cabinetId, int departmentId) {
        return (departmentId == context.departmentId() || isAdmin(context))
                && cabinetMapped(context.facilityId(), departmentId, cabinetId);
    }

    boolean cabinetMapped(PhanQuyenNguCanh context,int cabinetId){
        if(context==null||context.facilityId()<=0||cabinetId<=0)return false;
        if(isAdmin(context)){
            String sql="SELECT 1 FROM dbo.Kho k JOIN dbo.TuTrucKhoKhoa m ON m.maKho=k.id AND m.maCoSo=k.maCoSo WHERE k.id=? AND k.maCoSo=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG' AND "+CABINET;
            try(var lease=connections.acquire();var ps=lease.connection().prepareStatement(sql)){ps.setInt(1,cabinetId);ps.setInt(2,context.facilityId());try(var rs=ps.executeQuery()){return rs.next();}}
            catch(SQLException ex){throw new IllegalStateException("Không kiểm tra được phạm vi tủ trực.",ex);}
        }
        return cabinetMapped(context.facilityId(),context.departmentId(),cabinetId);
    }
    private boolean cabinetMapped(int facilityId,int departmentId,int cabinetId){
        if(facilityId<=0||departmentId<=0||cabinetId<=0)return false;
        String sql="SELECT 1 FROM dbo.Kho k JOIN dbo.TuTrucKhoKhoa m ON m.maKho=k.id AND m.maCoSo=k.maCoSo WHERE k.id=? AND k.maCoSo=? AND m.maKhoa=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG' AND "+CABINET;
        try(var lease=connections.acquire();var ps=lease.connection().prepareStatement(sql)){ps.setInt(1,cabinetId);ps.setInt(2,facilityId);ps.setInt(3,departmentId);try(var rs=ps.executeQuery()){return rs.next();}}
        catch(SQLException ex){throw new IllegalStateException("Không kiểm tra được phạm vi tủ trực.",ex);}
    }
    private boolean warehouseScoped(PhanQuyenNguCanh context,int warehouseId){
        if(context==null||warehouseId<=0)return false;
        boolean admin = isAdmin(context);
        String sql = "SELECT 1 FROM dbo.Kho k WHERE k.id=? AND " + ACTIVE_WAREHOUSE
                + (admin ? "" : DEPARTMENT_STOCK_SCOPE);
        try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, warehouseId);
            ps.setInt(2, context.facilityId());
            if (!admin) ps.setInt(3, context.departmentId());
            try (var rs = ps.executeQuery()) { return rs.next(); }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không kiểm tra được phạm vi kho.", ex);
        }
    }

    @Override public List<Phieu> getTickets(int facilityId, int cabinetId, LocalDateTime from, LocalDateTime until) {
        return getTicketsScoped(facilityId,null,cabinetId,from,until);
    }
    private List<Phieu> getTicketsScoped(int facilityId,Integer departmentId,int cabinetId,LocalDateTime from,LocalDateTime until){
        if (facilityId <= 0 || cabinetId <= 0) return List.of();
        String sql = """
                SELECT p.id,'XUAT_KHO' sourceType,CASE WHEN p.isDeleted=1 THEN 'DA_HUY' ELSE p.trangThaiNoiBo END status,
                  p.createdAt,p.ngayXuat orderDate,p.soPhieuXuat code,N'' executionCode,
                  CASE WHEN p.maKhoNhan=k.id THEN N'Nhập bù' ELSE N'Xuất sử dụng' END ticketType,
                  ISNULL(lk.doiTuongKham,'') patientType,ISNULL(kh.tenKhoa,N'') department,k.tenKho location
                FROM PhieuXuatKho p JOIN Kho k ON (k.id=p.maKhoNhan OR k.id=p.maKhoXuat)
                JOIN Kho source ON source.id=p.maKhoXuat AND source.maCoSo=k.maCoSo
                LEFT JOIN DonThuoc d ON d.id=p.maDonThuoc
                LEFT JOIN LuotKham lk ON lk.id=d.maLuotKham AND lk.maCoSo=k.maCoSo
                OUTER APPLY (SELECT TOP 1 h.maKhoa FROM NhatKyHeThong h
                  WHERE h.hanhDong='INV_ISSUE_CREATED' AND h.loaiDoiTuong='INVENTORY_ISSUE'
                    AND h.maDoiTuong=CAST(p.id AS VARCHAR(50)) AND h.maCoSo=k.maCoSo
                    AND h.ketQua='SUCCESS' AND h.isDeleted=0 ORDER BY h.id) actor
                LEFT JOIN Khoa kh ON kh.id=COALESCE(actor.maKhoa,lk.maKhoa) AND kh.maCoSo=k.maCoSo
                WHERE k.maCoSo=? AND k.id=? AND k.isDeleted=0 AND %s
                  AND p.ngayXuat>=? AND p.ngayXuat<?
                  AND (? IS NULL OR NOT EXISTS(SELECT 1 FROM dbo.TuTrucChuyenKho tc WHERE tc.maPhieuXuat=p.id)
                       OR EXISTS(SELECT 1 FROM dbo.TuTrucChuyenKho tc WHERE tc.maPhieuXuat=p.id AND tc.maKhoa=?))
                UNION ALL
                SELECT p.id,'NHAP_KHO',CASE WHEN p.isDeleted=1 THEN 'DA_HUY' ELSE p.trangThai END,
                  p.createdAt,p.ngayNhap,p.soPhieuNhap,N'',N'Nhập kho',N'',N'',k.tenKho
                FROM PhieuNhapKho p JOIN Kho k ON k.id=p.maKho
                WHERE k.maCoSo=? AND k.id=? AND k.isDeleted=0 AND %s
                  AND p.ngayNhap>=? AND p.ngayNhap<?
                UNION ALL
                SELECT th.id,'TIEU_HAO_CLS',
                  CASE WHEN th.trangThai='POSTED' THEN 'DA_XUAT' WHEN th.trangThai='REVERSED' THEN 'DA_HUY' ELSE th.trangThai END,
                  th.executedAt,COALESCE(cd.thoiGianChiDinh,th.executedAt),
                  CONCAT('TH-',RIGHT('0000'+CAST(th.id AS VARCHAR(10)),4)),
                  ISNULL(NULLIF(cd.maPhieuChiDinh,''),CONCAT('CD-',th.maChiDinhDichVu)),
                  N'Tiêu hao CLS',
                  ISNULL(lk.doiTuongKham,''),
                  ISNULL(kh.tenKhoa,N''),
                  CONCAT(k.tenKho,CASE WHEN dv.tenDichVu IS NOT NULL THEN N' — '+dv.tenDichVu ELSE N'' END)
                FROM dbo.TuTrucTieuHao th
                JOIN dbo.Kho k ON k.id=? AND k.maCoSo=? AND k.isDeleted=0 AND %s
                LEFT JOIN dbo.ChiDinhDichVu cd ON cd.id=th.maChiDinhDichVu
                LEFT JOIN dbo.DanhMucDichVu dv ON dv.id=th.maDichVu
                LEFT JOIN dbo.LuotKham lk ON lk.id=cd.maLuotKham
                LEFT JOIN dbo.Khoa kh ON kh.id=th.maKhoa
                WHERE th.maCoSo=?
                  AND th.trangThai<>'NO_DEFINITION'
                  AND EXISTS(SELECT 1 FROM dbo.TuTrucTieuHaoDong d WHERE d.maTieuHao=th.id AND d.maKho=k.id)
                  AND th.executedAt>=? AND th.executedAt<?
                  AND (? IS NULL OR th.maKhoa=?)
                ORDER BY orderDate DESC,id DESC
                """.formatted(CABINET, CABINET, CABINET);
        try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1,facilityId);ps.setInt(2,cabinetId);ps.setTimestamp(3,Timestamp.valueOf(from));ps.setTimestamp(4,Timestamp.valueOf(until));
            if(departmentId==null){ps.setNull(5,Types.INTEGER);ps.setNull(6,Types.INTEGER);}else{ps.setInt(5,departmentId);ps.setInt(6,departmentId);}
            ps.setInt(7,facilityId);ps.setInt(8,cabinetId);ps.setTimestamp(9,Timestamp.valueOf(from));ps.setTimestamp(10,Timestamp.valueOf(until));
            ps.setInt(11,cabinetId);ps.setInt(12,facilityId);ps.setInt(13,facilityId);
            ps.setTimestamp(14,Timestamp.valueOf(from));ps.setTimestamp(15,Timestamp.valueOf(until));
            if(departmentId==null){ps.setNull(16,Types.INTEGER);ps.setNull(17,Types.INTEGER);}else{ps.setInt(16,departmentId);ps.setInt(17,departmentId);}
            List<Phieu> result = new ArrayList<>();
            try (var rs = ps.executeQuery()) { while (rs.next()) result.add(new Phieu(
                    rs.getInt("id"), rs.getString("sourceType"), rs.getString("status"), time(rs,"createdAt"),
                    time(rs,"orderDate"), rs.getString("code"), Objects.requireNonNullElse(rs.getString("executionCode"), ""), rs.getString("ticketType"),
                    rs.getString("patientType"), rs.getString("department"), rs.getString("location"))); }
            return List.copyOf(result);
        } catch (SQLException ex) { throw new IllegalStateException("Không tải được phiếu tủ trực.", ex); }
    }

    @Override public List<Lo> getStock(int facilityId, int warehouseId) {
        return readStock(facilityId, warehouseId, false);
    }

    private List<Lo> readStock(int facilityId, int warehouseId, boolean includeDepleted) {
        if (facilityId <= 0 || warehouseId <= 0) return List.of();
        String sql = """
                SELECT t.id,i.id,i.maItem,i.tenItem,i.donViCoBan,t.soLo,t.hanSuDung,t.soLuongTon,i.loaiItem,
                       t.giaNhap,i.soDangKy
                FROM TonKho t JOIN Kho k ON k.id=t.maKho JOIN Item i ON i.id=t.maItem
                WHERE k.maCoSo=? AND k.id=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG'
                  AND t.isDeleted=0 AND i.isDeleted=0
                """ + (includeDepleted ? "" : " AND t.soLuongTon>0") + " ORDER BY t.hanSuDung,i.tenItem,t.id";
        try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, facilityId); ps.setInt(2, warehouseId);
            List<Lo> result = new ArrayList<>();
            try (var rs = ps.executeQuery()) { while (rs.next()) result.add(new Lo(rs.getInt(1), rs.getInt(2), rs.getString(3),
                    rs.getString(4), rs.getString(5), rs.getString(6), rs.getDate(7).toLocalDate(), rs.getBigDecimal(8),
                    rs.getString(9), rs.getBigDecimal(10), rs.getString(11))); }
            return List.copyOf(result);
        } catch (SQLException ex) { throw new IllegalStateException("Không tải được tồn vật tư theo lô.", ex); }
    }

    @Override public Bang getDetails(int facilityId, int cabinetId, Phieu ticket) {
        if ("TIEU_HAO_CLS".equals(ticket.sourceType())) {
            String detailSql = """
                    SELECT i.maItem, i.tenItem, COALESCE(NULLIF(d.donVi,''), i.donViCoBan, N'') AS donVi,
                           ISNULL(t.soLo, '') AS soLo, t.hanSuDung,
                           COALESCE(l.soLuong, d.soLuongThucTe, d.soLuongDinhMuc) AS soLuong,
                           ISNULL(l.donGia, 0) AS donGia
                    FROM dbo.TuTrucTieuHao th
                    JOIN dbo.TuTrucTieuHaoDong d ON d.maTieuHao = th.id AND d.maKho = ?
                    JOIN dbo.Item i ON i.id = d.maItem
                    LEFT JOIN dbo.TuTrucTieuHaoLo l ON l.maDong = d.id
                    LEFT JOIN dbo.TonKho t ON t.id = l.maTonKho
                    WHERE th.id = ? AND th.maCoSo = ?
                    ORDER BY d.id, l.id
                    """;
            List<List<Object>> rows = new ArrayList<>();
            try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(detailSql)) {
                ps.setInt(1, cabinetId);
                ps.setInt(2, ticket.id());
                ps.setInt(3, facilityId);
                try (var rs = ps.executeQuery()) {
                    while (rs.next()) {
                        BigDecimal qty = rs.getBigDecimal("soLuong");
                        BigDecimal price = rs.getBigDecimal("donGia");
                        BigDecimal amount = (qty != null && price != null) ? qty.multiply(price) : BigDecimal.ZERO;
                        java.sql.Date exp = rs.getDate("hanSuDung");
                        rows.add(List.<Object>of(
                                rs.getString("maItem"),
                                rs.getString("tenItem"),
                                rs.getString("donVi"),
                                rs.getString("soLo"),
                                exp == null ? "" : exp.toLocalDate(),
                                qty == null ? BigDecimal.ZERO : qty,
                                price == null ? BigDecimal.ZERO : price,
                                amount));
                    }
                }
            } catch (SQLException ex) {
                throw new IllegalStateException("Không tải được chi tiết tiêu hao CLS.", ex);
            }
            return new Bang(List.of("Mã vật tư", "Tên vật tư / Hóa chất", "Đơn vị", "Số lô", "Hạn dùng", "Số lượng tiêu hao", "Đơn giá", "Thành tiền"), rows);
        }
        // Recheck membership, rather than trusting IDs received from a stale UI row.
        String table = "NHAP_KHO".equals(ticket.sourceType()) ? "PhieuNhapKho" : "PhieuXuatKho";
        String membership = "NHAP_KHO".equals(ticket.sourceType()) ? "p.maKho=k.id" : "(p.maKhoNhan=k.id OR p.maKhoXuat=k.id)";
        String sql = "SELECT p.id FROM " + table + " p JOIN Kho k ON " + membership
                + " WHERE p.id=? AND k.id=? AND k.maCoSo=? AND k.isDeleted=0 AND " + CABINET;
        try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, ticket.id()); ps.setInt(2, cabinetId); ps.setInt(3, facilityId);
            try (var rs = ps.executeQuery()) { if (!rs.next()) throw new IllegalStateException("Phiếu không thuộc tủ đang chọn."); }
        } catch (SQLException ex) { throw new IllegalStateException("Không kiểm tra được phiếu tủ trực.", ex); }
        boolean transferTicket=false;
        try(var lease=connections.acquire();var ps=lease.connection().prepareStatement("SELECT 1 FROM dbo.TuTrucChuyenKho t JOIN dbo.PhieuXuatKho p ON p.id=t.maPhieuXuat WHERE p.id=? AND t.maCoSo=? AND p.maKhoNhan=?")){
            ps.setInt(1,ticket.id());ps.setInt(2,facilityId);ps.setInt(3,cabinetId);try(var rs=ps.executeQuery()){transferTicket=rs.next();}
        }catch(SQLException ex){throw new IllegalStateException("Không tải được chi tiết phiếu tủ trực.",ex);}
        if(transferTicket){
            var transfer=getTransfer(facilityId,cabinetId,ticket.id());
            List<List<Object>> rows=transfer.lines().stream().map(l->List.<Object>of(l.code(),l.name(),l.unit(),"","",l.requested(),BigDecimal.ZERO,BigDecimal.ZERO)).toList();
            return new Bang(List.of("Mã vật tư","Tên vật tư","Đơn vị","Số lô","Hạn dùng","Số lượng yêu cầu","Đơn giá","Thành tiền"),rows);
        }
        var lines = new NhaThuocDanhSachRepository(connections).getTicketDetails(ticket.sourceType(), ticket.id(), facilityId);
        return new Bang(List.of("Mã vật tư", "Tên vật tư", "Đơn vị", "Số lô", "Hạn dùng", "Số lượng", "Đơn giá", "Thành tiền"),
                lines.stream().map(l -> List.<Object>of(l.itemCode(),l.itemName(),l.unit(),l.batch(),
                        l.expiry()==null?"":l.expiry(),l.quantity(),l.price(),l.amount())).toList());
    }

    /** Tạo phiếu yêu cầu nhập bù cơ số tủ trực mới ở trạng thái chờ duyệt. */
    @Override public KetQua<String> requestReplenishment(YeuCau request) { return transfers.requestReplenishment(request); }
    @Override public ChuyenKho getTransfer(int facilityId, int cabinetId, int documentId) { return transfers.getTransfer(facilityId, cabinetId, documentId); }
    @Override public KetQua<ChuyenKho> approve(LenhDuyet command) { return transfers.approve(command); }
    @Override public KetQua<ChuyenKho> issue(LenhXuat command) { return transfers.issue(command); }
    @Override public KetQua<ChuyenKho> receive(LenhNhan command) { return transfers.receive(command); }
    @Override public KetQua<ChuyenKho> cancel(ThaoTac op) { return transfers.cancel(op); }
    @Override public KetQua<ChuyenKho> reverse(ThaoTac op) { return transfers.reverse(op); }

    private static LocalDateTime time(ResultSet rs,String column) throws SQLException {
        var value=rs.getTimestamp(column); return value==null?null:value.toLocalDateTime();
    }

    /** Kiểm tra tài khoản hiện tại có quyền xem danh sách tủ trực của nhiều khoa hay không. */
    private boolean canBrowseAllDepartments(PhanQuyenNguCanh context) {
        return isAuthorized(context, HanhDongQuyen.XEM)
                && isAdmin(context);
    }

    /** Kiểm tra quyền thao tác của phiên hiện tại đối với phân hệ kho và tủ trực. */
    boolean isAuthorized(PhanQuyenNguCanh context, HanhDongQuyen action) {
        return authorization != null && context != null && context.isValid()
                && authorization.evaluate(new PhanQuyenYeuCau(context, "INVENTORY", action,
                context.facilityId(), context.departmentId())).allowed();
    }
}

package vn.clinicmanagement.infrastructure.persistence.cabinet;

import vn.clinicmanagement.application.audit.*;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cabinet.TuTrucConnection.*;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.infrastructure.persistence.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

/** Vòng đời phiếu chuyển kho / nhập bù tủ trực (lập yêu cầu, duyệt, xuất FEFO, nhận, hủy, đảo giao dịch). */
final class TuTrucChuyenKhoRepository {
    private final JdbcConnectionProvider connections;
    private final JdbcGiaoDichQuanLy transactions;
    private final KiemToanWriteConnection audit;
    private final TuTrucRepository owner;

    TuTrucChuyenKhoRepository(JdbcConnectionProvider connections, JdbcGiaoDichQuanLy transactions,
                              KiemToanWriteConnection audit, TuTrucRepository owner) {
        this.connections = connections;
        this.transactions = transactions;
        this.audit = audit;
        this.owner = owner;
    }

    KetQua<String> requestReplenishment(YeuCau request) {
        var context = request == null ? null : request.context();
        if (!owner.isAuthorized(context, HanhDongQuyen.TAO))
            return KetQua.failure("FORBIDDEN", "Phiên hiện tại không có quyền lập phiếu nhập bù.");
        if (request.cabinetId() <= 0 || request.sourceWarehouseId() <= 0 || request.lines().isEmpty()
                || request.operationKey() == null
                || request.lines().stream().anyMatch(l -> l == null || l.itemId() <= 0 || l.quantity() == null
                    || l.quantity().signum() <= 0 || l.quantity().scale() > 4 || l.quantity().precision() > 18)
                || request.lines().stream().anyMatch(l -> l.claims().stream().anyMatch(cl -> cl == null || cl.demandId() <= 0 || cl.quantity() == null || cl.quantity().signum() <= 0 || cl.quantity().scale() > 4)
                    || l.claims().stream().map(ClaimNhuCau::demandId).distinct().count() != l.claims().size()
                    || l.claims().stream().map(ClaimNhuCau::quantity).reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(l.quantity()) > 0)
                || request.lines().stream().map(DongYeuCau::itemId).distinct().count() != request.lines().size()
                || (request.note() != null && request.note().length() > 400))
            return KetQua.failure("INVALID", "Kiểm tra kho cấp, tủ nhận, số lượng và ghi chú (tối đa 400 ký tự).");
        int departmentId = request.departmentId();
        return transactions.inTransaction(() -> {
            var supply = owner.getSupplyWarehouses(context.facilityId());
            if (!owner.replenishmentCabinetMapped(context, request.cabinetId(), departmentId)
                    || supply.stream().noneMatch(k -> k.id() == request.sourceWarehouseId()))
                return KetQua.failure("SCOPE", "Kiểm tra kho cấp trong cơ sở hiện tại và quyền lập phiếu cho khoa của tủ trực.");
            String code = "NB-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
            try (var lease = connections.acquire()) {
                var connection = lease.connection();
                String payload = requestPayload(request);
                String findExisting = """
                        SELECT p.maPhieuXuat,p.payloadHash,t.maCoSo,t.maKhoa,x.maKhoXuat,x.maKhoNhan
                        FROM dbo.TuTrucChuyenKhoThaoTac p WITH (UPDLOCK, HOLDLOCK)
                        JOIN dbo.TuTrucChuyenKho t ON t.maPhieuXuat=p.maPhieuXuat
                        JOIN dbo.PhieuXuatKho x ON x.id=p.maPhieuXuat
                        WHERE p.operationKey=? AND p.hanhDong='CREATE'
                        """;
                try (var ps = connection.prepareStatement(findExisting)) {
                    ps.setObject(1, request.operationKey());
                    try (var rs = ps.executeQuery()) {
                        if (rs.next()) {
                            if (!Objects.equals(rs.getString(2), fingerprint(payload)) || rs.getInt(3) != context.facilityId() || rs.getInt(4) != departmentId
                                    || rs.getInt(5) != request.sourceWarehouseId() || rs.getInt(6) != request.cabinetId())
                                return KetQua.failure("IDEMPOTENCY_CONFLICT", "Mã thao tác đã dùng cho nội dung khác. Tải lại danh sách phiếu.");
                            if (!sameRequestedLines(connection, rs.getInt(1), request.lines()))
                                return KetQua.failure("IDEMPOTENCY_CONFLICT", "Mã thao tác đã dùng cho nội dung khác. Tải lại danh sách phiếu.");
                            return KetQua.success(ticketCode(connection, rs.getInt(1)));
                        }
                    }
                }
                String activeSupply = "SELECT i.id FROM Item i WITH (HOLDLOCK) WHERE i.id=? AND i.isDeleted=0 "
                        + "AND i.hoatDong=1 AND i.loaiItem IN ('VAT_TU','HOA_CHAT')";
                try (var ps = connection.prepareStatement(activeSupply)) {
                    for (var input : request.lines()) {
                        ps.setInt(1, input.itemId());
                        try (var rs = ps.executeQuery()) {
                            if (!rs.next()) return KetQua.failure("ITEM", "Chỉ nhập bù hóa chất hoặc vật tư đang hoạt động.");
                        }
                    }
                }
                int id;
                String insert = "INSERT INTO PhieuXuatKho(soPhieuXuat,maKhoXuat,maKhoNhan,loaiXuat,trangThaiNoiBo,tongTien,ghiChu,createdBy) "
                        + "OUTPUT INSERTED.id VALUES(?,?,?,'CHUYEN_KHO','CHO_DUYET',0,?,?)";
                try (var ps = connection.prepareStatement(insert)) {
                    ps.setString(1, code); ps.setInt(2, request.sourceWarehouseId()); ps.setInt(3, request.cabinetId());
                    ps.setString(4, "Nhập bù tủ trực" + (request.note() == null || request.note().isBlank() ? "" : "; " + request.note().trim()));
                    ps.setInt(5, context.employeeId());
                    try (var rs = ps.executeQuery()) { if (!rs.next()) throw new SQLException("Missing inserted ID"); id = rs.getInt(1); }
                }
                try (var ps = connection.prepareStatement("INSERT INTO TuTrucChuyenKho(maPhieuXuat,maCoSo,maKhoa,trangThai,lyDo,createdBy) VALUES(?,?,?,'REQUESTED',?,?)")) {
                    ps.setInt(1, id); ps.setInt(2, context.facilityId()); ps.setInt(3, departmentId);
                    ps.setString(4, request.note()); ps.setInt(5, context.employeeId()); ps.executeUpdate();
                }
                for (var line : request.lines()) {
                    int transferLineId;
                    try (var ps = connection.prepareStatement("INSERT INTO TuTrucChuyenKhoDong(maPhieuXuat,maItem,soLuongYeuCau,createdAt) OUTPUT INSERTED.id VALUES(?,?,?,SYSUTCDATETIME())")) {
                        ps.setInt(1, id); ps.setInt(2, line.itemId()); ps.setBigDecimal(3, line.quantity());
                        try (var rs = ps.executeQuery()) { if (!rs.next()) throw new SQLException("Missing transfer line ID"); transferLineId = rs.getInt(1); }
                    }
                    for (var claim : line.claims()) {
                        try (var up = connection.prepareStatement("UPDATE dbo.TuTrucNhuCauBu SET soLuongDaClaim=soLuongDaClaim+?,trangThai=CASE WHEN soLuongDaClaim+?=soLuongCoTheBu THEN 'CLAIMED' ELSE 'PARTIAL' END,version=version+1 WHERE id=? AND maCoSo=? AND maKhoa=? AND maKho=? AND maItem=? AND soLuongCoTheBu-soLuongDaClaim>=? AND trangThai IN ('OPEN','PARTIAL')")) {
                            up.setBigDecimal(1, claim.quantity()); up.setBigDecimal(2, claim.quantity()); up.setLong(3, claim.demandId());
                            up.setInt(4, context.facilityId()); up.setInt(5, departmentId); up.setInt(6, request.cabinetId());
                            up.setInt(7, line.itemId()); up.setBigDecimal(8, claim.quantity());
                            if (up.executeUpdate() != 1) return KetQua.failure("DEMAND_CONFLICT", "Nhu cầu tiêu hao đã được bù hoặc đổi ở phiên khác. Tải lại trước khi lập phiếu.");
                        }
                        try (var link = connection.prepareStatement("INSERT INTO dbo.TuTrucNhuCauBuClaim(maNhuCauBu,maDongChuyenKho,soLuongClaim,createdBy) VALUES(?,?,?,?)")) {
                            link.setLong(1, claim.demandId()); link.setInt(2, transferLineId); link.setBigDecimal(3, claim.quantity()); link.setInt(4, context.employeeId()); link.executeUpdate();
                        }
                    }
                }
                recordOperation(connection, id, request.operationKey(), "CREATE", context.employeeId(), payload);
                audit.appendInCurrentTransaction(new HeThongKiemToanNhapLieu(context.employeeId(), context.roleId(), context.roleCode(),
                        context.facilityId(), departmentId, KiemToanHanhDongMa.INV_ISSUE_CREATED, KiemToanTaiNguyenLoai.INVENTORY_ISSUE,
                        id, KiemToanKetQua.SUCCESS, null, Instant.now(), null, context.sessionId()));
                return KetQua.success(code);
            } catch (SQLException ex) { throw new IllegalStateException("Không lưu được yêu cầu nhập bù.", ex); }
        });
    }

    ChuyenKho getTransfer(int facilityId, int cabinetId, int documentId) {
        if (facilityId <= 0 || cabinetId <= 0 || documentId <= 0) throw new IllegalArgumentException("Phạm vi phiếu không hợp lệ.");
        try (var lease = connections.acquire()) { return loadTransfer(lease.connection(), facilityId, cabinetId, documentId); }
        catch (SQLException ex) { throw new IllegalStateException("Không tải được chi tiết phiếu tủ trực.", ex); }
    }

    KetQua<ChuyenKho> approve(LenhDuyet command) {
        ThaoTac op = command == null ? null : command.thaoTac();
        if (op == null || !owner.isAuthorized(op.context(), HanhDongQuyen.DUYET)) return KetQua.failure("FORBIDDEN", "Phiên hiện tại không có quyền duyệt phiếu.");
        if (command.lines().isEmpty() || command.lines().stream().anyMatch(Objects::isNull) || op.documentId() <= 0 || op.operationKey() == null || op.expectedVersion() < 0
                || command.lines().stream().map(CapDuyet::lineId).distinct().count() != command.lines().size())
            return KetQua.failure("INVALID", "Dữ liệu duyệt phiếu không hợp lệ.");
        return transactions.inTransaction(() -> {
            try (var lease = connections.acquire()) {
                Connection c = lease.connection();
                String payload = command.lines().stream().sorted(Comparator.comparingInt(CapDuyet::lineId)).map(l -> l.lineId() + "=" + l.quantity()).collect(java.util.stream.Collectors.joining(";"));
                ChuyenKho replay = replay(c, op, "APPROVE", payload); if (replay != null) return KetQua.success(replay);
                Header h = lockHeader(c, op); if (h == null) return KetQua.failure("NOT_FOUND", "Không tìm thấy phiếu trong phạm vi hiện tại.");
                if (h.createdBy() == op.context().employeeId()) return KetQua.failure("SEPARATION_OF_DUTIES", "Người lập không được tự duyệt phiếu.");
                if (!Set.of("REQUESTED", "PARTIALLY_APPROVED").contains(h.status())) return KetQua.failure("STATE", "Phiếu không ở trạng thái chờ duyệt.");
                for (var line : command.lines()) {
                    if (line == null || line.lineId() <= 0 || line.quantity() == null || line.quantity().signum() < 0 || line.quantity().scale() > 4)
                        return KetQua.failure("INVALID_LINE", "Số lượng duyệt không hợp lệ.");
                    try (var ps = c.prepareStatement("UPDATE dbo.TuTrucChuyenKhoDong SET soLuongDuyet=?,version=version+1 WHERE id=? AND maPhieuXuat=? AND ?<=soLuongYeuCau AND soLuongXuat=0")) {
                        ps.setBigDecimal(1, line.quantity()); ps.setInt(2, line.lineId()); ps.setInt(3, op.documentId()); ps.setBigDecimal(4, line.quantity());
                        if (ps.executeUpdate() != 1) return KetQua.failure("LINE_CONFLICT", "Dòng đã thay đổi hoặc lượng duyệt vượt yêu cầu.");
                    }
                }
                String status = approvedStatus(c, op.documentId());
                try (var ps = c.prepareStatement("UPDATE dbo.TuTrucChuyenKho SET trangThai=?,approvedAt=SYSUTCDATETIME(),approvedBy=?,version=version+1 WHERE maPhieuXuat=? AND version=?")) {
                    ps.setString(1, status); ps.setInt(2, op.context().employeeId()); ps.setInt(3, op.documentId()); ps.setLong(4, op.expectedVersion());
                    if (ps.executeUpdate() != 1) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã được cập nhật bởi người khác. Hãy tải lại.");
                }
                updateTicketStatus(c, op.documentId(), status);
                recordOperation(c, op.documentId(), op.operationKey(), "APPROVE", op.context().employeeId(), payload);
                auditAction(op.context(), op.documentId(), KiemToanHanhDongMa.INV_TRANSFER_APPROVED);
                return KetQua.success(loadTransfer(c, op.context().facilityId(), cabinetFor(c, op.documentId()), op.documentId()));
            } catch (SQLException ex) { throw new IllegalStateException("Không duyệt được phiếu tủ trực.", ex); }
        });
    }

    KetQua<ChuyenKho> issue(LenhXuat command) {
        ThaoTac op = command == null ? null : command.thaoTac();
        if (op == null || !owner.isAuthorized(op.context(), HanhDongQuyen.XUAT_KHO)) return KetQua.failure("FORBIDDEN", "Phiên hiện tại không có quyền xuất kho.");
        if (op.documentId() <= 0 || op.expectedVersion() < 0 || op.operationKey() == null || !command.allocations().isEmpty())
            return KetQua.failure("INVALID", "Lệnh xuất phải dùng phân bổ FEFO và có dữ liệu hợp lệ.");
        return transactions.inTransaction(() -> {
            try (var lease = connections.acquire()) {
                Connection c = lease.connection(); ChuyenKho replay = replay(c, op, "ISSUE", "FEFO"); if (replay != null) return KetQua.success(replay);
                Header h = lockHeader(c, op); if (h == null) return KetQua.failure("NOT_FOUND", "Không tìm thấy phiếu trong phạm vi hiện tại.");
                if (h.version() != op.expectedVersion()) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã thay đổi. Hãy tải lại.");
                if (!Set.of("APPROVED", "PARTIALLY_ISSUED").contains(h.status())) return KetQua.failure("STATE", "Phiếu chưa duyệt hoặc không thể xuất ở trạng thái hiện tại.");
                String code = ticketCode(c, op.documentId()); BigDecimal posted = BigDecimal.ZERO;
                List<RequestedLine> requestLines = new ArrayList<>();
                try (var lp = c.prepareStatement("SELECT id,maItem,soLuongDuyet,soLuongXuat FROM dbo.TuTrucChuyenKhoDong WITH (UPDLOCK,HOLDLOCK) WHERE maPhieuXuat=? ORDER BY id")) {
                    lp.setInt(1, op.documentId());
                    try (var lr = lp.executeQuery()) { while (lr.next()) requestLines.add(new RequestedLine(lr.getInt(1), lr.getInt(2), lr.getBigDecimal(3), lr.getBigDecimal(4))); }
                }
                for (RequestedLine line : requestLines) {
                    int lineId = line.id(), itemId = line.itemId(); BigDecimal remaining = line.approved().subtract(line.issued());
                    if (remaining.signum() <= 0) continue;
                    List<StockBatch> batches = new ArrayList<>();
                    try (var ps = c.prepareStatement("SELECT t.id,t.soLuongTon,t.giaNhap FROM dbo.TonKho t WITH (UPDLOCK,ROWLOCK) JOIN dbo.Item i ON i.id=t.maItem WHERE t.maKho=? AND t.maItem=? AND t.isDeleted=0 AND i.isDeleted=0 AND i.hoatDong=1 AND t.hanSuDung>=CAST(GETDATE() AS DATE) AND t.soLuongTon>0 ORDER BY t.hanSuDung,t.id")) {
                        ps.setInt(1, h.source()); ps.setInt(2, itemId);
                        try (var rs = ps.executeQuery()) { while (rs.next()) batches.add(new StockBatch(rs.getInt(1), rs.getBigDecimal(2), rs.getBigDecimal(3))); }
                    }
                    for (StockBatch batch : batches) {
                        if (remaining.signum() <= 0) break;
                        int lotId = batch.id(); BigDecimal before = batch.quantity(), take = before.min(remaining), after = before.subtract(take), price = batch.price();
                        try (var up = c.prepareStatement("UPDATE dbo.TonKho SET soLuongTon=?,version=version+1,updatedAt=SYSUTCDATETIME(),updatedBy=? WHERE id=? AND soLuongTon>=? AND isDeleted=0")) {
                            up.setBigDecimal(1, after); up.setInt(2, op.context().employeeId()); up.setInt(3, lotId); up.setBigDecimal(4, take);
                            if (up.executeUpdate() != 1) throw new SQLException("Stock changed during transfer issue");
                        }
                        try (var dp = c.prepareStatement("INSERT INTO dbo.ChiTietXuatKho(maPhieuXuat,maItem,maTonKho,soLuong,donGia,createdBy) VALUES(?,?,?,?,?,?)")) {
                            dp.setInt(1, op.documentId()); dp.setInt(2, itemId); dp.setInt(3, lotId); dp.setBigDecimal(4, take); dp.setBigDecimal(5, price); dp.setInt(6, op.context().employeeId()); dp.executeUpdate();
                        }
                        try (var tx = c.prepareStatement("INSERT INTO dbo.InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,maChungTu,createdBy) VALUES(?,?,?,'TU_TRUC_XUAT',?,?,?,?,?)")) {
                            tx.setInt(1, h.source()); tx.setInt(2, itemId); tx.setInt(3, lotId); tx.setBigDecimal(4, take.negate()); tx.setBigDecimal(5, before); tx.setBigDecimal(6, after); tx.setString(7, code); tx.setInt(8, op.context().employeeId()); tx.executeUpdate();
                        }
                        try (var al = c.prepareStatement("INSERT INTO dbo.TuTrucChuyenKhoLo(maDong,maTonKhoXuat,soLuongXuat) VALUES(?,?,?)")) {
                            al.setInt(1, lineId); al.setInt(2, lotId); al.setBigDecimal(3, take); al.executeUpdate();
                        }
                        remaining = remaining.subtract(take); posted = posted.add(take);
                    }
                    try (var up = c.prepareStatement("UPDATE dbo.TuTrucChuyenKhoDong SET soLuongXuat=?,version=version+1 WHERE id=?")) {
                        up.setBigDecimal(1, postedForLine(c, lineId)); up.setInt(2, lineId); up.executeUpdate();
                    }
                }
                if (posted.signum() == 0) return KetQua.failure("STOCK", "Kho cấp hiện không còn tồn khả dụng của các vật tư đã duyệt.");
                String status = issuedStatus(c, op.documentId());
                try (var up = c.prepareStatement("UPDATE dbo.TuTrucChuyenKho SET trangThai=?,issuedAt=SYSUTCDATETIME(),issuedBy=?,version=version+1 WHERE maPhieuXuat=? AND version=?")) {
                    up.setString(1, status); up.setInt(2, op.context().employeeId()); up.setInt(3, op.documentId()); up.setLong(4, op.expectedVersion());
                    if (up.executeUpdate() != 1) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã thay đổi. Hãy tải lại.");
                }
                updateTicketStatus(c, op.documentId(), status); recordOperation(c, op.documentId(), op.operationKey(), "ISSUE", op.context().employeeId(), "FEFO");
                auditAction(op.context(), op.documentId(), KiemToanHanhDongMa.INV_TRANSFER_ISSUED);
                return KetQua.success(loadTransfer(c, op.context().facilityId(), h.destination(), op.documentId()));
            } catch (SQLException ex) { throw new IllegalStateException("Không xuất được phiếu tủ trực.", ex); }
        });
    }

    KetQua<ChuyenKho> receive(LenhNhan command) {
        ThaoTac op = command == null ? null : command.thaoTac();
        if (op == null || !owner.isAuthorized(op.context(), HanhDongQuyen.NHAN_KHO)) return KetQua.failure("FORBIDDEN", "Phiên hiện tại không có quyền nhận vật tư vào tủ.");
        if (op.documentId() <= 0 || op.expectedVersion() < 0 || op.operationKey() == null || command.allocations().isEmpty()
                || command.allocations().stream().anyMatch(Objects::isNull)
                || command.allocations().stream().map(PhanBoNhan::allocationId).distinct().count() != command.allocations().size())
            return KetQua.failure("INVALID", "Dữ liệu nhận phiếu không hợp lệ.");
        return transactions.inTransaction(() -> {
            try (var lease = connections.acquire()) {
                String payload = command.allocations().stream().sorted(Comparator.comparingInt(PhanBoNhan::allocationId)).map(a -> a.allocationId() + "=" + a.quantity() + "=" + Objects.toString(a.reason(), "")).collect(java.util.stream.Collectors.joining(";"));
                Connection c = lease.connection(); ChuyenKho replay = replay(c, op, "RECEIVE", payload); if (replay != null) return KetQua.success(replay);
                Header h = lockHeader(c, op); if (h == null) return KetQua.failure("NOT_FOUND", "Không tìm thấy phiếu trong phạm vi hiện tại.");
                if (h.version() != op.expectedVersion()) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã thay đổi. Hãy tải lại.");
                if (!Set.of("ISSUED", "PARTIALLY_ISSUED", "PARTIALLY_RECEIVED").contains(h.status())) return KetQua.failure("STATE", "Phiếu chưa xuất hoặc không thể nhận ở trạng thái hiện tại.");
                long operationId = recordOperation(c, op.documentId(), op.operationKey(), "RECEIVE", op.context().employeeId(), payload);
                for (var receipt : command.allocations()) {
                    if (receipt == null || receipt.allocationId() <= 0 || receipt.quantity() == null || receipt.quantity().signum() < 0 || receipt.quantity().scale() > 4
                            || (receipt.quantity().signum() < 1 && (receipt.reason() == null || receipt.reason().isBlank()))
                            || (receipt.reason() != null && receipt.reason().length() > 500))
                        return KetQua.failure("INVALID_LINE", "Số lượng nhận hoặc lý do chênh lệch không hợp lệ.");
                    Allocation a = loadAllocation(c, op.documentId(), receipt.allocationId()); if (a == null) return KetQua.failure("LINE_CONFLICT", "Dòng phân bổ không thuộc phiếu.");
                    BigDecimal remaining = a.issued().subtract(a.received()); if (receipt.quantity().compareTo(remaining) > 0) return KetQua.failure("OVER_RECEIVE", "Số lượng nhận vượt số đã xuất còn lại.");
                    if (receipt.quantity().compareTo(remaining) < 0 && (receipt.reason() == null || receipt.reason().isBlank())) return KetQua.failure("REASON_REQUIRED", "Nhận thiếu phải có lý do.");
                    if (receipt.quantity().signum() == 0) {
                        try (var up = c.prepareStatement("UPDATE dbo.TuTrucChuyenKhoLo SET lyDoChenhLech=? WHERE id=?")) { up.setString(1, receipt.reason()); up.setInt(2, a.id()); up.executeUpdate(); }
                        try (var event = c.prepareStatement("INSERT INTO dbo.TuTrucChuyenKhoNhan(maThaoTac,maPhanBo,soLuongNhan,lyDoChenhLech,createdBy) VALUES(?,?,0,?,?)")) {
                            event.setLong(1, operationId); event.setInt(2, a.id()); event.setString(3, receipt.reason()); event.setInt(4, op.context().employeeId()); event.executeUpdate();
                        }
                        continue;
                    }
                    LotData lot = loadLot(c, a.sourceLotId()); if (lot == null || lot.expiry().isBefore(LocalDate.now())) return KetQua.failure("EXPIRED_LOT", "Không thể nhập tủ lô đã hết hạn.");
                    int targetLot = addCabinetStock(c, h.destination(), lot, receipt.quantity(), op.context().employeeId(), ticketCode(c, op.documentId()));
                    BigDecimal received = a.received().add(receipt.quantity());
                    try (var up = c.prepareStatement("UPDATE dbo.TuTrucChuyenKhoLo SET soLuongNhan=?,maTonKhoNhan=?,lyDoChenhLech=? WHERE id=? AND soLuongNhan=?")) {
                        up.setBigDecimal(1, received); up.setInt(2, targetLot); up.setString(3, receipt.reason()); up.setInt(4, a.id()); up.setBigDecimal(5, a.received());
                        if (up.executeUpdate() != 1) return KetQua.failure("LINE_CONFLICT", "Phân bổ đã được nhận bởi người khác.");
                    }
                    try (var event = c.prepareStatement("INSERT INTO dbo.TuTrucChuyenKhoNhan(maThaoTac,maPhanBo,soLuongNhan,lyDoChenhLech,createdBy) VALUES(?,?,?,?,?)")) {
                        event.setLong(1, operationId); event.setInt(2, a.id()); event.setBigDecimal(3, receipt.quantity()); event.setString(4, receipt.reason()); event.setInt(5, op.context().employeeId()); event.executeUpdate();
                    }
                }
                refreshReceivedQuantities(c, op.documentId()); String status = receivedStatus(c, op.documentId());
                try (var up = c.prepareStatement("UPDATE dbo.TuTrucChuyenKho SET trangThai=?,receivedAt=SYSUTCDATETIME(),receivedBy=?,version=version+1 WHERE maPhieuXuat=? AND version=?")) {
                    up.setString(1, status); up.setInt(2, op.context().employeeId()); up.setInt(3, op.documentId()); up.setLong(4, op.expectedVersion());
                    if (up.executeUpdate() != 1) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã thay đổi. Hãy tải lại.");
                }
                updateTicketStatus(c, op.documentId(), status);
                auditAction(op.context(), op.documentId(), KiemToanHanhDongMa.INV_TRANSFER_RECEIVED);
                return KetQua.success(loadTransfer(c, op.context().facilityId(), h.destination(), op.documentId()));
            } catch (SQLException ex) { throw new IllegalStateException("Không ghi nhận được nhận hàng tủ trực.", ex); }
        });
    }

    KetQua<ChuyenKho> cancel(ThaoTac op) {
        if (op == null || !owner.isAuthorized(op.context(), HanhDongQuyen.SUA)) return KetQua.failure("FORBIDDEN", "Phiên hiện tại không có quyền hủy yêu cầu.");
        if (op.documentId() <= 0 || op.expectedVersion() < 0 || op.operationKey() == null) return KetQua.failure("INVALID", "Lệnh hủy không hợp lệ.");
        return transactions.inTransaction(() -> {
            try (var lease = connections.acquire()) {
                Connection c = lease.connection(); ChuyenKho replay = replay(c, op, "CANCEL", Objects.toString(op.reason(), "")); if (replay != null) return KetQua.success(replay);
                Header h = lockHeader(c, op); if (h == null) return KetQua.failure("NOT_FOUND", "Không tìm thấy phiếu trong phạm vi hiện tại.");
                if (h.version() != op.expectedVersion()) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã thay đổi. Hãy tải lại.");
                if (!Set.of("REQUESTED", "PARTIALLY_APPROVED", "APPROVED").contains(h.status())) return KetQua.failure("STATE", "Phiếu đã xuất không thể hủy; phải lập giao dịch đảo.");
                try (var up = c.prepareStatement("UPDATE dbo.TuTrucChuyenKho SET trangThai='CANCELLED',version=version+1 WHERE maPhieuXuat=? AND version=?")) {
                    up.setInt(1, op.documentId()); up.setLong(2, op.expectedVersion());
                    if (up.executeUpdate() != 1) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã thay đổi. Hãy tải lại.");
                }
                updateTicketStatus(c, op.documentId(), "CANCELLED"); recordOperation(c, op.documentId(), op.operationKey(), "CANCEL", op.context().employeeId(), Objects.toString(op.reason(), ""));
                auditAction(op.context(), op.documentId(), KiemToanHanhDongMa.INV_TRANSFER_CANCELLED);
                return KetQua.success(loadTransfer(c, op.context().facilityId(), h.destination(), op.documentId()));
            } catch (SQLException ex) { throw new IllegalStateException("Không hủy được phiếu tủ trực.", ex); }
        });
    }

    KetQua<ChuyenKho> reverse(ThaoTac op) {
        if (op == null || !owner.isAuthorized(op.context(), HanhDongQuyen.DAO_GIAO_DICH)) return KetQua.failure("FORBIDDEN", "Phiên hiện tại không có quyền đảo giao dịch.");
        if (op.documentId() <= 0 || op.expectedVersion() < 0 || op.operationKey() == null || op.reason() == null || op.reason().isBlank() || op.reason().length() > 500)
            return KetQua.failure("INVALID", "Lệnh đảo cần mã phiếu, phiên bản và lý do.");
        return transactions.inTransaction(() -> {
            try (var lease = connections.acquire()) {
                Connection c = lease.connection(); ChuyenKho replay = replay(c, op, "REVERSE", op.reason()); if (replay != null) return KetQua.success(replay);
                Header h = lockHeader(c, op); if (h == null) return KetQua.failure("NOT_FOUND", "Không tìm thấy phiếu trong phạm vi hiện tại.");
                if (h.version() != op.expectedVersion()) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã thay đổi. Hãy tải lại.");
                if (!Set.of("RECEIVED").contains(h.status())) return KetQua.failure("STATE", "Chỉ đảo phiếu đã nhận đủ; phiếu đang chuyển phải được xử lý nhận trước.");
                String reversalCode = "REV-" + ticketCode(c, op.documentId());
                List<ReverseAllocation> posted = new ArrayList<>();
                try (var lp = c.prepareStatement("SELECT a.id,a.maTonKhoXuat,a.maTonKhoNhan,a.soLuongNhan,d.maItem FROM dbo.TuTrucChuyenKhoLo a WITH (UPDLOCK,HOLDLOCK) JOIN dbo.TuTrucChuyenKhoDong d ON d.id=a.maDong WHERE d.maPhieuXuat=? AND a.soLuongNhan>0 ORDER BY a.id")) {
                    lp.setInt(1, op.documentId());
                    try (var lr = lp.executeQuery()) { while (lr.next()) posted.add(new ReverseAllocation(lr.getInt(2), lr.getInt(3), lr.getBigDecimal(4), lr.getInt(5))); }
                }
                for (ReverseAllocation allocation : posted) {
                    int sourceLot = allocation.sourceLot(), destLot = allocation.destinationLot(), item = allocation.itemId(); BigDecimal qty = allocation.quantity();
                    BigDecimal[] beforeAfter = decrementLot(c, destLot, qty, op.context().employeeId()); if (beforeAfter == null) return KetQua.failure("STOCK_CHANGED", "Tồn tủ đã thay đổi; không thể đảo an toàn.");
                    try (var tx = c.prepareStatement("INSERT INTO dbo.InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,maChungTu,createdBy) VALUES(?,?,?,'TU_TRUC_DAO_NHAN',?,?,?,?,?)")) {
                        tx.setInt(1, h.destination()); tx.setInt(2, item); tx.setInt(3, destLot); tx.setBigDecimal(4, qty.negate()); tx.setBigDecimal(5, beforeAfter[0]); tx.setBigDecimal(6, beforeAfter[1]); tx.setString(7, reversalCode); tx.setInt(8, op.context().employeeId()); tx.executeUpdate();
                    }
                    incrementLot(c, h.source(), sourceLot, item, qty, op.context().employeeId(), reversalCode);
                }
                try (var up = c.prepareStatement("UPDATE dbo.TuTrucChuyenKho SET trangThai='REVERSED',lyDo=?,version=version+1 WHERE maPhieuXuat=? AND version=?")) {
                    up.setString(1, op.reason()); up.setInt(2, op.documentId()); up.setLong(3, op.expectedVersion());
                    if (up.executeUpdate() != 1) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã thay đổi. Hãy tải lại.");
                }
                updateTicketStatus(c, op.documentId(), "REVERSED"); recordOperation(c, op.documentId(), op.operationKey(), "REVERSE", op.context().employeeId(), op.reason());
                auditAction(op.context(), op.documentId(), KiemToanHanhDongMa.INV_TRANSFER_REVERSED);
                return KetQua.success(loadTransfer(c, op.context().facilityId(), h.destination(), op.documentId()));
            } catch (SQLException ex) { throw new IllegalStateException("Không đảo được phiếu tủ trực.", ex); }
        });
    }

    private record RequestedLine(int id, int itemId, BigDecimal approved, BigDecimal issued) {}
    private record StockBatch(int id, BigDecimal quantity, BigDecimal price) {}
    private record Allocation(int id, int lineId, int sourceLotId, BigDecimal issued, BigDecimal received) {}
    private record LotData(int itemId, String batch, LocalDate expiry, BigDecimal price) {}
    private record ReverseAllocation(int sourceLot, int destinationLot, BigDecimal quantity, int itemId) {}
    private record Header(String status, long version, int createdBy, int source, int destination) {}

    private static BigDecimal postedForLine(Connection c, int lineId) throws SQLException {
        try (var ps = c.prepareStatement("SELECT ISNULL(SUM(soLuongXuat),0) FROM dbo.TuTrucChuyenKhoLo WHERE maDong=?")) {
            ps.setInt(1, lineId); try (var rs = ps.executeQuery()) { rs.next(); return rs.getBigDecimal(1); }
        }
    }

    private static String issuedStatus(Connection c, int id) throws SQLException {
        try (var ps = c.prepareStatement("SELECT CASE WHEN SUM(CASE WHEN soLuongXuat<soLuongDuyet THEN 1 ELSE 0 END)=0 THEN 'ISSUED' ELSE 'PARTIALLY_ISSUED' END FROM dbo.TuTrucChuyenKhoDong WHERE maPhieuXuat=? AND soLuongDuyet>0")) {
            ps.setInt(1, id); try (var rs = ps.executeQuery()) { rs.next(); return rs.getString(1); }
        }
    }

    private static Allocation loadAllocation(Connection c, int doc, int id) throws SQLException {
        try (var ps = c.prepareStatement("SELECT a.id,a.maDong,a.maTonKhoXuat,a.soLuongXuat,a.soLuongNhan FROM dbo.TuTrucChuyenKhoLo a WITH (UPDLOCK,HOLDLOCK) JOIN dbo.TuTrucChuyenKhoDong d ON d.id=a.maDong WHERE a.id=? AND d.maPhieuXuat=?")) {
            ps.setInt(1, id); ps.setInt(2, doc);
            try (var rs = ps.executeQuery()) { return rs.next() ? new Allocation(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getBigDecimal(4), rs.getBigDecimal(5)) : null; }
        }
    }

    private static LotData loadLot(Connection c, int id) throws SQLException {
        try (var ps = c.prepareStatement("SELECT maItem,soLo,hanSuDung,giaNhap FROM dbo.TonKho WHERE id=? AND isDeleted=0")) {
            ps.setInt(1, id);
            try (var rs = ps.executeQuery()) { return rs.next() ? new LotData(rs.getInt(1), rs.getString(2), rs.getDate(3).toLocalDate(), rs.getBigDecimal(4)) : null; }
        }
    }

    private static int addCabinetStock(Connection c, int cabinet, LotData lot, BigDecimal quantity, int actor, String code) throws SQLException {
        int id = 0; BigDecimal before = BigDecimal.ZERO;
        try (var ps = c.prepareStatement("SELECT TOP 1 id,soLuongTon FROM dbo.TonKho WITH (UPDLOCK,HOLDLOCK) WHERE maKho=? AND maItem=? AND soLo=? AND hanSuDung=? AND giaNhap=? AND isDeleted=0 ORDER BY id")) {
            ps.setInt(1, cabinet); ps.setInt(2, lot.itemId()); ps.setString(3, lot.batch()); ps.setDate(4, java.sql.Date.valueOf(lot.expiry())); ps.setBigDecimal(5, lot.price());
            try (var rs = ps.executeQuery()) { if (rs.next()) { id = rs.getInt(1); before = rs.getBigDecimal(2); } }
        }
        BigDecimal after = before.add(quantity);
        if (id > 0) {
            try (var up = c.prepareStatement("UPDATE dbo.TonKho SET soLuongTon=?,version=version+1,updatedAt=SYSUTCDATETIME(),updatedBy=? WHERE id=?")) {
                up.setBigDecimal(1, after); up.setInt(2, actor); up.setInt(3, id); up.executeUpdate();
            }
        } else {
            try (var ins = c.prepareStatement("INSERT INTO dbo.TonKho(maKho,maItem,soLo,hanSuDung,soLuongTon,giaNhap,giaBan,createdBy) OUTPUT INSERTED.id VALUES(?,?,?,?,?,?,0,?)")) {
                ins.setInt(1, cabinet); ins.setInt(2, lot.itemId()); ins.setString(3, lot.batch()); ins.setDate(4, java.sql.Date.valueOf(lot.expiry())); ins.setBigDecimal(5, quantity); ins.setBigDecimal(6, lot.price()); ins.setInt(7, actor);
                try (var rs = ins.executeQuery()) { rs.next(); id = rs.getInt(1); }
            }
        }
        try (var tx = c.prepareStatement("INSERT INTO dbo.InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,maChungTu,createdBy) VALUES(?,?,?,'TU_TRUC_NHAN',?,?,?,?,?)")) {
            tx.setInt(1, cabinet); tx.setInt(2, lot.itemId()); tx.setInt(3, id); tx.setBigDecimal(4, quantity); tx.setBigDecimal(5, before); tx.setBigDecimal(6, after); tx.setString(7, code); tx.setInt(8, actor); tx.executeUpdate();
        }
        return id;
    }

    private static void refreshReceivedQuantities(Connection c, int doc) throws SQLException {
        try (var ps = c.prepareStatement("UPDATE d SET soLuongNhan=x.received,version=d.version+1 FROM dbo.TuTrucChuyenKhoDong d CROSS APPLY(SELECT ISNULL(SUM(a.soLuongNhan),0) received FROM dbo.TuTrucChuyenKhoLo a WHERE a.maDong=d.id) x WHERE d.maPhieuXuat=?")) {
            ps.setInt(1, doc); ps.executeUpdate();
        }
    }

    private static String receivedStatus(Connection c, int doc) throws SQLException {
        try (var ps = c.prepareStatement("SELECT CASE WHEN SUM(CASE WHEN soLuongNhan<soLuongXuat THEN 1 ELSE 0 END)=0 THEN 'RECEIVED' ELSE 'PARTIALLY_RECEIVED' END FROM dbo.TuTrucChuyenKhoDong WHERE maPhieuXuat=? AND soLuongXuat>0")) {
            ps.setInt(1, doc); try (var rs = ps.executeQuery()) { rs.next(); return rs.getString(1); }
        }
    }

    private static BigDecimal[] decrementLot(Connection c, int lot, BigDecimal qty, int actor) throws SQLException {
        try (var ps = c.prepareStatement("UPDATE dbo.TonKho SET soLuongTon=soLuongTon-?,version=version+1,updatedBy=?,updatedAt=SYSUTCDATETIME() OUTPUT deleted.soLuongTon,inserted.soLuongTon WHERE id=? AND soLuongTon>=? AND isDeleted=0")) {
            ps.setBigDecimal(1, qty); ps.setInt(2, actor); ps.setInt(3, lot); ps.setBigDecimal(4, qty);
            try (var rs = ps.executeQuery()) { return rs.next() ? new BigDecimal[]{rs.getBigDecimal(1), rs.getBigDecimal(2)} : null; }
        }
    }

    private static void incrementLot(Connection c, int warehouse, int lotId, int item, BigDecimal qty, int actor, String code) throws SQLException {
        BigDecimal before;
        try (var ps = c.prepareStatement("SELECT soLuongTon FROM dbo.TonKho WITH (UPDLOCK,HOLDLOCK) WHERE id=? AND maKho=? AND maItem=? AND isDeleted=0")) {
            ps.setInt(1, lotId); ps.setInt(2, warehouse); ps.setInt(3, item);
            try (var rs = ps.executeQuery()) { if (!rs.next()) throw new SQLException("Source lot no longer available"); before = rs.getBigDecimal(1); }
        }
        BigDecimal after = before.add(qty);
        try (var up = c.prepareStatement("UPDATE dbo.TonKho SET soLuongTon=?,version=version+1,updatedBy=?,updatedAt=SYSUTCDATETIME() WHERE id=?")) {
            up.setBigDecimal(1, after); up.setInt(2, actor); up.setInt(3, lotId); up.executeUpdate();
        }
        try (var tx = c.prepareStatement("INSERT INTO dbo.InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,maChungTu,createdBy) VALUES(?,?,?,'TU_TRUC_DAO_XUAT',?,?,?,?,?)")) {
            tx.setInt(1, warehouse); tx.setInt(2, item); tx.setInt(3, lotId); tx.setBigDecimal(4, qty); tx.setBigDecimal(5, before); tx.setBigDecimal(6, after); tx.setString(7, code); tx.setInt(8, actor); tx.executeUpdate();
        }
    }

    private Header lockHeader(Connection c, ThaoTac op) throws SQLException {
        boolean admin = TuTrucRepository.isAdmin(op.context());
        String sql = "SELECT t.trangThai,t.version,t.createdBy,p.maKhoXuat,p.maKhoNhan FROM dbo.TuTrucChuyenKho t WITH (UPDLOCK,HOLDLOCK) JOIN dbo.PhieuXuatKho p ON p.id=t.maPhieuXuat JOIN dbo.Kho s ON s.id=p.maKhoXuat JOIN dbo.Kho d ON d.id=p.maKhoNhan WHERE t.maPhieuXuat=? AND t.maCoSo=?" + (admin ? "" : " AND t.maKhoa=?") + " AND p.isDeleted=0 AND s.maCoSo=t.maCoSo AND d.maCoSo=t.maCoSo";
        try (var ps = c.prepareStatement(sql)) {
            ps.setInt(1, op.documentId()); ps.setInt(2, op.context().facilityId()); if (!admin) ps.setInt(3, op.context().departmentId());
            try (var rs = ps.executeQuery()) { return rs.next() ? new Header(rs.getString(1), rs.getLong(2), rs.getInt(3), rs.getInt(4), rs.getInt(5)) : null; }
        }
    }

    private static String approvedStatus(Connection c, int id) throws SQLException {
        try (var ps = c.prepareStatement("SELECT CASE WHEN COUNT(*)=SUM(CASE WHEN soLuongDuyet=soLuongYeuCau THEN 1 ELSE 0 END) THEN 'APPROVED' ELSE 'PARTIALLY_APPROVED' END FROM dbo.TuTrucChuyenKhoDong WHERE maPhieuXuat=?")) {
            ps.setInt(1, id); try (var rs = ps.executeQuery()) { rs.next(); return rs.getString(1); }
        }
    }

    private static void updateTicketStatus(Connection c, int id, String status) throws SQLException {
        try (var ps = c.prepareStatement("UPDATE dbo.PhieuXuatKho SET trangThaiNoiBo=?,version=version+1,updatedAt=SYSUTCDATETIME() WHERE id=? AND isDeleted=0")) {
            ps.setString(1, status); ps.setInt(2, id); ps.executeUpdate();
        }
    }

    private static int cabinetFor(Connection c, int id) throws SQLException {
        try (var ps = c.prepareStatement("SELECT maKhoNhan FROM dbo.PhieuXuatKho WHERE id=?")) {
            ps.setInt(1, id); try (var rs = ps.executeQuery()) { if (!rs.next()) throw new SQLException("Missing transfer"); return rs.getInt(1); }
        }
    }

    private static ChuyenKho loadTransfer(Connection c, int facility, int cabinet, int id) throws SQLException {
        String code, status; long version;
        try (var ps = c.prepareStatement("SELECT p.soPhieuXuat,t.trangThai,t.version FROM dbo.TuTrucChuyenKho t JOIN dbo.PhieuXuatKho p ON p.id=t.maPhieuXuat WHERE t.maPhieuXuat=? AND t.maCoSo=? AND p.maKhoNhan=?")) {
            ps.setInt(1, id); ps.setInt(2, facility); ps.setInt(3, cabinet);
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalStateException("Phiếu không thuộc tủ/cơ sở đang chọn.");
                code = rs.getString(1); status = rs.getString(2); version = rs.getLong(3);
            }
        }
        List<DongChuyenKho> lines = new ArrayList<>();
        try (var lp = c.prepareStatement("SELECT d.id,i.id,i.maItem,i.tenItem,i.donViCoBan,d.soLuongYeuCau,d.soLuongDuyet,d.soLuongXuat,d.soLuongNhan FROM dbo.TuTrucChuyenKhoDong d JOIN dbo.Item i ON i.id=d.maItem WHERE d.maPhieuXuat=? ORDER BY d.id")) {
            lp.setInt(1, id);
            try (var lr = lp.executeQuery()) { while (lr.next()) lines.add(new DongChuyenKho(lr.getInt(1), lr.getInt(2), lr.getString(3), lr.getString(4), lr.getString(5), lr.getBigDecimal(6), lr.getBigDecimal(7), lr.getBigDecimal(8), lr.getBigDecimal(9))); }
        }
        List<LoChuyenKho> lots = new ArrayList<>();
        try (var lp = c.prepareStatement("SELECT a.id,a.maDong,t.id,t.soLo,t.hanSuDung,a.soLuongXuat,a.soLuongNhan FROM dbo.TuTrucChuyenKhoLo a JOIN dbo.TonKho t ON t.id=a.maTonKhoXuat JOIN dbo.TuTrucChuyenKhoDong d ON d.id=a.maDong WHERE d.maPhieuXuat=? ORDER BY a.id")) {
            lp.setInt(1, id);
            try (var lr = lp.executeQuery()) { while (lr.next()) lots.add(new LoChuyenKho(lr.getInt(1), lr.getInt(2), lr.getInt(3), lr.getString(4), lr.getDate(5).toLocalDate(), lr.getBigDecimal(6), lr.getBigDecimal(7))); }
        }
        return new ChuyenKho(id, code, status, version, lines, lots);
    }

    private ChuyenKho replay(Connection c, ThaoTac op, String action, String payload) throws SQLException {
        int id;
        try (var ps = c.prepareStatement("SELECT maPhieuXuat,payloadHash FROM dbo.TuTrucChuyenKhoThaoTac WHERE operationKey=? AND maPhieuXuat=? AND hanhDong=?")) {
            ps.setObject(1, op.operationKey()); ps.setInt(2, op.documentId()); ps.setString(3, action);
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) return null; id = rs.getInt(1);
                if (!Objects.equals(rs.getString(2), fingerprint(payload))) throw new SQLException("Idempotency key reused with a different payload");
            }
        }
        return loadTransfer(c, op.context().facilityId(), cabinetFor(c, id), id);
    }

    void auditAction(PhanQuyenNguCanh context, int id, KiemToanHanhDongMa action) {
        audit.appendInCurrentTransaction(new HeThongKiemToanNhapLieu(context.employeeId(), context.roleId(), context.roleCode(),
                context.facilityId(), context.departmentId(), action, KiemToanTaiNguyenLoai.INVENTORY_ISSUE, id,
                KiemToanKetQua.SUCCESS, null, Instant.now(), null, context.sessionId()));
    }

    private static String ticketCode(Connection c, int id) throws SQLException {
        try (var ps = c.prepareStatement("SELECT soPhieuXuat FROM PhieuXuatKho WHERE id=?")) {
            ps.setInt(1, id); try (var rs = ps.executeQuery()) { return rs.next() ? rs.getString(1) : ""; }
        }
    }

    private static long recordOperation(Connection c, int id, UUID key, String action, int actor, String payload) throws SQLException {
        try (var ps = c.prepareStatement("INSERT INTO TuTrucChuyenKhoThaoTac(maPhieuXuat,operationKey,hanhDong,createdBy,payloadHash) OUTPUT INSERTED.id VALUES(?,?,?,?,?)")) {
            ps.setInt(1, id); ps.setObject(2, key); ps.setString(3, action); ps.setInt(4, actor); ps.setString(5, fingerprint(payload));
            try (var rs = ps.executeQuery()) { if (!rs.next()) throw new SQLException("Missing transfer operation ID"); return rs.getLong(1); }
        }
    }

    private static String requestPayload(YeuCau request) {
        return request.cabinetId() + "|" + request.sourceWarehouseId() + "|" + request.context().facilityId() + "|" + request.departmentId() + "|"
                + Objects.toString(request.note(), "").trim() + "|" + request.lines().stream().sorted(Comparator.comparingInt(DongYeuCau::itemId))
                .map(l -> l.itemId() + "=" + l.quantity().stripTrailingZeros().toPlainString() + "[" + l.claims().stream().sorted(Comparator.comparingLong(ClaimNhuCau::demandId))
                        .map(cl -> cl.demandId() + ":" + cl.quantity().stripTrailingZeros().toPlainString()).collect(java.util.stream.Collectors.joining(",")) + "]")
                .collect(java.util.stream.Collectors.joining(";"));
    }

    private static boolean sameRequestedLines(Connection c, int documentId, List<DongYeuCau> requested) throws SQLException {
        Map<Integer, BigDecimal> existing = new TreeMap<>();
        try (var ps = c.prepareStatement("SELECT maItem,soLuongYeuCau FROM dbo.TuTrucChuyenKhoDong WHERE maPhieuXuat=? ORDER BY maItem")) {
            ps.setInt(1, documentId); try (var rs = ps.executeQuery()) { while (rs.next()) existing.put(rs.getInt(1), rs.getBigDecimal(2)); }
        }
        Map<Integer, BigDecimal> expected = new TreeMap<>();
        for (var line : requested) expected.put(line.itemId(), line.quantity());
        if (!existing.keySet().equals(expected.keySet())) return false;
        return existing.entrySet().stream().allMatch(e -> e.getValue().compareTo(expected.get(e.getKey())) == 0);
    }

    private static String fingerprint(String payload) {
        try {
            return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                    .digest(Objects.toString(payload, "").getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}

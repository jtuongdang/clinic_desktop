package vn.clinicmanagement.infrastructure.persistence.inventory;

import vn.clinicmanagement.application.audit.*;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.*;
import vn.clinicmanagement.application.inventory.receive.NhapNhaCungCap;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.ResultSetDocHoTro;
import vn.clinicmanagement.infrastructure.persistence.support.SqlChuoiHoTro;

import java.math.BigDecimal;
import java.sql.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Triển khai JDBC lưu phiếu nhập nhà cung cấp, nhà cung cấp và tồn kho theo lô. */
public final class NhapNhaCungCapRepository implements NhapNhaCungCap {
    private static final DateTimeFormatter CODE_TIME = DateTimeFormatter.ofPattern("yyMMddHHmmssSSS");
    private final JdbcConnectionProvider connections;
    private final TransactionBoundary transactions;
    private final KiemToanWriteConnection audit;

    public NhapNhaCungCapRepository(
            JdbcConnectionProvider connections,
            TransactionBoundary transactions,
            KiemToanWriteConnection audit) {
        this.connections = Objects.requireNonNull(connections, "connections");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
        this.audit = Objects.requireNonNull(audit, "audit");
    }

    @Override
    public List<Warehouse> warehouses(PhanQuyenNguCanh auth) {
        if (!NhapNhaCungCap.permitted(auth)) return List.of();
        String sql = "SELECT id, tenKho FROM Kho WHERE maCoSo=? AND isDeleted=0 AND trangThai='HOAT_DONG' "
                + "AND loaiKho IN ('KHO_TONG','TONG_HOP') ORDER BY tenKho, id";
        try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, auth.facilityId());
            List<Warehouse> result = new ArrayList<>();
            try (var rs = ps.executeQuery()) {
                while (rs.next()) result.add(new Warehouse(rs.getInt(1), rs.getString(2)));
            }
            return List.copyOf(result);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh sách kho.", ex);
        }
    }

    @Override
    public List<Supplier> suppliers(PhanQuyenNguCanh auth) {
        if (!NhapNhaCungCap.permitted(auth)) return List.of();
        String sql = "SELECT id, tenNhaCungCap, maSoThue, soDienThoai, email, diaChi FROM NhaCungCap "
                + "WHERE isDeleted=0 AND trangThai='DANG_GIAO_DICH' ORDER BY tenNhaCungCap, id";
        try (var lease = connections.acquire(); var ps = lease.connection().prepareStatement(sql);
             var rs = ps.executeQuery()) {
            List<Supplier> result = new ArrayList<>();
            while (rs.next()) {
                result.add(new Supplier(
                        rs.getInt("id"),
                        text(rs, "tenNhaCungCap"),
                        text(rs, "maSoThue"),
                        text(rs, "soDienThoai"),
                        text(rs, "email"),
                        text(rs, "diaChi")));
            }
            return List.copyOf(result);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh sách nhà cung cấp.", ex);
        }
    }

    @Override
    public KetQua<Supplier> saveSupplier(Supplier supplier, PhanQuyenNguCanh auth) {
        if (!NhapNhaCungCap.permitted(auth)) {
            return KetQua.failure("FORBIDDEN", "Tài khoản chưa có quyền quản lý nhà cung cấp.");
        }
        if (supplier == null || supplier.name() == null || supplier.name().isBlank()) {
            return KetQua.failure("VALIDATION_ERROR", "Vui lòng nhập tên nhà cung cấp.");
        }
        String name = supplier.name().trim();
        if (name.length() > 255) {
            return KetQua.failure("VALIDATION_ERROR", "Tên nhà cung cấp tối đa 255 ký tự.");
        }
        return transactions.inTransaction(() -> {
            try (var lease = connections.acquire()) {
                Connection c = lease.connection();
                if (supplier.id() <= 0) {
                    String sql = "INSERT INTO NhaCungCap (tenNhaCungCap, maSoThue, soDienThoai, email, diaChi, trangThai, createdBy) "
                            + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, 'DANG_GIAO_DICH', ?)";
                    try (var ps = c.prepareStatement(sql)) {
                        ps.setString(1, name);
                        ps.setString(2, trimTo(supplier.taxCode(), 50));
                        ps.setString(3, trimTo(supplier.phone(), 20));
                        ps.setString(4, trimTo(supplier.email(), 100));
                        ps.setString(5, trimTo(supplier.address(), 500));
                        ps.setInt(6, auth.employeeId());
                        try (var rs = ps.executeQuery()) {
                            if (rs.next()) {
                                return KetQua.success(new Supplier(rs.getInt(1), name,
                                        trimTo(supplier.taxCode(), 50), trimTo(supplier.phone(), 20),
                                        trimTo(supplier.email(), 100), trimTo(supplier.address(), 500)));
                            }
                        }
                    }
                } else {
                    String sql = "UPDATE NhaCungCap SET tenNhaCungCap=?, maSoThue=?, soDienThoai=?, email=?, diaChi=?, "
                            + "updatedAt=SYSDATETIME(), updatedBy=?, version=version+1 WHERE id=? AND isDeleted=0";
                    try (var ps = c.prepareStatement(sql)) {
                        ps.setString(1, name);
                        ps.setString(2, trimTo(supplier.taxCode(), 50));
                        ps.setString(3, trimTo(supplier.phone(), 20));
                        ps.setString(4, trimTo(supplier.email(), 100));
                        ps.setString(5, trimTo(supplier.address(), 500));
                        ps.setInt(6, auth.employeeId());
                        ps.setInt(7, supplier.id());
                        if (ps.executeUpdate() != 1) {
                            return KetQua.failure("NOT_FOUND", "Không tìm thấy nhà cung cấp để cập nhật.");
                        }
                        return KetQua.success(new Supplier(supplier.id(), name,
                                trimTo(supplier.taxCode(), 50), trimTo(supplier.phone(), 20),
                                trimTo(supplier.email(), 100), trimTo(supplier.address(), 500)));
                    }
                }
                return KetQua.failure("SAVE_FAILED", "Không lưu được nhà cung cấp.");
            } catch (SQLException ex) {
                throw new IllegalStateException("Không lưu được nhà cung cấp.", ex);
            }
        });
    }

    @Override
    public List<DrugOption> drugs(PhanQuyenNguCanh auth) {
        if (!NhapNhaCungCap.permitted(auth)) return List.of();
        String sql = "SELECT id, maItem, tenItem, donViCoBan, nongDo, hamLuong, nuocSanXuat, hangSanXuat, "
                + "soDangKy, nhomThuoc, giaNhapMacDinh, giaBanMacDinh "
                + "FROM Item WHERE isDeleted=0 AND hoatDong=1 ORDER BY tenItem, maItem";
        try (var lease = connections.acquire()) {
            Connection conn = lease.connection();
            Map<Integer, List<UnitOption>> conversions = loadUnitConversions(conn);
            List<DrugOption> result = new ArrayList<>();
            try (var ps = conn.prepareStatement(sql); var rs = ps.executeQuery()) {
                while (rs.next()) {
                    int itemId = rs.getInt("id");
                    String baseUnit = text(rs, "donViCoBan");
                    BigDecimal defaultPrice = money(rs, "giaBanMacDinh");
                    List<UnitOption> units = new ArrayList<>();
                    units.add(new UnitOption(baseUnit, BigDecimal.ONE, defaultPrice, true));
                    for (UnitOption extra : conversions.getOrDefault(itemId, List.of())) {
                        if (!extra.unit().equalsIgnoreCase(baseUnit)) {
                            units.add(extra);
                        }
                    }
                    result.add(new DrugOption(
                            itemId,
                            text(rs, "maItem"),
                            text(rs, "tenItem"),
                            baseUnit,
                            text(rs, "nongDo"),
                            text(rs, "hamLuong"),
                            text(rs, "nuocSanXuat"),
                            text(rs, "hangSanXuat"),
                            text(rs, "soDangKy"),
                            text(rs, "nhomThuoc"),
                            money(rs, "giaNhapMacDinh"),
                            defaultPrice,
                            units));
                }
            }
            return List.copyOf(result);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh mục thuốc.", ex);
        }
    }

    private static Map<Integer, List<UnitOption>> loadUnitConversions(Connection conn) throws SQLException {
        String sql = "SELECT maItem, tenDonVi, tyLeQuyDoi, giaBan FROM dbo.DonViTinhQuyDoi "
                + "WHERE isDeleted=0 AND tyLeQuyDoi > 0 ORDER BY maItem, tyLeQuyDoi, id";
        Map<Integer, List<UnitOption>> map = new HashMap<>();
        try (var ps = conn.prepareStatement(sql); var rs = ps.executeQuery()) {
            while (rs.next()) {
                int itemId = rs.getInt(1);
                String unit = rs.getString(2);
                BigDecimal ratio = rs.getBigDecimal(3);
                BigDecimal price = rs.getBigDecimal(4);
                if (unit != null && !unit.isBlank() && ratio != null && ratio.signum() > 0) {
                    map.computeIfAbsent(itemId, k -> new ArrayList<>())
                            .add(new UnitOption(unit, ratio, price != null ? price : BigDecimal.ZERO, false));
                }
            }
        }
        return map;
    }

    @Override
    public KetQua<String> save(DraftReceipt receipt, PhanQuyenNguCanh auth) {
        if (!NhapNhaCungCap.permitted(auth)) {
            return KetQua.failure("FORBIDDEN", "Tài khoản chưa có quyền nhập kho nhà cung cấp.");
        }
        if (receipt == null) {
            return KetQua.failure("VALIDATION_ERROR", "Dữ liệu phiếu nhập không hợp lệ.");
        }
        try {
            receipt.validate();
        } catch (IllegalArgumentException ex) {
            return KetQua.failure("VALIDATION_ERROR", ex.getMessage());
        }

        String receiptCode = receipt.number() != null && !receipt.number().isBlank()
                ? receipt.number().trim()
                : "PNK-" + LocalDateTime.now().format(CODE_TIME);
        String status = receipt.postStock() ? "DA_NHAP" : "TAM";
        String ghiChu = buildNotes(receipt);

        return transactions.inTransaction(() -> {
            try (var lease = connections.acquire()) {
                Connection c = lease.connection();
                int receiptId = insertHeader(c, receiptCode, receipt, status, ghiChu, auth);
                if (receiptId == 0) {
                    return KetQua.failure("INVALID_TARGET", "Kho thuốc không hoạt động tại cơ sở hoặc nhà cung cấp không hợp lệ.");
                }

                String detailSql = "INSERT INTO ChiTietNhapKho (maPhieuNhap, maItem, soLo, hanSuDung, soLuong, giaNhap, giaBan, "
                        + "donViGiaoDich, tyLeQuyDoi, soLuongGiaoDich, donGiaGiaoDich, createdBy) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                String findLotSql = "SELECT TOP 1 id, soLuongTon FROM TonKho WITH (UPDLOCK, HOLDLOCK) "
                        + "WHERE maKho=? AND maItem=? AND soLo=? AND isDeleted=0 ORDER BY id";
                String updateLotSql = "UPDATE TonKho SET soLuongTon=?, giaNhap=?, giaBan=?, hanSuDung=?, "
                        + "updatedAt=SYSDATETIME(), updatedBy=?, version=version+1 WHERE id=?";
                String insertLotSql = "INSERT INTO TonKho (maKho, maItem, soLo, hanSuDung, soLuongTon, giaNhap, giaBan, createdBy) "
                        + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                String txSql = "INSERT INTO InventoryTransaction (maKho, maItem, maTonKho, loaiGiaoDich, soLuongThayDoi, "
                        + "tonTruocKhiThayDoi, tonSauKhiThayDoi, maChungTu, createdBy) VALUES (?, ?, ?, 'NHAP_KHO', ?, ?, ?, ?, ?)";

                try (var dps = c.prepareStatement(detailSql);
                     var fps = receipt.postStock() ? c.prepareStatement(findLotSql) : null;
                     var ups = receipt.postStock() ? c.prepareStatement(updateLotSql) : null;
                     var lps = receipt.postStock() ? c.prepareStatement(insertLotSql) : null;
                     var tps = receipt.postStock() ? c.prepareStatement(txSql) : null) {
                    for (ReceiptLine line : receipt.lines()) {
                        String batchTrim = line.batch().trim();
                        BigDecimal realCost = line.realUnitCost();
                        BigDecimal baseQty = line.baseQuantity();
                        BigDecimal baseCost = line.baseRealUnitCost();
                        dps.setInt(1, receiptId);
                        dps.setInt(2, line.itemId());
                        dps.setString(3, batchTrim);
                        dps.setDate(4, java.sql.Date.valueOf(line.expiry()));
                        dps.setBigDecimal(5, baseQty);
                        dps.setBigDecimal(6, baseCost);
                        dps.setBigDecimal(7, line.sellPrice());
                        dps.setString(8, trimTo(line.unit(), 50));
                        dps.setBigDecimal(9, line.conversionRatio());
                        dps.setBigDecimal(10, line.quantity());
                        dps.setBigDecimal(11, realCost);
                        dps.setInt(12, auth.employeeId());
                        dps.executeUpdate();

                        if (receipt.postStock()) {
                            int tonKhoId = 0;
                            BigDecimal beforeQty = BigDecimal.ZERO;
                            fps.setInt(1, receipt.warehouseId());
                            fps.setInt(2, line.itemId());
                            fps.setString(3, batchTrim);
                            try (var frs = fps.executeQuery()) {
                                if (frs.next()) {
                                    tonKhoId = frs.getInt(1);
                                    BigDecimal existing = frs.getBigDecimal(2);
                                    beforeQty = existing != null ? existing : BigDecimal.ZERO;
                                }
                            }
                            BigDecimal afterQty = beforeQty.add(baseQty);
                            if (tonKhoId > 0) {
                                ups.setBigDecimal(1, afterQty);
                                ups.setBigDecimal(2, baseCost);
                                ups.setBigDecimal(3, line.sellPrice());
                                ups.setDate(4, java.sql.Date.valueOf(line.expiry()));
                                ups.setInt(5, auth.employeeId());
                                ups.setInt(6, tonKhoId);
                                ups.executeUpdate();
                            } else {
                                lps.setInt(1, receipt.warehouseId());
                                lps.setInt(2, line.itemId());
                                lps.setString(3, batchTrim);
                                lps.setDate(4, java.sql.Date.valueOf(line.expiry()));
                                lps.setBigDecimal(5, afterQty);
                                lps.setBigDecimal(6, baseCost);
                                lps.setBigDecimal(7, line.sellPrice());
                                lps.setInt(8, auth.employeeId());
                                try (var lrs = lps.executeQuery()) {
                                    if (lrs.next()) tonKhoId = lrs.getInt(1);
                                }
                            }
                            if (tonKhoId > 0) {
                                tps.setInt(1, receipt.warehouseId());
                                tps.setInt(2, line.itemId());
                                tps.setInt(3, tonKhoId);
                                tps.setBigDecimal(4, baseQty);
                                tps.setBigDecimal(5, beforeQty);
                                tps.setBigDecimal(6, afterQty);
                                tps.setString(7, receiptCode);
                                tps.setInt(8, auth.employeeId());
                                tps.executeUpdate();
                            }
                        }
                    }
                }

                if (receipt.postStock()) {
                    audit.appendInCurrentTransaction(new HeThongKiemToanNhapLieu(
                            auth.employeeId(),
                            auth.roleId(),
                            auth.roleCode(),
                            auth.facilityId(),
                            auth.departmentId(),
                            KiemToanHanhDongMa.INV_RECEIPT_CREATED,
                            KiemToanTaiNguyenLoai.INVENTORY_RECEIPT,
                            receiptId,
                            KiemToanKetQua.SUCCESS,
                            null,
                            Instant.now(),
                            null,
                            auth.sessionId() != null ? auth.sessionId() : UUID.randomUUID()));
                }
                return KetQua.success(receiptCode);
            } catch (SQLException ex) {
                if (ex.getErrorCode() == 2627 || ex.getErrorCode() == 2601) {
                    return KetQua.failure("DUPLICATE_CODE", "Mã phiếu nhập " + receiptCode + " đã tồn tại. Vui lòng đổi mã phiếu.");
                }
                throw new IllegalStateException("Không thể lưu phiếu nhập kho.", ex);
            }
        });
    }

    @Override
    public List<SupplierPayment> payments(String receiptCode, PhanQuyenNguCanh auth) {
        return new ThanhToanNhaCungCapJdbc(connections, transactions).payments(receiptCode, auth);
    }

    @Override
    public KetQua<SupplierPayment> addPayment(String receiptCode, String paymentType, BigDecimal amount,
                                              String note, PhanQuyenNguCanh auth) {
        return new ThanhToanNhaCungCapJdbc(connections, transactions).addPayment(receiptCode, paymentType, amount, note, auth);
    }

    @Override
    public KetQua<Void> cancelPayment(int paymentId, PhanQuyenNguCanh auth) {
        return new ThanhToanNhaCungCapJdbc(connections, transactions).cancelPayment(paymentId, auth);
    }

    private static int insertHeader(Connection c, String code, DraftReceipt r, String status, String ghiChu, PhanQuyenNguCanh auth)
            throws SQLException {
        try (var chkKho = c.prepareStatement(
                "SELECT 1 FROM Kho WITH (HOLDLOCK) WHERE id=? AND maCoSo=? AND isDeleted=0 "
                        + "AND trangThai='HOAT_DONG' AND loaiKho IN ('KHO_TONG','TONG_HOP')")) {
            chkKho.setInt(1, r.warehouseId());
            chkKho.setInt(2, auth.facilityId());
            try (var rs = chkKho.executeQuery()) {
                if (!rs.next()) return 0;
            }
        }
        try (var chkSup = c.prepareStatement(
                "SELECT 1 FROM NhaCungCap WHERE id=? AND isDeleted=0")) {
            chkSup.setInt(1, r.supplierId());
            try (var rs = chkSup.executeQuery()) {
                if (!rs.next()) return 0;
            }
        }
        String sql = "INSERT INTO PhieuNhapKho (soPhieuNhap, maKho, maNhaCungCap, ngayNhap, tongTien, trangThai, ghiChu, createdBy) "
                + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (var ps = c.prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setInt(2, r.warehouseId());
            ps.setInt(3, r.supplierId());
            ps.setTimestamp(4, Timestamp.valueOf(r.docDate().atTime(LocalTime.now())));
            ps.setBigDecimal(5, r.total());
            ps.setString(6, status);
            ps.setString(7, ghiChu);
            ps.setInt(8, auth.employeeId());
            try (var rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private static String buildNotes(DraftReceipt r) {
        List<String> parts = new ArrayList<>();
        if (r.invoiceNumber() != null && !r.invoiceNumber().isBlank()) parts.add("Số HĐ: " + r.invoiceNumber().trim());
        if (r.invoiceDate() != null) parts.add("Ngày HĐ: " + r.invoiceDate());
        if (r.deliverer() != null && !r.deliverer().isBlank()) parts.add("Người giao: " + r.deliverer().trim());
        if (r.note() != null && !r.note().isBlank()) parts.add(r.note().trim());
        String joined = String.join(" | ", parts);
        return joined.length() > 500 ? joined.substring(0, 500) : joined;
    }

    private static String text(ResultSet rs, String col) throws SQLException {
        return ResultSetDocHoTro.text(rs, col);
    }

    private static BigDecimal money(ResultSet rs, String col) throws SQLException {
        return ResultSetDocHoTro.money(rs, col);
    }

    private static String trimTo(String s, int max) {
        return SqlChuoiHoTro.trimTo(s, max);
    }
}

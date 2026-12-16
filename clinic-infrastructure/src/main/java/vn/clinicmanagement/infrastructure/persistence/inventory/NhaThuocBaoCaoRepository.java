package vn.clinicmanagement.infrastructure.persistence.inventory;

import vn.clinicmanagement.application.inventory.NhaThuocBaoCaoReadPort;
import vn.clinicmanagement.infrastructure.persistence.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.support.ResultSetDocHoTro;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Triển khai truy vấn CSDL cho 13 mẫu báo cáo phân hệ Nhà Thuốc. */
public final class NhaThuocBaoCaoRepository implements NhaThuocBaoCaoReadPort {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter D_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final JdbcConnectionProvider connections;

    public NhaThuocBaoCaoRepository(JdbcConnectionProvider connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public BaoCaoKetQua getReport(LoaiBaoCao type, int facilityId, Integer warehouseId, LocalDateTime from, LocalDateTime to) {
        Objects.requireNonNull(type, "type");
        return switch (type) {
            case XUAT_NHAP_TON -> loadXuatNhapTon(type, facilityId, warehouseId, from, to);
            case DOANH_THU_NHA_THUOC -> loadDoanhThuNhaThuoc(type, facilityId, warehouseId, from, to);
            case LOI_NHUAN_NHA_THUOC -> loadLoiNhuanNhaThuoc(type, facilityId, warehouseId, from, to);
            case PHIEU_HOAN_TRA_THUOC, NHAP_TRA_LE -> loadHoanTra(type, facilityId, warehouseId, from, to);
            case PHIEU_NHAP_NCC, MUA_HANG_NHAP_KHO -> loadPhieuNhapNcc(type, facilityId, warehouseId, from, to);
            case THUOC_NHAP_NCC, KIEM_NHAP_THUOC_VAT_TU_NCC, BIEN_BAN_KIEM_NHAP_TU_NCC ->
                    loadChiTietNhapNcc(type, facilityId, warehouseId, from, to);
            case XUAT_THUOC_THEO_PHIEU -> loadXuatTheoPhieu(type, facilityId, warehouseId, from, to);
            case XUAT_BAN_HANG -> loadXuatBanHang(type, facilityId, warehouseId, from, to);
            case THU_HOI_KHA_DUNG -> loadThuHoiKhaDung(type, facilityId, warehouseId);
        };
    }

    @Override
    public BaoCaoKetQua getXuatNhapTonReport(int facilityId, Integer warehouseId, LocalDateTime from,
                                           LocalDateTime to, XuatNhapTonOptions options) {
        return xuatNhapTonTable(facilityId, warehouseId, from, to,
                options == null ? XuatNhapTonOptions.defaults() : options, false);
    }

    private BaoCaoKetQua xuatNhapTonTable(int facility, Integer warehouse, LocalDateTime from, LocalDateTime to,
                                         XuatNhapTonOptions options, boolean drugsOnly) {
        var warehouses = XuatNhapTonBaoCaoJdbc.warehouses(warehouse, options);
        var lines = new XuatNhapTonBaoCaoJdbc(connections).load(facility, warehouses, from, to, options, drugsOnly);
        boolean showGroup = !"NONE".equals(options.groupBy());
        boolean showBatch = XuatNhapTonBaoCaoJdbc.byBatch(options);
        List<String> columns = new ArrayList<>();
        if (showGroup) columns.add(switch (options.groupBy()) {
            case "ITEM_TYPE" -> "Loại thuốc, vật tư";
            case "PHARMACY_GROUP" -> "Nhóm dược lý";
            case "WAREHOUSE" -> "Kho";
            default -> "Nhóm dữ liệu";
        });
        columns.addAll(List.of("Mã thuốc", "Tên thuốc / Vật tư", "ĐVT"));
        if (showBatch) columns.addAll(List.of("Số lô", "Hạn dùng", "Đơn giá"));
        columns.addAll(List.of("Nhập kỳ", "Xuất kỳ", "Tồn cuối kỳ", "Giá trị tồn cuối kỳ"));

        List<List<Object>> rows = new ArrayList<>();
        BigDecimal value = BigDecimal.ZERO;
        for (var line : lines) {
            var data = line.data();
            List<Object> cells = new ArrayList<>();
            if (showGroup) cells.add(data.groupName());
            cells.addAll(List.of(data.itemCode(), data.itemName(), data.unit()));
            if (showBatch) cells.addAll(List.of(line.batch(), data.expiryDate(), data.importPrice()));
            cells.addAll(List.of(data.importQty(), data.exportQty(), data.closingQty(), data.closingAmount()));
            rows.add(cells);
            value = value.add(data.closingAmount());
        }
        return new BaoCaoKetQua(LoaiBaoCao.XUAT_NHAP_TON.title(), columns, rows,
                "Tổng giá trị tồn cuối kỳ: " + NumberFormat.getNumberInstance(Locale.US).format(value));
    }

    @Override
    public XuatNhapTonPrintData getXuatNhapTonPrintData(int facilityId, Integer warehouseId, LocalDateTime from,
                                                      LocalDateTime to, XuatNhapTonOptions options) {
        var opts = options != null ? options : XuatNhapTonOptions.defaults();
        var warehouses = XuatNhapTonBaoCaoJdbc.warehouses(warehouseId, opts);
        var rows = new XuatNhapTonBaoCaoJdbc(connections).load(facilityId, warehouses, from, to, opts, false)
                .stream().map(XuatNhapTonBaoCaoJdbc.Line::data).toList();
        return new XuatNhapTonPrintData(resolveWarehouseName(facilityId, warehouses), rows);
    }

    private String resolveWarehouseName(int facilityId, List<Integer> whIds) {
        if (whIds.size() == 1) {
            try (var lease = connections.acquire();
                 var ps = lease.connection().prepareStatement("SELECT tenKho FROM Kho WHERE id = ? AND maCoSo = ? AND isDeleted = 0")) {
                ps.setInt(1, whIds.get(0));
                ps.setInt(2, facilityId);
                try (var rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getString("tenKho");
                }
            } catch (SQLException ignored) {}
        }
        return whIds.size() > 1 ? "Tổng hợp nhiều kho" : "Kho Nhà Thuốc";
    }

    @Override
    public List<FilterItem> getWarehouses(int facilityId) {
        return loadFilterItems("SELECT id, tenKho AS name FROM Kho WHERE maCoSo = ? AND isDeleted = 0 ORDER BY tenKho", facilityId);
    }

    @Override
    public List<FilterItem> getSuppliers(int facilityId) {
        return loadFilterItems("SELECT id, tenNhaCungCap AS name FROM NhaCungCap WHERE isDeleted = 0 AND (maCoSo = ? OR maCoSo IS NULL) ORDER BY tenNhaCungCap", facilityId);
    }

    @Override
    public List<FilterItem> getActors(int facilityId) {
        return loadFilterItems("SELECT id, LTRIM(RTRIM(CONCAT(ISNULL(ho, N''), N' ', ISNULL(ten, N'')))) AS name FROM NhanVien WHERE isDeleted = 0 AND maCoSo = ? ORDER BY ten, ho", facilityId);
    }

    private List<FilterItem> loadFilterItems(String sql, int facilityId) {
        List<FilterItem> items = new ArrayList<>();
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    String name = rs.getString("name");
                    if (name != null && !name.isBlank()) {
                        items.add(new FilterItem(rs.getInt("id"), name));
                    }
                }
            }
        } catch (SQLException ex) {
            return List.of();
        }
        return List.copyOf(items);
    }

    private BaoCaoKetQua loadXuatNhapTon(LoaiBaoCao type, int facility, Integer warehouse,
                                         LocalDateTime from, LocalDateTime to) {
        var options = new XuatNhapTonOptions("NONE", "CODE", true, false,
                true, "ALL", false, null, List.of(), "", "", "");
        return xuatNhapTonTable(facility, warehouse, from, to, options, true);
    }

    private BaoCaoKetQua loadDoanhThuNhaThuoc(LoaiBaoCao type, int facilityId, Integer warehouseId, LocalDateTime from, LocalDateTime to) {
        String sql = """
                SELECT p.soPhieuXuat, p.ngayXuat, k.tenKho, p.loaiXuat, ISNULL(p.tongTien, 0) tongTien
                FROM PhieuXuatKho p
                JOIN Kho k ON k.id = p.maKhoXuat
                WHERE k.maCoSo = ? AND k.isDeleted = 0 AND p.isDeleted = 0
                  AND p.trangThaiNoiBo IN ('DA_XUAT', 'DA_NHAN')
                  AND p.loaiXuat IN ('BAN_THUOC', 'XUAT_LE')
                  AND (? IS NULL OR k.id = ?) AND p.ngayXuat >= ? AND p.ngayXuat < ?
                ORDER BY p.ngayXuat DESC, p.id DESC
                """;
        List<String> cols = List.of("Số phiếu", "Ngày xuất", "Kho thuốc", "Loại xuất", "Tổng tiền");
        return runDateRangeQuery(type.title(), cols, sql, facilityId, warehouseId, from, to,
                rs -> List.of(text(rs, "soPhieuXuat"), formatTs(rs, "ngayXuat"), text(rs, "tenKho"),
                        text(rs, "loaiXuat"), money(rs, "tongTien")), 4, "Tổng doanh thu");
    }

    private BaoCaoKetQua loadLoiNhuanNhaThuoc(LoaiBaoCao type, int facilityId, Integer warehouseId, LocalDateTime from, LocalDateTime to) {
        String sql = """
                SELECT i.maItem, i.tenItem, i.donViCoBan,
                       SUM(c.soLuong) slXuat,
                       SUM(ISNULL(c.thanhTienBanLe, c.soLuong * ISNULL(c.donGia, 0))) doanhThu,
                       SUM(c.soLuong * ISNULL(t.giaNhap, 0)) giaVon,
                       SUM(ISNULL(c.thanhTienBanLe, c.soLuong * ISNULL(c.donGia, 0)) - c.soLuong * ISNULL(t.giaNhap, 0)) loiNhuan
                FROM ChiTietXuatKho c
                JOIN PhieuXuatKho p ON p.id = c.maPhieuXuat
                JOIN Kho k ON k.id = p.maKhoXuat
                JOIN Item i ON i.id = c.maItem
                LEFT JOIN TonKho t ON t.id = c.maTonKho
                WHERE k.maCoSo = ? AND k.isDeleted = 0 AND p.isDeleted = 0 AND c.isDeleted = 0
                  AND p.trangThaiNoiBo IN ('DA_XUAT', 'DA_NHAN')
                  AND p.loaiXuat IN ('BAN_THUOC', 'XUAT_LE')
                  AND (? IS NULL OR k.id = ?) AND p.ngayXuat >= ? AND p.ngayXuat < ?
                GROUP BY i.maItem, i.tenItem, i.donViCoBan
                ORDER BY loiNhuan DESC, i.tenItem
                """;
        List<String> cols = List.of("Mã thuốc", "Tên thuốc", "ĐVT", "SL xuất", "Doanh thu", "Giá vốn", "Lợi nhuận");
        return runDateRangeQuery(type.title(), cols, sql, facilityId, warehouseId, from, to,
                rs -> List.of(text(rs, "maItem"), text(rs, "tenItem"), text(rs, "donViCoBan"),
                        money(rs, "slXuat"), money(rs, "doanhThu"), money(rs, "giaVon"), money(rs, "loiNhuan")),
                6, "Tổng lợi nhuận");
    }

    private BaoCaoKetQua loadHoanTra(LoaiBaoCao type, int facilityId, Integer warehouseId, LocalDateTime from, LocalDateTime to) {
        String sql = type == LoaiBaoCao.PHIEU_HOAN_TRA_THUOC
                ? """
                  SELECT p.soPhieuXuat code, p.ngayXuat dt, k.tenKho, p.loaiXuat loai, p.trangThaiNoiBo st, ISNULL(p.tongTien, 0) tongTien
                  FROM PhieuXuatKho p
                  JOIN Kho k ON k.id = p.maKhoXuat
                  WHERE k.maCoSo = ? AND k.isDeleted = 0 AND p.isDeleted = 0
                    AND p.trangThaiNoiBo IN ('DA_XUAT', 'DA_NHAN')
                    AND p.loaiXuat IN ('TRA_NCC', 'HOAN_TRA', 'XUAT_TRA')
                    AND (? IS NULL OR k.id = ?) AND p.ngayXuat >= ? AND p.ngayXuat < ?
                  ORDER BY p.ngayXuat DESC, p.id DESC
                  """
                : """
                  SELECT p.soPhieuNhap code, p.ngayNhap dt, k.tenKho, N'Nhập trả lẻ' loai, p.trangThai st, ISNULL(p.tongTien, 0) tongTien
                  FROM PhieuNhapKho p
                  JOIN Kho k ON k.id = p.maKho
                  WHERE k.maCoSo = ? AND k.isDeleted = 0 AND p.isDeleted = 0
                    AND p.trangThai IN ('NHAP_TRA', 'HOAN_TRA', 'TRA_LE')
                    AND (? IS NULL OR k.id = ?) AND p.ngayNhap >= ? AND p.ngayNhap < ?
                  ORDER BY p.ngayNhap DESC, p.id DESC
                  """;
        List<String> cols = List.of("Mã phiếu", "Ngày lập", "Kho thuốc", "Loại phiếu", "Trạng thái", "Tổng tiền");
        return runDateRangeQuery(type.title(), cols, sql, facilityId, warehouseId, from, to,
                rs -> List.of(text(rs, "code"), formatTs(rs, "dt"), text(rs, "tenKho"),
                        text(rs, "loai"), text(rs, "st"), money(rs, "tongTien")), 5, "Tổng tiền");
    }

    private BaoCaoKetQua loadPhieuNhapNcc(LoaiBaoCao type, int facilityId, Integer warehouseId, LocalDateTime from, LocalDateTime to) {
        String sql = """
                SELECT p.soPhieuNhap, p.ngayNhap, k.tenKho, ISNULL(ncc.tenNhaCungCap, N'') nccName,
                       p.trangThai, ISNULL(p.tongTien, 0) tongTien
                FROM PhieuNhapKho p
                JOIN Kho k ON k.id = p.maKho
                LEFT JOIN NhaCungCap ncc ON ncc.id = p.maNhaCungCap
                WHERE k.maCoSo = ? AND k.isDeleted = 0 AND p.isDeleted = 0
                  AND p.trangThai IN ('DA_NHAP', 'HOAN_THANH')
                  AND (? IS NULL OR k.id = ?) AND p.ngayNhap >= ? AND p.ngayNhap < ?
                ORDER BY p.ngayNhap DESC, p.id DESC
                """;
        List<String> cols = List.of("Số phiếu nhập", "Ngày nhập", "Kho nhập", "Nhà cung cấp", "Trạng thái", "Tổng tiền");
        return runDateRangeQuery(type.title(), cols, sql, facilityId, warehouseId, from, to,
                rs -> List.of(text(rs, "soPhieuNhap"), formatTs(rs, "ngayNhap"), text(rs, "tenKho"),
                        text(rs, "nccName"), text(rs, "trangThai"), money(rs, "tongTien")), 5, "Tổng tiền nhập");
    }

    private BaoCaoKetQua loadChiTietNhapNcc(LoaiBaoCao type, int facilityId, Integer warehouseId, LocalDateTime from, LocalDateTime to) {
        String sql = """
                SELECT p.soPhieuNhap, p.ngayNhap, ISNULL(ncc.tenNhaCungCap, N'') nccName,
                       i.maItem, i.tenItem, i.donViCoBan, c.soLo, c.hanSuDung,
                       c.soLuong, c.giaNhap, (c.soLuong * c.giaNhap) thanhTien
                FROM ChiTietNhapKho c
                JOIN PhieuNhapKho p ON p.id = c.maPhieuNhap
                JOIN Kho k ON k.id = p.maKho
                JOIN Item i ON i.id = c.maItem
                LEFT JOIN NhaCungCap ncc ON ncc.id = p.maNhaCungCap
                WHERE k.maCoSo = ? AND k.isDeleted = 0 AND p.isDeleted = 0 AND c.isDeleted = 0
                  AND p.trangThai IN ('DA_NHAP', 'HOAN_THANH')
                  AND (? IS NULL OR k.id = ?) AND p.ngayNhap >= ? AND p.ngayNhap < ?
                ORDER BY p.ngayNhap DESC, p.id DESC, c.id
                """;
        List<String> cols = List.of("Số phiếu", "Ngày nhập", "Nhà cung cấp", "Mã hàng", "Tên thuốc / Vật tư",
                "ĐVT", "Số lô", "Hạn dùng", "Số lượng", "Đơn giá", "Thành tiền");
        return runDateRangeQuery(type.title(), cols, sql, facilityId, warehouseId, from, to,
                rs -> List.of(text(rs, "soPhieuNhap"), formatTs(rs, "ngayNhap"), text(rs, "nccName"),
                        text(rs, "maItem"), text(rs, "tenItem"), text(rs, "donViCoBan"),
                        text(rs, "soLo"), formatDate(rs, "hanSuDung"),
                        money(rs, "soLuong"), money(rs, "giaNhap"), money(rs, "thanhTien")),
                10, "Tổng thành tiền");
    }

    private BaoCaoKetQua loadXuatTheoPhieu(LoaiBaoCao type, int facilityId, Integer warehouseId, LocalDateTime from, LocalDateTime to) {
        String sql = """
                SELECT p.soPhieuXuat, p.ngayXuat, k.tenKho, p.loaiXuat,
                       LTRIM(RTRIM(CONCAT(ISNULL(nv.ho, N''), N' ', ISNULL(nv.ten, N'')))) actorName,
                       p.trangThaiNoiBo, ISNULL(p.tongTien, 0) tongTien
                FROM PhieuXuatKho p
                JOIN Kho k ON k.id = p.maKhoXuat
                LEFT JOIN NhanVien nv ON nv.id = p.createdBy
                WHERE k.maCoSo = ? AND k.isDeleted = 0 AND p.isDeleted = 0
                  AND p.trangThaiNoiBo IN ('DA_XUAT', 'DA_NHAN')
                  AND (? IS NULL OR k.id = ?) AND p.ngayXuat >= ? AND p.ngayXuat < ?
                ORDER BY p.ngayXuat DESC, p.id DESC
                """;
        List<String> cols = List.of("Số phiếu xuất", "Ngày xuất", "Kho xuất", "Loại xuất", "Người lập", "Trạng thái", "Tổng tiền");
        return runDateRangeQuery(type.title(), cols, sql, facilityId, warehouseId, from, to,
                rs -> List.of(text(rs, "soPhieuXuat"), formatTs(rs, "ngayXuat"), text(rs, "tenKho"),
                        text(rs, "loaiXuat"), text(rs, "actorName"), text(rs, "trangThaiNoiBo"),
                        money(rs, "tongTien")), 6, "Tổng tiền xuất");
    }

    private BaoCaoKetQua loadXuatBanHang(LoaiBaoCao type, int facilityId, Integer warehouseId, LocalDateTime from, LocalDateTime to) {
        String sql = """
                SELECT p.soPhieuXuat, p.ngayXuat, k.tenKho, i.maItem, i.tenItem, i.donViCoBan,
                       c.soLuong, c.donGia, ISNULL(c.thanhTienBanLe, c.soLuong * ISNULL(c.donGia, 0)) thanhTien
                FROM ChiTietXuatKho c
                JOIN PhieuXuatKho p ON p.id = c.maPhieuXuat
                JOIN Kho k ON k.id = p.maKhoXuat
                JOIN Item i ON i.id = c.maItem
                WHERE k.maCoSo = ? AND k.isDeleted = 0 AND p.isDeleted = 0 AND c.isDeleted = 0
                  AND p.trangThaiNoiBo IN ('DA_XUAT', 'DA_NHAN')
                  AND p.loaiXuat IN ('BAN_THUOC', 'XUAT_LE')
                  AND (? IS NULL OR k.id = ?) AND p.ngayXuat >= ? AND p.ngayXuat < ?
                ORDER BY p.ngayXuat DESC, p.id DESC, c.id
                """;
        List<String> cols = List.of("Số phiếu", "Ngày xuất", "Kho xuất", "Mã thuốc", "Tên thuốc", "ĐVT", "Số lượng", "Đơn giá", "Thành tiền");
        return runDateRangeQuery(type.title(), cols, sql, facilityId, warehouseId, from, to,
                rs -> List.of(text(rs, "soPhieuXuat"), formatTs(rs, "ngayXuat"), text(rs, "tenKho"),
                        text(rs, "maItem"), text(rs, "tenItem"), text(rs, "donViCoBan"),
                        money(rs, "soLuong"), money(rs, "donGia"), money(rs, "thanhTien")),
                8, "Tổng thành tiền bán");
    }

    private BaoCaoKetQua loadThuHoiKhaDung(LoaiBaoCao type, int facilityId, Integer warehouseId) {
        String sql = """
                SELECT k.tenKho, i.maItem, i.tenItem, i.donViCoBan, t.soLo, t.hanSuDung,
                       t.soLuongTon, ISNULL(t.giaNhap, 0) giaNhap, (t.soLuongTon * ISNULL(t.giaNhap, 0)) giaTri
                FROM TonKho t
                JOIN Kho k ON k.id = t.maKho
                JOIN Item i ON i.id = t.maItem
                WHERE k.maCoSo = ? AND k.isDeleted = 0 AND t.isDeleted = 0 AND i.isDeleted = 0
                  AND (? IS NULL OR k.id = ?)
                  AND t.soLuongTon > 0
                  AND t.hanSuDung <= DATEADD(day, 30, CAST(GETDATE() AS DATE))
                ORDER BY t.hanSuDung ASC, i.tenItem
                """;
        List<String> cols = List.of("Kho thuốc", "Mã thuốc", "Tên thuốc", "ĐVT", "Số lô", "Hạn dùng", "Tồn khả dụng", "Đơn giá nhập", "Giá trị");
        return runQuery(type.title(), cols, sql, ps -> {
            ps.setInt(1, facilityId);
            ps.setObject(2, warehouseId, Types.INTEGER);
            ps.setObject(3, warehouseId, Types.INTEGER);
        }, rs -> List.of(text(rs, "tenKho"), text(rs, "maItem"), text(rs, "tenItem"), text(rs, "donViCoBan"),
                text(rs, "soLo"), formatDate(rs, "hanSuDung"),
                money(rs, "soLuongTon"), money(rs, "giaNhap"), money(rs, "giaTri")),
                8, "Tổng giá trị cần thu hồi / cận hạn");
    }

    private BaoCaoKetQua runDateRangeQuery(
            String title,
            List<String> columns,
            String sql,
            int facilityId,
            Integer warehouseId,
            LocalDateTime from,
            LocalDateTime to,
            RowMapper mapper,
            int sumColumnIndex,
            String sumLabel
    ) {
        return runQuery(title, columns, sql, ps -> {
            ps.setInt(1, facilityId);
            ps.setObject(2, warehouseId, Types.INTEGER);
            ps.setObject(3, warehouseId, Types.INTEGER);
            ps.setTimestamp(4, Timestamp.valueOf(from));
            ps.setTimestamp(5, Timestamp.valueOf(to));
        }, mapper, sumColumnIndex, sumLabel);
    }

    private BaoCaoKetQua runQuery(
            String title,
            List<String> columns,
            String sql,
            StatementBinder binder,
            RowMapper mapper,
            int sumColumnIndex,
            String sumLabel
    ) {
        List<List<Object>> rows = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        try (var lease = connections.acquire();
             var ps = lease.connection().prepareStatement(sql)) {
            binder.bind(ps);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    List<Object> row = mapper.map(rs);
                    rows.add(row);
                    if (sumColumnIndex >= 0 && sumColumnIndex < row.size() && row.get(sumColumnIndex) instanceof BigDecimal amount) {
                        total = total.add(amount);
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải dữ liệu báo cáo: " + title, ex);
        }
        String formattedTotal = NumberFormat.getNumberInstance(Locale.US).format(total);
        String summary = "Số dòng: " + rows.size() + "   |   " + sumLabel + ": " + formattedTotal;
        return new BaoCaoKetQua(title, columns, rows, summary);
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    @FunctionalInterface
    private interface RowMapper {
        List<Object> map(ResultSet rs) throws SQLException;
    }

    private static String text(ResultSet rs, String col) throws SQLException {
        return ResultSetDocHoTro.text(rs, col);
    }

    private static BigDecimal money(ResultSet rs, String col) throws SQLException {
        return ResultSetDocHoTro.money(rs, col);
    }

    private static String formatTs(ResultSet rs, String col) throws SQLException {
        LocalDateTime dt = ResultSetDocHoTro.localDateTime(rs, col);
        return dt == null ? "" : dt.format(DT_FMT);
    }

    @Override
    public List<FunctionalFoodItem> listFunctionalFoodItems(int facilityId) {
        return new ThucPhamChucNangBaoCaoQuery(connections).listFunctionalFoodItems(facilityId);
    }

    @Override
    public FunctionalFoodConsultData getFunctionalFoodConsultation(int visitId, int facilityId) {
        return new ThucPhamChucNangBaoCaoQuery(connections).getFunctionalFoodConsultation(visitId, facilityId);
    }

    @Override
    public BaoCaoKetQua getFunctionalFoodReport(int facilityId, LocalDateTime from, LocalDateTime to) {
        return new ThucPhamChucNangBaoCaoQuery(connections).getFunctionalFoodReport(facilityId, from, to);
    }

    private static String formatDate(ResultSet rs, String col) throws SQLException {
        var date = rs.getDate(col);
        return date == null ? "" : date.toLocalDate().format(D_FMT);
    }
}

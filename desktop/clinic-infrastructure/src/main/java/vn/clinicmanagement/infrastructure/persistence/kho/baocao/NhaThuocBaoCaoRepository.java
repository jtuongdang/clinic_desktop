package vn.clinicmanagement.infrastructure.persistence.kho.baocao;


import vn.clinicmanagement.infrastructure.persistence.kho.baocao.map.XuatNhapTonMap;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Đọc dữ liệu của bảy nhóm báo cáo nhà thuốc. */
public final class NhaThuocBaoCaoRepository implements INhaThuocBaoCaoRepository {

    private static final DateTimeFormatter DINH_DANG_NGAY_THANH_VIEN = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final JdbcConnectionProvider nguonKetNoiThanhVien;

    public NhaThuocBaoCaoRepository(JdbcConnectionProvider connections) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public BaoCaoKetQua getBaoCaoNhaThuoc(LoaiBaoCao type, int facilityId, Integer warehouseId, LocalDateTime from, LocalDateTime to) {
        return getBaoCaoNhaThuoc(type, facilityId, warehouseId, from, to, XuatNhapTonOptions.defaults());
    }

    @Override
    public BaoCaoKetQua getBaoCaoNhaThuoc(LoaiBaoCao type, int facilityId, Integer warehouseId,
                                         LocalDateTime from, LocalDateTime to, XuatNhapTonOptions options) {
        Objects.requireNonNull(type, "type");
        var o = options == null ? XuatNhapTonOptions.defaults() : options;
        return type.nhomChinh() == LoaiBaoCao.XUAT_NHAP_TON
                ? getBaoCaoXuatNhapTon(facilityId, warehouseId, from, to, o)
                : new NhaThuocBaoCaoNhomJdbc(nguonKetNoiThanhVien).load(type, facilityId, warehouseId, from, to, o);
    }

    @Override
    public BaoCaoKetQua getBaoCaoXuatNhapTon(int facilityId, Integer warehouseId, LocalDateTime from,
                                           LocalDateTime to, XuatNhapTonOptions options) {
        return getBangXuatNhapTon(facilityId, warehouseId, from, to,
                options == null ? XuatNhapTonOptions.defaults() : options, false);
    }

    private BaoCaoKetQua getBangXuatNhapTon(int facility, Integer warehouse, LocalDateTime from, LocalDateTime to,
                                         XuatNhapTonOptions options, boolean drugsOnly) {
        var cacKho = XuatNhapTonBaoCaoJdbc.getDanhSachKho(warehouse, options);
        var cacDongChiTiet = new XuatNhapTonBaoCaoJdbc(nguonKetNoiThanhVien).load(facility, cacKho, from, to, options, drugsOnly);
        boolean nhomHienThi = !"NONE".equals(options.nhomTheo());
        boolean hienThiLo = XuatNhapTonMap.theoLo(options);
        List<String> cacCot = new ArrayList<>();
        if (nhomHienThi) cacCot.add(switch (options.nhomTheo()) {
            case "ITEM_TYPE" -> "Loại thuốc, vật tư";
            case "PHARMACY_GROUP" -> "Nhóm dược lý";
            case "WAREHOUSE" -> "Kho";
            default -> "Nhóm dữ liệu";
        });
        cacCot.addAll(List.of("Mã thuốc", "Tên thuốc / Vật tư", "ĐVT"));
        if (hienThiLo) cacCot.addAll(List.of("Số lô", "Hạn dùng", "Đơn giá"));
        cacCot.addAll(List.of("Nhập kỳ", "Xuất kỳ", "Tồn cuối kỳ", "Giá trị tồn cuối kỳ"));

        List<List<Object>> cacDong = new ArrayList<>();
        BigDecimal giaTri2 = BigDecimal.ZERO;
        for (var dongChiTiet : cacDongChiTiet) {
            var duLieu = dongChiTiet.data();
            List<Object> cacO = new ArrayList<>();
            if (nhomHienThi) cacO.add(duLieu.tenNhom());
            cacO.addAll(List.of(duLieu.maMatHang(), duLieu.tenMatHang(), duLieu.donVi()));
            if (hienThiLo) cacO.addAll(List.of(dongChiTiet.batch(), duLieu.ngayHetHan(), duLieu.giaNhap()));
            cacO.addAll(List.of(duLieu.soLuongNhap(), duLieu.soLuongXuat(), duLieu.soLuongTonCuoiKy(), duLieu.giaTriTonCuoiKy()));
            cacDong.add(cacO);
            giaTri2 = giaTri2.add(duLieu.giaTriTonCuoiKy());
        }
        return new BaoCaoKetQua(LoaiBaoCao.XUAT_NHAP_TON.title(), cacCot, cacDong,
                "Tổng giá trị tồn cuối kỳ: " + NumberFormat.getNumberInstance(Locale.US).format(giaTri2));
    }

    @Override
    public XuatNhapTonPrintData getDuLieuInBaoCaoXuatNhapTon(int facilityId, Integer warehouseId, LocalDateTime from,
                                                      LocalDateTime to, XuatNhapTonOptions options) {
        var opts = options != null ? options : XuatNhapTonOptions.defaults();
        var cacKho = XuatNhapTonBaoCaoJdbc.getDanhSachKho(warehouseId, opts);
        var cacDong = new XuatNhapTonBaoCaoJdbc(nguonKetNoiThanhVien).load(facilityId, cacKho, from, to, opts, false)
                .stream().map(XuatNhapTonBaoCaoJdbc.Line::data).toList();
        return new XuatNhapTonPrintData(xacDinhTenKho(facilityId, cacKho), cacDong);
    }

    private String xacDinhTenKho(int facilityId, List<Integer> whIds) {
        if (whIds.size() == 1) {
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
                 var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement("SELECT tenKho FROM Kho WHERE id = ? AND maCoSo = ? AND isDeleted = 0")) {
                lenhTruyVan.setInt(1, whIds.get(0));
                lenhTruyVan.setInt(2, facilityId);
                try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    if (ketQuaTruyVan.next()) return ketQuaTruyVan.getString("tenKho");
                }
            } catch (SQLException ignored) {}
        }
        return whIds.size() > 1 ? "Tổng hợp nhiều kho" : "Kho Nhà Thuốc";
    }

    @Override
    public List<FilterItem> getDanhSachKho(int facilityId) {
        return getMatHangDeLoc("SELECT id, tenKho AS name FROM Kho WHERE maCoSo = ? AND isDeleted = 0 ORDER BY tenKho", facilityId);
    }

    @Override
    public List<FilterItem> getDanhSachNhaCungCap(int facilityId) {
        return getMatHangDeLoc("SELECT DISTINCT s.id, s.tenNhaCungCap AS name FROM dbo.NhaCungCap s JOIN dbo.PhieuNhapKho p ON p.maNhaCungCap=s.id AND p.isDeleted=0 JOIN dbo.Kho k ON k.id=p.maKho AND k.isDeleted=0 WHERE s.isDeleted=0 AND k.maCoSo=? ORDER BY name", facilityId);
    }

    @Override
    public List<FilterItem> getDanhSachNguoiThucHien(int facilityId) {
        return getMatHangDeLoc("SELECT n.id, LTRIM(RTRIM(CONCAT(ISNULL(n.ho, N''), N' ', ISNULL(n.ten, N'')))) AS name FROM dbo.NhanVien n WHERE n.isDeleted=0 AND EXISTS (SELECT 1 FROM dbo.PhanQuyenCoSo pq WHERE pq.maNhanVien=n.id AND pq.maCoSo=? AND pq.isDeleted=0) ORDER BY n.ten, n.ho", facilityId);
    }

    private List<FilterItem> getMatHangDeLoc(String sql, int facilityId) {
        List<FilterItem> cacPhanTu = new ArrayList<>();
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire();
             var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) {
                    String ten2 = ketQuaTruyVan.getString("name");
                    if (ten2 != null && !ten2.isBlank()) {
                        cacPhanTu.add(new FilterItem(ketQuaTruyVan.getInt("id"), ten2));
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không thể tải danh sách bộ lọc báo cáo.", ex);
        }
        return List.copyOf(cacPhanTu);
    }

    @Override
    public List<FunctionalFoodItem> getDanhSachThucPhamChucNang(int facilityId) {
        return new ThucPhamChucNangBaoCaoQuery(nguonKetNoiThanhVien).getMatHangThucPhamChucNang(facilityId);
    }

    @Override
    public FunctionalFoodConsultData getThongTinTuVanTrongPhamVi(int visit, int facility, int department) {
        return new ThucPhamChucNangBaoCaoQuery(nguonKetNoiThanhVien).readTuVanThucPhamChucNang(visit, facility, department);
    }

    @Override
    public FunctionalFoodConsultData getThongTinTuVanThucPhamChucNang(int visitId, int facilityId) {
        return new ThucPhamChucNangBaoCaoQuery(nguonKetNoiThanhVien).readTuVanThucPhamChucNang(visitId, facilityId);
    }

    @Override
    public BaoCaoKetQua getBaoCaoTuVanThucPhamChucNang(int facilityId, LocalDateTime from, LocalDateTime to) {
        return new ThucPhamChucNangBaoCaoQuery(nguonKetNoiThanhVien).readBaoCaoThucPhamChucNang(facilityId, from, to);
    }

    private static String formatDate(ResultSet rs, String col) throws SQLException {
        var ngay = rs.getDate(col);
        return ngay == null ? "" : ngay.toLocalDate().format(DINH_DANG_NGAY_THANH_VIEN);
    }
}

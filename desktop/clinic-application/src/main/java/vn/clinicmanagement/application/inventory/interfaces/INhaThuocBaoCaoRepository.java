package vn.clinicmanagement.application.inventory.interfaces;

import java.time.LocalDateTime;
import java.util.List;

/** Cổng đọc dữ liệu báo cáo phân hệ Nhà Thuốc. */
public interface INhaThuocBaoCaoRepository {

    enum LoaiBaoCao {
        XUAT_NHAP_TON("Báo Cáo Xuất Nhập Tồn"),
        DOANH_THU_NHA_THUOC("Báo Cáo Doanh Thu Nhà Thuốc"),
        LOI_NHUAN_NHA_THUOC("Báo Cáo Lợi Nhuận Nhà Thuốc"),
        PHIEU_HOAN_TRA_THUOC("Báo Cáo Hoàn Trả Thuốc"),
        NHAP_TRA_LE("Báo Cáo Nhập Trả Lẻ"),
        PHIEU_NHAP_NCC("Báo Cáo Nhập Nhà Cung Cấp"),
        THUOC_NHAP_NCC("Báo Cáo Thuốc Nhập Nhà Cung Cấp"),
        KIEM_NHAP_THUOC_VAT_TU_NCC("Báo Cáo Kiểm Nhập Thuốc Vật Tư (Ncc)"),
        BIEN_BAN_KIEM_NHAP_TU_NCC("Biên Bản Kiểm Nhập Thuốc Từ Nhà Cung Cấp"),
        XUAT_THUOC_THEO_PHIEU("Báo Cáo Xuất Thuốc Theo Phiếu"),
        MUA_HANG_NHAP_KHO("Báo Cáo Mua Hàng Nhập Kho"),
        XUAT_BAN_HANG("Báo Cáo Xuất Bán Hàng"),
        THU_HOI_KHA_DUNG("Báo Cáo Thuốc Cận Hạn");

        private final String tieuDeThanhVien;

        LoaiBaoCao(String title) {
            this.tieuDeThanhVien = title;
        }

        public String title() {
            return tieuDeThanhVien;
        }

        public LoaiBaoCao nhomChinh() {
            return switch (this) {
                case NHAP_TRA_LE -> PHIEU_HOAN_TRA_THUOC;
                case THUOC_NHAP_NCC, KIEM_NHAP_THUOC_VAT_TU_NCC, BIEN_BAN_KIEM_NHAP_TU_NCC,
                     MUA_HANG_NHAP_KHO -> PHIEU_NHAP_NCC;
                case XUAT_BAN_HANG -> DOANH_THU_NHA_THUOC;
                default -> this;
            };
        }

        public static List<LoaiBaoCao> cacNhomChinh() {
            return List.of(XUAT_NHAP_TON, DOANH_THU_NHA_THUOC, LOI_NHUAN_NHA_THUOC,
                    PHIEU_NHAP_NCC, XUAT_THUOC_THEO_PHIEU, PHIEU_HOAN_TRA_THUOC, THU_HOI_KHA_DUNG);
        }
    }

    record BaoCaoKetQua(
            String tieuDe,
            List<String> cacCot,
            List<List<Object>> cacDong,
            String tomTatDangChu
    ) {
        public BaoCaoKetQua {
            cacCot = cacCot != null ? List.copyOf(cacCot) : List.of();
            cacDong = cacDong != null ? cacDong.stream().map(List::copyOf).toList() : List.of();
            tomTatDangChu = tomTatDangChu != null ? tomTatDangChu : "";
        }
    }

    record XuatNhapTonOptions(
            String nhomTheo,
            String sapXepTheo,
            boolean gopCungMa,
            boolean gopCungLoGiaHan,
            boolean baoGomMatHangDaKhoa,
            String boLocIn,
            boolean chiNguoiDungHienTai,
            Integer idNguoiDungHienTai,
            List<Integer> dsIdKho,
            String boLocNhaCungCap,
            String boLocTacNhan,
            String boLocNguon
    ) {
        public XuatNhapTonOptions {
            nhomTheo = nhomTheo != null ? nhomTheo : "NONE";
            sapXepTheo = sapXepTheo != null ? sapXepTheo : "";
            boLocIn = boLocIn != null ? boLocIn : "ALL";
            dsIdKho = dsIdKho != null ? List.copyOf(dsIdKho) : List.of();
            boLocNhaCungCap = boLocNhaCungCap != null ? boLocNhaCungCap.trim() : "";
            boLocTacNhan = boLocTacNhan != null ? boLocTacNhan.trim() : "";
            boLocNguon = boLocNguon != null ? boLocNguon.trim() : "";
        }

        public static XuatNhapTonOptions defaults() {
            return new XuatNhapTonOptions("NONE", "", false, false, false, "ALL", false, null, List.of(), "", "", "");
        }
    }

    record FilterItem(int id, String ten) {}

    record XuatNhapTonPrintRow(
            String tenNhom,
            String maMatHang,
            String tenMatHang,
            String hamLuong,
            String hoatChat,
            String donVi,
            String ngayHetHan,
            java.math.BigDecimal giaNhap,
            java.math.BigDecimal giaXuat,
            java.math.BigDecimal soLuongTonDauKy,
            java.math.BigDecimal giaTriTonDauKy,
            java.math.BigDecimal soLuongNhap,
            java.math.BigDecimal giaTriNhap,
            java.math.BigDecimal soLuongXuat,
            java.math.BigDecimal giaTriXuat,
            java.math.BigDecimal soLuongTonCuoiKy,
            java.math.BigDecimal giaTriTonCuoiKy
    ) {}

    record XuatNhapTonPrintData(String tenKho, List<XuatNhapTonPrintRow> cacDong) {
        public XuatNhapTonPrintData {
            tenKho = tenKho != null && !tenKho.isBlank() ? tenKho : "Kho Nhà Thuốc";
            cacDong = cacDong != null ? List.copyOf(cacDong) : List.of();
        }
    }

    record FunctionalFoodItem(
            int id,
            String ma,
            String ten,
            String donVi,
            String quyCachDongGoi,
            java.math.BigDecimal donGiaMacDinh,
            java.math.BigDecimal soLuongTon
    ) {}

    record FunctionalFoodConsultLine(
            String maMatHang,
            String tenMatHang,
            String donVi,
            java.math.BigDecimal soLuong,
            java.math.BigDecimal gia,
            java.math.BigDecimal soTien,
            String lieuDung,
            String tanSuat,
            String huongDanSuDung
    ) {}

    record FunctionalFoodConsultData(
            int idLuotKham,
            String maLuotKham,
            String maBenhNhan,
            String tenBenhNhan,
            String gioiTinh,
            String tenBacSi,
            LocalDateTime thoiDiemKeDon,
            String loiDan,
            List<FunctionalFoodConsultLine> cacDong
    ) {
        public FunctionalFoodConsultData {
            cacDong = cacDong != null ? List.copyOf(cacDong) : List.of();
        }
    }

    BaoCaoKetQua getBaoCaoNhaThuoc(LoaiBaoCao type, int facilityId, Integer warehouseId, LocalDateTime from, LocalDateTime to);

    default BaoCaoKetQua getBaoCaoNhaThuoc(LoaiBaoCao type, int facilityId, Integer warehouseId,
                                         LocalDateTime from, LocalDateTime to, XuatNhapTonOptions options) {
        return getBaoCaoNhaThuoc(type, facilityId, warehouseId, from, to);
    }


    default BaoCaoKetQua getBaoCaoXuatNhapTon(
            int facilityId,
            Integer warehouseId,
            LocalDateTime from,
            LocalDateTime to,
            XuatNhapTonOptions options
    ) {
        return getBaoCaoNhaThuoc(LoaiBaoCao.XUAT_NHAP_TON, facilityId, warehouseId, from, to);
    }

    default XuatNhapTonPrintData getDuLieuInBaoCaoXuatNhapTon(
            int facilityId,
            Integer warehouseId,
            LocalDateTime from,
            LocalDateTime to,
            XuatNhapTonOptions options
    ) {
        return new XuatNhapTonPrintData("Kho Nhà Thuốc", List.of());
    }

    default List<FilterItem> getDanhSachKho(int facilityId) {
        return List.of();
    }

    default List<FilterItem> getDanhSachNhaCungCap(int facilityId) {
        return List.of();
    }

    default List<FilterItem> getDanhSachNguoiThucHien(int facilityId) {
        return List.of();
    }

    default List<FunctionalFoodItem> getDanhSachThucPhamChucNang(int facilityId) {
        return List.of();
    }

    default FunctionalFoodConsultData getThongTinTuVanTrongPhamVi(int visitId, int facilityId, int departmentId) {
        throw new UnsupportedOperationException("Chưa hỗ trợ tư vấn theo khoa.");
    }

    default FunctionalFoodConsultData getThongTinTuVanThucPhamChucNang(int visitId, int facilityId) {
        return null;
    }

    default BaoCaoKetQua getBaoCaoTuVanThucPhamChucNang(int facilityId, LocalDateTime from, LocalDateTime to) {
        return new BaoCaoKetQua("Báo Cáo Thực Phẩm Chức Năng", List.of(), List.of(), "");
    }
}

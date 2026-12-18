package vn.clinicmanagement.application.inventory.receive;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/** Hợp đồng nhập thuốc từ nhà cung cấp (tải danh mục và lưu phiếu tạm / nhập kho). */
public interface NhapNhaCungCap {
    record Warehouse(int id, String ten) {
        @Override public String toString() { return ten; }
    }

    record Supplier(int id, String ten, String maSoThue, String soDienThoai, String thuDienTu, String diaChi) {
        @Override public String toString() { return ten; }
    }

    record UnitOption(String donVi, BigDecimal tyLeQuyDoi, BigDecimal giaBan, boolean donViCoBan) {
        public UnitOption {
            donVi = donVi != null ? donVi.trim() : "";
            tyLeQuyDoi = tyLeQuyDoi != null && tyLeQuyDoi.signum() > 0 ? tyLeQuyDoi : BigDecimal.ONE;
            giaBan = giaBan != null ? giaBan : BigDecimal.ZERO;
        }

        @Override public String toString() {
            if (donViCoBan || tyLeQuyDoi.compareTo(BigDecimal.ONE) == 0) {
                return donVi;
            }
            return donVi + " (×" + tyLeQuyDoi.stripTrailingZeros().toPlainString() + ")";
        }
    }

    record DrugOption(int id, String ma, String ten, String donVi, String nongDo,
                      String hamLuong, String quocGia, String nhaSanXuat, String dangKy,
                      String nhom, BigDecimal donGiaVonMacDinh, BigDecimal donGiaMacDinh,
                      List<UnitOption> cacDonVi) {
        public DrugOption {
            cacDonVi = cacDonVi != null ? List.copyOf(cacDonVi) : List.of();
        }

        public DrugOption(int id, String code, String name, String unit, String concentration,
                          String strength, String country, String maker, String registration,
                          String group, BigDecimal defaultCost, BigDecimal defaultPrice) {
            this(id, code, name, unit, concentration, strength, country, maker, registration,
                    group, defaultCost, defaultPrice,
                    List.of(new UnitOption(unit, BigDecimal.ONE, defaultPrice, true)));
        }

        public List<UnitOption> layDonViThuocKhaDung() {
            if (!cacDonVi.isEmpty()) return cacDonVi;
            return List.of(new UnitOption(donVi, BigDecimal.ONE, donGiaMacDinh, true));
        }

        @Override public String toString() { return ten; }
    }

    record ReceiptLine(int idMatHang, String maMatHang, String tenMatHang, String donVi, String lo,
                       LocalDate hanSuDung, BigDecimal soLuong, BigDecimal donGiaVon,
                       BigDecimal phanTramVAT, BigDecimal phanTramGiamGia, BigDecimal giaBan,
                       BigDecimal tyLeQuyDoi) {
        public ReceiptLine {
            tyLeQuyDoi = tyLeQuyDoi != null ? tyLeQuyDoi : BigDecimal.ONE;
        }

        public ReceiptLine(int itemId, String itemCode, String itemName, String unit, String batch,
                           LocalDate expiry, BigDecimal quantity, BigDecimal unitCost,
                           BigDecimal vatPercent, BigDecimal discountPercent, BigDecimal sellPrice) {
            this(itemId, itemCode, itemName, unit, batch, expiry, quantity, unitCost,
                    vatPercent, discountPercent, sellPrice, BigDecimal.ONE);
        }

        public BigDecimal realUnitCost() {
            BigDecimal coSo = donGiaVon != null ? donGiaVon : BigDecimal.ZERO;
            BigDecimal vat = phanTramVAT != null ? phanTramVAT : BigDecimal.ZERO;
            BigDecimal giamGia = phanTramGiamGia != null ? phanTramGiamGia : BigDecimal.ZERO;
            return coSo.multiply(BigDecimal.valueOf(100).add(vat))
                    .multiply(BigDecimal.valueOf(100).subtract(giamGia))
                    .movePointLeft(4)
                    .setScale(2, RoundingMode.HALF_UP);
        }

        public BigDecimal tinhThanhTienDongNhap() {
            BigDecimal qty = soLuong != null ? soLuong : BigDecimal.ZERO;
            return qty.multiply(realUnitCost()).setScale(2, RoundingMode.HALF_UP);
        }

        public BigDecimal tinhSoLuongCoSo() {
            BigDecimal qty = soLuong != null ? soLuong : BigDecimal.ZERO;
            BigDecimal tyLe = tyLeQuyDoi != null && tyLeQuyDoi.signum() > 0 ? tyLeQuyDoi : BigDecimal.ONE;
            return qty.multiply(tyLe).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros().scale() < 0
                    ? qty.multiply(tyLe).setScale(0, RoundingMode.HALF_UP)
                    : qty.multiply(tyLe).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros();
        }

        public BigDecimal tinhGiaThucTeDonViCoSo() {
            BigDecimal tyLe = tyLeQuyDoi != null && tyLeQuyDoi.signum() > 0 ? tyLeQuyDoi : BigDecimal.ONE;
            if (tyLe.compareTo(BigDecimal.ONE) == 0) {
                return realUnitCost();
            }
            return realUnitCost().divide(tyLe, 2, RoundingMode.HALF_UP);
        }
    }

    record DraftReceipt(String so, int idKho, int idNhaCungCap, LocalDate ngayChungTu,
                        LocalDate ngayHoaDon, String soHoaDon, String nguoiGiaoHang,
                        String ghiChu, List<ReceiptLine> cacDong, boolean ghiNhanTonKho) {
        public DraftReceipt {
            cacDong = cacDong != null ? List.copyOf(cacDong) : List.of();
        }

        public BigDecimal tinhTongTienPhieuNhap() {
            return cacDong.stream().map(ReceiptLine::tinhThanhTienDongNhap).reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        public void kiemTraPhieuNhapNhaCungCap() {
            if (idKho <= 0 || idNhaCungCap <= 0 || ngayChungTu == null || cacDong.isEmpty()) {
                throw new IllegalArgumentException("Vui lòng chọn kho thuốc, nhà cung cấp, ngày lập và ít nhất 1 dòng thuốc.");
            }
            if (so != null && so.trim().length() > 50) {
                throw new IllegalArgumentException("Mã phiếu nhập tối đa 50 ký tự.");
            }
            for (ReceiptLine dongChiTiet : cacDong) {
                if (dongChiTiet.idMatHang() <= 0 || dongChiTiet.lo() == null || dongChiTiet.lo().isBlank() || dongChiTiet.lo().trim().length() > 50) {
                    throw new IllegalArgumentException("Mỗi dòng thuốc cần chọn thuốc và nhập số lô (tối đa 50 ký tự).");
                }
                if (dongChiTiet.hanSuDung() == null) {
                    throw new IllegalArgumentException("Vui lòng nhập đầy đủ hạn sử dụng (dd/MM/yyyy).");
                }
                if (ghiNhanTonKho && !dongChiTiet.hanSuDung().isAfter(LocalDate.now())) {
                    throw new IllegalArgumentException("Không thể nhập kho lô " + dongChiTiet.lo() + " đã hết hạn hoặc hết hạn hôm nay.");
                }
                if (dongChiTiet.soLuong() == null || dongChiTiet.soLuong().signum() <= 0) {
                    throw new IllegalArgumentException("Số lượng nhập phải lớn hơn 0.");
                }
                if (dongChiTiet.tyLeQuyDoi() == null || dongChiTiet.tyLeQuyDoi().signum() <= 0) {
                    throw new IllegalArgumentException("Tỷ lệ quy đổi đơn vị phải lớn hơn 0.");
                }
                if (dongChiTiet.donGiaVon() == null || dongChiTiet.donGiaVon().signum() < 0
                        || dongChiTiet.giaBan() == null || dongChiTiet.giaBan().signum() < 0) {
                    throw new IllegalArgumentException("Giá mua và giá bán không được âm.");
                }
                for (BigDecimal tyLe2 : List.of(dongChiTiet.phanTramVAT(), dongChiTiet.phanTramGiamGia())) {
                    if (tyLe2 == null || tyLe2.signum() < 0 || tyLe2.compareTo(BigDecimal.valueOf(100)) > 0) {
                        throw new IllegalArgumentException("VAT và chiết khấu phải nằm trong khoảng 0% - 100%.");
                    }
                }
            }
        }
    }

    record SupplierPayment(int id, String maThanhToan, String loaiThanhToan, LocalDateTime thoiDiemThanhToan,
                           BigDecimal soTien, String ghiChu, String trangThai) {
        public boolean isActive() { return "HOAT_DONG".equals(trangThai); }
    }

    static boolean permitted(PhanQuyenNguCanh auth) {
        return auth != null && auth.isValid()
                && Set.of("ADMIN", "PHARMACIST", "WAREHOUSE_MANAGER").contains(auth.maVaiTro());
    }

    List<Warehouse> warehouses(PhanQuyenNguCanh auth);
    List<Supplier> suppliers(PhanQuyenNguCanh auth);
    KetQua<Supplier> luuNhaCungCap(Supplier supplier, PhanQuyenNguCanh auth);
    List<DrugOption> drugs(PhanQuyenNguCanh auth);
    KetQua<String> luuPhieuNhapNhaCungCap(DraftReceipt receipt, PhanQuyenNguCanh auth);

    default List<SupplierPayment> payments(String receiptCode, PhanQuyenNguCanh auth) {
        return List.of();
    }

    default KetQua<SupplierPayment> themThanhToanNhaCungCap(String receiptCode, String paymentType, BigDecimal amount,
                                               String note, PhanQuyenNguCanh auth) {
        return KetQua.failure("UNSUPPORTED", "Chức năng thanh toán hóa đơn chưa được kích hoạt.");
    }

    default KetQua<Void> huyThanhToanNhaCungCap(int paymentId, PhanQuyenNguCanh auth) {
        return KetQua.failure("UNSUPPORTED", "Chức năng hủy thanh toán chưa được kích hoạt.");
    }
}

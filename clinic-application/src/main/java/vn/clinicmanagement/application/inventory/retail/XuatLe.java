package vn.clinicmanagement.application.inventory.retail;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

public interface XuatLe {
    record Warehouse(int id, String ten) {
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

    record Lot(int id, int idMatHang, String ma, String ten, String donVi, String hamLuong,
               String quyCachDongGoi, String quocGia, String nhaSanXuat, String dangKy, String lo,
               LocalDate hanSuDung, BigDecimal soLuongTon, BigDecimal chiPhi, BigDecimal gia,
               BigDecimal vat, String maVach, String huongDan, List<UnitOption> cacDonVi) {
        public Lot {
            cacDonVi = cacDonVi != null ? List.copyOf(cacDonVi) : List.of();
        }

        public Lot(int id, int itemId, String code, String name, String unit, String strength,
                   String packing, String country, String maker, String registration, String batch,
                   LocalDate expiry, BigDecimal stock, BigDecimal cost, BigDecimal price,
                   BigDecimal vat, String barcode, String directions) {
            this(id, itemId, code, name, unit, strength, packing, country, maker, registration, batch,
                    expiry, stock, cost, price, vat, barcode, directions,
                    List.of(new UnitOption(unit, BigDecimal.ONE, price, true)));
        }

        public List<UnitOption> layDonViXuatKhaDung() {
            if (!cacDonVi.isEmpty()) return cacDonVi;
            return List.of(new UnitOption(donVi, BigDecimal.ONE, gia, true));
        }
    }

    record Line(Lot lo, BigDecimal soLuong, BigDecimal vat, BigDecimal giamGia,
                String huongDan, String chanDoan,
                String donViBan, BigDecimal tyLeQuyDoi, BigDecimal donGia) {
        public Line {
            donViBan = (donViBan != null && !donViBan.isBlank()) ? donViBan.trim() : (lo != null ? lo.donVi() : "");
            tyLeQuyDoi = tyLeQuyDoi != null ? tyLeQuyDoi : BigDecimal.ONE;
            donGia = donGia != null ? donGia : (lo != null ? lo.gia() : BigDecimal.ZERO);
        }

        public Line(Lot lot, BigDecimal quantity, BigDecimal vat, BigDecimal discount,
                    String directions, String diagnosis) {
            this(lot, quantity, vat, discount, directions, diagnosis,
                    lot != null ? lot.donVi() : "", BigDecimal.ONE, lot != null ? lot.gia() : BigDecimal.ZERO);
        }

        public BigDecimal tinhSoLuongQuyDoiCoSo() {
            BigDecimal tho = soLuong.multiply(tyLeQuyDoi).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros();
            return tho.scale() < 0 ? tho.setScale(0, RoundingMode.HALF_UP) : tho;
        }

        public BigDecimal tinhThanhTien() {
            return soLuong.multiply(donGia).multiply(BigDecimal.valueOf(100).add(vat))
                    .multiply(BigDecimal.valueOf(100).subtract(giamGia)).movePointLeft(4)
                    .setScale(2, RoundingMode.HALF_UP);
        }
    }

    record Customer(String ma, String ten, String tuoi, String gioiTinh, String diaChi,
                    String soDienThoai, String thuDienTu, String ghiChu, String bacSi) {}

    record Ticket(UUID maDinhDanh, int idKho, LocalDate ngay, Customer khachHang, List<Line> cacDong) {
        public Ticket { cacDong = List.copyOf(cacDong); }
        public String number() { return "XL-" + maDinhDanh; }
        public BigDecimal tinhTongTien() { return cacDong.stream().map(Line::tinhThanhTien).reduce(BigDecimal.ZERO, BigDecimal::add); }

        public void kiemTraDuLieuPhieuXuatLe() {
            if (ngay == null || ngay.isAfter(LocalDate.now()) || cacDong.isEmpty() || idKho <= 0 || maDinhDanh == null)
                throw new IllegalArgumentException("Kiểm tra kho, ngày lập và danh sách thuốc.");
            if (!khachHang.tuoi().isBlank() && !khachHang.tuoi().matches("[0-9]{1,3}"))
                throw new IllegalArgumentException("Tuổi phải là số nguyên từ 0 đến 999.");
            if (khachHang.ma().length() > 50 || khachHang.soDienThoai().length() > 50 || khachHang.gioiTinh().length() > 20
                    || khachHang.diaChi().length() > 500 || khachHang.ghiChu().length() > 500
                    || khachHang.ten().length() > 255 || khachHang.thuDienTu().length() > 255 || khachHang.bacSi().length() > 255)
                throw new IllegalArgumentException("Thông tin khách hàng vượt độ dài cho phép.");
            var batches = new HashSet<Integer>();
            for (Line dongChiTiet : cacDong) {
                var qty = dongChiTiet.soLuong().stripTrailingZeros();
                var tyLe = dongChiTiet.tyLeQuyDoi().stripTrailingZeros();
                if (!batches.add(dongChiTiet.lo().id()) || qty.signum() <= 0 || qty.scale() > 4 || qty.precision()-qty.scale() > 14
                        || tyLe.signum() <= 0 || tyLe.scale() > 4)
                    throw new IllegalArgumentException("Kiểm tra lô thuốc và số lượng xuất (tối đa 4 chữ số thập phân).");
                var coSoSoLuong = dongChiTiet.tinhSoLuongQuyDoiCoSo().stripTrailingZeros();
                if (coSoSoLuong.signum() <= 0 || coSoSoLuong.scale() > 4 || coSoSoLuong.precision()-coSoSoLuong.scale() > 14)
                    throw new IllegalArgumentException("Số lượng quy đổi đơn vị cơ bản không hợp lệ.");
                for (BigDecimal tyLe2 : List.of(dongChiTiet.vat(), dongChiTiet.giamGia()))
                    if (tyLe2.signum() < 0 || tyLe2.compareTo(BigDecimal.valueOf(100)) > 0 || tyLe2.stripTrailingZeros().scale() > 2)
                        throw new IllegalArgumentException("VAT và miễn giảm phải từ 0 đến 100%, tối đa 2 chữ số thập phân.");
                if (dongChiTiet.lo().gia().signum() < 0 || dongChiTiet.donGia().signum() < 0
                        || dongChiTiet.huongDan().length() > 1000 || dongChiTiet.chanDoan().length() > 1000)
                    throw new IllegalArgumentException("Kiểm tra giá bán, hướng dẫn sử dụng và chẩn đoán.");
            }
            if (tinhTongTien().precision() > 18) throw new IllegalArgumentException("Tổng tiền vượt giới hạn của phiếu xuất.");
        }
    }

    static boolean permitted(PhanQuyenNguCanh auth) {
        return auth != null && auth.isValid() && Set.of("ADMIN", "PHARMACIST").contains(auth.maVaiTro());
    }

    List<Warehouse> warehouses(PhanQuyenNguCanh auth);
    List<Lot> lots(int warehouseId, PhanQuyenNguCanh auth);
    KetQua<String> luuPhieuXuatLe(Ticket ticket, PhanQuyenNguCanh auth);
}

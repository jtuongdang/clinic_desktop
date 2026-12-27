package vn.clinicmanagement.application.inventory.create;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.authorization.KiemTraQuyen;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository;
import vn.clinicmanagement.domain.common.enums.LoaiMatHang;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.valueobjects.GiaMatHang;
import vn.clinicmanagement.domain.inventory.valueobjects.NguongTonKho;
import vn.clinicmanagement.domain.inventory.valueobjects.ThongTinDuocLy;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Tạo hoặc cập nhật thuốc, metadata, biểu mẫu và audit cùng một giao dịch. Không tạo tồn kho từ số lô nhập trên danh mục. */
public final class CreateThuocDayDuHandler extends BoXuLyCoPhanQuyen {
    private static final Set<String> DUOC_PHEP_CAC_VAI_TRO = Set.of("ADMIN", "PHARMACIST");
    private static final Set<String> TIEN = Set.of("giaBHYT", "giaVienPhi", "giaYeuCau", "giaNuocNgoai", "giaMua", "giaBan");
    private static final Set<String> PHAN_TRAM = Set.of("tyLeDungTuyen", "tyLeTraiTuyen", "vatMua", "vatBan");
    private static final Set<String> CAC_CANH_BAO = Set.of("canhBaoHSD", "canhBaoTon", "canhBaoKhaDung", "canhBaoNgay");

    private final IKhoRepository tonKhoThanhVien;
    private final INhaThuocDanhSachRepository cacChiTietThanhVien;
    private final ITransactionBoundary quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public CreateThuocDayDuHandler(IKhoRepository inventory, INhaThuocDanhSachRepository details,
                                   ITransactionBoundary transactions, IKiemToanWriteRepository audit) {
        this.tonKhoThanhVien = Objects.requireNonNull(inventory);
        this.cacChiTietThanhVien = Objects.requireNonNull(details);
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions);
        this.kiemToanThanhVien = Objects.requireNonNull(audit);
    }

    public KetQua<CreateMatHangBienNhan> handle(Map<String, String> input, PhanQuyenNguCanh auth) {
        if (!duocPhep(auth, "DANH_MUC", HanhDongQuyen.TAO)) {
            return KetQua.failure("AUTH_ACCESS_DENIED", "Không có quyền thêm thuốc trong phiên hiện tại.");
        }
        Map<String, String> cacTruong = normalizeFields(input);
        String loiKiemTra = validateFields(cacTruong, true);
        if (loiKiemTra != null) return KetQua.failure("VALIDATION_ERROR", loiKiemTra);

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            if (tonKhoThanhVien.findMatHangTheoMa(cacTruong.get("maThuoc")).isPresent()) {
                return KetQua.failure("DUPLICATE_CODE", "Mã thuốc đã tồn tại. Vui lòng đổi mã thuốc.");
            }
            MatHang matHang = new MatHang();
            applyDrugFields(matHang, cacTruong, true);
            matHang.setCreatedBy(auth.idNhanVien());
            tonKhoThanhVien.saveMatHang(matHang);
            cacChiTietThanhVien.saveBieuMauThuoc(buildMetadata(matHang, cacTruong), cacTruong, auth.idCoSo(), auth.idNhanVien());
            GhiNhatKyKiemToan.appendSuccess(kiemToanThanhVien, auth, null,
                    KiemToanHanhDongMa.INV_ITEM_CREATED, KiemToanTaiNguyenLoai.ITEM, matHang.getId());
            return KetQua.success(new CreateMatHangBienNhan(matHang.getId(), matHang.getMaItem(), matHang.getTenItem()));
        });
    }

    /** Cập nhật toàn bộ biểu mẫu thuốc và metadata trong cùng một giao dịch. */
    public KetQua<CreateMatHangBienNhan> handleUpdate(int itemId, Map<String, String> input, PhanQuyenNguCanh auth) {
        if (itemId <= 0) return KetQua.failure("VALIDATION_ERROR", "Mã định danh thuốc không hợp lệ.");
        if (!duocPhep(auth, "DANH_MUC", HanhDongQuyen.SUA)) {
            return KetQua.failure("AUTH_ACCESS_DENIED", "Không có quyền sửa thuốc trong phiên hiện tại.");
        }
        Map<String, String> cacTruong = normalizeFields(input);
        String loiKiemTra = validateFields(cacTruong, false);
        if (loiKiemTra != null) return KetQua.failure("VALIDATION_ERROR", loiKiemTra);

        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            var existingOpt = tonKhoThanhVien.findMatHangTheoId(itemId);
            if (existingOpt.isEmpty()) return KetQua.failure("NOT_FOUND", "Không tìm thấy thuốc để cập nhật.");
            MatHang matHang = existingOpt.get();
            if(matHang.getLoaiItem()!=LoaiMatHang.THUOC)return KetQua.failure("INVALID_ITEM_TYPE","Mặt hàng này không phải thuốc. Mở cấu hình vật tư / hóa chất để cập nhật.");
            String maMoi = cacTruong.get("maThuoc");
            if (!maMoi.equalsIgnoreCase(matHang.getMaItem()) && tonKhoThanhVien.findMatHangTheoMa(maMoi).isPresent()) {
                return KetQua.failure("DUPLICATE_CODE", "Mã thuốc đã tồn tại. Vui lòng đổi mã thuốc.");
            }
            applyDrugFields(matHang, cacTruong, false);
            matHang.setUpdatedBy(auth.idNhanVien());
            tonKhoThanhVien.saveMatHang(matHang);
            cacChiTietThanhVien.updateBieuMauThuoc(matHang.getId(), buildMetadata(matHang, cacTruong), cacTruong, auth.idCoSo(), auth.idNhanVien());
            GhiNhatKyKiemToan.appendSuccess(kiemToanThanhVien, auth, null,
                    KiemToanHanhDongMa.INV_ITEM_CREATED, KiemToanTaiNguyenLoai.ITEM, matHang.getId());
            return KetQua.success(new CreateMatHangBienNhan(matHang.getId(), matHang.getMaItem(), matHang.getTenItem()));
        });
    }

    private static Map<String, String> normalizeFields(Map<String, String> input) {
        if (input == null) return null;
        Map<String, String> cacTruong = new LinkedHashMap<>();
        input.forEach((key, value) -> cacTruong.put(key, Objects.toString(value, "").trim()));
        return cacTruong;
    }

    private static String validateFields(Map<String, String> fields, boolean creating) {
        if (fields == null) return "Biểu mẫu thuốc không được để trống.";
        if (fields.getOrDefault("maThuoc", "").isBlank()
                || fields.getOrDefault("tenThuoc", "").isBlank()
                || fields.getOrDefault("donViTinh", "").isBlank()) {
            return "Vui lòng nhập mã thuốc, tên thuốc và đơn vị tính.";
        }
        if (fields.get("maThuoc").length() > 50 || fields.get("tenThuoc").length() > 255 || fields.get("donViTinh").length() > 50) {
            return "Mã thuốc tối đa 50 ký tự, tên thuốc 255 ký tự, đơn vị tính 50 ký tự.";
        }
        for (String khoa2 : List.of("hamLuong", "nongDo", "theTich", "loaiDichVu", "maThuocBHYT", "maDuocQuocGia", "nuocSanXuat", "maHoatChat", "duongDung", "maVach")) {
            if (fields.getOrDefault(khoa2, "").length() > 100) {
                return "Thông tin mã/phân loại/hàm lượng tối đa 100 ký tự.";
            }
        }
        if (fields.getOrDefault("donViSuDung", "").length() > 50 || fields.getOrDefault("maATC", "").length() > 50) {
            return "Đơn vị sử dụng và mã ATC tối đa 50 ký tự.";
        }
        if (fields.getOrDefault("soDangKy", "").length() > 50 || fields.getOrDefault("tenHoatChat", "").length() > 255
                || fields.getOrDefault("quyCach", "").length() > 255 || fields.getOrDefault("hangSanXuat", "").length() > 255
                || fields.getOrDefault("bietDuoc", "").length() > 255) {
            return "Số đăng ký tối đa 50 ký tự; hoạt chất, biệt dược, quy cách, hãng sản xuất tối đa 255 ký tự.";
        }
        for (var giaTri : fields.values()) {
            if (giaTri.length() > 2000) return "Nội dung một trường không được vượt quá 2000 ký tự.";
        }
        try {
            for (String khoa2 : TIEN) {
                var giaTri = decimal(fields, khoa2);
                if (giaTri.signum() < 0 || giaTri.precision() - giaTri.scale() > 16 || giaTri.stripTrailingZeros().scale() > 2) {
                    throw new IllegalArgumentException("Giá tiền không hợp lệ: " + khoa2);
                }
            }
            for (String khoa2 : PHAN_TRAM) {
                var giaTri = decimal(fields, khoa2);
                if (giaTri.signum() < 0 || giaTri.compareTo(new BigDecimal("100")) > 0) {
                    throw new IllegalArgumentException("Tỷ lệ và VAT phải từ 0 đến 100%.");
                }
            }
            for (String khoa2 : CAC_CANH_BAO) {
                var giaTri = decimal(fields, khoa2);
                if (giaTri.signum() < 0 || giaTri.stripTrailingZeros().scale() > 0 || giaTri.compareTo(new BigDecimal(Integer.MAX_VALUE)) > 0) {
                    throw new IllegalArgumentException("Cảnh báo phải là số nguyên không âm.");
                }
            }
            if (!fields.getOrDefault("hanSuDung", "").isBlank()) {
                LocalDate.parse(fields.get("hanSuDung"), DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT));
            }
        } catch (DateTimeException ex) {
            return "Hạn sử dụng phải có dạng dd/MM/yyyy và là ngày hợp lệ.";
        } catch (IllegalArgumentException ex) {
            return creating
                    ? "Giá tiền, tỷ lệ hoặc mức cảnh báo không hợp lệ. Dùng số, dấu chấm cho phần thập phân; tỷ lệ từ 0 đến 100%."
                    : "Giá tiền, tỷ lệ hoặc mức cảnh báo không hợp lệ.";
        }
        return null;
    }

    private static void applyDrugFields(MatHang item, Map<String, String> fields, boolean resetMaxStock) {
        item.setMaItem(fields.get("maThuoc"));
        item.setTenItem(fields.get("tenThuoc"));
        item.setLoaiItem(LoaiMatHang.THUOC);
        item.setDonViCoBan(fields.get("donViTinh"));
        item.updateGiaMacDinh(new GiaMatHang(decimal(fields, "giaMua"), decimal(fields, "giaBan")));
        BigDecimal toiDaTonKho = resetMaxStock ? new BigDecimal("1000000") : item.getTonToiDa();
        item.updateNguongTonKho(new NguongTonKho(decimal(fields, "canhBaoTon"), toiDaTonKho));
        item.updateThongTinDuocLy(new ThongTinDuocLy(
                fields.getOrDefault("tenHoatChat", ""), fields.getOrDefault("hamLuong", ""),
                fields.getOrDefault("loaiDichVu", ""), fields.getOrDefault("quyCach", ""),
                fields.getOrDefault("soDangKy", ""), fields.getOrDefault("hangSanXuat", ""),
                fields.getOrDefault("nuocSanXuat", "")));
        item.setHoatDong(!Boolean.parseBoolean(fields.getOrDefault("khoa", "false")));
    }

    private static INhaThuocDanhSachRepository.Thuoc buildMetadata(MatHang item, Map<String, String> fields) {
        String baoHiem = fields.getOrDefault("nhomBHYT", "");
        Boolean coBaoHiem = "Trong danh mục BHYT".equals(baoHiem) ? Boolean.TRUE
                : "Ngoài danh mục BHYT".equals(baoHiem) ? Boolean.FALSE : null;
        return new INhaThuocDanhSachRepository.Thuoc(
                item.getId(), item.getVersion(), item.getMaItem(), fields.getOrDefault("maTuongDuong", ""),
                item.getTenItem(), item.getHoatChat(), item.getHamLuong(), fields.getOrDefault("nongDo", ""),
                fields.getOrDefault("theTich", ""), item.getDonViCoBan(), fields.getOrDefault("loaiDichVu", ""),
                coBaoHiem, fields.getOrDefault("maDanhMucYHCT", ""), "", "", null, BigDecimal.ZERO);
    }

    private static BigDecimal decimal(Map<String, String> fields, String key) {
        String giaTri = fields.getOrDefault(key, "");
        return giaTri.isBlank() ? BigDecimal.ZERO : new BigDecimal(giaTri);
    }
}

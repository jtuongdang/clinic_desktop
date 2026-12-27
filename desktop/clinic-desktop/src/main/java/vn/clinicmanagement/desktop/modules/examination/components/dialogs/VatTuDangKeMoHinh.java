package vn.clinicmanagement.desktop.modules.examination.components.dialogs;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.prescription.DonThuocMatHangDauVao;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocCommand;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.desktop.modules.examination.components.common.KhamBenhThanhPhanGiaoDien;
import vn.clinicmanagement.desktop.modules.examination.components.dialogs.ChiDinhVatTuYTeBieuMau.SupplyCatalogItem;
import vn.clinicmanagement.desktop.modules.examination.components.dialogs.ChiDinhVatTuYTeBieuMau.SupplyDraftItem;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Quản lý trạng thái phiếu vật tư đang kê nháp, tính chi phí và dựng `PrescribeThuocCommand`.
 */
final class VatTuDangKeMoHinh {

    record FinancialSnapshot(BigDecimal total, BigDecimal bhyt, BigDecimal patient) {}

    private final List<SupplyDraftItem> cacPhanTuBanNhap = new ArrayList<>();

    // Thêm hoặc merge
    void addOrMerge(SupplyCatalogItem item, BigDecimal qty) {
        if (item == null || qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) return;
        for (int i = 0; i < cacPhanTuBanNhap.size(); i++) {
            SupplyDraftItem existing = cacPhanTuBanNhap.get(i);
            if (existing.itemId() == item.itemId() && existing.code().equals(item.code())) {
                cacPhanTuBanNhap.set(i, new SupplyDraftItem(
                        existing.itemId(),
                        existing.code(),
                        existing.name(),
                        existing.unit(),
                        existing.warehouseId(),
                        existing.warehouseName(),
                        existing.quantity().add(qty),
                        existing.unitPrice()));
                return;
            }
        }
        cacPhanTuBanNhap.add(new SupplyDraftItem(
                item.itemId(),
                item.code(),
                item.name(),
                item.unit(),
                item.warehouseId(),
                item.warehouseName(),
                qty,
                item.price()));
    }

    // Xóa tại
    void removeAt(int index) {
        if (index >= 0 && index < cacPhanTuBanNhap.size()) {
            cacPhanTuBanNhap.remove(index);
        }
    }

    // Xóa trắng
    void clear() {
        cacPhanTuBanNhap.clear();
    }

    // Kiểm tra xem có phải trống
    boolean isEmpty() {
        return cacPhanTuBanNhap.isEmpty();
    }

    // Tính kích thước
    int size() {
        return cacPhanTuBanNhap.size();
    }

    // Xử lý snapshot
    List<SupplyDraftItem> snapshot() {
        return List.copyOf(cacPhanTuBanNhap);
    }

    // Dựng trạng thái tóm tắt nội dung chữ
    String buildStatusSummaryText() {
        if (cacPhanTuBanNhap.isEmpty()) {
            return "Chọn vật tư trong bảng và bấm OK (Ctrl+A) để thêm vào phiếu chỉ định.";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cacPhanTuBanNhap.size(); i++) {
            SupplyDraftItem d = cacPhanTuBanNhap.get(i);
            if (i > 0) sb.append(", ");
            sb.append(d.name()).append(" (")
                    .append(d.quantity().stripTrailingZeros().toPlainString())
                    .append(" ").append(d.unit()).append(")");
        }
        return sb.toString();
    }

    // Tính toán financials
    FinancialSnapshot calculateFinancials(AdminPatientItem patient) {
        BigDecimal tong = BigDecimal.ZERO;
        for (SupplyDraftItem d : cacPhanTuBanNhap) {
            tong = tong.add(d.unitPrice().multiply(d.quantity()));
        }
        boolean isBhyt = patient != null && patient.loaiYeuCauThanhVien != null
                && (patient.loaiYeuCauThanhVien.contains("BHYT") || patient.loaiYeuCauThanhVien.contains("hiểm"));
        int tyLe = isBhyt ? (patient.tyLeBhytThanhVien > 0 ? patient.tyLeBhytThanhVien : 80) : 0;
        BigDecimal soTienBhyt = isBhyt
                ? tong.multiply(BigDecimal.valueOf(tyLe)).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        return new FinancialSnapshot(tong, soTienBhyt, tong.subtract(soTienBhyt));
    }

    // Chuyển sang nháp bảng các dòng
    List<Object[]> toDraftTableRows() {
        List<Object[]> cacDong = new ArrayList<>(cacPhanTuBanNhap.size());
        int stt = 1;
        for (SupplyDraftItem d : cacPhanTuBanNhap) {
            BigDecimal thanhTien = d.unitPrice().multiply(d.quantity());
            cacDong.add(new Object[]{
                    stt++,
                    d.code(),
                    d.name(),
                    d.unit(),
                    d.warehouseName(),
                    d.quantity().stripTrailingZeros().toPlainString(),
                    KhamBenhThanhPhanGiaoDien.formatMoney(d.unitPrice()),
                    KhamBenhThanhPhanGiaoDien.formatMoney(thanhTien)
            });
        }
        return cacDong;
    }

    // Chuyển sang hàm gọi lại các dòng
    List<Object[]> toCallbackRows() {
        List<Object[]> cacDong = new ArrayList<>(cacPhanTuBanNhap.size());
        int stt = 1;
        for (SupplyDraftItem d : cacPhanTuBanNhap) {
            cacDong.add(new Object[]{
                    String.valueOf(stt++),
                    d.code(),
                    d.name(),
                    d.unit(),
                    d.quantity().stripTrailingZeros().toPlainString()
            });
        }
        return cacDong;
    }

    // Dựng prescribe lệnh xử lý
    PrescribeThuocCommand buildPrescribeCommand(int visitId, int doctorId, int facilityId, PhanQuyenNguCanh auth) {
        List<DonThuocMatHangDauVao> cacPhanTu = new ArrayList<>(cacPhanTuBanNhap.size());
        int maKho = 4;
        for (SupplyDraftItem d : cacPhanTuBanNhap) {
            if (d.warehouseId() > 0) {
                maKho = d.warehouseId();
            }
            cacPhanTu.add(new DonThuocMatHangDauVao(
                    d.itemId(),
                    d.quantity(),
                    d.unitPrice(),
                    "Số lượng " + d.quantity().stripTrailingZeros().toPlainString() + " " + d.unit(),
                    "Vật tư y tế",
                    "",
                    1,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    "Xuất từ " + d.warehouseName()));
        }
        return new PrescribeThuocCommand(
                visitId,
                doctorId > 0 ? doctorId : (auth != null ? auth.idNhanVien() : 1),
                facilityId > 0 ? facilityId : (auth != null ? auth.idCoSo() : 1),
                maKho,
                "[VAT_TU] Chỉ định vật tư y tế từ bàn khám",
                "Sử dụng theo chỉ định của bác sĩ",
                true,
                cacPhanTu,
                auth);
    }
}

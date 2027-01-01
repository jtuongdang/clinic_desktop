package vn.clinicmanagement.desktop.modules.examination.components.tabs;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.PrescriptionItem;

import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.PrescriptionData;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.prescription.DonThuocMatHangDauVao;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocCommand;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhManHinh.AdminPatientItem;
import vn.clinicmanagement.desktop.modules.examination.components.common.KhamBenhThanhPhanGiaoDien;
import vn.clinicmanagement.desktop.modules.print.khambenh.donthuoc.DonThuocXemTruocKhung;
import vn.clinicmanagement.desktop.modules.examination.components.tabs.ChiDinhThuocBieuMau.PrescribedDraftItem;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Quản lý danh sách thuốc đang kê nháp, dựng `PrescribeThuocCommand` và dữ liệu in nháp.
 */
final class DonThuocDangKeMoHinh {

    private final List<PrescribedDraftItem> cacPhanTuThanhVien = new ArrayList<>();

    // Thêm hoặc thay thế
    void addOrReplace(PrescribedDraftItem draft) {
        if (draft == null) return;
        cacPhanTuThanhVien.add(draft);
    }

    // Xóa tại
    void removeAt(int index) {
        if (index >= 0 && index < cacPhanTuThanhVien.size()) {
            cacPhanTuThanhVien.remove(index);
        }
    }

    // Xóa trắng
    void clear() {
        cacPhanTuThanhVien.clear();
    }

    // Kiểm tra xem có phải trống
    boolean isEmpty() {
        return cacPhanTuThanhVien.isEmpty();
    }

    // Tính kích thước
    int size() {
        return cacPhanTuThanhVien.size();
    }

    // Dựng trạng thái tóm tắt nội dung chữ
    String buildStatusSummaryText() {
        if (cacPhanTuThanhVien.isEmpty()) {
            return "";
        }
        PrescribedDraftItem cuoi = cacPhanTuThanhVien.get(cacPhanTuThanhVien.size() - 1);
        return " " + cuoi.tenThanhVien + " (" + cuoi.soLuongThanhVien2.stripTrailingZeros().toPlainString()
                + " " + cuoi.donViThanhVien + ") | Đã kê: " + cacPhanTuThanhVien.size() + " thuốc";
    }

    // Tính toán tổng
    BigDecimal calculateTotal() {
        BigDecimal tong = BigDecimal.ZERO;
        for (PrescribedDraftItem d : cacPhanTuThanhVien) {
            tong = tong.add(d.donGiaThanhVien.multiply(d.soLuongThanhVien2));
        }
        return tong;
    }

    // Chuyển sang bảng các dòng
    List<Object[]> toTableRows() {
        List<Object[]> cacDong = new ArrayList<>(cacPhanTuThanhVien.size());
        int stt = 1;
        for (PrescribedDraftItem d : cacPhanTuThanhVien) {
            BigDecimal thanhTien = d.donGiaThanhVien.multiply(d.soLuongThanhVien2);
            cacDong.add(new Object[]{
                    String.valueOf(stt++),
                    d.maThanhVien,
                    d.tenThanhVien,
                    d.donViThanhVien,
                    d.soLuongThanhVien2.stripTrailingZeros().toPlainString(),
                    KhamBenhThanhPhanGiaoDien.formatMoney(d.donGiaThanhVien),
                    KhamBenhThanhPhanGiaoDien.formatMoney(thanhTien),
                    d.tuyenThanhVien,
                    d.hdsd
            });
        }
        return cacDong;
    }

    // Dựng prescribe lệnh xử lý
    PrescribeThuocCommand buildPrescribeCommand(
            int visitId,
            int doctorId,
            int facilityId,
            String doctorAdvice,
            PhanQuyenNguCanh auth) {
        List<DonThuocMatHangDauVao> cacPhanTuLenh = new ArrayList<>(cacPhanTuThanhVien.size());
        for (PrescribedDraftItem banNhap : cacPhanTuThanhVien) {
            cacPhanTuLenh.add(new DonThuocMatHangDauVao(
                    banNhap.maMatHangThanhVien,
                    banNhap.soLuongThanhVien2,
                    banNhap.donGiaThanhVien,
                    banNhap.tongHopLieuLuong,
                    banNhap.tuyenThanhVien,
                    banNhap.tanSuatThanhVien,
                    banNhap.soNgayThanhVien,
                    banNhap.buoiSangThanhVien,
                    banNhap.buoiTruaThanhVien,
                    banNhap.buoiChieuThanhVien,
                    banNhap.demThanhVien,
                    banNhap.hdsd));
        }
        String loiDan = doctorAdvice != null && !doctorAdvice.isBlank()
                ? doctorAdvice.trim()
                : "Uống thuốc theo đơn và tái khám khi hết thuốc";
        return new PrescribeThuocCommand(
                visitId,
                doctorId > 0 ? doctorId : (auth != null ? auth.idNhanVien() : 1),
                facilityId > 0 ? facilityId : (auth != null ? auth.idCoSo() : 1),
                null,
                "Kê đơn từ bàn khám",
                loiDan,
                false,
                cacPhanTuLenh,
                auth);
    }

    // Dựng in dữ liệu
    PrescriptionData buildPrintData(
            AdminPatientItem patient,
            String diagnosis,
            String doctorName) {
        List<PrescriptionItem> cacPhanTuIn = new ArrayList<>(cacPhanTuThanhVien.size());
        for (PrescribedDraftItem d : cacPhanTuThanhVien) {
            cacPhanTuIn.add(new PrescriptionItem(
                    d.tenThanhVien,
                    d.soLuongThanhVien2.stripTrailingZeros().toPlainString(),
                    d.donViThanhVien,
                    d.hdsd));
        }
        return new PrescriptionData(
                patient != null ? KhamBenhThanhPhanGiaoDien.safeText(patient.tenThanhVien, "") : "",
                patient != null ? KhamBenhThanhPhanGiaoDien.safeText(patient.maThanhVien, "") : "",
                patient != null ? KhamBenhThanhPhanGiaoDien.safeText(patient.namSinhThanhVien, "") : "",
                patient != null ? KhamBenhThanhPhanGiaoDien.safeText(patient.gioiTinhThanhVien, "") : "",
                patient != null ? KhamBenhThanhPhanGiaoDien.safeText(patient.loaiYeuCauThanhVien, "Viện phí") : "Viện phí",
                diagnosis == null ? "" : diagnosis,
                cacPhanTuIn,
                doctorName);
    }
}

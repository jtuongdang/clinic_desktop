package vn.clinicmanagement.application.billing.dto;

import vn.clinicmanagement.domain.billing.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Anh xa du lieu hoa don, dung chung cho tai le va tai danh sach. */
public final class AnhXaHoaDonDTO {
    private AnhXaHoaDonDTO() {}

    public static HoaDonDTO chuyen(HoaDon hoaDon, List<PhieuThu> cacPhieuThu,
                                  List<PhieuHoanTra> cacPhieuHoanTra) {
        int maHoaDon = hoaDon.getId() != null ? hoaDon.getId() : 0;
        // 3. Tra cứu danh sách phiếu thu
        List<BienNhanDTO> phieuThuCacDto = new ArrayList<>();
        if (cacPhieuThu != null) {
            for (PhieuThu pt : cacPhieuThu) {
                phieuThuCacDto.add(new BienNhanDTO(
                        pt.getId() != null ? pt.getId() : 0,
                        pt.getMaHoaDon(),
                        pt.getSoTien(),
                        pt.getNgayThu(),
                        pt.getPhuongThuc(),
                        pt.getNguoiThu(),
                        pt.getGhiChu()
                ));
            }
        }

        // 4. Tra cứu danh sách phiếu hoàn trả
        List<BienNhanHoanTraDTO> hoanTraCacDto = new ArrayList<>();
        if (cacPhieuHoanTra != null) {
            for (PhieuHoanTra pht : cacPhieuHoanTra) {
                hoanTraCacDto.add(new BienNhanHoanTraDTO(
                        pht.getId() != null ? pht.getId() : 0,
                        pht.getMaHoaDon(),
                        pht.getSoTien(),
                        pht.getNgayHoan(),
                        pht.getPhuongThuc(),
                        pht.getNguoiHoan(),
                        pht.getLyDo()
                ));
            }
        }

        // 5. Chi tiết các dòng hóa đơn
        List<HoaDonDongDTO> dongChiTietCacDto = new ArrayList<>();
        if (hoaDon.getChiTietHoaDons() != null) {
            for (ChiTietHoaDon ct : hoaDon.getChiTietHoaDons()) {
                BigDecimal tong = ct.getThanhTien();
                dongChiTietCacDto.add(new HoaDonDongDTO(
                        ct.getId() != null ? ct.getId() : 0,
                        ct.getLoaiDoiTuong(),
                        ct.getMaDoiTuong(),
                        ct.getMoTa(),
                        ct.getSoLuong(),
                        ct.getDonGia(),
                        tong,
                        ct.getDoiTuongThanhToan(),
                        ct.getGiaBHYT(),
                        ct.getTyLeHuong(),
                        ct.getSoTienBHYT(),
                        ct.getSoTienMienGiam(),
                        ct.getSoTienBenhNhan()
                ));
            }
        }

        BigDecimal remaining = hoaDon.getRemainingAmount();
        BigDecimal dangChoHoanTra = hoaDon.getPendingRefundAmount();

        return new HoaDonDTO(
                maHoaDon,
                hoaDon.getSoHoaDon(),
                hoaDon.getMaLuotKham(),
                hoaDon.getMaBenhNhan(),
                hoaDon.getMaCoSo(),
                hoaDon.getNgayLap(),
                hoaDon.getTongTien(),
                hoaDon.getSoTienBaoHiemChiTra(),
                hoaDon.getSoTienTamUng(),
                hoaDon.getSoTienGiamGia(),
                hoaDon.getChietKhauPhanTram(),
                hoaDon.getLyDoGiamGia(),
                hoaDon.getSoTienBenhNhanChiTra(),
                hoaDon.getDaThanhToan(),
                remaining,
                hoaDon.getTrangThai(),
                hoaDon.getGhiChu(),
                dongChiTietCacDto,
                phieuThuCacDto,
                hoaDon.getTotalServiceDiscountAmount(),
                hoaDon.getSoTienHoanTra() != null ? hoaDon.getSoTienHoanTra() : BigDecimal.ZERO,
                dangChoHoanTra,
                hoanTraCacDto
        );

    }
}

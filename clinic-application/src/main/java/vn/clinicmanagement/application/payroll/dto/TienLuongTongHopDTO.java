package vn.clinicmanagement.application.payroll.dto;

import java.math.BigDecimal;
import java.util.List;

public record TienLuongTongHopDTO(
        int idKyLuong,
        String tenKyLuong,
        int thang,
        int nam,
        boolean daKhoa,
        List<TienLuongDongDTO> cacDongLuong,
        BigDecimal tongLuongThucLanh) {
    public TienLuongTongHopDTO {
        cacDongLuong = List.copyOf(cacDongLuong);
    }
}

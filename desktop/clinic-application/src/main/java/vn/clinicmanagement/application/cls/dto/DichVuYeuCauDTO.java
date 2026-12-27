package vn.clinicmanagement.application.cls.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record DichVuYeuCauDTO(
        int idChiDinh,
        int idLuotKham,
        int idDichVu,
        String maDichVu,
        String tenDichVu,
        String loaiDichVu,
        int idBacSi,
        BigDecimal soLuong,
        BigDecimal donGia,
        String trangThai,
        String tomTatKetQua,
        String ketLuan,
        String duongDanTepHinhAnhDinhKem,
        Integer idPhong,
        Integer idKyThuatVien,
        LocalDateTime thoiDiemChiDinh,
        LocalDateTime thoiDiemThucHien,
        LocalDateTime thoiDiemTra,
        List<XetNghiemKetQuaDTO> ketQuaXetNghiem
) {}

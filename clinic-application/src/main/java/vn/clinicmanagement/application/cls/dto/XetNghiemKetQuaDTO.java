package vn.clinicmanagement.application.cls.dto;

public record XetNghiemKetQuaDTO(
        int id,
        int idChiDinh,
        String tenChiSo,
        String giaTri,
        String donVi,
        String khoangThamChieu,
        String danhGia
) {}

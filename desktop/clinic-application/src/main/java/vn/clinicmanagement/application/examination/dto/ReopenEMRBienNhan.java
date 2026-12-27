package vn.clinicmanagement.application.examination.dto;

import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;

import java.time.LocalDateTime;

public record ReopenEMRBienNhan(
        int idLuotKham,
        boolean hoSoDienTuDaKhoa,
        TrangThaiLuotKham trangThai,
        int idNguoiDuyet,
        LocalDateTime thoiDiemMoLai
) {}

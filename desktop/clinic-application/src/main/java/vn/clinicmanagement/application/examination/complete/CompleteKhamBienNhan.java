package vn.clinicmanagement.application.examination.complete;

import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;

import java.time.LocalDateTime;

public record CompleteKhamBienNhan(int idLuotKham, TrangThaiLuotKham trangThai, LocalDateTime thoiDiemHoanThanh) {
}

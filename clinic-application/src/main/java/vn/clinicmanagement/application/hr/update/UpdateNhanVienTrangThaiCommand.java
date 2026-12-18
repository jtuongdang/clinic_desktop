package vn.clinicmanagement.application.hr.update;

import vn.clinicmanagement.application.common.Command;

public record UpdateNhanVienTrangThaiCommand(int idTacNhan, int idNhanVien, boolean dangHoatDong)
        implements Command<UpdateNhanVienTrangThaiBienNhan> {}

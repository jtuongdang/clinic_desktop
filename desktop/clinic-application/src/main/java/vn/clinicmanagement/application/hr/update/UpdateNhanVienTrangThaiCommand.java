package vn.clinicmanagement.application.hr.update;

import vn.clinicmanagement.application.common.interfaces.ICommand;

public record UpdateNhanVienTrangThaiCommand(int idTacNhan, int idNhanVien, boolean dangHoatDong)
        implements ICommand<UpdateNhanVienTrangThaiBienNhan> {}

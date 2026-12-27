package vn.clinicmanagement.domain.appointment;

public interface IGuiThongBaoLichHen {
    void guiThongBaoXacNhanLichHen(LichHen lichHen);
    void guiThongBaoNhacLichHen(LichHen lichHen);
    void guiThongBaoHuyLichHen(LichHen lichHen, String lyDoHuy);
}

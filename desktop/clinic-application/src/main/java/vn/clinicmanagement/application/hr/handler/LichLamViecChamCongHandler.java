package vn.clinicmanagement.application.hr.handler;

import java.time.LocalDate;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.AttendanceRow;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.RoomOption;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.ScheduleRow;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.ShiftDetail;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.ShiftOption;
import vn.clinicmanagement.application.hr.interfaces.INhanSuLichChamCongRepository.ShiftTypeOption;

// Dieu phoi lich lam viec cham cong voi nguon du lieu hien tai
public final class LichLamViecChamCongHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private void read() {
        if (duLieu instanceof vn.clinicmanagement.application.hr.interfaces.INhanSuCaNhanRepository
                && phamViDuLieu(nguCanhHienTai(), "NHAN_SU", HanhDongQuyen.XEM_DU_LIEU_CA_NHAN).isPresent()) return;
        yeuCauQuyen("NHAN_SU", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM);
    }
    private void write(int actor, HanhDongQuyen hanhDong) {
        var auth = nguCanhHienTai();
        if (auth == null || auth.idNhanVien() != actor || phamViDuLieu(auth, "NHAN_SU", hanhDong).isEmpty()) {
            throw new SecurityException("Không có quyền quản lý lịch trực hoặc chấm công.");
        }
    }

    private final INhanSuLichChamCongRepository duLieu;

    public LichLamViecChamCongHandler(INhanSuLichChamCongRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    public void adjustBanGhiChamCong(int maBanGhiChamCong,
             LocalDateTime gioVaoCa,
             LocalDateTime gioRaCa,
             String trangThai,
             int maNguoiThucHien) {
        write(maNguoiThucHien, HanhDongQuyen.QUAN_LY_CHAM_CONG);
        if (!duLieu.isLichTrongCoSo(maBanGhiChamCong, nguCanhHienTai().idCoSo(), true))
            throw new SecurityException("Lịch ngoài phạm vi cơ sở.");
        duLieu.adjustBanGhiChamCong(maBanGhiChamCong, gioVaoCa, gioRaCa, trangThai, maNguoiThucHien);
    }

    /** Dùng cùng quyền xếp lịch để báo cho người xếp biết ngày nào bị bỏ qua. */
    public java.util.List<LocalDate> getNgayNghiPhep(int maNhanVien, int maCoSo, LocalDate tuNgay, LocalDate denNgay, int maNguoiThucHien) {
        write(maNguoiThucHien, HanhDongQuyen.QUAN_LY_LICH_TRUC);
        if (maCoSo != nguCanhHienTai().idCoSo() || !duLieu.isNhanVienTrongCoSo(maNhanVien, maCoSo))
            throw new SecurityException("Nhân viên ngoài phạm vi cơ sở.");
        return tuNgay == null || denNgay == null || denNgay.isBefore(tuNgay) ? java.util.List.of() : duLieu.getNgayNghiPhep(maNhanVien, tuNgay, denNgay);
    }

    public int createLichLamViecHangLoat(int maNhanVien,
             int maCaTruc,
             int maCoSo,
             Integer maKhoa,
             Integer maPhong,
             LocalDate tuNgay,
             LocalDate denNgay,
             boolean boQuaChuNhat,
             String ghiChu,
             int maNguoiThucHien) {
        write(maNguoiThucHien, HanhDongQuyen.QUAN_LY_LICH_TRUC);
        if (maCoSo != nguCanhHienTai().idCoSo() || !duLieu.isNhanVienTrongCoSo(maNhanVien, maCoSo))
            throw new SecurityException("Nhân viên ngoài phạm vi cơ sở.");
        return duLieu.createLichLamViecHangLoat(maNhanVien,
                 maCaTruc,
                 maCoSo,
                 maKhoa,
                 maPhong,
                 tuNgay,
                 denNgay,
                 boQuaChuNhat,
                 ghiChu,
                 maNguoiThucHien);
    }

    public void deleteLichLamViec(int maLichLamViec, int maNguoiThucHien) {
        write(maNguoiThucHien, HanhDongQuyen.QUAN_LY_LICH_TRUC);
        if (!duLieu.isLichTrongCoSo(maLichLamViec, nguCanhHienTai().idCoSo(), false))
            throw new SecurityException("Lịch ngoài phạm vi cơ sở.");
        duLieu.deleteLichLamViec(maLichLamViec, maNguoiThucHien);
    }

    public List<AttendanceRow> getBangChamCongTheoThang(int maCoSo, int thang, int nam) {
        read();
        if (maCoSo != nguCanhHienTai().idCoSo()) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
        return duLieu.getBangChamCongTheoThang(maCoSo, thang, nam);
    }

    public List<ShiftOption> getDanhSachCaTruc() {
        read();
        return duLieu.getDanhSachCaTruc();
    }

    public List<ScheduleRow> getDanhSachLichLamViec(int maCoSo, int thang, int nam) {
        read();
        if (maCoSo != nguCanhHienTai().idCoSo()) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
        return duLieu.getDanhSachLichLamViec(maCoSo, thang, nam);
    }

    public List<ShiftTypeOption> getDanhSachLoaiCaTruc() {
        read();
        return duLieu.getDanhSachLoaiCaTruc();
    }

    public List<RoomOption> getDanhSachPhongKham(int maCoSo) {
        read();
        if (maCoSo != nguCanhHienTai().idCoSo()) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
        return duLieu.getDanhSachPhongKham(maCoSo);
    }

    public List<ShiftDetail> getToanBoCaTruc() {
        read();
        return duLieu.getToanBoCaTruc();
    }

    private void kiemTraQuyenChamCong(int maNhanVien, int maCoSo, int maNguoiThucHien) {
        var auth = nguCanhHienTai();
        if (!phienHopLe(auth) || auth.idNhanVien() != maNguoiThucHien || auth.idCoSo() != maCoSo
                || (maNhanVien != auth.idNhanVien()
                        && (phamViDuLieu(auth, "NHAN_SU", HanhDongQuyen.QUAN_LY_CHAM_CONG).isEmpty()
                        || !duLieu.isNhanVienTrongCoSo(maNhanVien, maCoSo))))
            throw new SecurityException("Không có quyền chấm công.");
    }

    public List<INhanSuLichChamCongRepository.CaChamCong> getCaCoTheChamCong(
            int maNhanVien, int maCoSo, boolean gioRaCa, int maNguoiThucHien) {
        kiemTraQuyenChamCong(maNhanVien, maCoSo, maNguoiThucHien);
        return duLieu.getCaCoTheChamCong(maNhanVien, maCoSo, gioRaCa);
    }

    public void recordVaoCaHoacRaCa(int maNhanVien, int maCoSo, boolean gioRaCa, int maNguoiThucHien) {
        recordVaoCaHoacRaCa(maNhanVien, maCoSo, gioRaCa, maNguoiThucHien, null);
    }

    public void recordVaoCaHoacRaCa(int maNhanVien, int maCoSo, boolean gioRaCa, int maNguoiThucHien, Integer maLich) {
        kiemTraQuyenChamCong(maNhanVien, maCoSo, maNguoiThucHien);
        duLieu.recordVaoCaHoacRaCa(maNhanVien, maCoSo, gioRaCa, maNguoiThucHien, maLich);
    }

    public void saveCaTruc(ShiftDetail caTruc, int maNguoiThucHien) {
        write(maNguoiThucHien, HanhDongQuyen.QUAN_LY_LICH_TRUC);
        duLieu.saveCaTruc(caTruc, maNguoiThucHien);
    }
}

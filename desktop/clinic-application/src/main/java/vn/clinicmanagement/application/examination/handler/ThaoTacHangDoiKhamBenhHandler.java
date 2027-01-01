package vn.clinicmanagement.application.examination.handler;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.examination.interfaces.IKhamBenhThaoTacHangDoiRepository;
import vn.clinicmanagement.application.examination.interfaces.IKhamBenhThaoTacHangDoiRepository.*;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

// Các thao tác hàng đợi luôn kiểm tra quyền và phạm vi của lượt khám.
public final class ThaoTacHangDoiKhamBenhHandler extends BoXuLyCoPhanQuyen {
    private final IKhamBenhThaoTacHangDoiRepository duLieu;

    public ThaoTacHangDoiKhamBenhHandler(IKhamBenhThaoTacHangDoiRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu);
    }

    private PhanQuyenNguCanh luot(int id, String module, HanhDongQuyen action, Integer actor, Integer facility) {
        var scope = nguCanhHienTai();
        var phamVi = phamViDuLieu(scope, module, action)
                .orElseThrow(() -> new SecurityException("Không có quyền thao tác lượt khám."));
        if ((actor != null && actor != scope.idNhanVien()) || (facility != null && facility != scope.idCoSo())
                || !(phamVi == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG
                    ? duLieu.isLuotKhamCuaBacSi(id, scope.idCoSo(), scope.idNhanVien())
                    : duLieu.isLuotKhamTrongPhamVi(id, scope.idCoSo(), phamVi == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO ? 0 : scope.idKhoa())))
            throw new SecurityException("Lượt khám nằm ngoài phạm vi được phép.");
        return scope;
    }

    private PhanQuyenNguCanh benhNhan(int id, HanhDongQuyen action, Integer actor, Integer facility) {
        var scope = nguCanhHienTai();
        var phamVi = phamViDuLieu(scope, "BENH_AN_DIEN_TU", action)
                .orElseThrow(() -> new SecurityException("Không có quyền thao tác bệnh nhân."));
        if ((actor != null && actor != scope.idNhanVien()) || (facility != null && facility != scope.idCoSo())
                || !(phamVi == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG
                    ? duLieu.isBenhNhanCuaBacSi(id, scope.idCoSo(), scope.idNhanVien())
                    : duLieu.isBenhNhanTrongPhamVi(id, scope.idCoSo(), phamVi == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO ? 0 : scope.idKhoa())))
            throw new SecurityException("Bệnh nhân nằm ngoài phạm vi được phép.");
        return scope;
    }

    /** Bác sĩ có quyền sửa theo phân công; kiểm tra quyền thông thường từ chối phạm vi này nên phải hỏi kèm phạm vi. */
    private PhanQuyenNguCanh yeuCauSua() {
        var scope = nguCanhHienTai();
        if (phamViDuLieu(scope, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA).isEmpty()) {
            throw new SecurityException("Tài khoản không có quyền thực hiện thao tác.");
        }
        return scope;
    }

    /** Hồ sơ bệnh án chỉ mở cho vai trò được xem; bác sĩ đọc được cả lượt khám trước của đồng nghiệp. */
    public void yeuCauXemBenhAn() {
        if (phamViDuLieu(nguCanhHienTai(), "BENH_AN_DIEN_TU", HanhDongQuyen.XEM).isEmpty()) {
            throw new SecurityException("Tài khoản không có quyền xem bệnh án.");
        }
    }

    /** Chặn người không có quyền sửa bệnh án của đúng lượt khám này. */
    public void yeuCauSuaBenhAn(int id) {
        luot(id, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA, null, null);
    }

    /**
     * Bác sĩ chỉ có quyền trên lượt được phân công. Lượt tiếp đón chưa chọn bác sĩ thì bác sĩ cùng khoa được nhận;
     * với quyền rộng hơn hàm này không làm gì.
     */
    public void nhanLuotChuaPhanCong(int id) {
        var scope = yeuCauSua();
        if (phamViDuLieu(scope, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA)
                .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG::equals).isPresent()) {
            duLieu.nhanLuotChuaPhanCong(id, scope.idCoSo(), scope.idKhoa(), scope.idNhanVien());
        }
    }

    public CarryOverResult moveLuotKhamVeHomNay(int id, int facility, int actor) {
        luot(id, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA, actor, facility);
        return duLieu.chuyenLuotKhamVeHomNay(id, facility, actor);
    }

    public void bookLichTaiKham(int id, int patient, int doctor, int facility, LocalDateTime date, String reason) {
        var scope = nguCanhHienTai();
        if (scope == null || scope.idCoSo() != facility || scope.idNhanVien() != doctor
                || phamViDuLieu(scope, "LICH_HEN", HanhDongQuyen.TAO).isEmpty()) {
            throw new SecurityException("Không có quyền đặt lịch tái khám.");
        }
        if (!duLieu.isBenhNhanCuaLuotKham(patient, id, scope.idCoSo(), khoaTheoPhamVi(scope, "LICH_HEN", HanhDongQuyen.TAO)))
            throw new SecurityException("Bệnh nhân không thuộc lượt khám.");
        duLieu.datLichTaiKham(id, patient, doctor, facility, date, reason);
    }

    public void changeDoiTuongLuotKham(int id, String type, int actor) {
        luot(id, "VIEN_PHI", HanhDongQuyen.DOI_DOI_TUONG_CHI_TRA, actor, null);
        duLieu.doiDoiTuongLuotKham(id, type, actor);
    }

    public String getGhiChuLuotKham(int id) {
        luot(id, "BENH_AN_DIEN_TU", HanhDongQuyen.XEM, null, null);
        return duLieu.getGhiChuLuotKham(id);
    }

    public List<ReexamHistoryRow> getLichSuTaiKham(int patient, int facility) {
        var scope = benhNhan(patient, HanhDongQuyen.XEM, null, facility);
        var phanCong = phamViDuLieu(scope, "BENH_AN_DIEN_TU", HanhDongQuyen.XEM)
                .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG::equals).isPresent();
        return duLieu.getLichSuTaiKhamTrongPhamVi(patient, facility, khoaTheoPhamVi(scope, "BENH_AN_DIEN_TU", HanhDongQuyen.XEM)).stream()
                .filter(row -> !phanCong || duLieu.isLuotKhamCuaBacSi(row.idLuotKham(), facility, scope.idNhanVien())).toList();
    }

    public GuardianInfo getThongTinNguoiGiamHo(int patient) {
        benhNhan(patient, HanhDongQuyen.XEM, null, null);
        return duLieu.getThongTinNguoiGiamHo(patient);
    }

    public PatientCardData getThongTinTheBenhNhan(int id, int facility) {
        luot(id, "BENH_AN_DIEN_TU", HanhDongQuyen.XEM, null, facility);
        return duLieu.getThongTinTheBenhNhan(id, facility);
    }

    public void callBenhNhanVaoPhong(int id, int facility, int actor) {
        luot(id, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA, actor, facility);
        duLieu.goiBenhNhanVaoPhong(id, nguCanhHienTai());
    }

    public List<BacSiHangDoi> getBacSiGoiKham(int room) {
        var auth = yeuCauSua();
        if (room <= 0) throw new IllegalArgumentException("Chọn một phòng khám để gọi lượt tiếp theo.");
        int department = phamViDuLieu(auth,"BENH_AN_DIEN_TU",HanhDongQuyen.SUA)
                .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO::equals).isPresent() ? 0 : auth.idKhoa();
        return duLieu.getBacSiGoiKham(auth.idCoSo(), department, room).stream()
                .filter(d -> !"DOCTOR".equalsIgnoreCase(auth.maVaiTro()) || d.id() == auth.idNhanVien()).toList();
    }

    public java.util.Optional<LuotDuocGoi> callLuotTiepTheo(int room, int doctor) {
        var auth = yeuCauSua();
        var scope = phamViDuLieu(auth, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA).orElseThrow();
        boolean assignedOnly = scope == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.PHAN_CONG;
        if (room <= 0 || doctor <= 0) throw new IllegalArgumentException("Chọn phòng khám và bác sĩ hợp lệ.");
        if ((assignedOnly || "DOCTOR".equalsIgnoreCase(auth.maVaiTro())) && doctor != auth.idNhanVien())
            throw new SecurityException("Chỉ được gọi bệnh nhân cho bác sĩ trong phiên hiện tại.");
        if (getBacSiGoiKham(room).stream().noneMatch(d -> d.id() == doctor))
            throw new SecurityException("Bác sĩ hoặc phòng khám nằm ngoài phạm vi được phép.");
        int department = scope == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO ? 0 : auth.idKhoa();
        return duLieu.goiLuotTiepTheo(auth, room, doctor, assignedOnly, department);
    }

    public EmrSyncSummary syncTomTatBenhAn(int id, int facility, int actor) {
        luot(id, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA, actor, facility);
        return duLieu.syncTomTatBenhAn(id, facility, actor);
    }

    public void updateGhiChuLuotKham(int id, String note, int actor) {
        luot(id, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA, actor, null);
        duLieu.updateGhiChuLuotKham(id, note, actor);
    }

    public void updateThongTinNguoiGiamHo(int patient, GuardianInfo info, int actor) {
        benhNhan(patient, HanhDongQuyen.SUA, actor, null);
        duLieu.updateThongTinNguoiGiamHo(patient, info, actor);
    }

    public List<InpatientAdmissionRow> getDanhSachLuotNhapVien(int facility) {
        var scope = yeuCauQuyen("BENH_AN_DIEN_TU", HanhDongQuyen.XEM);
        if (facility != scope.idCoSo()) {
            throw new SecurityException("Cơ sở nằm ngoài phạm vi được phép.");
        }
        var phamVi = phamViDuLieu(scope, "BENH_AN_DIEN_TU", HanhDongQuyen.XEM)
                .orElseThrow(() -> new SecurityException("Không có quyền xem danh sách phân giường."));
        var rows = duLieu.getDanhSachLuotNhapVien(facility);
        if (phamVi == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO) {
            return rows;
        }
        return rows.stream()
                .filter(r -> duLieu.isLuotKhamTrongPhamVi(r.idLuotKham(), scope.idCoSo(), scope.idKhoa()))
                .toList();
    }

    public void setGiuongNoiTru(int visitId, int facility, String wardName, String bedCode, String note, int actor) {
        luot(visitId, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA, actor, facility);
        duLieu.setGiuongNoiTru(visitId, facility, wardName, bedCode, note, actor);
    }

    public void releaseGiuongNoiTru(int visitId, int facility, int actor) {
        luot(visitId, "BENH_AN_DIEN_TU", HanhDongQuyen.SUA, actor, facility);
        duLieu.releaseGiuongNoiTru(visitId, facility, actor);
    }
}

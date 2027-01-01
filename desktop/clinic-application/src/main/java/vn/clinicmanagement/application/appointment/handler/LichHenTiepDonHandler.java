package vn.clinicmanagement.application.appointment.handler;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.DatHen;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.LichHen;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.TiepDon;
import vn.clinicmanagement.application.appointment.interfaces.ILichHenTiepDonRepository;
import vn.clinicmanagement.application.appointment.interfaces.ILichHenTiepDonRepository.BacSi;
import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;

public final class LichHenTiepDonHandler extends BoXuLyCoPhanQuyen {
    private static final String PHAN_HE = "LICH_HEN";
    private final ILichHenTiepDonRepository duLieu;

    public LichHenTiepDonHandler(ILichHenTiepDonRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu);
    }

    private PhamViDuLieu kiemTra(PhanQuyenNguCanh phien, HanhDongQuyen action, int coSo, Integer actor) {
        if (phien == null || phien.idCoSo() != coSo || (actor != null && phien.idNhanVien() != actor)) {
            throw new SecurityException("Cơ sở hoặc người thực hiện không khớp phiên.");
        }
        return phamViDuLieu(phien, PHAN_HE, action)
                .orElseThrow(() -> new SecurityException("Tài khoản không có quyền thực hiện thao tác lịch hẹn."));
    }

    private boolean toanCoSo(PhanQuyenNguCanh phien, HanhDongQuyen action, int coSo, int actor) {
        return switch (kiemTra(phien, action, coSo, actor)) {
            case CO_SO -> true;
            case KHOA_PHONG -> false;
            default -> throw new SecurityException("Phạm vi quyền không áp dụng cho thao tác này.");
        };
    }

    public TiepDon recordDenKham(int id, int benhNhan, int bacSi, int coSo, int khoa, int phong,
                                int dichVu, String lyDo, int actor, LocalDate ngay) throws SQLException {
        var phien = nguCanhHienTai();
        boolean toanCoSo = toanCoSo(phien, HanhDongQuyen.GHI_NHAN_DEN_KHAM, coSo, actor);
        if (!toanCoSo && (khoa != phien.idKhoa() || !duLieu.isTrongPhamVi(id, coSo, khoa))) {
            throw new SecurityException("Lịch hẹn ngoài phạm vi khoa.");
        }
        if (phamViDuLieu(phien, "TIEP_DON", HanhDongQuyen.TAO).isEmpty()) {
            throw new SecurityException("Tài khoản không có quyền tạo lượt tiếp đón.");
        }
        return duLieu.recordDenKham(id, benhNhan, bacSi, coSo, khoa, phong, dichVu, lyDo, actor, ngay, toanCoSo);
    }

    /** Cùng quyền với ghi nhận đến khám vì là hai kết quả của một việc. {@code id} null là mọi lịch từ hôm qua trở về trước. */
    public int recordKhongDen(Integer id, int coSo, int actor) throws SQLException {
        var phien = nguCanhHienTai();
        boolean toanCoSo = toanCoSo(phien, HanhDongQuyen.GHI_NHAN_DEN_KHAM, coSo, actor);
        int soLich = duLieu.danhDauKhongDen(id, coSo, toanCoSo ? null : phien.idKhoa(), actor);
        if (id != null && soLich == 0) throw new IllegalStateException("Lịch hẹn chưa tới giờ hoặc không còn chờ khám.");
        return soLich;
    }
    public void cancelLichHen(int id, int coSo, int actor, String lyDo) throws SQLException {
        var phien = nguCanhHienTai();
        if (toanCoSo(phien, HanhDongQuyen.HUY, coSo, actor)) duLieu.cancelLichHen(id, coSo, actor, lyDo);
        else duLieu.cancelTrongPhamVi(id, coSo, phien.idKhoa(), actor, lyDo);
    }

    public List<BacSi> getDanhSachBacSi(int coSo) throws SQLException {
        var phien = nguCanhHienTai();
        var phamVi = kiemTra(phien, HanhDongQuyen.XEM, coSo, null);
        return duLieu.getDanhSachBacSi(coSo).stream().filter(Objects::nonNull)
                .filter(bacSi -> phamVi != PhamViDuLieu.PHAN_CONG || bacSi.id() == phien.idNhanVien()).toList();
    }

    public List<LichHen> getDanhSachLichHen(LocalDate tu, LocalDate den, String trangThai, int coSo) throws SQLException {
        var phien = nguCanhHienTai();
        return switch (kiemTra(phien, HanhDongQuyen.XEM, coSo, null)) {
            case CO_SO -> duLieu.getDanhSachLichHen(tu, den, trangThai, coSo);
            case KHOA_PHONG -> duLieu.getDanhSachTrongPhamVi(tu, den, trangThai, coSo, phien.idKhoa());
            case PHAN_CONG -> duLieu.getDanhSachCuaBacSi(tu, den, trangThai, coSo, phien.idNhanVien());
            default -> throw new SecurityException("Phạm vi quyền không áp dụng cho lịch hẹn.");
        };
    }

    public int saveLichHen(DatHen lich, int coSo, int khoa, int actor) throws SQLException {
        Objects.requireNonNull(lich, "Thiếu lịch hẹn.");
        var phien = nguCanhHienTai();
        var hanhDong = lich.idLichHenDangSua() == null ? HanhDongQuyen.TAO : HanhDongQuyen.SUA;
        var phamVi = kiemTra(phien, hanhDong, coSo, actor);
        if (khoa <= 0 || (phamVi != PhamViDuLieu.CO_SO && khoa != phien.idKhoa())) throw new SecurityException("Khoa tạo lịch không khớp phiên.");
        if (hanhDong == HanhDongQuyen.TAO && lich.idBenhNhan() == null
                && phamViDuLieu(phien, "BENH_NHAN", HanhDongQuyen.TAO).isEmpty()) {
            throw new SecurityException("Tài khoản không có quyền tạo hồ sơ bệnh nhân.");
        }
        return switch (phamVi) {
            case CO_SO -> duLieu.saveLichHen(lich, coSo, khoa, actor);
            case KHOA_PHONG -> duLieu.saveTrongPhamVi(lich, coSo, khoa, actor);
            case PHAN_CONG -> duLieu.saveCuaBacSi(lich, coSo, khoa, actor);
            default -> throw new SecurityException("Phạm vi quyền không áp dụng cho lịch hẹn.");
        };
    }

    public void confirmLichHen(int id, int coSo, int actor) throws SQLException {
        var phien = nguCanhHienTai();
        if (toanCoSo(phien, HanhDongQuyen.XAC_NHAN, coSo, actor)) duLieu.confirmLichHen(id, coSo, actor);
        else duLieu.confirmTrongPhamVi(id, coSo, phien.idKhoa(), actor);
    }
}

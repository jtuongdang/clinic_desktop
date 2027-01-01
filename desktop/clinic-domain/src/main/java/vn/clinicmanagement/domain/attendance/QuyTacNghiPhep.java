package vn.clinicmanagement.domain.attendance;

import vn.clinicmanagement.domain.common.enums.LoaiNghiPhep;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Điều kiện một đơn nghỉ phép được nhận. */
public final class QuyTacNghiPhep {
    private static final int TOI_DA_NGAY = 60, PHEP_BENH_NOP_MUON = 7;
    private QuyTacNghiPhep() {}

    public static void kiemTra(LoaiNghiPhep loai, LocalDate tu, LocalDate den, String lyDo, LocalDate homNay, boolean quanLy) {
        if (loai == null || tu == null || den == null) throw new IllegalArgumentException("Cần chọn loại nghỉ, ngày bắt đầu và ngày kết thúc.");
        if (den.isBefore(tu)) throw new IllegalArgumentException("Ngày kết thúc phải từ ngày bắt đầu trở đi.");
        if (ChronoUnit.DAYS.between(tu, den) >= TOI_DA_NGAY) throw new IllegalArgumentException("Mỗi đơn tối đa " + TOI_DA_NGAY + " ngày.");
        if (lyDo == null || lyDo.isBlank()) throw new IllegalArgumentException("Cần nhập lý do nghỉ.");
        if (lyDo.trim().length() > 500) throw new IllegalArgumentException("Lý do nghỉ tối đa 500 ký tự.");
        // Ốm đột xuất thì nộp đơn sau được vài ngày; loại khác phải xin trước.
        LocalDate somNhat = loai == LoaiNghiPhep.PHEP_BENH ? homNay.minusDays(PHEP_BENH_NOP_MUON) : homNay;
        if (!quanLy && tu.isBefore(somNhat)) throw new IllegalArgumentException("Ngày nghỉ đã qua, cần quản lý lập đơn.");
    }
}

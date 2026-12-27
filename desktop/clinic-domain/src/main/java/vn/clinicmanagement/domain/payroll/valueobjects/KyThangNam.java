package vn.clinicmanagement.domain.payroll.valueobjects;

import vn.clinicmanagement.domain.common.valueobjects.NgayKhoang;

import java.io.Serializable;
import java.time.LocalDate;

/** Value Object bất biến biểu diễn kỳ lương tháng/năm gắn với khoảng ngày {@link NgayKhoang}. */
public record KyThangNam(int thang, int nam, NgayKhoang khoangNgay) implements Serializable {
    public KyThangNam(int thang, int nam, LocalDate tuNgay, LocalDate denNgay) {
        this(thang, nam, new NgayKhoang(tuNgay, denNgay));
    }

    public KyThangNam {
        if (thang < 1 || thang > 12) throw new IllegalArgumentException("Tháng kỳ lương phải trong khoảng 1..12.");
        if (nam < 2000 || nam > 2100) throw new IllegalArgumentException("Năm kỳ lương không hợp lệ.");
    }

    public String maKy() {
        return String.format("%04d-%02d", nam, thang);
    }
}

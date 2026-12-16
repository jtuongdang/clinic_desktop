package vn.clinicmanagement.domain.identity.valueobjects;

import java.io.Serializable;
import java.time.LocalDate;

/** Value Object bất biến gom nhóm thông tin công tác và chứng chỉ hành nghề của nhân viên. */
public record ThongTinCongTac(
        Integer maChucVu,
        String chungChiHanhNghe,
        LocalDate ngayVaoLam,
        LocalDate ngayNghiViec,
        String lyDoNghiViec
) implements Serializable {
    public boolean daNghiViec() {
        return ngayNghiViec != null;
    }

    public boolean coChungChiHanhNghe() {
        return chungChiHanhNghe != null && !chungChiHanhNghe.isBlank();
    }
}

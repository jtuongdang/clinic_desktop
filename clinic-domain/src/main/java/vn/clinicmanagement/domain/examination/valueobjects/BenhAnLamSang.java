package vn.clinicmanagement.domain.examination.valueobjects;

import java.io.Serializable;

/** Value Object bất biến gom nhóm 9 trường ghi chép bệnh án lâm sàng của một lượt khám. */
public record BenhAnLamSang(
        String lyDoKham,
        String quaTrinhBenhLy,
        String tienSuBanThan,
        String tienSuGiaDinh,
        String khamToanThan,
        String khamBoPhan,
        String tomTatBenhAn,
        String huongDieuTri,
        String loiDanBacSi
) implements Serializable {
    public static final BenhAnLamSang EMPTY = new BenhAnLamSang(
            null, null, null, null, null, null, null, null, null);

    public boolean isEmpty() {
        return isBlank(lyDoKham) && isBlank(quaTrinhBenhLy) && isBlank(tienSuBanThan)
                && isBlank(tienSuGiaDinh) && isBlank(khamToanThan) && isBlank(khamBoPhan)
                && isBlank(tomTatBenhAn) && isBlank(huongDieuTri) && isBlank(loiDanBacSi);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}

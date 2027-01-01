package vn.clinicmanagement.domain.attendance;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.common.enums.LoaiNghiPhep;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static vn.clinicmanagement.domain.common.enums.LoaiNghiPhep.*;

class QuyTacNghiPhepTest {
    private static final LocalDate NAY=LocalDate.of(2026,6,15);
    private static void nhan(LoaiNghiPhep loai,int tu,int den,boolean quanLy) { QuyTacNghiPhep.kiemTra(loai,NAY.plusDays(tu),NAY.plusDays(den),"Việc nhà",NAY,quanLy); }
    private static void tuChoi(LoaiNghiPhep loai,int tu,int den) { assertThrows(IllegalArgumentException.class,()->nhan(loai,tu,den,false)); }

    @Test void nhanDonHopLe() {
        nhan(PHEP_NAM,0,0,false);nhan(PHEP_NAM,1,60,false);
        nhan(PHEP_BENH,-7,-6,false);
        nhan(PHEP_NAM,-10,-9,true);
    }
    @Test void tuChoiDonSai() {
        tuChoi(PHEP_NAM,2,1);tuChoi(PHEP_NAM,-1,1);tuChoi(PHEP_BENH,-8,-8);tuChoi(PHEP_NAM,1,61);
        assertThrows(IllegalArgumentException.class,()->QuyTacNghiPhep.kiemTra(PHEP_NAM,NAY,NAY," ",NAY,false));
        assertThrows(IllegalArgumentException.class,()->QuyTacNghiPhep.kiemTra(null,NAY,NAY,"x",NAY,false));
    }
}

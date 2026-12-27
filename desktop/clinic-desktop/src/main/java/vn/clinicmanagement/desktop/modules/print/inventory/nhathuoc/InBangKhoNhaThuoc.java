package vn.clinicmanagement.desktop.modules.print.inventory.nhathuoc;

import javax.swing.JTable;
import java.awt.print.PrinterException;
import java.text.MessageFormat;
import java.util.Objects;

/** Điều phối in bảng và phiếu kho thuốc theo cùng thiết lập vừa khổ giấy. */
public final class InBangKhoNhaThuoc {
    private InBangKhoNhaThuoc() {}

    public static boolean printBangKhoNhaThuoc(JTable tblInKhoBangKhoNhaThuocBang, String tieuDe, String chanTrang) throws PrinterException {
        Objects.requireNonNull(tblInKhoBangKhoNhaThuocBang, "bang");
        MessageFormat tieuDeIn = tieuDe == null ? null : new MessageFormat(tieuDe);
        MessageFormat chanTrangIn = chanTrang == null ? null : new MessageFormat("'" + chanTrang.replace("'", "''") + "'");
        return tblInKhoBangKhoNhaThuocBang.print(JTable.PrintMode.FIT_WIDTH, tieuDeIn, chanTrangIn);
    }
}

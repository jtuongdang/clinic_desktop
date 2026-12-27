package vn.clinicmanagement.desktop.modules.print.inventory.tutruc;

import javax.swing.JTable;
import java.awt.print.PrinterException;
import java.text.MessageFormat;
import java.util.Objects;

/** Điều phối in các bảng sổ và báo cáo tồn kho tủ trực. */
public final class InBangTuTruc {
    private InBangTuTruc() {}

    public static boolean printBangTuTruc(JTable tblInKhoBangTuTrucBang) throws PrinterException {
        Objects.requireNonNull(tblInKhoBangTuTrucBang, "bang");
        return tblInKhoBangTuTrucBang.print(JTable.PrintMode.FIT_WIDTH);
    }

    public static boolean printBangTuTruc(JTable tblInKhoBangTuTrucBang2, String tieuDe, String chanTrang) throws PrinterException {
        Objects.requireNonNull(tblInKhoBangTuTrucBang2, "bang");
        MessageFormat tieuDeIn = tieuDe == null ? null : new MessageFormat(tieuDe);
        MessageFormat chanTrangIn = chanTrang == null ? null : new MessageFormat(chanTrang);
        return tblInKhoBangTuTrucBang2.print(JTable.PrintMode.FIT_WIDTH, tieuDeIn, chanTrangIn);
    }
}

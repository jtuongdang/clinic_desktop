package vn.clinicmanagement.desktop.modules.print.reception;
import java.math.*;
import java.util.*;
/** Đọc số tiền VND không âm; số lẻ được thể hiện riêng để không làm mất dữ liệu. */
public final class SoTienBangChu {
    private SoTienBangChu() { }
    private static final String[] CAC_CHU_SO = {"không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín"};
    // Đọc
    public static String read(BigDecimal amount) {
        if (amount == null) return "Chưa có đơn giá chốt cho lượt đăng ký";
        if (amount.signum() < 0) throw new IllegalArgumentException("Số tiền không được âm.");
        BigInteger soNguyen = amount.toBigInteger();
        List<Integer> cacNhom = new ArrayList<>();
        while (soNguyen.signum() > 0) { BigInteger[] cap = soNguyen.divideAndRemainder(BigInteger.valueOf(1000)); cacNhom.add(cap[1].intValue()); soNguyen = cap[0]; }
        StringBuilder ketQua = new StringBuilder();
        for (int i = cacNhom.size() - 1; i >= 0; i--) {
            if (cacNhom.get(i) == 0) continue;
            if (ketQua.length() > 0) ketQua.append(' ');
            ketQua.append(group(cacNhom.get(i), i < cacNhom.size() - 1));
            if (i % 3 == 1) ketQua.append(" nghìn");
            if (i % 3 == 2) ketQua.append(" triệu");
            ketQua.append(" tỷ".repeat(i / 3));
        }
        if (ketQua.length() == 0) ketQua.append("không");
        ketQua.append(" đồng");
        int soXu = amount.remainder(BigDecimal.ONE).movePointRight(2).setScale(0, RoundingMode.HALF_UP).intValue();
        if (soXu > 0) ketQua.append(" và ").append(group(soXu, false)).append(" xu");
        ketQua.setCharAt(0, Character.toUpperCase(ketQua.charAt(0)));
        return ketQua.toString();
    }
    // Nhóm
    private static String group(int value, boolean full) {
        StringBuilder vanBan = new StringBuilder();
        int hangTram = value / 100, hangChuc = value / 10 % 10, hangDonVi = value % 10;
        if (hangTram > 0 || full) vanBan.append(CAC_CHU_SO[hangTram]).append(" trăm");
        if (hangChuc > 1) vanBan.append(' ').append(CAC_CHU_SO[hangChuc]).append(" mươi");
        else if (hangChuc == 1) vanBan.append(" mười");
        else if (hangDonVi > 0 && vanBan.length() > 0) vanBan.append(" lẻ");
        if (hangDonVi > 0) vanBan.append(' ').append(hangDonVi == 1 && hangChuc > 1 ? "mốt" : hangDonVi == 5 && hangChuc > 0 ? "lăm" : CAC_CHU_SO[hangDonVi]);
        return vanBan.toString().trim();
    }
}

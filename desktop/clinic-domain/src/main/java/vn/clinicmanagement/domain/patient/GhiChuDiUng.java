package vn.clinicmanagement.domain.patient;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Tách phần dị ứng mà màn hình khám ghi lẫn trong ô "Tiền sử bản thân", ví dụ "[Dị ứng: Penicillin]". */
public final class GhiChuDiUng {
    private static final Pattern DI_UNG = Pattern.compile("dị\\s*ứng\\s*(?:với|thuốc)?\\s*:?\\s*([^\\]\\n.;]*)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    /** Chỉ nhận các từ đệm của câu phủ định; "không hút thuốc dị ứng penicillin" vẫn là có dị ứng. */
    private static final String KHONG_CO = "(?<!\\p{L})(không|chưa|ko|k)(\\s+(có|ghi|nhận|rõ|thấy|phát|hiện|biết|từng|bị|tiền|sử|căn|bất|kỳ))*";
    private static final Pattern PHU_DINH = Pattern.compile(KHONG_CO + "\\s*$", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern CA_DONG_PHU_DINH = Pattern.compile("\\s*" + KHONG_CO + "(\\s+dị\\s*ứng.*)?[\\s.]*",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.DOTALL);

    private GhiChuDiUng() {}

    /** Dòng tiền sử đã xếp loại dị ứng nhưng nội dung chỉ nói là không có. */
    public static boolean laKhongDiUng(String moTa) {
        return moTa == null || moTa.isBlank() || CA_DONG_PHU_DINH.matcher(Normalizer.normalize(moTa, Normalizer.Form.NFC)).matches();
    }

    public static List<String> tach(String ghiChu) {
        List<String> ketQua = new ArrayList<>();
        if (ghiChu == null || ghiChu.isBlank()) return ketQua;
        ghiChu = Normalizer.normalize(ghiChu, Normalizer.Form.NFC);
        Matcher m = DI_UNG.matcher(ghiChu);
        while (m.find()) {
            int dauCau = Math.max(ghiChu.lastIndexOf('\n', m.start()), Math.max(ghiChu.lastIndexOf('.', m.start()), ghiChu.lastIndexOf('[', m.start())));
            if (PHU_DINH.matcher(ghiChu.substring(dauCau + 1, m.start())).find()) continue;
            String noiDung = m.group(1).trim();
            if (!noiDung.isEmpty() && !noiDung.matches("(?iu)(không|chưa)(\\s.*)?") && !ketQua.contains(noiDung)) ketQua.add(noiDung);
        }
        return ketQua;
    }
}

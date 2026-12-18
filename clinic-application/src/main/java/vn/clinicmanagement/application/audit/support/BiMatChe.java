package vn.clinicmanagement.application.audit.support;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Tien ich che gia tri nhay cam trong nhat ky kiem toan. */
public final class BiMatChe {

    // Chuoi thay the cho gia tri bi mat.
    public static final String DA_CHE_CHO_TRONG = "******";

    // Pattern nhận diện các trường khóa nhạy cảm
    private static final String NHAY_CAM_CAC_KHOA =
            "password|matKhau|token|secret|apiKey|secretKey|accessToken|refreshToken|bearerToken|passwordHash|credential|privateKey|chuoiBiMat";

    // 1. JSON string pattern: "password": "value" hoặc 'password': 'value'
    private static final Pattern JSON_CHUOI_MAU = Pattern.compile(
            "(?i)(\"|')([^\"]*?(?:" + NHAY_CAM_CAC_KHOA + ")[^\"]*?)(\"|')\\s*:\\s*(\"|')(.*?)(\"|')",
            Pattern.DOTALL
    );

    // 2. JSON non-string / unquoted pattern: "password": 123456 hoặc "token": null
    private static final Pattern MAU_JSON_KHONG_NGOAC_KEP = Pattern.compile(
            "(?i)(\"|')([^\"]*?(?:" + NHAY_CAM_CAC_KHOA + ")[^\"]*?)(\"|')\\s*:\\s*([^,\"\\}\\]\\s]+)"
    );

    // 3. Mẫu cặp khóa-giá trị trong chuỗi truy vấn, biểu mẫu hoặc văn bản: `password=secret123`.
    private static final Pattern MAU_KHOA_GIA_TRI_DAU_BANG = Pattern.compile(
            "(?i)\\b([a-zA-Z0-9_.-]*(?:" + NHAY_CAM_CAC_KHOA + ")[a-zA-Z0-9_.-]*)\\s*=\\s*([^\\s,;&\"']+)"
    );

    // 4. Mẫu văn bản thuần có dấu hai chấm: `password: secret123`.
    private static final Pattern MAU_KHOA_GIA_TRI_HAI_CHAM = Pattern.compile(
            "(?i)\\b([a-zA-Z0-9_.-]*(?:" + NHAY_CAM_CAC_KHOA + ")[a-zA-Z0-9_.-]*)\\s*:\\s+([^\\s,;&\"']+)"
    );

    // 5. Mẫu token Bearer: `Bearer eyJhbGciOi...`.
    private static final Pattern MAU_MA_XAC_THUC_BEARER = Pattern.compile(
            "(?i)\\bBearer\\s+([A-Za-z0-9\\-_.]+)"
    );

    // Khong cho tao doi tuong tien ich.
    private BiMatChe() {}

    /**
     * Che giấu các giá trị nhạy cảm trong chuỗi văn bản hoặc JSON.
     *
     * @param input Chuỗi văn bản/JSON thô cần làm sạch
     * @return Chuỗi đã được che giấu bí mật
     */
    public static String mask(String input) {
        if (input == null || input.isBlank()) {
            return input;
        }

        String ketQua = input;

        // Che giá trị trong JSON có dấu ngoặc kép: `"key": "value"` thành `"key": "******"`.
        Matcher jsonChuoiBoDoiChieu = JSON_CHUOI_MAU.matcher(ketQua);
        if (jsonChuoiBoDoiChieu.find()) {
            ketQua = jsonChuoiBoDoiChieu.replaceAll("$1$2$3: $4" + DA_CHE_CHO_TRONG + "$6");
        }

        // Che giá trị JSON không có dấu ngoặc kép: `"key": 12345` thành `"key": "******"`.
        Matcher boKhopGiaTriJsonKhongTrichDan = MAU_JSON_KHONG_NGOAC_KEP.matcher(ketQua);
        if (boKhopGiaTriJsonKhongTrichDan.find()) {
            ketQua = boKhopGiaTriJsonKhongTrichDan.replaceAll("$1$2$3: \"" + DA_CHE_CHO_TRONG + "\"");
        }

        // Che token Bearer: `Bearer abc` thành `Bearer ******`.
        Matcher boKhopMaBearer = MAU_MA_XAC_THUC_BEARER.matcher(ketQua);
        if (boKhopMaBearer.find()) {
            ketQua = boKhopMaBearer.replaceAll("Bearer " + DA_CHE_CHO_TRONG);
        }

        // Che giá trị theo dạng `Key=Value`: `password=secret` thành `password=******`.
        Matcher boKhopCapCoDauBang = MAU_KHOA_GIA_TRI_DAU_BANG.matcher(ketQua);
        if (boKhopCapCoDauBang.find()) {
            ketQua = boKhopCapCoDauBang.replaceAll("$1=" + DA_CHE_CHO_TRONG);
        }

        // Che văn bản thuần theo dạng có dấu hai chấm: `password: secret` thành `password: ******`.
        Matcher boKhopCapCoDauHaiCham = MAU_KHOA_GIA_TRI_HAI_CHAM.matcher(ketQua);
        if (boKhopCapCoDauHaiCham.find()) {
            ketQua = boKhopCapCoDauHaiCham.replaceAll("$1: " + DA_CHE_CHO_TRONG);
        }

        return ketQua;
    }
}

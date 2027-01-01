package vn.clinicmanagement.domain.prescription;
import vn.clinicmanagement.domain.common.enums.LoaiTienSu;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.patient.TienSuBenh;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Đối chiếu đơn thuốc với tiền sử dị ứng và với chính các thuốc trong đơn.
 * Danh sách nhóm thuốc chỉ gồm các nhóm hay gây dị ứng chéo; đây là lớp nhắc, không thay cho tra cứu dược lâm sàng.
 */
public class LamSangThuocAnToanDichVu {
    public record SafetyWarning(String itemCode, String itemName, String warningMessage, boolean isCritical) {}
    private record Nhom(String ten, List<String> dauHieu) {}

    private static final List<Nhom> CAC_NHOM = List.of(
            new Nhom("beta-lactam (penicillin, cephalosporin)", List.of("penicilin", "amoxicilin", "ampicilin", "oxacilin", "cloxacilin", "piperacilin", "augmentin", "betalactam", "beta-lactam", "cef", "cephal")),
            new Nhom("sulfamid", List.of("sulfa", "sulfonamid", "cotrimoxazol", "co-trimoxazol")),
            new Nhom("kháng viêm không steroid (NSAID)", List.of("nsaid", "aspirin", "acetylsalicylic", "ibuprofen", "diclofenac", "naproxen", "ketoprofen", "meloxicam", "piroxicam", "celecoxib", "ketorolac")),
            new Nhom("macrolid", List.of("macrolid", "azithromycin", "erythromycin", "clarithromycin", "roxithromycin", "spiramycin")),
            new Nhom("quinolon", List.of("quinolon", "floxacin")));
    /** Từ quá chung để dùng làm bằng chứng trùng hoạt chất. */
    private static final Set<String> TU_CHUNG = Set.of("thuoc", "khang", "sinh", "acid", "axit", "natri", "kali", "calci", "sodium", "nuoc", "bien",
            "dang", "truong", "dihydroclorid", "hydroclorid", "hydrochlorid", "trihydrat", "trihydrate", "sulfat", "clorid", "chlorid", "maleat", "citrat", "phosphat", "acetat", "vitamin", "alergy", "dung", "phan", "ung", "viem", "loai", "nhom", "sua", "tren", "trong");

    public List<SafetyWarning> evaluatePrescriptionSafety(BenhNhan patient, List<MatHang> prescribedItems) {
        List<SafetyWarning> cacCanhBao = new ArrayList<>();
        if (patient == null || prescribedItems == null) return cacCanhBao;
        List<TienSuBenh> danhSachLichSu = patient.getTienSuBenhs();
        if (danhSachLichSu == null || danhSachLichSu.isEmpty()) return cacCanhBao;

        for (MatHang matHang : prescribedItems) {
            String hoatChat = tenHoatChat(matHang);
            if (hoatChat == null) continue;
            for (TienSuBenh lichSu : danhSachLichSu) {
                if (lichSu.getLoaiTienSu() != LoaiTienSu.DI_UNG || lichSu.getMoTa() == null || lichSu.getMoTa().isBlank()) continue;
                String lyDo = trungHoatChat(lichSu.getMoTa(), hoatChat)
                        ? "Bệnh nhân có tiền sử DỊ ỨNG với hoạt chất: " + hoatChat
                        : cungNhom(lichSu.getMoTa(), hoatChat);
                if (lyDo != null) {
                    cacCanhBao.add(new SafetyWarning(matHang.getMaItem(), matHang.getTenItem(), lyDo, true));
                    break;
                }
            }
        }
        return cacCanhBao;
    }

    /** Hai dòng thuốc cùng hoạt chất dễ dẫn tới uống quá liều. */
    public List<SafetyWarning> findTrungHoatChat(List<MatHang> cacThuoc) {
        List<SafetyWarning> cacCanhBao = new ArrayList<>();
        if (cacThuoc == null) return cacCanhBao;
        Map<String, MatHang> daGap = new HashMap<>();
        for (MatHang thuoc : cacThuoc) {
            if (thuoc == null || thuoc.getHoatChat() == null || thuoc.getHoatChat().isBlank()) continue;
            for (String thanhPhan : chuan(thuoc.getHoatChat()).split("\\s*[+,;/]\\s*")) {
                if (thanhPhan.isBlank()) continue;
                MatHang truoc = daGap.putIfAbsent(thanhPhan, thuoc);
                if (truoc != null) {
                    cacCanhBao.add(new SafetyWarning(thuoc.getMaItem(), thuoc.getTenItem(),
                            "Trùng hoạt chất: " + truoc.getTenItem() + " và " + thuoc.getTenItem() + " cùng có " + thuoc.getHoatChat(), false));
                    break;
                }
            }
        }
        return cacCanhBao;
    }

    private static String tenHoatChat(MatHang matHang) {
        if (matHang == null) return null;
        if (matHang.getHoatChat() != null && !matHang.getHoatChat().isBlank()) return matHang.getHoatChat();
        return matHang.getTenItem() != null && !matHang.getTenItem().isBlank() ? matHang.getTenItem() : null;
    }

    private static boolean trungHoatChat(String diUng, String hoatChat) {
        String[] tuDiUng = chuan(diUng).split("[^a-z0-9-]+");
        for (String tuThuoc : chuan(hoatChat).split("[^a-z0-9-]+")) {
            if (tuThuoc.length() < 4 || TU_CHUNG.contains(tuThuoc)) continue;
            for (String tu : tuDiUng) {
                if (tu.length() >= 4 && !TU_CHUNG.contains(tu) && (tuThuoc.startsWith(tu) || tu.startsWith(tuThuoc))) return true;
            }
        }
        return false;
    }

    private static String cungNhom(String diUng, String hoatChat) {
        String a = chuan(diUng), b = chuan(hoatChat);
        for (Nhom nhom : CAC_NHOM) {
            if (coDauHieu(a, nhom) && coDauHieu(b, nhom)) {
                return "Bệnh nhân DỊ ỨNG \"" + diUng.trim() + "\"; " + hoatChat + " cùng nhóm " + nhom.ten() + ", có thể dị ứng chéo";
            }
        }
        return null;
    }

    private static boolean coDauHieu(String vanBan, Nhom nhom) {
        for (String tu : vanBan.split("[^a-z0-9-]+")) for (String dau : nhom.dauHieu()) {
            if (tu.endsWith("sulfat")) continue; // muối sulfat (salbutamol sulfat, sắt sulfat) không phải sulfamid
            if (dau.length() <= 3 ? tu.startsWith(dau) : tu.contains(dau)) return true;
        }
        return false;
    }

    /** Bỏ dấu và quy các cách viết như "penicillin"/"penicilin", "desloratadine"/"desloratadin" về một dạng. */
    private static String chuan(String s) {
        String t = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
        return t.replaceAll("([a-z])\\1", "$1").replaceAll("(?<=[a-z]{4})e\\b", "");
    }
}

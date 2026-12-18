package vn.clinicmanagement.domain.prescription;
import vn.clinicmanagement.domain.common.enums.LoaiTienSu;
import vn.clinicmanagement.domain.common.exceptions.NghiepVuQuyTacViPhamNgoaiLe;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.patient.BenhNhan;
import vn.clinicmanagement.domain.patient.TienSuBenh;
import java.util.ArrayList;
import java.util.List;

public class LamSangThuocAnToanDichVu {
    public record SafetyWarning(String itemCode, String itemName, String warningMessage, boolean isCritical) {}

    public List<SafetyWarning> evaluatePrescriptionSafety(BenhNhan patient, List<MatHang> prescribedItems) {
        List<SafetyWarning> cacCanhBao = new ArrayList<>();
        if (patient == null || prescribedItems == null) return cacCanhBao;
        List<TienSuBenh> danhSachLichSu = patient.getTienSuBenhs();
        if (danhSachLichSu == null || danhSachLichSu.isEmpty()) return cacCanhBao;

        for (MatHang matHang : prescribedItems) {
            String hoatDong = matHang.getHoatChat();
            if (hoatDong == null || hoatDong.isBlank()) continue;
            for (TienSuBenh lichSu : danhSachLichSu) {
                if (lichSu.getLoaiTienSu() == LoaiTienSu.DI_UNG) {
                    if (lichSu.getMoTa().toLowerCase().contains(hoatDong.toLowerCase()) || hoatDong.toLowerCase().contains(lichSu.getMoTa().toLowerCase())) {
                        cacCanhBao.add(new SafetyWarning(matHang.getMaItem(), matHang.getTenItem(), "Bệnh nhân có tiền sử DỊ ỨNG với hoạt chất: " + hoatDong, true));
                    }
                }
            }
        }
        return cacCanhBao;
    }
}

package vn.clinicmanagement.application.reports.print;

/** Catalog metadata; a file name does not imply that its template is installed. */
public record BaoCaoMau(String maDinhDanh,String phanLoai,String nhom,String ten,String tenTep,String maBaoCao,String duongDanCucBo) {
    public enum NguonDuLieu { LICH_HEN, VIEN_PHI, DON_THUOC, CAN_LAM_SANG, LUOT_KHAM }
    public NguonDuLieu nguonDuLieu() {
        String name=(ten+" "+nhom+" "+tenTep).toLowerCase(java.util.Locale.ROOT);
        if(name.contains("lịch hẹn") || name.contains("datlichhen")) return NguonDuLieu.LICH_HEN;
        if(java.util.stream.Stream.of("thu chi","thu tiền","hoàn tiền","tạm ứng","hoàn ứng","miễn giảm","thanh toán") .anyMatch(name::contains)) return NguonDuLieu.VIEN_PHI;
        if(name.contains("đơn thuốc")) return NguonDuLieu.DON_THUOC;
        if(java.util.stream.Stream.of("xét nghiệm","cận lâm sàng","labo","chỉ định").anyMatch(name::contains)) return NguonDuLieu.CAN_LAM_SANG;
        return NguonDuLieu.LUOT_KHAM;
    }
    public BaoCaoMau {
        if(maDinhDanh==null||maDinhDanh.isBlank()||phanLoai==null||phanLoai.isBlank()||nhom==null||nhom.isBlank()||ten==null||ten.isBlank())
            throw new IllegalArgumentException("Nhập nhóm và tên báo cáo.");
        tenTep=tenTep==null?"":tenTep;maBaoCao=maBaoCao==null?"":maBaoCao;duongDanCucBo=duongDanCucBo==null?"":duongDanCucBo;
    }
}

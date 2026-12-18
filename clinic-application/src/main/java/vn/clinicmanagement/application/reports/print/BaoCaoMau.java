package vn.clinicmanagement.application.reports.print;

/** Catalog metadata; a file name does not imply that its template is installed. */
public record BaoCaoMau(String maDinhDanh,String phanLoai,String nhom,String ten,String tenTep,String maBaoCao,String duongDanCucBo) {
    public BaoCaoMau {
        if(maDinhDanh==null||maDinhDanh.isBlank()||phanLoai==null||phanLoai.isBlank()||nhom==null||nhom.isBlank()||ten==null||ten.isBlank())
            throw new IllegalArgumentException("Nhập nhóm và tên báo cáo.");
        tenTep=tenTep==null?"":tenTep;maBaoCao=maBaoCao==null?"":maBaoCao;duongDanCucBo=duongDanCucBo==null?"":duongDanCucBo;
    }
}

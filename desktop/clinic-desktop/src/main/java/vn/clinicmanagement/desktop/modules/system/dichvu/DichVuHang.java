package vn.clinicmanagement.desktop.modules.system.dichvu;


import vn.clinicmanagement.domain.service.DanhMucDichVu;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import java.math.BigDecimal;

/** Read model keeps unavailable tariff fields null instead of inventing prices. */
public record DichVuHang(int id,String code,String equivalent,String name,String unit,
        BigDecimal insurancePrice,BigDecimal hospitalPrice,BigDecimal servicePrice,String category,String group) {
    public DichVuHang {
        if(id<=0||code==null||code.isBlank()||name==null||name.isBlank())throw new IllegalArgumentException("Dịch vụ thiếu mã hoặc tên.");
        equivalent=equivalent==null?"":equivalent;unit=unit==null?"":unit;
        category=category==null||category.isBlank()?"Chuyên khoa":category;
        group=group==null||group.isBlank()?category:group;
    }
    // Xử lý khóa
    public String key(){return String.valueOf(id);}
    // Tạo từ
    public static DichVuHang from(vn.clinicmanagement.application.catalog.config.DichVuCauHinh value){
        return new DichVuHang(value.id(),value.value("code"),value.value("insuranceCode"),value.value("name"),value.value("unit"),
                vn.clinicmanagement.application.catalog.config.DichVuCauHinh.number(value.value("insurancePrice")),
                vn.clinicmanagement.application.catalog.config.DichVuCauHinh.number(value.value("hospitalPrice")),
                vn.clinicmanagement.application.catalog.config.DichVuCauHinh.number(value.value("servicePrice")),value.value("category"),value.value("group"));
    }
    // Tạo từ
    public static DichVuHang from(DanhMucDichVu item){
        LoaiDichVu loai=item.getLoaiDichVu();
        String danhMuc=loai==LoaiDichVu.KHAM?"Khám bệnh":loai==LoaiDichVu.XET_NGHIEM?"Xét nghiệm":loai==LoaiDichVu.CHAN_DOAN_HINH_ANH?"Chẩn đoán hình ảnh":"Chuyên khoa";
        return new DichVuHang(item.getId(),item.getMaDichVu(),"",item.getTenDichVu(),"",item.getGiaBHYT(),null,item.getDonGia(),danhMuc,item.getNhomDichVu());
    }
}

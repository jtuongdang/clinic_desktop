package vn.clinicmanagement.desktop.modules.system.services;

import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import vn.clinicmanagement.infrastructure.persistence.*;
import java.util.List;
import vn.clinicmanagement.application.catalog.DichVuCauHinh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.authorization.PhanQuyenNguCanh;
import vn.clinicmanagement.infrastructure.persistence.service.DichVuCauHinhRepository;
import vn.clinicmanagement.infrastructure.persistence.system.JdbcKiemToanRepository;

@FunctionalInterface
public interface DichVuDanhMucNguon {
    List<DichVuHang> load();
    // Tải materials
    default List<vn.clinicmanagement.application.catalog.VatTuHaoPhi> loadMaterials(){return List.of();}
    // Tải chi tiết
    default DichVuCauHinh loadDetail(DichVuHang item){
        var fields=new java.util.LinkedHashMap<String,String>();
        fields.put("code",item.code());fields.put("name",item.name());fields.put("category",item.category());fields.put("group",item.group());
        fields.put("unit",item.unit());fields.put("insuranceCode",item.equivalent());
        if(item.insurancePrice()!=null)fields.put("insurancePrice",item.insurancePrice().toPlainString());
        if(item.hospitalPrice()!=null)fields.put("hospitalPrice",item.hospitalPrice().toPlainString());
        if(item.servicePrice()!=null)fields.put("servicePrice",item.servicePrice().toPlainString());
        return new DichVuCauHinh(item.id(),0,fields);
    }
    // Kiểm tra có được phép lưu chi tiết
    default boolean canSaveDetail(){return false;}
    // Lưu chi tiết
    default KetQua<DichVuCauHinh> saveDetail(DichVuCauHinh value,PhanQuyenNguCanh actor){
        return KetQua.failure("UNSUPPORTED","Nguồn danh mục này chưa hỗ trợ lưu cấu hình.");
    }
    // Xử lý production
    static DichVuDanhMucNguon production(){
        var tx=new JdbcGiaoDichQuanLy();var provider=new JdbcConnectionProvider(tx);
        var repository=new DichVuCauHinhRepository(provider,tx,new JdbcKiemToanRepository(provider,SqlConnection::getConnection));
        return new DichVuDanhMucNguon(){
            // Tải dữ liệu giao diện
            public List<DichVuHang> load(){var actor=KhamBenhPhienNguCanh.current();var result=repository.list(actor).stream().map(DichVuHang::from).toList();check(actor);return result;}
            // Tải chi tiết
            public DichVuCauHinh loadDetail(DichVuHang item){var actor=KhamBenhPhienNguCanh.current();var value=repository.load(item.id(),actor);check(actor);return value;}
            // Kiểm tra có được phép lưu chi tiết
            public boolean canSaveDetail(){return true;}
            // Tải materials
            public List<vn.clinicmanagement.application.catalog.VatTuHaoPhi> loadMaterials(){var actor=KhamBenhPhienNguCanh.current();var result=repository.materials(actor);check(actor);return result;}
            // Lưu chi tiết
            public KetQua<DichVuCauHinh> saveDetail(DichVuCauHinh value,PhanQuyenNguCanh actor){check(actor);return repository.save(value,actor);}
            // Kiểm tra
            private void check(PhanQuyenNguCanh actor){if(actor==null||!actor.equals(KhamBenhPhienNguCanh.current()))throw new IllegalStateException("Phiên làm việc đã thay đổi.");}
        };
    }
}

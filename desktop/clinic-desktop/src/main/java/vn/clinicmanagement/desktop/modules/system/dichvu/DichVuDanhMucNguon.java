package vn.clinicmanagement.desktop.modules.system.dichvu;

import vn.clinicmanagement.application.catalog.dto.VatTuHaoPhi;
import vn.clinicmanagement.infrastructure.handlers.UngDungHandlerFactory;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.SqlConnection;
import vn.clinicmanagement.desktop.modules.examination.KhamBenhPhienNguCanh;
import java.util.List;
import vn.clinicmanagement.application.catalog.config.DichVuCauHinh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.infrastructure.persistence.dichvu.DichVuCauHinhRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;

@FunctionalInterface
public interface DichVuDanhMucNguon {
    List<DichVuHang> load();
    // Tải materials
    default List<VatTuHaoPhi> loadMaterials(){return List.of();}
    // Tải chi tiết
    default DichVuCauHinh loadDetail(DichVuHang item){
        var cacTruong=new java.util.LinkedHashMap<String,String>();
        cacTruong.put("code",item.code());cacTruong.put("name",item.name());cacTruong.put("category",item.category());cacTruong.put("group",item.group());
        cacTruong.put("unit",item.unit());cacTruong.put("insuranceCode",item.equivalent());
        if(item.insurancePrice()!=null)cacTruong.put("insurancePrice",item.insurancePrice().toPlainString());
        if(item.hospitalPrice()!=null)cacTruong.put("hospitalPrice",item.hospitalPrice().toPlainString());
        if(item.servicePrice()!=null)cacTruong.put("servicePrice",item.servicePrice().toPlainString());
        return new DichVuCauHinh(item.id(),0,cacTruong);
    }
    // Kiểm tra có được phép lưu chi tiết
    default boolean canSaveDetail(){return false;}
    // Lưu chi tiết
    default KetQua<DichVuCauHinh> saveDetail(DichVuCauHinh value,PhanQuyenNguCanh actor){
        return KetQua.failure("UNSUPPORTED","Nguồn danh mục này chưa hỗ trợ lưu cấu hình.");
    }
    // Xử lý production
    static DichVuDanhMucNguon production(){
        var giaoDich=new JdbcGiaoDichQuanLy();var nhaCungCap=new JdbcConnectionProvider(giaoDich);
        var khoLuuTru=new DichVuCauHinhRepository(nhaCungCap,giaoDich,new KiemToanWriteRepository(nhaCungCap,SqlConnection::getConnection));
        return new DichVuDanhMucNguon(){
            // Tải dữ liệu giao diện
            public List<DichVuHang> load(){var nguoiThucHien=KhamBenhPhienNguCanh.current();var ketQua=UngDungHandlerFactory.createDichVuCauHinhHandler(khoLuuTru).getCauHinhCacDichVu(nguoiThucHien).stream().map(DichVuHang::from).toList();check(nguoiThucHien);return ketQua;}
            // Tải chi tiết
            public DichVuCauHinh loadDetail(DichVuHang item){var nguoiThucHien=KhamBenhPhienNguCanh.current();var giaTri=UngDungHandlerFactory.createDichVuCauHinhHandler(khoLuuTru).getCauHinhDichVu(item.id(),nguoiThucHien);check(nguoiThucHien);return giaTri;}
            // Kiểm tra có được phép lưu chi tiết
            public boolean canSaveDetail(){return true;}
            // Tải materials
            public List<VatTuHaoPhi> loadMaterials(){var nguoiThucHien=KhamBenhPhienNguCanh.current();var ketQua=UngDungHandlerFactory.createDichVuCauHinhHandler(khoLuuTru).getDanhSachVatTu(nguoiThucHien);check(nguoiThucHien);return ketQua;}
            // Lưu chi tiết
            public KetQua<DichVuCauHinh> saveDetail(DichVuCauHinh value,PhanQuyenNguCanh actor){check(actor);return UngDungHandlerFactory.createDichVuCauHinhHandler(khoLuuTru).saveCauHinhDichVu(value,actor);}
            // Kiểm tra
            private void check(PhanQuyenNguCanh actor){if(actor==null||!actor.equals(KhamBenhPhienNguCanh.current()))throw new IllegalStateException("Phiên làm việc đã thay đổi.");}
        };
    }
}

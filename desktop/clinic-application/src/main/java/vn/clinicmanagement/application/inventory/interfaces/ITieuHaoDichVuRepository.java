package vn.clinicmanagement.application.inventory.interfaces;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Contract for recording actual cabinet material usage against a completed service execution. */
public interface ITieuHaoDichVuRepository {
    record CauHinh(int idMatHang,int idTuTruc,String ma,String ten,String donVi,BigDecimal soLuongChuan,boolean lamTron) {
        public CauHinh(int itemId,int cabinetId,String code,String name,String unit,BigDecimal standardQuantity) {
            this(itemId,cabinetId,code,name,unit,standardQuantity,false);
        }
        /** Lượng gợi ý; lượng thực dùng do người thực hiện xác nhận. */
        public BigDecimal suggestedQuantity() {
            return lamTron ? soLuongChuan.setScale(0, java.math.RoundingMode.CEILING) : soLuongChuan;
        }
    }
    record SoLuongThucTe(int idMatHang,int idTuTruc,BigDecimal soLuong) {}
    record BienNhan(long idTieuHao,String trangThai,int soDongDaGhiNhan) {}
    record ChoXuLy(long id,int idChiDinhDichVu,int idDichVu,String trangThai,String lyDo) {
        @Override public String toString(){return "Tiêu hao #"+id+" — chỉ định "+idChiDinhDichVu+" — "+trangThai+(lyDo==null||lyDo.isBlank()?"":" — "+lyDo);}
    }
    record BaoCaoDong(java.time.LocalDateTime thoiDiemPhatSinh,int idChiDinhDichVu,String maDichVu,String tenDichVu,
                     int idMatHang,String maMatHang,String tenMatHang,String donVi,String tenTuTruc,
                     BigDecimal thucTe,BigDecimal daGhiNhan,String trangThai,BigDecimal batBuoc) {
        public BaoCaoDong(java.time.LocalDateTime occurredAt,int serviceOrderId,String serviceCode,String serviceName,
                          int itemId,String itemCode,String itemName,String unit,String cabinetName,
                          BigDecimal actual,BigDecimal posted,String status) {
            this(occurredAt,serviceOrderId,serviceCode,serviceName,itemId,itemCode,itemName,unit,cabinetName,
                    actual,posted,status,actual);
        }
    }

    List<CauHinh> getDinhMucVatTuDichVu(PhanQuyenNguCanh context,int serviceOrderId);
    KetQua<BienNhan> recordTieuHaoDichVu(PhanQuyenNguCanh context,int serviceOrderId,UUID operationKey,
                            List<SoLuongThucTe> actualQuantities,String reason);
    List<ChoXuLy> getDanhSachTieuHaoDangChoXuLy(PhanQuyenNguCanh context);
    KetQua<BienNhan> xuLyLaiTieuHaoDangCho(PhanQuyenNguCanh context,long consumptionId);
    List<BaoCaoDong> getBaoCaoTieuHaoDichVu(PhanQuyenNguCanh context,java.time.LocalDateTime from,java.time.LocalDateTime until);
}

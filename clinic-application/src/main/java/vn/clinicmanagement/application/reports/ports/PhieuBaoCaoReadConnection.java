package vn.clinicmanagement.application.reports.ports;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Read-only ticket register. Date range is [from, toExclusive). */
public interface PhieuBaoCaoReadConnection {
    enum Loai {
        KHAM_BENH("Phiếu khám"),LICH_HEN("Phiếu hẹn khám"),HOA_DON("Hóa đơn viện phí"),
        DON_THUOC("Đơn thuốc"),CHI_DINH("Phiếu chỉ định CLS"),
        PHIEU_THU("Phiếu thu tiền"),PHIEU_HOAN_TRA("Phiếu hoàn tiền");
        private final String tieuDeThanhVien;Loai(String title){this.tieuDeThanhVien=title;}public String title(){return tieuDeThanhVien;}
    }
    record TruyVan(LocalDateTime tuNgay,LocalDateTime denNgayKhongBaoGom,int idCoSo,Integer idKhoa){
        public TruyVan {Objects.requireNonNull(tuNgay);Objects.requireNonNull(denNgayKhongBaoGom);if(!tuNgay.isBefore(denNgayKhongBaoGom))throw new IllegalArgumentException("Từ ngày phải trước đến ngày.");if(idCoSo<=0)throw new IllegalArgumentException("Chưa xác định cơ sở làm việc.");}
    }
    record Phieu(Loai loai,int id,int idLuotKham,String ma,LocalDateTime ngay,String trangThai,String maBenhNhan,
            String tenBenhNhan,String soDienThoai,String khoa,String nguoiTao,BigDecimal soTien,BigDecimal daThanhToan,
            Map<String,String> chiTiet){
        public Phieu{Objects.requireNonNull(loai);chiTiet=chiTiet==null?Map.of():Map.copyOf(chiTiet);}
        public String key(){return loai.name()+":"+id;}
    }
    record PhieuTaiChinhIn(Phieu phieu, String tenCoSo) {
        public PhieuTaiChinhIn {
            Objects.requireNonNull(phieu);
            Objects.requireNonNull(tenCoSo);
        }
    }

    default Optional<PhieuTaiChinhIn> timPhieuTaiChinhTheoLoai(Loai type, int id, int facilityId, Integer departmentId) {
        return Optional.empty();
    }

    List<Phieu> taiDuLieuBaoCao(TruyVan query);
    default List<Phieu> taiDuLieuBaoCao(TruyVan query,Loai type){return taiDuLieuBaoCao(query).stream().filter(row->row.loai()==type).toList();}
}

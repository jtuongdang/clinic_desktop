package vn.clinicmanagement.application.cls.record;

import java.time.LocalDateTime;

public record RecordDichVuKetQuaBienNhan(
        int idChiDinh,
        int idLuotKham,
        String trangThai,
        int nguoiThucHien,
        int soKetQua,
        LocalDateTime thoiDiemThucHien,
        LocalDateTime thoiDiemTra,
        String trangThaiTieuHao
) {
    public RecordDichVuKetQuaBienNhan(int orderId,int visitId,String status,int performedBy,int resultItemCount,
                                      LocalDateTime performedAt,LocalDateTime returnedAt){
        this(orderId,visitId,status,performedBy,resultItemCount,performedAt,returnedAt,"NOT_CONFIGURED");
    }
}

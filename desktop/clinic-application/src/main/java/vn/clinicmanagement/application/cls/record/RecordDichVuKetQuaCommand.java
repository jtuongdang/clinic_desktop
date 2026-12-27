package vn.clinicmanagement.application.cls.record;

import vn.clinicmanagement.application.inventory.interfaces.ITieuHaoDichVuRepository;

import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.ICommand;

import java.util.List;
import java.util.UUID;

public record RecordDichVuKetQuaCommand(
        int idChiDinh,
        String tomTatKetQua,
        String ketLuan,
        String duongDanTepHinhAnhDinhKem,
        List<XetNghiemKetQuaMatHangDauVao> cacKetQua,
        PhanQuyenNguCanh nguCanhPhien,
        KiemToanTacNhanNguCanh nguCanhTacNhanKiemToan,
        List<ITieuHaoDichVuRepository.SoLuongThucTe> soLuongTieuHaoThucTe,
        UUID maThaoTacTieuHao,
        boolean duyetCuoi
) implements ICommand<RecordDichVuKetQuaBienNhan> {
    public RecordDichVuKetQuaCommand(int orderId,String resultSummary,String conclusion,String imageAttachmentUrls,
                                     List<XetNghiemKetQuaMatHangDauVao> resultItems,PhanQuyenNguCanh sessionContext,
                                     KiemToanTacNhanNguCanh auditActorContext){
        this(orderId,resultSummary,conclusion,imageAttachmentUrls,resultItems,sessionContext,auditActorContext,List.of(),UUID.randomUUID(),true);
    }
    public RecordDichVuKetQuaCommand(int orderId,String resultSummary,String conclusion,String imageAttachmentUrls,
                                     List<XetNghiemKetQuaMatHangDauVao> resultItems,PhanQuyenNguCanh sessionContext,
                                     KiemToanTacNhanNguCanh auditActorContext,
                                     List<ITieuHaoDichVuRepository.SoLuongThucTe> actualConsumption,
                                     UUID consumptionOperationKey){
        this(orderId,resultSummary,conclusion,imageAttachmentUrls,resultItems,sessionContext,auditActorContext,actualConsumption,consumptionOperationKey,true);
    }
    public RecordDichVuKetQuaCommand {
        soLuongTieuHaoThucTe=soLuongTieuHaoThucTe==null?List.of():List.copyOf(soLuongTieuHaoThucTe);
        maThaoTacTieuHao=maThaoTacTieuHao==null?UUID.randomUUID():maThaoTacTieuHao;
    }
}

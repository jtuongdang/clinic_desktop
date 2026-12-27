package vn.clinicmanagement.application.cabinet;

import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class DeXuatNhapBuTuTruc {
    private DeXuatNhapBuTuTruc() {}

    public static List<DongYeuCau> allocate(Map<Integer, BigDecimal> requestedByItem,
                                           Map<Integer, List<NhuCauBu>> demandByItem) {
        return requestedByItem.entrySet().stream().map(entry -> {
            BigDecimal remaining = entry.getValue();
            List<ClaimNhuCau> cacYeuCauChiTra = new ArrayList<>();
            for (var nhuCau : demandByItem.getOrDefault(entry.getKey(), List.of())) {
                if (remaining.signum() <= 0) break;
                BigDecimal yeuCauChiTra = remaining.min(nhuCau.soLuongKhaDung());
                if (yeuCauChiTra.signum() > 0) {
                    cacYeuCauChiTra.add(new ClaimNhuCau(nhuCau.id(), yeuCauChiTra));
                    remaining = remaining.subtract(yeuCauChiTra);
                }
            }
            return new DongYeuCau(entry.getKey(), entry.getValue(), cacYeuCauChiTra);
        }).toList();
    }

    public static List<BigDecimal> suggest(Map<Integer, DinhMucTuTruc> parByItem,
                                           Map<Integer, BigDecimal> cabinetStockByItem, List<Lo> batches) {
        Map<Integer, BigDecimal> conLaiTheoPhanTu = new HashMap<>();
        for (var phanTu : parByItem.values()) {
            BigDecimal hienTai = cabinetStockByItem.getOrDefault(phanTu.idMatHang(), BigDecimal.ZERO);
            BigDecimal can = phanTu.mucTieu().subtract(hienTai).max(BigDecimal.ZERO)
                    .min(phanTu.toiDa().subtract(hienTai).max(BigDecimal.ZERO));
            if (can.signum() > 0) conLaiTheoPhanTu.put(phanTu.idMatHang(), can);
        }
        List<BigDecimal> cacSoLuong = new ArrayList<>(batches.size());
        for (Lo lo : batches) {
            BigDecimal remaining = conLaiTheoPhanTu.getOrDefault(lo.idMatHang(), BigDecimal.ZERO);
            BigDecimal goiY = remaining.min(lo.soLuong());
            cacSoLuong.add(goiY);
            conLaiTheoPhanTu.put(lo.idMatHang(), remaining.subtract(goiY));
        }
        return cacSoLuong;
    }
}

package vn.clinicmanagement.application.inventory;

import vn.clinicmanagement.application.inventory.TuTrucCongKetNoi.*;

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
            List<ClaimNhuCau> claims = new ArrayList<>();
            for (var demand : demandByItem.getOrDefault(entry.getKey(), List.of())) {
                if (remaining.signum() <= 0) break;
                BigDecimal claim = remaining.min(demand.quantityAvailable());
                if (claim.signum() > 0) {
                    claims.add(new ClaimNhuCau(demand.id(), claim));
                    remaining = remaining.subtract(claim);
                }
            }
            return new DongYeuCau(entry.getKey(), entry.getValue(), claims);
        }).toList();
    }

    public static List<BigDecimal> suggest(Map<Integer, DinhMucTuTruc> parByItem,
                                           Map<Integer, BigDecimal> cabinetStockByItem, List<Lo> batches) {
        Map<Integer, BigDecimal> remainingByItem = new HashMap<>();
        for (var item : parByItem.values()) {
            BigDecimal current = cabinetStockByItem.getOrDefault(item.itemId(), BigDecimal.ZERO);
            BigDecimal need = item.target().subtract(current).max(BigDecimal.ZERO)
                    .min(item.maximum().subtract(current).max(BigDecimal.ZERO));
            if (need.signum() > 0) remainingByItem.put(item.itemId(), need);
        }
        List<BigDecimal> quantities = new ArrayList<>(batches.size());
        for (Lo lot : batches) {
            BigDecimal remaining = remainingByItem.getOrDefault(lot.itemId(), BigDecimal.ZERO);
            BigDecimal suggestion = remaining.min(lot.quantity());
            quantities.add(suggestion);
            remainingByItem.put(lot.itemId(), remaining.subtract(suggestion));
        }
        return quantities;
    }
}

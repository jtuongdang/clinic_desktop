package vn.clinicmanagement.desktop.modules.cabinet.dialogs;

import vn.clinicmanagement.application.cabinet.TuTrucConnection.TonTheoLo;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;

/** Các lựa chọn thực sự áp dụng lên dữ liệu báo cáo. */
public record TuTrucBaoCaoTuyChon(LocalDateTime from, LocalDateTime until,
                                 boolean mergeByCode, int stockFilter, boolean issuedQuantity) {
    public TuTrucBaoCaoTuyChon {
        if (from == null || until == null || !from.isBefore(until)) {
            throw new IllegalArgumentException("Thời gian bắt đầu phải trước thời gian kết thúc.");
        }
    }

    static LocalDateTime[] period(int mode, LocalDateTime from, LocalDateTime through,
                                  int year, int monthOrQuarter) {
        if (mode == 0) {
            if (from.isAfter(through)) throw new IllegalArgumentException("Từ ngày phải trước hoặc bằng đến ngày.");
            return new LocalDateTime[]{from, through.plusMinutes(1)};
        }
        int month = mode == 1 ? monthOrQuarter : (monthOrQuarter - 1) * 3 + 1;
        LocalDate start = LocalDate.of(year, month, 1);
        return new LocalDateTime[]{start.atStartOfDay(), start.plusMonths(mode == 1 ? 1 : 3).atStartOfDay()};
    }

    List<TonTheoLo> balances(List<TonTheoLo> source) {
        List<TonTheoLo> rows = source;
        if (mergeByCode) {
            var byCode = new LinkedHashMap<Integer, TonTheoLo>();
            for (var row : source) {
                byCode.merge(row.itemId(), row, (a, b) -> new TonTheoLo(a.itemId(), a.code(), a.name(),
                        a.unit(), "", null, a.opening().add(b.opening()), a.received().add(b.received()),
                        a.issued().add(b.issued()), a.ending().add(b.ending())));
            }
            rows = byCode.values().stream().map(row -> new TonTheoLo(row.itemId(), row.code(), row.name(),
                    row.unit(), "", null, row.opening(), row.received(), row.issued(), row.ending())).toList();
        }
        return rows.stream().filter(row -> switch (stockFilter) {
            case 1 -> row.received().signum() != 0 || row.issued().signum() != 0;
            case 2 -> row.received().add(row.issued()).signum() != 0;
            case 3 -> row.opening().signum() != 0 || row.received().signum() != 0
                    || row.issued().signum() != 0 || row.ending().signum() != 0;
            default -> true;
        }).toList();
    }
}

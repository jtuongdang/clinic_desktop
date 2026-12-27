package vn.clinicmanagement.desktop.modules.cabinet.dialogs;

import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.TonTheoLo;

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
        int thang = mode == 1 ? monthOrQuarter : (monthOrQuarter - 1) * 3 + 1;
        LocalDate batDau = LocalDate.of(year, thang, 1);
        return new LocalDateTime[]{batDau.atStartOfDay(), batDau.plusMonths(mode == 1 ? 1 : 3).atStartOfDay()};
    }

    List<TonTheoLo> balances(List<TonTheoLo> source) {
        List<TonTheoLo> cacDong = source;
        if (mergeByCode) {
            var maTheo = new LinkedHashMap<Integer, TonTheoLo>();
            for (var dong : source) {
                maTheo.merge(dong.idMatHang(), dong, (a, b) -> new TonTheoLo(a.idMatHang(), a.ma(), a.ten(),
                        a.donVi(), "", null, a.tonDauKy().add(b.tonDauKy()), a.daNhan().add(b.daNhan()),
                        a.daXuat().add(b.daXuat()), a.ketThuc().add(b.ketThuc())));
            }
            cacDong = maTheo.values().stream().map(row -> new TonTheoLo(row.idMatHang(), row.ma(), row.ten(),
                    row.donVi(), "", null, row.tonDauKy(), row.daNhan(), row.daXuat(), row.ketThuc())).toList();
        }
        return cacDong.stream().filter(row -> switch (stockFilter) {
            case 1 -> row.daNhan().signum() != 0 || row.daXuat().signum() != 0;
            case 2 -> row.daNhan().add(row.daXuat()).signum() != 0;
            case 3 -> row.tonDauKy().signum() != 0 || row.daNhan().signum() != 0
                    || row.daXuat().signum() != 0 || row.ketThuc().signum() != 0;
            default -> true;
        }).toList();
    }
}

package vn.clinicmanagement.application.attendance.get;

import vn.clinicmanagement.application.attendance.dto.ChamCongRecordDTO;
import vn.clinicmanagement.application.attendance.ports.ChamCongRepository;
import vn.clinicmanagement.application.attendance.dto.ChamCongTongHopDTO;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.QueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.attendance.CaTruc;
import vn.clinicmanagement.domain.attendance.ChamCong;
import vn.clinicmanagement.domain.attendance.LichLamViec;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Xử lý truy vấn tổng hợp và chi tiết chấm công của nhân viên theo khoảng thời gian hoặc kỳ làm việc.
 */
public final class GetChamCongTheoKyHandler implements QueryHandler<GetChamCongTheoKyQuery, ChamCongTongHopDTO> {

    private static final Set<String> CAC_VAI_TRO_QUAN_LY_DUOC_PHEP = Set.of(
            "ADMIN", "HR_ADMIN", "MANAGER", "ACCOUNTANT", "DIRECTOR"
    );

    private final ChamCongRepository khoLuuTruThanhVien;

    public GetChamCongTheoKyHandler(ChamCongRepository repository) {
        this.khoLuuTruThanhVien = Objects.requireNonNull(repository, "repository");
    }

    @Override
    public KetQua<ChamCongTongHopDTO> handle(GetChamCongTheoKyQuery query) {
        if (query == null) {
            return KetQua.failure("VALIDATION_ERROR", "Truy vấn chấm công không được để trống.");
        }

        if (query.idNhanVien() <= 0) {
            return KetQua.failure("INVALID_EMPLOYEE", "Mã nhân viên không hợp lệ.");
        }

        // 1. Phân quyền: Nhân viên được xem chấm công của chính mình, quản lý được xem toàn bộ
        PhanQuyenNguCanh auth = query.nguCanhPhanQuyen();
        if (auth != null) {
            boolean laBanThan = auth.idNhanVien() == query.idNhanVien();
            boolean laBoQuanLy = auth.maVaiTro() != null
                    && CAC_VAI_TRO_QUAN_LY_DUOC_PHEP.contains(auth.maVaiTro().trim().toUpperCase(Locale.ROOT));
            if (!laBanThan && !laBoQuanLy) {
                return KetQua.failure("AUTHORIZATION_DENIED", "Không có quyền tra cứu chấm công của nhân viên khác.");
            }
        }

        // 2. Xác thực khoảng ngày
        LocalDate tuNgay = query.ngayBatDau() != null ? query.ngayBatDau() : LocalDate.now().withDayOfMonth(1);
        LocalDate denNgay = query.ngayKetThuc() != null ? query.ngayKetThuc() : LocalDate.now();
        if (denNgay.isBefore(tuNgay)) {
            return KetQua.failure("INVALID_DATE_RANGE", "Ngày kết thúc không thể trước ngày bắt đầu.");
        }

        // 3. Tải danh sách lịch làm việc và danh sách chấm công
        List<LichLamViec> cacLichLamViec = khoLuuTruThanhVien.layLichLamViecCuaNhanVienTheoKhoangNgay(query.idNhanVien(), tuNgay, denNgay);
        List<ChamCong> cacLuotChamCong = khoLuuTruThanhVien.layChamCongCuaNhanVienTheoKhoangNgay(query.idNhanVien(), tuNgay, denNgay);

        Map<Integer, LichLamViec> anhXaLichLamViec = cacLichLamViec.stream()
                .filter(s -> s.getId() != null)
                .collect(Collectors.toMap(LichLamViec::getId, Function.identity(), (a, b) -> a));

        int tongDaXepLichCacCaTruc = cacLichLamViec.size();
        int cacCaDaChamCong = 0;
        BigDecimal soGioTongLamViec = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal tongSoGioDiMuon = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal soGioTongSomRoi = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        int soLuongMuon = 0;
        int soLuongSomRoi = 0;

        List<ChamCongRecordDTO> cacBanGhi = new ArrayList<>();

        for (ChamCong att : cacLuotChamCong) {
            if (att.getThoiGianCheckIn() != null) {
                cacCaDaChamCong++;
            }

            if (att.getSoGioLam() != null) {
                soGioTongLamViec = soGioTongLamViec.add(att.getSoGioLam());
            }

            if (att.getSoGioDiMuon() != null && att.getSoGioDiMuon().compareTo(BigDecimal.ZERO) > 0) {
                tongSoGioDiMuon = tongSoGioDiMuon.add(att.getSoGioDiMuon());
                soLuongMuon++;
            }

            if (att.getSoGioVeSom() != null && att.getSoGioVeSom().compareTo(BigDecimal.ZERO) > 0) {
                soGioTongSomRoi = soGioTongSomRoi.add(att.getSoGioVeSom());
                soLuongSomRoi++;
            }

            LichLamViec sch = anhXaLichLamViec.get(att.getMaLichLamViec());
            if (sch == null) {
                sch = khoLuuTruThanhVien.layLichLamViecTheoMa(att.getMaLichLamViec()).orElse(null);
            }

            int maCaTruc = 0;
            String tenCaTruc = "";
            LocalDate ngayLamViec = null;

            if (sch != null) {
                maCaTruc = sch.getMaCaTruc();
                ngayLamViec = sch.getNgayLamViec();
                Optional<CaTruc> caTrucTuyChon = khoLuuTruThanhVien.layCaTrucTheoMa(sch.getMaCaTruc());
                if (caTrucTuyChon.isPresent()) {
                    tenCaTruc = caTrucTuyChon.get().getTenCa();
                }
            }

            cacBanGhi.add(new ChamCongRecordDTO(
                    att.getId() != null ? att.getId() : 0,
                    att.getMaLichLamViec(),
                    maCaTruc,
                    tenCaTruc,
                    ngayLamViec,
                    att.getThoiGianCheckIn(),
                    att.getThoiGianCheckOut(),
                    att.getSoGioLam() != null ? att.getSoGioLam() : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                    att.getSoGioDiMuon() != null ? att.getSoGioDiMuon() : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                    att.getSoGioVeSom() != null ? att.getSoGioVeSom() : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                    att.getTrangThai()
            ));
        }

        // Sắp xếp các bản ghi theo ngày làm việc hoặc thời gian check-in
        cacBanGhi.sort(Comparator.comparing(
                ChamCongRecordDTO::gioVao,
                Comparator.nullsLast(Comparator.naturalOrder())
        ));

        ChamCongTongHopDTO tongHop = new ChamCongTongHopDTO(
                query.idNhanVien(),
                tuNgay,
                denNgay,
                tongDaXepLichCacCaTruc,
                cacCaDaChamCong,
                soGioTongLamViec,
                tongSoGioDiMuon,
                soGioTongSomRoi,
                soLuongMuon,
                soLuongSomRoi,
                cacBanGhi
        );

        return KetQua.success(tongHop);
    }
}

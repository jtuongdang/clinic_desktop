package vn.clinicmanagement.application.attendance.get;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.attendance.dto.ChamCongRecordDTO;
import vn.clinicmanagement.domain.attendance.repository.IChamCongRepository;
import vn.clinicmanagement.application.attendance.dto.ChamCongTongHopDTO;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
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
public final class GetChamCongTheoKyHandler extends BoXuLyCoPhanQuyen implements IQueryHandler<GetChamCongTheoKyQuery, ChamCongTongHopDTO> {

    private final IChamCongRepository khoLuuTruThanhVien;

    public GetChamCongTheoKyHandler(IChamCongRepository repository) {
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
        if (!phienHopLe(auth)) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Phiên làm việc không hợp lệ.");
        }
        if (auth != null) {
            boolean laBanThan = auth.idNhanVien() == query.idNhanVien();
            boolean coQuyenCaNhan = laBanThan && phamViDuLieu(auth, "NHAN_SU", HanhDongQuyen.XEM_DU_LIEU_CA_NHAN).isPresent();
            boolean coQuyenQuanLy = phamViDuLieu(auth, "NHAN_SU", HanhDongQuyen.QUAN_LY_CHAM_CONG).isPresent();
            if (!coQuyenCaNhan && !coQuyenQuanLy) {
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
        List<LichLamViec> cacLichLamViec = khoLuuTruThanhVien.getLichLamViecCuaNhanVienTheoKhoangNgay(query.idNhanVien(), tuNgay, denNgay);
        List<ChamCong> cacLuotChamCong = khoLuuTruThanhVien.getChamCongCuaNhanVienTheoKhoangNgay(query.idNhanVien(), tuNgay, denNgay);

        Map<Integer, LichLamViec> anhXaLichLamViec = cacLichLamViec.stream()
                .filter(s -> s.getId() != null && !s.isDeleted()
                        && s.getMaCoSo() == auth.idCoSo() && s.getMaNhanVien() == query.idNhanVien())
                .collect(Collectors.toMap(LichLamViec::getId, Function.identity(), (a, b) -> a));

        int tongDaXepLichCacCaTruc = anhXaLichLamViec.size();
        int cacCaDaChamCong = 0;
        BigDecimal soGioTongLamViec = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal tongSoGioDiMuon = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal soGioTongSomRoi = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        int soLuongMuon = 0;
        int soLuongSomRoi = 0;

        List<ChamCongRecordDTO> cacBanGhi = new ArrayList<>();

        for (ChamCong att : cacLuotChamCong) {
            if (att == null || att.isDeleted()) continue;
            LichLamViec sch = anhXaLichLamViec.get(att.getMaLichLamViec());
            if (sch == null) continue;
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

            int maCaTruc = 0;
            String tenCaTruc = "";
            LocalDate ngayLamViec = null;

            if (sch != null) {
                maCaTruc = sch.getMaCaTruc();
                ngayLamViec = sch.getNgayLamViec();
                Optional<CaTruc> caTrucTuyChon = khoLuuTruThanhVien.getCaTrucTheoMa(sch.getMaCaTruc());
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

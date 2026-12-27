package vn.clinicmanagement.application.payroll.get;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.payroll.dto.TienLuongDongDTO;
import vn.clinicmanagement.domain.payroll.repository.ITienLuongRepository;
import vn.clinicmanagement.application.payroll.dto.TienLuongTongHopDTO;

import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.payroll.BangLuong;
import vn.clinicmanagement.domain.payroll.KyLuong;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class GetTienLuongTheoKyHandler extends BoXuLyCoPhanQuyen
        implements IQueryHandler<GetTienLuongTheoKyQuery, TienLuongTongHopDTO> {

    private final ITienLuongRepository bangLuongKhoLuuTru;

    public GetTienLuongTheoKyHandler(ITienLuongRepository payrollRepository) {
        this.bangLuongKhoLuuTru = Objects.requireNonNull(payrollRepository, "payrollRepository");
    }

    @Override
    public KetQua<TienLuongTongHopDTO> handle(GetTienLuongTheoKyQuery query) {
        if (query == null) {
            return KetQua.failure("VALIDATION_ERROR", "Truy vấn bảng lương không được để trống.");
        }
        if (!duocPhep(query.nguCanhPhanQuyen(), "NHAN_SU", HanhDongQuyen.XEM_LUONG)) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Không có quyền xem bảng lương.");
        }
        boolean byId = query.idKyLuong() != null;
        boolean theoThangNam = query.thang() != null && query.nam() != null;
        if ((byId && (query.thang() != null || query.nam() != null))
                || (!byId && !theoThangNam)) {
            return KetQua.failure("INVALID_PAYROLL_PERIOD_QUERY",
                    "Cần cung cấp mã kỳ lương hoặc đồng thời tháng và năm.");
        }
        if (byId && query.idKyLuong() <= 0) {
            return KetQua.failure("INVALID_PAYROLL_PERIOD", "Mã kỳ lương không hợp lệ.");
        }
        if (theoThangNam && (query.thang() < 1 || query.thang() > 12 || query.nam() <= 0)) {
            return KetQua.failure("INVALID_PAYROLL_PERIOD", "Tháng hoặc năm không hợp lệ.");
        }

        Optional<KyLuong> kyLuongTimDuoc = byId
                ? bangLuongKhoLuuTru.getKyLuongTheoMa(query.idKyLuong())
                : bangLuongKhoLuuTru.getKyLuongTheoThangNam(query.thang(), query.nam());
        if (kyLuongTimDuoc.isEmpty()) {
            return KetQua.failure("PAYROLL_PERIOD_NOT_FOUND", "Không tìm thấy kỳ lương.");
        }
        KyLuong ky = kyLuongTimDuoc.get();
        List<BangLuong> cacBangLuong = bangLuongKhoLuuTru.getBangLuongTheoMaKyLuong(ky.getId());
        if (cacBangLuong == null) {
            return KetQua.failure("PAYROLL_READ_FAILED", "Không thể đọc bảng lương của kỳ.");
        }

        List<TienLuongDongDTO> cacDongChiTiet = new ArrayList<>();
        BigDecimal tong = BigDecimal.ZERO;
        for (BangLuong bangLuong : cacBangLuong) {
            if (bangLuong == null) {
                return KetQua.failure("PAYROLL_READ_FAILED", "Bảng lương chứa dòng dữ liệu không hợp lệ.");
            }
            BigDecimal thucLinhLuong = bangLuong.getThucLinh();
            if (thucLinhLuong == null) {
                return KetQua.failure("PAYROLL_READ_FAILED", "Dòng bảng lương thiếu số tiền thực lĩnh.");
            }
            cacDongChiTiet.add(new TienLuongDongDTO(
                    bangLuong.getId() != null ? bangLuong.getId() : 0,
                    bangLuong.getMaNhanVien(),
                    bangLuong.getLuongCoBan(),
                    bangLuong.getHeSoLuong(),
                    bangLuong.getTongPhuCap(),
                    bangLuong.getTongThuLaoKham(),
                    bangLuong.getTongKhauTru(),
                    thucLinhLuong));
            tong = tong.add(thucLinhLuong);
        }
        return KetQua.success(new TienLuongTongHopDTO(
                ky.getId(),
                ky.getTenKy(),
                ky.getThang(),
                ky.getNam(),
                ky.isDaChot(),
                cacDongChiTiet,
                tong));
    }
}

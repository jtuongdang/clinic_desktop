package vn.clinicmanagement.application.billing.get;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.billing.dto.HoaDonDTO;
import vn.clinicmanagement.application.billing.dto.AnhXaHoaDonDTO;
import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository;
import vn.clinicmanagement.application.billing.interfaces.IThongTinVienPhiTheoLuotKhamRepository.HoaDonDaTai;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.support.GhiNhatKyKiemToan;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class GetHoaDonTheoLuotKhamHandler extends BoXuLyCoPhanQuyen implements IQueryHandler<GetHoaDonTheoLuotKhamQuery, HoaDonDTO> {


    private final IHoaDonRepository hoaDonKhoLuuTruThanhVien2;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;
    private final ILuotKhamRepository luotKham;

    public GetHoaDonTheoLuotKhamHandler(IHoaDonRepository invoiceRepository, ILuotKhamRepository visits,
                                       IKiemToanWriteRepository auditWritePort) {
        this.luotKham = Objects.requireNonNull(visits);
        this.hoaDonKhoLuuTruThanhVien2 = Objects.requireNonNull(invoiceRepository, "invoiceRepository");
        this.congGhiKiemToanThanhVien = Objects.requireNonNull(auditWritePort, "auditWritePort");
    }

    private boolean trongPhamVi(int idLuotKham, PhanQuyenNguCanh auth, PhamViDuLieu phamVi) {
        return luotKham.findTheoId(idLuotKham).filter(luot -> !luot.isDeleted()
                && luot.getMaCoSo() == auth.idCoSo()
                && switch (phamVi) {
                    case CO_SO -> true;
                    case KHOA_PHONG -> luot.getMaKhoa() == auth.idKhoa();
                    case PHAN_CONG -> Objects.equals(luot.getMaBacSi(), auth.idNhanVien());
                    default -> false;
                }).isPresent();
    }

    public boolean coQuyenXemLuotKham(int idLuotKham, PhanQuyenNguCanh auth) {
        return phamViDuLieu(auth, "VIEN_PHI", HanhDongQuyen.XEM_HOA_DON)
                .filter(phamVi -> trongPhamVi(idLuotKham, auth, phamVi)).isPresent();
    }

    /** Tai toi da 100 luot sau mot lan kiem tra quyen, giu nhat ky tung hoa don. */
    public KetQua<Optional<List<HoaDonDaTai>>>
            taiDanhSach(List<Integer> cacMaLuotKham, PhanQuyenNguCanh auth,
                        KiemToanTacNhanNguCanh actor,
                        IThongTinVienPhiTheoLuotKhamRepository khoDoc) {
        if (cacMaLuotKham == null || cacMaLuotKham.size() > 100
                || cacMaLuotKham.stream().anyMatch(id -> id == null || id <= 0)) {
            return KetQua.failure("INVALID_VISIT", "Danh sách lượt khám không hợp lệ.");
        }
        var phamVi = phamViDuLieu(auth, "VIEN_PHI", HanhDongQuyen.XEM_HOA_DON);
        if (phamVi.isEmpty() || !Set.of(PhamViDuLieu.CO_SO, PhamViDuLieu.KHOA_PHONG,
                PhamViDuLieu.PHAN_CONG).contains(phamVi.get())) {
            GhiNhatKyKiemToan.appendIndependentOptional(congGhiKiemToanThanhVien, actor,
                    KiemToanHanhDongMa.CATALOG_VIEW, KiemToanTaiNguyenLoai.INVOICE, 0,
                    KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN);
            return KetQua.failure("AUTHORIZATION_DENIED", "Tài khoản không có quyền xem thông tin hóa đơn.");
        }
        if (khoDoc == null) return KetQua.success(Optional.empty());
        var cacMa = cacMaLuotKham.stream().distinct().toList();
        var ketQua = khoDoc.taiNhieuHoaDon(cacMa, auth.idCoSo(),
                phamVi.get() == PhamViDuLieu.KHOA_PHONG ? auth.idKhoa() : null,
                phamVi.get() == PhamViDuLieu.PHAN_CONG ? auth.idNhanVien() : null);
        if (ketQua.isEmpty()) return KetQua.success(Optional.empty());
        var cacHoaDon = List.copyOf(ketQua.get());
        if (cacHoaDon.stream().anyMatch(row -> row.hoaDon() == null
                || row.hoaDon().idCoSo() != auth.idCoSo()
                || !cacMa.contains(row.hoaDon().idLuotKham()))) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Hóa đơn nằm ngoài phạm vi được yêu cầu.");
        }
        if (actor != null) {
            congGhiKiemToanThanhVien.recordNhieuDocLap(cacHoaDon.stream().map(row ->
                    GhiNhatKyKiemToan.buildEntry(null, actor, KiemToanHanhDongMa.CATALOG_VIEW,
                            KiemToanTaiNguyenLoai.INVOICE, row.hoaDon().id(), KiemToanKetQua.SUCCESS, null))
                    .toList());
        }
        return KetQua.success(Optional.of(cacHoaDon));
    }

    @Override
    public KetQua<HoaDonDTO> handle(GetHoaDonTheoLuotKhamQuery query) {
        if (query == null) {
            return KetQua.failure("VALIDATION_ERROR", "Truy vấn hóa đơn không được để trống.");
        }

        // 1. Phân quyền
        PhanQuyenNguCanh auth = query.nguCanhPhanQuyen();
        var phamVi = phamViDuLieu(auth, "VIEN_PHI", HanhDongQuyen.XEM_HOA_DON);
        if (phamVi.isEmpty() || (phamVi.get() != PhamViDuLieu.CO_SO && !trongPhamVi(query.idLuotKham(), auth, phamVi.get()))) {
            GhiNhatKyKiemToan.appendIndependentOptional(congGhiKiemToanThanhVien, query.nguCanhTacNhanKiemToan(),
                    KiemToanHanhDongMa.CATALOG_VIEW, KiemToanTaiNguyenLoai.INVOICE, 0,
                    KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN);
            return KetQua.failure("AUTHORIZATION_DENIED", "Tài khoản không có quyền xem thông tin hóa đơn.");
        }

        if (query.idLuotKham() <= 0) {
            return KetQua.failure("INVALID_VISIT", "Mã lượt khám không hợp lệ.");
        }

        // 2. Tra cứu hóa đơn
        Optional<HoaDon> hoaDonTuyChon = hoaDonKhoLuuTruThanhVien2.getHoaDonTheoLuotKham(query.idLuotKham());
        if (hoaDonTuyChon.isEmpty()) {
            return KetQua.failure("INVOICE_NOT_FOUND", "Không tìm thấy hóa đơn cho lượt khám: " + query.idLuotKham());
        }

        HoaDon hoaDon = hoaDonTuyChon.get();
        if (hoaDon.getMaCoSo() != auth.idCoSo()) {
            return KetQua.failure("AUTHORIZATION_DENIED", "Hóa đơn không thuộc cơ sở hiện tại.");
        }
        int maHoaDon = hoaDon.getId() != null ? hoaDon.getId() : 0;

        HoaDonDTO dto = AnhXaHoaDonDTO.chuyen(
                hoaDon, hoaDonKhoLuuTruThanhVien2.getPhieuThuTheoHoaDon(maHoaDon),
                hoaDonKhoLuuTruThanhVien2.getPhieuHoanTraTheoHoaDon(maHoaDon));

        GhiNhatKyKiemToan.appendIndependentOptional(congGhiKiemToanThanhVien, query.nguCanhTacNhanKiemToan(),
                KiemToanHanhDongMa.CATALOG_VIEW, KiemToanTaiNguyenLoai.INVOICE, maHoaDon,
                KiemToanKetQua.SUCCESS, null);
        return KetQua.success(dto);
    }
}

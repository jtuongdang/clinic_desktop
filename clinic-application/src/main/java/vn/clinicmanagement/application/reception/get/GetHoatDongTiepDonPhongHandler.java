package vn.clinicmanagement.application.reception.get;

import vn.clinicmanagement.application.reception.audit.TiepDonReadKiemToan;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.repositories.IPhongKhamRepository;

import java.util.List;

/** Đọc danh sách chọn phòng đang hoạt động sau khi kiểm tra quyền. */
public final class GetHoatDongTiepDonPhongHandler
        implements IQueryHandler<GetHoatDongTiepDonPhongQuery, List<PhongKham>> {
    private final IPhongKhamRepository cacPhongThanhVien;
    private final PhanQuyenDichVu phanQuyenThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;

    public GetHoatDongTiepDonPhongHandler(IPhongKhamRepository rooms, PhanQuyenDichVu authorization,
                                          IKiemToanWriteRepository audit) {
        this.cacPhongThanhVien = rooms;
        this.phanQuyenThanhVien = authorization;
        this.kiemToanThanhVien = audit;
    }

    @Override
    public KetQua<List<PhongKham>> handle(GetHoatDongTiepDonPhongQuery query) {
        if (query == null) return KetQua.failure("ROOM_CATALOG_FAILED", "Không thể tải danh sách phòng khám.");
        PhanQuyenQuyetDinh quyetDinh = TiepDonReadKiemToan.evaluate(query.nguCanhPhanQuyen(),
                query.nguCanhTacNhanKiemToan(), phanQuyenThanhVien, "DANH_MUC");
        if (!quyetDinh.duocPhep()) {
            TiepDonReadKiemToan.denied(kiemToanThanhVien, query.nguCanhTacNhanKiemToan(), quyetDinh);
            return KetQua.failure("AUTHORIZATION_DENIED", "Không được phép xem danh mục phòng trong phiên hiện tại.");
        }
        try {
            var nguCanh = query.nguCanhPhanQuyen();
            List<PhongKham> ketQua;
            if (TiepDonReadKiemToan.toanCoSo(nguCanh, phanQuyenThanhVien)) {
                ketQua = cacPhongThanhVien.getPhongDangHoatDongTheoCoSo(nguCanh.idCoSo());
            } else {
                ketQua = cacPhongThanhVien.getPhongDangHoatDongTrongPhamVi(nguCanh.idCoSo(), nguCanh.idKhoa());
            }
            TiepDonReadKiemToan.success(kiemToanThanhVien, query.nguCanhTacNhanKiemToan(), KiemToanHanhDongMa.CATALOG_VIEW);
            return KetQua.success(ketQua);
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure("RECEPTION_GET_ACTIVE_ROOMS", "ROOM_CATALOG_FAILED",
                    correlationId(query), ex);
            return KetQua.failure("ROOM_CATALOG_FAILED", "Không thể tải danh sách phòng khám.");
        }
    }

    private static String correlationId(GetHoatDongTiepDonPhongQuery query) {
        return query.nguCanhTacNhanKiemToan() == null || query.nguCanhTacNhanKiemToan().maTuongQuan() == null
                ? null : query.nguCanhTacNhanKiemToan().maTuongQuan().toString();
    }
}

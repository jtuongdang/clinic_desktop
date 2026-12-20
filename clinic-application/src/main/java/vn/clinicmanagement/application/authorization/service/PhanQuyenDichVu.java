package vn.clinicmanagement.application.authorization.service;

import vn.clinicmanagement.application.authorization.model.DaDuyetVaiTroMa;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.application.authorization.interfaces.ITraCuuPhienHoatDong;

import vn.clinicmanagement.application.authorization.model.PhanQuyenQuyetDinh.ReasonCode;

import vn.clinicmanagement.application.common.UngDungThatBaiChanDoanLoi;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.domain.common.enums.MaPhanHeQuyen;
import vn.clinicmanagement.domain.common.enums.PhamViDuLieu;
import vn.clinicmanagement.domain.identity.NhanVien;
import vn.clinicmanagement.domain.identity.NhanVienWorkPhamVi;
import vn.clinicmanagement.domain.identity.VaiTro;
import vn.clinicmanagement.domain.repositories.INhanVienRepository;
import vn.clinicmanagement.domain.repositories.IHeThongRepository;
import vn.clinicmanagement.domain.system.MaTranPhanQuyen;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Cổng ứng dụng mặc định từ chối, dùng để kiểm tra vai trò, phân công, phạm vi và ma trận quyền.
 */
public final class PhanQuyenDichVu {
    private final ITraCuuPhienHoatDong congHoatDongPhienThanhVien;
    private final INhanVienRepository nhanVienKhoLuuTruThanhVien;
    private final IHeThongRepository heThongKhoLuuTruThanhVien;

    /** Khởi tạo bộ kiểm tra bằng nguồn phiên nhân viên và ma trận quyền */
    public PhanQuyenDichVu(ITraCuuPhienHoatDong activeSessionPort,
                                INhanVienRepository employeeRepository,
                                IHeThongRepository systemRepository) {
        this.congHoatDongPhienThanhVien = Objects.requireNonNull(activeSessionPort);
        this.nhanVienKhoLuuTruThanhVien = Objects.requireNonNull(employeeRepository);
        this.heThongKhoLuuTruThanhVien = Objects.requireNonNull(systemRepository);
    }

    /** Đánh giá quyền theo phiên vai trò phân hệ hành động và phạm vi */
    public PhanQuyenQuyetDinh evaluate(PhanQuyenYeuCau request) {
        return evaluate(request, false).quyetDinh();
    }

    /** Trả về phạm vi được cấp để handler áp dụng vào truy vấn hoặc bản ghi đích. */
    public Optional<PhamViDuLieu> getPhamViDuLieu(PhanQuyenNguCanh context, String phanHe, HanhDongQuyen hanhDong) {
        if (context == null) return Optional.empty();
        var ketQua = evaluate(new PhanQuyenYeuCau(context, phanHe, hanhDong, context.idCoSo(), context.idKhoa()), true);
        return Optional.ofNullable(ketQua.phamVi());
    }

    private record QuyenVaPhamVi(PhanQuyenQuyetDinh quyetDinh, PhamViDuLieu phamVi) {
        static QuyenVaPhamVi tuChoi(ReasonCode lyDo) {
            return new QuyenVaPhamVi(PhanQuyenQuyetDinh.deny(lyDo), null);
        }
    }

    private QuyenVaPhamVi evaluate(PhanQuyenYeuCau request, boolean handlerApDungPhamVi) {
        // INVALID_REQUEST yêu cầu thiếu hoặc có dữ liệu không hợp lệ
        if (request == null) return QuyenVaPhamVi.tuChoi(ReasonCode.INVALID_REQUEST);
        PhanQuyenNguCanh nguCanh = request.nguCanh();
        if (nguCanh == null || !nguCanh.isValid()) {
            // INVALID_CONTEXT thông tin phiên hoặc người dùng không hợp lệ
            return QuyenVaPhamVi.tuChoi(ReasonCode.INVALID_CONTEXT);
        }
        if (!DaDuyetVaiTroMa.isAllowed(nguCanh.maVaiTro())) {
            // ROLE_INVALID mã vai trò không được hệ thống chấp nhận
            return QuyenVaPhamVi.tuChoi(ReasonCode.ROLE_INVALID);
        }
        if (request.hanhDong() == null || request.idCoSoDichDen() <= 0 || request.idKhoaDichDen() <= 0) {
            // INVALID_REQUEST thiếu hành động hoặc phạm vi đích không hợp lệ
            return QuyenVaPhamVi.tuChoi(ReasonCode.INVALID_REQUEST);
        }
        String phanHe = MaPhanHeQuyen.chuanHoa(request.maPhanHe());
        if (!request.hanhDong().apDungCho(phanHe)) return QuyenVaPhamVi.tuChoi(ReasonCode.MODULE_INVALID);
        // MODULE_INVALID mã phân hệ trống hoặc không hợp lệ
        if (!MaPhanHeQuyen.isMaChuan(phanHe)) return QuyenVaPhamVi.tuChoi(ReasonCode.MODULE_INVALID);
        if (request.idCoSoDichDen() != nguCanh.idCoSo()
                || (request.idKhoaDichDen() != nguCanh.idKhoa() && !sameCode(nguCanh.maVaiTro(), "ADMIN"))) {
            // TARGET_MISMATCH cơ sở hoặc khoa đích khác với phiên hiện tại
            return QuyenVaPhamVi.tuChoi(ReasonCode.TARGET_MISMATCH);
        }

        try {
            var phanCong = checkPhanCongDangHoatDong(nguCanh);
            // Trả lại kết quả từ chối nếu phiên hoặc phân công không hợp lệ
            if (!phanCong.duocPhep()) return new QuyenVaPhamVi(phanCong, null);

            List<MaTranPhanQuyen> maTran = heThongKhoLuuTruThanhVien.getMaTranQuyenTheoVaiTro(nguCanh.idVaiTro());
            // DEPENDENCY_FAILURE không lấy được ma trận quyền
            if (maTran == null) return QuyenVaPhamVi.tuChoi(ReasonCode.DEPENDENCY_FAILURE);
            List<MaTranPhanQuyen> matches = maTran.stream().filter(permission -> permission != null
                    && !permission.isDeleted()
                    && permission.getMaVaiTro() == nguCanh.idVaiTro()
                    && request.hanhDong() == permission.getHanhDong()
                    && phanHe.equals(MaPhanHeQuyen.chuanHoa(permission.getPhanHe()))).toList();
            // PERMISSION_MISSING vai trò chưa được cấp quyền này
            if (matches.isEmpty()) return QuyenVaPhamVi.tuChoi(ReasonCode.PERMISSION_MISSING);
            // PERMISSION_AMBIGUOUS có nhiều quyền trùng nhau
            if (matches.size() != 1) return QuyenVaPhamVi.tuChoi(ReasonCode.PERMISSION_AMBIGUOUS);
            MaTranPhanQuyen capQuyen = matches.get(0);
            // PERMISSION_DENIED quyền bị tắt hoặc phạm vi chưa được hỗ trợ
            if (!capQuyen.isDuocPhep()) return QuyenVaPhamVi.tuChoi(ReasonCode.PERMISSION_DENIED);
            boolean adminToanCoSo = sameCode(nguCanh.maVaiTro(), "ADMIN");
            var phamVi = adminToanCoSo ? PhamViDuLieu.CO_SO : capQuyen.getPhamViDuLieu();
            if (adminToanCoSo) {
                return new QuyenVaPhamVi(PhanQuyenQuyetDinh.allow(), phamVi);
            }
            if (phamVi == PhamViDuLieu.KHOA_PHONG && !request.hanhDong().hoTroPhamVi(phanHe, phamVi))
                return QuyenVaPhamVi.tuChoi(ReasonCode.PERMISSION_DENIED);
            if (phamVi != PhamViDuLieu.KHOA_PHONG
                    && !((handlerApDungPhamVi || (phamVi == PhamViDuLieu.CO_SO
                    && java.util.Set.of("TRANG_CHU", "DANH_MUC", "HE_THONG", "NHAN_SU", "TIEP_DON", "BENH_NHAN").contains(phanHe)))
                    && request.hanhDong().hoTroPhamVi(phanHe, phamVi))) {
                return QuyenVaPhamVi.tuChoi(ReasonCode.PERMISSION_DENIED);
            }
            // ALLOWED yêu cầu thỏa mãn mọi điều kiện phân quyền
            return new QuyenVaPhamVi(PhanQuyenQuyetDinh.allow(), phamVi);
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure(
                    "AUTHORIZATION_EVALUATE", "DEPENDENCY_FAILURE", UUID.randomUUID().toString(), ex);
            // DEPENDENCY_FAILURE có lỗi khi kiểm tra phiên hoặc quyền
            return QuyenVaPhamVi.tuChoi(ReasonCode.DEPENDENCY_FAILURE);
        }
    }

    /** Kiểm tra phiên và phân công cho luồng có quy tắc vai trò trong nghiệp vụ. */
    public PhanQuyenQuyetDinh evaluateActiveAssignment(PhanQuyenNguCanh context) {
        if (context == null || !context.isValid()) {
            // INVALID_CONTEXT thông tin phiên hoặc người dùng không hợp lệ
            return PhanQuyenQuyetDinh.deny(ReasonCode.INVALID_CONTEXT);
        }
        if (!DaDuyetVaiTroMa.isAllowed(context.maVaiTro())) {
            // ROLE_INVALID mã vai trò không được hệ thống chấp nhận
            return PhanQuyenQuyetDinh.deny(ReasonCode.ROLE_INVALID);
        }
        try {
            // Trả kết quả kiểm tra phiên và phân công
            return checkPhanCongDangHoatDong(context);
        } catch (RuntimeException ex) {
            UngDungThatBaiChanDoanLoi.logUnexpectedFailure(
                    "AUTHORIZATION_EVALUATE", "DEPENDENCY_FAILURE", UUID.randomUUID().toString(), ex);
            // DEPENDENCY_FAILURE có lỗi khi kiểm tra phiên hoặc phân công
            return PhanQuyenQuyetDinh.deny(ReasonCode.DEPENDENCY_FAILURE);
        }
    }

    /** Kiểm tra phiên còn hiệu lực và nhân viên được gán đúng vai trò cùng phạm vi */
    private PhanQuyenQuyetDinh checkPhanCongDangHoatDong(PhanQuyenNguCanh context) {
        Optional<ITraCuuPhienHoatDong.ActiveSession> ketQuaPhien = congHoatDongPhienThanhVien.findPhienDangHoatDong(context.idPhien());
        if (ketQuaPhien == null || ketQuaPhien.isEmpty()) {
            // SESSION_INVALID phiên không tồn tại hoặc không còn hoạt động
            return PhanQuyenQuyetDinh.deny(ReasonCode.SESSION_INVALID);
        }
        ITraCuuPhienHoatDong.ActiveSession phien = ketQuaPhien.get();
        if (!phien.dangHoatDong() || !phien.daMoKhoa() || !phien.chuaHetHan()
                || !Objects.equals(phien.idPhien(), context.idPhien())
                || phien.idNhanVien() != context.idNhanVien()
                || phien.idVaiTro() != context.idVaiTro()
                || !sameCode(phien.maVaiTro(), context.maVaiTro())
                || phien.idCoSo() != context.idCoSo()
                || phien.idKhoa() != context.idKhoa()) {
            // SESSION_INVALID phiên bị khóa hết hạn hoặc sai thông tin
            return PhanQuyenQuyetDinh.deny(ReasonCode.SESSION_INVALID);
        }

        Optional<NhanVien> ketQuaNhanVien = nhanVienKhoLuuTruThanhVien.findTheoId(context.idNhanVien());
        if (ketQuaNhanVien == null || ketQuaNhanVien.isEmpty()) {
            // EMPLOYEE_INVALID không tìm thấy nhân viên trong hệ thống
            return PhanQuyenQuyetDinh.deny(ReasonCode.EMPLOYEE_INVALID);
        }
        NhanVien nhanVien = ketQuaNhanVien.get();
        if (!nhanVien.isHoatDong() || nhanVien.isDeleted()
                || nhanVien.getId() == null || nhanVien.getId() != context.idNhanVien()) {
            // EMPLOYEE_INVALID nhân viên bị ngừng hoạt động hoặc sai mã
            return PhanQuyenQuyetDinh.deny(ReasonCode.EMPLOYEE_INVALID);
        }

        List<VaiTro> cacVaiTro = nhanVienKhoLuuTruThanhVien.getVaiTroDaPhanCong(context.idNhanVien());
        // DEPENDENCY_FAILURE không đọc được vai trò đã phân công
        if (cacVaiTro == null) return PhanQuyenQuyetDinh.deny(ReasonCode.DEPENDENCY_FAILURE);
        long vaiTroCacKetQuaKhop = cacVaiTro.stream().filter(role -> role != null && !role.isDeleted()
                && role.getId() != null && role.getId() == context.idVaiTro()
                && sameCode(role.getTenVaiTro(), context.maVaiTro())).count();
        // ROLE_INVALID vai trò trong phiên không khớp phân công hiện tại
        if (vaiTroCacKetQuaKhop != 1) return PhanQuyenQuyetDinh.deny(ReasonCode.ROLE_INVALID);

        List<NhanVienWorkPhamVi> cacPhamVi = nhanVienKhoLuuTruThanhVien.getPhamViLamViecDaPhanCong(context.idNhanVien());
        // DEPENDENCY_FAILURE không đọc được phạm vi đã phân công
        if (cacPhamVi == null) return PhanQuyenQuyetDinh.deny(ReasonCode.DEPENDENCY_FAILURE);
        long phamViCacKetQuaKhop = cacPhamVi.stream().filter(scope -> scope != null
                && scope.maCoSo() == context.idCoSo()
                && scope.maKhoa() == context.idKhoa()).count();
        // SCOPE_INVALID nhân viên chưa được gán đúng cơ sở và khoa
        if (phamViCacKetQuaKhop != 1) return PhanQuyenQuyetDinh.deny(ReasonCode.SCOPE_INVALID);
        // ALLOWED phiên vai trò và phạm vi phân công đều hợp lệ
        return PhanQuyenQuyetDinh.allow();
    }

    /** Chuẩn hóa mã bằng cách bỏ khoảng trắng và chuyển thành chữ hoa */
    private static String normalizeMaQuyen(String value) {
        // Trả null nếu mã không có giá trị
        return value == null || value.isBlank() ? null : value.trim().toUpperCase(Locale.ROOT);
    }

    /** So sánh hai mã sau khi đã chuẩn hóa */
    private static boolean sameCode(String left, String right) {
        String daChuanHoaTrai = normalizeMaQuyen(left);
        String daChuanHoaPhai = normalizeMaQuyen(right);
        // Trả true khi hai mã đều hợp lệ và giống nhau
        return daChuanHoaTrai != null && daChuanHoaTrai.equals(daChuanHoaPhai);
    }
}

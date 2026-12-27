package vn.clinicmanagement.application.authorization;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import java.util.Objects;
import java.util.function.Supplier;

/** Bộ xử lý nhận dịch vụ phân quyền khi lắp ráp. Thiếu dịch vụ sẽ từ chối truy cập. */
public abstract class BoXuLyCoPhanQuyen {
    private vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang phamViCanLamSang;
    public final void ganPhamViCanLamSang(vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang scope) {
        phamViCanLamSang = Objects.requireNonNull(scope);
    }
    protected final boolean chiDinhTrongPhamVi(PhanQuyenNguCanh c,int id) {
        return phamViCanLamSang != null && phamViCanLamSang.hasQuyenXem(c,id);
    }
    protected final java.util.Optional<vn.clinicmanagement.application.cls.interfaces.IKiemTraPhamViGhiCanLamSang.PhamViXemDanhSach>
            phamViXemDanhSachCanLamSang(PhanQuyenNguCanh c) {
        return phamViCanLamSang != null ? phamViCanLamSang.getPhamViXemDanhSach(c) : java.util.Optional.empty();
    }
    private volatile PhanQuyenDichVu phanQuyen;
    private vn.clinicmanagement.domain.repositories.IKhoRepository khoPhamVi;
    public final void ganKhoPhamVi(vn.clinicmanagement.domain.repositories.IKhoRepository kho) {
        khoPhamVi = Objects.requireNonNull(kho);
    }
    protected final boolean khoTrongPhamVi(PhanQuyenNguCanh c, int id, String module, HanhDongQuyen action) {
        return khoPhamVi != null && isWarehouseInScope(c, khoPhamVi, id, module, action);
    }
    protected final java.util.List<Integer> cacKhoTrongPhamVi(PhanQuyenNguCanh c, String module, HanhDongQuyen action) {
        if (khoPhamVi == null || phamViDuLieu(c, module, action).isEmpty()) return java.util.List.of();
        return khoPhamVi.getKhoTheoCoSo(c.idCoSo()).stream().filter(k -> khoTrongPhamVi(c, k.getId(), module, action))
                .map(vn.clinicmanagement.domain.inventory.Kho::getId).toList();
    }
    private volatile Supplier<PhanQuyenNguCanh> nguCanhHienTai = () -> null;

    public final void ganNguCanhHienTai(Supplier<PhanQuyenNguCanh> provider) {
        nguCanhHienTai = Objects.requireNonNull(provider);
    }

    protected final PhanQuyenNguCanh nguCanhHienTai() {
        return nguCanhHienTai.get();
    }

    protected final PhanQuyenNguCanh yeuCauQuyen(String module, HanhDongQuyen action) {
        PhanQuyenNguCanh context = nguCanhHienTai();
        if (!duocPhep(context, module, action)) throw new SecurityException("Tài khoản không có quyền thực hiện thao tác.");
        return context;
    }

    protected final PhanQuyenNguCanh yeuCauQuyen(String module, HanhDongQuyen action, Integer actorId) {
        PhanQuyenNguCanh context = yeuCauQuyen(module, action);
        if (actorId == null || actorId != context.idNhanVien()) throw new SecurityException("Người thực hiện không hợp lệ.");
        return context;
    }

    public final synchronized void ganPhanQuyen(PhanQuyenDichVu service) {
        Objects.requireNonNull(service, "service");
        if (phanQuyen != null && phanQuyen != service) {
            throw new IllegalStateException("Dịch vụ phân quyền đã được gán.");
        }
        phanQuyen = service;
    }

    protected final boolean phienHopLe(PhanQuyenNguCanh context) {
        return phanQuyen != null && phanQuyen.evaluateActiveAssignment(context).duocPhep();
    }

    protected final boolean duocPhep(PhanQuyenNguCanh context, String module, HanhDongQuyen action) {
        return KiemTraQuyen.isAuthorized(phanQuyen, context, module, action);
    }
    protected final java.util.Optional<vn.clinicmanagement.domain.common.enums.PhamViDuLieu> phamViDuLieu(
            PhanQuyenNguCanh context, String module, HanhDongQuyen action) {
        return phanQuyen == null ? java.util.Optional.empty() : phanQuyen.getPhamViDuLieu(context, module, action);
    }

    protected final boolean coQuyenToanCoSo(PhanQuyenNguCanh context, String module, HanhDongQuyen action) {
        return phamViDuLieu(context, module, action)
                .filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO::equals).isPresent();
    }

    /** Zero means all departments of the authorized facility. */
    protected final int khoaTheoPhamVi(PhanQuyenNguCanh context, String module, HanhDongQuyen action) {
        var scope = phamViDuLieu(context, module, action)
                .orElseThrow(() -> new SecurityException("Không có quyền truy cập dữ liệu."));
        return scope == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO ? 0 : context.idKhoa();
    }

    protected final boolean isWarehouseInScope(PhanQuyenNguCanh context,
            vn.clinicmanagement.domain.repositories.IKhoRepository repository, int warehouseId,
            String module, HanhDongQuyen action) {
        return phamViDuLieu(context, module, action).filter(scope ->
                repository.findKhoTheoId(warehouseId).filter(kho -> !kho.isDeleted()
                        && kho.getMaCoSo() == context.idCoSo()
                        && kho.getTrangThai() == vn.clinicmanagement.domain.common.enums.TrangThaiKho.HOAT_DONG)
                .filter(kho -> scope == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO
                        || scope == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.KHOA_PHONG
                        || repository.isKhoDuocGiao(warehouseId, context.idCoSo(), context.idKhoa(), context.idNhanVien()))
                .isPresent()).isPresent();
    }

    protected final boolean isVisitInScope(PhanQuyenNguCanh context,
            vn.clinicmanagement.domain.examination.LuotKham visit, String module, HanhDongQuyen action) {
        return phamViDuLieu(context, module, action).filter(scope -> switch (scope) {
            case PHAN_CONG -> KiemTraQuyen.isVisitInScope(context, visit, true)
                    && java.util.Objects.equals(visit.getMaBacSi(), context.idNhanVien());
            case KHOA_PHONG -> isVisitInScope(context, visit);
            case CO_SO -> KiemTraQuyen.isVisitInScope(context, visit, true);
            default -> false;
        }).isPresent();
    }

    protected final boolean isVisitInScope(PhanQuyenNguCanh context,
            vn.clinicmanagement.domain.examination.LuotKham visit) {
        return KiemTraQuyen.isVisitInScope(context, visit,
                duocPhep(context, "BENH_AN_DIEN_TU", HanhDongQuyen.THAO_TAC_TOAN_CO_SO));
    }
}

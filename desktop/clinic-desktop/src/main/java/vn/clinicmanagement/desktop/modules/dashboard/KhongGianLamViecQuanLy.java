package vn.clinicmanagement.desktop.modules.dashboard;

import vn.clinicmanagement.desktop.core.base.CoSoManHinhDesktop;
import vn.clinicmanagement.desktop.core.components.DuoiThe;

import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Quản lý không gian làm việc đa tab (MDI Workspace Manager)
 * Thiết kế cho hệ thống Enterprise hàng trăm Form:
 * - Lazy load và tái sử dụng (reuse) hoặc giải phóng bộ nhớ khi đóng tab
 * - Quản lý vòng đời BaseViewPanel (onShow, onHide, canClose)
 * - Tự động đồng bộ giữa CardLayout hiển thị, thanh Bottom Tab và Ribbon Menu
 */
public class KhongGianLamViecQuanLy {

    private final JPanel pnlTrangChuKhongGianLamViecGiua;
    private final CardLayout theBoCucThanhVien;
    private final JPanel pnlTrangChuKhongGianLamViecTheCatBo;

    private final Map<String, CoSoManHinhDesktop> moCacKhungHienThi = new LinkedHashMap<>();
    private final Map<String, DuoiThe> moCacThe = new LinkedHashMap<>();
    private String maHienTaiKhungHienThi = null;
    private Consumer<String> boLangNgheKichHoatThe;

    public KhongGianLamViecQuanLy(JPanel pnlTrangChuKhongGianLamViecGiuaKhungChua, CardLayout cardLayout, JPanel pnlTrangChuKhongGianLamViecThanhTheKhung) {
        this.pnlTrangChuKhongGianLamViecGiua = pnlTrangChuKhongGianLamViecGiuaKhungChua;
        this.theBoCucThanhVien = cardLayout;
        this.pnlTrangChuKhongGianLamViecTheCatBo = pnlTrangChuKhongGianLamViecThanhTheKhung;
    }

    // Gán khi thẻ activated bộ lắng nghe sự kiện
    public void setOnTabActivatedListener(Consumer<String> listener) {
        this.boLangNgheKichHoatThe = listener;
    }

    public void openOrActivate(String viewId, Supplier<CoSoManHinhDesktop> factory) {
        if (isViewOpen(viewId)) {
            activateView(viewId);
            return;
        }
        openKhongGianLamViecManHinhTheoMaDieuHuong(factory.get());
    }

    /**
     * Mở một form/view nghiệp vụ bất kỳ
     */
    public void openKhongGianLamViecManHinhTheoMaDieuHuong(CoSoManHinhDesktop cmpTrangChuKhongGianLamViecXem) {
        if (cmpTrangChuKhongGianLamViecXem == null) return;
        String id = cmpTrangChuKhongGianLamViecXem.getViewKey();

        if (moCacKhungHienThi.containsKey(id)) {
            // Đã mở -> Chỉ cần activate tab đó
            activateView(id);
            return;
        }

        // Đăng ký panel vào CardLayout
        moCacKhungHienThi.put(id, cmpTrangChuKhongGianLamViecXem);
        pnlTrangChuKhongGianLamViecGiua.add(cmpTrangChuKhongGianLamViecXem, id);

        // Tạo Bottom Tab tương ứng
        DuoiThe cmpTrangChuKhongGianLamViecThe2 = new DuoiThe(
                cmpTrangChuKhongGianLamViecXem.getViewTitle(),
                id,
                true,
                this::activateView,
                this::closeView
        );
        moCacThe.put(id, cmpTrangChuKhongGianLamViecThe2);
        pnlTrangChuKhongGianLamViecTheCatBo.add(cmpTrangChuKhongGianLamViecThe2);

        pnlTrangChuKhongGianLamViecTheCatBo.revalidate();
        pnlTrangChuKhongGianLamViecTheCatBo.repaint();

        // Kích hoạt hiển thị
        activateView(id);
    }

    /**
     * Kích hoạt chuyển đổi tab
     */
    public void activateView(String viewId) {
        if (!moCacKhungHienThi.containsKey(viewId) || viewId.equals(maHienTaiKhungHienThi)) return;

        // Báo onHide cho view trước đó nếu có
        if (maHienTaiKhungHienThi != null) {
            CoSoManHinhDesktop cmpTrangChuKhongGianLamViecTruoc = moCacKhungHienThi.get(maHienTaiKhungHienThi);
            if (cmpTrangChuKhongGianLamViecTruoc != null) cmpTrangChuKhongGianLamViecTruoc.onHide();
        }

        DuoiThe theTruoc = moCacThe.get(maHienTaiKhungHienThi);
        if (theTruoc != null) theTruoc.setSelected(false);
        maHienTaiKhungHienThi = viewId;
        theBoCucThanhVien.show(pnlTrangChuKhongGianLamViecGiua, viewId);
        moCacThe.get(viewId).setSelected(true);

        // Báo onShow cho view được active
        CoSoManHinhDesktop cmpTrangChuKhongGianLamViecHoatDong = moCacKhungHienThi.get(viewId);
        if (cmpTrangChuKhongGianLamViecHoatDong != null) {
            cmpTrangChuKhongGianLamViecHoatDong.onShow();
        }

        // Báo listener để đồng bộ Ribbon Menu
        if (boLangNgheKichHoatThe != null) {
            boLangNgheKichHoatThe.accept(viewId);
        }
    }

    /**
     * Đóng tab nghiệp vụ
     */
    public void closeView(String viewId) {
        if ("home".equalsIgnoreCase(viewId)) {
            return; // Trang chủ mặc định không đóng
        }

        CoSoManHinhDesktop cmpTrangChuKhongGianLamViecHienThi = moCacKhungHienThi.get(viewId);
        if (cmpTrangChuKhongGianLamViecHienThi == null) return;

        if (!cmpTrangChuKhongGianLamViecHienThi.canClose()) {
            return; // Chưa lưu dữ liệu hoặc view từ chối đóng
        }

        cmpTrangChuKhongGianLamViecHienThi.onHide();

        // Gỡ khỏi giao diện
        pnlTrangChuKhongGianLamViecGiua.remove(cmpTrangChuKhongGianLamViecHienThi);
        DuoiThe cmpTrangChuKhongGianLamViecThe = moCacThe.remove(viewId);
        if (cmpTrangChuKhongGianLamViecThe != null) {
            pnlTrangChuKhongGianLamViecTheCatBo.remove(cmpTrangChuKhongGianLamViecThe);
        }
        moCacKhungHienThi.remove(viewId);

        pnlTrangChuKhongGianLamViecTheCatBo.revalidate();
        pnlTrangChuKhongGianLamViecTheCatBo.repaint();

        // Nếu vừa đóng tab đang active, active tab gần nhất hoặc Home
        if (viewId.equals(maHienTaiKhungHienThi)) {
            String maKeTiep = moCacKhungHienThi.keySet().stream().reduce((first, second)
                    -> second).orElse("home");
            activateView(maKeTiep);
        }
    }

    // Lấy đang hoạt động khung hiển thị
    public CoSoManHinhDesktop getActiveView() {

        return maHienTaiKhungHienThi != null ? moCacKhungHienThi.get(maHienTaiKhungHienThi) : null;
    }

    // Kiểm tra xem có phải khung hiển thị mở
    public boolean isViewOpen(String viewId) {
        return moCacKhungHienThi.containsKey(viewId);
    }
}

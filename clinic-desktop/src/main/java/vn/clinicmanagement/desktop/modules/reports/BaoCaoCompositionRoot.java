package vn.clinicmanagement.desktop.modules.reports;

import vn.clinicmanagement.desktop.core.authorization.PhanQuyenDesktop;

import vn.clinicmanagement.application.common.interfaces.IQuery;

import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.reports.get.GetKhoBaoCaoHandler;
import vn.clinicmanagement.application.reports.get.GetDoanhThuBaoCaoHandler;
import vn.clinicmanagement.application.reports.get.GetLuotKhamThongKeHandler;
import vn.clinicmanagement.application.reports.interfaces.IThongKeBaoCaoKhoRepository;
import vn.clinicmanagement.application.reports.interfaces.IThongKeBaoCaoDoanhThuRepository;
import vn.clinicmanagement.application.reports.interfaces.IThongKeBaoCaoLuotKhamRepository;
import vn.clinicmanagement.application.reports.interfaces.IThongKeBaoCaoMoRongRepository;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.infrastructure.persistence.baocao.ThongKeBaoCaoRepository;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Objects;

/**
 * Composition Root cho phân hệ Báo cáo Thống kê & Phân tích (Reports & Analytics).
 * Khởi tạo và liên kết các IQuery Handlers theo Clean Architecture.
 * Tuân thủ Hợp đồng Cách ly 18847587: 100% in-memory / zero dependency tới SQL Server.
 */
public final class BaoCaoCompositionRoot {

    private static final IKiemToanWriteRepository RONG_KIEM_TOAN = new IKiemToanWriteRepository() {
        @Override public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordDocLap(HeThongKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
    };

    private BaoCaoCompositionRoot() {
        // Chỉ dùng làm factory tĩnh.
    }

    public static final class Services {
        private final GetLuotKhamThongKeHandler boXuLyLuotKhamThongKe;
        private final GetDoanhThuBaoCaoHandler boXuLyDoanhThuBaoCao;
        private final GetKhoBaoCaoHandler boXuLyTonKhoBaoCao;
        private final IThongKeBaoCaoMoRongRepository moRongThongKeNguon;

        public Services(
                GetLuotKhamThongKeHandler visitStatisticsHandler,
                GetDoanhThuBaoCaoHandler revenueReportHandler,
                GetKhoBaoCaoHandler inventoryReportHandler) {
            this(visitStatisticsHandler, revenueReportHandler, inventoryReportHandler, null);
        }

        public Services(
                GetLuotKhamThongKeHandler visitStatisticsHandler,
                GetDoanhThuBaoCaoHandler revenueReportHandler,
                GetKhoBaoCaoHandler inventoryReportHandler,
                IThongKeBaoCaoMoRongRepository extendedStatisticsSource) {
            this.boXuLyLuotKhamThongKe = Objects.requireNonNull(visitStatisticsHandler, "visitStatisticsHandler");
            this.boXuLyDoanhThuBaoCao = Objects.requireNonNull(revenueReportHandler, "revenueReportHandler");
            this.boXuLyTonKhoBaoCao = Objects.requireNonNull(inventoryReportHandler, "inventoryReportHandler");
            this.moRongThongKeNguon = extendedStatisticsSource;
        }

        // Lấy lượt khám statistics bộ xử lý
        public GetLuotKhamThongKeHandler getVisitStatisticsHandler() {
            return boXuLyLuotKhamThongKe;
        }

        // Lấy doanh thu báo cáo bộ xử lý
        public GetDoanhThuBaoCaoHandler getRevenueReportHandler() {
            return boXuLyDoanhThuBaoCao;
        }

        // Lấy kho hàng báo cáo bộ xử lý
        public GetKhoBaoCaoHandler getInventoryReportHandler() {
            return boXuLyTonKhoBaoCao;
        }

        // Lấy extended statistics mã nguồn
        public IThongKeBaoCaoMoRongRepository getExtendedStatisticsSource() {
            return moRongThongKeNguon;
        }
    }

    // Tạo mới thành phần
    public static Services create(
            GetLuotKhamThongKeHandler visitStatisticsHandler,
            GetDoanhThuBaoCaoHandler revenueReportHandler,
            GetKhoBaoCaoHandler inventoryReportHandler) {
        return new Services(visitStatisticsHandler, revenueReportHandler, inventoryReportHandler);
    }

    // Tạo mới thành phần
    public static Services create(
            IThongKeBaoCaoLuotKhamRepository visitDataSource,
            IThongKeBaoCaoDoanhThuRepository revenueDataSource,
            IThongKeBaoCaoKhoRepository inventoryDataSource,
            IKiemToanWriteRepository auditPort) {
        IKiemToanWriteRepository kiemToan = auditPort != null ? auditPort : RONG_KIEM_TOAN;
        return new Services(
                PhanQuyenDesktop.gan(new GetLuotKhamThongKeHandler(visitDataSource != null ? visitDataSource : (f, t, fa, d) -> Collections.emptyList(), kiemToan)),
                PhanQuyenDesktop.gan(new GetDoanhThuBaoCaoHandler(revenueDataSource != null ? revenueDataSource : (f, t, fa, d) -> Collections.emptyList(), kiemToan)),
                PhanQuyenDesktop.gan(new GetKhoBaoCaoHandler(inventoryDataSource != null ? inventoryDataSource : createEmptyInventorySource(), kiemToan))
        );
    }

    // Khởi tạo cấu hình mặc định cho màn hình
    public static Services createDefault() {
        return create(
                (fromDate, toDate, facilityId, deptId) -> Collections.emptyList(),
                (fromDate, toDate, facilityId, deptId) -> Collections.emptyList(),
                createEmptyInventorySource(),
                RONG_KIEM_TOAN
        );
    }

    // Tạo live
    public static Services createLive() {
        ThongKeBaoCaoRepository khoLuuTru = new ThongKeBaoCaoRepository();
        return new Services(
                PhanQuyenDesktop.gan(new GetLuotKhamThongKeHandler(khoLuuTru, RONG_KIEM_TOAN)),
                PhanQuyenDesktop.gan(new GetDoanhThuBaoCaoHandler(khoLuuTru, RONG_KIEM_TOAN)),
                PhanQuyenDesktop.gan(new GetKhoBaoCaoHandler(khoLuuTru, RONG_KIEM_TOAN)),
                khoLuuTru
        );
    }

    // Tạo mới thành phần
    public static Services create(PhienVongDoiDichVu sessionLifecycle) {
        return createDefault();
    }

    // Tạo trống kho hàng mã nguồn
    private static IThongKeBaoCaoKhoRepository createEmptyInventorySource() {
        return new IThongKeBaoCaoKhoRepository() {
            // Lấy batches
            @Override
            public java.util.List<vn.clinicmanagement.domain.inventory.TonKho> getLoTonKhoBaoCao(Integer warehouseId) {
                return Collections.emptyList();
            }

            // Lấy mục theo mã định danh
            @Override
            public vn.clinicmanagement.domain.inventory.MatHang getMatHangTheoMa(int itemId) {
                return null;
            }

            // Lấy tất cả các mục
            @Override
            public java.util.List<vn.clinicmanagement.domain.inventory.MatHang> getDanhSachMatHangBaoCao() {
                return Collections.emptyList();
            }
        };
    }
}

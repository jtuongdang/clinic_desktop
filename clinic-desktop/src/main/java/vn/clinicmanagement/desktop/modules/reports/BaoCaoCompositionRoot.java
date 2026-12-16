package vn.clinicmanagement.desktop.modules.reports;

import vn.clinicmanagement.application.common.Query;

import vn.clinicmanagement.application.audit.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.reports.get.GetKhoBaoCaoHandler;
import vn.clinicmanagement.application.reports.get.GetDoanhThuBaoCaoHandler;
import vn.clinicmanagement.application.reports.get.GetLuotKhamThongKeHandler;
import vn.clinicmanagement.application.reports.IKhoBaoCaoDuLieuNguon;
import vn.clinicmanagement.application.reports.IDoanhThuBaoCaoDuLieuNguon;
import vn.clinicmanagement.application.reports.ILuotKhamThongKeDuLieuNguon;
import vn.clinicmanagement.application.reports.IThongKeMoRongDuLieuNguon;
import vn.clinicmanagement.desktop.core.session.PhienVongDoiDichVu;
import vn.clinicmanagement.infrastructure.persistence.reports.ThongKeBaoCaoRepository;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Objects;

/**
 * Composition Root cho phân hệ Báo cáo Thống kê & Phân tích (Reports & Analytics).
 * Khởi tạo và liên kết các Query Handlers theo Clean Architecture.
 * Tuân thủ Hợp đồng Cách ly 18847587: 100% in-memory / zero dependency tới SQL Server.
 */
public final class BaoCaoCompositionRoot {

    private static final KiemToanWriteConnection NOOP_AUDIT = new KiemToanWriteConnection() {
        @Override public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) {}
        @Override public void appendIndependently(HeThongKiemToanNhapLieu entry) {}
        @Override public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) {}
    };

    private BaoCaoCompositionRoot() {
        // Chỉ dùng làm factory tĩnh.
    }

    public static final class Services {
        private final GetLuotKhamThongKeHandler visitStatisticsHandler;
        private final GetDoanhThuBaoCaoHandler revenueReportHandler;
        private final GetKhoBaoCaoHandler inventoryReportHandler;
        private final IThongKeMoRongDuLieuNguon extendedStatisticsSource;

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
                IThongKeMoRongDuLieuNguon extendedStatisticsSource) {
            this.visitStatisticsHandler = Objects.requireNonNull(visitStatisticsHandler, "visitStatisticsHandler");
            this.revenueReportHandler = Objects.requireNonNull(revenueReportHandler, "revenueReportHandler");
            this.inventoryReportHandler = Objects.requireNonNull(inventoryReportHandler, "inventoryReportHandler");
            this.extendedStatisticsSource = extendedStatisticsSource;
        }

        // Lấy lượt khám statistics bộ xử lý
        public GetLuotKhamThongKeHandler getVisitStatisticsHandler() {
            return visitStatisticsHandler;
        }

        // Lấy doanh thu báo cáo bộ xử lý
        public GetDoanhThuBaoCaoHandler getRevenueReportHandler() {
            return revenueReportHandler;
        }

        // Lấy kho hàng báo cáo bộ xử lý
        public GetKhoBaoCaoHandler getInventoryReportHandler() {
            return inventoryReportHandler;
        }

        // Lấy extended statistics mã nguồn
        public IThongKeMoRongDuLieuNguon getExtendedStatisticsSource() {
            return extendedStatisticsSource;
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
            ILuotKhamThongKeDuLieuNguon visitDataSource,
            IDoanhThuBaoCaoDuLieuNguon revenueDataSource,
            IKhoBaoCaoDuLieuNguon inventoryDataSource,
            KiemToanWriteConnection auditPort) {
        KiemToanWriteConnection audit = auditPort != null ? auditPort : NOOP_AUDIT;
        return new Services(
                new GetLuotKhamThongKeHandler(visitDataSource != null ? visitDataSource : (f, t, fa, d) -> Collections.emptyList(), audit),
                new GetDoanhThuBaoCaoHandler(revenueDataSource != null ? revenueDataSource : (f, t, fa, d) -> Collections.emptyList(), audit),
                new GetKhoBaoCaoHandler(inventoryDataSource != null ? inventoryDataSource : createEmptyInventorySource(), audit)
        );
    }

    // Khởi tạo cấu hình mặc định cho màn hình
    public static Services createDefault() {
        return create(
                (fromDate, toDate, facilityId, deptId) -> Collections.emptyList(),
                (fromDate, toDate, facilityId, deptId) -> Collections.emptyList(),
                createEmptyInventorySource(),
                NOOP_AUDIT
        );
    }

    // Tạo live
    public static Services createLive() {
        ThongKeBaoCaoRepository repo = new ThongKeBaoCaoRepository();
        return new Services(
                new GetLuotKhamThongKeHandler(repo, NOOP_AUDIT),
                new GetDoanhThuBaoCaoHandler(repo, NOOP_AUDIT),
                new GetKhoBaoCaoHandler(repo, NOOP_AUDIT),
                repo
        );
    }

    // Tạo mới thành phần
    public static Services create(PhienVongDoiDichVu sessionLifecycle) {
        return createDefault();
    }

    // Tạo trống kho hàng mã nguồn
    private static IKhoBaoCaoDuLieuNguon createEmptyInventorySource() {
        return new IKhoBaoCaoDuLieuNguon() {
            // Lấy batches
            @Override
            public java.util.List<vn.clinicmanagement.domain.inventory.TonKho> getBatches(Integer warehouseId) {
                return Collections.emptyList();
            }

            // Lấy mục theo mã định danh
            @Override
            public vn.clinicmanagement.domain.inventory.MatHang getItemById(int itemId) {
                return null;
            }

            // Lấy tất cả các mục
            @Override
            public java.util.List<vn.clinicmanagement.domain.inventory.MatHang> getAllItems() {
                return Collections.emptyList();
            }
        };
    }
}

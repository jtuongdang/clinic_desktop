package vn.clinicmanagement.desktop.modules.reports;

import vn.clinicmanagement.application.common.Query;

import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.reports.get.GetKhoBaoCaoHandler;
import vn.clinicmanagement.application.reports.get.GetDoanhThuBaoCaoHandler;
import vn.clinicmanagement.application.reports.get.GetLuotKhamThongKeHandler;
import vn.clinicmanagement.application.reports.ports.IKhoBaoCaoDuLieuNguon;
import vn.clinicmanagement.application.reports.ports.IDoanhThuBaoCaoDuLieuNguon;
import vn.clinicmanagement.application.reports.ports.ILuotKhamThongKeDuLieuNguon;
import vn.clinicmanagement.application.reports.ports.IThongKeMoRongDuLieuNguon;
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

    private static final KiemToanWriteConnection RONG_KIEM_TOAN = new KiemToanWriteConnection() {
        @Override public void ghiTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {}
        @Override public void ghiDocLap(HeThongKiemToanNhapLieu entry) {}
        @Override public void ghiBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {}
        @Override public void ghiBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {}
    };

    private BaoCaoCompositionRoot() {
        // Chỉ dùng làm factory tĩnh.
    }

    public static final class Services {
        private final GetLuotKhamThongKeHandler boXuLyLuotKhamThongKe;
        private final GetDoanhThuBaoCaoHandler boXuLyDoanhThuBaoCao;
        private final GetKhoBaoCaoHandler boXuLyTonKhoBaoCao;
        private final IThongKeMoRongDuLieuNguon moRongThongKeNguon;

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
        public IThongKeMoRongDuLieuNguon getExtendedStatisticsSource() {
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
            ILuotKhamThongKeDuLieuNguon visitDataSource,
            IDoanhThuBaoCaoDuLieuNguon revenueDataSource,
            IKhoBaoCaoDuLieuNguon inventoryDataSource,
            KiemToanWriteConnection auditPort) {
        KiemToanWriteConnection kiemToan = auditPort != null ? auditPort : RONG_KIEM_TOAN;
        return new Services(
                new GetLuotKhamThongKeHandler(visitDataSource != null ? visitDataSource : (f, t, fa, d) -> Collections.emptyList(), kiemToan),
                new GetDoanhThuBaoCaoHandler(revenueDataSource != null ? revenueDataSource : (f, t, fa, d) -> Collections.emptyList(), kiemToan),
                new GetKhoBaoCaoHandler(inventoryDataSource != null ? inventoryDataSource : createEmptyInventorySource(), kiemToan)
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
                new GetLuotKhamThongKeHandler(khoLuuTru, RONG_KIEM_TOAN),
                new GetDoanhThuBaoCaoHandler(khoLuuTru, RONG_KIEM_TOAN),
                new GetKhoBaoCaoHandler(khoLuuTru, RONG_KIEM_TOAN),
                khoLuuTru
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
            public java.util.List<vn.clinicmanagement.domain.inventory.TonKho> layLoTonKhoBaoCao(Integer warehouseId) {
                return Collections.emptyList();
            }

            // Lấy mục theo mã định danh
            @Override
            public vn.clinicmanagement.domain.inventory.MatHang layMatHangTheoMa(int itemId) {
                return null;
            }

            // Lấy tất cả các mục
            @Override
            public java.util.List<vn.clinicmanagement.domain.inventory.MatHang> layDanhSachMatHangBaoCao() {
                return Collections.emptyList();
            }
        };
    }
}

package vn.clinicmanagement.web.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.billing.sync.ClsVienPhiDongBo;
import vn.clinicmanagement.application.billing.sync.DonThuocVienPhiDongBo;
import vn.clinicmanagement.application.cls.request.YeuCauDichVuHandler;
import vn.clinicmanagement.application.cls.cancel.CancelDichVuYeuCauHandler;
import vn.clinicmanagement.application.cls.record.RecordDichVuKetQuaHandler;
import vn.clinicmanagement.application.prescription.prescribe.PrescribeThuocHandler;
import vn.clinicmanagement.application.prescription.approve.ApproveDonThuocHandler;
import vn.clinicmanagement.application.examination.complete.CompleteKhamHandler;
import vn.clinicmanagement.infrastructure.persistence.khambenh.dieutri.TiepNhanDieuTriRepository;
import vn.clinicmanagement.infrastructure.persistence.khambenh.hangdoi.KhamBenhHangDoiRepository;
import vn.clinicmanagement.domain.prescription.LamSangThuocAnToanDichVu;
import vn.clinicmanagement.domain.inventory.FEFOPhanBoDichVu;
import vn.clinicmanagement.application.inventory.dispense.DispenseDonThuocHandler;
import vn.clinicmanagement.infrastructure.persistence.benhnhan.BenhNhanRepository;
import vn.clinicmanagement.infrastructure.persistence.donthuoc.DonThuocRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.ChiDinhDichVuRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.KiemTraPhamViGhiCanLamSang;
import vn.clinicmanagement.infrastructure.persistence.hethong.KiemToanWriteRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.khambenh.LuotKhamRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.TieuHaoDichVuRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.tonkho.KhoRepository;
import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonRepository;

/** Share transactional clinical workflows with the desktop application. */
@Configuration
public class ClinicWorkflowConfig {
    private static <T extends BoXuLyCoPhanQuyen> T authorize(T handler, PhanQuyenDichVu auth) {
        handler.ganPhanQuyen(auth);
        return handler;
    }

    @Bean
    public YeuCauDichVuHandler yeuCauDichVuHandler(ChiDinhDichVuRepository orders, LuotKhamRepository visits,
            JdbcGiaoDichQuanLy tx, KiemToanWriteRepository audit, HoaDonRepository invoices,
            KiemTraPhamViGhiCanLamSang scope, PhanQuyenDichVu auth) {
        return authorize(new YeuCauDichVuHandler(orders, visits, tx, audit, new ClsVienPhiDongBo(invoices), scope), auth);
    }

    @Bean
    public CancelDichVuYeuCauHandler cancelDichVuYeuCauHandler(ChiDinhDichVuRepository orders, LuotKhamRepository visits,
            JdbcGiaoDichQuanLy tx, KiemToanWriteRepository audit, HoaDonRepository invoices,
            KiemTraPhamViGhiCanLamSang scope, PhanQuyenDichVu auth) {
        return authorize(new CancelDichVuYeuCauHandler(orders, visits, tx, audit, new ClsVienPhiDongBo(invoices), scope), auth);
    }

    @Bean
    public RecordDichVuKetQuaHandler recordDichVuKetQuaHandler(ChiDinhDichVuRepository orders, LuotKhamRepository visits,
            JdbcGiaoDichQuanLy tx, KiemToanWriteRepository audit, JdbcConnectionProvider connections,
            KiemTraPhamViGhiCanLamSang scope, PhanQuyenDichVu auth) {
        var consumption = new TieuHaoDichVuRepository(connections, tx, auth, audit);
        return authorize(new RecordDichVuKetQuaHandler(orders, visits, tx, audit, consumption, scope), auth);
    }

    @Bean
    public PrescribeThuocHandler prescribeThuocHandler(DonThuocRepository prescriptions, LuotKhamRepository visits,
            BenhNhanRepository patients, KhoRepository stock, JdbcGiaoDichQuanLy tx,
            KiemToanWriteRepository audit, HoaDonRepository invoices, PhanQuyenDichVu auth) {
        var handler = authorize(new PrescribeThuocHandler(prescriptions, visits, patients, stock,
                new LamSangThuocAnToanDichVu(), tx, audit, new DonThuocVienPhiDongBo(invoices)), auth);
        handler.ganKhoPhamVi(stock);
        return handler;
    }
    @Bean
    public ApproveDonThuocHandler approveDonThuocHandler(DonThuocRepository prescriptions, LuotKhamRepository visits,
            JdbcGiaoDichQuanLy tx, KiemToanWriteRepository audit, HoaDonRepository invoices, PhanQuyenDichVu auth) {
        return authorize(new ApproveDonThuocHandler(prescriptions, visits, tx, audit,
                new DonThuocVienPhiDongBo(invoices)), auth);
    }
    @Bean
    public DispenseDonThuocHandler dispenseDonThuocHandler(DonThuocRepository prescriptions, KhoRepository stock,
            JdbcGiaoDichQuanLy tx, KiemToanWriteRepository audit, HoaDonRepository invoices, PhanQuyenDichVu auth) {
        return authorize(new DispenseDonThuocHandler(prescriptions, stock, new FEFOPhanBoDichVu(), tx,
                audit, new DonThuocVienPhiDongBo(invoices)), auth);
    }
    @Bean
    public CompleteKhamHandler completeKhamHandler(LuotKhamRepository visits, KhamBenhHangDoiRepository queue,
            JdbcConnectionProvider connections, JdbcGiaoDichQuanLy tx, KiemToanWriteRepository audit,
            PhanQuyenDichVu auth) {
        return authorize(new CompleteKhamHandler(visits, tx, audit,
                context -> queue.getDanhSachKhoaDieuTri(context.idCoSo()),
                new TiepNhanDieuTriRepository(connections, tx, audit)), auth);
    }
}

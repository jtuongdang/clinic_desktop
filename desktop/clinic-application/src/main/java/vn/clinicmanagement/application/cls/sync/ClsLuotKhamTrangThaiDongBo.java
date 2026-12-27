package vn.clinicmanagement.application.cls.sync;

import vn.clinicmanagement.application.common.interfaces.ITransactionBoundary;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import vn.clinicmanagement.domain.common.enums.TrangThaiChiDinhDichVu;
import vn.clinicmanagement.domain.common.enums.TrangThaiLuotKham;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.repositories.IChiDinhDichVuRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;
import vn.clinicmanagement.domain.repositories.ITieuChiLoc;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;
import vn.clinicmanagement.domain.service.ChiDinhDichVu;
import vn.clinicmanagement.domain.service.DanhMucDichVu;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Đồng bộ trạng thái lượt khám (`CHO_CLS` / `DANG_KHAM`) theo vòng đời chỉ định cận lâm sàng.
 */
public final class ClsLuotKhamTrangThaiDongBo {

    public static final ITransactionBoundary TRUC_TIEP_QUAN_LY_GIAO_DICH = new ITransactionBoundary() {
        @Override
        public <T> KetQua<T> inTransaction(Supplier<KetQua<T>> operation) {
            return operation.get();
        }
    };

    public static final ILuotKhamRepository RONG_LUOT_KHAM_KHO_LUU_TRU = new ILuotKhamRepository() {
        @Override public Optional<LuotKham> findTheoId(int id) { return Optional.empty(); }
        @Override public List<LuotKham> getTatCa() { return List.of(); }
        @Override public PhanTrangKetQua<LuotKham> getTheoTrang(int p, int s, ITieuChiLoc<LuotKham> sp) { return new PhanTrangKetQua<>(List.of(), 0, p, s); }
        @Override public List<LuotKham> findTheoTieuChi(ITieuChiLoc<LuotKham> sp) { return List.of(); }
        @Override public boolean tonTaiTheoTieuChi(ITieuChiLoc<LuotKham> sp) { return false; }
        @Override public int demTheoTieuChi(ITieuChiLoc<LuotKham> sp) { return 0; }
        @Override public void them(LuotKham entity) {}
        @Override public void capNhat(LuotKham entity) {}
        @Override public void xoa(LuotKham entity) {}
        @Override public List<LuotKham> getLuotKhamTheoBacSi(int b, LocalDate d) { return List.of(); }
        @Override public int getSoThuTuKeTiep(int c, int k, LocalDate d) { return 1; }
    };

    private ClsLuotKhamTrangThaiDongBo() {}

    public static void chuyenLuotKhamSangChoCanLamSangNeuCan(
            LuotKham visit,
            DanhMucDichVu service,
            int actorEmployeeId,
            ILuotKhamRepository visitRepository) {
        if (visit == null || service == null || service.getLoaiDichVu() == LoaiDichVu.KHAM) {
            return;
        }
        TrangThaiLuotKham trangThai = visit.getTrangThai();
        if (trangThai == TrangThaiLuotKham.CHO_KHAM || trangThai == TrangThaiLuotKham.DANG_KHAM) {
            if (visit.getThoiGianBatDauKham() == null) {
                visit.setThoiGianBatDauKham(LocalDateTime.now());
            }
            visit.setTrangThai(TrangThaiLuotKham.CHO_CLS);
            visit.markAsUpdated(actorEmployeeId);
            visitRepository.capNhat(visit);
        }
    }

    public static void duaLuotKhamVeDangKhamNeuKhongConChiDinhCho(
            int visitId,
            int actorEmployeeId,
            IChiDinhDichVuRepository serviceRepository,
            ILuotKhamRepository visitRepository) {
        if (visitId <= 0 || visitRepository == null) {
            return;
        }
        Optional<LuotKham> luotKhamTuyChon = visitRepository.findTheoId(visitId);
        if (luotKhamTuyChon.isEmpty()) {
            return;
        }
        LuotKham luotKham = luotKhamTuyChon.get();
        if (luotKham.getTrangThai() != TrangThaiLuotKham.CHO_CLS) {
            return;
        }
        List<ChiDinhDichVu> cacChiDinh = serviceRepository.getChiDinhTheoLuotKham(visitId);
        boolean coDangChoCls = false;
        for (ChiDinhDichVu chiDinh : cacChiDinh) {
            if (chiDinh == null || !isChiDinhDangChoXuLy(chiDinh.getTrangThai())) {
                continue;
            }
            Optional<DanhMucDichVu> catalog = serviceRepository.findDichVuTheoId(chiDinh.getMaDichVu());
            if (catalog.isPresent() && catalog.get().getLoaiDichVu() == LoaiDichVu.KHAM) {
                continue;
            }
            coDangChoCls = true;
            break;
        }
        if (!coDangChoCls) {
            luotKham.setTrangThai(TrangThaiLuotKham.DANG_KHAM);
            luotKham.markAsUpdated(actorEmployeeId);
            visitRepository.capNhat(luotKham);
        }
    }

    private static boolean isChiDinhDangChoXuLy(TrangThaiChiDinhDichVu status) {
        if (status == null) {
            return true;
        }
        return status != TrangThaiChiDinhDichVu.DA_HUY && status != TrangThaiChiDinhDichVu.DA_CO_KET_QUA;
    }
}

package vn.clinicmanagement.application.cabinet.handler;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.BaoCaoTon;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.ChuyenKho;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.DieuChinhTon;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.DinhMucTuTruc;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.HaoPhiXetNghiem;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.Kho;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.KhoaTuTruc;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.LenhDuyet;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.LenhNhan;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.LenhXuat;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.Lo;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.LuuDinhMuc;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.NhuCauBu;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.Phieu;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.ThaoTac;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.YeuCau;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository.Bang;
import vn.clinicmanagement.application.inventory.interfaces.ITieuHaoDichVuRepository.BaoCaoDong;
import vn.clinicmanagement.application.inventory.interfaces.ITieuHaoDichVuRepository.BienNhan;
import vn.clinicmanagement.application.inventory.interfaces.ITieuHaoDichVuRepository.ChoXuLy;

// Dieu phoi tu truc vat tu voi nguon du lieu hien tai
public final class TuTrucVatTuHandler {
    private final ITuTrucRepository duLieu;

    public TuTrucVatTuHandler(ITuTrucRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    public KetQua<String> adjustTonKhoTuTruc(DieuChinhTon lenh) {
        return duLieu.adjustTonKhoTuTruc(lenh);
    }

    public KetQua<ChuyenKho> approvePhieuNhapBuTuTruc(LenhDuyet lenh) {
        return duLieu.approvePhieuNhapBuTuTruc(lenh);
    }

    public KetQua<ChuyenKho> cancelPhieuNhapBuTuTruc(ThaoTac lenh) {
        return duLieu.cancelPhieuNhapBuTuTruc(lenh);
    }

    public KetQua<ChuyenKho> confirmNhanVatTuTuTruc(LenhNhan lenh) {
        return duLieu.confirmNhanVatTuTuTruc(lenh);
    }

    public KetQua<String> createYeuCauNhapBuTuTruc(YeuCau yeuCau) {
        return duLieu.createYeuCauNhapBuTuTruc(yeuCau);
    }

    public List<BaoCaoDong> getBaoCaoTieuHaoVatTu(PhanQuyenNguCanh nguCanhPhanQuyen, LocalDateTime tuNgay, LocalDateTime denThoiDiem) {
        return duLieu.getBaoCaoTieuHaoVatTu(nguCanhPhanQuyen, tuNgay, denThoiDiem);
    }

    public BaoCaoTon getBaoCaoXuatNhapTonTheoKy(PhanQuyenNguCanh nguCanhPhanQuyen,
             int maKho,
             LocalDateTime tuNgay,
             LocalDateTime denThoiDiem) {
        return duLieu.getBaoCaoXuatNhapTonTheoKy(nguCanhPhanQuyen, maKho, tuNgay, denThoiDiem);
    }

    public Bang getChiTietPhieuTuTruc(PhanQuyenNguCanh nguCanhPhanQuyen, int maKhoa, int maTuTruc, Phieu phieu) {
        return duLieu.getChiTietPhieuTuTruc(nguCanhPhanQuyen, maKhoa, maTuTruc, phieu);
    }

    public Bang getChiTietPhieuTuTruc(PhanQuyenNguCanh nguCanhPhanQuyen, int maTuTruc, Phieu phieu) {
        return duLieu.getChiTietPhieuTuTruc(nguCanhPhanQuyen, maTuTruc, phieu);
    }

    public List<DinhMucTuTruc> getDanhSachDinhMucTuTruc(PhanQuyenNguCanh nguCanhPhanQuyen, int maTuTruc) {
        return duLieu.getDanhSachDinhMucTuTruc(nguCanhPhanQuyen, maTuTruc);
    }

    public List<Kho> getDanhSachKhoCapVatTu(PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.getDanhSachKhoCapVatTu(nguCanhPhanQuyen);
    }

    public List<Kho> getDanhSachKhoNhanVatTuTraVe(PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.getDanhSachKhoNhanVatTuTraVe(nguCanhPhanQuyen);
    }

    public List<Kho> getDanhSachKhoTraCuuTon(PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.getDanhSachKhoTraCuuTon(nguCanhPhanQuyen);
    }

    public List<KhoaTuTruc> getDanhSachKhoaCoTuTruc(PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.getDanhSachKhoaCoTuTruc(nguCanhPhanQuyen);
    }

    public List<KhoaTuTruc> getDanhSachKhoaPhongGanTuTruc(PhanQuyenNguCanh nguCanhPhanQuyen, int maTuTruc) {
        return duLieu.getDanhSachKhoaPhongGanTuTruc(nguCanhPhanQuyen, maTuTruc);
    }

    public List<Lo> getDanhSachLoTonDeTraCuu(PhanQuyenNguCanh nguCanhPhanQuyen, int maKho) {
        return duLieu.getDanhSachLoTonDeTraCuu(nguCanhPhanQuyen, maKho);
    }

    public List<Lo> getDanhSachLoTonKho(PhanQuyenNguCanh nguCanhPhanQuyen, int maKho) {
        return duLieu.getDanhSachLoTonKho(nguCanhPhanQuyen, maKho);
    }

    public List<NhuCauBu> getDanhSachNhuCauNhapBuKhaDung(PhanQuyenNguCanh nguCanhPhanQuyen, int maTuTruc) {
        return duLieu.getDanhSachNhuCauNhapBuKhaDung(nguCanhPhanQuyen, maTuTruc);
    }

    public List<NhuCauBu> getDanhSachNhuCauNhapBuKhaDung(PhanQuyenNguCanh nguCanhPhanQuyen, int maTuTruc, int maKhoa) {
        return duLieu.getDanhSachNhuCauNhapBuKhaDung(nguCanhPhanQuyen, maTuTruc, maKhoa);
    }

    public List<Phieu> getDanhSachPhieuTuTruc(PhanQuyenNguCanh nguCanhPhanQuyen,
             int maKhoa,
             int maTuTruc,
             LocalDateTime tuNgay,
             LocalDateTime denThoiDiem) {
        return duLieu.getDanhSachPhieuTuTruc(nguCanhPhanQuyen, maKhoa, maTuTruc, tuNgay, denThoiDiem);
    }

    public List<Phieu> getDanhSachPhieuTuTruc(PhanQuyenNguCanh nguCanhPhanQuyen,
             int maTuTruc,
             LocalDateTime tuNgay,
             LocalDateTime denThoiDiem) {
        return duLieu.getDanhSachPhieuTuTruc(nguCanhPhanQuyen, maTuTruc, tuNgay, denThoiDiem);
    }

    public List<ChoXuLy> getDanhSachTieuHaoChoXuLy(PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.getDanhSachTieuHaoChoXuLy(nguCanhPhanQuyen);
    }

    public List<Kho> getDanhSachTuTruc(PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.getDanhSachTuTruc(nguCanhPhanQuyen);
    }

    public List<Kho> getDanhSachTuTruc(PhanQuyenNguCanh nguCanhPhanQuyen, int maKhoa) {
        return duLieu.getDanhSachTuTruc(nguCanhPhanQuyen, maKhoa);
    }

    public List<Lo> getDanhSachVatTuDangHoatDong(PhanQuyenNguCanh nguCanhPhanQuyen) {
        return duLieu.getDanhSachVatTuDangHoatDong(nguCanhPhanQuyen);
    }

    public ChuyenKho getThongTinPhieuChuyenKhoTuTruc(PhanQuyenNguCanh nguCanhPhanQuyen, int maTuTruc, int maChungTu) {
        return duLieu.getThongTinPhieuChuyenKhoTuTruc(nguCanhPhanQuyen, maTuTruc, maChungTu);
    }

    public List<HaoPhiXetNghiem> getTieuHaoXetNghiemDaGhiSoGanDay(PhanQuyenNguCanh nguCanhPhanQuyen, int maKhoa, int maTuTruc) {
        return duLieu.getTieuHaoXetNghiemDaGhiSoGanDay(nguCanhPhanQuyen, maKhoa, maTuTruc);
    }

    public KetQua<ChuyenKho> issueKhoTheoPhieuNhapBuTuTruc(LenhXuat lenh) {
        return duLieu.issueKhoTheoPhieuNhapBuTuTruc(lenh);
    }

    public KetQua<ChuyenKho> reversePhieuNhapBuTuTruc(ThaoTac lenh) {
        return duLieu.reversePhieuNhapBuTuTruc(lenh);
    }

    public KetQua<Boolean> saveDanhSachKhoaPhongGanTuTruc(PhanQuyenNguCanh nguCanhPhanQuyen, int maTuTruc, List<Integer> danhSachMaKhoa) {
        return duLieu.saveDanhSachKhoaPhongGanTuTruc(nguCanhPhanQuyen, maTuTruc, danhSachMaKhoa);
    }

    public KetQua<DinhMucTuTruc> saveDinhMucTuTruc(LuuDinhMuc lenh) {
        return duLieu.saveDinhMucTuTruc(lenh);
    }

    public KetQua<BienNhan> retryTieuHaoDangCho(PhanQuyenNguCanh nguCanhPhanQuyen, long maTieuHao) {
        return duLieu.xuLyLaiTieuHaoDangCho(nguCanhPhanQuyen, maTieuHao);
    }
}

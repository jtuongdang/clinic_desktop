package vn.clinicmanagement.application.reports;

import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.audit.write.YTeRecordKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.inventory.DonDatHang;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.Kho;
import vn.clinicmanagement.domain.inventory.PhieuNhapKho;
import vn.clinicmanagement.domain.inventory.PhieuXuatKho;
import vn.clinicmanagement.domain.inventory.KiemKe;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;
import vn.clinicmanagement.domain.repositories.IKhoRepository;
import vn.clinicmanagement.domain.repositories.ILuotKhamRepository;
import vn.clinicmanagement.domain.repositories.ITieuChiLoc;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Các lớp Fake In-Memory hỗ trợ kiểm thử phân hệ Báo cáo Thống kê (RPT-01).
 * Tuân thủ Hợp đồng Cách ly 18847587: 100% in-memory, zero DB access.
 */
public final class BaoCaoTestHoTro {

    public static class InMemoryInvoiceRepository implements IHoaDonRepository {
        public final Map<Integer, HoaDon> cacHoaDonThanhVien = new HashMap<>();
        public final List<PhieuThu> cacPhieuThuThanhVien = new ArrayList<>();
        private int boDemThanhVien2 = 1;

        @Override
        public Optional<HoaDon> findTheoSoHoaDon(String soHoaDon) {
            return cacHoaDonThanhVien.values().stream().filter(h -> soHoaDon.equals(h.getSoHoaDon())).findFirst();
        }

        @Override
        public Optional<HoaDon> getHoaDonTheoLuotKham(int maLuotKham) {
            return cacHoaDonThanhVien.values().stream().filter(h -> h.getMaLuotKham() == maLuotKham).findFirst();
        }

        @Override
        public List<HoaDon> getHoaDonTheoBenhNhan(int maBenhNhan) {
            return cacHoaDonThanhVien.values().stream().filter(h -> h.getMaBenhNhan() == maBenhNhan).toList();
        }

        @Override
        public HoaDon luu(HoaDon hoaDon) {
            if (hoaDon.getId() == null || hoaDon.getId() == 0) {
                hoaDon.setId(boDemThanhVien2++);
            }
            cacHoaDonThanhVien.put(hoaDon.getId(), hoaDon);
            return hoaDon;
        }

        @Override
        public void savePhieuThu(PhieuThu phieuThu) {
            cacPhieuThuThanhVien.add(phieuThu);
        }

        @Override
        public List<PhieuThu> getPhieuThuTheoHoaDon(int maHoaDon) {
            return cacPhieuThuThanhVien.stream().filter(p -> p.getMaHoaDon() == maHoaDon).toList();
        }

        @Override
        public void saveCongNo(CongNoBenhNhan congNo) {}

        @Override
        public Optional<CongNoBenhNhan> findCongNoTheoHoaDon(int maHoaDon) {
            return Optional.empty();
        }

        @Override
        public List<CongNoBenhNhan> getCongNoTheoBenhNhan(int maBenhNhan) {
            return List.of();
        }

        @Override
        public Optional<HoaDon> findTheoId(int id) {
            return Optional.ofNullable(cacHoaDonThanhVien.get(id));
        }

        @Override
        public List<HoaDon> getTatCa() {
            return new ArrayList<>(cacHoaDonThanhVien.values());
        }

        @Override
        public PhanTrangKetQua<HoaDon> getTheoTrang(int pageIndex, int pageSize, ITieuChiLoc<HoaDon> specification) {
            return new PhanTrangKetQua<>(new ArrayList<>(cacHoaDonThanhVien.values()), cacHoaDonThanhVien.size(), pageIndex, pageSize);
        }

        @Override
        public List<HoaDon> findTheoTieuChi(ITieuChiLoc<HoaDon> specification) {
            return new ArrayList<>(cacHoaDonThanhVien.values());
        }

        @Override
        public boolean tonTaiTheoTieuChi(ITieuChiLoc<HoaDon> specification) {
            return !cacHoaDonThanhVien.isEmpty();
        }

        @Override
        public int demTheoTieuChi(ITieuChiLoc<HoaDon> specification) {
            return cacHoaDonThanhVien.size();
        }

        @Override
        public void them(HoaDon entity) {
            luu(entity);
        }

        @Override
        public void capNhat(HoaDon entity) {
            luu(entity);
        }

        @Override
        public void xoa(HoaDon entity) {
            if (entity != null && entity.getId() != null) {
                cacHoaDonThanhVien.remove(entity.getId());
            }
        }
    }

    public static class InMemoryVisitRepository implements ILuotKhamRepository {
        public final Map<Integer, LuotKham> cacLuotKhamThanhVien = new HashMap<>();
        private int boDemThanhVien2 = 1;

        public LuotKham save(LuotKham v) {
            if (v.getId() == null || v.getId() == 0) {
                v.setId(boDemThanhVien2++);
            }
            cacLuotKhamThanhVien.put(v.getId(), v);
            return v;
        }

        @Override
        public List<LuotKham> getLuotKhamTheoBacSi(int maBacSi, LocalDate date) {
            return cacLuotKhamThanhVien.values().stream()
                    .filter(v -> v.getMaBacSi() != null && v.getMaBacSi() == maBacSi)
                    .toList();
        }

        @Override
        public int getSoThuTuKeTiep(int maCoSo, int maKhoa, LocalDate date) {
            return boDemThanhVien2;
        }

        @Override
        public Optional<LuotKham> findTheoId(int id) {
            return Optional.ofNullable(cacLuotKhamThanhVien.get(id));
        }

        @Override
        public List<LuotKham> getTatCa() {
            return new ArrayList<>(cacLuotKhamThanhVien.values());
        }

        @Override
        public PhanTrangKetQua<LuotKham> getTheoTrang(int pageIndex, int pageSize, ITieuChiLoc<LuotKham> specification) {
            return new PhanTrangKetQua<>(new ArrayList<>(cacLuotKhamThanhVien.values()), cacLuotKhamThanhVien.size(), pageIndex, pageSize);
        }

        @Override
        public List<LuotKham> findTheoTieuChi(ITieuChiLoc<LuotKham> specification) {
            return new ArrayList<>(cacLuotKhamThanhVien.values());
        }

        @Override
        public boolean tonTaiTheoTieuChi(ITieuChiLoc<LuotKham> specification) {
            return !cacLuotKhamThanhVien.isEmpty();
        }

        @Override
        public int demTheoTieuChi(ITieuChiLoc<LuotKham> specification) {
            return cacLuotKhamThanhVien.size();
        }

        @Override
        public void them(LuotKham entity) {
            save(entity);
        }

        @Override
        public void capNhat(LuotKham entity) {
            save(entity);
        }

        @Override
        public void xoa(LuotKham entity) {
            if (entity != null && entity.getId() != null) {
                cacLuotKhamThanhVien.remove(entity.getId());
            }
        }
    }

    public static class InMemoryKhoRepository implements IKhoRepository {
        public final Map<Integer, MatHang> cacPhanTuThanhVien = new HashMap<>();
        public final Map<Integer, TonKho> cacLoThanhVien = new HashMap<>();
        private int phanTuBoDem = 1;
        private int loBoDem = 1;

        @Override
        public Optional<MatHang> findMatHangTheoId(int id) {
            return Optional.ofNullable(cacPhanTuThanhVien.get(id));
        }

        @Override
        public Optional<MatHang> findMatHangTheoMa(String code) {
            return cacPhanTuThanhVien.values().stream().filter(i -> code.equals(i.getMaItem())).findFirst();
        }

        @Override
        public MatHang saveMatHang(MatHang item) {
            if (item.getId() == null || item.getId() == 0) {
                item.setId(phanTuBoDem++);
            }
            cacPhanTuThanhVien.put(item.getId(), item);
            return item;
        }

        @Override
        public List<MatHang> findMatHang(String keyword, Boolean hoatDong) {
            return new ArrayList<>(cacPhanTuThanhVien.values());
        }

        @Override
        public Optional<Kho> findKhoTheoId(int id) {
            return Optional.empty();
        }

        @Override
        public List<TonKho> getDanhSachLoConTon(int maKho, int maItem) {
            return cacLoThanhVien.values().stream()
                    .filter(b -> b.getMaKho() == maKho && b.getMaItem() == maItem)
                    .toList();
        }

        @Override
        public List<TonKho> getDanhSachLoTheoKho(int maKho) {
            return cacLoThanhVien.values().stream()
                    .filter(b -> b.getMaKho() == maKho)
                    .toList();
        }

        @Override
        public Optional<TonKho> findLoTheoId(int id) {
            return Optional.ofNullable(cacLoThanhVien.get(id));
        }

        @Override
        public TonKho saveTonKho(TonKho tonKho) {
            if (tonKho.getId() == null || tonKho.getId() == 0) {
                tonKho.setId(loBoDem++);
            }
            cacLoThanhVien.put(tonKho.getId(), tonKho);
            return tonKho;
        }

        @Override
        public PhieuNhapKho savePhieuNhapKho(PhieuNhapKho phieuNhapKho) { return phieuNhapKho; }

        @Override
        public Optional<PhieuNhapKho> findPhieuNhapKhoTheoId(int id) { return Optional.empty(); }

        @Override
        public PhieuXuatKho savePhieuXuatKho(PhieuXuatKho phieuXuatKho) { return phieuXuatKho; }

        @Override
        public Optional<PhieuXuatKho> findPhieuXuatKhoTheoId(int id) { return Optional.empty(); }

        @Override
        public DonDatHang saveYeuCauMuaHang(DonDatHang donDatHang) { return donDatHang; }

        @Override
        public Optional<DonDatHang> findYeuCauMuaHangTheoId(int id) { return Optional.empty(); }

        @Override
        public KiemKe savePhieuKiemKe(KiemKe stocktake) { return stocktake; }

        @Override
        public Optional<KiemKe> findPhieuKiemKeTheoId(int id) { return Optional.empty(); }
    }

    public static class RecordingAuditWritePort implements IKiemToanWriteRepository {
        public final List<HeThongKiemToanNhapLieu> heThongCacKiemToan = new ArrayList<>();
        public final List<YTeRecordKiemToanNhapLieu> benhAnCacKiemToan = new ArrayList<>();

        @Override
        public void recordTrongGiaoDichHienTai(HeThongKiemToanNhapLieu entry) {
            heThongCacKiemToan.add(entry);
        }

        @Override
        public void recordDocLap(HeThongKiemToanNhapLieu entry) {
            heThongCacKiemToan.add(entry);
        }

        @Override
        public void recordBenhAnTrongGiaoDichHienTai(YTeRecordKiemToanNhapLieu entry) {
            benhAnCacKiemToan.add(entry);
        }

        @Override
        public void recordBenhAnDocLap(YTeRecordKiemToanNhapLieu entry) {
            benhAnCacKiemToan.add(entry);
        }
    }
}

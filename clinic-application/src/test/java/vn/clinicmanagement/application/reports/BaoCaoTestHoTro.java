package vn.clinicmanagement.application.reports;

import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;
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
import vn.clinicmanagement.domain.repositories.ITieuChuan;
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
        public Optional<HoaDon> getBySoHoaDon(String soHoaDon) {
            return cacHoaDonThanhVien.values().stream().filter(h -> soHoaDon.equals(h.getSoHoaDon())).findFirst();
        }

        @Override
        public Optional<HoaDon> getByLuotKham(int maLuotKham) {
            return cacHoaDonThanhVien.values().stream().filter(h -> h.getMaLuotKham() == maLuotKham).findFirst();
        }

        @Override
        public List<HoaDon> getByBenhNhan(int maBenhNhan) {
            return cacHoaDonThanhVien.values().stream().filter(h -> h.getMaBenhNhan() == maBenhNhan).toList();
        }

        @Override
        public HoaDon save(HoaDon hoaDon) {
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
        public List<PhieuThu> getPhieuThuByHoaDon(int maHoaDon) {
            return cacPhieuThuThanhVien.stream().filter(p -> p.getMaHoaDon() == maHoaDon).toList();
        }

        @Override
        public void saveCongNo(CongNoBenhNhan congNo) {}

        @Override
        public Optional<CongNoBenhNhan> getCongNoByHoaDon(int maHoaDon) {
            return Optional.empty();
        }

        @Override
        public List<CongNoBenhNhan> getCongNoByBenhNhan(int maBenhNhan) {
            return List.of();
        }

        @Override
        public Optional<HoaDon> getById(int id) {
            return Optional.ofNullable(cacHoaDonThanhVien.get(id));
        }

        @Override
        public List<HoaDon> getAll() {
            return new ArrayList<>(cacHoaDonThanhVien.values());
        }

        @Override
        public PhanTrangKetQua<HoaDon> getPaged(int pageIndex, int pageSize, ITieuChuan<HoaDon> specification) {
            return new PhanTrangKetQua<>(new ArrayList<>(cacHoaDonThanhVien.values()), cacHoaDonThanhVien.size(), pageIndex, pageSize);
        }

        @Override
        public List<HoaDon> find(ITieuChuan<HoaDon> specification) {
            return new ArrayList<>(cacHoaDonThanhVien.values());
        }

        @Override
        public boolean exists(ITieuChuan<HoaDon> specification) {
            return !cacHoaDonThanhVien.isEmpty();
        }

        @Override
        public int count(ITieuChuan<HoaDon> specification) {
            return cacHoaDonThanhVien.size();
        }

        @Override
        public void add(HoaDon entity) {
            save(entity);
        }

        @Override
        public void update(HoaDon entity) {
            save(entity);
        }

        @Override
        public void delete(HoaDon entity) {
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
        public List<LuotKham> getVisitsByDoctor(int maBacSi, LocalDate date) {
            return cacLuotKhamThanhVien.values().stream()
                    .filter(v -> v.getMaBacSi() != null && v.getMaBacSi() == maBacSi)
                    .toList();
        }

        @Override
        public int getNextQueueNumber(int maCoSo, int maKhoa, LocalDate date) {
            return boDemThanhVien2;
        }

        @Override
        public Optional<LuotKham> getById(int id) {
            return Optional.ofNullable(cacLuotKhamThanhVien.get(id));
        }

        @Override
        public List<LuotKham> getAll() {
            return new ArrayList<>(cacLuotKhamThanhVien.values());
        }

        @Override
        public PhanTrangKetQua<LuotKham> getPaged(int pageIndex, int pageSize, ITieuChuan<LuotKham> specification) {
            return new PhanTrangKetQua<>(new ArrayList<>(cacLuotKhamThanhVien.values()), cacLuotKhamThanhVien.size(), pageIndex, pageSize);
        }

        @Override
        public List<LuotKham> find(ITieuChuan<LuotKham> specification) {
            return new ArrayList<>(cacLuotKhamThanhVien.values());
        }

        @Override
        public boolean exists(ITieuChuan<LuotKham> specification) {
            return !cacLuotKhamThanhVien.isEmpty();
        }

        @Override
        public int count(ITieuChuan<LuotKham> specification) {
            return cacLuotKhamThanhVien.size();
        }

        @Override
        public void add(LuotKham entity) {
            save(entity);
        }

        @Override
        public void update(LuotKham entity) {
            save(entity);
        }

        @Override
        public void delete(LuotKham entity) {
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
        public Optional<MatHang> getItemById(int id) {
            return Optional.ofNullable(cacPhanTuThanhVien.get(id));
        }

        @Override
        public Optional<MatHang> getItemByCode(String code) {
            return cacPhanTuThanhVien.values().stream().filter(i -> code.equals(i.getMaItem())).findFirst();
        }

        @Override
        public MatHang saveItem(MatHang item) {
            if (item.getId() == null || item.getId() == 0) {
                item.setId(phanTuBoDem++);
            }
            cacPhanTuThanhVien.put(item.getId(), item);
            return item;
        }

        @Override
        public List<MatHang> searchItems(String keyword, Boolean hoatDong) {
            return new ArrayList<>(cacPhanTuThanhVien.values());
        }

        @Override
        public Optional<Kho> getKhoById(int id) {
            return Optional.empty();
        }

        @Override
        public List<TonKho> getAvailableBatches(int maKho, int maItem) {
            return cacLoThanhVien.values().stream()
                    .filter(b -> b.getMaKho() == maKho && b.getMaItem() == maItem)
                    .toList();
        }

        @Override
        public List<TonKho> getBatchesByKho(int maKho) {
            return cacLoThanhVien.values().stream()
                    .filter(b -> b.getMaKho() == maKho)
                    .toList();
        }

        @Override
        public Optional<TonKho> getBatchById(int id) {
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
        public Optional<PhieuNhapKho> getPhieuNhapKhoById(int id) { return Optional.empty(); }

        @Override
        public PhieuXuatKho savePhieuXuatKho(PhieuXuatKho phieuXuatKho) { return phieuXuatKho; }

        @Override
        public Optional<PhieuXuatKho> getPhieuXuatKhoById(int id) { return Optional.empty(); }

        @Override
        public DonDatHang savePurchaseOrder(DonDatHang donDatHang) { return donDatHang; }

        @Override
        public Optional<DonDatHang> getPurchaseOrderById(int id) { return Optional.empty(); }

        @Override
        public KiemKe saveStocktake(KiemKe stocktake) { return stocktake; }

        @Override
        public Optional<KiemKe> getStocktakeById(int id) { return Optional.empty(); }
    }

    public static class RecordingAuditWritePort implements KiemToanWriteConnection {
        public final List<HeThongKiemToanNhapLieu> heThongCacKiemToan = new ArrayList<>();
        public final List<YTeRecordKiemToanNhapLieu> benhAnCacKiemToan = new ArrayList<>();

        @Override
        public void appendInCurrentTransaction(HeThongKiemToanNhapLieu entry) {
            heThongCacKiemToan.add(entry);
        }

        @Override
        public void appendIndependently(HeThongKiemToanNhapLieu entry) {
            heThongCacKiemToan.add(entry);
        }

        @Override
        public void appendMedicalRecordInCurrentTransaction(YTeRecordKiemToanNhapLieu entry) {
            benhAnCacKiemToan.add(entry);
        }

        @Override
        public void appendMedicalRecordIndependently(YTeRecordKiemToanNhapLieu entry) {
            benhAnCacKiemToan.add(entry);
        }
    }
}

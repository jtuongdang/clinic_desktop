package vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon;

import vn.clinicmanagement.domain.billing.ChiTietHoaDon;
import vn.clinicmanagement.domain.billing.CongNoBenhNhan;
import vn.clinicmanagement.domain.billing.HoaDon;
import vn.clinicmanagement.domain.billing.PhieuHoanTra;
import vn.clinicmanagement.domain.billing.PhieuThu;
import vn.clinicmanagement.domain.repositories.IHoaDonRepository;
import vn.clinicmanagement.domain.repositories.ITieuChiLoc;
import vn.clinicmanagement.domain.repositories.PhanTrangKetQua;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Lưu hóa đơn và các bản ghi viện phí trên SQL Server. */
public final class HoaDonRepository implements IHoaDonRepository {
    private final HoaDonTruyVan truyVan;
    private final HoaDonGhi ghiHoaDon;
    private final SoThuHoanCongNoJdbc soCaiThanhVien;

    public HoaDonRepository(JdbcConnectionProvider connections) {
        Objects.requireNonNull(connections, "connections");
        this.truyVan = new HoaDonTruyVan(connections);
        this.ghiHoaDon = new HoaDonGhi(connections);
        this.soCaiThanhVien = new SoThuHoanCongNoJdbc(connections);
    }

    @Override
    public Optional<HoaDon> findTheoId(int id) {
        return truyVan.findTheoId(id);
    }

    @Override
    public Optional<HoaDon> findTheoSoHoaDon(String soHoaDon) {
        return truyVan.findTheoSoHoaDon(soHoaDon);
    }

    @Override
    public Optional<HoaDon> getHoaDonTheoLuotKham(int maLuotKham) {
        return truyVan.getHoaDonTheoLuotKham(maLuotKham);
    }

    @Override
    public List<HoaDon> getHoaDonTheoBenhNhan(int maBenhNhan) {
        return truyVan.getHoaDonTheoBenhNhan(maBenhNhan);
    }

    @Override
    public HoaDon luu(HoaDon invoice) {
        Objects.requireNonNull(invoice, "invoice");
        if (invoice.getSoHoaDon() == null || invoice.getSoHoaDon().isBlank()
                || invoice.getMaLuotKham() <= 0 || invoice.getMaBenhNhan() <= 0 || invoice.getMaCoSo() <= 0
                || invoice.getNgayLap() == null || invoice.getTongTien() == null
                || invoice.getSoTienBaoHiemChiTra() == null || invoice.getSoTienBenhNhanChiTra() == null
                || invoice.getDaThanhToan() == null || invoice.getSoTienTamUng() == null
                || invoice.getSoTienGiamGia() == null || invoice.getChietKhauPhanTram() == null
                || invoice.getSoTienHoanTra() == null || invoice.getTrangThai() == null
                || invoice.getChiTietHoaDons() == null) {
            throw new IllegalArgumentException("Invoice number, visit, patient, and facility are required.");
        }
        for (ChiTietHoaDon dongChiTiet : invoice.getChiTietHoaDons()) {
            if (dongChiTiet == null || dongChiTiet.getLoaiDoiTuong() == null || dongChiTiet.getMoTa() == null
                    || dongChiTiet.getSoLuong() == null || dongChiTiet.getDonGia() == null) {
                throw new IllegalArgumentException("Invoice lines require type, description, quantity, and price.");
            }
        }
        return ghiHoaDon.luu(invoice);
    }

    @Override public void savePhieuThu(PhieuThu receipt) { soCaiThanhVien.savePhieuThu(receipt); }
    @Override public List<PhieuThu> getPhieuThuTheoHoaDon(int maHoaDon) { return soCaiThanhVien.getPhieuThuTheoHoaDon(maHoaDon); }
    @Override public void savePhieuHoanTra(PhieuHoanTra refund) { soCaiThanhVien.savePhieuHoanTra(refund); }
    @Override public List<PhieuHoanTra> getPhieuHoanTraTheoHoaDon(int maHoaDon) { return soCaiThanhVien.getPhieuHoanTraTheoHoaDon(maHoaDon); }
    @Override public void saveCongNo(CongNoBenhNhan debt) { soCaiThanhVien.saveCongNo(debt); }
    @Override public Optional<CongNoBenhNhan> findCongNoTheoHoaDon(int maHoaDon) { return soCaiThanhVien.findCongNoTheoHoaDon(maHoaDon); }
    @Override public List<CongNoBenhNhan> getCongNoTheoBenhNhan(int maBenhNhan) { return soCaiThanhVien.getCongNoTheoBenhNhan(maBenhNhan); }

    @Override
    public List<HoaDon> getTatCa() {
        return truyVan.getTatCa();
    }

    @Override
    public PhanTrangKetQua<HoaDon> getTheoTrang(int pageIndex, int pageSize, ITieuChiLoc<HoaDon> specification) {
        int trang = Math.max(1, pageIndex);
        int kichThuoc = Math.max(1, Math.min(500, pageSize));
        if (specification == null) {
            int tong = truyVan.countActive();
            List<HoaDon> rows = truyVan.getPage((trang - 1) * kichThuoc, kichThuoc);
            return new PhanTrangKetQua<>(rows, tong, trang, kichThuoc);
        }
        List<HoaDon> cacHoaDon = findTheoTieuChi(specification);
        int tu = (int) Math.min((long) (trang - 1) * kichThuoc, cacHoaDon.size());
        int to = Math.min(tu + kichThuoc, cacHoaDon.size());
        return new PhanTrangKetQua<>(cacHoaDon.subList(tu, to), cacHoaDon.size(), trang, kichThuoc);
    }

    @Override
    public List<HoaDon> findTheoTieuChi(ITieuChiLoc<HoaDon> specification) {
        List<HoaDon> cacHoaDon = getTatCa();
        return specification == null ? cacHoaDon : cacHoaDon.stream().filter(specification.toPredicate()).toList();
    }

    @Override
    public boolean tonTaiTheoTieuChi(ITieuChiLoc<HoaDon> specification) {
        return !findTheoTieuChi(specification).isEmpty();
    }

    @Override
    public int demTheoTieuChi(ITieuChiLoc<HoaDon> specification) {
        return findTheoTieuChi(specification).size();
    }

    @Override
    public void them(HoaDon invoice) {
        if (invoice.getId() != null) throw new IllegalArgumentException("Cannot add an invoice that already has an ID.");
        luu(invoice);
    }

    @Override
    public void capNhat(HoaDon invoice) {
        if (invoice.getId() == null) throw new IllegalArgumentException("Cannot update an invoice without an ID.");
        luu(invoice);
    }

    @Override
    public void xoa(HoaDon invoice) {
        ghiHoaDon.xoa(invoice);
    }

    @Override
    public int getMucHuongTheoThe(int patientId, java.time.LocalDate date) {
        return truyVan.getMucHuongTheoThe(patientId, date);
    }
}

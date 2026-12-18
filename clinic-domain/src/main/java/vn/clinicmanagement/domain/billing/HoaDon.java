package vn.clinicmanagement.domain.billing;

import vn.clinicmanagement.domain.billing.valueobjects.ThongTinHoaDonDienTu;
import vn.clinicmanagement.domain.common.BaseEntity;
import vn.clinicmanagement.domain.common.IAggregateRoot;
import vn.clinicmanagement.domain.common.valueobjects.Tien;
import vn.clinicmanagement.domain.common.enums.PhuongThucThanhToan;
import vn.clinicmanagement.domain.common.enums.TrangThaiHoaDon;
import vn.clinicmanagement.domain.common.events.HoaDonDaTaoSuKien;
import vn.clinicmanagement.domain.common.events.ThanhToanDaGhiNhanSuKien;
import vn.clinicmanagement.domain.examination.LuotKham;
import vn.clinicmanagement.domain.facility.CoSo;
import vn.clinicmanagement.domain.patient.BenhNhan;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class HoaDon extends BaseEntity<Integer> implements IAggregateRoot {
    private String soHoaDon = "";
    private int maLuotKham;
    private int maBenhNhan;
    private int maCoSo;
    private LocalDateTime ngayLap = LocalDateTime.now();
    private BigDecimal tongTien = BigDecimal.ZERO;
    private BigDecimal soTienBaoHiemChiTra = BigDecimal.ZERO;
    private BigDecimal soTienBenhNhanChiTra = BigDecimal.ZERO;
    private BigDecimal daThanhToan = BigDecimal.ZERO;
    private TrangThaiHoaDon trangThai = TrangThaiHoaDon.CHO_THANH_TOAN;
    private String ghiChu = "";

    // Bổ sung tạm ứng, miễn giảm & hóa đơn điện tử VAT
    private BigDecimal soTienTamUng = BigDecimal.ZERO;
    private BigDecimal soTienGiamGia = BigDecimal.ZERO;
    private BigDecimal chietKhauPhanTram = BigDecimal.ZERO;
    private String lyDoGiamGia = "";
    private BigDecimal soTienHoanTra = BigDecimal.ZERO;
    private String soHoaDonDienTu = "";
    private String maTraCuuHddt = "";

    private LuotKham luotKham;
    private BenhNhan benhNhan;
    private CoSo coSo;
    private List<ChiTietHoaDon> chiTietHoaDons = new ArrayList<>();
    private List<PhieuThu> phieuThus = new ArrayList<>();
    private List<PhieuHoanTra> phieuHoanTras = new ArrayList<>();
    private CongNoBenhNhan congNoBenhNhan;

    public HoaDon() {}

    /** Tính lại nghĩa vụ thanh toán từ các khoản phí còn hiệu lực. */
    public void recalculateCharges() {
        if (trangThai == TrangThaiHoaDon.DA_HUY) {
            throw new IllegalStateException("Hóa đơn đã hủy không được cập nhật chi phí.");
        }
        BigDecimal tong = BigDecimal.ZERO;
        BigDecimal dongChiTietBhyt = BigDecimal.ZERO;
        BigDecimal dongChiTietGiamGia = BigDecimal.ZERO;
        boolean coDongChiTietBenChiTraTach = false;
        for (ChiTietHoaDon dongChiTiet : chiTietHoaDons) {
            if (dongChiTiet == null || dongChiTiet.isDeleted()) continue;
            BigDecimal lt = dongChiTiet.getThanhTien();
            tong = tong.add(lt);
            dongChiTietBhyt = dongChiTietBhyt.add(dongChiTiet.getSoTienBHYT());
            dongChiTietGiamGia = dongChiTietGiamGia.add(dongChiTiet.getSoTienMienGiam());
            if (dongChiTiet.getSoTienBHYT().signum() > 0 || dongChiTiet.getSoTienMienGiam().signum() > 0
                    || "BHYT".equalsIgnoreCase(dongChiTiet.getDoiTuongThanhToan())
                    || "BHYT_DICH_VU".equalsIgnoreCase(dongChiTiet.getDoiTuongThanhToan())
                    || "MIEN_PHI".equalsIgnoreCase(dongChiTiet.getDoiTuongThanhToan())) {
                coDongChiTietBenChiTraTach = true;
            }
            dongChiTiet.setSoTienBenhNhan(lt.subtract(dongChiTiet.getSoTienBHYT()).subtract(dongChiTiet.getSoTienMienGiam()).max(BigDecimal.ZERO));
        }
        if (coDongChiTietBenChiTraTach) {
            soTienBaoHiemChiTra = dongChiTietBhyt;
        }
        BigDecimal copay = tong.subtract(soTienBaoHiemChiTra)
                .subtract(dongChiTietGiamGia)
                .subtract(soTienTamUng)
                .subtract(soTienGiamGia)
                .max(BigDecimal.ZERO);
        if (copay.compareTo(daThanhToan) < 0) {
            throw new IllegalStateException("Chi phí mới thấp hơn số đã thu. Vui lòng liên hệ thu ngân để hoàn tiền.");
        }
        tongTien = tong;
        soTienBenhNhanChiTra = copay;
        trangThai = copay.compareTo(daThanhToan) <= 0 ? TrangThaiHoaDon.DA_THANH_TOAN
                : daThanhToan.signum() == 0 ? TrangThaiHoaDon.CHO_THANH_TOAN
                : TrangThaiHoaDon.THANH_TOAN_MOT_PHAN;
    }

    /**
     * Tính lại hóa đơn sau khi chuyển đối tượng thanh toán từng dòng.
     * Cho phép nghĩa vụ bệnh nhân mới thấp hơn số tiền đã thu ròng (`daThanhToan`),
     * phần dư được theo dõi qua `getPendingRefundAmount()` để Thu ngân chi hoàn tiền mặt qua `PhieuHoanTra`.
     */
    public void recalculateAfterPayerChange() {
        if (trangThai == TrangThaiHoaDon.DA_HUY) {
            throw new IllegalStateException("Hóa đơn đã hủy không được cập nhật chi phí.");
        }
        BigDecimal tong = BigDecimal.ZERO;
        BigDecimal dongChiTietBhyt = BigDecimal.ZERO;
        BigDecimal dongChiTietGiamGia = BigDecimal.ZERO;
        for (ChiTietHoaDon dongChiTiet : chiTietHoaDons) {
            if (dongChiTiet == null || dongChiTiet.isDeleted()) continue;
            BigDecimal lt = dongChiTiet.getThanhTien();
            tong = tong.add(lt);
            dongChiTietBhyt = dongChiTietBhyt.add(dongChiTiet.getSoTienBHYT());
            dongChiTietGiamGia = dongChiTietGiamGia.add(dongChiTiet.getSoTienMienGiam());
            dongChiTiet.setSoTienBenhNhan(lt.subtract(dongChiTiet.getSoTienBHYT()).subtract(dongChiTiet.getSoTienMienGiam()).max(BigDecimal.ZERO));
        }
        tongTien = tong;
        soTienBaoHiemChiTra = dongChiTietBhyt;
        BigDecimal copay = tong.subtract(soTienBaoHiemChiTra)
                .subtract(dongChiTietGiamGia)
                .subtract(soTienTamUng)
                .subtract(soTienGiamGia)
                .max(BigDecimal.ZERO);
        soTienBenhNhanChiTra = copay;
        trangThai = copay.compareTo(daThanhToan) <= 0 ? TrangThaiHoaDon.DA_THANH_TOAN
                : daThanhToan.signum() == 0 ? TrangThaiHoaDon.CHO_THANH_TOAN
                : TrangThaiHoaDon.THANH_TOAN_MOT_PHAN;
    }

    public BigDecimal getTotalServiceDiscountAmount() {
        if (chiTietHoaDons == null) return BigDecimal.ZERO;
        return chiTietHoaDons.stream()
                .filter(line -> line != null && !line.isDeleted())
                .map(ChiTietHoaDon::getSoTienMienGiam)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Số tiền đang thừa cần Thu ngân chi hoàn trả bệnh nhân = max(0, daThanhToan - soTienBenhNhanChiTra). */
    public BigDecimal getPendingRefundAmount() {
        BigDecimal paid = daThanhToan != null ? daThanhToan : BigDecimal.ZERO;
        BigDecimal copay = soTienBenhNhanChiTra != null ? soTienBenhNhanChiTra : BigDecimal.ZERO;
        return paid.subtract(copay).max(BigDecimal.ZERO);
    }

    /** Số tiền bệnh nhân còn nợ = max(0, soTienBenhNhanChiTra - daThanhToan). */
    public BigDecimal getRemainingAmount() {
        BigDecimal paid = daThanhToan != null ? daThanhToan : BigDecimal.ZERO;
        BigDecimal copay = soTienBenhNhanChiTra != null ? soTienBenhNhanChiTra : BigDecimal.ZERO;
        return copay.subtract(paid).max(BigDecimal.ZERO);
    }

    public BigDecimal patientAmountFor(BigDecimal total) {
        return total.subtract(soTienBaoHiemChiTra)
                .subtract(getTotalServiceDiscountAmount())
                .subtract(soTienTamUng)
                .subtract(soTienGiamGia).max(BigDecimal.ZERO);
    }

    /** Ghi nhận chi hoàn tiền mặt/chuyển khoản cho bệnh nhân thông qua chứng từ `PhieuHoanTra` độc lập. */
    public PhieuHoanTra recordRefund(BigDecimal amount, PhuongThucThanhToan phuongThuc, int nguoiHoan, String lyDo) {
        if (trangThai == TrangThaiHoaDon.DA_HUY) {
            throw new IllegalStateException("Hóa đơn đã bị hủy, không thể hoàn tiền.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Số tiền hoàn trả phải lớn hơn 0.");
        }
        BigDecimal dangCho = getPendingRefundAmount();
        if (amount.compareTo(dangCho) > 0) {
            throw new IllegalArgumentException(
                    String.format("Số tiền hoàn trả (%s) vượt quá số tiền cần hoàn (%s).",
                            amount.toPlainString(), dangCho.toPlainString()));
        }
        this.daThanhToan = this.daThanhToan.subtract(amount);
        this.soTienHoanTra = (this.soTienHoanTra != null ? this.soTienHoanTra : BigDecimal.ZERO).add(amount);

        PhieuHoanTra pht = new PhieuHoanTra();
        pht.setMaHoaDon(getId() != null ? getId() : 0);
        pht.setSoTien(amount);
        pht.setPhuongThuc(phuongThuc != null ? phuongThuc : PhuongThucThanhToan.TIEN_MAT);
        pht.setNguoiHoan(nguoiHoan);
        pht.setLyDo(lyDo != null ? lyDo : "");
        this.phieuHoanTras.add(pht);

        if (this.daThanhToan.compareTo(this.soTienBenhNhanChiTra) >= 0) {
            this.trangThai = TrangThaiHoaDon.DA_THANH_TOAN;
        } else if (this.daThanhToan.signum() > 0) {
            this.trangThai = TrangThaiHoaDon.THANH_TOAN_MOT_PHAN;
        } else {
            this.trangThai = TrangThaiHoaDon.CHO_THANH_TOAN;
        }
        return pht;
    }

    public void addChiTiet(ChiTietHoaDon item) {
        if (item != null) {
            item.setHoaDon(this);
            if (this.getId() != null) {
                item.setMaHoaDon(this.getId());
            }
            this.chiTietHoaDons.add(item);
        }
    }

    public void recordPayment(BigDecimal amount, PhuongThucThanhToan phuongThuc, int nguoiThu, String ghiChu) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Số tiền thanh toán phải > 0.");
        }
        this.daThanhToan = this.daThanhToan.add(amount);
        PhieuThu pt = new PhieuThu();
        pt.setMaHoaDon(getId() != null ? getId() : 0);
        pt.setSoTien(amount);
        pt.setPhuongThuc(phuongThuc);
        pt.setNguoiThu(nguoiThu);
        pt.setGhiChu(ghiChu);
        this.phieuThus.add(pt);

        if (this.daThanhToan.compareTo(this.soTienBenhNhanChiTra) >= 0) {
            this.trangThai = TrangThaiHoaDon.DA_THANH_TOAN;
        } else {
            this.trangThai = TrangThaiHoaDon.THANH_TOAN_MOT_PHAN;
        }
        registerDomainEvent(new ThanhToanDaGhiNhanSuKien(getId() != null ? getId() : 0, amount, phuongThuc.name()));
    }

    public String getSoHoaDon() { return soHoaDon; }
    public void setSoHoaDon(String soHoaDon) { this.soHoaDon = soHoaDon; }
    public int getMaLuotKham() { return maLuotKham; }
    public void setMaLuotKham(int maLuotKham) { this.maLuotKham = maLuotKham; }
    public int getMaBenhNhan() { return maBenhNhan; }
    public void setMaBenhNhan(int maBenhNhan) { this.maBenhNhan = maBenhNhan; }
    public int getMaCoSo() { return maCoSo; }
    public void setMaCoSo(int maCoSo) { this.maCoSo = maCoSo; }
    public LocalDateTime getNgayLap() { return ngayLap; }
    public void setNgayLap(LocalDateTime ngayLap) { this.ngayLap = ngayLap; }
    public BigDecimal getTongTien() { return tongTien; }
    public void setTongTien(BigDecimal tongTien) { this.tongTien = tongTien; }
    public BigDecimal getSoTienBaoHiemChiTra() { return soTienBaoHiemChiTra; }
    public void setSoTienBaoHiemChiTra(BigDecimal soTienBaoHiemChiTra) { this.soTienBaoHiemChiTra = soTienBaoHiemChiTra; }
    public BigDecimal getSoTienBenhNhanChiTra() { return soTienBenhNhanChiTra; }
    public void setSoTienBenhNhanChiTra(BigDecimal soTienBenhNhanChiTra) { this.soTienBenhNhanChiTra = soTienBenhNhanChiTra; }
    public BigDecimal getDaThanhToan() { return daThanhToan; }
    public void setDaThanhToan(BigDecimal daThanhToan) { this.daThanhToan = daThanhToan; }
    public TrangThaiHoaDon getTrangThai() { return trangThai; }
    public void setTrangThai(TrangThaiHoaDon trangThai) { this.trangThai = trangThai; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }

    public BigDecimal getSoTienTamUng() { return soTienTamUng; }
    public void setSoTienTamUng(BigDecimal soTienTamUng) { this.soTienTamUng = soTienTamUng; }
    public BigDecimal getSoTienGiamGia() { return soTienGiamGia; }
    public void setSoTienGiamGia(BigDecimal soTienGiamGia) { this.soTienGiamGia = soTienGiamGia; }
    public BigDecimal getChietKhauPhanTram() { return chietKhauPhanTram; }
    public void setChietKhauPhanTram(BigDecimal chietKhauPhanTram) { this.chietKhauPhanTram = chietKhauPhanTram; }
    public String getLyDoGiamGia() { return lyDoGiamGia; }
    public void setLyDoGiamGia(String lyDoGiamGia) { this.lyDoGiamGia = lyDoGiamGia; }
    public BigDecimal getSoTienHoanTra() { return soTienHoanTra; }
    public void setSoTienHoanTra(BigDecimal soTienHoanTra) { this.soTienHoanTra = soTienHoanTra; }
    public String getSoHoaDonDienTu() { return soHoaDonDienTu; }
    public void setSoHoaDonDienTu(String soHoaDonDienTu) { this.soHoaDonDienTu = soHoaDonDienTu; }
    public String getMaTraCuuHddt() { return maTraCuuHddt; }
    public void setMaTraCuuHddt(String maTraCuuHddt) { this.maTraCuuHddt = maTraCuuHddt; }

    public LuotKham getLuotKham() { return luotKham; }
    public void setLuotKham(LuotKham luotKham) { this.luotKham = luotKham; }
    public BenhNhan getBenhNhan() { return benhNhan; }
    public void setBenhNhan(BenhNhan benhNhan) { this.benhNhan = benhNhan; }
    public CoSo getCoSo() { return coSo; }
    public void setCoSo(CoSo coSo) { this.coSo = coSo; }
    public List<ChiTietHoaDon> getChiTietHoaDons() { return chiTietHoaDons; }
    public void setChiTietHoaDons(List<ChiTietHoaDon> chiTietHoaDons) { this.chiTietHoaDons = chiTietHoaDons; }
    public List<PhieuThu> getPhieuThus() { return phieuThus; }
    public void setPhieuThu(List<PhieuThu> phieuThus) { this.phieuThus = phieuThus; }
    public List<PhieuHoanTra> getPhieuHoanTras() { return phieuHoanTras; }
    public void setPhieuHoanTras(List<PhieuHoanTra> phieuHoanTras) {
        this.phieuHoanTras = phieuHoanTras != null ? phieuHoanTras : new ArrayList<>();
    }
    public ThongTinHoaDonDienTu getThongTinHddt() {
        return new ThongTinHoaDonDienTu(soHoaDonDienTu, maTraCuuHddt);
    }

    public void capNhatThongTinHddt(ThongTinHoaDonDienTu hddt) {
        ThongTinHoaDonDienTu hopLe = hddt != null ? hddt : ThongTinHoaDonDienTu.RONG;
        this.soHoaDonDienTu = hopLe.soHoaDonDienTu() != null ? hopLe.soHoaDonDienTu() : "";
        this.maTraCuuHddt = hopLe.maTraCuuHddt() != null ? hopLe.maTraCuuHddt() : "";
    }

    public Tien getTongTienVO() {
        return new Tien(tongTien != null ? tongTien : BigDecimal.ZERO);
    }

    public CongNoBenhNhan getCongNoBenhNhan() { return congNoBenhNhan; }
    public void setCongNoBenhNhan(CongNoBenhNhan congNoBenhNhan) { this.congNoBenhNhan = congNoBenhNhan; }
}

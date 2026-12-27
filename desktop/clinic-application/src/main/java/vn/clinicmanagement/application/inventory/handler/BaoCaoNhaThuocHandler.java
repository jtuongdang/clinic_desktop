package vn.clinicmanagement.application.inventory.handler;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.BaoCaoKetQua;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.FilterItem;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.FunctionalFoodConsultData;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.FunctionalFoodItem;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.LoaiBaoCao;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.XuatNhapTonOptions;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocBaoCaoRepository.XuatNhapTonPrintData;

// Dieu phoi bao cao nha thuoc voi nguon du lieu hien tai
public final class BaoCaoNhaThuocHandler extends vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen {
    private vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh report(int facility) {
        var c=nguCanhHienTai();
        if (phamViDuLieu(c,"BAO_CAO",vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_BAO_CAO_KHO).isEmpty()
                || c.idCoSo()!=facility) throw new SecurityException("Không có quyền xem báo cáo kho tại cơ sở này.");
        return c;
    }
    private List<Integer> warehouses(int facility,Integer warehouse) {
        var c=report(facility);
        if (warehouse!=null) {
            if (!khoTrongPhamVi(c,warehouse,"BAO_CAO",vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_BAO_CAO_KHO))
                throw new SecurityException("Kho ngoài phạm vi báo cáo.");
            return List.of(warehouse);
        }
        return cacKhoTrongPhamVi(c,"BAO_CAO",vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_BAO_CAO_KHO);
    }
    private BaoCaoKetQua merge(List<BaoCaoKetQua> tables) {
        if (tables.isEmpty()) return new BaoCaoKetQua("Báo cáo kho",List.of(),List.of(),"Không có kho trong phạm vi được giao.");
        if (tables.size() == 1) return tables.get(0);
        return new BaoCaoKetQua(tables.get(0).tieuDe(),tables.get(0).cacCot(),tables.stream().flatMap(t -> t.cacDong().stream()).toList(),"Dữ liệu trong "+tables.size()+" kho được phép xem.");
    }

    private final INhaThuocBaoCaoRepository duLieu;

    public BaoCaoNhaThuocHandler(INhaThuocBaoCaoRepository duLieu) {
        this.duLieu = Objects.requireNonNull(duLieu, "duLieu");
    }

    public BaoCaoKetQua getBaoCaoNhaThuoc(LoaiBaoCao loai, int maCoSo, Integer maKho, LocalDateTime tuNgay, LocalDateTime denNgay) {
        return getBaoCaoNhaThuoc(loai, maCoSo, maKho, tuNgay, denNgay, XuatNhapTonOptions.defaults());
    }

    private List<Integer> chonKho(int coSo, Integer kho, XuatNhapTonOptions o) {
        var allowed = warehouses(coSo, o.dsIdKho().isEmpty() ? kho : null);
        if (o.dsIdKho().isEmpty()) return allowed;
        if (!allowed.containsAll(o.dsIdKho())) throw new SecurityException("Kho ngoài phạm vi báo cáo.");
        return o.dsIdKho().stream().distinct().toList();
    }

    private XuatNhapTonOptions tuyChonTrongPhamVi(XuatNhapTonOptions o, int coSo) {
        var c = report(coSo);
        // Mỗi truy vấn nhận đúng một kho đã được kiểm tra quyền.
        return new XuatNhapTonOptions(o.nhomTheo(), o.sapXepTheo(), o.gopCungMa(), o.gopCungLoGiaHan(),
                o.baoGomMatHangDaKhoa(), o.boLocIn(), o.chiNguoiDungHienTai(), c.idNhanVien(), List.of(),
                o.boLocNhaCungCap(), o.boLocTacNhan(), o.boLocNguon());
    }

    public BaoCaoKetQua getBaoCaoNhaThuoc(LoaiBaoCao loai, int maCoSo, Integer maKho,
                                         LocalDateTime tuNgay, LocalDateTime denNgay, XuatNhapTonOptions options) {
        var c = report(maCoSo);
        var nhom = Objects.requireNonNull(loai).nhomChinh();
        if (nhom == LoaiBaoCao.DOANH_THU_NHA_THUOC || nhom == LoaiBaoCao.LOI_NHUAN_NHA_THUOC) {
            if (phamViDuLieu(c,"BAO_CAO",vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_BAO_CAO_DOANH_THU).isEmpty())
                throw new SecurityException("Không có quyền xem báo cáo doanh thu.");
        }
        var o = options == null ? XuatNhapTonOptions.defaults() : options;
        var cacKho = chonKho(maCoSo,maKho,o);
        var hopLe = tuyChonTrongPhamVi(o,maCoSo);
        var reports = cacKho.stream().map(k -> duLieu.getBaoCaoNhaThuoc(nhom,maCoSo,k,tuNgay,denNgay,hopLe)).toList();
        if (reports.isEmpty()) return new BaoCaoKetQua(nhom.title(),List.of(),List.of(),"Không có kho trong phạm vi được giao.");
        if (reports.size()==1) return reports.get(0);
        var rows = reports.stream().flatMap(t -> t.cacDong().stream()).toList();
        java.math.BigDecimal total = rows.stream().filter(row -> !row.isEmpty())
                .map(row -> row.get(row.size()-1)).filter(java.math.BigDecimal.class::isInstance)
                .map(java.math.BigDecimal.class::cast).reduce(java.math.BigDecimal.ZERO,java.math.BigDecimal::add);
        String label = nhom == LoaiBaoCao.LOI_NHUAN_NHA_THUOC ? "Lãi gộp" : nhom == LoaiBaoCao.DOANH_THU_NHA_THUOC ? "Doanh thu xuất bán" : "Tổng giá trị";
        String note = nhom == LoaiBaoCao.LOI_NHUAN_NHA_THUOC ? " · Chưa trừ chi phí vận hành."
                : nhom == LoaiBaoCao.DOANH_THU_NHA_THUOC ? " · Theo chứng từ xuất bán." : "";
        return new BaoCaoKetQua(nhom.title(), reports.get(0).cacCot(),rows,
                "Số dòng "+rows.size()+" · "+label+" "+java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(total)+"đ"+note);
    }

    public BaoCaoKetQua getDuLieuInBaoCaoNhaThuoc(LoaiBaoCao loai, int coSo, Integer kho,
                                                 LocalDateTime tu, LocalDateTime den, XuatNhapTonOptions o) {
        var c = report(coSo);
        if (phamViDuLieu(c,"BAO_CAO",vn.clinicmanagement.domain.common.enums.HanhDongQuyen.IN).isEmpty())
            throw new SecurityException("Không có quyền in báo cáo.");
        return getBaoCaoNhaThuoc(loai,coSo,kho,tu,den,o);
    }

    public BaoCaoKetQua getBaoCaoTuVanThucPhamChucNang(int maCoSo, LocalDateTime tuNgay, LocalDateTime denNgay) {
        report(maCoSo);
        return duLieu.getBaoCaoTuVanThucPhamChucNang(maCoSo, tuNgay, denNgay);
    }

    public BaoCaoKetQua getBaoCaoXuatNhapTon(int maCoSo,
             Integer maKho,
             LocalDateTime tuNgay,
             LocalDateTime denNgay,
             XuatNhapTonOptions tuyChon) {
        var o = tuyChon == null ? XuatNhapTonOptions.defaults() : tuyChon;
        var hopLe = tuyChonTrongPhamVi(o,maCoSo);
        return merge(chonKho(maCoSo,maKho,o).stream().map(k -> duLieu.getBaoCaoXuatNhapTon(maCoSo,k,tuNgay,denNgay,hopLe)).toList());
    }

    public List<FilterItem> getDanhSachKho(int maCoSo) {
        var c=report(maCoSo);
        return duLieu.getDanhSachKho(maCoSo).stream().filter(k -> khoTrongPhamVi(c,k.id(),"BAO_CAO",vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM_BAO_CAO_KHO)).toList();
    }

    public List<FilterItem> getDanhSachNguoiThucHien(int maCoSo) {
        report(maCoSo);
        return duLieu.getDanhSachNguoiThucHien(maCoSo);
    }

    public List<FilterItem> getDanhSachNhaCungCap(int maCoSo) {
        report(maCoSo);
        return duLieu.getDanhSachNhaCungCap(maCoSo);
    }

    public List<FunctionalFoodItem> getDanhSachThucPhamChucNang(int maCoSo) {
        var scope = yeuCauQuyen("DON_THUOC", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM);
        if (scope.idCoSo() != maCoSo) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
        return duLieu.getDanhSachThucPhamChucNang(maCoSo);
    }

    public XuatNhapTonPrintData getDuLieuInBaoCaoXuatNhapTon(int maCoSo,
             Integer maKho,
             LocalDateTime tuNgay,
             LocalDateTime denNgay,
             XuatNhapTonOptions tuyChon) {
        var c=report(maCoSo);
        if (phamViDuLieu(c,"BAO_CAO",vn.clinicmanagement.domain.common.enums.HanhDongQuyen.IN).isEmpty())
            throw new SecurityException("Không có quyền in báo cáo.");
        var o = tuyChon == null ? XuatNhapTonOptions.defaults() : tuyChon;
        var hopLe = tuyChonTrongPhamVi(o,maCoSo);
        var reports=chonKho(maCoSo,maKho,o).stream().map(k -> duLieu.getDuLieuInBaoCaoXuatNhapTon(maCoSo,k,tuNgay,denNgay,hopLe)).toList();
        return new XuatNhapTonPrintData(reports.size()==1?reports.get(0).tenKho():"Tổng hợp nhiều kho",reports.stream().flatMap(t -> t.cacDong().stream()).toList());
    }

    public FunctionalFoodConsultData getThongTinTuVanThucPhamChucNang(int maLuotKham, int maCoSo) {
        var scope = yeuCauQuyen("DON_THUOC", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM);
        if (scope.idCoSo() != maCoSo) throw new SecurityException("Cơ sở ngoài phạm vi phiên.");
        return duLieu.getThongTinTuVanTrongPhamVi(maLuotKham, maCoSo, khoaTheoPhamVi(scope, "DON_THUOC", vn.clinicmanagement.domain.common.enums.HanhDongQuyen.XEM));
    }
}

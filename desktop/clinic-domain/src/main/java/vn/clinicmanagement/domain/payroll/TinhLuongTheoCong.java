package vn.clinicmanagement.domain.payroll;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.*;

/** Tinh luong theo cham cong va lich lam viec. */
public final class TinhLuongTheoCong {
    private static final BigDecimal SO_KHONG=BigDecimal.ZERO;
    private static final BigDecimal SO_SAU_MUOI=BigDecimal.valueOf(60);
    private TinhLuongTheoCong() {}

    public record ChinhSach(BigDecimal ngayChuan, BigDecimal gioChuan, BigDecimal heSoTangCa,
                            BigDecimal donGiaKham, BigDecimal phuCapDem, BigDecimal thuongChuyenCan,
                            BigDecimal tyLeBaoHiem) {
        public ChinhSach {
            if(ngayChuan==null || gioChuan==null || ngayChuan.signum()<=0 || gioChuan.signum()<=0)
                throw new IllegalArgumentException("Ngày/giờ công chuẩn phải lớn hơn 0.");
            for(var giaTri:List.of(heSoTangCa,donGiaKham,phuCapDem,thuongChuyenCan,tyLeBaoHiem))
                if(giaTri.signum()<0)throw new IllegalArgumentException("Tham số lương không được âm.");
            if(tyLeBaoHiem.compareTo(BigDecimal.ONE)>0)throw new IllegalArgumentException("Tỷ lệ bảo hiểm không hợp lệ.");
        }
        public BigDecimal gioMoiCong(){return gioChuan.divide(ngayChuan,10,RoundingMode.HALF_UP);}
    }
    public record CaCong(int id, LocalDate ngay, String tenCa, LocalTime batDau, LocalTime ketThuc,
                         String trangThai, LocalDateTime vao, LocalDateTime ra) {}
    public record GhiTay(BigDecimal phuCap, BigDecimal thuLao, BigDecimal khauTru) {}
    public record KetQua(BigDecimal gioLam,BigDecimal gioPhep,BigDecimal gioTraLuong,BigDecimal congQuyDoi,
                         BigDecimal gioTangCa,BigDecimal luongTheoCong,BigDecimal tienTangCa,
                         BigDecimal phuCap,BigDecimal thuLao,BigDecimal khauTru,BigDecimal thucLinh) {}
    private record Khoang(LocalDateTime batDauKhoang,LocalDateTime ketThucKhoang) {}

    public static KetQua tinh(YearMonth thang,LocalDateTime thoiDiemTinh,LocalDate ngayVaoLam,LocalDate ngayNghiViec,
                              BigDecimal luongCoBan,BigDecimal heSoLuong,BigDecimal phuCapCoDinh,long soLuotKham,
                              ChinhSach chinhSach,List<CaCong> danhSachChamCong,GhiTay ghiTay) {
        Objects.requireNonNull(thang);Objects.requireNonNull(thoiDiemTinh);Objects.requireNonNull(chinhSach);
        for(var soTien:List.of(luongCoBan,heSoLuong,phuCapCoDinh))if(soTien.signum()<0)throw new IllegalArgumentException("Lương không được âm.");
        LocalDateTime dauKy=thang.atDay(1).atStartOfDay(),cuoiKy=thang.plusMonths(1).atDay(1).atStartOfDay();
        LocalDateTime mocBatDau=ngayVaoLam==null?dauKy:layMocMuonHon(dauKy,ngayVaoLam.atStartOfDay());
        LocalDateTime mocKetThuc=layMocSomHon(cuoiKy,thoiDiemTinh);
        if(ngayNghiViec!=null)mocKetThuc=layMocSomHon(mocKetThuc,ngayNghiViec.atStartOfDay());
        List<Khoang> cacKhoangLam=new ArrayList<>(),cacKhoangPhep=new ArrayList<>();
        boolean duChuyenCan=true;
        if(mocBatDau.isBefore(mocKetThuc))for(CaCong ca:danhSachChamCong) {
            if(ca.ngay()==null || ca.batDau()==null || ca.ketThuc()==null)continue;
            LocalDateTime batDauKhoang=ca.ngay().atTime(ca.batDau());
            LocalDateTime ketThucKhoang=ca.ngay().atTime(ca.ketThuc());
            boolean quaDem=!ketThucKhoang.isAfter(batDauKhoang);if(quaDem)ketThucKhoang=ketThucKhoang.plusDays(1);
            if(!batDauKhoang.isBefore(mocKetThuc) || !ketThucKhoang.isAfter(mocBatDau))continue;
            String trangThaiCa=Objects.toString(ca.trangThai(),"");
            if(trangThaiCa.equals("NGHI_PHEP")) {
                if(!ketThucKhoang.isAfter(thoiDiemTinh))themKhoangTinhLuong(cacKhoangPhep,layMocMuonHon(batDauKhoang,mocBatDau),layMocSomHon(ketThucKhoang,mocKetThuc),batDauKhoang,ketThucKhoang,ca.tenCa(),chinhSach);
                continue;
            }
            if(Set.of("VANG_MAT","NGHI_KHONG_PHEP","CHO_XAC_NHAN","CHUA_CHAM_CONG","THIEU_CHECK_OUT","HUY").contains(trangThaiCa)
                    || ca.vao()==null || ca.ra()==null || !ca.ra().isAfter(ca.vao()) || ca.ra().isAfter(thoiDiemTinh)) {
                duChuyenCan=false;continue;
            }
            LocalDateTime gioVaoTinh=layMocMuonHon(layMocMuonHon(ca.vao(),batDauKhoang),mocBatDau),gioRaTinh=layMocSomHon(layMocSomHon(ca.ra(),ketThucKhoang),mocKetThuc);
            themKhoangTinhLuong(cacKhoangLam,gioVaoTinh,gioRaTinh,batDauKhoang,ketThucKhoang,ca.tenCa(),chinhSach);
            if(Duration.between(batDauKhoang,ca.vao()).toMinutes()>5 || Duration.between(ca.ra(),ketThucKhoang).toMinutes()>5)duChuyenCan=false;
        }
        cacKhoangLam=gopKhoang(cacKhoangLam);cacKhoangPhep=gopKhoang(cacKhoangPhep);
        BigDecimal soPhutLam=tinhPhut(cacKhoangLam),soPhutPhep=tinhPhut(cacKhoangPhep).subtract(tinhPhutTrung(cacKhoangLam,cacKhoangPhep));
        BigDecimal soGioLam=soPhutLam.divide(SO_SAU_MUOI,10,RoundingMode.HALF_UP);
        BigDecimal soGioPhep=soPhutPhep.max(SO_KHONG).divide(SO_SAU_MUOI,10,RoundingMode.HALF_UP);
        BigDecimal gioLamTrongChuan=soGioLam.min(chinhSach.gioChuan());
        BigDecimal gioPhepTrongChuan=soGioPhep.min(chinhSach.gioChuan().subtract(gioLamTrongChuan).max(SO_KHONG));
        BigDecimal gioTraLuong=gioLamTrongChuan.add(gioPhepTrongChuan),gioTangCa=soGioLam.subtract(chinhSach.gioChuan()).max(SO_KHONG);
        BigDecimal tyLeCong=gioTraLuong.divide(chinhSach.gioChuan(),12,RoundingMode.HALF_UP);
        BigDecimal luongNhanHeSo=luongCoBan.multiply(heSoLuong);
        BigDecimal luongTheoCong=lamTronTien(luongNhanHeSo.multiply(tyLeCong));
        BigDecimal tienTangCa=lamTronTien(luongNhanHeSo.multiply(gioTangCa).multiply(chinhSach.heSoTangCa()).divide(chinhSach.gioChuan(),12,RoundingMode.HALF_UP));
        BigDecimal tongPhuCap=lamTronTien(phuCapCoDinh.multiply(tyLeCong)).add(tienTangCa)
                .add(duChuyenCan && gioTraLuong.compareTo(chinhSach.gioChuan())>=0?chinhSach.thuongChuyenCan():SO_KHONG);
        BigDecimal thuLaoKham=chinhSach.donGiaKham().multiply(BigDecimal.valueOf(Math.max(0,soLuotKham)));
        BigDecimal khauTru=lamTronTien(luongTheoCong.multiply(chinhSach.tyLeBaoHiem()));
        if(ghiTay!=null) {
            if(ghiTay.phuCap()!=null)tongPhuCap=ghiTay.phuCap();
            if(ghiTay.thuLao()!=null)thuLaoKham=ghiTay.thuLao();
            if(ghiTay.khauTru()!=null)khauTru=ghiTay.khauTru();
        }
        tongPhuCap=lamTronTien(tongPhuCap);thuLaoKham=lamTronTien(thuLaoKham);khauTru=lamTronTien(khauTru);
        if(tongPhuCap.signum()<0 || thuLaoKham.signum()<0 || khauTru.signum()<0)throw new IllegalArgumentException("Khoản lương không được âm.");
        BigDecimal thucLinh=luongTheoCong.add(tongPhuCap).add(thuLaoKham).subtract(khauTru);
        if(thucLinh.signum()<0)throw new IllegalArgumentException("Khấu trừ vượt thu nhập thực tế; cần điều chỉnh khoản ghi tay.");
        return new KetQua(soGioLam,soGioPhep,gioTraLuong,gioTraLuong.divide(chinhSach.gioMoiCong(),10,RoundingMode.HALF_UP),
                gioTangCa,luongTheoCong,tienTangCa,tongPhuCap,thuLaoKham,khauTru,thucLinh);
    }

    private static void themKhoangTinhLuong(List<Khoang> cacKhoang,LocalDateTime tuThoiDiem,LocalDateTime denThoiDiem,
                                          LocalDateTime batDauCa,LocalDateTime ketThucCa,String tenCa,ChinhSach chinhSach) {
        if(!tuThoiDiem.isBefore(denThoiDiem))return;
        String tenCaChuThuong=Objects.toString(tenCa,"").toLowerCase(Locale.ROOT);
        long phutMotCong=chinhSach.gioMoiCong().multiply(SO_SAU_MUOI).setScale(0,RoundingMode.HALF_UP).longValueExact();
        long soPhutCa=Duration.between(batDauCa,ketThucCa).toMinutes();
        // Ca hanh chinh co gio nghi giua ca khong tinh luong.
        // Voi ca 07:30–17:00, gio nghi la 11:30–13:00.
        if((tenCaChuThuong.contains("hành chính") || tenCaChuThuong.contains("hanh chinh")) && soPhutCa>phutMotCong) {
            LocalDateTime batDauNghi=batDauCa.plusMinutes(phutMotCong/2);
            LocalDateTime ketThucNghi=batDauNghi.plusMinutes(soPhutCa-phutMotCong);
            if(tuThoiDiem.isBefore(batDauNghi))cacKhoang.add(new Khoang(tuThoiDiem,layMocSomHon(denThoiDiem,batDauNghi)));
            if(denThoiDiem.isAfter(ketThucNghi))cacKhoang.add(new Khoang(layMocMuonHon(tuThoiDiem,ketThucNghi),denThoiDiem));
        } else cacKhoang.add(new Khoang(tuThoiDiem,denThoiDiem));
    }
    private static List<Khoang> gopKhoang(List<Khoang> cacKhoang) {
        List<Khoang> danhSachDaSapXep=new ArrayList<>(cacKhoang);danhSachDaSapXep.sort(Comparator.comparing(Khoang::batDauKhoang));List<Khoang> ketQua=new ArrayList<>();
        for(var khoang:danhSachDaSapXep) {
            if(ketQua.isEmpty() || khoang.batDauKhoang().isAfter(ketQua.get(ketQua.size()-1).ketThucKhoang()))ketQua.add(khoang);
            else {var khoangTruoc=ketQua.remove(ketQua.size()-1);ketQua.add(new Khoang(khoangTruoc.batDauKhoang(),layMocMuonHon(khoangTruoc.ketThucKhoang(),khoang.ketThucKhoang())));}
        }
        return ketQua;
    }
    private static BigDecimal tinhPhut(List<Khoang> cacKhoang) {
        return cacKhoang.stream().map(khoang->BigDecimal.valueOf(Duration.between(khoang.batDauKhoang(),khoang.ketThucKhoang()).toSeconds())
                .divide(BigDecimal.valueOf(60),10,RoundingMode.HALF_UP)).reduce(SO_KHONG,BigDecimal::add);
    }
    private static BigDecimal tinhPhutTrung(List<Khoang> giaTriMot,List<Khoang> giaTriHai) {
        BigDecimal tongPhut=SO_KHONG;
        for(var khoangMot:giaTriMot) {
            for(var khoangHai:giaTriHai) {
                var batDauKhoang=layMocMuonHon(khoangMot.batDauKhoang(),khoangHai.batDauKhoang());
                var ketThucKhoang=layMocSomHon(khoangMot.ketThucKhoang(),khoangHai.ketThucKhoang());
                if(batDauKhoang.isBefore(ketThucKhoang))
                    tongPhut=tongPhut.add(tinhPhut(List.of(new Khoang(batDauKhoang,ketThucKhoang))));
            }
        }
        return tongPhut;
    }
    private static BigDecimal lamTronTien(BigDecimal soTien){return soTien.setScale(0,RoundingMode.HALF_UP);}
    private static LocalDateTime layMocSomHon(LocalDateTime giaTriMot,LocalDateTime giaTriHai){return giaTriMot.isBefore(giaTriHai)?giaTriMot:giaTriHai;}
    private static LocalDateTime layMocMuonHon(LocalDateTime giaTriMot,LocalDateTime giaTriHai){return giaTriMot.isAfter(giaTriHai)?giaTriMot:giaTriHai;}
}

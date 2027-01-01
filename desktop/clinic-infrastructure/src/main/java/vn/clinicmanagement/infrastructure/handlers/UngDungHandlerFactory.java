package vn.clinicmanagement.infrastructure.handlers;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.stream.Collectors;

import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.DatHen;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.LichHen;
import vn.clinicmanagement.application.appointment.LichHenTiepDonDTO.TiepDon;
import vn.clinicmanagement.application.appointment.handler.LichHenTiepDonHandler;
import vn.clinicmanagement.application.appointment.interfaces.ILichHenTiepDonRepository;
import vn.clinicmanagement.application.appointment.interfaces.ILichHenTiepDonRepository.BacSi;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.billing.handler.HoaDonDieuChinhHandler;
import vn.clinicmanagement.application.billing.handler.PhieuInVienPhiHandler;
import vn.clinicmanagement.application.billing.handler.VienPhiManHinhHandler;
import vn.clinicmanagement.application.billing.interfaces.IHoaDonDieuChinhRepository;
import vn.clinicmanagement.application.billing.interfaces.IPhieuInVienPhiRepository;
import vn.clinicmanagement.application.catalog.config.DichVuCauHinh;
import vn.clinicmanagement.application.catalog.dto.VatTuHaoPhi;
import vn.clinicmanagement.application.cls.dto.PhieuXetNghiem;
import vn.clinicmanagement.application.cls.handler.ChiDinhChanDoanHinhAnhHandler;
import vn.clinicmanagement.application.cls.handler.DanhMucDichVuHandler;
import vn.clinicmanagement.application.cls.handler.DanhMucDichVuKyThuatHandler;
import vn.clinicmanagement.application.cls.handler.DichVuCauHinhHandler;
import vn.clinicmanagement.application.cls.handler.DichVuThuTuHandler;
import vn.clinicmanagement.application.cls.handler.ThongTinChanDoanHinhAnhHandler;
import vn.clinicmanagement.application.cls.handler.XetNghiemHandler;
import vn.clinicmanagement.application.cls.interfaces.IChiDinhChanDoanHinhAnhRepository;
import vn.clinicmanagement.application.cls.interfaces.IChiDinhChanDoanHinhAnhRepository.ChiDinhChanDoanHinhAnhDongRecord;
import vn.clinicmanagement.application.cls.interfaces.IDanhMucDichVuKyThuatRepository;
import vn.clinicmanagement.application.cls.interfaces.IDanhMucDichVuRepository;
import vn.clinicmanagement.application.cls.interfaces.IDanhMucDichVuRepository.DichVuDanhMucDongRecord;
import vn.clinicmanagement.application.cls.interfaces.IDichVuCauHinhRepository;
import vn.clinicmanagement.application.cls.interfaces.IDichVuThuTuRepository;
import vn.clinicmanagement.application.cls.interfaces.IThongTinChanDoanHinhAnhRepository;
import vn.clinicmanagement.application.cls.interfaces.IThongTinChanDoanHinhAnhRepository.ThongTinChanDoanHinhAnhRecord;
import vn.clinicmanagement.application.cls.interfaces.IXetNghiemRepository;
import vn.clinicmanagement.application.cls.interfaces.IXetNghiemRepository.LichSuKetQuaDong;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.examination.handler.KyDuyetTaiLieuHandler;
import vn.clinicmanagement.application.examination.handler.MoLaiBenhAnHandler;
import vn.clinicmanagement.application.examination.interfaces.IKyDuyetTaiLieuRepository;
import vn.clinicmanagement.application.examination.interfaces.IKyDuyetTaiLieuRepository.SignatureRecord;
import vn.clinicmanagement.application.examination.interfaces.IMoLaiBenhAnRepository;
import vn.clinicmanagement.application.examination.interfaces.IMoLaiBenhAnRepository.KetQuaMoLai;
import vn.clinicmanagement.application.facility.handler.ThongTinCoSoInHandler;
import vn.clinicmanagement.application.facility.interfaces.IThongTinCoSoInRepository;
import vn.clinicmanagement.application.facility.interfaces.IThongTinCoSoInRepository.CoSo;
import vn.clinicmanagement.application.inventory.create.CreateMatHangBienNhan;
import vn.clinicmanagement.application.inventory.handler.NhaThuocPhieuDocHandler;
import vn.clinicmanagement.application.inventory.handler.NhaThuocVatTuDanhMucHandler;
import vn.clinicmanagement.application.inventory.handler.QuyDoiDonViHandler;
import vn.clinicmanagement.application.inventory.handler.VatTuHoaChatCauHinhHandler;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhMucVatTuRepository;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhMucVatTuRepository.VatTuRow;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocPhieuRepository;
import vn.clinicmanagement.application.inventory.interfaces.IQuyDoiDonViRepository;
import vn.clinicmanagement.application.inventory.interfaces.IQuyDoiDonViRepository.Conversion;
import vn.clinicmanagement.application.inventory.interfaces.IQuyDoiDonViRepository.Item;
import vn.clinicmanagement.application.inventory.interfaces.IVatTuHoaChatCauHinhRepository;
import vn.clinicmanagement.application.reception.handler.TiepDonBangTheoDoiHandler;
import vn.clinicmanagement.application.reception.handler.TiepDonThongTinHandler;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonBangTheoDoiRepository;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonBangTheoDoiRepository.Luot;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonBangTheoDoiRepository.RoomQueueInfo;
import vn.clinicmanagement.application.reception.interfaces.ITiepDonThongTinRepository;
import vn.clinicmanagement.application.reports.handler.BaoCaoDanhMucHandler;
import vn.clinicmanagement.application.reports.handler.BaoCaoXemTruocHandler;
import vn.clinicmanagement.application.reports.handler.PhieuInLamSangHandler;
import vn.clinicmanagement.application.reports.interfaces.IBaoCaoDanhMucRepository;
import vn.clinicmanagement.application.reports.interfaces.IBaoCaoXemTruocRepository;
import vn.clinicmanagement.application.reports.interfaces.IBaoCaoXemTruocRepository.Bang;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository;
import vn.clinicmanagement.application.reports.interfaces.IPhieuBaoCaoRepository.TruyVan;
import vn.clinicmanagement.application.reports.interfaces.IPhieuInLamSangRepository;
import vn.clinicmanagement.application.reports.interfaces.IPhieuInLamSangRepository.LichHenIn;
import vn.clinicmanagement.application.reports.print.BaoCaoMau;
import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.ClinicalOrderData;
import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.MedicalRecordData;
import vn.clinicmanagement.application.reports.print.PhieuInLamSangDTO.PrescriptionData;
import vn.clinicmanagement.application.reports.print.PhieuInVienPhiDTO.BillingSlipData;
import vn.clinicmanagement.application.system.handler.HeThongBangQuanTriHandler;
import vn.clinicmanagement.application.system.handler.HeThongGiamSatChiTietHandler;
import vn.clinicmanagement.application.system.interfaces.IHeThongBangQuanTriRepository;
import vn.clinicmanagement.application.system.interfaces.IHeThongBangQuanTriRepository.DepartmentRecord;
import vn.clinicmanagement.application.system.interfaces.IHeThongBangQuanTriRepository.OptionItem;
import vn.clinicmanagement.application.system.interfaces.IHeThongBangQuanTriRepository.RoomRecord;
import vn.clinicmanagement.application.system.interfaces.IHeThongBangQuanTriRepository.WarehouseRecord;
import vn.clinicmanagement.application.system.interfaces.IHeThongGiamSatChiTietRepository;
import vn.clinicmanagement.infrastructure.persistence.baocao.BaoCaoDanhMucRepository;
import vn.clinicmanagement.infrastructure.persistence.baocao.BaoCaoXemTruocRepository;
import vn.clinicmanagement.infrastructure.persistence.baocao.PhieuInLamSangRepository;
import vn.clinicmanagement.infrastructure.persistence.coso.ThongTinCoSoInRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.DichVuCauHinhRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.DichVuThuTuRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.ChiDinhChanDoanHinhAnhRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.DanhMucDichVuRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.ThongTinChanDoanHinhAnhRepository;
import vn.clinicmanagement.infrastructure.persistence.dichvu.xetnghiem.XetNghiemRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongBangQuanTriRepository;
import vn.clinicmanagement.infrastructure.persistence.hethong.HeThongGiamSatChiTietRepository;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.khambenh.KyDuyetTaiLieuRepository;
import vn.clinicmanagement.infrastructure.persistence.khambenh.MoLaiBenhAnRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.QuyDoiDonViRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.NhaThuocDanhMucVatTuRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.NhaThuocPhieuRepository;
import vn.clinicmanagement.infrastructure.persistence.kho.nhathuoc.VatTuHoaChatCauHinhRepository;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.TiepDonThongTinRepository;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.hangdoi.TiepDonBangTheoDoiRepository;
import vn.clinicmanagement.infrastructure.persistence.tiepdon.lichhen.LichHenTiepDonRepository;
import vn.clinicmanagement.infrastructure.persistence.vienphi.hoadon.HoaDonDieuChinhRepository;
import vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan.PhieuInVienPhiRepository;
import vn.clinicmanagement.infrastructure.persistence.vienphi.thanhtoan.ThongTinVienPhiTheoLuotKhamRepository;

public final class UngDungHandlerFactory {
    private UngDungHandlerFactory() {}

    private static final HoaDonDieuChinhHandler HOA_DON_DIEU_CHINH_HANDLER = buildHoaDonDieuChinhHandler();
    public static HoaDonDieuChinhHandler getHoaDonDieuChinhHandler() {
        return HOA_DON_DIEU_CHINH_HANDLER;
    }
    private static HoaDonDieuChinhHandler buildHoaDonDieuChinhHandler() {
        return new HoaDonDieuChinhHandler(new IHoaDonDieuChinhRepository() {
            @Override
            public void applyGiamGiaDongHoaDon(int maHoaDon, int maDongHoaDon, BigDecimal soTienGiam, int maNhanVien) {
                HoaDonDieuChinhRepository.applyGiamGiaDongHoaDon(maHoaDon, maDongHoaDon, soTienGiam, maNhanVien);
            }

            @Override
            public void updateGiaDongHoaDon(int maHoaDon, int maDongHoaDon, BigDecimal donGiaMoi, int maNhanVien) {
                HoaDonDieuChinhRepository.updateGiaDongHoaDon(maHoaDon, maDongHoaDon, donGiaMoi, maNhanVien);
            }

            @Override
            public void cancelDongHoaDon(int maHoaDon, int maDongHoaDon, int maNhanVien) {
                HoaDonDieuChinhRepository.cancelDongHoaDon(maHoaDon, maDongHoaDon, maNhanVien);
            }

            @Override
            public String checkTheBaoHiem(int maBenhNhan) {
                return HoaDonDieuChinhRepository.checkTheBaoHiem(maBenhNhan);
            }

            @Override
            public List<Object[]> getLichSuHoaDon(int maHoaDon) {
                return HoaDonDieuChinhRepository.getLichSuHoaDon(maHoaDon);
            }

            @Override
            public void recalculateHoaDon(int maHoaDon, int maNhanVien) {
                HoaDonDieuChinhRepository.recalculateHoaDon(maHoaDon, maNhanVien);
            }

        });
    }

    private static final PhieuInVienPhiHandler PHIEU_IN_VIEN_PHI_HANDLER = buildPhieuInVienPhiHandler();
    public static PhieuInVienPhiHandler getPhieuInVienPhiHandler() {
        return PHIEU_IN_VIEN_PHI_HANDLER;
    }
    private static PhieuInVienPhiHandler buildPhieuInVienPhiHandler() {
        return new PhieuInVienPhiHandler(new IPhieuInVienPhiRepository() {
            @Override
            public BillingSlipData getDuLieuInPhieuVienPhi(int maLuotKham) {
                return PhieuInVienPhiRepository.getDuLieuInPhieuVienPhi(maLuotKham);
            }

            @Override
            public BillingSlipData getDuLieuInPhieuVienPhi(int maLuotKham, Integer maCoSo, Integer maKhoa) {
                return PhieuInVienPhiRepository.getDuLieuInPhieuVienPhi(maLuotKham, maCoSo, maKhoa);
            }

        });
    }

    public static VienPhiManHinhHandler createVienPhiManHinhHandler(ThongTinVienPhiTheoLuotKhamRepository nguon) {
        Objects.requireNonNull(nguon, "nguon");
        return new VienPhiManHinhHandler(nguon);
    }

    /** Tao bo doc danh sach CĐHA dung ket noi JDBC dung chung trong mot lan tai. */
    public static vn.clinicmanagement.application.cls.handler.DanhSachChanDoanHinhAnhHandler createDanhSachChanDoanHinhAnhHandler() {
        var nguon = new JdbcConnectionProvider(
                new vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy());
        return new vn.clinicmanagement.application.cls.handler.DanhSachChanDoanHinhAnhHandler(
                new vn.clinicmanagement.infrastructure.persistence.dichvu.chidinh.DanhSachChanDoanHinhAnhRepository(nguon));
    }

    private static final ChiDinhChanDoanHinhAnhHandler CHI_DINH_CHAN_DOAN_HINH_ANH_HANDLER = buildChiDinhChanDoanHinhAnhHandler();
    public static ChiDinhChanDoanHinhAnhHandler getChiDinhChanDoanHinhAnhHandler() {
        return CHI_DINH_CHAN_DOAN_HINH_ANH_HANDLER;
    }
    private static ChiDinhChanDoanHinhAnhHandler buildChiDinhChanDoanHinhAnhHandler() {
        return new ChiDinhChanDoanHinhAnhHandler(new IChiDinhChanDoanHinhAnhRepository() {
            @Override
            public List<ChiDinhChanDoanHinhAnhDongRecord> getDanhSachChiDinh(int maCoSo) throws SQLException {
                var ketQua = ChiDinhChanDoanHinhAnhRepository.getDanhSachChiDinh(maCoSo);
                return ketQua.stream().map(dong -> (dong == null ? null : new ChiDinhChanDoanHinhAnhDongRecord(dong.id(),
                         dong.patient(),
                         dong.service(),
                         dong.doctor(),
                         dong.status(),
                         dong.hasInvoice(),
                         dong.invoiceStatus(),
                         dong.remaining()))).collect(Collectors.toCollection(ArrayList::new));
            }

        });
    }

    private static final DanhMucDichVuHandler DANH_MUC_DICH_VU_HANDLER = buildDanhMucDichVuHandler();
    public static DanhMucDichVuHandler getDanhMucDichVuHandler() {
        return DANH_MUC_DICH_VU_HANDLER;
    }
    private static DanhMucDichVuHandler buildDanhMucDichVuHandler() {
        return new DanhMucDichVuHandler(new IDanhMucDichVuRepository() {
            @Override
            public int findIdDichVuTheoMa(String maDichVu) {
                return DanhMucDichVuRepository.findIdDichVuTheoMa(maDichVu);
            }

            @Override
            public List<DichVuDanhMucDongRecord> getDanhMuc() throws SQLException {
                var ketQua = DanhMucDichVuRepository.getDanhMuc();
                return ketQua.stream().map(dong -> (dong == null ? null : new DichVuDanhMucDongRecord(dong.id(),
                         dong.code(),
                         dong.name(),
                         dong.type(),
                         dong.group(),
                         dong.price(),
                         dong.insurancePrice()))).collect(Collectors.toCollection(ArrayList::new));
            }

        });
    }

    private static final DanhMucDichVuKyThuatHandler DANH_MUC_DICH_VU_KY_THUAT_HANDLER = buildDanhMucDichVuKyThuatHandler();
    public static DanhMucDichVuKyThuatHandler getDanhMucDichVuKyThuatHandler() {
        return DANH_MUC_DICH_VU_KY_THUAT_HANDLER;
    }
    private static DanhMucDichVuKyThuatHandler buildDanhMucDichVuKyThuatHandler() {
        return new DanhMucDichVuKyThuatHandler(new IDanhMucDichVuKyThuatRepository() {
            @Override
            public void updateGiaDichVu(int id, BigDecimal donGia, BigDecimal giaBaoHiem) throws SQLException {
                DichVuCauHinhRepository.updateGiaDichVu(id, donGia, giaBaoHiem);
            }

            @Override
            public void addDichVu(String ma, String ten, String loai, BigDecimal donGia, BigDecimal giaBaoHiem) throws SQLException {
                DichVuCauHinhRepository.addDichVu(ma, ten, loai, donGia, giaBaoHiem);
            }

        });
    }

    public static DichVuCauHinhHandler createDichVuCauHinhHandler(DichVuCauHinhRepository nguon) {
        Objects.requireNonNull(nguon, "nguon");
        return new DichVuCauHinhHandler(new IDichVuCauHinhRepository() {
            @Override
            public List<DichVuCauHinh> getCauHinhCacDichVu(PhanQuyenNguCanh nguCanhPhanQuyen) {
                return nguon.getCauHinhCacDichVu(nguCanhPhanQuyen);
            }

            @Override
            public DichVuCauHinh getCauHinhDichVu(int id, PhanQuyenNguCanh nguCanhPhanQuyen) {
                return nguon.getCauHinhDichVu(id, nguCanhPhanQuyen);
            }

            @Override
            public List<VatTuHaoPhi> getDanhSachVatTu(PhanQuyenNguCanh nguCanhPhanQuyen) {
                return nguon.getDanhSachVatTu(nguCanhPhanQuyen);
            }

            @Override
            public KetQua<DichVuCauHinh> saveCauHinhDichVu(DichVuCauHinh cauHinh, PhanQuyenNguCanh nguCanhPhanQuyen) {
                return nguon.saveCauHinhDichVu(cauHinh, nguCanhPhanQuyen);
            }

        });
    }

    public static DichVuThuTuHandler createDichVuThuTuHandler(DichVuThuTuRepository nguon) {
        Objects.requireNonNull(nguon, "nguon");
        return new DichVuThuTuHandler(new IDichVuThuTuRepository() {
            @Override
            public Map<Integer,Integer> getThuTuDichVu() throws IOException {
                return nguon.getThuTuDichVu();
            }

            @Override
            public void saveThuTuDichVu(List<Integer> danhSachMaDichVu) throws IOException {
                nguon.saveThuTuDichVu(danhSachMaDichVu);
            }

        });
    }

    private static final ThongTinChanDoanHinhAnhHandler THONG_TIN_CHAN_DOAN_HINH_ANH_HANDLER = buildThongTinChanDoanHinhAnhHandler();
    public static ThongTinChanDoanHinhAnhHandler getThongTinChanDoanHinhAnhHandler() {
        return THONG_TIN_CHAN_DOAN_HINH_ANH_HANDLER;
    }
    private static ThongTinChanDoanHinhAnhHandler buildThongTinChanDoanHinhAnhHandler() {
        return new ThongTinChanDoanHinhAnhHandler(new IThongTinChanDoanHinhAnhRepository() {
            @Override
            public Map<Integer,ThongTinChanDoanHinhAnhRecord> getThongTinChanDoanHinhAnh(int maCoSo) throws SQLException {
                var ketQua = ThongTinChanDoanHinhAnhRepository.getThongTinChanDoanHinhAnh(maCoSo);
                return ketQua.entrySet().stream().collect(Collectors.toMap(Entry::getKey,
                         dong -> (dong.getValue() == null ? null : new ThongTinChanDoanHinhAnhRecord(dong.getValue().patientCode(),
                         dong.getValue().gender(),
                         dong.getValue().birthDate(),
                         dong.getValue().address(),
                         dong.getValue().subject(),
                         dong.getValue().diagnosis(),
                         dong.getValue().orderCode(),
                         dong.getValue().barcode(),
                         dong.getValue().orderedAt(),
                         dong.getValue().performedAt(),
                         dong.getValue().releasedAt(),
                         dong.getValue().department(),
                         dong.getValue().room(),
                         dong.getValue().performer(),
                         dong.getValue().quantity(),
                         dong.getValue().summary(),
                         dong.getValue().conclusion()))));
            }

        });
    }

    public static XetNghiemHandler createXetNghiemHandler(XetNghiemRepository nguon) {
        Objects.requireNonNull(nguon, "nguon");
        return new XetNghiemHandler(new IXetNghiemRepository() {
            @Override
            public boolean reopenKetQuaXetNghiem(int maLuotKham, String maVach, int maChiDinh, PhanQuyenNguCanh nguCanhPhanQuyen) {
                return nguon.reopenVeDangXetNghiem(maLuotKham, maVach, maChiDinh, nguCanhPhanQuyen);
            }

            @Override
            public boolean markDaLayMau(int maLuotKham, String maVach, int maChiDinh, PhanQuyenNguCanh nguCanhPhanQuyen) {
                return nguon.markDaLayMau(maLuotKham, maVach, maChiDinh, nguCanhPhanQuyen);
            }

            @Override
            public boolean markDangXetNghiem(int maLuotKham, String maVach, int maChiDinh, PhanQuyenNguCanh nguCanhPhanQuyen) {
                return nguon.markDangXetNghiem(maLuotKham, maVach, maChiDinh, nguCanhPhanQuyen);
            }

            @Override
            public boolean cancelThucHienXetNghiem(int maLuotKham, String maVach, int maChiDinh, PhanQuyenNguCanh nguCanhPhanQuyen) {
                return nguon.cancelThucHienXetNghiem(maLuotKham, maVach, maChiDinh, nguCanhPhanQuyen);
            }

            @Override
            public List<PhieuXetNghiem> getDanhSachPhieuXetNghiem(PhanQuyenNguCanh nguCanhPhanQuyen,
                     LocalDate tuNgay,
                     LocalDate denNgay,
                     int loaiNgayLoc) {
                return nguon.getDanhSachPhieuXetNghiem(nguCanhPhanQuyen, tuNgay, denNgay, loaiNgayLoc);
            }

            @Override
            public List<LichSuKetQuaDong> getLichSuXetNghiemBenhNhan(PhanQuyenNguCanh context,int facility,String patient) {
                return nguon.getLichSuXetNghiemBenhNhan(context,facility,patient).stream().map(r -> new LichSuKetQuaDong(r.orderedAt(),r.orderCode(),r.serviceName(),r.indicatorName(),r.resultValue(),r.unit(),r.referenceRange(),r.evaluation())).toList();
            }
            @Override
            public List<LichSuKetQuaDong> getLichSuXetNghiemBenhNhan(int maCoSo, String maBenhNhan) {
                var ketQua = nguon.getLichSuXetNghiemBenhNhan(maCoSo, maBenhNhan);
                return ketQua.stream().map(dong -> (dong == null ? null : new LichSuKetQuaDong(dong.orderedAt(),
                         dong.orderCode(),
                         dong.serviceName(),
                         dong.indicatorName(),
                         dong.resultValue(),
                         dong.unit(),
                         dong.referenceRange(),
                         dong.evaluation()))).collect(Collectors.toCollection(ArrayList::new));
            }

            @Override
            public List<PhieuXetNghiem> getMauDaThuChoXetNghiem(PhanQuyenNguCanh nguCanhPhanQuyen,
                     LocalDate tuNgay,
                     LocalDate denNgay,
                     int loaiNgayLoc) {
                return nguon.getMauDaThuChoXetNghiem(nguCanhPhanQuyen, tuNgay, denNgay, loaiNgayLoc);
            }

            @Override
            public boolean releaseKetQuaXetNghiemDaDuyet(int maLuotKham, String maVach, int maChiDinh, PhanQuyenNguCanh nguCanhPhanQuyen) {
                return nguon.releaseKetQuaDaDuyet(maLuotKham, maVach, maChiDinh, nguCanhPhanQuyen);
            }

        });
    }

    private static final KyDuyetTaiLieuHandler KY_DUYET_TAI_LIEU_HANDLER = buildKyDuyetTaiLieuHandler();
    public static KyDuyetTaiLieuHandler getKyDuyetTaiLieuHandler() {
        return KY_DUYET_TAI_LIEU_HANDLER;
    }
    private static KyDuyetTaiLieuHandler buildKyDuyetTaiLieuHandler() {
        return new KyDuyetTaiLieuHandler(new IKyDuyetTaiLieuRepository() {
            @Override
            public String computeContentHash(String loaiTaiLieu, String maThamChieu, String tomTatNoiDung) {
                return KyDuyetTaiLieuRepository.computeContentHash(loaiTaiLieu, maThamChieu, tomTatNoiDung);
            }

            @Override
            public SignatureRecord recordVaLayBanGhiKyDuyet(String loaiTaiLieu,
                     String maThamChieu,
                     String tieuDe,
                     String tomTatNoiDung,
                     String trangThai,
                     String ghiChu,
                     int maNhanVien,
                     String tenNhanVien) {
                var ketQua = KyDuyetTaiLieuRepository.recordVaLayBanGhiKyDuyet(loaiTaiLieu,
                         maThamChieu,
                         tieuDe,
                         tomTatNoiDung,
                         trangThai,
                         ghiChu,
                         maNhanVien,
                         tenNhanVien);
                return (ketQua == null ? null : new SignatureRecord(ketQua.status(),
                         ketQua.signerName(),
                         ketQua.signedAt(),
                         ketQua.contentHash(),
                         ketQua.note()));
            }

            @Override
            public String getTrangThaiMoiNhat(String loaiTaiLieu, String maThamChieu) {
                return KyDuyetTaiLieuRepository.getTrangThaiMoiNhat(loaiTaiLieu, maThamChieu);
            }

            @Override
            public SignatureRecord findBanGhiMoiNhat(String loaiTaiLieu, String maThamChieu) {
                var ketQua = KyDuyetTaiLieuRepository.findBanGhiMoiNhat(loaiTaiLieu, maThamChieu);
                return (ketQua == null ? null : new SignatureRecord(ketQua.status(),
                         ketQua.signerName(),
                         ketQua.signedAt(),
                         ketQua.contentHash(),
                         ketQua.note()));
            }

        });
    }

    private static final MoLaiBenhAnHandler MO_LAI_BENH_AN_HANDLER = buildMoLaiBenhAnHandler();
    public static MoLaiBenhAnHandler getMoLaiBenhAnHandler() {
        return MO_LAI_BENH_AN_HANDLER;
    }
    private static MoLaiBenhAnHandler buildMoLaiBenhAnHandler() {
        return new MoLaiBenhAnHandler(new IMoLaiBenhAnRepository() {
            @Override
            public KetQuaMoLai reopenBenhAn(int maLuotKham,
                     PhanQuyenNguCanh nguCanhPhanQuyen,
                     IMoLaiBenhAnRepository.CheDo cheDo) throws SQLException {
                var ketQua = MoLaiBenhAnRepository.reopenBenhAn(maLuotKham,
                         nguCanhPhanQuyen,
                         (cheDo == null ? null : MoLaiBenhAnRepository.CheDo.valueOf(cheDo.name())));
                return (ketQua == null ? null : KetQuaMoLai.valueOf(ketQua.name()));
            }

        });
    }

    private static final ThongTinCoSoInHandler THONG_TIN_CO_SO_IN_HANDLER = buildThongTinCoSoInHandler();
    public static ThongTinCoSoInHandler getThongTinCoSoInHandler() {
        return THONG_TIN_CO_SO_IN_HANDLER;
    }
    private static ThongTinCoSoInHandler buildThongTinCoSoInHandler() {
        return new ThongTinCoSoInHandler(new IThongTinCoSoInRepository() {
            @Override
            public CoSo getThongTinCoSoIn(int maCoSo) {
                var ketQua = ThongTinCoSoInRepository.getThongTinCoSoIn(maCoSo);
                return (ketQua == null ? null : new CoSo(ketQua.name(), ketQua.address(), ketQua.phone(), ketQua.parameters()));
            }

        });
    }

    private static final NhaThuocPhieuDocHandler NHA_THUOC_PHIEU_DOC_HANDLER = buildNhaThuocPhieuDocHandler();
    public static NhaThuocPhieuDocHandler getNhaThuocPhieuDocHandler() {
        return NHA_THUOC_PHIEU_DOC_HANDLER;
    }
    private static NhaThuocPhieuDocHandler buildNhaThuocPhieuDocHandler() {
        return new NhaThuocPhieuDocHandler(new INhaThuocPhieuRepository() {
            @Override
            public List<INhaThuocPhieuRepository.Phieu> getDanhSachPhieuKhoNhaThuoc() {
                var ketQua = NhaThuocPhieuRepository.getDanhSachPhieuKhoNhaThuoc();
                return ketQua.stream().map(dong -> (dong == null ? null : new INhaThuocPhieuRepository.Phieu(dong.id(),
                         dong.type(),
                         dong.status(),
                         dong.created(),
                         dong.orderDate(),
                         dong.code(),
                         dong.visitCode(),
                         dong.description(),
                         dong.patientOrSource(),
                         dong.department(),
                         dong.warehouse(),
                         dong.warehouseId(),
                         dong.prescriptionId(),
                         dong.dispensable()))).collect(Collectors.toCollection(ArrayList::new));
            }

        });
    }

    public static NhaThuocVatTuDanhMucHandler createNhaThuocVatTuDanhMucHandler(JdbcConnectionProvider nguon) {
        Objects.requireNonNull(nguon, "nguon");
        return new NhaThuocVatTuDanhMucHandler(new INhaThuocDanhMucVatTuRepository() {
            @Override
            public List<VatTuRow> getDanhMucVatTuNhaThuoc() {
                var ketQua = NhaThuocDanhMucVatTuRepository.getDanhMucVatTuNhaThuoc(nguon);
                return ketQua.stream().map(dong -> (dong == null ? null : new VatTuRow(dong.id(),
                         dong.code(),
                         dong.equivalentCode(),
                         dong.name(),
                         dong.unit(),
                         dong.packing(),
                         dong.manufacturer(),
                         dong.origin(),
                         dong.group(),
                         dong.insured(),
                         dong.itemType()))).collect(Collectors.toCollection(ArrayList::new));
            }

        });
    }

    private static final QuyDoiDonViHandler QUY_DOI_DON_VI_HANDLER = buildQuyDoiDonViHandler();
    public static QuyDoiDonViHandler getQuyDoiDonViHandler() {
        return QUY_DOI_DON_VI_HANDLER;
    }
    private static QuyDoiDonViHandler buildQuyDoiDonViHandler() {
        return new QuyDoiDonViHandler(new IQuyDoiDonViRepository() {
            @Override
            public List<Item> getDanhSachMatHang() throws SQLException {
                var ketQua = QuyDoiDonViRepository.getDanhSachMatHang();
                return ketQua.stream().map(dong -> (dong == null ? null : new Item(dong.id(),
                         dong.code(),
                         dong.name(),
                         dong.baseUnit()))).collect(Collectors.toCollection(ArrayList::new));
            }

            @Override
            public List<Conversion> getDanhSachQuyDoiDonVi() throws SQLException {
                var ketQua = QuyDoiDonViRepository.getDanhSachQuyDoiDonVi();
                return ketQua.stream().map(dong -> (dong == null ? null : new Conversion(dong.id(),
                         dong.code(),
                         dong.name(),
                         dong.baseUnit(),
                         dong.unit(),
                         dong.ratio(),
                         dong.price()))).collect(Collectors.toCollection(ArrayList::new));
            }

            @Override
            public void addQuyDoiDonVi(int maMatHang,
                     String donVi,
                     BigDecimal tyLe,
                     BigDecimal donGia,
                     int maNhanVien) throws SQLException {
                QuyDoiDonViRepository.them(maMatHang, donVi, tyLe, donGia, maNhanVien);
            }

            @Override
            public void deleteQuyDoiDonVi(int id) throws SQLException {
                QuyDoiDonViRepository.xoa(id);
            }

        });
    }

    public static VatTuHoaChatCauHinhHandler createVatTuHoaChatCauHinhHandler(VatTuHoaChatCauHinhRepository nguon) {
        Objects.requireNonNull(nguon, "nguon");
        return new VatTuHoaChatCauHinhHandler(new IVatTuHoaChatCauHinhRepository() {
            @Override
            public KetQua<CreateMatHangBienNhan> saveCauHinhVatTuHoaChat(
                    Integer maMatHang, Map<String, String> cacTruong, PhanQuyenNguCanh nguCanhPhanQuyen) {
                return nguon.luu(maMatHang, cacTruong, nguCanhPhanQuyen);
            }

            @Override
            public Map<String,String> getBieuMauVatTuHoaChat(int id, PhanQuyenNguCanh nguCanhPhanQuyen) {
                return nguon.getBieuMauVatTuHoaChat(id, nguCanhPhanQuyen);
            }

        });
    }

    private static final LichHenTiepDonHandler LICH_HEN_TIEP_DON_HANDLER = buildLichHenTiepDonHandler();
    public static LichHenTiepDonHandler getLichHenTiepDonHandler() {
        return LICH_HEN_TIEP_DON_HANDLER;
    }
    private static LichHenTiepDonHandler buildLichHenTiepDonHandler() {
        return new LichHenTiepDonHandler(new ILichHenTiepDonRepository() {
            @Override public List<LichHen> getDanhSachCuaBacSi(LocalDate from, LocalDate to, String status, int facility, int doctor) throws SQLException {
                return LichHenTiepDonRepository.getDanhSachLichHen(from, to, status, facility, null, doctor);
            }
            @Override public int saveCuaBacSi(DatHen draft, int facility, int department, int actor) throws SQLException {
                return LichHenTiepDonRepository.luu(draft, facility, department, actor, false, true);
            }

            @Override public boolean isTrongPhamVi(int id, int facility, int department) throws SQLException {
                return LichHenTiepDonRepository.isTrongPhamVi(id, facility, department);
            }
            @Override public List<LichHen> getDanhSachTrongPhamVi(LocalDate from, LocalDate to, String status, int facility, int department) throws SQLException {
                return LichHenTiepDonRepository.getDanhSachLichHen(from, to, status, facility, department);
            }
            @Override public int saveTrongPhamVi(DatHen draft, int facility, int department, int actor) throws SQLException {
                return LichHenTiepDonRepository.luu(draft, facility, department, actor, true);
            }
            @Override public void confirmTrongPhamVi(int id, int facility, int department, int actor) throws SQLException {
                LichHenTiepDonRepository.xacNhanTrongPhamVi(id, facility, department, actor);
            }
            @Override public int danhDauKhongDen(Integer id, int facility, Integer department, int actor) throws SQLException {
                return LichHenTiepDonRepository.danhDauKhongDen(id, facility, department, actor);
            }
            @Override public void cancelTrongPhamVi(int id, int facility, int department, int actor, String reason) throws SQLException {
                LichHenTiepDonRepository.huyTrongPhamVi(id, facility, department, actor, reason);
            }

            @Override
            public TiepDon recordDenKham(int maLichHen,
                     int maBenhNhan,
                     int maBacSi,
                     int maCoSo,
                     int maKhoa,
                     int maPhong,
                     int maDichVu,
                     String lyDo,
                     int maNhanVien,
                     LocalDate today, boolean toanCoSo) throws SQLException {
                return LichHenTiepDonRepository.recordDenKham(maLichHen,
                         maBenhNhan,
                         maBacSi,
                         maCoSo,
                         maKhoa,
                         maPhong,
                         maDichVu,
                         lyDo,
                         maNhanVien,
                         today, toanCoSo);
            }

            @Override
            public void cancelLichHen(int maLichHen, int maCoSo, int maNhanVien, String lyDo) throws SQLException {
                LichHenTiepDonRepository.huy(maLichHen, maCoSo, maNhanVien, lyDo);
            }

            @Override
            public List<BacSi> getDanhSachBacSi(int maCoSo) throws SQLException {
                var ketQua = LichHenTiepDonRepository.getDanhSachBacSi(maCoSo);
                return ketQua.stream().map(dong -> (dong == null ? null : new BacSi(dong.id(),
                         dong.code(),
                         dong.name()))).collect(Collectors.toCollection(ArrayList::new));
            }

            @Override
            public List<LichHen> getDanhSachLichHen(LocalDate tuNgay,
                     LocalDate denNgay,
                     String trangThaiLoc,
                     int maCoSo) throws SQLException {
                return LichHenTiepDonRepository.getDanhSachLichHen(tuNgay, denNgay, trangThaiLoc, maCoSo);
            }

            @Override
            public int saveLichHen(DatHen duLieuDatHen, int maCoSo, int maKhoa, int maNhanVien) throws SQLException {
                return LichHenTiepDonRepository.luu(duLieuDatHen, maCoSo, maKhoa, maNhanVien);
            }

            @Override
            public void confirmLichHen(int maLichHen, int maCoSo, int maNhanVien) throws SQLException {
                LichHenTiepDonRepository.xacNhan(maLichHen, maCoSo, maNhanVien);
            }

        });
    }

    private static final TiepDonBangTheoDoiHandler TIEP_DON_BANG_THEO_DOI_HANDLER = buildTiepDonBangTheoDoiHandler();
    public static TiepDonBangTheoDoiHandler getTiepDonBangTheoDoiHandler() {
        return TIEP_DON_BANG_THEO_DOI_HANDLER;
    }
    private static TiepDonBangTheoDoiHandler buildTiepDonBangTheoDoiHandler() {
        return new TiepDonBangTheoDoiHandler(new ITiepDonBangTheoDoiRepository() {
            @Override
            public List<RoomQueueInfo> getBangTheoDoiTiepDon(int maCoSo) throws SQLException {
                var ketQua = TiepDonBangTheoDoiRepository.getBangTheoDoiTiepDon(maCoSo);
                return ketQua.stream().map(dong -> (dong == null ? null : new RoomQueueInfo(dong.roomName(),
                         dong.currentServing(),
                         dong.waitingList()))).collect(Collectors.toCollection(ArrayList::new));
            }

            @Override
            public List<Luot> getLuotKhamTheoKhoangThoiGian(int maCoSo,
                     LocalDateTime tuThoiDiem,
                     LocalDateTime denThoiDiem,
                     String trangThaiLoc) throws SQLException {
                var ketQua = TiepDonBangTheoDoiRepository.getLuotKhamTheoKhoangThoiGian(maCoSo, tuThoiDiem, denThoiDiem, trangThaiLoc);
                return ketQua.stream().map(dong -> (dong == null ? null : new Luot(dong.id(),
                         dong.queue(),
                         dong.receivedAt(),
                         dong.code(),
                         dong.patientCode(),
                         dong.patientName(),
                         dong.phone(),
                         dong.room(),
                         dong.status(),
                         dong.priority(),
                         dong.note()))).collect(Collectors.toCollection(ArrayList::new));
            }

        });
    }

    private static final TiepDonThongTinHandler TIEP_DON_THONG_TIN_HANDLER = buildTiepDonThongTinHandler();
    public static TiepDonThongTinHandler getTiepDonThongTinHandler() {
        return TIEP_DON_THONG_TIN_HANDLER;
    }
    private static TiepDonThongTinHandler buildTiepDonThongTinHandler() {
        return new TiepDonThongTinHandler(new ITiepDonThongTinRepository() {
            @Override
            public List<Object[]> getDanhSachBenhNhan() throws SQLException {
                return TiepDonThongTinRepository.getDanhSachBenhNhan();
            }

            @Override
            public ITiepDonThongTinRepository.ThongTin getNguCanhTiepDon(Integer maBenhNhan, Integer maLuotKham, String tenBenhNhanDangChon) {
                var ketQua = TiepDonThongTinRepository.getNguCanhTiepDon(maBenhNhan, maLuotKham, tenBenhNhanDangChon);
                return (ketQua == null ? null : new ITiepDonThongTinRepository.ThongTin(ketQua.patName(),
                         ketQua.phone(),
                         ketQua.cccd(),
                         ketQua.issued(),
                         ketQua.place(),
                         ketQua.bhyt(),
                         ketQua.famName(),
                         ketQua.famPhone(),
                         ketQua.authStatus(),
                         ketQua.authNote(),
                         ketQua.recNote(),
                         ketQua.priority(),
                         ketQua.pulse(),
                         ketQua.temp(),
                         ketQua.sys(),
                         ketQua.dia(),
                         ketQua.resp(),
                         ketQua.weight(),
                         ketQua.height(),
                         ketQua.bmi(),
                         ketQua.spo2()));
            }

            @Override
            public void saveGhiChuVaUuTienTiepDon(int maLuotKham, String ghiChu, boolean uuTien) throws SQLException {
                TiepDonThongTinRepository.saveGhiChuVaUuTienTiepDon(maLuotKham, ghiChu, uuTien);
            }

            @Override
            public void saveSinhHieu(int maLuotKham,
                     String mach,
                     String nhietDo,
                     String huyetApTamThu,
                     String huyetApTamTruong,
                     String nhipTho,
                     String canNang,
                     String chieuCao,
                     String bmi,
                     String spo2) throws SQLException {
                TiepDonThongTinRepository.saveSinhHieu(maLuotKham,
                         mach,
                         nhietDo,
                         huyetApTamThu,
                         huyetApTamTruong,
                         nhipTho,
                         canNang,
                         chieuCao,
                         bmi,
                         spo2);
            }

            @Override
            public void saveThongTinLienHe(int maBenhNhan,
                     String soDienThoai,
                     String diaChi,
                     String tenNguoiLienHe,
                     String soDienThoaiNguoiLienHe) throws SQLException {
                TiepDonThongTinRepository.saveThongTinLienHe(maBenhNhan, soDienThoai, diaChi, tenNguoiLienHe, soDienThoaiNguoiLienHe);
            }

            @Override
            public void saveThongTinNguoiThan(int maBenhNhan, String ten, String soDienThoai) throws SQLException {
                TiepDonThongTinRepository.saveThongTinNguoiThan(maBenhNhan, ten, soDienThoai);
            }

            @Override
            public void saveTrangThaiXacThucLuotKham(int maLuotKham, String trangThai, String ghiChu) throws SQLException {
                TiepDonThongTinRepository.saveTrangThaiXacThucLuotKham(maLuotKham, trangThai, ghiChu);
            }

        });
    }

    public static BaoCaoDanhMucHandler createBaoCaoDanhMucHandler(BaoCaoDanhMucRepository nguon) {
        Objects.requireNonNull(nguon, "nguon");
        return new BaoCaoDanhMucHandler(new IBaoCaoDanhMucRepository() {
            @Override
            public List<BaoCaoMau> getDanhMucBaoCao() throws IOException {
                return nguon.getDanhMucBaoCao();
            }

            @Override
            public List<BaoCaoMau> getDanhMucBaoCaoMacDinh() throws IOException {
                return BaoCaoDanhMucRepository.getDanhMucBaoCaoMacDinh();
            }

            @Override
            public void saveDanhMucBaoCao(List<BaoCaoMau> danhMucBaoCao) throws IOException {
                nguon.saveDanhMucBaoCao(danhMucBaoCao);
            }

        });
    }

    private static final BaoCaoXemTruocHandler BAO_CAO_XEM_TRUOC_HANDLER = buildBaoCaoXemTruocHandler();
    public static BaoCaoXemTruocHandler getBaoCaoXemTruocHandler() {
        return BAO_CAO_XEM_TRUOC_HANDLER;
    }
    private static BaoCaoXemTruocHandler buildBaoCaoXemTruocHandler() {
        return new BaoCaoXemTruocHandler(new IBaoCaoXemTruocRepository() {
            @Override
            public Bang getDuLieuXemTruoc(BaoCaoMau mauBaoCao, LocalDate tuNgay, LocalDate denNgay) throws SQLException {
                throw new SecurityException("Cần xác định phạm vi báo cáo.");
            }

            @Override
            public Bang getDuLieuXemTruoc(BaoCaoMau report, LocalDate from, LocalDate to, int facility, int department) throws SQLException {
                var result = BaoCaoXemTruocRepository.getDuLieuXemTruoc(report, from, to, facility, department);
                return new Bang(result.columns(), result.rows());
            }

        });
    }

    private static final PhieuInLamSangHandler PHIEU_IN_LAM_SANG_HANDLER = buildPhieuInLamSangHandler();
    public static PhieuInLamSangHandler getPhieuInLamSangHandler() {
        return PHIEU_IN_LAM_SANG_HANDLER;
    }
    private static PhieuInLamSangHandler buildPhieuInLamSangHandler() {
        return new PhieuInLamSangHandler(new IPhieuInLamSangRepository() {
            @Override
            public MedicalRecordData getBenhAn(int maLuotKham) {
                throw new SecurityException("Cần xác định phạm vi bệnh án.");
            }

            @Override
            public MedicalRecordData getBenhAnTrongPhamVi(int visit, int facility, int department) {
                return PhieuInLamSangRepository.getBenhAn(visit, facility, department);
            }

            @Override
            public MedicalRecordData getBenhAnTheoBacSi(int visit, int facility, int department, int doctor) {
                return PhieuInLamSangRepository.getBenhAnTheoBacSi(visit, facility, department, doctor);
            }

            @Override
            public MedicalRecordData getDuLieuInBenhAn(IPhieuBaoCaoRepository.Phieu phieu,
                     TruyVan phamVi) {
                return PhieuInLamSangRepository.getDuLieuInBenhAn(phieu, phamVi);
            }

            @Override
            public PrescriptionData getDuLieuInDonThuoc(IPhieuBaoCaoRepository.Phieu phieu,
                     TruyVan phamVi) {
                return PhieuInLamSangRepository.getDuLieuInDonThuoc(phieu, phamVi);
            }

            @Override
            public ClinicalOrderData getDuLieuPhieuChiDinh(IPhieuBaoCaoRepository.Phieu phieu,
                     TruyVan phamVi) {
                return PhieuInLamSangRepository.getDuLieuPhieuChiDinh(phieu, phamVi);
            }

            @Override
            public LichHenIn getLichHenInPhieu(IPhieuBaoCaoRepository.Phieu phieu,
                     TruyVan phamVi) {
                var ketQua = PhieuInLamSangRepository.getLichHenInPhieu(phieu, phamVi);
                return (ketQua == null ? null : new LichHenIn(ketQua.code(),
                         ketQua.name(),
                         ketQua.age(),
                         ketQua.gender(),
                         ketQua.address(),
                         ketQua.appointmentTime(),
                         ketQua.instructions(),
                         ketQua.date(),
                         ketQua.doctor()));
            }

        });
    }

    private static final HeThongBangQuanTriHandler HE_THONG_BANG_QUAN_TRI_HANDLER = buildHeThongBangQuanTriHandler();
    public static HeThongBangQuanTriHandler getHeThongBangQuanTriHandler() {
        return HE_THONG_BANG_QUAN_TRI_HANDLER;
    }
    private static HeThongBangQuanTriHandler buildHeThongBangQuanTriHandler() {
        return new HeThongBangQuanTriHandler(new IHeThongBangQuanTriRepository() {
            @Override
            public void updateTrangThaiHoatDongKho(int id, boolean hoatDong, Integer maNguoiThucHien) throws SQLException {
                HeThongBangQuanTriRepository.updateTrangThaiHoatDongKho(id, hoatDong, maNguoiThucHien);
            }

            @Override
            public void updateTrangThaiHoatDongKhoa(int id, boolean hoatDong, Integer maNguoiThucHien) throws SQLException {
                HeThongBangQuanTriRepository.updateTrangThaiHoatDongKhoa(id, hoatDong, maNguoiThucHien);
            }

            @Override
            public void updateTrangThaiHoatDongPhong(int id, boolean hoatDong, Integer maNguoiThucHien) throws SQLException {
                HeThongBangQuanTriRepository.updateTrangThaiHoatDongPhong(id, hoatDong, maNguoiThucHien);
            }

            @Override
            public List<Object[]> getDanhMuc(String tenDanhMuc) throws SQLException {
                return HeThongBangQuanTriRepository.getDanhMuc(tenDanhMuc);
            }

            @Override
            public List<OptionItem> getDanhSachCoSo() throws SQLException {
                var ketQua = HeThongBangQuanTriRepository.getDanhSachCoSo();
                return ketQua.stream().map(dong -> (dong == null ? null : new OptionItem(dong.id(),
                         dong.name()))).collect(Collectors.toCollection(ArrayList::new));
            }

            @Override
            public List<OptionItem> getDanhSachKhoa() throws SQLException {
                var ketQua = HeThongBangQuanTriRepository.getDanhSachKhoa();
                return ketQua.stream().map(dong -> (dong == null ? null : new OptionItem(dong.id(),
                         dong.name()))).collect(Collectors.toCollection(ArrayList::new));
            }

            @Override
            public List<OptionItem> getDanhSachNhanVien() throws SQLException {
                var ketQua = HeThongBangQuanTriRepository.getDanhSachNhanVien();
                return ketQua.stream().map(dong -> (dong == null ? null : new OptionItem(dong.id(),
                         dong.name()))).collect(Collectors.toCollection(ArrayList::new));
            }

            @Override public List<OptionItem> getDanhSachNhanVienTrongCoSo(int facility) throws SQLException {
                return HeThongBangQuanTriRepository.getDanhSachNhanVien(facility).stream()
                        .map(row -> new OptionItem(row.id(), row.name())).toList();
            }
            @Override public List<Object[]> getDuLieuChamCongTrongPhamVi(int facility, int department) {
                return HeThongBangQuanTriRepository.getDuLieuChamCong(facility, department);
            }
            @Override public List<Object[]> getDuLieuChamCong() {
                return HeThongBangQuanTriRepository.getDuLieuChamCong();
            }

            @Override
            public int saveKho(Integer id,
                     int maCoSo,
                     String ten,
                     String loai,
                     Integer maNguoiPhuTrach,
                     boolean hoatDong,
                     Integer maNguoiThucHien) throws SQLException {
                return HeThongBangQuanTriRepository.saveKho(id, maCoSo, ten, loai, maNguoiPhuTrach, hoatDong, maNguoiThucHien);
            }

            @Override
            public int saveKhoa(Integer id,
                     int maCoSo,
                     String ten,
                     String moTa,
                     boolean hoatDong,
                     Integer maNguoiThucHien) throws SQLException {
                return HeThongBangQuanTriRepository.saveKhoa(id, maCoSo, ten, moTa, hoatDong, maNguoiThucHien);
            }

            @Override
            public int savePhong(Integer id,
                     int maKhoa,
                     String ten,
                     String viTri,
                     boolean hoatDong,
                     Integer maNguoiThucHien) throws SQLException {
                return HeThongBangQuanTriRepository.savePhong(id, maKhoa, ten, viTri, hoatDong, maNguoiThucHien);
            }

            @Override
            public WarehouseRecord findKho(int id) throws SQLException {
                var ketQua = HeThongBangQuanTriRepository.findKho(id);
                return (ketQua == null ? null : new WarehouseRecord(ketQua.id(),
                         ketQua.facilityId(),
                         ketQua.name(),
                         ketQua.type(),
                         ketQua.managerId(),
                         ketQua.active()));
            }

            @Override
            public DepartmentRecord findKhoa(int id) throws SQLException {
                var ketQua = HeThongBangQuanTriRepository.findKhoa(id);
                return (ketQua == null ? null : new DepartmentRecord(ketQua.id(),
                         ketQua.facilityId(),
                         ketQua.name(),
                         ketQua.description(),
                         ketQua.active()));
            }

            @Override
            public RoomRecord findPhong(int id) throws SQLException {
                var ketQua = HeThongBangQuanTriRepository.findPhong(id);
                return (ketQua == null ? null : new RoomRecord(ketQua.id(),
                         ketQua.departmentId(),
                         ketQua.name(),
                         ketQua.location(),
                         ketQua.active()));
            }

        });
    }

    private static final HeThongGiamSatChiTietHandler HE_THONG_GIAM_SAT_CHI_TIET_HANDLER = buildHeThongGiamSatChiTietHandler();
    public static HeThongGiamSatChiTietHandler getHeThongGiamSatChiTietHandler() {
        return HE_THONG_GIAM_SAT_CHI_TIET_HANDLER;
    }
    private static HeThongGiamSatChiTietHandler buildHeThongGiamSatChiTietHandler() {
        return new HeThongGiamSatChiTietHandler(new IHeThongGiamSatChiTietRepository() {
            @Override public String getTrongPhamVi(String type, String id, int facility, int department) {
                return HeThongGiamSatChiTietRepository.getTrongPhamVi(type, id, facility, department);
            }

            @Override
            public String getTomTatBanGhiGiamSat(String loaiTaiNguyen, String maTaiNguyen) {
                return HeThongGiamSatChiTietRepository.getTomTatBanGhiGiamSat(loaiTaiNguyen, maTaiNguyen);
            }

        });
    }

}

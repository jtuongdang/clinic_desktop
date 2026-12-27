package vn.clinicmanagement.application.cabinet.interfaces;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.inventory.interfaces.INhaThuocDanhSachRepository;
import vn.clinicmanagement.application.inventory.interfaces.ITieuHaoDichVuRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Dữ liệu tủ trực, tách khỏi kho bán thuốc. Phiếu nhập bù là phiếu chuyển kho đến tủ. */
public interface ITuTrucRepository {
    record Kho(int id, String ten, String loai) {
        public Kho(int id, String name) { this(id, name, null); }
        @Override public String toString() { return ten; }
    }
    record Phieu(int id, String loaiNguon, String trangThai, LocalDateTime thoiDiemTao,
                 LocalDateTime ngayChiDinh, String ma, String maThucHien, String loai,
                 String loaiBenhNhan, String khoa, String viTri) {}
    record HaoPhiXetNghiem(long id, String maChiDinh, String tenDichVu) {}
    enum LoaiVatTuNhapBu { HOA_CHAT, VAT_TU }
    enum NhomTonKho { VAT_TU, THUOC, HOA_CHAT }
    record Lo(int id, int idMatHang, String ma, String ten, String donVi, String lo, LocalDate hanSuDung,
              BigDecimal soLuong, String loaiMatHang, BigDecimal donGiaVon, String soDangKy) {
        public Lo(int id, int itemId, String code, String name, String unit, String batch, LocalDate expiry,
                  BigDecimal quantity, String itemType) {
            this(id, itemId, code, name, unit, batch, expiry, quantity, itemType, null, null);
        }
        public Lo(int id, int itemId, String code, String name, String unit, String batch, LocalDate expiry,
                  BigDecimal quantity) {
            this(id, itemId, code, name, unit, batch, expiry, quantity, null);
        }
        public Lo(int id, String code, String name, String unit, String batch, LocalDate expiry, BigDecimal quantity) {
            this(id, 0, code, name, unit, batch, expiry, quantity);
        }

        public LoaiVatTuNhapBu phanLoaiNhapBu() {
            var nhom = phanLoaiTonKho();
            if (nhom == NhomTonKho.HOA_CHAT) return LoaiVatTuNhapBu.HOA_CHAT;
            return nhom == NhomTonKho.VAT_TU ? LoaiVatTuNhapBu.VAT_TU : null;
        }

        public NhomTonKho phanLoaiTonKho() {
            if ("THUOC".equalsIgnoreCase(loaiMatHang)) return NhomTonKho.THUOC;
            if ("HOA_CHAT".equalsIgnoreCase(loaiMatHang)) return NhomTonKho.HOA_CHAT;
            if (!"VAT_TU".equalsIgnoreCase(loaiMatHang)) return null;
            // Older catalogs use VAT_TU and the HC prefix for chemical reagents.
            return ma != null && ma.regionMatches(true, 0, "HC", 0, 2)
                    ? NhomTonKho.HOA_CHAT : NhomTonKho.VAT_TU;
        }
    }
    enum LoaiDieuChinh { TRA_KHO_TONG, XUAT_HUY }
    record DieuChinhTon(PhanQuyenNguCanh nguCanh, LoaiDieuChinh loai, int idTuTruc, int idLo,
                        Integer idKhoDichDen, BigDecimal soLuong, String lyDo) {}
    record NhuCauBu(long id, int idMatHang, String ma, String ten, String donVi, BigDecimal soLuongKhaDung,
                    String maBenhNhan, String tenBenhNhan, String phongChiDinh,
                    String gioiTinh, String tuoiDangChu, String soTheBHYT) {
        public NhuCauBu(long id, int itemId, String code, String name, String unit, BigDecimal quantityAvailable) {
            this(id, itemId, code, name, unit, quantityAvailable, "", "", "", "", "", "");
        }
    }
    record TonTheoLo(int idMatHang,String ma,String ten,String donVi,String lo,LocalDate hanSuDung,
                     BigDecimal tonDauKy,BigDecimal daNhan,BigDecimal daXuat,BigDecimal ketThuc) {}
    record GiaoDichTon(LocalDateTime thoiDiemPhatSinh,int idMatHang,String ma,String ten,String donVi,String lo,
                       String loaiGiaoDich,String maChungTu,BigDecimal chenhLech,BigDecimal truoc,BigDecimal sau) {}
    record BaoCaoTon(List<TonTheoLo> soDu,List<GiaoDichTon> giaoDich) {
        public BaoCaoTon { soDu=soDu==null?List.of():List.copyOf(soDu);giaoDich=giaoDich==null?List.of():List.copyOf(giaoDich); }
    }
    record ClaimNhuCau(long idNhuCau,BigDecimal soLuong) {}
    record DongYeuCau(int idMatHang, BigDecimal soLuong,List<ClaimNhuCau> yeuCau) {
        public DongYeuCau(int itemId,BigDecimal quantity){this(itemId,quantity,List.of());}
        public DongYeuCau { yeuCau=yeuCau==null?List.of():List.copyOf(yeuCau); }
    }
    record YeuCau(int idTuTruc, int idKhoNguon, String ghiChu, List<DongYeuCau> cacDong,
                  PhanQuyenNguCanh nguCanh, UUID maThaoTac, int idKhoa) {
        public YeuCau(int cabinetId, int sourceWarehouseId, String note, List<DongYeuCau> lines,
                      PhanQuyenNguCanh context, UUID operationKey) {
            this(cabinetId, sourceWarehouseId, note, lines, context, operationKey,
                    context == null ? 0 : context.idKhoa());
        }
        public YeuCau(int cabinetId, int sourceWarehouseId, String note, List<DongYeuCau> lines,
                      PhanQuyenNguCanh context) {
            this(cabinetId, sourceWarehouseId, note, lines, context, UUID.randomUUID());
        }
        public YeuCau { cacDong = cacDong == null ? List.of() : List.copyOf(cacDong); }
    }
    record DongChuyenKho(int id, int idMatHang, String ma, String ten, String donVi,
                         BigDecimal duocYeuCau, BigDecimal daDuyet, BigDecimal daXuat, BigDecimal daNhan) {}
    record LoChuyenKho(int id, int idDong, int idLo, String lo, LocalDate hanSuDung,
                       BigDecimal daXuat, BigDecimal daNhan) {}
    record ChuyenKho(int id, String ma, String trangThai, long phienBan, List<DongChuyenKho> cacDong,
                     List<LoChuyenKho> cacLo) {
        public ChuyenKho(int id,String code,String status,long version,List<DongChuyenKho> lines){
            this(id,code,status,version,lines,List.of());
        }
        public ChuyenKho { cacDong = cacDong == null ? List.of() : List.copyOf(cacDong); cacLo=cacLo==null?List.of():List.copyOf(cacLo); }
    }
    record CapDuyet(int idDong, BigDecimal soLuong) {}
    record PhanBoXuat(int idDong, int idLo, BigDecimal soLuong) {}
    record PhanBoNhan(int idPhanBo, BigDecimal soLuong, String lyDo) {}
    record DinhMucTuTruc(int idMatHang,BigDecimal toiThieu,BigDecimal mucTieu,BigDecimal toiDa,long phienBan) {}
    record KhoaTuTruc(int id,String ten,boolean duocPhanCong) { @Override public String toString(){return ten;} }
    record LuuDinhMuc(PhanQuyenNguCanh nguCanh,int idTuTruc,int idMatHang,BigDecimal toiThieu,
                      BigDecimal mucTieu,BigDecimal toiDa,long phienBanDuKien) {}
    record ThaoTac(int idChungTu, long phienBanDuKien, UUID maThaoTac, String lyDo,
                   PhanQuyenNguCanh nguCanh) {}
    record LenhDuyet(ThaoTac thaoTac, List<CapDuyet> cacDong) {
        public LenhDuyet { cacDong = cacDong == null ? List.of() : List.copyOf(cacDong); }
    }
    record LenhXuat(ThaoTac thaoTac, List<PhanBoXuat> cacPhanBo) {
        public LenhXuat { cacPhanBo = cacPhanBo == null ? List.of() : List.copyOf(cacPhanBo); }
    }
    record LenhNhan(ThaoTac thaoTac, List<PhanBoNhan> cacPhanBo) {
        public LenhNhan { cacPhanBo = cacPhanBo == null ? List.of() : List.copyOf(cacPhanBo); }
    }
    /** Lấy danh sách tủ trực đang hoạt động theo mã cơ sở. */
    List<Kho> getDanhSachTuTruc(int facilityId);

    /** Lấy danh sách tủ trực thuộc khoa và cơ sở của phiên đăng nhập hiện tại. */
    default List<Kho> getDanhSachTuTruc(PhanQuyenNguCanh context) { return context==null?List.of():getDanhSachTuTruc(context.idCoSo()); }

    /** Lấy danh sách các khoa có tủ trực dành cho quản trị viên hoặc tài khoản có quyền duyệt. */
    default List<KhoaTuTruc> getDanhSachKhoaCoTuTruc(PhanQuyenNguCanh context) { return List.of(); }

    /** Lấy danh sách tủ trực theo khoa được chọn. */
    default List<Kho> getDanhSachTuTruc(PhanQuyenNguCanh context, int departmentId) { return getDanhSachTuTruc(context); }

    /** Lấy danh sách kho nguồn cung cấp vật tư cho tủ trực theo cơ sở. */
    List<Kho> getDanhSachKhoCapVatTu(int facilityId);

    /** Lấy danh sách kho nguồn cung cấp vật tư trong phạm vi phiên đăng nhập. */
    default List<Kho> getDanhSachKhoCapVatTu(PhanQuyenNguCanh context) { return context==null?List.of():getDanhSachKhoCapVatTu(context.idCoSo()); }

    /** Kho tổng và kho vật tư hoạt động tại cơ sở đang làm việc. */
    default List<Kho> getDanhSachKhoNhanVatTuTraVe(PhanQuyenNguCanh context) { return List.of(); }

    /** Trả vật tư hoặc xuất hủy từ lô tủ trực, đồng thời ghi sổ tồn. */
    default KetQua<String> adjustTonKhoTuTruc(DieuChinhTon command) {
        return KetQua.failure("NOT_SUPPORTED", "Chưa hỗ trợ điều chỉnh tồn tủ trực.");
    }

    /** Lấy danh sách phiếu tủ trực trong khoảng thời gian theo cơ sở và tủ trực. */
    List<Phieu> getDanhSachPhieuTuTruc(int facilityId, int cabinetId, LocalDateTime from, LocalDateTime until);

    /** Lấy danh sách phiếu tủ trực theo ngữ cảnh phiên đăng nhập hiện tại. */
    default List<Phieu> getDanhSachPhieuTuTruc(PhanQuyenNguCanh context,int cabinetId,LocalDateTime from,LocalDateTime until) { return context==null?List.of():getDanhSachPhieuTuTruc(context.idCoSo(),cabinetId,from,until); }

    /** Lấy danh sách phiếu tủ trực theo khoa được chọn. */
    default List<Phieu> getDanhSachPhieuTuTruc(PhanQuyenNguCanh context,int departmentId,int cabinetId,LocalDateTime from,LocalDateTime until) { return getDanhSachPhieuTuTruc(context,cabinetId,from,until); }

    /** Lấy các ca xét nghiệm vừa ghi sổ hao phí tại tủ trực CLS trong phạm vi phiên đăng nhập. */
    default List<HaoPhiXetNghiem> getTieuHaoXetNghiemDaGhiSoGanDay(PhanQuyenNguCanh context, int departmentId, int cabinetId) {
        return List.of();
    }

    /** Lấy danh sách lô tồn kho của một kho theo cơ sở. */
    List<Lo> getDanhSachLoTonKho(int facilityId, int warehouseId);

    /** Lấy danh sách lô tồn kho trong phạm vi phiên đăng nhập. */
    default List<Lo> getDanhSachLoTonKho(PhanQuyenNguCanh context,int warehouseId) { return context==null?List.of():getDanhSachLoTonKho(context.idCoSo(),warehouseId); }

    /** Kho và tủ trực đang hoạt động trong phạm vi được phép tra cứu tồn. */
    default List<Kho> getDanhSachKhoTraCuuTon(PhanQuyenNguCanh context) { return List.of(); }

    /** Các lô của kho được phép tra cứu, kể cả lô đã hết tồn. */
    default List<Lo> getDanhSachLoTonDeTraCuu(PhanQuyenNguCanh context, int warehouseId) { return getDanhSachLoTonKho(context, warehouseId); }

    /** Lấy danh mục vật tư đang hoạt động, kể cả vật tư chưa có lô tồn trong kho cấp. */
    default List<Lo> getDanhSachVatTuDangHoatDong(PhanQuyenNguCanh context) { return List.of(); }

    /** Lấy bảng chi tiết các dòng vật tư của một phiếu tủ trực. */
    INhaThuocDanhSachRepository.Bang getChiTietPhieuTuTruc(int facilityId, int cabinetId, Phieu ticket);

    /** Lấy bảng chi tiết phiếu tủ trực trong phạm vi phiên đăng nhập. */
    default INhaThuocDanhSachRepository.Bang getChiTietPhieuTuTruc(PhanQuyenNguCanh context,int cabinetId,Phieu ticket) {
        if(context==null)throw new IllegalStateException("Phiên hiện tại không hợp lệ.");
        return getChiTietPhieuTuTruc(context.idCoSo(),cabinetId,ticket);
    }

    /** Lấy bảng chi tiết phiếu tủ trực theo khoa được chọn. */
    default INhaThuocDanhSachRepository.Bang getChiTietPhieuTuTruc(PhanQuyenNguCanh context,int departmentId,int cabinetId,Phieu ticket) {
        return getChiTietPhieuTuTruc(context,cabinetId,ticket);
    }

    /** Lập yêu cầu nhập bù cơ số tủ trực ở trạng thái chờ duyệt, chưa trừ kho cấp. */
    KetQua<String> createYeuCauNhapBuTuTruc(YeuCau request);

    /** Đọc thông tin đầy đủ của phiếu chuyển kho vào tủ trực. */
    default ChuyenKho getThongTinPhieuChuyenKhoTuTruc(int facilityId, int cabinetId, int documentId) {
        throw new UnsupportedOperationException("Chưa hỗ trợ đọc chi tiết chuyển kho.");
    }

    /** Đọc thông tin phiếu chuyển kho theo ngữ cảnh phiên đăng nhập. */
    default ChuyenKho getThongTinPhieuChuyenKhoTuTruc(PhanQuyenNguCanh context,int cabinetId,int documentId) {
        if(context==null)throw new IllegalStateException("Phiên hiện tại không hợp lệ.");
        return getThongTinPhieuChuyenKhoTuTruc(context.idCoSo(),cabinetId,documentId);
    }

    /** Lấy cấu hình định mức cơ số tối thiểu, mục tiêu và tối đa của tủ trực. */
    default List<DinhMucTuTruc> getDanhSachDinhMucTuTruc(PhanQuyenNguCanh context,int cabinetId) { return List.of(); }

    /** Lấy danh sách nhu cầu nhập bù phát sinh từ tiêu hao dịch vụ chưa được lập phiếu. */
    default List<NhuCauBu> getDanhSachNhuCauNhapBuKhaDung(PhanQuyenNguCanh context,int cabinetId){return List.of();}

    /** Lấy nhu cầu nhập bù trong khoa được chọn của tủ trực. */
    default List<NhuCauBu> getDanhSachNhuCauNhapBuKhaDung(PhanQuyenNguCanh context, int cabinetId, int departmentId) {
        return context != null && departmentId == context.idKhoa()
                ? getDanhSachNhuCauNhapBuKhaDung(context, cabinetId) : List.of();
    }

    /** Lấy báo cáo xuất nhập tồn theo kỳ của kho hoặc tủ trực. */
    default BaoCaoTon getBaoCaoXuatNhapTonTheoKy(PhanQuyenNguCanh context,int warehouseId,LocalDateTime from,LocalDateTime until){return new BaoCaoTon(List.of(),List.of());}

    /** Lấy danh sách khoa phòng kèm trạng thái được phân công quản lý tủ trực. */
    default List<KhoaTuTruc> getDanhSachKhoaPhongGanTuTruc(PhanQuyenNguCanh context,int cabinetId) { return List.of(); }

    /** Lưu danh sách khoa phòng được phân công quản lý tủ trực. */
    default KetQua<Boolean> saveDanhSachKhoaPhongGanTuTruc(PhanQuyenNguCanh context,int cabinetId,List<Integer> departmentIds) {
        return KetQua.failure("NOT_SUPPORTED","Chưa hỗ trợ gán tủ trực cho khoa/phòng.");
    }

    /** Lấy danh sách các bản ghi tiêu hao dịch vụ đang chờ xử lý lại. */
    default List<ITieuHaoDichVuRepository.ChoXuLy> getDanhSachTieuHaoChoXuLy(PhanQuyenNguCanh context){return List.of();}

    /** Thử ghi sổ lại một bản ghi tiêu hao đang chờ sau khi đã bổ sung tồn kho. */
    default KetQua<ITieuHaoDichVuRepository.BienNhan> xuLyLaiTieuHaoDangCho(PhanQuyenNguCanh context,long consumptionId){return KetQua.failure("NOT_SUPPORTED","Chưa hỗ trợ xử lý tiêu hao chờ.");}

    /** Lấy dữ liệu báo cáo tiêu hao vật tư theo khoa phòng trong khoảng thời gian. */
    default List<ITieuHaoDichVuRepository.BaoCaoDong> getBaoCaoTieuHaoVatTu(PhanQuyenNguCanh context,LocalDateTime from,LocalDateTime until){return List.of();}

    /** Lưu cấu hình định mức cơ số cho một vật tư trong tủ trực. */
    default KetQua<DinhMucTuTruc> saveDinhMucTuTruc(LuuDinhMuc command) {
        return KetQua.failure("NOT_SUPPORTED","Chưa hỗ trợ cấu hình cơ số tủ trực.");
    }

    /** Duyệt phiếu yêu cầu nhập bù tủ trực. */
    default KetQua<ChuyenKho> approvePhieuNhapBuTuTruc(LenhDuyet command) {
        return KetQua.failure("NOT_SUPPORTED", "Chưa hỗ trợ duyệt phiếu tủ trực.");
    }

    /** Xuất kho nguồn theo lô cho phiếu nhập bù tủ trực đã duyệt. */
    default KetQua<ChuyenKho> issueKhoTheoPhieuNhapBuTuTruc(LenhXuat command) {
        return KetQua.failure("NOT_SUPPORTED", "Chưa hỗ trợ xuất phiếu tủ trực.");
    }

    /** Xác nhận nhận vật tư vào tủ trực từ phiếu đã xuất kho. */
    default KetQua<ChuyenKho> confirmNhanVatTuTuTruc(LenhNhan command) {
        return KetQua.failure("NOT_SUPPORTED", "Chưa hỗ trợ nhận phiếu tủ trực.");
    }

    /** Hủy phiếu yêu cầu nhập bù khi chưa xuất kho. */
    default KetQua<ChuyenKho> cancelPhieuNhapBuTuTruc(ThaoTac command) {
        return KetQua.failure("NOT_SUPPORTED", "Chưa hỗ trợ hủy phiếu tủ trực.");
    }

    /** Đảo giao dịch phiếu tủ trực đã hoàn tất để hoàn tồn kho. */
    default KetQua<ChuyenKho> reversePhieuNhapBuTuTruc(ThaoTac command) {
        return KetQua.failure("NOT_SUPPORTED", "Chưa hỗ trợ đảo phiếu tủ trực.");
    }
}

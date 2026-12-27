package vn.clinicmanagement.application.reports.get;

import vn.clinicmanagement.application.authorization.BoXuLyCoPhanQuyen;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;

import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanLyDoMa;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.common.interfaces.IQueryHandler;
import vn.clinicmanagement.application.reports.interfaces.IThongKeBaoCaoKhoRepository;
import vn.clinicmanagement.application.reports.dto.KhoBaoCaoDTO;
import vn.clinicmanagement.application.reports.dto.KhoBaoCaoMatHangDTO;
import vn.clinicmanagement.domain.inventory.MatHang;
import vn.clinicmanagement.domain.inventory.TonKho;
import vn.clinicmanagement.domain.repositories.IKhoRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Xử lý truy vấn báo cáo xuất nhập tồn kho dược & cảnh báo hết hạn (RPT-01).
 * Thẩm quyền yêu cầu: ADMIN, DIRECTOR, PHARMACIST.
 */
public final class GetKhoBaoCaoHandler extends BoXuLyCoPhanQuyen implements IQueryHandler<GetKhoBaoCaoQuery, KhoBaoCaoDTO> {


    private final IThongKeBaoCaoKhoRepository duLieuNguon;
    private final IKiemToanWriteRepository congGhiKiemToanThanhVien;

    public GetKhoBaoCaoHandler(IThongKeBaoCaoKhoRepository dataSource, IKiemToanWriteRepository auditWritePort) {
        this.duLieuNguon = Objects.requireNonNull(dataSource, "dataSource");
        this.congGhiKiemToanThanhVien = auditWritePort;
    }

    public GetKhoBaoCaoHandler(IThongKeBaoCaoKhoRepository dataSource) {
        this(dataSource, null);
    }

    public GetKhoBaoCaoHandler(IKhoRepository khoRepository, IKiemToanWriteRepository auditWritePort) {
        this(fromRepository(khoRepository), auditWritePort);
    }

    public GetKhoBaoCaoHandler(IKhoRepository khoRepository) {
        this(fromRepository(khoRepository), null);
    }

    public GetKhoBaoCaoHandler(IKhoRepository khoRepository, IThongKeBaoCaoKhoRepository dataSource) {
        this(dataSource != null ? dataSource : fromRepository(khoRepository), null);
    }

    public GetKhoBaoCaoHandler(IKhoRepository khoRepository, IThongKeBaoCaoKhoRepository dataSource, IKiemToanWriteRepository auditWritePort) {
        this(dataSource != null ? dataSource : fromRepository(khoRepository), auditWritePort);
    }

    private static IThongKeBaoCaoKhoRepository fromRepository(IKhoRepository khoRepository) {
        Objects.requireNonNull(khoRepository, "khoRepository");
        return new IThongKeBaoCaoKhoRepository() {
            @Override
            public List<TonKho> getLoTonKhoBaoCao(Integer warehouseId) {
                if (warehouseId != null && warehouseId > 0) {
                    List<TonKho> danhSach = khoRepository.getDanhSachLoTheoKho(warehouseId);
                    return danhSach != null ? danhSach : List.of();
                }
                List<MatHang> cacPhanTuTatCa = khoRepository.findMatHang(null, true);
                if (cacPhanTuTatCa == null) return List.of();
                List<TonKho> ketQua = new ArrayList<>();
                for (MatHang matHang : cacPhanTuTatCa) {
                    if (matHang != null && matHang.getTonKhos() != null) ketQua.addAll(matHang.getTonKhos());
                }
                if (ketQua.isEmpty()) {
                    for (int k = 1; k <= 5; k++) {
                        List<TonKho> b = khoRepository.getDanhSachLoTheoKho(k);
                        if (b != null) ketQua.addAll(b);
                    }
                }
                return ketQua;
            }

            @Override public MatHang getMatHangTheoMa(int itemId) { return khoRepository.findMatHangTheoId(itemId).orElse(null); }

            @Override
            public List<MatHang> getDanhSachMatHangBaoCao() {
                List<MatHang> cacPhanTu = khoRepository.findMatHang(null, true);
                return cacPhanTu != null ? cacPhanTu : List.of();
            }
        };
    }

    @Override
    public KetQua<KhoBaoCaoDTO> handle(GetKhoBaoCaoQuery query) {
        if (query == null) {
            return KetQua.failure("QUERY_INVALID", "Truy vấn báo cáo tồn kho dược phẩm không được để trống.");
        }

        var nguCanh = query.getAuthorizationContext();
        var scope = phamViDuLieu(nguCanh, "BAO_CAO", HanhDongQuyen.XEM_BAO_CAO_KHO);
        if (scope.isEmpty()) {
            TinhToanVaKiemToanBaoCao.logAudit(congGhiKiemToanThanhVien, query.getAuditActorContext(),
                    KiemToanTaiNguyenLoai.ITEM, 1, KiemToanKetQua.DENIED, KiemToanLyDoMa.AUTH_FORBIDDEN);
            return KetQua.failure("AUTHZ_DENIED",
                    "Chỉ Quản trị viên (ADMIN), Giám đốc (DIRECTOR) hoặc Dược sĩ (PHARMACIST) mới có quyền truy cập báo cáo kho dược phẩm.");
        }

        LocalDate tinhDenNgay = query.getToDate() != null ? query.getToDate() : LocalDate.now();
        int soNgayCanhBao = query.getExpiryAlertDays();

        List<TonKho> batches;
        try {
            batches = scope.get() == vn.clinicmanagement.domain.common.enums.PhamViDuLieu.KHO_DUOC_GIAO
                    ? duLieuNguon.getLoTonKhoDuocGiao(query.getWarehouseId(), nguCanh.idCoSo(), nguCanh.idKhoa(), nguCanh.idNhanVien())
                    : duLieuNguon.getLoTonKhoBaoCao(query.getWarehouseId(), nguCanh.idCoSo());
            if (batches == null) batches = List.of();
        } catch (Exception ex) {
            return KetQua.failure("DATA_FETCH_FAILED", "Không thể lấy dữ liệu tồn kho: " + ex.getMessage());
        }

        Map<Integer, MatHang> anhXaPhanTu = loadItemMap();
        Map<Integer, BigDecimal> phanTuTongCacSoLuong = sumQuantitiesByItem(batches);

        BigDecimal tongTonKhoSoLuong = BigDecimal.ZERO;
        BigDecimal giaTriTongTonKho = BigDecimal.ZERO;
        BigDecimal giaTriTongBanLe = BigDecimal.ZERO;
        Set<Integer> duyNhatPhanTuCacMa = new HashSet<>();
        Set<Integer> thapMatHangCacMa = new HashSet<>();

        List<KhoBaoCaoMatHangDTO> cacPhanTu = new ArrayList<>();
        List<KhoBaoCaoMatHangDTO> hanDungCacCanhBao = new ArrayList<>();
        List<KhoBaoCaoMatHangDTO> thapTonKhoCacCanhBao = new ArrayList<>();

        int soLuongHetHan = 0;
        int soLuongGanHanDung = 0;
        int stt = 1;

        for (TonKho tk : batches) {
            if (tk == null || tk.isDeleted()) continue;
            int maMatHang = tk.getMaItem();
            duyNhatPhanTuCacMa.add(maMatHang);

            MatHang matHang = anhXaPhanTu.computeIfAbsent(maMatHang, duLieuNguon::getMatHangTheoMa);
            String maPhanTu = (matHang != null && matHang.getMaItem() != null) ? matHang.getMaItem() : "ITM-" + maMatHang;
            String tenMatHang = (matHang != null && matHang.getTenItem() != null) ? matHang.getTenItem() : "Dược phẩm #" + maMatHang;
            String donVi = (matHang != null && matHang.getDonViCoBan() != null && !matHang.getDonViCoBan().isBlank()) ? matHang.getDonViCoBan() : "Đơn vị";

            BigDecimal qty = tk.getSoLuongTon() != null ? tk.getSoLuongTon() : BigDecimal.ZERO;
            BigDecimal giaNhap = resolvePrice(tk.getGiaNhap(), matHang != null ? matHang.getGiaNhapMacDinh() : null);
            BigDecimal giaBanLe = resolvePrice(tk.getGiaBan(), matHang != null ? matHang.getGiaBanMacDinh() : null);

            BigDecimal giaTriDongChiTiet = qty.multiply(giaNhap);
            tongTonKhoSoLuong = tongTonKhoSoLuong.add(qty);
            giaTriTongTonKho = giaTriTongTonKho.add(giaTriDongChiTiet);
            giaTriTongBanLe = giaTriTongBanLe.add(qty.multiply(giaBanLe));

            LocalDate exp = tk.getHanSuDung();
            var loThongTin = tk.getThongTinLoHang();
            Long soNgayToHanDung = exp != null ? ChronoUnit.DAYS.between(tinhDenNgay, exp) : null;
            boolean isExpired = loThongTin.isDaHetHanTai(tinhDenNgay);
            boolean laGanHanDung = loThongTin.sapHetHanTrongSoNgay(tinhDenNgay, soNgayCanhBao);
            if (isExpired) soLuongHetHan++;
            else if (laGanHanDung) soLuongGanHanDung++;

            BigDecimal tongPhanTuSoLuong = phanTuTongCacSoLuong.getOrDefault(maMatHang, BigDecimal.ZERO);
            boolean laThapTonKho = matHang != null && matHang.getNguongTonKho().isDuoiNguongToiThieu(tongPhanTuSoLuong);
            if (laThapTonKho) thapMatHangCacMa.add(maMatHang);

            String trangThai = isExpired ? "HẾT HẠN" : (laGanHanDung ? "CẬN HẠN" : "BÌNH THƯỜNG");
            String ghiChu = isExpired ? "ĐÃ HẾT HẠN - Khóa xuất kho ngay"
                    : (laGanHanDung ? "Ưu tiên cấp phát FEFO (còn " + soNgayToHanDung + " ngày)"
                    : (laThapTonKho ? "Dưới mức tồn tối thiểu" : ""));

            KhoBaoCaoMatHangDTO phanTuDto = new KhoBaoCaoMatHangDTO(
                    stt++, maMatHang, maPhanTu, tenMatHang, donVi, tk.getMaKho(),
                    "Kho Dược " + (tk.getMaKho() > 0 ? tk.getMaKho() : 1), tk.getSoLo(), exp,
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, qty,
                    giaNhap, giaBanLe, giaTriDongChiTiet, soNgayToHanDung,
                    isExpired, laGanHanDung, laThapTonKho, trangThai, ghiChu);

            cacPhanTu.add(phanTuDto);
            if (isExpired || laGanHanDung) hanDungCacCanhBao.add(phanTuDto);
            if (laThapTonKho) thapTonKhoCacCanhBao.add(phanTuDto);
        }

        KhoBaoCaoDTO dto = new KhoBaoCaoDTO(
                tinhDenNgay, query.getWarehouseId(), duyNhatPhanTuCacMa.size(), tongTonKhoSoLuong,
                giaTriTongTonKho, giaTriTongBanLe, soLuongHetHan, soLuongGanHanDung,
                thapMatHangCacMa.size(), cacPhanTu, hanDungCacCanhBao, thapTonKhoCacCanhBao);

        TinhToanVaKiemToanBaoCao.logAudit(congGhiKiemToanThanhVien, query.getAuditActorContext(),
                KiemToanTaiNguyenLoai.ITEM, 1, KiemToanKetQua.SUCCESS, null);
        return KetQua.success(dto);
    }

    private Map<Integer, MatHang> loadItemMap() {
        Map<Integer, MatHang> anhXaPhanTu = new HashMap<>();
        try {
            List<MatHang> cacPhanTuTatCa = duLieuNguon.getDanhSachMatHangBaoCao();
            if (cacPhanTuTatCa != null) {
                for (MatHang it : cacPhanTuTatCa) {
                    if (it != null && it.getId() != null) anhXaPhanTu.put(it.getId(), it);
                }
            }
        } catch (Exception ignored) {
        }
        return anhXaPhanTu;
    }

    private static Map<Integer, BigDecimal> sumQuantitiesByItem(List<TonKho> batches) {
        Map<Integer, BigDecimal> cacTong = new HashMap<>();
        for (TonKho tk : batches) {
            if (tk == null || tk.isDeleted()) continue;
            BigDecimal qty = tk.getSoLuongTon() != null ? tk.getSoLuongTon() : BigDecimal.ZERO;
            cacTong.put(tk.getMaItem(), cacTong.getOrDefault(tk.getMaItem(), BigDecimal.ZERO).add(qty));
        }
        return cacTong;
    }

    private static BigDecimal resolvePrice(BigDecimal batchPrice, BigDecimal defaultPrice) {
        if (batchPrice != null && batchPrice.compareTo(BigDecimal.ZERO) > 0) return batchPrice;
        return defaultPrice != null ? defaultPrice : BigDecimal.ZERO;
    }
}

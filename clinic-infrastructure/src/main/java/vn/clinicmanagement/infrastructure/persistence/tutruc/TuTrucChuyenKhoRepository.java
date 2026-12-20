package vn.clinicmanagement.infrastructure.persistence.tutruc;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.cabinet.interfaces.ITuTrucRepository.*;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

/** Vòng đời phiếu chuyển kho / nhập bù tủ trực (lập yêu cầu, duyệt, xuất FEFO, nhận, hủy, đảo giao dịch). */
final class TuTrucChuyenKhoRepository {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final JdbcGiaoDichQuanLy quanLyGiaoDichThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;
    private final TuTrucRepository chuSoHuuThanhVien;

    TuTrucChuyenKhoRepository(JdbcConnectionProvider connections, JdbcGiaoDichQuanLy transactions,
                              IKiemToanWriteRepository audit, TuTrucRepository owner) {
        this.nguonKetNoiThanhVien = connections;
        this.quanLyGiaoDichThanhVien = transactions;
        this.kiemToanThanhVien = audit;
        this.chuSoHuuThanhVien = owner;
    }

    KetQua<String> requestNhapBu(YeuCau request) {
        var nguCanh = request == null ? null : request.nguCanh();
        if (!chuSoHuuThanhVien.duocCapQuyen(nguCanh, HanhDongQuyen.YEU_CAU_NHAP_BU))
            return KetQua.failure("FORBIDDEN", "Phiên hiện tại không có quyền lập phiếu nhập bù.");
        if (request.idTuTruc() <= 0 || request.idKhoNguon() <= 0 || request.cacDong().isEmpty()
                || request.maThaoTac() == null
                || request.cacDong().stream().anyMatch(l -> l == null || l.idMatHang() <= 0 || l.soLuong() == null
                    || l.soLuong().signum() <= 0 || l.soLuong().scale() > 4 || l.soLuong().precision() > 18)
                || request.cacDong().stream().anyMatch(l -> l.yeuCau().stream().anyMatch(cl -> cl == null || cl.idNhuCau() <= 0 || cl.soLuong() == null || cl.soLuong().signum() <= 0 || cl.soLuong().scale() > 4)
                    || l.yeuCau().stream().map(ClaimNhuCau::idNhuCau).distinct().count() != l.yeuCau().size()
                    || l.yeuCau().stream().map(ClaimNhuCau::soLuong).reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(l.soLuong()) > 0)
                || request.cacDong().stream().map(DongYeuCau::idMatHang).distinct().count() != request.cacDong().size()
                || (request.ghiChu() != null && request.ghiChu().length() > 400))
            return KetQua.failure("INVALID", "Kiểm tra kho cấp, tủ nhận, số lượng và ghi chú (tối đa 400 ký tự).");
        int maKhoa2 = request.idKhoa();
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            var vatTu = chuSoHuuThanhVien.getDanhSachKhoCapVatTu(nguCanh.idCoSo());
            if (!chuSoHuuThanhVien.hasGanTuTrucNhapBu(nguCanh, request.idTuTruc(), maKhoa2)
                    || vatTu.stream().noneMatch(k -> k.id() == request.idKhoNguon()))
                return KetQua.failure("SCOPE", "Kiểm tra kho cấp trong cơ sở hiện tại và quyền lập phiếu cho khoa của tủ trực.");
            String ma = "NB-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
                var ketNoi = phienMuonKetNoi.connection();
                String payload = requestPayload(request);
                String timHienCo = """
                        SELECT p.maPhieuXuat,p.payloadHash,t.maCoSo,t.maKhoa,x.maKhoXuat,x.maKhoNhan
                        FROM dbo.TuTrucChuyenKhoThaoTac p WITH (UPDLOCK, HOLDLOCK)
                        JOIN dbo.TuTrucChuyenKho t ON t.maPhieuXuat=p.maPhieuXuat
                        JOIN dbo.PhieuXuatKho x ON x.id=p.maPhieuXuat
                        WHERE p.operationKey=? AND p.hanhDong='CREATE'
                        """;
                try (var lenhTruyVan = ketNoi.prepareStatement(timHienCo)) {
                    lenhTruyVan.setObject(1, request.maThaoTac());
                    try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                        if (ketQuaTruyVan.next()) {
                            if (!Objects.equals(ketQuaTruyVan.getString(2), fingerprint(payload)) || ketQuaTruyVan.getInt(3) != nguCanh.idCoSo() || ketQuaTruyVan.getInt(4) != maKhoa2
                                    || ketQuaTruyVan.getInt(5) != request.idKhoNguon() || ketQuaTruyVan.getInt(6) != request.idTuTruc())
                                return KetQua.failure("IDEMPOTENCY_CONFLICT", "Mã thao tác đã dùng cho nội dung khác. Tải lại danh sách phiếu.");
                            if (!hasCungCacDongYeuCau(ketNoi, ketQuaTruyVan.getInt(1), request.cacDong()))
                                return KetQua.failure("IDEMPOTENCY_CONFLICT", "Mã thao tác đã dùng cho nội dung khác. Tải lại danh sách phiếu.");
                            return KetQua.success(maPhieu(ketNoi, ketQuaTruyVan.getInt(1)));
                        }
                    }
                }
                String hoatDongVatTu = "SELECT i.id FROM Item i WITH (HOLDLOCK) WHERE i.id=? AND i.isDeleted=0 "
                        + "AND i.hoatDong=1 AND i.loaiItem IN ('VAT_TU','HOA_CHAT')";
                try (var lenhTruyVan = ketNoi.prepareStatement(hoatDongVatTu)) {
                    for (var dauVao : request.cacDong()) {
                        lenhTruyVan.setInt(1, dauVao.idMatHang());
                        try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                            if (!ketQuaTruyVan.next()) return KetQua.failure("ITEM", "Chỉ nhập bù hóa chất hoặc vật tư đang hoạt động.");
                        }
                    }
                }
                int id;
                String chen = "INSERT INTO PhieuXuatKho(soPhieuXuat,maKhoXuat,maKhoNhan,loaiXuat,trangThaiNoiBo,tongTien,ghiChu,createdBy) "
                        + "OUTPUT INSERTED.id VALUES(?,?,?,'CHUYEN_KHO','CHO_DUYET',0,?,?)";
                try (var lenhTruyVan = ketNoi.prepareStatement(chen)) {
                    lenhTruyVan.setString(1, ma); lenhTruyVan.setInt(2, request.idKhoNguon()); lenhTruyVan.setInt(3, request.idTuTruc());
                    lenhTruyVan.setString(4, "Nhập bù tủ trực" + (request.ghiChu() == null || request.ghiChu().isBlank() ? "" : "; " + request.ghiChu().trim()));
                    lenhTruyVan.setInt(5, nguCanh.idNhanVien());
                    try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { if (!ketQuaTruyVan.next()) throw new SQLException("Missing inserted ID"); id = ketQuaTruyVan.getInt(1); }
                }
                try (var lenhTruyVan = ketNoi.prepareStatement("INSERT INTO TuTrucChuyenKho(maPhieuXuat,maCoSo,maKhoa,trangThai,lyDo,createdBy) VALUES(?,?,?,'REQUESTED',?,?)")) {
                    lenhTruyVan.setInt(1, id); lenhTruyVan.setInt(2, nguCanh.idCoSo()); lenhTruyVan.setInt(3, maKhoa2);
                    lenhTruyVan.setString(4, request.ghiChu()); lenhTruyVan.setInt(5, nguCanh.idNhanVien()); lenhTruyVan.executeUpdate();
                }
                for (var dongChiTiet : request.cacDong()) {
                    int maChuyenDongChiTiet;
                    try (var lenhTruyVan = ketNoi.prepareStatement("INSERT INTO TuTrucChuyenKhoDong(maPhieuXuat,maItem,soLuongYeuCau,createdAt) OUTPUT INSERTED.id VALUES(?,?,?,SYSUTCDATETIME())")) {
                        lenhTruyVan.setInt(1, id); lenhTruyVan.setInt(2, dongChiTiet.idMatHang()); lenhTruyVan.setBigDecimal(3, dongChiTiet.soLuong());
                        try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { if (!ketQuaTruyVan.next()) throw new SQLException("Missing transfer line ID"); maChuyenDongChiTiet = ketQuaTruyVan.getInt(1); }
                    }
                    for (var yeuCauChiTra : dongChiTiet.yeuCau()) {
                        try (var up = ketNoi.prepareStatement("UPDATE dbo.TuTrucNhuCauBu SET soLuongDaClaim=soLuongDaClaim+?,trangThai=CASE WHEN soLuongDaClaim+?=soLuongCoTheBu THEN 'CLAIMED' ELSE 'PARTIAL' END,version=version+1 WHERE id=? AND maCoSo=? AND maKhoa=? AND maKho=? AND maItem=? AND soLuongCoTheBu-soLuongDaClaim>=? AND trangThai IN ('OPEN','PARTIAL')")) {
                            up.setBigDecimal(1, yeuCauChiTra.soLuong()); up.setBigDecimal(2, yeuCauChiTra.soLuong()); up.setLong(3, yeuCauChiTra.idNhuCau());
                            up.setInt(4, nguCanh.idCoSo()); up.setInt(5, maKhoa2); up.setInt(6, request.idTuTruc());
                            up.setInt(7, dongChiTiet.idMatHang()); up.setBigDecimal(8, yeuCauChiTra.soLuong());
                            if (up.executeUpdate() != 1) return KetQua.failure("DEMAND_CONFLICT", "Nhu cầu tiêu hao đã được bù hoặc đổi ở phiên khác. Tải lại trước khi lập phiếu.");
                        }
                        try (var lienKet = ketNoi.prepareStatement("INSERT INTO dbo.TuTrucNhuCauBuClaim(maNhuCauBu,maDongChuyenKho,soLuongClaim,createdBy) VALUES(?,?,?,?)")) {
                            lienKet.setLong(1, yeuCauChiTra.idNhuCau()); lienKet.setInt(2, maChuyenDongChiTiet); lienKet.setBigDecimal(3, yeuCauChiTra.soLuong()); lienKet.setInt(4, nguCanh.idNhanVien()); lienKet.executeUpdate();
                        }
                    }
                }
                recordThaoTacChuyenKho(ketNoi, id, request.maThaoTac(), "CREATE", nguCanh.idNhanVien(), payload);
                kiemToanThanhVien.recordTrongGiaoDichHienTai(new HeThongKiemToanNhapLieu(nguCanh.idNhanVien(), nguCanh.idVaiTro(), nguCanh.maVaiTro(),
                        nguCanh.idCoSo(), maKhoa2, KiemToanHanhDongMa.INV_ISSUE_CREATED, KiemToanTaiNguyenLoai.INVENTORY_ISSUE,
                        id, KiemToanKetQua.SUCCESS, null, Instant.now(), null, nguCanh.idPhien()));
                return KetQua.success(ma);
            } catch (SQLException ex) { throw new IllegalStateException("Không lưu được yêu cầu nhập bù.", ex); }
        });
    }

    ChuyenKho getPhieuChuyenKho(int facilityId, int cabinetId, int documentId) {
        if (facilityId <= 0 || cabinetId <= 0 || documentId <= 0) throw new IllegalArgumentException("Phạm vi phiếu không hợp lệ.");
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) { return readPhieuChuyenKho(phienMuonKetNoi.connection(), facilityId, cabinetId, documentId); }
        catch (SQLException ex) { throw new IllegalStateException("Không tải được chi tiết phiếu tủ trực.", ex); }
    }

    KetQua<ChuyenKho> duyet(LenhDuyet command) {
        ThaoTac op = command == null ? null : command.thaoTac();
        if (op == null || !chuSoHuuThanhVien.duocCapQuyen(op.nguCanh(), HanhDongQuyen.XUAT_KHO)) return KetQua.failure("FORBIDDEN", "Phiên hiện tại không có quyền duyệt phiếu.");
        if (command.cacDong().isEmpty() || command.cacDong().stream().anyMatch(Objects::isNull) || op.idChungTu() <= 0 || op.maThaoTac() == null || op.phienBanDuKien() < 0
                || command.cacDong().stream().map(CapDuyet::idDong).distinct().count() != command.cacDong().size())
            return KetQua.failure("INVALID", "Dữ liệu duyệt phiếu không hợp lệ.");
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
                Connection c = phienMuonKetNoi.connection();
                Header h = lockThongTinChungPhieu(c, op, HanhDongQuyen.XUAT_KHO, true);
                if (h == null) return KetQua.failure("FORBIDDEN", "Kho của phiếu ngoài phạm vi thao tác.");
                String payload = command.cacDong().stream().sorted(Comparator.comparingInt(CapDuyet::idDong)).map(l -> l.idDong() + "=" + l.soLuong()).collect(java.util.stream.Collectors.joining(";"));
                ChuyenKho phatLai = getKetQuaDaGhiNhan(c, op, "APPROVE", payload); if (phatLai != null) return KetQua.success(phatLai);
                
                if (h.createdBy() == op.nguCanh().idNhanVien()) return KetQua.failure("SEPARATION_OF_DUTIES", "Người lập không được tự duyệt phiếu.");
                if (!Set.of("REQUESTED", "PARTIALLY_APPROVED").contains(h.status())) return KetQua.failure("STATE", "Phiếu không ở trạng thái chờ duyệt.");
                for (var dongChiTiet : command.cacDong()) {
                    if (dongChiTiet == null || dongChiTiet.idDong() <= 0 || dongChiTiet.soLuong() == null || dongChiTiet.soLuong().signum() < 0 || dongChiTiet.soLuong().scale() > 4)
                        return KetQua.failure("INVALID_LINE", "Số lượng duyệt không hợp lệ.");
                    try (var lenhTruyVan = c.prepareStatement("UPDATE dbo.TuTrucChuyenKhoDong SET soLuongDuyet=?,version=version+1 WHERE id=? AND maPhieuXuat=? AND ?<=soLuongYeuCau AND soLuongXuat=0")) {
                        lenhTruyVan.setBigDecimal(1, dongChiTiet.soLuong()); lenhTruyVan.setInt(2, dongChiTiet.idDong()); lenhTruyVan.setInt(3, op.idChungTu()); lenhTruyVan.setBigDecimal(4, dongChiTiet.soLuong());
                        if (lenhTruyVan.executeUpdate() != 1) return KetQua.failure("LINE_CONFLICT", "Dòng đã thay đổi hoặc lượng duyệt vượt yêu cầu.");
                    }
                }
                String trangThai2 = trangThaiDaDuyet(c, op.idChungTu());
                try (var lenhTruyVan = c.prepareStatement("UPDATE dbo.TuTrucChuyenKho SET trangThai=?,approvedAt=SYSUTCDATETIME(),approvedBy=?,version=version+1 WHERE maPhieuXuat=? AND version=?")) {
                    lenhTruyVan.setString(1, trangThai2); lenhTruyVan.setInt(2, op.nguCanh().idNhanVien()); lenhTruyVan.setInt(3, op.idChungTu()); lenhTruyVan.setLong(4, op.phienBanDuKien());
                    if (lenhTruyVan.executeUpdate() != 1) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã được cập nhật bởi người khác. Hãy tải lại.");
                }
                updateTrangThaiPhieu(c, op.idChungTu(), trangThai2);
                recordThaoTacChuyenKho(c, op.idChungTu(), op.maThaoTac(), "APPROVE", op.nguCanh().idNhanVien(), payload);
                hanhDongKiemToan(op.nguCanh(), op.idChungTu(), KiemToanHanhDongMa.INV_TRANSFER_APPROVED);
                return KetQua.success(readPhieuChuyenKho(c, op.nguCanh().idCoSo(), findTuTrucPhuTrach(c, op.idChungTu()), op.idChungTu()));
            } catch (SQLException ex) { throw new IllegalStateException("Không duyệt được phiếu tủ trực.", ex); }
        });
    }

    KetQua<ChuyenKho> issueKho(LenhXuat command) {
        ThaoTac op = command == null ? null : command.thaoTac();
        if (op == null || !chuSoHuuThanhVien.duocCapQuyen(op.nguCanh(), HanhDongQuyen.XUAT_KHO)) return KetQua.failure("FORBIDDEN", "Phiên hiện tại không có quyền xuất kho.");
        if (op.idChungTu() <= 0 || op.phienBanDuKien() < 0 || op.maThaoTac() == null || !command.cacPhanBo().isEmpty())
            return KetQua.failure("INVALID", "Lệnh xuất phải dùng phân bổ FEFO và có dữ liệu hợp lệ.");
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
                Connection c = phienMuonKetNoi.connection();
                Header h = lockThongTinChungPhieu(c, op, HanhDongQuyen.XUAT_KHO, true);
                if (h == null) return KetQua.failure("FORBIDDEN", "Kho của phiếu ngoài phạm vi thao tác."); ChuyenKho phatLai = getKetQuaDaGhiNhan(c, op, "ISSUE", "FEFO"); if (phatLai != null) return KetQua.success(phatLai);
                
                if (h.version() != op.phienBanDuKien()) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã thay đổi. Hãy tải lại.");
                if (!Set.of("APPROVED", "PARTIALLY_ISSUED").contains(h.status())) return KetQua.failure("STATE", "Phiếu chưa duyệt hoặc không thể xuất ở trạng thái hiện tại.");
                String ma = maPhieu(c, op.idChungTu()); BigDecimal daGhiSo = BigDecimal.ZERO;
                List<RequestedLine> cacDongChiTietYeuCau = new ArrayList<>();
                try (var lp = c.prepareStatement("SELECT id,maItem,soLuongDuyet,soLuongXuat FROM dbo.TuTrucChuyenKhoDong WITH (UPDLOCK,HOLDLOCK) WHERE maPhieuXuat=? ORDER BY id")) {
                    lp.setInt(1, op.idChungTu());
                    try (var lr = lp.executeQuery()) { while (lr.next()) cacDongChiTietYeuCau.add(new RequestedLine(lr.getInt(1), lr.getInt(2), lr.getBigDecimal(3), lr.getBigDecimal(4))); }
                }
                for (RequestedLine dongChiTiet : cacDongChiTietYeuCau) {
                    int maDongChiTiet = dongChiTiet.id(), maMatHang = dongChiTiet.itemId(); BigDecimal remaining = dongChiTiet.approved().subtract(dongChiTiet.issued());
                    if (remaining.signum() <= 0) continue;
                    List<StockBatch> batches = new ArrayList<>();
                    try (var lenhTruyVan = c.prepareStatement("SELECT t.id,t.soLuongTon,t.giaNhap FROM dbo.TonKho t WITH (UPDLOCK,ROWLOCK) JOIN dbo.Item i ON i.id=t.maItem WHERE t.maKho=? AND t.maItem=? AND t.isDeleted=0 AND i.isDeleted=0 AND i.hoatDong=1 AND t.hanSuDung>=CAST(GETDATE() AS DATE) AND t.soLuongTon>0 ORDER BY t.hanSuDung,t.id")) {
                        lenhTruyVan.setInt(1, h.source()); lenhTruyVan.setInt(2, maMatHang);
                        try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { while (ketQuaTruyVan.next()) batches.add(new StockBatch(ketQuaTruyVan.getInt(1), ketQuaTruyVan.getBigDecimal(2), ketQuaTruyVan.getBigDecimal(3))); }
                    }
                    for (StockBatch lo : batches) {
                        if (remaining.signum() <= 0) break;
                        int maLo = lo.id(); BigDecimal truoc = lo.quantity(), lay = truoc.min(remaining), sau = truoc.subtract(lay), gia = lo.price();
                        try (var up = c.prepareStatement("UPDATE dbo.TonKho SET soLuongTon=?,version=version+1,updatedAt=SYSUTCDATETIME(),updatedBy=? WHERE id=? AND soLuongTon>=? AND isDeleted=0")) {
                            up.setBigDecimal(1, sau); up.setInt(2, op.nguCanh().idNhanVien()); up.setInt(3, maLo); up.setBigDecimal(4, lay);
                            if (up.executeUpdate() != 1) throw new SQLException("Stock changed during transfer issue");
                        }
                        try (var dp = c.prepareStatement("INSERT INTO dbo.ChiTietXuatKho(maPhieuXuat,maItem,maTonKho,soLuong,donGia,createdBy) VALUES(?,?,?,?,?,?)")) {
                            dp.setInt(1, op.idChungTu()); dp.setInt(2, maMatHang); dp.setInt(3, maLo); dp.setBigDecimal(4, lay); dp.setBigDecimal(5, gia); dp.setInt(6, op.nguCanh().idNhanVien()); dp.executeUpdate();
                        }
                        try (var giaoDich = c.prepareStatement("INSERT INTO dbo.InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,maChungTu,createdBy) VALUES(?,?,?,'TU_TRUC_XUAT',?,?,?,?,?)")) {
                            giaoDich.setInt(1, h.source()); giaoDich.setInt(2, maMatHang); giaoDich.setInt(3, maLo); giaoDich.setBigDecimal(4, lay.negate()); giaoDich.setBigDecimal(5, truoc); giaoDich.setBigDecimal(6, sau); giaoDich.setString(7, ma); giaoDich.setInt(8, op.nguCanh().idNhanVien()); giaoDich.executeUpdate();
                        }
                        try (var al = c.prepareStatement("INSERT INTO dbo.TuTrucChuyenKhoLo(maDong,maTonKhoXuat,soLuongXuat) VALUES(?,?,?)")) {
                            al.setInt(1, maDongChiTiet); al.setInt(2, maLo); al.setBigDecimal(3, lay); al.executeUpdate();
                        }
                        remaining = remaining.subtract(lay); daGhiSo = daGhiSo.add(lay);
                    }
                    try (var up = c.prepareStatement("UPDATE dbo.TuTrucChuyenKhoDong SET soLuongXuat=?,version=version+1 WHERE id=?")) {
                        up.setBigDecimal(1, getSoLuongDaGhiSoTheoDong(c, maDongChiTiet)); up.setInt(2, maDongChiTiet); up.executeUpdate();
                    }
                }
                if (daGhiSo.signum() == 0) return KetQua.failure("STOCK", "Kho cấp hiện không còn tồn khả dụng của các vật tư đã duyệt.");
                String trangThai2 = trangThaiDaXuat(c, op.idChungTu());
                try (var up = c.prepareStatement("UPDATE dbo.TuTrucChuyenKho SET trangThai=?,issuedAt=SYSUTCDATETIME(),issuedBy=?,version=version+1 WHERE maPhieuXuat=? AND version=?")) {
                    up.setString(1, trangThai2); up.setInt(2, op.nguCanh().idNhanVien()); up.setInt(3, op.idChungTu()); up.setLong(4, op.phienBanDuKien());
                    if (up.executeUpdate() != 1) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã thay đổi. Hãy tải lại.");
                }
                updateTrangThaiPhieu(c, op.idChungTu(), trangThai2); recordThaoTacChuyenKho(c, op.idChungTu(), op.maThaoTac(), "ISSUE", op.nguCanh().idNhanVien(), "FEFO");
                hanhDongKiemToan(op.nguCanh(), op.idChungTu(), KiemToanHanhDongMa.INV_TRANSFER_ISSUED);
                return KetQua.success(readPhieuChuyenKho(c, op.nguCanh().idCoSo(), h.destination(), op.idChungTu()));
            } catch (SQLException ex) { throw new IllegalStateException("Không xuất được phiếu tủ trực.", ex); }
        });
    }

    KetQua<ChuyenKho> receiveChuyenKho(LenhNhan command) {
        ThaoTac op = command == null ? null : command.thaoTac();
        if (op == null || !chuSoHuuThanhVien.duocCapQuyen(op.nguCanh(), HanhDongQuyen.NHAN_KHO)) return KetQua.failure("FORBIDDEN", "Phiên hiện tại không có quyền nhận vật tư vào tủ.");
        if (op.idChungTu() <= 0 || op.phienBanDuKien() < 0 || op.maThaoTac() == null || command.cacPhanBo().isEmpty()
                || command.cacPhanBo().stream().anyMatch(Objects::isNull)
                || command.cacPhanBo().stream().map(PhanBoNhan::idPhanBo).distinct().count() != command.cacPhanBo().size())
            return KetQua.failure("INVALID", "Dữ liệu nhận phiếu không hợp lệ.");
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
                String payload = command.cacPhanBo().stream().sorted(Comparator.comparingInt(PhanBoNhan::idPhanBo)).map(a -> a.idPhanBo() + "=" + a.soLuong() + "=" + Objects.toString(a.lyDo(), "")).collect(java.util.stream.Collectors.joining(";"));
                Connection c = phienMuonKetNoi.connection();
                Header h = lockThongTinChungPhieu(c, op, HanhDongQuyen.NHAN_KHO, false);
                if (h == null) return KetQua.failure("FORBIDDEN", "Kho của phiếu ngoài phạm vi thao tác."); ChuyenKho phatLai = getKetQuaDaGhiNhan(c, op, "RECEIVE", payload); if (phatLai != null) return KetQua.success(phatLai);
                
                if (h.version() != op.phienBanDuKien()) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã thay đổi. Hãy tải lại.");
                if (!Set.of("ISSUED", "PARTIALLY_ISSUED", "PARTIALLY_RECEIVED").contains(h.status())) return KetQua.failure("STATE", "Phiếu chưa xuất hoặc không thể nhận ở trạng thái hiện tại.");
                long maThaoTac2 = recordThaoTacChuyenKho(c, op.idChungTu(), op.maThaoTac(), "RECEIVE", op.nguCanh().idNhanVien(), payload);
                for (var phieuThu : command.cacPhanBo()) {
                    if (phieuThu == null || phieuThu.idPhanBo() <= 0 || phieuThu.soLuong() == null || phieuThu.soLuong().signum() < 0 || phieuThu.soLuong().scale() > 4
                            || (phieuThu.soLuong().signum() < 1 && (phieuThu.lyDo() == null || phieuThu.lyDo().isBlank()))
                            || (phieuThu.lyDo() != null && phieuThu.lyDo().length() > 500))
                        return KetQua.failure("INVALID_LINE", "Số lượng nhận hoặc lý do chênh lệch không hợp lệ.");
                    Allocation a = getPhanBoTheoLo(c, op.idChungTu(), phieuThu.idPhanBo()); if (a == null) return KetQua.failure("LINE_CONFLICT", "Dòng phân bổ không thuộc phiếu.");
                    BigDecimal remaining = a.issued().subtract(a.received()); if (phieuThu.soLuong().compareTo(remaining) > 0) return KetQua.failure("OVER_RECEIVE", "Số lượng nhận vượt số đã xuất còn lại.");
                    if (phieuThu.soLuong().compareTo(remaining) < 0 && (phieuThu.lyDo() == null || phieuThu.lyDo().isBlank())) return KetQua.failure("REASON_REQUIRED", "Nhận thiếu phải có lý do.");
                    if (phieuThu.soLuong().signum() == 0) {
                        try (var up = c.prepareStatement("UPDATE dbo.TuTrucChuyenKhoLo SET lyDoChenhLech=? WHERE id=?")) { up.setString(1, phieuThu.lyDo()); up.setInt(2, a.id()); up.executeUpdate(); }
                        try (var suKien = c.prepareStatement("INSERT INTO dbo.TuTrucChuyenKhoNhan(maThaoTac,maPhanBo,soLuongNhan,lyDoChenhLech,createdBy) VALUES(?,?,0,?,?)")) {
                            suKien.setLong(1, maThaoTac2); suKien.setInt(2, a.id()); suKien.setString(3, phieuThu.lyDo()); suKien.setInt(4, op.nguCanh().idNhanVien()); suKien.executeUpdate();
                        }
                        continue;
                    }
                    LotData lo2 = getLoTon(c, a.sourceLotId()); if (lo2 == null || lo2.expiry().isBefore(LocalDate.now())) return KetQua.failure("EXPIRED_LOT", "Không thể nhập tủ lô đã hết hạn.");
                    int dichLo = receiveTonTuTruc(c, h.destination(), lo2, phieuThu.soLuong(), op.nguCanh().idNhanVien(), maPhieu(c, op.idChungTu()));
                    BigDecimal daNhan = a.received().add(phieuThu.soLuong());
                    try (var up = c.prepareStatement("UPDATE dbo.TuTrucChuyenKhoLo SET soLuongNhan=?,maTonKhoNhan=?,lyDoChenhLech=? WHERE id=? AND soLuongNhan=?")) {
                        up.setBigDecimal(1, daNhan); up.setInt(2, dichLo); up.setString(3, phieuThu.lyDo()); up.setInt(4, a.id()); up.setBigDecimal(5, a.received());
                        if (up.executeUpdate() != 1) return KetQua.failure("LINE_CONFLICT", "Phân bổ đã được nhận bởi người khác.");
                    }
                    try (var suKien = c.prepareStatement("INSERT INTO dbo.TuTrucChuyenKhoNhan(maThaoTac,maPhanBo,soLuongNhan,lyDoChenhLech,createdBy) VALUES(?,?,?,?,?)")) {
                        suKien.setLong(1, maThaoTac2); suKien.setInt(2, a.id()); suKien.setBigDecimal(3, phieuThu.soLuong()); suKien.setString(4, phieuThu.lyDo()); suKien.setInt(5, op.nguCanh().idNhanVien()); suKien.executeUpdate();
                    }
                }
                updateSoLuongDaNhan(c, op.idChungTu()); String trangThai2 = trangThaiDaNhan(c, op.idChungTu());
                try (var up = c.prepareStatement("UPDATE dbo.TuTrucChuyenKho SET trangThai=?,receivedAt=SYSUTCDATETIME(),receivedBy=?,version=version+1 WHERE maPhieuXuat=? AND version=?")) {
                    up.setString(1, trangThai2); up.setInt(2, op.nguCanh().idNhanVien()); up.setInt(3, op.idChungTu()); up.setLong(4, op.phienBanDuKien());
                    if (up.executeUpdate() != 1) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã thay đổi. Hãy tải lại.");
                }
                updateTrangThaiPhieu(c, op.idChungTu(), trangThai2);
                hanhDongKiemToan(op.nguCanh(), op.idChungTu(), KiemToanHanhDongMa.INV_TRANSFER_RECEIVED);
                return KetQua.success(readPhieuChuyenKho(c, op.nguCanh().idCoSo(), h.destination(), op.idChungTu()));
            } catch (SQLException ex) { throw new IllegalStateException("Không ghi nhận được nhận hàng tủ trực.", ex); }
        });
    }

    KetQua<ChuyenKho> huy(ThaoTac op) {
        if (op == null || !chuSoHuuThanhVien.duocCapQuyen(op.nguCanh(), HanhDongQuyen.YEU_CAU_NHAP_BU)) return KetQua.failure("FORBIDDEN", "Phiên hiện tại không có quyền hủy yêu cầu.");
        if (op.idChungTu() <= 0 || op.phienBanDuKien() < 0 || op.maThaoTac() == null) return KetQua.failure("INVALID", "Lệnh hủy không hợp lệ.");
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
                Connection c = phienMuonKetNoi.connection();
                Header h = lockThongTinChungPhieu(c, op, HanhDongQuyen.YEU_CAU_NHAP_BU, false);
                if (h == null) return KetQua.failure("FORBIDDEN", "Kho của phiếu ngoài phạm vi thao tác."); ChuyenKho phatLai = getKetQuaDaGhiNhan(c, op, "CANCEL", Objects.toString(op.lyDo(), "")); if (phatLai != null) return KetQua.success(phatLai);
                
                if (h.version() != op.phienBanDuKien()) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã thay đổi. Hãy tải lại.");
                if (!Set.of("REQUESTED", "PARTIALLY_APPROVED", "APPROVED").contains(h.status())) return KetQua.failure("STATE", "Phiếu đã xuất không thể hủy; phải lập giao dịch đảo.");
                try (var up = c.prepareStatement("UPDATE dbo.TuTrucChuyenKho SET trangThai='CANCELLED',version=version+1 WHERE maPhieuXuat=? AND version=?")) {
                    up.setInt(1, op.idChungTu()); up.setLong(2, op.phienBanDuKien());
                    if (up.executeUpdate() != 1) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã thay đổi. Hãy tải lại.");
                }
                updateTrangThaiPhieu(c, op.idChungTu(), "CANCELLED"); recordThaoTacChuyenKho(c, op.idChungTu(), op.maThaoTac(), "CANCEL", op.nguCanh().idNhanVien(), Objects.toString(op.lyDo(), ""));
                hanhDongKiemToan(op.nguCanh(), op.idChungTu(), KiemToanHanhDongMa.INV_TRANSFER_CANCELLED);
                return KetQua.success(readPhieuChuyenKho(c, op.nguCanh().idCoSo(), h.destination(), op.idChungTu()));
            } catch (SQLException ex) { throw new IllegalStateException("Không hủy được phiếu tủ trực.", ex); }
        });
    }

    KetQua<ChuyenKho> reverseGiaoDichChuyenKho(ThaoTac op) {
        if (op == null || !chuSoHuuThanhVien.duocCapQuyen(op.nguCanh(), HanhDongQuyen.DAO_GIAO_DICH)) return KetQua.failure("FORBIDDEN", "Phiên hiện tại không có quyền đảo giao dịch.");
        if (op.idChungTu() <= 0 || op.phienBanDuKien() < 0 || op.maThaoTac() == null || op.lyDo() == null || op.lyDo().isBlank() || op.lyDo().length() > 500)
            return KetQua.failure("INVALID", "Lệnh đảo cần mã phiếu, phiên bản và lý do.");
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
                Connection c = phienMuonKetNoi.connection();
                Header h = lockThongTinChungPhieu(c, op, HanhDongQuyen.DAO_GIAO_DICH, true);
                if (h == null) return KetQua.failure("FORBIDDEN", "Kho của phiếu ngoài phạm vi thao tác."); ChuyenKho phatLai = getKetQuaDaGhiNhan(c, op, "REVERSE", op.lyDo()); if (phatLai != null) return KetQua.success(phatLai);
                
                if (h.version() != op.phienBanDuKien()) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã thay đổi. Hãy tải lại.");
                if (!Set.of("RECEIVED").contains(h.status())) return KetQua.failure("STATE", "Chỉ đảo phiếu đã nhận đủ; phiếu đang chuyển phải được xử lý nhận trước.");
                String maDaoNguoc = "REV-" + maPhieu(c, op.idChungTu());
                List<ReverseAllocation> daGhiSo = new ArrayList<>();
                try (var lp = c.prepareStatement("SELECT a.id,a.maTonKhoXuat,a.maTonKhoNhan,a.soLuongNhan,d.maItem FROM dbo.TuTrucChuyenKhoLo a WITH (UPDLOCK,HOLDLOCK) JOIN dbo.TuTrucChuyenKhoDong d ON d.id=a.maDong WHERE d.maPhieuXuat=? AND a.soLuongNhan>0 ORDER BY a.id")) {
                    lp.setInt(1, op.idChungTu());
                    try (var lr = lp.executeQuery()) { while (lr.next()) daGhiSo.add(new ReverseAllocation(lr.getInt(2), lr.getInt(3), lr.getBigDecimal(4), lr.getInt(5))); }
                }
                for (ReverseAllocation phanBo : daGhiSo) {
                    int nguonLo = phanBo.sourceLot(), loDich = phanBo.destinationLot(), phanTu = phanBo.itemId(); BigDecimal qty = phanBo.quantity();
                    BigDecimal[] truocSau = decreaseSoLuongLo(c, loDich, qty, op.nguCanh().idNhanVien()); if (truocSau == null) return KetQua.failure("STOCK_CHANGED", "Tồn tủ đã thay đổi; không thể đảo an toàn.");
                    try (var giaoDich = c.prepareStatement("INSERT INTO dbo.InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,maChungTu,createdBy) VALUES(?,?,?,'TU_TRUC_DAO_NHAN',?,?,?,?,?)")) {
                        giaoDich.setInt(1, h.destination()); giaoDich.setInt(2, phanTu); giaoDich.setInt(3, loDich); giaoDich.setBigDecimal(4, qty.negate()); giaoDich.setBigDecimal(5, truocSau[0]); giaoDich.setBigDecimal(6, truocSau[1]); giaoDich.setString(7, maDaoNguoc); giaoDich.setInt(8, op.nguCanh().idNhanVien()); giaoDich.executeUpdate();
                    }
                    increaseSoLuongLo(c, h.source(), nguonLo, phanTu, qty, op.nguCanh().idNhanVien(), maDaoNguoc);
                }
                try (var up = c.prepareStatement("UPDATE dbo.TuTrucChuyenKho SET trangThai='REVERSED',lyDo=?,version=version+1 WHERE maPhieuXuat=? AND version=?")) {
                    up.setString(1, op.lyDo()); up.setInt(2, op.idChungTu()); up.setLong(3, op.phienBanDuKien());
                    if (up.executeUpdate() != 1) return KetQua.failure("VERSION_CONFLICT", "Phiếu đã thay đổi. Hãy tải lại.");
                }
                updateTrangThaiPhieu(c, op.idChungTu(), "REVERSED"); recordThaoTacChuyenKho(c, op.idChungTu(), op.maThaoTac(), "REVERSE", op.nguCanh().idNhanVien(), op.lyDo());
                hanhDongKiemToan(op.nguCanh(), op.idChungTu(), KiemToanHanhDongMa.INV_TRANSFER_REVERSED);
                return KetQua.success(readPhieuChuyenKho(c, op.nguCanh().idCoSo(), h.destination(), op.idChungTu()));
            } catch (SQLException ex) { throw new IllegalStateException("Không đảo được phiếu tủ trực.", ex); }
        });
    }

    private record RequestedLine(int id, int itemId, BigDecimal approved, BigDecimal issued) {}
    private record StockBatch(int id, BigDecimal quantity, BigDecimal price) {}
    private record Allocation(int id, int lineId, int sourceLotId, BigDecimal issued, BigDecimal received) {}
    private record LotData(int itemId, String batch, LocalDate expiry, BigDecimal price) {}
    private record ReverseAllocation(int sourceLot, int destinationLot, BigDecimal quantity, int itemId) {}
    private record Header(String status, long version, int createdBy, int source, int destination) {}

    private static BigDecimal getSoLuongDaGhiSoTheoDong(Connection c, int lineId) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("SELECT ISNULL(SUM(soLuongXuat),0) FROM dbo.TuTrucChuyenKhoLo WHERE maDong=?")) {
            lenhTruyVan.setInt(1, lineId); try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { ketQuaTruyVan.next(); return ketQuaTruyVan.getBigDecimal(1); }
        }
    }

    private static String trangThaiDaXuat(Connection c, int id) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("SELECT CASE WHEN SUM(CASE WHEN soLuongXuat<soLuongDuyet THEN 1 ELSE 0 END)=0 THEN 'ISSUED' ELSE 'PARTIALLY_ISSUED' END FROM dbo.TuTrucChuyenKhoDong WHERE maPhieuXuat=? AND soLuongDuyet>0")) {
            lenhTruyVan.setInt(1, id); try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { ketQuaTruyVan.next(); return ketQuaTruyVan.getString(1); }
        }
    }

    private static Allocation getPhanBoTheoLo(Connection c, int doc, int id) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("SELECT a.id,a.maDong,a.maTonKhoXuat,a.soLuongXuat,a.soLuongNhan FROM dbo.TuTrucChuyenKhoLo a WITH (UPDLOCK,HOLDLOCK) JOIN dbo.TuTrucChuyenKhoDong d ON d.id=a.maDong WHERE a.id=? AND d.maPhieuXuat=?")) {
            lenhTruyVan.setInt(1, id); lenhTruyVan.setInt(2, doc);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { return ketQuaTruyVan.next() ? new Allocation(ketQuaTruyVan.getInt(1), ketQuaTruyVan.getInt(2), ketQuaTruyVan.getInt(3), ketQuaTruyVan.getBigDecimal(4), ketQuaTruyVan.getBigDecimal(5)) : null; }
        }
    }

    private static LotData getLoTon(Connection c, int id) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("SELECT maItem,soLo,hanSuDung,giaNhap FROM dbo.TonKho WHERE id=? AND isDeleted=0")) {
            lenhTruyVan.setInt(1, id);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { return ketQuaTruyVan.next() ? new LotData(ketQuaTruyVan.getInt(1), ketQuaTruyVan.getString(2), ketQuaTruyVan.getDate(3).toLocalDate(), ketQuaTruyVan.getBigDecimal(4)) : null; }
        }
    }

    private static int receiveTonTuTruc(Connection c, int cabinet, LotData lot, BigDecimal quantity, int actor, String code) throws SQLException {
        int id = 0; BigDecimal truoc = BigDecimal.ZERO;
        try (var lenhTruyVan = c.prepareStatement("SELECT TOP 1 id,soLuongTon FROM dbo.TonKho WITH (UPDLOCK,HOLDLOCK) WHERE maKho=? AND maItem=? AND soLo=? AND hanSuDung=? AND giaNhap=? AND isDeleted=0 ORDER BY id")) {
            lenhTruyVan.setInt(1, cabinet); lenhTruyVan.setInt(2, lot.itemId()); lenhTruyVan.setString(3, lot.batch()); lenhTruyVan.setDate(4, java.sql.Date.valueOf(lot.expiry())); lenhTruyVan.setBigDecimal(5, lot.price());
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { if (ketQuaTruyVan.next()) { id = ketQuaTruyVan.getInt(1); truoc = ketQuaTruyVan.getBigDecimal(2); } }
        }
        BigDecimal sau = truoc.add(quantity);
        if (id > 0) {
            try (var up = c.prepareStatement("UPDATE dbo.TonKho SET soLuongTon=?,version=version+1,updatedAt=SYSUTCDATETIME(),updatedBy=? WHERE id=?")) {
                up.setBigDecimal(1, sau); up.setInt(2, actor); up.setInt(3, id); up.executeUpdate();
            }
        } else {
            try (var baoHiem = c.prepareStatement("INSERT INTO dbo.TonKho(maKho,maItem,soLo,hanSuDung,soLuongTon,giaNhap,giaBan,createdBy) OUTPUT INSERTED.id VALUES(?,?,?,?,?,?,0,?)")) {
                baoHiem.setInt(1, cabinet); baoHiem.setInt(2, lot.itemId()); baoHiem.setString(3, lot.batch()); baoHiem.setDate(4, java.sql.Date.valueOf(lot.expiry())); baoHiem.setBigDecimal(5, quantity); baoHiem.setBigDecimal(6, lot.price()); baoHiem.setInt(7, actor);
                try (var ketQuaTruyVan = baoHiem.executeQuery()) { ketQuaTruyVan.next(); id = ketQuaTruyVan.getInt(1); }
            }
        }
        try (var giaoDich = c.prepareStatement("INSERT INTO dbo.InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,maChungTu,createdBy) VALUES(?,?,?,'TU_TRUC_NHAN',?,?,?,?,?)")) {
            giaoDich.setInt(1, cabinet); giaoDich.setInt(2, lot.itemId()); giaoDich.setInt(3, id); giaoDich.setBigDecimal(4, quantity); giaoDich.setBigDecimal(5, truoc); giaoDich.setBigDecimal(6, sau); giaoDich.setString(7, code); giaoDich.setInt(8, actor); giaoDich.executeUpdate();
        }
        return id;
    }

    private static void updateSoLuongDaNhan(Connection c, int doc) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("UPDATE d SET soLuongNhan=x.received,version=d.version+1 FROM dbo.TuTrucChuyenKhoDong d CROSS APPLY(SELECT ISNULL(SUM(a.soLuongNhan),0) received FROM dbo.TuTrucChuyenKhoLo a WHERE a.maDong=d.id) x WHERE d.maPhieuXuat=?")) {
            lenhTruyVan.setInt(1, doc); lenhTruyVan.executeUpdate();
        }
    }

    private static String trangThaiDaNhan(Connection c, int doc) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("SELECT CASE WHEN SUM(CASE WHEN soLuongNhan<soLuongXuat THEN 1 ELSE 0 END)=0 THEN 'RECEIVED' ELSE 'PARTIALLY_RECEIVED' END FROM dbo.TuTrucChuyenKhoDong WHERE maPhieuXuat=? AND soLuongXuat>0")) {
            lenhTruyVan.setInt(1, doc); try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { ketQuaTruyVan.next(); return ketQuaTruyVan.getString(1); }
        }
    }

    private static BigDecimal[] decreaseSoLuongLo(Connection c, int lot, BigDecimal qty, int actor) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("UPDATE dbo.TonKho SET soLuongTon=soLuongTon-?,version=version+1,updatedBy=?,updatedAt=SYSUTCDATETIME() OUTPUT deleted.soLuongTon,inserted.soLuongTon WHERE id=? AND soLuongTon>=? AND isDeleted=0")) {
            lenhTruyVan.setBigDecimal(1, qty); lenhTruyVan.setInt(2, actor); lenhTruyVan.setInt(3, lot); lenhTruyVan.setBigDecimal(4, qty);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { return ketQuaTruyVan.next() ? new BigDecimal[]{ketQuaTruyVan.getBigDecimal(1), ketQuaTruyVan.getBigDecimal(2)} : null; }
        }
    }

    private static void increaseSoLuongLo(Connection c, int warehouse, int lotId, int item, BigDecimal qty, int actor, String code) throws SQLException {
        BigDecimal truoc;
        try (var lenhTruyVan = c.prepareStatement("SELECT soLuongTon FROM dbo.TonKho WITH (UPDLOCK,HOLDLOCK) WHERE id=? AND maKho=? AND maItem=? AND isDeleted=0")) {
            lenhTruyVan.setInt(1, lotId); lenhTruyVan.setInt(2, warehouse); lenhTruyVan.setInt(3, item);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { if (!ketQuaTruyVan.next()) throw new SQLException("Source lot no longer available"); truoc = ketQuaTruyVan.getBigDecimal(1); }
        }
        BigDecimal sau = truoc.add(qty);
        try (var up = c.prepareStatement("UPDATE dbo.TonKho SET soLuongTon=?,version=version+1,updatedBy=?,updatedAt=SYSUTCDATETIME() WHERE id=?")) {
            up.setBigDecimal(1, sau); up.setInt(2, actor); up.setInt(3, lotId); up.executeUpdate();
        }
        try (var giaoDich = c.prepareStatement("INSERT INTO dbo.InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,maChungTu,createdBy) VALUES(?,?,?,'TU_TRUC_DAO_XUAT',?,?,?,?,?)")) {
            giaoDich.setInt(1, warehouse); giaoDich.setInt(2, item); giaoDich.setInt(3, lotId); giaoDich.setBigDecimal(4, qty); giaoDich.setBigDecimal(5, truoc); giaoDich.setBigDecimal(6, sau); giaoDich.setString(7, code); giaoDich.setInt(8, actor); giaoDich.executeUpdate();
        }
    }

    private Header lockThongTinChungPhieu(Connection c, ThaoTac op, HanhDongQuyen action, boolean source) throws SQLException {
        boolean quanTri = true;
        String sql = "SELECT t.trangThai,t.version,t.createdBy,p.maKhoXuat,p.maKhoNhan FROM dbo.TuTrucChuyenKho t WITH (UPDLOCK,HOLDLOCK) JOIN dbo.PhieuXuatKho p ON p.id=t.maPhieuXuat JOIN dbo.Kho s ON s.id=p.maKhoXuat JOIN dbo.Kho d ON d.id=p.maKhoNhan WHERE t.maPhieuXuat=? AND t.maCoSo=?" + (quanTri ? "" : " AND t.maKhoa=?") + " AND p.isDeleted=0 AND s.maCoSo=t.maCoSo AND d.maCoSo=t.maCoSo";
        try (var lenhTruyVan = c.prepareStatement(sql)) {
            lenhTruyVan.setInt(1, op.idChungTu()); lenhTruyVan.setInt(2, op.nguCanh().idCoSo()); if (!quanTri) lenhTruyVan.setInt(3, op.nguCanh().idKhoa());
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) return null;
                Header h = new Header(ketQuaTruyVan.getString(1),ketQuaTruyVan.getLong(2),ketQuaTruyVan.getInt(3),ketQuaTruyVan.getInt(4),ketQuaTruyVan.getInt(5));
                return chuSoHuuThanhVien.khoTrongPhamVi(op.nguCanh(), source ? h.source() : h.destination(), action) ? h : null;
            }
        }
    }

    private static String trangThaiDaDuyet(Connection c, int id) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("SELECT CASE WHEN COUNT(*)=SUM(CASE WHEN soLuongDuyet=soLuongYeuCau THEN 1 ELSE 0 END) THEN 'APPROVED' ELSE 'PARTIALLY_APPROVED' END FROM dbo.TuTrucChuyenKhoDong WHERE maPhieuXuat=?")) {
            lenhTruyVan.setInt(1, id); try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { ketQuaTruyVan.next(); return ketQuaTruyVan.getString(1); }
        }
    }

    private static void updateTrangThaiPhieu(Connection c, int id, String status) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("UPDATE dbo.PhieuXuatKho SET trangThaiNoiBo=?,version=version+1,updatedAt=SYSUTCDATETIME() WHERE id=? AND isDeleted=0")) {
            lenhTruyVan.setString(1, status); lenhTruyVan.setInt(2, id); lenhTruyVan.executeUpdate();
        }
    }

    private static int findTuTrucPhuTrach(Connection c, int id) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("SELECT maKhoNhan FROM dbo.PhieuXuatKho WHERE id=?")) {
            lenhTruyVan.setInt(1, id); try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { if (!ketQuaTruyVan.next()) throw new SQLException("Missing transfer"); return ketQuaTruyVan.getInt(1); }
        }
    }

    private static ChuyenKho readPhieuChuyenKho(Connection c, int facility, int cabinet, int id) throws SQLException {
        String ma, trangThai2; long phienBan;
        try (var lenhTruyVan = c.prepareStatement("SELECT p.soPhieuXuat,t.trangThai,t.version FROM dbo.TuTrucChuyenKho t JOIN dbo.PhieuXuatKho p ON p.id=t.maPhieuXuat WHERE t.maPhieuXuat=? AND t.maCoSo=? AND p.maKhoNhan=?")) {
            lenhTruyVan.setInt(1, id); lenhTruyVan.setInt(2, facility); lenhTruyVan.setInt(3, cabinet);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) throw new IllegalStateException("Phiếu không thuộc tủ/cơ sở đang chọn.");
                ma = ketQuaTruyVan.getString(1); trangThai2 = ketQuaTruyVan.getString(2); phienBan = ketQuaTruyVan.getLong(3);
            }
        }
        List<DongChuyenKho> cacDongChiTiet = new ArrayList<>();
        try (var lp = c.prepareStatement("SELECT d.id,i.id,i.maItem,i.tenItem,i.donViCoBan,d.soLuongYeuCau,d.soLuongDuyet,d.soLuongXuat,d.soLuongNhan FROM dbo.TuTrucChuyenKhoDong d JOIN dbo.Item i ON i.id=d.maItem WHERE d.maPhieuXuat=? ORDER BY d.id")) {
            lp.setInt(1, id);
            try (var lr = lp.executeQuery()) { while (lr.next()) cacDongChiTiet.add(new DongChuyenKho(lr.getInt(1), lr.getInt(2), lr.getString(3), lr.getString(4), lr.getString(5), lr.getBigDecimal(6), lr.getBigDecimal(7), lr.getBigDecimal(8), lr.getBigDecimal(9))); }
        }
        List<LoChuyenKho> cacLo = new ArrayList<>();
        try (var lp = c.prepareStatement("SELECT a.id,a.maDong,t.id,t.soLo,t.hanSuDung,a.soLuongXuat,a.soLuongNhan FROM dbo.TuTrucChuyenKhoLo a JOIN dbo.TonKho t ON t.id=a.maTonKhoXuat JOIN dbo.TuTrucChuyenKhoDong d ON d.id=a.maDong WHERE d.maPhieuXuat=? ORDER BY a.id")) {
            lp.setInt(1, id);
            try (var lr = lp.executeQuery()) { while (lr.next()) cacLo.add(new LoChuyenKho(lr.getInt(1), lr.getInt(2), lr.getInt(3), lr.getString(4), lr.getDate(5).toLocalDate(), lr.getBigDecimal(6), lr.getBigDecimal(7))); }
        }
        return new ChuyenKho(id, ma, trangThai2, phienBan, cacDongChiTiet, cacLo);
    }

    // Lay lai phieu da xu ly neu ma thao tac va noi dung trung khop
    private ChuyenKho getKetQuaDaGhiNhan(Connection c, ThaoTac op, String action, String payload) throws SQLException {
        int id;
        try (var lenhTruyVan = c.prepareStatement("SELECT maPhieuXuat,payloadHash FROM dbo.TuTrucChuyenKhoThaoTac WHERE operationKey=? AND maPhieuXuat=? AND hanhDong=?")) {
            lenhTruyVan.setObject(1, op.maThaoTac()); lenhTruyVan.setInt(2, op.idChungTu()); lenhTruyVan.setString(3, action);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                if (!ketQuaTruyVan.next()) return null; id = ketQuaTruyVan.getInt(1);
                if (!Objects.equals(ketQuaTruyVan.getString(2), fingerprint(payload))) throw new SQLException("Idempotency key reused with a different payload");
            }
        }
        return readPhieuChuyenKho(c, op.nguCanh().idCoSo(), findTuTrucPhuTrach(c, id), id);
    }

    void hanhDongKiemToan(PhanQuyenNguCanh context, int id, KiemToanHanhDongMa action) {
        kiemToanThanhVien.recordTrongGiaoDichHienTai(new HeThongKiemToanNhapLieu(context.idNhanVien(), context.idVaiTro(), context.maVaiTro(),
                context.idCoSo(), context.idKhoa(), action, KiemToanTaiNguyenLoai.INVENTORY_ISSUE, id,
                KiemToanKetQua.SUCCESS, null, Instant.now(), null, context.idPhien()));
    }

    private static String maPhieu(Connection c, int id) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("SELECT soPhieuXuat FROM PhieuXuatKho WHERE id=?")) {
            lenhTruyVan.setInt(1, id); try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { return ketQuaTruyVan.next() ? ketQuaTruyVan.getString(1) : ""; }
        }
    }

    private static long recordThaoTacChuyenKho(Connection c, int id, UUID key, String action, int actor, String payload) throws SQLException {
        try (var lenhTruyVan = c.prepareStatement("INSERT INTO TuTrucChuyenKhoThaoTac(maPhieuXuat,operationKey,hanhDong,createdBy,payloadHash) OUTPUT INSERTED.id VALUES(?,?,?,?,?)")) {
            lenhTruyVan.setInt(1, id); lenhTruyVan.setObject(2, key); lenhTruyVan.setString(3, action); lenhTruyVan.setInt(4, actor); lenhTruyVan.setString(5, fingerprint(payload));
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { if (!ketQuaTruyVan.next()) throw new SQLException("Missing transfer operation ID"); return ketQuaTruyVan.getLong(1); }
        }
    }

    private static String requestPayload(YeuCau request) {
        return request.idTuTruc() + "|" + request.idKhoNguon() + "|" + request.nguCanh().idCoSo() + "|" + request.idKhoa() + "|"
                + Objects.toString(request.ghiChu(), "").trim() + "|" + request.cacDong().stream().sorted(Comparator.comparingInt(DongYeuCau::idMatHang))
                .map(l -> l.idMatHang() + "=" + l.soLuong().stripTrailingZeros().toPlainString() + "[" + l.yeuCau().stream().sorted(Comparator.comparingLong(ClaimNhuCau::idNhuCau))
                        .map(cl -> cl.idNhuCau() + ":" + cl.soLuong().stripTrailingZeros().toPlainString()).collect(java.util.stream.Collectors.joining(",")) + "]")
                .collect(java.util.stream.Collectors.joining(";"));
    }

    private static boolean hasCungCacDongYeuCau(Connection c, int documentId, List<DongYeuCau> requested) throws SQLException {
        Map<Integer, BigDecimal> existing = new TreeMap<>();
        try (var lenhTruyVan = c.prepareStatement("SELECT maItem,soLuongYeuCau FROM dbo.TuTrucChuyenKhoDong WHERE maPhieuXuat=? ORDER BY maItem")) {
            lenhTruyVan.setInt(1, documentId); try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { while (ketQuaTruyVan.next()) existing.put(ketQuaTruyVan.getInt(1), ketQuaTruyVan.getBigDecimal(2)); }
        }
        Map<Integer, BigDecimal> expected = new TreeMap<>();
        for (var dongChiTiet : requested) expected.put(dongChiTiet.idMatHang(), dongChiTiet.soLuong());
        if (!existing.keySet().equals(expected.keySet())) return false;
        return existing.entrySet().stream().allMatch(e -> e.getValue().compareTo(expected.get(e.getKey())) == 0);
    }

    private static String fingerprint(String payload) {
        try {
            return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                    .digest(Objects.toString(payload, "").getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}

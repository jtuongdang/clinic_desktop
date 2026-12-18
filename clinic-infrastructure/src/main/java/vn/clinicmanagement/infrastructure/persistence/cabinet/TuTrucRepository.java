package vn.clinicmanagement.infrastructure.persistence.cabinet;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.write.KiemToanWriteConnection;

import vn.clinicmanagement.application.cabinet.TuTrucConnection;
import vn.clinicmanagement.application.inventory.ports.TieuHaoDichVuConnection;
import vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection.Bang;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import vn.clinicmanagement.infrastructure.persistence.*;
import vn.clinicmanagement.infrastructure.persistence.inventory.NhaThuocDanhSachRepository;
import vn.clinicmanagement.infrastructure.persistence.inventory.TieuHaoDichVuRepository;
import java.math.BigDecimal;
import java.sql.*;
import java.time.*;
import java.util.*;

public final class TuTrucRepository implements TuTrucConnection {
    // Existing installations store cabinet subtypes such as TU_TRUC_CAP_CUU.
    private static final String TU_TRUC_THANH_VIEN = "k.loaiKho LIKE 'TU[_]TRUC%'";
    private static final String HOAT_DONG_KHO = "k.maCoSo=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG'";
    private static final String PHAM_VI_KHOA_TON_KHO = " AND (NOT (" + TU_TRUC_THANH_VIEN + ") OR EXISTS ("
            + "SELECT 1 FROM dbo.TuTrucKhoKhoa m WHERE m.maKho=k.id AND m.maCoSo=k.maCoSo AND m.maKhoa=?))";
    private static final String TRA_VE_KHO =
            "k.trangThai='HOAT_DONG' AND k.isDeleted=0 AND k.loaiKho IN ('VAT_TU','KHO_TONG','TONG_HOP')";
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final JdbcGiaoDichQuanLy quanLyGiaoDichThanhVien;
    private final KiemToanWriteConnection kiemToanThanhVien;
    private final PhanQuyenDichVu phanQuyenThanhVien;
    private final TieuHaoDichVuRepository tieuHaoThanhVien;
    private final TuTrucChuyenKhoRepository cacLanChuyen;

    public TuTrucRepository(JdbcConnectionProvider connections, JdbcGiaoDichQuanLy transactions,
                           KiemToanWriteConnection audit) {
        this(connections, transactions, audit, null);
    }

    public TuTrucRepository(JdbcConnectionProvider connections, JdbcGiaoDichQuanLy transactions,
                           KiemToanWriteConnection audit, PhanQuyenDichVu authorization) {
        this.nguonKetNoiThanhVien = Objects.requireNonNull(connections);
        this.quanLyGiaoDichThanhVien = Objects.requireNonNull(transactions);
        this.kiemToanThanhVien = Objects.requireNonNull(audit);
        this.phanQuyenThanhVien = authorization;
        this.tieuHaoThanhVien = authorization==null?null:new TieuHaoDichVuRepository(connections,transactions,authorization,audit);
        this.cacLanChuyen = new TuTrucChuyenKhoRepository(this.nguonKetNoiThanhVien, this.quanLyGiaoDichThanhVien, this.kiemToanThanhVien, this);
    }

    /** Lấy danh sách tiêu hao dịch vụ đang chờ xử lý lại trong phạm vi phiên. */
    @Override public List<TieuHaoDichVuConnection.ChoXuLy> layDanhSachTieuHaoChoXuLy(PhanQuyenNguCanh context){return tieuHaoThanhVien==null?List.of():tieuHaoThanhVien.layDanhSachTieuHaoDangChoXuLy(context);}

    /** Thử ghi sổ lại một bản ghi tiêu hao đang chờ sau khi bổ sung tồn kho. */
    @Override public KetQua<TieuHaoDichVuConnection.BienNhan> xuLyLaiTieuHaoDangCho(PhanQuyenNguCanh context,long id){return tieuHaoThanhVien==null?KetQua.failure("NOT_SUPPORTED","Chưa hỗ trợ xử lý tiêu hao chờ."):tieuHaoThanhVien.xuLyLaiTieuHaoDangCho(context,id);}

    /** Lấy báo cáo tiêu hao vật tư theo khoa phòng trong khoảng thời gian. */
    @Override public List<TieuHaoDichVuConnection.BaoCaoDong> layBaoCaoTieuHaoVatTu(PhanQuyenNguCanh context,LocalDateTime from,LocalDateTime until){return tieuHaoThanhVien==null?List.of():tieuHaoThanhVien.layBaoCaoTieuHaoDichVu(context,from,until);}

    /** Lấy tất cả tủ trực đang hoạt động theo cơ sở. */
    @Override public List<Kho> layDanhSachTuTruc(int facilityId) { return warehouses(facilityId, true); }

    /** Lấy tất cả kho nguồn cung cấp vật tư theo cơ sở. */
    @Override public List<Kho> layDanhSachKhoCapVatTu(int facilityId) { return warehouses(facilityId, false); }

    /** Lấy danh sách tủ trực thuộc khoa và cơ sở của phiên đăng nhập hiện tại. */
    @Override public List<Kho> layDanhSachTuTruc(PhanQuyenNguCanh context){
        if(!isAuthorized(context,HanhDongQuyen.XEM))return List.of();
        String sql="SELECT k.id,k.tenKho FROM dbo.Kho k JOIN dbo.TuTrucKhoKhoa m ON m.maKho=k.id AND m.maCoSo=k.maCoSo WHERE k.maCoSo=? AND m.maKhoa=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG' AND "+TU_TRUC_THANH_VIEN+" ORDER BY k.tenKho,k.id";
        return scopedWarehouses(sql,context.idCoSo(),context.idKhoa());
    }

    /** Quyền duyệt chứng từ không mở rộng phạm vi khoa của tài khoản. */
    @Override public List<KhoaTuTruc> layDanhSachKhoaCoTuTruc(PhanQuyenNguCanh context){
        if(!canBrowseAllDepartments(context))return List.of();
        String sql="SELECT DISTINCT d.id,d.tenKhoa,CAST(1 AS BIT) FROM dbo.Khoa d JOIN dbo.TuTrucKhoKhoa m ON m.maKhoa=d.id AND m.maCoSo=d.maCoSo JOIN dbo.Kho k ON k.id=m.maKho AND k.maCoSo=m.maCoSo WHERE d.maCoSo=? AND d.isDeleted=0 AND d.hoatDong=1 AND k.isDeleted=0 AND k.trangThai='HOAT_DONG' AND "+TU_TRUC_THANH_VIEN+" ORDER BY d.tenKhoa,d.id";
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
            lenhTruyVan.setInt(1,context.idCoSo());
            List<KhoaTuTruc> cacDong=new ArrayList<>();
            try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next())cacDong.add(new KhoaTuTruc(ketQuaTruyVan.getInt(1),ketQuaTruyVan.getString(2),ketQuaTruyVan.getBoolean(3)));}
            return List.copyOf(cacDong);
        }catch(SQLException ex){throw new IllegalStateException("Không tải được danh sách khoa có tủ trực.",ex);}
    }

    /** Lấy danh sách tủ trực theo khoa được chọn khi tài khoản có quyền xem nhiều khoa. */
    @Override public List<Kho> layDanhSachTuTruc(PhanQuyenNguCanh context,int departmentId){
        if(departmentId<=0||context==null||departmentId==context.idKhoa())return layDanhSachTuTruc(context);
        if(!canBrowseAllDepartments(context))return List.of();
        String sql="SELECT k.id,k.tenKho FROM dbo.Kho k JOIN dbo.TuTrucKhoKhoa m ON m.maKho=k.id AND m.maCoSo=k.maCoSo WHERE k.maCoSo=? AND m.maKhoa=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG' AND "+TU_TRUC_THANH_VIEN+" ORDER BY k.tenKho,k.id";
        return scopedWarehouses(sql,context.idCoSo(),departmentId);
    }

    /** Lấy danh sách kho nguồn cung cấp vật tư trong phạm vi phiên đăng nhập. */
    @Override public List<Kho> layDanhSachKhoCapVatTu(PhanQuyenNguCanh context){return isAuthorized(context,HanhDongQuyen.XEM)?layDanhSachKhoCapVatTu(context.idCoSo()):List.of();}

    @Override
    public List<Kho> layDanhSachKhoNhanVatTuTraVe(PhanQuyenNguCanh context) {
        if (!isAuthorized(context, HanhDongQuyen.XUAT_KHO)) return List.of();
        String sql = "SELECT k.id,k.tenKho FROM dbo.Kho k WHERE k.maCoSo=? AND "
                + TRA_VE_KHO + " ORDER BY k.tenKho,k.id";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var cauLenh = phienMuonKetNoi.connection().prepareStatement(sql)) {
            cauLenh.setInt(1, context.idCoSo());
            List<Kho> cacKho = new ArrayList<>();
            try (var ketQua2 = cauLenh.executeQuery()) {
                while (ketQua2.next()) cacKho.add(new Kho(ketQua2.getInt(1), ketQua2.getString(2)));
            }
            return List.copyOf(cacKho);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được kho nhận vật tư của cơ sở.", ex);
        }
    }

    @Override
    public KetQua<String> dieuChinhTonKhoTuTruc(DieuChinhTon command) {
        if (command == null || !isAuthorized(command.nguCanh(), HanhDongQuyen.XUAT_KHO)) {
            return KetQua.failure("FORBIDDEN", "Phiên hiện tại không có quyền xuất vật tư tủ trực.");
        }
        var soLuong2 = command.soLuong();
        String lyDo = Objects.toString(command.lyDo(), "").strip();
        if (command.loai() == null || command.idTuTruc() <= 0 || command.idLo() <= 0
                || soLuong2 == null || soLuong2.signum() <= 0 || soLuong2.stripTrailingZeros().scale() > 4
                || lyDo.length() > 500) {
            return KetQua.failure("INVALID", "Chọn đúng lô, nhập số lượng dương tối đa 4 chữ số thập phân và lý do tối đa 500 ký tự.");
        }
        boolean returning = command.loai() == LoaiDieuChinh.TRA_KHO_TONG;
        Integer dich = command.idKhoDichDen();
        if (returning ? dich == null || dich <= 0 || dich == command.idTuTruc()
                : dich != null) {
            return KetQua.failure("INVALID_DESTINATION", "Chọn kho nhận hợp lệ cho phiếu trả vật tư.");
        }
        var nguCanh = command.nguCanh();
        return quanLyGiaoDichThanhVien.inTransaction(() -> {
            if (!cabinetMapped(nguCanh, command.idTuTruc())) {
                return KetQua.failure("FORBIDDEN", "Tủ trực không thuộc phạm vi làm việc hiện tại.");
            }
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire()) {
                Connection ketNoi = phienMuonKetNoi.connection();
                if (returning && !canReceiveReturn(ketNoi, nguCanh.idCoSo(), dich)) {
                    return KetQua.failure("INVALID_DESTINATION", "Kho nhận phải đang hoạt động và thuộc cơ sở hiện tại.");
                }
                var daGhiSo = TuTrucDieuChinhRepository.post(ketNoi, command, lyDo);
                if (daGhiSo == null) {
                    return KetQua.failure("INSUFFICIENT_STOCK",
                            "Lô không còn khả dụng hoặc không đủ tồn. Vui lòng tải lại và kiểm tra số lượng.");
                }
                cacLanChuyen.auditAction(nguCanh, daGhiSo.id(), KiemToanHanhDongMa.INV_ISSUE_CREATED);
                return KetQua.success(daGhiSo.code());
            } catch (SQLException ex) {
                throw new IllegalStateException("Không thể ghi phiếu điều chỉnh tủ trực.", ex);
            }
        });
    }

    private static boolean canReceiveReturn(Connection connection, int facilityId, int warehouseId) throws SQLException {
        String sql = "SELECT 1 FROM dbo.Kho k WITH (HOLDLOCK) WHERE k.id=? AND k.maCoSo=? AND " + TRA_VE_KHO;
        try (var cauLenh = connection.prepareStatement(sql)) {
            cauLenh.setInt(1, warehouseId);
            cauLenh.setInt(2, facilityId);
            try (var ketQua2 = cauLenh.executeQuery()) {
                return ketQua2.next();
            }
        }
    }

    /** Lấy danh sách phiếu tủ trực trong phạm vi khoa phòng của phiên đăng nhập. */
    @Override public List<Phieu> layDanhSachPhieuTuTruc(PhanQuyenNguCanh context,int cabinetId,LocalDateTime from,LocalDateTime until){
        if(!isAuthorized(context,HanhDongQuyen.XEM)||!cabinetMapped(context,cabinetId))return List.of();
        return getTicketsScoped(context.idCoSo(),isAdmin(context)?null:context.idKhoa(),cabinetId,from,until);
    }

    /** Lấy danh sách phiếu tủ trực theo khoa được chọn cho tài khoản có quyền xem nhiều khoa. */
    @Override public List<Phieu> layDanhSachPhieuTuTruc(PhanQuyenNguCanh context,int departmentId,int cabinetId,LocalDateTime from,LocalDateTime until){
        if(departmentId<=0||context==null||departmentId==context.idKhoa())return layDanhSachPhieuTuTruc(context,cabinetId,from,until);
        return canBrowseAllDepartments(context)&&cabinetMapped(context.idCoSo(),departmentId,cabinetId)
                ?getTicketsScoped(context.idCoSo(),departmentId,cabinetId,from,until):List.of();
    }

    @Override
    public List<HaoPhiXetNghiem> layTieuHaoXetNghiemDaGhiSoGanDay(
            PhanQuyenNguCanh context, int departmentId, int cabinetId) {
        if (context == null || cabinetId <= 0) return List.of();
        int theoPhamViKhoa = departmentId > 0 ? departmentId : context.idKhoa();
        boolean canKhungHienThi = theoPhamViKhoa == context.idKhoa()
                ? isAuthorized(context, HanhDongQuyen.XEM) : canBrowseAllDepartments(context);
        if (!canKhungHienThi) return List.of();

        String sql = """
                SELECT h.id,
                       COALESCE(NULLIF(cd.maPhieuChiDinh, ''), CONCAT('CD-', cd.id)) orderCode,
                       dv.tenDichVu
                FROM dbo.TuTrucTieuHao h
                JOIN dbo.ChiDinhDichVu cd ON cd.id = h.maChiDinhDichVu
                JOIN dbo.DanhMucDichVu dv ON dv.id = h.maDichVu AND dv.loaiDichVu = 'XET_NGHIEM'
                JOIN dbo.Kho k ON k.id = ? AND k.maCoSo = h.maCoSo
                    AND k.loaiKho = 'TU_TRUC_CLS' AND k.isDeleted = 0 AND k.trangThai = 'HOAT_DONG'
                JOIN dbo.TuTrucKhoKhoa m ON m.maKho = k.id AND m.maCoSo = k.maCoSo AND m.maKhoa = h.maKhoa
                WHERE h.maCoSo = ? AND h.maKhoa = ? AND h.trangThai = 'POSTED'
                  AND h.executedAt >= DATEADD(DAY, -1, SYSUTCDATETIME())
                  AND EXISTS (SELECT 1 FROM dbo.TuTrucTieuHaoDong d
                              WHERE d.maTieuHao = h.id AND d.maKho = k.id AND d.soLuongThucTe > 0)
                ORDER BY h.executedAt DESC, h.id DESC
                """;
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var cauLenh = phienMuonKetNoi.connection().prepareStatement(sql)) {
            cauLenh.setInt(1, cabinetId);
            cauLenh.setInt(2, context.idCoSo());
            cauLenh.setInt(3, theoPhamViKhoa);
            cauLenh.setQueryTimeout(5);
            List<HaoPhiXetNghiem> cacThongBao = new ArrayList<>();
            try (var cacDong = cauLenh.executeQuery()) {
                while (cacDong.next()) {
                    cacThongBao.add(new HaoPhiXetNghiem(cacDong.getLong("id"), cacDong.getString("orderCode"),
                            cacDong.getString("tenDichVu")));
                }
            }
            return List.copyOf(cacThongBao);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được thông báo tiêu hao xét nghiệm.", ex);
        }
    }

    /** Lấy danh sách lô tồn kho của một kho hoặc tủ trực thuộc phạm vi phiên đăng nhập. */
    @Override public List<Lo> layDanhSachLoTonKho(PhanQuyenNguCanh context,int warehouseId){return isAuthorized(context,HanhDongQuyen.XEM)&&warehouseScoped(context,warehouseId)?layDanhSachLoTonKho(context.idCoSo(),warehouseId):List.of();}

    @Override
    public List<Kho> layDanhSachKhoTraCuuTon(PhanQuyenNguCanh context) {
        if (!isAuthorized(context, HanhDongQuyen.XEM)) return List.of();
        boolean quanTri = isAdmin(context);
        String sql = "SELECT k.id,k.tenKho,k.loaiKho FROM dbo.Kho k WHERE " + HOAT_DONG_KHO
                + (quanTri ? "" : PHAM_VI_KHOA_TON_KHO) + " ORDER BY k.tenKho,k.id";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, context.idCoSo());
            if (!quanTri) lenhTruyVan.setInt(2, context.idKhoa());
            List<Kho> cacKho = new ArrayList<>();
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                while (ketQuaTruyVan.next()) cacKho.add(new Kho(ketQuaTruyVan.getInt(1), ketQuaTruyVan.getString(2), ketQuaTruyVan.getString(3)));
            }
            return List.copyOf(cacKho);
        } catch (SQLException ex) {
            throw new IllegalStateException("Không tải được danh sách kho tra cứu tồn.", ex);
        }
    }

    @Override
    public List<Lo> layDanhSachLoTonDeTraCuu(PhanQuyenNguCanh context, int warehouseId) {
        if (!isAuthorized(context, HanhDongQuyen.XEM) || !warehouseScoped(context, warehouseId)) return List.of();
        return readStock(context.idCoSo(), warehouseId, true);
    }

    /** Lấy toàn bộ danh mục vật tư đang hoạt động để lập định mức cơ số. */
    @Override public List<Lo> layDanhSachVatTuDangHoatDong(PhanQuyenNguCanh context){
        if(!isAuthorized(context,HanhDongQuyen.XEM))return List.of();
        String sql = """
                SELECT i.id,i.maItem,i.tenItem,i.donViCoBan,i.loaiItem
                FROM dbo.Item i
                WHERE i.isDeleted=0 AND i.hoatDong=1 AND i.loaiItem IN ('VAT_TU','HOA_CHAT')
                ORDER BY i.tenItem,i.id
                """;
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql);var ketQuaTruyVan=lenhTruyVan.executeQuery()){
            List<Lo> cacDong = new ArrayList<>();
            while (ketQuaTruyVan.next()) cacDong.add(new Lo(0, ketQuaTruyVan.getInt(1), ketQuaTruyVan.getString(2), ketQuaTruyVan.getString(3),
                    ketQuaTruyVan.getString(4), "", null, BigDecimal.ZERO, ketQuaTruyVan.getString(5)));
            return List.copyOf(cacDong);
        }catch(SQLException ex){throw new IllegalStateException("Không tải được danh mục vật tư hoạt động.",ex);}
    }
    /** Lấy chi tiết phiếu tủ trực trong phạm vi phiên đăng nhập. */
    @Override public Bang layChiTietPhieuTuTruc(PhanQuyenNguCanh context,int cabinetId,Phieu ticket){
        if(!isAuthorized(context,HanhDongQuyen.XEM)||!cabinetMapped(context,cabinetId))throw new IllegalStateException("Phiên hiện tại không có quyền xem tủ trực này.");
        if(!isAdmin(context)){
            try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement("SELECT maKhoa FROM dbo.TuTrucChuyenKho WHERE maPhieuXuat=? AND maCoSo=?")){
                lenhTruyVan.setInt(1,ticket.id());lenhTruyVan.setInt(2,context.idCoSo());try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){if(ketQuaTruyVan.next()&&ketQuaTruyVan.getInt(1)!=context.idKhoa())throw new IllegalStateException("Phiếu không thuộc khoa/phòng của phiên hiện tại.");}
            }catch(SQLException ex){throw new IllegalStateException("Không kiểm tra được phạm vi phiếu.",ex);}
        }
        return layChiTietPhieuTuTruc(context.idCoSo(),cabinetId,ticket);
    }
    /** Lấy chi tiết phiếu tủ trực theo khoa được chọn cho tài khoản có quyền xem nhiều khoa. */
    @Override public Bang layChiTietPhieuTuTruc(PhanQuyenNguCanh context,int departmentId,int cabinetId,Phieu ticket){
        if(departmentId<=0||context==null||departmentId==context.idKhoa())return layChiTietPhieuTuTruc(context,cabinetId,ticket);
        if(!canBrowseAllDepartments(context)||!cabinetMapped(context.idCoSo(),departmentId,cabinetId))throw new IllegalStateException("Phiên hiện tại không có quyền xem tủ trực này.");
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement("SELECT maKhoa FROM dbo.TuTrucChuyenKho WHERE maPhieuXuat=? AND maCoSo=?")){
            lenhTruyVan.setInt(1,ticket.id());lenhTruyVan.setInt(2,context.idCoSo());try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){if(ketQuaTruyVan.next()&&ketQuaTruyVan.getInt(1)!=departmentId)throw new IllegalStateException("Phiếu không thuộc khoa/phòng đã chọn.");}
        }catch(SQLException ex){throw new IllegalStateException("Không kiểm tra được phạm vi phiếu.",ex);}
        return layChiTietPhieuTuTruc(context.idCoSo(),cabinetId,ticket);
    }
    /** Đọc thông tin phiếu chuyển kho vào tủ trực theo ngữ cảnh phiên đăng nhập. */
    @Override public ChuyenKho layThongTinPhieuChuyenKhoTuTruc(PhanQuyenNguCanh context,int cabinetId,int documentId){
        if(!isAuthorized(context,HanhDongQuyen.XEM)||!cabinetMapped(context,cabinetId))throw new IllegalStateException("Phiên hiện tại không có quyền xem tủ trực này.");
        if(!isAdmin(context)){
            try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement("SELECT maKhoa FROM dbo.TuTrucChuyenKho WHERE maPhieuXuat=? AND maCoSo=?")){
                lenhTruyVan.setInt(1,documentId);lenhTruyVan.setInt(2,context.idCoSo());try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){if(!ketQuaTruyVan.next()||ketQuaTruyVan.getInt(1)!=context.idKhoa())throw new IllegalStateException("Phiếu không thuộc khoa/phòng của phiên hiện tại.");}
            }catch(SQLException ex){throw new IllegalStateException("Không kiểm tra được phạm vi phiếu tủ trực.",ex);}
        }
        return layThongTinPhieuChuyenKhoTuTruc(context.idCoSo(),cabinetId,documentId);
    }
    /** Lấy danh sách định mức cơ số tối thiểu, mục tiêu và tối đa của tủ trực. */
    @Override public List<DinhMucTuTruc> layDanhSachDinhMucTuTruc(PhanQuyenNguCanh context,int cabinetId){
        if(!isAuthorized(context,HanhDongQuyen.XEM)||!cabinetMapped(context,cabinetId))return List.of();
        String sql="SELECT maItem,soLuongToiThieu,soLuongMucTieu,soLuongToiDa,version FROM dbo.TuTrucDinhMuc WHERE maCoSo=?"+(isAdmin(context)?"":" AND maKhoa=?")+" AND maKho=? AND isDeleted=0 ORDER BY maItem";
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
            int idx=1;lenhTruyVan.setInt(idx++,context.idCoSo());if(!isAdmin(context))lenhTruyVan.setInt(idx++,context.idKhoa());lenhTruyVan.setInt(idx,cabinetId);
            List<DinhMucTuTruc> cacDong=new ArrayList<>();try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next())cacDong.add(new DinhMucTuTruc(ketQuaTruyVan.getInt(1),ketQuaTruyVan.getBigDecimal(2),ketQuaTruyVan.getBigDecimal(3),ketQuaTruyVan.getBigDecimal(4),ketQuaTruyVan.getLong(5)));}
            return List.copyOf(cacDong);
        }catch(SQLException ex){throw new IllegalStateException("Không tải được cơ số tủ trực.",ex);}
    }
    /** Lấy danh sách nhu cầu nhập bù phát sinh từ tiêu hao dịch vụ chưa được lập phiếu (kèm thông tin bệnh nhân & phòng chỉ định). */
    @Override public List<NhuCauBu> layDanhSachNhuCauNhapBuKhaDung(PhanQuyenNguCanh context,int cabinetId){
        return context == null ? List.of() : layDanhSachNhuCauNhapBuKhaDung(context, cabinetId, context.idKhoa());
    }

    @Override public List<NhuCauBu> layDanhSachNhuCauNhapBuKhaDung(PhanQuyenNguCanh context, int cabinetId, int departmentId) {
        if (!isAuthorized(context, HanhDongQuyen.XEM) || !replenishmentCabinetMapped(context, cabinetId, departmentId)) {
            return List.of();
        }
        String sql="SELECT n.id,n.maItem,i.maItem,i.tenItem,i.donViCoBan,n.soLuongCoTheBu-n.soLuongDaClaim,"
                +"ISNULL(bn.maBenhNhanFormat,''),LTRIM(RTRIM(ISNULL(bn.ho,'')+N' '+ISNULL(bn.ten,''))),"
                +"COALESCE(pk.tenPhong,k.tenKhoa,N''),ISNULL(bn.gioiTinh,''),bn.ngaySinh,ISNULL(bh.soBaoHiem,'') "
                +"FROM dbo.TuTrucNhuCauBu n "
                +"JOIN dbo.Item i ON i.id=n.maItem "
                +"LEFT JOIN dbo.TuTrucTieuHaoDong d ON d.id=n.maTieuHaoDong "
                +"LEFT JOIN dbo.TuTrucTieuHao h ON h.id=d.maTieuHao "
                +"LEFT JOIN dbo.ChiDinhDichVu cd ON cd.id=h.maChiDinhDichVu "
                +"LEFT JOIN dbo.LuotKham lk ON lk.id=cd.maLuotKham "
                +"LEFT JOIN dbo.BenhNhan bn ON bn.id=lk.maBenhNhan "
                +"LEFT JOIN dbo.PhongKham pk ON pk.id=lk.maPhongKham "
                +"LEFT JOIN dbo.Khoa k ON k.id=lk.maKhoa "
                +"OUTER APPLY (SELECT TOP 1 b.soBaoHiem FROM dbo.BaoHiem b WHERE b.maBenhNhan=bn.id AND b.isDeleted=0 ORDER BY b.ngayHetHan DESC,b.id DESC) bh "
                +"WHERE n.maCoSo=? AND n.maKhoa=?"
                +" AND n.maKho=? AND n.trangThai IN ('OPEN','PARTIAL') AND n.soLuongCoTheBu>n.soLuongDaClaim "
                +"AND i.isDeleted=0 AND i.hoatDong=1 ORDER BY n.id";
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){
            lenhTruyVan.setInt(1, context.idCoSo());
            lenhTruyVan.setInt(2, departmentId);
            lenhTruyVan.setInt(3, cabinetId);
            List<NhuCauBu> cacDong=new ArrayList<>();
            try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){
                while(ketQuaTruyVan.next()){
                    String thoGioiTinh = Objects.toString(ketQuaTruyVan.getString(10), "").trim();
                    String gioiTinh2 = "NAM".equalsIgnoreCase(thoGioiTinh) || "M".equalsIgnoreCase(thoGioiTinh) ? "Nam"
                            : ("NU".equalsIgnoreCase(thoGioiTinh) || "NỮ".equalsIgnoreCase(thoGioiTinh) || "F".equalsIgnoreCase(thoGioiTinh) ? "Nữ" : thoGioiTinh);
                    java.sql.Date sqlNgaySinh = ketQuaTruyVan.getDate(11);
                    String vanBanTuoi = formatAge(sqlNgaySinh == null ? null : sqlNgaySinh.toLocalDate());
                    cacDong.add(new NhuCauBu(
                            ketQuaTruyVan.getLong(1), ketQuaTruyVan.getInt(2), ketQuaTruyVan.getString(3), ketQuaTruyVan.getString(4), ketQuaTruyVan.getString(5), ketQuaTruyVan.getBigDecimal(6),
                            Objects.toString(ketQuaTruyVan.getString(7), ""), Objects.toString(ketQuaTruyVan.getString(8), ""),
                            Objects.toString(ketQuaTruyVan.getString(9), ""), gioiTinh2, vanBanTuoi, Objects.toString(ketQuaTruyVan.getString(12), "")));
                }
            }
            return List.copyOf(cacDong);
        }catch(SQLException ex){throw new IllegalStateException("Không tải được nhu cầu bù từ tiêu hao.",ex);}
    }
    private static String formatAge(LocalDate dob){
        if(dob==null)return "";
        LocalDate homNay=LocalDate.now();
        if(dob.isAfter(homNay))return "";
        long cacThang=java.time.temporal.ChronoUnit.MONTHS.between(dob,homNay);
        if(cacThang<72)return Math.max(1,cacThang)+" tháng";
        return (homNay.getYear()-dob.getYear())+" tuổi";
    }
    /** Truy vấn báo cáo xuất nhập tồn theo kỳ của kho hoặc tủ trực. */
    @Override public BaoCaoTon layBaoCaoXuatNhapTonTheoKy(PhanQuyenNguCanh context,int warehouseId,LocalDateTime from,LocalDateTime until){
        if(!isAuthorized(context,HanhDongQuyen.XEM)||!warehouseScoped(context,warehouseId))throw new IllegalStateException("Không có quyền xem sổ tồn của kho này.");
        if(from==null||until==null||!from.isBefore(until))throw new IllegalArgumentException("Khoảng báo cáo phải theo [từ,đến) và thời điểm bắt đầu nhỏ hơn kết thúc.");
        String sqlSoDu="SELECT i.id,i.maItem,i.tenItem,i.donViCoBan,t.soLo,t.hanSuDung,t.soLuongTon "
                +",ISNULL(SUM(CASE WHEN x.thoiGian>=? THEN x.soLuongThayDoi ELSE 0 END),0) futureDelta "
                +",ISNULL(SUM(CASE WHEN x.thoiGian>=? AND x.thoiGian<? AND x.soLuongThayDoi>0 THEN x.soLuongThayDoi ELSE 0 END),0) received "
                +",ISNULL(SUM(CASE WHEN x.thoiGian>=? AND x.thoiGian<? AND x.soLuongThayDoi<0 THEN -x.soLuongThayDoi ELSE 0 END),0) issued "
                +"FROM dbo.TonKho t JOIN dbo.Item i ON i.id=t.maItem LEFT JOIN dbo.InventoryTransaction x ON x.maTonKho=t.id AND x.isDeleted=0 "
                +"WHERE t.maKho=? AND t.isDeleted=0 AND i.isDeleted=0 GROUP BY i.id,i.maItem,i.tenItem,i.donViCoBan,t.soLo,t.hanSuDung,t.soLuongTon ORDER BY i.tenItem,t.hanSuDung,t.soLo";
        String txSql="SELECT x.thoiGian,i.id,i.maItem,i.tenItem,i.donViCoBan,t.soLo,x.loaiGiaoDich,ISNULL(x.maChungTu,''),x.soLuongThayDoi,x.tonTruocKhiThayDoi,x.tonSauKhiThayDoi FROM dbo.InventoryTransaction x JOIN dbo.Item i ON i.id=x.maItem JOIN dbo.TonKho t ON t.id=x.maTonKho WHERE x.maKho=? AND x.thoiGian>=? AND x.thoiGian<? AND x.isDeleted=0 ORDER BY x.thoiGian,x.id";
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire()){
            Connection c=phienMuonKetNoi.connection();List<TonTheoLo> cacSoDu=new ArrayList<>();
            try(var lenhTruyVan=c.prepareStatement(sqlSoDu)){
                lenhTruyVan.setTimestamp(1,Timestamp.valueOf(from));lenhTruyVan.setTimestamp(2,Timestamp.valueOf(from));lenhTruyVan.setTimestamp(3,Timestamp.valueOf(until));lenhTruyVan.setTimestamp(4,Timestamp.valueOf(from));lenhTruyVan.setTimestamp(5,Timestamp.valueOf(until));lenhTruyVan.setInt(6,warehouseId);
                try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next()){
                    BigDecimal moDau=ketQuaTruyVan.getBigDecimal("soLuongTon").subtract(ketQuaTruyVan.getBigDecimal("futureDelta"));BigDecimal daNhan=ketQuaTruyVan.getBigDecimal("received"),issued=ketQuaTruyVan.getBigDecimal("issued");
                    cacSoDu.add(new TonTheoLo(ketQuaTruyVan.getInt(1),ketQuaTruyVan.getString(2),ketQuaTruyVan.getString(3),ketQuaTruyVan.getString(4),ketQuaTruyVan.getString(5),ketQuaTruyVan.getDate(6).toLocalDate(),moDau,daNhan,issued,moDau.add(daNhan).subtract(issued)));
                }}
            }
            List<GiaoDichTon> cacBanGhi=new ArrayList<>();try(var lenhTruyVan=c.prepareStatement(txSql)){
                lenhTruyVan.setInt(1,warehouseId);lenhTruyVan.setTimestamp(2,Timestamp.valueOf(from));lenhTruyVan.setTimestamp(3,Timestamp.valueOf(until));try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next())cacBanGhi.add(new GiaoDichTon(ketQuaTruyVan.getTimestamp(1).toLocalDateTime(),ketQuaTruyVan.getInt(2),ketQuaTruyVan.getString(3),ketQuaTruyVan.getString(4),ketQuaTruyVan.getString(5),ketQuaTruyVan.getString(6),ketQuaTruyVan.getString(7),ketQuaTruyVan.getString(8),ketQuaTruyVan.getBigDecimal(9),ketQuaTruyVan.getBigDecimal(10),ketQuaTruyVan.getBigDecimal(11)));}
            }
            return new BaoCaoTon(cacSoDu,cacBanGhi);
        }catch(SQLException ex){throw new IllegalStateException("Không truy vấn được sổ tồn theo kỳ.",ex);}
    }
    /** Lưu hoặc cập nhật định mức cơ số cho một vật tư trong tủ trực. */
    @Override public KetQua<DinhMucTuTruc> luuDinhMucTuTruc(LuuDinhMuc command){
        if(command==null||!isAuthorized(command.nguCanh(),HanhDongQuyen.SUA))
            return KetQua.failure("FORBIDDEN","Phiên hiện tại không có quyền sửa cơ số tủ trực.");
        if(command.idTuTruc()<=0||command.idMatHang()<=0||command.toiThieu()==null||command.mucTieu()==null||command.toiDa()==null
                ||command.toiThieu().signum()<0||command.toiThieu().scale()>4||command.mucTieu().scale()>4||command.toiDa().scale()>4
                ||command.mucTieu().compareTo(command.toiThieu())<0||command.toiDa().compareTo(command.mucTieu())<0
                ||command.phienBanDuKien()<0)return KetQua.failure("INVALID_PAR","Cơ số cần thỏa 0 ≤ min ≤ target ≤ max; tối đa 4 số lẻ.");
        return quanLyGiaoDichThanhVien.inTransaction(()->{
            try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire()){
                Connection c=phienMuonKetNoi.connection();
                try(var kho2=c.prepareStatement("SELECT 1 FROM dbo.Kho k JOIN dbo.TuTrucKhoKhoa m ON m.maKho=k.id AND m.maCoSo=k.maCoSo WHERE k.id=? AND k.maCoSo=? AND m.maKhoa=? AND k.loaiKho LIKE 'TU[_]TRUC%' AND k.isDeleted=0 AND k.trangThai='HOAT_DONG'")){
                    kho2.setInt(1,command.idTuTruc());kho2.setInt(2,command.nguCanh().idCoSo());kho2.setInt(3,command.nguCanh().idKhoa());try(var ketQuaTruyVan=kho2.executeQuery()){if(!ketQuaTruyVan.next())return KetQua.failure("SCOPE","Tủ trực chưa được gán cho khoa/phòng của phiên hiện tại.");}}
                try(var phanTu=c.prepareStatement("SELECT 1 FROM dbo.Item WHERE id=? AND isDeleted=0 AND hoatDong=1")){
                    phanTu.setInt(1,command.idMatHang());try(var ketQuaTruyVan=phanTu.executeQuery()){if(!ketQuaTruyVan.next())return KetQua.failure("ITEM","Vật tư không còn hoạt động.");}}
                DinhMucTuTruc daLuu;
                if(command.phienBanDuKien()==0){
                    try(var lenhTruyVan=c.prepareStatement("INSERT INTO dbo.TuTrucDinhMuc(maCoSo,maKhoa,maKho,maItem,soLuongToiThieu,soLuongMucTieu,soLuongToiDa,createdBy) OUTPUT INSERTED.version VALUES(?,?,?,?,?,?,?,?)")){
                        lenhTruyVan.setInt(1,command.nguCanh().idCoSo());lenhTruyVan.setInt(2,command.nguCanh().idKhoa());lenhTruyVan.setInt(3,command.idTuTruc());lenhTruyVan.setInt(4,command.idMatHang());lenhTruyVan.setBigDecimal(5,command.toiThieu());lenhTruyVan.setBigDecimal(6,command.mucTieu());lenhTruyVan.setBigDecimal(7,command.toiDa());lenhTruyVan.setInt(8,command.nguCanh().idNhanVien());
                        try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){if(!ketQuaTruyVan.next())throw new SQLException("Missing par version");daLuu=new DinhMucTuTruc(command.idMatHang(),command.toiThieu(),command.mucTieu(),command.toiDa(),ketQuaTruyVan.getLong(1));}
                    }
                }else{
                    try(var lenhTruyVan=c.prepareStatement("UPDATE dbo.TuTrucDinhMuc SET soLuongToiThieu=?,soLuongMucTieu=?,soLuongToiDa=?,version=version+1,updatedAt=SYSUTCDATETIME(),updatedBy=? OUTPUT INSERTED.version WHERE maCoSo=? AND maKhoa=? AND maKho=? AND maItem=? AND version=? AND isDeleted=0")){
                        lenhTruyVan.setBigDecimal(1,command.toiThieu());lenhTruyVan.setBigDecimal(2,command.mucTieu());lenhTruyVan.setBigDecimal(3,command.toiDa());lenhTruyVan.setInt(4,command.nguCanh().idNhanVien());lenhTruyVan.setInt(5,command.nguCanh().idCoSo());lenhTruyVan.setInt(6,command.nguCanh().idKhoa());lenhTruyVan.setInt(7,command.idTuTruc());lenhTruyVan.setInt(8,command.idMatHang());lenhTruyVan.setLong(9,command.phienBanDuKien());
                        try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){if(!ketQuaTruyVan.next())return KetQua.failure("VERSION_CONFLICT","Cơ số đã đổi hoặc chưa được cấu hình. Tải lại trước khi lưu.");daLuu=new DinhMucTuTruc(command.idMatHang(),command.toiThieu(),command.mucTieu(),command.toiDa(),ketQuaTruyVan.getLong(1));}
                    }
                }
                kiemToanThanhVien.ghiTrongGiaoDichHienTai(new HeThongKiemToanNhapLieu(command.nguCanh().idNhanVien(),command.nguCanh().idVaiTro(),command.nguCanh().maVaiTro(),command.nguCanh().idCoSo(),command.nguCanh().idKhoa(),KiemToanHanhDongMa.INV_CABINET_PAR_UPDATED,KiemToanTaiNguyenLoai.CABINET_PAR,command.idTuTruc(),KiemToanKetQua.SUCCESS,null,Instant.now(),null,command.nguCanh().idPhien()));
                return KetQua.success(daLuu);
            }catch(SQLException ex){
                if(ex.getErrorCode()==2627||ex.getErrorCode()==2601)return KetQua.failure("PAR_EXISTS","Cơ số đã được tạo ở một phiên khác. Tải lại trước khi sửa.");
                throw new IllegalStateException("Không lưu được cơ số tủ trực.",ex);
            }
        });
    }
    /** Lấy danh sách khoa phòng kèm trạng thái được phân công quản lý tủ trực. */
    @Override public List<KhoaTuTruc> layDanhSachKhoaPhongGanTuTruc(PhanQuyenNguCanh context,int cabinetId){
        if(!isAuthorized(context,HanhDongQuyen.XEM)||cabinetId<=0)return List.of();
        String sql="SELECT d.id,d.tenKhoa,CASE WHEN m.id IS NULL THEN CAST(0 AS BIT) ELSE CAST(1 AS BIT) END assigned FROM dbo.Khoa d LEFT JOIN dbo.TuTrucKhoKhoa m ON m.maKhoa=d.id AND m.maKho=? AND m.maCoSo=d.maCoSo WHERE d.maCoSo=? AND d.isDeleted=0 AND d.hoatDong=1 ORDER BY d.tenKhoa,d.id";
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){lenhTruyVan.setInt(1,cabinetId);lenhTruyVan.setInt(2,context.idCoSo());List<KhoaTuTruc> cacDong=new ArrayList<>();try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next())cacDong.add(new KhoaTuTruc(ketQuaTruyVan.getInt(1),ketQuaTruyVan.getString(2),ketQuaTruyVan.getBoolean(3)));}return List.copyOf(cacDong);}
        catch(SQLException ex){throw new IllegalStateException("Không tải được phạm vi khoa/phòng của tủ.",ex);}
    }
    /** Lưu danh sách khoa phòng được phân công quản lý tủ trực, chỉ dành cho quản trị viên. */
    @Override public KetQua<Boolean> luuDanhSachKhoaPhongGanTuTruc(PhanQuyenNguCanh context,int cabinetId,List<Integer> departmentIds){
        if(context==null||!isAuthorized(context,HanhDongQuyen.SUA)||!"ADMIN".equalsIgnoreCase(context.maVaiTro()))return KetQua.failure("FORBIDDEN","Chỉ quản trị viên có quyền gán tủ trực cho khoa/phòng.");
        List<Integer> ids=departmentIds==null?List.of():List.copyOf(departmentIds);
        if(cabinetId<=0||ids.stream().anyMatch(id->id==null||id<=0)||ids.stream().distinct().count()!=ids.size())return KetQua.failure("INVALID","Danh sách khoa/phòng không hợp lệ.");
        return quanLyGiaoDichThanhVien.inTransaction(()->{try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire()){Connection c=phienMuonKetNoi.connection();
            try(var kiemTra=c.prepareStatement("SELECT 1 FROM dbo.Kho WHERE id=? AND maCoSo=? AND loaiKho LIKE 'TU[_]TRUC%' AND isDeleted=0 AND trangThai='HOAT_DONG'")){kiemTra.setInt(1,cabinetId);kiemTra.setInt(2,context.idCoSo());try(var ketQuaTruyVan=kiemTra.executeQuery()){if(!ketQuaTruyVan.next())return KetQua.failure("SCOPE","Tủ trực không thuộc cơ sở hiện tại.");}}
            if(!ids.isEmpty()){String cacDau=String.join(",",Collections.nCopies(ids.size(),"?"));try(var kiemTra=c.prepareStatement("SELECT COUNT(*) FROM dbo.Khoa WHERE maCoSo=? AND isDeleted=0 AND hoatDong=1 AND id IN ("+cacDau+")")){kiemTra.setInt(1,context.idCoSo());for(int i=0;i<ids.size();i++)kiemTra.setInt(i+2,ids.get(i));try(var ketQuaTruyVan=kiemTra.executeQuery()){ketQuaTruyVan.next();if(ketQuaTruyVan.getInt(1)!=ids.size())return KetQua.failure("SCOPE","Có khoa/phòng ngoài cơ sở hoặc đã ngừng hoạt động.");}}}
            try(var xoa=c.prepareStatement("DELETE FROM dbo.TuTrucKhoKhoa WHERE maCoSo=? AND maKho=?")){xoa.setInt(1,context.idCoSo());xoa.setInt(2,cabinetId);xoa.executeUpdate();}
            try(var baoHiem=c.prepareStatement("INSERT INTO dbo.TuTrucKhoKhoa(maCoSo,maKhoa,maKho,createdBy) VALUES(?,?,?,?)")){for(int id:ids){baoHiem.setInt(1,context.idCoSo());baoHiem.setInt(2,id);baoHiem.setInt(3,cabinetId);baoHiem.setInt(4,context.idNhanVien());baoHiem.addBatch();}if(!ids.isEmpty())baoHiem.executeBatch();}
            kiemToanThanhVien.ghiTrongGiaoDichHienTai(new HeThongKiemToanNhapLieu(context.idNhanVien(),context.idVaiTro(),context.maVaiTro(),context.idCoSo(),context.idKhoa(),KiemToanHanhDongMa.INV_CABINET_SCOPE_UPDATED,KiemToanTaiNguyenLoai.CABINET_SCOPE,cabinetId,KiemToanKetQua.SUCCESS,null,Instant.now(),null,context.idPhien()));
            return KetQua.success(Boolean.TRUE);
        }catch(SQLException ex){throw new IllegalStateException("Không lưu được phạm vi tủ trực.",ex);}});
    }
    private List<Kho> warehouses(int facilityId, boolean cabinets) {
        if (facilityId <= 0) return List.of();
        String sql = "SELECT k.id,k.tenKho,k.loaiKho FROM Kho k WHERE k.maCoSo=? AND k.isDeleted=0 "
                + "AND k.trangThai='HOAT_DONG' AND " + (cabinets ? TU_TRUC_THANH_VIEN : "NOT (" + TU_TRUC_THANH_VIEN + ")")
                + " ORDER BY k.tenKho,k.id";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId);
            List<Kho> ketQua2 = new ArrayList<>();
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { while (ketQuaTruyVan.next()) ketQua2.add(new Kho(ketQuaTruyVan.getInt(1), ketQuaTruyVan.getString(2), ketQuaTruyVan.getString(3))); }
            return List.copyOf(ketQua2);
        } catch (SQLException ex) { throw new IllegalStateException("Không tải được danh sách tủ/kho.", ex); }
    }
    private List<Kho> scopedWarehouses(String sql,int facilityId,int departmentId){
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){lenhTruyVan.setInt(1,facilityId);lenhTruyVan.setInt(2,departmentId);List<Kho> cacDong=new ArrayList<>();try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next())cacDong.add(new Kho(ketQuaTruyVan.getInt(1),ketQuaTruyVan.getString(2)));}return List.copyOf(cacDong);}
        catch(SQLException ex){throw new IllegalStateException("Không tải được tủ theo khoa/phòng.",ex);}
    }
    static boolean isAdmin(PhanQuyenNguCanh ctx){return ctx!=null&&"ADMIN".equalsIgnoreCase(ctx.maVaiTro());}
    boolean replenishmentCabinetMapped(PhanQuyenNguCanh context, int cabinetId, int departmentId) {
        return (departmentId == context.idKhoa() || isAdmin(context))
                && cabinetMapped(context.idCoSo(), departmentId, cabinetId);
    }

    boolean cabinetMapped(PhanQuyenNguCanh context,int cabinetId){
        if(context==null||context.idCoSo()<=0||cabinetId<=0)return false;
        if(isAdmin(context)){
            String sql="SELECT 1 FROM dbo.Kho k JOIN dbo.TuTrucKhoKhoa m ON m.maKho=k.id AND m.maCoSo=k.maCoSo WHERE k.id=? AND k.maCoSo=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG' AND "+TU_TRUC_THANH_VIEN;
            try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){lenhTruyVan.setInt(1,cabinetId);lenhTruyVan.setInt(2,context.idCoSo());try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){return ketQuaTruyVan.next();}}
            catch(SQLException ex){throw new IllegalStateException("Không kiểm tra được phạm vi tủ trực.",ex);}
        }
        return cabinetMapped(context.idCoSo(),context.idKhoa(),cabinetId);
    }
    private boolean cabinetMapped(int facilityId,int departmentId,int cabinetId){
        if(facilityId<=0||departmentId<=0||cabinetId<=0)return false;
        String sql="SELECT 1 FROM dbo.Kho k JOIN dbo.TuTrucKhoKhoa m ON m.maKho=k.id AND m.maCoSo=k.maCoSo WHERE k.id=? AND k.maCoSo=? AND m.maKhoa=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG' AND "+TU_TRUC_THANH_VIEN;
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){lenhTruyVan.setInt(1,cabinetId);lenhTruyVan.setInt(2,facilityId);lenhTruyVan.setInt(3,departmentId);try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){return ketQuaTruyVan.next();}}
        catch(SQLException ex){throw new IllegalStateException("Không kiểm tra được phạm vi tủ trực.",ex);}
    }
    private boolean warehouseScoped(PhanQuyenNguCanh context,int warehouseId){
        if(context==null||warehouseId<=0)return false;
        boolean quanTri = isAdmin(context);
        String sql = "SELECT 1 FROM dbo.Kho k WHERE k.id=? AND " + HOAT_DONG_KHO
                + (quanTri ? "" : PHAM_VI_KHOA_TON_KHO);
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, warehouseId);
            lenhTruyVan.setInt(2, context.idCoSo());
            if (!quanTri) lenhTruyVan.setInt(3, context.idKhoa());
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { return ketQuaTruyVan.next(); }
        } catch (SQLException ex) {
            throw new IllegalStateException("Không kiểm tra được phạm vi kho.", ex);
        }
    }

    @Override public List<Phieu> layDanhSachPhieuTuTruc(int facilityId, int cabinetId, LocalDateTime from, LocalDateTime until) {
        return getTicketsScoped(facilityId,null,cabinetId,from,until);
    }
    private List<Phieu> getTicketsScoped(int facilityId,Integer departmentId,int cabinetId,LocalDateTime from,LocalDateTime until){
        if (facilityId <= 0 || cabinetId <= 0) return List.of();
        String sql = """
                SELECT p.id,'XUAT_KHO' sourceType,CASE WHEN p.isDeleted=1 THEN 'DA_HUY' ELSE p.trangThaiNoiBo END status,
                  p.createdAt,p.ngayXuat orderDate,p.soPhieuXuat code,N'' executionCode,
                  CASE WHEN p.maKhoNhan=k.id THEN N'Nhập bù' ELSE N'Xuất sử dụng' END ticketType,
                  ISNULL(lk.doiTuongKham,'') patientType,ISNULL(kh.tenKhoa,N'') department,k.tenKho location
                FROM PhieuXuatKho p JOIN Kho k ON (k.id=p.maKhoNhan OR k.id=p.maKhoXuat)
                JOIN Kho source ON source.id=p.maKhoXuat AND source.maCoSo=k.maCoSo
                LEFT JOIN DonThuoc d ON d.id=p.maDonThuoc
                LEFT JOIN LuotKham lk ON lk.id=d.maLuotKham AND lk.maCoSo=k.maCoSo
                OUTER APPLY (SELECT TOP 1 h.maKhoa FROM NhatKyHeThong h
                  WHERE h.hanhDong='INV_ISSUE_CREATED' AND h.loaiDoiTuong='INVENTORY_ISSUE'
                    AND h.maDoiTuong=CAST(p.id AS VARCHAR(50)) AND h.maCoSo=k.maCoSo
                    AND h.ketQua='SUCCESS' AND h.isDeleted=0 ORDER BY h.id) actor
                LEFT JOIN Khoa kh ON kh.id=COALESCE(actor.maKhoa,lk.maKhoa) AND kh.maCoSo=k.maCoSo
                WHERE k.maCoSo=? AND k.id=? AND k.isDeleted=0 AND %s
                  AND p.ngayXuat>=? AND p.ngayXuat<?
                  AND (? IS NULL OR NOT EXISTS(SELECT 1 FROM dbo.TuTrucChuyenKho tc WHERE tc.maPhieuXuat=p.id)
                       OR EXISTS(SELECT 1 FROM dbo.TuTrucChuyenKho tc WHERE tc.maPhieuXuat=p.id AND tc.maKhoa=?))
                UNION ALL
                SELECT p.id,'NHAP_KHO',CASE WHEN p.isDeleted=1 THEN 'DA_HUY' ELSE p.trangThai END,
                  p.createdAt,p.ngayNhap,p.soPhieuNhap,N'',N'Nhập kho',N'',N'',k.tenKho
                FROM PhieuNhapKho p JOIN Kho k ON k.id=p.maKho
                WHERE k.maCoSo=? AND k.id=? AND k.isDeleted=0 AND %s
                  AND p.ngayNhap>=? AND p.ngayNhap<?
                UNION ALL
                SELECT th.id,'TIEU_HAO_CLS',
                  CASE WHEN th.trangThai='POSTED' THEN 'DA_XUAT' WHEN th.trangThai='REVERSED' THEN 'DA_HUY' ELSE th.trangThai END,
                  th.executedAt,COALESCE(cd.thoiGianChiDinh,th.executedAt),
                  CONCAT('TH-',RIGHT('0000'+CAST(th.id AS VARCHAR(10)),4)),
                  ISNULL(NULLIF(cd.maPhieuChiDinh,''),CONCAT('CD-',th.maChiDinhDichVu)),
                  N'Tiêu hao CLS',
                  ISNULL(lk.doiTuongKham,''),
                  ISNULL(kh.tenKhoa,N''),
                  CONCAT(k.tenKho,CASE WHEN dv.tenDichVu IS NOT NULL THEN N' — '+dv.tenDichVu ELSE N'' END)
                FROM dbo.TuTrucTieuHao th
                JOIN dbo.Kho k ON k.id=? AND k.maCoSo=? AND k.isDeleted=0 AND %s
                LEFT JOIN dbo.ChiDinhDichVu cd ON cd.id=th.maChiDinhDichVu
                LEFT JOIN dbo.DanhMucDichVu dv ON dv.id=th.maDichVu
                LEFT JOIN dbo.LuotKham lk ON lk.id=cd.maLuotKham
                LEFT JOIN dbo.Khoa kh ON kh.id=th.maKhoa
                WHERE th.maCoSo=?
                  AND th.trangThai<>'NO_DEFINITION'
                  AND EXISTS(SELECT 1 FROM dbo.TuTrucTieuHaoDong d WHERE d.maTieuHao=th.id AND d.maKho=k.id)
                  AND th.executedAt>=? AND th.executedAt<?
                  AND (? IS NULL OR th.maKhoa=?)
                ORDER BY orderDate DESC,id DESC
                """.formatted(TU_TRUC_THANH_VIEN, TU_TRUC_THANH_VIEN, TU_TRUC_THANH_VIEN);
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1,facilityId);lenhTruyVan.setInt(2,cabinetId);lenhTruyVan.setTimestamp(3,Timestamp.valueOf(from));lenhTruyVan.setTimestamp(4,Timestamp.valueOf(until));
            if(departmentId==null){lenhTruyVan.setNull(5,Types.INTEGER);lenhTruyVan.setNull(6,Types.INTEGER);}else{lenhTruyVan.setInt(5,departmentId);lenhTruyVan.setInt(6,departmentId);}
            lenhTruyVan.setInt(7,facilityId);lenhTruyVan.setInt(8,cabinetId);lenhTruyVan.setTimestamp(9,Timestamp.valueOf(from));lenhTruyVan.setTimestamp(10,Timestamp.valueOf(until));
            lenhTruyVan.setInt(11,cabinetId);lenhTruyVan.setInt(12,facilityId);lenhTruyVan.setInt(13,facilityId);
            lenhTruyVan.setTimestamp(14,Timestamp.valueOf(from));lenhTruyVan.setTimestamp(15,Timestamp.valueOf(until));
            if(departmentId==null){lenhTruyVan.setNull(16,Types.INTEGER);lenhTruyVan.setNull(17,Types.INTEGER);}else{lenhTruyVan.setInt(16,departmentId);lenhTruyVan.setInt(17,departmentId);}
            List<Phieu> ketQua2 = new ArrayList<>();
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { while (ketQuaTruyVan.next()) ketQua2.add(new Phieu(
                    ketQuaTruyVan.getInt("id"), ketQuaTruyVan.getString("sourceType"), ketQuaTruyVan.getString("status"), time(ketQuaTruyVan,"createdAt"),
                    time(ketQuaTruyVan,"orderDate"), ketQuaTruyVan.getString("code"), Objects.requireNonNullElse(ketQuaTruyVan.getString("executionCode"), ""), ketQuaTruyVan.getString("ticketType"),
                    ketQuaTruyVan.getString("patientType"), ketQuaTruyVan.getString("department"), ketQuaTruyVan.getString("location"))); }
            return List.copyOf(ketQua2);
        } catch (SQLException ex) { throw new IllegalStateException("Không tải được phiếu tủ trực.", ex); }
    }

    @Override public List<Lo> layDanhSachLoTonKho(int facilityId, int warehouseId) {
        return readStock(facilityId, warehouseId, false);
    }

    private List<Lo> readStock(int facilityId, int warehouseId, boolean includeDepleted) {
        if (facilityId <= 0 || warehouseId <= 0) return List.of();
        String sql = """
                SELECT t.id,i.id,i.maItem,i.tenItem,i.donViCoBan,t.soLo,t.hanSuDung,t.soLuongTon,i.loaiItem,
                       t.giaNhap,i.soDangKy
                FROM TonKho t JOIN Kho k ON k.id=t.maKho JOIN Item i ON i.id=t.maItem
                WHERE k.maCoSo=? AND k.id=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG'
                  AND t.isDeleted=0 AND i.isDeleted=0
                """ + (includeDepleted ? "" : " AND t.soLuongTon>0") + " ORDER BY t.hanSuDung,i.tenItem,t.id";
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, facilityId); lenhTruyVan.setInt(2, warehouseId);
            List<Lo> ketQua2 = new ArrayList<>();
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { while (ketQuaTruyVan.next()) ketQua2.add(new Lo(ketQuaTruyVan.getInt(1), ketQuaTruyVan.getInt(2), ketQuaTruyVan.getString(3),
                    ketQuaTruyVan.getString(4), ketQuaTruyVan.getString(5), ketQuaTruyVan.getString(6), ketQuaTruyVan.getDate(7).toLocalDate(), ketQuaTruyVan.getBigDecimal(8),
                    ketQuaTruyVan.getString(9), ketQuaTruyVan.getBigDecimal(10), ketQuaTruyVan.getString(11))); }
            return List.copyOf(ketQua2);
        } catch (SQLException ex) { throw new IllegalStateException("Không tải được tồn vật tư theo lô.", ex); }
    }

    @Override public Bang layChiTietPhieuTuTruc(int facilityId, int cabinetId, Phieu ticket) {
        if ("TIEU_HAO_CLS".equals(ticket.loaiNguon())) {
            String sqlChiTiet = """
                    SELECT i.maItem, i.tenItem, COALESCE(NULLIF(d.donVi,''), i.donViCoBan, N'') AS donVi,
                           ISNULL(t.soLo, '') AS soLo, t.hanSuDung,
                           COALESCE(l.soLuong, d.soLuongThucTe, d.soLuongDinhMuc) AS soLuong,
                           ISNULL(l.donGia, 0) AS donGia
                    FROM dbo.TuTrucTieuHao th
                    JOIN dbo.TuTrucTieuHaoDong d ON d.maTieuHao = th.id AND d.maKho = ?
                    JOIN dbo.Item i ON i.id = d.maItem
                    LEFT JOIN dbo.TuTrucTieuHaoLo l ON l.maDong = d.id
                    LEFT JOIN dbo.TonKho t ON t.id = l.maTonKho
                    WHERE th.id = ? AND th.maCoSo = ?
                    ORDER BY d.id, l.id
                    """;
            List<List<Object>> cacDong = new ArrayList<>();
            try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sqlChiTiet)) {
                lenhTruyVan.setInt(1, cabinetId);
                lenhTruyVan.setInt(2, ticket.id());
                lenhTruyVan.setInt(3, facilityId);
                try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) {
                    while (ketQuaTruyVan.next()) {
                        BigDecimal qty = ketQuaTruyVan.getBigDecimal("soLuong");
                        BigDecimal gia = ketQuaTruyVan.getBigDecimal("donGia");
                        BigDecimal soTien = (qty != null && gia != null) ? qty.multiply(gia) : BigDecimal.ZERO;
                        java.sql.Date exp = ketQuaTruyVan.getDate("hanSuDung");
                        cacDong.add(List.<Object>of(
                                ketQuaTruyVan.getString("maItem"),
                                ketQuaTruyVan.getString("tenItem"),
                                ketQuaTruyVan.getString("donVi"),
                                ketQuaTruyVan.getString("soLo"),
                                exp == null ? "" : exp.toLocalDate(),
                                qty == null ? BigDecimal.ZERO : qty,
                                gia == null ? BigDecimal.ZERO : gia,
                                soTien));
                    }
                }
            } catch (SQLException ex) {
                throw new IllegalStateException("Không tải được chi tiết tiêu hao CLS.", ex);
            }
            return new Bang(List.of("Mã vật tư", "Tên vật tư / Hóa chất", "Đơn vị", "Số lô", "Hạn dùng", "Số lượng tiêu hao", "Đơn giá", "Thành tiền"), cacDong);
        }
        // Recheck membership, rather than trusting IDs received from a stale UI row.
        String bang = "NHAP_KHO".equals(ticket.loaiNguon()) ? "PhieuNhapKho" : "PhieuXuatKho";
        String tuCachThanhVien = "NHAP_KHO".equals(ticket.loaiNguon()) ? "p.maKho=k.id" : "(p.maKhoNhan=k.id OR p.maKhoXuat=k.id)";
        String sql = "SELECT p.id FROM " + bang + " p JOIN Kho k ON " + tuCachThanhVien
                + " WHERE p.id=? AND k.id=? AND k.maCoSo=? AND k.isDeleted=0 AND " + TU_TRUC_THANH_VIEN;
        try (var phienMuonKetNoi = nguonKetNoiThanhVien.acquire(); var lenhTruyVan = phienMuonKetNoi.connection().prepareStatement(sql)) {
            lenhTruyVan.setInt(1, ticket.id()); lenhTruyVan.setInt(2, cabinetId); lenhTruyVan.setInt(3, facilityId);
            try (var ketQuaTruyVan = lenhTruyVan.executeQuery()) { if (!ketQuaTruyVan.next()) throw new IllegalStateException("Phiếu không thuộc tủ đang chọn."); }
        } catch (SQLException ex) { throw new IllegalStateException("Không kiểm tra được phiếu tủ trực.", ex); }
        boolean chuyenPhieu=false;
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement("SELECT 1 FROM dbo.TuTrucChuyenKho t JOIN dbo.PhieuXuatKho p ON p.id=t.maPhieuXuat WHERE p.id=? AND t.maCoSo=? AND p.maKhoNhan=?")){
            lenhTruyVan.setInt(1,ticket.id());lenhTruyVan.setInt(2,facilityId);lenhTruyVan.setInt(3,cabinetId);try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){chuyenPhieu=ketQuaTruyVan.next();}
        }catch(SQLException ex){throw new IllegalStateException("Không tải được chi tiết phiếu tủ trực.",ex);}
        if(chuyenPhieu){
            var chuyen=layThongTinPhieuChuyenKhoTuTruc(facilityId,cabinetId,ticket.id());
            List<List<Object>> cacDong=chuyen.cacDong().stream().map(l->List.<Object>of(l.ma(),l.ten(),l.donVi(),"","",l.duocYeuCau(),BigDecimal.ZERO,BigDecimal.ZERO)).toList();
            return new Bang(List.of("Mã vật tư","Tên vật tư","Đơn vị","Số lô","Hạn dùng","Số lượng yêu cầu","Đơn giá","Thành tiền"),cacDong);
        }
        var cacDongChiTiet = new NhaThuocDanhSachRepository(nguonKetNoiThanhVien).layChiTietPhieu(ticket.loaiNguon(), ticket.id(), facilityId);
        return new Bang(List.of("Mã vật tư", "Tên vật tư", "Đơn vị", "Số lô", "Hạn dùng", "Số lượng", "Đơn giá", "Thành tiền"),
                cacDongChiTiet.stream().map(l -> List.<Object>of(l.maMatHang(),l.tenMatHang(),l.donVi(),l.lo(),
                        l.hanSuDung()==null?"":l.hanSuDung(),l.soLuong(),l.gia(),l.soTien())).toList());
    }

    /** Tạo phiếu yêu cầu nhập bù cơ số tủ trực mới ở trạng thái chờ duyệt. */
    @Override public KetQua<String> taoYeuCauNhapBuTuTruc(YeuCau request) { return cacLanChuyen.requestReplenishment(request); }
    @Override public ChuyenKho layThongTinPhieuChuyenKhoTuTruc(int facilityId, int cabinetId, int documentId) { return cacLanChuyen.getTransfer(facilityId, cabinetId, documentId); }
    @Override public KetQua<ChuyenKho> duyetPhieuNhapBuTuTruc(LenhDuyet command) { return cacLanChuyen.approve(command); }
    @Override public KetQua<ChuyenKho> xuatKhoTheoPhieuNhapBuTuTruc(LenhXuat command) { return cacLanChuyen.issue(command); }
    @Override public KetQua<ChuyenKho> xacNhanNhanVatTuTuTruc(LenhNhan command) { return cacLanChuyen.receive(command); }
    @Override public KetQua<ChuyenKho> huyPhieuNhapBuTuTruc(ThaoTac op) { return cacLanChuyen.cancel(op); }
    @Override public KetQua<ChuyenKho> daoPhieuNhapBuTuTruc(ThaoTac op) { return cacLanChuyen.reverse(op); }

    private static LocalDateTime time(ResultSet rs,String column) throws SQLException {
        var giaTri=rs.getTimestamp(column); return giaTri==null?null:giaTri.toLocalDateTime();
    }

    /** Kiểm tra tài khoản hiện tại có quyền xem danh sách tủ trực của nhiều khoa hay không. */
    private boolean canBrowseAllDepartments(PhanQuyenNguCanh context) {
        return isAuthorized(context, HanhDongQuyen.XEM)
                && isAdmin(context);
    }

    /** Kiểm tra quyền thao tác của phiên hiện tại đối với phân hệ kho và tủ trực. */
    boolean isAuthorized(PhanQuyenNguCanh context, HanhDongQuyen action) {
        return phanQuyenThanhVien != null && context != null && context.isValid()
                && phanQuyenThanhVien.evaluate(new PhanQuyenYeuCau(context, "INVENTORY", action,
                context.idCoSo(), context.idKhoa())).duocPhep();
    }
}

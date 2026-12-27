package vn.clinicmanagement.infrastructure.persistence.kho;

import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcConnectionProvider;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.JdbcGiaoDichQuanLy;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenYeuCau;
import vn.clinicmanagement.application.authorization.service.PhanQuyenDichVu;

import vn.clinicmanagement.application.audit.model.KiemToanHanhDongMa;
import vn.clinicmanagement.application.audit.model.KiemToanKetQua;
import vn.clinicmanagement.application.audit.model.KiemToanTaiNguyenLoai;
import vn.clinicmanagement.application.audit.write.HeThongKiemToanNhapLieu;
import vn.clinicmanagement.application.audit.interfaces.IKiemToanWriteRepository;

import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.application.catalog.config.VatTuHaoPhiCauHinh;
import vn.clinicmanagement.infrastructure.persistence.dichvu.DichVuCauHinhRepository;
import vn.clinicmanagement.application.inventory.interfaces.ITieuHaoDichVuRepository;
import vn.clinicmanagement.domain.common.enums.HanhDongQuyen;
import java.math.BigDecimal;
import java.sql.*;
import java.time.Instant;
import java.util.*;

/** Atomic service-consumption posting to cabinet stock with FEFO allocations and a PENDING shortage state. */
public final class TieuHaoDichVuRepository implements ITieuHaoDichVuRepository {
    private final JdbcConnectionProvider nguonKetNoiThanhVien;
    private final JdbcGiaoDichQuanLy quanLyGiaoDichThanhVien;
    private final PhanQuyenDichVu phanQuyenThanhVien;
    private final IKiemToanWriteRepository kiemToanThanhVien;
    public TieuHaoDichVuRepository(JdbcConnectionProvider connections,JdbcGiaoDichQuanLy transactions,
                                   PhanQuyenDichVu authorization,IKiemToanWriteRepository audit){
        this.nguonKetNoiThanhVien=Objects.requireNonNull(connections);this.quanLyGiaoDichThanhVien=Objects.requireNonNull(transactions);
        this.phanQuyenThanhVien=Objects.requireNonNull(authorization);this.kiemToanThanhVien=Objects.requireNonNull(audit);
    }
    @Override public List<CauHinh> getDinhMucVatTuDichVu(PhanQuyenNguCanh context,int orderId){
        if(!hasQuyenXem(context))return List.of();
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire()){
            Connection c=phienMuonKetNoi.connection();Order chiDinh=getChiDinhTieuHao(c,context,orderId);if(chiDinh==null)return List.of();
            return getDinhMucTieuHao(c,chiDinh,context).stream()
                    .filter(line -> "RESULT".equals(line.stage()))
                    .map(line -> new CauHinh(line.itemId(),line.cabinetId(),line.code(),line.name(),line.unit(),line.standard(),line.rounding()))
                    .toList();
        }catch(SQLException ex){throw new IllegalStateException("Không tải được định mức tiêu hao dịch vụ.",ex);}
    }
    @Override public KetQua<BienNhan> recordTieuHaoDichVu(PhanQuyenNguCanh context,int serviceOrderId,UUID operationKey,List<SoLuongThucTe> actualQuantities,String reason){
        if(!hasQuyenGhiNhanTieuHao(context))return KetQua.failure("FORBIDDEN","Phiên hiện tại không có quyền ghi nhận tiêu hao dịch vụ.");
        if(serviceOrderId<=0||operationKey==null||actualQuantities==null||actualQuantities.stream().anyMatch(Objects::isNull)
                ||actualQuantities.stream().map(x->x.idMatHang()+":"+x.idTuTruc()).distinct().count()!=actualQuantities.size()
                ||actualQuantities.stream().anyMatch(x->x.idMatHang()<=0||x.idTuTruc()<=0||x.soLuong()==null||x.soLuong().signum()<0||x.soLuong().scale()>4||x.soLuong().precision()>18)
                ||(reason!=null&&reason.length()>500))return KetQua.failure("INVALID","Lượng tiêu hao thực tế không hợp lệ.");
        return quanLyGiaoDichThanhVien.inTransaction(()->{try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire()){
            Connection c=phienMuonKetNoi.connection();Order chiDinh=getChiDinhTieuHao(c,context,serviceOrderId);if(chiDinh==null)return KetQua.failure("SCOPE","Chỉ định không thuộc cơ sở/khoa/phòng hiện tại.");
            Existing existing=findBanGhiHienCo(c,serviceOrderId);
            if(existing!=null){
                if(!hasCungCacDongTieuHao(c,existing.id(),actualQuantities))return KetQua.failure("ALREADY_RECORDED","Chỉ định đã có chứng từ tiêu hao. Mở lại dữ liệu thay vì ghi thêm.");
                return KetQua.success(new BienNhan(existing.id(),existing.status(),demDongDaGhiSo(c,existing.id())));
            }
            List<DefinitionLine> cacDinhNghia=getDinhMucTieuHao(c,chiDinh,context);
            if (!cacDinhNghia.isEmpty() && cacDinhNghia.stream().noneMatch(line -> "RESULT".equals(line.stage()))) {
                return KetQua.success(new BienNhan(0,"NOT_TRIGGERED",0));
            }
            cacDinhNghia=cacDinhNghia.stream().filter(line -> "RESULT".equals(line.stage())).toList();
            if(cacDinhNghia.isEmpty()){
                long id=addPhieuTieuHao(c,serviceOrderId,chiDinh,context,operationKey,null,"RESULT","NO_DEFINITION",reason);
                recordKiemToan(context,serviceOrderId,KiemToanHanhDongMa.SERVICE_CONSUMPTION_PENDING);
                return KetQua.success(new BienNhan(id,"NO_DEFINITION",0));
            }
            Map<String,SoLuongThucTe> cacSoLieuThuc=new HashMap<>();for(var thucTe:actualQuantities)cacSoLieuThuc.put(createKhoaMatHangVaTuTruc(thucTe.idMatHang(),thucTe.idTuTruc()),thucTe);
            if(cacSoLieuThuc.size()!=cacDinhNghia.size()||cacDinhNghia.stream().anyMatch(d->!cacSoLieuThuc.containsKey(createKhoaMatHangVaTuTruc(d.itemId(),d.cabinetId()))))
                return KetQua.failure("ACTUAL_REQUIRED","Nhập lượng thực tế cho từng vật tư trong định mức trước khi lưu kết quả.");
            String giaiDoan=cacDinhNghia.get(0).stage();long phienBanCauHinh=cacDinhNghia.stream().mapToLong(DefinitionLine::version).max().orElse(0);
            long maSuKien=addPhieuTieuHao(c,serviceOrderId,chiDinh,context,operationKey,phienBanCauHinh,giaiDoan,"PENDING",reason);
            List<UsageLine> cacDongChiTiet=new ArrayList<>();
            for(var def:cacDinhNghia){var dauVao=cacSoLieuThuc.get(createKhoaMatHangVaTuTruc(def.itemId(),def.cabinetId()));
                try(var lenhTruyVan=c.prepareStatement("INSERT INTO dbo.TuTrucTieuHaoDong(maTieuHao,maKho,maItem,soLuongDinhMuc,soLuongThucTe,donVi,basis,trangThai) OUTPUT INSERTED.id VALUES(?,?,?,?,?,?,?,'PENDING')")){
                    lenhTruyVan.setLong(1,maSuKien);lenhTruyVan.setInt(2,def.cabinetId());lenhTruyVan.setInt(3,def.itemId());lenhTruyVan.setBigDecimal(4,def.standard());lenhTruyVan.setBigDecimal(5,dauVao.soLuong());lenhTruyVan.setString(6,def.unit());lenhTruyVan.setString(7,def.basis());try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){ketQuaTruyVan.next();cacDongChiTiet.add(new UsageLine(ketQuaTruyVan.getLong(1),def,dauVao.soLuong()));}}
            }
            Map<Long,List<Batch>> cacPhanBo=new LinkedHashMap<>();List<String> cacKhoanThieu=new ArrayList<>();
            for(var dongChiTiet:cacDongChiTiet){List<Batch> cacLo=new ArrayList<>();BigDecimal remaining=dongChiTiet.actual();BigDecimal khaDung=BigDecimal.ZERO;
                if(remaining.signum()>0)try(var lenhTruyVan=c.prepareStatement("SELECT t.id,t.soLuongTon,t.giaNhap FROM dbo.TonKho t WITH(UPDLOCK,HOLDLOCK) JOIN dbo.Kho k ON k.id=t.maKho JOIN dbo.Item i ON i.id=t.maItem WHERE t.maKho=? AND t.maItem=? AND k.maCoSo=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG' AND k.loaiKho LIKE 'TU[_]TRUC%' AND i.isDeleted=0 AND i.hoatDong=1 AND t.isDeleted=0 AND t.hanSuDung>=CAST(GETDATE() AS DATE) AND t.soLuongTon>0 ORDER BY t.hanSuDung,t.id")){
                    lenhTruyVan.setInt(1,dongChiTiet.definition().cabinetId());lenhTruyVan.setInt(2,dongChiTiet.definition().itemId());lenhTruyVan.setInt(3,context.idCoSo());try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next()&&remaining.signum()>0){BigDecimal loSoLuong=ketQuaTruyVan.getBigDecimal(2);khaDung=khaDung.add(loSoLuong);BigDecimal lay=remaining.min(loSoLuong);cacLo.add(new Batch(ketQuaTruyVan.getInt(1),lay,loSoLuong,ketQuaTruyVan.getBigDecimal(3)));remaining=remaining.subtract(lay);}}}
                if(remaining.signum()>0){
                    var def=dongChiTiet.definition();
                    cacKhoanThieu.add("- "+def.name()+" ("+def.code()+"): cần "+dongChiTiet.actual().stripTrailingZeros().toPlainString()
                            +" "+def.unit()+", tủ trực còn "+khaDung.stripTrailingZeros().toPlainString()+" "+def.unit());
                }
                cacPhanBo.put(dongChiTiet.id(),cacLo);
            }
            if(!cacKhoanThieu.isEmpty()){
                return KetQua.failure("INSUFFICIENT_CABINET_STOCK",
                        "Tủ trực hết vật tư/hóa chất, không thể thực hiện và trả kết quả:\n"
                                + String.join("\n", cacKhoanThieu)
                                + "\nVui lòng bổ sung tồn kho tủ trực trước khi tiếp tục.");
            }
            int daGhiSo=0;String ma="TH-"+maSuKien;
            for(var dongChiTiet:cacDongChiTiet){for(var lo:cacPhanBo.get(dongChiTiet.id())){
                BigDecimal sau=lo.before().subtract(lo.quantity());
                try(var up=c.prepareStatement("UPDATE dbo.TonKho SET soLuongTon=?,version=version+1,updatedAt=SYSUTCDATETIME(),updatedBy=? WHERE id=? AND soLuongTon>=? AND isDeleted=0")){
                    up.setBigDecimal(1,sau);up.setInt(2,context.idNhanVien());up.setInt(3,lo.id());up.setBigDecimal(4,lo.quantity());if(up.executeUpdate()!=1)throw new SQLException("Stock changed during consumption posting");}
                try(var giaoDich=c.prepareStatement("INSERT INTO dbo.InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,maChungTu,createdBy) VALUES(?,?,?,'TU_TRUC_TIEU_HAO',?,?,?,?,?)")){
                    giaoDich.setInt(1,dongChiTiet.definition().cabinetId());giaoDich.setInt(2,dongChiTiet.definition().itemId());giaoDich.setInt(3,lo.id());giaoDich.setBigDecimal(4,lo.quantity().negate());giaoDich.setBigDecimal(5,lo.before());giaoDich.setBigDecimal(6,sau);giaoDich.setString(7,ma);giaoDich.setInt(8,context.idNhanVien());giaoDich.executeUpdate();}
                try(var al=c.prepareStatement("INSERT INTO dbo.TuTrucTieuHaoLo(maDong,maTonKho,soLuong,donGia) VALUES(?,?,?,?)")){
                    al.setLong(1,dongChiTiet.id());al.setInt(2,lo.id());al.setBigDecimal(3,lo.quantity());al.setBigDecimal(4,lo.price());al.executeUpdate();}
            }if(dongChiTiet.actual().signum()>0)daGhiSo++;try(var up=c.prepareStatement("UPDATE dbo.TuTrucTieuHaoDong SET trangThai='POSTED' WHERE id=?")){up.setLong(1,dongChiTiet.id());up.executeUpdate();}}
            try(var up=c.prepareStatement("UPDATE dbo.TuTrucTieuHao SET trangThai='POSTED' WHERE id=? AND trangThai='PENDING'")){up.setLong(1,maSuKien);up.executeUpdate();}
            try(var nhuCau=c.prepareStatement("INSERT INTO dbo.TuTrucNhuCauBu(maTieuHaoDong,maCoSo,maKhoa,maKho,maItem,soLuongCoTheBu) SELECT d.id,h.maCoSo,h.maKhoa,d.maKho,d.maItem,d.soLuongThucTe FROM dbo.TuTrucTieuHaoDong d JOIN dbo.TuTrucTieuHao h ON h.id=d.maTieuHao WHERE h.id=? AND d.soLuongThucTe>0 AND NOT EXISTS(SELECT 1 FROM dbo.TuTrucNhuCauBu n WHERE n.maTieuHaoDong=d.id)")){nhuCau.setLong(1,maSuKien);nhuCau.executeUpdate();}
            recordKiemToan(context,serviceOrderId,KiemToanHanhDongMa.SERVICE_CONSUMPTION_POSTED);
            return KetQua.success(new BienNhan(maSuKien,"POSTED",daGhiSo));
        }catch(SQLException ex){throw new IllegalStateException("Không ghi được tiêu hao vật tư tủ trực.",ex);}});
    }
    @Override public List<ChoXuLy> getDanhSachTieuHaoDangChoXuLy(PhanQuyenNguCanh context){
        if(!hasQuyenGhiNhanTieuHao(context))return List.of();
        boolean laQuanTriVien=phanQuyenThanhVien.getPhamViDuLieu(context,"KHO",HanhDongQuyen.XEM).filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO::equals).isPresent();
        String sql="SELECT id,maChiDinhDichVu,maDichVu,trangThai,reason FROM dbo.TuTrucTieuHao WHERE maCoSo=?"+(laQuanTriVien?"":" AND maKhoa=?")+" AND trangThai='PENDING' ORDER BY executedAt,id";
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){lenhTruyVan.setInt(1,context.idCoSo());if(!laQuanTriVien)lenhTruyVan.setInt(2,context.idKhoa());List<ChoXuLy> cacDong=new ArrayList<>();try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next())cacDong.add(new ChoXuLy(ketQuaTruyVan.getLong(1),ketQuaTruyVan.getInt(2),ketQuaTruyVan.getInt(3),ketQuaTruyVan.getString(4),ketQuaTruyVan.getString(5)));}return List.copyOf(cacDong);}
        catch(SQLException ex){throw new IllegalStateException("Không tải được tiêu hao đang chờ.",ex);}
    }
    @Override public KetQua<BienNhan> xuLyLaiTieuHaoDangCho(PhanQuyenNguCanh context,long eventId){
        if(!hasQuyenGhiNhanTieuHao(context))return KetQua.failure("FORBIDDEN","Phiên hiện tại không có quyền xử lý tiêu hao đang chờ.");
        if(eventId<=0)return KetQua.failure("INVALID","Mã tiêu hao không hợp lệ.");
        boolean laQuanTriVien=phanQuyenThanhVien.getPhamViDuLieu(context,"KHO",HanhDongQuyen.XEM).filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO::equals).isPresent();
        return quanLyGiaoDichThanhVien.inTransaction(()->{try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire()){
            Connection c=phienMuonKetNoi.connection();String trangThai2;int maChiDinh,suKienKhoa;
            String sqlKhoa="SELECT trangThai,maChiDinhDichVu,maKhoa FROM dbo.TuTrucTieuHao WITH(UPDLOCK,HOLDLOCK) WHERE id=? AND maCoSo=?"+(laQuanTriVien?"":" AND maKhoa=?");
            try(var khoa2=c.prepareStatement(sqlKhoa)){
                khoa2.setLong(1,eventId);khoa2.setInt(2,context.idCoSo());if(!laQuanTriVien)khoa2.setInt(3,context.idKhoa());try(var ketQuaTruyVan=khoa2.executeQuery()){if(!ketQuaTruyVan.next())return KetQua.failure("NOT_FOUND","Không tìm thấy tiêu hao trong khoa/phòng hiện tại.");trangThai2=ketQuaTruyVan.getString(1);maChiDinh=ketQuaTruyVan.getInt(2);suKienKhoa=ketQuaTruyVan.getInt(3);}}
            if("POSTED".equals(trangThai2))return KetQua.success(new BienNhan(eventId,trangThai2,demDongDaGhiSo(c,eventId)));
            if(!"PENDING".equals(trangThai2))return KetQua.failure("STATE","Tiêu hao không ở trạng thái chờ xử lý.");
            List<UsageLine> cacDongChiTiet=new ArrayList<>();
            try(var lenhTruyVan=c.prepareStatement("SELECT id,maKho,maItem,soLuongDinhMuc,donVi,basis,soLuongThucTe FROM dbo.TuTrucTieuHaoDong WHERE maTieuHao=? ORDER BY maKho,maItem")){
                lenhTruyVan.setLong(1,eventId);try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next()){DefinitionLine d=new DefinitionLine(ketQuaTruyVan.getInt(3),ketQuaTruyVan.getInt(2),"","",ketQuaTruyVan.getString(5),ketQuaTruyVan.getBigDecimal(4),ketQuaTruyVan.getString(6),"RESULT",0,false);cacDongChiTiet.add(new UsageLine(ketQuaTruyVan.getLong(1),d,ketQuaTruyVan.getBigDecimal(7)));}}}
            Map<Long,List<Batch>> cacPhanBo=new LinkedHashMap<>();boolean du=true;
            for(var dongChiTiet:cacDongChiTiet){List<Batch> cacLo=new ArrayList<>();BigDecimal remaining=dongChiTiet.actual();
                if(remaining.signum()>0)try(var lenhTruyVan=c.prepareStatement("SELECT t.id,t.soLuongTon,t.giaNhap FROM dbo.TonKho t WITH(UPDLOCK,HOLDLOCK) JOIN dbo.Item i ON i.id=t.maItem JOIN dbo.TuTrucKhoKhoa m ON m.maKho=t.maKho AND m.maCoSo=? AND m.maKhoa=? WHERE t.maKho=? AND t.maItem=? AND i.isDeleted=0 AND i.hoatDong=1 AND t.isDeleted=0 AND t.hanSuDung>=CAST(GETDATE() AS DATE) AND t.soLuongTon>0 ORDER BY t.hanSuDung,t.id")){
                    lenhTruyVan.setInt(1,context.idCoSo());lenhTruyVan.setInt(2,suKienKhoa);lenhTruyVan.setInt(3,dongChiTiet.definition().cabinetId());lenhTruyVan.setInt(4,dongChiTiet.definition().itemId());try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next()&&remaining.signum()>0){BigDecimal lay=remaining.min(ketQuaTruyVan.getBigDecimal(2));cacLo.add(new Batch(ketQuaTruyVan.getInt(1),lay,ketQuaTruyVan.getBigDecimal(2),ketQuaTruyVan.getBigDecimal(3)));remaining=remaining.subtract(lay);}}}
                if(remaining.signum()>0)du=false;cacPhanBo.put(dongChiTiet.id(),cacLo);
            }
            if(!du)return KetQua.success(new BienNhan(eventId,"PENDING",0));
            String ma="TH-"+eventId;int daGhiSo=0;
            for(var dongChiTiet:cacDongChiTiet){for(var lo:cacPhanBo.get(dongChiTiet.id())){
                BigDecimal sau=lo.before().subtract(lo.quantity());
                try(var up=c.prepareStatement("UPDATE dbo.TonKho SET soLuongTon=?,version=version+1,updatedAt=SYSUTCDATETIME(),updatedBy=? WHERE id=? AND soLuongTon>=? AND isDeleted=0")){
                    up.setBigDecimal(1,sau);up.setInt(2,context.idNhanVien());up.setInt(3,lo.id());up.setBigDecimal(4,lo.quantity());if(up.executeUpdate()!=1)throw new SQLException("Stock changed while retrying pending consumption");}
                try(var giaoDich=c.prepareStatement("INSERT INTO dbo.InventoryTransaction(maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,tonTruocKhiThayDoi,tonSauKhiThayDoi,maChungTu,createdBy) VALUES(?,?,?,'TU_TRUC_TIEU_HAO',?,?,?,?,?)")){
                    giaoDich.setInt(1,dongChiTiet.definition().cabinetId());giaoDich.setInt(2,dongChiTiet.definition().itemId());giaoDich.setInt(3,lo.id());giaoDich.setBigDecimal(4,lo.quantity().negate());giaoDich.setBigDecimal(5,lo.before());giaoDich.setBigDecimal(6,sau);giaoDich.setString(7,ma);giaoDich.setInt(8,context.idNhanVien());giaoDich.executeUpdate();}
                try(var al=c.prepareStatement("INSERT INTO dbo.TuTrucTieuHaoLo(maDong,maTonKho,soLuong,donGia) VALUES(?,?,?,?)")){
                    al.setLong(1,dongChiTiet.id());al.setInt(2,lo.id());al.setBigDecimal(3,lo.quantity());al.setBigDecimal(4,lo.price());al.executeUpdate();}
            }if(dongChiTiet.actual().signum()>0)daGhiSo++;try(var up=c.prepareStatement("UPDATE dbo.TuTrucTieuHaoDong SET trangThai='POSTED' WHERE id=? AND trangThai='PENDING'")){up.setLong(1,dongChiTiet.id());up.executeUpdate();}}
            try(var up=c.prepareStatement("UPDATE dbo.TuTrucTieuHao SET trangThai='POSTED' WHERE id=? AND trangThai='PENDING'")){up.setLong(1,eventId);if(up.executeUpdate()!=1)return KetQua.failure("CONFLICT","Tiêu hao đã được xử lý bởi người khác.");}
            addDongNhuCauTieuHao(c,eventId);recordKiemToan(context,maChiDinh,KiemToanHanhDongMa.SERVICE_CONSUMPTION_POSTED);
            return KetQua.success(new BienNhan(eventId,"POSTED",daGhiSo));
        }catch(SQLException ex){throw new IllegalStateException("Không thể thử ghi sổ tiêu hao đang chờ.",ex);}});
    }
    private static void addDongNhuCauTieuHao(Connection c,long eventId)throws SQLException{
        try(var nhuCau=c.prepareStatement("INSERT INTO dbo.TuTrucNhuCauBu(maTieuHaoDong,maCoSo,maKhoa,maKho,maItem,soLuongCoTheBu) SELECT d.id,h.maCoSo,h.maKhoa,d.maKho,d.maItem,d.soLuongThucTe FROM dbo.TuTrucTieuHaoDong d JOIN dbo.TuTrucTieuHao h ON h.id=d.maTieuHao WHERE h.id=? AND d.soLuongThucTe>0 AND NOT EXISTS(SELECT 1 FROM dbo.TuTrucNhuCauBu n WHERE n.maTieuHaoDong=d.id)")){nhuCau.setLong(1,eventId);nhuCau.executeUpdate();}
    }
    @Override public List<BaoCaoDong> getBaoCaoTieuHaoDichVu(PhanQuyenNguCanh context,java.time.LocalDateTime from,java.time.LocalDateTime until){
        if(!hasQuyenXem(context))return List.of();if(from==null||until==null||!from.isBefore(until))throw new IllegalArgumentException("Khoảng báo cáo không hợp lệ.");
        boolean laQuanTriVien=phanQuyenThanhVien.getPhamViDuLieu(context,"KHO",HanhDongQuyen.XEM).filter(vn.clinicmanagement.domain.common.enums.PhamViDuLieu.CO_SO::equals).isPresent();
        String sql="SELECT h.executedAt,o.id,s.maDichVu,s.tenDichVu,d.maItem,i.maItem,i.tenItem,d.donVi,k.tenKho,d.soLuongThucTe,ISNULL(SUM(a.soLuong),0),h.trangThai,d.soLuongDinhMuc "
                +"FROM dbo.TuTrucTieuHao h JOIN dbo.ChiDinhDichVu o ON o.id=h.maChiDinhDichVu JOIN dbo.DanhMucDichVu s ON s.id=h.maDichVu "
                +"JOIN dbo.TuTrucTieuHaoDong d ON d.maTieuHao=h.id JOIN dbo.Item i ON i.id=d.maItem JOIN dbo.Kho k ON k.id=d.maKho "
                +"LEFT JOIN dbo.TuTrucTieuHaoLo a ON a.maDong=d.id WHERE h.maCoSo=?"+(laQuanTriVien?"":" AND h.maKhoa=?")+" AND h.executedAt>=? AND h.executedAt<? "
                +"GROUP BY h.executedAt,o.id,s.maDichVu,s.tenDichVu,d.maItem,i.maItem,i.tenItem,d.donVi,k.tenKho,d.soLuongThucTe,h.trangThai,d.soLuongDinhMuc ORDER BY h.executedAt,o.id,k.tenKho,i.tenItem";
        try(var phienMuonKetNoi=nguonKetNoiThanhVien.acquire();var lenhTruyVan=phienMuonKetNoi.connection().prepareStatement(sql)){int idx=1;lenhTruyVan.setInt(idx++,context.idCoSo());if(!laQuanTriVien)lenhTruyVan.setInt(idx++,context.idKhoa());lenhTruyVan.setTimestamp(idx++,Timestamp.valueOf(from));lenhTruyVan.setTimestamp(idx,Timestamp.valueOf(until));List<BaoCaoDong> cacDong=new ArrayList<>();try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next())cacDong.add(new BaoCaoDong(ketQuaTruyVan.getTimestamp(1).toLocalDateTime(),ketQuaTruyVan.getInt(2),ketQuaTruyVan.getString(3),ketQuaTruyVan.getString(4),ketQuaTruyVan.getInt(5),ketQuaTruyVan.getString(6),ketQuaTruyVan.getString(7),ketQuaTruyVan.getString(8),ketQuaTruyVan.getString(9),ketQuaTruyVan.getBigDecimal(10),ketQuaTruyVan.getBigDecimal(11),ketQuaTruyVan.getString(12),ketQuaTruyVan.getBigDecimal(13)));}return List.copyOf(cacDong);}
        catch(SQLException ex){throw new IllegalStateException("Không truy vấn được báo cáo tiêu hao dịch vụ.",ex);}
    }
    private boolean hasQuyenGhiNhanTieuHao(PhanQuyenNguCanh context){return hasQuyenThaoTacTieuHao(context,HanhDongQuyen.GHI_NHAN_TIEU_HAO);}
    private boolean hasQuyenXem(PhanQuyenNguCanh context){return hasQuyenThaoTacTieuHao(context,HanhDongQuyen.XEM);}
    private boolean hasQuyenThaoTacTieuHao(PhanQuyenNguCanh context,HanhDongQuyen action){return context!=null&&context.isValid()&&phanQuyenThanhVien.getPhamViDuLieu(context,"KHO",action).isPresent();}
    private record Order(int serviceId,int departmentId){}
    private record DefinitionLine(int itemId,int cabinetId,String code,String name,String unit,BigDecimal standard,String basis,String stage,long version,boolean rounding){}
    private record UsageLine(long id,DefinitionLine definition,BigDecimal actual){}
    private record Batch(int id,BigDecimal quantity,BigDecimal before,BigDecimal price){}
    private record Existing(long id,String status){}
    private static Order getChiDinhTieuHao(Connection c,PhanQuyenNguCanh ctx,int id)throws SQLException{
        boolean toanCoSo="ADMIN".equals(ctx.maVaiTro());
        String daXacDinhKhoa = "COALESCE(p.maKhoa, CASE WHEN dv.loaiDichVu IN ('XET_NGHIEM','CHAN_DOAN_HINH_ANH') "
                + "THEN (SELECT TOP 1 m.maKhoa FROM dbo.TuTrucKhoKhoa m JOIN dbo.Kho w ON w.id=m.maKho "
                + "WHERE m.maCoSo=l.maCoSo AND w.loaiKho='TU_TRUC_CLS' AND w.isDeleted=0 ORDER BY m.maKhoa) END, l.maKhoa)";
        String sql="SELECT o.maDichVu,"+daXacDinhKhoa+" FROM dbo.ChiDinhDichVu o "
                +"JOIN dbo.LuotKham l ON l.id=o.maLuotKham "
                +"JOIN dbo.DanhMucDichVu dv ON dv.id=o.maDichVu "
                +"LEFT JOIN dbo.PhongKham p ON p.id=o.maPhongThucHien WHERE o.id=? AND l.maCoSo=? "
                +(toanCoSo ? "" : "DOCTOR".equals(ctx.maVaiTro()) ? "AND l.maBacSi=? " : "AND "+daXacDinhKhoa+"=? ")
                +"AND (p.id IS NULL OR EXISTS(SELECT 1 FROM dbo.Khoa k WHERE k.id=p.maKhoa AND k.maCoSo=?)) AND o.isDeleted=0";
        try(var lenhTruyVan=c.prepareStatement(sql)){
            int idx=1;
            lenhTruyVan.setInt(idx++,id);lenhTruyVan.setInt(idx++,ctx.idCoSo());
            if(!toanCoSo)lenhTruyVan.setInt(idx++,"DOCTOR".equals(ctx.maVaiTro())?ctx.idNhanVien():ctx.idKhoa());
            lenhTruyVan.setInt(idx,ctx.idCoSo());
            try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){return ketQuaTruyVan.next()?new Order(ketQuaTruyVan.getInt(1),ketQuaTruyVan.getInt(2)):null;}}
    }
    private static List<DefinitionLine> getDinhMucTieuHao(Connection c,Order order,PhanQuyenNguCanh ctx)throws SQLException{
        int dichKhoa=order.departmentId();
        List<DefinitionLine> heThong=getDinhMucTieuHaoHeThong(c,order.serviceId(),ctx.idCoSo(),dichKhoa);
        if(heThong!=null)return heThong;
        String sql="SELECT d.maItem,h.maKho,i.maItem,i.tenItem,d.donVi,d.soLuongDinhMuc,d.basis,h.stage,h.version,h.rounding FROM dbo.DichVuVatTuHaoPhi h JOIN dbo.DichVuVatTuHaoPhiDong d ON d.maCauHinh=h.id JOIN dbo.Item i ON i.id=d.maItem JOIN dbo.TuTrucKhoKhoa m ON m.maKho=h.maKho AND m.maCoSo=h.maCoSo AND m.maKhoa=h.maKhoa WHERE h.maDichVu=? AND h.maCoSo=? AND h.maKhoa=? AND m.maKhoa=? ORDER BY h.maKho,d.id";
        List<DefinitionLine> ketQua=new ArrayList<>();try(var lenhTruyVan=c.prepareStatement(sql)){lenhTruyVan.setInt(1,order.serviceId());lenhTruyVan.setInt(2,ctx.idCoSo());lenhTruyVan.setInt(3,order.departmentId());lenhTruyVan.setInt(4,dichKhoa);try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next())ketQua.add(new DefinitionLine(ketQuaTruyVan.getInt(1),ketQuaTruyVan.getInt(2),ketQuaTruyVan.getString(3),ketQuaTruyVan.getString(4),ketQuaTruyVan.getString(5),ketQuaTruyVan.getBigDecimal(6),ketQuaTruyVan.getString(7),ketQuaTruyVan.getString(8),ketQuaTruyVan.getLong(9),ketQuaTruyVan.getBoolean(10)));}}return ketQua;
    }
    /** System settings carry item quantities only. Resolve the issuing cabinet at execution time. */
    private static List<DefinitionLine> getDinhMucTieuHaoHeThong(Connection c,int serviceId,int facilityId,int departmentId)throws SQLException{
        String encoded=null;long phienBan=0;
        try(var lenhTruyVan=c.prepareStatement("SELECT c.giaTriXml,d.version FROM dbo.DichVuCauHinh c JOIN dbo.DanhMucDichVu d ON d.id=c.maDichVu WHERE c.maDichVu=? AND d.isDeleted=0")){
            lenhTruyVan.setInt(1,serviceId);try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){if(ketQuaTruyVan.next()){
                encoded=DichVuCauHinhRepository.decode(ketQuaTruyVan.getString(1)).get("consumedMaterialsDefinition");phienBan=ketQuaTruyVan.getLong(2);
            }}
        }
        if(encoded==null||encoded.isBlank())return null;
        var dinhNghia=VatTuHaoPhiCauHinh.readCauHinhVatTuHaoPhi(encoded);
        if(!dinhNghia.isCauHinhCapHeThong())return null;
        List<DefinitionLine> ketQua=new ArrayList<>();
        String sqlTuTruc="SELECT TOP 1 k.id FROM dbo.Kho k JOIN dbo.TuTrucKhoKhoa m ON m.maKho=k.id AND m.maCoSo=k.maCoSo "
                +"WHERE m.maCoSo=? AND m.maKhoa=? AND k.isDeleted=0 AND k.trangThai='HOAT_DONG' AND k.loaiKho LIKE 'TU[_]TRUC%' "
                +"ORDER BY CASE WHEN EXISTS(SELECT 1 FROM dbo.TonKho t WHERE t.maKho=k.id AND t.maItem=? AND t.isDeleted=0 AND t.soLuongTon>0 AND t.hanSuDung>=CAST(GETDATE() AS DATE)) THEN 0 ELSE 1 END,k.id";
        for(var dongChiTiet:dinhNghia.cacDong()){
            int tuTruc;
            try(var lenhTruyVan=c.prepareStatement(sqlTuTruc)){
                lenhTruyVan.setInt(1,facilityId);lenhTruyVan.setInt(2,departmentId);lenhTruyVan.setInt(3,dongChiTiet.idMatHang());
                try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){
                    if(!ketQuaTruyVan.next())throw new IllegalStateException("Khoa thực hiện chưa có tủ trực để ghi nhận tiêu hao vật tư / hóa chất.");
                    tuTruc=ketQuaTruyVan.getInt(1);
                }
            }
            ketQua.add(new DefinitionLine(dongChiTiet.idMatHang(),tuTruc,dongChiTiet.ma(),dongChiTiet.ten(),dongChiTiet.donVi(),dongChiTiet.soLuong(),"PER_EXECUTION",dinhNghia.giaiDoan().name(),phienBan,dinhNghia.lamTron()));
        }
        return ketQua;
    }
    private static long addPhieuTieuHao(Connection c,int orderId,Order order,PhanQuyenNguCanh ctx,UUID key,Long configVersion,String stage,String status,String reason)throws SQLException{
        try(var lenhTruyVan=c.prepareStatement("INSERT INTO dbo.TuTrucTieuHao(maChiDinhDichVu,operationKey,maDichVu,maCoSo,maKhoa,configVersion,triggerStage,trangThai,createdBy,reason) OUTPUT INSERTED.id VALUES(?,?,?,?,?,?,?,?,?,?)")){
            lenhTruyVan.setInt(1,orderId);lenhTruyVan.setObject(2,key);lenhTruyVan.setInt(3,order.serviceId());lenhTruyVan.setInt(4,ctx.idCoSo());lenhTruyVan.setInt(5,order.departmentId());
            if(configVersion==null)lenhTruyVan.setNull(6,Types.BIGINT);else lenhTruyVan.setLong(6,configVersion);lenhTruyVan.setString(7,stage);lenhTruyVan.setString(8,status);lenhTruyVan.setInt(9,ctx.idNhanVien());lenhTruyVan.setString(10,reason);
            try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){if(!ketQuaTruyVan.next())throw new SQLException("Missing consumption event ID");return ketQuaTruyVan.getLong(1);}
        }
    }
    private static Existing findBanGhiHienCo(Connection c,int orderId)throws SQLException{
        try(var lenhTruyVan=c.prepareStatement("SELECT id,trangThai FROM dbo.TuTrucTieuHao WHERE maChiDinhDichVu=?")){lenhTruyVan.setInt(1,orderId);try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){return ketQuaTruyVan.next()?new Existing(ketQuaTruyVan.getLong(1),ketQuaTruyVan.getString(2)):null;}}
    }
    private static boolean hasCungCacDongTieuHao(Connection c,long event,List<SoLuongThucTe> actual)throws SQLException{
        Map<String,BigDecimal> stored=new HashMap<>();try(var lenhTruyVan=c.prepareStatement("SELECT maItem,maKho,soLuongThucTe FROM dbo.TuTrucTieuHaoDong WHERE maTieuHao=?")){lenhTruyVan.setLong(1,event);try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){while(ketQuaTruyVan.next())stored.put(createKhoaMatHangVaTuTruc(ketQuaTruyVan.getInt(1),ketQuaTruyVan.getInt(2)),ketQuaTruyVan.getBigDecimal(3));}}
        if(stored.size()!=actual.size())return false;return actual.stream().allMatch(a->stored.containsKey(createKhoaMatHangVaTuTruc(a.idMatHang(),a.idTuTruc()))&&stored.get(createKhoaMatHangVaTuTruc(a.idMatHang(),a.idTuTruc())).compareTo(a.soLuong())==0);
    }
    private static int demDongDaGhiSo(Connection c,long event)throws SQLException{try(var lenhTruyVan=c.prepareStatement("SELECT COUNT(*) FROM dbo.TuTrucTieuHaoDong WHERE maTieuHao=? AND trangThai='POSTED' AND soLuongThucTe>0")){lenhTruyVan.setLong(1,event);try(var ketQuaTruyVan=lenhTruyVan.executeQuery()){ketQuaTruyVan.next();return ketQuaTruyVan.getInt(1);}}}
    // Ghep ma mat hang va ma tu truc de doi chieu so luong tieu hao
    private static String createKhoaMatHangVaTuTruc(int item,int cabinet){return item+":"+cabinet;}
    private void recordKiemToan(PhanQuyenNguCanh ctx,int orderId,KiemToanHanhDongMa action){kiemToanThanhVien.recordTrongGiaoDichHienTai(new HeThongKiemToanNhapLieu(ctx.idNhanVien(),ctx.idVaiTro(),ctx.maVaiTro(),ctx.idCoSo(),ctx.idKhoa(),action,KiemToanTaiNguyenLoai.SERVICE_CONSUMPTION,orderId,KiemToanKetQua.SUCCESS,null,Instant.now(),null,ctx.idPhien()));}
}

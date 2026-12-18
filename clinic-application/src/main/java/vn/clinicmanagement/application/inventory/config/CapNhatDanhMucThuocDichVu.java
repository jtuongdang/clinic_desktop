package vn.clinicmanagement.application.inventory.config;

import vn.clinicmanagement.application.inventory.ports.NhaThuocDanhSachReadConnection;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.application.common.KetQua;
import java.util.*;
/** Kiểm tra quyền, phạm vi và giới hạn dữ liệu trước khi lưu thông tin danh mục bổ sung. */
public final class CapNhatDanhMucThuocDichVu {
 private final NhaThuocDanhSachReadConnection khoLuuTruThanhVien;
 public CapNhatDanhMucThuocDichVu(NhaThuocDanhSachReadConnection repository){this.khoLuuTruThanhVien=Objects.requireNonNull(repository);}
 public KetQua<Void> capNhatDanhMucThuocDichVu(NhaThuocDanhSachReadConnection.Thuoc drug,Integer warehouseId,PhanQuyenNguCanh auth){
  if(auth==null||!auth.isValid()||!Set.of("ADMIN","PHARMACIST").contains(auth.maVaiTro()))return KetQua.failure("AUTH_ACCESS_DENIED","Không có quyền cập nhật danh mục thuốc.");
  if(drug==null||drug.id()<=0||drug.phienBan()<0)return KetQua.failure("INVALID_DRUG","Thuốc không hợp lệ.");
  for(String truong:new String[]{drug.maTuongDuong(),drug.nhom(),drug.nongDo(),drug.theTich(),drug.maTruyenThong()})if(truong!=null&&truong.length()>100)return KetQua.failure("INVALID_FIELD","Thông tin bổ sung không được vượt quá 100 ký tự.");
  try{khoLuuTruThanhVien.luuThongTinThuoc(drug,auth.idCoSo(),warehouseId,auth.idNhanVien());return KetQua.success(null);}
  catch(IllegalStateException ex){return KetQua.failure("SAVE_FAILED",ex.getMessage());}
 }
}

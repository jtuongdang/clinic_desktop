package vn.clinicmanagement.application.hr;
import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.hr.authorization.KhoDuLieuNhanSuPhanQuyen;
import vn.clinicmanagement.application.testing.PhanQuyenTestFixture;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class KhoDuLieuNhanSuPhanQuyenTest extends NhanSuHandlerTestHoTro {
 @Test void requiresCurrentSessionAndExplicitPersonnelGrant() {
  var current=new java.util.concurrent.atomic.AtomicReference<vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh>();
  var authorization=new KhoDuLieuNhanSuPhanQuyen(cacNhanVienThanhVien,PhanQuyenTestFixture.dichVu(),current::get);
  assertFalse(authorization.hasQuyenQuanLyNhanSu(1));
  current.set(PhanQuyenTestFixture.nguCanh(1,1,"ADMIN",1,1,UUID.randomUUID()));
  assertTrue(authorization.hasQuyenQuanLyNhanSu(1));
  assertFalse(authorization.hasQuyenQuanLyNhanSu(2));
  current.set(PhanQuyenTestFixture.nguCanh(2,2,"HR_ADMIN",1,1,UUID.randomUUID()));
  assertTrue(authorization.hasQuyenQuanLyNhanSu(2));
  current.set(PhanQuyenTestFixture.nguCanh(3,3,"DOCTOR",1,1,UUID.randomUUID()));
  assertFalse(authorization.hasQuyenQuanLyNhanSu(3));
  assertFalse(new KhoDuLieuNhanSuPhanQuyen(cacNhanVienThanhVien).hasQuyenQuanLyNhanSu(1));
 }
}

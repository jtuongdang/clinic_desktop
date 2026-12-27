package vn.clinicmanagement.desktop.modules.reception.dangky;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.application.audit.model.KiemToanTacNhanNguCanh;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;
import vn.clinicmanagement.domain.facility.PhongKham;
import vn.clinicmanagement.domain.service.DanhMucDichVu;
import vn.clinicmanagement.domain.common.enums.LoaiDichVu;
import javax.swing.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Kiểm tra thông báo gắn với đúng ô, và danh mục chưa tải không tạo được lệnh lưu. */
class DangKyKhamNhapLieuTest {
    private static final UUID PHIEN=UUID.randomUUID();
    private static final PhanQuyenNguCanh XAC_THUC=new PhanQuyenNguCanh(1,2,"RECEPTIONIST",3,4,PHIEN);
    private static final KiemToanTacNhanNguCanh KIEM_TOAN=new KiemToanTacNhanNguCanh(1,2,"RECEPTIONIST",3,4,"TEST",UUID.randomUUID());

    @Test void thieuHoTenNgaySinhVaNgayKhongTonTaiChiDungO() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var bangDieuKhien=validForm();
            text(bangDieuKhien,"txtTiepDonDangKyKhamBenhHoTen").setText(""); expect(bangDieuKhien,"họ và tên",text(bangDieuKhien,"txtTiepDonDangKyKhamBenhHoTen"));
            text(bangDieuKhien,"txtTiepDonDangKyKhamBenhHoTen").setText("Nguyễn Văn An");
            text(bangDieuKhien,"txtTiepDonDangKyKhamBenhThang").setText(""); expect(bangDieuKhien,"đủ ngày, tháng và năm",text(bangDieuKhien,"txtTiepDonDangKyKhamBenhThang"));
            text(bangDieuKhien,"txtTiepDonDangKyKhamBenhNgay").setText("31");text(bangDieuKhien,"txtTiepDonDangKyKhamBenhThang").setText("02");expect(bangDieuKhien,"Ngày sinh không hợp lệ",text(bangDieuKhien,"txtTiepDonDangKyKhamBenhNgay"));
        });
    }
    @Test void danhMucChuaTaiDangTaiTrongVaLuaChonSaiDeuChan() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var bangDieuKhien=validForm();
            bangDieuKhien.beginClinicalServiceLoad();expect(bangDieuKhien,"danh mục dịch vụ",bangDieuKhien.getChooserService().getTextField());
            assertEquals("Khám kiểm thử",bangDieuKhien.getChooserService().getText());
            bangDieuKhien.setClinicalServices(List.of(service()));assertEquals(11,bangDieuKhien.toRegisterCommand(XAC_THUC,KIEM_TOAN).idDichVu());
            bangDieuKhien.setClinicalServices(List.of());expect(bangDieuKhien,"danh mục dịch vụ",bangDieuKhien.getChooserService().getTextField());
            bangDieuKhien.setClinicalServices(List.of(service()));bangDieuKhien.getChooserService().setText("");expect(bangDieuKhien,"chọn dịch vụ",bangDieuKhien.getChooserService().getTextField());
            bangDieuKhien.getChooserService().setText("Dịch vụ không tồn tại");expect(bangDieuKhien,"không có trong danh mục",bangDieuKhien.getChooserService().getTextField());
        });
    }
    @Test void loiDienThoaiNgayGiayToVaPhongKhamDuocChiRo() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var bangDieuKhien=validForm();text(bangDieuKhien,"txtTiepDonDangKyKhamBenhDienThoai").setText("123");
            var loi=expect(bangDieuKhien,"Số điện thoại",text(bangDieuKhien,"txtTiepDonDangKyKhamBenhDienThoai"));
            loi.focusInput();assertEquals("error",loi.getInput().getClientProperty("JComponent.outline"));
            text(bangDieuKhien,"txtTiepDonDangKyKhamBenhDienThoai").setText("0912345678");assertNull(loi.getInput().getClientProperty("JComponent.outline"));
            text(bangDieuKhien,"txtTiepDonDangKyKhamBenhNgayCCCD").setText("01");expect(bangDieuKhien,"Ngày cấp CMND/CCCD",text(bangDieuKhien,"txtTiepDonDangKyKhamBenhThangCCCD"));
            text(bangDieuKhien,"txtTiepDonDangKyKhamBenhNgayCCCD").setText("");bangDieuKhien.setClinicRooms(List.of());
            var conThieu=assertThrows(DangKyKhamNhapLieuNgoaiLe.class,()->bangDieuKhien.toRegisterCommand(XAC_THUC,KIEM_TOAN));
            assertTrue(conThieu.getMessage().contains("danh sách phòng khám"));
        });
    }
    @Test void bhytThieuTheVaNgayHetHanChiToiOThucTeTrenManHinh() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var bangDieuKhien=validForm();((JComboBox<?>)field(bangDieuKhien,"cmpTiepDonDangKyKhamBenhDoiTuong")).setSelectedItem("BHYT");
            JTextField[] so=(JTextField[])field(bangDieuKhien,"baoHiemSoCacTruongThanhVien");expect(bangDieuKhien,"số thẻ",so[0]);
            so[0].setText("AB123");
            var loi=assertThrows(DangKyKhamNhapLieuNgoaiLe.class,()->bangDieuKhien.toRegisterCommand(XAC_THUC,KIEM_TOAN));
            assertTrue(loi.getMessage().contains("ngày hết hạn thẻ BHYT"));
            assertTrue(SwingUtilities.isDescendingFrom(loi.getInput(),bangDieuKhien),"Phải focus ô ngày hiển thị, không focus trường dữ liệu ẩn");
        });
    }
    private static DangKyKhamNhapLieuNgoaiLe expect(DangKyKhamBenhBieuMau panel,String message,JComponent target) {
        var loi=assertThrows(DangKyKhamNhapLieuNgoaiLe.class,()->panel.toRegisterCommand(XAC_THUC,KIEM_TOAN));
        assertTrue(loi.getMessage().contains(message),loi.getMessage());assertSame(target,loi.getInput());return loi;
    }
    private static DangKyKhamBenhBieuMau validForm() {
        var bangDieuKhien=new DangKyKhamBenhBieuMau();var phong=new PhongKham();phong.setId(7);phong.setTenPhong("PK 1");bangDieuKhien.setClinicRooms(List.of(phong));
        bangDieuKhien.setClinicalServices(List.of(service()));text(bangDieuKhien,"txtTiepDonDangKyKhamBenhHoTen").setText("Nguyễn Văn An");text(bangDieuKhien,"txtTiepDonDangKyKhamBenhNgay").setText("01");text(bangDieuKhien,"txtTiepDonDangKyKhamBenhThang").setText("01");text(bangDieuKhien,"txtTiepDonDangKyKhamBenhNam").setText("1999");return bangDieuKhien;
    }
    private static DanhMucDichVu service(){var s=new DanhMucDichVu();s.setId(11);s.setTenDichVu("Khám kiểm thử");s.setLoaiDichVu(LoaiDichVu.KHAM);s.setHoatDong(true);return s;}
    private static JTextField text(Object panel,String name){return (JTextField)field(panel,name);}
    private static Object field(Object target,String name){try{var truong=target.getClass().getDeclaredField(name);truong.setAccessible(true);return truong.get(target);}catch(ReflectiveOperationException error){throw new AssertionError(error);}}
}

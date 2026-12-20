package vn.clinicmanagement.application.facility.create;

import vn.clinicmanagement.application.common.interfaces.ICommand;
import vn.clinicmanagement.application.authorization.model.PhanQuyenNguCanh;

/**
 * Lệnh tạo mới phòng khám / buồng kỹ thuật thuộc Khoa và Cơ sở (FAC-01).
 * Yêu cầu thẩm quyền ADMIN, mã phòng duy nhất, tên không rỗng.
 */
public class CreatePhongCommand implements ICommand<CreatePhongBienNhan> {
    private final String hienTaiVaiTroNguoiDung;
    private final String maPhong;
    private final String tenPhong;
    private final int maKhoa;
    private final int maCoSo;
    private final String loaiPhong;
    private final String viTri;
    private PhanQuyenNguCanh nguCanhPhanQuyen;

    public CreatePhongCommand(PhanQuyenNguCanh context, String maPhong, String tenPhong,
                             int maKhoa, int maCoSo, String loaiPhong, String viTri) {
        this(context == null ? null : context.maVaiTro(), maPhong, tenPhong, maKhoa, maCoSo, loaiPhong, viTri);
        this.nguCanhPhanQuyen = context;
    }

    public PhanQuyenNguCanh nguCanhPhanQuyen() { return nguCanhPhanQuyen; }

    public CreatePhongCommand(String currentUserRole, String maPhong, String tenPhong,
                             int maKhoa, int maCoSo, String loaiPhong, String viTri) {
        this.hienTaiVaiTroNguoiDung = currentUserRole;
        this.maPhong = maPhong;
        this.tenPhong = tenPhong;
        this.maKhoa = maKhoa;
        this.maCoSo = maCoSo;
        this.loaiPhong = loaiPhong;
        this.viTri = viTri;
    }

    public CreatePhongCommand(String currentUserRole, String maPhong, String tenPhong,
                             int maKhoa, int maCoSo, String loaiPhong) {
        this(currentUserRole, maPhong, tenPhong, maKhoa, maCoSo, loaiPhong, null);
    }

    public CreatePhongCommand(String maPhong, String tenPhong, int maKhoa, int maCoSo, String loaiPhong) {
        this("ADMIN", maPhong, tenPhong, maKhoa, maCoSo, loaiPhong, null);
    }

    public CreatePhongCommand(String maPhong, String tenPhong, int maKhoa, int maCoSo, String loaiPhong, String viTri) {
        this("ADMIN", maPhong, tenPhong, maKhoa, maCoSo, loaiPhong, viTri);
    }

    public String getCurrentUserRole() { return hienTaiVaiTroNguoiDung; }
    public String currentUserRole() { return hienTaiVaiTroNguoiDung; }
    public String getActorRole() { return hienTaiVaiTroNguoiDung; }
    public String actorRole() { return hienTaiVaiTroNguoiDung; }
    public String getRole() { return hienTaiVaiTroNguoiDung; }
    public String role() { return hienTaiVaiTroNguoiDung; }

    public String getMaPhong() { return maPhong; }
    public String maPhong() { return maPhong; }

    public String getTenPhong() { return tenPhong; }
    public String tenPhong() { return tenPhong; }

    public int getMaKhoa() { return maKhoa; }
    public int maKhoa() { return maKhoa; }

    public int getMaCoSo() { return maCoSo; }
    public int maCoSo() { return maCoSo; }

    public String getLoaiPhong() { return loaiPhong; }
    public String loaiPhong() { return loaiPhong; }

    public String getViTri() { return viTri; }
    public String viTri() { return viTri; }
}

#!/usr/bin/env python3
"""Sinh SQL nạp dữ liệu GIẢ cho database quay video demo. Chỉ in ra SQL, không tự kết nối đâu cả.

Mọi tên, số điện thoại, thẻ BHYT, địa chỉ đều bịa. Ngày giờ tính theo lúc chạy, nên hãy khôi phục
lại ngay trước buổi quay: lịch hẹn, hàng chờ và phiếu thu "hôm nay" sẽ khớp với đồng hồ thật.
"""
import base64
import datetime as dt
import hashlib
import os
import random
import sys

R = random.Random(20260412)
NOW = dt.datetime.now().replace(second=0, microsecond=0)
TODAY = NOW.date()
DAY = dt.timedelta(days=1)
MAT_KHAU = os.environ.get("DEMO_MAT_KHAU", "")
if len(MAT_KHAU) < 10:
    sys.exit("Thiếu DEMO_MAT_KHAU (ít nhất 10 ký tự). Hãy chạy qua demo-video/demo.sh.")

CO_SO = "Phòng khám Mẫu JTuongTech"
DIA_CHI = "Số 1 Đường Mẫu, Phường Mẫu, TP. Mẫu"
ADMIN, KHOA_BS, HA, YEN, LONG, LE_TAN, KTV, DUOC, THU_NGAN, DIEU_DUONG = range(1, 11)
KHO, TU_TRUC = 2, 3
out = []


class Raw(str):
    """Biểu thức SQL giữ nguyên, không đặt trong dấu nháy."""


def q(v):
    if v is None:
        return "NULL"
    if isinstance(v, Raw):
        return str(v)
    if isinstance(v, bool):
        return "1" if v else "0"
    if isinstance(v, (int, float)):
        return repr(v)
    if isinstance(v, dt.datetime):
        return "'" + v.strftime("%Y-%m-%dT%H:%M:%S") + "'"
    if isinstance(v, dt.date):
        return "'" + v.isoformat() + "'"
    return "N'" + str(v).replace("'", "''") + "'"


class Bang:
    """Gom dòng theo bảng, tự cấp id để các bảng trỏ sang nhau ngay trong Python."""

    def __init__(self, ten, cot, dau=1, co_id=True):
        self.ten, self.cot, self.ke, self.co_id, self.dong = ten, cot.split(), dau, co_id, []

    def them(self, *gia_tri):
        assert len(gia_tri) == len(self.cot), (self.ten, len(gia_tri), len(self.cot))
        if not self.co_id:
            self.dong.append(list(gia_tri))
            return None
        ma, self.ke = self.ke, self.ke + 1
        self.dong.append([ma, *gia_tri])
        return ma

    def xuat(self):
        if not self.dong:
            return
        cot = (["id"] if self.co_id else []) + self.cot
        if self.co_id:
            out.append(f"SET IDENTITY_INSERT dbo.{self.ten} ON;")
        for i in range(0, len(self.dong), 500):
            khoi = ",\n".join("(" + ",".join(map(q, d)) + ")" for d in self.dong[i:i + 500])
            out.append(f"INSERT dbo.{self.ten}({','.join(cot)}) VALUES\n{khoi};")
        if self.co_id:
            out.append(f"SET IDENTITY_INSERT dbo.{self.ten} OFF;")
        out.append("GO")


def bam(mat_khau):
    muoi = os.urandom(16)
    h = hashlib.pbkdf2_hmac("sha256", mat_khau.encode(), muoi, 120_000)
    return "pbkdf2_sha256$120000$" + base64.b64encode(muoi).decode() + "$" + base64.b64encode(h).decode()


def luc(ngay, gio, phut=0):
    return dt.datetime.combine(ngay, dt.time(gio, phut))


# ───────────── Danh mục và cơ sở ─────────────
out.append(f"""SET NOCOUNT ON; SET XACT_ABORT ON; SET QUOTED_IDENTIFIER ON; SET DATEFORMAT ymd;
IF DB_NAME() <> N'clinicDb_VideoDemo' OR EXISTS (SELECT 1 FROM dbo.LuotKham) OR (SELECT COUNT(*) FROM dbo.NhanVien) > 2
BEGIN RAISERROR(N'Chỉ nạp vào database clinicDb_VideoDemo vừa tạo.', 16, 1); SET NOEXEC ON; END
GO
BEGIN TRANSACTION;
UPDATE dbo.CoSo SET tenCoSo={q(CO_SO)}, diaChi={q(DIA_CHI)}, dienThoai='0900000000', email='lienhe@example.com';
UPDATE dbo.ThamSoHeThong SET giaTri=CASE maThamSo WHEN 'CLINIC_NAME' THEN {q(CO_SO)} WHEN 'HOTLINE' THEN N'0900000000'
  WHEN 'PRINT_HEADER_SUB' THEN N'Khoa Khám Bệnh' WHEN 'AUTO_LOGOUT_MINUTES' THEN N'480' WHEN 'SESSION_IDLE_TIMEOUT_MINUTES' THEN N'480' ELSE giaTri END;
UPDATE dbo.PhongKham SET maKhoa=2 WHERE id IN (1,2,3,4,15,16);
UPDATE dbo.PhongKham SET maKhoa=3 WHERE id IN (5,13);
UPDATE dbo.PhongKham SET hoatDong=0, isDeleted=1 WHERE id IN (5,16,17,18,19);
UPDATE dbo.DanhMucDichVu SET hoatDong=0 WHERE id IN (9,10,11,12,13);
UPDATE dbo.Kho SET tenKho=N'Kho Thuốc Trung Tâm', maNguoiPhuTrach=NULL WHERE id={KHO};
DELETE dbo.InventoryTransaction; DELETE dbo.ChiTietXuatKho; DELETE dbo.PhieuXuatKho; DELETE dbo.TonKho;
DELETE dbo.Kho WHERE id IN (1,4);
DELETE dbo.NhanVienKhoa;
SET IDENTITY_INSERT dbo.ChucVu ON;
INSERT dbo.ChucVu(id,tenChucVu) VALUES (6,N'Kỹ thuật viên xét nghiệm'),(7,N'Nhân viên tiếp đón'),(8,N'Thu ngân'),(9,N'Quản lý phòng khám');
SET IDENTITY_INSERT dbo.ChucVu OFF;
INSERT dbo.ICD(maICD,tenBenh,moTa) VALUES ('Z34.9',N'Theo dõi thai kỳ bình thường',N'Khám thai'),('D50.9',N'Thiếu máu do thiếu sắt',N'Thiếu máu');
SET IDENTITY_INSERT dbo.LoaiCa ON; INSERT dbo.LoaiCa(id,tenLoaiCa) VALUES (1,N'Hành chính'),(2,N'Ngoài giờ'); SET IDENTITY_INSERT dbo.LoaiCa OFF;
SET IDENTITY_INSERT dbo.CaTruc ON;
INSERT dbo.CaTruc(id,maLoaiCa,tenCa,gioBatDau,gioKetThuc) VALUES (1,1,N'Ca sáng','07:30','11:30'),(2,1,N'Ca chiều','13:00','17:00'),(3,2,N'Ca tối','17:00','21:00');
SET IDENTITY_INSERT dbo.CaTruc OFF;
GO""")

# id, họ, tên, tài khoản, chức vụ, vai trò, khoa, giới, năm sinh, lương, phụ cấp, chứng chỉ
NV = [
    (ADMIN, "NV0001", "Phạm Quốc", "Anh", "admin", 9, 1, 1, "M", 1980, 18_000_000, 2_000_000, None),
    (KHOA_BS, "BS0001", "Trần Minh", "Khoa", "bs.khoa", 3, 2, 1, "M", 1984, 15_000_000, 1_500_000, "CCHN-DEMO-001"),
    (HA, "BS0002", "Lê Thu", "Hà", "bs.ha", 3, 2, 2, "F", 1987, 15_000_000, 1_500_000, "CCHN-DEMO-002"),
    (YEN, "BS0003", "Đỗ Hải", "Yến", "bs.yen", 3, 2, 3, "F", 1985, 15_000_000, 1_500_000, "CCHN-DEMO-003"),
    (LONG, "BS0004", "Vũ Đức", "Long", "bs.long", 3, 2, 1, "M", 1982, 15_000_000, 1_500_000, "CCHN-DEMO-004"),
    (LE_TAN, "TD0001", "Nguyễn Mai", "Anh", "letan", 7, 3, 1, "F", 1998, 7_500_000, 700_000, None),
    (KTV, "KT0001", "Hoàng Văn", "Nam", "ktv", 6, 6, 4, "M", 1993, 9_000_000, 900_000, "CCHN-DEMO-005"),
    (DUOC, "DS0001", "Bùi Thanh", "Trúc", "duocsi", 5, 4, 5, "F", 1992, 10_000_000, 900_000, "CCHN-DEMO-006"),
    (THU_NGAN, "TN0001", "Phan Ngọc", "Diệp", "thungan", 8, 5, 1, "F", 1996, 7_500_000, 700_000, None),
    (DIEU_DUONG, "DD0001", "Đinh Thị", "Hồng", None, 4, None, 2, "F", 1995, 8_500_000, 800_000, "CCHN-DEMO-007"),
]
for (ma, so, ho, ten, tk, cv, vt, khoa, gt, nam, luong, pc, cc) in NV:
    chung = dict(maNhanVien=so, ho=ho, ten=ten, soDienThoai=f"09000009{ma:02d}", email=(f"{tk}@example.com" if tk else None),
                 diaChi=DIA_CHI, gioiTinh=gt, ngaySinh=dt.date(nam, 1 + ma, 10 + ma), maChucVu=cv, username=tk,
                 passwordHash=bam(MAT_KHAU) if tk else None, chungChiHanhNghe=cc, ngayVaoLam=dt.date(2021, 3, 1),
                 luongCoBan=luong, heSoLuong=1, phuCap=pc)
    if ma <= 2:
        out.append("UPDATE dbo.NhanVien SET " + ",".join(f"{k}={q(v)}" for k, v in chung.items()) + f" WHERE id={ma};")
    else:
        out.append(f"SET IDENTITY_INSERT dbo.NhanVien ON; INSERT dbo.NhanVien(id,{','.join(chung)}) VALUES ({ma},{','.join(map(q, chung.values()))}); SET IDENTITY_INSERT dbo.NhanVien OFF;")
        out.append(f"INSERT dbo.PhanQuyenCoSo(maNhanVien,maCoSo) VALUES ({ma},1);")
        if vt:
            out.append(f"INSERT dbo.NhanVienVaiTro(maNhanVien,maVaiTro) VALUES ({ma},{vt});")
    for k in (range(1, 6) if ma == ADMIN else [khoa]):
        out.append(f"INSERT dbo.NhanVienKhoa(maNhanVien,maKhoa) VALUES ({ma},{k});")
out.append(f"UPDATE dbo.Kho SET maNguoiPhuTrach={DUOC} WHERE id IN ({KHO},{TU_TRUC});\nGO")

# ───────────── Bệnh nhân ─────────────
benh_nhan = Bang("BenhNhan", "maBenhNhanFormat ho ten ngaySinh gioiTinh dienThoai soCCCD diaChi ngheNghiep danToc quocTich nguoiLienHeTen nguoiLienHeDienThoai username passwordHash createdAt")
bn_co_so = Bang("BenhNhanCoSo", "maBenhNhan maCoSo ngayDangKy", co_id=False)
bao_hiem = Bang("BaoHiem", "maBenhNhan loaiBaoHiem soBaoHiem ngayBatDau ngayHetHan mucHuong maNoiDangKyKCB noiDangKyKCB dungTuyen")
HO = "Nguyễn Trần Lê Phạm Hoàng Phan Vũ Đặng Bùi Đỗ Hồ Ngô Dương Lý".split()
NAM = ["Văn An", "Đức Bảo", "Quang Dũng", "Minh Đức", "Gia Huy", "Văn Hùng", "Tuấn Kiệt", "Hoàng Long", "Nhật Minh", "Hữu Nghĩa", "Thanh Phong", "Anh Quân", "Văn Sơn", "Công Thành", "Quốc Việt"]
NU = ["Ngọc Ánh", "Thùy Chi", "Kim Dung", "Thu Giang", "Thị Hạnh", "Diệu Hiền", "Khánh Linh", "Thanh Mai", "Bích Ngọc", "Yến Nhi", "Thị Oanh", "Minh Phương", "Phương Thảo", "Cẩm Tú", "Hải Vân"]
nhom = {1: [], 2: [], 3: []}
co_the = set()


def them_bn(ho, ten, sinh, gt, khoa_nhom=None, nghe=None, cccd=None, tai_khoan=False, the=None):
    so = benh_nhan.ke
    dt_bn = f"0900{so:06d}"
    lap = luc(TODAY - 120 * DAY, 8)
    ma = benh_nhan.them(f"BN{TODAY.year - 1}{so:05d}", ho, ten, sinh, gt, dt_bn, cccd, f"Số {so} Đường Mẫu, Phường Mẫu, TP. Mẫu",
                        nghe or ("Học sinh" if sinh.year > TODAY.year - 18 else R.choice(["Nhân viên văn phòng", "Kinh doanh", "Giáo viên", "Công nhân", "Nội trợ"])),
                        "Kinh", "Việt Nam", "Người nhà (mẫu)", f"0901{so:06d}", dt_bn if tai_khoan else None, bam(MAT_KHAU) if tai_khoan else None, lap)
    bn_co_so.them(ma, 1, lap)
    if the:
        bao_hiem.them(ma, "BHYT", f"GD400{so:010d}", the[0], the[1], 80, "00000", CO_SO, True)
        if the[1] >= TODAY:
            co_the.add(ma)
    if khoa_nhom:
        nhom[khoa_nhom].append(ma)
    return ma


LAN = them_bn("Nguyễn Thị", "Lan", dt.date(1988, 4, 12), "F", nghe="Giáo viên", cccd="000000000001", tai_khoan=True)
BINH = them_bn("Trần Văn", "Bình", dt.date(1975, 9, 3), "M", nghe="Kinh doanh", cccd="000000000002", the=(dt.date(2025, 1, 1), dt.date(2025, 12, 31)))
HOA = them_bn("Lê Thị", "Hoa", dt.date(1992, 7, 21), "F", nghe="Nhân viên văn phòng", cccd="000000000003")
for i in range(260):
    k = R.choices([1, 2, 3], [5, 3, 2])[0]
    gt = "F" if k == 3 else R.choice("MF")
    nam = R.randint(TODAY.year - 11, TODAY.year - 2) if k == 2 else R.randint(1985, 2003) if k == 3 else R.randint(1950, 2004)
    dem, _, ten = R.choice(NU if gt == "F" else NAM).rpartition(" ")
    them_bn(f"{R.choice(HO)} {dem}", ten, dt.date(nam, R.randint(1, 12), R.randint(1, 28)), gt, k,
            the=(dt.date(TODAY.year - 1, 1, 1), dt.date(TODAY.year + 1, 12, 31)) if R.random() < .35 else None)

# ───────────── Thuốc, lô và kho ─────────────
# mã item: (tên, đơn vị, hoạt chất dùng khi kê, giá bán)
THUOC = {1: ("Lactulose (Duphalac) 10g/15ml", "Gói", 7500), 2: ("Aciclovir 5% 5g", "Tuýp", 25000), 3: ("Paracetamol 500mg", "Viên", 1000),
         4: ("Attapulgite + Aluminium hydroxyd (Gastropulgite) 2,5g + 0,5g", "Gói", 3357), 5: ("Amoxicillin + Acid Clavulanic (Augmentin 250/31.25)", "Gói", 11416),
         6: ("Amoxicillin + Acid Clavulanic (Vigentin 500/62.5 DT)", "Viên", 8774), 7: ("Azithromycin (Zitromax) 200mg/5ml", "Lọ", 120000),
         8: ("Acetylcysteine (Exomuc) 200mg", "Gói", 4150), 9: ("Ambroxol (Halixol) 15mg/5ml", "Lọ", 72760), 10: ("Esomeprazole (Nexium) 10mg", "Gói", 23000),
         11: ("Domperidone (Motilium-M) 10mg", "Viên", 2500), 12: ("Natri clorid + Natri citrat + Kali clorid + Glucose (Oresol 245)", "Gói", 2750),
         13: ("Nước biển phun sương đẳng trương (Sterimar) 100ml", "Chai", 95000), 14: ("Sắt (III) hydroxyd polymaltose (Fogyma) 50mg/10ml", "Ống", 8500),
         15: ("Albendazole (Zentel Tab) 200mg", "Viên", 5992), 30: ("Alpha Chymotrypsin (Alpha Choay) 4.2mg", "Viên", 2500), 32: ("Cetirizin 10mg", "Viên", 1200),
         28: ("Salbutamol (Ventolin) 100mcg", "Lọ", 120000), 29: ("Montelukast (Singulair) 4mg", "Gói", 15000), 31: ("Methylprednisolon (Medrol) 16mg", "Viên", 4800),
         33: ("Desloratadin (Aerius) 0.5mg/ml 60ml", "Chai", 82000), 34: ("Ofloxacin 0.3% (Nhỏ tai) 5ml", "Lọ", 42000), 35: ("Xylometazolin 0.05% (Otrivin) 10ml", "Lọ", 52000),
         36: ("Ibuprofen (Brufen) 200mg", "Viên", 2000), 37: ("Vitamin C 500mg", "Viên", 1000)}
VAT_TU = {16: 735, 17: 1200, 18: 4500, 19: 12000, 20: 6500, 21: 2500, 22: 18000, 23: 3500, 24: 5000, 25: 3000, 26: 1500, 27: 28000}

# ───────────── Khám bệnh ─────────────
luot = Bang("LuotKham", "maBenhNhan maBacSi maLichHen maCoSo maKhoa maPhongKham hinhThucDieuTri trangThai soThuTu soThuTuDisplay ngayKham thoiGianTiepNhan thoiGianBatDauKham thoiGianKetThucKham lyDoKham doiTuongKham maDichVuKham loaiDangKyKham quaTrinhBenhLy tienSuBanThan khamToanThan huongDieuTri loiDanBacSi ketQuaDieuTri huongXuTri emrLocked emrLockedAt emrLockedBy createdAt createdBy")
gia_kham = Bang("DangKyKhamGia", "maLuotKham maDichVu tenDichVu soLuong donGia createdBy", co_id=False)
sinh_hieu = Bang("SinhHieu", "maLuotKham mach nhietDo huyetApTamThu huyetApTamTruong nhipTho canNang chieuCao bmi spo2")
chan_doan = Bang("ChanDoan", "maLuotKham maICD chanDoanText laChinh loaiChanDoan")
chi_dinh = Bang("ChiDinhDichVu", "maLuotKham maDichVu maBacSiChiDinh maPhongThucHien bacSiThucHien soLuong donGia trangThai ketQua ketLuan thoiGianChiDinh thoiGianThucHien thoiGianTraKetQua maPhieuChiDinh soBarcode thoiGianBatDauLayMau thoiGianKetThucLayMau nguoiLayMau noiLayMau")
chi_so = Bang("ChiTietKetQuaXetNghiem", "maChiDinhDichVu tenChiSo giaTri donViDo khoangThamChieu danhGia")
don = Bang("DonThuoc", "maLuotKham maBacSi maCoSo maKhoXuat ngayKe trangThai loiDanDonThuoc ngayCapThuoc maNguoiCapThuoc")
ct_don = Bang("ChiTietDonThuoc", "maDonThuoc maItem soLuongKe soLuongDaXuat lieuDung tanSuat soNgay huongDan donGiaKe duongDung sang trua chieu toi")
hoa_don = Bang("HoaDon", "soHoaDon maLuotKham maBenhNhan maCoSo ngayLap tongTien soTienBaoHiemChiTra soTienBenhNhanChiTra daThanhToan trangThai createdAt createdBy")
ct_hd = Bang("ChiTietHoaDon", "maHoaDon loaiDoiTuong maDoiTuong moTa soLuong donGia doiTuongThanhToan giaBHYT tyLeHuong soTienBHYT soTienMienGiam soTienBenhNhan")
phieu_thu = Bang("PhieuThu", "maHoaDon soTien ngayThu phuongThuc nguoiThu soThu loaiPhieu createdAt createdBy")

KHAM = {1: (1, "Khám Nhi chuyên khoa", 120000), 2: (2, "Khám Nội tổng quát", 100000), 6: (6, "Khám Phụ sản", 120000), 7: (7, "Khám Tai mũi họng", 100000)}
BAC_SI = {KHOA_BS: (1, 9, 2), HA: (2, 1, 1), YEN: (3, 13, 6), LONG: (1, 14, 7)}  # khoa, phòng, dịch vụ khám
CLS = {14: ("Tổng phân tích tế bào máu ngoại vi (bằng máy đếm tự động 18 thông số)", 85000, 42000, 8),
       15: ("Định lượng Glucose máu", 45000, 25000, 8), 22: ("Định lượng Cholesterol toàn phần", 50000, 26000, 8),
       29: ("Tổng phân tích nước tiểu (10 thông số)", 45000, 27400, 8), 34: ("Định lượng CRP (hs-CRP) [Máu]", 95000, 52000, 8),
       16: ("Chụp X-quang ngực thẳng (1 phim)", 120000, 65000, 7), 17: ("Siêu âm ổ bụng tổng quát (màu)", 150000, 85000, 6),
       38: ("Điện tâm đồ thường (ECG 12 chuyển đạo)", 65000, 41200, 6), 39: ("Nội soi Tai - Mũi - Họng ống cứng/mềm", 220000, 110000, 6)}
HINH = {16: ("Hai phế trường sáng đều, bóng tim không to, góc sườn hoành hai bên nhọn.", "Hình ảnh tim phổi trong giới hạn bình thường."),
        17: ("Gan, mật, tụy, lách, hai thận kích thước và cấu trúc bình thường. Không thấy dịch ổ bụng.", "Chưa ghi nhận bất thường trên siêu âm."),
        38: ("Nhịp xoang đều, trục trung gian, không thấy biến đổi ST-T.", "Điện tâm đồ trong giới hạn bình thường."),
        39: ("Niêm mạc họng đỏ nhẹ, không thấy giả mạc.", "Viêm họng cấp.")}
CHI_SO = {14: [("WBC", 4.2, 9.8, "10^9/L", "4.0–10.0"), ("RBC", 4.1, 5.3, "10^12/L", "4.0–5.5"), ("HGB", 122, 155, "g/L", "120–160"), ("PLT", 170, 350, "10^9/L", "150–400")],
          15: [("Glucose", 4.3, 6.1, "mmol/L", "3.9–6.4")], 22: [("Cholesterol toàn phần", 3.9, 5.1, "mmol/L", "3.6–5.2")],
          29: [("pH", 5.5, 7.0, "", "5.0–8.0"), ("Tỷ trọng", 1.010, 1.022, "", "1.005–1.030")], 34: [("CRP", 1, 4.8, "mg/L", "< 5.0")]}
U3 = ("1 viên/lần", "3 lần/ngày", 1, 1, 1)
U2 = ("1 viên/lần", "2 lần/ngày", 1, 0, 1)
G3 = ("1 gói/lần", "3 lần/ngày", 1, 1, 1)
G2 = ("1 gói/lần", "2 lần/ngày", 1, 0, 1)
CHAI = ("Theo hướng dẫn", "2 lần/ngày", 1, 0, 1)
# ICD id, chẩn đoán, lý do khám, cận lâm sàng hay dùng, [(thuốc, số lượng, cách dùng)]
BENH = {
    KHOA_BS: [(1, "Bệnh tăng huyết áp vô căn (nguyên phát)", "Tái khám huyết áp", [15, 22, 38], [(37, 20, U2)]),
              (5, "Viêm phế quản cấp", "Ho có đờm 4 ngày", [14, 16, 34], [(8, 15, G3), (3, 15, U3), (32, 7, U2)]),
              (6, "Viêm dạ dày và tá tràng", "Đau vùng thượng vị", [17], [(10, 14, G2), (11, 21, U3), (4, 15, G3)]),
              (3, "Viêm mũi họng cấp [cảm thường]", "Sốt nhẹ, sổ mũi", [14], [(3, 15, U3), (37, 10, U2), (32, 5, U2)]),
              (7, "Tiêu chảy và viêm dạ dày - ruột do nhiễm khuẩn", "Đau bụng, tiêu chảy", [14, 29], [(12, 10, G2), (4, 15, G3)])],
    LONG: [(4, "Viêm họng cấp", "Đau họng, nuốt vướng", [39, 14], [(3, 15, U3), (30, 20, U2), (37, 10, U2)]),
           (15, "Viêm amiđan cấp", "Đau họng, sốt", [14, 34], [(6, 14, U2), (3, 15, U3)]),
           (3, "Viêm mũi họng cấp [cảm thường]", "Nghẹt mũi kéo dài", [], [(35, 1, CHAI), (32, 7, U2)])],
    HA: [(16, "Nhiễm khuẩn đường hô hấp trên cấp, không xác định", "Bé ho, sổ mũi", [14], [(8, 10, G2), (13, 1, CHAI)]),
         (5, "Viêm phế quản cấp", "Bé ho nhiều về đêm", [14, 16], [(5, 14, G2), (8, 10, G2), (9, 1, CHAI)]),
         (18, "Viêm dạ dày-ruột và viêm đại tràng không nhiễm khuẩn", "Bé đi ngoài nhiều lần", [14], [(12, 10, G2)]),
         (22, "Sốt, không xác định", "Bé sốt 38,5 độ", [14, 34], [(36, 10, U2), (12, 6, G2)])],
    YEN: [(Raw("(SELECT id FROM dbo.ICD WHERE maICD='Z34.9')"), "Theo dõi thai kỳ bình thường", "Khám thai định kỳ", [17, 29], [(14, 20, CHAI)]),
          (Raw("(SELECT id FROM dbo.ICD WHERE maICD='D50.9')"), "Thiếu máu do thiếu sắt", "Mệt mỏi, hoa mắt", [14], [(14, 20, CHAI), (37, 20, U2)]),
          (20, "Nhiễm khuẩn đường tiết niệu, vị trí không xác định", "Tiểu buốt, tiểu rắt", [29], [(36, 10, U2), (37, 10, U2)])],
}
cap_phat = []  # (giờ, id đơn, thu tiền xong, [(item, số lượng)])
stt = {}


def dong_hd(hd, loai, ma, mo_ta, sl, gia, gia_bh, bhyt):
    """Cùng cách chia tiền với ChiTietHoaDon.applyPayerRule: BHYT tính theo giá BHYT, còn lại khách tự trả."""
    don_gia = gia_bh if bhyt else gia
    tong = sl * don_gia
    bh = round(tong * .8, 2) if bhyt else 0
    ct_hd.them(hd, loai, ma, mo_ta, sl, don_gia, "BHYT" if bhyt else "THU_PHI", gia_bh if bhyt else 0, 80 if bhyt else 0, bh, 0, tong - bh)
    return tong, bh


def them_luot(bn, bs, vao, trang_thai="HOAN_THANH", benh=None, tien_su="Chưa ghi nhận tiền sử bệnh đặc biệt.", nhieu_cls=False):
    khoa, phong, dv = BAC_SI[bs]
    ngay = vao.date()
    stt[(ngay, phong)] = so = stt.get((ngay, phong), 0) + 1
    xong = trang_thai == "HOAN_THANH"
    icd, ten_benh, ly_do, cls, thuoc = benh or R.choice(BENH[bs])
    bhyt = bn in co_the
    bat_dau = vao + dt.timedelta(minutes=R.randint(6, 18))
    co_cls = [c for c in cls if nhieu_cls or R.random() < .55] if xong else []
    ket = bat_dau + dt.timedelta(minutes=(35 if co_cls else 12) + R.randint(0, 8))
    khoa_ba = xong and ngay < TODAY - 2 * DAY
    lk = luot.them(bn, bs, None, 1, khoa, phong, "NGOAI_TRU", trang_thai, so, f"{so:02d}", ngay, vao, bat_dau if xong else None, ket if xong else None,
                   ly_do, "BHYT" if bhyt else "THU_PHI", dv, "Khám bệnh", f"{ly_do}, chưa điều trị gì trước khi đến khám." if xong else None, tien_su if xong else None,
                   "Tỉnh, tiếp xúc tốt. Da niêm mạc hồng." if xong else None, "Điều trị ngoại trú theo đơn." if xong else None,
                   "Uống thuốc đúng giờ. Tái khám khi có dấu hiệu bất thường." if xong else None, "DO_GIAM" if xong else None, "CHO_VE_TOA" if xong else None,
                   khoa_ba, luc(ngay, 17, 20) if khoa_ba else None, bs if khoa_ba else None, vao, LE_TAN)
    ma_dv, ten_dv, gia_dv = KHAM[dv]
    gia_kham.them(lk, dv, ten_dv, 1, gia_dv, LE_TAN)
    hd = hoa_don.them(f"HD{vao:%Y%m%d%H%M}-{lk:05d}", lk, bn, 1, vao, 0, 0, 0, 0, "CHO_THANH_TOAN", vao, LE_TAN)
    tong, bh = dong_hd(hd, "DICH_VU_KHAM", ma_dv, ten_dv, 1, gia_dv, 39000, bhyt)
    if xong:
        nang = R.randint(12, 32) if bs == HA else R.randint(45, 72)
        cao = R.randint(85, 135) if bs == HA else R.randint(150, 174)
        sinh_hieu.them(lk, R.randint(72, 92), R.choice([36.6, 36.8, 37.0, 37.4, 38.1]), R.randint(105, 132), R.randint(65, 84), R.randint(16, 20), nang, cao, round(nang / (cao / 100) ** 2, 1), R.randint(97, 99))
        chan_doan.them(lk, icd, ten_benh, True, "XAC_DINH")
        for c in co_cls:
            ten, gia, gbh, phong_th = CLS[c]
            t0 = bat_dau + dt.timedelta(minutes=5)
            xn = c in CHI_SO
            ma = chi_dinh.them(lk, c, bs, phong_th, KTV, 1, gbh if bhyt else gia, "DA_CO_KET_QUA", None if xn else HINH[c][0],
                               "Các chỉ số trong giới hạn tham chiếu." if xn else HINH[c][1], t0, t0 + dt.timedelta(minutes=8), t0 + dt.timedelta(minutes=25),
                               f"CD{vao:%y%m%d}{lk:05d}", f"{vao:%y%m%d}{chi_dinh.ke:05d}" if xn else None, t0 + dt.timedelta(minutes=3) if xn else None,
                               t0 + dt.timedelta(minutes=5) if xn else None, KTV if xn else None, "Phòng lấy mẫu" if xn else None)
            for (ten_cs, a, b, dv_do, kh) in CHI_SO.get(c, []):
                chi_so.them(ma, ten_cs, f"{R.uniform(a, b):.{3 if a > 1 and b < 1.1 else 0 if a > 100 else 1}f}", dv_do, kh, "Bình thường")
            a, b = dong_hd(hd, "DICH_VU_CLS", ma, ten, 1, gia, gbh, bhyt)
            tong, bh = tong + a, bh + b
        cap = ket + dt.timedelta(minutes=R.randint(8, 15))
        d = don.them(lk, bs, 1, KHO, ket, "DA_XUAT_HET", "Uống thuốc sau ăn, uống nhiều nước.", cap, DUOC)
        for (it, sl, (lieu, tan, s, tr, t)) in thuoc:
            ten, dvi, gia = THUOC[it]
            ct_don.them(d, it, sl, sl, lieu, tan, max(1, sl // max(1, s + tr + t)), f"{lieu}, {tan}, sau ăn", gia, "Uống" if dvi in ("Viên", "Gói", "Ống") else "Dùng ngoài", s, tr, 0, t)
            a, b = dong_hd(hd, "DON_THUOC", d, f"{ten} ({dvi})", sl, gia, gia, bhyt)
            tong, bh = tong + a, bh + b
        cap_phat.append((cap, d, hd, [(it, sl) for it, sl, _ in thuoc]))
        tra = round(tong - bh, 2)
        thu = ket + dt.timedelta(minutes=4)
        phuong = R.choices(["TIEN_MAT", "THE"], [65, 35])[0]  # chuyển khoản hiện nhãn "VNPay-QR", mà cổng đó chỉ là mô phỏng
        phieu_thu.them(hd, tra, thu, phuong, THU_NGAN, f"PT{thu:%Y%m%d}-{phieu_thu.ke:05d}", "THU_TIEN", thu, THU_NGAN)
        hoa_don.dong[-1][6:11] = [tong, bh, tra, tra, "DA_THANH_TOAN"]
    else:
        hoa_don.dong[-1][6:9] = [tong, bh, tong - bh]
    return lk


DAU_KY = min((TODAY.replace(day=1) - DAY).replace(day=1), TODAY - 30 * DAY)
# Lượt khám cũ của chị Lan ở khoa khác: nguồn của dải đỏ dị ứng trong cảnh 5 và cảnh 8.
them_luot(LAN, YEN, luc(TODAY - 96 * DAY, 9, 10), benh=BENH[YEN][1], tien_su="[Dị ứng: Penicilin] Nổi mề đay toàn thân sau tiêm năm 2019.", nhieu_cls=True)
ngay = DAU_KY
while ngay < TODAY:
    if ngay.weekday() < 6:
        so_luot = R.randint(17, 25) if ngay.weekday() < 5 else R.randint(9, 13)
        phut = sorted(R.sample(range(0, 470), so_luot))
        da_kham = set()
        for p in phut:
            vao = luc(ngay, 7, 35) + dt.timedelta(minutes=p + (75 if p > 215 else 0))
            bs = R.choices([KHOA_BS, LONG, HA, YEN], [35, 20, 28, 17])[0]
            bn = R.choice([b for b in nhom[BAC_SI[bs][0]] if b not in da_kham])
            da_kham.add(bn)
            them_luot(bn, bs, vao)
    ngay += DAY

# Hôm nay: vài lượt đã xong (có tiền để chốt ca) và vài người đang chờ (bảng phòng khám có số).
dau_ca = max(luc(TODAY, 7, 0), NOW - dt.timedelta(hours=5))
ket_ca = NOW - dt.timedelta(minutes=95)
da_kham = set()
for i in range(7):
    if ket_ca <= dau_ca:
        break
    bs = [KHOA_BS, HA, LONG, YEN, KHOA_BS, HA, LONG][i]
    bn = R.choice([b for b in nhom[BAC_SI[bs][0]] if b not in da_kham])
    da_kham.add(bn)
    them_luot(bn, bs, dau_ca + (ket_ca - dau_ca) * i / 7)
    if i < 3:  # luôn có tiền mặt trong ca
        phieu_thu.dong[-1][4] = "TIEN_MAT"
for i, bs in enumerate([HA, LONG, HA, YEN, HA, KHOA_BS]):
    bn = R.choice([b for b in nhom[BAC_SI[bs][0]] if b not in da_kham])
    da_kham.add(bn)
    them_luot(bn, bs, max(luc(TODAY, 0, 5), NOW - dt.timedelta(minutes=42 - 6 * i)), "CHO_KHAM")

# ───────────── Kho: nhập đầu kỳ, xuất theo đơn (lô hết hạn trước đi trước) ─────────────
ton = Bang("TonKho", "maKho maItem soLo hanSuDung soLuongTon giaNhap giaBan")
but_toan = Bang("InventoryTransaction", "maKho maItem maTonKho loaiGiaoDich soLuongThayDoi tonTruocKhiThayDoi tonSauKhiThayDoi thoiGian maChungTu createdAt createdBy")
nhap = Bang("PhieuNhapKho", "soPhieuNhap maKho maNhaCungCap ngayNhap tongTien trangThai ghiChu createdAt createdBy")
ct_nhap = Bang("ChiTietNhapKho", "maPhieuNhap maItem soLo hanSuDung soLuong giaNhap giaBan")
xuat = Bang("PhieuXuatKho", "soPhieuXuat maKhoXuat loaiXuat maDonThuoc maKhoNhan ngayXuat tongTien trangThaiNoiBo ghiChu createdAt createdBy")
ct_xuat = Bang("ChiTietXuatKho", "maPhieuXuat maItem maTonKho soLuong donGia")
con, lo_cua = {}, {}
da_dung = {}
for _, _, _, ds in cap_phat:
    for it, sl in ds:
        da_dung[it] = da_dung.get(it, 0) + sl


def ghi(kho, it, lo, loai, sl, gio, ma, ai=DUOC):
    truoc = con.get(lo, 0)
    con[lo] = truoc + sl
    but_toan.them(kho, it, lo, loai, sl, truoc, truoc + sl, gio, ma, gio, ai)


def nhap_lo(phieu, so, it, han, sl, gio, gia, so_lo):
    gia_nhap = round(gia * .7)
    lo = ton.them(KHO, it, so_lo, han, sl, gia_nhap, gia)
    lo_cua.setdefault(it, []).append((han, lo))
    lo_cua[it].sort()
    ct_nhap.them(phieu, it, so_lo, han, sl, gia_nhap, gia)
    ghi(KHO, it, lo, "NHAP_KHO", sl, gio, so)
    return sl * gia_nhap


dau_kho = luc(TODAY - 110 * DAY, 9)
can_han = {3: 82, 2: 38, 34: 55}  # thuốc có lô sẽ hết hạn trong vòng 90 ngày: màn Tồn Kho tô đỏ
for ncc, ds in ((1, [i for i in THUOC]), (2, list(VAT_TU))):
    so = f"PN{dau_kho:%Y%m%d}-{ncc:03d}"
    p = nhap.them(so, KHO, ncc, dau_kho, 0, "DA_NHAP", "Nhập hàng đầu kỳ", dau_kho, DUOC)
    nhap.dong[-1][5] = sum(nhap_lo(p, so, it, TODAY + (can_han[it] if it in can_han else 430 + 17 * (it % 20)) * DAY,
                                   da_dung.get(it, 0) + ({3: 180, 2: 24, 34: 15}.get(it) or R.randint(8, 30) * 10), dau_kho, THUOC[it][2] if it in THUOC else VAT_TU[it],
                                   f"L{it:02d}{dau_kho:%m%y}") for it in ds)
bo_sung = luc(max(TODAY - 9 * DAY, DAU_KY), 14, 20)
so = f"PN{bo_sung:%Y%m%d}-003"
p = nhap.them(so, KHO, 1, bo_sung, 0, "DA_NHAP", "Nhập bổ sung", bo_sung, DUOC)
nhap.dong[-1][5] = sum(nhap_lo(p, so, it, TODAY + 640 * DAY, sl, bo_sung, THUOC[it][2], f"L{it:02d}{bo_sung:%m%y}B") for it, sl in ((3, 2000), (7, 40), (8, 300), (12, 300)))

# Chuyển vật tư sang tủ trực để màn hình tủ trực trên bản máy tính có số liệu.
gio_tt = luc(DAU_KY, 7, 30)
so = f"CK{gio_tt:%Y%m%d}-001"
p = xuat.them(so, KHO, "CHUYEN_KHO", None, TU_TRUC, gio_tt, 0, "DA_NHAN", "Bổ sung tủ trực", gio_tt, DUOC)
for it, sl in ((16, 60), (19, 30), (20, 20), (21, 50), (23, 80), (26, 60), (3, 50), (36, 30)):
    han, lo = lo_cua[it][-1] if it != 3 else lo_cua[it][0]
    gia = THUOC[it][2] if it in THUOC else VAT_TU[it]
    ct_xuat.them(p, it, lo, sl, round(gia * .7))
    xuat.dong[-1][7] += sl * round(gia * .7)
    ghi(KHO, it, lo, "XUAT_CHUYEN_KHO", -sl, gio_tt, so)
    moi = ton.them(TU_TRUC, it, ton.dong[lo - 1][3], han, sl, round(gia * .7), gia)
    ghi(TU_TRUC, it, moi, "NHAP_CHUYEN_KHO", sl, gio_tt, so)

for gio, d, hd, ds in sorted(cap_phat):
    p = xuat.them(f"PX{gio:%Y%m%d}-{d:05d}", KHO, "XUAT_DON", d, None, gio, 0, "DA_XUAT", None, gio, DUOC)
    for it, sl in ds:
        for han, lo in lo_cua[it]:
            lay = min(sl, con[lo])
            if lay <= 0:
                continue
            ct_xuat.them(p, it, lo, lay, THUOC[it][2])
            xuat.dong[-1][7] += lay * THUOC[it][2]
            ghi(KHO, it, lo, "XUAT_DON", -lay, gio, f"PX:{p}")
            sl -= lay
            if not sl:
                break
        assert not sl, ("thiếu hàng", it)
for dong in ton.dong:
    dong[5] = con[dong[0]]
    assert dong[5] >= 0, dong

# ───────────── Chốt ca các ngày trước; hôm nay để ngỏ cho cảnh 11 ─────────────
chot = Bang("ChotCaThuNgan", "maCoSo maNhanVien ngayThu soPhieuThu soPhieuHoan tienMatThu khongTienMatThu tienMatHoan khongTienMatHoan tienMatThucDem ghiChu createdAt")
chot_pt = Bang("ChotCaPhieuThu", "maPhieuThu maChotCa", co_id=False)
theo_ngay = {}
for d in phieu_thu.dong:
    theo_ngay.setdefault(d[3].date(), []).append(d)
for i, (ngay, ds) in enumerate(sorted(theo_ngay.items())):
    if ngay == TODAY:
        continue
    mat = round(sum(d[2] for d in ds if d[4] == "TIEN_MAT"), 2)
    khac = round(sum(d[2] for d in ds if d[4] != "TIEN_MAT"), 2)
    lech = 10000 if i % 13 == 6 and mat > 10000 else 0
    ma = chot.them(1, THU_NGAN, ngay, len(ds), 0, mat, khac, 0, 0, mat - lech, "Thiếu do thối nhầm tiền lẻ, thu ngân đã bù." if lech else None, luc(ngay, 17, 30))
    for d in ds:
        chot_pt.them(d[0], ma)

# ───────────── Lịch trực, chấm công, nghỉ phép ─────────────
lich = Bang("LichLamViec", "maNhanVien maCaTruc maCoSo maKhoa maPhongKham ngayLamViec trangThai nguonLich")
cham = Bang("ChamCong", "maLichLamViec thoiGianCheckIn thoiGianCheckOut trangThai soGioLam soGioDiMuon soGioVeSom")
phep = Bang("NghiPhep", "maNhanVien maCoSo loaiNghiPhep tuNgay denNgay lyDo trangThai nguoiDuyet duyetLuc createdAt createdBy")
khoa_nv = {n[0]: n[7] for n in NV}
phong_nv = {KHOA_BS: 9, HA: 1, YEN: 13, LONG: 14}
nghi = TODAY - 8 * DAY
while nghi.weekday() == 6:
    nghi -= DAY
phep.them(DIEU_DUONG, 1, "PHEP_NAM", nghi, nghi, "Nghỉ phép giải quyết việc gia đình.", "DA_DUYET", ADMIN, luc(nghi - 3 * DAY, 9), luc(nghi - 4 * DAY, 10), DIEU_DUONG)
ngay = DAU_KY
CUOI_LICH = max(TODAY + 21 * DAY, (TODAY.replace(day=1) + 32 * DAY).replace(day=1) - DAY)
while ngay <= CUOI_LICH:
    for n in NV:
        ma = n[0]
        if ma == ADMIN or (ngay.weekday() == 6 and ngay != TODAY):
            continue
        for ca, vao, ra in ((1, luc(ngay, 7, 30), luc(ngay, 11, 30)), (2, luc(ngay, 13), luc(ngay, 17))) + (((3, luc(ngay, 17), luc(ngay, 21)),) if ngay == TODAY and ma in (KHOA_BS, LE_TAN, KTV, DUOC, THU_NGAN) else ()):
            # Bảng phòng khám lấy ca đầu tiên trong ngày; quay buổi chiều thì bỏ ca sáng đã qua cho khớp giờ.
            if ngay == TODAY and ra <= NOW:
                continue
            l = lich.them(ma, ca, 1, khoa_nv[ma], phong_nv.get(ma), ngay, "LAM_VIEC", "PHAT_SINH_THU_CONG")
            if ngay >= TODAY:
                continue
            if ma == DIEU_DUONG and ngay == nghi:
                cham.them(l, None, None, "NGHI_PHEP", None, None, None)
                continue
            muon = R.choice([10, 15, 20]) if R.random() < .03 else 0
            cham.them(l, vao + dt.timedelta(minutes=muon or -R.randint(1, 12)), ra + dt.timedelta(minutes=R.randint(0, 6)), "DI_MUON" if muon else "DUNG_GIO", round(4 - muon / 60, 2), round(muon / 60, 2), 0)
    ngay += DAY

# ───────────── Lịch hẹn ─────────────
hen = Bang("LichHen", "maBenhNhan maBacSi maCoSo maKhoa thoiGianBatDau thoiGianKetThuc trangThai lyDo nguonDat chiPhiGiuCho daThanhToanGiuCho ghiChuHuy createdAt")
da_hen = set()


def dat(bn, bs, bat_dau, trang_thai, ly_do, nguon, huy=None):
    if (bs, bat_dau) in da_hen:
        return
    da_hen.add((bs, bat_dau))
    hen.them(bn, bs, 1, BAC_SI[bs][0], bat_dau, bat_dau + dt.timedelta(minutes=30), trang_thai, ly_do, nguon, 0, False, huy, min(NOW, bat_dau) - 2 * DAY)


gio_hoa = NOW - dt.timedelta(minutes=60 + NOW.minute % 30)
dat(HOA, KHOA_BS, max(gio_hoa, luc(TODAY, 0, 0)), "DA_XAC_NHAN", "Khám tổng quát", "DIEN_THOAI")
for i in range(5):  # lịch còn lại trong ngày, tránh bác sĩ Khoa để chị Lan còn nhiều giờ trống
    bs = [HA, YEN, LONG, HA, YEN][i]
    gio = luc(TODAY, NOW.hour) + dt.timedelta(minutes=60 + 30 * i)
    if gio.date() == TODAY and gio.hour < 20:
        dat(R.choice(nhom[BAC_SI[bs][0]]), bs, gio, R.choice(["DA_XAC_NHAN", "CHO_XAC_NHAN"]), R.choice(BENH[bs])[2], R.choice(["ONLINE", "DIEN_THOAI", "TAI_QUAY"]))
for i in range(1, 13):
    ngay = TODAY + i * DAY
    if ngay.weekday() == 6:
        continue
    for _ in range(R.randint(3, 6)):
        bs = R.choice([KHOA_BS, HA, YEN, LONG])
        g, m = R.choice([(8, 0), (8, 30), (9, 0), (9, 30), (10, 0), (13, 30), (14, 0), (14, 30), (15, 0)])
        dat(R.choice(nhom[BAC_SI[bs][0]]), bs, luc(ngay, g, m), R.choice(["DA_XAC_NHAN", "CHO_XAC_NHAN"]), R.choice(BENH[bs])[2], R.choice(["ONLINE", "DIEN_THOAI", "TAI_QUAY"]))
for i in range(1, 7):
    ngay = TODAY - i * DAY
    if ngay.weekday() < 6:
        dat(R.choice(nhom[1]), KHOA_BS, luc(ngay, 10, 0), "DA_HUY" if i % 2 else "KHONG_DEN", "Khám tổng quát", "ONLINE", "Bệnh nhân bận, hẹn lại sau" if i % 2 else "Bệnh nhân không đến khám")

for b in (benh_nhan, bn_co_so, bao_hiem, hen, luot, gia_kham, sinh_hieu, chan_doan, chi_dinh, chi_so, don, ct_don, hoa_don, ct_hd, phieu_thu,
          chot, chot_pt, ton, nhap, ct_nhap, xuat, ct_xuat, but_toan, lich, cham, phep):
    b.xuat()
out.append(f"""COMMIT;
GO
SELECT CONCAT(N'Đã nạp: ', (SELECT COUNT(*) FROM dbo.BenhNhan), N' bệnh nhân giả, ', (SELECT COUNT(*) FROM dbo.LuotKham), N' lượt khám, ',
  (SELECT COUNT(*) FROM dbo.HoaDon), N' hóa đơn, ', (SELECT COUNT(*) FROM dbo.LichHen), N' lịch hẹn');""")
print("\n".join(out))

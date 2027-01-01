#!/usr/bin/env python3
"""Đi hết các cảnh 3–14 của kịch bản qua API của bản demo. Dữ liệu sẽ thay đổi, xong hãy chạy khoi-phuc."""
import datetime as dt
import json
import os
import struct
import sys
import urllib.error
import urllib.request
import zlib

HIS, CONG = "http://127.0.0.1:8081/api/his", "http://127.0.0.1:8080/api"
MK = os.environ["DEMO_MAT_KHAU"]
NAY = dt.date.today()
loi = 0
the = {}


def goi(vai, pt, duong, du_lieu=None, tep=None):
    dau = {"Accept": "application/json"}
    if vai:
        dau["Authorization"] = "Bearer " + the[vai]
    than = None
    if tep:
        dau["Content-Type"] = "multipart/form-data; boundary=zz"
        than = b'--zz\r\nContent-Disposition: form-data; name="files"; filename="demo.png"\r\nContent-Type: image/png\r\n\r\n' + tep + b"\r\n--zz--\r\n"
    elif du_lieu is not None:
        dau["Content-Type"] = "application/json"
        than = json.dumps(du_lieu).encode()
    yc = urllib.request.Request(duong if duong.startswith("http") else HIS + duong, than, dau, method=pt)
    try:
        with urllib.request.urlopen(yc, timeout=30) as r:
            return r.status, json.loads(r.read() or b"null")
    except urllib.error.HTTPError as e:
        chu = e.read().decode(errors="replace")
        try:
            return e.code, json.loads(chu)
        except ValueError:
            return e.code, chu


def kt(canh, mo_ta, dung, chi_tiet=""):
    global loi
    loi += not dung
    print(f"{'OK ' if dung else 'LỖI'} cảnh {canh}: {mo_ta}" + (f" | {str(chi_tiet)[:400]}" if chi_tiet != "" and not dung else ""))
    return dung


def dang_nhap(ten):
    ma, d = goi(None, "POST", "/auth/login", {"username": ten, "password": MK})
    if ma == 200 and not d.get("token"):
        p = d["scopes"][0] if d.get("scopes") else {}
        ma, d = goi(None, "POST", "/auth/select-scope", {"preAuthToken": d["preAuthToken"], "roleId": 0, "facilityId": p.get("facilityId", 1), "departmentId": p.get("departmentId", 0)})
    if ma != 200 or not d.get("token"):
        sys.exit(f"Không đăng nhập được {ten}: {ma} {d}")
    the[ten] = d["token"]
    return d


def anh_png(n=64):
    dong = b"".join(b"\0" + bytes((x * y) % 256 for x in range(n)) for y in range(n))
    def khuc(t, d): return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    return b"\x89PNG\r\n\x1a\n" + khuc(b"IHDR", struct.pack(">IIBBBBB", n, n, 8, 0, 0, 0, 0)) + khuc(b"IDAT", zlib.compress(dong)) + khuc(b"IEND", b"")


for t in ("admin", "bs.khoa", "letan", "ktv", "duocsi", "thungan"):
    phien = dang_nhap(t)
    if t == "admin":
        kt(2, "tên cơ sở trên phiên làm việc là tên mẫu", "JTuongTech" in json.dumps(phien, ensure_ascii=False), phien)

# 3. Đặt lịch
ma, d = goi(None, "POST", CONG + "/auth/login", {"phone": "0900000001", "password": MK})
kt(3, "chị Lan đăng nhập cổng bệnh nhân", ma == 200, d)
the["lan"] = d["token"]
gio = []
for ngay in (NAY, NAY + dt.timedelta(1), NAY + dt.timedelta(2)):
    ma, d = goi(None, "GET", f"{CONG}/public/slots?departmentId=1&doctorId=2&date={ngay}")
    gio = [s["time"] for s in (d if isinstance(d, list) else d.get("items", [])) if s["available"]]
    if gio:
        break
kt(3, f"bác sĩ Khoa còn giờ trống trong chính ngày quay ({len(gio)} giờ)", ngay == NAY and gio, d)
ma, d = goi("lan", "POST", CONG + "/public/appointments", {"departmentId": "1", "doctorId": "2", "date": str(ngay), "time": gio[0], "payment": "Viện phí", "fullName": "Nguyễn Thị Lan",
            "phone": "0900000001", "birthDate": "1988-04-12", "gender": "Nữ", "reason": "Ho, đau họng 3 ngày"})
kt(3, "đặt lịch thành công", ma in (200, 201), (ma, d))

# 4. Tiếp đón
_, d = goi("letan", "GET", f"/reception/appointments?from={NAY}&to={ngay}&pageSize=200")
hen = {h["hoTen"]: h for h in d["items"] if h["trangThai"] in ("CHO_XAC_NHAN", "DA_XAC_NHAN")}
kt(4, "lễ tân thấy lịch của chị Lan và chị Hoa", {"Nguyễn Thị Lan", "Lê Thị Hoa"} <= hen.keys(), list(hen))
_, ct = goi("letan", "GET", f"/reception/appointments/{hen['Nguyễn Thị Lan']['id']}")
ma, vao = goi("letan", "POST", f"/reception/appointments/{ct['id']}/check-in", {"patientId": ct["patientId"], "doctorId": 2, "departmentId": 1, "roomId": 9, "serviceId": 2, "reason": ct["lyDo"]})
kt(4, "tiếp nhận chị Lan, có số thứ tự", ma == 200, (ma, vao))
ma, d = goi("letan", "POST", f"/reception/appointments/{hen['Lê Thị Hoa']['id']}/no-show")
kt(4, "ghi nhận chị Hoa không đến", ma == 200, (ma, d))
_, ds = goi("letan", "GET", "/reception/patients/lookup?keyword=0900000002")
ma, binh = goi("letan", "POST", "/reception/register", {"patientId": 2, "hoTen": "Trần Văn Bình", "ngaySinh": "1975-09-03", "gioiTinh": "M", "dienThoai": "0900000002", "soCCCD": "000000000002",
               "diaChi": "Số 2 Đường Mẫu", "doiTuong": "BHYT", "soBaoHiem": "GD4000000000002", "bhytTuNgay": "2025-01-01", "bhytDenNgay": "2025-12-31", "mucHuong": 80, "dungTuyen": True,
               "maNoiDangKyKCB": "00000", "roomId": 9, "serviceId": 2, "registrationType": "KHAM_MOI", "reason": "Khám tổng quát", "priority": False})
kt(4, "đăng ký anh Bình với thẻ hết hạn", ma == 200 and ds, (ma, binh))
_, d = goi("thungan", "GET", "/billing/invoices?pageSize=200")
hd_binh = [x["invoice"] for x in d.get("items", []) if "Trần Văn Bình" in json.dumps(x, ensure_ascii=False)]
kt(4, "tiền khám anh Bình tính như khách tự trả 100.000đ", hd_binh and float(hd_binh[0]["soTienBaoHiemDaTra"]) == 0 and float(hd_binh[0]["soTienConLai"]) == 100000, hd_binh)
_, d = goi("letan", "GET", "/reception/queue")
kt(4, "bảng phòng khám có phòng đang chờ", sum(len(p["waitingList"]) for p in d["roomBoard"]) >= 5, d.get("roomBoard"))

# 5. Khám bệnh
_, hang = goi("bs.khoa", "GET", "/examination/queue")
lk = vao.get("visitId") or vao.get("idLuotKham") or vao.get("luotKhamId") or next((v.get("visitId") or v.get("id") for v in (hang if isinstance(hang, list) else hang.get("items", [])) if "Nguyễn Thị Lan" in json.dumps(v, ensure_ascii=False)), None)
_, ho_so = goi("bs.khoa", "GET", f"/examination/visits/{lk}")
kt(5, "hồ sơ hiện dị ứng Penicilin từ khoa khác", "Penicilin" in json.dumps(ho_so, ensure_ascii=False), ho_so)
ma, d = goi("bs.khoa", "POST", f"/examination/visits/{lk}/start")
kt(5, "bắt đầu khám", ma == 200, (ma, d))
_, icd = goi("bs.khoa", "GET", "/examination/catalog/icd?keyword=J06")
icd = icd if isinstance(icd, list) else icd.get("items", [])
kt(5, "tra được mã bệnh J06", icd, icd)
ma, d = goi("bs.khoa", "POST", f"/examination/visits/{lk}/complete")
kt(5, "chưa có chẩn đoán thì không kết thúc được", ma >= 400, (ma, d))
ma, d = goi("bs.khoa", "PUT", f"/examination/visits/{lk}/clinical", {"quaTrinhBenhLy": "Ho, đau họng 3 ngày, sốt nhẹ.", "khamToanThan": "Tỉnh, tiếp xúc tốt.", "primaryIcdId": icd[0]["id"],
            "primaryDiagnosisText": icd[0]["name"], "huongXuTri": "CHO_VE_TOA", "ketQuaDieuTri": "DO_GIAM", "loiDanBacSi": "Uống nhiều nước ấm.",
            "vitals": {"pulse": "82", "temp": "37.6", "sys": "115", "dia": "75", "resp": "18", "weight": "52", "height": "158", "bmi": "20.8", "spo2": "98"}})
kt(5, "lưu sinh hiệu và chẩn đoán", ma == 200, (ma, d))
phieu = {}
for dv in (14, 16):
    ma, d = goi("bs.khoa", "POST", f"/examination/visits/{lk}/orders", {"serviceId": dv, "note": ""})
    kt(5, "chỉ định " + ("xét nghiệm máu" if dv == 14 else "X-quang ngực"), ma == 200, (ma, d))

# 6. Xét nghiệm
_, mau = goi("ktv", "GET", "/paraclinical/specimens")
mau = mau if isinstance(mau, list) else mau.get("items", [])
m = next((x for x in mau if "Nguyễn Thị Lan" in json.dumps(x, ensure_ascii=False)), None)
if kt(6, "phiếu lấy mẫu của chị Lan đã tới kỹ thuật viên", m, mau[:2]):
    than = {"visitId": lk, "barcode": m["maVach"], "orderId": m["idChiDinh"]}
    ma, d = goi("ktv", "POST", "/paraclinical/specimens/collect", than)
    kt(6, "đánh dấu đã lấy mẫu", ma == 200, (ma, d, m))
_, cho = goi("ktv", "GET", "/paraclinical/lab/queue")
cho = cho if isinstance(cho, list) else cho.get("items", [])
x = next((x for x in cho if "Nguyễn Thị Lan" in json.dumps(x, ensure_ascii=False)), None)
if kt(6, "mẫu vào hàng chờ xét nghiệm", x, cho[:2]):
    than = {"visitId": lk, "barcode": x["maVach"], "orderId": x["idChiDinh"]}
    ma, d = goi("ktv", "POST", "/paraclinical/lab/start", than)
    kt(6, "nhận mẫu, bắt đầu làm", ma == 200, (ma, d, x))
    kq = {"orderId": than["orderId"], "conclusion": "Bạch cầu tăng nhẹ.", "approveFinal": False,
          "indicators": [{"tenChiSo": "WBC", "giaTri": "11.2", "donViDo": "10^9/L", "khoangThamChieu": "4.0-10.0", "danhGia": "Cao nhẹ"}]}
    ma, d = goi("ktv", "POST", "/paraclinical/lab/results", kq)
    kt(6, "kỹ thuật viên nhập chỉ số", ma == 200, (ma, d))
    kt(6, "kỹ thuật viên không tự duyệt được", goi("ktv", "POST", "/paraclinical/lab/results", kq | {"approveFinal": True})[0] == 403)
    ma, d = goi("admin", "POST", "/paraclinical/lab/results", kq | {"approveFinal": True})
    kt(6, "người quản lý duyệt kết quả", ma == 200, (ma, d))
    ma, d = goi("admin", "POST", "/paraclinical/lab/release", than)
    kt(6, "trả kết quả cho bác sĩ", ma == 200, (ma, d))

# 7. Chẩn đoán hình ảnh
_, hinh = goi("ktv", "GET", "/paraclinical/imaging")
hinh = hinh if isinstance(hinh, list) else hinh.get("items", [])
h = next((x for x in hinh if "Nguyễn Thị Lan" in json.dumps(x, ensure_ascii=False)), None)
if kt(7, "phiếu X-quang đã tới phòng hình ảnh", h, hinh[:2]):
    oid = h["id"]
    ma, d = goi("ktv", "POST", f"/paraclinical/imaging/{oid}/images", tep=anh_png())
    kt(7, "tải ảnh lên", ma == 200, (ma, d))
    ma, d = goi("admin", "PUT", f"/paraclinical/imaging/{oid}/result", {"ketQua": "Hai phế trường sáng đều.", "ketLuan": "Tim phổi bình thường.", "complete": True})
    kt(7, "duyệt kết luận và trả kết quả", ma == 200, (ma, d))
    ma, d = goi("ktv", "POST", f"/paraclinical/imaging/{oid}/images", tep=anh_png())
    kt(7, "phiếu đã trả thì không thêm ảnh được", ma >= 400, (ma, d))

# 8. Kê đơn: màn hình gửi kèm đơn giá lấy từ danh mục thuốc
gia = {}
for ten in ("Amoxicillin", "Azithromycin", "Paracetamol"):
    _, ds = goi("bs.khoa", "GET", "/examination/catalog/medicines?keyword=" + ten)
    gia |= {t["id"]: t["giaBan"] for t in ds}
    kt(8, f"tìm thấy {ten}, còn từ 50 trở lên" if ten != "Azithromycin" else f"tìm thấy {ten}, còn hàng", ds and max(float(t["tonKho"]) for t in ds) >= (50 if ten != "Azithromycin" else 20), ds)
def ke(item, sl, chap_nhan=False):
    return goi("bs.khoa", "POST", f"/examination/visits/{lk}/prescriptions", {"ghiChu": "", "loiDan": "Uống sau ăn.", "confirmWarnings": chap_nhan,
               "lines": [{"itemId": i, "soLuongKe": s, "duongDung": "Uống", "sang": 1, "trua": 0, "chieu": 0, "toi": 1, "soNgay": 5, "huongDan": "Sau ăn", "donGiaKe": gia[i]} for i, s in zip(item, sl)]})
ma, d = ke([6, 3], [10, 10])
kt(8, "Amoxicillin bị chặn vì dị ứng Penicilin", ma >= 400 or "nicilin" in json.dumps(d, ensure_ascii=False), (ma, d))
ma, d = ke([7, 3], [1, 10])
kt(8, "đổi sang Azithromycin và Paracetamol thì lưu được", ma == 200, (ma, d))
ma, d = goi("bs.khoa", "POST", f"/examination/visits/{lk}/complete")
kt(8, "kết thúc lượt khám", ma == 200, (ma, d))

# 9. Thu ngân
_, d = goi("thungan", "GET", "/billing/invoices?pageSize=200")
hd = next((x["invoice"] for x in d["items"] if "Nguyễn Thị Lan" in json.dumps(x, ensure_ascii=False)), None)
can = float(hd["soTienConLai"])
kt(9, f"hóa đơn gồm khám, xét nghiệm, X-quang, thuốc ({can:,.0f}đ)", can == 100000 + 85000 + 120000 + 120000 + 10000, hd)
ma, d = goi("thungan", "POST", f"/billing/invoices/{hd['id']}/pay", {"amount": can, "paymentMethod": "TIEN_MAT", "note": ""})
kt(9, "thu tiền mặt", ma == 200, (ma, d))
ma, d = goi("thungan", "GET", f"/billing/invoices/{hd['id']}/slip-01kccb")
kt(9, "bảng kê 01/KCCB", ma == 200, (ma, d))

# 10. Nhà thuốc
_, d = goi("duocsi", "GET", "/inventory/pharmacy/prescriptions")
rx = next((x for x in d.get("items", []) if "Nguyễn Thị Lan" in json.dumps(x, ensure_ascii=False)), None) if isinstance(d, dict) else None
if kt(10, "đơn của chị Lan chờ cấp ở nhà thuốc", rx, d):
    ma, d = goi("duocsi", "POST", f"/inventory/pharmacy/prescriptions/{rx.get('id') or rx.get('prescriptionId')}/dispense?warehouseId=2")
    kt(10, "cấp phát thuốc", ma == 200, (ma, d))
_, d = goi("duocsi", "GET", "/inventory/pharmacy/lots?warehouseId=2")
lo = d.get("items", []) if isinstance(d, dict) else d
gan = [x for x in lo if str(x.get("hanSuDung") or x.get("expiry") or "9999")[:10] <= str(NAY + dt.timedelta(90))]
kt(10, f"tồn kho có lô sắp hết hạn ({len(gan)} lô)", gan, lo[:1])
_, d = goi("duocsi", "GET", "/inventory/pharmacy/tickets?pageSize=20")
kt(10, "danh sách phiếu kho", d.get("items"), d)
_, d = goi("admin", "GET", "/inventory/cabinet/3/lots")
kt(10, "tủ trực có vật tư", "VT00" in json.dumps(d), d)

# 11. Chốt ca
_, d = goi("thungan", "GET", "/billing/shift-closings/open")
mo = d.get("items") or [{}] if isinstance(d, dict) else [{}]
c = mo[-1]
kt(11, f"chỉ ca hôm nay chưa chốt ({len(mo)} ngày)", len(mo) == 1 and c, d)
if c:
    tien = float(c.get("tienMatThu") or 0)
    so = c.get("soPhieuThu", 0) + c.get("soPhieuHoan", 0)
    ma, d = goi("thungan", "POST", "/billing/shift-closings", {"date": str(c.get("ngay") or NAY), "receiptCount": so, "countedCash": tien - 20000, "note": ""})
    kt(11, "thiếu 20.000đ mà không ghi lý do thì bị chặn", ma >= 400, (ma, d, c))
    ma, d = goi("thungan", "POST", "/billing/shift-closings", {"date": str(c.get("ngay") or NAY), "receiptCount": so, "countedCash": tien - 20000, "note": "Thối nhầm cho khách."})
    kt(11, "ghi lý do rồi chốt được", ma == 200, (ma, d, c))

# 12. Nhân sự
nghi = NAY + dt.timedelta(7)
while nghi.weekday() == 6:
    nghi += dt.timedelta(1)
ma, d = goi("bs.khoa", "POST", "/hr/leaves", {"type": "PHEP_NAM", "from": str(nghi), "to": str(nghi), "reason": "Việc gia đình"})
if kt(12, "bác sĩ gửi đơn nghỉ", ma == 200, (ma, d)):
    ma, d = goi("admin", "POST", f"/hr/leaves/{d['id']}/decision", {"approve": True, "note": ""})
    kt(12, "quản trị duyệt đơn, ca trực được chấm phép", ma == 200, (ma, d))
    _, d = goi("letan", "GET", f"/reception/doctors/2/slots?date={nghi}")
    kt(12, "lịch hẹn ngày nghỉ đã khóa", d.get("onLeave") and not d.get("slots"), d)
_, d = goi("admin", "GET", "/hr/payroll")
kt(12, "bảng lương có số liệu", "Trần Minh Khoa" in json.dumps(d, ensure_ascii=False), d)

# 13. Báo cáo
_, d = goi("admin", "GET", "/reports/overview")
kt(13, f"biểu đồ doanh thu có {len(d.get('byDay', []))} ngày, {d.get('kpi')}", len(d.get("byDay", [])) >= 20 and float(d["kpi"]["completedCls"]) > 0, d.get("kpi"))
_, d = goi("admin", "GET", "/reports/revenue-by-department")
kt(13, "doanh thu theo khoa", isinstance(d, list) and len(d) >= 3, d)
_, d = goi("admin", "GET", "/reports/inventory-summary")
kt(13, "xuất nhập tồn có số xuất", any(float(x["qtyOut"]) > 0 for x in d.get("items", [])), d)

# 14. Phân quyền
kt(14, "thu ngân không mở được báo cáo doanh thu", goi("thungan", "GET", "/reports/overview")[0] == 403)
kt(14, "lễ tân không đọc được bệnh án", goi("letan", "GET", f"/examination/visits/{lk}")[0] in (401, 403))
ma, d = goi("admin", "POST", f"/examination/visits/{lk}/reopen", {"reason": "Bổ sung lời dặn cho bệnh nhân"})
kt(14, "quản trị mở lại bệnh án", ma == 200, (ma, d))
_, d = goi("admin", "GET", "/system/audit?pageSize=20")
kt(14, "nhật ký hệ thống có dòng", d.get("items"), d)

print(f"\n{'Đạt hết.' if not loi else f'{loi} bước lỗi.'} Dữ liệu demo đã đổi, hãy chạy lại: demo-video/demo.sh khoi-phuc")
sys.exit(1 if loi else 0)

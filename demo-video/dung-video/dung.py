#!/usr/bin/env python3
"""Dựng video từ ảnh chụp từng bước, giọng đọc và các lớp chữ. Dùng: dung.py <thư mục> lap|ve|ghep"""
import json, math, os, subprocess, sys
from multiprocessing import Pool
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
GOC = os.path.dirname(os.path.abspath(__file__)); RA, LENH = sys.argv[1], sys.argv[2]
FPS, DAU, GIUA, CUOI = 30, .45, .32, .65
doc = lambda f: json.load(open(f))
D = doc(f"{RA}/tieng/do-dai.json"); QUAY = doc(f"{RA}/canh.json"); KB = doc(f"{GOC}/kich-ban.json"); NGAN = doc(f"{GOC}/ban-ngan.json")
VAI = {3: ["Bệnh nhân", "Bệnh nhân", "Lễ tân"], 6: ["Kỹ thuật viên", "Quản lý", "Bác sĩ"], 7: ["Kỹ thuật viên", "Quản lý", "Quản lý"], 12: ["Bác sĩ", "Quản lý", "Quản lý"], 14: ["Lễ tân và quản lý", "Thu ngân", "Quản lý"]}
DO_HOA = {1: "mo", 2: "toan", 15: "ket"}

GHEP = "điện thoại|phòng khám|bệnh nhân|phần mềm|dị ứng|thu ngân|số thứ tự|bác sĩ|lịch hẹn|hồ sơ|xét nghiệm|chụp phim|cảnh báo|dược sĩ|tiếp đón|tiếp nhận|chuyên môn|trang web|còn trống|nghỉ phép|màn hình|bảo hiểm y tế|tự trả|dải đỏ|khoa khác|sinh hiệu|mã bệnh|kỹ thuật viên|mã vạch|chỉ số|tham chiếu|quản lý|kết quả|bệnh án|chẩn đoán|hình ảnh|mô tả|kết luận|hoàn chỉnh|quyết định|chi phí|phiếu thu|bảng kê|nhà thuốc|thanh toán|hết hạn|tồn kho|nhập hàng|bán lẻ|chuyển kho|cuối ca|lý do|biên bản|nhân viên|chấm công|bảng lương|kế toán|doanh thu|dịch vụ|biểu đồ|báo cáo|thao tác|quan trọng|nhật ký|hệ thống|liên hệ|trực tiếp|quy trình|gõ lại|gần hết hạn|chị Lan|máy tính|trình duyệt|cùng thấy|tự khóa|hết hạn trước|quầy tiếp đón|ngay tại đây".split("|")
def chia(c, dai):
    """Cắt câu thành các dòng phụ đề: ưu tiên ngắt ở dấu câu, không tách đôi từ ghép."""
    for g in sorted(GHEP, key=len, reverse=True): c = c.replace(g, g.replace(" ", "\u00a0"))
    ve_cau, ra = [], ""
    for tu in c.split(" "):
        ra = (ra + " " + tu).strip()
        if ra[-1] in ",:?.": ve_cau.append(ra); ra = ""
    if ra: ve_cau.append(ra)
    dong = []
    for v in ve_cau:
        if dong and len(dong[-1]) + len(v) + 1 <= dai: dong[-1] += " " + v; continue
        while len(v) > dai:
            cho = [k for k, x in enumerate(v) if x == " " and k <= dai]; giua = len(v) / math.ceil(len(v) / dai)
            if not cho: break
            k = min(cho, key=lambda q: abs(q - giua)); dong.append(v[:k]); v = v[k + 1:]
        dong.append(v)
    return dong

# Bước lặp lại hoặc thừa khi xem nhanh; bước của cảnh 3 dời sang câu sau cho khớp lời.
BO = {3: [8], 8: [2, 10, 13], 4: [12], 5: [6], 11: [3], 12: [1]}
DOI = {3: {9: 2, 10: 2}}
# Khung nhìn chỉ định riêng [x, y, rộng, cao] cho các bước mà kết quả nằm xa chỗ vừa bấm.
TAM = {(4, 11): [880, 170, 640, 80], (4, 20): [1270, 140, 266, 560], (5, 1): [345, 125, 760, 60], (5, 2): [345, 125, 760, 60], (7, 1): [395, 495, 620, 40], (7, 5): [395, 495, 620, 40], (6, 12): [760, 130, 770, 200],  # cảnh 7 dừng trên dòng AI vì phần đó chưa có giấy phép bán
      
       (12, 9): [440, 190, 660, 420], (13, 3): [180, 40, 1200, 540], (13, 4): [180, 40, 1200, 540]}
nang = lambda x: x["nang"] if x.get("nang") else 2.4 if not x.get("con") and x.get("tam") else 1.3 if not x.get("con") else 1 if x.get("bam") else .55

def moc_buoc(buoc, cau, vi_tri):
    """Rải các bước của mỗi câu đều trong lúc câu đó được đọc."""
    t = []
    for i, (a, b) in enumerate(vi_tri):
        ds = [x for x in buoc if x["c"] == i]; tong = sum(map(nang, ds)); q = 0
        for j, x in enumerate(ds): t.append((a + (b - a) * q / tong if i or j else 0.0, x)); q += nang(x)
    return t

def lap():
    khoi, chu, hoa = [], [], []
    def them_chu(ma, html, dung=0): chu.append({"ma": ma, "html": html, "doc": dung})
    def phu_de(ma, cau, a, d, dung):
        ds = chia(cau, 30 if dung else 60); tong = sum(map(len, ds)); t, ra = a, []
        for i, x in enumerate(ds):
            kieu = "top:1500px;font-size:54px;line-height:1.25;padding:0 40px" if dung else "bottom:30px;font-size:37px"
            them_chu(f"{ma}_{i}", f"<div style='position:absolute;left:0;right:0;text-align:center;font-weight:650;{kieu}'><span style='display:inline-block;background:rgba(5,12,30,.84);padding:{'18px 34px' if dung else '13px 30px'};border-radius:16px'>{x}</span></div>", dung)
            k = d * len(x) / tong; ra.append([t, t + k, f"{ma}_{i}", x]); t += k
        return ra
    # Bản ngang
    for c in KB:
        so = c["id"]; buoc = list(QUAY.get(str(so), {"buoc": []})["buoc"]); khung = QUAY.get(str(so), {}).get("khung", "may")
        for j, x in enumerate(buoc): x.setdefault("khung", khung); x["c"] = DOI.get(so, {}).get(j, x["c"]); x["tam"] = TAM.get((so, j), x["tam"])
        buoc = [x for j, x in enumerate(buoc) if j not in BO.get(so, [])]
        if so == 3: buoc.append({"c": 2, "anh": "04_02.png", "con": None, "bam": False, "tam": [330, 175, 860, 60], "khung": "may"})
        t, vt, loi, pd = DAU, [], [], []
        for i, cau in enumerate(c["cau"]):
            d = D[f"c{so:02d}_{i}"]; keo = max(d + GIUA, sum(nang(x) for x in buoc if x["c"] == i) * .5)
            vt.append((t, t + keo)); loi.append([t, f"c{so:02d}_{i}"]); pd += phu_de(f"p{so:02d}_{i}", cau, t, d + GIUA * .6, 0); t += keo
        dai = t - GIUA + CUOI
        if so in DO_HOA:
            m = [vt[i][0] for i in range(1, len(vt))]; hoa.append({"ma": f"h{so}", "ten": DO_HOA[so], "dai": dai, "moc": m})
        moc = moc_buoc(buoc, c["cau"], vt); vao_may = next((a for a, x in moc if so == 3 and x["khung"] == "may"), None)
        vai = VAI.get(so, [c.get("vai", "")] * len(c["cau"])); dau = []
        if so not in DO_HOA:
            for i, v in enumerate(vai):
                if i and v == vai[i - 1]: dau[-1][1] = vt[i][1] + CUOI; continue
                ma = f"d{so:02d}_{i}"; dau.append([vt[i][0] if i else 0, vt[i][1] + CUOI, ma])
                if so == 3 and i == 0:
                    them_chu(ma, f"<div style='position:absolute;left:150px;top:330px;width:820px'><span style='display:inline-block;background:#fff;color:#0b3b8c;font-size:30px;font-weight:750;padding:10px 26px;border-radius:99px'>{v}</span><h1 style='margin:34px 0 28px;font-size:88px'>Bệnh nhân<br>tự đặt lịch</h1><h2 style='font-size:40px'>Mở trang web trên điện thoại, không cần cài ứng dụng.</h2></div>")
                else:
                    them_chu(ma, f"<div style='position:absolute;left:192px;top:20px;display:flex;align-items:center;gap:22px;height:56px'><span style='background:#fff;color:#0b3b8c;font-size:26px;font-weight:750;padding:9px 24px;border-radius:99px'>{v}</span><span style='font-size:38px;font-weight:750'>{'Quầy thấy ngay lịch hẹn' if so == 3 else c['chu']}</span></div>")
        if vao_may: dau[0][1] = dau[1][0] = vao_may
        khoi.append({"ma": f"n{so:02d}", "dai": dai, "loi": loi, "phuDe": pd, "dau": dau, "hoa": f"h{so}" if so in DO_HOA else None, "buoc": [[a, x] for a, x in moc], "dung": 0})
    # Bản dọc
    for i, c in enumerate(NGAN):
        d = D[f"n{i}"]; so = c["canh"]; dai = .3 + d + .45; ten = {1: "mo", 15: "ket"}.get(so); buoc = []
        for cs, *ds in c.get("lay", []):
            for k in ds:
                k, tam, nh = (k + [None])[:3] if isinstance(k, list) else (k, None, None); x = dict(QUAY[str(cs)]["buoc"][k]); x["khung"] = QUAY[str(cs)]["khung"]; x["tam"] = tam or x["tam"]; x["nang"] = nh; buoc.append(x)
        for j, x in enumerate(buoc): x["c"] = 0
        pd = phu_de(f"q{i}", c["doc"], .3, d, 1); dau = []
        if ten: hoa.append({"ma": f"v{i}", "ten": ten, "dai": dai, "moc": [1.2, 1.15, .3 + d * .6] if ten == "mo" else [1.6], "doc": 1})
        else: them_chu(f"e{i}", f"<div style='position:absolute;left:50px;right:50px;top:150px;text-align:center'><h1 style='font-size:92px'>{c['chu']}</h1></div>", 1); dau = [[0, 99, f"e{i}"]]
        khoi.append({"ma": f"v{i}", "dai": dai, "loi": [[.3, f"n{i}"]], "phuDe": pd, "dau": dau, "hoa": f"v{i}" if ten else None, "buoc": [[a, x] for a, x in moc_buoc(buoc, [0], [(.3, dai)])], "dung": 1})
    lh = doc(f"{RA}/lien-he.json").get("dong", "") if os.path.exists(f"{RA}/lien-he.json") else ""  # chỉ nằm trên máy, không đưa lên Git
    json.dump({"doHoa": hoa, "chu": chu, "lienHe": lh}, open(f"{RA}/lop.json", "w"), ensure_ascii=False); json.dump(khoi, open(f"{RA}/khoi.json", "w"), ensure_ascii=False)
    for dg in (0, 1): print(["ngang", "dọc"][dg], round(sum(k["dai"] for k in khoi if k["dung"] == dg), 1), "giây")

em = lambda x: 0 if x <= 0 else 1 if x >= 1 else x * x * (3 - 2 * x)
def nen(w, h):
    y, x = np.mgrid[0:h, 0:w]; x = x / w; y = y / h
    a = np.exp(-(((x - .82) / .5) ** 2 + ((y - .05) / .6) ** 2)); b = np.exp(-(((x - .05) / .45) ** 2 + ((y - 1) / .5) ** 2))
    c = np.stack([10 + 22 * a + 3 * b, 26 + 62 * a + 55 * b, 58 + 125 * a + 50 * b], -1); return Image.fromarray(c.clip(0, 255).astype("uint8"))
def bo(w, h, r):
    m = Image.new("L", (w * 2, h * 2), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, w * 2 - 1, h * 2 - 1), r * 2, fill=255); return m.resize((w, h), Image.LANCZOS)
def con_tro():
    im = Image.new("RGBA", (168, 232), (0, 0, 0, 0)); p = [(20, 12), (20, 176), (62, 138), (90, 204), (118, 192), (90, 128), (146, 124)]
    d = ImageDraw.Draw(im); d.polygon([(x + 5, y + 9) for x, y in p], fill=(0, 0, 0, 90)); im = im.filter(ImageFilter.GaussianBlur(5)); d = ImageDraw.Draw(im)
    d.polygon(p, fill=(20, 24, 34, 255)); d.line(p + [p[0], p[1]], fill=(255, 255, 255, 255), width=11, joint="curve"); return im.resize((42, 58), Image.LANCZOS)

def ve(k):
    dg = k["dung"]; W, H = (1080, 1920) if dg else (1920, 1080); n = round(k["dai"] * FPS); ra = f"{RA}/doan/{k['ma']}.mp4"
    p = subprocess.Popen(["ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(FPS), "-i", "-", "-c:v", "libx264", "-preset", "veryfast", "-crf", "17", "-pix_fmt", "yuv420p", "-threads", "2", ra], stdin=subprocess.PIPE)
    lop = {m: Image.open(f"{RA}/lop/{m}.png").convert("RGBA") for m in {x[2] for x in k["phuDe"]} | {x[2] for x in k["dau"]}}
    gon = {m: (v.getbbox(), v.crop(v.getbbox())) for m, v in lop.items()}
    def dan(F, m, al):
        (x, y, *_), v = gon[m]
        if al < 1: v = v.copy(); v.putalpha(v.getchannel("A").point(lambda q: int(q * al)))
        F.paste(v, (x, y), v)
    HOP = {"may": (40, 470, 1000, 960) if dg else (192, 92, 1536, 864), "dienthoai": (270, 420, 540, 1040) if dg else (1180, 96, 397, 860)}
    NEN = nen(W, H); phong = {}
    for ten, (x, y, w, h) in HOP.items():
        N = NEN.copy(); b = Image.new("L", (W, H), 0); v = 10 if ten == "dienthoai" else 0
        ImageDraw.Draw(b).rounded_rectangle((x - v, y + 16, x + w + v, y + h + 26), 30, fill=150); N.paste((3, 8, 22), (0, 0), b.filter(ImageFilter.GaussianBlur(24)))
        if v: N.paste((9, 14, 26), (x - v, y - v), bo(w + 2 * v, h + 2 * v, 50))
        phong[ten] = (N, bo(w, h, 40 if v else 12))
    kho, CT = {}, con_tro()
    def anh(f):
        if f not in kho:
            if len(kho) > 4: kho.pop(next(iter(kho)))
            kho[f] = Image.open(f"{RA}/anh/{f}").convert("RGB")
        return kho[f]
    B = k["buoc"]; cam = None; cuoi = None; tr = None; vi = None
    def muc(x):
        cw, ch = (390, 844) if x["khung"] == "dienthoai" else (1536, 864); _, _, w, h = HOP[x["khung"]]; vw, vh = (cw, cw * h / w) if cw * h / w <= ch else (ch * w / h, ch)
        if x["khung"] == "dienthoai": return [vw / 2, vh / 2, 1.0]
        if x.get("tam"): a, b, c, d = x["tam"]; z = max(1, min(vw / (c * 1.12), vh / (d * 1.12), 2.1 if dg else 1.75)); return [a + c / 2, b + d / 2, z]
        if x.get("con"): return [*x["con"], 1.55 if dg else 1.28]
        return [cw / 2 if not dg else 330, ch / 2, 1.0]
    for i in range(n):
        t = i / FPS
        if k["hoa"]: F = Image.open(f"{RA}/lop/{k['hoa']}/{min(i, len(os.listdir(f'{RA}/lop/' + k['hoa'])) - 1):04d}.jpg").convert("RGB"); tr = None
        else:
            j = max(a for a in range(len(B)) if B[a][0] <= t + 1e-6); t0, x = B[j]; t1 = B[j + 1][0] if j + 1 < len(B) else k["dai"]; truoc = B[j - 1][1] if j else None
            di = min(.55, (t1 - t0) * .5) if x.get("con") and j else 0; q = t - t0; doi = truoc and truoc["khung"] != x["khung"]
            dich = muc(x)
            if cam is None or doi and q < 1 / FPS: cam = dich[:]
            he = 1 - math.exp(-1 / FPS / .24); cam = [c + (d - c) * he for c, d in zip(cam, dich)]
            if x.get("con"):
                if vi is None: vi = x["con"]
                xt = next((B[a][1]["con"] for a in range(j - 1, -1, -1) if B[a][1].get("con")), x["con"]); e = em(q / di) if di else 1; vi = [xt[0] + (x["con"][0] - xt[0]) * e, xt[1] + (x["con"][1] - xt[1]) * e]
            tron = 1 if not truoc else em((q - di) / .13); bam = x.get("bam") and 0 <= q - di < .38
            khoa = (j, tuple(round(c, 2) for c in cam), tuple(vi) if vi else 0, round(tron, 2), round(q - di, 2) if bam else -1)
            if khoa != tr:
                kh = x["khung"] if not (doi and tron < 1) else x["khung"]; bx, by, w, h = HOP[kh]; N, M = phong[kh]; cw, ch = (390, 844) if kh == "dienthoai" else (1536, 864)
                vw, vh = (cw, cw * h / w) if cw * h / w <= ch else (ch * w / h, ch); vw, vh = vw / cam[2], vh / cam[2]; l = min(max(cam[0] - vw / 2, 0), cw - vw); o = min(max(cam[1] - vh / 2, 0), ch - vh)
                def lay(f): im = anh(f); s = im.width / cw; return im.resize((w, h), Image.BICUBIC, box=(l * s, o * s, min((l + vw) * s, im.width), min((o + vh) * s, im.height)))
                G = lay(x["anh"]) if tron >= 1 or doi else lay(truoc["anh"]) if tron <= 0 else Image.blend(lay(truoc["anh"]), lay(x["anh"]), tron)
                if vi and (x.get("con") or not x.get("tam")) and not doi:
                    px, py = (vi[0] - l) * w / vw, (vi[1] - o) * h / vh
                    if bam:
                        u = (q - di) / .38; r = 12 + 46 * u; L = Image.new("RGBA", (140, 140), (0, 0, 0, 0)); ImageDraw.Draw(L).ellipse((70 - r, 70 - r, 70 + r, 70 + r), outline=(37, 99, 235, int(255 * (1 - u))), width=7, fill=(37, 99, 235, int(70 * (1 - u)))); G.paste(L, (int(px - 70), int(py - 70)), L)
                    if kh == "dienthoai": L = Image.new("RGBA", (56, 56), (0, 0, 0, 0)); ImageDraw.Draw(L).ellipse((4, 4, 52, 52), fill=(30, 64, 175, 110), outline=(255, 255, 255, 220), width=4); G.paste(L, (int(px - 28), int(py - 28)), L)
                    else: G.paste(CT, (int(px - 5), int(py - 3)), CT)
                cuoi = N.copy(); cuoi.paste(G, (bx, by), M); tr = khoa
            F = cuoi.copy()
        for a, b, m in k["dau"]:
            if a <= t < b: dan(F, m, em((t - a) / .3) if a else 1)
        for a, b, m, _ in k["phuDe"]:
            if a <= t < b: dan(F, m, 1)
        mo = min(1, (i + 1) / 6, (n - i) / 6)
        if mo < 1: F = Image.blend(Image.new("RGB", (W, H), (8, 18, 42)), F, mo)
        p.stdin.write(F.tobytes())
    p.stdin.close(); assert p.wait() == 0; return k["ma"], n

def nhac(s, tep):
    """Nền đệm tự sinh: bốn hợp âm dài, rất nhỏ. Không dùng mẫu của ai."""
    sr = 48000; n = int(s * sr); ra = np.zeros(n); t = np.arange(n) / sr; L = 7.0
    for i in range(int(s / L) + 2):
        for f in [(220, 261.63, 329.63), (174.61, 220, 261.63), (130.81, 196, 329.63), (196, 246.94, 293.66)][i % 4]:
            u = t - i * L + 1.2; g = np.clip(u / 2.2, 0, 1) * np.clip((L + 2.4 - u) / 2.4, 0, 1); v = g > 0
            ra[v] += g[v] * (np.sin(2 * np.pi * f * t[v]) + .5 * np.sin(2 * np.pi * (f * 1.003) * t[v]) + .18 * np.sin(4 * np.pi * f * t[v]))
    ra *= np.clip(t / 2, 0, 1) * np.clip((s - t) / 3, 0, 1); ra = ra / np.abs(ra).max() * .5
    import wave
    with wave.open(tep, "wb") as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(sr); w.writeframes((ra * 32767).astype("<i2").tobytes())

def ghep():
    K = doc(f"{RA}/khoi.json"); os.makedirs(f"{RA}/ra", exist_ok=True)
    for dg, ten in ((0, "JTuongTech-demo-ban-chinh"), (1, "JTuongTech-demo-60s-doc")):
        ds = [k for k in K if k["dung"] == dg]; open(f"{RA}/ds{dg}.txt", "w").write("".join(f"file '{RA}/doan/{k['ma']}.mp4'\n" for k in ds))
        t, vao, srt, so = 0, [], [], 0
        gio = lambda x: f"{int(x // 3600):02d}:{int(x % 3600 // 60):02d}:{int(x % 60):02d},{int(x % 1 * 1000):03d}"
        for k in ds:
            vao += [(t + a, m) for a, m in k["loi"]]
            for a, b, _, c in k["phuDe"]: so += 1; srt.append(f"{so}\n{gio(t + a)} --> {gio(t + b)}\n{c}\n")
            t += round(k["dai"] * FPS) / FPS
        open(f"{RA}/ra/{ten}.srt", "w").write("\n".join(srt)); nhac(t, f"{RA}/nhac{dg}.wav")
        import wave
        mix = np.zeros(int(t * 48000) + 48000)
        for a, m in vao:
            with wave.open(f"{RA}/tieng/{m}.wav") as w: v = np.frombuffer(w.readframes(w.getnframes()), "<i2") / 32768
            i = int(a * 48000); mix[i:i + len(v)] += v
        with wave.open(f"{RA}/giong{dg}.wav", "wb") as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(48000); w.writeframes((mix[:int(t * 48000)].clip(-1, 1) * 32767).astype("<i2").tobytes())
        chung = ["ffmpeg", "-v", "error", "-y", "-f", "concat", "-safe", "0", "-i", f"{RA}/ds{dg}.txt"]; duoi = ["-c:v", "copy", "-c:a", "aac", "-b:a", "192k", "-ar", "48000", "-ac", "2", "-movflags", "+faststart", "-shortest"]
        subprocess.run(chung + ["-i", f"{RA}/giong{dg}.wav", "-i", f"{RA}/nhac{dg}.wav", "-filter_complex", "[1]loudnorm=I=-16:TP=-1.5:LRA=8[g];[2]volume=-27dB[n];[g][n]amix=2:normalize=0[a]", "-map", "0:v", "-map", "[a]"] + duoi + [f"{RA}/ra/{ten}.mp4"], check=True)
        subprocess.run(chung + ["-i", f"{RA}/nhac{dg}.wav", "-filter_complex", "[1]volume=-20dB[a]", "-map", "0:v", "-map", "[a]"] + duoi + [f"{RA}/ra/{ten}-khong-giong-doc.mp4"], check=True)
        print(ten, round(t, 1), "giây", os.path.getsize(f"{RA}/ra/{ten}.mp4") // 1048576, "MB")

if __name__ == "__main__":
    if LENH == "lap": lap()
    elif LENH == "ghep": ghep()
    else:
        os.makedirs(f"{RA}/doan", exist_ok=True); K = doc(f"{RA}/khoi.json"); K = [k for k in K if len(sys.argv) < 4 or k["ma"] in sys.argv[3].split(",")]
        with Pool(4) as p:
            for m, n in p.imap_unordered(ve, sorted(K, key=lambda k: -k["dai"])): print(m, n, flush=True)

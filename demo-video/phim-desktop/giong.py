#!/usr/bin/env python3
"""Giọng đọc VieNeu-TTS (Apache 2.0), giọng Hải Đăng. Mỗi câu đọc nhiều lượt, chọn lượt đều nhịp nhất, rồi tính mốc từng chữ.
Theo cách làm của video CarbonLedger VN và FieldService VN. Bản chép của ../phim/giong.py, thêm số âm tiết cho các từ viết tắt trong lời desktop. Dùng: giong.py <thư mục làm việc> [số lượt]"""
import json, os, re, subprocess, sys
import numpy as np, soundfile as sf
W, LUOT = sys.argv[1], int(sys.argv[2]) if len(sys.argv) > 2 else 5
GOC = os.path.dirname(os.path.abspath(__file__)); SR = 48000
AM = {"JTuongTech": 3, "Penicilin": 4, "20.000": 3, "Excel": 2, "X-quang": 2, "ICD-10": 6, "QR": 2, "AI": 2, "VNPay": 3, "01/KCCB": 9}
dem = lambda s: [AM.get(re.sub(r"[^\w.]|\.$", "", x), 1) for x in s.split()]
def muc(a): return np.convolve(a ** 2, np.ones(960) / 960, "same") ** .5
def cham(a, am):
    """Điểm càng nhỏ càng tốt: lệch nhịp 5 âm tiết/giây và khoảng ngắt bất thường."""
    on = np.where(muc(a) > .02)[0]; ho = np.diff(on); ho = ho[ho > .11 * SR] / SR
    return abs(am / (len(a) / SR) - 4.9) + 1.5 * sum(max(0, h - .42) for h in ho) + .25 * max(0, len(ho) - 4)
os.makedirs(f"{W}/luot", exist_ok=True); os.makedirs(f"{W}/giong", exist_ok=True); tts = None; ra, tong = {}, 0
for c in json.load(open(f"{GOC}/loi.json")):
    ra[c["id"]] = []
    for i, l in enumerate(c["lines"]):
        chu = l.get("say", l["caption"]); am = dem(l["caption"]); ds = []  # noqa
        for n in range(LUOT):
            f = f"{W}/luot/{c['id']}{i}-{n}.wav"; khoa = f + ".txt"
            if not (os.path.exists(f) and os.path.exists(khoa) and open(khoa).read() == chu):
                if tts is None:
                    from vieneu import Vieneu
                    tts = Vieneu()
                a = np.asarray(tts.infer(chu, voice="Hải Đăng"), dtype=np.float32).ravel(); e = np.where(np.abs(a) > .012)[0]; a = a[max(0, e[0] - 1200):e[-1] + 3000]
                sf.write(f, a, SR); open(khoa, "w").write(chu)
            a, _ = sf.read(f, dtype="float32"); ds.append((cham(a * (.11 / np.sqrt((a[np.abs(a) > .01] ** 2).mean())), sum(am)), n, len(a) / SR, f))
        ds.sort(); _, n, d, src = ds[l.get("chon", 0)]; f = f"{W}/giong/{c['id']}{i}.wav"; r = min(1.17, max(1, 5 / (sum(am) / d)))
        subprocess.run(["ffmpeg", "-y", "-v", "error", "-i", src, "-af", f"atempo={r:.3f},highpass=f=75,equalizer=f=250:t=q:w=1:g=-1.5,equalizer=f=3500:t=q:w=1:g=2,acompressor=threshold=-22dB:ratio=2.5:attack=8:release=120", "-ar", str(SR), "-c:a", "pcm_f32le", f], check=True)
        a, _ = sf.read(f, dtype="float32"); v = muc(a); a = a * (.11 / np.sqrt((a[v > .02] ** 2).mean())); sf.write(f, a, SR, subtype="FLOAT")
        o = np.where(v > .02)[0]; g = np.where(np.diff(o) > .11 * SR)[0]; doc = np.zeros(len(a), bool); doc[o[0]:o[-1] + 1] = True
        for k in g: doc[o[k] + 1:o[k + 1]] = False
        cong = np.cumsum(doc); q = np.concatenate([[0], np.cumsum(am)]) / sum(am) * cong[-1]; t = [float(np.searchsorted(cong, max(1, x)) / SR) for x in q]
        ra[c["id"]].append(dict(file=os.path.abspath(f), d=len(a) / SR, caption=l["caption"], words=[dict(w=x, t=round(t[k], 3)) for k, x in enumerate(l["caption"].split())])); tong += len(a) / SR
        print(c["id"], i, "lượt", n, f"x{r:.2f}", round(len(a) / SR, 2), "giây", round(sum(am) / (len(a) / SR), 1), "âm tiết/giây, ngắt", len(g), flush=True)
json.dump(ra, open(f"{W}/voice.json", "w"), ensure_ascii=False); print("tổng lời", round(tong, 1), "giây")

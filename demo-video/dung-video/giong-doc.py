#!/usr/bin/env python3
"""Đọc từng câu bằng giọng Linh của macOS, cắt khoảng lặng, ghi độ dài. Giọng này chỉ nên dùng làm bản nháp."""
import json, os, re, subprocess, sys
from concurrent.futures import ThreadPoolExecutor
goc = os.path.dirname(os.path.abspath(__file__)); ra = sys.argv[1]; os.makedirs(ra, exist_ok=True)
ngan = json.load(open(os.path.join(goc, "ban-ngan.json"))) if os.path.exists(os.path.join(goc, "ban-ngan.json")) else []
viec = [(f"c{c['id']:02d}_{i}", t) for c in json.load(open(os.path.join(goc, "kich-ban.json"))) for i, t in enumerate(c["cau"])] + [(f"n{i}", c["doc"]) for i, c in enumerate(ngan)]
DOC = [("ICD-10", "i xê đê mười"), ("Penicilin", "pê ni xi lin"), ("Amoxicillin", "a mốc xi xi lin"), ("Excel", "ếch xeo"), ("web", "goép")]
def lam(v):
    ten, chu = v
    for a, b in DOC: chu = re.sub(rf"\b{a}\b", b, chu)
    tho, wav = f"{ra}/{ten}.aiff", f"{ra}/{ten}.wav"
    subprocess.run(["say", "-v", "Linh", "-r", "162", "-o", tho, chu], check=True)
    cat = "silenceremove=start_periods=1:start_threshold=-50dB,areverse,silenceremove=start_periods=1:start_threshold=-50dB,areverse"
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", tho, "-af", cat + ",highpass=f=70,acompressor=threshold=-20dB:ratio=2.5:attack=8:release=120,aresample=48000", "-ac", "1", wav], check=True)
    os.remove(tho)
    return ten, float(subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", wav], capture_output=True, text=True).stdout)
with ThreadPoolExecutor(4) as e: d = dict(e.map(lam, viec))
json.dump(d, open(f"{ra}/do-dai.json", "w"), indent=0)
for c in sorted({k.split("_")[0] for k in d}): print(c, round(sum(v for k, v in d.items() if k.split("_")[0] == c), 1), end=" | ")
print("\ntổng", round(sum(v for k, v in d.items() if k[0] == "c"), 1))

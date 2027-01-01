#!/usr/bin/env python3
"""Tờ duyệt nhanh: mỗi cảnh chỉ lấy các khung có khoanh và khung cuối. Dùng: tong-quan.py [số ô mỗi tờ]"""
import json, sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
G = Path(__file__).resolve().parent
Q = G.parents[1] / ".runtime/demo/phim-desktop/quay"
f = ImageFont.truetype("/System/Library/Fonts/Supplemental/Arial Bold.ttf", 22)
o = []
for cid in [c for p in json.load(open(G / "phan.json")) for c in p["canh"]]:
    b = json.load(open(Q / "canh" / f"{cid}.json"))["buoc"]
    chon = [s for s in b if s["loai"] == "mark"]
    if b[-1]["loai"] != "mark": chon.append(b[-1])
    for s in chon:
        im = Image.open(Q / "anh" / s["anh"]).convert("RGB").resize((1600, 900))
        d = ImageDraw.Draw(im)
        if s["mark"]:
            x, y, w, h = s["mark"]; d.rectangle((x - 4, y - 4, x + w + 4, y + h + 4), outline=(255, 140, 0), width=8)
        im = im.resize((640, 360)); d = ImageDraw.Draw(im)
        d.rectangle((0, 334, 330, 360), fill=(0, 0, 0)); d.text((6, 336), f"{cid}: {s.get('nhan') or 'cuối'}"[:34], font=f, fill=(255, 255, 0))
        o.append(im)
n = int(sys.argv[1]) if len(sys.argv) > 1 else 24
for k in range(0, len(o), n):
    t = Image.new("RGB", (1932, ((min(n, len(o) - k) + 2) // 3) * 364), (255, 0, 255))
    for i, im in enumerate(o[k:k + n]): t.paste(im, ((i % 3) * 646, (i // 3) * 364))
    t.save(Q / f"tong{k // n}.png")
print(len(o), "khung,", (len(o) + n - 1) // n, "tờ")

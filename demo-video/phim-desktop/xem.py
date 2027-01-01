#!/usr/bin/env python3
"""Ghép các khung đã chụp của một cảnh thành một tấm để duyệt: xanh = chỗ bấm, cam = khung khoanh. Dùng: xem.py <cảnh> [số cột]"""
import json, sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
Q = Path(__file__).resolve().parents[2] / ".runtime/demo/phim-desktop/quay"
ids, cot = sys.argv[1].split(","), int(sys.argv[2]) if len(sys.argv) > 2 else 3
f = ImageFont.truetype("/System/Library/Fonts/Supplemental/Arial Bold.ttf", 20)
o = []
for cid in ids:
    truoc = None
    for i, b in enumerate(json.load(open(Q / "canh" / f"{cid}.json"))["buoc"]):
        anh = b["anh"] or truoc
        truoc = anh
        if b["loai"] == "type" and i % 3: continue          # bỏ bớt khung gõ chữ
        im = Image.open(Q / "anh" / anh).convert("RGB").resize((1600, 900))
        d = ImageDraw.Draw(im)
        if b["cur"]: x, y = b["cur"]; d.ellipse((x - 16, y - 16, x + 16, y + 16), outline=(0, 90, 255), width=7)
        if b["mark"]:
            x, y, w, h = b["mark"]; d.rectangle((x - 4, y - 4, x + w + 4, y + h + 4), outline=(255, 140, 0), width=8)
        im = im.resize((640, 360)); d = ImageDraw.Draw(im)
        d.rectangle((0, 336, 300, 360), fill=(0, 0, 0)); d.text((6, 338), f"{cid} #{i} c{b['c']} {b['loai']}", font=f, fill=(255, 255, 0))
        o.append(im)
t = Image.new("RGB", (640 * cot + 4 * (cot - 1), ((len(o) + cot - 1) // cot) * 364), (255, 0, 255))
for i, im in enumerate(o): t.paste(im, ((i % cot) * 644, (i // cot) * 364))
t.save(Q / "duyet.png"); print(len(o), t.size)

#!/usr/bin/env python3
"""Xóa logo trong ba ảnh nền của ứng dụng, ghi bản sao vào thư mục classpath chỉ dùng khi quay. Không sửa mã nguồn.
Dùng: logo.py <thư mục resources/images gốc> <thư mục ra>"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont
vao, ra = Path(sys.argv[1]), Path(sys.argv[2]) / "images"
ra.mkdir(parents=True, exist_ok=True)
FONT = "/System/Library/Fonts/Supplemental/Arial Bold.ttf"

def va(im, hop, mo=6):
    """Lấp một khung bằng màu nội suy từ bốn mép quanh nó."""
    x0, y0, x1, y1 = hop
    src = im.load()
    for y in range(y0, y1):
        v = (y - y0) / max(1, y1 - y0 - 1)
        for x in range(x0, x1):
            u = (x - x0) / max(1, x1 - x0 - 1)
            l, r, t, b = src[x0 - 3, y], src[x1 + 3, y], src[x, y0 - 3], src[x, y1 + 3]
            src[x, y] = tuple(int(((l[i] * (1 - u) + r[i] * u) + (t[i] * (1 - v) + b[i] * v)) / 2) for i in range(3))
    vung = im.crop((x0 - 4, y0 - 4, x1 + 4, y1 + 4)).filter(ImageFilter.GaussianBlur(mo))
    mat = Image.new("L", vung.size, 0)
    ImageDraw.Draw(mat).rounded_rectangle((2, 2, vung.size[0] - 3, vung.size[1] - 3), 12, fill=255)
    im.paste(vung, (x0 - 4, y0 - 4), mat.filter(ImageFilter.GaussianBlur(3)))

def chu(im, xy, co, mau, neo="mm", noi="JTuongTech"):
    ImageDraw.Draw(im).text(xy, noi, font=ImageFont.truetype(FONT, co), fill=mau, anchor=neo)

home = Image.open(vao / "jtuongtech_home_hero.png").convert("RGB")
va(home, (82, 195, 462, 318), 10)
chu(home, (92, 262), 62, (16, 62, 120), "lm")
va(home, (1206, 540, 1292, 574), 3)   # logo nhỏ trên áo blouse của ảnh minh họa
home.save(ra / "jtuongtech_home_hero.png")

nen = Image.open(vao / "jtuongtech_login_bg.png").convert("RGB")
va(nen, (752, 286, 1078, 430), 6)
chu(nen, (915, 356), 58, (20, 52, 112))
va(nen, (116, 682, 346, 752), 4)
chu(nen, (231, 718), 36, (22, 44, 96))
nen.save(ra / "jtuongtech_login_bg.png")

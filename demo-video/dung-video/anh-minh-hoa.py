#!/usr/bin/env python3
"""Vẽ một ảnh giống phim X-quang ngực bằng hình học, KHÔNG phải ảnh của người thật."""
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
N = 1000
def lop(ve, mo):
    a = Image.new("L", (N, N), 0); ve(ImageDraw.Draw(a)); return np.asarray(a.filter(ImageFilter.GaussianBlur(mo)), float) / 255
than = lop(lambda d: (d.rounded_rectangle((90, 150, 910, 1100), 230, fill=255), d.rectangle((400, 0, 600, 220), fill=255)), 26)
phoi = lop(lambda d: (d.polygon([(330, 190), (430, 260), (450, 520), (420, 760), (200, 800), (165, 620), (200, 380), (260, 240)], fill=255), d.polygon([(670, 190), (570, 260), (560, 500), (640, 690), (700, 790), (810, 790), (838, 620), (800, 380), (740, 240)], fill=255)), 22)
tim_ = lop(lambda d: (d.ellipse((430, 480, 700, 820), fill=255), d.rectangle((455, 200, 550, 820), fill=200)), 24)
song = lop(lambda d: [d.rounded_rectangle((474, y, 530, y + 38), 8, fill=230) for y in range(20, 980, 50)], 5)
def xuong(d):
    for i in range(9):
        y = 215 + i * 66
        for k in (-1, 1):
            p = [(502 + k * (36 + t * (300 + 9 * i)), y - 46 * np.sin(t * 2.5) + 120 * t * t) for t in np.linspace(0, 1, 40)]
            d.line(p, fill=255, width=19, joint="curve")
suon = lop(xuong, 5)
don = lop(lambda d: (d.line([(480, 235), (330, 190), (150, 215)], fill=255, width=24), d.line([(525, 235), (675, 190), (850, 215)], fill=255, width=24)), 6)
hoanh = lop(lambda d: (d.ellipse((150, 760, 480, 1100), fill=255), d.ellipse((560, 780, 860, 1100), fill=255)), 14)
v = .04 + .56 * than - .44 * phoi * than + .26 * tim_ + .12 * song + .12 * suon * than + .16 * don + .2 * hoanh
v += np.random.default_rng(3).normal(0, .012, v.shape)
im = Image.fromarray((np.clip(v, 0, 1) ** 1.05 * 235).astype("uint8")).filter(ImageFilter.GaussianBlur(1.1)).convert("RGB")
from PIL import ImageFont
d = ImageDraw.Draw(im); f = ImageFont.truetype("/System/Library/Fonts/Supplemental/Arial Unicode.ttf", 30)
d.text((24, 940), "HÌNH VẼ MINH HỌA", font=f, fill=(210, 210, 210)); im.save(sys.argv[1])

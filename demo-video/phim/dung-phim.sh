#!/usr/bin/env bash
# Dựng hai bản phim (ngang, dọc) từ ảnh đã quay. Dùng: dung-phim.sh [hinh|ghep]   "hinh" = giữ giọng cũ; "ghep" = chỉ trộn tiếng và ghép lại.
set -euo pipefail; cd "$(dirname "$0")"; GOC="$(cd ../.. && pwd)"; RT="$GOC/.runtime/demo"
export DEMO_WORK="$RT/phim" DEMO_ANH="$RT/video/anh" DEMO_FONT="$RT/build/frontend/node_modules/@fontsource-variable/inter/files" HF_HOME="$RT/giong/hf" HF_HUB_OFFLINE=1 PYTHONDONTWRITEBYTECODE=1
P="$RT/giong/venv/bin/python"; mkdir -p "$DEMO_WORK"
[ -x "$P" ] || { echo "Chưa có bộ giọng. Cài: python3 -m venv $RT/giong/venv && $P -m pip install vieneu==3.9.2, rồi chạy giong.py một lần khi có mạng." >&2; exit 1; }
[ -n "${1:-}" ] || "$P" giong.py "$DEMO_WORK" 5
[ "${1:-}" = ghep ] || { node synth.cjs & node gfx.cjs h & node gfx.cjs v & wait; }
node timeline.cjs; "$P" mix.py -15 "$DEMO_WORK"; node cut.cjs h & node cut.cjs v & wait
mkdir -p "$DEMO_WORK/ra"; cd "$DEMO_WORK"
for f in h:ngang v:doc; do ffmpeg -y -v error -i "video-${f%:*}.mp4" -i mix.wav -map 0:v -map 1:a -c:v copy -c:a aac -b:a 192k -ar 48000 -shortest -movflags +faststart -metadata:s:a:0 language=vie "ra/JTuongTech-demo-${f#*:}.mp4"; done
"$P" - <<'K'
import json
ts=lambda t:'%02d:%02d:%02d,%03d'%(t//3600,t//60%60,t%60,t%1*1000);C=[c for s in json.load(open('timeline.json'))['scenes'] for c in s['cues']]
open('ra/JTuongTech-demo.vi.srt','w').write('\n'.join(f"{i}\n{ts(c['at'])} --> {ts(c['at']+c['d']+.15)}\n{c['caption']}\n" for i,c in enumerate(C,1)))
K
echo "Xong: $DEMO_WORK/ra"

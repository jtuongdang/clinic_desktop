#!/usr/bin/env bash
# Dựng phim desktop ngang 1920×1080. Dùng sau quay-lai.sh: dung-phim.sh [hinh|ghep]
#   "sua <cảnh...>" = chỉ làm lại các cảnh nêu tên, lời không đổi.
#   "hinh" = giữ giọng đã tạo; "ghep" = giữ giọng và khung hình, chỉ trộn tiếng và ghép lại.
set -euo pipefail; cd "$(dirname "$0")"; GOC="$(cd ../.. && pwd)"; RT="$GOC/.runtime/demo"; LAM="$RT/phim-desktop"
export DEMO_WORK="$LAM/phim" DEMO_QUAY="$LAM/quay" DEMO_FONT="$RT/build/frontend/node_modules/@fontsource-variable/inter/files" HF_HOME="$RT/giong/hf" HF_HUB_OFFLINE=1 PYTHONDONTWRITEBYTECODE=1
P="$RT/giong/venv/bin/python"; mkdir -p "$DEMO_WORK"
[ -x "$P" ] || { echo "Chưa có bộ giọng, xem ../phim/dung-phim.sh." >&2; exit 1; }
[ ! -f "$RT/phim/lien-he.json" ] || cp "$RT/phim/lien-he.json" "$DEMO_WORK/"
[ -n "${1:-}" ] || "$P" giong.py "$DEMO_WORK" 5
SUA=(); if [ "${1:-}" = sua ]; then SUA=("${@:2}"); [ ${#SUA[@]} -gt 0 ] || { echo "Thiếu tên cảnh." >&2; exit 1; }; node ghep.cjs "${SUA[@]}"; fi
if [ "${1:-}" != ghep ] && [ "${1:-}" != sua ]; then
  node ghep.cjs; node gfx.cjs h
fi
node timeline.cjs; node chuong.cjs; "$P" ../phim/mix.py -15 "$DEMO_WORK"
node cut.cjs h ${SUA[@]+"${SUA[@]}"}
mkdir -p "$DEMO_WORK/ra" "$GOC/outputs/video-desktop"; cd "$DEMO_WORK"
ffmpeg -y -v error -i video-h.mp4 -i mix.wav -f ffmetadata -i chuong.txt -map 0:v -map 1:a -map_metadata 2 -map_chapters 2 -c:v copy -c:a aac -b:a 192k -ar 48000 -movflags +faststart -metadata:s:a:0 language=vie ra/JTuongTech-desktop-ngang.mp4
"$P" - <<'K'
import json
def ts(t):
    ms=round(t*1000)
    return '%02d:%02d:%02d,%03d'%(ms//3600000,ms//60000%60,ms//1000%60,ms%1000)
C=[c for s in json.load(open('timeline.json'))['scenes'] for c in s['cues']]
open('ra/JTuongTech-desktop.vi.srt','w').write('\n'.join(f"{i}\n{ts(c['at'])} --> {ts(c['at']+c['d']+.15)}\n{c['caption']}\n" for i,c in enumerate(C,1)))
K
cp ra/JTuongTech-desktop-ngang.mp4 ra/JTuongTech-desktop.vi.srt "$GOC/outputs/video-desktop/"; echo "Xong: $GOC/outputs/video-desktop"

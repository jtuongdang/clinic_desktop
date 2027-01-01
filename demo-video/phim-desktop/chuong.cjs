// Tạo mốc chương MP4 theo đúng thời điểm bắt đầu thẻ của mỗi phần.
const fs = require('node:fs');
const path = require('node:path');
const sections = require('./phan.json');
const work = process.env.DEMO_WORK;
const { total, scenes } = JSON.parse(fs.readFileSync(path.join(work, 'timeline.json')));
const chapters = scenes.filter(s => s.id === 'mo-dau' || /^phan-[0-9]+$/.test(s.id) || s.id === 'ket');
const titles = { 'mo-dau': 'Giới thiệu và đăng nhập', ket: 'Tổng kết và liên hệ' };
const metadata = [';FFMETADATA1', 'title=JTuongTech – Phần mềm quản lý phòng khám', 'artist=JTuongTech'];
for (const [i, scene] of chapters.entries()) {
  const title = titles[scene.id] || sections[Number(scene.id.slice(5))].ten;
  const end = chapters[i + 1]?.start ?? total;
  metadata.push('[CHAPTER]', 'TIMEBASE=1/1000', 'START=' + Math.round(scene.start * 1000),
    'END=' + Math.round(end * 1000), 'title=' + title);
}
fs.writeFileSync(path.join(work, 'chuong.txt'), metadata.join('\n') + '\n');

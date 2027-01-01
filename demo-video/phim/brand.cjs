// Màu, chữ và thẻ mở đầu, kết thúc. Không dùng logo theo yêu cầu.
const fs=require('node:fs'),path=require('node:path'),f=path.join(process.env.DEMO_WORK,'lien-he.json');
module.exports={name:'JTuongTech',logo:'',acc:'#7fe0d4',bg:'#08263f',c1:'#14648f',c2:'#1a5a52',
h1:'Bệnh nhân chờ lâu.<br><span>Hồ sơ cũ ở đâu?</span>',h2:'Đơn một nơi,<br><span>tiền một nẻo</span>',stamp:'Ở ĐÂU?',
papers:()=>[['Quầy tiếp đón','Số thứ tự','Đang chờ: 12',-.25],['Tủ hồ sơ','Bệnh án lần trước','Dị ứng: ?',.6,'lost'],['Sổ tay','Đơn thuốc','Viết tay',1.2],['Thu ngân','Tiền cuối ngày','Lệch 20.000đ',1.8]],
sub:V=>`Phần mềm quản lý${V?'<br>':' '}cả phòng khám`,points:['Đặt lịch, tới nơi là có số','Kê nhầm thuốc, phần mềm chặn','Tiền, thuốc, lương đều có sổ'],tag:'Một phần mềm, cả phòng khám',
lienHe:fs.existsSync(f)?JSON.parse(fs.readFileSync(f)).so||'':'',
note:V=>`Dữ liệu trong video là giả định,${V?'<br>':' '}không phải của người thật.`};

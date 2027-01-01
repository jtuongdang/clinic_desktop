// Giữ màu, chữ và thẻ của ../phim; chỉ đổi ba dòng cuối phim và ghi chú nguồn dữ liệu.
const goc=require('../phim/brand.cjs');
module.exports={...goc,
points:['Từ tiếp đón tới chốt lương','Kê trúng dị ứng, phần mềm cảnh báo','Tiền, thuốc, lương đều có sổ'],
note:V=>`Hồ sơ bệnh nhân trong video là giả định.${V?'<br>':' '}Phim X-quang mẫu: Mikael Häggström, CC0.`};

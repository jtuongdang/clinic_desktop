import type { Catalog, Doctor, Equipment } from '../types'
export const clinic = {
  name: 'Phòng khám Đa khoa Cần Thơ',
  phone: '0852988444',
  address: '128 Nguyễn Văn Cừ, Ninh Kiều, TP. Cần Thơ',
  hours: [7, 17],
  days: 'Thứ 2 – Chủ nhật',
  email: 'lienhe@dakhoacantho.example',
  parking: 'Xe máy vào cổng bên phải khu tiếp nhận. Ô tô xuống tầng hầm B1 theo biển chỉ dẫn.',
  stats: [
    ['35.000+', 'Lượt khám mỗi năm'],
    ['18', 'Phòng chức năng'],
    ['98%', 'Người bệnh hài lòng'],
  ],
  schedule: [
    ['Tiếp nhận & khám bệnh', '07:00 – 17:00'],
    ['Xét nghiệm', '07:00 – 16:30'],
    ['Chẩn đoán hình ảnh', '07:00 – 17:00'],
    ['Nhà thuốc', '07:00 – 18:00'],
  ],
  legal:
    'Phòng khám Đa khoa Cần Thơ • Giấy phép minh họa GP-MAU/PKĐK. Cần thay bằng thông tin pháp nhân, giấy phép hoạt động và người chịu trách nhiệm chuyên môn trước khi phát hành.',
  privacy:
    'Phòng khám cam kết chỉ sử dụng thông tin để tiếp nhận và quản lý lịch khám, giới hạn quyền truy cập theo nhiệm vụ. Bản thử nghiệm lưu phiếu, bao gồm thông tin sức khỏe, trong trình duyệt đến khi bạn xóa dữ liệu trang. Chỉ dùng dữ liệu giả. Khi kết nối máy chủ, hãy liên hệ phòng khám để yêu cầu cập nhật hoặc xóa thông tin.',
}
export const zones = [
  [
    'Đón tiếp',
    'Sảnh A · Tầng 1',
    'Quét mã lịch hẹn, đối chiếu thông tin và nhận số thứ tự tại quầy.',
  ],
  [
    'Khám bệnh',
    'Khu B · Tầng 1',
    'Bác sĩ thăm khám, ghi nhận bệnh sử và chỉ định cận lâm sàng khi cần.',
  ],
  [
    'Xét nghiệm',
    'Khu C · Tầng 1',
    'Lấy mẫu theo mã hồ sơ. Kết quả được chuyển về phòng khám qua hệ thống điện tử.',
  ],
  [
    'CĐHA & Thăm dò',
    'Khu D · Tầng 1',
    'Chụp CT, X-quang và thăm dò chức năng theo chỉ định của bác sĩ.',
  ],
  [
    'Nhà thuốc',
    'Sảnh E · Tầng 1',
    'Đối chiếu đơn điện tử, nhận thuốc và nghe dược sĩ hướng dẫn sử dụng.',
  ],
]
export const steps = [
  ['Đặt lịch trực tuyến', 'Chọn khoa, bác sĩ và giờ khám. Lưu mã QR trên phiếu hẹn.'],
  ['Đến quầy đón tiếp', 'Xuất trình mã QR cùng giấy tờ để nhận số thứ tự.'],
  ['Khám và làm xét nghiệm', 'Theo số thứ tự đến phòng khám và thực hiện chỉ định cận lâm sàng.'],
  [
    'Nhận kết quả và thuốc',
    'Bác sĩ giải thích kết quả, cập nhật bệnh án điện tử và gửi đơn đến nhà thuốc.',
  ],
]
export const faq = [
  [
    'Tôi có thể thay đổi giờ khám không?',
    'Tra cứu bằng mã hẹn hoặc số điện thoại, hủy lịch cũ rồi đặt lại khung giờ phù hợp.',
  ],
  [
    'Nếu quên mã hẹn thì làm thế nào?',
    'Chọn Tra cứu lịch hẹn và nhập số điện thoại đã đăng ký. Với bản thử nghiệm, hãy dùng đúng trình duyệt đã đặt lịch.',
  ],
  [
    'Tôi có thể đặt lịch cho người thân không?',
    'Có. Hãy điền thông tin của người đi khám và số điện thoại có thể liên hệ, sau khi được người đó đồng ý.',
  ],
  [
    'Giá gói khám có bao gồm dịch vụ phát sinh?',
    'Giá tham khảo chỉ gồm các hạng mục liệt kê. Quầy tiếp nhận sẽ thông báo chi phí bổ sung trước khi thực hiện.',
  ],
]
const departments = [
  'Nội tổng quát',
  'Ngoại khoa',
  'Nhi khoa',
  'Tai Mũi Họng',
  'Tim mạch',
  'Xét nghiệm',
  'CĐHA & Thăm dò',
].map((name, i) => ({ name, id: String(i + 1) }))
const profiles: [string, string, number, string, string, number[], string][] = [
  [
    'Nguyễn Minh Anh',
    'ThS.BS',
    12,
    'Nội khoa',
    'Quản lý bệnh mạn tính, khám sức khỏe định kỳ',
    [1, 2, 4, 6],
    '1',
  ],
  [
    'Trần Quốc Bảo',
    'BS.CKII',
    19,
    'Ngoại tổng hợp',
    'Ngoại tiêu hóa, tiểu phẫu ngoại trú',
    [1, 3, 4, 5, 6],
    '2',
  ],
  [
    'Lê Khánh Linh',
    'BS.CKI',
    10,
    'Nhi khoa',
    'Hô hấp nhi, theo dõi tăng trưởng',
    [0, 1, 2, 4, 5],
    '3',
  ],
  [
    'Phạm Đức Huy',
    'ThS.BS',
    14,
    'Nội soi tai mũi họng',
    'Viêm xoang, rối loạn thính lực',
    [0, 2, 3, 5, 6],
    '4',
  ],
  [
    'Võ Thu Hà',
    'TS.BS',
    21,
    'Siêu âm tim',
    'Tim mạch dự phòng, tăng huyết áp',
    [1, 2, 3, 5, 6],
    '5',
  ],
  [
    'Ngô Thanh Tùng',
    'BS.CKI',
    11,
    'Hóa sinh y học',
    'Hóa sinh máu, huyết học',
    [0, 1, 2, 3, 4, 5, 6],
    '6',
  ],
  [
    'Đỗ Ngọc Mai',
    'BS.CKII',
    17,
    'Chẩn đoán hình ảnh',
    'CT đa lát cắt, X-quang kỹ thuật số',
    [0, 1, 2, 3, 4, 5, 6],
    '7',
  ],
  [
    'Hoàng Gia Phúc',
    'BS.CKI',
    9,
    'Y học gia đình',
    'Tiêu hóa, chuyển hóa và dinh dưỡng',
    [0, 2, 3, 5, 6],
    '1',
  ],
]
const doctors: Doctor[] = profiles.map(
  ([name, title, years, certificate, focus, days, departmentId], i) => ({
    name,
    title,
    years,
    certificate,
    focus,
    days,
    departmentId,
    id: 'BS' + (i + 1),
  }),
)
const plans: [string, string[], number, number][] = [
  ['Khám sức khỏe tổng quát', ['Khám nội khoa', 'Công thức máu', 'Siêu âm bụng'], 90, 850000],
  ['Khám ngoại tổng hợp', ['Khám ngoại khoa', 'Siêu âm mô mềm', 'Tư vấn kết quả'], 45, 450000],
  [
    'Đánh giá sức khỏe trẻ em',
    ['Khám nhi', 'Đo chỉ số tăng trưởng', 'Tư vấn dinh dưỡng'],
    45,
    390000,
  ],
  ['Nội soi tai mũi họng', ['Khám chuyên khoa', 'Nội soi', 'Đọc kết quả'], 40, 420000],
  ['Tầm soát tim mạch', ['Khám tim mạch', 'Điện tâm đồ', 'Siêu âm tim'], 75, 990000],
  ['Kiểm tra chuyển hóa', ['Đường huyết', 'Mỡ máu', 'Chức năng gan, thận'], 60, 520000],
  ['Siêu âm tổng quát', ['Siêu âm ổ bụng', 'Siêu âm tuyến giáp', 'Đọc kết quả'], 40, 480000],
]
const packages = plans.map(([name, items, minutes, price], i) => ({
  name,
  items,
  minutes,
  price,
  id: 'G' + (i + 1),
  departmentId: String(i + 1),
}))
export const machines: Equipment[] = [
  {
    id: 'CT',
    photo: 0,
    name: 'Máy CT 128 lát cắt',
    zone: 'D01 · Chẩn đoán hình ảnh',
    purpose: 'Dựng ảnh cắt lớp các cơ quan và cấu trúc xương.',
    safety: 'Kiểm soát liều tia và sàng lọc trước chụp.',
    specs: {
      'Đầu thu': '128 lát',
      'Khoang chụp': '70 cm',
      'Vòng quay': '0,35 giây',
      'Trả kết quả': '60–90 phút',
    },
    points: [
      ['Vòng quét', 'Thu dữ liệu đa góc, hỗ trợ dựng ảnh lát mỏng.'],
      ['Bàn trượt', 'Điều chỉnh vị trí người bệnh theo trục quét.'],
      ['Bảng điều khiển', 'Hiển thị vị trí bàn và trạng thái chụp.'],
    ],
  },
  {
    id: 'DR',
    photo: 1,
    name: 'X-quang kỹ thuật số',
    zone: 'D02 · Chẩn đoán hình ảnh',
    purpose: 'Ghi hình lồng ngực và hệ xương khớp.',
    safety: 'Che chắn phòng chụp và kiểm định bức xạ định kỳ.',
    specs: {
      'Tấm thu': '43 × 43 cm',
      'Độ sâu': '16 bit',
      'Công suất': '50 kW',
      'Trả kết quả': '20–30 phút',
    },
    points: [
      ['Đầu phát', 'Định hướng chùm tia theo vùng khảo sát.'],
      ['Bàn chụp', 'Hỗ trợ cố định tư thế.'],
      ['Tấm thu', 'Truyền hình ảnh số trực tiếp về máy đọc.'],
    ],
  },
  {
    id: 'AU',
    photo: 2,
    name: 'Máy phân tích sinh hóa',
    zone: 'C02 · Xét nghiệm',
    purpose: 'Định lượng các chỉ số sinh hóa trong mẫu bệnh phẩm.',
    safety: 'Hiệu chuẩn, nội kiểm và quản lý mẫu bằng mã vạch.',
    specs: {
      'Công suất': '800 mẫu/giờ',
      'Khay mẫu': '100 vị trí',
      'Nhiệt độ': '37 °C',
      'Trả kết quả': '45–90 phút',
    },
    points: [
      ['Khoang phản ứng', 'Duy trì nhiệt độ ổn định khi phân tích.'],
      ['Khay mẫu', 'Phân tách các ống mẫu theo vị trí.'],
      ['Màn hình', 'Theo dõi tiến độ và cảnh báo sai lệch.'],
    ],
  },
]
export const mock: Catalog = { departments, doctors, packages, equipment: machines }
export const shifts = [
  '07:00',
  '07:30',
  '08:00',
  '08:30',
  '09:00',
  '09:30',
  '10:00',
  '10:30',
  '11:00',
  '13:00',
  '13:30',
  '14:00',
  '14:30',
  '15:00',
  '15:30',
  '16:00',
]
export const banners = [
  { title: 'LẮNG NGHE TRÁI TIM', lead: 'Chủ động', focus: 'TẦM SOÁT TIM MẠCH', packageId: 'G5' },
  { title: 'SỨC KHỎE GIA ĐÌNH', lead: 'An tâm với', focus: 'KHÁM TỔNG QUÁT', packageId: 'G1' },
  { title: 'ĐỒNG HÀNH CÙNG BÉ', lead: 'Quan tâm', focus: 'SỨC KHỎE TRẺ EM', packageId: 'G3' },
  { title: 'KIỂM TRA CHUYỂN HÓA', lead: 'Khám phá', focus: 'GÓI XÉT NGHIỆM', packageId: 'G6' },
  { title: 'CHẨN ĐOÁN HÌNH ẢNH', lead: 'Tìm hiểu', focus: 'SIÊU ÂM TỔNG QUÁT', packageId: 'G7' },
]
export const strengths = [
  [
    'Bác sĩ giàu kinh nghiệm',
    'Từ buổi khám đầu tiên đến lần tái khám, bác sĩ lắng nghe những thay đổi trong sức khỏe của bạn, giải thích kết quả và cùng bạn lựa chọn hướng điều trị.',
  ],
  [
    'Chăm sóc toàn diện',
    'Bạn có thể khám chuyên khoa, làm xét nghiệm, chụp chiếu và nhận thuốc trong cùng một cơ sở. Đội ngũ điều dưỡng hướng dẫn bạn ở từng bước.',
  ],
  [
    'Công nghệ chẩn đoán',
    'Hệ thống CT đa lát cắt, X-quang kỹ thuật số và máy phân tích sinh hóa hỗ trợ bác sĩ đối chiếu kết quả cận lâm sàng ngay tại phòng khám.',
  ],
  [
    'Bệnh án điện tử',
    'Các lần khám và kết quả được liên kết trong một hồ sơ để bác sĩ theo dõi quá trình điều trị. Phòng khám cam kết bảo mật thông tin và giới hạn truy cập theo nhiệm vụ.',
  ],
]

// Nội dung biên tập mẫu, liên kết bằng mã khoa thay vì vị trí trong danh sách.
export const specialties: Record<
  string,
  {
    color: string
    photo: number
    tagline: string
    intro: string
    audience: string
    preparation: string
    technology: string
    description: string
    notes: string[]
  }
> = {
  '1': {
    color: '#0074b9',
    photo: 0,
    tagline: 'Chăm sóc sức khỏe từ những lần khám định kỳ',
    intro:
      'Khoa Nội tổng quát tiếp nhận người đến kiểm tra sức khỏe định kỳ, theo dõi bệnh mạn tính hoặc cần tư vấn khi chưa biết nên khám chuyên khoa nào. Bác sĩ dành thời gian tìm hiểu tiền sử, thói quen sinh hoạt và những thay đổi gần đây của bạn.',
    audience:
      'Người trưởng thành muốn kiểm tra sức khỏe định kỳ hoặc đối chiếu các chỉ số với lần khám trước.',
    preparation:
      'Mang theo kết quả xét nghiệm gần nhất, danh sách thuốc đang dùng và sổ theo dõi sức khỏe nếu có.',
    technology: 'Hồ sơ sức khỏe điện tử',
    description:
      'Kết quả xét nghiệm và hình ảnh được lưu theo ngày khám. Bác sĩ có thể đối chiếu các lần đo và giải thích từng thay đổi ngay trong buổi tư vấn.',
    notes: [
      'Trao đổi bệnh sử, đo chỉ số cơ bản và khám lâm sàng.',
      'Phân tích các nhóm tế bào trong mẫu máu.',
      'Ghi nhận hình ảnh các cơ quan trong ổ bụng.',
    ],
  },
  '2': {
    color: '#186d86',
    photo: 1,
    tagline: 'Thăm khám ngoại khoa và theo dõi sau can thiệp',
    intro:
      'Khoa Ngoại tiếp nhận các vấn đề về mô mềm, ngoại tiêu hóa và nhu cầu tái khám sau thủ thuật. Tại buổi khám, bác sĩ xem lại diễn tiến, kiểm tra vùng cần khám và trao đổi hướng xử trí với người bệnh.',
    audience: 'Người cần đánh giá một vấn đề ngoại khoa hoặc tái khám theo hẹn sau thủ thuật.',
    preparation: 'Mang giấy ra viện, tóm tắt thủ thuật, phim chụp và phiếu hẹn tái khám nếu có.',
    technology: 'Siêu âm mô mềm',
    description:
      'Hình ảnh siêu âm được chuyển về phòng khám để bác sĩ đối chiếu với vị trí cần kiểm tra. Kết quả và ghi chú theo dõi được trả cùng hồ sơ.',
    notes: [
      'Kiểm tra vùng cần khám và rà soát tiền sử can thiệp.',
      'Khảo sát vùng mô mềm theo yêu cầu của bác sĩ.',
      'Giải thích hình ảnh và kế hoạch theo dõi.',
    ],
  },
  '3': {
    color: '#996207',
    photo: 2,
    tagline: 'Đồng hành cùng gia đình qua từng giai đoạn lớn lên của trẻ',
    intro:
      'Khoa Nhi có không gian khám dành cho trẻ và người chăm sóc. Bác sĩ trao đổi cùng gia đình về giấc ngủ, bữa ăn và quá trình phát triển của trẻ trước khi tiến hành thăm khám.',
    audience:
      'Gia đình muốn kiểm tra sức khỏe của trẻ, theo dõi tăng trưởng và trao đổi về dinh dưỡng.',
    preparation:
      'Chuẩn bị sổ theo dõi tăng trưởng, sổ tiêm chủng và thông tin về các lần khám trước của trẻ.',
    technology: 'Biểu đồ tăng trưởng điện tử',
    description:
      'Các lần đo chiều cao và cân nặng được sắp xếp theo thời gian. Gia đình có thể trao đổi với bác sĩ về diễn tiến của trẻ qua từng lần khám.',
    notes: [
      'Trao đổi cùng người chăm sóc và khám lâm sàng cho trẻ.',
      'Ghi nhận chiều cao, cân nặng để theo dõi theo tuổi.',
      'Trao đổi về bữa ăn và thói quen sinh hoạt của trẻ.',
    ],
  },
  '4': {
    color: '#3863a1',
    photo: 3,
    tagline: 'Chăm sóc thính giác, giọng nói và đường hô hấp trên',
    intro:
      'Khoa Tai Mũi Họng khám các vấn đề về tai, mũi xoang, họng và thanh quản. Người bệnh có thể xem hình ảnh nội soi và trao đổi trực tiếp với bác sĩ về kết quả.',
    audience: 'Người cần khám tai mũi họng và nội soi theo đánh giá của bác sĩ.',
    preparation:
      'Mang các hình ảnh nội soi cũ, đơn thuốc và kết quả đo thính lực nếu đã thực hiện.',
    technology: 'Nội soi tai mũi họng',
    description:
      'Camera nội soi kết nối với màn hình tại phòng khám. Bác sĩ có thể lưu lại các khung hình cần thiết để giải thích kết quả và đối chiếu khi tái khám.',
    notes: [
      'Ghi nhận triệu chứng và khám tai, mũi, họng.',
      'Quan sát vùng cần khảo sát bằng ống nội soi theo chỉ định.',
      'Xem hình ảnh và nhận tư vấn từ bác sĩ chuyên khoa.',
    ],
  },
  '5': {
    color: '#a32d36',
    photo: 4,
    tagline: 'Khám và theo dõi sức khỏe tim mạch',
    intro:
      'Khoa Tim mạch tiếp nhận người khám định kỳ, theo dõi huyết áp và đánh giá sức khỏe tim mạch. Bác sĩ kết hợp thông tin bệnh sử với điện tâm đồ và hình ảnh siêu âm để trao đổi kết quả cùng bạn.',
    audience:
      'Người trưởng thành có nhu cầu khám tim mạch định kỳ hoặc theo dõi theo hẹn của bác sĩ.',
    preparation:
      'Mang sổ đo huyết áp, điện tâm đồ hoặc phiếu siêu âm tim cũ và danh sách thuốc đang dùng.',
    technology: 'Điện tâm đồ và siêu âm tim',
    description:
      'Điện tâm đồ ghi lại hoạt động điện của tim. Hình ảnh siêu âm được lưu trong cùng hồ sơ để bác sĩ xem và so sánh với những lần khám trước.',
    notes: [
      'Khám lâm sàng và ghi nhận chỉ số huyết áp.',
      'Ghi nhận hoạt động điện của tim trong lúc nghỉ.',
      'Khảo sát hình ảnh tim và trao đổi kết quả với bác sĩ.',
    ],
  },
  '6': {
    color: '#007867',
    photo: 5,
    tagline: 'Theo dõi mẫu xét nghiệm từ tiếp nhận đến trả kết quả',
    intro:
      'Khoa Xét nghiệm tiếp nhận mẫu theo mã hồ sơ và thực hiện các xét nghiệm huyết học, hóa sinh. Phiếu kết quả được chuyển về đúng phòng khám để bác sĩ giải thích cho người bệnh.',
    audience:
      'Người có nhu cầu kiểm tra các chỉ số chuyển hóa hoặc làm lại xét nghiệm theo lịch hẹn.',
    preparation:
      'Chuẩn bị phiếu chỉ định nếu có. Liên hệ phòng khám để xác nhận yêu cầu lấy mẫu cho từng xét nghiệm.',
    technology: 'Máy phân tích sinh hóa tự động',
    description:
      'Mã vạch liên kết ống mẫu với hồ sơ người khám. Kỹ thuật viên theo dõi tiến độ và kiểm tra kết quả trước khi chuyển phiếu về phòng khám.',
    notes: [
      'Định lượng glucose trong mẫu máu.',
      'Đo các chỉ số lipid trong máu.',
      'Phân tích nhóm chỉ số sinh hóa về gan và thận.',
    ],
  },
  '7': {
    color: '#28548a',
    photo: 6,
    tagline: 'Chẩn đoán hình ảnh và thăm dò chức năng',
    intro:
      'Khoa Chẩn đoán hình ảnh và Thăm dò chức năng thực hiện siêu âm, X-quang và chụp CT theo chỉ định. Kỹ thuật viên hướng dẫn từng bước tại phòng máy và chuyển hình ảnh đến bác sĩ đọc kết quả.',
    audience:
      'Người cần siêu âm ổ bụng và tuyến giáp theo nhu cầu kiểm tra hoặc giấy hẹn của bác sĩ.',
    preparation:
      'Mang phim, đĩa chụp hoặc phiếu siêu âm trước đây. Hỏi quầy tiếp nhận về cách chuẩn bị cho từng vùng khảo sát.',
    technology: 'Hệ thống lưu trữ hình ảnh',
    description:
      'Kết quả siêu âm và hình ảnh chụp được liên kết với hồ sơ điện tử. Bác sĩ có thể tra cứu theo ngày thực hiện và vùng khảo sát.',
    notes: [
      'Ghi hình các cơ quan trong vùng bụng.',
      'Khảo sát hình ảnh tuyến giáp.',
      'Bác sĩ đọc hình ảnh và trả phiếu kết quả.',
    ],
  },
}
export const biographies: Record<string, string> = {
  BS1: 'Bác sĩ Minh Anh theo dõi sức khỏe người trưởng thành qua các lần khám định kỳ. Trong buổi tư vấn, bác sĩ cùng người bệnh đối chiếu kết quả cũ và lập danh sách các chỉ số cần theo dõi.',
  BS2: 'Bác sĩ Quốc Bảo phụ trách thăm khám ngoại tiêu hóa và tư vấn trước tiểu phẫu. Bác sĩ cũng tiếp nhận tái khám để đánh giá quá trình hồi phục sau can thiệp.',
  BS3: 'Bác sĩ Khánh Linh thường xuyên làm việc cùng các gia đình có con nhỏ. Bác sĩ theo dõi vấn đề hô hấp ở trẻ, ghi nhận các mốc tăng trưởng và giải đáp thắc mắc của cha mẹ.',
  BS4: 'Bác sĩ Đức Huy thăm khám tai mũi họng, thực hiện nội soi và tư vấn về thính lực. Hình ảnh nội soi được dùng để giải thích kết quả ngay tại phòng khám.',
  BS5: 'Bác sĩ Thu Hà tập trung vào tim mạch dự phòng và theo dõi huyết áp. Bác sĩ cùng người bệnh xem lại nhật ký huyết áp, điện tâm đồ và kết quả siêu âm tim qua từng lần khám.',
  BS6: 'Bác sĩ Thanh Tùng phụ trách chuyên môn xét nghiệm hóa sinh, phối hợp cùng kỹ thuật viên kiểm tra mẫu và đối chiếu kết quả với bác sĩ điều trị.',
  BS7: 'Bác sĩ Ngọc Mai đọc hình ảnh CT đa lát cắt và X-quang kỹ thuật số. Bác sĩ phối hợp với các khoa lâm sàng để đối chiếu phim chụp qua từng lần kiểm tra.',
  BS8: 'Bác sĩ Gia Phúc tiếp nhận người bệnh có nhu cầu tư vấn về tiêu hóa và chuyển hóa. Bác sĩ quan tâm đến mối liên hệ giữa sinh hoạt hằng ngày và sức khỏe của từng thành viên trong gia đình.',
}
export const titles: Record<string, string> = {
  'BS.CKI': 'Bác sĩ chuyên khoa I',
  'BS.CKII': 'Bác sĩ chuyên khoa II',
  'ThS.BS': 'Thạc sĩ, Bác sĩ',
  'TS.BS': 'Tiến sĩ, Bác sĩ',
}

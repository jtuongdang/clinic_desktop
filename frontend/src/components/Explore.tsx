import { useState } from 'react'
import {
  ArrowRight,
  ChevronRight,
  CalendarDays,
  ChevronDown,
  ClipboardCheck,
  FileHeart,
  MapPin,
  Navigation,
  Stethoscope,
} from 'lucide-react'
import { Heading, Notice } from './Shared'
import { ScenePhoto } from './Details'
import { clinic, faq, steps, zones } from '../data/mockClinicData'
import type { Equipment, Book } from '../types'
export function About() {
  const [i, set] = useState(0)
  return (
    <section id="gioi-thieu" className="wrap">
      <Heading tag="Về phòng khám">Không gian Phòng khám Đa khoa Cần Thơ</Heading>
      <div className="split">
        <div>
          <p>
            Chúng tôi hướng tới một hành trình khám liền mạch. Từ tiếp nhận, khám lâm sàng đến xét
            nghiệm và chẩn đoán hình ảnh, kết quả được liên kết trong cùng bệnh án điện tử. Thông
            tin của bạn được bảo mật và chỉ dành cho nhân sự có thẩm quyền.
          </p>
          <div className="stats">
            {clinic.stats.map(([v, k]) => (
              <div key={k}>
                <b>{v}</b>
                {k}
              </div>
            ))}
          </div>
          <h3>Các khu chức năng</h3>
          <div className="zone-menu">
            {zones.map(([name, location], j) => (
              <button key={name} aria-pressed={i === j} onClick={() => set(j)}>
                <MapPin />
                {name}
                <span>{location}</span>
                <ChevronRight />
              </button>
            ))}
          </div>
        </div>
        <div className="zone-info" aria-live="polite">
          {i > 2 ? (
            <EquipmentPhoto index={i === 3 ? 0 : 3} label={zones[i][0]} />
          ) : (
            <ScenePhoto id={['reception', '1', '6'][i]} label={zones[i][0]} />
          )}
          <h3>{zones[i][0]}</h3>
          <p>{zones[i][1]}</p>
          <p>{zones[i][2]}</p>
        </div>
      </div>
    </section>
  )
}
function EquipmentPhoto({ index, label }: { index: number; label: string }) {
  return (
    <div
      className="scene-photo equipment-photo"
      role="img"
      aria-label={label + ' (ảnh minh họa)'}
      style={{ backgroundPosition: (index % 2 ? '100%' : '0') + ' ' + (index >= 2 ? '100%' : '0') }}
    />
  )
}
export function EquipmentGallery({ list }: { list: Equipment[] }) {
  const [n, set] = useState(0)
  const item = list[n]
  return (
    <div className="wrap equipment">
      <h2 className="centered">Công nghệ chẩn đoán</h2>
      <div className="chapter">
        {list.map((v, i) => (
          <button key={v.id} aria-pressed={i === n} onClick={() => set(i)}>
            {v.name}
          </button>
        ))}
      </div>
      {item ? (
        <div className="equipment-detail" key={item.id}>
          <div>
            <EquipmentPhoto index={item.photo ?? n} label={item.name} />
            <h3>{item.name}</h3>
            <p>
              <MapPin size={17} />
              {item.zone}
            </p>
          </div>
          <div>
            <h2>Thông tin thiết bị</h2>
            <p>{item.purpose}</p>
            <dl>
              {Object.entries(item.specs).map(([k, v]) => (
                <div className="contents" key={k}>
                  <dt>{k}</dt>
                  <dd>{v}</dd>
                </div>
              ))}
            </dl>
            <p>
              <b>An toàn</b> · {item.safety}
            </p>
            {item.points.map(([name, info]) => (
              <details key={name}>
                <summary>
                  {name}
                  <ChevronDown />
                </summary>
                <p>{info}</p>
              </details>
            ))}
            <a className="link mt-5" href={'#chuyen-khoa/' + (item.id === 'AU' ? '6' : '7')}>
              Xem chuyên khoa <ArrowRight />
            </a>
          </div>
        </div>
      ) : (
        <Notice text="Chưa có thông tin thiết bị." />
      )}
    </div>
  )
}
export function Guide({ book, contact = false }: { book: Book; contact?: boolean }) {
  const [insurance, set] = useState(true)
  const map = encodeURIComponent(clinic.address)
  return (
    <>
      {!contact && (
        <section className="wrap" id="huong-dan">
          <Heading tag="Hướng dẫn người bệnh">Quy trình khám bệnh</Heading>
          <div className="steps">
            {steps.map(([name, desc], i) => {
              const Icon = [CalendarDays, ClipboardCheck, Stethoscope, FileHeart][i]
              return (
                <div key={name}>
                  <Icon className="feature" />
                  <h3>
                    0{i + 1} · {name}
                  </h3>
                  <p>{desc}</p>
                </div>
              )
            })}
          </div>
          <div className="papers">
            <div>
              <h3>Giấy tờ cần mang</h3>
              <div className="tabs">
                <button aria-pressed={insurance} onClick={() => set(true)}>
                  BHYT
                </button>
                <button aria-pressed={!insurance} onClick={() => set(false)}>
                  Viện phí
                </button>
              </div>
            </div>
            {insurance ? (
              <p>
                Chuẩn bị căn cước tích hợp BHYT hoặc thẻ BHYT kèm giấy tờ nhận diện có ảnh, giấy
                chuyển cơ sở hoặc hẹn khám lại nếu có. Quyền lợi sẽ được đối chiếu tại quầy.{' '}
                <a
                  className="link"
                  target="_blank"
                  rel="noreferrer"
                  href="https://baohiemxahoi.gov.vn/tintuc/Pages/linh-vuc-bao-hiem-y-te.aspx?CateID=169&ItemID=26307"
                >
                  Hướng dẫn của BHXH Việt Nam
                </a>
              </p>
            ) : (
              <p>
                Mang giấy tờ tùy thân, mã hẹn, đơn thuốc và kết quả khám trước đây nếu có. Chuẩn bị
                phương thức thanh toán chi phí tại quầy.
              </p>
            )}
            <button className="primary" onClick={() => book()}>
              Đặt lịch khám <ArrowRight />
            </button>
          </div>
        </section>
      )}
      <section className="band" id="ho-tro">
        <div className="wrap split">
          <div>
            <Heading tag="Hỗ trợ">Câu hỏi thường gặp</Heading>
            {faq.map(([q, a]) => (
              <details key={q}>
                <summary>
                  {q}
                  <ChevronDown size={20} />
                </summary>
                <p>{a}</p>
              </details>
            ))}
          </div>
          <div id="lien-he">
            <Heading tag={clinic.days}>Giờ làm việc & liên hệ</Heading>
            {clinic.schedule.map(([name, hours]) => (
              <div className="line" key={name}>
                {name}
                <span className="mono">{hours}</span>
              </div>
            ))}
            <div className="location">
              <h3>
                <MapPin />
                {clinic.address}
              </h3>
              <p>{clinic.parking}</p>
              <div className="row mt-4">
                <a
                  className="link"
                  href={'https://www.google.com/maps/search/?api=1&query=' + map}
                  target="_blank"
                  rel="noreferrer"
                >
                  Xem bản đồ
                </a>
                <a
                  className="link"
                  href={'https://www.google.com/maps/dir/?api=1&destination=' + map}
                  target="_blank"
                  rel="noreferrer"
                >
                  <Navigation />
                  Chỉ đường
                </a>
              </div>
            </div>
            <a className="link mt-4" href={'tel:' + clinic.phone}>
              Tổng đài {clinic.phone}
            </a>
          </div>
        </div>
      </section>
    </>
  )
}
export function Reading() {
  return (
    <section className="wrap reading">
      <h2>Chuẩn bị cho buổi khám</h2>
      {[
        [
          'Theo dõi sức khỏe giữa hai lần khám',
          'Ghi lại những thay đổi bạn nhận thấy, thời điểm xuất hiện và ảnh hưởng đến sinh hoạt. Khi đi khám, mang theo sổ theo dõi, kết quả gần nhất và danh sách thuốc đang dùng để bác sĩ đối chiếu.',
        ],
        [
          'Đưa trẻ đi khám lần đầu',
          'Chuẩn bị sổ tiêm chủng, sổ theo dõi tăng trưởng và thông tin về các lần khám gần đây. Hãy kể trước cho trẻ những việc sẽ diễn ra ở phòng khám bằng lời nói đơn giản, phù hợp với độ tuổi.',
        ],
        [
          'Những câu hỏi nên chuẩn bị trước khi nhận kết quả',
          'Bạn có thể hỏi bác sĩ từng chỉ số có ý nghĩa gì với mình, khi nào cần quay lại và cách liên hệ nếu có thắc mắc. Hãy ghi lại những điều còn chưa rõ trước khi rời phòng khám.',
        ],
      ].map(([q, a]) => (
        <details key={q}>
          <summary>
            {q}
            <ChevronDown />
          </summary>
          <p>{a}</p>
        </details>
      ))}
      <a className="link mt-5" href="#huong-dan">
        Xem quy trình khám <ArrowRight />
      </a>
    </section>
  )
}

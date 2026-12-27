import { useState, type CSSProperties, type ReactNode } from 'react'
import {
  ArrowRight,
  CalendarDays,
  ChevronDown,
  Clock3,
  GraduationCap,
  Hospital,
  MapPin,
  Phone,
  Search,
  Stethoscope,
  ClipboardList,
  RotateCcw,
} from 'lucide-react'
import { biographies, clinic, specialties, titles } from '../data/mockClinicData'
import { displayDate, plus, price, week, weekday } from '../services/clinicApi'
import type { Book, Catalog, Department, Doctor, Package } from '../types'
import { Notice } from './Shared'
import { SelectMenu } from './SelectMenu'

type Props = { data: Catalog; book: Book }
export const normalize = (s: string) =>
  s.normalize('NFD').toLowerCase().replace(/\p{M}/gu, '').replaceAll('đ', 'd').trim()
export function ScenePhoto({ id, label }: { id: string; label: string }) {
  const i = specialties[id]?.photo ?? 7
  return (
    <div
      className="scene-photo"
      role="img"
      aria-label={label + ' (ảnh minh họa)'}
      style={{
        backgroundImage: 'url(./images/khoa-' + (1 + Math.floor(i / 4)) + '.jpg)',
        backgroundPosition: (i % 2 ? '100%' : '0') + ' ' + (i % 4 >= 2 ? '100%' : '0'),
      }}
    />
  )
}
export function Portrait({ data, doctor }: { data: Catalog; doctor: Doctor }) {
  const i = data.doctors.indexOf(doctor)
  return (
    <div
      className="portrait"
      role="img"
      aria-label={'Ảnh minh họa bác sĩ ' + doctor.name}
      style={
        {
          '--face-x': (i % 4) * 32.6 + 1.1 + '%',
          '--face-y': i >= 4 ? '-53%' : '-3%',
        } as CSSProperties
      }
    />
  )
}
function Split({
  id,
  title,
  children,
  reverse = false,
}: {
  id: string
  title: string
  children: ReactNode
  reverse?: boolean
}) {
  return (
    <div className={'story ' + (reverse ? 'reversed' : '')}>
      <div>
        <h2>{title}</h2>
        {children}
      </div>
      <ScenePhoto id={id} label={title} />
    </div>
  )
}
export function DoctorList({ data, doctors, book }: { doctors: Doctor[] } & Props) {
  return (
    <div className="directory">
      {doctors.map((d) => (
        <article className="physician" key={d.id}>
          <a href={'#bac-si/' + d.id} aria-label={'Xem hồ sơ ' + d.name}>
            <Portrait data={data} doctor={d} />
          </a>
          <div>
            <a href={'#bac-si/' + d.id}>
              <b>{d.name}</b>
            </a>
            <p>
              <GraduationCap />
              {titles[d.title] || d.title}
            </p>
            <p>
              <Stethoscope />
              {data.departments.find((v) => v.id === d.departmentId)?.name}
            </p>
            <p>
              <Clock3 />
              {d.years} năm kinh nghiệm
            </p>
            <div className="inline-links">
              <a className="link" href={'#bac-si/' + d.id}>
                Xem hồ sơ <ArrowRight />
              </a>
              <button
                className="reserve"
                onClick={() => book({ doctorId: d.id, departmentId: d.departmentId })}
              >
                Đặt lịch
              </button>
            </div>
          </div>
        </article>
      ))}
    </div>
  )
}
export function SpecialtyIndex({ data }: { data: Catalog }) {
  const [term, search] = useState('')
  const rows = data.departments.filter((d) =>
    normalize(d.name + ' ' + (specialties[d.id]?.tagline ?? '')).includes(normalize(term)),
  )
  return (
    <div className="wrap">
      <div className="list-tools">
        <h2>Danh sách chuyên khoa</h2>
        <label className="typebox">
          <Search />
          <input
            type="search"
            aria-label="Tìm chuyên khoa"
            placeholder="Tìm chuyên khoa"
            value={term}
            onChange={(e) => search(e.target.value)}
          />
        </label>
      </div>
      <div className="specialties">
        {rows.map((d) => (
          <a href={'#chuyen-khoa/' + d.id} key={d.id}>
            <ScenePhoto id={d.id} label={d.name} />
            <div>
              <h3>
                {d.name} <ArrowRight />
              </h3>
              <p>{specialties[d.id]?.tagline}</p>
            </div>
          </a>
        ))}
      </div>
      {!rows.length && <Notice text="Không tìm thấy chuyên khoa phù hợp." />}
    </div>
  )
}
export function Specialty({ data, dept, book }: { dept: Department } & Props) {
  const [tab, set] = useState(0)
  const info = specialties[dept.id],
    plans = data.packages.filter((p) => p.departmentId === dept.id),
    doctors = data.doctors.filter((d) => d.departmentId === dept.id)
  const services = [...new Set(plans.flatMap((p) => p.items))]
  const register = (
    <button className="reserve" onClick={() => book({ departmentId: dept.id })}>
      <CalendarDays />
      Đặt khám {dept.name}
    </button>
  )
  return (
    <div
      className="wrap specialty"
      style={{ '--tone': info?.color || 'var(--sea)' } as CSSProperties}
    >
      <h2 className="centered">{info?.tagline || dept.name}</h2>
      <div className="chapter">
        {['Tổng quan', 'Dịch vụ', 'Công nghệ', 'Danh sách bác sĩ'].map((label, i) => (
          <button key={label} aria-pressed={tab === i} onClick={() => set(i)}>
            {label}
          </button>
        ))}
      </div>
      {tab === 0 && (
        <>
          <Split title="Tổng quan" id={dept.id}>
            <p>{info?.intro || dept.name}</p>
            <p>{info?.audience}</p>
            {register}
          </Split>
          <Split reverse id="reception" title="Chuẩn bị trước khi khám">
            <p>{info?.preparation}</p>
            <p>
              Khi đến {clinic.name}, bạn hãy xuất trình mã hẹn tại quầy đón tiếp để nhận số thứ tự
              và hướng dẫn đến phòng khám.
            </p>
            <a className="link" href="#huong-dan">
              Quy trình khám bệnh <ArrowRight />
            </a>
          </Split>
        </>
      )}
      {tab === 1 && (
        <>
          <Split title={'Dịch vụ ' + dept.name} id={dept.id}>
            <ul>
              {services.map((name) => (
                <li key={name}>{name}</li>
              ))}
            </ul>
            {register}
          </Split>
          {plans.map((p) => (
            <PlanRow key={p.id} plan={p} book={book} reverse />
          ))}
        </>
      )}
      {tab === 2 && (
        <Split title={info?.technology || 'Trang thiết bị'} id={dept.id}>
          <p>{info?.description}</p>
          <a className="link" href="#thiet-bi">
            Xem trang thiết bị <ArrowRight />
          </a>
        </Split>
      )}
      {tab === 3 &&
        (doctors.length ? (
          <DoctorList data={data} doctors={doctors} book={book} />
        ) : (
          <Notice text="Chưa có lịch bác sĩ của khoa này." />
        ))}
    </div>
  )
}
export function Profile({ doctor: d, data, book }: { doctor: Doctor } & Props) {
  const dept = data.departments.find((v) => v.id === d.departmentId)
  const plans = data.packages.filter((v) => v.departmentId === d.departmentId)
  const [day, choose] = useState('')
  const title = titles[d.title] ?? d.title
  const register = () =>
    book({ doctorId: d.id, departmentId: d.departmentId, ...(day ? { date: day } : {}) })
  return (
    <div className="wrap profile-page">
      <div className="bio">
        <div className="bio-head">
          <Portrait data={data} doctor={d} />
          <div>
            <strong>{title}</strong>
            <h1>{d.name}</h1>
            <p>
              <Clock3 /> {d.years} năm kinh nghiệm
            </p>
            <button className="reserve" onClick={register}>
              <CalendarDays />
              Đăng ký khám
            </button>
          </div>
        </div>
        <h3>Giới thiệu</h3>
        <p>{biographies[d.id] || d.focus}</p>
        <p>
          Bác sĩ có {d.years} năm kinh nghiệm trong lĩnh vực {d.certificate.toLowerCase()}. Bạn có
          thể chọn ngày trực bên dưới để xem giờ khám còn trống.
        </p>
        <h3>Lịch khám trong 7 ngày tới</h3>
        <div className="rota">
          {Array.from({ length: 7 }, (_, i) => plus(i + 1)).map((date) => (
            <button
              key={date}
              disabled={!d.days.includes(weekday(date))}
              aria-pressed={day === date}
              onClick={() => choose(day === date ? '' : date)}
            >
              <span>{week[weekday(date)]}</span>
              <b>{displayDate(date).slice(0, 5)}</b>
            </button>
          ))}
        </div>
        <p className="muted">Ngày màu xám là ngày bác sĩ không trực.</p>
        <button className="reserve" onClick={register}>
          {day ? 'Xem giờ khám ngày ' + displayDate(day) : 'Đặt lịch với bác sĩ này'}
          <ArrowRight />
        </button>
      </div>
      <div className="credentials">
        <h3>Chức vụ</h3>
        <p>Bác sĩ chuyên khoa {dept?.name}</p>
        <h3>Chuyên khoa</h3>
        <a className="link" href={'#chuyen-khoa/' + d.departmentId}>
          {dept?.name}
          <ArrowRight />
        </a>
        <h3>Nơi làm việc</h3>
        <p>{clinic.name}</p>
        <p>{clinic.address}</p>
        <h3>Dịch vụ</h3>
        {plans.map((p) => (
          <div key={p.id}>
            <p>{p.items.join(' · ')}</p>
            <a href={'#goi-kham/' + p.id} className="link">
              Xem gói {p.name.toLowerCase()} <ArrowRight />
            </a>
          </div>
        ))}
        <details open>
          <summary>
            Đào tạo và chứng chỉ <ChevronDown />
          </summary>
          <p>
            {title} · {dept?.name}
          </p>
          <p>Chứng chỉ chuyên môn · {d.certificate}</p>
        </details>
        <details open>
          <summary>
            Kinh nghiệm chuyên môn <ChevronDown />
          </summary>
          <p>{d.focus}</p>
        </details>
        <details>
          <summary>
            Lịch làm việc <ChevronDown />
          </summary>
          <p>
            {d.days.map((i) => week[i]).join(', ')}
            <br />
            Ca sáng 07:00 – 11:30 · Ca chiều 13:00 – 16:30
          </p>
        </details>
      </div>
    </div>
  )
}
function PlanRow({ plan: p, book, reverse }: { plan: Package; book: Book; reverse: boolean }) {
  return (
    <Split title={p.name} id={p.departmentId} reverse={reverse}>
      <p>{specialties[p.departmentId]?.audience}</p>
      <p>{p.items.join(' · ')}</p>
      <p className="cost">
        <Clock3 />
        {p.minutes} phút <b>{price(p.price)}</b>
      </p>
      <div className="inline-links">
        <a href={'#goi-kham/' + p.id} className="link">
          Xem chi tiết <ArrowRight />
        </a>
        <button
          className="reserve"
          onClick={() => book({ departmentId: p.departmentId, packageId: p.id })}
        >
          Đặt gói khám
        </button>
      </div>
    </Split>
  )
}
export function PackageIndex({ data, book }: Props) {
  const [term, search] = useState(''),
    [dep, filter] = useState(''),
    [sort, order] = useState('')
  const rows = data.packages
    .filter(
      (p) =>
        (!dep || p.departmentId === dep) &&
        normalize([p.name, ...p.items].join(' ')).includes(normalize(term)),
    )
    .sort((a, b) => (sort === 'asc' ? a.price - b.price : sort === 'desc' ? b.price - a.price : 0))
  return (
    <div className="wrap plans-page">
      <h2 className="centered">Gói khám sức khỏe</h2>
      <div className="package-search">
        <label className="typebox">
          <Search />
          <input
            type="search"
            aria-label="Tìm gói khám"
            placeholder="Tìm theo tên gói hoặc hạng mục"
            value={term}
            onChange={(e) => search(e.target.value)}
          />
        </label>
        <div className="typebox">
          <Stethoscope />
          <SelectMenu
            variant="filter"
            ariaLabel="Chuyên khoa của gói"
            value={dep}
            onChange={filter}
            options={[
              { value: '', label: 'Tất cả chuyên khoa' },
              ...data.departments.map((d) => ({ value: d.id, label: d.name })),
            ]}
          />
        </div>
        <div className="typebox">
          <ClipboardList />
          <SelectMenu
            variant="filter"
            ariaLabel="Sắp xếp giá"
            value={sort}
            onChange={order}
            options={[
              { value: '', label: 'Sắp xếp theo giá' },
              { value: 'asc', label: 'Giá thấp đến cao' },
              { value: 'desc', label: 'Giá cao đến thấp' },
            ]}
          />
        </div>
        <button
          className="link"
          onClick={() => {
            search('')
            filter('')
            order('')
          }}
        >
          <RotateCcw />
          Đặt lại
        </button>
      </div>
      {rows.map((p, i) => (
        <PlanRow key={p.id} plan={p} book={book} reverse={i % 2 === 0} />
      ))}
      {!rows.length && <Notice text="Không có gói khám phù hợp. Hãy thử đổi bộ lọc." />}
    </div>
  )
}
export function PackageDetail({ plan: p, data, book }: { plan: Package } & Props) {
  const info = specialties[p.departmentId],
    dept = data.departments.find((d) => d.id === p.departmentId)
  return (
    <div className="wrap package-page">
      <div>
        <h1>{p.name}</h1>
        <p>{info?.audience}</p>
        <ScenePhoto id={p.departmentId} label={p.name} />
      </div>
      <aside>
        <div>
          <span>Giá gói tham khảo</span>
          <strong>{price(p.price)}</strong>
        </div>
        <h3>
          <Hospital />
          {clinic.name}
        </h3>
        <p>
          <MapPin />
          {clinic.address}
        </p>
        <p>
          <Clock3 />
          Thời gian dự kiến · {p.minutes} phút
        </p>
        <a className="link" href={'#chuyen-khoa/' + p.departmentId}>
          <Stethoscope />
          {dept?.name}
          <ArrowRight />
        </a>
        <button
          className="reserve"
          onClick={() => book({ packageId: p.id, departmentId: p.departmentId })}
        >
          <CalendarDays />
          Đặt gói khám
        </button>
        <a className="line-phone" href={'tel:' + clinic.phone}>
          <Phone />
          Tư vấn {clinic.phone}
        </a>
      </aside>
      <div>
        <h2>Danh mục khám chi tiết</h2>
        {p.items.map((v, i) => (
          <div className="item-line" key={v}>
            <span>{String(i + 1).padStart(2, '0')}</span>
            <div>
              <b>{v}</b>
              <p>{info?.notes[i]}</p>
            </div>
          </div>
        ))}
        <h2>Thông tin trước khi đến khám</h2>
        <details open>
          <summary>
            Cần chuẩn bị gì?
            <ChevronDown />
          </summary>
          <p>{info?.preparation} Vui lòng mang mã hẹn và giấy tờ tùy thân.</p>
        </details>
        <details>
          <summary>
            Chi phí nào chưa bao gồm trong gói?
            <ChevronDown />
          </summary>
          <p>
            Giá tham khảo chỉ áp dụng cho danh mục trên. Nhân viên sẽ trao đổi với bạn về chi phí
            phát sinh trước khi thực hiện thêm dịch vụ.
          </p>
        </details>
        <details>
          <summary>
            Nhận kết quả như thế nào?
            <ChevronDown />
          </summary>
          <p>
            Sau khi hoàn tất các hạng mục, bạn quay lại phòng khám theo giờ hẹn để bác sĩ giải thích
            kết quả. Thời gian thực tế tùy từng chỉ định.
          </p>
        </details>
        <a className="link mt-5" href="#goi-kham">
          Xem các gói khám khác <ArrowRight />
        </a>
      </div>
    </div>
  )
}

import { useEffect, useState } from 'react'
import {
  ArrowRight,
  CalendarDays,
  Check,
  ChevronDown,
  ChevronRight,
  ContactRound,
  HeartPulse,
  Menu,
  Phone,
  Search,
  ShieldPlus,
  Stethoscope,
  UserRoundSearch,
  X,
  Zap,
} from 'lucide-react'
import { motion, useReducedMotion } from 'framer-motion'
import { banners, clinic, strengths } from '../data/mockClinicData'
import { now, price } from '../services/clinicApi'
import type { Catalog, PatientProfile } from '../types'
import { ScenePhoto } from './Details'
import { Modal } from './Shared'

export const pages: Record<string, string> = {
  'trang-chu': 'Trang chủ',
  'chuyen-khoa': 'Chuyên khoa',
  'goi-kham': 'Gói khám',
  'bac-si': 'Danh sách Bác sĩ - Chuyên gia',
  'dang-ky-kham': 'Đăng ký khám',
  'huong-dan': 'Hướng dẫn khách hàng',
  'gioi-thieu': 'Về phòng khám',
  'thiet-bi': 'Trang thiết bị y tế',
  'lien-he': 'Chăm sóc khách hàng',
  'tra-cuu': 'Tra cứu lịch hẹn',
  'tai-khoan': 'Tài khoản bệnh nhân',
  gia: 'Bảng giá dịch vụ',
  'suc-khoe': 'Chuyên trang sức khỏe',
}
export function Logo() {
  return (
    <a className="identity" href="#trang-chu" aria-label={clinic.name}>
      <span>
        <img src="./images/logo.png" alt="" />
      </span>
      <div>
        PHÒNG KHÁM ĐA KHOA<strong>CẦN THƠ</strong>
      </div>
    </a>
  )
}

const clean = (s: string) =>
  s.normalize('NFD').toLowerCase().replace(/\p{M}/gu, '').replaceAll('đ', 'd').trim()
function SearchBar({ data, done }: { data?: Catalog; done: () => void }) {
  const [query, set] = useState('')
  const items = [
    ...Object.entries(pages).map(([id, label]) => ({ id, label })),
    ...(data?.doctors ?? []).map((d) => ({
      id: 'bac-si/' + d.id,
      label: d.title + ' ' + d.name,
    })),
    ...(data?.departments ?? []).map((d) => ({ id: 'chuyen-khoa/' + d.id, label: d.name })),
    ...(data?.packages ?? []).map((p) => ({ id: 'goi-kham/' + p.id, label: p.name })),
  ]
  const results = items.filter((i) => clean(i.label).includes(clean(query))).slice(0, 7)
  const reset = () => {
    set('')
    done()
  }
  return (
    <form
      className="searchbox"
      onSubmit={(e) => {
        e.preventDefault()
        if (results[0] && query.trim()) {
          location.hash = results[0].id
          reset()
        }
      }}
      onBlur={(e) => {
        if (!e.currentTarget.contains(e.relatedTarget)) set('')
      }}
    >
      <Search />
      <input
        type="search"
        aria-label="Tìm kiếm"
        placeholder="Tìm kiếm..."
        value={query}
        onChange={(e) => set(e.target.value)}
      />
      {query.trim() && (
        <div className="pop">
          {results.map(({ id, label }) => (
            <a key={id + label} href={'#' + id} onClick={reset}>
              {label}
            </a>
          ))}
          {!results.length && <p>Không có kết quả phù hợp.</p>}
        </div>
      )}
    </form>
  )
}

export function Header({
  data,
  bookingLink,
  patient,
}: {
  data?: Catalog
  bookingLink?: string
  patient?: PatientProfile
}) {
  const [open, toggle] = useState(''),
    [mobile, set] = useState(false),
    [clock, tick] = useState(now)
  const close = () => {
    toggle('')
    set(false)
  }
  useEffect(() => {
    const escape = (e: KeyboardEvent) => {
      if (e.key === 'Escape') close()
    }
    const outside = (e: MouseEvent) => {
      if (!(e.target as Element).closest('.mast,.main-nav')) close()
    }
    window.addEventListener('pointerdown', outside)
    window.addEventListener('hashchange', close)
    window.addEventListener('keydown', escape)
    const timer = setInterval(() => tick(now()), 30000)
    return () => {
      window.removeEventListener('pointerdown', outside)
      window.removeEventListener('hashchange', close)
      window.removeEventListener('keydown', escape)
      clearInterval(timer)
    }
  }, [])
  const menus: [string, string, string[][]][] = [
    [
      'Chuyên khoa',
      'chuyen-khoa',
      (data?.departments ?? []).map((d) => ['chuyen-khoa/' + d.id, d.name]),
    ],
    [
      'Hướng dẫn khách hàng',
      'huong-dan',
      [
        ['dang-ky-kham', 'Đăng ký khám'],
        ['tra-cuu', 'Tra cứu lịch hẹn'],
        ['bac-si', 'Tìm bác sĩ'],
        ['gia', 'Bảng giá dịch vụ'],
        ['lien-he', 'Liên hệ với chúng tôi'],
      ],
    ],
    ['Gói khám', 'goi-kham', (data?.packages ?? []).map((p) => ['goi-kham/' + p.id, p.name])],
    ['Trang thiết bị', 'thiet-bi', []],
    [
      'Về phòng khám',
      'gioi-thieu',
      [
        ['bac-si', 'Đội ngũ bác sĩ'],
        ['thiet-bi', 'Công nghệ chẩn đoán'],
        ['lien-he', 'Giờ làm việc & liên hệ'],
      ],
    ],
    ['Chuyên trang sức khỏe', 'suc-khoe', []],
    ['Tra cứu lịch hẹn', 'tra-cuu', []],
  ]
  const active =
    Number(clock.slice(11, 13)) >= clinic.hours[0] && Number(clock.slice(11, 13)) < clinic.hours[1]
  return (
    <>
      <div className="strip">
        <div className="wrap">
          <a href="#lien-he">
            {active ? 'ĐANG MỞ CỬA' : 'ĐÃ ĐÓNG CỬA'} &nbsp; | &nbsp;{' '}
            {String(clinic.hours[0]).padStart(2, '0')}:00 – {clinic.hours[1]}:00
          </a>
          <a href="#bac-si">Tìm bác sĩ</a>
          <a href="#lien-he">Chăm sóc khách hàng</a>
          <a href="#tai-khoan">{patient ? patient.fullName : 'Đăng nhập / Tạo tài khoản'}</a>
        </div>
      </div>
      <header className="mast">
        <div className="wrap">
          <Logo />
          <div className={'search-wrap ' + (open === 'search' ? 'shown' : '')}>
            <SearchBar data={data} done={close} />
          </div>
          <a
            className="cal"
            aria-label="Đặt lịch hẹn"
            href={bookingLink || '#dang-ky-kham'}
            onClick={close}
          >
            <CalendarDays />
          </a>
          <button
            className="mobile-search"
            aria-label="Mở tìm kiếm"
            onClick={() => {
              set(false)
              toggle(open === 'search' ? '' : 'search')
            }}
          >
            <Search />
          </button>
          <button
            className="locale"
            aria-expanded={open === 'locale'}
            aria-label="Ngôn ngữ và khu vực"
            onClick={() => {
              set(false)
              toggle(open === 'locale' ? '' : 'locale')
            }}
          >
            <span>★</span>
            <ChevronDown />
          </button>
          {open === 'locale' && (
            <div className="pop region">
              <b>
                <Check size={16} /> Tiếng Việt
              </b>
              <p>Việt Nam · GMT+7</p>
              <p>
                {clock.slice(11)} · {active ? 'Đang mở cửa' : 'Đã đóng cửa'}
              </p>
            </div>
          )}
          <button
            className="hamburger"
            aria-label="Menu điều hướng"
            aria-expanded={mobile}
            onClick={() => {
              toggle('')
              set(!mobile)
            }}
          >
            {mobile ? <X /> : <Menu />}
          </button>
        </div>
      </header>
      <nav className={'main-nav ' + (mobile ? 'shown' : '')}>
        <div className="wrap">
          {menus.map(([label, id, items]) => (
            <div
              key={id}
              className="nav-item"
              onMouseEnter={() => {
                if (!mobile) toggle(id)
              }}
              onMouseLeave={() => {
                if (!mobile) toggle('')
              }}
            >
              <a href={'#' + id} onClick={close}>
                {label}
              </a>
              {items.length > 0 && (
                <>
                  <button
                    aria-label={'Mở mục ' + label}
                    aria-expanded={open === id}
                    onClick={() => toggle(open === id ? '' : id)}
                  >
                    <ChevronDown />
                  </button>
                  <div className={'pop ' + (open === id ? 'shown' : '')}>
                    {items.map(([url, title]) => (
                      <a href={'#' + url} key={url} onClick={close}>
                        {title}
                      </a>
                    ))}
                  </div>
                </>
              )}
            </div>
          ))}
          <a className="mobile-only" href="tel:115">
            Gọi cấp cứu 115
          </a>
        </div>
      </nav>
    </>
  )
}
export function Actions({
  mode,
  bookingLink,
}: {
  mode: 'banner' | 'inner' | 'fixed'
  bookingLink?: string
}) {
  return (
    <div className={'actions ' + mode}>
      <a href={'tel:' + clinic.phone} aria-label={'Gọi tổng đài ' + clinic.phone}>
        <Phone />
        <div>
          <b>Gọi tổng đài</b>
          <span>Tư vấn và giải đáp thắc mắc của bạn</span>
        </div>
      </a>
      <a href={bookingLink || '#dang-ky-kham'}>
        <CalendarDays />
        <div>
          <b>Đặt lịch hẹn</b>
          <span>Chọn ngày khám và khung giờ phù hợp</span>
        </div>
      </a>
      <a href="#bac-si">
        <UserRoundSearch />
        <div>
          <b>Tìm bác sĩ</b>
          <span>Tra cứu thông tin và lịch khám của bác sĩ</span>
        </div>
      </a>
    </div>
  )
}
export function PageCover({
  page,
  detail,
  bookingLink,
}: {
  page: string
  detail?: string
  bookingLink?: string
}) {
  return (
    <>
      {(!detail || page === 'chuyen-khoa') && (
        <div className="cover">
          <h1>{detail || pages[page]}</h1>
          <Actions mode="inner" bookingLink={bookingLink} />
        </div>
      )}
      <div className="wrap breadcrumb">
        <a href="#trang-chu">Trang chủ</a>
        <ChevronRight size={14} />
        {detail ? (
          <>
            <a href={'#' + page}>{page === 'bac-si' ? 'Tìm bác sĩ' : pages[page]}</a>
            <ChevronRight size={14} />
            <span>{detail}</span>
          </>
        ) : page === 'bac-si' ? (
          'Chuyên gia y tế'
        ) : (
          pages[page]
        )}
      </div>
    </>
  )
}
function Wave() {
  return (
    <svg className="waves" viewBox="0 0 1440 180" preserveAspectRatio="none" aria-hidden>
      {Array.from({ length: 26 }, (_, i) => (
        <path
          key={i}
          d={`M-20 ${104 + i * 1.7} C200 ${255 - i * 6} 257 ${-16 + i * 8} 508 ${92 + i * 2} S741 ${25 + i * 5} 952 ${81 + i * 1.3} S1250 147 1510 6`}
          strokeDasharray="0.4 6"
          strokeLinecap="round"
          strokeWidth={1.6}
          fill="none"
          stroke="#68eeff"
          opacity={0.7 - i * 0.017}
        />
      ))}
    </svg>
  )
}
export function Home({ data }: { data?: Catalog }) {
  const [n, set] = useState(0),
    reduce = useReducedMotion()
  const banner = banners[n],
    plan = data?.packages.find((p) => p.id === banner.packageId)

  const visit = () => {
    if (plan) location.hash = 'goi-kham/' + plan.id
    else location.hash = 'goi-kham'
  }
  return (
    <>
      <div className={'campaign slide' + n}>
        <h1 className="sr-only">{clinic.name}</h1>
        <Wave />
        <motion.div
          key={n}
          initial={{ opacity: reduce ? 1 : 0.5 }}
          animate={{ opacity: 1 }}
          className="ad-art"
        >
          {n === 0 ? (
            <img src="./images/tim-mach.jpg" alt="Gói khám tim mạch" />
          ) : n === 1 ? (
            <img src="./images/dieu-duong.jpg" alt="Điều dưỡng" />
          ) : (
            <ScenePhoto
              id={plan?.departmentId || ['5', '1', '3', '6', '7'][n]}
              label={banner.title}
            />
          )}
        </motion.div>
        <div className="motto">
          Tận tâm chăm sóc,
          <br />
          đồng hành cùng bạn
        </div>
        <div className="promo">
          <Logo />
          <button onClick={visit} className="headline">
            <strong>{banner.title}</strong>
            <Zap fill="#39cdb2" />
            <span>
              {banner.lead}
              <b>{banner.focus}</b>
            </span>
          </button>
          <div className="offer">
            <div>
              {plan ? 'GIÁ THAM KHẢO' : 'PHÒNG KHÁM ĐA KHOA'}
              <strong>{plan ? price(plan.price).replace(' ₫', ' VNĐ') : 'CẦN THƠ'}</strong>
            </div>
            <button onClick={visit}>TÌM HIỂU NGAY</button>
          </div>
        </div>
        <div className="wrap action-base">
          <Actions mode="banner" />
        </div>
        <div className="dots">
          {banners.map((b, i) => (
            <button
              key={b.title}
              aria-label={b.title}
              aria-pressed={n === i}
              onClick={() => set(i)}
            />
          ))}
        </div>
      </div>
      <Why />
      <div className="numbers">
        <div className="wrap">
          <div>
            <h2>Phòng khám Đa khoa Cần Thơ</h2>
            <a href="#gioi-thieu">
              Xem thêm <ArrowRight size={18} />
            </a>
          </div>
          {clinic.stats.map(([v, k]) => (
            <div key={k}>
              <strong>{v}</strong>
              {k}
            </div>
          ))}
        </div>
      </div>
      <div className="wrap services">
        <h2>Dịch vụ y tế</h2>
        <div>
          {data?.departments.map((d) => (
            <a key={d.id} href={'#chuyen-khoa/' + d.id}>
              {d.name}
              <ChevronRight />
            </a>
          ))}
          <a href="#gia">
            Bảng giá dịch vụ
            <ChevronRight />
          </a>
        </div>
      </div>
    </>
  )
}
export function Why() {
  return (
    <div className="why">
      <div className="wrap">
        <h2>Tại sao nên chọn Phòng khám Đa khoa Cần Thơ?</h2>
        <div className="reasons">
          <img src="./images/dieu-duong.jpg" alt="Điều dưỡng tại phòng khám (ảnh minh họa)" />
          <div>
            {strengths.map(([name, desc], i) => {
              const Icon = [Stethoscope, ShieldPlus, HeartPulse, ContactRound][i]
              return (
                <div key={name}>
                  <h3>
                    <Icon />
                    {name}
                  </h3>
                  <p>{desc}</p>
                </div>
              )
            })}
          </div>
        </div>
      </div>
    </div>
  )
}
export function Privacy() {
  const [show, visible] = useState(() => {
    try {
      return !localStorage.getItem('cantho.notice')
    } catch {
      return true
    }
  })
  const [more, read] = useState(false)
  function accept() {
    try {
      localStorage.setItem('cantho.notice', '1')
    } catch {
      /* Private mode */
    }
    visible(false)
  }
  if (!show) return null
  return (
    <aside className="privacy">
      <b>Chúng tôi tôn trọng quyền riêng tư của bạn</b>
      <p>
        Trang thử nghiệm lưu lịch hẹn trong trình duyệt để bạn có thể tra cứu và hủy lịch. Vui lòng
        chỉ nhập thông tin giả khi dùng thử.
      </p>
      <div>
        <button onClick={() => read(true)}>Chính sách bảo mật</button>
        <button onClick={accept}>Đã hiểu</button>
        <button onClick={() => visible(false)}>Đóng</button>
      </div>
      {more && (
        <Modal title="Chính sách bảo mật" close={() => read(false)}>
          <p>{clinic.privacy}</p>
        </Modal>
      )}
    </aside>
  )
}

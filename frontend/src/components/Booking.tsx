import { ServiceFields, PatientFields } from './AppointmentFields'
import { ArrowRight, ArrowLeft, Check, SearchCheck, ShieldCheck, CalendarDays } from 'lucide-react'
import { ScenePhoto } from './Details'
import { useEffect, useRef, useState } from 'react'
import { CalendarPlus, CheckCircle2, Copy, Printer, Search } from 'lucide-react'
import { QRCodeSVG } from 'qrcode.react'
import type { Appointment, Catalog, PatientProfile, RequestDTO, Selection, Slot } from '../types'
import {
  api,
  displayDate,
  expired,
  isMock,
  phoneOK,
  plus,
  price,
  problem,
  today,
  week,
  weekday,
} from '../services/clinicApi'
import { clinic } from '../data/mockClinicData'
import { Notice } from './Shared'
type Props = { data: Catalog; close: () => void }
const statuses = { PENDING: 'Chờ tiếp nhận', CONFIRMED: 'Đã xác nhận', CANCELLED: 'Đã hủy' }
function Summary({ a, data }: { a: RequestDTO; data: Catalog }) {
  const dep = data.departments.find((d) => d.id === a.departmentId),
    doc = data.doctors.find((d) => d.id === a.doctorId),
    plan = data.packages.find((p) => p.id === a.packageId)
  return (
    <dl>
      <dt>Giờ khám</dt>
      <dd>
        {a.time} · {week[weekday(a.date)]}, {displayDate(a.date)}
      </dd>
      <dt>Chuyên khoa</dt>
      <dd>{dep?.name ?? a.departmentId}</dd>
      {plan && (
        <>
          <dt>Gói khám</dt>
          <dd>
            {plan.name} · {price(plan.price)} (tham khảo)
          </dd>
        </>
      )}
      <dt>Bác sĩ</dt>
      <dd>{doc ? doc.title + ' ' + doc.name : a.doctorId || 'Tự động xếp'}</dd>
      <dt>Hình thức</dt>
      <dd>
        {a.payment} {a.insuranceNumber}
      </dd>
      <dt>Người khám</dt>
      <dd>
        {a.fullName} · {a.gender}
      </dd>
      <dt>Ngày sinh</dt>
      <dd>{displayDate(a.birthDate)}</dd>
      <dt>Điện thoại</dt>
      <dd>{a.phone}</dd>
      {a.email && (
        <>
          <dt>Email</dt>
          <dd>{a.email}</dd>
        </>
      )}
      <dt>Lý do khám</dt>
      <dd>{a.reason}</dd>
    </dl>
  )
}
function calendar(a: Appointment) {
  const start = Date.parse(a.date + 'T' + a.time + ':00+07:00')
  const utc = (n: number) => new Date(n).toISOString().replace(/[-:]/g, '').slice(0, 15) + 'Z'
  const content = [
    'BEGIN:VCALENDAR',
    'VERSION:2.0',
    'PRODID:-//Phòng khám Đa khoa Cần Thơ//Lich kham//VI',
    'BEGIN:VEVENT',
    'UID:' + a.code + '@dakhoacantho.example',
    'DTSTAMP:' + utc(Date.now()),
    'DTSTART:' + utc(start),
    'DTEND:' + utc(start + 1800000),
    'SUMMARY:Khám tại Phòng khám Đa khoa Cần Thơ ' + a.code,
    'LOCATION:' + clinic.address.replaceAll(',', '\\,'),
    'END:VEVENT',
    'END:VCALENDAR',
    '',
  ].join('\r\n')
  const link = document.createElement('a')
  link.href = URL.createObjectURL(new Blob([content], { type: 'text/calendar;charset=utf-8' }))
  link.download = a.code + '.ics'
  link.click()
  setTimeout(() => URL.revokeObjectURL(link.href), 2000)
}
export function Ticket({
  a,
  data,
  cancel,
  busy,
}: {
  a: Appointment
  data: Catalog
  cancel?: (reason: string) => void
  busy?: boolean
}) {
  const [feedback, msg] = useState(''),
    [editing, edit] = useState(false),
    [reason, set] = useState('')
  const valid = a.status !== 'CANCELLED'
  async function copy() {
    try {
      await navigator.clipboard.writeText(a.code)
      msg('Đã sao chép mã hẹn.')
    } catch {
      msg('Hãy chọn mã phía trên để sao chép thủ công.')
    }
  }
  return (
    <article className="ticket">
      <div className="row">
        <div>
          <div className="print-only">Phòng khám Đa khoa Cần Thơ · Phiếu hẹn</div>
          <b className={'status ' + a.status}>{statuses[a.status]}</b>
          <h3 className="mono">{a.code}</h3>
          <p>{clinic.address}</p>
        </div>
        {valid && <QRCodeSVG value={a.code} size={96} level="M" title="Mã QR tiếp nhận" />}
      </div>
      <Summary a={a} data={data} />
      {!valid ? (
        <p>Lý do hủy · {a.cancelReason}</p>
      ) : (
        <>
          <div className="tools">
            <button onClick={copy}>
              <Copy />
              Sao chép mã
            </button>
            <button
              onClick={(e) => {
                const ticket = e.currentTarget.closest('article')!
                ticket.classList.add('printing')
                window.print()
                ticket.classList.remove('printing')
              }}
            >
              <Printer />
              In phiếu
            </button>
            <button onClick={() => calendar(a)}>
              <CalendarPlus />
              Tải lịch .ics
            </button>
          </div>
          <p role="status">{feedback}</p>
          {cancel &&
            !expired(a.date, a.time) &&
            (editing ? (
              <div className="cancel-box">
                <b>
                  Hủy lịch khám lúc {a.time} ngày {displayDate(a.date)}?
                </b>
                <p>Sau khi xác nhận, khung giờ này sẽ được mở cho người khác.</p>
                <label>
                  Lý do hủy
                  <textarea
                    maxLength={300}
                    value={reason}
                    onChange={(e) => set(e.target.value)}
                    placeholder="Ví dụ, tôi cần đổi ngày khám"
                    aria-invalid={reason.length > 0 && reason.trim().length < 3}
                  />
                </label>
                <div className="choose-label">
                  <span>{reason.trim().length < 3 ? 'Cần ít nhất 3 ký tự' : ''}</span>
                  <span>{reason.length}/300</span>
                </div>
                <div className="row mt-3">
                  <button disabled={busy} onClick={() => edit(false)}>
                    Giữ lịch
                  </button>
                  <button
                    disabled={busy || reason.trim().length < 3}
                    className="danger"
                    onClick={() => cancel(reason.trim())}
                  >
                    Xác nhận hủy
                  </button>
                </div>
              </div>
            ) : (
              <button disabled={busy} className="danger mt-4" onClick={() => edit(true)}>
                Hủy lịch hẹn
              </button>
            ))}
        </>
      )}
      {isMock && <p className="demo">Phiếu thử nghiệm · Không có giá trị tiếp nhận thực tế.</p>}
    </article>
  )
}
export function Lookup({ data }: Props) {
  const [query, set] = useState(''),
    [list, update] = useState<Appointment[]>(),
    [error, fail] = useState(''),
    [busy, pending] = useState(false)
  async function lookup() {
    const q = query.trim().toUpperCase()
    fail('')
    update(undefined)
    if (!phoneOK(q) && !/^LH-(\d{6}(-[A-Z0-9]{3,16})?|\d{1,10})$/.test(q)) {
      fail('Nhập mã lịch hẹn (VD: LH-000123) hoặc số di động Việt Nam 10 chữ số.')
      return
    }
    pending(true)
    try {
      update(await api.lookup(q))
    } catch (e) {
      fail(problem(e))
    } finally {
      pending(false)
    }
  }
  async function cancel(a: Appointment, reason: string) {
    pending(true)
    fail('')
    try {
      const result = await api.cancel(a.code, reason)
      update((old) =>
        old?.map((r) =>
          r.code === a.code ? result || { ...a, status: 'CANCELLED', cancelReason: reason } : r,
        ),
      )
    } catch (e) {
      fail(problem(e))
    } finally {
      pending(false)
    }
  }
  return (
    <section className="wrap sheet records">
      <div className="lookup-panel">
        <div>
          <h2>Tra cứu lịch hẹn</h2>
          <p>Xem lại giờ khám, tải phiếu hẹn hoặc hủy lịch đã đặt.</p>
          <form
            className="lookup"
            onSubmit={(e) => {
              e.preventDefault()
              if (!busy) lookup()
            }}
          >
            <label>
              Mã lịch hẹn hoặc số điện thoại
              <span className="typebox">
                <SearchCheck />
                <input
                  placeholder="LH-YYMMDD-XXX hoặc 09…"
                  aria-label="Mã lịch hẹn hoặc số điện thoại"
                  aria-invalid={!!error}
                  disabled={busy}
                  value={query}
                  onChange={(e) => {
                    set(e.target.value)
                    update(undefined)
                    fail('')
                  }}
                />
              </span>
            </label>
            <button className="reserve" disabled={busy}>
              <Search />
              Tra cứu
            </button>
          </form>
          {isMock && (
            <p className="demo">Chỉ tra cứu được phiếu thử nghiệm đã lưu trong trình duyệt này.</p>
          )}
        </div>
        <ScenePhoto id="reception" label="Quầy tiếp nhận" />
      </div>
      {busy && <Notice text="Đang xử lý…" />}
      {error && <p role="alert">{error}</p>}
      {list?.length === 0 && (
        <Notice text="Không tìm thấy lịch hẹn. Vui lòng kiểm tra thông tin." />
      )}
      {list?.map((a) => (
        <Ticket key={a.code} a={a} data={data} busy={busy} cancel={(r) => cancel(a, r)} />
      ))}
    </section>
  )
}
function validate(a: RequestDTO, agreed: boolean) {
  const errors: Partial<Record<keyof RequestDTO | 'consent', string>> = {}
  if (
    !/^[\p{L}\p{M}]+(?:[ ’'-][\p{L}\p{M}]+)*$/u.test(a.fullName.trim()) ||
    a.fullName.trim().length < 2
  )
    errors.fullName = 'Nhập họ tên hợp lệ, chỉ dùng chữ và dấu phân cách tên.'
  if (!phoneOK(a.phone))
    errors.phone = 'Nhập số di động Việt Nam 10 chữ số, bắt đầu bằng 03, 05, 07, 08 hoặc 09.'
  if (!a.birthDate || a.birthDate > today() || a.birthDate < '1900-01-01')
    errors.birthDate = 'Chọn ngày sinh từ năm 1900 đến hôm nay.'
  if (a.email?.trim() && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(a.email.trim()))
    errors.email = 'Vui lòng kiểm tra lại địa chỉ email.'
  if (a.international && !a.email?.trim()) errors.email = 'Nhập email liên hệ cho người nước ngoài.'
  if (!agreed) errors.consent = 'Vui lòng xác nhận đồng ý trước khi tiếp tục.'
  if (!a.gender) errors.gender = 'Vui lòng chọn giới tính.'
  if (a.payment === 'BHYT' && !/^(?:[A-Z]{2}\d{13}|\d{10})$/.test(a.insuranceNumber ?? ''))
    errors.insuranceNumber = 'Nhập mã 10 số hoặc 2 chữ cái và 13 số.'
  if (a.reason.trim().length < 3) errors.reason = 'Vui lòng mô tả lý do khám (ít nhất 3 ký tự).'
  return errors
}
function defaultDate(data: Catalog, s: Selection) {
  for (let i = 1; i <= 7; i++) {
    const date = plus(i)
    if (
      data.doctors.some(
        (d) =>
          (!s.departmentId || s.departmentId === d.departmentId) &&
          (!s.doctorId || s.doctorId === d.id) &&
          d.days.includes(weekday(date)),
      )
    )
      return date
  }
  return plus(1)
}
export function Booking({
  data,
  initial,
  close,
  patient,
}: Props & { initial: Selection; patient?: PatientProfile }) {
  const [a, change] = useState<RequestDTO>(() => ({
    departmentId: '',
    ...initial,
    payment: 'Viện phí',
    date: initial.date || defaultDate(data, initial),
    time: '',
    fullName: patient?.fullName || '',
    phone: patient?.phone || '',
    birthDate: patient?.birthDate || '',
    gender: patient?.gender || '',
    email: patient?.email || '',
    reason: '',
  }))
  const [agreed, agree] = useState(false)
  const [review, showReview] = useState(false),
    [result, save] = useState<Appointment>(),
    [busy, pending] = useState(false),
    [error, fail] = useState(''),
    [errors, mark] = useState<ReturnType<typeof validate>>({})
  const [slots, fill] = useState<Slot[]>(),
    [slotError, issue] = useState(''),
    [reload, refresh] = useState(0)
  const { departmentId, doctorId, date } = a
  const ref = useRef<HTMLDivElement>(null)
  const update = (p: Partial<RequestDTO>) => {
    change((prev) => ({ ...prev, ...p }))
    fail('')
    mark((old) => ({ ...old, ...Object.fromEntries(Object.keys(p).map((k) => [k, undefined])) }))
  }
  const schedule = (p: Partial<RequestDTO>) => {
    if (Object.keys(p).every((k) => p[k as keyof RequestDTO] === a[k as keyof RequestDTO])) return
    if (
      (p.departmentId !== undefined && p.departmentId !== departmentId) ||
      (p.date && p.date !== date) ||
      ('doctorId' in p && p.doctorId !== doctorId)
    )
      fill(undefined)
    update({ ...p, time: '' })
  }
  const focus = (selector: string) =>
    requestAnimationFrame(() => {
      const target = ref.current?.querySelector<HTMLElement>(selector)
      target?.focus({ preventScroll: true })
      target?.scrollIntoView({ block: 'center', behavior: 'instant' })
    })
  const edit = (selector: string) => {
    fail('')
    showReview(false)
    focus(selector)
  }
  useEffect(() => {
    if (review || result) ref.current?.scrollIntoView({ behavior: 'instant' })
  }, [review, result])
  useEffect(() => {
    if (review || result || !departmentId || !date || date < today()) return
    let alive = true
    issue('')
    const query = () =>
      api
        .slots({ departmentId, doctorId, date })
        .then((list) => {
          if (!alive) return
          issue('')
          fill(list)
          change((old) =>
            old.time &&
            !list.some((v) => v.time === old.time && v.available && !expired(date, v.time))
              ? { ...old, time: '' }
              : old,
          )
        })
        .catch((e) => {
          if (alive) {
            issue(problem(e))
            fill(undefined)
          }
        })
    query()
    const timer = setInterval(query, 60000)
    return () => {
      alive = false
      clearInterval(timer)
    }
  }, [departmentId, doctorId, date, reload, review, result])
  const next = async () => {
    fail('')
    if (!review) {
      const errs = validate(a, agreed)
      if (!departmentId) errs.departmentId = 'Hãy chọn chuyên khoa hoặc gói khám.'
      else if (
        !a.time ||
        expired(date, a.time) ||
        !slots?.some((s) => s.time === a.time && s.available)
      )
        errs.time = 'Chọn một khung giờ còn trống.'
      mark(errs)
      if (Object.keys(errs).length) {
        focus(
          errs.departmentId
            ? 'select[aria-label="Chuyên khoa"]'
            : errs.time
              ? '.schedule-side'
              : 'input[aria-invalid=true],fieldset[aria-invalid=true] input,textarea[aria-invalid=true]',
        )
        return
      }
      update({
        fullName: a.fullName.trim(),
        email: a.email?.trim() || undefined,
        reason: a.reason.trim(),
      })
      showReview(true)
      return
    }
    pending(true)
    try {
      if (expired(a.date, a.time)) throw Error('Giờ khám đã qua. Vui lòng chọn lại.')
      save(await api.create(a))
    } catch (e) {
      fail(problem(e))
      showReview(false)
      change({ ...a, time: '' })
      fill(undefined)
      focus('.schedule-side')
    } finally {
      pending(false)
    }
  }
  const controls = { a, data, update }
  return (
    <section className="wrap sheet booking">
      <div ref={ref}>
        {result ? (
          <div className="confirmed">
            <div className="success">
              <CheckCircle2 />
              <div>
                <h2>Đã tạo phiếu hẹn</h2>
                <p>Hãy lưu mã QR để tra cứu lại lịch khám.</p>
              </div>
            </div>
            <Ticket a={result} data={data} />
            <div className="inline-links">
              <button className="link" onClick={close}>
                <ArrowLeft />
                Về trang chủ
              </button>
              <a className="link" href="#tra-cuu">
                Tra cứu lịch hẹn
                <ArrowRight />
              </a>
            </div>
          </div>
        ) : (
          <>
            <h2>{review ? 'Xác nhận thông tin đặt hẹn' : 'Nội dung chi tiết đặt hẹn'}</h2>
            <form
              noValidate
              onSubmit={(e) => {
                e.preventDefault()
                if (!busy) next()
              }}
            >
              {!review ? (
                <>
                  {error && <p role="alert">{error}</p>}
                  <ServiceFields
                    {...controls}
                    errors={errors}
                    slots={slots}
                    issue={slotError}
                    retry={() => refresh((x) => x + 1)}
                    schedule={schedule}
                    defaultDate={(departmentId, doctorId) =>
                      defaultDate(data, { departmentId, doctorId })
                    }
                  />
                  <PatientFields
                    {...controls}
                    errors={errors}
                    agreed={agreed}
                    agree={(v) => {
                      agree(v)
                      mark((old) => ({ ...old, consent: undefined }))
                    }}
                  />
                </>
              ) : (
                <div className="review">
                  <div className="review-top">
                    <div>
                      <CalendarDays />
                      <strong>
                        {a.time} · {week[weekday(a.date)]}, {displayDate(a.date)}
                      </strong>
                    </div>
                    <button
                      disabled={busy}
                      type="button"
                      className="link"
                      onClick={() => edit('.schedule-side')}
                    >
                      Đổi giờ khám
                    </button>
                  </div>
                  <Summary a={a} data={data} />
                  <div className="choose-label">
                    <p>
                      <ShieldCheck />
                      {isMock
                        ? 'Bản thử nghiệm chỉ lưu phiếu trên trình duyệt này.'
                        : 'Kiểm tra lại thông tin trước khi gửi đến phòng khám.'}
                    </p>
                    <button
                      disabled={busy}
                      type="button"
                      className="link"
                      onClick={() => edit('input[aria-label="Họ và tên"]')}
                    >
                      Sửa thông tin
                    </button>
                  </div>
                </div>
              )}
              <div className="form-end">
                {review && (
                  <button
                    type="button"
                    className="link"
                    disabled={busy}
                    onClick={() => edit('select[aria-label="Chuyên khoa"]')}
                  >
                    <ArrowLeft />
                    Quay lại
                  </button>
                )}
                <button type="submit" className="reserve" disabled={busy}>
                  {busy ? 'Đang lưu…' : review ? 'Xác nhận đặt lịch' : 'Kiểm tra thông tin'}
                  {review ? <Check /> : <ArrowRight />}
                </button>
              </div>
            </form>
          </>
        )}
      </div>
    </section>
  )
}

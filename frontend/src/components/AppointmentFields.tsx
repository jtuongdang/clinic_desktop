import { useState, type ReactNode } from 'react'
import {
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  Clock3,
  Sun,
  Sunrise,
  ShieldCheck,
} from 'lucide-react'
import { clinic } from '../data/mockClinicData'
import {
  today,
  plus,
  displayDate,
  week,
  weekday,
  price,
  expired,
  isMock,
} from '../services/clinicApi'
import type { Catalog, RequestDTO, Slot, Doctor } from '../types'
import { Notice, Modal } from './Shared'
import { SelectMenu } from './SelectMenu'

type Form = { a: RequestDTO; data: Catalog; update: (p: Partial<RequestDTO>) => void }
type Errors = Partial<Record<keyof RequestDTO | 'consent', string>>
function Field({
  label,
  children,
  optional = false,
  dropdown = false,
  error,
  wide = false,
}: {
  label: string
  children: ReactNode
  optional?: boolean
  dropdown?: boolean
  error?: string
  wide?: boolean
}) {
  if (dropdown) {
    return (
      <div className={'record-field ' + (wide ? 'full' : '')}>
        <span>
          {label}
          {!optional && <em> *</em>}
        </span>
        <span className="field-control">{children}</span>
        {error && <small role="alert">{error}</small>}
      </div>
    )
  }
  return (
    <label className={'record-field ' + (wide ? 'full' : '')}>
      <span>
        {label}
        {!optional && <em> *</em>}
      </span>
      <span className="field-control">
        {children}
      </span>
      {error && <small role="alert">{error}</small>}
    </label>
  )
}
function DayStrip({
  a,
  update,
  doctor,
}: {
  a: RequestDTO
  update: Form['update']
  doctor?: Doctor
}) {
  const [month, setMonth] = useState('')
  const monthKey = month || a.date.slice(0, 7)
  const [y, m] = monthKey.split('-').map(Number)
  function skip(n: number) {
    return new Date(Date.UTC(y, m - 1 + n, 1)).toISOString().slice(0, 7)
  }
  const gap = (weekday(monthKey + '-01') + 6) % 7
  const choose = (date: string) => {
    update({ date })
    setMonth('')
  }
  const off = (day: string) => day < today() || (!!doctor && !doctor.days.includes(weekday(day)))
  const days = Array.from({ length: 3 }, (_, i) => plus(i))
  const extra = !days.includes(a.date)
  return (
    <div className="day-control">
      <b>
        Thời gian khám <em>*</em>
      </b>
      <div className="date-rail">
        {days.map((day) => (
          <button
            type="button"
            key={day}
            disabled={off(day)}
            aria-pressed={a.date === day}
            aria-label={week[weekday(day)] + ' ' + displayDate(day)}
            onClick={() => choose(day)}
          >
            <b>{displayDate(day).slice(0, 5)}</b>
            <span>{week[weekday(day)]}</span>
          </button>
        ))}
        <button
          type="button"
          aria-label="Ngày khác"
          aria-pressed={extra}
          onClick={() => setMonth(a.date.slice(0, 7))}
        >
          {extra ? <b>{displayDate(a.date).slice(0, 5)}</b> : <CalendarDays />}
          <span>Ngày khác</span>
        </button>
      </div>
      {month && (
        <Modal title="Chọn ngày khám" close={() => setMonth('')}>
          <div className="picker">
            <div>
              <button
                type="button"
                className="icon"
                aria-label="Tháng trước"
                disabled={monthKey <= today().slice(0, 7)}
                onClick={() => setMonth(skip(-1))}
              >
                <ChevronLeft />
              </button>
              <strong>
                Tháng {m}, {y}
              </strong>
              <button
                type="button"
                className="icon"
                aria-label="Tháng sau"
                onClick={() => setMonth(skip(1))}
              >
                <ChevronRight />
              </button>
            </div>
            <div className="month-grid">
              {['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN'].map((k) => (
                <span key={k}>{k}</span>
              ))}
              {Array.from({ length: new Date(Date.UTC(y, m, 0)).getUTCDate() }, (_, i) =>
                plus(i, monthKey + '-01'),
              ).map((day, i) => (
                <button
                  type="button"
                  key={day}
                  style={i ? {} : { gridColumnStart: gap + 1 }}
                  aria-label={displayDate(day)}
                  aria-pressed={day === a.date}
                  disabled={off(day)}
                  onClick={() => choose(day)}
                >
                  {i + 1}
                </button>
              ))}
            </div>
            <p>Ngày màu xám đã qua{doctor ? ' hoặc nằm ngoài lịch trực của bác sĩ' : ''}.</p>
          </div>
        </Modal>
      )}
    </div>
  )
}

type ScheduleProps = { slots?: Slot[]; issue: string; retry: () => void }
function Times({ a, update, slots, issue, retry }: Form & ScheduleProps) {
  if (!a.departmentId)
    return (
      <p className="booking-note">Chọn chuyên khoa hoặc gói khám để xem các khung giờ còn trống.</p>
    )
  if (!a.date || a.date < today()) return <Notice text="Vui lòng chọn ngày từ hôm nay." />
  if (issue) return <Notice text={issue} retry={retry} />
  if (!slots) return <Notice text="Đang kiểm tra lịch trống…" />
  if (!slots.length)
    return <Notice text="Không có lịch trực. Vui lòng chọn ngày hoặc bác sĩ khác." />
  return (
    <div className="schedule-times">
      {['Ca sáng', 'Ca chiều'].map((label, i) => {
        const group = slots.filter((v) => (Number(v.time.slice(0, 2)) < 12 ? !i : i))
        if (!group.length) return null
        return (
          <div key={label}>
            <div className="shift">
              {i ? <Sun /> : <Sunrise />}
              <b>{label}</b>
              <span>
                {group.filter((s) => !expired(a.date, s.time) && s.available).length} khung giờ
                trống
              </span>
            </div>
            <div className="slots">
              {group.map((s) => {
                const past = expired(a.date, s.time),
                  off = past || !s.available
                return (
                  <button
                    key={s.time}
                    type="button"
                    disabled={off}
                    aria-pressed={!off && a.time === s.time}
                    onClick={() => update({ time: s.time })}
                  >
                    {s.time}
                    {off && <small>{past ? 'Quá giờ' : 'Đã kín'}</small>}
                  </button>
                )
              })}
            </div>
          </div>
        )
      })}
      {!slots.some((s) => s.available && !expired(a.date, s.time)) && (
        <Notice text="Ngày này đã hết giờ trống. Hãy chọn ngày khác." />
      )}
      <p className="doctor-days">
        <Clock3 /> {a.time && a.time + ' · '}
        {displayDate(a.date)} · Giờ Việt Nam (GMT+7)
      </p>
    </div>
  )
}
export function ServiceFields({
  a,
  data,
  update,
  schedule,
  defaultDate,
  errors,
  slots,
  issue,
  retry,
}: Form &
  ScheduleProps & {
    schedule: Form['update']
    defaultDate: (departmentId: string, doctorId?: string) => string
    errors: Errors
  }) {
  const doctor = data.doctors.find((v) => v.id === a.doctorId)
  const plan = data.packages.find((p) => p.id === a.packageId)
  const plans = data.packages.filter((p) => !a.departmentId || p.departmentId === a.departmentId)
  const pick = (id: string, doc?: Doctor) => {
    const keep = a.date >= today() && (!doc || doc.days.includes(weekday(a.date)))
    return keep ? a.date : defaultDate(id, doc?.id)
  }
  return (
    <div className="book-grid">
      <div className="stack">
        <Field label="Bệnh viện/phòng khám" dropdown>
          <SelectMenu
            ariaLabel="Phòng khám"
            value={clinic.name}
            onChange={() => {}}
            options={[{ value: clinic.name, label: clinic.name, hint: clinic.address }]}
          />
        </Field>
        <Field label="Chuyên khoa" dropdown error={errors.departmentId}>
          <SelectMenu
            ariaLabel="Chuyên khoa"
            value={a.departmentId}
            invalid={!!errors.departmentId}
            placeholder="Chọn chuyên khoa"
            options={[
              { value: '', label: 'Chọn chuyên khoa' },
              ...data.departments.map((d) => ({ value: d.id, label: d.name })),
            ]}
            onChange={(id) => {
              schedule({
                departmentId: id,
                packageId: undefined,
                doctorId: undefined,
                date: pick(id),
              })
            }}
          />
        </Field>
        <Field label="Bác sĩ" optional dropdown>
          <SelectMenu
            ariaLabel="Bác sĩ"
            value={a.doctorId || ''}
            placeholder="Chọn bác sĩ muốn khám hoặc tự động xếp"
            options={[
              {
                value: '',
                label: 'Chọn bác sĩ muốn khám hoặc tự động xếp',
                hint: 'Hệ thống tự chọn bác sĩ còn lịch trống phù hợp',
              },
              ...data.doctors
                .filter((d) => !a.departmentId || a.departmentId === d.departmentId)
                .map((d) => {
                  const deptName = data.departments.find((k) => k.id === d.departmentId)?.name
                  return {
                    value: d.id,
                    label: `${d.title} ${d.name}`,
                    hint: deptName ? `${deptName} · ${d.years} năm kinh nghiệm` : `${d.years} năm kinh nghiệm`,
                  }
                }),
            ]}
            onChange={(val) => {
              const d = data.doctors.find((doc) => doc.id === val)
              const id = d?.departmentId || a.departmentId
              schedule({ doctorId: d?.id, departmentId: id, date: pick(id, d) })
            }}
          />
        </Field>
        <Field label="Gói khám" optional dropdown>
          <SelectMenu
            ariaLabel="Gói khám"
            value={a.packageId || ''}
            placeholder={
              a.departmentId ? 'Khám chuyên khoa, không chọn gói' : 'Chọn gói khám nếu có'
            }
            options={[
              {
                value: '',
                label: a.departmentId
                  ? 'Khám chuyên khoa, không chọn gói'
                  : 'Chọn gói khám nếu có',
              },
              ...plans.map((p) => ({
                value: p.id,
                label: p.name,
                hint: `${price(p.price)} · ${p.minutes} phút`,
              })),
            ]}
            onChange={(val) => {
              const p = data.packages.find((v) => v.id === val)
              schedule({ departmentId: p?.departmentId || a.departmentId, packageId: p?.id })
            }}
          />
        </Field>
        <fieldset className="payment">
          <legend>
            Hình thức khám <em>*</em>
          </legend>
          <div>
            {(['Viện phí', 'BHYT'] as const).map((v) => (
              <label key={v}>
                <input
                  type="radio"
                  name="payment"
                  checked={a.payment === v}
                  onChange={() => update({ payment: v, insuranceNumber: undefined })}
                />
                {v}
              </label>
            ))}
          </div>
        </fieldset>
        <label className="foreign">
          <input
            type="checkbox"
            checked={!!a.international}
            onChange={(e) => update({ international: e.target.checked })}
          />
          Đặt hẹn cho người nước ngoài
        </label>
      </div>
      <div className="stack schedule-side" tabIndex={-1}>
        <DayStrip a={a} update={schedule} doctor={doctor} />
        {errors.time && <small role="alert">{errors.time}</small>}
        <Times a={a} data={data} update={update} slots={slots} issue={issue} retry={retry} />
        {plan && (
          <p className="fee">
            Phí khám dự kiến <strong>{price(plan.price)}</strong> · {plan.minutes} phút
          </p>
        )}
        <p className="booking-note">
          <b>*Lưu ý</b> ·{' '}
          {a.payment === 'BHYT' ? 'Quầy tiếp nhận sẽ kiểm tra quyền lợi bảo hiểm của bạn. ' : ''}
          Lịch hẹn có hiệu lực sau khi được phòng khám xác nhận. Liên hệ{' '}
          <a href={'tel:' + clinic.phone}>{clinic.phone}</a> khi cần hỗ trợ.
        </p>
      </div>
    </div>
  )
}
export function PatientFields({
  a,
  update,
  errors,
  agreed,
  agree,
}: Form & { errors: Errors; agreed: boolean; agree: (v: boolean) => void }) {
  const [policy, show] = useState(false)
  const field = (key: Exclude<keyof RequestDTO, 'international'>) => ({
    'aria-invalid': !!errors[key],
    value: a[key] ?? '',
    onChange: (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) =>
      update({
        [key]:
          key === 'insuranceNumber'
            ? e.target.value.toUpperCase().replace(/\s/g, '')
            : e.target.value,
      }),
  })
  return (
    <div className="customer">
      <h2>Thông tin khách hàng</h2>
      <div className="patient">
        <div className="name-gender">
          <Field label="Họ và tên" error={errors.fullName}>
            <input
              aria-label="Họ và tên"
              required
              placeholder={a.international ? 'Họ và tên trên hộ chiếu' : 'Họ và tên'}
              autoComplete="name"
              maxLength={90}
              {...field('fullName')}
            />
          </Field>
          <fieldset className="gender" aria-invalid={!!errors.gender}>
            <legend className="sr-only">Giới tính</legend>
            <div>
              {['Nam', 'Nữ', 'Khác'].map((g) => (
                <label key={g}>
                  <input
                    type="radio"
                    name="gender"
                    value={g}
                    required
                    checked={a.gender === g}
                    onChange={() => update({ gender: g })}
                  />
                  {g}
                </label>
              ))}
            </div>
            {errors.gender && <small role="alert">{errors.gender}</small>}
          </fieldset>
        </div>
        <Field label="Ngày tháng năm sinh" error={errors.birthDate}>
          <input
            type="date"
            required
            aria-label="Ngày sinh"
            autoComplete="bday"
            min="1900-01-01"
            max={today()}
            {...field('birthDate')}
          />
        </Field>
        <div>
          <Field label="Số điện thoại" error={errors.phone}>
            <input
              aria-label="Số điện thoại"
              type="tel"
              required
              inputMode="numeric"
              placeholder="Nhập số điện thoại"
              autoComplete="tel"
              {...field('phone')}
            />
          </Field>
          <p className="booking-note">
            *Vui lòng nhập số di động Việt Nam gồm 10 chữ số để tra cứu lịch hẹn.
          </p>
        </div>
        <Field label="Email" optional={!a.international} error={errors.email}>
          <input
            aria-label="Email"
            type="email"
            required={a.international}
            autoComplete="email"
            placeholder="Nhập email"
            {...field('email')}
          />
        </Field>
        {a.payment === 'BHYT' && (
          <Field label="Số thẻ BHYT" wide error={errors.insuranceNumber}>
            <input
              aria-label="Số thẻ BHYT"
              required
              placeholder="Mã thẻ 10 hoặc 15 ký tự"
              {...field('insuranceNumber')}
            />
          </Field>
        )}
        <Field label="Lý do khám" error={errors.reason} wide>
          <textarea
            aria-label="Triệu chứng hoặc lý do khám"
            required
            placeholder="Triệu chứng của bạn"
            maxLength={600}
            {...field('reason')}
          />
        </Field>
      </div>
      <div className="limit">{a.reason.length}/600</div>
      <div className="consent">
        <input
          id="agreed"
          type="checkbox"
          checked={agreed}
          onChange={(e) => agree(e.target.checked)}
          aria-invalid={!!errors.consent}
        />
        <div>
          <label htmlFor="agreed">Tôi đã đọc và đồng ý với </label>
          <button type="button" className="link" onClick={() => show(true)}>
            Chính sách bảo vệ dữ liệu cá nhân
          </button>{' '}
          và cho phép {clinic.name} xử lý thông tin để tiếp nhận lịch khám. <em>*</em>
          {errors.consent && <small role="alert">{errors.consent}</small>}
        </div>
      </div>
      {isMock && (
        <p className="trial">
          <ShieldCheck />
          Bản thử nghiệm lưu phiếu trên trình duyệt này. Chỉ dùng dữ liệu giả.
        </p>
      )}
      {policy && (
        <Modal title="Chính sách bảo mật" close={() => show(false)}>
          <p>{clinic.privacy}</p>
        </Modal>
      )}
    </div>
  )
}

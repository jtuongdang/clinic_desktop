import { useEffect, useState } from 'react'
import { CalendarDays, LogIn, LogOut, ShieldCheck, UserPlus, UserRound } from 'lucide-react'
import type { Appointment, Catalog, PatientProfile } from '../types'
import { api, displayDate, phoneOK, problem, today } from '../services/clinicApi'
import { Ticket } from './Booking'
import { Notice } from './Shared'
import { SelectMenu } from './SelectMenu'
import { InvoicePayments } from './InvoicePayments'

type Props = {
  data?: Catalog
  patient?: PatientProfile
  onAuthChange: (patient?: PatientProfile) => void
}

export function Account({ data, patient, onAuthChange }: Props) {
  const [mode, setMode] = useState<'login' | 'register'>('login')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  // Login form
  const [loginPhone, setLoginPhone] = useState('')
  const [loginPassword, setLoginPassword] = useState('')

  // Register form
  const [fullName, setFullName] = useState('')
  const [phone, setPhone] = useState('')
  const [birthDate, setBirthDate] = useState('')
  const [gender, setGender] = useState('Nam')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')

  // Logged-in appointments
  const [appointments, setAppointments] = useState<Appointment[]>()
  const [loadingList, setLoadingList] = useState(false)

  useEffect(() => {
    if (!patient) {
      setAppointments(undefined)
      return
    }
    let alive = true
    setLoadingList(true)
    api.auth
      .appointments()
      .then((list) => {
        if (alive) setAppointments(list)
      })
      .catch((e) => {
        if (alive) setError(problem(e))
      })
      .finally(() => {
        if (alive) setLoadingList(false)
      })
    return () => {
      alive = false
    }
  }, [patient])

  async function handleLogin(e: React.FormEvent) {
    e.preventDefault()
    setError('')
    setSuccess('')
    if (!phoneOK(loginPhone.trim())) {
      setError('Nhập số điện thoại Việt Nam 10 chữ số (bắt đầu bằng 03, 05, 07, 08 hoặc 09).')
      return
    }
    if (!loginPassword) {
      setError('Vui lòng nhập mật khẩu.')
      return
    }
    setBusy(true)
    try {
      const session = await api.auth.login({
        phone: loginPhone.trim(),
        password: loginPassword,
      })
      onAuthChange(session.patient)
      setLoginPassword('')
      setSuccess('Đăng nhập thành công.')
    } catch (err) {
      setError(problem(err))
    } finally {
      setBusy(false)
    }
  }

  async function handleRegister(e: React.FormEvent) {
    e.preventDefault()
    setError('')
    setSuccess('')
    if (fullName.trim().length < 2) {
      setError('Vui lòng nhập họ và tên đầy đủ.')
      return
    }
    if (!phoneOK(phone.trim())) {
      setError('Số điện thoại Việt Nam không hợp lệ (10 chữ số, bắt đầu 03/05/07/08/09).')
      return
    }
    if (!birthDate || birthDate > today() || birthDate < '1900-01-01') {
      setError('Vui lòng chọn ngày sinh hợp lệ.')
      return
    }
    if (password.length < 6) {
      setError('Mật khẩu cần tối thiểu 6 ký tự.')
      return
    }
    if (password !== confirmPassword) {
      setError('Mật khẩu xác nhận không khớp.')
      return
    }
    setBusy(true)
    try {
      const session = await api.auth.register({
        fullName: fullName.trim(),
        phone: phone.trim(),
        birthDate,
        gender,
        email: email.trim() || undefined,
        password,
      })
      onAuthChange(session.patient)
      setPassword('')
      setConfirmPassword('')
      setSuccess('Tạo tài khoản và đồng bộ hồ sơ thành công!')
    } catch (err) {
      setError(problem(err))
    } finally {
      setBusy(false)
    }
  }

  async function handleCancel(a: Appointment, reason: string) {
    setBusy(true)
    setError('')
    try {
      const updated = await api.cancel(a.code, reason)
      setAppointments((old) =>
        old?.map((item) =>
          item.code === a.code
            ? updated || { ...a, status: 'CANCELLED', cancelReason: reason }
            : item,
        ),
      )
    } catch (err) {
      setError(problem(err))
    } finally {
      setBusy(false)
    }
  }

  function handleLogout() {
    api.auth.logout()
    onAuthChange(undefined)
    setAppointments(undefined)
    setSuccess('Đã đăng xuất.')
  }

  if (patient) {
    return (
      <section className="wrap sheet records">
        <div
          className="ticket"
          style={{ display: 'grid', gap: '1rem', marginBottom: '1.5rem' }}
        >
          <div className="row" style={{ alignItems: 'center', justifyContent: 'space-between' }}>
            <div>
              <b className="status CONFIRMED">Đã đăng nhập</b>
              <h2 style={{ margin: '0.35rem 0 0.2rem' }}>{patient.fullName}</h2>
              <p style={{ margin: 0, opacity: 0.85 }}>
                Mã bệnh nhân: <strong className="mono">{patient.patientCode || `BN-${patient.id}`}</strong>
              </p>
            </div>
            <div className="tools" style={{ margin: 0 }}>
              <a className="reserve" href="#dang-ky-kham" style={{ display: 'inline-flex', alignItems: 'center', gap: '0.4rem', textDecoration: 'none' }}>
                <CalendarDays size={18} />
                Đặt lịch khám
              </a>
              <button type="button" onClick={handleLogout} disabled={busy}>
                <LogOut size={16} />
                Đăng xuất
              </button>
            </div>
          </div>
          <dl style={{ margin: 0 }}>
            <dt>Điện thoại</dt>
            <dd>{patient.phone}</dd>
            <dt>Ngày sinh</dt>
            <dd>{patient.birthDate ? displayDate(patient.birthDate) : 'Chưa cập nhật'}</dd>
            <dt>Giới tính</dt>
            <dd>{patient.gender}</dd>
            {patient.email && (
              <>
                <dt>Email</dt>
                <dd>{patient.email}</dd>
              </>
            )}
          </dl>
        </div>

        <InvoicePayments key={patient.id} />
        <h3 style={{ marginBottom: '0.75rem' }}>Lịch hẹn của tôi</h3>
        {error && <p role="alert">{error}</p>}
        {success && <p role="status">{success}</p>}
        {loadingList && <Notice text="Đang tải danh sách lịch hẹn…" />}
        {!loadingList && appointments?.length === 0 && (
          <Notice text="Bạn chưa có lịch hẹn nào. Nhấn 'Đặt lịch khám' để đặt lịch mới — thông tin cá nhân sẽ được điền sẵn." />
        )}
        {data &&
          appointments?.map((a) => (
            <Ticket
              key={a.code}
              a={a}
              data={data}
              busy={busy}
              cancel={(reason) => handleCancel(a, reason)}
            />
          ))}
      </section>
    )
  }

  return (
    <section className="wrap sheet records" style={{ maxWidth: 680 }}>
      <div style={{ display: 'flex', gap: '0.75rem', marginBottom: '1.25rem' }}>
        <button
          type="button"
          className={mode === 'login' ? 'reserve' : ''}
          onClick={() => {
            setMode('login')
            setError('')
            setSuccess('')
          }}
        >
          <LogIn size={16} />
          Đăng nhập
        </button>
        <button
          type="button"
          className={mode === 'register' ? 'reserve' : ''}
          onClick={() => {
            setMode('register')
            setError('')
            setSuccess('')
          }}
        >
          <UserPlus size={16} />
          Tạo tài khoản mới
        </button>
      </div>

      {error && <p role="alert">{error}</p>}
      {success && <p role="status">{success}</p>}

      {mode === 'login' ? (
        <form onSubmit={handleLogin} className="ticket" style={{ display: 'grid', gap: '1rem' }}>
          <h2 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <UserRound size={22} />
            Đăng nhập tài khoản bệnh nhân
          </h2>
          <p style={{ margin: 0 }}>
            Đăng nhập bằng số điện thoại đã đăng ký để tự động điền thông tin đặt lịch và theo dõi lịch hẹn đồng bộ với phòng khám.
          </p>
          <label>
            Số điện thoại
            <input
              type="tel"
              placeholder="09xxxxxxxx"
              value={loginPhone}
              onChange={(e) => setLoginPhone(e.target.value)}
              disabled={busy}
              required
            />
          </label>
          <label>
            Mật khẩu
            <input
              type="password"
              placeholder="Nhập mật khẩu"
              value={loginPassword}
              onChange={(e) => setLoginPassword(e.target.value)}
              disabled={busy}
              required
            />
          </label>
          <button type="submit" className="reserve" disabled={busy}>
            <LogIn size={18} />
            {busy ? 'Đang đăng nhập…' : 'Đăng nhập'}
          </button>
        </form>
      ) : (
        <form onSubmit={handleRegister} className="ticket" style={{ display: 'grid', gap: '1rem' }}>
          <h2 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <ShieldCheck size={22} />
            Tạo tài khoản bệnh nhân
          </h2>
          <p style={{ margin: 0 }}>
            Nếu bạn từng khám tại phòng khám bằng số điện thoại này, hệ thống sẽ tự động liên kết với hồ sơ hiện có.
          </p>
          <label>
            Họ và tên *
            <input
              type="text"
              placeholder="Nguyễn Văn An"
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              disabled={busy}
              required
            />
          </label>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '0.75rem' }}>
            <label>
              Số điện thoại *
              <input
                type="tel"
                placeholder="09xxxxxxxx"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                disabled={busy}
                required
              />
            </label>
            <label>
              Ngày sinh *
              <input
                type="date"
                max={today()}
                min="1900-01-01"
                value={birthDate}
                onChange={(e) => setBirthDate(e.target.value)}
                disabled={busy}
                required
              />
            </label>
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '0.75rem' }}>
            <div className="record-field">
              <span>Giới tính *</span>
              <SelectMenu
                ariaLabel="Giới tính"
                value={gender}
                onChange={setGender}
                disabled={busy}
                options={[
                  { value: 'Nam', label: 'Nam' },
                  { value: 'Nữ', label: 'Nữ' },
                  { value: 'Khác', label: 'Khác' },
                ]}
              />
            </div>
            <label>
              Email (tùy chọn)
              <input
                type="email"
                placeholder="email@example.com"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                disabled={busy}
              />
            </label>
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '0.75rem' }}>
            <label>
              Mật khẩu (tối thiểu 6 ký tự) *
              <input
                type="password"
                placeholder="••••••"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                disabled={busy}
                required
              />
            </label>
            <label>
              Xác nhận mật khẩu *
              <input
                type="password"
                placeholder="••••••"
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                disabled={busy}
                required
              />
            </label>
          </div>
          <button type="submit" className="reserve" disabled={busy}>
            <UserPlus size={18} />
            {busy ? 'Đang tạo tài khoản…' : 'Tạo tài khoản'}
          </button>
        </form>
      )}
    </section>
  )
}

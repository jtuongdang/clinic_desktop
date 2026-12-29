import type {
  Appointment,
  AuthSession,
  Catalog,
  LoginDTO,
  PatientInvoice,
  PatientProfile,
  PatientQrPayment,
  RegisterDTO,
  RequestDTO,
  Slot,
  SlotQuery,
} from '../types'
import { mock, shifts } from '../data/mockClinicData'
const base = import.meta.env.VITE_API_BASE_URL?.trim().replace(/\/+$/, '')
export const isMock = !base
const key = 'cantho.appointments.v1'
const tokenKey = 'cantho.patient.token.v1'
export const getToken = () => localStorage.getItem(tokenKey) || ''
export const setToken = (t: string) => {
  if (t) localStorage.setItem(tokenKey, t)
  else localStorage.removeItem(tokenKey)
}
const clock = new Intl.DateTimeFormat('sv-SE', {
  timeZone: 'Asia/Ho_Chi_Minh',
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
})
export const now = () => clock.format(new Date())
export const today = () => now().slice(0, 10)
export const weekday = (date: string) => new Date(date + 'T00:00Z').getUTCDay()
export const week = ['Chủ nhật', 'Thứ 2', 'Thứ 3', 'Thứ 4', 'Thứ 5', 'Thứ 6', 'Thứ 7']
export const plus = (days: number, date = today()) =>
  new Date(Date.parse(date) + 86400000 * days).toISOString().slice(0, 10)
export const expired = (date: string, time: string) => date + ' ' + time <= now()
export const displayDate = (date: string) => date.split('-').reverse().join('/')
export const phoneOK = (value: string) => /^0[35789]\d{8}$/.test(value)
export const price = (n: number) => n.toLocaleString('vi-VN') + ' ₫'
export const problem = (e: unknown) =>
  e instanceof Error ? e.message : 'Có lỗi xảy ra. Vui lòng thử lại.'
function saved(): Appointment[] {
  try {
    return JSON.parse(localStorage.getItem(key) ?? '[]')
  } catch {
    throw Error('Không đọc được lịch hẹn. Hãy kiểm tra bộ nhớ trình duyệt.')
  }
}
function write(all: Appointment[]) {
  try {
    localStorage.setItem(key, JSON.stringify(all))
  } catch {
    throw Error('Không thể lưu phiếu. Vui lòng kiểm tra dung lượng và quyền lưu dữ liệu.')
  }
}
async function rawCall<T>(urlPath: string, method = 'GET', body?: unknown): Promise<T> {
  let r: Response
  const headers: Record<string, string> = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const token = getToken()
  if (token) headers['Authorization'] = 'Bearer ' + token
  try {
    r = await fetch(base + urlPath, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
      signal: AbortSignal.timeout(12000),
      cache: 'no-store',
    })
  } catch {
    throw Error('Không kết nối được máy chủ. Vui lòng kiểm tra dịch vụ API đang chạy.')
  }
  if (!r.ok) {
    let serverMessage = ''
    try {
      const errJson = (await r.json()) as { message?: string }
      if (errJson?.message) serverMessage = errJson.message
    } catch {
      // ignore non-json error body
    }
    throw Error(
      serverMessage ||
        (r.status === 409
          ? 'Khung giờ vừa được đặt. Hãy chọn giờ khác.'
          : 'Không thực hiện được yêu cầu. Vui lòng thử lại.'),
    )
  }
  if (r.status === 204) return undefined as T
  try {
    return await r.json()
  } catch {
    throw Error('Dữ liệu phản hồi không đúng định dạng.')
  }
}
async function call<T>(path: string, local: () => T, method = 'GET', body?: unknown): Promise<T> {
  if (!base) {
    await new Promise((resolve) => setTimeout(resolve, 220))
    if (body && navigator.locks) return navigator.locks.request(key, () => local())
    return local()
  }
  return rawCall<T>('/api/public/' + path, method, body)
}
function free(q: SlotQuery, time: string, all: Appointment[]) {
  return mock.doctors.find(
    (d) =>
      d.departmentId === q.departmentId &&
      (!q.doctorId || d.id === q.doctorId) &&
      d.days.includes(weekday(q.date)) &&
      (shifts.indexOf(time) + Number(d.id.slice(2)) + Number(q.date.slice(-2))) % 6 !== 0 &&
      !all.some(
        (a) =>
          a.status !== 'CANCELLED' && a.doctorId === d.id && a.date === q.date && a.time === time,
      ),
  )
}
export const api = {
  catalog: async (): Promise<Catalog> => {
    const get = <K extends keyof Catalog>(k: K) => call(k, () => mock[k])
    const [departments, doctors, packages, equipment] = await Promise.all([
      get('departments'),
      get('doctors'),
      get('packages'),
      get('equipment'),
    ])
    return { departments, doctors, packages, equipment }
  },
  slots: (q: SlotQuery) =>
    call<Slot[]>(
      'slots?' +
        new URLSearchParams({
          departmentId: q.departmentId,
          date: q.date,
          ...(q.doctorId ? { doctorId: q.doctorId } : {}),
        }),
      () => {
        const all = saved()
        if (
          !mock.doctors.some(
            (d) =>
              d.departmentId === q.departmentId &&
              (!q.doctorId || d.id === q.doctorId) &&
              d.days.includes(weekday(q.date)),
          )
        )
          return []
        return shifts.map((time) => ({ time, available: !!free(q, time, all) }))
      },
    ),
  create: (data: RequestDTO) =>
    call<Appointment>(
      'appointments',
      () => {
        const all = saved(),
          doctor = free(data, data.time, all)
        if (!doctor || expired(data.date, data.time) || !shifts.includes(data.time))
          throw Error('Giờ khám không còn trống. Vui lòng chọn lại.')
        let code: string
        do {
          code =
            'LH-' +
            data.date.replaceAll('-', '').slice(2) +
            '-' +
            crypto
              .getRandomValues(new Uint32Array(1))[0]
              .toString(36)
              .toUpperCase()
              .padStart(7, '0')
        } while (all.some((a) => a.code === code))
        const record: Appointment = { ...data, doctorId: doctor.id, code, status: 'PENDING' }
        write([record, ...all])
        return record
      },
      'POST',
      data,
    ),
  lookup: (query: string) =>
    call<Appointment[]>(
      'appointments/lookup?' +
        new URLSearchParams(phoneOK(query) ? { phone: query } : { code: query }),
      () => saved().filter((a) => a.code === query || a.phone === query),
    ),
  cancel: (code: string, reason: string) =>
    call<Appointment | void>(
      'appointments/' + encodeURIComponent(code) + '/cancel',
      () => {
        const all = saved(),
          a = all.find((item) => item.code === code)
        if (!a || a.status === 'CANCELLED' || expired(a.date, a.time))
          throw Error('Không thể hủy lịch này. Vui lòng tra cứu lại.')
        a.status = 'CANCELLED'
        a.cancelReason = reason
        write(all)
        return a
      },
      'PATCH',
      { reason },
    ),
  auth: {
    register: async (data: RegisterDTO): Promise<AuthSession> => {
      if (!base) throw Error('Cần kết nối máy chủ API để đăng ký tài khoản.')
      const session = await rawCall<AuthSession>('/api/auth/register', 'POST', data)
      setToken(session.token)
      return session
    },
    login: async (data: LoginDTO): Promise<AuthSession> => {
      if (!base) throw Error('Cần kết nối máy chủ API để đăng nhập.')
      const session = await rawCall<AuthSession>('/api/auth/login', 'POST', data)
      setToken(session.token)
      return session
    },
    me: async (): Promise<PatientProfile | undefined> => {
      if (!base || !getToken()) return undefined
      try {
        const res = await rawCall<{ patient: PatientProfile }>('/api/auth/me', 'GET')
        return res.patient
      } catch {
        setToken('')
        return undefined
      }
    },
    appointments: async (): Promise<Appointment[]> => {
      if (!base || !getToken()) return []
      return rawCall<Appointment[]>('/api/auth/appointments', 'GET')
    },
    invoices: () => rawCall<PatientInvoice[]>('/api/auth/invoices'),
    createInvoiceQr: (invoiceId: number) =>
      rawCall<PatientQrPayment>(`/api/auth/invoices/${invoiceId}/qr`, 'POST'),
    invoiceQrStatus: (reference: string) =>
      rawCall<PatientQrPayment>(`/api/auth/qr-payments/${encodeURIComponent(reference)}`),
    confirmInvoiceQr: (reference: string) =>
      rawCall<PatientQrPayment>(`/api/auth/qr-payments/${encodeURIComponent(reference)}`, 'POST'),
    logout: () => setToken(''),
  },
}

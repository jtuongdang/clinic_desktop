export type Department = { id: string; name: string }
export type Doctor = {
  id: string
  departmentId: string
  name: string
  title: string
  years: number
  certificate: string
  focus: string
  days: number[]
}
export type Package = {
  id: string
  departmentId: string
  name: string
  items: string[]
  minutes: number
  price: number
}
export type Equipment = {
  id: string
  name: string
  photo?: number
  zone: string
  purpose: string
  safety: string
  specs: Record<string, string>
  points: [string, string][]
}
export type Catalog = {
  departments: Department[]
  doctors: Doctor[]
  packages: Package[]
  equipment: Equipment[]
}
export type SlotQuery = { departmentId: string; doctorId?: string; date: string }
export type Slot = { time: string; available: boolean }
export type Selection = {
  date?: string
  departmentId?: string
  doctorId?: string
  packageId?: string
}
export type Book = (initial?: Selection) => void
export type RequestDTO = SlotQuery & {
  packageId?: string
  time: string
  payment: 'BHYT' | 'Viện phí'
  email?: string
  international?: boolean
  fullName: string
  phone: string
  birthDate: string
  gender: string
  insuranceNumber?: string
  reason: string
}
export type Appointment = RequestDTO & {
  code: string
  status: 'PENDING' | 'CONFIRMED' | 'CANCELLED'
  cancelReason?: string
}
export type PatientProfile = {
  id: number
  patientCode?: string
  fullName: string
  phone: string
  email?: string
  birthDate: string
  gender: string
}
export type RegisterDTO = {
  fullName: string
  phone: string
  password: string
  birthDate: string
  gender: string
  email?: string
}
export type LoginDTO = {
  phone: string
  password: string
}
export type AuthSession = {
  token: string
  patient: PatientProfile
}
export interface PatientInvoice {
  id: number
  number: string
  visitId: number
  visitDate: string
  amountDue: number
  amountPaid: number
}

export interface PatientQrPayment {
  reference: string
  invoiceId: number
  amount: number
  status: 'CHO_THANH_TOAN' | 'THANH_CONG' | 'HET_HAN'
  payUrl?: string
}

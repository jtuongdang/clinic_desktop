import { useState } from 'react'
import {
  ArrowRight,
  CalendarDays,
  Search,
  Stethoscope,
  GraduationCap,
  BriefcaseMedical,
  RotateCcw,
} from 'lucide-react'
import { DoctorList, normalize } from './Details'
import { Notice } from './Shared'
import { SelectMenu } from './SelectMenu'
import type { Book, Catalog, Package } from '../types'
import { price, week } from '../services/clinicApi'
type Props = { data: Catalog; book: Book; initial?: string }
const pick = (p: Package) => ({ departmentId: p.departmentId, packageId: p.id })
export function Prices({ data, book }: Props) {
  return (
    <section className="wrap sheet">
      <h2>Bảng giá tham khảo</h2>
      {data.packages.map((p) => (
        <div className="price-row" key={p.id}>
          <a href={'#goi-kham/' + p.id}>
            <span>{p.name}</span>
            <ArrowRight size={17} />
          </a>
          <b>{price(p.price)}</b>
          <button className="link" onClick={() => book(pick(p))}>
            Đặt lịch
          </button>
        </div>
      ))}
      {!data.packages.length && <Notice text="Chưa có giá gói khám." />}
      <p className="mt-4">
        Chọn tên gói để xem danh mục. Chi phí thực tế tùy chỉ định và quyền lợi bảo hiểm.
      </p>
    </section>
  )
}
export function Directory({ data, book, initial = '' }: Props) {
  const [term, search] = useState(new URLSearchParams('term=' + initial).get('term') || ''),
    [dep, setDep] = useState(''),
    [title, setTitle] = useState(''),
    [day, setDay] = useState('')
  const [all, expand] = useState(false),
    [years, duration] = useState(0)
  const doctors = data.doctors.filter(
    (d) =>
      d.years >= years &&
      normalize(d.name).includes(normalize(term)) &&
      (!dep || dep === d.departmentId) &&
      (!title || title === d.title) &&
      (!day || d.days.includes(Number(day))),
  )

  return (
    <section id="bac-si" className="wrap">
      <form
        className="filters"
        onSubmit={(e) => {
          e.preventDefault()
          document.querySelector('.directory')?.scrollIntoView()
        }}
      >
        <label className="typebox">
          <Search size={19} />
          <input
            aria-label="Tìm theo tên bác sĩ"
            placeholder="Tìm theo tên bác sĩ"
            value={term}
            onChange={(e) => search(e.target.value)}
          />
        </label>
        <div className="typebox">
          <Stethoscope />
          <SelectMenu
            variant="filter"
            ariaLabel="Lọc chuyên khoa"
            value={dep}
            onChange={setDep}
            options={[
              { value: '', label: 'Tất cả chuyên khoa' },
              ...data.departments.map((d) => ({ value: d.id, label: d.name })),
            ]}
          />
        </div>
        <div className="typebox">
          <GraduationCap />
          <SelectMenu
            variant="filter"
            ariaLabel="Lọc học vị"
            value={title}
            onChange={setTitle}
            options={[
              { value: '', label: 'Học vị & chức danh' },
              ...[...new Set(data.doctors.map((d) => d.title))].map((t) => ({
                value: t,
                label: t,
              })),
            ]}
          />
        </div>
        <div className="typebox">
          <CalendarDays />
          <SelectMenu
            variant="filter"
            ariaLabel="Lọc ngày trực"
            value={day}
            onChange={setDay}
            options={[
              { value: '', label: 'Ngày trực' },
              ...week.map((w, i) => ({ value: String(i), label: w })),
            ]}
          />
        </div>
        <div className="typebox">
          <BriefcaseMedical />
          <SelectMenu
            variant="filter"
            ariaLabel="Kinh nghiệm"
            value={String(years)}
            onChange={(v) => duration(Number(v))}
            options={[
              { value: '0', label: 'Kinh nghiệm' },
              { value: '10', label: 'Từ 10 năm' },
              { value: '15', label: 'Từ 15 năm' },
              { value: '20', label: 'Từ 20 năm' },
            ]}
          />
        </div>
        <div className="filter-actions">
          <button
            type="button"
            className="link"
            onClick={() => {
              setDep('')
              setTitle('')
              setDay('')
              duration(0)
              search('')
              expand(false)
            }}
          >
            <RotateCcw />
            Đặt lại
          </button>
          <button className="find">
            <Search size={18} />
            Tìm kiếm
          </button>
        </div>
      </form>
      <h2>Danh sách Bác sĩ - Chuyên gia</h2>
      <DoctorList data={data} doctors={doctors.slice(0, all ? undefined : 6)} book={book} />
      {!doctors.length && <Notice text="Không tìm thấy bác sĩ phù hợp. Hãy thử đổi bộ lọc." />}
      {doctors.length > 6 && (
        <button className="link mt-5" onClick={() => expand(!all)}>
          {all ? 'Thu gọn' : 'Xem tất cả bác sĩ'}
        </button>
      )}
    </section>
  )
}

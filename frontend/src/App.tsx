import { useEffect, useState } from 'react'
import { ArrowUp, PhoneCall } from 'lucide-react'
import { Actions, Header, Home, Logo, PageCover, pages, Privacy, Why } from './components/Home'
import { Modal, Notice } from './components/Shared'
import { About, EquipmentGallery, Guide, Reading } from './components/Explore'
import {
  SpecialtyIndex,
  Specialty,
  Profile,
  PackageIndex,
  PackageDetail,
} from './components/Details'
import { titles } from './data/mockClinicData'
import { today, weekday } from './services/clinicApi'
import { Directory, Prices } from './components/Catalog'
import { Booking, Lookup } from './components/Booking'
import { Account } from './components/Account'
import { clinic } from './data/mockClinicData'
import { api, problem, isMock } from './services/clinicApi'
import type { Catalog, PatientProfile, Selection } from './types'

function current() {
  return location.hash.slice(1) || 'trang-chu'
}
export function App() {
  const [panel, show] = useState<'legal' | 'privacy'>(),
    [path, navigate] = useState(current),
    [data, set] = useState<Catalog>(),
    [patient, setPatient] = useState<PatientProfile>(),
    [error, fail] = useState(''),
    [attempt, refresh] = useState(0)
  const [route, argument = ''] = path.split('/')
  const page = Object.hasOwn(pages, route) ? route : 'trang-chu'
  const doctor = page === 'bac-si' ? data?.doctors.find((d) => d.id === argument) : undefined
  const dept = page === 'chuyen-khoa' ? data?.departments.find((d) => d.id === argument) : undefined
  const plan = page === 'goi-kham' ? data?.packages.find((p) => p.id === argument) : undefined
  const detail = doctor
    ? (titles[doctor.title] ?? doctor.title) + ' ' + doctor.name
    : dept?.name || plan?.name
  const bookingLink = doctor
    ? '#dang-ky-kham/departmentId=' + doctor.departmentId + '&doctorId=' + doctor.id
    : dept
      ? '#dang-ky-kham/departmentId=' + dept.id
      : plan
        ? '#dang-ky-kham/departmentId=' + plan.departmentId + '&packageId=' + plan.id
        : undefined
  const home = page === 'trang-chu'
  useEffect(() => {
    const change = () => {
      show(undefined)
      navigate(current())
    }
    window.addEventListener('hashchange', change)
    return () => window.removeEventListener('hashchange', change)
  }, [])
  useEffect(() => {
    document.title = home ? clinic.name : (detail || pages[page]) + ' | ' + clinic.name
    window.scrollTo({ top: 0, behavior: 'instant' })
  }, [path, page, home, detail])
  useEffect(() => {
    let alive = true
    api.auth.me().then((p) => {
      if (alive && p) setPatient(p)
    })
    return () => {
      alive = false
    }
  }, [])
  useEffect(() => {
    let alive = true
    fail('')
    api
      .catalog()
      .then((v) => {
        if (alive) set(v)
      })
      .catch((e) => {
        if (alive) fail(problem(e))
      })
    return () => {
      alive = false
    }
  }, [attempt])
  const book = (s: Selection = {}) => {
    location.hash =
      'dang-ky-kham/' + new URLSearchParams(Object.entries(s).filter(([, v]) => !!v)).toString()
  }
  const params = new URLSearchParams(argument)
  const departmentId = data?.departments.find((d) => d.id === params.get('departmentId'))?.id
  const date = params.get('date') || ''
  const initial = {
    date:
      /^\d{4}-\d{2}-\d{2}$/.test(date) && date >= today() && Number.isFinite(weekday(date))
        ? date
        : undefined,
    departmentId: departmentId || '',
    packageId: data?.packages.find(
      (p) => p.id === params.get('packageId') && p.departmentId === departmentId,
    )?.id,
    doctorId: data?.doctors.find(
      (d) => d.id === params.get('doctorId') && d.departmentId === departmentId,
    )?.id,
  }
  const close = () => {
    location.hash = 'trang-chu'
  }
  const pending = (
    <Notice
      text={error || 'Đang tải thông tin phòng khám…'}
      retry={error ? () => refresh(attempt + 1) : undefined}
    />
  )
  return (
    <>
      <Header data={data} bookingLink={bookingLink} patient={patient} />
      <main key={path} className={home ? 'homepage' : 'subpage'}>
        {home ? (
          <>
            <Home data={data} />
            {!data && pending}
            <About />
            <Guide book={book} />
          </>
        ) : (
          <>
            {(!argument || data) && (
              <PageCover page={page} detail={detail} bookingLink={bookingLink} />
            )}
            {page === 'gioi-thieu' ? (
              <>
                <Why />
                <About />
              </>
            ) : page === 'huong-dan' || page === 'lien-he' ? (
              <Guide book={book} contact={page === 'lien-he'} />
            ) : page === 'suc-khoe' ? (
              <Reading />
            ) : page === 'tai-khoan' ? (
              <Account data={data} patient={patient} onAuthChange={setPatient} />
            ) : !data ? (
              pending
            ) : (
              <>
                {page === 'chuyen-khoa' &&
                  (dept ? (
                    <Specialty data={data} dept={dept} book={book} />
                  ) : (
                    <SpecialtyIndex data={data} />
                  ))}
                {page === 'goi-kham' &&
                  (plan ? (
                    <PackageDetail data={data} plan={plan} book={book} />
                  ) : (
                    <PackageIndex data={data} book={book} />
                  ))}
                {page === 'bac-si' &&
                  (doctor ? (
                    <Profile data={data} doctor={doctor} book={book} />
                  ) : (
                    <Directory data={data} book={book} />
                  ))}

                {page === 'thiet-bi' && <EquipmentGallery list={data.equipment} />}
                {page === 'gia' && <Prices data={data} book={book} />}
                {page === 'dang-ky-kham' && (
                  <Booking data={data} initial={initial} close={close} patient={patient} />
                )}
                {page === 'tra-cuu' && <Lookup data={data} close={close} />}
              </>
            )}
          </>
        )}
      </main>
      <footer>
        <div className="wrap">
          <Logo />
          <div>
            <b>{clinic.name}</b>
            <p>{clinic.address}</p>
            <a href={'tel:' + clinic.phone}>Tổng đài {clinic.phone}</a> ·{' '}
            <a href="tel:115">Cấp cứu 115</a>
          </div>
          <div>
            <a href="#lien-he">Liên hệ & chỉ đường</a>
            <a href="#goi-kham">Gói khám</a>
            <a href="#gia">Bảng giá dịch vụ</a>
            <a href="#tra-cuu">Tra cứu lịch hẹn</a>
          </div>
          <div>
            <button onClick={() => show('privacy')}>Chính sách bảo mật</button>
            <button onClick={() => show('legal')}>Thông tin pháp lý</button>
            <p>
              © {new Date().getFullYear()} {isMock ? '· Bản minh họa' : ''}
            </p>
          </div>
        </div>
      </footer>
      <div className="float-tools">
        <button aria-label="Về đầu trang" onClick={() => window.scrollTo({ top: 0 })}>
          <ArrowUp />
        </button>
        <a href="tel:115" aria-label="Gọi cấp cứu 115">
          <PhoneCall />
          <span>115</span>
        </a>
      </div>
      <Actions mode="fixed" bookingLink={bookingLink} />
      {home && isMock && <Privacy />}
      {panel && (
        <Modal
          title={panel === 'legal' ? 'Thông tin pháp lý' : 'Chính sách bảo mật'}
          close={() => show(undefined)}
        >
          <p>{clinic[panel]}</p>
        </Modal>
      )}
    </>
  )
}

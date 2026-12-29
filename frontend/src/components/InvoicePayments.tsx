import { useCallback, useEffect, useState } from 'react'
import { CheckCircle2, QrCode, ReceiptText } from 'lucide-react'
import { QRCodeSVG } from 'qrcode.react'
import { api, displayDate, price, problem } from '../services/clinicApi'
import type { PatientInvoice, PatientQrPayment } from '../types'
import { Modal, Notice } from './Shared'
import './invoice-payments.css'

export function InvoicePayments() {
  const [invoices, setInvoices] = useState<PatientInvoice[]>()
  const [loadError, setLoadError] = useState('')
  const [selected, setSelected] = useState<PatientInvoice>()
  const [payment, setPayment] = useState<PatientQrPayment>()
  const [paymentError, setPaymentError] = useState('')
  const [busy, setBusy] = useState(false)

  const refresh = useCallback(async () => {
    setLoadError('')
    try {
      setInvoices(await api.auth.invoices())
    } catch (e) {
      setLoadError(problem(e))
    }
  }, [])

  useEffect(() => { void refresh() }, [refresh])

  const reference = payment?.reference
  const status = payment?.status
  useEffect(() => {
    if (status !== 'CHO_THANH_TOAN' || !reference) return
    let active = true
    const poll = async () => {
      try {
        const current = await api.auth.invoiceQrStatus(reference)
        if (!active) return
        if (current.status !== 'CHO_THANH_TOAN') {
          setPayment(current)
          if (current.status === 'THANH_CONG') void refresh()
          return
        }
      } catch {
        // Một lần mất kết nối tạm thời không làm mất mã QR đang hiển thị.
      }
      if (active) timer = window.setTimeout(poll, 1500)
    }
    let timer = window.setTimeout(poll, 1500)
    return () => {
      active = false
      window.clearTimeout(timer)
    }
  }, [reference, status, refresh])

  async function openQr(invoice: PatientInvoice) {
    setSelected(invoice)
    setPayment(undefined)
    setPaymentError('')
    setBusy(true)
    try {
      setPayment(await api.auth.createInvoiceQr(invoice.id))
    } catch (e) {
      setPaymentError(problem(e))
      void refresh()
    } finally {
      setBusy(false)
    }
  }

  async function confirm(payment: PatientQrPayment) {
    setPaymentError('')
    setBusy(true)
    try {
      const result = await api.auth.confirmInvoiceQr(payment.reference)
      setPayment(result)
      if (result.status === 'THANH_CONG') void refresh()
    } catch (e) {
      setPaymentError(problem(e))
      void refresh()
    } finally {
      setBusy(false)
    }
  }

  function closeQr() {
    setSelected(undefined)
    setPayment(undefined)
    void refresh()
  }

  return (
    <section className="patient-invoices" aria-labelledby="patient-invoice-heading">
      <h3 id="patient-invoice-heading"><ReceiptText size={22} /> Viện phí của tôi</h3>
      {loadError ? <Notice text={loadError} retry={() => void refresh()} /> :
        !invoices ? <Notice text="Đang tải viện phí…" /> :
        invoices.length === 0 ? <Notice text="Bạn chưa có hóa đơn viện phí." /> :
        invoices.map((invoice) => (
          <article className="patient-invoice-row" key={invoice.id}>
            <div>
              <strong>{invoice.number}</strong>
              <span>Lượt khám {displayDate(invoice.visitDate)}</span>
            </div>
            <div className="patient-invoice-balance">
              <span>{invoice.amountDue > 0 ? 'Còn phải trả' : 'Đã thanh toán'}</span>
              <strong>{price(invoice.amountDue > 0 ? invoice.amountDue : invoice.amountPaid)}</strong>
            </div>
            {invoice.amountDue > 0 && (
              <button className="reserve" type="button" onClick={() => void openQr(invoice)}>
                <QrCode size={18} /> Thanh toán QR
              </button>
            )}
          </article>
        ))}

      {selected && (
        <Modal title="Thanh toán VNPay-QR" close={closeQr} busy={busy}>
          <div className="patient-qr-checkout">
            <span className="patient-qr-label">Giao dịch mô phỏng</span>
            <p className="patient-qr-invoice">Hóa đơn {selected.number}</p>
            <strong className="patient-qr-amount">{price(payment?.amount ?? selected.amountDue)}</strong>
            {paymentError && <p role="alert">{paymentError}</p>}
            {payment?.status === 'THANH_CONG' ? (
              <div className="patient-qr-success" role="status">
                <CheckCircle2 /> <strong>Thanh toán mô phỏng thành công</strong>
                <span>Phiếu thu đã được ghi nhận vào hóa đơn.</span>
              </div>
            ) : payment?.status === 'HET_HAN' ? (
              <>
                <p role="status">Mã QR đã hết hạn.</p>
                <button className="reserve" type="button" onClick={() => void openQr(selected)}>Tạo mã mới</button>
              </>
            ) : payment?.payUrl ? (
              <>
                <QRCodeSVG className="patient-qr-code" value={payment.payUrl} size={246} marginSize={4}
                  level="M" title="Mã QR viện phí" role="img" />
                <p>Quét bằng thiết bị cùng mạng hoặc xác nhận trực tiếp tại đây.</p>
                <button className="reserve" type="button" disabled={busy} onClick={() => void confirm(payment)}>
                  {busy ? 'Đang ghi nhận…' : 'Xác nhận thanh toán mô phỏng'}
                </button>
              </>
            ) : busy ? <p role="status">Đang tạo mã QR…</p> :
              <button className="reserve" type="button" onClick={() => void openQr(selected)}>Thử tạo lại mã</button>}
          </div>
        </Modal>
      )}
    </section>
  )
}

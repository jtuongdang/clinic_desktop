import { useEffect, useRef, type ReactNode } from 'react'
import { motion } from 'framer-motion'
import { X } from 'lucide-react'
export function Modal({
  title,
  close,
  children,
  busy = false,
}: {
  title: string
  close: () => void
  children: ReactNode
  busy?: boolean
}) {
  const ref = useRef<HTMLDialogElement>(null)
  useEffect(() => {
    const el = ref.current!
    el.showModal()
    document.body.style.overflow = 'hidden'
    return () => {
      el.close()
      document.body.style.overflow = ''
    }
  }, [])
  return (
    <dialog
      ref={ref}
      aria-labelledby="dialog-title"
      onCancel={(e) => {
        e.preventDefault()
        if (!busy) close()
      }}
    >
      <motion.div
        initial={{ opacity: 0, y: 12 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.2 }}
      >
        <div className="dialog-head">
          <h2 id="dialog-title">{title}</h2>
          <button type="button" className="icon" aria-label="Đóng" disabled={busy} onClick={close}>
            <X />
          </button>
        </div>
        <div className="dialog-body">{children}</div>
      </motion.div>
    </dialog>
  )
}
export function Heading({ tag, children }: { tag: string; children: ReactNode }) {
  return (
    <div className="heading">
      <span className="eyebrow">{tag}</span>
      <h2>{children}</h2>
    </div>
  )
}
export function Notice({ text, retry }: { text: string; retry?: () => void }) {
  return (
    <div className="notice" role="status">
      {text}
      {retry && (
        <button type="button" className="link ml-3" onClick={retry}>
          Thử lại
        </button>
      )}
    </div>
  )
}

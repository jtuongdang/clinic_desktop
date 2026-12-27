import { useEffect, useId, useRef, useState } from 'react'
import { Check, ChevronDown } from 'lucide-react'

export type SelectOption = {
  value: string
  label: string
  hint?: string
}

type Props = {
  value: string
  onChange: (value: string) => void
  options: SelectOption[]
  placeholder?: string
  ariaLabel: string
  invalid?: boolean
  disabled?: boolean
  variant?: 'field' | 'filter'
}

export function SelectMenu({
  value,
  onChange,
  options,
  placeholder = 'Chọn…',
  ariaLabel,
  invalid = false,
  disabled = false,
  variant = 'field',
}: Props) {
  const [open, setOpen] = useState(false)
  const [activeIndex, setActiveIndex] = useState(-1)
  const rootRef = useRef<HTMLDivElement>(null)
  const listRef = useRef<HTMLDivElement>(null)
  const listId = useId()

  const selectedIndex = options.findIndex((o) => o.value === value)
  const selected = selectedIndex >= 0 ? options[selectedIndex] : undefined
  const isPlaceholder = !selected || selected.value === ''

  useEffect(() => {
    if (!open) return
    const onPointerDown = (e: PointerEvent) => {
      if (!rootRef.current?.contains(e.target as Node)) setOpen(false)
    }
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setOpen(false)
    }
    window.addEventListener('pointerdown', onPointerDown)
    window.addEventListener('keydown', onKeyDown)
    return () => {
      window.removeEventListener('pointerdown', onPointerDown)
      window.removeEventListener('keydown', onKeyDown)
    }
  }, [open])

  useEffect(() => {
    if (!open) return
    const idx = selectedIndex >= 0 ? selectedIndex : 0
    setActiveIndex(idx)
  }, [open, selectedIndex])

  useEffect(() => {
    if (!open || activeIndex < 0) return
    const el = listRef.current?.children[activeIndex] as HTMLElement | undefined
    el?.scrollIntoView({ block: 'nearest' })
  }, [open, activeIndex])

  function choose(opt: SelectOption) {
    onChange(opt.value)
    setOpen(false)
  }

  function handleKeyDown(e: React.KeyboardEvent<HTMLButtonElement>) {
    if (disabled) return
    if (e.key === 'ArrowDown') {
      e.preventDefault()
      if (!open) {
        setOpen(true)
      } else {
        setActiveIndex((i) => (i + 1) % options.length)
      }
    } else if (e.key === 'ArrowUp') {
      e.preventDefault()
      if (!open) {
        setOpen(true)
      } else {
        setActiveIndex((i) => (i - 1 + options.length) % options.length)
      }
    } else if (e.key === 'Home' && open) {
      e.preventDefault()
      setActiveIndex(0)
    } else if (e.key === 'End' && open) {
      e.preventDefault()
      setActiveIndex(options.length - 1)
    } else if ((e.key === 'Enter' || e.key === ' ') && open) {
      e.preventDefault()
      if (activeIndex >= 0 && options[activeIndex]) {
        choose(options[activeIndex])
      }
    } else if (e.key === 'Tab' && open) {
      setOpen(false)
    }
  }

  return (
    <div
      ref={rootRef}
      className={`cselect cselect-${variant}${open ? ' is-open' : ''}`}
    >
      <button
        type="button"
        role="combobox"
        aria-label={ariaLabel}
        aria-expanded={open}
        aria-haspopup="listbox"
        aria-controls={listId}
        aria-invalid={invalid || undefined}
        disabled={disabled}
        className={`cselect-trigger${isPlaceholder ? ' is-placeholder' : ''}`}
        onClick={() => !disabled && setOpen((v) => !v)}
        onKeyDown={handleKeyDown}
      >
        <span className="cselect-value">{selected ? selected.label : placeholder}</span>
        <ChevronDown className="cselect-arrow" aria-hidden="true" />
      </button>

      {open && (
        <div
          ref={listRef}
          id={listId}
          role="listbox"
          aria-label={ariaLabel}
          className="cselect-menu"
        >
          {options.map((opt, idx) => {
            const isSelected = opt.value === value
            const isHighlighted = idx === activeIndex
            return (
              <button
                key={opt.value + '::' + idx}
                type="button"
                role="option"
                aria-selected={isSelected}
                className={
                  'cselect-option' +
                  (isSelected ? ' is-selected' : '') +
                  (isHighlighted ? ' is-active' : '')
                }
                onMouseEnter={() => setActiveIndex(idx)}
                onClick={() => choose(opt)}
              >
                <span className="cselect-option-body">
                  <span className="cselect-option-label">{opt.label}</span>
                  {opt.hint && <span className="cselect-option-hint">{opt.hint}</span>}
                </span>
                {isSelected && <Check className="cselect-check" aria-hidden="true" />}
              </button>
            )
          })}
        </div>
      )}
    </div>
  )
}

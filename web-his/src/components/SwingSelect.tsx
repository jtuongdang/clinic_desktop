import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Check, ChevronDown, Search } from 'lucide-react';

export interface SelectOption {
  value: string | number;
  label: string;
  subLabel?: string;
}

interface Props {
  value: string | number;
  options: SelectOption[];
  onChange: (value: string) => void;
  placeholder?: string;
  disabled?: boolean;
  searchable?: boolean;
  style?: React.CSSProperties;
  className?: string;
}

/** Custom FlatLaf/Desktop-style dropdown replacing ugly native OS <select> menus */
export const SwingSelect: React.FC<Props> = ({
  value,
  options,
  onChange,
  placeholder = '-- Chọn --',
  disabled = false,
  searchable,
  style,
  className = '',
}) => {
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState('');
  const [dropUp, setDropUp] = useState(false);
  const rootRef = useRef<HTMLDivElement>(null);
  const searchRef = useRef<HTMLInputElement>(null);

  const showSearch = searchable ?? options.length > 7;
  const selected = options.find((o) => String(o.value) === String(value));

  const normalizeVi = (s: string) =>
    s
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .replace(/đ/g, 'd')
      .replace(/Đ/g, 'd')
      .toLowerCase();

  const filtered = useMemo(() => {
    const q = normalizeVi(query.trim());
    if (!q) return options;
    const tokens = q.split(/\s+/).filter(Boolean);
    return options.filter((o) => {
      const hay = normalizeVi(`${o.label} ${o.subLabel || ''}`);
      return tokens.every((tk) => hay.includes(tk));
    });
  }, [options, query]);

  useEffect(() => {
    if (!open) {
      setQuery('');
      return;
    }
    if (rootRef.current) {
      const rect = rootRef.current.getBoundingClientRect();
      const spaceBelow = window.innerHeight - rect.bottom;
      setDropUp(spaceBelow < 240 && rect.top > 240);
    }
    if (showSearch) {
      setTimeout(() => searchRef.current?.focus(), 10);
    }
    const onOutside = (e: MouseEvent) => {
      if (rootRef.current && !rootRef.current.contains(e.target as Node)) {
        setOpen(false);
      }
    };
    const onEsc = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setOpen(false);
    };
    document.addEventListener('mousedown', onOutside);
    document.addEventListener('keydown', onEsc);
    return () => {
      document.removeEventListener('mousedown', onOutside);
      document.removeEventListener('keydown', onEsc);
    };
  }, [open, showSearch]);

  return (
    <div
      ref={rootRef}
      className={`sw-dd ${open ? 'open' : ''} ${disabled ? 'disabled' : ''} ${className}`}
      style={style}
    >
      <button
        type="button"
        className="sw-dd-trigger"
        disabled={disabled}
        onClick={() => !disabled && setOpen((v) => !v)}
        aria-haspopup="listbox"
        aria-expanded={open}
      >
        <span className={`sw-dd-text ${!selected ? 'placeholder' : ''}`}>
          {selected ? selected.label : placeholder}
        </span>
        <ChevronDown size={13} className={`sw-dd-arrow ${open ? 'rot' : ''}`} />
      </button>

      {open && (
        <div className={`sw-dd-menu ${dropUp ? 'up' : ''}`} role="listbox">
          {showSearch && (
            <div className="sw-dd-search">
              <Search size={12} color="#64748b" />
              <input
                ref={searchRef}
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                placeholder="Tìm nhanh..."
              />
            </div>
          )}
          <div className="sw-dd-list">
            {filtered.length === 0 ? (
              <div className="sw-dd-empty">Không có mục phù hợp</div>
            ) : (
              filtered.map((opt) => {
                const isSel = String(opt.value) === String(value);
                return (
                  <button
                    key={String(opt.value)}
                    type="button"
                    role="option"
                    aria-selected={isSel}
                    className={`sw-dd-item ${isSel ? 'selected' : ''}`}
                    onClick={() => {
                      onChange(String(opt.value));
                      setOpen(false);
                    }}
                  >
                    <div className="sw-dd-item-main">
                      <span>{opt.label}</span>
                      {opt.subLabel && <span className="sw-dd-item-sub">{opt.subLabel}</span>}
                    </div>
                    {isSel && <Check size={13} color="#1d6ec2" style={{ flexShrink: 0 }} />}
                  </button>
                );
              })
            )}
          </div>
        </div>
      )}
    </div>
  );
};

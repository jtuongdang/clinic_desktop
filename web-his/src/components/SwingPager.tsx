import React from 'react';

interface Props {
  page: number;
  pageSize: number;
  total: number;
  onChange: (page: number, pageSize: number) => void;
}

export const SwingPager: React.FC<Props> = ({ page, pageSize, total, onChange }) => {
  const totalPages = Math.max(1, Math.ceil(total / pageSize));
  return (
    <div className="sw-pager" style={{ gap: 4, whiteSpace: 'nowrap' }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 2 }}>
        <button type="button" className="sw-btn" style={{ height: 22, padding: '0 5px' }} disabled={page <= 1} onClick={() => onChange(1, pageSize)}>«</button>
        <button type="button" className="sw-btn" style={{ height: 22, padding: '0 5px' }} disabled={page <= 1} onClick={() => onChange(page - 1, pageSize)}>‹</button>
        <span style={{ padding: '0 3px' }}>
          <strong>{page}</strong>/{totalPages}
        </span>
        <button type="button" className="sw-btn" style={{ height: 22, padding: '0 5px' }} disabled={page >= totalPages} onClick={() => onChange(page + 1, pageSize)}>›</button>
        <button type="button" className="sw-btn" style={{ height: 22, padding: '0 5px' }} disabled={page >= totalPages} onClick={() => onChange(totalPages, pageSize)}>»</button>
      </div>
      <div style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
        <span>({total})</span>
        <select
          className="sw-select"
          style={{ height: 22, padding: '0 4px' }}
          value={pageSize}
          onChange={(e) => onChange(1, Number(e.target.value))}
        >
          {[20, 50, 100].map((s) => (
            <option key={s} value={s}>{s}</option>
          ))}
        </select>
      </div>
    </div>
  );
};

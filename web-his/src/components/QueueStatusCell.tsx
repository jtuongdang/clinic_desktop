import React from 'react';

export interface StatusVisual {
  label: string;
  sttBg: string;
  sttFg: string;
  pillBg: string;
  pillFg: string;
  pillBorder: string;
}

const STATUS_MAP: Record<string, StatusVisual> = {
  CHO_KHAM: {
    label: 'Chờ khám',
    sttBg: '#f59e0b',
    sttFg: '#ffffff',
    pillBg: '#fef3c7',
    pillFg: '#92400e',
    pillBorder: '#fcd34d',
  },
  CHO_THUC_HIEN: {
    label: 'Chờ thực hiện',
    sttBg: '#f59e0b',
    sttFg: '#ffffff',
    pillBg: '#fef3c7',
    pillFg: '#92400e',
    pillBorder: '#fcd34d',
  },
  DA_CHI_DINH: {
    label: 'Chờ lấy mẫu',
    sttBg: '#f59e0b',
    sttFg: '#ffffff',
    pillBg: '#fef3c7',
    pillFg: '#92400e',
    pillBorder: '#fcd34d',
  },
  DA_LAY_MAU: {
    label: 'Đã lấy mẫu',
    sttBg: '#0ea5e9',
    sttFg: '#ffffff',
    pillBg: '#e0f2fe',
    pillFg: '#0369a1',
    pillBorder: '#7dd3fc',
  },
  DANG_KHAM: {
    label: 'Đang khám',
    sttBg: '#2563eb',
    sttFg: '#ffffff',
    pillBg: '#dbeafe',
    pillFg: '#1e40af',
    pillBorder: '#93c5fd',
  },
  DANG_THUC_HIEN: {
    label: 'Đang thực hiện',
    sttBg: '#2563eb',
    sttFg: '#ffffff',
    pillBg: '#dbeafe',
    pillFg: '#1e40af',
    pillBorder: '#93c5fd',
  },
  CHO_CLS: {
    label: 'Chờ CLS',
    sttBg: '#7c3aed',
    sttFg: '#ffffff',
    pillBg: '#ede9fe',
    pillFg: '#5b21b6',
    pillBorder: '#c4b5fd',
  },
  CHO_KET_QUA: {
    label: 'Chờ kết quả',
    sttBg: '#7c3aed',
    sttFg: '#ffffff',
    pillBg: '#ede9fe',
    pillFg: '#5b21b6',
    pillBorder: '#c4b5fd',
  },
  DA_CO_KET_QUA: {
    label: 'Đã có KQ',
    sttBg: '#16a34a',
    sttFg: '#ffffff',
    pillBg: '#dcfce7',
    pillFg: '#166534',
    pillBorder: '#86efac',
  },
  DA_DUYET_KET_QUA: {
    label: 'Đã duyệt KQ',
    sttBg: '#059669',
    sttFg: '#ffffff',
    pillBg: '#d1fae5',
    pillFg: '#065f46',
    pillBorder: '#6ee7b7',
  },
  HOAN_THANH: {
    label: 'Hoàn thành',
    sttBg: '#16a34a',
    sttFg: '#ffffff',
    pillBg: '#dcfce7',
    pillFg: '#166534',
    pillBorder: '#86efac',
  },
  DA_HUY: {
    label: 'Đã hủy',
    sttBg: '#dc2626',
    sttFg: '#ffffff',
    pillBg: '#fee2e2',
    pillFg: '#991b1b',
    pillBorder: '#fca5a5',
  },
};

const FALLBACK: StatusVisual = {
  label: 'Khác',
  sttBg: '#64748b',
  sttFg: '#ffffff',
  pillBg: '#f1f5f9',
  pillFg: '#334155',
  pillBorder: '#cbd5e1',
};

export function getQueueStatusMeta(status?: string): StatusVisual {
  const key = (status || '').trim().toUpperCase();
  if (STATUS_MAP[key]) return STATUS_MAP[key];
  return { ...FALLBACK, label: status || '—' };
}

export const QueueSttCell: React.FC<{ stt: number | string; status?: string }> = ({ stt, status }) => {
  const meta = getQueueStatusMeta(status);
  const raw = String(stt ?? '').trim();
  const display = raw.length <= 4 ? raw : raw.replace(/\D+/g, '').slice(-3) || raw.slice(0, 4);
  return (
    <td
      title={`${meta.label}${raw && raw !== display ? ` (${raw})` : ''}`}
      style={{
        width: 42,
        padding: '4px 5px',
        textAlign: 'center',
        verticalAlign: 'middle',
      }}
    >
      <div
        style={{
          width: 30,
          height: 30,
          borderRadius: 6,
          background: meta.sttBg,
          color: meta.sttFg,
          fontWeight: 800,
          fontSize: 12.5,
          letterSpacing: '-0.2px',
          whiteSpace: 'nowrap',
          display: 'inline-flex',
          alignItems: 'center',
          justifyContent: 'center',
          boxShadow: '0 1px 2px rgba(15, 23, 42, 0.16)',
        }}
      >
        {display}
      </div>
    </td>
  );
};

export const QueueStatusBadge: React.FC<{ status?: string }> = ({ status }) => {
  const meta = getQueueStatusMeta(status);
  return (
    <span
      style={{
        display: 'inline-block',
        fontSize: 11.5,
        fontWeight: 700,
        whiteSpace: 'nowrap',
        color: '#000000',
      }}
    >
      {meta.label}
    </span>
  );
};

export const QueueStatusLegend: React.FC<{ codes: string[] }> = ({ codes }) => (
  <div
    style={{
      display: 'flex',
      flexWrap: 'wrap',
      gap: 6,
      padding: '4px 6px',
      background: '#f8fafc',
      borderBottom: '1px solid #d1d5db',
      fontSize: 10.5,
      alignItems: 'center',
    }}
  >
    {codes.map((code) => {
      const m = getQueueStatusMeta(code);
      return (
        <span key={code} style={{ display: 'inline-flex', alignItems: 'center', gap: 4, color: '#334155' }}>
          <span style={{ width: 10, height: 10, borderRadius: 2, background: m.sttBg, display: 'inline-block' }} />
          {m.label}
        </span>
      );
    })}
  </div>
);

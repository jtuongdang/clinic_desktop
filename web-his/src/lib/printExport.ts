import type { PrintOrientation, PrintPaper } from '../components/SwingPrintDialog';

export interface ExplicitExcelTable {
  heading?: string;
  subtitle?: string;
  headers: string[];
  rows: (string | number)[][];
  moneyCols?: number[];
  sumCols?: number[];
}

const slugify = (text: string) =>
  text
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/đ/g, 'd')
    .replace(/Đ/g, 'D')
    .replace(/[^a-zA-Z0-9]+/g, '_')
    .replace(/^_+|_+$/g, '')
    .toLowerCase() || 'phieu_in';

const escHtml = (v: unknown) =>
  String(v ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');

/**
 * Chuyển các khối flex ngang (header trái/phải, khối chữ ký 2-3 cột) sang bảng không viền
 * để Microsoft Word giữ đúng bố cục ngang 1:1 như bản xem trên Web.
 */
function convertFlexForWord(container: HTMLElement) {
  // Duyệt từ trong ra ngoài để không bỏ sót flex lồng nhau
  const all = Array.from(container.querySelectorAll<HTMLElement>('*')).reverse();
  for (const el of all) {
    const disp = (el.style.display || '').trim();
    const dir = (el.style.flexDirection || '').trim();
    if ((disp === 'flex' || disp === 'inline-flex') && dir !== 'column') {
      const children = Array.from(el.children) as HTMLElement[];
      if (children.length >= 2) {
        const justify = el.style.justifyContent || '';
        const tbl = document.createElement('table');
        tbl.setAttribute('width', '100%');
        tbl.setAttribute('cellspacing', '0');
        tbl.setAttribute('cellpadding', '0');
        tbl.style.width = '100%';
        tbl.style.borderCollapse = 'collapse';
        tbl.style.border = 'none';
        if (el.style.marginTop) tbl.style.marginTop = el.style.marginTop;
        if (el.style.marginBottom) tbl.style.marginBottom = el.style.marginBottom;
        if (el.style.borderBottom) tbl.style.borderBottom = el.style.borderBottom;
        if (el.style.paddingBottom) tbl.style.paddingBottom = el.style.paddingBottom;

        const tr = document.createElement('tr');
        children.forEach((child, idx) => {
          const td = document.createElement('td');
          td.style.border = 'none';
          td.style.padding = '0 4pt';
          td.style.verticalAlign = 'top';
          const childAlign = child.style.textAlign;
          if (childAlign) {
            td.style.textAlign = childAlign;
            td.setAttribute('align', childAlign);
          } else if (justify === 'space-between') {
            const autoAlign = idx === 0 ? 'left' : idx === children.length - 1 ? 'right' : 'center';
            td.style.textAlign = autoAlign;
            td.setAttribute('align', autoAlign);
          }
          if (children.length === 3 && justify === 'space-between') {
            td.style.width = '33.33%';
          } else if (children.length === 2 && justify === 'space-between') {
            td.style.width = idx === 0 ? '58%' : '42%';
          }
          td.innerHTML = child.outerHTML;
          tr.appendChild(td);
        });
        tbl.appendChild(tr);
        el.replaceWith(tbl);
      }
    }

    // Chuyển grid nhiều cột (nếu có trong phiếu) sang bảng không viền
    if (disp === 'grid' && el.style.gridTemplateColumns && el.children.length >= 2) {
      const cols = el.style.gridTemplateColumns.split(/\s+/).filter(Boolean).length || 2;
      const children = Array.from(el.children) as HTMLElement[];
      const tbl = document.createElement('table');
      tbl.setAttribute('width', '100%');
      tbl.style.width = '100%';
      tbl.style.borderCollapse = 'collapse';
      tbl.style.border = 'none';
      if (el.style.marginBottom) tbl.style.marginBottom = el.style.marginBottom;
      for (let i = 0; i < children.length; i += cols) {
        const tr = document.createElement('tr');
        for (let c = 0; c < cols; c += 1) {
          const td = document.createElement('td');
          td.style.border = 'none';
          td.style.padding = '2pt 4pt';
          td.style.verticalAlign = 'top';
          td.style.width = `${(100 / cols).toFixed(2)}%`;
          if (children[i + c]) td.innerHTML = children[i + c].outerHTML;
          tr.appendChild(td);
        }
        tbl.appendChild(tr);
      }
      el.replaceWith(tbl);
    }
  }

  // Gắn border trực tiếp cho mọi bảng dữ liệu (.sw-slip-table) để Word hiển thị chuẩn
  container.querySelectorAll<HTMLTableElement>('table.sw-slip-table').forEach((tbl) => {
    tbl.setAttribute('width', '100%');
    tbl.setAttribute('border', '1');
    tbl.setAttribute('cellspacing', '0');
    tbl.setAttribute('cellpadding', '4');
    tbl.style.width = '100%';
    tbl.style.borderCollapse = 'collapse';
    tbl.querySelectorAll<HTMLElement>('th, td').forEach((cell) => {
      cell.style.border = '1pt solid #000000';
      cell.style.padding = '3.5pt 5pt';
      if (cell.tagName === 'TH' && !cell.style.textAlign) {
        cell.style.textAlign = 'center';
        cell.style.fontWeight = 'bold';
      }
    });
  });

  // Đổi ảnh tương đối sang URL tuyệt đối nếu có
  container.querySelectorAll<HTMLImageElement>('img').forEach((img) => {
    if (img.src) img.setAttribute('src', img.src);
  });
}

/** Xuất toàn bộ các trang của phiếu in ra file Word (.doc) giữ nguyên bố cục 1:1. */
export function exportPrintToWord(opts: {
  sheets: HTMLElement[];
  title: string;
  paper: PrintPaper;
  orientation: PrintOrientation;
}) {
  const { sheets, title, paper, orientation } = opts;
  if (!sheets.length) return;

  const baseMm = paper === 'A5' ? { w: 148, h: 210 } : { w: 210, h: 297 };
  const pageW = orientation === 'portrait' ? baseMm.w : baseMm.h;
  const pageH = orientation === 'portrait' ? baseMm.h : baseMm.w;

  const pageHtmlList = sheets.map((sheet) => {
    const clone = sheet.cloneNode(true) as HTMLElement;
    convertFlexForWord(clone);
    return clone.innerHTML;
  });

  const joinedBody = pageHtmlList.join(
    '<br clear="all" style="mso-special-character:line-break;page-break-before:always" />',
  );

  const docHtml = `<html xmlns:o="urn:schemas-microsoft-com:office:office"
      xmlns:w="urn:schemas-microsoft-com:office:word"
      xmlns="http://www.w3.org/TR/REC-html40">
<head>
  <meta charset="utf-8" />
  <title>${escHtml(title)}</title>
  <!--[if gte mso 9]>
  <xml>
    <w:WordDocument>
      <w:View>Print</w:View>
      <w:Zoom>100</w:Zoom>
      <w:DoNotOptimizeForBrowser/>
    </w:WordDocument>
  </xml>
  <![endif]-->
  <style>
    @page WordSection1 {
      size: ${pageW}mm ${pageH}mm;
      mso-page-orientation: ${orientation};
      margin: 14mm 14mm 14mm 14mm;
    }
    div.WordSection1 {
      page: WordSection1;
      font-family: 'Times New Roman', Times, serif;
      font-size: 13pt;
      line-height: 1.42;
      color: #000000;
    }
    h1, h2, h3 {
      font-family: 'Times New Roman', Times, serif;
      color: #000000;
    }
    table {
      font-family: 'Times New Roman', Times, serif;
      font-size: 11.5pt;
      color: #000000;
    }
  </style>
</head>
<body>
  <div class="WordSection1">
    ${joinedBody}
  </div>
</body>
</html>`;

  const blob = new Blob(['\uFEFF' + docHtml], { type: 'application/msword;charset=utf-8' });
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = `${slugify(title)}.doc`;
  a.click();
}

/** Kiểm tra xem phiếu in có chứa bảng dữ liệu để xuất Excel không. */
export function hasTabularDataInSheets(sheets: HTMLElement[]): boolean {
  return sheets.some((s) => s.querySelector('table.sw-slip-table') !== null);
}

/** Xuất dữ liệu bảng của phiếu in ra file Excel (.xls) chuẩn UTF-8. */
export function exportPrintToExcel(opts: {
  sheets: HTMLElement[];
  title: string;
  explicitTable?: ExplicitExcelTable;
}) {
  const { sheets, title, explicitTable } = opts;

  let bodyHtml = '';

  if (explicitTable) {
    const moneySet = new Set(explicitTable.moneyCols || []);
    const sumSet = new Set(explicitTable.sumCols || []);
    const firstSum = sumSet.size > 0 ? Math.min(...Array.from(sumSet)) : explicitTable.headers.length;
    const totals: Record<number, number> = {};
    sumSet.forEach((c) => {
      totals[c] = explicitTable.rows.reduce((s, r) => s + Number(r[c] || 0), 0);
    });

    const totalRowHtml =
      sumSet.size > 0 && explicitTable.rows.length > 0
        ? `<tr style="font-weight:bold;background:#f3f4f6;">
            <td colspan="${firstSum}" style="text-align:right;border:1px solid #000;padding:4px 6px;">TỔNG CỘNG</td>
            ${explicitTable.headers
              .slice(firstSum)
              .map((_, k) => {
                const ci = firstSum + k;
                return sumSet.has(ci)
                  ? `<td style="text-align:right;border:1px solid #000;padding:4px 6px;mso-number-format:'\\#\\,\\#\\#0';">${Math.round(totals[ci])}</td>`
                  : '<td style="border:1px solid #000;padding:4px 6px;"></td>';
              })
              .join('')}
          </tr>`
        : '';

    bodyHtml = `
      <div style="font-weight:bold;font-size:13pt;">PHÒNG KHÁM CẦN THƠ — JTUONGTECH</div>
      <h2 style="font-size:15pt;margin:6px 0;">${escHtml(explicitTable.heading || title)}</h2>
      ${explicitTable.subtitle ? `<p style="margin:4px 0 10px;">${escHtml(explicitTable.subtitle)}</p>` : ''}
      <table border="1" cellspacing="0" cellpadding="4" style="border-collapse:collapse;">
        <thead>
          <tr style="background:#e5e7eb;font-weight:bold;">
            ${explicitTable.headers.map((h) => `<th style="border:1px solid #000;padding:5px 7px;">${escHtml(h)}</th>`).join('')}
          </tr>
        </thead>
        <tbody>
          ${explicitTable.rows
            .map(
              (row) =>
                `<tr>${row
                  .map((cell, ci) =>
                    moneySet.has(ci)
                      ? `<td style="text-align:right;border:1px solid #000;padding:4px 6px;mso-number-format:'\\#\\,\\#\\#0';">${Math.round(Number(cell || 0))}</td>`
                      : `<td style="border:1px solid #000;padding:4px 6px;${ci === 0 ? 'text-align:center;' : ''}">${escHtml(cell)}</td>`,
                  )
                  .join('')}</tr>`,
            )
            .join('')}
          ${totalRowHtml}
        </tbody>
      </table>`;
  } else {
    // Trích xuất tự động tiêu đề + gộp các bảng .sw-slip-table qua nhiều trang
    const firstSheet = sheets[0];
    const headingText = firstSheet?.querySelector('h1, h2, h3')?.textContent?.trim() || title;

    const mergedGroups: { sig: string; headHtml: string; rowHtmls: string[] }[] = [];
    sheets.forEach((sheet) => {
      sheet.querySelectorAll<HTMLTableElement>('table.sw-slip-table').forEach((tbl) => {
        const thead = tbl.querySelector('thead');
        const sig = (thead?.textContent || '').replace(/\s+/g, ' ').trim();
        const headHtml = thead ? thead.innerHTML : '';
        const trs = Array.from(tbl.querySelectorAll('tbody tr')).map((tr) => {
          const cloneTr = tr.cloneNode(true) as HTMLElement;
          cloneTr.querySelectorAll<HTMLElement>('td, th').forEach((c) => {
            c.style.border = '1px solid #000000';
            c.style.padding = '4px 6px';
          });
          return cloneTr.outerHTML;
        });
        const last = mergedGroups[mergedGroups.length - 1];
        if (last && sig && last.sig === sig) {
          last.rowHtmls.push(...trs);
        } else {
          mergedGroups.push({ sig, headHtml, rowHtmls: trs });
        }
      });
    });

    bodyHtml = `
      <div style="font-weight:bold;font-size:13pt;">PHÒNG KHÁM CẦN THƠ — JTUONGTECH</div>
      <h2 style="font-size:15pt;margin:6px 0 10px;">${escHtml(headingText)}</h2>
      ${mergedGroups
        .map(
          (g) => `
        <table border="1" cellspacing="0" cellpadding="4" style="border-collapse:collapse;margin-bottom:14px;">
          ${g.headHtml ? `<thead style="background:#e5e7eb;font-weight:bold;">${g.headHtml}</thead>` : ''}
          <tbody>${g.rowHtmls.join('')}</tbody>
        </table>`,
        )
        .join('')}`;
  }

  const xlsHtml = `<html xmlns:o="urn:schemas-microsoft-com:office:office"
      xmlns:x="urn:schemas-microsoft-com:office:excel"
      xmlns="http://www.w3.org/TR/REC-html40">
<head>
  <meta charset="utf-8" />
  <style>
    body, table { font-family: 'Times New Roman', Times, serif; font-size: 11.5pt; color: #000000; }
    th { background: #e5e7eb; font-weight: bold; border: 1px solid #000000; padding: 5px 7px; }
    td { border: 1px solid #000000; padding: 4px 6px; }
  </style>
</head>
<body>${bodyHtml}</body>
</html>`;

  const blob = new Blob(['\uFEFF' + xlsHtml], { type: 'application/vnd.ms-excel;charset=utf-8' });
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = `${slugify(title)}.xls`;
  a.click();
}

import type { PrintOrientation, PrintPaper } from '../components/SwingPrintDialog';
import { buildXlsx, type XlsxTable } from './xlsx';

let printFacility = '';
/** Tên cơ sở của phiên đăng nhập, dùng cho đầu trang báo cáo và tệp Excel. */
export const setPrintFacility = (name: string) => { printFacility = name; };
export const getPrintFacility = () => printFacility;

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
      const repeat = /^repeat\((\d+)/.exec(el.style.gridTemplateColumns);
      const cols = repeat ? Number(repeat[1]) : el.style.gridTemplateColumns.split(/\s+/).filter(Boolean).length || 2;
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

}

interface WordImage { name: string; type: string; base64: string }

const toBase64 = (bytes: Uint8Array) => {
  let s = '';
  for (let i = 0; i < bytes.length; i += 0x8000) s += String.fromCharCode(...bytes.subarray(i, i + 0x8000));
  return btoa(s).replace(/.{76}/g, '$&\r\n');
};

/**
 * Nhúng ảnh vào tệp Word. Không để lại đường dẫn: nó chứa mã đăng nhập của người xuất, và người nhận tệp cũng không mở được.
 */
async function embedImages(container: HTMLElement, images: WordImage[]) {
  for (const img of Array.from(container.querySelectorAll<HTMLImageElement>('img'))) {
    try {
      const resp = await fetch(img.src);
      const blob = await resp.blob();
      if (!resp.ok || !blob.type.startsWith('image/')) throw new Error('not an image');
      const bitmap = await createImageBitmap(blob);
      const scale = Math.min(1, 300 / bitmap.width, 320 / bitmap.height);
      const name = `anh${images.length + 1}.${blob.type.split('/')[1].replace(/[^a-z0-9]/g, '')}`;
      images.push({ name, type: blob.type, base64: toBase64(new Uint8Array(await blob.arrayBuffer())) });
      const clean = document.createElement('img');
      clean.setAttribute('src', name);
      clean.setAttribute('width', String(Math.round(bitmap.width * scale)));
      clean.setAttribute('height', String(Math.round(bitmap.height * scale)));
      bitmap.close();
      img.replaceWith(clean);
    } catch {
      img.replaceWith(document.createTextNode('[Không tải được ảnh]'));
    }
  }
}

/** Gói trang và ảnh vào một tệp duy nhất theo chuẩn MHTML mà Word đọc được. */
export function buildMhtml(html: string, images: WordImage[]): string {
  const mark = '----=_PhieuIn_Trang';
  const part = (type: string, name: string, body: string) =>
    `--${mark}\r\nContent-Type: ${type}\r\nContent-Transfer-Encoding: base64\r\nContent-Location: file:///C:/phieu/${name}\r\n\r\n${body}\r\n\r\n`;
  return `MIME-Version: 1.0\r\nContent-Type: multipart/related; type="text/html"; boundary="${mark}"\r\n\r\n`
    + part('text/html; charset="utf-8"', 'phieu.htm', toBase64(new TextEncoder().encode(html)))
    + images.map((i) => part(i.type, i.name, i.base64)).join('')
    + `--${mark}--\r\n`;
}

/** Xuất toàn bộ các trang của phiếu in ra file Word (.doc) giữ nguyên bố cục 1:1. */
export async function exportPrintToWord(opts: {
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

  const images: WordImage[] = [];
  const pageHtmlList: string[] = [];
  for (const sheet of sheets) {
    const clone = sheet.cloneNode(true) as HTMLElement;
    convertFlexForWord(clone);
    await embedImages(clone, images);
    pageHtmlList.push(clone.innerHTML);
  }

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

  const body = images.length ? buildMhtml(docHtml, images) : `\uFEFF${docHtml}`;
  saveBlob(new Blob([body], { type: 'application/msword;charset=utf-8' }), `${slugify(title)}.doc`);
}

/** Kiểm tra xem phiếu in có chứa bảng dữ liệu để xuất Excel không. */
export function hasTabularDataInSheets(sheets: HTMLElement[]): boolean {
  return sheets.some((s) => s.querySelector('table.sw-slip-table') !== null);
}

/** Số hiển thị kiểu Việt Nam ("1.234.000đ") trả về số; mã, ngày, số điện thoại giữ nguyên chữ. */
export function parseCell(text: string, header = ''): string | number {
  const s = text.replace(/\s+/g, ' ').trim();
  const bare = s.replace(/\s*(đ|₫|VNĐ)$/i, '');
  if (/^-?(0|[1-9]\d{0,8})$/.test(bare)) return Number(bare);
  // Cột số lượng có thể là số lẻ viết bằng dấu chấm, không được hiểu "1.125" thành 1125.
  if (!/^(sl|số lượng|tồn)/i.test(header.trim()) && /^-?[1-9]\d{0,2}(\.\d{3})+$/.test(bare)) return Number(bare.replace(/\./g, ''));
  return s;
}

/** Đọc một bảng trên phiếu, trải ô gộp để các cột không bị lệch trong Excel. */
function readTable(tbl: HTMLTableElement): XlsxTable {
  const grid = (trs: HTMLTableRowElement[]) => {
    const out: string[][] = trs.map(() => []);
    trs.forEach((tr, r) => {
      let c = 0;
      Array.from(tr.cells).forEach((cell) => {
        while (out[r][c] !== undefined) c += 1;
        for (let dr = 0; dr < cell.rowSpan && r + dr < trs.length; dr += 1) {
          for (let dc = 0; dc < cell.colSpan; dc += 1) out[r + dr][c + dc] = dr === 0 && dc === 0 ? (cell.textContent || '').trim() : '';
        }
        c += cell.colSpan;
      });
    });
    return out;
  };
  const headRows = Array.from(tbl.tHead?.rows || []);
  const head = grid(headRows);
  // Tiêu đề nhiều tầng: ghép tầng trên với tầng dưới của cùng cột.
  const headers = head.length ? Array.from({ length: Math.max(...head.map((h) => h.length)) }, (_, c) => head.map((h) => h[c]).filter(Boolean).join(' - ')) : [];
  const body = grid(Array.from(tbl.rows).filter((tr) => !headRows.includes(tr)));
  return { headers, rows: body.map((row) => Array.from(row, (v, c) => parseCell(v || '', headers[c]))) };
}

export function saveBlob(blob: Blob, filename: string) {
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = filename;
  a.click();
  setTimeout(() => URL.revokeObjectURL(a.href), 10000);
}

/** Xuất một bảng số liệu ra .xlsx; cột tiền là số, có dòng tổng nếu yêu cầu. */
export function exportTableToExcel(table: ExplicitExcelTable & { title: string }) {
  const numeric = new Set([...(table.moneyCols || []), ...(table.sumCols || [])]);
  const sums = new Set(table.sumCols || []);
  const firstSum = sums.size ? Math.min(...sums) : 0;
  const rows = table.rows.map((row) => row.map((v, c) => (numeric.has(c) ? Math.round(Number(v || 0)) : v)));
  const totals = sums.size && rows.length
    ? table.headers.map((_, c) => (sums.has(c) ? rows.reduce((s, r) => s + Number(r[c] || 0), 0) : c === Math.max(0, firstSum - 1) ? 'TỔNG CỘNG' : ''))
    : undefined;
  saveBlob(buildXlsx({ facility: getPrintFacility(), heading: table.heading || table.title, subtitle: table.subtitle, tables: [{ headers: table.headers, rows, totals }] }), `${slugify(table.title)}.xlsx`);
}

/** Xuất dữ liệu bảng của phiếu in ra Excel. */
export function exportPrintToExcel(opts: { sheets: HTMLElement[]; title: string; explicitTable?: ExplicitExcelTable }) {
  const { sheets, title, explicitTable } = opts;
  if (explicitTable) { exportTableToExcel({ ...explicitTable, title }); return; }
  const tables: XlsxTable[] = [];
  sheets.forEach((sheet) => sheet.querySelectorAll<HTMLTableElement>('table.sw-slip-table').forEach((tbl) => {
    const t = readTable(tbl);
    const last = tables[tables.length - 1];
    // Bảng bị ngắt sang trang sau có cùng tiêu đề thì nối lại thành một.
    if (last && t.headers.length && last.headers.join('|') === t.headers.join('|')) last.rows.push(...t.rows);
    else tables.push(t);
  }));
  saveBlob(buildXlsx({ facility: getPrintFacility(), heading: sheets[0]?.querySelector('h1, h2, h3')?.textContent?.trim() || title, tables }), `${slugify(title)}.xlsx`);
}

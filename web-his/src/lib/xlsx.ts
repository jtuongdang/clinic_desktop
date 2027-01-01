/** Ghi tệp .xlsx tối giản, không cần thư viện. Ô chữ giữ nguyên số 0 đứng đầu; ô số cộng được trong Excel. */
export type XlsxCell = string | number | null | undefined;
export interface XlsxTable {
  headers: string[];
  rows: XlsxCell[][];
  /** Dòng tổng cuối bảng, in đậm. */
  totals?: XlsxCell[];
}

const TEXT = 3;
const INT = 4;
const DECIMAL = 5;
const BOLD_TEXT = 7;
const BOLD_INT = 8;

const xml = (s: unknown) =>
  String(s ?? '')
    // eslint-disable-next-line no-control-regex
    .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\uFFFE\uFFFF]/g, '')
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');

const colName = (c: number) => {
  let s = '';
  for (let i = c + 1; i > 0; i = Math.floor((i - 1) / 26)) s = String.fromCharCode(65 + ((i - 1) % 26)) + s;
  return s;
};

const textCell = (c: number, r: number, v: unknown, style: number) =>
  `<c r="${colName(c)}${r}" s="${style}" t="inlineStr"><is><t xml:space="preserve">${xml(v)}</t></is></c>`;

const cell = (c: number, r: number, v: XlsxCell, bold: boolean) => {
  if (typeof v === 'number' && Number.isFinite(v)) {
    const style = bold ? BOLD_INT : Number.isInteger(v) ? INT : DECIMAL;
    return `<c r="${colName(c)}${r}" s="${style}"><v>${v}</v></c>`;
  }
  return textCell(c, r, v, bold ? BOLD_TEXT : TEXT);
};

const STYLES = `<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><numFmts count="1"><numFmt numFmtId="164" formatCode="#,##0.###"/></numFmts>`
  + `<fonts count="3"><font><sz val="11"/><name val="Times New Roman"/></font><font><b/><sz val="11"/><name val="Times New Roman"/></font><font><b/><sz val="15"/><name val="Times New Roman"/></font></fonts>`
  + `<fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FFE5E7EB"/></patternFill></fill></fills>`
  + `<borders count="2"><border><left/><right/><top/><bottom/><diagonal/></border><border><left style="thin"/><right style="thin"/><top style="thin"/><bottom style="thin"/><diagonal/></border></borders>`
  + `<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="9">`
  + `<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>`
  + `<xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1"/>`
  + `<xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>`
  + `<xf numFmtId="49" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment vertical="top" wrapText="1"/></xf>`
  + `<xf numFmtId="3" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1"/>`
  + `<xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1"/>`
  + `<xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>`
  + `<xf numFmtId="49" fontId="1" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyBorder="1"/>`
  + `<xf numFmtId="3" fontId="1" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyBorder="1"/></cellXfs></styleSheet>`;

const sheetXml = (facility: string, heading: string, subtitle: string, tables: XlsxTable[]) => {
  const rows: string[] = [];
  const widths: number[] = [];
  let r = 0;
  const line = (v: string, style: number) => { if (v) { r += 1; rows.push(`<row r="${r}">${textCell(0, r, v, style)}</row>`); } };
  line(facility, 6);
  line(heading, 1);
  line(subtitle, 0);
  tables.forEach((t) => {
    r += 1;
    const put = (cells: XlsxCell[], render: (c: number, v: XlsxCell) => string) => {
      r += 1;
      cells.forEach((v, c) => { widths[c] = Math.min(45, Math.max(widths[c] || 8, String(v ?? '').length + 3)); });
      rows.push(`<row r="${r}">${cells.map((v, c) => render(c, v)).join('')}</row>`);
    };
    if (t.headers.length) put(t.headers, (c, v) => textCell(c, r, v, 2));
    t.rows.forEach((row) => put(row, (c, v) => cell(c, r, v, false)));
    if (t.totals) put(t.totals, (c, v) => cell(c, r, v, true));
  });
  const cols = widths.map((w, i) => `<col min="${i + 1}" max="${i + 1}" width="${w || 8}" customWidth="1"/>`).join('');
  return `<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetPr><pageSetUpPr fitToPage="1"/></sheetPr>${cols ? `<cols>${cols}</cols>` : ''}`
    + `<sheetData>${rows.join('')}</sheetData><pageMargins left="0.4" right="0.4" top="0.5" bottom="0.5" header="0.3" footer="0.3"/>`
    + `<pageSetup paperSize="9" orientation="${widths.length > 7 ? 'landscape' : 'portrait'}" fitToWidth="1" fitToHeight="0"/></worksheet>`;
};

const CRC = Array.from({ length: 256 }, (_, n) => {
  let c = n;
  for (let k = 0; k < 8; k += 1) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
  return c >>> 0;
});
const crc32 = (b: Uint8Array) => {
  let c = 0xffffffff;
  for (const x of b) c = CRC[(c ^ x) & 255] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
};

/** Đóng gói zip không nén: đủ cho Excel, khỏi kéo thêm thư viện. */
const zip = (files: [string, string][]) => {
  const enc = new TextEncoder();
  const parts: Uint8Array[] = [];
  const central: Uint8Array[] = [];
  let offset = 0;
  files.forEach(([name, content]) => {
    const n = enc.encode(name);
    const data = enc.encode(`<?xml version="1.0" encoding="UTF-8" standalone="yes"?>${content}`);
    const crc = crc32(data);
    const head = (size: number, sig: number, at: number) => {
      const b = new Uint8Array(size + n.length);
      const v = new DataView(b.buffer);
      v.setUint32(0, sig, true);
      v.setUint16(at, 20, true);
      v.setUint16(at + 2, 0x0800, true);
      v.setUint16(at + 8, 0x21, true);
      v.setUint32(at + 10, crc, true);
      v.setUint32(at + 14, data.length, true);
      v.setUint32(at + 18, data.length, true);
      v.setUint16(at + 22, n.length, true);
      b.set(n, size);
      return { b, v };
    };
    const local = head(30, 0x04034b50, 4).b;
    const c = head(46, 0x02014b50, 6);
    c.v.setUint16(4, 20, true);
    c.v.setUint32(42, offset, true);
    parts.push(local, data);
    central.push(c.b);
    offset += local.length + data.length;
  });
  const size = central.reduce((s, c) => s + c.length, 0);
  const end = new DataView(new ArrayBuffer(22));
  end.setUint32(0, 0x06054b50, true);
  end.setUint16(8, files.length, true);
  end.setUint16(10, files.length, true);
  end.setUint32(12, size, true);
  end.setUint32(16, offset, true);
  return [...parts, ...central, new Uint8Array(end.buffer)];
};

export const buildXlsx = (opts: { facility: string; heading: string; subtitle?: string; tables: XlsxTable[] }): Blob =>
  new Blob(zip([
    ['[Content_Types].xml', `<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/></Types>`],
    ['_rels/.rels', `<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>`],
    ['xl/workbook.xml', `<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="BaoCao" sheetId="1" r:id="rId1"/></sheets></workbook>`],
    ['xl/_rels/workbook.xml.rels', `<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>`],
    ['xl/styles.xml', STYLES],
    ['xl/worksheets/sheet1.xml', sheetXml(opts.facility, opts.heading, opts.subtitle || '', opts.tables)],
  ]) as BlobPart[], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' });

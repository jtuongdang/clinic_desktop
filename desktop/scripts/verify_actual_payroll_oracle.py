#!/usr/bin/env python3
"""Independent minute-by-minute reconciliation on the prepared demo attendance, no DB writes."""
import argparse,json,os,subprocess,sys,calendar
from pathlib import Path
from datetime import datetime,date,time,timedelta
from decimal import Decimal,ROUND_HALF_UP
from zoneinfo import ZoneInfo
ROOT=Path(__file__).resolve().parents[1];REPORT=ROOT/'reports/payroll-actual-hours-20261219'
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('payroll_log',nargs='?')
parser.add_argument('--month',type=int,choices=range(1,13))
parser.add_argument('--year',type=int,default=2026)
parser.add_argument('--report-dir',type=Path,default=REPORT)
parser.add_argument('--input-snapshot',type=Path,help='Verify an exported transaction snapshot without reading the live database')
args=parser.parse_args();REPORT=args.report_dir;REPORT.mkdir(parents=True,exist_ok=True)
snapshot=json.loads(args.input_snapshot.read_text(),parse_float=Decimal) if args.input_snapshot else None
props=dict(line.split('=',1) for line in (ROOT/'db.properties').read_text().splitlines() if '=' in line and not line.lstrip().startswith('#'))
env=os.environ.copy();env['SQLCMDPASSWORD']=props['db.password']
def query(sql,key=None):
 if snapshot is not None:
  if key is None:raise ValueError('A named dataset is required for snapshot verification')
  return snapshot[key]
 p=subprocess.run(['docker','exec','-i','-e','SQLCMDPASSWORD','musing_volhard','/opt/mssql-tools18/bin/sqlcmd','-S','localhost','-U',props['db.username'],'-C','-b','-d','clinicDb_Demo','-y','0','-w','65535'],input='SET NOCOUNT ON; '+sql+' FOR JSON PATH,INCLUDE_NULL_VALUES;',text=True,capture_output=True,env=env,check=True)
 return json.loads(p.stdout.strip().replace('\n',''),parse_float=Decimal)
def dec(v):return Decimal(str(v or 0))
def money(v):return v.quantize(Decimal(1),rounding=ROUND_HALF_UP)
def dt(v):return datetime.fromisoformat(v) if v else None
def dd(v):return date.fromisoformat(v) if v else None
period_filter=f'k.thang={args.month}' if args.month is not None else 'k.thang BETWEEN 8 AND 12'
lines=query(f'''SELECT b.*,k.thang,k.nam,n.username,n.ngayVaoLam,n.ngayNghiViec,n.luongCoBan AS masterBase,n.heSoLuong AS masterFactor,n.phuCap AS masterAllowance FROM BangLuong b JOIN KyLuong k ON k.id=b.maKyLuong JOIN NhanVien n ON n.id=b.maNhanVien WHERE b.isDeleted=0 AND k.nam={args.year} AND {period_filter} ORDER BY k.thang,n.id''','lines')
if not lines:raise SystemExit('No payroll rows in the requested period')
policies=query('SELECT * FROM CauHinhThamSoLuong WHERE isDeleted=0 AND hoatDong=1','policies')
roles=query('SELECT maNhanVien,maVaiTro FROM NhanVienVaiTro WHERE isDeleted=0','roles');depts=query('SELECT maNhanVien,maKhoa FROM NhanVienKhoa WHERE isDeleted=0','depts')
attendance=query('''SELECT l.id,l.maNhanVien,l.ngayLamViec,s.tenCa,s.gioBatDau,s.gioKetThuc,c.trangThai,c.thoiGianCheckIn,c.thoiGianCheckOut FROM ChamCong c JOIN LichLamViec l ON l.id=c.maLichLamViec JOIN CaTruc s ON s.id=l.maCaTruc WHERE c.isDeleted=0 AND l.isDeleted=0 AND s.isDeleted=0''','attendance')
visits=query('SELECT maBacSi,trangThai,thoiGianKetThucKham FROM LuotKham WHERE isDeleted=0','visits')
cutoff=dt(snapshot['asOf']) if snapshot is not None else datetime.now(ZoneInfo('Asia/Ho_Chi_Minh')).replace(tzinfo=None)
expected=[]
for line in lines:
 employee=line['maNhanVien'];month=line['thang'];year=line['nam']
 start=datetime(year,month,1);end=(datetime(year+1,1,1) if month==12 else datetime(year,month+1,1))
 hire=dt(line['ngayVaoLam']);exit=dt(line['ngayNghiViec'])
 lower=max(start,hire) if hire else start;upper=min(end,cutoff,exit) if exit else min(end,cutoff)
 rr={r['maVaiTro'] for r in roles if r['maNhanVien']==employee};kk={r['maKhoa'] for r in depts if r['maNhanVien']==employee}
 options=[p for p in policies if (p['maVaiTro'] is None or p['maVaiTro'] in rr) and (p['maKhoa'] is None or p['maKhoa'] in kk)]
 options.sort(key=lambda p: (0 if p['maVaiTro'] is not None and p['maKhoa'] is not None else 1 if p['maVaiTro'] is not None else 2 if p['maKhoa'] is not None else 3,p['id']))
 p=options[0];std=dec(p['soGioCongChuan']);dayhours=std/dec(p['soNgayCongChuan']);worked=set();leave=set();nights=set();perfect=True
 for row in attendance:
  if row['maNhanVien']!=employee:continue
  begin=datetime.combine(dd(row['ngayLamViec']),time.fromisoformat(row['gioBatDau']));finish=datetime.combine(dd(row['ngayLamViec']),time.fromisoformat(row['gioKetThuc']))
  overnight=finish<=begin
  if overnight:finish+=timedelta(days=1)
  if begin>=upper or finish<=lower:continue
  status=row['trangThai'];checkin=dt(row['thoiGianCheckIn']);checkout=dt(row['thoiGianCheckOut'])
  isleave=status=='NGHI_PHEP'
  if isleave:
   if finish>cutoff:continue
   first=max(begin,lower);last=min(finish,upper)
  else:
   if status in ['VANG_MAT','NGHI_KHONG_PHEP','CHO_XAC_NHAN','CHUA_CHAM_CONG','THIEU_CHECK_OUT','HUY'] or not checkin or not checkout or checkout<=checkin or checkout>cutoff:
    perfect=False;continue
   first=max(begin,lower,checkin);last=min(finish,upper,checkout)
   if (checkin-begin).total_seconds()>300 or (finish-checkout).total_seconds()>300:perfect=False
   if overnight and first<last and start<finish<=end and (hire is None or begin>=hire) and (exit is None or finish<=exit) and finish<=cutoff:nights.add(row['id'])
  # The fixture is minute-aligned; enumerate each paid minute independently of the Java interval algorithm.
  assert first.second==0 and first.microsecond==0 and last.second==0 and last.microsecond==0
  breakstart=begin+timedelta(minutes=int(dayhours*60)/2)
  breakend=breakstart+max(finish-begin-timedelta(hours=float(dayhours)),timedelta())
  target=leave if isleave else worked
  moment=first
  while moment<last:
   if not ('hành chính' in row['tenCa'].lower() and breakstart<=moment<breakend):target.add(moment)
   moment+=timedelta(minutes=1)
 work=Decimal(len(worked))/60;paidleave=Decimal(len(leave-worked))/60
 regular=min(work,std)+min(paidleave,max(std-min(work,std),Decimal(0)));extra=max(work-std,Decimal(0));fraction=regular/std
 gross=dec(line['masterBase'])*dec(line['masterFactor']);earned=money(gross*fraction);ot=money(gross/std*extra*dec(p['heSoTangCa']))
 allowance=money(dec(line['masterAllowance'])*fraction)+ot+dec(p['phuCapCaTruc'])*len(nights)+(dec(p['thuongChuyenCan']) if perfect and regular>=std else 0)
 count=sum(1 for v in visits if v['maBacSi']==employee and v['trangThai'] in ['HOAN_THANH','DA_KHAM','KET_LUAN'] and v['thoiGianKetThucKham'] and lower<=dt(v['thoiGianKetThucKham'])<upper)
 fee=money(dec(p['donGiaLuotKham'])*count);deduction=money(earned*dec(p['tyLeBhxh']))
 if line['phuCapThuCong']:allowance=dec(line['tongPhuCap'])
 if line['thuLaoKhamThuCong']:fee=dec(line['tongThuLaoKham'])
 if line['khauTruThuCong']:deduction=dec(line['tongKhauTru'])
 expected.append({'username':line['username'],'month':month,'year':year,'paid_work_hours':str(work),'paid_leave_hours':str(paidleave),'credits':str(regular/dayhours),'earned':str(earned),'allowance':str(allowance),'fee':str(fee),'deduction':str(deduction),'net':str(earned+allowance+fee-deduction)})
actual={}
if args.payroll_log:
 for row in Path(args.payroll_log).read_text().splitlines():
  values=[v.strip() for v in row.split('|')]
  if values[0]=='PAYROLL_LINE':
   _,username,month,year,base,factor,earned,allowance,fee,deduction,net=values
   actual[(username,int(month))]=list(map(dec,[earned,allowance,fee,deduction,net]))
else:
 for row in lines:
  net=dec(row['thucLinh']);allowance=dec(row['tongPhuCap']);fee=dec(row['tongThuLaoKham']);deduction=dec(row['tongKhauTru'])
  actual[(row['username'],row['thang'])]=[net-allowance-fee+deduction,allowance,fee,deduction,net]
errors=[]
for row in expected:
 want=[dec(row[k]) for k in ['earned','allowance','fee','deduction','net']];got=actual.get((row['username'],row['month']))
 if want!=got:errors.append({'employee':row['username'],'month':row['month'],'expected':list(map(str,want)),'actual':None if got is None else list(map(str,got))})
result={'rows_checked':len(expected),'passed':not errors and len(actual)==len(expected),'mismatches':errors,'cutoff':str(cutoff),'rows':expected}
(REPORT/('oracle-preview.json' if args.payroll_log else 'oracle-applied.json')).write_text(json.dumps(result,ensure_ascii=False,indent=2))
print(json.dumps({k:v for k,v in result.items() if k!='rows'},ensure_ascii=False,indent=2))
if not result['passed']:raise SystemExit('Actual-hours salary reconciliation failed')

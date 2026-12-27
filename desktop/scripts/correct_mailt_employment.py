#!/usr/bin/env python3
"""Complete the user-confirmed mailt demo correction, including targeted payroll."""
import argparse
import calendar
from collections import Counter
from datetime import date,datetime,timedelta
import hashlib
import json
from pathlib import Path
import subprocess
from complete_demo_month_roster import ROOT,CONTAINER,PROPS,execute,snapshots
from audit_database_business import query


def save(path,value):path.write_text(json.dumps(value,ensure_ascii=False,indent=2))


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--report',type=Path,required=True);parser.add_argument('--backup',action='store_true');parser.add_argument('--apply',action='store_true')
    args=parser.parse_args();report=args.report.resolve();report.mkdir(parents=True,exist_ok=True)
    if 'databaseName=clinicDb_Demo;' not in PROPS['db.url']:raise RuntimeError('Demo database configuration required')
    clock=query("SELECT DB_NAME() db,CAST(DATEADD(hour,7,SYSUTCDATETIME()) AS datetime2) asOfVietnam")[0]
    if clock['db']!='clinicDb_Demo':raise RuntimeError('Unexpected database')
    now=datetime.fromisoformat(clock['asOfVietnam'][:26]);today=now.date()
    employee=query("SELECT id,ngayNghiViec,version FROM NhanVien WHERE username='mailt' AND isDeleted=0")[0]
    if employee['id']!=3 or employee['ngayNghiViec']!='2026-10-31':raise RuntimeError('Retirement source facts changed; inspect before applying')
    schedules=query('SELECT * FROM LichLamViec WHERE maNhanVien=3 AND isDeleted=0 ORDER BY ngayLamViec,id')
    old_exit=date.fromisoformat(employee['ngayNghiViec']);last=max(date.fromisoformat(r['ngayLamViec']) for r in schedules if r['ngayLamViec']<str(old_exit))
    first=last-timedelta(days=27)
    existing={date.fromisoformat(r['ngayLamViec']):r for r in schedules}
    weekly=[]
    for weekday in range(7):
        days=[first+timedelta(days=i) for i in range(28) if (first+timedelta(days=i)).weekday()==weekday]
        frequencies=Counter(existing[d]['maCaTruc'] if d in existing and existing[d]['trangThai']=='LAM_VIEC' else 0 for d in days)
        if len(frequencies)!=1:raise RuntimeError('No unambiguous existing weekly rotation')
        weekly.append(next(iter(frequencies)))
    assignment=existing[last];end=today.replace(day=calendar.monthrange(today.year,today.month)[1])
    plan=[];current=old_exit
    while current<=end:
        shift=weekly[current.weekday()]
        if shift and current not in existing:
            plan.append({'date':str(current),'shift':int(shift),'facility':int(assignment['maCoSo']),'department':int(assignment['maKhoa']),'room':assignment['maPhongKham']})
        current+=timedelta(days=1)
    save(report/'plan.json',{'database':clock['db'],'asOfVietnam':clock['asOfVietnam'],'previousExit':str(old_exit),'employeeId':3,'sourceWindow':[str(first),str(last)],'mondayThroughSunday':weekly,'through':str(end),'syntheticAttendance':True,'additions':plan})
    if args.backup:
        if (report/'backup.json').exists():raise RuntimeError('Verified backup already exists')
        save(report/'demo-before.json',snapshots('clinicDb_Demo'));save(report/'source-before.json',snapshots('clinicDb'))
        backup=f'/var/opt/mssql/data/clinicDb_Demo_before_mailt_correction_{now:%Y%m%d_%H%M%S}.bak'
        result=execute(f"BACKUP DATABASE clinicDb_Demo TO DISK=N'{backup}' WITH COPY_ONLY,CHECKSUM,INIT; RESTORE VERIFYONLY FROM DISK=N'{backup}' WITH CHECKSUM;",timeout=120)
        (report/'backup-verification.txt').write_text(result)
        local=ROOT/'backups'/Path(backup).name
        subprocess.run(['docker','cp',CONTAINER+':'+backup,str(local)],check=True,capture_output=True);local.chmod(0o600)
        save(report/'backup.json',{'database':'clinicDb_Demo','local':str(local),'container':backup,'bytes':local.stat().st_size,'sha256':hashlib.sha256(local.read_bytes()).hexdigest(),'verified':True})
        print('Verified backup:',local,flush=True)
    if not (report/'backup.json').exists():raise RuntimeError('Verified backup required')
    values=',\n'.join(f"('{r['date']}',{r['shift']},{r['facility']},{r['department']},{r['room'] if r['room'] is not None else 'NULL'})" for r in plan)
    sql=(ROOT/'scripts/sql-phu/correct_mailt_employment.sql').read_text().replace('__EXPECTED_VERSION__',str(employee['version'])).replace('__TODAY__',str(today)).replace('__PLAN__','INSERT #Plan VALUES '+values+';' if values else '')
    (report/'prepare.sql').write_text(sql)
    rules=json.loads((report/'before/rules.json').read_text())
    validation="DECLARE @Now datetime2=(SELECT asOfVietnam FROM #Context),@Today date=CAST((SELECT asOfVietnam FROM #Context) AS date);\n"+(ROOT/'scripts/sql-phu/verify_demo_current.sql').read_text().split('IF EXISTS(SELECT 1 FROM #Checks WHERE failures<>0)')[0]
    names=list(rules)
    for start in range(0,len(names),12):
        validation+='INSERT #Checks '+ ' UNION ALL '.join(f"SELECT '{name}',(SELECT COUNT_BIG(*) FROM ({rules[name]}) q)" for name in names[start:start+12])+';\n'
    validation+='''
INSERT #Checks
SELECT 'correction.mailt_exit_cleared',COUNT_BIG(*) FROM NhanVien WHERE id=3 AND (ngayNghiViec IS NOT NULL OR lyDoNghiViec IS NOT NULL)
UNION ALL SELECT 'correction.other_employees_preserved',COUNT_BIG(*) FROM(SELECT * FROM #OldOtherEmployees EXCEPT SELECT * FROM NhanVien) q
UNION ALL SELECT 'correction.old_schedules_preserved',COUNT_BIG(*) FROM(SELECT * FROM #OldSchedules EXCEPT SELECT * FROM LichLamViec) q
UNION ALL SELECT 'correction.old_attendance_preserved',COUNT_BIG(*) FROM(SELECT * FROM #OldAttendance EXCEPT SELECT * FROM ChamCong) q
UNION ALL SELECT 'correction.other_payroll_rows_preserved',COUNT_BIG(*) FROM(SELECT * FROM #OldProtectedPayroll EXCEPT SELECT * FROM BangLuong) q
UNION ALL SELECT 'correction.payroll_periods_preserved',COUNT_BIG(*) FROM(SELECT * FROM #OldPeriods EXCEPT SELECT * FROM KyLuong) q
UNION ALL SELECT 'correction.no_extra_payroll_period',COUNT_BIG(*) FROM(SELECT * FROM KyLuong EXCEPT SELECT * FROM #OldPeriods) q
UNION ALL SELECT 'correction.manual_amounts_preserved',COUNT_BIG(*) FROM(SELECT * FROM #OldManualAmounts EXCEPT SELECT id,phuCapThuCong,thuLaoKhamThuCong,khauTruThuCong,CASE WHEN phuCapThuCong=1 THEN tongPhuCap END,CASE WHEN thuLaoKhamThuCong=1 THEN tongThuLaoKham END,CASE WHEN khauTruThuCong=1 THEN tongKhauTru END FROM BangLuong WHERE maNhanVien=3 AND isDeleted=0) q
UNION ALL SELECT 'correction.all_planned_schedules_present',COUNT_BIG(*) FROM #Plan p WHERE NOT EXISTS(SELECT 1 FROM LichLamViec l WHERE l.maNhanVien=3 AND l.isDeleted=0 AND l.ngayLamViec=p.workDate AND l.maCaTruc=p.shiftId AND l.maCoSo=p.facility AND l.maKhoa=p.department AND (l.maPhongKham=p.room OR l.maPhongKham IS NULL AND p.room IS NULL))
UNION ALL SELECT 'correction.no_duplicate_employee_day',COUNT_BIG(*) FROM(SELECT ngayLamViec FROM LichLamViec WHERE maNhanVien=3 AND isDeleted=0 GROUP BY ngayLamViec HAVING COUNT(*)>1) q
UNION ALL SELECT 'correction.night_shift_rest',COUNT_BIG(*) FROM LichLamViec l JOIN CaTruc c ON c.id=l.maCaTruc JOIN LichLamViec nextDay ON nextDay.maNhanVien=l.maNhanVien AND nextDay.ngayLamViec=DATEADD(day,1,l.ngayLamViec) AND nextDay.isDeleted=0 WHERE l.maNhanVien=3 AND l.isDeleted=0 AND c.gioKetThuc<=c.gioBatDau;
INSERT #Checks
SELECT 'correction.elapsed_attendance_missing',COUNT_BIG(*) FROM LichLamViec l JOIN #Plan p ON p.workDate=l.ngayLamViec JOIN CaTruc c ON c.id=l.maCaTruc
 WHERE l.maNhanVien=3 AND l.isDeleted=0 AND DATEADD(second,DATEDIFF(second,CAST('00:00' AS time),c.gioBatDau),CAST(l.ngayLamViec AS datetime2))<=@Now
 AND NOT EXISTS(SELECT 1 FROM ChamCong a WHERE a.maLichLamViec=l.id AND a.isDeleted=0);
IF EXISTS(SELECT 1 FROM #Checks WHERE failures<>0)
BEGIN
 SELECT checkName,failures FROM #Checks WHERE failures<>0;
 THROW 51000,'Full correction validation failed; roll back',1;
END;
'''
    (report/'validate.sql').write_text(validation)
    if args.apply:
        if (report/'applied.json').exists():raise RuntimeError('Correction already applied')
        preview=json.loads((report/'preview.json').read_text())
        oracle=json.loads((report/'oracle-preview/oracle-applied.json').read_text())
        if any(r['failures'] for r in preview['validation']) or not oracle['passed']:raise RuntimeError('A fully reconciled rollback preview is required')
        if snapshots('clinicDb_Demo')!=json.loads((report/'demo-before.json').read_text()):raise RuntimeError('Database changed since the verified backup')
    dependency_paths=[ROOT/'clinic-domain/target/classes',ROOT/'clinic-application/target/classes',ROOT/'clinic-infrastructure/target/classes',
        Path('/Users/jtuong/.m2/repository/com/microsoft/sqlserver/mssql-jdbc/12.6.1.jre11/mssql-jdbc-12.6.1.jre11.jar'),
        Path('/Users/jtuong/.m2/repository/com/zaxxer/HikariCP/5.1.0/HikariCP-5.1.0.jar'),
        Path('/Users/jtuong/.m2/repository/org/slf4j/slf4j-api/2.0.13/slf4j-api-2.0.13.jar'),
        Path('/Users/jtuong/.m2/repository/org/slf4j/slf4j-simple/2.0.13/slf4j-simple-2.0.13.jar')]
    if not all(path.exists() for path in dependency_paths):raise RuntimeError('Existing application dependencies are missing')
    classpath=':'.join(map(str,dependency_paths));classes=report/'classes';classes.mkdir(exist_ok=True)
    subprocess.run(['/opt/homebrew/opt/openjdk/bin/javac','--release','17','-cp',classpath,'-d',str(classes),str(ROOT/'scripts/qa/CorrectDemoEmployment.java')],check=True,capture_output=True,text=True)
    mode='applied' if args.apply else 'preview'
    command=['/opt/homebrew/opt/openjdk/bin/java','-cp',str(classes)+':'+classpath,'vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong.CorrectDemoEmployment',str(ROOT/'db.properties'),str(report/'prepare.sql'),str(report/'validate.sql'),str(report)]
    if args.apply:command.append('--apply')
    with (report/f'{mode}.log').open('w') as log:
        result=subprocess.run(command,stdout=log,stderr=subprocess.STDOUT,timeout=120)
    if result.returncode:raise RuntimeError((report/f'{mode}.log').read_text()[-6000:])
    after=snapshots('clinicDb_Demo');source=snapshots('clinicDb')
    save(report/f'demo-{mode}.json',after);save(report/f'source-{mode}.json',source)
    before={r['tbl']:r for r in json.loads((report/'demo-before.json').read_text())};changed=[r['tbl'] for r in after if before[r['tbl']]!=r]
    allowed={'NhanVien','LichLamViec','ChamCong','BangLuong','NhatKyHeThong'} if args.apply else set()
    original_unchanged=source==json.loads((report/'source-before.json').read_text())
    preservation={'tablesChecked':len(after),'changedDemoTables':changed,'unexpectedChanges':sorted(set(changed)-allowed),'originalDatabaseUnchanged':original_unchanged}
    save(report/f'{mode}-preservation.json',preservation)
    if not original_unchanged or set(changed)-allowed:raise RuntimeError('Unexpected concurrent change; inspect preservation report')
    applied=json.loads((report/f'{mode}.json').read_text())
    print(json.dumps({'applied':args.apply,'changes':applied['changes'],'checksPassed':len(applied['validation']),'periods':applied['periods'],'preservation':preservation},ensure_ascii=False,indent=2))


if __name__=='__main__':main()

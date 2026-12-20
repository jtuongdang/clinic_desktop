#!/usr/bin/env python3
"""Extend the existing demo rotation to month end and add elapsed attendance only."""
import argparse
import calendar
from collections import Counter
from datetime import date, datetime, timedelta
import hashlib
import json
import os
from pathlib import Path
import subprocess

ROOT = Path(__file__).resolve().parents[1]
PROPS = dict(line.split('=', 1) for line in (ROOT / 'db.properties').read_text().splitlines()
             if '=' in line and not line.lstrip().startswith('#'))
ENV = os.environ.copy()
ENV['SQLCMDPASSWORD'] = PROPS['db.password']
CONTAINER = 'musing_volhard'


def execute(sql, database='clinicDb_Demo', timeout=60):
    result = subprocess.run(
        ['docker', 'exec', '-i', '-e', 'SQLCMDPASSWORD', CONTAINER,
         '/opt/mssql-tools18/bin/sqlcmd', '-S', 'localhost', '-U', PROPS['db.username'],
         '-C', '-b', '-d', database, '-y', '0', '-w', '65535'],
        input='SET NOCOUNT ON; ' + sql, text=True, capture_output=True, env=ENV, timeout=timeout)
    if result.returncode:
        raise RuntimeError(result.stdout + result.stderr)
    return result.stdout.strip()


def query(sql, database='clinicDb_Demo'):
    return json.loads(execute(sql + ' FOR JSON PATH,INCLUDE_NULL_VALUES;', database).replace('\n', ''))


def save(path, value):
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2))


def snapshots(database):
    metadata = query("""SELECT t.name, (SELECT STRING_AGG(QUOTENAME(c.name),',')
        WITHIN GROUP (ORDER BY ic.key_ordinal) FROM sys.indexes i
        JOIN sys.index_columns ic ON ic.object_id=i.object_id AND ic.index_id=i.index_id
        JOIN sys.columns c ON c.object_id=ic.object_id AND c.column_id=ic.column_id
        WHERE i.object_id=t.object_id AND i.is_primary_key=1) ordering
        FROM sys.tables t WHERE t.is_ms_shipped=0 ORDER BY t.name""", database)
    selects = []
    for table in metadata:
        name = table['name']
        if ']' in name or "'" in name or not table['ordering']:
            raise RuntimeError('Unsupported table metadata')
        selects.append(f"SELECT '{name}' tbl, (SELECT COUNT_BIG(*) FROM dbo.[{name}]) [rows], "
                       f"CONVERT(varchar(64),HASHBYTES('SHA2_256',CAST((SELECT * FROM dbo.[{name}] "
                       f"ORDER BY {table['ordering']} FOR JSON PATH,INCLUDE_NULL_VALUES) AS nvarchar(max))),2) digest")
    result = []
    for start in range(0, len(selects), 6):
        result.extend(query('SELECT * FROM (' + ' UNION ALL\n'.join(selects[start:start + 6])
                            + ') snapshots', database))
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--apply', action='store_true')
    args = parser.parse_args()
    if 'databaseName=clinicDb_Demo;' not in PROPS['db.url']:
        raise RuntimeError('Application configuration must point to clinicDb_Demo')
    clock = query("SELECT DB_NAME() db, CAST(SYSUTCDATETIME() AT TIME ZONE 'UTC' "
                  "AT TIME ZONE 'SE Asia Standard Time' AS datetime2) vietnamTime")[0]
    if clock['db'] != 'clinicDb_Demo':
        raise RuntimeError('Demo database required')
    now = datetime.fromisoformat(clock['vietnamTime'][:26])
    today = now.date()
    first = today.replace(day=1)
    last = today.replace(day=calendar.monthrange(today.year, today.month)[1])
    report = ROOT / 'reports' / f'hr-month-end-{today:%Y%m%d}'
    report.mkdir(parents=True, exist_ok=True)
    employees = query("""SELECT n.id,n.username,n.ngayVaoLam,n.ngayNghiViec,
        (SELECT STRING_AGG(v.tenVaiTro,',') WITHIN GROUP (ORDER BY v.tenVaiTro)
         FROM NhanVienVaiTro r JOIN VaiTro v ON v.id=r.maVaiTro
         WHERE r.maNhanVien=n.id AND r.isDeleted=0 AND v.isDeleted=0) roles
        FROM NhanVien n WHERE n.isDeleted=0 AND n.hoatDong=1 ORDER BY n.id""")
    shifts = {r['id']: r for r in query('SELECT id,tenCa,gioBatDau,gioKetThuc FROM CaTruc WHERE isDeleted=0 AND hoatDong=1')}
    schedules = query(f"""SELECT l.*,n.username FROM LichLamViec l JOIN NhanVien n ON n.id=l.maNhanVien
        WHERE l.isDeleted=0 AND l.ngayLamViec BETWEEN '{first - timedelta(days=28)}' AND '{last}'
        ORDER BY l.ngayLamViec,l.id""")
    existing = {(r['maNhanVien'], date.fromisoformat(r['ngayLamViec'])): r for r in schedules}
    eligible = [e for e in employees if (not e['ngayVaoLam'] or date.fromisoformat(e['ngayVaoLam']) <= last)
                and (not e['ngayNghiViec'] or date.fromisoformat(e['ngayNghiViec']) > first)]

    def pattern(employee, weekday):
        # The special demo day is excluded. Missing rows on earlier eligible days mean rest.
        evidence = []
        for offset in range(1, 36):
            reference = today - timedelta(days=offset)
            if reference.weekday() != weekday:
                continue
            if employee['ngayVaoLam'] and reference < date.fromisoformat(employee['ngayVaoLam']):
                continue
            row = existing.get((employee['id'], reference))
            evidence.append(row['maCaTruc'] if row and row['trangThai'] not in ('NGHI', 'HUY') else 0)
        if evidence:
            frequencies = Counter(evidence)
            return max(frequencies, key=lambda value: (frequencies[value], -evidence.index(value)))
        peers = [e for e in eligible if e['id'] != employee['id'] and e['roles'] == employee['roles']
                 and (not e['ngayVaoLam'] or date.fromisoformat(e['ngayVaoLam']) <= today - timedelta(days=35))]
        if not peers:
            raise RuntimeError(f"No existing rotation for employee {employee['id']}")
        return pattern(peers[0], weekday)

    plan, rotations = [], []
    for employee in eligible:
        templates = [r for r in schedules if r['maNhanVien'] == employee['id'] and r['ngayLamViec'] <= str(today)]
        if not templates:
            raise RuntimeError(f"No assigned schedule template for employee {employee['id']}")
        assignment = templates[-1]
        weekly = [pattern(employee, weekday) for weekday in range(7)]
        rotations.append({'username': employee['username'], 'mondayThroughSunday': weekly})
        current = today
        while current <= last:
            shift = weekly[current.weekday()]
            if shift and (employee['id'], current) not in existing:
                if employee['ngayVaoLam'] and current < date.fromisoformat(employee['ngayVaoLam']):
                    current += timedelta(days=1)
                    continue
                if employee['ngayNghiViec'] and current >= date.fromisoformat(employee['ngayNghiViec']):
                    current += timedelta(days=1)
                    continue
                plan.append({'employee': employee['id'], 'username': employee['username'], 'date': str(current),
                             'shift': shift, 'shiftName': shifts[shift]['tenCa'], 'facility': assignment['maCoSo'],
                             'department': assignment['maKhoa'], 'room': assignment['maPhongKham']})
            current += timedelta(days=1)
    save(report / 'plan.json', {'asOf': clock, 'through': str(last), 'rotations': rotations, 'additions': plan})
    values = ',\n'.join(f"({r['employee']},'{r['date']}',{r['shift']},{r['facility']},{r['department']},{r['room'] if r['room'] is not None else 'NULL'})" for r in plan)
    insert_plan = 'INSERT #Plan VALUES\n' + values + ';' if values else ''
    sql = f"""
SET XACT_ABORT ON;
SET QUOTED_IDENTIFIER ON; SET ANSI_NULLS ON; SET ANSI_WARNINGS ON;
SET ANSI_PADDING ON; SET CONCAT_NULL_YIELDS_NULL ON; SET ARITHABORT ON; SET NUMERIC_ROUNDABORT OFF;
IF DB_NAME()<>'clinicDb_Demo' THROW 51000,'Demo database required',1;
DECLARE @Now datetime2=CAST(SYSUTCDATETIME() AT TIME ZONE 'UTC' AT TIME ZONE 'SE Asia Standard Time' AS datetime2);
IF CAST(@Now AS date)<>'{today}' THROW 51000,'Calendar day changed; regenerate the plan',1;
BEGIN TRY
BEGIN TRAN;
DECLARE @Lock int;
EXEC @Lock=sys.sp_getapplock @Resource=N'Demo:complete-month-roster',@LockMode='Exclusive',@LockOwner='Transaction',@LockTimeout=5000;
IF @Lock<0 THROW 51000,'Could not lock roster completion',1;
IF EXISTS(SELECT 1 FROM KyLuong WHERE nam={today.year} AND thang={today.month} AND isDeleted=0 AND daChot=1)
    THROW 51000,'Current payroll period is closed',1;
SELECT * INTO #OldSchedules FROM dbo.LichLamViec WITH(UPDLOCK,HOLDLOCK);
SELECT * INTO #OldAttendance FROM dbo.ChamCong WITH(UPDLOCK,HOLDLOCK);
CREATE TABLE #Plan(employee int,workDate date,shiftId int,facility int,department int,room int,PRIMARY KEY(employee,workDate));
{insert_plan}
IF EXISTS(SELECT 1 FROM #Plan p JOIN NhanVien n ON n.id=p.employee
 WHERE n.isDeleted=1 OR n.hoatDong=0 OR p.workDate<n.ngayVaoLam OR p.workDate>=n.ngayNghiViec
 OR NOT EXISTS(SELECT 1 FROM NhanVienKhoa nk JOIN Khoa k ON k.id=nk.maKhoa
     WHERE nk.maNhanVien=p.employee AND nk.maKhoa=p.department AND nk.isDeleted=0 AND k.isDeleted=0 AND k.hoatDong=1 AND k.maCoSo=p.facility)
 OR NOT EXISTS(SELECT 1 FROM PhanQuyenCoSo pc WHERE pc.maNhanVien=p.employee AND pc.maCoSo=p.facility AND pc.isDeleted=0)
 OR (p.room IS NOT NULL AND NOT EXISTS(SELECT 1 FROM PhongKham r WHERE r.id=p.room AND r.maKhoa=p.department AND r.isDeleted=0 AND r.hoatDong=1)))
 THROW 51000,'Invalid roster assignment',1;
DECLARE @NewSchedules TABLE(id int);
INSERT dbo.LichLamViec(maNhanVien,maCaTruc,maCoSo,maKhoa,maPhongKham,ngayLamViec,trangThai,nguonLich,ghiChu,createdBy)
OUTPUT inserted.id INTO @NewSchedules
SELECT p.employee,p.shiftId,p.facility,p.department,p.room,p.workDate,'LAM_VIEC','PHAT_SINH_THU_CONG',
 N'Lịch demo bổ sung đến hết tháng theo vòng ca hiện có',1 FROM #Plan p
WHERE NOT EXISTS(SELECT 1 FROM dbo.LichLamViec l WHERE l.maNhanVien=p.employee AND l.ngayLamViec=p.workDate AND l.isDeleted=0);
DECLARE @NewAttendance TABLE(id int);
INSERT dbo.ChamCong(maLichLamViec,thoiGianCheckIn,thoiGianCheckOut,trangThai,soGioLam,soGioDiMuon,soGioVeSom,createdBy)
OUTPUT inserted.id INTO @NewAttendance
SELECT l.id,b.starts,CASE WHEN b.ends<=@Now THEN b.ends END,'DUNG_GIO',
 CASE WHEN b.ends<=@Now THEN ROUND(DATEDIFF(MINUTE,b.starts,b.ends)/60.0,2) ELSE 0 END,0,0,1
FROM dbo.LichLamViec l JOIN dbo.CaTruc s ON s.id=l.maCaTruc AND s.isDeleted=0 AND s.hoatDong=1
JOIN dbo.NhanVien n ON n.id=l.maNhanVien AND n.isDeleted=0 AND n.hoatDong=1
CROSS APPLY(VALUES(DATEADD(SECOND,DATEDIFF(SECOND,CAST('00:00' AS time),s.gioBatDau),CAST(l.ngayLamViec AS datetime2)),
 DATEADD(DAY,CASE WHEN s.gioKetThuc<=s.gioBatDau THEN 1 ELSE 0 END,
 DATEADD(SECOND,DATEDIFF(SECOND,CAST('00:00' AS time),s.gioKetThuc),CAST(l.ngayLamViec AS datetime2))))) b(starts,ends)
WHERE l.isDeleted=0 AND l.ngayLamViec BETWEEN '{first}' AND CAST(@Now AS date)
 AND l.trangThai NOT IN('NGHI','HUY') AND (n.ngayVaoLam IS NULL OR l.ngayLamViec>=n.ngayVaoLam)
 AND (n.ngayNghiViec IS NULL OR l.ngayLamViec<n.ngayNghiViec) AND b.starts<=@Now
 AND NOT EXISTS(SELECT 1 FROM dbo.ChamCong c WHERE c.maLichLamViec=l.id AND c.isDeleted=0);
IF EXISTS(SELECT * FROM #OldSchedules EXCEPT SELECT * FROM dbo.LichLamViec)
 OR EXISTS(SELECT * FROM #OldAttendance EXCEPT SELECT * FROM dbo.ChamCong)
 THROW 51000,'Existing rows changed unexpectedly',1;
IF EXISTS(SELECT 1 FROM LichLamViec WHERE isDeleted=0 GROUP BY maNhanVien,ngayLamViec HAVING COUNT(*)>1)
 THROW 51000,'Multiple shifts on the same day',1;
IF EXISTS(SELECT 1 FROM ChamCong WHERE isDeleted=0 GROUP BY maLichLamViec HAVING COUNT(*)>1)
 THROW 51000,'Duplicate attendance',1;
IF EXISTS(SELECT 1 FROM LichLamViec l JOIN CaTruc s ON s.id=l.maCaTruc
 JOIN LichLamViec nextDay ON nextDay.maNhanVien=l.maNhanVien AND nextDay.ngayLamViec=DATEADD(DAY,1,l.ngayLamViec)
 WHERE l.isDeleted=0 AND nextDay.isDeleted=0 AND s.gioKetThuc<s.gioBatDau AND l.ngayLamViec BETWEEN '{first}' AND '{last}')
 THROW 51000,'Missing rest day after a night shift',1;
IF EXISTS(SELECT 1 FROM ChamCong c JOIN @NewAttendance inserted ON inserted.id=c.id
 WHERE c.thoiGianCheckIn>@Now OR c.thoiGianCheckOut>@Now OR c.thoiGianCheckOut<c.thoiGianCheckIn
 OR (c.thoiGianCheckOut IS NULL AND c.soGioLam<>0))
 THROW 51000,'Invalid attendance timestamps',1;
IF EXISTS(SELECT 1 FROM #Plan p WHERE NOT EXISTS(SELECT 1 FROM LichLamViec l
 WHERE l.maNhanVien=p.employee AND l.ngayLamViec=p.workDate AND l.isDeleted=0))
 THROW 51000,'Incomplete monthly roster',1;
COMMIT;
SELECT DB_NAME() databaseName,@Now asOfVietnam,'{last}' throughDate,
 (SELECT COUNT(*) FROM @NewSchedules) schedulesAdded,(SELECT COUNT(*) FROM @NewAttendance) attendanceAdded,
 (SELECT COUNT(*) FROM ChamCong c JOIN @NewAttendance a ON a.id=c.id WHERE c.thoiGianCheckOut IS NULL) openAttendanceAdded
 FOR JSON PATH,WITHOUT_ARRAY_WRAPPER;
END TRY
BEGIN CATCH
 IF XACT_STATE()<>0 ROLLBACK;
 THROW;
END CATCH;
"""
    (report / 'apply.sql').write_text(sql)
    print(json.dumps({'asOfVietnam': str(now), 'through': str(last), 'eligibleEmployees': len(eligible),
                      'schedulesToAdd': len(plan), 'mode': 'apply' if args.apply else 'preview'}, ensure_ascii=False))
    if not args.apply:
        return
    save(report / 'demo-before.json', snapshots('clinicDb_Demo'))
    save(report / 'source-before.json', snapshots('clinicDb'))
    stamp = now.strftime('%Y%m%d_%H%M%S')
    backup = f'/var/opt/mssql/data/clinicDb_Demo_before_month_end_{stamp}.bak'
    execute(f"BACKUP DATABASE clinicDb_Demo TO DISK=N'{backup}' WITH COPY_ONLY,CHECKSUM,INIT; "
            f"RESTORE VERIFYONLY FROM DISK=N'{backup}' WITH CHECKSUM;", timeout=120)
    local = ROOT / 'backups' / Path(backup).name
    subprocess.run(['docker', 'cp', CONTAINER + ':' + backup, str(local)], check=True, capture_output=True)
    local.chmod(0o600)
    save(report / 'backup.json', {'database': 'clinicDb_Demo', 'container': backup, 'local': str(local),
                               'bytes': local.stat().st_size, 'verified': True,
                               'sha256': hashlib.sha256(local.read_bytes()).hexdigest()})
    applied = json.loads(execute(sql))
    save(report / 'applied.json', applied)
    after = snapshots('clinicDb_Demo')
    source_after = snapshots('clinicDb')
    save(report / 'demo-after.json', after)
    save(report / 'source-after.json', source_after)
    before = {r['tbl']: r for r in json.loads((report / 'demo-before.json').read_text())}
    changed = [r['tbl'] for r in after if before[r['tbl']] != r]
    preserved = {'changedDemoTables': changed, 'originalDatabaseUnchanged':
                 json.loads((report / 'source-before.json').read_text()) == source_after}
    save(report / 'preservation.json', preserved)
    if set(changed) - {'LichLamViec', 'ChamCong'} or not preserved['originalDatabaseUnchanged']:
        raise RuntimeError('Unexpected concurrent changes detected; inspect preservation report')
    print(json.dumps(applied, ensure_ascii=False))
    print(json.dumps(preserved, ensure_ascii=False))


if __name__ == '__main__':
    main()

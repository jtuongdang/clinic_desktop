#!/usr/bin/env python3
"""Back up, preview or apply an incremental, labelled demo completion."""
import argparse
import hashlib
import json
from datetime import datetime
from pathlib import Path
import subprocess
from complete_demo_month_roster import CONTAINER, ROOT, PROPS, execute, query, snapshots


def save(path, data):
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--apply', action='store_true')
    parser.add_argument('--backup', action='store_true')
    parser.add_argument('--report', type=Path, required=True)
    args = parser.parse_args()
    if 'databaseName=clinicDb_Demo;' not in PROPS['db.url']:
        raise RuntimeError('Application must point to the isolated demo database')
    clock = query("SELECT DB_NAME() db,CAST(SYSUTCDATETIME() AT TIME ZONE 'UTC' AT TIME ZONE 'SE Asia Standard Time' AS datetime2) vietnamTime")[0]
    if clock['db'] != 'clinicDb_Demo':
        raise RuntimeError('Unexpected database')
    now = datetime.fromisoformat(clock['vietnamTime'][:26])
    report = args.report.resolve()
    report.mkdir(parents=True, exist_ok=True)
    if args.backup:
        if (report / 'backup.json').exists():
            raise RuntimeError('Backup already recorded; use another report directory')
        save(report / 'demo-before.json', snapshots('clinicDb_Demo'))
        save(report / 'source-before.json', snapshots('clinicDb'))
        backup = f'/var/opt/mssql/data/clinicDb_Demo_before_completion_{now:%Y%m%d_%H%M%S}.bak'
        output = execute(f"BACKUP DATABASE clinicDb_Demo TO DISK=N'{backup}' WITH COPY_ONLY,CHECKSUM,INIT; RESTORE VERIFYONLY FROM DISK=N'{backup}' WITH CHECKSUM;", timeout=120)
        (report / 'backup-verification.txt').write_text(output)
        local = ROOT / 'backups' / Path(backup).name
        subprocess.run(['docker', 'cp', CONTAINER + ':' + backup, str(local)], check=True, capture_output=True)
        local.chmod(0o600)
        save(report / 'backup.json', {'database':clock['db'], 'asOf':clock['vietnamTime'], 'container':backup,
            'local':str(local), 'bytes':local.stat().st_size, 'sha256':hashlib.sha256(local.read_bytes()).hexdigest(), 'verified':True})
        print(json.dumps({'backup':str(local), 'verified':True, 'bytes':local.stat().st_size}))
    if not (report / 'backup.json').exists():
        raise RuntimeError('A verified backup is required before preview or apply')
    if args.apply:
        if (report / 'applied.json').exists():
            raise RuntimeError('This maintenance report has already been applied')
        preview=json.loads((report/'preview.json').read_text())
        if preview['throughDate']!=str(now.date()) or any(r['failures'] for r in preview['validation']):
            raise RuntimeError('A successful preview for the current date is required')
        if snapshots('clinicDb_Demo')!=json.loads((report/'demo-before.json').read_text()):
            raise RuntimeError('Database changed since the verified backup; regenerate the report')
    sql = (ROOT / 'scripts/sql-phu/complete_demo_current.sql').read_text()
    sql = sql.replace('__AS_OF_DATE__',str(now.date())).replace('__APPLY__','1' if args.apply else '0')
    sql = sql.replace('__VALIDATION__',(ROOT / 'scripts/sql-phu/verify_demo_current.sql').read_text())
    mode = 'applied' if args.apply else 'preview'
    (report / f'{mode}.sql').write_text(sql)
    try:
        output = execute(sql, timeout=120)
    except RuntimeError as error:
        (report / f'{mode}-error.txt').write_text(str(error))
        raise
    result = json.loads(output.replace('\n',''))
    save(report / f'{mode}.json', result)
    print(json.dumps(result, ensure_ascii=False, indent=2))
    if args.apply:
        after = snapshots('clinicDb_Demo')
        source_after = snapshots('clinicDb')
        save(report / 'demo-after.json',after)
        save(report / 'source-after.json',source_after)
        before = {r['tbl']:r for r in json.loads((report/'demo-before.json').read_text())}
        changed = [r['tbl'] for r in after if before[r['tbl']] != r]
        source_unchanged = json.loads((report/'source-before.json').read_text()) == source_after
        allowed = {'LuotKham','LichHen','SinhHieu','ChanDoan','ChiDinhDichVu','ChiTietKetQuaXetNghiem',
            'DonThuoc','ChiTietDonThuoc','HoaDon','ChiTietHoaDon','DangKyKhamGia','PhieuThu','CongNoBenhNhan',
            'PhieuXuatKho','ChiTietXuatKho','TonKho','InventoryTransaction','TuTrucTieuHao','TuTrucTieuHaoDong',
            'TuTrucTieuHaoLo','TuTrucNhuCauBu','TiepNhanDieuTri','PhanGiuongNoiTru','ChamCong',
            'NhatKyHeThong','NhatKyHoSoBenhAn'}
        preservation = {'changedDemoTables':changed,'unexpectedChanges':sorted(set(changed)-allowed),
            'originalDatabaseUnchanged':source_unchanged,'tablesChecked':len(after)}
        save(report / 'preservation.json',preservation)
        print(json.dumps(preservation,ensure_ascii=False))
        if not source_unchanged or set(changed)-allowed:
            raise RuntimeError('Unexpected concurrent changes; inspect preservation report')
    else:
        preview_after=snapshots('clinicDb_Demo')
        original=json.loads((report/'demo-before.json').read_text())
        save(report/'preview-rollback.json',{'allTableContentsUnchanged':original==preview_after,'tablesChecked':len(preview_after)})
        if original!=preview_after:
            raise RuntimeError('Concurrent changes detected during preview; review before applying')


if __name__=='__main__':
    main()

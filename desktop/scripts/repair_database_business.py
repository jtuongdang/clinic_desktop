#!/usr/bin/env python3
"""Back up and reconcile verified business data; leave unresolved source facts alone."""
import argparse
import hashlib
import json
import subprocess
from datetime import datetime
from pathlib import Path
from complete_demo_month_roster import ROOT,CONTAINER,PROPS,execute,snapshots


def save(path,value):path.write_text(json.dumps(value,ensure_ascii=False,indent=2))


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--report',type=Path,required=True);p.add_argument('--apply',action='store_true');p.add_argument('--backup',action='store_true')
    args=p.parse_args();report=args.report.resolve();report.mkdir(parents=True,exist_ok=True)
    if 'databaseName=clinicDb_Demo;' not in PROPS['db.url']:raise RuntimeError('Demo configuration required')
    if args.backup:
        if (report/'backup.json').exists():raise RuntimeError('Backup already exists')
        save(report/'demo-before.json',snapshots('clinicDb_Demo'));save(report/'source-before.json',snapshots('clinicDb'))
        stamp=datetime.now().strftime('%Y%m%d_%H%M%S')
        backup=f'/var/opt/mssql/data/clinicDb_Demo_before_business_repair_{stamp}.bak'
        output=execute(f"BACKUP DATABASE clinicDb_Demo TO DISK=N'{backup}' WITH COPY_ONLY,CHECKSUM,INIT; RESTORE VERIFYONLY FROM DISK=N'{backup}' WITH CHECKSUM;",timeout=120)
        (report/'backup-verification.txt').write_text(output)
        local=ROOT/'backups'/Path(backup).name
        subprocess.run(['docker','cp',CONTAINER+':'+backup,str(local)],check=True,capture_output=True);local.chmod(0o600)
        save(report/'backup.json',{'database':'clinicDb_Demo','local':str(local),'container':backup,'bytes':local.stat().st_size,'sha256':hashlib.sha256(local.read_bytes()).hexdigest(),'verified':True})
        print('Verified backup:',local,flush=True)
    if not (report/'backup.json').exists():raise RuntimeError('Verified backup required')
    rules=json.loads((report/'before-confirmed/rules.json').read_text())
    base=(ROOT/'scripts/sql-phu/verify_demo_current.sql').read_text().split('IF EXISTS(SELECT 1 FROM #Checks WHERE failures<>0)')[0]
    validation="DECLARE @Today date=CAST(@Now AS date);\n"+base
    names=list(rules)
    for start in range(0,len(names),12):
        validation+='INSERT #Checks '+ ' UNION ALL '.join(f"SELECT '{name}',(SELECT COUNT_BIG(*) FROM ({rules[name]}) q)" for name in names[start:start+12])+';\n'
    # The user resolved the retirement-date conflict; future repairs must pass every check.
    validation+="""
IF EXISTS(SELECT 1 FROM #Checks WHERE failures>0)
BEGIN
 SELECT checkName,failures FROM #Checks WHERE failures>0;
 THROW 51000,'Unexpected unresolved business check; transaction rolled back',1;
END;
"""
    sql=(ROOT/'scripts/sql-phu/repair_database_business.sql').read_text().replace('__APPLY__','1' if args.apply else '0').replace('__VALIDATION__',validation)
    if args.apply:
        if (report/'applied.json').exists():raise RuntimeError('Repair already applied')
        preview=json.loads((report/'preview.json').read_text())
        if preview['applied']:raise RuntimeError('A rollback preview is required')
        if snapshots('clinicDb_Demo')!=json.loads((report/'demo-before.json').read_text()):raise RuntimeError('Database changed since backup; review before applying')
    mode='applied' if args.apply else 'preview';(report/f'{mode}.sql').write_text(sql)
    try: result=json.loads(execute(sql,timeout=120).replace('\n',''))
    except RuntimeError as error:
        (report/f'{mode}-error.txt').write_text(str(error));raise
    save(report/f'{mode}.json',result);print(json.dumps(result,ensure_ascii=False,indent=2),flush=True)
    after=snapshots('clinicDb_Demo');source=snapshots('clinicDb')
    save(report/f'demo-{mode}.json',after);save(report/f'source-{mode}.json',source)
    before={r['tbl']:r for r in json.loads((report/'demo-before.json').read_text())}
    changed=[r['tbl'] for r in after if before[r['tbl']]!=r]
    allowed={'SinhHieu','ChiDinhDichVu','TuTrucTieuHao','ChamCong','LichLamViec','LuotKham','LichHen','NhatKyHoSoBenhAn','NhatKyHeThong'} if args.apply else set()
    original_unchanged=source==json.loads((report/'source-before.json').read_text())
    preservation={'tablesChecked':len(after),'changedDemoTables':changed,'unexpectedChanges':sorted(set(changed)-allowed),'originalDatabaseUnchanged':original_unchanged}
    save(report/f'{mode}-preservation.json',preservation)
    if not original_unchanged or set(changed)-allowed:raise RuntimeError('Unexpected concurrent change; inspect preservation report')


if __name__=='__main__':main()

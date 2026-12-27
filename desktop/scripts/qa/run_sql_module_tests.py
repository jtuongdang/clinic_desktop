#!/usr/bin/env python3
"""Run opt-in SQL acceptance suites against guarded disposable databases."""
import json,os,re,subprocess,sys,time
from pathlib import Path
ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'scripts'))
from complete_demo_month_roster import PROPS,execute
report=ROOT/'reports/modules-validation-20261226'
BUILD=Path(json.loads((report/'build-snapshot.json').read_text())['path'])
cls=json.loads((report/'qa-server.json').read_text())['database']
if not re.fullmatch(r'clinic_qa_cls_modules_[0-9_]+',cls):raise RuntimeError('QA guard')
seed=json.loads((report/'qa-clone.json').read_text())['seedBackup']
name='clinic_qa_payroll_modules_'+time.strftime('%Y%m%d_%H%M%S')
raw=execute("SELECT name,type_desc FROM sys.database_files FOR JSON PATH;",database='clinicDb_Demo').replace('\n','')
files=json.loads(raw)
moves=','.join("MOVE N'"+f['name'].replace("'","''")+"' TO N'/var/opt/mssql/data/"+name+('_log.ldf' if f['type_desc']=='LOG' else '.mdf')+"'" for f in files)
execute(f"RESTORE DATABASE [{name}] FROM DISK=N'{seed}' WITH {moves},CHECKSUM;",database='master',timeout=120)
(report/'payroll-qa-clone.json').write_text(json.dumps({'database':name,'seedBackup':seed}))
results=[]
for db,klass,flag in [(cls,'CanLamSangDenCapThuocSqlServerTest','cls'),(name,'TienLuongSqlServerQaTest','payroll'),('clinicDb_Demo','XuTriSqlServerTest','disposition')]:
 env=os.environ.copy();env.update({'DB_URL':re.sub(r'(?i)databaseName=[^;]+','databaseName='+db,PROPS['db.url']),'DB_USERNAME':PROPS['db.username'],'DB_PASSWORD':PROPS['db.password']})
 with (report/('sql-'+flag+'.txt')).open('w') as out:
  p=subprocess.run(['mvn','-o','-pl','clinic-desktop','-am','-Djava.awt.headless=true','-Dtest='+klass,'-Dsurefire.failIfNoSpecifiedTests=false','-Dclinic.qa.'+flag+'.sql=true','test'],cwd=BUILD,env=env,stdout=out,stderr=subprocess.STDOUT)
 results.append({'suite':klass,'database':db,'exitCode':p.returncode})
 print(json.dumps(results[-1]),flush=True)
 (report/'sql-suite-results.json').write_text(json.dumps(results,indent=2))
if any(r['exitCode'] for r in results):raise SystemExit(1)

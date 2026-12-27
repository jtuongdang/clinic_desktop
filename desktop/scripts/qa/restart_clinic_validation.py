#!/usr/bin/env python3
"""Restart only the known project processes and launch the current desktop build."""
import hashlib
import json
import os
from pathlib import Path
import re
import signal
import socket
import subprocess
import sys
import time
import urllib.request

ROOT=Path(__file__).resolve().parents[2]
WORKSPACE=ROOT.parent
sys.path.insert(0,str(ROOT/'scripts'))
from complete_demo_month_roster import PROPS
from audit_database_business import query


def listeners(port):
    p=subprocess.run(['lsof','-nP',f'-iTCP:{port}','-sTCP:LISTEN','-t'],capture_output=True,text=True)
    return sorted({int(line) for line in p.stdout.splitlines() if line.strip().isdigit()})


def main():
    report=ROOT/'reports/modules-validation-20261226';report.mkdir(parents=True,exist_ok=True)
    report.chmod(0o700)
    if 'databaseName=clinicDb_Demo;' not in PROPS['db.url']:raise RuntimeError('Demo database required')
    registered=re.findall(r'"migrations/([^\"]+\.sql)"',(ROOT/'clinic-infrastructure/src/main/java/vn/clinicmanagement/infrastructure/persistence/dicu/CoSoDuLieuDiCuChay.java').read_text())
    installed=query('SELECT script_name,success FROM __schema_migrations ORDER BY id')
    completed={Path(r['script_name']).name for r in installed if r['success']}
    migration_state={'registered':len(registered),'installedSuccessful':len(completed),'pending':sorted(set(registered)-completed)}
    (report/'migration-before-restart.json').write_text(json.dumps(migration_state,indent=2))
    old={}
    expected={8080:'clinic-api',8081:'clinic-springboot',5175:'web-his'}
    for port,project in expected.items():
        for pid in listeners(port):
            command=subprocess.run(['ps','-p',str(pid),'-o','args='],capture_output=True,text=True,check=True).stdout
            cwd=subprocess.run(['lsof','-a','-p',str(pid),'-d','cwd','-Fn'],capture_output=True,text=True).stdout
            if project not in command and str(WORKSPACE/project) not in cwd and str(ROOT/project) not in cwd:
                raise RuntimeError(f'Port {port} belongs to another application; refusing to stop it')
            old[str(pid)]={'port':port,'project':project}
    for pid in old:
        try:os.kill(int(pid),signal.SIGTERM)
        except ProcessLookupError:pass
    deadline=time.monotonic()+15
    while any(listeners(port) for port in expected):
        if time.monotonic()>deadline:raise RuntimeError('Known processes did not shut down cleanly')
        time.sleep(0.15)
    env=os.environ.copy()
    env.update({'DB_URL':PROPS['db.url'],'DB_USERNAME':PROPS['db.username'],'DB_PASSWORD':PROPS['db.password']})
    secret=(WORKSPACE/'.runtime/api-jwt-secret').read_text().strip()
    env['API_JWT_SECRET']=secret;env['CLINIC_HIS_JWT_SECRET']=secret
    commands={'api':['/bin/bash',str(WORKSPACE/'run-api.sh')],
              'web':['/bin/bash',str(WORKSPACE/'run-web-admin.sh')],
              'desktop':['/bin/bash',str(WORKSPACE/'run-desktop.sh')]}
    started={}
    for name,command in commands.items():
        log=report/f'{name}-runtime.log'
        with log.open('a') as output:
            process=subprocess.Popen(command,cwd=WORKSPACE,env=env,stdin=subprocess.DEVNULL,stdout=output,stderr=subprocess.STDOUT,start_new_session=True)
        log.chmod(0o600);started[name]={'launcherPid':process.pid,'log':str(log)}
    deadline=time.monotonic()+40
    healthy=False
    while time.monotonic()<deadline:
        try:
            with urllib.request.urlopen('http://127.0.0.1:8081/api/his/health',timeout=2) as response:
                his=json.load(response)
            with urllib.request.urlopen('http://127.0.0.1:5175',timeout=2) as response:web=response.status
            with socket.create_connection(('127.0.0.1',8080),timeout=2):pass
            if his.get('status')=='ok' and web==200:healthy=True;break
        except (OSError,ValueError):time.sleep(0.2)
    if not healthy:raise RuntimeError('A restarted service did not become healthy; inspect runtime logs')
    started['listeners']={str(port):listeners(port) for port in expected}
    started['database']='clinicDb_Demo';started['oldProcesses']=old;started['health']=his
    started['migrationStateBefore']=migration_state
    started['artifacts']={name:{'path':str(ROOT/name/'target'/f'{name}-1.0.0-SNAPSHOT.jar'),
       'sha256':hashlib.sha256((ROOT/name/'target'/f'{name}-1.0.0-SNAPSHOT.jar').read_bytes()).hexdigest()}
       for name in ('clinic-api','clinic-springboot','clinic-desktop')}
    (report/'restart.json').write_text(json.dumps(started,ensure_ascii=False,indent=2))
    print(json.dumps({'restarted':list(commands),'listeners':started['listeners'],'database':started['database'],'pendingMigrationsBefore':migration_state['pending'],'health':his},ensure_ascii=False))


if __name__=='__main__':main()

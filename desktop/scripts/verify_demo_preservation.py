#!/usr/bin/env python3
"""Compare the original database and preserved demo tables with pre-reset snapshots.
Reads credentials locally and never prints them. Does not write to either database.
"""
import hashlib
import json
import os
from pathlib import Path
import subprocess

ROOT = Path(__file__).resolve().parents[1]
REPORT = ROOT / 'reports/demo-20261220'
properties = dict(line.split('=', 1) for line in (ROOT / 'db.properties').read_text().splitlines()
                  if '=' in line and not line.lstrip().startswith('#'))
env = os.environ.copy()
env['SQLCMDPASSWORD'] = properties['db.password']
pks = json.loads((REPORT / 'primary-keys.json').read_text())
baseline = json.loads((REPORT / 'source-baseline.json').read_text())
manifest = json.loads((REPORT / 'table-manifest.json').read_text())


def digest(database, table):
    order = ','.join('[' + row['col'] + ']' for row in pks if row['tbl'] == table)
    query = f'SET NOCOUNT ON; SELECT * FROM dbo.[{table}] ORDER BY {order} FOR JSON PATH,INCLUDE_NULL_VALUES;'
    result = subprocess.run(['docker', 'exec', '-i', '-e', 'SQLCMDPASSWORD', 'musing_volhard',
                             '/opt/mssql-tools18/bin/sqlcmd', '-S', 'localhost', '-U', properties['db.username'],
                             '-C', '-b', '-d', database, '-y', '0', '-w', '65535'],
                            input=query, capture_output=True, text=True, env=env, timeout=120)
    result.check_returncode()
    return hashlib.sha256(result.stdout.strip().replace('\n', '').encode()).hexdigest()


source_changes = [table for table, expected in baseline.items() if digest('clinicDb', table) != expected]
demo_changes = [table for table in manifest['preserve'] if digest('clinicDb_Demo', table) != baseline[table]]
result = {'source_tables_checked': len(baseline), 'source_changes': source_changes,
          'system_tables_checked': len(manifest['preserve']), 'demo_system_changes': demo_changes,
          'passed': not source_changes and not demo_changes}
(REPORT / 'preservation-result.json').write_text(json.dumps(result, indent=2))
print(json.dumps(result, indent=2))
if not result['passed']:
    raise SystemExit('Preservation verification failed; keep the application on the original database.')

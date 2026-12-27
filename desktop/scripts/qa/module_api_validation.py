#!/usr/bin/env python3
"""Exercise the real HTTP API on a private clone of the repaired database; no screen access."""
import argparse
import json
import os
from pathlib import Path
import re
import secrets
import shutil
import socket
import subprocess
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT/'scripts'))
from complete_demo_month_roster import PROPS,execute


class QaClient:
    def __init__(self,report,reuse=False,restart=False):
        self.report=report;self.results=[];self.token=None
        self.port=18081;self.base=f'http://127.0.0.1:{self.port}'
        if reuse:
            state=json.loads((report/'qa-server.json').read_text());self.database=state['database']
            if not re.fullmatch(r'clinic_qa_cls_modules_[0-9_]+',self.database):raise RuntimeError('Invalid QA database')
        else:
            stamp=time.strftime('%Y%m%d_%H%M%S');self.database='clinic_qa_cls_modules_'+stamp
            backup=f'/var/opt/mssql/data/{self.database}_seed.bak'
            files=self.query('SELECT name,type_desc FROM sys.database_files','clinicDb_Demo')
            execute(f"BACKUP DATABASE clinicDb_Demo TO DISK=N'{backup}' WITH COPY_ONLY,CHECKSUM,INIT; RESTORE VERIFYONLY FROM DISK=N'{backup}' WITH CHECKSUM;",timeout=120)
            moves=','.join("MOVE N'"+f['name'].replace("'","''")+"' TO N'/var/opt/mssql/data/"+self.database+('_log.ldf' if f['type_desc']=='LOG' else '.mdf')+"'" for f in files)
            execute(f"IF DB_ID(N'{self.database}') IS NOT NULL THROW 51000,'QA database exists',1; RESTORE DATABASE [{self.database}] FROM DISK=N'{backup}' WITH {moves},CHECKSUM;",database='master',timeout=120)
            (report/'qa-clone.json').write_text(json.dumps({'database':self.database,'source':'clinicDb_Demo','seedBackup':backup,'freshRestore':True},indent=2))
        self.password=secrets.token_urlsafe(24)
        fixture_env=os.environ.copy();fixture_env.update({'CLINIC_QA_DATABASE':self.database,'CLINIC_QA_PASSWORD':self.password})
        seeded=subprocess.run(['/opt/homebrew/opt/openjdk/bin/java','-Djava.awt.headless=true','-cp',str(report/'artifacts/clinic-desktop.jar'),str(ROOT/'scripts/qa/PrepareModuleQa.java'),str(ROOT/'db.properties')],env=fixture_env,capture_output=True,text=True,timeout=60)
        (report/'qa-credential-fixture.log').write_text(seeded.stdout+seeded.stderr)
        if seeded.returncode:raise RuntimeError('QA fixture failed; inspect its log')
        if restart:
            import signal
            state=json.loads((report/'qa-server.json').read_text())
            command=subprocess.check_output(['ps','-p',str(state['pid']),'-o','args='],text=True)
            if str(report/'artifacts/clinic-springboot.jar') not in command:raise RuntimeError('QA process guard failed')
            os.kill(state['pid'],signal.SIGTERM)
            deadline=time.monotonic()+10
            while time.monotonic()<deadline:
                try:
                    with socket.create_connection(('127.0.0.1',self.port),timeout=0.1):time.sleep(0.1)
                except OSError:break
            else:raise RuntimeError('QA server did not stop')
        if restart:
            next_jar=report/'artifacts/clinic-springboot.next.jar'
            if next_jar.exists():os.replace(next_jar,report/'artifacts/clinic-springboot.jar')
        if not reuse or restart:
            try:
                with socket.create_connection(('127.0.0.1',self.port),timeout=0.2):raise RuntimeError('QA port is already occupied')
            except (ConnectionRefusedError,TimeoutError):pass
            work=report/'qa-work';work.mkdir(exist_ok=True)
            if (ROOT/'uploads').exists():shutil.copytree(ROOT/'uploads',work/'uploads',dirs_exist_ok=True)
            env=os.environ.copy();env.update({'DB_URL':re.sub(r'(?i)databaseName=[^;]+','databaseName='+self.database,PROPS['db.url']),
                'DB_USERNAME':PROPS['db.username'],'DB_PASSWORD':PROPS['db.password'],'HIS_API_PORT':str(self.port),'SERVER_ADDRESS':'127.0.0.1','CLINIC_HIS_JWT_SECRET':secrets.token_urlsafe(48)})
            with (report/'qa-api-runtime.log').open('w') as output:
                process=subprocess.Popen(['/opt/homebrew/opt/openjdk/bin/java','-Djava.awt.headless=true','-jar',str(report/'artifacts/clinic-springboot.jar')],cwd=work,env=env,stdin=subprocess.DEVNULL,stdout=output,stderr=subprocess.STDOUT,start_new_session=True)
            (report/'qa-server.json').write_text(json.dumps({'database':self.database,'pid':process.pid,'port':self.port,'artifact':str(report/'artifacts/clinic-springboot.jar')},indent=2))
        deadline=time.monotonic()+35
        while time.monotonic()<deadline:
            try:
                with urllib.request.urlopen(self.base+'/api/his/health',timeout=2) as r:
                    if json.load(r).get('status')=='ok':break
            except OSError:time.sleep(0.2)
        else:raise RuntimeError('QA API did not start')

    def query(self,sql,database=None):
        raw=execute(sql+' FOR JSON PATH,INCLUDE_NULL_VALUES;',database=database or self.database,timeout=120).replace('\n','')
        return json.loads(raw) if raw.strip() else []

    def call(self,method,path,params=None,body=None,expected=(200,),label=None,token=True):
        url=self.base+path+('?' + urllib.parse.urlencode(params) if params else '')
        headers={'Content-Type':'application/json'}
        if token and self.token:headers['Authorization']='Bearer '+self.token
        request=urllib.request.Request(url,headers=headers,method=method,data=None if body is None else json.dumps(body).encode())
        start=time.monotonic()
        try:
            with urllib.request.urlopen(request,timeout=30) as response:status=response.status;raw=response.read()
        except urllib.error.HTTPError as error:status=error.code;raw=error.read()
        try:data=json.loads(raw)
        except (ValueError,UnicodeDecodeError):data={'binaryBytes':len(raw)}
        result={'method':method,'path':path,'label':label or path,'status':status,'passed':status in expected,'milliseconds':round((time.monotonic()-start)*1000)}
        if isinstance(data,dict):result['keys']=list(data)[:14]
        elif isinstance(data,list):result['rows']=len(data)
        if status not in expected:result['error']=str(data)[:800]
        self.results.append(result)
        return data,status

    def login(self,username='admin'):
        data,status=self.call('POST','/api/his/auth/login',body={'username':username,'password':self.password},label='normal-login-'+username,token=False)
        if status!=200 or data.get('step')!='AUTHENTICATED' or not data.get('token'):raise RuntimeError('Normal QA login failed for '+username)
        self.token=data['token'];return data

    def read_all_modules(self):
        # Every login goes through the normal password verifier and session-completion handlers.
        for username in ('admin','tiennv','mailt','ductm','hapt','baonq','lanvn','huyhg','jtuong'):
            self.login(username);self.call('GET','/api/his/auth/me',label='session-'+username)
        self.login('admin')
        self.call('GET','/api/his/system/employees',expected=(401,),label='protected-route-without-token',token=False)
        v=self.query("SELECT TOP 1 l.id,l.maBenhNhan,b.maBenhNhanFormat FROM LuotKham l JOIN BenhNhan b ON b.id=l.maBenhNhan WHERE l.isDeleted=0 AND l.hinhThucDieuTri='NGOAI_TRU' ORDER BY l.id DESC")[0]
        invoice=self.query(f"SELECT id FROM HoaDon WHERE maLuotKham={v['id']} AND isDeleted=0")[0]['id']
        order=self.query("SELECT TOP 1 c.id FROM ChiDinhDichVu c JOIN DanhMucDichVu d ON d.id=c.maDichVu WHERE c.isDeleted=0 AND d.loaiDichVu='XET_NGHIEM' ORDER BY c.id DESC")[0]['id']
        appointment=self.query('SELECT TOP 1 id FROM LichHen WHERE isDeleted=0 ORDER BY id DESC')[0]['id']
        cabinet=self.query('SELECT TOP 1 maKho id FROM TuTrucKhoKhoa ORDER BY id')[0]['id']
        warehouse=self.query("SELECT TOP 1 id FROM Kho WHERE isDeleted=0 AND trangThai='HOAT_DONG' AND loaiKho IN('KHO_LE','KHO_TONG') ORDER BY id")[0]['id']
        item=self.query(f'SELECT TOP 1 maItem id FROM TonKho WHERE maKho={warehouse} AND soLuongTon>0 AND isDeleted=0 ORDER BY maItem')[0]['id']
        receipt=self.query('SELECT TOP 1 id FROM PhieuNhapKho WHERE isDeleted=0 ORDER BY id DESC')[0]['id']
        replacements={'visitId':v['id'],'orderId':order,'doctorId':3,'roleId':1,'cabinetId':cabinet,'itemId':item,'type':'NHAP','id':invoice}
        contracts=json.loads((self.report/'controller-contracts.json').read_text());skipped=[]
        for contract in contracts:
            if contract['verb']!='GET':continue
            path=contract['path'];signature=contract['signature']
            if '/images/{' in path:
                skipped.append({'path':path,'reason':'File-serving route is exercised separately when an uploaded attachment exists'});continue
            local=dict(replacements)
            if 'reception/appointments/{id}' in path:local['id']=appointment
            if 'pharmacy/tickets/' in path:local['id']=receipt
            for key,value in local.items():path=path.replace('{'+key+'}',str(value))
            params={}
            for field in ('from','to'):
                if re.search(r'\b'+field+r'\b',signature):params[field]='2026-08-01' if field=='from' else '2026-12-26'
            if 'String month' in signature:params['month']='2026-12'
            if 'String patientCode' in signature:params['patientCode']=v['maBenhNhanFormat']
            if 'String date)' in signature:params['date']='2026-12-28'
            if '@RequestParam int warehouseId' in signature:params['warehouseId']=warehouse
            if '@RequestParam String type' in signature:params['type']='PHIEU_THU'
            self.call('GET',path,params=params)
        # Read current and historical clinical records, all salary periods, and all declared print-report branches.
        for row in self.query('SELECT id FROM KyLuong WHERE isDeleted=0 ORDER BY nam,thang'):
            self.call('GET','/api/his/hr/payroll',{'periodId':row['id']},label='payroll-period-'+str(row['id']))
        for row in self.query("SELECT TOP 4 id FROM LuotKham WHERE isDeleted=0 AND hinhThucDieuTri='NOI_TRU' ORDER BY id DESC"):
            self.call('GET',f"/api/his/examination/visits/{row['id']}",label='inpatient-record-'+str(row['id']))
        report_src=(ROOT/'clinic-springboot/src/main/java/vn/clinicmanagement/web/reports/HisReportController.java').read_text()
        for kind in sorted(set(re.findall(r'"([A-Z][A-Z_0-9]+)"\.equals\(reportType\)',report_src))):
            self.call('GET','/api/his/reports/print-data',{'type':kind,'from':'2026-08-01','to':'2026-12-26'},label='print-report-'+kind)
        (self.report/'http-not-applicable.json').write_text(json.dumps(skipped,indent=2))
        return self.results


def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--reuse',action='store_true');p.add_argument('--restart',action='store_true');args=p.parse_args()
    report=ROOT/'reports/modules-validation-20261226';report.mkdir(parents=True,exist_ok=True)
    client=QaClient(report,args.reuse,args.restart)
    try:results=client.read_all_modules()
    finally:
        (report/'http-read-results.json').write_text(json.dumps(client.results,ensure_ascii=False,indent=2))
    failures=[r for r in results if not r['passed']]
    print(json.dumps({'database':client.database,'checks':len(results),'passed':len(results)-len(failures),'failures':failures},ensure_ascii=False,indent=2))
    if failures:raise SystemExit(1)


if __name__=='__main__':main()

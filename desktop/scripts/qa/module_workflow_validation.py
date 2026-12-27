#!/usr/bin/env python3
"""Exercise normal write endpoints only against the isolated QA clone."""
import json
from pathlib import Path
import time
from module_api_validation import QaClient,ROOT

report=ROOT/'reports/modules-validation-20261226'
c=QaClient(report,reuse=True)
checks=[]
def check(label,condition,observed=None):
    row={'label':label,'passed':bool(condition)}
    if observed is not None:row['observed']=observed
    checks.append(row)

def call(method,path,body=None,params=None,expected=(200,)):
    data,code=c.call(method,path,body=body,params=params,expected=expected)
    if code not in expected:raise RuntimeError(f'{method} {path} returned {code}: {data}')
    return data

try:
    c.login()
    from module_api_validation import execute
    execute("UPDATE LuotKham SET trangThai='HOAN_THANH' WHERE lyDoKham=N'Dữ liệu QA cô lập' AND trangThai IN('DANG_KHAM','CHO_CLS')",database=c.database)
    init=call('GET','/api/his/reception/init')
    room=next(r for r in init['rooms'] if r['maKhoa']==c.query('SELECT TOP 1 maKhoa FROM NhanVienKhoa WHERE maNhanVien=1 ORDER BY maKhoa')[0]['maKhoa'])
    service=init['services'][0]
    receipt=call('POST','/api/his/reception/register',body={'hoTen':'Bệnh nhân kiểm thử nền '+str(time.time_ns()),'ngaySinh':'1990-01-01','gioiTinh':'NAM','doiTuong':'THU_PHI','roomId':room['id'],'serviceId':service['id'],'reason':'Dữ liệu QA cô lập','registrationType':'KHAM_MOI','priority':False})
    visit=receipt['idLuotKham']
    (report/'workflow-fixture.json').write_text(json.dumps({'visitId':visit,'database':c.database}))
    check('reception creates waiting visit',c.query(f'SELECT trangThai FROM LuotKham WHERE id={visit}')[0]['trangThai']=='CHO_KHAM')
    call('POST',f'/api/his/examination/visits/{visit}/start')
    clinical={'quaTrinhBenhLy':'Nội dung kiểm thử tổng hợp','primaryDiagnosisText':'Chẩn đoán QA','huongXuTri':'CHO_VE','loiDanBacSi':'Nội dung kiểm thử','huongDieuTri':'Theo dõi QA'}
    call('PUT',f'/api/his/examination/visits/{visit}/clinical',clinical)
    check('legacy disposition canonicalized',c.query(f'SELECT huongXuTri FROM LuotKham WHERE id={visit}')[0]['huongXuTri']=='CHO_VE_TOA')
    bad=dict(clinical,huongXuTri='QA_INVALID_CODE')
    call('PUT',f'/api/his/examination/visits/{visit}/clinical',bad,expected=(400,))
    lab=c.query("SELECT TOP 1 id FROM DanhMucDichVu WHERE isDeleted=0 AND hoatDong=1 AND loaiDichVu='XET_NGHIEM' ORDER BY id")[0]['id']
    ordered=call('POST',f'/api/his/examination/visits/{visit}/orders',{'serviceId':lab,'note':'QA isolated'})
    order=c.query(f'SELECT TOP 1 id,trangThai FROM ChiDinhDichVu WHERE maLuotKham={visit} AND maDichVu={lab} ORDER BY id DESC')[0]
    check('CLS uses canonical initial state',order['trangThai']=='DA_CHI_DINH',order['trangThai'])
    invoice=c.query(f'SELECT id,tongTien FROM HoaDon WHERE maLuotKham={visit} AND isDeleted=0')[0]
    lines=c.query(f'SELECT maDoiTuong,loaiDoiTuong FROM ChiTietHoaDon WHERE maHoaDon={invoice["id"]} AND isDeleted=0')
    check('CLS is linked to invoice atomically',any(l['maDoiTuong']==order['id'] and l['loaiDoiTuong']=='DICH_VU_CLS' for l in lines))
    call('POST',f'/api/his/examination/visits/{visit}/complete',expected=(400,))
    check('pending CLS blocks completion',c.query(f'SELECT trangThai FROM LuotKham WHERE id={visit}')[0]['trangThai']=='CHO_CLS')
    barcode=c.query(f'SELECT soBarcode FROM ChiDinhDichVu WHERE id={order["id"]}')[0]['soBarcode']
    transition={'visitId':visit,'orderId':order['id'],'barcode':barcode}
    labResult={'orderId':order['id'],'conclusion':'Kết luận dữ liệu kiểm thử cô lập','approveFinal':True,'indicators':[{'tenChiSo':'Chỉ số QA','giaTri':'QA','donViDo':'','khoangThamChieu':'Dữ liệu giả lập','danhGia':''}]}
    call('POST','/api/his/paraclinical/lab/results',labResult,expected=(400,))
    call('POST','/api/his/paraclinical/lab/release',transition,expected=(409,))
    call('POST','/api/his/paraclinical/specimens/collect',transition)
    call('POST','/api/his/paraclinical/lab/start',transition)
    call('POST','/api/his/paraclinical/lab/results',dict(labResult,approveFinal=False))
    call('POST','/api/his/paraclinical/lab/results',labResult)
    state=c.query(f'SELECT trangThai,thoiGianTraKetQua FROM ChiDinhDichVu WHERE id={order["id"]}')[0]
    check('lab approval precedes release',state['trangThai']=='DA_DUYET_KET_QUA' and state['thoiGianTraKetQua'] is None,state)
    call('POST','/api/his/paraclinical/lab/release',transition)
    check('lab release returns visit to examination',c.query(f'SELECT trangThai FROM LuotKham WHERE id={visit}')[0]['trangThai']=='DANG_KHAM')
    call('POST',f'/api/his/examination/visits/{visit}/orders',{'serviceId':lab,'note':'QA cancellation'})
    cancelled=c.query(f'SELECT TOP 1 id FROM ChiDinhDichVu WHERE maLuotKham={visit} ORDER BY id DESC')[0]['id']
    call('DELETE',f'/api/his/examination/visits/{visit}/orders/{cancelled}')
    check('cancellation reverses linked charge',not c.query(f"SELECT id FROM ChiTietHoaDon WHERE loaiDoiTuong='DICH_VU_CLS' AND maDoiTuong={cancelled} AND isDeleted=0"))
    imaging=c.query("SELECT TOP 1 id FROM DanhMucDichVu WHERE isDeleted=0 AND hoatDong=1 AND loaiDichVu IN('CDHA','CHAN_DOAN_HINH_ANH') ORDER BY id")[0]['id']
    call('POST',f'/api/his/examination/visits/{visit}/orders',{'serviceId':imaging,'note':'QA imaging'})
    imageOrder=c.query(f'SELECT TOP 1 id FROM ChiDinhDichVu WHERE maLuotKham={visit} ORDER BY id DESC')[0]['id']
    call('PUT',f'/api/his/paraclinical/imaging/{imageOrder}/result',{'ketQua':'Nội dung giả lập để kiểm thử phần mềm','ketLuan':'Kết luận QA','complete':True})
    medicine=c.query("SELECT TOP 1 t.maKho,t.maItem,SUM(t.soLuongTon) stock FROM TonKho t JOIN Kho k ON k.id=t.maKho JOIN Item i ON i.id=t.maItem WHERE t.isDeleted=0 AND k.isDeleted=0 AND k.maCoSo=1 AND k.loaiKho='KHO_LE' AND i.loaiItem='THUOC' AND t.hanSuDung>GETDATE() GROUP BY t.maKho,t.maItem HAVING SUM(t.soLuongTon)>3 ORDER BY t.maItem")[0]
    rx=call('POST',f'/api/his/examination/visits/{visit}/prescriptions',{'ghiChu':'QA isolated','loiDan':'Dữ liệu kiểm thử','lines':[{'itemId':medicine['maItem'],'soLuongKe':2,'donGiaKe':10000,'duongDung':'Uống','soNgay':2,'sang':1,'trua':0,'chieu':0,'toi':0,'huongDan':'QA'}]})['prescriptionId']
    check('prescription is approved and billed',c.query(f'SELECT trangThai FROM DonThuoc WHERE id={rx}')[0]['trangThai']=='DA_DUYET' and bool(c.query(f"SELECT id FROM ChiTietHoaDon WHERE loaiDoiTuong='DON_THUOC' AND maDoiTuong={rx} AND isDeleted=0")))
    call('POST',f'/api/his/inventory/pharmacy/prescriptions/{rx}/dispense',params={'warehouseId':medicine['maKho']},expected=(409,))
    due=c.query(f'SELECT soTienBenhNhanChiTra-daThanhToan due FROM HoaDon WHERE id={invoice["id"]}')[0]['due']
    call('POST',f'/api/his/billing/invoices/{invoice["id"]}/pay',{'amount':due,'paymentMethod':'TIEN_MAT','note':'QA isolated'})
    call('POST',f'/api/his/inventory/pharmacy/prescriptions/{rx}/dispense',params={'warehouseId':medicine['maKho']})
    call('POST',f'/api/his/inventory/pharmacy/prescriptions/{rx}/dispense',params={'warehouseId':medicine['maKho']},expected=(409,))
    after=c.query(f"SELECT SUM(soLuongTon) stock FROM TonKho WHERE maKho={medicine['maKho']} AND maItem={medicine['maItem']} AND isDeleted=0 AND hanSuDung>GETDATE()")[0]['stock']
    check('dispensing decrements stock once',medicine['stock']-after==2)
    call('POST',f'/api/his/examination/visits/{visit}/complete',dict(clinical,ketQuaDieuTri='DO_GIAM'))
    check('visit reaches completed state',c.query(f'SELECT trangThai FROM LuotKham WHERE id={visit}')[0]['trangThai']=='HOAN_THANH')
    call('POST',f'/api/his/examination/visits/{visit}/lock-emr')
    call('PUT',f'/api/his/examination/visits/{visit}/clinical',clinical,expected=(409,))
    call('GET','/api/his/examination/catalog/treatment-departments')
    hr=call('GET','/api/his/hr/init')
    schedule=call('POST','/api/his/hr/schedules',{'employeeId':3,'shiftId':hr['shifts'][0]['id'],'roomId':room['id'],'departmentId':room['maKhoa'],'date':'2027-01-04','note':'QA isolated'})
    sr=c.query(f'SELECT trangThai,nguonLich FROM LichLamViec WHERE id={schedule["id"]}')[0]
    check('HR persists canonical schedule codes',sr=={'trangThai':'LAM_VIEC','nguonLich':'PHAT_SINH_THU_CONG'},sr)
    call('DELETE',f'/api/his/hr/schedules/{schedule["id"]}')
finally:
    (report/'http-workflow-results.json').write_text(json.dumps(c.results,ensure_ascii=False,indent=2))
    (report/'workflow-invariants.json').write_text(json.dumps(checks,ensure_ascii=False,indent=2))
print(json.dumps({'httpChecks':len(c.results),'invariants':checks},ensure_ascii=False,indent=2))
if any(not r['passed'] for r in checks):raise SystemExit(1)

-- Consolidate general pharmacy warehouses per facility. Cabinet stock remains separate.
SET XACT_ABORT ON;
SET NOCOUNT ON;

DECLARE @now datetime2 = SYSDATETIME();
DECLARE @central TABLE (facilityId int PRIMARY KEY, warehouseId int UNIQUE);

INSERT INTO @central(facilityId,warehouseId)
SELECT maCoSo,id
FROM (
    SELECT id,maCoSo,ROW_NUMBER() OVER (PARTITION BY maCoSo ORDER BY
        CASE loaiKho WHEN 'KHO_TONG' THEN 0 WHEN 'TONG_HOP' THEN 1
                     WHEN 'KHO_LE' THEN 2 WHEN 'THUOC' THEN 3 ELSE 4 END,id) AS rank
    FROM dbo.Kho WITH (UPDLOCK,HOLDLOCK)
    WHERE isDeleted=0 AND trangThai='HOAT_DONG'
      AND loaiKho IN ('KHO_TONG','TONG_HOP','KHO_LE','THUOC','VAT_TU')
) ranked
WHERE rank=1;

UPDATE k SET loaiKho='KHO_TONG',
    tenKho=CASE WHEN k.loaiKho IN ('KHO_TONG','TONG_HOP') THEN k.tenKho ELSE N'Kho Tổng Trung Tâm' END,
    updatedAt=@now,version=version+1
FROM dbo.Kho k JOIN @central c ON c.warehouseId=k.id
WHERE k.loaiKho<>'KHO_TONG';

DECLARE @retired TABLE (warehouseId int PRIMARY KEY, centralId int NOT NULL);
INSERT INTO @retired
SELECT k.id,c.warehouseId
FROM dbo.Kho k JOIN @central c ON c.facilityId=k.maCoSo AND c.warehouseId<>k.id
WHERE k.isDeleted=0 AND k.loaiKho IN ('KHO_TONG','TONG_HOP','KHO_LE','THUOC','VAT_TU');

IF EXISTS (SELECT 1 FROM dbo.TonKho t WITH (UPDLOCK,HOLDLOCK)
           JOIN @retired r ON r.warehouseId=t.maKho WHERE t.isDeleted=0 AND t.soLuongTon<0)
    THROW 51245,N'Kho cần gom có lô tồn âm. Kiểm tra tồn trước khi chuyển.',1;

DECLARE @moved TABLE (
    lotId int PRIMARY KEY, sourceId int, targetId int, itemId int, batch varchar(50), expiry date,
    quantity decimal(18,4), cost decimal(18,2), sale decimal(18,2)
);
-- Keep the old lot identifiers for previously posted receipts, issues and ledger rows.
UPDATE t SET soLuongTon=0,updatedAt=@now,version=version+1
OUTPUT deleted.id,deleted.maKho,r.centralId,deleted.maItem,deleted.soLo,deleted.hanSuDung,
       deleted.soLuongTon,deleted.giaNhap,deleted.giaBan INTO @moved
FROM dbo.TonKho t JOIN @retired r ON r.warehouseId=t.maKho
WHERE t.isDeleted=0 AND t.soLuongTon>0;

DECLARE @documents TABLE (id int PRIMARY KEY, sourceId int UNIQUE, code varchar(50));
INSERT dbo.PhieuXuatKho (soPhieuXuat,maKhoXuat,maKhoNhan,loaiXuat,ngayXuat,tongTien,trangThaiNoiBo,ghiChu,createdAt)
OUTPUT inserted.id,inserted.maKhoXuat,inserted.soPhieuXuat INTO @documents
SELECT CONCAT('GOM-KHO-V45-',sourceId),sourceId,targetId,'CHUYEN_KHO',@now,
       SUM(quantity*cost),'DA_NHAN',N'Gom tồn về Kho Tổng Trung Tâm',@now
FROM @moved GROUP BY sourceId,targetId;

DECLARE @received TABLE (oldLot int PRIMARY KEY, newLot int NOT NULL);
MERGE dbo.TonKho AS target
USING @moved AS source ON 1=0
WHEN NOT MATCHED THEN
    INSERT (maKho,maItem,soLo,hanSuDung,soLuongTon,giaNhap,giaBan,createdAt)
    VALUES (source.targetId,source.itemId,source.batch,source.expiry,source.quantity,source.cost,source.sale,@now)
OUTPUT source.lotId,inserted.id INTO @received;

INSERT dbo.ChiTietXuatKho (maPhieuXuat,maItem,maTonKho,soLuong,donGia,createdAt)
SELECT d.id,m.itemId,m.lotId,m.quantity,m.cost,@now
FROM @moved m JOIN @documents d ON d.sourceId=m.sourceId;

INSERT dbo.InventoryTransaction (maKho,maItem,maTonKho,loaiGiaoDich,soLuongThayDoi,
    tonTruocKhiThayDoi,tonSauKhiThayDoi,thoiGian,maChungTu,createdAt)
SELECT m.sourceId,m.itemId,m.lotId,'XUAT_CHUYEN_KHO',-m.quantity,m.quantity,0,@now,d.code,@now
FROM @moved m JOIN @documents d ON d.sourceId=m.sourceId
UNION ALL
SELECT m.targetId,m.itemId,r.newLot,'NHAP_CHUYEN_KHO',m.quantity,0,m.quantity,@now,d.code,@now
FROM @moved m JOIN @received r ON r.oldLot=m.lotId JOIN @documents d ON d.sourceId=m.sourceId;

UPDATE d SET maKhoXuat=c.warehouseId,updatedAt=@now,version=version+1
FROM dbo.DonThuoc d JOIN @central c ON c.facilityId=d.maCoSo
LEFT JOIN @retired r ON r.warehouseId=d.maKhoXuat AND r.centralId=c.warehouseId
WHERE d.isDeleted=0 AND d.trangThai IN ('TAM','DA_DUYET')
  AND (d.maKhoXuat IS NULL OR r.warehouseId IS NOT NULL);

UPDATE k SET trangThai='NGUNG_HOAT_DONG',updatedAt=@now,version=version+1
FROM dbo.Kho k JOIN @retired r ON r.warehouseId=k.id
WHERE k.trangThai<>'NGUNG_HOAT_DONG';

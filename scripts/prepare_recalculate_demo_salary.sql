-- Only payroll snapshots change. Run through RecalculateDemoPayroll.java after a verified backup.
SET NOCOUNT ON; SET XACT_ABORT ON; SET QUOTED_IDENTIFIER ON; SET ANSI_NULLS ON; SET ANSI_PADDING ON;
SET ANSI_WARNINGS ON; SET CONCAT_NULL_YIELDS_NULL ON; SET ARITHABORT ON; SET NUMERIC_ROUNDABORT OFF;
IF DB_NAME()<>'clinicDb_Demo' THROW 51000,'Refusing salary changes outside demo',1;
IF @@TRANCOUNT=0 THROW 51000,'Managed transaction required',1;
IF NOT EXISTS(SELECT 1 FROM KyLuong WHERE nam=2026 AND thang=12 AND daChot=0 AND isDeleted=0) THROW 51000,'December must already be open',1;
IF (SELECT COUNT(*) FROM KyLuong WHERE nam=2026 AND thang BETWEEN 8 AND 12 AND isDeleted=0)<>5 THROW 51000,'Expected five salary periods',1;
SELECT id,daChot INTO #PreviousPayrollStatus FROM KyLuong WITH(UPDLOCK,HOLDLOCK) WHERE nam=2026 AND thang BETWEEN 8 AND 12 AND isDeleted=0;
UPDATE k SET daChot=0 FROM KyLuong k JOIN #PreviousPayrollStatus p ON p.id=k.id;

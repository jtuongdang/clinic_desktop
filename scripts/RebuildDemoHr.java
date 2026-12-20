import java.nio.file.*;
import java.sql.*;
import java.time.YearMonth;
import java.util.*;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.*;
import vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong.QuanLyKyLuongRepository;
import vn.clinicmanagement.application.common.KetQua;

/** Default preview rolls back. Apply only after a verified backup of clinicDb_Demo. */
class RebuildDemoHr {
    private static void execute(Connection connection, String sql) throws Exception {
        try (var command=connection.createStatement()) {
            boolean result=command.execute(sql);
            while (true) {
                if (result) {
                    try (var rows=command.getResultSet()) {
                        int columns=rows.getMetaData().getColumnCount();
                        while(rows.next()) {
                            var line=new ArrayList<String>();
                            for(int i=1;i<=columns;i++)line.add(Objects.toString(rows.getObject(i),"NULL"));
                            System.out.println(String.join(" | ",line));
                        }
                    }
                } else if(command.getUpdateCount()==-1)break;
                result=command.getMoreResults();
            }
        }
    }
    public static void main(String[] args) throws Exception {
        if(args.length<3)throw new IllegalArgumentException("config.properties plan.sql validation.sql [--apply]");
        boolean apply=args.length==4 && args[3].equals("--apply");
        Properties properties=new Properties();try(var in=Files.newInputStream(Path.of(args[0]))){properties.load(in);}
        SqlConnection.configure(properties.getProperty("db.url"),properties.getProperty("db.username"),properties.getProperty("db.password"));
        try(var connection=SqlConnection.getConnection()) {
            if(!"clinicDb_Demo".equals(connection.getCatalog()))throw new Exception("Refusing to write outside clinicDb_Demo");
        }
        String plan=Files.readString(Path.of(args[1])),validation=Files.readString(Path.of(args[2]));
        var transactions=new JdbcGiaoDichQuanLy();var provider=new JdbcConnectionProvider(transactions);
        var repository=new QuanLyKyLuongRepository(provider);
        var result=transactions.inTransaction(()->{
            try(var lease=provider.acquire()) {
                var connection=lease.connection();
                execute(connection,"DECLARE @anchor INT; SELECT @anchor=id FROM dbo.KyLuong WHERE 1=0;");
                execute(connection,plan);
                for(int month=8;month<=12;month++) {
                    var calculated=repository.calculateKyLuong(YearMonth.of(2026,month),1);
                    if(calculated.isFailure())throw new Exception("Salary recalculation failed: "+calculated.getErrorCode().orElse("unknown"));
                    System.out.println("Recalculated 2026-"+month+" using application repository.");
                }
                execute(connection,"""
                    UPDATE k SET daChot=CASE WHEN k.thang=12 THEN 0 ELSE p.daChot END,
                        version=version+1,updatedAt=SYSUTCDATETIME(),updatedBy=1
                    FROM dbo.KyLuong k JOIN #PreviousPayrollStatus p ON p.id=k.id;
                    """);
                execute(connection,validation);
                return apply ? KetQua.<Integer>success(1) : KetQua.<Integer>failure("PREVIEW_ROLLBACK","Preview verified; roll back");
            } catch(Exception error) {
                error.printStackTrace(System.err);
                return KetQua.<Integer>failure("HR_REBUILD_FAILED",Objects.toString(error.getMessage(),"Unknown failure"));
            }
        });
        if(!apply && result.getErrorCode().orElse("").equals("PREVIEW_ROLLBACK"))System.out.println("PREVIEW PASSED: all row changes rolled back; no payroll status committed.");
        else if(result.isSuccess())System.out.println("APPLIED: schedule, attendance and five salary periods committed atomically; December remains open.");
        else throw new Exception("HR rebuild rolled back: "+result.getErrorCode().orElse("unknown"));
    }
}

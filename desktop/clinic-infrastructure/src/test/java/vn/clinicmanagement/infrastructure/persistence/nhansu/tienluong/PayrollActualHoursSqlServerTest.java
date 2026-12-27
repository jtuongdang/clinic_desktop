package vn.clinicmanagement.infrastructure.persistence.nhansu.tienluong;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.clinicmanagement.application.common.KetQua;
import vn.clinicmanagement.infrastructure.persistence.ketnoi.*;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

/** Uses actual demo attendance, and rolls every salary write back. */
@EnabledIfSystemProperty(named="clinic.qa.actualpay.sql",matches="true")
final class PayrollActualHoursSqlServerTest {
    private static final Clock CLOCK=Clock.fixed(LocalDateTime.of(2026,12,19,23,59).atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant(),ZoneId.of("Asia/Ho_Chi_Minh"));
    @BeforeAll static void guard() throws Exception {
        try(var connection=SqlConnection.getConnection()){assertEquals("clinicDb_Demo",connection.getCatalog());}
    }
    @Test void midMonthHireEarnsOnlyTwentyEightVerifiedPaidHoursAndManualAdjustmentCannotRestoreFullMonthlySalary() {
        var transactions=new JdbcGiaoDichQuanLy();var provider=new JdbcConnectionProvider(transactions);
        var repository=new QuanLyKyLuongRepository(provider,CLOCK);
        var result=transactions.inTransaction(()->{
            try(var lease=provider.acquire();var command=lease.connection().createStatement()) {
                command.execute("SET NOCOUNT ON");
            }catch(Exception error){throw new IllegalStateException(error);}
            var calculated=repository.calculateKyLuong(YearMonth.of(2026,12),1);assertTrue(calculated.isSuccess());
            int period=calculated.valueOrThrow();
            try(var lease=provider.acquire()){
                int line;
                try(var command=lease.connection().prepareStatement("SELECT b.id,b.thucLinh FROM BangLuong b JOIN NhanVien n ON n.id=b.maNhanVien WHERE b.maKyLuong=? AND n.username='jtuong' AND b.isDeleted=0")){
                    command.setInt(1,period);try(var rows=command.executeQuery()){
                        assertTrue(rows.next());line=rows.getInt(1);assertEquals(0,new BigDecimal("2692308").compareTo(rows.getBigDecimal(2)));
                    }
                }
                assertTrue(repository.adjustDongLuong(line,new BigDecimal("1000000"),BigDecimal.ZERO,BigDecimal.ZERO,1).isSuccess());
                assertTrue(repository.calculateKyLuong(YearMonth.of(2026,12),1).isSuccess());
                try(var command=lease.connection().prepareStatement("SELECT thucLinh FROM BangLuong WHERE id=?")){
                    command.setInt(1,line);try(var rows=command.executeQuery()){assertTrue(rows.next());assertEquals(0,new BigDecimal("3692308").compareTo(rows.getBigDecimal(1)));}
                }
                assertEquals("PAYROLL_INVALID_AMOUNTS",repository.adjustDongLuong(line,BigDecimal.ZERO,BigDecimal.ZERO,new BigDecimal("999999999"),1).getErrorCode().orElseThrow());
                return KetQua.<Integer>failure("QA_ROLLBACK_ONLY","Restore all salary snapshots and manual flags.");
            }catch(Exception error){throw new IllegalStateException(error);}
        });
        assertEquals("QA_ROLLBACK_ONLY",result.getErrorCode().orElseThrow());
    }
    @Test void commissionCountsCompletedVisitsThroughCutoffInsteadOfFutureAndWaitingVisits() {
        var transactions=new JdbcGiaoDichQuanLy();var provider=new JdbcConnectionProvider(transactions);
        var repository=new QuanLyKyLuongRepository(provider,CLOCK);
        var result=transactions.inTransaction(()->{
            try(var lease=provider.acquire();var command=lease.connection().createStatement()) {
                command.execute("SET NOCOUNT ON");
            }catch(Exception error){throw new IllegalStateException(error);}
            var calculated=repository.calculateKyLuong(YearMonth.of(2026,12),1);assertTrue(calculated.isSuccess());
            try(var lease=provider.acquire();var command=lease.connection().prepareStatement("""
                    SELECT b.tongThuLaoKham,(SELECT COUNT_BIG(*)*30000 FROM LuotKham l
                        WHERE l.maBacSi=n.id AND l.isDeleted=0 AND l.trangThai IN('HOAN_THANH','DA_KHAM','KET_LUAN')
                        AND l.thoiGianKetThucKham>='20261201' AND l.thoiGianKetThucKham<'20261220') expected
                    FROM BangLuong b JOIN NhanVien n ON n.id=b.maNhanVien
                    WHERE b.maKyLuong=? AND b.isDeleted=0 AND n.username='tiennv'
                    """)){
                command.setInt(1,calculated.valueOrThrow());try(var rows=command.executeQuery()){
                    assertTrue(rows.next());assertEquals(0,rows.getBigDecimal(1).compareTo(rows.getBigDecimal(2)));
                    assertTrue(rows.getBigDecimal(1).compareTo(new BigDecimal("3090000"))<0,"Future or waiting visits must not receive commission.");
                }
            }catch(Exception error){throw new IllegalStateException(error);}
            return KetQua.<Integer>failure("QA_ROLLBACK_ONLY","Restore salary snapshot.");
        });
        assertEquals("QA_ROLLBACK_ONLY",result.getErrorCode().orElseThrow());
    }
}

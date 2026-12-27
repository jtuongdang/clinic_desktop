package vn.clinicmanagement.domain.payroll;

import org.junit.jupiter.api.Test;
import vn.clinicmanagement.domain.payroll.TinhLuongTheoCong.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class TinhLuongTheoCongTest {
    static final YearMonth MONTH=YearMonth.of(2026,12);
    static final LocalDate DAY=LocalDate.of(2026,12,16);
    static final LocalDateTime END=LocalDate.of(2027,1,1).atStartOfDay();
    static final BigDecimal ZERO=BigDecimal.ZERO;
    static final ChinhSach POLICY=new ChinhSach(b("26"),b("208"),b("1.5"),b("30000"),ZERO,ZERO,ZERO);
    static BigDecimal b(String text){return new BigDecimal(text);}
    static void eq(String expected,BigDecimal actual){assertEquals(0,b(expected).compareTo(actual),()->expected+" != "+actual);}
    static CaCong shift(int id,LocalDate day,String name,String start,String end,String status,LocalDateTime in,LocalDateTime out) {
        return new CaCong(id,day,name,LocalTime.parse(start),LocalTime.parse(end),status,in,out);
    }
    static CaCong morning(int id,LocalDate day) {
        return shift(id,day,"Ca sáng","07:30","11:30","DI_DUNG_GIO",day.atTime(7,30),day.atTime(11,30));
    }
    static CaCong admin(int id,LocalDate day) {
        return shift(id,day,"Ca hành chính","07:30","17:00","DI_DUNG_GIO",day.atTime(7,30),day.atTime(17,0));
    }
    static KetQua calculate(List<CaCong> rows,LocalDate hire,LocalDate exit,LocalDateTime cutoff) {
        return TinhLuongTheoCong.tinh(MONTH,cutoff,hire,exit,b("20800000"),BigDecimal.ONE,ZERO,0,POLICY,rows,null);
    }
    @Test void morningIsHalfDayAndPaysOnlyFourHours() {
        var result=calculate(List.of(morning(1,DAY)),null,null,END);
        eq("4",result.gioLam());eq("0.5",result.congQuyDoi());eq("400000",result.thucLinh());
    }
    @Test void afternoonIsHalfDayAndTwoSeparateHalvesEqualOneDay() {
        var afternoon=shift(2,DAY,"Ca chiều","13:30","17:30","DI_DUNG_GIO",DAY.atTime(13,30),DAY.atTime(17,30));
        eq("0.5",calculate(List.of(afternoon),null,null,END).congQuyDoi());
        var both=calculate(List.of(morning(1,DAY),afternoon),null,null,END);
        eq("1",both.congQuyDoi());eq("800000",both.thucLinh());
    }
    @Test void administrativeShiftExcludesMiddleBreakAndCreditsEightHours() {
        var result=calculate(List.of(admin(1,DAY)),null,null,END);
        eq("8",result.gioLam());eq("1",result.congQuyDoi());eq("800000",result.thucLinh());
    }
    @Test void partialAdministrativeShiftSubtractsOnlyOverlappingBreak() {
        var afternoon=shift(1,DAY,"Ca hành chính","07:30","17:00","DI_MUON",DAY.atTime(13,30),DAY.atTime(17,0));
        eq("3.5",calculate(List.of(afternoon),null,null,END).gioLam());
        var acrossBreak=shift(1,DAY,"Ca hành chính","07:30","17:00","DI_MUON_VE_SOM",DAY.atTime(10,30),DAY.atTime(14,0));
        eq("2",calculate(List.of(acrossBreak),null,null,END).gioLam());
    }
    @Test void lateAndEarlyReduceEarnedHoursOnceWithoutAnotherDeduction() {
        var row=shift(1,DAY,"Ca sáng","07:30","11:30","DI_MUON_VE_SOM",DAY.atTime(7,45),DAY.atTime(11,15));
        var result=calculate(List.of(row),null,null,END);
        eq("3.5",result.gioLam());eq("350000",result.luongTheoCong());eq("0",result.khauTru());eq("350000",result.thucLinh());
    }
    @Test void paidLeaveCreditsHalfDayButAbsenceDoesNotPay() {
        var leave=shift(1,DAY,"Ca sáng","07:30","11:30","NGHI_PHEP",null,null);
        var absent=shift(2,DAY.plusDays(1),"Ca sáng","07:30","11:30","VANG_MAT",null,null);
        var result=calculate(List.of(leave,absent),null,null,END);
        eq("0",result.gioLam());eq("4",result.gioPhep());eq("0.5",result.congQuyDoi());eq("400000",result.thucLinh());
    }
    @Test void missingCheckoutAndPendingAttendanceDoNotGeneratePay() {
        var missing=shift(1,DAY,"Ca sáng","07:30","11:30","THIEU_CHECK_OUT",DAY.atTime(7,30),null);
        var pending=shift(2,DAY,"Ca chiều","13:30","17:30","CHO_XAC_NHAN",DAY.atTime(13,30),DAY.atTime(17,30));
        eq("0",calculate(List.of(missing,pending),null,null,END).thucLinh());
    }
    @Test void nightShiftCrossesMidnightWithoutNegativeHours() {
        var night=shift(1,DAY,"Ca trực đêm","17:30","07:30","DI_DUNG_GIO",DAY.atTime(17,30),DAY.plusDays(1).atTime(7,30));
        var result=calculate(List.of(night),null,null,END);
        eq("14",result.gioLam());eq("1.75",result.congQuyDoi());eq("1400000",result.thucLinh());
    }
    @Test void nightHoursAreSplitAcrossMonthBoundary() {
        var day=LocalDate.of(2026,11,30);
        var night=shift(1,day,"Ca trực đêm","17:30","07:30","DI_DUNG_GIO",day.atTime(17,30),day.plusDays(1).atTime(7,30));
        eq("7.5",calculate(List.of(night),null,null,END).gioLam());
        var november=TinhLuongTheoCong.tinh(YearMonth.of(2026,11),END,null,null,b("20800000"),BigDecimal.ONE,ZERO,0,POLICY,List.of(night),null);
        eq("6.5",november.gioLam());
    }
    @Test void newEmployeeReceivesOnlyVerifiedWorkAfterHireWithoutDoubleProration() {
        var rows=List.of(admin(0,DAY.minusDays(1)),admin(1,DAY),admin(2,DAY.plusDays(1)),admin(3,DAY.plusDays(2)),morning(4,DAY.plusDays(3)));
        var result=TinhLuongTheoCong.tinh(MONTH,DAY.plusDays(3).atTime(18,0),DAY,null,b("20000000"),BigDecimal.ONE,ZERO,0,POLICY,rows,null);
        eq("28",result.gioLam());eq("3.5",result.congQuyDoi());eq("2692308",result.thucLinh());
    }
    @Test void exitDateExcludesFollowingWorkAndClipsOvernightShift() {
        var night=shift(1,DAY,"Ca trực đêm","17:30","07:30","DI_DUNG_GIO",DAY.atTime(17,30),DAY.plusDays(1).atTime(7,30));
        var result=calculate(List.of(night,morning(2,DAY.plusDays(1))),null,DAY.plusDays(1),END);
        eq("6.5",result.gioLam());
    }
    @Test void futureAndUnfinishedShiftsAreNotPaidInAnOpenPeriod() {
        var future=admin(1,DAY.plusDays(1));
        eq("0",calculate(List.of(future,admin(2,DAY)),null,null,DAY.atTime(12,0)).thucLinh());
    }
    @Test void duplicatedAttendanceCannotDoubleSalary() {
        var row=morning(1,DAY);
        eq("400000",calculate(List.of(row,row),null,null,END).thucLinh());
    }
    @Test void overtimeUsesCoefficientAndIsNotPaidAgainAsOrdinarySalary() {
        List<CaCong> rows=new ArrayList<>();for(int i=1;i<=27;i++)rows.add(admin(i,LocalDate.of(2026,12,i)));
        var result=TinhLuongTheoCong.tinh(MONTH,END,null,null,b("10400000"),b("2"),ZERO,0,POLICY,rows,null);
        eq("20800000",result.luongTheoCong());eq("8",result.gioTangCa());eq("1200000",result.tienTangCa());eq("22000000",result.thucLinh());
    }
    @Test void fixedAllowanceIsProratedWithPaidWorkAndManualDeductionDoesNotRestoreFullBase() {
        var result=TinhLuongTheoCong.tinh(MONTH,END,null,null,b("20800000"),BigDecimal.ONE,b("1040000"),0,POLICY,List.of(morning(1,DAY)),new GhiTay(null,null,b("100000")));
        eq("20000",result.phuCap());eq("320000",result.thucLinh());
    }
    @Test void zeroAttendanceDoesNotPayMonthlyBaseOrAllowance() {
        var result=TinhLuongTheoCong.tinh(MONTH,END,null,null,b("20800000"),BigDecimal.ONE,b("1040000"),0,POLICY,List.of(),null);
        eq("0",result.thucLinh());
    }
    @Test void excessiveManualDeductionIsRejectedWithoutNegativeNet() {
        assertThrows(IllegalArgumentException.class,()->TinhLuongTheoCong.tinh(MONTH,END,null,null,b("20800000"),BigDecimal.ONE,ZERO,0,POLICY,List.of(morning(1,DAY)),new GhiTay(null,null,b("900000"))));
    }
}

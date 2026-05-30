package com.st2i.leaverequestmicroservice.scheduler;

import com.st2i.leaverequestmicroservice.entity.EmployeeLeaveBalance;
import com.st2i.leaverequestmicroservice.entity.LeaveType;
import com.st2i.leaverequestmicroservice.enums.LeaveIncrementMode;
import com.st2i.leaverequestmicroservice.repository.EmployeeLeaveBalanceRepository;
import com.st2i.leaverequestmicroservice.service.workflow.LeaveWorkflowService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class LeaveBalanceScheduler {

    private final EmployeeLeaveBalanceRepository balanceRepository;
    private final LeaveWorkflowService leaveWorkflowService;

    @Scheduled(cron = "0 1 0 1 * *")
    @Transactional
    public void applyMonthlyAccrual() {

        LocalDate today = LocalDate.now();

        List<EmployeeLeaveBalance> balances =
                balanceRepository.findByActiveTrueAndLeaveType_IncrementMode(
                        LeaveIncrementMode.MONTHLY
                );

        for (EmployeeLeaveBalance balance : balances) {

            if (balance.getFirstAccrualDate() != null
                    && today.isBefore(balance.getFirstAccrualDate())) {
                continue;
            }

            LeaveType leaveType = balance.getLeaveType();

            BigDecimal increment = safeAmount(leaveType.getMonthlyIncrement());

            if (increment.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            BigDecimal current = safeAmount(balance.getCurrentBalance());
            BigDecimal used = safeAmount(balance.getUsedBalance());

            BigDecimal newCurrent = current.add(increment);

            balance.setCurrentBalance(newCurrent);
            balance.setRemainingBalance(newCurrent.subtract(used));
        }

        balanceRepository.saveAll(balances);

        log.info("Monthly leave accrual applied for {} balances", balances.size());
    }

    @Scheduled(cron = "0 59 23 31 12 *")
    @Transactional
    public void applyYearEndMonthlyCap() {

        List<EmployeeLeaveBalance> balances =
                balanceRepository.findByActiveTrueAndLeaveType_IncrementMode(
                        LeaveIncrementMode.MONTHLY
                );

        for (EmployeeLeaveBalance balance : balances) {

            LeaveType leaveType = balance.getLeaveType();

            BigDecimal maxBalance = safeAmount(leaveType.getMaxBalance());

            if (maxBalance.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            BigDecimal current = safeAmount(balance.getCurrentBalance());

            if (current.compareTo(maxBalance) > 0) {
                BigDecimal used = safeAmount(balance.getUsedBalance());

                balance.setCurrentBalance(maxBalance);
                balance.setRemainingBalance(maxBalance.subtract(used));
            }
        }

        balanceRepository.saveAll(balances);

        log.info("Year-end monthly leave cap applied");
    }

    @Scheduled(cron = "0 1 0 1 1 *")
    @Transactional
    public void applyAnnualGrantReset() {

        List<EmployeeLeaveBalance> balances =
                balanceRepository.findByActiveTrueAndLeaveType_IncrementMode(
                        LeaveIncrementMode.YEARLY
                );

        int newYear = LocalDate.now().getYear();

        for (EmployeeLeaveBalance balance : balances) {

            LeaveType leaveType = balance.getLeaveType();

            BigDecimal yearlyAllowance = safeAmount(leaveType.getYearlyAllowance());

            balance.setYear(newYear);
            balance.setCurrentBalance(yearlyAllowance);
            balance.setUsedBalance(BigDecimal.ZERO);
            balance.setRemainingBalance(yearlyAllowance);
        }

        balanceRepository.saveAll(balances);

        log.info("Annual leave grant reset applied for {} balances", balances.size());
    }

    private BigDecimal safeAmount(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
    @Scheduled(cron = "0 */15 * * * *")
    @Transactional
    public void processLeaveApprovalEscalations() {
        leaveWorkflowService.processEscalations();
    }
}
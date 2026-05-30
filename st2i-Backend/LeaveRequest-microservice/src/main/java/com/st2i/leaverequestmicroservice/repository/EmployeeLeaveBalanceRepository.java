package com.st2i.leaverequestmicroservice.repository;

import com.st2i.leaverequestmicroservice.entity.EmployeeLeaveBalance;
import com.st2i.leaverequestmicroservice.enums.LeaveIncrementMode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EmployeeLeaveBalanceRepository extends JpaRepository<EmployeeLeaveBalance, Long>,
        JpaSpecificationExecutor<EmployeeLeaveBalance> {

    boolean existsByIdEmployeeAndLeaveType_IdLeaveTypeAndYearAndActiveTrue(
            Long idEmployee,
            Long idLeaveType,
            Integer year
    );

    Optional<EmployeeLeaveBalance> findByIdBalanceAndActiveTrue(Long idBalance);

    Optional<EmployeeLeaveBalance> findByIdEmployeeAndLeaveType_IdLeaveTypeAndYearAndActiveTrue(
            Long idEmployee,
            Long idLeaveType,
            Integer year
    );

    List<EmployeeLeaveBalance> findByActiveTrueAndLeaveType_IncrementMode(
            LeaveIncrementMode incrementMode
    );

    List<EmployeeLeaveBalance> findByIdEmployeeInAndYear(
            Collection<Long> idEmployees,
            Integer year
    );
}
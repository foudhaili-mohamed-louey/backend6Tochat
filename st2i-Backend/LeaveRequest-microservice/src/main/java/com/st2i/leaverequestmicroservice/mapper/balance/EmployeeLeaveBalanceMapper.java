package com.st2i.leaverequestmicroservice.mapper.balance;

import com.st2i.leaverequestmicroservice.dto.balance.EmployeeLeaveBalanceRequestDTO;
import com.st2i.leaverequestmicroservice.dto.balance.EmployeeLeaveBalanceResponseDTO;
import com.st2i.leaverequestmicroservice.dto.client.UserMapperResponseDTO;
import com.st2i.leaverequestmicroservice.entity.EmployeeLeaveBalance;
import com.st2i.leaverequestmicroservice.entity.LeaveType;
import com.st2i.leaverequestmicroservice.mapper.leavetype.LeaveTypeMapper;

import java.math.BigDecimal;

public class EmployeeLeaveBalanceMapper {

    private EmployeeLeaveBalanceMapper() {
    }

    public static EmployeeLeaveBalance toEntity(
            EmployeeLeaveBalanceRequestDTO dto,
            LeaveType leaveType
    ) {
        BigDecimal current = dto.getCurrentBalance() != null
                ? dto.getCurrentBalance()
                : BigDecimal.ZERO;

        return EmployeeLeaveBalance.builder()
                .idEmployee(dto.getIdEmployee())
                .leaveType(leaveType)
                .year(dto.getYear())
                .currentBalance(current)
                .usedBalance(BigDecimal.ZERO)
                .remainingBalance(current)
                .active(true)
                .build();
    }

    public static EmployeeLeaveBalanceResponseDTO toResponseDTO(
            EmployeeLeaveBalance entity,
            UserMapperResponseDTO employee
    ) {
        if (entity == null) {
            return null;
        }

        return EmployeeLeaveBalanceResponseDTO.builder()
                .idBalance(entity.getIdBalance())
                .idEmployee(entity.getIdEmployee())
                .employee(employee)
                .leaveType(
                        entity.getLeaveType() != null
                                ? LeaveTypeMapper.toResponseDTO(entity.getLeaveType())
                                : null
                )
                .year(entity.getYear())
                .currentBalance(entity.getCurrentBalance())
                .usedBalance(entity.getUsedBalance())
                .remainingBalance(entity.getRemainingBalance())
                .firstAccrualDate(entity.getFirstAccrualDate())
                .active(entity.getActive())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public static void updateEntity(
            EmployeeLeaveBalance entity,
            EmployeeLeaveBalanceRequestDTO dto,
            LeaveType leaveType
    ) {
        entity.setIdEmployee(dto.getIdEmployee());
        entity.setLeaveType(leaveType);
        entity.setYear(dto.getYear());

        if (dto.getCurrentBalance() != null) {
            entity.setCurrentBalance(dto.getCurrentBalance());

            BigDecimal used = entity.getUsedBalance() != null
                    ? entity.getUsedBalance()
                    : BigDecimal.ZERO;

            BigDecimal remaining = dto.getCurrentBalance().subtract(used);

            if (remaining.compareTo(BigDecimal.ZERO) < 0) {
                remaining = BigDecimal.ZERO;
            }

            entity.setRemainingBalance(remaining);
        }
    }
}
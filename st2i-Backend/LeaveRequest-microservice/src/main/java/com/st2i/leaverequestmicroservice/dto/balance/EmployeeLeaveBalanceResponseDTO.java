package com.st2i.leaverequestmicroservice.dto.balance;

import com.st2i.leaverequestmicroservice.dto.leavetype.LeaveTypeResponseDTO;
import com.st2i.leaverequestmicroservice.dto.client.UserMapperResponseDTO;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeLeaveBalanceResponseDTO {

    private Long idBalance;

    private Long idEmployee;

    private UserMapperResponseDTO employee;

    private LeaveTypeResponseDTO leaveType;

    private Integer year;

    private BigDecimal currentBalance;

    private BigDecimal usedBalance;

    private BigDecimal remainingBalance;

    private LocalDate firstAccrualDate;

    private Boolean active;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
package com.st2i.leaverequestmicroservice.dto.balance;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeLeaveBalanceRequestDTO {

    @NotNull(message = "Employee id is required")
    private Long idEmployee;

    @NotNull(message = "Leave type id is required")
    private Long idLeaveType;

    @NotNull(message = "Year is required")
    private Integer year;

    @DecimalMin(value = "0.0", message = "Current balance must be positive or zero")
    private BigDecimal currentBalance;
}
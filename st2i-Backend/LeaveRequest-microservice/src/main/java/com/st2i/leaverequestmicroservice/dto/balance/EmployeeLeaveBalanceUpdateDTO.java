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
public class EmployeeLeaveBalanceUpdateDTO {

    @NotNull(message = "Current balance is required")
    @DecimalMin(value = "0.0", message = "Current balance must be positive or zero")
    private BigDecimal currentBalance;
}
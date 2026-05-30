package com.st2i.leaverequestmicroservice.dto.leavetype;

import com.st2i.leaverequestmicroservice.enums.GenderRestriction;
import com.st2i.leaverequestmicroservice.enums.LeaveIncrementMode;
import com.st2i.leaverequestmicroservice.enums.LeaveUnit;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveTypeRequestDTO {

    @NotBlank(message = "Code is required")
    private String code;

    @NotBlank(message = "Name is required")
    private String name;

    private String description;

    @NotNull(message = "Unit is required")
    private LeaveUnit unit;

    @NotNull(message = "Increment mode is required")
    private LeaveIncrementMode incrementMode;

    @DecimalMin(value = "0.0", message = "Default balance must be positive or zero")
    private BigDecimal defaultBalance;

    @DecimalMin(value = "0.0", message = "Monthly increment must be positive or zero")
    private BigDecimal monthlyIncrement;

    @DecimalMin(value = "0.0", message = "Yearly allowance must be positive or zero")
    private BigDecimal yearlyAllowance;

    @DecimalMin(value = "0.0", message = "Max balance must be positive or zero")
    private BigDecimal maxBalance;

    private Boolean carryOverEnabled;

    private Boolean requiresJustification;

    private Boolean requiresApproval;

    // =========================================================
    // NEW FIELDS
    // =========================================================

    private Boolean allowsHalfDay;

    private GenderRestriction genderRestriction;
}
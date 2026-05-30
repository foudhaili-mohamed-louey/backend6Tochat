package com.st2i.leaverequestmicroservice.dto.leavetype;

import com.st2i.leaverequestmicroservice.enums.GenderRestriction;
import com.st2i.leaverequestmicroservice.enums.LeaveIncrementMode;
import com.st2i.leaverequestmicroservice.enums.LeaveUnit;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveTypeResponseDTO {

    private Long idLeaveType;

    private String code;

    private String name;

    private String description;

    private LeaveUnit unit;

    private LeaveIncrementMode incrementMode;

    private BigDecimal defaultBalance;

    private BigDecimal monthlyIncrement;

    private BigDecimal yearlyAllowance;

    private BigDecimal maxBalance;

    private Boolean carryOverEnabled;

    private Boolean requiresJustification;

    private Boolean requiresApproval;

    // =========================================================
    // NEW FIELDS
    // =========================================================

    private Boolean allowsHalfDay;

    private GenderRestriction genderRestriction;

    // =========================================================

    private Boolean active;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
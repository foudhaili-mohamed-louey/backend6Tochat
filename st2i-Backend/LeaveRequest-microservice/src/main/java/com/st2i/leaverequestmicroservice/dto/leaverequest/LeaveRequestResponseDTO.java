package com.st2i.leaverequestmicroservice.dto.leaverequest;

import com.st2i.leaverequestmicroservice.enums.HalfDayPeriod;
import com.st2i.leaverequestmicroservice.enums.LeaveRequestStatus;
import com.st2i.leaverequestmicroservice.enums.LeaveRequestStep;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveRequestResponseDTO {

    private Long idLeaveRequest;

    private Long idRequester;

    private Long idDepartment;

    private Long idLeaveType;

    private String leaveTypeName;

    private LocalDate startDate;

    private LocalDate endDate;

    private BigDecimal numberOfDays;

    private String reason;

    private String justificationFileUrl;

    private LeaveRequestStatus status;

    private LeaveRequestStep currentStep;

    private Boolean isHalfDay;

    private HalfDayPeriod halfDayPeriod;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private LocalDateTime finalDecisionAt;
}
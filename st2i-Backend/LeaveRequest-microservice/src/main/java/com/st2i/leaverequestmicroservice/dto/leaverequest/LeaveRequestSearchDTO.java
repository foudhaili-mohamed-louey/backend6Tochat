package com.st2i.leaverequestmicroservice.dto.leaverequest;

import com.st2i.leaverequestmicroservice.enums.LeaveRequestStatus;
import com.st2i.leaverequestmicroservice.enums.LeaveRequestStep;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveRequestSearchDTO {
    private String keyword;
    private Long idRequester;
    private Long idDepartment;
    private Long idLeaveType;
    private LeaveRequestStatus status;
    private LeaveRequestStep currentStep;
    private LocalDate startDateFrom;
    private LocalDate startDateTo;
}
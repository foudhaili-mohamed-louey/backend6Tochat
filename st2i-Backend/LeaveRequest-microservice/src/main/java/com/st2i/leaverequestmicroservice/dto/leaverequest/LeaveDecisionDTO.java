package com.st2i.leaverequestmicroservice.dto.leaverequest;

import com.st2i.leaverequestmicroservice.enums.LeaveApprovalDecision;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveDecisionDTO {
    private LeaveApprovalDecision decision;
    private String comment;
}
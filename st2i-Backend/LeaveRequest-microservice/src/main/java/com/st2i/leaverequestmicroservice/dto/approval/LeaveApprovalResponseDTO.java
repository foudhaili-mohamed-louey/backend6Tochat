package com.st2i.leaverequestmicroservice.dto.approval;

import com.st2i.leaverequestmicroservice.enums.ApproverType;
import com.st2i.leaverequestmicroservice.enums.LeaveApprovalDecision;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveApprovalResponseDTO {

    private Long idLeaveApproval;

    private Long idLeaveRequest;

    private Long idApprover;

    private ApproverType approverType;

    private LeaveApprovalDecision decision;

    private String comment;

    private LocalDateTime escalationDeadline;

    private Boolean escalationTriggered;

    private Integer voteOrder;

    private Boolean isJointVote;

    private LocalDateTime createdAt;

    private LocalDateTime decidedAt;
}
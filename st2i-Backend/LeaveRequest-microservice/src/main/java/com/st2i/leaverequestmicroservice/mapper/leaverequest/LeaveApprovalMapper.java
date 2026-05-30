package com.st2i.leaverequestmicroservice.mapper.leaverequest;

import com.st2i.leaverequestmicroservice.dto.approval.LeaveApprovalResponseDTO;
import com.st2i.leaverequestmicroservice.entity.LeaveApproval;

public class LeaveApprovalMapper {

    private LeaveApprovalMapper() {
    }

    public static LeaveApprovalResponseDTO toResponseDTO(LeaveApproval approval) {

        if (approval == null) {
            return null;
        }

        return LeaveApprovalResponseDTO.builder()

                .idLeaveApproval(approval.getIdLeaveApproval())

                .idLeaveRequest(
                        approval.getLeaveRequest() != null
                                ? approval.getLeaveRequest().getIdLeaveRequest()
                                : null
                )

                .idApprover(approval.getIdApprover())

                .approverType(approval.getApproverType())

                .decision(approval.getDecision())

                .comment(approval.getComment())

                .escalationDeadline(approval.getEscalationDeadline())

                .escalationTriggered(approval.getEscalationTriggered())

                .voteOrder(approval.getVoteOrder())

                .isJointVote(approval.getIsJointVote())

                // =====================================================

                .createdAt(approval.getCreatedAt())

                .decidedAt(approval.getDecidedAt())

                .build();
    }
}
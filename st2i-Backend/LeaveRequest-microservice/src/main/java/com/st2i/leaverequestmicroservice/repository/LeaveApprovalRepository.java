package com.st2i.leaverequestmicroservice.repository;

import com.st2i.leaverequestmicroservice.entity.LeaveApproval;
import com.st2i.leaverequestmicroservice.enums.LeaveApprovalDecision;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface LeaveApprovalRepository extends JpaRepository<LeaveApproval, Long> {

    List<LeaveApproval> findByLeaveRequest_IdLeaveRequest(Long idLeaveRequest);

    List<LeaveApproval> findByLeaveRequest_IdLeaveRequestAndDecision(
            Long idLeaveRequest,
            LeaveApprovalDecision decision
    );

    Optional<LeaveApproval> findByLeaveRequest_IdLeaveRequestAndIdApprover(
            Long idLeaveRequest,
            Long idApprover
    );

    boolean existsByLeaveRequest_IdLeaveRequestAndIdApprover(
            Long idLeaveRequest,
            Long idApprover
    );

    long countByLeaveRequest_IdLeaveRequestAndDecision(
            Long idLeaveRequest,
            LeaveApprovalDecision decision
    );
    List<LeaveApproval> findByIdApproverAndDecision(
            Long idApprover,
            LeaveApprovalDecision decision
    );
    List<LeaveApproval> findByDecisionAndEscalationTriggeredFalseAndEscalationDeadlineBefore(
            LeaveApprovalDecision decision,
            LocalDateTime now
    );
}
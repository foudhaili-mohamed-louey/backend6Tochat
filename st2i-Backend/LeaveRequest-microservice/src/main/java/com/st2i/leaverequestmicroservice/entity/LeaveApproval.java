package com.st2i.leaverequestmicroservice.entity;

import com.st2i.leaverequestmicroservice.enums.ApproverType;
import com.st2i.leaverequestmicroservice.enums.LeaveApprovalDecision;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "leave_approval",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_leave_request_approver",
                        columnNames = {"id_leave_request", "id_approver"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveApproval {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_leave_approval")
    private Long idLeaveApproval;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_leave_request", nullable = false)
    private LeaveRequest leaveRequest;

    @Column(name = "id_approver", nullable = false)
    private Long idApprover;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApproverType approverType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LeaveApprovalDecision decision;

    @Column(columnDefinition = "TEXT")
    private String comment;

    // =========================================================
    // WORKFLOW / ESCALATION / JOINT VOTE FIELDS
    // =========================================================

    /**
     * Deadline after which escalation can occur.
     */
    private LocalDateTime escalationDeadline;

    /**
     * Prevents duplicate escalation.
     */
    @Column(nullable = false)
    private Boolean escalationTriggered;

    /**
     * Useful for simultaneous approval pools.
     */
    private Integer voteOrder;

    /**
     * True if approval belongs to a joint/multi-user vote step.
     */
    @Column(nullable = false)
    private Boolean isJointVote;



    private LocalDateTime createdAt;

    private LocalDateTime decidedAt;

    @PrePersist
    public void prePersist() {

        this.createdAt = LocalDateTime.now();

        if (this.decision == null) {
            this.decision = LeaveApprovalDecision.PENDING;
        }

        if (this.escalationTriggered == null) {
            this.escalationTriggered = false;
        }

        if (this.isJointVote == null) {
            this.isJointVote = false;
        }
    }
}
package com.st2i.leaverequestmicroservice.entity;

import com.st2i.leaverequestmicroservice.enums.HalfDayPeriod;
import com.st2i.leaverequestmicroservice.enums.LeaveRequestStatus;
import com.st2i.leaverequestmicroservice.enums.LeaveRequestStep;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "leave_request")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_leave_request")
    private Long idLeaveRequest;

    @Column(name = "id_requester", nullable = false)
    private Long idRequester;

    @Column(name = "id_department", nullable = false)
    private Long idDepartment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_leave_type", nullable = false)
    private LeaveType leaveType;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal numberOfDays;

    @Column(columnDefinition = "TEXT")
    private String reason;

    private String justificationFileUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LeaveRequestStatus status;

    @Enumerated(EnumType.STRING)
    private LeaveRequestStep currentStep;

    // =========================================================
    // HALF DAY SUPPORT
    // =========================================================

    @Column(nullable = false)
    private Boolean isHalfDay;

    @Enumerated(EnumType.STRING)
    private HalfDayPeriod halfDayPeriod;

    // =========================================================

    private LocalDateTime finalDecisionAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {

        LocalDateTime now = LocalDateTime.now();

        this.createdAt = now;
        this.updatedAt = now;

        if (this.status == null) {
            this.status = LeaveRequestStatus.PENDING;
        }

        if (this.isHalfDay == null) {
            this.isHalfDay = false;
        }
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
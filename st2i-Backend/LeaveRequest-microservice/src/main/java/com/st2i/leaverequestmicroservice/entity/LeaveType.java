package com.st2i.leaverequestmicroservice.entity;

import com.st2i.leaverequestmicroservice.enums.GenderRestriction;
import com.st2i.leaverequestmicroservice.enums.LeaveIncrementMode;
import com.st2i.leaverequestmicroservice.enums.LeaveUnit;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "leave_type")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_leave_type")
    private Long idLeaveType;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LeaveUnit unit;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LeaveIncrementMode incrementMode;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal defaultBalance;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monthlyIncrement;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal yearlyAllowance;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal maxBalance;

    @Column(nullable = false)
    private Boolean carryOverEnabled;

    @Column(nullable = false)
    private Boolean requiresJustification;

    @Column(nullable = false)
    private Boolean requiresApproval;

    @Column(nullable = false)
    private Boolean active;

    // =========================================================
    // NEW FIELDS FOR ADVANCED LEAVE WORKFLOW
    // =========================================================

    @Column(nullable = false)
    private Boolean allowsHalfDay;

    @Enumerated(EnumType.STRING)
    private GenderRestriction genderRestriction;

    // =========================================================

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {

        LocalDateTime now = LocalDateTime.now();

        this.createdAt = now;
        this.updatedAt = now;

        if (this.active == null) {
            this.active = true;
        }

        if (this.defaultBalance == null) {
            this.defaultBalance = BigDecimal.ZERO;
        }

        if (this.monthlyIncrement == null) {
            this.monthlyIncrement = BigDecimal.ZERO;
        }

        if (this.yearlyAllowance == null) {
            this.yearlyAllowance = BigDecimal.ZERO;
        }

        if (this.maxBalance == null) {
            this.maxBalance = BigDecimal.ZERO;
        }

        if (this.carryOverEnabled == null) {
            this.carryOverEnabled = false;
        }

        if (this.requiresJustification == null) {
            this.requiresJustification = false;
        }

        if (this.requiresApproval == null) {
            this.requiresApproval = true;
        }

        if (this.allowsHalfDay == null) {
            this.allowsHalfDay = false;
        }
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
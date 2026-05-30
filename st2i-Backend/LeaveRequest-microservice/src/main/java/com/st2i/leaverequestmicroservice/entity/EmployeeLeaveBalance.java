package com.st2i.leaverequestmicroservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "employee_leave_balance",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_employee_leave_type_year",
                        columnNames = {"id_employee", "id_leave_type", "year"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeLeaveBalance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_balance")
    private Long idBalance;

    @Column(name = "id_employee", nullable = false)
    private Long idEmployee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_leave_type", nullable = false)
    private LeaveType leaveType;

    @Column(nullable = false)
    private Integer year;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal currentBalance;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal usedBalance;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal remainingBalance;

    @Column(nullable = false)
    private Boolean active;


    private LocalDate firstAccrualDate;


    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {

        LocalDateTime now = LocalDateTime.now();

        this.createdAt = now;
        this.updatedAt = now;

        if (this.currentBalance == null) {
            this.currentBalance = BigDecimal.ZERO;
        }

        if (this.usedBalance == null) {
            this.usedBalance = BigDecimal.ZERO;
        }

        if (this.remainingBalance == null) {
            this.remainingBalance = BigDecimal.ZERO;
        }

        if (this.active == null) {
            this.active = true;
        }
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
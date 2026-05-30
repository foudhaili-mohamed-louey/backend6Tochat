package com.st2i.usersrolesmicroservice.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "profession",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = "code")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Profession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idProfession;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 100)
    private String code;

    // Logical reference to department-microservice, no JPA relation
    @Column(name = "id_department", nullable = false)
    private Long idDepartment;

    // true = special visual profession per department
    // Example: Chef Département SI, Directeur Général
    // false = normal selectable profession for users
    @Builder.Default
    @Column(name = "unique_by_department", nullable = false)
    private Boolean uniqueByDepartment = false;

    @Builder.Default
    @Column(nullable = false)
    private Boolean active = true;

    @Column(updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        if (this.active == null) {
            this.active = true;
        }

        if (this.uniqueByDepartment == null) {
            this.uniqueByDepartment = false;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();

        if (this.uniqueByDepartment == null) {
            this.uniqueByDepartment = false;
        }
    }
}
package com.st2i.usersrolesmicroservice.repository;

import com.st2i.usersrolesmicroservice.entity.Profession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface ProfessionRepository extends JpaRepository<Profession, Long>,
        JpaSpecificationExecutor<Profession> {

    Optional<Profession> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdProfessionNot(
            String code,
            Long idProfession
    );

    // Used for profession dropdowns in users
    List<Profession> findByIdDepartmentAndActiveTrue(
            Long idDepartment
    );

    // Only selectable professions for users
    List<Profession> findByIdDepartmentAndActiveTrueAndUniqueByDepartmentFalse(
            Long idDepartment
    );

    // Validation for special profession uniqueness
    boolean existsByIdDepartmentAndUniqueByDepartmentTrue(
            Long idDepartment
    );

    // Validation during update
    boolean existsByIdDepartmentAndUniqueByDepartmentTrueAndIdProfessionNot(
            Long idDepartment,
            Long idProfession
    );
}
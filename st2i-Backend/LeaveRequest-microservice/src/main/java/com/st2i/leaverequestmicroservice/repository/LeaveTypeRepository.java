package com.st2i.leaverequestmicroservice.repository;

import com.st2i.leaverequestmicroservice.entity.LeaveType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface LeaveTypeRepository extends JpaRepository<LeaveType, Long>, JpaSpecificationExecutor<LeaveType> {

    boolean existsByCodeIgnoreCaseAndActiveTrue(String code);

    Optional<LeaveType> findByIdLeaveTypeAndActiveTrue(Long idLeaveType);

    Optional<LeaveType> findByCodeIgnoreCaseAndActiveTrue(String code);

    List<LeaveType> findByActiveTrue();
}
package com.st2i.leaverequestmicroservice.repository;

import com.st2i.leaverequestmicroservice.entity.LeaveRequestEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LeaveRequestEventRepository extends JpaRepository<LeaveRequestEvent, Long> {

    List<LeaveRequestEvent> findByLeaveRequest_IdLeaveRequestOrderByCreatedAtAsc(Long idLeaveRequest);
}
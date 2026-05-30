package com.st2i.leaverequestmicroservice.service.workflow;

import com.st2i.leaverequestmicroservice.entity.LeaveRequest;

public interface LeaveWorkflowService {

    void resolveApprovers(LeaveRequest leaveRequest);

    void processEscalations();
    void escalateToHr(LeaveRequest leaveRequest);
}
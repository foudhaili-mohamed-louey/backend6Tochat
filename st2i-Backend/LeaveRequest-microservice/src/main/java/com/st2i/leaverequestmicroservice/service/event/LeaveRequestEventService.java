package com.st2i.leaverequestmicroservice.service.event;

import com.st2i.leaverequestmicroservice.entity.LeaveRequest;
import com.st2i.leaverequestmicroservice.enums.LeaveRequestEventType;

public interface LeaveRequestEventService {

    void logEvent(
            LeaveRequest leaveRequest,
            LeaveRequestEventType eventType,
            String message
    );
}
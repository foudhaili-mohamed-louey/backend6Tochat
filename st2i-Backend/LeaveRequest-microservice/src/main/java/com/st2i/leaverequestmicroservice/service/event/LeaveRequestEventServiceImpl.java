package com.st2i.leaverequestmicroservice.service.event;

import com.st2i.leaverequestmicroservice.entity.LeaveRequest;
import com.st2i.leaverequestmicroservice.entity.LeaveRequestEvent;
import com.st2i.leaverequestmicroservice.enums.LeaveRequestEventType;
import com.st2i.leaverequestmicroservice.repository.LeaveRequestEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class LeaveRequestEventServiceImpl implements LeaveRequestEventService {

    private final LeaveRequestEventRepository eventRepository;

    @Override
    public void logEvent(
            LeaveRequest leaveRequest,
            LeaveRequestEventType eventType,
            String message
    ) {
        if (leaveRequest == null || eventType == null) {
            return;
        }

        LeaveRequestEvent event = LeaveRequestEvent.builder()
                .leaveRequest(leaveRequest)
                .eventType(eventType)
                .message(message)
                .build();

        eventRepository.save(event);
    }
}
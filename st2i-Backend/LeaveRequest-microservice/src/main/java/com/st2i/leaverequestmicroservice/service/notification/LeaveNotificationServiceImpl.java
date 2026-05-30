package com.st2i.leaverequestmicroservice.service.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class LeaveNotificationServiceImpl implements LeaveNotificationService {

    @Override
    public void notifyUser(
            Long userId,
            String title,
            String message
    ) {
        if (userId == null) {
            return;
        }

        // Later: replace this with WebSocket/SimpMessagingTemplate.
        log.info(
                "[LEAVE_NOTIFICATION] userId={} | title={} | message={}",
                userId,
                title,
                message
        );
    }
}
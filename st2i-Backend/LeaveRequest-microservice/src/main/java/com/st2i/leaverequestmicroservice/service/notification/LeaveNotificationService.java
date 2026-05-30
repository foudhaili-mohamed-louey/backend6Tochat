package com.st2i.leaverequestmicroservice.service.notification;

public interface LeaveNotificationService {

    void notifyUser(
            Long userId,
            String title,
            String message
    );
}
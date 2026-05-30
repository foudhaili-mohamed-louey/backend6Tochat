package com.st2i.leaverequestmicroservice.enums;

public enum LeaveRequestEventType {
    CREATED,
    APPROVER_ADDED,
    APPROVED_BY_USER,
    REJECTED_BY_USER,
    ESCALATED_TO_HR,
    FINAL_APPROVED,
    FINAL_REJECTED,
    CANCELLED
}
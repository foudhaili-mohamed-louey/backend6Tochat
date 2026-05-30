package com.st2i.leaverequestmicroservice.mapper.leaverequest;

import com.st2i.leaverequestmicroservice.dto.leaverequest.LeaveRequestResponseDTO;
import com.st2i.leaverequestmicroservice.entity.LeaveRequest;

public class LeaveRequestMapper {

    private LeaveRequestMapper() {
    }

    public static LeaveRequestResponseDTO toResponseDTO(LeaveRequest leaveRequest) {

        if (leaveRequest == null) {
            return null;
        }

        return LeaveRequestResponseDTO.builder()
                .idLeaveRequest(leaveRequest.getIdLeaveRequest())
                .idRequester(leaveRequest.getIdRequester())
                .idDepartment(leaveRequest.getIdDepartment())

                .idLeaveType(
                        leaveRequest.getLeaveType() != null
                                ? leaveRequest.getLeaveType().getIdLeaveType()
                                : null
                )

                .leaveTypeName(
                        leaveRequest.getLeaveType() != null
                                ? leaveRequest.getLeaveType().getName()
                                : null
                )

                .startDate(leaveRequest.getStartDate())
                .endDate(leaveRequest.getEndDate())
                .numberOfDays(leaveRequest.getNumberOfDays())
                .reason(leaveRequest.getReason())
                .justificationFileUrl(leaveRequest.getJustificationFileUrl())

                .status(leaveRequest.getStatus())
                .currentStep(leaveRequest.getCurrentStep())

                .isHalfDay(leaveRequest.getIsHalfDay())
                .halfDayPeriod(leaveRequest.getHalfDayPeriod())
                .createdAt(leaveRequest.getCreatedAt())
                .updatedAt(leaveRequest.getUpdatedAt())
                .finalDecisionAt(leaveRequest.getFinalDecisionAt())

                .build();
    }
}
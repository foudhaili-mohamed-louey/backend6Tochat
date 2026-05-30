package com.st2i.leaverequestmicroservice.dto.leaverequest;

import com.st2i.leaverequestmicroservice.enums.HalfDayPeriod;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveRequestUpdateDTO {

    private Long idLeaveType;

    private LocalDate startDate;

    private LocalDate endDate;

    private String reason;

    private String justificationFileUrl;


    private Boolean isHalfDay;

    private HalfDayPeriod halfDayPeriod;
}
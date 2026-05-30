package com.st2i.leaverequestmicroservice.dto.leavetype;

import com.st2i.leaverequestmicroservice.enums.LeaveIncrementMode;
import com.st2i.leaverequestmicroservice.enums.LeaveUnit;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveTypeSearchDTO {

    private String keyword;

    private LeaveUnit unit;

    private LeaveIncrementMode incrementMode;

    private Boolean active;
}
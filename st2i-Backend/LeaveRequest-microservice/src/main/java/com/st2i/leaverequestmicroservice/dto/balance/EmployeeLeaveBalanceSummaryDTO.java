package com.st2i.leaverequestmicroservice.dto.balance;

import com.st2i.leaverequestmicroservice.dto.client.UserMapperResponseDTO;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeLeaveBalanceSummaryDTO {

    private Long idEmployee;

    private UserMapperResponseDTO employee;

    private Integer year;

    private Long totalLeaveTypes;

    private Boolean active;
}
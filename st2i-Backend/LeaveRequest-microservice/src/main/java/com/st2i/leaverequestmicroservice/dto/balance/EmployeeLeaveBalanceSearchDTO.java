package com.st2i.leaverequestmicroservice.dto.balance;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeLeaveBalanceSearchDTO {

    private Long idEmployee;

    private List<Long> idEmployees;

    private Long idLeaveType;

    private Integer year;

    private Boolean active;

    private String keyword;

    private Long departmentId;
}
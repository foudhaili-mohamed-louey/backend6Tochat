package com.st2i.leaverequestmicroservice.dto.balance;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InitUserLeaveBalanceDTO {

    private Long userId;

    private String keycloakId;

    private String sex;

    private LocalDate hireDate;
}
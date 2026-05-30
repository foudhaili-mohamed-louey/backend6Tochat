package com.st2i.usersrolesmicroservice.DTO.leaveDTO;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveInitUserBalanceDTO {

    private Long userId;

    private String keycloakId;

    private String sex;

    private LocalDate hireDate;
}
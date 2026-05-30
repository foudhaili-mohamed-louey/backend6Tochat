package com.st2i.leaverequestmicroservice.client.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeamMemberDTO {

    private Long idTeamMember;

    private Long idUser;

    private Long idSupervisor;

    private Long idTeam;

    private String teamStatus;
    // FREE or ASSIGNED

    private String projectStatus;
    // DRAFT READY RUNNING ON_HOLD ENDED CANCELLED
}
package com.st2i.leaverequestmicroservice.dto.client;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeamSummaryDTO {

    private Long teamId;
    private String teamStatus;
    private String projectStatus;
    private List<TeamMemberSummaryDTO> members;
}
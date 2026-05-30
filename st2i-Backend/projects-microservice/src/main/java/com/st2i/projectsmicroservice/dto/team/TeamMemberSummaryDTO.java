package com.st2i.projectsmicroservice.dto.team;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeamMemberSummaryDTO {

    private Long memberId;

    private String userId;

    private String supervisorId;
}
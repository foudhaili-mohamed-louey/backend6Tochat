package com.st2i.leaverequestmicroservice.dto.client;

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
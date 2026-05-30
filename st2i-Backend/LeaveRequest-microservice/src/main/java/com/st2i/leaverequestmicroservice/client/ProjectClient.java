package com.st2i.leaverequestmicroservice.client;

import com.st2i.leaverequestmicroservice.dto.client.TeamSummaryDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "projects-microservice")
public interface ProjectClient {

    @GetMapping("/api/teams/member/{userId}")
    List<TeamSummaryDTO> getTeamsByMemberId(@PathVariable("userId") String userId);
}
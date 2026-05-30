package com.st2i.leaverequestmicroservice.client;

import com.st2i.leaverequestmicroservice.dto.client.UserMapperResponseDTO;
import com.st2i.leaverequestmicroservice.dto.client.UserSearchCriteriaDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "users-roles-service")
public interface UserClient {

    @GetMapping("/api/users/mapper/{id}")
    UserMapperResponseDTO getUserByMapperId(
            @PathVariable("id") Long id
    );

    @GetMapping("/api/users/mapper/keycloak/{keycloakId}")
    UserMapperResponseDTO getUserByKeycloakId(
            @PathVariable("keycloakId") String keycloakId
    );

    @GetMapping("/api/users/mapper/by-department/{departmentId}")
    List<UserMapperResponseDTO> getUsersByDepartment(
            @PathVariable("departmentId") Long departmentId
    );

    @PostMapping("/api/users/mapper/batch")
    List<UserMapperResponseDTO> getUsersByMapperIds(
            @RequestBody List<Long> ids
    );

    @PostMapping("/api/users/search")
    Page<UserMapperResponseDTO> searchUsers(
            @RequestBody UserSearchCriteriaDTO criteria,
            @RequestParam("page") int page,
            @RequestParam("size") int size
    );
}
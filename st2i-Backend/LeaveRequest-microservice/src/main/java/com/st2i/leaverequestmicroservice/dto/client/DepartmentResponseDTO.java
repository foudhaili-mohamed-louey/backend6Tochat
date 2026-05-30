package com.st2i.leaverequestmicroservice.dto.client;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DepartmentResponseDTO {

    private Long id;

    private String name;

    private String code;

    private String description;

    private String location;

    private String phoneNumber;

    private String email;

    private String chefKeycloakId;

    private String type;

    private Boolean active;
}
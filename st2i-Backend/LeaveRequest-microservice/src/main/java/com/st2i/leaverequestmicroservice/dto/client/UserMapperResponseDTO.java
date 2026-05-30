package com.st2i.leaverequestmicroservice.dto.client;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserMapperResponseDTO {

    private Long id;

    private String keycloakId;

    private String username;

    private String firstName;

    private String lastName;

    private String email;

    private String photoUrl;

    private String profession;

    private String phone;

    private String sex;

    private LocalDate hireDate;

    private Boolean isActive;

    private Long roleMetadataId;

    private String roleName;

    private Integer roleLevel;

    private Long departmentId;

    private String departmentName;

    private String departmentCode;

    public String getFullName() {
        String first = firstName != null ? firstName : "";
        String last = lastName != null ? lastName : "";
        return (first + " " + last).trim();
    }
}
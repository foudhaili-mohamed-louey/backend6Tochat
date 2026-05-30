package com.st2i.usersrolesmicroservice.DTO.professionDTO;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProfessionResponseDTO {

    private Long idProfession;
    private String name;
    private String code;

    private Long idDepartment;
    private String departmentName;
    private String departmentCode;
    private String departmentType;

    private Boolean uniqueByDepartment;

    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
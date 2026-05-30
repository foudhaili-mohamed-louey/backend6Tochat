package com.st2i.usersrolesmicroservice.DTO.professionDTO;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProfessionSearchCriteria {

    private String name;

    private String code;

    private Long idDepartment;

    private Boolean uniqueByDepartment;

    private Boolean active;
}
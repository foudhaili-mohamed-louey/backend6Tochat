package com.st2i.usersrolesmicroservice.DTO.professionDTO;

import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProfessionUpdateDTO {

    @Size(max = 100)
    private String name;

    @Size(max = 100)
    private String code;

    private Long idDepartment;

    private Boolean uniqueByDepartment;
}
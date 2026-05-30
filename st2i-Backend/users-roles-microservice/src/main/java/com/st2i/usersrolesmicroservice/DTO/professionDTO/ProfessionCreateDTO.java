package com.st2i.usersrolesmicroservice.DTO.professionDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProfessionCreateDTO {

    @NotBlank(message = "Profession name is required")
    @Size(max = 100)
    private String name;

    @NotBlank(message = "Profession code is required")
    @Size(max = 100)
    private String code;

    @NotNull(message = "Department is required")
    private Long idDepartment;

    private Boolean uniqueByDepartment;
}
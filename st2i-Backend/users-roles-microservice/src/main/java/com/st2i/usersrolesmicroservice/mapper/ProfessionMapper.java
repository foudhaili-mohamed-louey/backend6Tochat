package com.st2i.usersrolesmicroservice.mapper;

import com.st2i.usersrolesmicroservice.DTO.departmentDTO.DepartmentResponseDTO;
import com.st2i.usersrolesmicroservice.DTO.professionDTO.ProfessionCreateDTO;
import com.st2i.usersrolesmicroservice.DTO.professionDTO.ProfessionResponseDTO;
import com.st2i.usersrolesmicroservice.DTO.professionDTO.ProfessionUpdateDTO;
import com.st2i.usersrolesmicroservice.entity.Profession;
import org.springframework.stereotype.Component;

@Component
public class ProfessionMapper {

    public Profession toEntity(ProfessionCreateDTO dto) {
        return Profession.builder()
                .name(dto.getName())
                .code(normalizeCode(dto.getCode()))
                .idDepartment(dto.getIdDepartment())
                .uniqueByDepartment(
                        dto.getUniqueByDepartment() != null
                                ? dto.getUniqueByDepartment()
                                : false
                )
                .active(true)
                .build();
    }

    public ProfessionResponseDTO toDTO(Profession profession) {
        return toDTO(profession, null);
    }

    public ProfessionResponseDTO toDTO(
            Profession profession,
            DepartmentResponseDTO department
    ) {
        return ProfessionResponseDTO.builder()
                .idProfession(profession.getIdProfession())
                .name(profession.getName())
                .code(profession.getCode())

                .idDepartment(profession.getIdDepartment())

                .departmentName(
                        department != null ? department.getName() : null
                )

                .departmentCode(
                        department != null ? department.getCode() : null
                )

                .departmentType(
                        department != null ? department.getType() : null
                )

                .uniqueByDepartment(
                        profession.getUniqueByDepartment()
                )

                .active(profession.getActive())

                .createdAt(profession.getCreatedAt())
                .updatedAt(profession.getUpdatedAt())

                .build();
    }

    public void updateEntity(
            ProfessionUpdateDTO dto,
            Profession profession
    ) {

        if (dto.getName() != null) {
            profession.setName(dto.getName());
        }

        if (dto.getCode() != null) {
            profession.setCode(normalizeCode(dto.getCode()));
        }

        if (dto.getIdDepartment() != null) {
            profession.setIdDepartment(dto.getIdDepartment());
        }

        if (dto.getUniqueByDepartment() != null) {
            profession.setUniqueByDepartment(
                    dto.getUniqueByDepartment()
            );
        }
    }

    private String normalizeCode(String code) {
        if (code == null) {
            return null;
        }

        return code
                .trim()
                .toUpperCase()
                .replace(" ", "_");
    }
}
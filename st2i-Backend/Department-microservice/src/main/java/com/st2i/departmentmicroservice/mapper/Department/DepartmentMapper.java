package com.st2i.departmentmicroservice.mapper.Department;

import com.st2i.departmentmicroservice.dto.Department.CreateDepartmentRequestDTO;
import com.st2i.departmentmicroservice.dto.Department.DepartmentResponseDTO;
import com.st2i.departmentmicroservice.dto.Department.UpdateDepartmentDTO;
import com.st2i.departmentmicroservice.dto.feign.UserMapperResponseDTO;
import com.st2i.departmentmicroservice.entity.Department;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DepartmentMapper {

    public Department toEntity(CreateDepartmentRequestDTO dto) {
        return Department.builder()
                .name(dto.getName())
                .code(dto.getCode())
                .description(dto.getDescription())
                .location(dto.getLocation())
                .phoneNumber(dto.getPhoneNumber())
                .email(dto.getEmail())
                .type(dto.getType())
                .chefKeycloakId(normalize(dto.getChefKeycloakId()))
                .active(true)
                .build();
    }

    public DepartmentResponseDTO toDTO(Department d) {
        return toDTO(d, null, null);
    }

    public DepartmentResponseDTO toDTO(Department d, List<UserMapperResponseDTO> users) {
        return toDTO(d, users, null);
    }

    public DepartmentResponseDTO toDTO(
            Department d,
            List<UserMapperResponseDTO> users,
            UserMapperResponseDTO chefDepartment
    ) {
        return DepartmentResponseDTO.builder()
                .id(d.getId())
                .name(d.getName())
                .code(d.getCode())
                .description(d.getDescription())
                .location(d.getLocation())
                .phoneNumber(d.getPhoneNumber())
                .email(d.getEmail())
                .type(d.getType())
                .chefKeycloakId(d.getChefKeycloakId())
                .chefDepartment(chefDepartment)
                .active(d.isActive())
                .createdAt(d.getCreatedAt())
                .updatedAt(d.getUpdatedAt())
                .users(users)
                .build();
    }

    public void updateEntity(UpdateDepartmentDTO dto, Department d) {
        if (dto.getName() != null) d.setName(dto.getName());
        if (dto.getDescription() != null) d.setDescription(dto.getDescription());
        if (dto.getLocation() != null) d.setLocation(dto.getLocation());
        if (dto.getPhoneNumber() != null) d.setPhoneNumber(dto.getPhoneNumber());
        if (dto.getEmail() != null) d.setEmail(dto.getEmail());
        d.setChefKeycloakId(normalize(dto.getChefKeycloakId()));
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
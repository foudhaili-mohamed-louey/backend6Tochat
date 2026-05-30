package com.st2i.leaverequestmicroservice.mapper.leavetype;

import com.st2i.leaverequestmicroservice.dto.leavetype.LeaveTypeRequestDTO;
import com.st2i.leaverequestmicroservice.dto.leavetype.LeaveTypeResponseDTO;
import com.st2i.leaverequestmicroservice.entity.LeaveType;

public class LeaveTypeMapper {

    private LeaveTypeMapper() {
    }

    public static LeaveType toEntity(LeaveTypeRequestDTO dto) {
        if (dto == null) return null;

        return LeaveType.builder()
                .code(dto.getCode())
                .name(dto.getName())
                .description(dto.getDescription())
                .unit(dto.getUnit())
                .incrementMode(dto.getIncrementMode())
                .defaultBalance(dto.getDefaultBalance())
                .monthlyIncrement(dto.getMonthlyIncrement())
                .yearlyAllowance(dto.getYearlyAllowance())
                .maxBalance(dto.getMaxBalance())
                .carryOverEnabled(dto.getCarryOverEnabled())
                .requiresJustification(dto.getRequiresJustification())
                .requiresApproval(dto.getRequiresApproval())
                .allowsHalfDay(dto.getAllowsHalfDay())
                .genderRestriction(dto.getGenderRestriction())
                .active(true)
                .build();
    }

    public static LeaveTypeResponseDTO toResponseDTO(LeaveType entity) {
        if (entity == null) return null;

        return LeaveTypeResponseDTO.builder()
                .idLeaveType(entity.getIdLeaveType())
                .code(entity.getCode())
                .name(entity.getName())
                .description(entity.getDescription())
                .unit(entity.getUnit())
                .incrementMode(entity.getIncrementMode())
                .defaultBalance(entity.getDefaultBalance())
                .monthlyIncrement(entity.getMonthlyIncrement())
                .yearlyAllowance(entity.getYearlyAllowance())
                .maxBalance(entity.getMaxBalance())
                .carryOverEnabled(entity.getCarryOverEnabled())
                .requiresJustification(entity.getRequiresJustification())
                .requiresApproval(entity.getRequiresApproval())
                .allowsHalfDay(entity.getAllowsHalfDay())
                .genderRestriction(entity.getGenderRestriction())
                .active(entity.getActive())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public static void updateEntityFromDTO(LeaveType entity, LeaveTypeRequestDTO dto) {
        if (entity == null || dto == null) return;

        entity.setCode(dto.getCode());
        entity.setName(dto.getName());
        entity.setDescription(dto.getDescription());
        entity.setUnit(dto.getUnit());
        entity.setIncrementMode(dto.getIncrementMode());
        entity.setDefaultBalance(dto.getDefaultBalance());
        entity.setMonthlyIncrement(dto.getMonthlyIncrement());
        entity.setYearlyAllowance(dto.getYearlyAllowance());
        entity.setMaxBalance(dto.getMaxBalance());
        entity.setCarryOverEnabled(dto.getCarryOverEnabled());
        entity.setRequiresJustification(dto.getRequiresJustification());
        entity.setRequiresApproval(dto.getRequiresApproval());
        entity.setAllowsHalfDay(dto.getAllowsHalfDay());
        entity.setGenderRestriction(dto.getGenderRestriction());
    }
}
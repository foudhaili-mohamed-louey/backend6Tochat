package com.st2i.leaverequestmicroservice.service.leavetype;

import com.st2i.leaverequestmicroservice.dto.leavetype.LeaveTypeRequestDTO;
import com.st2i.leaverequestmicroservice.dto.leavetype.LeaveTypeResponseDTO;
import com.st2i.leaverequestmicroservice.dto.leavetype.LeaveTypeSearchDTO;
import com.st2i.leaverequestmicroservice.entity.LeaveType;
import com.st2i.leaverequestmicroservice.exception.BusinessException;
import com.st2i.leaverequestmicroservice.exception.ResourceNotFoundException;
import com.st2i.leaverequestmicroservice.mapper.leavetype.LeaveTypeMapper;
import com.st2i.leaverequestmicroservice.repository.LeaveTypeRepository;
import com.st2i.leaverequestmicroservice.specification.LeaveTypeSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class LeaveTypeServiceImpl implements LeaveTypeService {

    private final LeaveTypeRepository leaveTypeRepository;

    @Override
    public LeaveTypeResponseDTO create(LeaveTypeRequestDTO requestDTO) {
        if (leaveTypeRepository.existsByCodeIgnoreCaseAndActiveTrue(requestDTO.getCode())) {
            throw new BusinessException("Active leave type with this code already exists");
        }

        LeaveType leaveType = LeaveTypeMapper.toEntity(requestDTO);
        LeaveType saved = leaveTypeRepository.save(leaveType);

        return LeaveTypeMapper.toResponseDTO(saved);
    }

    @Override
    public LeaveTypeResponseDTO update(Long id, LeaveTypeRequestDTO requestDTO) {
        LeaveType leaveType = leaveTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave type not found"));

        if (!leaveType.getCode().equalsIgnoreCase(requestDTO.getCode())
                && leaveTypeRepository.existsByCodeIgnoreCaseAndActiveTrue(requestDTO.getCode())) {
            throw new BusinessException("Active leave type with this code already exists");
        }

        LeaveTypeMapper.updateEntityFromDTO(leaveType, requestDTO);

        LeaveType updated = leaveTypeRepository.save(leaveType);
        return LeaveTypeMapper.toResponseDTO(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public LeaveTypeResponseDTO getById(Long id) {
        LeaveType leaveType = leaveTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave type not found"));

        return LeaveTypeMapper.toResponseDTO(leaveType);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LeaveTypeResponseDTO> search(LeaveTypeSearchDTO searchDTO, Pageable pageable) {
        return leaveTypeRepository.findAll(LeaveTypeSpecification.withFilters(searchDTO), pageable)
                .map(LeaveTypeMapper::toResponseDTO);
    }

    @Override
    public void deactivate(Long id) {
        LeaveType leaveType = leaveTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave type not found"));

        if (Boolean.FALSE.equals(leaveType.getActive())) {
            throw new BusinessException("Leave type is already inactive");
        }

        leaveType.setActive(false);
        leaveTypeRepository.save(leaveType);
    }

    @Override
    public LeaveTypeResponseDTO reactivate(Long id) {
        LeaveType leaveType = leaveTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave type not found"));

        if (Boolean.TRUE.equals(leaveType.getActive())) {
            throw new BusinessException("Leave type is already active");
        }

        leaveType.setActive(true);
        LeaveType saved = leaveTypeRepository.save(leaveType);

        return LeaveTypeMapper.toResponseDTO(saved);
    }
}
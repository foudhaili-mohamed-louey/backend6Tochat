package com.st2i.leaverequestmicroservice.service.leavetype;

import com.st2i.leaverequestmicroservice.dto.leavetype.LeaveTypeRequestDTO;
import com.st2i.leaverequestmicroservice.dto.leavetype.LeaveTypeResponseDTO;
import com.st2i.leaverequestmicroservice.dto.leavetype.LeaveTypeSearchDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface LeaveTypeService {

    LeaveTypeResponseDTO create(LeaveTypeRequestDTO requestDTO);

    LeaveTypeResponseDTO update(Long id, LeaveTypeRequestDTO requestDTO);

    LeaveTypeResponseDTO getById(Long id);

    Page<LeaveTypeResponseDTO> search(LeaveTypeSearchDTO searchDTO, Pageable pageable);

    void deactivate(Long id);

    LeaveTypeResponseDTO reactivate(Long id);
}
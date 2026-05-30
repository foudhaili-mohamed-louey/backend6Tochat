package com.st2i.leaverequestmicroservice.service.leaverequest;

import com.st2i.leaverequestmicroservice.dto.leaverequest.LeaveDecisionDTO;
import com.st2i.leaverequestmicroservice.dto.leaverequest.LeaveRequestCreateDTO;
import com.st2i.leaverequestmicroservice.dto.leaverequest.LeaveRequestResponseDTO;
import com.st2i.leaverequestmicroservice.dto.leaverequest.LeaveRequestSearchDTO;
import com.st2i.leaverequestmicroservice.dto.leaverequest.LeaveRequestUpdateDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface LeaveRequestService {

    LeaveRequestResponseDTO create(LeaveRequestCreateDTO dto);

    LeaveRequestResponseDTO update(Long idLeaveRequest, LeaveRequestUpdateDTO dto);

    LeaveRequestResponseDTO getById(Long idLeaveRequest);

    Page<LeaveRequestResponseDTO> search(
            LeaveRequestSearchDTO searchDTO,
            Pageable pageable
    );

    void cancel(Long idLeaveRequest, Long idRequester);

    LeaveRequestResponseDTO decide(
            Long idLeaveRequest,
            Long approverId,
            LeaveDecisionDTO dto
    );
    Page<LeaveRequestResponseDTO> getPendingApprovals(
            Long approverId,
            Pageable pageable
    );
}
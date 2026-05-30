package com.st2i.leaverequestmicroservice.controller;

import com.st2i.leaverequestmicroservice.dto.leaverequest.LeaveRequestCreateDTO;
import com.st2i.leaverequestmicroservice.dto.leaverequest.LeaveRequestResponseDTO;
import com.st2i.leaverequestmicroservice.dto.leaverequest.LeaveRequestSearchDTO;
import com.st2i.leaverequestmicroservice.dto.leaverequest.LeaveRequestUpdateDTO;
import com.st2i.leaverequestmicroservice.service.leaverequest.LeaveRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;
import com.st2i.leaverequestmicroservice.dto.leaverequest.LeaveDecisionDTO;

@RestController
@RequestMapping("/api/leave-requests")
@RequiredArgsConstructor
public class LeaveRequestController {

    private final LeaveRequestService leaveRequestService;

    @PostMapping
    public LeaveRequestResponseDTO create(
            @Valid @RequestBody LeaveRequestCreateDTO dto
    ) {
        return leaveRequestService.create(dto);
    }

    @PutMapping("/{id}")
    public LeaveRequestResponseDTO update(
            @PathVariable Long id,
            @Valid @RequestBody LeaveRequestUpdateDTO dto
    ) {
        return leaveRequestService.update(id, dto);
    }

    @GetMapping("/{id}")
    public LeaveRequestResponseDTO getById(
            @PathVariable Long id
    ) {
        return leaveRequestService.getById(id);
    }

    @PostMapping("/search")
    public Page<LeaveRequestResponseDTO> search(
            @RequestBody(required = false) LeaveRequestSearchDTO searchDTO,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size
    ) {
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return leaveRequestService.search(searchDTO, pageable);
    }

    @PatchMapping("/{id}/cancel")
    public void cancel(
            @PathVariable Long id,
            @RequestParam Long idRequester
    ) {
        leaveRequestService.cancel(id, idRequester);
    }
    @PostMapping("/{id}/decide")
    public LeaveRequestResponseDTO decide(
            @PathVariable Long id,
            @RequestParam Long approverId,
            @RequestBody LeaveDecisionDTO dto
    ) {
        return leaveRequestService.decide(
                id,
                approverId,
                dto
        );
    }
    @GetMapping("/pending-approvals")
    public Page<LeaveRequestResponseDTO> getPendingApprovals(
            @RequestParam Long approverId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size
    ) {
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return leaveRequestService.getPendingApprovals(approverId, pageable);
    }
}
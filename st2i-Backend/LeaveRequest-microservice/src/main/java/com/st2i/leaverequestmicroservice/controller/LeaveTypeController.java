package com.st2i.leaverequestmicroservice.controller;

import com.st2i.leaverequestmicroservice.dto.leavetype.LeaveTypeRequestDTO;
import com.st2i.leaverequestmicroservice.dto.leavetype.LeaveTypeResponseDTO;
import com.st2i.leaverequestmicroservice.dto.leavetype.LeaveTypeSearchDTO;
import com.st2i.leaverequestmicroservice.service.leavetype.LeaveTypeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/leave-types")
@RequiredArgsConstructor
public class LeaveTypeController {

    private final LeaveTypeService leaveTypeService;

    @PostMapping
    public LeaveTypeResponseDTO create(@Valid @RequestBody LeaveTypeRequestDTO requestDTO) {
        return leaveTypeService.create(requestDTO);
    }

    @PutMapping("/{id}")
    public LeaveTypeResponseDTO update(
            @PathVariable Long id,
            @Valid @RequestBody LeaveTypeRequestDTO requestDTO
    ) {
        return leaveTypeService.update(id, requestDTO);
    }

    @GetMapping("/{id}")
    public LeaveTypeResponseDTO getById(@PathVariable Long id) {
        return leaveTypeService.getById(id);
    }

    // First load + search both use this endpoint
    @PostMapping("/search")
    public Page<LeaveTypeResponseDTO> search(
            @RequestBody(required = false) LeaveTypeSearchDTO searchDTO,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size
    ) {
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return leaveTypeService.search(searchDTO, pageable);
    }

    @PatchMapping("/{id}/deactivate")
    public void deactivate(@PathVariable Long id) {
        leaveTypeService.deactivate(id);
    }

    @PatchMapping("/{id}/reactivate")
    public LeaveTypeResponseDTO reactivate(@PathVariable Long id) {
        return leaveTypeService.reactivate(id);
    }
}
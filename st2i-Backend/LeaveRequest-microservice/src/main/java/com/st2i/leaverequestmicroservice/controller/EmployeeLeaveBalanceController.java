package com.st2i.leaverequestmicroservice.controller;

import com.st2i.leaverequestmicroservice.dto.balance.EmployeeLeaveBalanceRequestDTO;
import com.st2i.leaverequestmicroservice.dto.balance.EmployeeLeaveBalanceResponseDTO;
import com.st2i.leaverequestmicroservice.dto.balance.EmployeeLeaveBalanceSearchDTO;
import com.st2i.leaverequestmicroservice.dto.balance.EmployeeLeaveBalanceUpdateDTO;
import com.st2i.leaverequestmicroservice.service.balance.EmployeeLeaveBalanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;
import com.st2i.leaverequestmicroservice.dto.balance.EmployeeLeaveBalanceSummaryDTO;

@RestController
@RequestMapping("/api/leave-balances")
@RequiredArgsConstructor
public class EmployeeLeaveBalanceController {

    private final EmployeeLeaveBalanceService balanceService;

    @PostMapping
    public EmployeeLeaveBalanceResponseDTO create(
            @Valid @RequestBody EmployeeLeaveBalanceRequestDTO requestDTO
    ) {
        return balanceService.create(requestDTO);
    }

    @PutMapping("/{id}")
    public EmployeeLeaveBalanceResponseDTO update(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeLeaveBalanceUpdateDTO updateDTO
    ) {
        return balanceService.update(id, updateDTO);
    }

    @GetMapping("/{id}")
    public EmployeeLeaveBalanceResponseDTO getById(@PathVariable Long id) {
        return balanceService.getById(id);
    }

    @PostMapping("/search")
    public Page<EmployeeLeaveBalanceResponseDTO> search(
            @RequestBody(required = false) EmployeeLeaveBalanceSearchDTO searchDTO,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size
    ) {
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return balanceService.search(searchDTO, pageable);
    }

    @PatchMapping("/{id}/deactivate")
    public void deactivate(@PathVariable Long id) {
        balanceService.deactivate(id);
    }

    @PatchMapping("/{id}/reactivate")
    public EmployeeLeaveBalanceResponseDTO reactivate(@PathVariable Long id) {
        return balanceService.reactivate(id);
    }
    @PostMapping("/employees-summary")
    public Page<EmployeeLeaveBalanceSummaryDTO> searchEmployeeSummaries(
            @RequestBody(required = false) EmployeeLeaveBalanceSearchDTO searchDTO,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size
    ) {
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.ASC, "idEmployee")
        );

        return balanceService.searchEmployeeSummaries(searchDTO, pageable);
    }
}
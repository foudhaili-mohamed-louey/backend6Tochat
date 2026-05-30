package com.st2i.leaverequestmicroservice.controller;

import com.st2i.leaverequestmicroservice.dto.balance.InitUserLeaveBalanceDTO;
import com.st2i.leaverequestmicroservice.service.balance.EmployeeLeaveBalanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/leave-balances")
@RequiredArgsConstructor
public class InternalLeaveBalanceController {

    private final EmployeeLeaveBalanceService balanceService;

    @PostMapping("/init-user")
    public void initializeBalancesForNewUser(
            @RequestBody InitUserLeaveBalanceDTO dto
    ) {
        balanceService.initializeBalancesForNewUser(dto);
    }
}
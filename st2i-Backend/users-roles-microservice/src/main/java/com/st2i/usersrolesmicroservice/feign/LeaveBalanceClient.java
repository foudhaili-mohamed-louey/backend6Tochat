package com.st2i.usersrolesmicroservice.feign;

import com.st2i.usersrolesmicroservice.DTO.leaveDTO.LeaveInitUserBalanceDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "LeaveRequest-microservice")
public interface LeaveBalanceClient {

    @PostMapping("/internal/leave-balances/init-user")
    void initializeBalancesForNewUser(@RequestBody LeaveInitUserBalanceDTO dto);
}
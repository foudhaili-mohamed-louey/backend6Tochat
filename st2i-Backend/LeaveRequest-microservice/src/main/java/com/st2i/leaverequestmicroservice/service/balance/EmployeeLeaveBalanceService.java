package com.st2i.leaverequestmicroservice.service.balance;

import com.st2i.leaverequestmicroservice.dto.balance.EmployeeLeaveBalanceRequestDTO;
import com.st2i.leaverequestmicroservice.dto.balance.EmployeeLeaveBalanceResponseDTO;
import com.st2i.leaverequestmicroservice.dto.balance.EmployeeLeaveBalanceSearchDTO;
import com.st2i.leaverequestmicroservice.dto.balance.EmployeeLeaveBalanceSummaryDTO;
import com.st2i.leaverequestmicroservice.dto.balance.EmployeeLeaveBalanceUpdateDTO;
import com.st2i.leaverequestmicroservice.dto.balance.InitUserLeaveBalanceDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface EmployeeLeaveBalanceService {

    EmployeeLeaveBalanceResponseDTO cRreate(EmployeeLeaveBalanceRequestDTO requestDTO);

    EmployeeLeaveBalanceResponseDTO update(Long id, EmployeeLeaveBalanceUpdateDTO updateDTO);

    EmployeeLeaveBalanceResponseDTO getById(Long id);

    Page<EmployeeLeaveBalanceResponseDTO> search(
            EmployeeLeaveBalanceSearchDTO searchDTO,
            Pageable pageable
    );

    Page<EmployeeLeaveBalanceSummaryDTO> searchEmployeeSummaries(
            EmployeeLeaveBalanceSearchDTO searchDTO,
            Pageable pageable
    );

    void deactivate(Long id);

    EmployeeLeaveBalanceResponseDTO reactivate(Long id);

    void initializeBalancesForNewUser(InitUserLeaveBalanceDTO dto);
}
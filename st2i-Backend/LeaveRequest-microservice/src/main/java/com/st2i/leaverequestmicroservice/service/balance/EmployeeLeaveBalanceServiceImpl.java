package com.st2i.leaverequestmicroservice.service.balance;

import com.st2i.leaverequestmicroservice.client.UserClient;
import com.st2i.leaverequestmicroservice.dto.balance.*;
import com.st2i.leaverequestmicroservice.dto.client.UserMapperResponseDTO;
import com.st2i.leaverequestmicroservice.entity.EmployeeLeaveBalance;
import com.st2i.leaverequestmicroservice.entity.LeaveType;
import com.st2i.leaverequestmicroservice.exception.BusinessException;
import com.st2i.leaverequestmicroservice.exception.ResourceNotFoundException;
import com.st2i.leaverequestmicroservice.mapper.balance.EmployeeLeaveBalanceMapper;
import com.st2i.leaverequestmicroservice.repository.EmployeeLeaveBalanceRepository;
import com.st2i.leaverequestmicroservice.repository.LeaveTypeRepository;
import com.st2i.leaverequestmicroservice.specification.EmployeeLeaveBalanceSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.st2i.leaverequestmicroservice.dto.client.UserSearchCriteriaDTO;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.Map;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Transactional
public class EmployeeLeaveBalanceServiceImpl implements EmployeeLeaveBalanceService {

    private final EmployeeLeaveBalanceRepository balanceRepository;
    private final LeaveTypeRepository leaveTypeRepository;
    private final UserClient userClient;

    @Override
    public EmployeeLeaveBalanceResponseDTO create(EmployeeLeaveBalanceRequestDTO requestDTO) {

        LeaveType leaveType = leaveTypeRepository
                .findByIdLeaveTypeAndActiveTrue(requestDTO.getIdLeaveType())
                .orElseThrow(() -> new ResourceNotFoundException("Active leave type not found"));

        UserMapperResponseDTO employee = getEmployeeOrThrow(requestDTO.getIdEmployee());

        if (balanceRepository.existsByIdEmployeeAndLeaveType_IdLeaveTypeAndYearAndActiveTrue(
                requestDTO.getIdEmployee(),
                requestDTO.getIdLeaveType(),
                requestDTO.getYear()
        )) {

            throw new BusinessException(
                    "Active balance already exists for this employee, leave type and year"
            );
        }

        EmployeeLeaveBalance balance =
                EmployeeLeaveBalanceMapper.toEntity(requestDTO, leaveType);



        if (employee.getHireDate() != null
                && leaveType.getIncrementMode() != null
                && leaveType.getIncrementMode().name().equals("MONTHLY")) {

            balance.setFirstAccrualDate(
                    employee.getHireDate().plusMonths(1)
            );
        }

        // =====================================================

        EmployeeLeaveBalance saved = balanceRepository.save(balance);

        return EmployeeLeaveBalanceMapper.toResponseDTO(saved, employee);
    }

    @Override
    public EmployeeLeaveBalanceResponseDTO update(Long id, EmployeeLeaveBalanceUpdateDTO updateDTO) {
        EmployeeLeaveBalance balance = balanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave balance not found"));

        Integer currentYear = java.time.LocalDate.now().getYear();

        if (balance.getYear() == null || !balance.getYear().equals(currentYear)) {
            throw new BusinessException("Only current year leave balance can be updated");
        }

        BigDecimal usedBalance = balance.getUsedBalance() != null
                ? balance.getUsedBalance()
                : BigDecimal.ZERO;

        BigDecimal newCurrentBalance = updateDTO.getCurrentBalance();

        if (newCurrentBalance.compareTo(usedBalance) < 0) {
            throw new BusinessException("Current balance cannot be less than used balance");
        }

        BigDecimal maxBalance = balance.getLeaveType().getMaxBalance();

        if (maxBalance != null && maxBalance.compareTo(BigDecimal.ZERO) > 0
                && newCurrentBalance.compareTo(maxBalance) > 0) {
            throw new BusinessException("Current balance cannot exceed leave type maximum balance");
        }

        balance.setCurrentBalance(newCurrentBalance);
        balance.setRemainingBalance(newCurrentBalance.subtract(usedBalance));

        EmployeeLeaveBalance updated = balanceRepository.save(balance);

        UserMapperResponseDTO employee = getEmployeeSafely(updated.getIdEmployee());

        return EmployeeLeaveBalanceMapper.toResponseDTO(updated, employee);
    }
    @Override
    @Transactional(readOnly = true)
    public EmployeeLeaveBalanceResponseDTO getById(Long id) {
        EmployeeLeaveBalance balance = balanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave balance not found"));

        UserMapperResponseDTO employee = getEmployeeSafely(balance.getIdEmployee());

        return EmployeeLeaveBalanceMapper.toResponseDTO(balance, employee);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EmployeeLeaveBalanceResponseDTO> search(EmployeeLeaveBalanceSearchDTO searchDTO, Pageable pageable) {
        return balanceRepository.findAll(EmployeeLeaveBalanceSpecification.withFilters(searchDTO), pageable)
                .map(balance -> EmployeeLeaveBalanceMapper.toResponseDTO(
                        balance,
                        getEmployeeSafely(balance.getIdEmployee())
                ));
    }

    @Override
    public void deactivate(Long id) {
        EmployeeLeaveBalance balance = balanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave balance not found"));

        if (Boolean.FALSE.equals(balance.getActive())) {
            throw new BusinessException("Leave balance is already inactive");
        }

        balance.setActive(false);
        balanceRepository.save(balance);
    }

    @Override
    public EmployeeLeaveBalanceResponseDTO reactivate(Long id) {
        EmployeeLeaveBalance balance = balanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave balance not found"));

        if (Boolean.TRUE.equals(balance.getActive())) {
            throw new BusinessException("Leave balance is already active");
        }

        if (balanceRepository.existsByIdEmployeeAndLeaveType_IdLeaveTypeAndYearAndActiveTrue(
                balance.getIdEmployee(),
                balance.getLeaveType().getIdLeaveType(),
                balance.getYear()
        )) {
            throw new BusinessException("Another active balance already exists for this employee, leave type and year");
        }

        balance.setActive(true);
        EmployeeLeaveBalance saved = balanceRepository.save(balance);

        UserMapperResponseDTO employee = getEmployeeSafely(saved.getIdEmployee());

        return EmployeeLeaveBalanceMapper.toResponseDTO(saved, employee);
    }

    private UserMapperResponseDTO getEmployeeOrThrow(Long idEmployee) {
        try {
            UserMapperResponseDTO employee = userClient.getUserByMapperId(idEmployee);

            if (employee == null || Boolean.FALSE.equals(employee.getIsActive())) {
                throw new BusinessException("Employee not found or inactive");
            }

            return employee;
        } catch (Exception e) {
            throw new BusinessException("Employee not found or unavailable");
        }
    }

    private UserMapperResponseDTO getEmployeeSafely(Long idEmployee) {

        if (idEmployee == null) {
            return null;
        }

        try {

            System.out.println("Fetching employee with mapper id = " + idEmployee);

            UserMapperResponseDTO employee =
                    userClient.getUserByMapperId(idEmployee);

            System.out.println("Employee fetched successfully = " + employee);

            return employee;

        } catch (Exception e) {

            System.out.println("FAILED TO FETCH EMPLOYEE");
            e.printStackTrace();

            return null;
        }
    }

    @Override
    public void initializeBalancesForNewUser(InitUserLeaveBalanceDTO dto) {

        if (dto == null || dto.getUserId() == null) {
            return;
        }

        Integer currentYear = java.time.LocalDate.now().getYear();

        for (LeaveType leaveType : leaveTypeRepository.findByActiveTrue()) {

            if (!isUserEligibleForLeaveType(dto, leaveType)) {
                continue;
            }

            boolean alreadyExists =
                    balanceRepository.existsByIdEmployeeAndLeaveType_IdLeaveTypeAndYearAndActiveTrue(
                            dto.getUserId(),
                            leaveType.getIdLeaveType(),
                            currentYear
                    );

            if (alreadyExists) {
                continue;
            }

            BigDecimal initialBalance = calculateInitialBalanceForNewUser(leaveType);

            EmployeeLeaveBalance balance = EmployeeLeaveBalance.builder()
                    .idEmployee(dto.getUserId())
                    .leaveType(leaveType)
                    .year(currentYear)
                    .currentBalance(initialBalance)
                    .usedBalance(BigDecimal.ZERO)
                    .remainingBalance(initialBalance)
                    .active(true)
                    .firstAccrualDate(
                            isMonthlyLeaveType(leaveType) && dto.getHireDate() != null
                                    ? dto.getHireDate().plusMonths(1)
                                    : null
                    )
                    .build();

            balanceRepository.save(balance);
        }
    }

    private boolean isUserEligibleForLeaveType(
            InitUserLeaveBalanceDTO dto,
            LeaveType leaveType
    ) {

        if (leaveType.getGenderRestriction() == null) {
            return true;
        }

        if (dto.getSex() == null || dto.getSex().isBlank()) {
            return false;
        }

        return leaveType.getGenderRestriction().name().equalsIgnoreCase(dto.getSex());
    }

    private BigDecimal calculateInitialBalanceForNewUser(LeaveType leaveType) {

        if (leaveType.getIncrementMode() == null) {
            return BigDecimal.ZERO;
        }

        return switch (leaveType.getIncrementMode()) {
            case MONTHLY -> BigDecimal.ZERO;
            case YEARLY -> safeAmount(leaveType.getYearlyAllowance());
            case FIXED -> safeAmount(leaveType.getDefaultBalance());
            case NONE -> BigDecimal.ZERO;
        };
    }

    private boolean isMonthlyLeaveType(LeaveType leaveType) {
        return leaveType.getIncrementMode() != null
                && "MONTHLY".equalsIgnoreCase(leaveType.getIncrementMode().name());
    }

    private BigDecimal safeAmount(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
    @Override
    @Transactional(readOnly = true)
    public Page<EmployeeLeaveBalanceSummaryDTO> searchEmployeeSummaries(
            EmployeeLeaveBalanceSearchDTO searchDTO,
            Pageable pageable
    ) {
        if (searchDTO == null) {
            searchDTO = new EmployeeLeaveBalanceSearchDTO();
        }

        boolean hasUserFilters =
                (searchDTO.getKeyword() != null && !searchDTO.getKeyword().isBlank())
                        || searchDTO.getDepartmentId() != null;

        if (hasUserFilters) {
            UserSearchCriteriaDTO userCriteria = UserSearchCriteriaDTO.builder()
                    .firstName(searchDTO.getKeyword())
                    .lastName(searchDTO.getKeyword())
                    .departmentId(searchDTO.getDepartmentId())
                    .isActive(true)
                    .build();

            List<Long> userIds = userClient.searchUsers(userCriteria, 0, 1000)
                    .getContent()
                    .stream()
                    .map(UserMapperResponseDTO::getId)
                    .toList();

            if (userIds.isEmpty()) {
                return new PageImpl<>(List.of(), pageable, 0);
            }

            searchDTO.setIdEmployees(userIds);
        }

        if (searchDTO.getYear() == null) {
            searchDTO.setYear(java.time.LocalDate.now().getYear());
        }

        final Integer selectedYear = searchDTO.getYear();

        Page<EmployeeLeaveBalance> page = balanceRepository.findAll(
                EmployeeLeaveBalanceSpecification.withFilters(searchDTO),
                pageable
        );

        List<EmployeeLeaveBalance> balances = page.getContent();

        if (balances.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, 0);
        }

        Map<Long, List<EmployeeLeaveBalance>> grouped = balances.stream()
                .filter(balance -> balance.getIdEmployee() != null)
                .collect(Collectors.groupingBy(EmployeeLeaveBalance::getIdEmployee));

        List<Long> employeeIds = new ArrayList<>(grouped.keySet());

        Map<Long, UserMapperResponseDTO> usersMap = userClient.getUsersByMapperIds(employeeIds)
                .stream()
                .collect(Collectors.toMap(
                        UserMapperResponseDTO::getId,
                        Function.identity(),
                        (a, b) -> a
                ));

        List<EmployeeLeaveBalanceSummaryDTO> content = grouped.entrySet()
                .stream()
                .map(entry -> {
                    Long employeeId = entry.getKey();
                    List<EmployeeLeaveBalance> employeeBalances = entry.getValue();

                    long activeCount = employeeBalances.stream()
                            .filter(balance -> Boolean.TRUE.equals(balance.getActive()))
                            .count();

                    return EmployeeLeaveBalanceSummaryDTO.builder()
                            .idEmployee(employeeId)
                            .employee(usersMap.get(employeeId))
                            .year(selectedYear)
                            .totalLeaveTypes((long) employeeBalances.size())
                            .active(activeCount > 0)
                            .build();
                })
                .sorted(Comparator.comparing(summary ->
                        Optional.ofNullable(summary.getEmployee())
                                .map(UserMapperResponseDTO::getLastName)
                                .orElse("")
                ))
                .toList();

        return new PageImpl<>(content, pageable, grouped.size());
    }
}
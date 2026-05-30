package com.st2i.leaverequestmicroservice.service.leaverequest;

import com.st2i.leaverequestmicroservice.dto.leaverequest.LeaveRequestCreateDTO;
import com.st2i.leaverequestmicroservice.dto.leaverequest.LeaveRequestResponseDTO;
import com.st2i.leaverequestmicroservice.dto.leaverequest.LeaveRequestSearchDTO;
import com.st2i.leaverequestmicroservice.dto.leaverequest.LeaveRequestUpdateDTO;
import com.st2i.leaverequestmicroservice.entity.LeaveRequest;
import com.st2i.leaverequestmicroservice.entity.LeaveType;
import com.st2i.leaverequestmicroservice.enums.LeaveRequestStatus;
import com.st2i.leaverequestmicroservice.enums.LeaveRequestStep;
import com.st2i.leaverequestmicroservice.mapper.leaverequest.LeaveRequestMapper;
import com.st2i.leaverequestmicroservice.repository.LeaveApprovalRepository;
import com.st2i.leaverequestmicroservice.repository.LeaveRequestRepository;
import com.st2i.leaverequestmicroservice.repository.LeaveTypeRepository;
import com.st2i.leaverequestmicroservice.specification.LeaveRequestSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.st2i.leaverequestmicroservice.enums.LeaveRequestEventType;
import com.st2i.leaverequestmicroservice.service.event.LeaveRequestEventService;
import com.st2i.leaverequestmicroservice.service.workflow.LeaveWorkflowService;
import com.st2i.leaverequestmicroservice.dto.leaverequest.LeaveDecisionDTO;
import com.st2i.leaverequestmicroservice.entity.LeaveApproval;
import com.st2i.leaverequestmicroservice.enums.LeaveApprovalDecision;
import com.st2i.leaverequestmicroservice.entity.EmployeeLeaveBalance;
import com.st2i.leaverequestmicroservice.repository.EmployeeLeaveBalanceRepository;
import com.st2i.leaverequestmicroservice.service.notification.LeaveNotificationService;

import java.math.BigDecimal;


import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class LeaveRequestServiceImpl implements LeaveRequestService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveTypeRepository leaveTypeRepository;
    private final LeaveWorkflowService leaveWorkflowService;
    private final LeaveRequestEventService eventService;
    private final LeaveApprovalRepository leaveApprovalRepository;
    private final EmployeeLeaveBalanceRepository balanceRepository;
    private final LeaveNotificationService notificationService;

    @Override
    public LeaveRequestResponseDTO create(LeaveRequestCreateDTO dto) {

        validateDates(dto.getStartDate(), dto.getEndDate());

        validateBefore24Hours(dto.getStartDate());

        LeaveType leaveType = leaveTypeRepository.findById(dto.getIdLeaveType())
                .orElseThrow(() -> new RuntimeException("Leave type not found"));

        validateHalfDayRules(dto, leaveType);
        validateJustification(dto.getJustificationFileUrl(), leaveType);
        validateSufficientBalance(
                dto.getIdRequester(),
                leaveType,
                dto.getStartDate(),
                calculateNumberOfDays(
                        dto.getStartDate(),
                        dto.getEndDate(),
                        dto.getIsHalfDay()
                )
        );

        LeaveRequest leaveRequest = LeaveRequest.builder()
                .idRequester(dto.getIdRequester())
                .idDepartment(dto.getIdDepartment())
                .leaveType(leaveType)

                .startDate(dto.getStartDate())
                .endDate(dto.getEndDate())

                .numberOfDays(
                        calculateNumberOfDays(
                                dto.getStartDate(),
                                dto.getEndDate(),
                                dto.getIsHalfDay()
                        )
                )

                .reason(dto.getReason())
                .justificationFileUrl(dto.getJustificationFileUrl())

                .status(LeaveRequestStatus.PENDING)
                .currentStep(LeaveRequestStep.DEPARTMENT_CHEF)

                .isHalfDay(dto.getIsHalfDay())
                .halfDayPeriod(dto.getHalfDayPeriod())

                .build();
        LeaveRequest saved = leaveRequestRepository.save(leaveRequest);

        eventService.logEvent(
                saved,
                LeaveRequestEventType.CREATED,
                "Leave request created and submitted for approval"
        );

        leaveWorkflowService.resolveApprovers(saved);

        return LeaveRequestMapper.toResponseDTO(saved);
    }

    @Override
    public LeaveRequestResponseDTO update(Long idLeaveRequest, LeaveRequestUpdateDTO dto) {

        LeaveRequest leaveRequest = getEntityById(idLeaveRequest);

        if (leaveRequest.getStatus() != LeaveRequestStatus.PENDING) {
            throw new RuntimeException("Only pending leave requests can be updated");
        }

        validateDates(dto.getStartDate(), dto.getEndDate());

        // =====================================================
        // REQUEST MUST BE DONE AT LEAST 24H BEFORE LEAVE START
        // =====================================================

        validateBefore24Hours(dto.getStartDate());

        LeaveType leaveType = leaveTypeRepository.findById(dto.getIdLeaveType())
                .orElseThrow(() -> new RuntimeException("Leave type not found"));

        validateHalfDayRulesForUpdate(dto, leaveType);
        validateJustification(dto.getJustificationFileUrl(), leaveType);
        validateSufficientBalance(
                leaveRequest.getIdRequester(),
                leaveType,
                dto.getStartDate(),
                calculateNumberOfDays(
                        dto.getStartDate(),
                        dto.getEndDate(),
                        dto.getIsHalfDay()
                )
        );

        leaveRequest.setLeaveType(leaveType);

        leaveRequest.setStartDate(dto.getStartDate());
        leaveRequest.setEndDate(dto.getEndDate());

        leaveRequest.setNumberOfDays(
                calculateNumberOfDays(
                        dto.getStartDate(),
                        dto.getEndDate(),
                        dto.getIsHalfDay()
                )
        );

        leaveRequest.setReason(dto.getReason());
        leaveRequest.setJustificationFileUrl(dto.getJustificationFileUrl());

        leaveRequest.setIsHalfDay(dto.getIsHalfDay());
        leaveRequest.setHalfDayPeriod(dto.getHalfDayPeriod());

        return LeaveRequestMapper.toResponseDTO(
                leaveRequestRepository.save(leaveRequest)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public LeaveRequestResponseDTO getById(Long idLeaveRequest) {
        return LeaveRequestMapper.toResponseDTO(getEntityById(idLeaveRequest));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LeaveRequestResponseDTO> search(
            LeaveRequestSearchDTO searchDTO,
            Pageable pageable
    ) {

        return leaveRequestRepository
                .findAll(LeaveRequestSpecification.withFilters(searchDTO), pageable)
                .map(LeaveRequestMapper::toResponseDTO);
    }

    @Override
    public void cancel(Long idLeaveRequest, Long idRequester) {

        LeaveRequest leaveRequest = getEntityById(idLeaveRequest);

        if (!leaveRequest.getIdRequester().equals(idRequester)) {
            throw new RuntimeException("You can only cancel your own leave request");
        }

        if (leaveRequest.getStatus() != LeaveRequestStatus.PENDING) {
            throw new RuntimeException("Only pending leave requests can be cancelled");
        }

        leaveRequest.setStatus(LeaveRequestStatus.CANCELLED);
        leaveRequest.setCurrentStep(LeaveRequestStep.FINISHED);
        leaveRequest.setFinalDecisionAt(LocalDateTime.now());

        leaveRequestRepository.save(leaveRequest);
    }

    // =========================================================
    // PRIVATE METHODS
    // =========================================================

    private LeaveRequest getEntityById(Long idLeaveRequest) {

        return leaveRequestRepository.findById(idLeaveRequest)
                .orElseThrow(() -> new RuntimeException("Leave request not found"));
    }

    private void validateDates(LocalDate startDate, LocalDate endDate) {

        if (startDate == null || endDate == null) {
            throw new RuntimeException("Start date and end date are required");
        }

        if (startDate.isBefore(LocalDate.now())) {
            throw new RuntimeException("Start date cannot be in the past");
        }

        if (endDate.isBefore(startDate)) {
            throw new RuntimeException("End date cannot be before start date");
        }
    }

    /**
     * Leave request must be submitted
     * at least 24 hours before leave start date.
     */
    private void validateBefore24Hours(LocalDate startDate) {

        LocalDateTime now = LocalDateTime.now();

        LocalDateTime leaveStartDateTime = startDate.atStartOfDay();

        if (now.plusHours(24).isAfter(leaveStartDateTime)) {

            throw new RuntimeException(
                    "Leave request must be submitted at least 24 hours before the leave start date"
            );
        }
    }

    private void validateHalfDayRules(
            LeaveRequestCreateDTO dto,
            LeaveType leaveType
    ) {

        if (Boolean.TRUE.equals(dto.getIsHalfDay())) {

            if (!Boolean.TRUE.equals(leaveType.getAllowsHalfDay())) {

                throw new RuntimeException(
                        "Half-day requests are not allowed for this leave type"
                );
            }

            if (!dto.getStartDate().equals(dto.getEndDate())) {

                throw new RuntimeException(
                        "Half-day leave must be on the same day"
                );
            }

            if (dto.getHalfDayPeriod() == null) {

                throw new RuntimeException(
                        "Half-day period is required"
                );
            }
        }
    }

    private void validateHalfDayRulesForUpdate(
            LeaveRequestUpdateDTO dto,
            LeaveType leaveType
    ) {

        if (Boolean.TRUE.equals(dto.getIsHalfDay())) {

            if (!Boolean.TRUE.equals(leaveType.getAllowsHalfDay())) {

                throw new RuntimeException(
                        "Half-day requests are not allowed for this leave type"
                );
            }

            if (!dto.getStartDate().equals(dto.getEndDate())) {

                throw new RuntimeException(
                        "Half-day leave must be on the same day"
                );
            }

            if (dto.getHalfDayPeriod() == null) {

                throw new RuntimeException(
                        "Half-day period is required"
                );
            }
        }
    }

    private void validateJustification(
            String justificationFileUrl,
            LeaveType leaveType
    ) {

        if (Boolean.TRUE.equals(leaveType.getRequiresJustification())
                && (justificationFileUrl == null || justificationFileUrl.isBlank())) {

            throw new RuntimeException(
                    "Justification document is required for this leave type"
            );
        }
    }

    private BigDecimal calculateNumberOfDays(
            LocalDate startDate,
            LocalDate endDate,
            Boolean isHalfDay
    ) {

        if (Boolean.TRUE.equals(isHalfDay)) {
            return BigDecimal.valueOf(0.5);
        }

        long days = ChronoUnit.DAYS.between(startDate, endDate) + 1;

        return BigDecimal.valueOf(days);
    }

    @Override
    public LeaveRequestResponseDTO decide(Long idLeaveRequest, Long approverId, LeaveDecisionDTO dto) {

        LeaveRequest leaveRequest = getEntityById(idLeaveRequest);

        if (leaveRequest.getStatus() != LeaveRequestStatus.PENDING
                && leaveRequest.getStatus() != LeaveRequestStatus.ESCALATED_TO_HR) {
            throw new RuntimeException("This leave request is already finalized");
        }

        LeaveApproval approval = leaveApprovalRepository
                .findByLeaveRequest_IdLeaveRequestAndIdApprover(idLeaveRequest, approverId)
                .orElseThrow(() -> new RuntimeException("You are not assigned to approve this leave request"));

        if (approval.getDecision() != LeaveApprovalDecision.PENDING) {
            throw new RuntimeException("Decision already submitted");
        }

        approval.setDecision(dto.getDecision());
        approval.setComment(dto.getComment());
        approval.setDecidedAt(LocalDateTime.now());
        leaveApprovalRepository.save(approval);

        eventService.logEvent(
                leaveRequest,
                dto.getDecision() == LeaveApprovalDecision.APPROVED
                        ? LeaveRequestEventType.APPROVED_BY_USER
                        : LeaveRequestEventType.REJECTED_BY_USER,
                dto.getDecision() + " by approver id=" + approverId
        );

        if (Boolean.TRUE.equals(approval.getIsJointVote())
                && !isHrApprovalFlow(leaveRequest)) {

            return processJointVoteDecision(leaveRequest);
        }

        if (dto.getDecision() == LeaveApprovalDecision.REJECTED) {
            finalizeRejected(leaveRequest, "Leave request rejected by approver id=" + approverId);
            return LeaveRequestMapper.toResponseDTO(leaveRequest);
        }

        finalizeApproved(leaveRequest);
        return LeaveRequestMapper.toResponseDTO(leaveRequest);
    }
    private void deductLeaveBalance(LeaveRequest leaveRequest) {

        Integer year = leaveRequest.getStartDate().getYear();

        EmployeeLeaveBalance balance = balanceRepository
                .findByIdEmployeeAndLeaveType_IdLeaveTypeAndYearAndActiveTrue(
                        leaveRequest.getIdRequester(),
                        leaveRequest.getLeaveType().getIdLeaveType(),
                        year
                )
                .orElseThrow(() -> new RuntimeException(
                        "No active leave balance found for this employee, leave type and year"
                ));

        BigDecimal requestedDays = leaveRequest.getNumberOfDays() != null
                ? leaveRequest.getNumberOfDays()
                : BigDecimal.ZERO;

        BigDecimal remainingBalance = balance.getRemainingBalance() != null
                ? balance.getRemainingBalance()
                : BigDecimal.ZERO;

        BigDecimal usedBalance = balance.getUsedBalance() != null
                ? balance.getUsedBalance()
                : BigDecimal.ZERO;

        if (remainingBalance.compareTo(requestedDays) < 0) {
            throw new RuntimeException(
                    "Insufficient leave balance. Requested: "
                            + requestedDays
                            + ", available: "
                            + remainingBalance
            );
        }

        balance.setUsedBalance(usedBalance.add(requestedDays));
        balance.setRemainingBalance(remainingBalance.subtract(requestedDays));

        balanceRepository.save(balance);
    }
    private void validateSufficientBalance(
            Long idRequester,
            LeaveType leaveType,
            LocalDate startDate,
            BigDecimal requestedDays
    ) {

        Integer year = startDate.getYear();

        EmployeeLeaveBalance balance = balanceRepository
                .findByIdEmployeeAndLeaveType_IdLeaveTypeAndYearAndActiveTrue(
                        idRequester,
                        leaveType.getIdLeaveType(),
                        year
                )
                .orElseThrow(() -> new RuntimeException(
                        "No active leave balance found for this employee, leave type and year"
                ));

        BigDecimal remainingBalance = balance.getRemainingBalance() != null
                ? balance.getRemainingBalance()
                : BigDecimal.ZERO;

        if (remainingBalance.compareTo(requestedDays) < 0) {
            throw new RuntimeException(
                    "Insufficient leave balance. Requested: "
                            + requestedDays
                            + ", available: "
                            + remainingBalance
            );
        }
    }
    @Override
    @Transactional(readOnly = true)
    public Page<LeaveRequestResponseDTO> getPendingApprovals(
            Long approverId,
            Pageable pageable
    ) {
        List<LeaveRequestResponseDTO> content = leaveApprovalRepository
                .findByIdApproverAndDecision(
                        approverId,
                        LeaveApprovalDecision.PENDING
                )
                .stream()
                .map(LeaveApproval::getLeaveRequest)
                .filter(leaveRequest ->
                        leaveRequest.getStatus() == LeaveRequestStatus.PENDING
                                || leaveRequest.getStatus() == LeaveRequestStatus.ESCALATED_TO_HR
                )
                .map(LeaveRequestMapper::toResponseDTO)
                .toList();

        return new org.springframework.data.domain.PageImpl<>(
                content,
                pageable,
                content.size()
        );
    }
    private LeaveRequestResponseDTO processJointVoteDecision(LeaveRequest leaveRequest) {

        List<LeaveApproval> approvals =
                leaveApprovalRepository.findByLeaveRequest_IdLeaveRequest(
                        leaveRequest.getIdLeaveRequest()
                );

        List<LeaveApproval> jointApprovals = approvals.stream()
                .filter(approval -> Boolean.TRUE.equals(approval.getIsJointVote()))
                .toList();

        long pending = jointApprovals.stream()
                .filter(approval -> approval.getDecision() == LeaveApprovalDecision.PENDING)
                .count();

        if (pending > 0) {
            return LeaveRequestMapper.toResponseDTO(leaveRequest);
        }

        long approved = jointApprovals.stream()
                .filter(approval -> approval.getDecision() == LeaveApprovalDecision.APPROVED)
                .count();

        long rejected = jointApprovals.stream()
                .filter(approval -> approval.getDecision() == LeaveApprovalDecision.REJECTED)
                .count();

        if (approved > rejected) {
            finalizeApproved(leaveRequest);
            return LeaveRequestMapper.toResponseDTO(leaveRequest);
        }

        if (rejected > approved) {
            finalizeRejected(leaveRequest, "Leave request rejected by joint vote majority");
            return LeaveRequestMapper.toResponseDTO(leaveRequest);
        }

        leaveRequest.setStatus(LeaveRequestStatus.ESCALATED_TO_HR);
        leaveRequestRepository.save(leaveRequest);

        eventService.logEvent(
                leaveRequest,
                LeaveRequestEventType.ESCALATED_TO_HR,
                "Joint vote ended in a tie. Escalated to HR."
        );

        leaveWorkflowService.escalateToHr(leaveRequest);

        notificationService.notifyUser(
                leaveRequest.getIdRequester(),
                "Leave Request Escalated",
                "Your leave request #" + leaveRequest.getIdLeaveRequest()
                        + " has been escalated to HR"
        );

        return LeaveRequestMapper.toResponseDTO(leaveRequest);
    }

    private void finalizeApproved(LeaveRequest leaveRequest) {

        deductLeaveBalance(leaveRequest);

        leaveRequest.setStatus(LeaveRequestStatus.APPROVED);
        leaveRequest.setCurrentStep(LeaveRequestStep.FINISHED);
        leaveRequest.setFinalDecisionAt(LocalDateTime.now());

        leaveRequestRepository.save(leaveRequest);

        eventService.logEvent(
                leaveRequest,
                LeaveRequestEventType.FINAL_APPROVED,
                "Leave request fully approved and balance deducted"
        );

        notificationService.notifyUser(
                leaveRequest.getIdRequester(),
                "Leave Request Approved",
                "Your leave request #" + leaveRequest.getIdLeaveRequest()
                        + " has been approved"
        );
    }

    private void finalizeRejected(LeaveRequest leaveRequest, String message) {

        leaveRequest.setStatus(LeaveRequestStatus.REJECTED);
        leaveRequest.setCurrentStep(LeaveRequestStep.FINISHED);
        leaveRequest.setFinalDecisionAt(LocalDateTime.now());

        leaveRequestRepository.save(leaveRequest);

        eventService.logEvent(
                leaveRequest,
                LeaveRequestEventType.FINAL_REJECTED,
                message
        );

        notificationService.notifyUser(
                leaveRequest.getIdRequester(),
                "Leave Request Rejected",
                "Your leave request #" + leaveRequest.getIdLeaveRequest()
                        + " has been rejected"
        );
    }
    private boolean isHrApprovalFlow(LeaveRequest leaveRequest) {

        return leaveRequest.getStatus() == LeaveRequestStatus.ESCALATED_TO_HR
                || leaveRequest.getCurrentStep() == LeaveRequestStep.HR;
    }
}
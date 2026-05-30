package com.st2i.leaverequestmicroservice.service.workflow;

import com.st2i.leaverequestmicroservice.client.DepartmentClient;
import com.st2i.leaverequestmicroservice.client.ProjectClient;
import com.st2i.leaverequestmicroservice.client.UserClient;
import com.st2i.leaverequestmicroservice.config.LeaveWorkflowProperties;
import com.st2i.leaverequestmicroservice.dto.client.DepartmentResponseDTO;
import com.st2i.leaverequestmicroservice.dto.client.TeamMemberSummaryDTO;
import com.st2i.leaverequestmicroservice.dto.client.TeamSummaryDTO;
import com.st2i.leaverequestmicroservice.dto.client.UserMapperResponseDTO;
import com.st2i.leaverequestmicroservice.entity.LeaveApproval;
import com.st2i.leaverequestmicroservice.entity.LeaveRequest;
import com.st2i.leaverequestmicroservice.enums.ApproverType;
import com.st2i.leaverequestmicroservice.enums.LeaveApprovalDecision;
import com.st2i.leaverequestmicroservice.enums.LeaveRequestEventType;
import com.st2i.leaverequestmicroservice.enums.LeaveRequestStep;
import com.st2i.leaverequestmicroservice.repository.LeaveApprovalRepository;
import com.st2i.leaverequestmicroservice.repository.LeaveRequestRepository;
import com.st2i.leaverequestmicroservice.service.event.LeaveRequestEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.st2i.leaverequestmicroservice.service.notification.LeaveNotificationService;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class LeaveWorkflowServiceImpl implements LeaveWorkflowService {

    private final UserClient userClient;
    private final DepartmentClient departmentClient;
    private final ProjectClient projectClient;
    private final LeaveApprovalRepository approvalRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveRequestEventService eventService;
    private final LeaveWorkflowProperties workflowProperties;
    private final LeaveNotificationService notificationService;

    private static final Set<String> ACTIVE_PROJECT_STATUSES =
            Set.of("READY", "RUNNING", "ON_HOLD");

    @Override
    public void resolveApprovers(LeaveRequest leaveRequest) {

        if (leaveRequest == null || leaveRequest.getIdRequester() == null) {
            return;
        }

        UserMapperResponseDTO requester =
                userClient.getUserByMapperId(leaveRequest.getIdRequester());

        if (requester == null || requester.getDepartmentId() == null) {
            throw new RuntimeException("Requester department not found");
        }

        DepartmentResponseDTO department =
                departmentClient.getDepartmentById(requester.getDepartmentId());

        if (department == null) {
            throw new RuntimeException("Requester department not found");
        }

        boolean requesterIsDepartmentChef =
                department.getChefKeycloakId() != null
                        && department.getChefKeycloakId().equals(requester.getKeycloakId());

        boolean isDgDepartment =
                department.getCode() != null
                        && department.getCode().equalsIgnoreCase(workflowProperties.getDgDepartmentCode());

        if (requesterIsDepartmentChef) {
            if (isDgDepartment) {
                createHrApproval(leaveRequest);
            } else {
                createGeneralDirectorApproval(leaveRequest);
            }
            return;
        }

        if ("SUPPORT".equalsIgnoreCase(department.getType())) {
            createDepartmentChefApproval(leaveRequest, department);
            return;
        }

        if ("OPERATIONAL".equalsIgnoreCase(department.getType())) {
            resolveOperationalWorkflow(leaveRequest, requester, department);
            return;
        }

        createDepartmentChefApproval(leaveRequest, department);
    }

    private void resolveOperationalWorkflow(
            LeaveRequest leaveRequest,
            UserMapperResponseDTO requester,
            DepartmentResponseDTO department
    ) {

        List<TeamSummaryDTO> activeTeams = projectClient
                .getTeamsByMemberId(requester.getKeycloakId())
                .stream()
                .filter(this::isActiveProjectTeam)
                .toList();

        if (activeTeams.isEmpty()) {
            createDepartmentChefApproval(leaveRequest, department);
            return;
        }

        if (activeTeams.size() == 1) {
            resolveSingleTeamWorkflow(leaveRequest, requester, department, activeTeams.get(0));
            return;
        }

        resolveMultipleTeamsWorkflow(leaveRequest, requester, department, activeTeams);
    }

    private void resolveSingleTeamWorkflow(
            LeaveRequest leaveRequest,
            UserMapperResponseDTO requester,
            DepartmentResponseDTO department,
            TeamSummaryDTO team
    ) {

        String teamLeaderKeycloakId = findTeamLeaderKeycloakId(team);

        if (teamLeaderKeycloakId == null || teamLeaderKeycloakId.equals(requester.getKeycloakId())) {
            createDepartmentChefApproval(leaveRequest, department);
            return;
        }

        leaveRequest.setCurrentStep(LeaveRequestStep.TEAM_LEADERS);

        createApproval(
                leaveRequest,
                resolveMapperIdByKeycloakId(teamLeaderKeycloakId),
                ApproverType.TEAM_LEADER,
                true,
                1,
                workflowProperties.getJointDecisionWindowHours()
        );

        createApproval(
                leaveRequest,
                resolveMapperIdByKeycloakId(department.getChefKeycloakId()),
                ApproverType.DEPARTMENT_CHEF,
                true,
                2,
                workflowProperties.getJointDecisionWindowHours()
        );

        leaveRequestRepository.save(leaveRequest);
    }

    private void resolveMultipleTeamsWorkflow(
            LeaveRequest leaveRequest,
            UserMapperResponseDTO requester,
            DepartmentResponseDTO department,
            List<TeamSummaryDTO> activeTeams
    ) {

        leaveRequest.setCurrentStep(LeaveRequestStep.TEAM_LEADERS);

        Set<String> approverKeycloakIds = new LinkedHashSet<>();

        if (department.getChefKeycloakId() != null) {
            approverKeycloakIds.add(department.getChefKeycloakId());
        }

        for (TeamSummaryDTO team : activeTeams) {
            String leaderKeycloakId = findTeamLeaderKeycloakId(team);

            if (leaderKeycloakId != null && !leaderKeycloakId.equals(requester.getKeycloakId())) {
                approverKeycloakIds.add(leaderKeycloakId);
            }
        }

        int voteOrder = 1;

        for (String approverKeycloakId : approverKeycloakIds) {

            ApproverType type = approverKeycloakId.equals(department.getChefKeycloakId())
                    ? ApproverType.DEPARTMENT_CHEF
                    : ApproverType.TEAM_LEADER;

            createApproval(
                    leaveRequest,
                    resolveMapperIdByKeycloakId(approverKeycloakId),
                    type,
                    true,
                    voteOrder++,
                    workflowProperties.getJointDecisionWindowHours()
            );
        }

        leaveRequestRepository.save(leaveRequest);
    }

    private void createGeneralDirectorApproval(LeaveRequest leaveRequest) {

        DepartmentResponseDTO dgDepartment =
                departmentClient.getDepartmentByCode(workflowProperties.getDgDepartmentCode());

        if (dgDepartment == null || dgDepartment.getChefKeycloakId() == null) {
            throw new RuntimeException("General director department chef not configured");
        }

        leaveRequest.setCurrentStep(LeaveRequestStep.GENERAL_DIRECTOR);

        createApproval(
                leaveRequest,
                resolveMapperIdByKeycloakId(dgDepartment.getChefKeycloakId()),
                ApproverType.GENERAL_DIRECTOR,
                false,
                1,
                workflowProperties.getApproverTimeoutHours()
        );

        leaveRequestRepository.save(leaveRequest);
    }

    private void createDepartmentChefApproval(
            LeaveRequest leaveRequest,
            DepartmentResponseDTO department
    ) {

        if (department.getChefKeycloakId() == null) {
            createHrApproval(leaveRequest);
            return;
        }

        leaveRequest.setCurrentStep(LeaveRequestStep.DEPARTMENT_CHEF);

        createApproval(
                leaveRequest,
                resolveMapperIdByKeycloakId(department.getChefKeycloakId()),
                ApproverType.DEPARTMENT_CHEF,
                false,
                1,
                workflowProperties.getApproverTimeoutHours()
        );

        leaveRequestRepository.save(leaveRequest);
    }

    private void createHrApproval(LeaveRequest leaveRequest) {

        DepartmentResponseDTO hrDepartment =
                departmentClient.getDepartmentByCode(workflowProperties.getHrDepartmentCode());

        if (hrDepartment == null || hrDepartment.getChefKeycloakId() == null) {
            throw new RuntimeException("HR department chef not configured");
        }

        leaveRequest.setCurrentStep(LeaveRequestStep.HR);

        createApproval(
                leaveRequest,
                resolveMapperIdByKeycloakId(hrDepartment.getChefKeycloakId()),
                ApproverType.HR,
                false,
                1,
                workflowProperties.getApproverTimeoutHours()
        );

        leaveRequestRepository.save(leaveRequest);
    }

    private void createApproval(
            LeaveRequest leaveRequest,
            Long approverId,
            ApproverType approverType,
            Boolean isJointVote,
            Integer voteOrder,
            Integer timeoutHours
    ) {

        if (approverId == null) {
            return;
        }

        boolean exists = approvalRepository.existsByLeaveRequest_IdLeaveRequestAndIdApprover(
                leaveRequest.getIdLeaveRequest(),
                approverId
        );

        if (exists) {
            return;
        }

        LeaveApproval approval = LeaveApproval.builder()
                .leaveRequest(leaveRequest)
                .idApprover(approverId)
                .approverType(approverType)
                .decision(LeaveApprovalDecision.PENDING)
                .isJointVote(isJointVote)
                .voteOrder(voteOrder)
                .escalationTriggered(false)
                .escalationDeadline(LocalDateTime.now().plusHours(timeoutHours))
                .build();

        approvalRepository.save(approval);

        eventService.logEvent(
                leaveRequest,
                LeaveRequestEventType.APPROVER_ADDED,
                "Approver added: " + approverType + " / userId=" + approverId
        );

        // =====================================================
        // NOTIFICATION
        // =====================================================

        String title = "New Leave Request";

        String message =
                "You have a leave request waiting for your approval. "
                        + "Request ID: "
                        + leaveRequest.getIdLeaveRequest();

        notificationService.notifyUser(
                approverId,
                title,
                message
        );
    }

    private boolean isActiveProjectTeam(TeamSummaryDTO team) {
        return team != null
                && "ASSIGNED".equalsIgnoreCase(team.getTeamStatus())
                && team.getProjectStatus() != null
                && ACTIVE_PROJECT_STATUSES.contains(team.getProjectStatus().toUpperCase());
    }

    private String findTeamLeaderKeycloakId(TeamSummaryDTO team) {

        if (team.getMembers() == null) {
            return null;
        }

        return team.getMembers()
                .stream()
                .filter(member -> member.getSupervisorId() == null)
                .map(TeamMemberSummaryDTO::getUserId)
                .findFirst()
                .orElse(null);
    }

    private Long resolveMapperIdByKeycloakId(String keycloakId) {

        if (keycloakId == null || keycloakId.isBlank()) {
            return null;
        }

        UserMapperResponseDTO user = userClient.getUserByKeycloakId(keycloakId);

        if (user == null) {
            return null;
        }

        return user.getId();
    }
    @Override
    public void processEscalations() {

        List<LeaveApproval> expiredApprovals =
                approvalRepository.findByDecisionAndEscalationTriggeredFalseAndEscalationDeadlineBefore(
                        LeaveApprovalDecision.PENDING,
                        LocalDateTime.now()
                );

        for (LeaveApproval approval : expiredApprovals) {

            LeaveRequest leaveRequest = approval.getLeaveRequest();

            if (leaveRequest == null
                    || leaveRequest.getStatus() != com.st2i.leaverequestmicroservice.enums.LeaveRequestStatus.PENDING) {
                continue;
            }

            approval.setEscalationTriggered(true);
            approvalRepository.save(approval);

            eventService.logEvent(
                    leaveRequest,
                    LeaveRequestEventType.ESCALATED_TO_HR,
                    "Approval timeout reached. Escalated to HR."
            );

            leaveRequest.setStatus(com.st2i.leaverequestmicroservice.enums.LeaveRequestStatus.ESCALATED_TO_HR);

            createHrApproval(leaveRequest);

            notificationService.notifyUser(
                    leaveRequest.getIdRequester(),
                    "Leave Request Escalated",
                    "Your leave request #" + leaveRequest.getIdLeaveRequest()
                            + " has been escalated to HR"
            );
        }
    }
    @Override
    public void escalateToHr(LeaveRequest leaveRequest) {
        createHrApproval(leaveRequest);
    }
}
package com.st2i.leaverequestmicroservice.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "leave.workflow")
public class LeaveWorkflowProperties {

    private Integer approverTimeoutHours = 48;

    private Integer jointDecisionWindowHours = 4;

    private String dgDepartmentCode = "DG";

    private String hrDepartmentCode = "RH";
}
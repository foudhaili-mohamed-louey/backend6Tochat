package com.st2i.leaverequestmicroservice.specification;

import com.st2i.leaverequestmicroservice.dto.leaverequest.LeaveRequestSearchDTO;
import com.st2i.leaverequestmicroservice.entity.LeaveRequest;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public class LeaveRequestSpecification {

    private LeaveRequestSpecification() {
    }

    public static Specification<LeaveRequest> withFilters(LeaveRequestSearchDTO searchDTO) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (searchDTO == null) {
                return criteriaBuilder.conjunction();
            }

            if (searchDTO.getIdRequester() != null) {
                predicates.add(criteriaBuilder.equal(root.get("idRequester"), searchDTO.getIdRequester()));
            }

            if (searchDTO.getIdDepartment() != null) {
                predicates.add(criteriaBuilder.equal(root.get("idDepartment"), searchDTO.getIdDepartment()));
            }

            if (searchDTO.getIdLeaveType() != null) {
                predicates.add(criteriaBuilder.equal(root.get("leaveType").get("idLeaveType"), searchDTO.getIdLeaveType()));
            }

            if (searchDTO.getStatus() != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), searchDTO.getStatus()));
            }

            if (searchDTO.getCurrentStep() != null) {
                predicates.add(criteriaBuilder.equal(root.get("currentStep"), searchDTO.getCurrentStep()));
            }

            if (searchDTO.getStartDateFrom() != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("startDate"), searchDTO.getStartDateFrom()));
            }

            if (searchDTO.getStartDateTo() != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("startDate"), searchDTO.getStartDateTo()));
            }

            if (searchDTO.getKeyword() != null && !searchDTO.getKeyword().isBlank()) {
                String keyword = "%" + searchDTO.getKeyword().toLowerCase() + "%";

                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("reason")), keyword),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("justificationFileUrl")), keyword)
                ));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
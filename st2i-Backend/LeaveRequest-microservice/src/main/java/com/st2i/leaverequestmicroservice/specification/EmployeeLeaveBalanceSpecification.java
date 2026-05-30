package com.st2i.leaverequestmicroservice.specification;

import com.st2i.leaverequestmicroservice.dto.balance.EmployeeLeaveBalanceSearchDTO;
import com.st2i.leaverequestmicroservice.entity.EmployeeLeaveBalance;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public class EmployeeLeaveBalanceSpecification {

    private EmployeeLeaveBalanceSpecification() {
    }

    public static Specification<EmployeeLeaveBalance> withFilters(EmployeeLeaveBalanceSearchDTO searchDTO) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (searchDTO == null) {
                return criteriaBuilder.conjunction();
            }

            if (searchDTO.getIdEmployee() != null) {
                predicates.add(criteriaBuilder.equal(root.get("idEmployee"), searchDTO.getIdEmployee()));
            }

            if (searchDTO.getIdEmployees() != null && !searchDTO.getIdEmployees().isEmpty()) {
                predicates.add(root.get("idEmployee").in(searchDTO.getIdEmployees()));
            }

            if (searchDTO.getIdLeaveType() != null) {
                predicates.add(criteriaBuilder.equal(
                        root.get("leaveType").get("idLeaveType"),
                        searchDTO.getIdLeaveType()
                ));
            }

            if (searchDTO.getYear() != null) {
                predicates.add(criteriaBuilder.equal(root.get("year"), searchDTO.getYear()));
            }

            if (searchDTO.getActive() != null) {
                predicates.add(criteriaBuilder.equal(root.get("active"), searchDTO.getActive()));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
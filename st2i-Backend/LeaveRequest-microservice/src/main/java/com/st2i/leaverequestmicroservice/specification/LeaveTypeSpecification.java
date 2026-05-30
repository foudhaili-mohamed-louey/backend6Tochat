package com.st2i.leaverequestmicroservice.specification;

import com.st2i.leaverequestmicroservice.dto.leavetype.LeaveTypeSearchDTO;
import com.st2i.leaverequestmicroservice.entity.LeaveType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public class LeaveTypeSpecification {

    private LeaveTypeSpecification() {
    }

    public static Specification<LeaveType> withFilters(LeaveTypeSearchDTO searchDTO) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (searchDTO == null) {
                return criteriaBuilder.conjunction();
            }

            if (searchDTO.getKeyword() != null && !searchDTO.getKeyword().trim().isEmpty()) {
                String keyword = "%" + searchDTO.getKeyword().trim().toLowerCase() + "%";

                Predicate namePredicate = criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("name")),
                        keyword
                );

                Predicate codePredicate = criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("code")),
                        keyword
                );

                Predicate descriptionPredicate = criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("description")),
                        keyword
                );

                predicates.add(criteriaBuilder.or(namePredicate, codePredicate, descriptionPredicate));
            }

            if (searchDTO.getUnit() != null) {
                predicates.add(criteriaBuilder.equal(root.get("unit"), searchDTO.getUnit()));
            }

            if (searchDTO.getIncrementMode() != null) {
                predicates.add(criteriaBuilder.equal(root.get("incrementMode"), searchDTO.getIncrementMode()));
            }

            if (searchDTO.getActive() != null) {
                predicates.add(criteriaBuilder.equal(root.get("active"), searchDTO.getActive()));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
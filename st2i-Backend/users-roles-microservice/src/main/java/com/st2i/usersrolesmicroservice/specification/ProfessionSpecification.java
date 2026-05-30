package com.st2i.usersrolesmicroservice.specification;

import com.st2i.usersrolesmicroservice.DTO.professionDTO.ProfessionSearchCriteria;
import com.st2i.usersrolesmicroservice.entity.Profession;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public class ProfessionSpecification {

    private ProfessionSpecification() {
    }

    public static Specification<Profession> withFilters(ProfessionSearchCriteria criteria) {

        return (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (criteria == null) {
                return cb.and(predicates.toArray(new Predicate[0]));
            }

            if (criteria.getName() != null && !criteria.getName().isBlank()) {
                predicates.add(
                        cb.like(
                                cb.lower(root.get("name")),
                                "%" + criteria.getName().toLowerCase() + "%"
                        )
                );
            }

            if (criteria.getCode() != null && !criteria.getCode().isBlank()) {
                predicates.add(
                        cb.like(
                                cb.lower(root.get("code")),
                                "%" + criteria.getCode().toLowerCase() + "%"
                        )
                );
            }

            if (criteria.getIdDepartment() != null) {
                predicates.add(
                        cb.equal(root.get("idDepartment"), criteria.getIdDepartment())
                );
            }

            if (criteria.getUniqueByDepartment() != null) {
                predicates.add(
                        cb.equal(
                                root.get("uniqueByDepartment"),
                                criteria.getUniqueByDepartment()
                        )
                );
            }

            if (criteria.getActive() != null) {
                predicates.add(
                        cb.equal(root.get("active"), criteria.getActive())
                );
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
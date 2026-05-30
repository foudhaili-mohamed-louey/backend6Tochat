package com.st2i.usersrolesmicroservice.service.Profession;

import com.st2i.usersrolesmicroservice.DTO.departmentDTO.DepartmentResponseDTO;
import com.st2i.usersrolesmicroservice.DTO.professionDTO.*;
import com.st2i.usersrolesmicroservice.entity.Profession;
import com.st2i.usersrolesmicroservice.feign.DepartmentClient;
import com.st2i.usersrolesmicroservice.mapper.ProfessionMapper;
import com.st2i.usersrolesmicroservice.repository.ProfessionRepository;
import com.st2i.usersrolesmicroservice.specification.ProfessionSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.st2i.usersrolesmicroservice.service.Profession.ProfessionService;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProfessionServiceImpl implements ProfessionService {

    private final ProfessionRepository professionRepository;
    private final ProfessionMapper professionMapper;
    private final DepartmentClient departmentClient;

    @Override
    @Transactional
    public ProfessionResponseDTO create(ProfessionCreateDTO dto) {

        validateDepartment(dto.getIdDepartment());

        validateUniqueByDepartment(
                dto.getIdDepartment(),
                dto.getUniqueByDepartment(),
                null
        );

        String code = dto.getCode()
                .trim()
                .toUpperCase()
                .replace(" ", "_");

        if (professionRepository.existsByCode(code)) {
            throw new RuntimeException(
                    "Profession code already exists: " + code
            );
        }

        Profession profession = professionMapper.toEntity(dto);

        Profession saved = professionRepository.save(profession);

        DepartmentResponseDTO department =
                getDepartmentSafe(saved.getIdDepartment());

        return professionMapper.toDTO(saved, department);
    }

    @Override
    public ProfessionResponseDTO getById(Long id) {

        Profession profession = findOrThrow(id);

        DepartmentResponseDTO department =
                getDepartmentSafe(profession.getIdDepartment());

        return professionMapper.toDTO(profession, department);
    }

    @Override
    @Transactional
    public ProfessionResponseDTO update(Long id, ProfessionUpdateDTO dto) {

        Profession profession = findOrThrow(id);

        if (dto.getCode() != null) {

            String code = dto.getCode()
                    .trim()
                    .toUpperCase()
                    .replace(" ", "_");

            if (professionRepository.existsByCodeAndIdProfessionNot(code, id)) {

                throw new RuntimeException(
                        "Profession code already exists: " + code
                );
            }
        }

        if (dto.getIdDepartment() != null) {
            validateDepartment(dto.getIdDepartment());
        }

        Long targetDepartmentId =
                dto.getIdDepartment() != null
                        ? dto.getIdDepartment()
                        : profession.getIdDepartment();

        Boolean targetUnique =
                dto.getUniqueByDepartment() != null
                        ? dto.getUniqueByDepartment()
                        : profession.getUniqueByDepartment();

        validateUniqueByDepartment(
                targetDepartmentId,
                targetUnique,
                id
        );

        professionMapper.updateEntity(dto, profession);

        Profession saved = professionRepository.save(profession);

        DepartmentResponseDTO department =
                getDepartmentSafe(saved.getIdDepartment());

        return professionMapper.toDTO(saved, department);
    }

    @Override
    @Transactional
    public void activate(Long id) {

        Profession profession = findOrThrow(id);

        profession.setActive(true);

        professionRepository.save(profession);
    }

    @Override
    @Transactional
    public void deactivate(Long id) {

        Profession profession = findOrThrow(id);

        profession.setActive(false);

        professionRepository.save(profession);
    }

    @Override
    public Page<ProfessionResponseDTO> search(
            ProfessionSearchCriteria criteria,
            int page,
            int size
    ) {

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by("name").ascending()
        );

        Page<Profession> resultPage = professionRepository.findAll(
                ProfessionSpecification.withFilters(criteria),
                pageable
        );

        Set<Long> departmentIds = resultPage.getContent()
                .stream()
                .map(Profession::getIdDepartment)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, DepartmentResponseDTO> departmentMap =
                fetchDepartmentsMap(departmentIds);

        List<ProfessionResponseDTO> content = resultPage.getContent()
                .stream()
                .map(profession -> professionMapper.toDTO(
                        profession,
                        departmentMap.get(profession.getIdDepartment())
                ))
                .toList();

        return new PageImpl<>(
                content,
                pageable,
                resultPage.getTotalElements()
        );
    }

    @Override
    public List<ProfessionResponseDTO> getActiveByDepartment(
            Long idDepartment
    ) {

        DepartmentResponseDTO department =
                getDepartmentSafe(idDepartment);

        return professionRepository
                .findByIdDepartmentAndActiveTrue(idDepartment)
                .stream()
                .map(profession ->
                        professionMapper.toDTO(profession, department)
                )
                .toList();
    }

    @Override
    public List<ProfessionResponseDTO> getSelectableByDepartment(
            Long idDepartment
    ) {

        DepartmentResponseDTO department =
                getDepartmentSafe(idDepartment);

        return professionRepository
                .findByIdDepartmentAndActiveTrueAndUniqueByDepartmentFalse(
                        idDepartment
                )
                .stream()
                .map(profession ->
                        professionMapper.toDTO(profession, department)
                )
                .toList();
    }

    private Profession findOrThrow(Long id) {

        return professionRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Profession not found: " + id
                        )
                );
    }

    private void validateDepartment(Long departmentId) {

        if (departmentId == null) {
            throw new IllegalArgumentException(
                    "Department is required"
            );
        }

        try {

            departmentClient.getDepartmentById(departmentId);

        } catch (Exception e) {

            throw new RuntimeException(
                    "Department not found: " + departmentId
            );
        }
    }

    private void validateUniqueByDepartment(
            Long idDepartment,
            Boolean uniqueByDepartment,
            Long currentProfessionId
    ) {

        if (!Boolean.TRUE.equals(uniqueByDepartment)) {
            return;
        }

        boolean exists;

        if (currentProfessionId == null) {

            exists = professionRepository
                    .existsByIdDepartmentAndUniqueByDepartmentTrue(
                            idDepartment
                    );

        } else {

            exists = professionRepository
                    .existsByIdDepartmentAndUniqueByDepartmentTrueAndIdProfessionNot(
                            idDepartment,
                            currentProfessionId
                    );
        }

        if (exists) {

            throw new RuntimeException(
                    "This department already has a unique profession"
            );
        }
    }

    private DepartmentResponseDTO getDepartmentSafe(
            Long departmentId
    ) {

        if (departmentId == null) {
            return null;
        }

        try {

            return departmentClient.getDepartmentById(departmentId);

        } catch (Exception e) {

            log.warn(
                    "Could not fetch department {} : {}",
                    departmentId,
                    e.getMessage()
            );

            return null;
        }
    }

    private Map<Long, DepartmentResponseDTO> fetchDepartmentsMap(
            Set<Long> departmentIds
    ) {

        if (departmentIds == null || departmentIds.isEmpty()) {
            return Collections.emptyMap();
        }

        try {

            return departmentClient
                    .getDepartmentsByIds(new ArrayList<>(departmentIds))
                    .stream()
                    .collect(Collectors.toMap(
                            DepartmentResponseDTO::getId,
                            Function.identity()
                    ));

        } catch (Exception e) {

            log.warn(
                    "Could not batch fetch departments: {}",
                    e.getMessage()
            );

            return Collections.emptyMap();
        }
    }
}
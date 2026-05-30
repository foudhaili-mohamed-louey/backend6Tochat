package com.st2i.usersrolesmicroservice.mapper;

import com.st2i.usersrolesmicroservice.DTO.departmentDTO.DepartmentResponseDTO;
import com.st2i.usersrolesmicroservice.DTO.userDTO.UserMapperResponseDTO;
import com.st2i.usersrolesmicroservice.entity.Profession;
import com.st2i.usersrolesmicroservice.entity.RoleMetadata;
import com.st2i.usersrolesmicroservice.entity.UserMapperEntity;
import com.st2i.usersrolesmicroservice.feign.DepartmentClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserMapperEntityMapper {

    private final DepartmentClient departmentClient;

    public UserMapperEntity toEntity(
            UserRepresentation kcUser,
            String keycloakId,
            RoleMetadata roleMetadata,
            Long departmentId,
            Profession profession
    ) {
        Map<String, List<String>> attr = kcUser.getAttributes();

        return UserMapperEntity.builder()
                .keycloakId(keycloakId)
                .username(kcUser.getUsername())
                .firstName(kcUser.getFirstName())
                .lastName(kcUser.getLastName())
                .email(kcUser.getEmail())
                .emailVerified(kcUser.isEmailVerified() != null && kcUser.isEmailVerified())
                .isActive(kcUser.isEnabled() != null && kcUser.isEnabled())
                .cin(getAttr(attr, "cin"))
                .phone(getAttr(attr, "phone"))
                .photoUrl(getAttr(attr, "photoUrl"))
                .sex(getAttr(attr, "sex"))
                .hireDate(parseDate(getAttr(attr, "hireDate")))
                .professionEntity(profession)
                .roleMetadata(roleMetadata)
                .departmentId(departmentId)
                .build();
    }

    public void updateEntity(
            UserMapperEntity entity,
            UserRepresentation kcUser,
            RoleMetadata roleMetadata,
            Long departmentId,
            Profession profession
    ) {
        Map<String, List<String>> attr = kcUser.getAttributes();

        entity.setFirstName(kcUser.getFirstName());
        entity.setLastName(kcUser.getLastName());
        entity.setEmail(kcUser.getEmail());
        entity.setIsActive(kcUser.isEnabled() != null && kcUser.isEnabled());
        entity.setEmailVerified(kcUser.isEmailVerified() != null && kcUser.isEmailVerified());
        entity.setCin(getAttr(attr, "cin"));
        entity.setPhone(getAttr(attr, "phone"));
        entity.setPhotoUrl(getAttr(attr, "photoUrl"));
        entity.setSex(getAttr(attr, "sex"));
        entity.setHireDate(parseDate(getAttr(attr, "hireDate")));
        entity.setProfessionEntity(profession);
        entity.setRoleMetadata(roleMetadata);
        entity.setDepartmentId(departmentId);
    }

    public UserMapperResponseDTO toResponseDTO(UserMapperEntity entity) {
        if (entity == null) return null;

        RoleMetadata role = entity.getRoleMetadata();
        Profession profession = entity.getProfessionEntity();

        String deptName = null;
        String deptCode = null;
        String deptType = null;

        if (entity.getDepartmentId() != null) {
            try {
                DepartmentResponseDTO dept = departmentClient.getDepartmentById(entity.getDepartmentId());
                deptName = dept.getName();
                deptCode = dept.getCode();
                deptType = dept.getType();
            } catch (Exception e) {
                log.warn("UserMapperEntityMapper: Could not fetch department for id {}: {}", entity.getDepartmentId(), e.getMessage());
            }
        }

        return buildResponseDTO(entity, role, profession, deptName, deptCode, deptType);
    }

    public UserMapperResponseDTO toResponseDTO(UserMapperEntity entity, DepartmentResponseDTO dept) {
        if (entity == null) return null;

        RoleMetadata role = entity.getRoleMetadata();
        Profession profession = entity.getProfessionEntity();

        return buildResponseDTO(
                entity,
                role,
                profession,
                dept != null ? dept.getName() : null,
                dept != null ? dept.getCode() : null,
                dept != null ? dept.getType() : null
        );
    }

    public UserMapperResponseDTO toResponseDTOLight(UserMapperEntity entity) {
        if (entity == null) return null;

        RoleMetadata role = entity.getRoleMetadata();
        Profession profession = entity.getProfessionEntity();

        return buildResponseDTO(entity, role, profession, null, null, null);
    }

    private UserMapperResponseDTO buildResponseDTO(
            UserMapperEntity entity,
            RoleMetadata role,
            Profession profession,
            String deptName,
            String deptCode,
            String deptType
    ) {
        return UserMapperResponseDTO.builder()
                .id(entity.getId())
                .keycloakId(entity.getKeycloakId())
                .username(entity.getUsername())
                .firstName(entity.getFirstName())
                .lastName(entity.getLastName())
                .email(entity.getEmail())
                .cin(entity.getCin())
                .photoUrl(entity.getPhotoUrl())
                .professionId(profession != null ? profession.getIdProfession() : null)
                .professionName(profession != null ? profession.getName() : null)
                .professionCode(profession != null ? profession.getCode() : null)
                .phone(entity.getPhone())
                .sex(entity.getSex())
                .emailVerified(entity.getEmailVerified())
                .hireDate(entity.getHireDate())
                .isActive(entity.getIsActive())
                .roleMetadataId(role != null ? role.getId() : null)
                .roleName(role != null ? role.getName() : null)
                .roleLevel(role != null ? role.getLevel() : null)
                .departmentId(entity.getDepartmentId())
                .departmentName(deptName)
                .departmentCode(deptCode)
                .departmentType(deptType)
                .build();
    }

    private String getAttr(Map<String, List<String>> attr, String key) {
        if (attr == null || attr.get(key) == null || attr.get(key).isEmpty()) return null;
        return attr.get(key).get(0);
    }

    private LocalDate parseDate(String date) {
        return date != null && !date.isBlank() ? LocalDate.parse(date) : null;
    }
}
package com.st2i.usersrolesmicroservice.controller;

import com.st2i.usersrolesmicroservice.DTO.professionDTO.*;
import com.st2i.usersrolesmicroservice.entity.PermissionAction;
import com.st2i.usersrolesmicroservice.security.rbac.RequirePermission;
import com.st2i.usersrolesmicroservice.service.Profession.ProfessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/professions")
@RequiredArgsConstructor
public class ProfessionController {

    private static final String MODULE_NAME = "gestion des professions";

    private final ProfessionService professionService;

    @PostMapping
    @RequirePermission(
            module = MODULE_NAME,
            action = PermissionAction.CREATE
    )
    public ResponseEntity<ProfessionResponseDTO> create(
            @Valid @RequestBody ProfessionCreateDTO dto
    ) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(professionService.create(dto));
    }

    @GetMapping("/{id}")
    @RequirePermission(
            module = MODULE_NAME,
            action = PermissionAction.READ
    )
    public ResponseEntity<ProfessionResponseDTO> getById(
            @PathVariable Long id
    ) {

        return ResponseEntity.ok(
                professionService.getById(id)
        );
    }

    @PostMapping("/search")
    @RequirePermission(
            module = MODULE_NAME,
            action = PermissionAction.READ
    )
    public ResponseEntity<Page<ProfessionResponseDTO>> search(
            @RequestBody(required = false)
            ProfessionSearchCriteria criteria,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "5")
            int size
    ) {

        if (criteria == null) {
            criteria = new ProfessionSearchCriteria();
        }

        return ResponseEntity.ok(
                professionService.search(criteria, page, size)
        );
    }

    @PutMapping("/{id}")
    @RequirePermission(
            module = MODULE_NAME,
            action = PermissionAction.UPDATE
    )
    public ResponseEntity<ProfessionResponseDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody ProfessionUpdateDTO dto
    ) {

        return ResponseEntity.ok(
                professionService.update(id, dto)
        );
    }

    @PatchMapping("/{id}/activate")
    @RequirePermission(
            module = MODULE_NAME,
            action = PermissionAction.UPDATE
    )
    public ResponseEntity<Void> activate(
            @PathVariable Long id
    ) {

        professionService.activate(id);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/deactivate")
    @RequirePermission(
            module = MODULE_NAME,
            action = PermissionAction.DELETE
    )
    public ResponseEntity<Void> deactivate(
            @PathVariable Long id
    ) {

        professionService.deactivate(id);

        return ResponseEntity.noContent().build();
    }

    // Profession management page
    // Includes unique professions
    @GetMapping("/department/{idDepartment}/active")
    public ResponseEntity<List<ProfessionResponseDTO>>
    getActiveByDepartment(
            @PathVariable Long idDepartment
    ) {

        return ResponseEntity.ok(
                professionService.getActiveByDepartment(idDepartment)
        );
    }

    // User form/edit dropdown
    // Excludes uniqueByDepartment = true
    @GetMapping("/department/{idDepartment}/selectable")
    public ResponseEntity<List<ProfessionResponseDTO>>
    getSelectableByDepartment(
            @PathVariable Long idDepartment
    ) {

        return ResponseEntity.ok(
                professionService.getSelectableByDepartment(idDepartment)
        );
    }
}
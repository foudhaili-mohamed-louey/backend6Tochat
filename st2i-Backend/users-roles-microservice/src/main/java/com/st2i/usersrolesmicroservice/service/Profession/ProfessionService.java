package com.st2i.usersrolesmicroservice.service.Profession;

import com.st2i.usersrolesmicroservice.DTO.professionDTO.*;
import org.springframework.data.domain.Page;

import java.util.List;

public interface ProfessionService {

    ProfessionResponseDTO create(ProfessionCreateDTO dto);

    ProfessionResponseDTO getById(Long id);

    ProfessionResponseDTO update(Long id, ProfessionUpdateDTO dto);

    void activate(Long id);

    void deactivate(Long id);

    Page<ProfessionResponseDTO> search(
            ProfessionSearchCriteria criteria,
            int page,
            int size
    );

    // Used in profession management page
    // Includes normal + unique professions
    List<ProfessionResponseDTO> getActiveByDepartment(Long idDepartment);

    // Used later in user form/edit dropdown
    // Excludes uniqueByDepartment = true
    List<ProfessionResponseDTO> getSelectableByDepartment(Long idDepartment);
}
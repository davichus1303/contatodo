package com.contatodo.application.mapper;

import com.contatodo.application.dto.request.CreateModuleRequest;
import com.contatodo.application.dto.response.ModuleResponse;
import com.contatodo.domain.entities.Module;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Mapper for module entities and DTOs.
 */
@Component
public class ModuleMapper implements ResponseMapper<Module, ModuleResponse> {

    /**
     * Maps a create request to a domain entity.
     *
     * @param request Create module request.
     * @param byUserOid Authenticated user identifier.
     * @return Module entity.
     */
    public Module toEntity(CreateModuleRequest request, String byUserOid) {
        LocalDateTime now = LocalDateTime.now();
        return Module.builder()
                .name(request.getName())
                .link(request.getLink())
                .isActive(true)
                .isDeleted(false)
                .createdDate(now)
                .updatedDate(now)
                .byUserOid(byUserOid)
                .build();
    }

    /**
     * Maps a module entity to a response DTO.
     *
     * @param module Module entity.
     * @return Module response.
     */
    public ModuleResponse toResponse(Module module) {
        ModuleResponse response = new ModuleResponse();
        response.setId(module.getId());
        response.setName(module.getName());
        response.setLink(module.getLink());
        response.setCategory(module.getCategory());
        return response;
    }
}

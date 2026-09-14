package com.ravan.orchestrix.workflow.mapper;

import com.ravan.orchestrix.workflow.dto.WorkflowResponse;
import com.ravan.orchestrix.workflow.entity.WorkflowDefinition;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface WorkflowMapper {

    default WorkflowResponse toResponse(WorkflowDefinition d) {
        return new WorkflowResponse(d.getId(), d.getTenantId(), d.getName(), d.getKey(), d.getDescription(),
                d.getStatus().name(), d.getCurrentVersion(), d.getConcurrencyLimit(), d.getDefaultTimeoutSeconds(),
                d.getDraftGraph(), d.getDraftInputSchema(), d.getCreatedAt(), d.getUpdatedAt());
    }
}

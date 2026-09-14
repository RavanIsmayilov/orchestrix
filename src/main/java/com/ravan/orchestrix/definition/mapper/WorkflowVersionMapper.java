package com.ravan.orchestrix.definition.mapper;

import com.ravan.orchestrix.definition.dto.WorkflowVersionResponse;
import com.ravan.orchestrix.definition.entity.WorkflowVersion;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface WorkflowVersionMapper {

    default WorkflowVersionResponse toResponse(WorkflowVersion v) {
        return new WorkflowVersionResponse(v.getId(), v.getWorkflowDefinitionId(), v.getVersionNumber(),
                v.getGraphDefinition(), v.getInputSchema(), v.getCreatedBy(), v.getCreatedAt());
    }
}

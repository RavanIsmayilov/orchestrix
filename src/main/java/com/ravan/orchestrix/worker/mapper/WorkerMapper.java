package com.ravan.orchestrix.worker.mapper;

import com.ravan.orchestrix.worker.dto.WorkerResponse;
import com.ravan.orchestrix.worker.entity.Worker;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface WorkerMapper {

    default WorkerResponse toResponse(Worker w) {
        return new WorkerResponse(w.getId(), w.getTenantId(), w.getName(), w.getQueues(), w.getCapabilities(),
                w.getStatus().name(), w.getMaxConcurrency(), w.getActiveTaskCount(), w.getLastHeartbeatAt());
    }
}

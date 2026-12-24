package com.ravan.orchestrix.execution.repository;

import com.ravan.orchestrix.execution.entity.TaskAttempt;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskAttemptRepository extends JpaRepository<TaskAttempt, UUID> {

    Optional<TaskAttempt> findByTaskExecutionIdAndAttempt(UUID taskExecutionId, int attempt);

    List<TaskAttempt> findByTaskExecutionIdInOrderByAttempt(Collection<UUID> taskExecutionIds);
}

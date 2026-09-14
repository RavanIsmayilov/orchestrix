package com.ravan.orchestrix.execution.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ravan.orchestrix.execution.entity.TaskExecution;
import com.ravan.orchestrix.execution.entity.TaskExecutionStatus;
import com.ravan.orchestrix.execution.entity.WorkflowExecution;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ExecutionContextBuilder {

    private final ObjectMapper objectMapper;

    public ExecutionContextBuilder(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public JsonNode build(WorkflowExecution execution, List<TaskExecution> tasks) {
        ObjectNode root = objectMapper.createObjectNode();
        root.set("input", execution.getInput() != null ? execution.getInput() : objectMapper.createObjectNode());
        ObjectNode tasksNode = objectMapper.createObjectNode();
        for (TaskExecution task : tasks) {
            if (task.getStatus() == TaskExecutionStatus.SUCCEEDED && task.getOutput() != null) {
                tasksNode.set(task.getTaskKey(), task.getOutput());
            }
        }
        root.set("tasks", tasksNode);
        return root;
    }
}

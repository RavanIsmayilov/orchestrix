package com.ravan.orchestrix.definition.dag;

import com.ravan.orchestrix.common.exception.ValidationException;
import com.ravan.orchestrix.definition.dto.GraphDefinitionDto;
import com.ravan.orchestrix.definition.dto.TaskDefinitionDto;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class DagValidator {

    public List<String> validateAndTopologicallySort(GraphDefinitionDto graph) {
        List<TaskDefinitionDto> tasks = graph.tasks();
        Map<String, TaskDefinitionDto> byKey = new HashMap<>();
        for (TaskDefinitionDto task : tasks) {
            if (byKey.put(task.taskKey(), task) != null) {
                throw new ValidationException("Duplicate task key in graph: " + task.taskKey());
            }
        }

        for (TaskDefinitionDto task : tasks) {
            for (String dep : task.dependsOnOrEmpty()) {
                if (!byKey.containsKey(dep)) {
                    throw new ValidationException("Task '" + task.taskKey() + "' depends on unknown task '" + dep + "'.");
                }
                if (dep.equals(task.taskKey())) {
                    throw new ValidationException("Task '" + task.taskKey() + "' cannot depend on itself.");
                }
            }
            if (task.compensationTaskKey() != null && !byKey.containsKey(task.compensationTaskKey())) {
                throw new ValidationException("Task '" + task.taskKey() + "' references unknown compensation task '"
                        + task.compensationTaskKey() + "'.");
            }
        }

        Map<String, Integer> inDegree = new HashMap<>();
        Map<String, List<String>> adjacency = new HashMap<>();
        for (TaskDefinitionDto task : tasks) {
            inDegree.putIfAbsent(task.taskKey(), 0);
            adjacency.putIfAbsent(task.taskKey(), new ArrayList<>());
        }
        for (TaskDefinitionDto task : tasks) {
            for (String dep : task.dependsOnOrEmpty()) {
                adjacency.get(dep).add(task.taskKey());
                inDegree.merge(task.taskKey(), 1, Integer::sum);
            }
        }

        Deque<String> queue = new ArrayDeque<>();
        for (Map.Entry<String, Integer> entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) {
                queue.add(entry.getKey());
            }
        }

        List<String> sorted = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        while (!queue.isEmpty()) {
            String current = queue.poll();
            sorted.add(current);
            visited.add(current);
            for (String next : adjacency.get(current)) {
                inDegree.merge(next, -1, Integer::sum);
                if (inDegree.get(next) == 0) {
                    queue.add(next);
                }
            }
        }

        if (sorted.size() != byKey.size()) {
            Set<String> cyclic = new HashSet<>(byKey.keySet());
            cyclic.removeAll(visited);
            throw new ValidationException("Cycle detected in workflow graph involving tasks: " + cyclic);
        }

        return sorted;
    }
}

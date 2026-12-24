package com.ravan.orchestrix;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import tools.jackson.databind.JsonNode;

@AutoConfigureTestRestTemplate
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
        "management.server.port=0", "orchestrix.rate-limit.enabled=false", "management.prometheus.metrics.export.enabled=true"})
class TaskOperatorApiTest {

    @Autowired
    private TestRestTemplate http;

    private ApiSession api;
    private String execution;

    @BeforeEach
    void failTheFirstTask() {
        api = new ApiSession(http);
        execution = "/api/v1/executions/" + api.startExecution(List.of(
                api.task("first", List.of()), api.task("second", List.of("first"))));
        api.runNextTask(false);
        assertThat(executionStatus()).isEqualTo("FAILED");
        assertThat(taskStatus("second")).isEqualTo("CANCELLED");
    }

    @Test
    void aRetryReopensTheExecution() {
        api.post(operatorPath("first", "retry"), Map.of());
        assertThat(executionStatus()).isEqualTo("RUNNING");

        api.runNextTask(true);
        api.runNextTask(true);

        assertThat(executionStatus()).isEqualTo("SUCCEEDED");
        assertThat(run("first").get("attempts").valueStream().map(attempt -> attempt.get("status").asText()))
                .containsExactly("FAILED", "SUCCEEDED");
    }

    @Test
    void aSkippedTaskLetsTheNextOneRun() {
        api.post(operatorPath("first", "skip"), Map.of("resolution", "Done by hand"));
        assertThat(taskStatus("second")).isEqualTo("READY");

        api.runNextTask(true);

        assertThat(executionStatus()).isEqualTo("SUCCEEDED");
    }

    @Test
    void theListNamesTheWorkflowAndFiltersByStatus() {
        JsonNode failed = api.get("/api/v1/executions?status=FAILED").get("content");
        assertThat(failed.size()).isEqualTo(1);
        assertThat(failed.get(0).get("workflowName").asText()).isEqualTo(api.name());
        assertThat(api.get("/api/v1/executions?status=RUNNING").get("content").size()).isZero();
    }

    @Test
    void deadLetterHoldsATaskUntilItIsRetried() {
        JsonNode open = api.get("/api/v1/dead-letter").get("content");
        assertThat(open.size()).isEqualTo(1);
        assertThat(open.get(0).get("execution").get("workflowName").asText()).isEqualTo(api.name());

        api.post(operatorPath("first", "retry"), Map.of());

        assertThat(api.get("/api/v1/dead-letter").get("content").size()).isZero();
    }

    private String operatorPath(String taskKey, String action) {
        return "/api/v1/tasks/" + run(taskKey).get("task").get("id").asText() + "/" + action;
    }

    private String executionStatus() {
        return api.get(execution).get("summary").get("status").asText();
    }

    private String taskStatus(String taskKey) {
        return run(taskKey).get("task").get("status").asText();
    }

    private JsonNode run(String taskKey) {
        return StreamSupport.stream(api.get(execution).get("tasks").spliterator(), false)
                .filter(run -> run.get("task").get("taskKey").asText().equals(taskKey)).findFirst().orElseThrow();
    }
}

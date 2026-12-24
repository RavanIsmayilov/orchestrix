package com.ravan.orchestrix;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import tools.jackson.databind.JsonNode;

final class ApiSession {

    private final TestRestTemplate http;
    private final String name = "test-" + UUID.randomUUID().toString().substring(0, 8);
    private final HttpHeaders user = new HttpHeaders();
    private final HttpHeaders worker = new HttpHeaders();

    ApiSession(TestRestTemplate http) {
        this.http = http;
        var login = Map.of("email", name + "@example.com", "password", name + "-password", "fullName", name);
        post("/api/v1/auth/register", login);
        logIn(login);
        post("/api/v1/tenants", Map.of("name", name, "slug", name));
        logIn(login);
        String workerId = post("/api/v1/workers", Map.of("name", name, "queues", List.of(name), "maxConcurrency", 10))
                .get("id").asText();
        worker.set("X-Api-Key", post("/api/v1/workers/" + workerId + "/api-keys", Map.of("name", name))
                .get("rawKey").asText());
    }

    String name() {
        return name;
    }

    Map<String, Object> task(String key, List<String> dependsOn) {
        return Map.of("taskKey", key, "taskType", "demo", "queue", name, "dependsOn", dependsOn,
                "retryPolicy", Map.of("maxAttempts", 1, "initialDelaySeconds", 1, "multiplier", 1,
                        "maximumDelaySeconds", 1, "jitterFactor", 0, "retryableErrorCodes", List.of()));
    }

    String startExecution(List<Map<String, Object>> tasks) {
        String workflow = "/api/v1/workflows/" + post("/api/v1/workflows",
                Map.of("name", name, "key", name, "graph", Map.of("tasks", tasks))).get("id").asText();
        post(workflow + "/versions/publish", Map.of());
        user.set("Idempotency-Key", name);
        return post(workflow + "/executions", Map.of("input", Map.of())).get("id").asText();
    }

    void runNextTask(boolean succeeds) {
        JsonNode task = send(HttpMethod.POST, "/api/v1/worker-protocol/tasks/claim",
                Map.of("queues", List.of(name), "maxTasks", 1), worker).get(0);
        String path = "/api/v1/worker-protocol/tasks/" + task.get("taskExecutionId").asText();
        String lease = task.get("leaseToken").asText();
        send(HttpMethod.POST, path + "/start", Map.of("leaseToken", lease), worker);
        if (succeeds) {
            send(HttpMethod.POST, path + "/complete", Map.of("leaseToken", lease, "completionId", lease), worker);
        } else {
            send(HttpMethod.POST, path + "/fail", Map.of("leaseToken", lease, "completionId", lease,
                    "errorCode", "TIMEOUT", "errorMessage", "Timed out"), worker);
        }
    }

    JsonNode get(String path) {
        return send(HttpMethod.GET, path, null, user);
    }

    JsonNode post(String path, Object body) {
        return send(HttpMethod.POST, path, body, user);
    }

    private void logIn(Map<String, String> login) {
        user.setBearerAuth(post("/api/v1/auth/login", login).get("accessToken").asText());
    }

    private JsonNode send(HttpMethod method, String path, Object body, HttpHeaders headers) {
        ResponseEntity<JsonNode> response = http.exchange(path, method, new HttpEntity<>(body, headers), JsonNode.class);
        assertThat(response.getStatusCode().is2xxSuccessful()).as("%s %s: %s", method, path, response).isTrue();
        return response.getBody();
    }
}

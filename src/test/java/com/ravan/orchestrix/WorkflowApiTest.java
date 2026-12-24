package com.ravan.orchestrix;

import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.JsonNode;
import com.ravan.orchestrix.event.ProcessedEventRepository;
import com.ravan.orchestrix.outbox.entity.OutboxStatus;
import com.ravan.orchestrix.outbox.repository.OutboxEventRepository;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

/** Needs the services of compose.yaml. */
@AutoConfigureTestRestTemplate
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
        "management.server.port=0", "orchestrix.rate-limit.enabled=false", "management.prometheus.metrics.export.enabled=true"})
class WorkflowApiTest {

    private static final int EXECUTIONS = 20;

    @Autowired
    private TestRestTemplate http;
    @Autowired
    private ProcessedEventRepository processedEvents;
    @Autowired
    private OutboxEventRepository outbox;
    @LocalManagementPort
    private int managementPort;

    private final String name = "test-" + UUID.randomUUID().toString().substring(0, 8);
    private final HttpHeaders user = new HttpHeaders();
    private final List<HttpHeaders> workers = new ArrayList<>();
    private String workflow;

    @BeforeEach
    void publishWorkflow() {
        var login = Map.of("email", name + "@example.com", "password", name + "-password", "fullName", name);
        post("/api/v1/auth/register", login, user);
        user.setBearerAuth(post("/api/v1/auth/login", login, user).get("accessToken").asText());
        post("/api/v1/tenants", Map.of("name", name, "slug", name), user);
        user.setBearerAuth(post("/api/v1/auth/login", login, new HttpHeaders()).get("accessToken").asText());

        var graph = Map.of("tasks", List.of(
                Map.of("taskKey", "left", "taskType", "demo", "queue", name),
                Map.of("taskKey", "right", "taskType", "demo", "queue", name)));
        String id = post("/api/v1/workflows", Map.of("name", name, "key", name, "graph", graph), user).get("id").asText();
        workflow = "/api/v1/workflows/" + id;
        post(workflow + "/versions/publish", Map.of(), user);

        for (int i = 0; i < 2; i++) {
            String workerPath = "/api/v1/workers/" + post("/api/v1/workers",
                    Map.of("name", name + i, "queues", List.of(name), "maxConcurrency", 10), user).get("id").asText();
            HttpHeaders worker = new HttpHeaders();
            worker.set("X-Api-Key", post(workerPath + "/api-keys", Map.of("name", name), user).get("rawKey").asText());
            workers.add(worker);
        }
    }

    @Test
    void anExecutionSucceedsWhenTwoWorkersFinishItsLastTasksTogether() {
        double succeededBefore = succeededExecutions();
        for (int i = 0; i < EXECUTIONS; i++) {
            HttpHeaders headers = new HttpHeaders(user);
            headers.set("Idempotency-Key", name + i);
            String execution = post(workflow + "/executions", Map.of("input", Map.of()), headers).get("id").asText();

            var barrier = new CyclicBarrier(2);
            var running = new ArrayList<CompletableFuture<Void>>();
            for (HttpHeaders worker : workers) {
                JsonNode task = post("/api/v1/worker-protocol/tasks/claim",
                        Map.of("queues", List.of(name), "maxTasks", 1), worker).get(0);
                running.add(CompletableFuture.runAsync(() -> finish(task, worker, barrier)));
            }
            running.forEach(CompletableFuture::join);

            assertThat(send(HttpMethod.GET, workflow + "/executions/" + execution, null, user).get("status").asText())
                    .isEqualTo("SUCCEEDED");
        }
        assertThat(succeededExecutions() - succeededBefore).isEqualTo(EXECUTIONS);
    }

    @Test
    void aWorkerCanSendRequestsInParallel() {
        var claims = new ArrayList<CompletableFuture<JsonNode>>();
        for (int i = 0; i < 20; i++) {
            claims.add(CompletableFuture.supplyAsync(() -> post("/api/v1/worker-protocol/tasks/claim",
                    Map.of("queues", List.of(name), "maxTasks", 1), workers.getFirst())));
        }
        claims.forEach(CompletableFuture::join);
    }

    @Test
    void everyEventIsProcessed() {
        Awaitility.await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            assertThat(outbox.countByStatus(OutboxStatus.PENDING)).isZero();
            assertThat(processedEvents.count()).isEqualTo(outbox.count());
        });
    }

    @Test
    void unknownPathsAreNotServerErrors() {
        ResponseEntity<String> response = http.exchange("/api/v1/nothing", HttpMethod.GET, new HttpEntity<>(user), String.class);
        assertThat(response.getStatusCode().value()).isEqualTo(404);
    }

    private double succeededExecutions() {
        return http.getForObject("http://localhost:" + managementPort + "/actuator/prometheus", String.class).lines()
                .filter(line -> line.startsWith("orchestrix_executions_succeeded_total"))
                .mapToDouble(line -> Double.parseDouble(line.substring(line.lastIndexOf(' ') + 1)))
                .sum();
    }

    private void finish(JsonNode task, HttpHeaders worker, CyclicBarrier barrier) {
        String path = "/api/v1/worker-protocol/tasks/" + task.get("taskExecutionId").asText();
        String lease = task.get("leaseToken").asText();
        post(path + "/start", Map.of("leaseToken", lease), worker);
        awaitOther(barrier);
        post(path + "/complete", Map.of("leaseToken", lease, "completionId", lease, "output", Map.of()), worker);
    }

    private void awaitOther(CyclicBarrier barrier) {
        try {
            barrier.await(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private JsonNode post(String path, Object body, HttpHeaders headers) {
        return send(HttpMethod.POST, path, body, headers);
    }

    private JsonNode send(HttpMethod method, String path, Object body, HttpHeaders headers) {
        ResponseEntity<JsonNode> response = http.exchange(path, method, new HttpEntity<>(body, headers), JsonNode.class);
        assertThat(response.getStatusCode().is2xxSuccessful()).as("%s %s: %s", method, path, response).isTrue();
        return response.getBody();
    }
}

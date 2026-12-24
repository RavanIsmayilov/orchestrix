package com.ravan.orchestrix;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.http.HttpStatus;

@AutoConfigureTestRestTemplate
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
        "management.server.port=0", "orchestrix.rate-limit.enabled=false", "management.prometheus.metrics.export.enabled=true"})
class SecurityApiTest {

    @Autowired
    private TestRestTemplate http;

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/workflows", "/api/v1/unknown", "/actuator/metrics"})
    void aRequestWithoutAValidTokenIsUnauthorized(String path) {
        assertThat(http.getForEntity(path, Void.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void signOutWorksAfterTheAccessTokenExpired() {
        var body = Map.of("refreshToken", "unknown");
        assertThat(http.postForEntity("/api/v1/auth/logout", body, Void.class).getStatusCode().is2xxSuccessful()).isTrue();
    }
}

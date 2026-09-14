package com.ravan.orchestrix.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "orchestrix")
public class OrchestrixProperties {

    private final Jwt jwt = new Jwt();
    private final Security security = new Security();
    private final RateLimit rateLimit = new RateLimit();
    private final Scheduler scheduler = new Scheduler();
    private final Worker worker = new Worker();
    private final Outbox outbox = new Outbox();
    private final Execution execution = new Execution();

    public Jwt getJwt() {
        return jwt;
    }

    public Security getSecurity() {
        return security;
    }

    public RateLimit getRateLimit() {
        return rateLimit;
    }

    public Scheduler getScheduler() {
        return scheduler;
    }

    public Worker getWorker() {
        return worker;
    }

    public Outbox getOutbox() {
        return outbox;
    }

    public Execution getExecution() {
        return execution;
    }

    public static class Jwt {
        private String secret;
        private long accessTokenTtlSeconds = 900;
        private long refreshTokenTtlSeconds = 1209600;
        private String issuer = "orchestrix";

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public long getAccessTokenTtlSeconds() {
            return accessTokenTtlSeconds;
        }

        public void setAccessTokenTtlSeconds(long accessTokenTtlSeconds) {
            this.accessTokenTtlSeconds = accessTokenTtlSeconds;
        }

        public long getRefreshTokenTtlSeconds() {
            return refreshTokenTtlSeconds;
        }

        public void setRefreshTokenTtlSeconds(long refreshTokenTtlSeconds) {
            this.refreshTokenTtlSeconds = refreshTokenTtlSeconds;
        }

        public String getIssuer() {
            return issuer;
        }

        public void setIssuer(String issuer) {
            this.issuer = issuer;
        }
    }

    public static class Security {
        private String apiKeyHeader = "X-Api-Key";

        public String getApiKeyHeader() {
            return apiKeyHeader;
        }

        public void setApiKeyHeader(String apiKeyHeader) {
            this.apiKeyHeader = apiKeyHeader;
        }
    }

    public static class RateLimit {
        private boolean enabled = true;
        private int requestsPerMinute = 120;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public int getRequestsPerMinute() {
            return requestsPerMinute;
        }

        public void setRequestsPerMinute(int requestsPerMinute) {
            this.requestsPerMinute = requestsPerMinute;
        }
    }

    public static class Scheduler {
        private long tickIntervalMs = 5000;
        private long lockAtLeastMs = 1000;
        private long lockAtMostMs = 30000;

        public long getTickIntervalMs() {
            return tickIntervalMs;
        }

        public void setTickIntervalMs(long tickIntervalMs) {
            this.tickIntervalMs = tickIntervalMs;
        }

        public long getLockAtLeastMs() {
            return lockAtLeastMs;
        }

        public void setLockAtLeastMs(long lockAtLeastMs) {
            this.lockAtLeastMs = lockAtLeastMs;
        }

        public long getLockAtMostMs() {
            return lockAtMostMs;
        }

        public void setLockAtMostMs(long lockAtMostMs) {
            this.lockAtMostMs = lockAtMostMs;
        }
    }

    public static class Worker {
        private long leaseDurationSeconds = 60;
        private long heartbeatGraceSeconds = 30;

        public long getLeaseDurationSeconds() {
            return leaseDurationSeconds;
        }

        public void setLeaseDurationSeconds(long leaseDurationSeconds) {
            this.leaseDurationSeconds = leaseDurationSeconds;
        }

        public long getHeartbeatGraceSeconds() {
            return heartbeatGraceSeconds;
        }

        public void setHeartbeatGraceSeconds(long heartbeatGraceSeconds) {
            this.heartbeatGraceSeconds = heartbeatGraceSeconds;
        }
    }

    public static class Outbox {
        private long relayIntervalMs = 2000;
        private int batchSize = 100;

        public long getRelayIntervalMs() {
            return relayIntervalMs;
        }

        public void setRelayIntervalMs(long relayIntervalMs) {
            this.relayIntervalMs = relayIntervalMs;
        }

        public int getBatchSize() {
            return batchSize;
        }

        public void setBatchSize(int batchSize) {
            this.batchSize = batchSize;
        }
    }

    public static class Execution {
        private long defaultTimeoutSeconds = 3600;

        public long getDefaultTimeoutSeconds() {
            return defaultTimeoutSeconds;
        }

        public void setDefaultTimeoutSeconds(long defaultTimeoutSeconds) {
            this.defaultTimeoutSeconds = defaultTimeoutSeconds;
        }
    }
}

package com.ravan.orchestrix.retry;

import com.ravan.orchestrix.definition.dto.RetryPolicyDto;
import java.security.SecureRandom;
import java.time.Duration;
import org.springframework.stereotype.Component;

@Component
public class BackoffCalculator {

    private final SecureRandom random = new SecureRandom();

    public Duration computeDelay(RetryPolicyDto policy, int attempt) {
        double base = policy.initialDelaySeconds() * Math.pow(policy.multiplier(), Math.max(0, attempt - 1));
        base = Math.min(base, policy.maximumDelaySeconds());
        double jitterFactor = Math.max(0.0, Math.min(1.0, policy.jitterFactor()));
        double lowerBound = base * (1 - jitterFactor);
        double delaySeconds = lowerBound + random.nextDouble() * (base - lowerBound);
        return Duration.ofMillis(Math.max(0, Math.round(delaySeconds * 1000)));
    }

    public boolean isRetryable(RetryPolicyDto policy, int nextAttempt, String errorCode) {
        if (nextAttempt > policy.maxAttempts()) {
            return false;
        }
        if (policy.retryableErrorCodes() == null || policy.retryableErrorCodes().isEmpty()) {
            return true;
        }
        return errorCode != null && policy.retryableErrorCodes().contains(errorCode);
    }
}

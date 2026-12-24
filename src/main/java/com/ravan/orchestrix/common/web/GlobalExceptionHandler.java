package com.ravan.orchestrix.common.web;

import com.ravan.orchestrix.common.exception.ConflictException;
import com.ravan.orchestrix.common.exception.ForbiddenException;
import com.ravan.orchestrix.common.exception.IdempotencyConflictException;
import com.ravan.orchestrix.common.exception.InvalidStateTransitionException;
import com.ravan.orchestrix.common.exception.LeaseException;
import com.ravan.orchestrix.common.exception.NotFoundException;
import com.ravan.orchestrix.common.exception.RateLimitExceededException;
import com.ravan.orchestrix.common.exception.ValidationException;
import java.net.URI;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String TYPE_BASE = "https://orchestrix.dev/problems/";

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "not-found", "Resource Not Found", ex.getMessage());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ProblemDetail handleUnknownPath(NoResourceFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "not-found", "Resource Not Found", "No such path: /" + ex.getResourcePath());
    }

    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException ex) {
        return build(HttpStatus.CONFLICT, "conflict", "Conflict", ex.getMessage());
    }

    @ExceptionHandler(InvalidStateTransitionException.class)
    public ProblemDetail handleInvalidTransition(InvalidStateTransitionException ex) {
        return build(HttpStatus.CONFLICT, "invalid-state-transition", "Invalid State Transition", ex.getMessage());
    }

    @ExceptionHandler(IdempotencyConflictException.class)
    public ProblemDetail handleIdempotencyConflict(IdempotencyConflictException ex) {
        return build(HttpStatus.CONFLICT, "idempotency-conflict", "Idempotency Key Conflict", ex.getMessage());
    }

    @ExceptionHandler(LeaseException.class)
    public ProblemDetail handleLease(LeaseException ex) {
        return build(HttpStatus.CONFLICT, "lease-conflict", "Lease Conflict", ex.getMessage());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleOptimisticLock(OptimisticLockingFailureException ex) {
        return build(HttpStatus.CONFLICT, "concurrent-modification", "Concurrent Modification", "The resource was modified concurrently. Please retry.");
    }

    @ExceptionHandler(ForbiddenException.class)
    public ProblemDetail handleForbidden(ForbiddenException ex) {
        return build(HttpStatus.FORBIDDEN, "forbidden", "Forbidden", ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, "forbidden", "Forbidden", "You do not have permission to perform this action.");
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ProblemDetail handleBadCredentials(BadCredentialsException ex) {
        return build(HttpStatus.UNAUTHORIZED, "bad-credentials", "Invalid Credentials", "Invalid credentials.");
    }

    @ExceptionHandler(ValidationException.class)
    public ProblemDetail handleValidation(ValidationException ex) {
        return build(HttpStatus.BAD_REQUEST, "validation-error", "Validation Error", ex.getMessage());
    }

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<ProblemDetail> handleRateLimit(RateLimitExceededException ex) {
        ProblemDetail pd = build(HttpStatus.TOO_MANY_REQUESTS, "rate-limit-exceeded", "Rate Limit Exceeded", ex.getMessage());
        HttpHeaders headers = new HttpHeaders();
        headers.add("Retry-After", "60");
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).headers(headers).body(pd);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        String detail = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse("Validation failed");
        return build(HttpStatus.BAD_REQUEST, "validation-error", "Validation Error", detail);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArgument(IllegalArgumentException ex) {
        return build(HttpStatus.BAD_REQUEST, "bad-request", "Bad Request", ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGeneric(Exception ex, WebRequest request) {
        log.error("Unhandled exception processing request", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "internal-error", "Internal Server Error", "An unexpected error occurred.");
    }

    private ProblemDetail build(HttpStatus status, String typeSlug, String title, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setType(URI.create(TYPE_BASE + typeSlug));
        pd.setTitle(title);
        pd.setProperty("timestamp", Instant.now());
        return pd;
    }
}

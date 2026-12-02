package com.bidstream.auction.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class CircuitBreakerLogger {

    private final CircuitBreakerRegistry circuitBreakerRegistry;

    @PostConstruct
    public void registerEventListeners() {
        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("budgetService");

        cb.getEventPublisher().onStateTransition(event -> {
            CircuitBreaker.StateTransition t = event.getStateTransition();
            switch (t.getToState()) {
                case OPEN -> log.warn(
                    "\n╔══════════════════════════════════════════════════════╗\n" +
                    "║  CIRCUIT BREAKER [budgetService] → OPEN               ║\n" +
                    "║  Budget Pacing Service is DOWN                        ║\n" +
                    "║  All budget checks will use FALLBACK (eligible=false) ║\n" +
                    "║  Will probe recovery in 30 seconds (HALF_OPEN)        ║\n" +
                    "╚══════════════════════════════════════════════════════╝");
                case HALF_OPEN -> log.warn(
                    "\n╔══════════════════════════════════════════════════════╗\n" +
                    "║  CIRCUIT BREAKER [budgetService] → HALF_OPEN          ║\n" +
                    "║  Probing Budget Pacing Service recovery...            ║\n" +
                    "║  Allowing 3 test calls through                        ║\n" +
                    "╚══════════════════════════════════════════════════════╝");
                case CLOSED -> log.info(
                    "\n╔══════════════════════════════════════════════════════╗\n" +
                    "║  CIRCUIT BREAKER [budgetService] → CLOSED             ║\n" +
                    "║  Budget Pacing Service RECOVERED                      ║\n" +
                    "║  Normal gRPC operation resumed                        ║\n" +
                    "╚══════════════════════════════════════════════════════╝");
                default -> log.info("[CIRCUIT BREAKER] budgetService → {}", t.getToState());
            }
        });

        cb.getEventPublisher().onError(event ->
            log.warn("[CIRCUIT BREAKER] budgetService — gRPC call FAILED (failure #{} toward threshold): {}",
                (int)(cb.getMetrics().getFailureRate() > 0 ? cb.getMetrics().getNumberOfFailedCalls() : 1),
                event.getThrowable().getMessage())
        );

        cb.getEventPublisher().onCallNotPermitted(event ->
            log.warn("[CIRCUIT BREAKER] budgetService — call REJECTED (circuit is OPEN), using fallback")
        );

        cb.getEventPublisher().onSuccess(event ->
            log.info("[CIRCUIT BREAKER] budgetService — gRPC call SUCCESS (elapsed: {}ms)",
                event.getElapsedDuration().toMillis())
        );

        log.info("[CIRCUIT BREAKER] Event listeners registered for 'budgetService' (threshold=50%, window=10, waitDuration=30s)");
    }
}

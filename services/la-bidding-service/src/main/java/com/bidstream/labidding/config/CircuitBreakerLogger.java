package com.bidstream.labidding.config;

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
        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("auctionService");

        cb.getEventPublisher().onStateTransition(event -> {
            CircuitBreaker.StateTransition t = event.getStateTransition();
            switch (t.getToState()) {
                case OPEN -> log.warn(
                    "\n╔══════════════════════════════════════════════════════╗\n" +
                    "║  CIRCUIT BREAKER [auctionService] → OPEN              ║\n" +
                    "║  Auction service is DOWN — bids will be REJECTED      ║\n" +
                    "║  Will probe recovery in 30 seconds (HALF_OPEN)        ║\n" +
                    "╚══════════════════════════════════════════════════════╝");
                case HALF_OPEN -> log.warn(
                    "\n╔══════════════════════════════════════════════════════╗\n" +
                    "║  CIRCUIT BREAKER [auctionService] → HALF_OPEN         ║\n" +
                    "║  Probing auction service recovery (3 test calls)      ║\n" +
                    "╚══════════════════════════════════════════════════════╝");
                case CLOSED -> log.info(
                    "\n╔══════════════════════════════════════════════════════╗\n" +
                    "║  CIRCUIT BREAKER [auctionService] → CLOSED            ║\n" +
                    "║  Auction service RECOVERED — bidding resumed          ║\n" +
                    "╚══════════════════════════════════════════════════════╝");
                default -> log.info("[CIRCUIT BREAKER] auctionService → {}", t.getToState());
            }
        });

        cb.getEventPublisher().onError(event ->
            log.warn("[CIRCUIT BREAKER] auctionService — gRPC call FAILED: {}", event.getThrowable().getMessage()));
        cb.getEventPublisher().onCallNotPermitted(event ->
            log.warn("[CIRCUIT BREAKER] auctionService — call REJECTED (circuit is OPEN), using fallback"));
        cb.getEventPublisher().onSuccess(event ->
            log.info("[CIRCUIT BREAKER] auctionService — gRPC call SUCCESS (elapsed: {}ms)",
                event.getElapsedDuration().toMillis()));

        log.info("[CIRCUIT BREAKER] Event listeners registered for 'auctionService' (threshold=50%, window=10, waitDuration=30s)");
    }
}

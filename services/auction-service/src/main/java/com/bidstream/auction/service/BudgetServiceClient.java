package com.bidstream.auction.service;

import com.bidstream.auction.dto.BudgetEligibilityDto;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class BudgetServiceClient {

    private final RestTemplate restTemplate;

    @Value("${budget.service.url}")
    private String budgetServiceUrl;

    /**
     * Calls Budget Pacing Service to check if a campaign has remaining budget.
     * Protected by Resilience4j circuit breaker named "budgetService".
     * On failure after threshold, falls back to budgetFallback().
     */
    @CircuitBreaker(name = "budgetService", fallbackMethod = "budgetFallback")
    public BudgetEligibilityDto checkEligibility(String campaignId) {
        log.debug("Checking eligibility for campaign: {}", campaignId);
        String url = budgetServiceUrl + "/api/budgets/" + campaignId + "/eligibility";
        BudgetEligibilityDto response = restTemplate.getForObject(url, BudgetEligibilityDto.class);
        log.debug("Eligibility response for {}: {}", campaignId, response);
        return response;
    }

    /**
     * Fallback invoked when circuit breaker is OPEN or the call fails.
     * Returns a DEGRADED response — campaign treated as ineligible to prevent
     * unbounded spending during outage.
     */
    public BudgetEligibilityDto budgetFallback(String campaignId, Exception ex) {
        log.warn("Budget service unavailable for campaign {}. Circuit breaker active. Cause: {}", campaignId, ex.getMessage());
        return BudgetEligibilityDto.builder()
                .campaignId(campaignId)
                .eligible(false)
                .status("DEGRADED")
                .message("Budget service temporarily unavailable: " + ex.getMessage())
                .build();
    }

    @CircuitBreaker(name = "budgetService", fallbackMethod = "deductFallback")
    public void deductBudget(String campaignId, double amount) {
        String url = budgetServiceUrl + "/api/budgets/" + campaignId + "/deduct";
        restTemplate.postForObject(url, Map.of("amount", amount), Void.class);
    }

    public void deductFallback(String campaignId, double amount, Exception ex) {
        log.warn("Budget deduction skipped for campaign {}: {}", campaignId, ex.getMessage());
    }
}

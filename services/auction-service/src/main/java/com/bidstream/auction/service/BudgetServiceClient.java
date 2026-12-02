package com.bidstream.auction.service;

import com.bidstream.auction.dto.BudgetEligibilityDto;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Service
@Slf4j
public class BudgetServiceClient {

    private final RestTemplate restTemplate;

    @Value("${budget.service.url}")
    private String budgetServiceUrl;

    public BudgetServiceClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @CircuitBreaker(name = "budgetService", fallbackMethod = "budgetFallback")
    public BudgetEligibilityDto checkEligibility(String campaignId) {
        log.debug("REST checkEligibility for campaign: {}", campaignId);
        return restTemplate.getForObject(
                budgetServiceUrl + "/api/budgets/" + campaignId + "/eligibility",
                BudgetEligibilityDto.class);
    }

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
        String url = budgetServiceUrl + "/api/budgets/" + campaignId + "/deduct?amount=" + amount;
        restTemplate.postForObject(url, Map.of("amount", amount), Void.class);
    }

    public void deductFallback(String campaignId, double amount, Exception ex) {
        log.warn("Budget deduction skipped for campaign {} due to circuit breaker: {}", campaignId, ex.getMessage());
    }
}

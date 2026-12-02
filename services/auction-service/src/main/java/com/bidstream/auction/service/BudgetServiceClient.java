package com.bidstream.auction.service;

import com.bidstream.auction.dto.BudgetEligibilityDto;
import com.bidstream.grpc.BudgetEligibilityRequest;
import com.bidstream.grpc.BudgetEligibilityResponse;
import com.bidstream.grpc.BudgetServiceGrpc;
import com.bidstream.grpc.DeductBudgetRequest;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class BudgetServiceClient {

    @GrpcClient("budget-service")
    private BudgetServiceGrpc.BudgetServiceBlockingStub budgetStub;

    @CircuitBreaker(name = "budgetService", fallbackMethod = "budgetFallback")
    public BudgetEligibilityDto checkEligibility(String campaignId) {
        log.info("[gRPC → BudgetService] checkEligibility: campaign={}", campaignId);
        BudgetEligibilityResponse response = budgetStub.checkEligibility(
                BudgetEligibilityRequest.newBuilder().setCampaignId(campaignId).build()
        );
        log.info("[gRPC ← BudgetService] campaign={} | eligible={} | remaining=${} | status={}",
                campaignId, response.getEligible(), response.getRemainingBudget(), response.getStatus());
        return BudgetEligibilityDto.builder()
                .campaignId(response.getCampaignId())
                .eligible(response.getEligible())
                .remainingBudget(response.getRemainingBudget())
                .status(response.getStatus())
                .build();
    }

    public BudgetEligibilityDto budgetFallback(String campaignId, Exception ex) {
        log.warn("[FALLBACK] Budget service unavailable for campaign={} → returning eligible=false (DEGRADED). Cause: {}",
                campaignId, ex.getMessage());
        return BudgetEligibilityDto.builder()
                .campaignId(campaignId)
                .eligible(false)
                .status("DEGRADED")
                .message("Budget service temporarily unavailable: " + ex.getMessage())
                .build();
    }

    @CircuitBreaker(name = "budgetService", fallbackMethod = "deductFallback")
    public void deductBudget(String campaignId, double amount) {
        log.info("[gRPC → BudgetService] deductBudget: campaign={}, amount=${}", campaignId, amount);
        budgetStub.deductBudget(
                DeductBudgetRequest.newBuilder()
                        .setCampaignId(campaignId)
                        .setAmount(amount)
                        .build()
        );
        log.info("[gRPC ← BudgetService] Budget deducted: campaign={}, amount=${}", campaignId, amount);
    }

    public void deductFallback(String campaignId, double amount, Exception ex) {
        log.warn("[FALLBACK] Budget deduction skipped for campaign={}, amount=${} → Cause: {}",
                campaignId, amount, ex.getMessage());
    }
}

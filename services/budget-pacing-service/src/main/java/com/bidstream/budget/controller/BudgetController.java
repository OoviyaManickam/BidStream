package com.bidstream.budget.controller;

import com.bidstream.budget.dto.BudgetEligibilityDto;
import com.bidstream.budget.model.Campaign;
import com.bidstream.budget.service.BudgetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/budgets")
@RequiredArgsConstructor
@Tag(name = "Budget Pacing Service", description = "Track and control campaign spending")
public class BudgetController {

    private final BudgetService budgetService;

    @GetMapping("/{campaignId}/eligibility")
    @Operation(summary = "Check campaign budget eligibility")
    public ResponseEntity<BudgetEligibilityDto> checkEligibility(@PathVariable String campaignId) {
        return ResponseEntity.ok(budgetService.checkEligibility(campaignId));
    }

    @PostMapping("/{campaignId}/deduct")
    @Operation(summary = "Deduct from campaign budget")
    public ResponseEntity<BudgetEligibilityDto> deductBudget(
            @PathVariable String campaignId,
            @RequestParam double amount) {
        return ResponseEntity.ok(budgetService.deductBudget(campaignId, amount));
    }

    @GetMapping("/{campaignId}")
    @Operation(summary = "Get campaign budget details")
    public ResponseEntity<Campaign> getCampaign(@PathVariable String campaignId) {
        return ResponseEntity.ok(budgetService.getCampaign(campaignId));
    }

    @GetMapping("/health")
    @Operation(summary = "Health check")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "budget-pacing-service"
        ));
    }
}

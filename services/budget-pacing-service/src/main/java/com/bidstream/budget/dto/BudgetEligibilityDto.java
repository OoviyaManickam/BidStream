package com.bidstream.budget.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BudgetEligibilityDto {
    private String campaignId;
    private boolean eligible;
    private Double remainingBudget;
    private String status;
    private String message;
}

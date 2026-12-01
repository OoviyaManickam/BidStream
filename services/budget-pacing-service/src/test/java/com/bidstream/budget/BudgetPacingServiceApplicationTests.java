package com.bidstream.budget;

import com.bidstream.budget.repository.CampaignRepository;
import com.bidstream.budget.service.BudgetService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class BudgetPacingServiceApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BudgetService budgetService;

    @Autowired
    private CampaignRepository campaignRepository;

    @Test
    void healthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/api/budgets/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void eligibleCampaignReturnsTrueWhenBudgetAvailable() throws Exception {
        mockMvc.perform(get("/api/budgets/campaign-101/eligibility"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").value(true));
    }

    @Test
    void deductBudgetReducesRemainingBalance() {
        var before = budgetService.checkEligibility("campaign-102");
        double initialBudget = before.getRemainingBudget();

        budgetService.deductBudget("campaign-102", 100.0);

        var after = budgetService.checkEligibility("campaign-102");
        assertThat(after.getRemainingBudget()).isEqualTo(initialBudget - 100.0);
    }
}

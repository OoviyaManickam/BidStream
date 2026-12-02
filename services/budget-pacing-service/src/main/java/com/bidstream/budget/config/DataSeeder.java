package com.bidstream.budget.config;

import com.bidstream.budget.model.Campaign;
import com.bidstream.budget.repository.CampaignRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements ApplicationRunner {

    private final CampaignRepository campaignRepository;

    @Override
    public void run(ApplicationArguments args) {
        // Re-seed canonical budgets on every startup (upsert by id) so the demo is deterministic
        // and budgets reset to full after a restart.
        log.info("Seeding campaign budget data...");
        List<Campaign> campaigns = List.of(
            Campaign.builder().id("campaign-101").name("Nike Sports").dailyBudget(10000.0).remainingBudget(10000.0).active(true).build(),
            Campaign.builder().id("campaign-102").name("Adidas Sports").dailyBudget(8000.0).remainingBudget(8000.0).active(true).build(),
            Campaign.builder().id("campaign-103").name("Puma Sports").dailyBudget(5000.0).remainingBudget(5000.0).active(true).build(),
            Campaign.builder().id("campaign-104").name("ESPN Premium").dailyBudget(15000.0).remainingBudget(15000.0).active(true).build(),
            Campaign.builder().id("campaign-105").name("Zomato Food").dailyBudget(3000.0).remainingBudget(3000.0).active(true).build(),
            Campaign.builder().id("campaign-106").name("Gatorade Sports").dailyBudget(7000.0).remainingBudget(7000.0).active(true).build(),
            Campaign.builder().id("campaign-107").name("Flipkart Shopping").dailyBudget(4000.0).remainingBudget(4000.0).active(true).build(),
            Campaign.builder().id("campaign-108").name("MakeMyTrip Travel").dailyBudget(9000.0).remainingBudget(9000.0).active(true).build(),
            Campaign.builder().id("campaign-109").name("BMW Auto").dailyBudget(20000.0).remainingBudget(20000.0).active(true).build(),
            Campaign.builder().id("campaign-110").name("RedBull Sports").dailyBudget(2500.0).remainingBudget(2500.0).active(true).build()
        );
        campaignRepository.saveAll(campaigns);
        log.info("Seeded {} campaign budgets.", campaigns.size());
    }
}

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
        if (campaignRepository.count() > 0) {
            log.info("Campaign budgets already seeded. Skipping.");
            return;
        }

        log.info("Seeding campaign budget data...");
        List<Campaign> campaigns = List.of(
            Campaign.builder().id("campaign-101").name("Nike Sports IN Mobile").dailyBudget(10000.0).remainingBudget(10000.0).active(true).build(),
            Campaign.builder().id("campaign-102").name("Adidas Global Desktop").dailyBudget(8000.0).remainingBudget(8000.0).active(true).build(),
            Campaign.builder().id("campaign-103").name("Samsung Tech IN").dailyBudget(5000.0).remainingBudget(5000.0).active(true).build(),
            Campaign.builder().id("campaign-104").name("Apple Global Premium").dailyBudget(15000.0).remainingBudget(15000.0).active(true).build(),
            Campaign.builder().id("campaign-105").name("Zomato Food IN Mobile").dailyBudget(3000.0).remainingBudget(3000.0).active(true).build(),
            Campaign.builder().id("campaign-106").name("Netflix Entertainment").dailyBudget(7000.0).remainingBudget(7000.0).active(true).build(),
            Campaign.builder().id("campaign-107").name("Flipkart IN Shopping").dailyBudget(4000.0).remainingBudget(4000.0).active(true).build(),
            Campaign.builder().id("campaign-108").name("MakeMyTrip Travel IN Mobile").dailyBudget(9000.0).remainingBudget(9000.0).active(true).build(),
            Campaign.builder().id("campaign-109").name("BMW Auto Desktop").dailyBudget(20000.0).remainingBudget(20000.0).active(true).build(),
            Campaign.builder().id("campaign-110").name("Swiggy Food IN Mobile").dailyBudget(2500.0).remainingBudget(2500.0).active(true).build()
        );
        campaignRepository.saveAll(campaigns);
        log.info("Seeded {} campaign budgets.", campaigns.size());
    }
}

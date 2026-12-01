package com.bidstream.auction.config;

import com.bidstream.auction.model.Campaign;
import com.bidstream.auction.repository.CampaignRepository;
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
            log.info("Campaigns already seeded. Skipping.");
            return;
        }

        log.info("Seeding 10 sample campaigns...");
        List<Campaign> campaigns = List.of(
            Campaign.builder().id("campaign-101").name("Nike Sports IN Mobile").bidAmount(5.25).targetCountry("IN").targetDevice("mobile").targetCategory("sports").active(true).build(),
            Campaign.builder().id("campaign-102").name("Adidas Global Desktop").bidAmount(4.50).targetCountry(null).targetDevice("desktop").targetCategory("sports").active(true).build(),
            Campaign.builder().id("campaign-103").name("Samsung Tech IN").bidAmount(3.75).targetCountry("IN").targetDevice(null).targetCategory("technology").active(true).build(),
            Campaign.builder().id("campaign-104").name("Apple Global Premium").bidAmount(6.00).targetCountry(null).targetDevice(null).targetCategory("technology").active(true).build(),
            Campaign.builder().id("campaign-105").name("Zomato Food IN Mobile").bidAmount(2.80).targetCountry("IN").targetDevice("mobile").targetCategory("food").active(true).build(),
            Campaign.builder().id("campaign-106").name("Netflix Entertainment").bidAmount(4.20).targetCountry(null).targetDevice(null).targetCategory("entertainment").active(true).build(),
            Campaign.builder().id("campaign-107").name("Flipkart IN Shopping").bidAmount(3.50).targetCountry("IN").targetDevice(null).targetCategory("shopping").active(true).build(),
            Campaign.builder().id("campaign-108").name("MakeMyTrip Travel IN Mobile").bidAmount(4.80).targetCountry("IN").targetDevice("mobile").targetCategory("travel").active(true).build(),
            Campaign.builder().id("campaign-109").name("BMW Auto Desktop").bidAmount(7.50).targetCountry(null).targetDevice("desktop").targetCategory("automotive").active(true).build(),
            Campaign.builder().id("campaign-110").name("Swiggy Food IN Mobile").bidAmount(2.60).targetCountry("IN").targetDevice("mobile").targetCategory("food").active(true).build()
        );
        campaignRepository.saveAll(campaigns);
        log.info("Seeded {} campaigns.", campaigns.size());
    }
}

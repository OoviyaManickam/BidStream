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
        // Re-seed canonical campaign data on every startup (upsert by id) so the demo is
        // deterministic and targeting changes take effect without wiping the DB.
        log.info("Seeding 10 sample campaigns...");
        List<Campaign> campaigns = List.of(
            // Several campaigns deliberately overlap on mobile/IN/sports so a single bid
            // request draws a competitive auction (campaign-104 is the broad premium bidder).
            Campaign.builder().id("campaign-101").name("Nike Sports").bidAmount(5.25).targetCountry("IN").targetDevice("mobile").targetCategory("sports").active(true).build(),
            Campaign.builder().id("campaign-102").name("Adidas Sports").bidAmount(4.50).targetCountry(null).targetDevice(null).targetCategory("sports").active(true).build(),
            Campaign.builder().id("campaign-103").name("Puma Sports").bidAmount(3.75).targetCountry("IN").targetDevice("mobile").targetCategory("sports").active(true).build(),
            Campaign.builder().id("campaign-104").name("ESPN Premium").bidAmount(6.00).targetCountry(null).targetDevice(null).targetCategory(null).active(true).build(),
            Campaign.builder().id("campaign-105").name("Zomato Food").bidAmount(2.80).targetCountry("IN").targetDevice("mobile").targetCategory("food").active(true).build(),
            Campaign.builder().id("campaign-106").name("Gatorade Sports").bidAmount(4.20).targetCountry("IN").targetDevice(null).targetCategory("sports").active(true).build(),
            Campaign.builder().id("campaign-107").name("Flipkart Shopping").bidAmount(3.50).targetCountry("IN").targetDevice(null).targetCategory("shopping").active(true).build(),
            Campaign.builder().id("campaign-108").name("MakeMyTrip Travel").bidAmount(4.80).targetCountry("IN").targetDevice("mobile").targetCategory("travel").active(true).build(),
            Campaign.builder().id("campaign-109").name("BMW Auto").bidAmount(7.50).targetCountry(null).targetDevice("desktop").targetCategory("automotive").active(true).build(),
            Campaign.builder().id("campaign-110").name("RedBull Sports").bidAmount(2.60).targetCountry(null).targetDevice("mobile").targetCategory("sports").active(true).build()
        );
        campaignRepository.saveAll(campaigns);
        log.info("Seeded {} campaigns.", campaigns.size());
    }
}

package com.bidstream.laauction.config;

import com.bidstream.laauction.model.Auction;
import com.bidstream.laauction.repository.AuctionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements ApplicationRunner {

    private final AuctionRepository auctionRepository;

    @Override
    public void run(ApplicationArguments args) {
        if (auctionRepository.count() > 0) {
            log.info("Live auctions already seeded. Skipping.");
            return;
        }
        Instant now = Instant.now();
        auctionRepository.save(Auction.builder()
                .campaignName("Nike Sports — Homepage Takeover").ownerName("nike_media")
                .description("Premium full-bleed homepage banner for 24 hours. Sports & lifestyle audience, ~2.4M daily impressions, desktop + mobile web.")
                .status("OPEN").startTime(now)
                .startingPrice(50.0).minIncrement(5.0).buyNowPrice(200.0).antiSnipeSeconds(30)
                .currentHighAmount(0.0).endTime(now.plusSeconds(3600)).eventSeq(0L).build());
        auctionRepository.save(Auction.builder()
                .campaignName("ESPN Premium — Live Scoreboard").ownerName("espn_ads")
                .description("Sponsor the live scoreboard widget during prime-time games. High-engagement sports fans, in-view rate ~78%, co-branded logo placement.")
                .status("SCHEDULED").startTime(now.plusSeconds(45))
                .startingPrice(100.0).minIncrement(10.0).buyNowPrice(500.0).antiSnipeSeconds(30)
                .currentHighAmount(0.0).endTime(now.plusSeconds(45 + 3600)).eventSeq(0L).build());
        log.info("Seeded {} live auctions.", auctionRepository.count());
    }
}

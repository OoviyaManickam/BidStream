package com.bidstream.laauction.config;

import com.bidstream.laauction.service.AuctionService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuctionScheduler {

    private final AuctionService auctionService;

    // Single server-side authority: opens scheduled rooms and settles soft-close deadlines.
    @Scheduled(fixedRate = 1000)
    public void tick() {
        auctionService.tick();
    }
}

package com.bidstream.laauction.controller;

import com.bidstream.laauction.dto.AuctionView;
import com.bidstream.laauction.dto.PublishAuctionRequest;
import com.bidstream.laauction.service.AuctionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/live-auctions")
@RequiredArgsConstructor
public class AuctionController {

    private final AuctionService auctionService;

    @PostMapping
    public AuctionView publish(@Valid @RequestBody PublishAuctionRequest req,
                               @AuthenticationPrincipal String username) {
        return auctionService.publish(req, username != null ? username : "anonymous");
    }

    @GetMapping
    public List<AuctionView> list() {
        return auctionService.listAuctions();
    }

    @GetMapping("/{id}")
    public AuctionView get(@PathVariable Long id) {
        return auctionService.getAuction(id);
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "live-auction-service");
    }
}

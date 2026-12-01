package com.bidstream.auction.controller;

import com.bidstream.auction.dto.AuctionResultDto;
import com.bidstream.auction.dto.BidRequestDto;
import com.bidstream.auction.model.Auction;
import com.bidstream.auction.service.AuctionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auctions")
@RequiredArgsConstructor
@Tag(name = "Auction Service", description = "Core auction engine — evaluates bids and selects winner")
public class AuctionController {

    private final AuctionService auctionService;

    @PostMapping
    @Operation(summary = "Run an auction", description = "Accepts a validated bid request and runs the auction algorithm")
    public ResponseEntity<AuctionResultDto> runAuction(@RequestBody BidRequestDto bidRequest) {
        AuctionResultDto result = auctionService.runAuction(bidRequest);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get auction result by ID")
    public ResponseEntity<Auction> getAuction(@PathVariable Long id) {
        return auctionService.getAuctionById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/health")
    @Operation(summary = "Health check")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "auction-service"
        ));
    }
}

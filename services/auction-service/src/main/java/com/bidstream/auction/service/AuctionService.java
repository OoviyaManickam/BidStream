package com.bidstream.auction.service;

import com.bidstream.auction.dto.AuctionResultDto;
import com.bidstream.auction.dto.BidRequestDto;
import com.bidstream.auction.dto.BudgetEligibilityDto;
import com.bidstream.auction.dto.ImpressionWonEvent;
import com.bidstream.auction.kafka.ImpressionEventProducer;
import com.bidstream.auction.model.Auction;
import com.bidstream.auction.model.Campaign;
import com.bidstream.auction.repository.AuctionRepository;
import com.bidstream.auction.repository.CampaignRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuctionService {

    private final CampaignRepository campaignRepository;
    private final AuctionRepository auctionRepository;
    private final BudgetServiceClient budgetServiceClient;
    private final ImpressionEventProducer impressionEventProducer;

    public AuctionResultDto runAuction(BidRequestDto request) {
        log.info("Starting auction for requestId: {}", request.getRequestId());

        // Step 1: Load all active campaigns from this service's own DB
        List<Campaign> allCampaigns = campaignRepository.findByActiveTrue();
        log.debug("Total active campaigns: {}", allCampaigns.size());

        // Step 2: Filter campaigns matching the bid request targeting attributes
        // null targeting field means "match any value"
        List<Campaign> matchingCampaigns = allCampaigns.stream()
                .filter(c -> matches(c.getTargetCountry(), request.getCountry()))
                .filter(c -> matches(c.getTargetDevice(), request.getDevice()))
                .filter(c -> matches(c.getTargetCategory(), request.getCategory()))
                .collect(Collectors.toList());
        log.info("[AUCTION] Targeting match: {}/{} campaigns match (country={}, device={}, category={})",
                matchingCampaigns.size(), allCampaigns.size(),
                request.getCountry(), request.getDevice(), request.getCategory());

        // Step 3: Check budget eligibility for each matching campaign via REST + circuit breaker
        List<Campaign> eligibleCampaigns = matchingCampaigns.stream()
                .filter(campaign -> {
                    BudgetEligibilityDto eligibility = budgetServiceClient.checkEligibility(campaign.getId());
                    return eligibility != null && eligibility.isEligible();
                })
                .collect(Collectors.toList());
        log.debug("Eligible campaigns after budget check: {}", eligibleCampaigns.size());

        // Step 4: Select winner — highest bid amount wins
        Optional<Campaign> winner = eligibleCampaigns.stream()
                .max(Comparator.comparingDouble(Campaign::getBidAmount));

        // Build the full competing-bids list for visibility (sorted by bid, highest first).
        // This is what makes the simultaneous auction visible: every matching campaign that
        // "bid" on this request, marked WON / OUTBID / INELIGIBLE.
        String winnerId = winner.map(Campaign::getId).orElse(null);
        java.util.Set<String> eligibleIds = eligibleCampaigns.stream()
                .map(Campaign::getId)
                .collect(Collectors.toSet());
        List<com.bidstream.auction.dto.CampaignBid> bids = matchingCampaigns.stream()
                .sorted(Comparator.comparingDouble(Campaign::getBidAmount).reversed())
                .map(c -> com.bidstream.auction.dto.CampaignBid.builder()
                        .campaignId(c.getId())
                        .bidAmount(c.getBidAmount())
                        .status(c.getId().equals(winnerId) ? "WON"
                                : eligibleIds.contains(c.getId()) ? "OUTBID" : "INELIGIBLE")
                        .build())
                .collect(Collectors.toList());
        log.info("[AUCTION] {} campaigns competed — winner: {}", bids.size(), winnerId != null ? winnerId : "none");

        // Step 5: Persist auction record
        Auction auction = Auction.builder()
                .requestId(request.getRequestId())
                .status(winner.isPresent() ? "WON" : "NO_BID")
                .winningCampaignId(winner.map(Campaign::getId).orElse(null))
                .winningBidAmount(winner.map(Campaign::getBidAmount).orElse(null))
                .build();
        auction = auctionRepository.save(auction);

        if (winner.isPresent()) {
            Campaign w = winner.get();
            log.info("Auction WON: requestId={}, campaign={}, bid={}", request.getRequestId(), w.getId(), w.getBidAmount());

            // Step 6: Publish async impression event to Kafka (fire-and-forget — does not block response)
            ImpressionWonEvent event = ImpressionWonEvent.builder()
                    .auctionId(auction.getId().toString())
                    .requestId(request.getRequestId())
                    .campaignId(w.getId())
                    .publisherId(request.getPublisherId())
                    .bidAmount(w.getBidAmount())
                    .timestamp(Instant.now().toString())
                    .build();
            impressionEventProducer.publishImpressionWon(event);

            // Deduct budget for winning campaign via circuit-breaker-protected call
            budgetServiceClient.deductBudget(w.getId(), w.getBidAmount());

            return AuctionResultDto.builder()
                    .auctionId(auction.getId().toString())
                    .requestId(request.getRequestId())
                    .status("WON")
                    .campaignId(w.getId())
                    .bidAmount(w.getBidAmount())
                    .bids(bids)
                    .build();
        } else {
            log.info("Auction NO_BID: requestId={}", request.getRequestId());
            return AuctionResultDto.builder()
                    .auctionId(auction.getId().toString())
                    .requestId(request.getRequestId())
                    .status("NO_BID")
                    .message("No eligible campaigns found")
                    .bids(bids)
                    .build();
        }
    }

    public Optional<Auction> getAuctionById(Long id) {
        return auctionRepository.findById(id);
    }

    // null campaignTarget means "accept any value"
    private boolean matches(String campaignTarget, String requestValue) {
        return campaignTarget == null || campaignTarget.equalsIgnoreCase(requestValue);
    }
}

package com.bidstream.impression.service;

import com.bidstream.impression.dto.ImpressionWonEvent;
import com.bidstream.impression.model.Impression;
import com.bidstream.impression.repository.ImpressionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImpressionService {

    private final ImpressionRepository impressionRepository;

    public void processEvent(ImpressionWonEvent event) {
        // Idempotency guard: skip duplicate events by auctionId
        if (impressionRepository.existsByAuctionId(event.getAuctionId())) {
            log.warn("Duplicate impression event ignored for auctionId: {}", event.getAuctionId());
            return;
        }

        Impression impression = Impression.builder()
                .auctionId(event.getAuctionId())
                .requestId(event.getRequestId())
                .campaignId(event.getCampaignId())
                .publisherId(event.getPublisherId())
                .bidAmount(event.getBidAmount())
                .eventTimestamp(event.getTimestamp())
                .build();

        impressionRepository.save(impression);
        log.info("Impression persisted for auctionId: {}, campaign: {}", event.getAuctionId(), event.getCampaignId());
    }

    public List<Impression> getAllImpressions() {
        return impressionRepository.findAll();
    }

    public List<Impression> getImpressionsByCampaignId(String campaignId) {
        return impressionRepository.findByCampaignId(campaignId);
    }
}

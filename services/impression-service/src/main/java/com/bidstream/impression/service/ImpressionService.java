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
        // TODO: Add idempotency check — use existsByAuctionId to skip duplicate Kafka events
        // TODO: Map ImpressionWonEvent fields to an Impression entity
        // TODO: Save the Impression entity via impressionRepository
        // TODO: Log success with auctionId and campaignId
        log.warn("processEvent not yet implemented for auctionId: {}", event.getAuctionId());
    }

    public List<Impression> getAllImpressions() {
        return impressionRepository.findAll();
    }

    public List<Impression> getImpressionsByCampaignId(String campaignId) {
        return impressionRepository.findByCampaignId(campaignId);
    }
}

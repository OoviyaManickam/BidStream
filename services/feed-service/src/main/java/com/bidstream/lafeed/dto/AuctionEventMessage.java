package com.bidstream.lafeed.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Kafka message published by la-auction-service on topic la.auction-events.
 * Field shape MUST match the producer exactly (JSON, no type headers).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuctionEventMessage {
    private String eventId;      // "{auctionId}:{seq}" — idempotency key
    private Long auctionId;
    private Long seq;
    private String campaignName;
    private String kind;         // OPEN | BID | RETRACT | BUYNOW | CLOSE
    private String actorName;    // nullable (null for system events)
    private Double amount;       // nullable
    private String message;
    private String winner;       // nullable, set on CLOSE/BUYNOW
    private String previousBidder; // nullable, set on BID events
    private String createdAt;    // ISO Instant string
}

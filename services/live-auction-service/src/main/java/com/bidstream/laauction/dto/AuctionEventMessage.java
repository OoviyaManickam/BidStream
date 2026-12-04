package com.bidstream.laauction.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuctionEventMessage {
    private String eventId;      // "{auctionId}:{seq}" — idempotency key for the feed consumer
    private Long auctionId;
    private Long seq;
    private String campaignName;
    private String kind;         // OPEN | BID | RETRACT | BUYNOW | CLOSE
    private String actorName;    // null for system events
    private Double amount;
    private String message;
    private String winner;
    private String previousBidder; // set on BID events — who was outbid
    private String createdAt;    // ISO-8601 Instant
}

package com.bidstream.lanotification.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Mirror of the Kafka message published by live-auction-service.
 * Field names must match exactly (JSON, no type headers).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuctionEventMessage {
    private String eventId;
    private Long auctionId;
    private Long seq;
    private String campaignName;
    private String kind;           // OPEN | BID | RETRACT | BUYNOW | CLOSE
    private String actorName;      // bidder; null for system events
    private Double amount;
    private String message;
    private String winner;
    private String previousBidder; // set on BID events — who was just outbid
    private String createdAt;
}

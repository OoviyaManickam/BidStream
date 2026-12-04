package com.bidstream.labidding.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Kafka message published by live-auction-service on la.auction-events (JSON, no type headers). */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuctionEventMessage {
    private String eventId;        // "{auctionId}:{seq}"
    private Long auctionId;
    private Long seq;
    private String campaignName;
    private String kind;           // OPEN | BID | RETRACT | BUYNOW | CLOSE
    private String actorName;
    private Double amount;
    private String message;
    private String winner;         // set on CLOSE/BUYNOW
    private String previousBidder;
    private String createdAt;
}

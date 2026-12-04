package com.bidstream.lafeed.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "feed_events", indexes = {
    @Index(name = "idx_feed_auction_seq", columnList = "auctionId,seq")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeedEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Idempotency backstop: the producer's "{auctionId}:{seq}" — duplicate Kafka deliveries are dropped.
    @Column(nullable = false, unique = true)
    private String eventId;

    @Column(nullable = false)
    private Long auctionId;

    @Column(nullable = false)
    private Long seq;

    private String campaignName;

    @Column(nullable = false)
    private String kind;

    private String actorName;

    private Double amount;

    @Column(length = 400)
    private String message;

    private String winner;

    @Column(nullable = false)
    private Instant createdAt;
}

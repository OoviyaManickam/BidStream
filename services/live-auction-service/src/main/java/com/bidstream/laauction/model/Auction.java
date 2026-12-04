package com.bidstream.laauction.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "auctions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Auction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String campaignName;

    // Free-text description of what the auction is about (optional)
    @Column(length = 1000)
    private String description;

    // Username of the publisher (from JWT at publish time)
    private String ownerName;

    // Hard deadline — the auction always closes by this instant
    private Instant endTime;

    // SCHEDULED -> OPEN -> CLOSED
    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private Instant startTime;

    @Column(nullable = false)
    private Double startingPrice;

    @Column(nullable = false)
    private Double minIncrement;

    @Column(nullable = false)
    private Double buyNowPrice;

    @Column(nullable = false)
    private Integer antiSnipeSeconds;

    @Builder.Default
    private Double currentHighAmount = 0.0;

    private String currentHighBidder;

    private String winnerName;

    // null until first bid starts the soft-close countdown
    private Instant settleDeadline;

    private Instant closedAt;

    @Builder.Default
    private Long eventSeq = 0L;

    // Optimistic locking — prevents lost updates under concurrent bids
    @Version
    private Long version;
}

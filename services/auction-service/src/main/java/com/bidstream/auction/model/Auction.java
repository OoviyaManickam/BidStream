package com.bidstream.auction.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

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

    @Column(name = "request_id", nullable = false)
    private String requestId;

    @Column(name = "winning_campaign_id")
    private String winningCampaignId;

    @Column(name = "winning_bid_amount")
    private Double winningBidAmount;

    // "WON", "NO_BID", "DEGRADED"
    private String status;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime timestamp;
}

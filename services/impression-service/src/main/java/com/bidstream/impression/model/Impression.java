package com.bidstream.impression.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "impressions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Impression {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Unique constraint ensures idempotent event consumption
    @Column(name = "auction_id", unique = true, nullable = false)
    private String auctionId;

    @Column(name = "request_id")
    private String requestId;

    @Column(name = "campaign_id")
    private String campaignId;

    @Column(name = "publisher_id")
    private String publisherId;

    @Column(name = "bid_amount")
    private Double bidAmount;

    @CreationTimestamp
    @Column(name = "received_at", updatable = false)
    private LocalDateTime receivedAt;

    @Column(name = "event_timestamp")
    private String eventTimestamp;
}

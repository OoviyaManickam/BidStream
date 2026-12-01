package com.bidstream.bidrequest.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "bid_requests")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BidRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", unique = true, nullable = false)
    private String requestId;

    @Column(name = "publisher_id", nullable = false)
    private String publisherId;

    @Column(name = "ad_slot_id", nullable = false)
    private String adSlotId;

    private String country;
    private String device;
    private String category;

    @CreationTimestamp
    @Column(name = "timestamp", updatable = false)
    private LocalDateTime timestamp;

    @Builder.Default
    private String status = "PENDING";
}

package com.bidstream.lanotification.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "notifications",
        uniqueConstraints = @UniqueConstraint(columnNames = "source_event_id"))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String username;      // who receives this notification
    private Long auctionId;
    private String auctionName;
    private String type;          // OUTBID | WON | BID_ACCEPTED | AUCTION_CLOSED
    private String message;

    @Builder.Default
    private boolean read = false;

    private Instant createdAt;

    @Column(name = "source_event_id", unique = true)
    private String sourceEventId; // idempotency — Kafka eventId that generated this
}

package com.bidstream.labidding.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "bids")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Bid {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long auctionId;

    @Column(nullable = false)
    private String bidderName;

    @Column(nullable = false)
    private Double amount;

    // ACCEPTED | REJECTED | RETRACT
    @Column(nullable = false)
    private String outcome;

    @Builder.Default
    private Instant createdAt = Instant.now();
}

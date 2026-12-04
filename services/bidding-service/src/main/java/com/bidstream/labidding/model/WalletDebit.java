package com.bidstream.labidding.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/** One row per winning-auction debit. eventId (auctionId:seq) is the idempotency key. */
@Entity
@Table(name = "wallet_debits")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WalletDebit {

    @Id
    private String eventId;

    @Column(nullable = false)
    private String username;

    @Column(nullable = false)
    private Double amount;

    @Builder.Default
    private Instant at = Instant.now();
}

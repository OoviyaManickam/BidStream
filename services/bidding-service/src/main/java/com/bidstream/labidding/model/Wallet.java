package com.bidstream.labidding.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "wallets")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Wallet {

    @Id
    private String username;

    @Column(nullable = false)
    private Double balance;

    // Optimistic lock — guards concurrent debit/top-up on the same wallet
    @Version
    private Long version;
}

package com.bidstream.auction.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "campaigns")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Campaign {

    @Id
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(name = "bid_amount", nullable = false)
    private Double bidAmount;

    // Null means "matches any country"
    @Column(name = "target_country")
    private String targetCountry;

    // Null means "matches any device"
    @Column(name = "target_device")
    private String targetDevice;

    // Null means "matches any category"
    @Column(name = "target_category")
    private String targetCategory;

    @Builder.Default
    private Boolean active = true;
}

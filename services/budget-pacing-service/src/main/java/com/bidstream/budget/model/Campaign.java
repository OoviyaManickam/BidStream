package com.bidstream.budget.model;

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

    @Column(name = "daily_budget", nullable = false)
    private Double dailyBudget;

    @Column(name = "remaining_budget", nullable = false)
    private Double remainingBudget;

    @Builder.Default
    private Boolean active = true;
}

package com.bidstream.labidding.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PlaceBidRequest(
        @NotNull(message = "amount is required")
        @Positive(message = "amount must be positive")
        Double amount
) {}

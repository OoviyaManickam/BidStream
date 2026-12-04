package com.bidstream.laauction.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;

public record PublishAuctionRequest(
        @NotBlank(message = "campaignName is required") String campaignName,
        @NotNull @Positive(message = "startingPrice must be positive") Double startingPrice,
        @NotNull @Positive(message = "minIncrement must be positive") Double minIncrement,
        @NotNull @Positive(message = "buyNowPrice must be positive") Double buyNowPrice,
        // null = open immediately
        Instant startAt,
        @NotNull @Positive(message = "antiSnipeSeconds must be positive") Integer antiSnipeSeconds,
        // hard end deadline — required
        @NotNull(message = "endAt is required") Instant endAt,
        // optional free-text description of the auction
        String description
) {}

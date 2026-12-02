package com.bidstream.labidding.dto;

public record BidResultDto(
        boolean accepted,
        String status,
        double currentHigh,
        String currentHighBidder,
        String winner,
        boolean closed,
        double minNextBid,
        String reason
) {}

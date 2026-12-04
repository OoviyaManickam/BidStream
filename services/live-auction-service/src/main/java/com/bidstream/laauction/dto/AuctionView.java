package com.bidstream.laauction.dto;

public record AuctionView(
        Long id,
        String campaignName,
        String ownerName,
        String description,
        String status,
        double startingPrice,
        double minIncrement,
        double buyNowPrice,
        double currentHighAmount,
        String currentHighBidder,
        double minNextBid,
        Long secondsUntilStart,
        Long secondsLeft,
        String winnerName
) {}

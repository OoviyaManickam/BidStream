package com.bidstream.lafeed.dto;

import java.time.Instant;
import java.util.List;

public record HistoryView(
        String username,
        List<BidRow> bids,
        List<WinRow> wins
) {
    public record BidRow(Long auctionId, String campaignName, double amount, Instant at) {}
    public record WinRow(Long auctionId, String campaignName, double amount) {}
}

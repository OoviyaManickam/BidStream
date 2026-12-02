package com.bidstream.auction.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuctionResultDto {
    private String auctionId;
    private String requestId;
    private String status;
    private String campaignId;
    private Double bidAmount;
    private String message;
    // Full list of campaigns that competed in this auction (sorted by bid, highest first)
    private List<CampaignBid> bids;
}

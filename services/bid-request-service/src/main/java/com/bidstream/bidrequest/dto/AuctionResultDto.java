package com.bidstream.bidrequest.dto;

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
    // Competing campaigns from the auction, passed through from auction-service
    private List<CampaignBid> bids;
}

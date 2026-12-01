package com.bidstream.auction.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImpressionWonEvent {
    private String auctionId;
    private String requestId;
    private String campaignId;
    private String publisherId;
    private Double bidAmount;
    private String timestamp;
}

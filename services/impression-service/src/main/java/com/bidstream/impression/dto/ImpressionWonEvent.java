package com.bidstream.impression.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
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

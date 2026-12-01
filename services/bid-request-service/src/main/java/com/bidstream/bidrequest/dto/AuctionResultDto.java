package com.bidstream.bidrequest.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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
}

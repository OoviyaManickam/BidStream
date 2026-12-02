package com.bidstream.bidrequest.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CampaignBid {
    private String campaignId;
    private Double bidAmount;
    // WON = highest eligible bid, OUTBID = eligible but lost, INELIGIBLE = matched targeting but no budget
    private String status;
}

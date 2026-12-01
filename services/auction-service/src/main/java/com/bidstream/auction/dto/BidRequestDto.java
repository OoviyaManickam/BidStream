package com.bidstream.auction.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BidRequestDto {
    private String requestId;
    private String publisherId;
    private String adSlotId;
    private String country;
    private String device;
    private String category;
}

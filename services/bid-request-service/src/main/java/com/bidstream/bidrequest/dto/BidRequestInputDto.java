package com.bidstream.bidrequest.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BidRequestInputDto {
    private String requestId;
    private String publisherId;
    private String adSlotId;
    private String country;
    private String device;
    private String category;
}

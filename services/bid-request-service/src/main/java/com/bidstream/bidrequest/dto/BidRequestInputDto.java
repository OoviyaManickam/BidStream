package com.bidstream.bidrequest.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BidRequestInputDto {

    @NotBlank(message = "requestId is required")
    private String requestId;

    @NotBlank(message = "publisherId is required")
    private String publisherId;

    @NotBlank(message = "adSlotId is required")
    private String adSlotId;

    @NotBlank(message = "country is required")
    private String country;

    @NotBlank(message = "device is required")
    private String device;

    @NotBlank(message = "category is required")
    private String category;
}

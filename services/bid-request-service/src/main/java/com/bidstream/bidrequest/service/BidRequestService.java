package com.bidstream.bidrequest.service;

import com.bidstream.bidrequest.dto.AuctionResultDto;
import com.bidstream.bidrequest.dto.BidRequestInputDto;
import com.bidstream.bidrequest.model.BidRequest;
import com.bidstream.bidrequest.repository.BidRequestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BidRequestService {

    private final BidRequestRepository bidRequestRepository;
    private final RestTemplate restTemplate;

    @Value("${auction.service.url}")
    private String auctionServiceUrl;

    public AuctionResultDto submitBidRequest(BidRequestInputDto dto) {
        log.info("Processing bid request: {}", dto.getRequestId());

        // Idempotency: return existing result if requestId already processed
        Optional<BidRequest> existing = bidRequestRepository.findByRequestId(dto.getRequestId());
        if (existing.isPresent()) {
            log.info("Duplicate requestId detected: {}. Returning cached status.", dto.getRequestId());
            return AuctionResultDto.builder()
                    .requestId(dto.getRequestId())
                    .status(existing.get().getStatus())
                    .message("Request already processed")
                    .build();
        }

        // Persist the bid request
        BidRequest bidRequest = BidRequest.builder()
                .requestId(dto.getRequestId())
                .publisherId(dto.getPublisherId())
                .adSlotId(dto.getAdSlotId())
                .country(dto.getCountry())
                .device(dto.getDevice())
                .category(dto.getCategory())
                .status("PENDING")
                .build();
        bidRequestRepository.save(bidRequest);

        // TODO: Call Auction Service synchronously
        // AuctionResultDto result = restTemplate.postForObject(
        //     auctionServiceUrl + "/api/auctions",
        //     dto,
        //     AuctionResultDto.class
        // );

        // Stub response until auction service integration is wired
        AuctionResultDto result = AuctionResultDto.builder()
                .requestId(dto.getRequestId())
                .status("PENDING")
                .message("TODO: integrate with auction service at " + auctionServiceUrl)
                .build();

        // Update status after auction
        bidRequest.setStatus("PROCESSED");
        bidRequestRepository.save(bidRequest);

        log.info("Bid request {} processed with status: {}", dto.getRequestId(), result.getStatus());
        return result;
    }

    public BidRequest getByRequestId(String requestId) {
        return bidRequestRepository.findByRequestId(requestId)
                .orElseThrow(() -> new RuntimeException("Bid request not found: " + requestId));
    }
}

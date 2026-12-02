package com.bidstream.bidrequest.controller;

import com.bidstream.bidrequest.dto.AuctionResultDto;
import com.bidstream.bidrequest.dto.BidRequestInputDto;
import com.bidstream.bidrequest.model.BidRequest;
import com.bidstream.bidrequest.service.BidRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/api/bid-requests")
@RequiredArgsConstructor
@Tag(name = "Bid Request Service", description = "Accept and route incoming ad bid requests")
public class BidRequestController {

    private final BidRequestService bidRequestService;

    @PostMapping
    @Operation(summary = "Submit a bid request", description = "Validates and forwards a bid request to the auction engine")
    public ResponseEntity<AuctionResultDto> submitBidRequest(@Valid @RequestBody BidRequestInputDto dto) {
        AuctionResultDto result = bidRequestService.submitBidRequest(dto);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{requestId}")
    @Operation(summary = "Get bid request by ID")
    public ResponseEntity<BidRequest> getByRequestId(@PathVariable String requestId) {
        BidRequest bidRequest = bidRequestService.getByRequestId(requestId);
        return ResponseEntity.ok(bidRequest);
    }

    @GetMapping("/health")
    @Operation(summary = "Health check")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "bid-request-service"
        ));
    }
}

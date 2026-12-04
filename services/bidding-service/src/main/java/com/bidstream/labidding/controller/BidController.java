package com.bidstream.labidding.controller;

import com.bidstream.laauction.grpc.BidResult;
import com.bidstream.labidding.dto.BidResultDto;
import com.bidstream.labidding.dto.PlaceBidRequest;
import com.bidstream.labidding.model.Bid;
import com.bidstream.labidding.repository.BidRepository;
import com.bidstream.labidding.service.AuctionGrpcClient;
import com.bidstream.labidding.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/bids")
@RequiredArgsConstructor
public class BidController {

    private final AuctionGrpcClient grpcClient;
    private final BidRepository bidRepository;
    private final WalletService walletService;

    @PostMapping("/{auctionId}")
    public BidResultDto bid(@PathVariable long auctionId,
                            @Valid @RequestBody PlaceBidRequest req,
                            @AuthenticationPrincipal String username) {
        if (!walletService.canAfford(username, req.amount())) {
            bidRepository.save(Bid.builder()
                    .auctionId(auctionId).bidderName(username).amount(req.amount())
                    .outcome("REJECTED").build());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, String.format(
                    "Insufficient balance — you have $%.2f, your bid was $%.2f",
                    walletService.balance(username), req.amount()));
        }
        BidResult r = grpcClient.applyBid(auctionId, username, req.amount());
        bidRepository.save(Bid.builder()
                .auctionId(auctionId).bidderName(username).amount(req.amount())
                .outcome(r.getAccepted() ? "ACCEPTED" : "REJECTED").build());
        if (!r.getAccepted()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    r.getReason() != null && !r.getReason().isBlank() ? r.getReason() : "Bid rejected");
        }
        return map(r);
    }

    @PostMapping("/{auctionId}/retract")
    public BidResultDto retract(@PathVariable long auctionId, @AuthenticationPrincipal String username) {
        BidResult r = grpcClient.retract(auctionId, username);
        bidRepository.save(Bid.builder()
                .auctionId(auctionId).bidderName(username).amount(0.0).outcome("RETRACT").build());
        return map(r);
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "bidding-service");
    }

    private BidResultDto map(BidResult r) {
        return new BidResultDto(r.getAccepted(), r.getStatus(), r.getCurrentHigh(),
                r.getCurrentHighBidder(), r.getWinner(), r.getClosed(), r.getMinNextBid(), r.getReason());
    }
}

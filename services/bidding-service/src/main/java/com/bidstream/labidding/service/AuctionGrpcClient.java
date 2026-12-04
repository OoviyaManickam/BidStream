package com.bidstream.labidding.service;

import com.bidstream.laauction.grpc.ApplyBidRequest;
import com.bidstream.laauction.grpc.AuctionBidServiceGrpc;
import com.bidstream.laauction.grpc.BidResult;
import com.bidstream.laauction.grpc.RetractRequest;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class AuctionGrpcClient {

    @GrpcClient("auction-bid")
    private AuctionBidServiceGrpc.AuctionBidServiceBlockingStub stub;

    @CircuitBreaker(name = "auctionService", fallbackMethod = "applyFallback")
    public BidResult applyBid(long auctionId, String bidder, double amount) {
        log.info("[gRPC → AuctionService] applyBid: auction={}, bidder={}, amount=${}", auctionId, bidder, amount);
        BidResult r = stub.withDeadlineAfter(3, TimeUnit.SECONDS).applyBid(
                ApplyBidRequest.newBuilder().setAuctionId(auctionId).setBidder(bidder).setAmount(amount).build());
        log.info("[gRPC ← AuctionService] accepted={} high=${} status={}", r.getAccepted(), r.getCurrentHigh(), r.getStatus());
        return r;
    }

    public BidResult applyFallback(long auctionId, String bidder, double amount, Exception ex) {
        log.warn("[FALLBACK] applyBid unavailable for auction={} → {}", auctionId, ex.getMessage());
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Bidding temporarily unavailable (auction service degraded)");
    }

    @CircuitBreaker(name = "auctionService", fallbackMethod = "retractFallback")
    public BidResult retract(long auctionId, String bidder) {
        log.info("[gRPC → AuctionService] retract: auction={}, bidder={}", auctionId, bidder);
        return stub.withDeadlineAfter(3, TimeUnit.SECONDS).retract(
                RetractRequest.newBuilder().setAuctionId(auctionId).setBidder(bidder).build());
    }

    public BidResult retractFallback(long auctionId, String bidder, Exception ex) {
        log.warn("[FALLBACK] retract unavailable for auction={} → {}", auctionId, ex.getMessage());
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Retract temporarily unavailable (auction service degraded)");
    }
}

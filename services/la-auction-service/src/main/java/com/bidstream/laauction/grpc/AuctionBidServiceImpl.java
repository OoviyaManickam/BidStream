package com.bidstream.laauction.grpc;

import com.bidstream.laauction.service.AuctionService;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;

@GrpcService
@RequiredArgsConstructor
@Slf4j
public class AuctionBidServiceImpl extends AuctionBidServiceGrpc.AuctionBidServiceImplBase {

    private final AuctionService auctionService;

    @Override
    public void applyBid(ApplyBidRequest request, StreamObserver<BidResult> responseObserver) {
        AuctionService.BidOutcome o = auctionService.applyBid(
                request.getAuctionId(), request.getBidder(), request.getAmount());
        responseObserver.onNext(toResult(o));
        responseObserver.onCompleted();
    }

    @Override
    public void retract(RetractRequest request, StreamObserver<BidResult> responseObserver) {
        AuctionService.BidOutcome o = auctionService.retract(request.getAuctionId(), request.getBidder());
        responseObserver.onNext(toResult(o));
        responseObserver.onCompleted();
    }

    private BidResult toResult(AuctionService.BidOutcome o) {
        var a = o.auction();
        BidResult.Builder b = BidResult.newBuilder()
                .setAccepted(o.accepted())
                .setClosed(o.closed());
        if (a != null) {
            b.setStatus(nz(a.getStatus()))
             .setCurrentHigh(a.getCurrentHighAmount() != null ? a.getCurrentHighAmount() : 0.0)
             .setCurrentHighBidder(nz(a.getCurrentHighBidder()))
             .setWinner(nz(a.getWinnerName()))
             .setMinNextBid(auctionService.minNextBid(a));
        }
        if (o.reason() != null) b.setReason(o.reason());
        return b.build();
    }

    private String nz(String s) { return s == null ? "" : s; }
}

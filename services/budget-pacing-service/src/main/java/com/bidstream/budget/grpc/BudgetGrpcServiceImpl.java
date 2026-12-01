package com.bidstream.budget.grpc;

import com.bidstream.budget.dto.BudgetEligibilityDto;
import com.bidstream.budget.service.BudgetService;
import com.bidstream.grpc.BudgetEligibilityRequest;
import com.bidstream.grpc.BudgetEligibilityResponse;
import com.bidstream.grpc.BudgetServiceGrpc;
import com.bidstream.grpc.DeductBudgetRequest;
import com.bidstream.grpc.DeductBudgetResponse;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;

@GrpcService
@RequiredArgsConstructor
@Slf4j
public class BudgetGrpcServiceImpl extends BudgetServiceGrpc.BudgetServiceImplBase {

    private final BudgetService budgetService;

    @Override
    public void checkEligibility(BudgetEligibilityRequest request,
                                 StreamObserver<BudgetEligibilityResponse> responseObserver) {
        log.debug("gRPC checkEligibility for campaign: {}", request.getCampaignId());
        BudgetEligibilityDto dto = budgetService.checkEligibility(request.getCampaignId());

        BudgetEligibilityResponse response = BudgetEligibilityResponse.newBuilder()
                .setCampaignId(dto.getCampaignId())
                .setEligible(dto.isEligible())
                .setRemainingBudget(dto.getRemainingBudget() != null ? dto.getRemainingBudget() : 0.0)
                .setStatus(dto.getStatus())
                .setMessage(dto.getMessage() != null ? dto.getMessage() : "")
                .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }

    @Override
    public void deductBudget(DeductBudgetRequest request,
                             StreamObserver<DeductBudgetResponse> responseObserver) {
        log.debug("gRPC deductBudget for campaign: {}, amount: {}", request.getCampaignId(), request.getAmount());
        BudgetEligibilityDto dto = budgetService.deductBudget(request.getCampaignId(), request.getAmount());

        DeductBudgetResponse response = DeductBudgetResponse.newBuilder()
                .setCampaignId(dto.getCampaignId())
                .setEligible(dto.isEligible())
                .setRemainingBudget(dto.getRemainingBudget() != null ? dto.getRemainingBudget() : 0.0)
                .setStatus(dto.getStatus())
                .setMessage(dto.getMessage() != null ? dto.getMessage() : "")
                .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }
}

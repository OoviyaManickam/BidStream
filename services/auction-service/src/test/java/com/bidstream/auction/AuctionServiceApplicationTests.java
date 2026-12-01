package com.bidstream.auction;

import com.bidstream.auction.dto.BidRequestDto;
import com.bidstream.auction.repository.AuctionRepository;
import com.bidstream.auction.repository.CampaignRepository;
import com.bidstream.auction.service.AuctionService;
import com.bidstream.auction.service.BudgetServiceClient;
import com.bidstream.auction.dto.BudgetEligibilityDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest
class AuctionServiceApplicationTests {

    @Autowired
    private AuctionService auctionService;

    @Autowired
    private CampaignRepository campaignRepository;

    @MockBean
    private BudgetServiceClient budgetServiceClient;

    @Test
    void highestEligibleCampaignWins() {
        when(budgetServiceClient.checkEligibility(anyString())).thenReturn(
                BudgetEligibilityDto.builder().eligible(true).remainingBudget(5000.0).status("OK").build()
        );

        BidRequestDto req = BidRequestDto.builder()
                .requestId("auction-test-001")
                .publisherId("pub-1")
                .country("IN")
                .device("mobile")
                .category("sports")
                .build();

        var result = auctionService.runAuction(req);
        assertThat(result.getStatus()).isEqualTo("WON");
        // campaign-101 has highest bid (5.25) for IN/mobile/sports
        assertThat(result.getCampaignId()).isEqualTo("campaign-101");
    }

    @Test
    void budgetServiceUnavailableReturnsDegraded() {
        when(budgetServiceClient.checkEligibility(anyString())).thenReturn(
                BudgetEligibilityDto.builder().eligible(false).status("DEGRADED")
                        .message("Budget service temporarily unavailable").build()
        );

        BidRequestDto req = BidRequestDto.builder()
                .requestId("auction-test-002")
                .publisherId("pub-1")
                .country("IN")
                .device("mobile")
                .category("sports")
                .build();

        var result = auctionService.runAuction(req);
        assertThat(result.getStatus()).isEqualTo("NO_BID");
    }

    @Test
    void noMatchingCampaignReturnsNoBid() {
        BidRequestDto req = BidRequestDto.builder()
                .requestId("auction-test-003")
                .publisherId("pub-1")
                .country("US")
                .device("tablet")
                .category("gaming") // no campaign targets gaming
                .build();

        var result = auctionService.runAuction(req);
        assertThat(result.getStatus()).isEqualTo("NO_BID");
    }
}

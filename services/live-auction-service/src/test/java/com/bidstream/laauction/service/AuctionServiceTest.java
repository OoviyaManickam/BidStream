package com.bidstream.laauction.service;

import com.bidstream.laauction.dto.AuctionView;
import com.bidstream.laauction.dto.PublishAuctionRequest;
import com.bidstream.laauction.kafka.AuctionEventProducer;
import com.bidstream.laauction.model.Auction;
import com.bidstream.laauction.repository.AuctionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuctionServiceTest {

    AuctionRepository repo;
    AuctionEventProducer producer;
    StringRedisTemplate redis;
    ValueOperations<String, String> valueOps;
    AuctionService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setup() {
        repo = mock(AuctionRepository.class);
        producer = mock(AuctionEventProducer.class);
        redis = mock(StringRedisTemplate.class);
        valueOps = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(valueOps);
        when(repo.save(any(Auction.class))).thenAnswer(inv -> inv.getArgument(0));
        service = new AuctionService(repo, producer, redis);
    }

    private Auction openAuction(String owner) {
        return Auction.builder()
                .id(1L).campaignName("Nike").status("OPEN")
                .startTime(Instant.now()).startingPrice(50.0).minIncrement(5.0)
                .buyNowPrice(200.0).antiSnipeSeconds(30).currentHighAmount(0.0)
                .ownerName(owner).endTime(Instant.now().plusSeconds(3600)).eventSeq(0L)
                .build();
    }

    @Test
    void ownerCannotBidOnOwnAuction() {
        Auction a = openAuction("alice");
        when(repo.findById(1L)).thenReturn(Optional.of(a));

        AuctionService.BidOutcome o = service.applyBid(1L, "alice", 100.0);

        assertThat(o.accepted()).isFalse();
        assertThat(o.reason()).contains("your own auction");
    }

    @Test
    void nonOwnerBidIsAccepted() {
        Auction a = openAuction("alice");
        when(repo.findById(1L)).thenReturn(Optional.of(a));

        AuctionService.BidOutcome o = service.applyBid(1L, "bob", 100.0);

        assertThat(o.accepted()).isTrue();
        assertThat(a.getCurrentHighBidder()).isEqualTo("bob");
    }

    @Test
    void publishPersistsOwnerAndEndTime() {
        Instant end = Instant.now().plusSeconds(3600);
        PublishAuctionRequest req = new PublishAuctionRequest(
                "Nike", 50.0, 5.0, 200.0, null, 30, end, "Prime homepage slot");

        AuctionView v = service.publish(req, "alice");

        assertThat(v.ownerName()).isEqualTo("alice");
        assertThat(v.description()).isEqualTo("Prime homepage slot");
        ArgumentCaptor<Auction> cap = ArgumentCaptor.forClass(Auction.class);
        verify(repo, atLeastOnce()).save(cap.capture());
        assertThat(cap.getValue().getOwnerName()).isEqualTo("alice");
        assertThat(cap.getValue().getDescription()).isEqualTo("Prime homepage slot");
        assertThat(cap.getValue().getEndTime()).isEqualTo(end);
    }

    @Test
    void publishRejectsEndNotAfterStart() {
        Instant start = Instant.now().plusSeconds(600);
        Instant end = Instant.now().plusSeconds(300); // before start
        PublishAuctionRequest req = new PublishAuctionRequest(
                "Nike", 50.0, 5.0, 200.0, start, 30, end, "x");

        assertThatThrownBy(() -> service.publish(req, "alice"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("endAt");
    }

    @Test
    void schedulerClosesAtEndTimeEvenWithNoBids() {
        Auction a = openAuction("alice");
        a.setSettleDeadline(null);                      // no bids placed
        a.setEndTime(Instant.now().minusSeconds(1));    // hard deadline already passed
        when(repo.findByStatus("SCHEDULED")).thenReturn(List.of());
        when(repo.findByStatus("OPEN")).thenReturn(List.of(a));

        service.tick();

        assertThat(a.getStatus()).isEqualTo("CLOSED");
    }

    @Test
    void ownerCannotRetractOnOwnAuction() {
        Auction a = openAuction("alice");
        when(repo.findById(1L)).thenReturn(Optional.of(a));

        AuctionService.BidOutcome o = service.retract(1L, "alice");

        assertThat(o.accepted()).isFalse();
        assertThat(o.reason()).contains("your own auction");
    }

    @Test
    void softCloseIsCappedAtEndTime() {
        Auction a = openAuction("alice");
        a.setEndTime(Instant.now().plusSeconds(5));   // 5s hard end
        a.setAntiSnipeSeconds(60);                    // anti-snipe would push 60s out
        when(repo.findById(1L)).thenReturn(Optional.of(a));

        service.applyBid(1L, "bob", 100.0);

        assertThat(a.getSettleDeadline()).isBeforeOrEqualTo(a.getEndTime());
    }

    @Test
    void toViewShowsEndTimeCountdownBeforeFirstBid() {
        Auction a = openAuction("alice");
        a.setSettleDeadline(null);  // no bids yet

        AuctionView v = service.toView(a);

        assertThat(v.secondsLeft()).isNotNull().isPositive();
    }
}

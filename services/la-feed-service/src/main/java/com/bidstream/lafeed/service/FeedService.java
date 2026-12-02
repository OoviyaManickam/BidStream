package com.bidstream.lafeed.service;

import com.bidstream.lafeed.dto.AuctionEventMessage;
import com.bidstream.lafeed.dto.EventView;
import com.bidstream.lafeed.dto.HistoryView;
import com.bidstream.lafeed.model.FeedEvent;
import com.bidstream.lafeed.repository.FeedEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class FeedService {

    private final FeedEventRepository repository;

    /** Idempotent ingest: duplicate Kafka deliveries (same eventId) are dropped. */
    public void ingest(AuctionEventMessage e) {
        if (e.getEventId() != null && repository.existsByEventId(e.getEventId())) {
            log.warn("Duplicate auction event ignored: {}", e.getEventId());
            return;
        }
        repository.save(FeedEvent.builder()
                .eventId(e.getEventId())
                .auctionId(e.getAuctionId())
                .seq(e.getSeq())
                .campaignName(e.getCampaignName())
                .kind(e.getKind())
                .actorName(e.getActorName())
                .amount(e.getAmount())
                .message(e.getMessage())
                .winner(e.getWinner())
                .createdAt(parse(e.getCreatedAt()))
                .build());
        log.info("Persisted feed event {} ({}) for auction {}", e.getEventId(), e.getKind(), e.getAuctionId());
    }

    public List<EventView> feed(Long auctionId, long sinceSeq) {
        return repository.findByAuctionIdAndSeqGreaterThanOrderBySeqAsc(auctionId, sinceSeq).stream()
                .map(f -> new EventView(f.getSeq(), f.getKind(), f.getActorName(), f.getAmount(), f.getMessage(), f.getCreatedAt()))
                .toList();
    }

    public HistoryView history(String username) {
        List<HistoryView.BidRow> bids = repository.findByKindAndActorNameOrderByCreatedAtDesc("BID", username).stream()
                .map(f -> new HistoryView.BidRow(f.getAuctionId(), f.getCampaignName(),
                        f.getAmount() != null ? f.getAmount() : 0.0, f.getCreatedAt()))
                .toList();
        List<HistoryView.WinRow> wins = repository.findByKindInAndWinner(List.of("CLOSE", "BUYNOW"), username).stream()
                .map(f -> new HistoryView.WinRow(f.getAuctionId(), f.getCampaignName(),
                        f.getAmount() != null ? f.getAmount() : 0.0))
                .toList();
        return new HistoryView(username, bids, wins);
    }

    private Instant parse(String iso) {
        try {
            return iso != null ? Instant.parse(iso) : Instant.now();
        } catch (Exception ex) {
            return Instant.now();
        }
    }
}

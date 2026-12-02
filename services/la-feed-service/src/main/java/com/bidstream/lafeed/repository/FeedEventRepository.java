package com.bidstream.lafeed.repository;

import com.bidstream.lafeed.model.FeedEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeedEventRepository extends JpaRepository<FeedEvent, Long> {
    boolean existsByEventId(String eventId);
    List<FeedEvent> findByAuctionIdAndSeqGreaterThanOrderBySeqAsc(Long auctionId, Long seq);
    List<FeedEvent> findByKindAndActorNameOrderByCreatedAtDesc(String kind, String actorName);
    List<FeedEvent> findByKindInAndWinner(List<String> kinds, String winner);
}

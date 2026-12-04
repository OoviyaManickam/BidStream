package com.bidstream.laauction.service;

import com.bidstream.laauction.dto.AuctionEventMessage;
import com.bidstream.laauction.dto.AuctionView;
import com.bidstream.laauction.dto.PublishAuctionRequest;
import com.bidstream.laauction.kafka.AuctionEventProducer;
import com.bidstream.laauction.model.Auction;
import com.bidstream.laauction.repository.AuctionRepository;
import jakarta.persistence.OptimisticLockException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuctionService {

    private final AuctionRepository auctionRepository;
    private final AuctionEventProducer eventProducer;
    private final StringRedisTemplate redis;

    private static final String CACHE_PREFIX = "la:auction:";
    private static final Duration CACHE_TTL = Duration.ofSeconds(10);

    private final Map<Long, ReentrantLock> locks = new ConcurrentHashMap<>();
    private ReentrantLock lockFor(Long id) { return locks.computeIfAbsent(id, k -> new ReentrantLock()); }

    /** Outcome of a bid/retract, mapped to the gRPC BidResult by the service impl. */
    public record BidOutcome(boolean accepted, String reason, boolean closed, Auction auction) {}

    // ---------- REST ----------

    @Transactional
    public AuctionView publish(PublishAuctionRequest req, String publisher) {
        Instant now = Instant.now();
        boolean openNow = req.startAt() == null || !req.startAt().isAfter(now);
        Instant effectiveStart = openNow ? now : req.startAt();
        if (req.endAt() == null || !req.endAt().isAfter(effectiveStart)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "endAt must be after the auction start time");
        }
        Auction a = Auction.builder()
                .campaignName(req.campaignName())
                .description(req.description())
                .ownerName(publisher)
                .status(openNow ? "OPEN" : "SCHEDULED")
                .startTime(openNow ? now : req.startAt())
                .startingPrice(req.startingPrice())
                .minIncrement(req.minIncrement())
                .buyNowPrice(req.buyNowPrice())
                .antiSnipeSeconds(req.antiSnipeSeconds())
                .endTime(req.endAt())
                .currentHighAmount(0.0)
                .eventSeq(0L)
                .build();
        a = auctionRepository.save(a);
        if (openNow) {
            appendAndPublish(a, "OPEN", null, null, "Auction room is open — first bid starts the countdown", null, null);
            auctionRepository.save(a);
        }
        log.info("Published auction {} ({}) by {} — status {}", a.getId(), a.getCampaignName(), publisher, a.getStatus());
        return toView(a);
    }

    public List<AuctionView> listAuctions() {
        return auctionRepository.findAllByOrderByStartTimeAsc().stream().map(this::toView).toList();
    }

    public AuctionView getAuction(Long id) {
        Auction a = require(id);
        // Redis read-through for the hot "current high" value
        String cached = redis.opsForValue().get(CACHE_PREFIX + id);
        if (cached != null) {
            log.debug("[REDIS] cache hit for auction {} high={}", id, cached);
        }
        return toView(a);
    }

    // ---------- Bidding (called via gRPC) ----------

    @Transactional
    public BidOutcome applyBid(Long auctionId, String bidder, double amount) {
        ReentrantLock lock = lockFor(auctionId);
        lock.lock();
        try {
            Auction a = require(auctionId);
            if (a.getOwnerName() != null && a.getOwnerName().equals(bidder)) {
                return new BidOutcome(false, "You can't bid on your own auction.", false, a);
            }
            if (!"OPEN".equals(a.getStatus())) {
                return new BidOutcome(false, "Auction is not open for bidding", false, a);
            }
            double minNext = minNextBid(a);
            if (amount < minNext) {
                return new BidOutcome(false,
                        String.format("Bid must be at least %s (current high %s + raise %s)",
                                money(minNext), money(a.getCurrentHighAmount()), money(a.getMinIncrement())),
                        false, a);
            }
            boolean buyNow = amount >= a.getBuyNowPrice();
            double accepted = buyNow ? a.getBuyNowPrice() : amount;

            String previousBidder = a.getCurrentHighBidder();
            a.setCurrentHighAmount(accepted);
            a.setCurrentHighBidder(bidder);
            appendAndPublish(a, "BID", bidder, accepted, bidder + " bid " + money(accepted), null, previousBidder);

            if (buyNow) {
                appendAndPublish(a, "BUYNOW", bidder, accepted, bidder + " hit the buy-now price — instant win!", null, null);
                closeNow(a, bidder);
            } else {
                Instant softClose = Instant.now().plusSeconds(a.getAntiSnipeSeconds());
                a.setSettleDeadline(a.getEndTime() != null && softClose.isAfter(a.getEndTime())
                        ? a.getEndTime() : softClose);
            }
            auctionRepository.save(a);
            writeCache(a);
            return new BidOutcome(true, null, "CLOSED".equals(a.getStatus()), a);
        } catch (OptimisticLockException | OptimisticLockingFailureException ex) {
            return new BidOutcome(false, "Another bid landed first — please retry", false, require(auctionId));
        } finally {
            lock.unlock();
        }
    }

    @Transactional
    public BidOutcome retract(Long auctionId, String bidder) {
        ReentrantLock lock = lockFor(auctionId);
        lock.lock();
        try {
            Auction a = require(auctionId);
            if (a.getOwnerName() != null && a.getOwnerName().equals(bidder)) {
                return new BidOutcome(false, "You can't retract on your own auction.", false, a);
            }
            if (!"OPEN".equals(a.getStatus())) {
                return new BidOutcome(false, "Auction is not open", false, a);
            }
            appendAndPublish(a, "RETRACT", bidder, null, bidder + " is out", null, null);
            auctionRepository.save(a);
            return new BidOutcome(true, null, false, a);
        } finally {
            lock.unlock();
        }
    }

    // ---------- Scheduler (overseer) ----------

    @Transactional
    public void tick() {
        Instant now = Instant.now();
        for (Auction a : auctionRepository.findByStatus("SCHEDULED")) {
            if (!now.isBefore(a.getStartTime())) {
                a.setStatus("OPEN");
                a.setSettleDeadline(null);
                appendAndPublish(a, "OPEN", null, null, "Auction room is open — first bid starts the countdown", null, null);
                auctionRepository.save(a);
                log.info("Auction {} ({}) opened", a.getId(), a.getCampaignName());
            }
        }
        for (Auction a : auctionRepository.findByStatus("OPEN")) {
            boolean settleReached = a.getSettleDeadline() != null && !now.isBefore(a.getSettleDeadline());
            boolean endReached = a.getEndTime() != null && !now.isBefore(a.getEndTime());
            if (settleReached || endReached) {
                closeNow(a, a.getCurrentHighBidder());
                auctionRepository.save(a);
                writeCache(a);
            }
        }
    }

    // ---------- helpers ----------

    private void closeNow(Auction a, String winner) {
        a.setStatus("CLOSED");
        a.setWinnerName(winner);
        a.setClosedAt(Instant.now());
        a.setSettleDeadline(null);
        String msg = winner != null
                ? "Auction closed — winner: " + winner + " at " + money(a.getCurrentHighAmount())
                : "Auction closed — no bids, no winner";
        appendAndPublish(a, "CLOSE", null, winner != null ? a.getCurrentHighAmount() : null, msg, winner, null);
        redis.delete(CACHE_PREFIX + a.getId());
        log.info("Auction {} ({}) closed — winner {}", a.getId(), a.getCampaignName(), winner != null ? winner : "none");
    }

    private void appendAndPublish(Auction a, String kind, String actor, Double amount, String message, String winner, String previousBidder) {
        long seq = a.getEventSeq() + 1;
        a.setEventSeq(seq);
        eventProducer.publish(AuctionEventMessage.builder()
                .eventId(a.getId() + ":" + seq).auctionId(a.getId()).seq(seq)
                .campaignName(a.getCampaignName()).kind(kind).actorName(actor)
                .amount(amount).message(message).winner(winner)
                .previousBidder(previousBidder)
                .createdAt(Instant.now().toString()).build());
    }

    private void writeCache(Auction a) {
        redis.opsForValue().set(CACHE_PREFIX + a.getId(), String.valueOf(a.getCurrentHighAmount()), CACHE_TTL);
    }

    public double minNextBid(Auction a) {
        double raise = a.getCurrentHighAmount() > 0 ? a.getCurrentHighAmount() + a.getMinIncrement() : a.getStartingPrice();
        return Math.min(raise, a.getBuyNowPrice());
    }

    private Auction require(Long id) {
        return auctionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Auction not found: " + id));
    }

    public AuctionView toView(Auction a) {
        Instant now = Instant.now();
        Long secondsUntilStart = null, secondsLeft = null;
        if ("SCHEDULED".equals(a.getStatus())) {
            secondsUntilStart = Math.max(0, a.getStartTime().getEpochSecond() - now.getEpochSecond());
        } else if ("OPEN".equals(a.getStatus())) {
            Instant effectiveClose = a.getSettleDeadline() != null
                    ? (a.getEndTime() != null && a.getEndTime().isBefore(a.getSettleDeadline())
                        ? a.getEndTime() : a.getSettleDeadline())
                    : a.getEndTime();
            if (effectiveClose != null) {
                secondsLeft = Math.max(0, effectiveClose.getEpochSecond() - now.getEpochSecond());
            }
        }
        return new AuctionView(a.getId(), a.getCampaignName(), a.getOwnerName(), a.getDescription(), a.getStatus(),
                a.getStartingPrice(), a.getMinIncrement(), a.getBuyNowPrice(),
                a.getCurrentHighAmount(), a.getCurrentHighBidder(), minNextBid(a),
                secondsUntilStart, secondsLeft, a.getWinnerName());
    }

    private String money(double v) { return String.format("$%.2f", v); }
}

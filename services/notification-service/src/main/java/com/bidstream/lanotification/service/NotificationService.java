package com.bidstream.lanotification.service;

import com.bidstream.lanotification.dto.AuctionEventMessage;
import com.bidstream.lanotification.model.Notification;
import com.bidstream.lanotification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository repo;

    @Transactional
    public void ingest(AuctionEventMessage event) {
        switch (event.getKind()) {
            case "BID" -> handleBid(event);
            case "CLOSE" -> handleClose(event);
            default -> { /* OPEN / RETRACT / BUYNOW — no user notification needed */ }
        }
    }

    private void handleBid(AuctionEventMessage event) {
        // Notify the bidder their bid was accepted
        String suffix = "-bid-accepted";
        if (!repo.existsBySourceEventId(event.getEventId() + suffix)) {
            save(Notification.builder()
                    .username(event.getActorName())
                    .auctionId(event.getAuctionId())
                    .auctionName(event.getCampaignName())
                    .type("BID_ACCEPTED")
                    .message("Your bid of $" + fmt(event.getAmount()) + " on \"" + event.getCampaignName() + "\" was accepted.")
                    .sourceEventId(event.getEventId() + suffix)
                    .build());
        }

        // Notify the person who was outbid
        String prevBidder = event.getPreviousBidder();
        if (prevBidder != null && !prevBidder.equals(event.getActorName())) {
            String outbidKey = event.getEventId() + "-outbid";
            if (!repo.existsBySourceEventId(outbidKey)) {
                save(Notification.builder()
                        .username(prevBidder)
                        .auctionId(event.getAuctionId())
                        .auctionName(event.getCampaignName())
                        .type("OUTBID")
                        .message(event.getActorName() + " outbid you on \"" + event.getCampaignName() + "\" with $" + fmt(event.getAmount()) + ".")
                        .sourceEventId(outbidKey)
                        .build());
            }
        }
    }

    private void handleClose(AuctionEventMessage event) {
        if (event.getWinner() == null) return;
        String key = event.getEventId() + "-won";
        if (!repo.existsBySourceEventId(key)) {
            save(Notification.builder()
                    .username(event.getWinner())
                    .auctionId(event.getAuctionId())
                    .auctionName(event.getCampaignName())
                    .type("WON")
                    .message("You won the auction \"" + event.getCampaignName() + "\" at $" + fmt(event.getAmount()) + "!")
                    .sourceEventId(key)
                    .build());
        }
    }

    private void save(Notification n) {
        n.setCreatedAt(Instant.now());
        repo.save(n);
        log.info("[NOTIF] {} → {} ({})", n.getType(), n.getUsername(), n.getAuctionName());
    }

    public List<Notification> getForUser(String username) {
        return repo.findByUsernameOrderByCreatedAtDesc(username);
    }

    public long getUnreadCount(String username) {
        return repo.countByUsernameAndReadFalse(username);
    }

    @Transactional
    public void markRead(Long id, String username) {
        repo.findById(id).ifPresent(n -> {
            if (n.getUsername().equals(username)) {
                n.setRead(true);
                repo.save(n);
            }
        });
    }

    @Transactional
    public void markAllRead(String username) {
        repo.markAllReadForUser(username);
    }

    private String fmt(Double amount) {
        return amount == null ? "?" : String.format("%.2f", amount);
    }
}

package com.bidstream.lafeed.kafka;

import com.bidstream.lafeed.dto.AuctionEventMessage;
import com.bidstream.lafeed.service.FeedService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class FeedEventConsumer {

    private final FeedService feedService;

    @KafkaListener(
        topics = "${kafka.topic.auction-events}",
        groupId = "la-feed-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(@Payload AuctionEventMessage event, Acknowledgment ack) {
        log.info("Received auction event {} ({}) for auction {}", event.getEventId(), event.getKind(), event.getAuctionId());
        try {
            feedService.ingest(event);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Failed to ingest auction event {}. Will retry (no ack).", event.getEventId(), e);
            // Not acknowledging — Kafka redelivers (at-least-once; dedup via unique eventId).
        }
    }
}

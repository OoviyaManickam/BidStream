package com.bidstream.lanotification.kafka;

import com.bidstream.lanotification.dto.AuctionEventMessage;
import com.bidstream.lanotification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationConsumer {

    private final NotificationService notificationService;

    @KafkaListener(
        topics = "${kafka.topic.auction-events}",
        groupId = "la-notification-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(@Payload AuctionEventMessage event, Acknowledgment ack) {
        log.info("[NOTIF-CONSUMER] {} ({}) auction={}", event.getKind(), event.getEventId(), event.getAuctionId());
        try {
            notificationService.ingest(event);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Failed to process notification event {}. Will retry.", event.getEventId(), e);
            // Not acknowledging — Kafka redelivers (at-least-once; dedup via unique sourceEventId).
        }
    }
}

package com.bidstream.impression.kafka;

import com.bidstream.impression.dto.ImpressionWonEvent;
import com.bidstream.impression.service.ImpressionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ImpressionEventConsumer {

    private final ImpressionService impressionService;

    @KafkaListener(
        topics = "${kafka.topic.impression-won}",
        groupId = "impression-service-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(@Payload ImpressionWonEvent event, Acknowledgment ack) {
        log.info("Received ImpressionWonEvent for auctionId: {}", event.getAuctionId());
        try {
            impressionService.processEvent(event);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Failed to process impression event for auctionId: {}. Will retry.", event.getAuctionId(), e);
            // Not acknowledging — Kafka will redeliver based on consumer config
        }
    }
}

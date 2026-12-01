package com.bidstream.auction.kafka;

import com.bidstream.auction.dto.ImpressionWonEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImpressionEventProducer {

    private final KafkaTemplate<String, ImpressionWonEvent> kafkaTemplate;

    @Value("${kafka.topic.impression-won}")
    private String topic;

    public void publishImpressionWon(ImpressionWonEvent event) {
        log.info("Publishing ImpressionWonEvent for auctionId: {} to topic: {}", event.getAuctionId(), topic);
        kafkaTemplate.send(topic, event.getAuctionId(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish impression event for auctionId: {}", event.getAuctionId(), ex);
                    } else {
                        log.debug("Impression event published successfully: offset={}", result.getRecordMetadata().offset());
                    }
                });
    }
}

package com.bidstream.laauction.kafka;

import com.bidstream.laauction.dto.AuctionEventMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuctionEventProducer {

    private final KafkaTemplate<String, AuctionEventMessage> kafkaTemplate;

    @Value("${kafka.topic.auction-events:la.auction-events}")
    private String topic;

    public void publish(AuctionEventMessage event) {
        kafkaTemplate.send(topic, String.valueOf(event.getAuctionId()), event)
                .whenComplete((res, ex) -> {
                    if (ex != null) {
                        log.warn("[KAFKA] failed to publish auction event {}: {}", event.getEventId(), ex.getMessage());
                    } else {
                        log.info("[KAFKA → {}] {} ({})", topic, event.getKind(), event.getEventId());
                    }
                });
    }
}

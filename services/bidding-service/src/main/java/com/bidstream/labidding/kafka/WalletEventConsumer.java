package com.bidstream.labidding.kafka;

import com.bidstream.labidding.dto.AuctionEventMessage;
import com.bidstream.labidding.service.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class WalletEventConsumer {

    private final WalletService walletService;

    @KafkaListener(
        topics = "${kafka.topic.auction-events}",
        groupId = "la-wallet-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(@Payload AuctionEventMessage event, Acknowledgment ack) {
        try {
            if ("CLOSE".equals(event.getKind()) && event.getWinner() != null && event.getAmount() != null) {
                walletService.debitForWin(event.getEventId(), event.getWinner(), event.getAmount());
            }
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Failed to process wallet event {} — will retry (no ack)", event.getEventId(), e);
            // no ack → redelivery; debitForWin is idempotent on eventId
        }
    }
}

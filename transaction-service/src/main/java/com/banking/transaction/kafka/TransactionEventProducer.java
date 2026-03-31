package com.banking.transaction.kafka;

import com.banking.transaction.dto.TransactionEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionEventProducer {

    private final KafkaTemplate<String, TransactionEvent> kafkaTemplate;

    @Value("${kafka.topics.transaction-events}")
    private String transactionEventsTopic;

    public void publishTransactionCreated(TransactionEvent event) {
        publish("TRANSACTION_CREATED", event);
    }

    public void publishTransactionCompleted(TransactionEvent event) {
        publish("TRANSACTION_COMPLETED", event);
    }

    public void publishTransactionFailed(TransactionEvent event) {
        publish("TRANSACTION_FAILED", event);
    }

    public void publishTransactionCompensated(TransactionEvent event) {
        publish("TRANSACTION_COMPENSATED", event);
    }

    private void publish(String eventType, TransactionEvent event) {
        event.setEventId(UUID.randomUUID().toString());
        event.setEventType(eventType);

        CompletableFuture<SendResult<String, TransactionEvent>> future =
                kafkaTemplate.send(transactionEventsTopic, event.getAccountId(), event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish [{}] for transaction [{}]: {}",
                        eventType, event.getTransactionId(), ex.getMessage());
            } else {
                log.info("Published [{}] for transaction [{}] partition=[{}] offset=[{}]",
                        eventType, event.getTransactionId(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}


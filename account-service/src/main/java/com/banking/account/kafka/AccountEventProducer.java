package com.banking.account.kafka;

import com.banking.account.dto.AccountEvent;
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
public class AccountEventProducer {

    private final KafkaTemplate<String, AccountEvent> kafkaTemplate;

    @Value("${kafka.topics.account-events}")
    private String accountEventsTopic;

    public void publishAccountCreated(AccountEvent event) {
        publishEvent("ACCOUNT_CREATED", event);
    }

    public void publishAccountUpdated(AccountEvent event) {
        publishEvent("ACCOUNT_UPDATED", event);
    }

    public void publishAccountStatusChanged(AccountEvent event) {
        publishEvent("ACCOUNT_STATUS_CHANGED", event);
    }

    private void publishEvent(String eventType, AccountEvent event) {
        event.setEventId(UUID.randomUUID().toString());
        event.setEventType(eventType);

        CompletableFuture<SendResult<String, AccountEvent>> future =
                kafkaTemplate.send(accountEventsTopic, event.getAccountId(), event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish event [{}] for account [{}]: {}",
                        eventType, event.getAccountId(), ex.getMessage());
            } else {
                log.info("Published event [{}] for account [{}] to topic [{}] partition [{}] offset [{}]",
                        eventType, event.getAccountId(), accountEventsTopic,
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}


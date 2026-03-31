package com.banking.audit.kafka;

import com.banking.audit.entity.AuditLog;
import com.banking.audit.repository.AuditLogRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuditEventConsumer {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(
        topics = {"${kafka.topics.account-events}", "${kafka.topics.transaction-events}"},
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(ConsumerRecord<String, Map<String, Object>> record,
                        Acknowledgment acknowledgment) {
        try {
            Map<String, Object> payload = record.value();
            String topic = record.topic();
            String entityType = topic.contains("account") ? "ACCOUNT" : "TRANSACTION";

            String eventId = String.valueOf(payload.getOrDefault("eventId", "unknown"));
            String eventType = String.valueOf(payload.getOrDefault("eventType", "UNKNOWN"));
            String entityId = resolveEntityId(entityType, payload);
            String payloadJson = objectMapper.writeValueAsString(payload);

            AuditLog auditLog = AuditLog.builder()
                    .eventId(eventId)
                    .eventType(eventType)
                    .entityType(entityType)
                    .entityId(entityId)
                    .payload(payloadJson)
                    .sourceService(entityType.toLowerCase() + "-service")
                    .correlationId(record.key())
                    .build();

            auditLogRepository.save(auditLog);
            log.info("Audit log persisted: eventType={} entityType={} entityId={}",
                    eventType, entityType, entityId);

            acknowledgment.acknowledge();
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize audit payload: {}", e.getMessage());
        } catch (Exception e) {
            log.error("Failed to process audit event from topic [{}]: {}", record.topic(), e.getMessage(), e);
        }
    }

    private String resolveEntityId(String entityType, Map<String, Object> payload) {
        if ("ACCOUNT".equals(entityType)) {
            return String.valueOf(payload.getOrDefault("accountId", "unknown"));
        } else {
            return String.valueOf(payload.getOrDefault("transactionId", "unknown"));
        }
    }
}


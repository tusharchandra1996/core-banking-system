package com.banking.audit;

import com.banking.audit.entity.AuditLog;
import com.banking.audit.repository.AuditLogRepository;
import com.banking.audit.service.AuditService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock AuditLogRepository auditLogRepository;
    @InjectMocks AuditService auditService;

    @Test
    void getByEntityId_returnsPage() {
        AuditLog log = AuditLog.builder()
                .id("log-001").eventId("evt-001").eventType("ACCOUNT_CREATED")
                .entityType("ACCOUNT").entityId("acc-123").payload("{}").build();

        Page<AuditLog> page = new PageImpl<>(List.of(log));
        when(auditLogRepository.findByEntityIdOrderByCreatedAtDesc(eq("acc-123"), any(Pageable.class)))
                .thenReturn(page);

        Page<AuditLog> result = auditService.getByEntityId("acc-123", Pageable.unpaged());

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getEntityId()).isEqualTo("acc-123");
    }

    @Test
    void getByDateRange_returnsList() {
        AuditLog log = AuditLog.builder()
                .id("log-002").eventId("evt-002").eventType("TRANSACTION_COMPLETED")
                .entityType("TRANSACTION").entityId("txn-001").payload("{}").build();

        LocalDateTime from = LocalDateTime.now().minusDays(1);
        LocalDateTime to = LocalDateTime.now();

        when(auditLogRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(from, to))
                .thenReturn(List.of(log));

        List<AuditLog> result = auditService.getByDateRange(from, to);
        assertThat(result).hasSize(1);
    }
}


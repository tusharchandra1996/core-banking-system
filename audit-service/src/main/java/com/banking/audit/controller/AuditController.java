package com.banking.audit.controller;

import com.banking.audit.entity.AuditLog;
import com.banking.audit.service.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/audit")
@RequiredArgsConstructor
@Tag(name = "Audit Logs", description = "APIs to query immutable audit history")
@SecurityRequirement(name = "bearerAuth")
public class AuditController {

    private final AuditService auditService;

    @Operation(summary = "Get all audit logs (paginated)")
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<AuditLog>> getAll(
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return ResponseEntity.ok(auditService.getAll(pageable));
    }

    @Operation(summary = "Get audit logs by entity ID")
    @GetMapping("/entity/{entityId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'AUDITOR')")
    public ResponseEntity<Page<AuditLog>> getByEntityId(
            @PathVariable String entityId,
            @RequestParam(required = false) String entityType,
            @PageableDefault(size = 20) Pageable pageable) {
        if (entityType != null) {
            return ResponseEntity.ok(auditService.getByEntityIdAndEntityType(entityId, entityType.toUpperCase(), pageable));
        }
        return ResponseEntity.ok(auditService.getByEntityId(entityId, pageable));
    }

    @Operation(summary = "Get audit logs by event type")
    @GetMapping("/event-type/{eventType}")
    @PreAuthorize("hasAnyRole('ADMIN', 'AUDITOR')")
    public ResponseEntity<Page<AuditLog>> getByEventType(
            @PathVariable String eventType,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(auditService.getByEventType(eventType.toUpperCase(), pageable));
    }

    @Operation(summary = "Get audit logs by entity type (ACCOUNT or TRANSACTION)")
    @GetMapping("/entity-type/{entityType}")
    @PreAuthorize("hasAnyRole('ADMIN', 'AUDITOR')")
    public ResponseEntity<Page<AuditLog>> getByEntityType(
            @PathVariable String entityType,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(auditService.getByEntityType(entityType.toUpperCase(), pageable));
    }

    @Operation(summary = "Get audit logs within a date range")
    @GetMapping("/date-range")
    @PreAuthorize("hasAnyRole('ADMIN', 'AUDITOR')")
    public ResponseEntity<List<AuditLog>> getByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return ResponseEntity.ok(auditService.getByDateRange(from, to));
    }
}


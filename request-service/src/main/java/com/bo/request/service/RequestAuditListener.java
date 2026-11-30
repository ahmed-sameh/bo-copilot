package com.bo.request.service;

import com.bo.common.dto.AuditRequest;
import com.bo.request.client.AuditServiceClient;
import com.bo.request.dto.RequestCreatedEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class RequestAuditListener {

    private final AuditServiceClient auditServiceClient;
    private final ObjectMapper objectMapper;

    @Async("auditTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleRequestCreated(RequestCreatedEvent event) {
        try {
            AuditRequest auditRequest = new AuditRequest(
                    event.requestId(),
                    event.createdBy(),
                    event.createdBy(),
                    event.actionTaken(),
                    event.status(),
                    objectMapper.valueToTree(event.requestDetails()),
                    event.updatedAt()
            );

            auditServiceClient.create(auditRequest);
        } catch (Exception ex) {
            log.warn("Failed to publish audit log for request {}: {}", event.requestId(), ex.getMessage());
        }
    }
}
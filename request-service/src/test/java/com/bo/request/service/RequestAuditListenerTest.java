package com.bo.request.service;

import com.bo.common.dto.AuditRequest;
import com.bo.common.enums.AuditActionType;
import com.bo.common.enums.RequestStatus;
import com.bo.request.client.AuditServiceClient;
import com.bo.request.dto.RequestCreatedEvent;
import com.bo.request.dto.RequestDetails;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Publishes request events to audit-service after commit. */
class RequestAuditListenerTest {

    private final AuditServiceClient client = mock(AuditServiceClient.class);
    private final RequestAuditListener listener = new RequestAuditListener(client, new ObjectMapper());

    private static RequestCreatedEvent event() {
        return new RequestCreatedEvent("r1", RequestStatus.DRAFT, Instant.parse("2026-12-01T10:00:00Z"), "maker1",
                RequestDetails.builder().nid("29801011234567").customerName("Ali").build(),
                AuditActionType.REQUEST_CREATED);
    }

    @Test
    void eventIsSentToAuditServiceWithDetailsAsJson() {
        listener.handleRequestCreated(event());

        ArgumentCaptor<AuditRequest> sent = ArgumentCaptor.forClass(AuditRequest.class);
        verify(client).create(sent.capture());
        AuditRequest audit = sent.getValue();
        assertThat(audit.requestId()).isEqualTo("r1");
        assertThat(audit.userName()).isEqualTo("maker1");
        assertThat(audit.action()).isEqualTo(AuditActionType.REQUEST_CREATED);
        assertThat(audit.status()).isEqualTo(RequestStatus.DRAFT);
        assertThat(audit.issuedTime()).isEqualTo(Instant.parse("2026-12-01T10:00:00Z"));
        assertThat(audit.requestDetails().get("nid").asText()).isEqualTo("29801011234567");
        assertThat(audit.requestDetails().has("accountNumber")).as("nulls are left out").isFalse();
    }

    @Test
    void auditServiceFailureIsSwallowed() {
        doThrow(new RuntimeException("audit-service down")).when(client).create(any());
        assertThatCode(() -> listener.handleRequestCreated(event())).doesNotThrowAnyException();
    }
}

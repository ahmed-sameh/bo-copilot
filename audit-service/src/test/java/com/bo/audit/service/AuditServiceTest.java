package com.bo.audit.service;

import com.bo.audit.exception.AuditNotFoundException;
import com.bo.audit.model.Audit;
import com.bo.audit.repo.AuditRepo;
import com.bo.common.dto.AuditRequest;
import com.bo.common.dto.AuditResponse;
import com.bo.common.enums.AuditActionType;
import com.bo.common.enums.RequestStatus;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Audit log: create, find by id, search. */
class AuditServiceTest {

    private final AuditRepo repository = mock(AuditRepo.class);
    private final AuditService service = new AuditService(repository);

    private static Audit audit(long id, String requestId, String user, AuditActionType action) {
        Audit a = new Audit(requestId, user, user, action,
                JsonNodeFactory.instance.objectNode().put("nid", "123"), Instant.parse("2026-12-01T10:00:00Z"));
        a.setId(id);
        return a;
    }

    @Test
    void createCopiesAllFieldsAndKeepsGivenTime() {
        when(repository.save(any(Audit.class))).thenAnswer(inv -> inv.getArgument(0));
        Instant issued = Instant.parse("2026-12-01T09:00:00Z");

        Audit saved = service.create(new AuditRequest("r1", "maker1", "maker1", AuditActionType.REQUEST_CREATED,
                RequestStatus.DRAFT, JsonNodeFactory.instance.objectNode().put("nid", "123"), issued));

        assertThat(saved.getRequestId()).isEqualTo("r1");
        assertThat(saved.getUserName()).isEqualTo("maker1");
        assertThat(saved.getAction()).isEqualTo(AuditActionType.REQUEST_CREATED);
        assertThat(saved.getRequest().get("nid").asText()).isEqualTo("123");
        assertThat(saved.getIssuedTime()).isEqualTo(issued);
    }

    @Test
    void createWithoutTimeUsesNow() {
        when(repository.save(any(Audit.class))).thenAnswer(inv -> inv.getArgument(0));
        Instant before = Instant.now();

        Audit saved = service.create(new AuditRequest("r1", "maker1", "maker1", AuditActionType.REQUEST_CREATED,
                RequestStatus.DRAFT, null, null));

        assertThat(saved.getIssuedTime()).isBetween(before, Instant.now());
    }

    @Test
    void findByIdMapsToResponse() {
        when(repository.findById(1L)).thenReturn(Optional.of(audit(1, "r1", "checker1", AuditActionType.REQUEST_APPROVED)));

        AuditResponse response = service.findById(1L);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getRequestId()).isEqualTo("r1");
        assertThat(response.getUserName()).isEqualTo("checker1");
        assertThat(response.getAction()).isEqualTo(AuditActionType.REQUEST_APPROVED);
        assertThat(response.getRequestDetails().get("nid").asText()).isEqualTo("123");
    }

    @Test
    void findByUnknownIdThrowsNotFound() {
        when(repository.findById(42L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.findById(42L)).isInstanceOf(AuditNotFoundException.class);
    }

    @Test
    void searchByRequestIdTakesPriorityOverUserId() {
        when(repository.findByRequestIdOrderByIssuedTimeDesc("r1"))
                .thenReturn(List.of(audit(2, "r1", "checker1", AuditActionType.REQUEST_APPROVED)));

        List<AuditResponse> result = service.search("r1", "maker1");

        assertThat(result).extracting(AuditResponse::getId).containsExactly(2L);
        verify(repository, never()).findByUserIdOrderByIssuedTimeDesc(any());
    }

    @Test
    void searchByUserIdWhenRequestIdIsBlank() {
        when(repository.findByUserIdOrderByIssuedTimeDesc("maker1"))
                .thenReturn(List.of(audit(3, "r9", "maker1", AuditActionType.REQUEST_CREATED)));

        assertThat(service.search("  ", "maker1")).extracting(AuditResponse::getRequestId).containsExactly("r9");
    }

    @Test
    void searchWithoutFiltersReturnsAllNewestFirst() {
        when(repository.findAll(any(Sort.class))).thenReturn(List.of());

        assertThat(service.search(null, null)).isEmpty();
        verify(repository).findAll(Sort.by(Sort.Direction.DESC, "issuedTime"));
    }

    @Test
    void auditActionFollowsTheNewStatus() {
        assertThat(AuditActionType.fromStatusOnUpdate(null)).isEqualTo(AuditActionType.REQUEST_UPDATED);
        assertThat(AuditActionType.fromStatusOnUpdate(RequestStatus.DRAFT)).isEqualTo(AuditActionType.REQUEST_CREATED);
        assertThat(AuditActionType.fromStatusOnUpdate(RequestStatus.PENDING_APPROVAL)).isEqualTo(AuditActionType.REQUEST_UPDATED);
        assertThat(AuditActionType.fromStatusOnUpdate(RequestStatus.APPROVED)).isEqualTo(AuditActionType.REQUEST_APPROVED);
        assertThat(AuditActionType.fromStatusOnUpdate(RequestStatus.REJECTED)).isEqualTo(AuditActionType.REQUEST_REJECTED);
        assertThat(AuditActionType.fromStatusOnUpdate(RequestStatus.EXECUTED)).isEqualTo(AuditActionType.REQUEST_EXECUTED);
    }
}

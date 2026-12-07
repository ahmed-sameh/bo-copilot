package com.bo.request.service;

import com.bo.common.enums.AuditActionType;
import com.bo.common.enums.RequestCategory;
import com.bo.common.enums.RequestStatus;
import com.bo.common.security.Role;
import com.bo.common.security.jwt.JwtUser;
import com.bo.request.dto.RequestBodyDTO;
import com.bo.request.dto.RequestCreatedEvent;
import com.bo.request.dto.ServiceRequestDTO;
import com.bo.request.entity.ServiceRequest;
import com.bo.request.exception.BadRequestException;
import com.bo.request.exception.RequestNotFoundException;
import com.bo.request.repo.ServiceRequestRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** RequestService with the database, checker assignment and event publisher mocked. */
class RequestServiceTest {

    private final ServiceRequestRepository repository = mock(ServiceRequestRepository.class);
    private final CheckerAssignmentService assignment = mock(CheckerAssignmentService.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final RequestService service = new RequestService(repository, assignment, events);

    private final RequestBodyDTO cardBody = RequestBodyDTO.builder()
            .category(RequestCategory.CARD_SERVICE_INQUIRY).nid("29801011234567").accountNumber(1002003004L).build();

    @Test
    void newRequestIsSavedAsDraftByItsCreatorWhenNoCheckerIsFree() {
        when(assignment.fetchActiveCheckers()).thenReturn(List.of());
        when(assignment.assign(any(), any())).thenReturn(false);
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        ServiceRequestDTO created = service.createRequest(cardBody, "maker1");

        assertThat(created.getStatus()).isEqualTo(RequestStatus.DRAFT);
        assertThat(created.getCreatedBy()).isEqualTo("maker1");
        assertThat(created.getNid()).isEqualTo("29801011234567");
    }

    @Test
    void createPublishesAnAuditEvent() {
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        service.createRequest(cardBody, "maker1");

        ArgumentCaptor<RequestCreatedEvent> event = ArgumentCaptor.forClass(RequestCreatedEvent.class);
        verify(events).publishEvent(event.capture());
        assertThat(event.getValue().actionTaken()).isEqualTo(AuditActionType.REQUEST_CREATED);
        assertThat(event.getValue().createdBy()).isEqualTo("maker1");
    }

    @Test
    void invalidRequestIsNeverSaved() {
        RequestBodyDTO bad = RequestBodyDTO.builder().category(RequestCategory.CARD_SERVICE_INQUIRY).nid("123").build();
        assertThatThrownBy(() -> service.createRequest(bad, "maker1")).isInstanceOf(BadRequestException.class);
        verify(repository, never()).save(any());
        verifyNoInteractions(events);
    }

    @Test
    void unknownIdGivesNotFound() {
        JwtUser makerJwtUser = new JwtUser("nareman", 1234L, Role.MAKER);
        when(repository.findById("missing")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getRequestById("missing", makerJwtUser)).isInstanceOf(RequestNotFoundException.class);
    }

    @Test
    void approvingPublishesAnApprovedAuditEvent() {
        ServiceRequest pending = ServiceRequest.builder().id("r1").createdBy("maker1").assignee("checker1")
                .status(RequestStatus.PENDING_APPROVAL).build();
        when(repository.findById("r1")).thenReturn(Optional.of(pending));
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        cardBody.setStatus(RequestStatus.APPROVED);

        assertThat(service.updateRequest("r1", cardBody).getStatus()).isEqualTo(RequestStatus.APPROVED);

        ArgumentCaptor<RequestCreatedEvent> event = ArgumentCaptor.forClass(RequestCreatedEvent.class);
        verify(events).publishEvent(event.capture());
        assertThat(event.getValue().actionTaken()).isEqualTo(AuditActionType.REQUEST_APPROVED);
    }
}

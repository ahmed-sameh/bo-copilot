package com.bo.request.service;

import com.bo.common.enums.RequestStatus;
import com.bo.common.security.Role;
import com.bo.request.client.AuthServiceClient;
import com.bo.request.client.AuthUser;
import com.bo.request.entity.CheckerAssignmentCursor;
import com.bo.request.entity.ServiceRequest;
import com.bo.request.repo.CheckerAssignmentCursorRepository;
import com.bo.request.repo.ServiceRequestRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Round-robin checker assignment. */
class CheckerAssignmentServiceTest {

    private final AuthServiceClient authClient = mock(AuthServiceClient.class);
    private final CheckerAssignmentCursorRepository cursorRepository = mock(CheckerAssignmentCursorRepository.class);
    private final ServiceRequestRepository requestRepository = mock(ServiceRequestRepository.class);
    private final CheckerAssignmentService service =
            new CheckerAssignmentService(authClient, cursorRepository, requestRepository);

    @Test
    void nextAfterWrapsAroundToTheFirstChecker() {
        List<String> checkers = List.of("anna", "bob", "carl");
        assertThat(CheckerAssignmentService.nextAfter(checkers, null)).contains("anna");
        assertThat(CheckerAssignmentService.nextAfter(checkers, "anna")).contains("bob");
        assertThat(CheckerAssignmentService.nextAfter(checkers, "carl")).contains("anna");
        assertThat(CheckerAssignmentService.nextAfter(List.of(), "carl")).isEmpty();
    }

    @Test
    void fetchKeepsOnlyActiveCheckersSorted() {
        when(authClient.getCheckers()).thenReturn(List.of(
                new AuthUser(1L, "zed", Role.CHECKER, true),
                new AuthUser(2L, "amy", Role.CHECKER, true),
                new AuthUser(3L, "old", Role.CHECKER, false),
                new AuthUser(4L, "boss", Role.SUPERVISOR, true)));
        assertThat(service.fetchActiveCheckers()).containsExactly("amy", "zed");
    }

    @Test
    void fetchReturnsEmptyWhenAuthServiceIsDown() {
        when(authClient.getCheckers()).thenThrow(new RuntimeException("connection refused"));
        assertThat(service.fetchActiveCheckers()).isEmpty();
    }

    @Test
    void creatorIsNeverAssignedTheirOwnRequest() {
        ServiceRequest request = ServiceRequest.builder().createdBy("amy").status(RequestStatus.DRAFT).build();
        assertThat(service.assign(request, List.of("amy"))).isFalse();
        assertThat(request.getStatus()).isEqualTo(RequestStatus.DRAFT);
        assertThat(request.getAssignee()).isNull();
        verifyNoInteractions(cursorRepository);
    }

    @Test
    void assignGivesNextCheckerAndMovesToPendingApproval() {
        CheckerAssignmentCursor cursor = new CheckerAssignmentCursor();
        cursor.setLastAssignedUsername("amy");
        when(cursorRepository.findByIdForUpdate(any())).thenReturn(Optional.of(cursor));
        ServiceRequest request = ServiceRequest.builder().createdBy("maker1").status(RequestStatus.DRAFT).build();

        assertThat(service.assign(request, List.of("amy", "zed"))).isTrue();

        assertThat(request.getAssignee()).isEqualTo("zed");
        assertThat(request.getStatus()).isEqualTo(RequestStatus.PENDING_APPROVAL);
        assertThat(request.getSubmittedAt()).isNotNull();
        assertThat(cursor.getLastAssignedUsername()).isEqualTo("zed");
    }

    @Test
    void retryJobSkipsRequestThatIsNoLongerAWaitingDraft() {
        when(cursorRepository.findByIdForUpdate(any())).thenReturn(Optional.of(new CheckerAssignmentCursor()));
        ServiceRequest approved = ServiceRequest.builder().id("r1").createdBy("maker1").status(RequestStatus.APPROVED).build();
        when(requestRepository.findById("r1")).thenReturn(Optional.of(approved));

        assertThat(service.assignPendingDraft("r1", List.of("amy"))).isFalse();
        verify(requestRepository, never()).save(any());
    }
}

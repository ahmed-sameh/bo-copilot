package com.bo.request.scheduler;

import com.bo.common.enums.RequestStatus;
import com.bo.request.entity.ServiceRequest;
import com.bo.request.repo.ServiceRequestRepository;
import com.bo.request.service.CheckerAssignmentService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

/** Retry job that gives waiting drafts a checker. */
class PendingAssignmentJobTest {

    private final ServiceRequestRepository repository = mock(ServiceRequestRepository.class);
    private final CheckerAssignmentService assignment = mock(CheckerAssignmentService.class);
    private final PendingAssignmentJob job = new PendingAssignmentJob(repository, assignment);

    private void waiting(String... ids) {
        List<ServiceRequest> drafts = java.util.Arrays.stream(ids)
                .map(id -> ServiceRequest.builder().id(id).createdBy("maker1").status(RequestStatus.DRAFT).build())
                .toList();
        when(repository.findTop100ByStatusAndAssigneeIsNullAndCreatedByIsNotNullOrderByCreatedAtAsc(RequestStatus.DRAFT))
                .thenReturn(drafts);
    }

    @Test
    void nothingWaitingDoesNotCallAuthService() {
        waiting();
        job.assignWaitingDrafts();
        verifyNoInteractions(assignment);
    }

    @Test
    void noActiveCheckersAssignsNothing() {
        waiting("r1");
        when(assignment.fetchActiveCheckers()).thenReturn(List.of());

        job.assignWaitingDrafts();

        verify(assignment, never()).assignPendingDraft(any(), anyList());
    }

    @Test
    void eachWaitingDraftIsAssignedWithTheSameCheckerList() {
        waiting("r1", "r2");
        List<String> checkers = List.of("amy", "zed");
        when(assignment.fetchActiveCheckers()).thenReturn(checkers);
        when(assignment.assignPendingDraft(any(), anyList())).thenReturn(true);

        job.assignWaitingDrafts();

        verify(assignment).assignPendingDraft("r1", checkers);
        verify(assignment).assignPendingDraft("r2", checkers);
        verify(assignment, times(1)).fetchActiveCheckers();
    }

    @Test
    void oneFailingDraftDoesNotStopTheOthers() {
        waiting("r1", "r2");
        when(assignment.fetchActiveCheckers()).thenReturn(List.of("amy"));
        when(assignment.assignPendingDraft(eq("r1"), anyList())).thenThrow(new RuntimeException("db locked"));
        when(assignment.assignPendingDraft(eq("r2"), anyList())).thenReturn(true);

        job.assignWaitingDrafts();

        verify(assignment).assignPendingDraft(eq("r2"), anyList());
    }
}

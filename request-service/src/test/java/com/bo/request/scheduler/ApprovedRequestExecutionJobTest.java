package com.bo.request.scheduler;

import com.bo.common.enums.RequestStatus;
import com.bo.request.repo.ServiceRequestRepository;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** The job only ever moves APPROVED -> EXECUTED, in one atomic UPDATE (so a second run changes nothing). */
class ApprovedRequestExecutionJobTest {

    private final ServiceRequestRepository repository = mock(ServiceRequestRepository.class);
    private final ApprovedRequestExecutionJob job = new ApprovedRequestExecutionJob(repository);

    @Test
    void executesOnlyApprovedRequests() {
        when(repository.updateStatus(any(), any(), any())).thenReturn(2);
        job.executeApprovedRequests();
        verify(repository).updateStatus(eq(RequestStatus.APPROVED), eq(RequestStatus.EXECUTED), any());
        verifyNoMoreInteractions(repository);
    }

    @Test
    void runningTwiceIsSafe() {
        when(repository.updateStatus(any(), any(), any())).thenReturn(1, 0);
        job.executeApprovedRequests();
        job.executeApprovedRequests();   // nothing left in APPROVED, nothing executed twice
        verify(repository, times(2)).updateStatus(eq(RequestStatus.APPROVED), eq(RequestStatus.EXECUTED), any());
    }
}

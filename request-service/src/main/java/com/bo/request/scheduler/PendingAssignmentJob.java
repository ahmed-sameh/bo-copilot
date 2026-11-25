package com.bo.request.scheduler;

import com.bo.common.enums.RequestStatus;
import com.bo.request.entity.ServiceRequest;
import com.bo.request.repo.ServiceRequestRepository;
import com.bo.request.service.CheckerAssignmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Drafts saved while no CHECKER was available (none active, or auth-service down) get a checker here,
 * oldest first. Each draft is assigned in its own transaction.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PendingAssignmentJob {

    private final ServiceRequestRepository requestRepository;
    private final CheckerAssignmentService assignmentService;

    @Scheduled(fixedDelayString = "${app.assignment.retry-delay-ms:60000}",
               initialDelayString = "${app.assignment.retry-delay-ms:60000}")
    public void assignWaitingDrafts() {
        List<ServiceRequest> waiting = requestRepository
                .findTop100ByStatusAndAssigneeIsNullAndCreatedByIsNotNullOrderByCreatedAtAsc(RequestStatus.DRAFT);
        if (waiting.isEmpty()) {
            return;
        }
        List<String> checkers = assignmentService.fetchActiveCheckers();
        if (checkers.isEmpty()) {
            log.info("{} draft(s) waiting for a checker, but no active checker is available", waiting.size());
            return;
        }
        int assigned = 0;
        for (ServiceRequest request : waiting) {
            try {
                if (assignmentService.assignPendingDraft(request.getId(), checkers)) {
                    assigned++;
                }
            } catch (RuntimeException e) {
                log.error("Failed to assign request {}", request.getId(), e);
            }
        }
        log.info("Assigned {} of {} waiting draft(s) to checkers", assigned, waiting.size());
    }
}

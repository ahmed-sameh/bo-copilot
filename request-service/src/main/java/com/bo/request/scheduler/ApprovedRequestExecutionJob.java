package com.bo.request.scheduler;

import com.bo.common.enums.RequestStatus;
import com.bo.request.repo.ServiceRequestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Executes approved requests: every 15 minutes (at :00, :15, :30, :45), all APPROVED requests become EXECUTED.
 *
 * It is one UPDATE ... WHERE status = 'APPROVED', so it is atomic and safe to run on several
 * instances at once: a request is executed once, and a second run finds nothing to change.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApprovedRequestExecutionJob {

    private final ServiceRequestRepository requestRepository;

    @Scheduled(cron = "${app.execution.cron:0 0/15 * * * *}")
    @Transactional
    public void executeApprovedRequests() {
        int executed = requestRepository.updateStatus(RequestStatus.APPROVED, RequestStatus.EXECUTED, Instant.now());
        if (executed > 0) {
            log.info("Executed {} approved request(s)", executed);
        }else {
            log.info("No Applications to Execute");
        }
    }
}

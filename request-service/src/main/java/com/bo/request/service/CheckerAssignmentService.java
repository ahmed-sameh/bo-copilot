package com.bo.request.service;

import com.bo.common.enums.RequestStatus;
import com.bo.common.security.Role;
import com.bo.request.client.AuthServiceClient;
import com.bo.request.client.AuthUser;
import com.bo.request.entity.CheckerAssignmentCursor;
import com.bo.request.entity.ServiceRequest;
import com.bo.request.repo.CheckerAssignmentCursorRepository;
import com.bo.request.repo.ServiceRequestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Round-robin assignment of requests to CHECKER users.
 *
 * The cursor stores the username of the last checker served (not an index), and the next checker is
 * the first one alphabetically after it, wrapping around. Adding, removing or deactivating a checker
 * therefore never skips or repeats anyone's turn.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CheckerAssignmentService {

    private final AuthServiceClient authServiceClient;
    private final CheckerAssignmentCursorRepository cursorRepository;
    private final ServiceRequestRepository requestRepository;

    /**
     * Active CHECKER usernames, sorted. Returns an empty list when auth-service is unreachable, so
     * the request is saved unassigned and the retry job picks it up later.
     * Call this outside the cursor lock: the network call must not hold the lock.
     */
    public List<String> fetchActiveCheckers() {
        try {
            return authServiceClient.getUsers(Role.CHECKER, true).stream()
                    .filter(u -> u.role() == Role.CHECKER && u.active())
                    .map(AuthUser::username)
                    .sorted()
                    .toList();
        } catch (RuntimeException e) {
            log.warn("Could not fetch checkers from auth-service, request stays unassigned: {}", e.getMessage());
            return List.of();
        }
    }

    /**
     * Takes the next round-robin turn and assigns it to the request. If there is a checker, the request
     * gets it as assignee and moves to PENDING_APPROVAL; otherwise it is left unchanged (DRAFT, unassigned).
     * Must run inside the caller's transaction, so the cursor lock is held until the request is saved.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean assign(ServiceRequest request, List<String> checkers) {
        Optional<String> checker = nextChecker(checkers, request.getCreatedBy());
        if (checker.isEmpty()) {
            return false;
        }
        request.setAssignee(checker.get());
        request.setStatus(RequestStatus.PENDING_APPROVAL);
        request.setSubmittedAt(Instant.now());
        return true;
    }

    /** Retry for one waiting draft (used by the scheduled job). Returns true when it got a checker. */
    @Transactional
    public boolean assignPendingDraft(String requestId, List<String> checkers) {
        // Take the cursor lock before re-reading the request: another instance's job may have just
        // assigned it, and after the lock we see its committed change.
        CheckerAssignmentCursor cursor = lockCursor();
        ServiceRequest request = requestRepository.findById(requestId).orElse(null);
        if (request == null || request.getStatus() != RequestStatus.DRAFT || request.getAssignee() != null) {
            return false;
        }
        Optional<String> checker = pick(cursor, checkers, request.getCreatedBy());
        if (checker.isEmpty()) {
            return false;
        }
        request.setAssignee(checker.get());
        request.setStatus(RequestStatus.PENDING_APPROVAL);
        request.setSubmittedAt(Instant.now());
        requestRepository.save(request);
        return true;
    }

    private Optional<String> nextChecker(List<String> checkers, String creator) {
        if (eligible(checkers, creator).isEmpty()) {
            return Optional.empty();   // nothing to rotate over: don't take the lock at all
        }
        return pick(lockCursor(), checkers, creator);
    }

    private Optional<String> pick(CheckerAssignmentCursor cursor, List<String> checkers, String creator) {
        Optional<String> next = nextAfter(eligible(checkers, creator), cursor.getLastAssignedUsername());
        next.ifPresent(username -> {
            cursor.setLastAssignedUsername(username);
            cursor.setUpdatedAt(Instant.now());
            cursorRepository.save(cursor);
        });
        return next;
    }

    private CheckerAssignmentCursor lockCursor() {
        return cursorRepository.findByIdForUpdate(CheckerAssignmentCursor.SINGLETON_ID)
                .orElseThrow(() -> new IllegalStateException("checker_assignment_cursor row is missing (see V5 migration)"));
    }

    /** A CHECKER may also create requests (CHECKER inherits MAKER) but must never review their own. */
    private static List<String> eligible(List<String> checkers, String creator) {
        return checkers.stream().filter(c -> !c.equals(creator)).toList();
    }

    /** First username after {@code last} in sorted order, wrapping to the start. Empty list -> empty. */
    static Optional<String> nextAfter(List<String> sortedCheckers, String last) {
        if (sortedCheckers.isEmpty()) {
            return Optional.empty();
        }
        if (last != null) {
            for (String checker : sortedCheckers) {
                if (checker.compareTo(last) > 0) {
                    return Optional.of(checker);
                }
            }
        }
        return Optional.of(sortedCheckers.get(0));
    }
}
